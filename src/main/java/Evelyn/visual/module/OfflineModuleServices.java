package Evelyn.visual.module;

import Evelyn.api.core.impl.ShaderManager;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.core.impl.BreakManager;
import Evelyn.client.core.impl.FriendManager;
import Evelyn.client.core.impl.HoleManager;
import Evelyn.client.core.impl.PlayerManager;
import Evelyn.client.core.impl.PlayerNameList;
import Evelyn.client.core.impl.PopManager;
import Evelyn.client.core.impl.PotionManager;
import Evelyn.client.core.impl.RotationManager;
import Evelyn.client.core.impl.ServerManager;
import Evelyn.client.core.impl.ThreadManager;
import Evelyn.client.core.impl.TimerManager;
import Evelyn.client.core.impl.TradeManager;
import Evelyn.client.mod.modules.impl.render.HoleESP;
import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;

/** Local state for modules that read the world without starting the legacy core. */
public final class OfflineModuleServices {
   private static final int TPS_WINDOW = 20;
   private static final ArrayDeque<Float> tickSamples = new ArrayDeque<>(TPS_WINDOW);
   private static ClientLevel level;
   private static ClientPacketListener connection;
   private static long lastTimePacket;
   private static float lastTps = 20.0F;
   private static float averageTps = 20.0F;

   private OfflineModuleServices() {
   }

   static void initialize() {
      FlowerClient.FRIEND = new FriendManager(true);
      FlowerClient.POP = new PopManager(false);
      FlowerClient.DOG = new PlayerNameList("dogs.txt");
      FlowerClient.MACE_DOG = new PlayerNameList("macedogs.txt");
      FlowerClient.PLAYER = new PlayerManager(false);
      FlowerClient.BREAK = new BreakManager(false);
      FlowerClient.HOLE = new HoleManager();
      FlowerClient.SHADER = new ShaderManager();
      FlowerClient.ROTATION = new RotationManager();
      FlowerClient.THREAD = new ThreadManager(true);
      FlowerClient.TIMER = new TimerManager();
      FlowerClient.SERVER = new ServerManager();
      FlowerClient.POTION = new PotionManager();
      FlowerClient.TRADE = new TradeManager();
   }

   static void tick(Minecraft client) {
      ClientPacketListener active = client.player != null && client.level != null ? client.getConnection() : null;
      syncWorld(client.level);
      if (connection != active) {
         boolean loggedOut = connection != null;
         connection = active;
         clearTimeSamples();
         if (loggedOut) {
            LocalVisualModules.connectionChanged(false);
         }
         if (active != null) {
            LocalVisualModules.connectionChanged(true);
         }
      }
      FlowerClient.THREAD.updateOffline(client.level);
      if (active != null) {
         FlowerClient.PLAYER.tickOffline();
      }
      if (active != null && !client.isPaused()) {
         FlowerClient.POP.onUpdate();
         FlowerClient.BREAK.pruneObservedBreaks();
         if (HoleESP.INSTANCE != null && HoleESP.INSTANCE.isOn()) {
            HoleESP.INSTANCE.onThread();
         }
      }
      if (active == null) {
         FlowerClient.SERVER.playerNull.reset();
      }
   }

   /** Client-thread observation only: nothing here can change or cancel a packet. */
   public static void observeInbound(Minecraft client, Packet<?> packet) {
      if (FlowerClient.POP == null) {
         return;
      }
      syncWorld(client.level);
      if (packet instanceof ClientboundSetTimePacket) {
         recordTimePacket(System.nanoTime());
      }
      FlowerClient.POP.observePacket(packet);
      if (packet instanceof ClientboundBlockDestructionPacket progress) {
         FlowerClient.BREAK.observeBreakProgress(progress);
      }
      FlowerClient.EVENT_BUS.post(new PacketEvent.MainReceive(packet));
   }

   private static void syncWorld(ClientLevel current) {
      if (level != current) {
         level = current;
         FlowerClient.POP.clear();
         FlowerClient.BREAK.clear();
         FlowerClient.PLAYER.clearOfflinePreview();
      }
   }

   private static void clearTimeSamples() {
      tickSamples.clear();
      lastTimePacket = 0;
      lastTps = averageTps = 20.0F;
   }

   static void recordTimePacket(long time) {
      if (lastTimePacket != 0 && time > lastTimePacket) {
         lastTps = Math.min(20.0F, 20_000_000_000.0F / (time - lastTimePacket));
         if (tickSamples.size() == TPS_WINDOW) {
            tickSamples.removeFirst();
         }
         tickSamples.addLast(lastTps);
         float sum = 0.0F;
         for (float sample : tickSamples) {
            sum += sample;
         }
         averageTps = sum / tickSamples.size();
      }
      lastTimePacket = time;
   }

   public static float averageTps() {
      return Math.round(averageTps * 100.0F) / 100.0F;
   }

   public static float currentTps() {
      return Math.round(lastTps * 100.0F) / 100.0F;
   }
}

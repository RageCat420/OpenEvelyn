package Evelyn.client.core.impl;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.DeathEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.TotemEvent;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.mod.modules.Module;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.player.Player;

public class PopManager implements Wrapper {
   public final HashMap<String, Integer> popContainer = new HashMap<>();
   private final List<Player> deadPlayer = new ArrayList<>();

   public PopManager() {
      this(true);
   }

   public PopManager(boolean listenToLegacyPackets) {
      if (listenToLegacyPackets) {
         this.init();
      }
   }

   public void clear() {
      this.popContainer.clear();
      this.deadPlayer.clear();
   }

   public void observePacket(Packet<?> packet) {
      if (packet instanceof ClientboundEntityEventPacket entityEvent && entityEvent.getEventId() == 35) {
         this.handleTotemPop(entityEvent);
      }
   }

   public void init() {
      FlowerClient.EVENT_BUS.subscribe(this);
   }

   public int getPop(String s) {
      return this.popContainer.getOrDefault(s, 0);
   }

   public int getPop(Player player) {
      return this.getPop(player.getName().getString());
   }

   public void onUpdate() {
      if (!Module.nullCheck()) {
         List<AbstractClientPlayer> players = FlowerClient.THREAD != null ? FlowerClient.THREAD.getPlayers() : mc.level.players();
         this.deadPlayer.removeIf(player -> !players.contains(player));
         for (AbstractClientPlayer player : players) {
            if (player == null || !player.isDeadOrDying()) {
               this.deadPlayer.remove(player);
            } else if (!this.deadPlayer.contains(player)) {
               FlowerClient.EVENT_BUS.post(DeathEvent.get(player));
               this.onDeath(player);
               this.deadPlayer.add(player);
            }
         }
      }
   }

   @EventListener
   public void onPacketReceive(PacketEvent.Receive event) {
      if (event.getPacket() instanceof ClientboundEntityEventPacket packet && packet.getEventId() == 35) {
         if (mc.isSameThread()) {
            this.handleTotemPop(packet);
         } else {
            mc.execute(() -> this.handleTotemPop(packet));
         }
      }
   }

   private void handleTotemPop(ClientboundEntityEventPacket packet) {
      if (!Module.nullCheck() && packet.getEntity(mc.level) instanceof Player player) {
         this.onTotemPop(player);
      }
   }

   public void onDeath(Player player) {
      this.popContainer.remove(player.getName().getString());
   }

   public void onTotemPop(Player player) {
      int l_Count = 1;
      if (this.popContainer.containsKey(player.getName().getString())) {
         l_Count = this.popContainer.get(player.getName().getString());
         this.popContainer.put(player.getName().getString(), ++l_Count);
      } else {
         this.popContainer.put(player.getName().getString(), l_Count);
      }

      FlowerClient.EVENT_BUS.post(TotemEvent.get(player));
   }
}

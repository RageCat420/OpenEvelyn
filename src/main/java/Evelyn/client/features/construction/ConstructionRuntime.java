package Evelyn.client.features.construction;

import Evelyn.client.mod.modules.impl.player.BuildClear;
import Evelyn.client.mod.modules.impl.player.ConstructionModule;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

public final class ConstructionRuntime {
   private static ConstructionModule owner;
   private static ConstructionTask task;
   private static MinecraftConstructionPort port;
   private static String context;
   private static String fingerprint;
   private static ConstructionTask.Phase recorded;

   private ConstructionRuntime() {
   }

   public static ConstructionTask task(ConstructionModule constructionModule) {
      return constructionModule == owner ? task : null;
   }

   public static void open(ConstructionModule constructionModule) {
      ConstructionPanelRequest constructionPanelRequest = new ConstructionPanelRequest(constructionModule);
      if (Minecraft.getInstance().screen instanceof ChatScreen) {
         Minecraft.getInstance().schedule(constructionPanelRequest);
      } else {
         constructionPanelRequest.run();
      }
   }

   public static void preview(ConstructionModule constructionModule) {
      if (task != null && task.active()) {
         throw new IllegalArgumentException("请先暂停或取消当前施工任务");
      }

      MinecraftConstructionPort minecraftConstructionPort = new MinecraftConstructionPort(constructionModule.packetMine.getValue(), constructionModule.scaffoldBlock.getValue(), constructionModule.protectedBlocks.getValue());
      ConstructionTask constructionTask = constructionModule.createTask();
      minecraftConstructionPort.configureInventory(constructionModule.toolReserve.getValueInt(), constructionModule.stopWhenFull.getValue());

      for (Entry entry : constructionTask.blueprint.entrySet()) {
         if (!minecraftConstructionPort.ordinary((BlockState)entry.getValue(), (BlockPos)entry.getKey())) {
            throw new IllegalArgumentException("第一版仅支持普通完整方块；特殊方块：" + ConstructionTask.coordinates((BlockPos)entry.getKey()));
         }
      }

      owner = constructionModule;
      task = constructionTask;
      port = minecraftConstructionPort;
      context = currentContext();
      fingerprint = constructionModule.planFingerprint();
      recorded = null;
   }

   public static void start(ConstructionModule constructionModule) {
      start(constructionModule, false);
   }

   private static void start(ConstructionModule constructionModule, boolean resuming) {
      if (task(constructionModule) == null) {
         throw new IllegalArgumentException("请先预览任务");
      }

      if (task.phase() != ConstructionTask.Phase.Preview && task.phase() != ConstructionTask.Phase.Paused) {
         throw new IllegalArgumentException("任务已经开始或结束，请先暂停或重新预览");
      }

      if (constructionModule.isOff()) {
         constructionModule.enable();
      }

      if (constructionModule.isOff()) {
         throw new IllegalArgumentException("客户端授权不可用");
      }

      if (!resuming && fingerprint != null && !fingerprint.equals(constructionModule.planFingerprint())) {
         throw new IllegalArgumentException("施工范围或模式已改变，请重新预览；继续旧任务请使用继续记录");
      }

      if (!currentContext().equals(context)) {
         throw new IllegalArgumentException("服务器或维度已改变，请重新预览");
      }

      port = new MinecraftConstructionPort(constructionModule.packetMine.getValue(), constructionModule.scaffoldBlock.getValue(), constructionModule.protectedBlocks.getValue());
      port.configureInventory(constructionModule.toolReserve.getValueInt(), constructionModule.stopWhenFull.getValue());
      task.start(port);
   }

   public static void resume(ConstructionModule constructionModule) throws IOException {
      if (task(constructionModule) == null) {
         ConstructionTask constructionTask = ConstructionStore.load(file(constructionModule), currentContext());
         if (constructionTask.kind != (constructionModule instanceof BuildClear ? ConstructionTask.Kind.Clear : ConstructionTask.Kind.Build)) {
            throw new IllegalArgumentException("任务类型不匹配");
         }

         if (task != null && task.active()) {
            throw new IllegalArgumentException("另一个施工任务正在运行");
         }

         owner = constructionModule;
         task = constructionTask;
         context = currentContext();
         fingerprint = null;
         port = new MinecraftConstructionPort(constructionModule.packetMine.getValue(), constructionModule.scaffoldBlock.getValue(), constructionModule.protectedBlocks.getValue());
         recorded = null;
      }

      constructionModule.cornerA.setValue(ConstructionTask.coordinates(task.area.min()));
      constructionModule.cornerB.setValue(ConstructionTask.coordinates(task.area.max()));
      start(constructionModule, true);
   }

   public static void pause(ConstructionModule constructionModule) {
      if (task(constructionModule) != null) {
         task.pause(port, "用户暂停；关闭界面后可继续");
         save();
      }
   }

   public static void cancel(ConstructionModule constructionModule) {
      if (task(constructionModule) != null) {
         task.cancel(port);
         save();
      }
   }

   public static void disabled(ConstructionModule constructionModule) {
      if (task(constructionModule) != null && task.active()) {
         task.pause(port, "模块关闭或离开世界，施工已暂停");
         save();
      }
   }

   public static void leave(ConstructionModule constructionModule) {
      if (constructionModule == owner) {
         disabled(constructionModule);
         port = null;
      }
   }

   public static void tick(ConstructionModule constructionModule) {
      if (constructionModule == owner && task != null && task.active()) {
         try {
            task.tick(port);
            if (task.active() && port.guard() == null) {
               port.pumpMining();
            }

            if (task.phase() != recorded && (task.phase() == ConstructionTask.Phase.Paused || task.phase() == ConstructionTask.Phase.Complete)) {
               constructionModule.sendMessage("§b" + task.status());
               save();
               recorded = task.phase();
            }
         } catch (RuntimeException error) {
            task.pause(port, "施工停止：" + error.getMessage());
            constructionModule.sendMessage("§c" + task.reason());
            save();
         }
      }
   }

   public static void applyInput() {
      if (owner != null && owner.isOn() && task != null && task.active()) {
         port.applyInput();
      }
   }

   public static void beforeInput() {
      if (port != null) {
         port.restoreInput();
      }
   }

   public static void receive(ConstructionModule constructionModule, Packet<?> packet) {
      if (constructionModule == owner && task != null) {
         try {
            if (!context.equals(currentContext())) {
               return;
            }
         } catch (IllegalArgumentException error) {
            return;
         }

         ConstructionTask constructionTask = task;
         long receiveTicket2 = constructionTask.receiveTicket();
         if (packet instanceof ClientboundBlockUpdatePacket clientboundBlockUpdatePacket) {
            BlockPos pos = clientboundBlockUpdatePacket.getPos().immutable();
            BlockState state2 = clientboundBlockUpdatePacket.getBlockState();
            Minecraft.getInstance().execute(() -> {
               if (constructionTask == task) {
                  constructionTask.acknowledge(receiveTicket2, pos, state2);
               }
            });
         } else if (packet instanceof ClientboundSectionBlocksUpdatePacket clientboundSectionBlocksUpdatePacket) {
            clientboundSectionBlocksUpdatePacket.runUpdates((relativePos, state3) -> {
               BlockPos immutablePos = relativePos.immutable();
               Minecraft.getInstance().execute(() -> {
                  if (constructionTask == task) {
                     constructionTask.acknowledge(receiveTicket2, immutablePos, state3);
                  }
               });
            });
         }
      }
   }

   private static Path file(ConstructionModule constructionModule) {
      return Minecraft.getInstance().gameDirectory.toPath().resolve("Evelyncfg/build-tasks/" + constructionModule.getName() + ".json");
   }

   private static void save() {
      if (task != null) {
         try {
            ConstructionStore.save(file(owner), task, context);
         } catch (IOException error) {
            owner.sendMessage("§e施工已停止，但记录保存失败：" + error.getMessage());
         }
      }
   }

   private static String currentContext() {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null && client.level != null) {
         String text = client.getCurrentServer() != null
            ? client.getCurrentServer().ip
            : (
               client.getSingleplayerServer() != null
                  ? "singleplayer:" + client.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize()
                  : "unknown"
            );
         if (text.equals("unknown")) {
            throw new IllegalArgumentException("无法确定当前世界身份");
         } else {
            return text + "|" + client.level.dimension().identifier() + "|" + client.player.getGameProfile().name();
         }
      } else {
         throw new IllegalArgumentException("请先进入世界");
      }
   }
}

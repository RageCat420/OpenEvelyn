package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.InitEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.PacketMotion;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.world.phys.Vec3;

public class PlayerTell extends Module {
   public static PlayerTell INSTANCE;
   private static final String[] TARGET_SERVERS = new String[]{"2b2t.xin", "d.2b2t.xin"};
   private final SliderSetting interval = this.add(
      new SliderSetting(
            "Interval",
            300.0,
            10.0,
            3600.0,
            5.0
         )
         .setSuffix("s")
   );
   private final SliderSetting teleportRange = this.add(
      new SliderSetting(
         "TeleportRange",
         1000.0,
         100.0,
         10000.0,
         100.0
      )
   );
   private final BooleanSetting autoDisable = this.add(new BooleanSetting("AutoDisable", false));
   private final Timer timer = new Timer();
   private final Timer timer2 = new Timer();
   private boolean reportPending = false;

   public PlayerTell() {
      super("AutoInteract", Module.Category.Misc);
      this.setChinese("自动交互");
      INSTANCE = this;
      FlowerClient.EVENT_BUS.subscribe(new PlayerTell.InitHandler());
   }

   @Override
   public void onEnable() {
      this.timer.reset();
      this.reportPending = false;
   }

   @Override
   public void disable() {
   }

   @Override
   public void onLogout() {
      if (this.autoDisable.getValue()) {
         this.disable();
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!nullCheck() && mc.getConnection() != null) {
         if (this.isTargetServer()) {
            if (this.reportPending && this.timer2.passedMs(3000.0)) {
               this.reportPending = false;
               this.reportPosition();
            }

            if (this.timer.passedMs(this.interval.getValue() * 1000.0)) {
               this.timer.reset();
               this.reportPosition();
            }
         }
      }
   }

   private boolean isTargetServer() {
      if (mc.isLocalServer()) {
         return false;
      }

      ServerData info = mc.getCurrentServer();
      if (info != null && info.ip != null) {
         String addr = info.ip.toLowerCase();

         for (String server : TARGET_SERVERS) {
            if (addr.equals(server) || addr.startsWith(server + ":")) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private void reportPosition() {
      if (mc.player != null) {
         BlockPos pos = mc.player.blockPosition();
         String dim = this.getDimensionName();
         String server = mc.getCurrentServer() != null && mc.getCurrentServer().ip != null ? mc.getCurrentServer().ip : "unknown";
      }
   }

   private String getDimensionName() {
      if (mc.level == null) {
         return "未知";
      }

      return switch (mc.level.dimension().identifier().getPath()) {
         case "overworld" -> "主世界";
         case "the_nether" -> "下界";
         case "the_end" -> "末地";
         default -> mc.level.dimension().identifier().getPath();
      };
   }

   @EventListener
   public void onReceive(PacketEvent.Receive event) {
      if (event.getPacket() instanceof ClientboundPlayerPositionPacket posPacket) {
         this.handlePositionPacket(posPacket);
      }
   }

   private void handlePositionPacket(ClientboundPlayerPositionPacket packet) {
      if (mc.player != null) {
         Vec3 correctionDelta = PacketMotion.correctionOffset(mc.player.position(), packet);
         double deltaX = correctionDelta.x;
         double deltaZ = correctionDelta.z;
         double distXZ = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
         if (distXZ >= this.teleportRange.getValue()) {
            this.reportPending = true;
            this.timer2.reset();
         }
      }
   }

   @Override
   public String getInfo() {
      if (mc.player != null && mc.getConnection() != null) {
         return this.isTargetServer() ? "上报中" : "非目标服务器";
      } else {
         return null;
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "PlayerTell";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.interval == setting) {
         return "interval";
      } else if (this.teleportRange == setting) {
         return "teleportRange";
      } else {
         return this.autoDisable == setting ? "autoDisable" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public class InitHandler {
      @EventListener
      public void onInit(InitEvent event) {
         PlayerTell.this.enable();
         FlowerClient.EVENT_BUS.unsubscribe(this);
      }
   }
}

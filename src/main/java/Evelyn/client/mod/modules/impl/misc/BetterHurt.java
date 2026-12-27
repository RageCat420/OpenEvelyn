package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.DeathEvent;
import Evelyn.client.api.events.impl.TotemEvent;
import Evelyn.client.api.utils.dglab.DglabServer;
import Evelyn.client.api.utils.player.ClientMessage;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import java.net.InetSocketAddress;
import net.minecraft.network.chat.Component;

public class BetterHurt extends Module {
   public static BetterHurt INSTANCE;
   private DglabServer server = null;
   public final StringSetting address = this.add(new StringSetting("监听IP", "0.0.0.0"));
   public final SliderSetting port = this.add(
      new SliderSetting(
         "端口",
         9999.0,
         1024.0,
         65535.0,
         1.0
      )
   );
   public final BooleanSetting debugMsg = this.add(new BooleanSetting("调试提示", true));
   public final EnumSetting<BetterHurt.TriggerMode> triggerMode = this.add(new EnumSetting<>("触发模式", BetterHurt.TriggerMode.BOTH));
   public final SliderSetting aStrength = this.add(
      new SliderSetting(
         "A基础强度",
         10.0,
         0.0,
         100.0,
         1.0
      )
   );
   public final SliderSetting aIncrease = this.add(
      new SliderSetting(
         "A受击增量",
         5.0,
         0.0,
         50.0,
         1.0
      )
   );
   public final StringSetting aWaveform = this.add(new StringSetting("A通道波形", "\"0A0A0A0A64646464\",\"0A0A0A0A64646464\",\"0A0A0A0A64000000\""));
   public final SliderSetting bStrength = this.add(
      new SliderSetting(
         "B基础强度",
         10.0,
         0.0,
         100.0,
         1.0
      )
   );
   public final SliderSetting bIncrease = this.add(
      new SliderSetting(
         "B受击增量",
         5.0,
         0.0,
         50.0,
         1.0
      )
   );
   public final StringSetting bWaveform = this.add(new StringSetting("B通道波形", "\"0A0A0A0A64646464\",\"0A0A0A0A64646464\",\"0A0A0A0A64000000\""));

   public BetterHurt() {
      super("BetterHurt", "DGLab 郊狼物理反馈联动", Module.Category.Misc);
      this.setChinese("郊狼联动");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      if (nullCheck()) {
         try {
            if (this.server != null) {
               this.server.stop();
            }

            this.server = new DglabServer(new InetSocketAddress(this.address.getValue(), (int)this.port.getValue()));
            this.server.start();
            if (this.debugMsg.getValue() && mc.player != null) {
               ClientMessage.display(Component.literal("§a[BetterHurt] 郊狼服务端已启动! 请使用郊狼App连接 ws://你的电脑局域网IP:" + (int)this.port.getValue()), false);
            }
         } catch (Exception e) {
            e.printStackTrace();
            if (mc.player != null) {
               ClientMessage.display(Component.literal("§c[BetterHurt] 服务端启动失败，端口可能被占用！"), false);
            }
         }
      }
   }

   @Override
   public void onDisable() {
      if (this.server != null) {
         try {
            this.server.stop();
            this.server = null;
            if (this.debugMsg.getValue() && mc.player != null) {
               ClientMessage.display(Component.literal("§e[BetterHurt] 郊狼服务端已关闭。"), false);
            }
         } catch (InterruptedException e) {
            e.printStackTrace();
         }
      }
   }

   @EventListener
   public void onDeath(DeathEvent event) {
      if (!nullCheck()) {
         if (event.getPlayer() == mc.player) {
            BetterHurt.TriggerMode mode = this.triggerMode.getValue();
            if (mode == BetterHurt.TriggerMode.ON_DEATH || mode == BetterHurt.TriggerMode.BOTH) {
               this.triggerShock("死亡");
            }
         }
      }
   }

   @EventListener
   public void onTotemPop(TotemEvent event) {
      if (!nullCheck()) {
         if (event.getPlayer() == mc.player) {
            BetterHurt.TriggerMode mode = this.triggerMode.getValue();
            if (mode == BetterHurt.TriggerMode.ON_POP || mode == BetterHurt.TriggerMode.BOTH) {
               this.triggerShock("爆图腾");
            }
         }
      }
   }

   private void triggerShock(String reason) {
      if (this.server != null && this.server.isConnected()) {
         int currentA = (int)(this.aStrength.getValue() + this.aIncrease.getValue());
         int currentB = (int)(this.bStrength.getValue() + this.bIncrease.getValue());
         currentA = Math.min(currentA, 100);
         currentB = Math.min(currentB, 100);
         this.server.sendStrength(1, currentA);
         this.server.sendStrength(2, currentB);
         this.server.sendWaveform(1, this.aWaveform.getValue());
         this.server.sendWaveform(2, this.bWaveform.getValue());
         if (this.debugMsg.getValue() && mc.player != null) {
            ClientMessage.display(Component.literal(String.format("§c[BetterHurt] 触发电击! 原因: %s | 强度: A:%d B:%d", reason, currentA, currentB)), false);
         }
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "BetterHurt";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.address == setting) {
         return "address";
      } else if (this.port == setting) {
         return "port";
      } else if (this.debugMsg == setting) {
         return "debugMsg";
      } else if (this.triggerMode == setting) {
         return "triggerMode";
      } else if (this.aStrength == setting) {
         return "aStrength";
      } else if (this.aIncrease == setting) {
         return "aIncrease";
      } else if (this.aWaveform == setting) {
         return "aWaveform";
      } else if (this.bStrength == setting) {
         return "bStrength";
      } else if (this.bIncrease == setting) {
         return "bIncrease";
      } else {
         return this.bWaveform == setting ? "bWaveform" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum TriggerMode {
      ON_DEATH("死亡时"),
      ON_POP("爆图腾时"),
      BOTH("死亡与爆图腾");

      private final String chinese;

      TriggerMode(String chinese) {
         this.chinese = chinese;
      }

      @Override
      public String toString() {
         return this.chinese;
      }
   }
}

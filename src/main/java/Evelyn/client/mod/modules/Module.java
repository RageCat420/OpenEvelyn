package Evelyn.client.mod.modules;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.platform.PlatformCompat;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.Mod;
import Evelyn.client.mod.modules.impl.client.AntiCheat;
import Evelyn.client.mod.modules.impl.client.ClickGui;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.client.mod.modules.impl.client.Colors;
import Evelyn.client.mod.modules.impl.client.StreamerMode;
import Evelyn.client.mod.modules.impl.hud.CoordsHud;
import Evelyn.client.mod.modules.impl.hud.NotificationHud;
import Evelyn.client.mod.modules.impl.misc.PlayerTell;
import Evelyn.client.mod.modules.impl.misc.Punctuation;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import Evelyn.visual.module.RuntimeTargetAccess;
import Evelyn.visual.module.StableConfigIdentity;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.prediction.BlockStatePredictionHandler;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.entity.LivingEntity;

public abstract class Module extends Mod implements StableConfigIdentity, RuntimeTargetAccess {
   public final BooleanSetting drawn;
   private final List<Setting> settings = new ArrayList<>();
   private final String description;
   private final Module.Category category;
   private final BindSetting bindSetting;
   protected boolean state;
   private String chinese;

   public Module(String name, Module.Category category) {
      this(name, "", category);
   }

   public Module(String name, String description, Module.Category category) {
      super(name);
      this.category = category;
      this.description = description;
      this.bindSetting = this.add(new BindSetting("Key", this.isGuiModule() ? 344 : -1));
      this.drawn = this.add(new BooleanSetting("Drawn", !this.hideInModuleList()));
   }

   private boolean isGuiModule() {
      return this instanceof ClickGui;
   }

   private boolean hideInModuleList() {
      return this instanceof Colors || this instanceof AntiCheat || this instanceof ClientSetting || this instanceof PlayerTell;
   }

   public boolean isHidden() {
      return this instanceof PlayerTell;
   }

   public void onUpdate() {
   }

   public void sendPacket(Packet<?> packet) {
      if (mc.getConnection() != null) {
         mc.getConnection().send(packet);
      }
   }

   public void setChinese(String chinese) {
      this.chinese = chinese;
   }

   public String getChinese() {
      return this.chinese;
   }

   public String getArrayName() {
      return this.getDisplayName() + this.getArrayInfo();
   }

   public String getArrayInfo() {
      return this.getInfo() == null ? "" : " §7[§f" + this.getInfo() + "§7]";
   }

   public String getInfo() {
      return null;
   }

   public String getDisplayName() {
      ClientSetting settings = ClientSetting.INSTANCE;
      boolean chineseNames = settings != null ? settings.chinese.getValue() : mc != null && mc.options.languageCode.startsWith("zh_");
      return chineseNames && this.chinese != null ? this.chinese : this.getName();
   }

   public String getDescription() {
      return this.description;
   }

   public Module.Category getCategory() {
      return this.category;
   }

   public BindSetting getBindSetting() {
      return this.bindSetting;
   }

   public boolean isOn() {
      return this.state;
   }

   public boolean isOff() {
      return !this.isOn();
   }

   public boolean isEnabled() {
      return this.state;
   }

   public void toggle() {
      if (this.state || this.isPlatformActivationAllowed()) {
         if (this.isOn()) {
            this.disable();
         } else {
            this.enable();
         }
      }
   }

   public void enable() {
      if (this.isPlatformActivationAllowed()) {
         if (!StreamerMode.isActive() || !(this instanceof CoordsHud) && !(this instanceof Punctuation)) {
            if (!this.state) {
               if (ClientSetting.INSTANCE != null && !nullCheck() && this.drawn.getValue() && ClientSetting.INSTANCE.toggle.getValue()) {
                  int id = ClientSetting.INSTANCE.onlyOne.getValue() ? -1 : this.hashCode();
                  String msg = "";
                  boolean noSync = false;
                  switch ((ClientSetting.Style)ClientSetting.INSTANCE.messageStyle.getValue()) {
                     case Mio:
                        msg = "§2[+] §f" + this.getDisplayName();
                        break;
                     case Nami:
                        msg = "§7[§dFlowerClient§7] §f" + this.getDisplayName() + " §7toggled §aon§7.";
                        noSync = true;
                        break;
                     case Debug:
                        msg = this.getCategory().name().toLowerCase() + "." + this.getDisplayName().toLowerCase() + ".§aenable";
                        break;
                     case Lowercase:
                        msg = this.getDisplayName().toLowerCase() + " §aenabled";
                        break;
                     case Melon:
                        msg = "§b" + this.getDisplayName() + " §aEnabled.";
                        break;
                     case Normal:
                        msg = "§f" + this.getDisplayName() + " §aEnabled";
                        break;
                     case Future:
                        msg = "§7" + this.getDisplayName() + " toggled §aon";
                        break;
                     case Chinese:
                        msg = this.getDisplayName() + " §a开启";
                        break;
                     case Moon:
                        msg = "§f[§b" + ClientSetting.INSTANCE.hackName.getValue() + "§f] [§3" + this.getDisplayName() + "§f] §7toggled §aon";
                        noSync = true;
                        break;
                     case Earth:
                        msg = "§l" + this.getDisplayName() + " §aenabled.";
                        noSync = true;
                        break;
                     case None:
                        msg = this.getDisplayName() + " enabled";
                  }

                  if (!msg.isEmpty()) {
                     if (noSync) {
                        CommandManager.sendChatMessageWidthIdNoSync(msg, id);
                     } else {
                        CommandManager.sendMessageId(msg, id);
                     }
                  }
               }

               if (!nullCheck() && NotificationHud.INSTANCE != null && NotificationHud.INSTANCE.isOn()) {
                  NotificationHud.send(this.getCategory().name(), this.getDisplayName() + " Enabled", NotificationHud.NotificationType.ENABLE);
               }

               this.state = true;

               try {
                  FlowerClient.EVENT_BUS.subscribe(this);
                  this.onToggle();
                  this.onEnable();
               } catch (Throwable t) {
                  this.state = false;

                  try {
                     FlowerClient.EVENT_BUS.unsubscribe(this);
                  } catch (Throwable error) {
                  }

                  this.handleLifecycleError("enable", t);
               }
            }
         } else {
            StreamerMode.INSTANCE.rememberBlocked(this);
         }
      }
   }

   public void disable() {
      if (this.state) {
         if (ClientSetting.INSTANCE != null && !nullCheck() && this.drawn.getValue() && ClientSetting.INSTANCE.toggle.getValue()) {
            int id = ClientSetting.INSTANCE.onlyOne.getValue() ? -1 : this.hashCode();
            String msg = "";
            boolean noSync = false;
            switch ((ClientSetting.Style)ClientSetting.INSTANCE.messageStyle.getValue()) {
               case Mio:
                  msg = "§4[-] §f" + this.getDisplayName();
                  break;
               case Nami:
                  msg = "§7[§dFlowerClient§7] §f" + this.getDisplayName() + " §7toggled §coff§7.";
                  noSync = true;
                  break;
               case Debug:
                  msg = this.getCategory().name().toLowerCase() + "." + this.getDisplayName().toLowerCase() + ".§cdisable";
                  break;
               case Lowercase:
                  msg = this.getDisplayName().toLowerCase() + " §cdisabled";
                  break;
               case Melon:
                  msg = "§b" + this.getDisplayName() + " §cDisabled.";
                  break;
               case Normal:
                  msg = "§f" + this.getDisplayName() + " §cDisabled";
                  break;
               case Future:
                  msg = "§7" + this.getDisplayName() + " toggled §coff";
                  break;
               case Chinese:
                  msg = this.getDisplayName() + " §c关闭";
                  break;
               case Moon:
                  msg = "§f[§b" + ClientSetting.INSTANCE.hackName.getValue() + "§f] [§3" + this.getDisplayName() + "§f] §7toggled §coff";
                  noSync = true;
                  break;
               case Earth:
                  msg = "§l" + this.getDisplayName() + " §cdisabled.";
                  noSync = true;
                  break;
               case None:
                  msg = this.getDisplayName() + " disabled";
            }

            if (!msg.isEmpty()) {
               if (noSync) {
                  CommandManager.sendChatMessageWidthIdNoSync(msg, id);
               } else {
                  CommandManager.sendMessageId(msg, id);
               }
            }
         }

         if (!nullCheck() && NotificationHud.INSTANCE != null && NotificationHud.INSTANCE.isOn()) {
            NotificationHud.send(this.getCategory().name(), this.getDisplayName() + " Disabled", NotificationHud.NotificationType.DISABLE);
         }

         this.state = false;

         try {
            FlowerClient.EVENT_BUS.unsubscribe(this);
            this.onToggle();
            this.onDisable();
         } catch (Throwable t) {
            try {
               FlowerClient.EVENT_BUS.unsubscribe(this);
            } catch (Throwable error) {
            }

            this.handleLifecycleError("disable", t);
         }
      }
   }

   public void sendMessage(String message) {
      CommandManager.sendMessage(message);
   }

   public void setState(boolean state) {
      if (state && !this.isPlatformActivationAllowed()) {
         if (this.state) {
            this.disable();
         }
      } else {
         if (this.state != state) {
            if (state) {
               this.enable();
            } else {
               this.disable();
            }
         }
      }
   }

   public boolean isPlatformActivationAllowed() {
      return PlatformCompat.canEnableModule(this.category.name(), this.getName());
   }

   public boolean setBind(String rkey) {
      if (rkey.equalsIgnoreCase("none")) {
         this.bindSetting.setValue(-1);
         return true;
      }

      int key;
      try {
         key = InputConstants.getKey("key.keyboard." + rkey.toLowerCase()).getValue();
      } catch (NumberFormatException error) {
         if (!nullCheck()) {
            this.sendMessage("§4Bad bind!");
         }

         return false;
      }

      if (rkey.equalsIgnoreCase("none")) {
         key = -1;
      }

      if (key == 0) {
         return false;
      }

      this.bindSetting.setValue(key);
      return true;
   }

   private void handleLifecycleError(String stage, Throwable throwable) {
      System.err.println("[FlowerClient/Module] " + this.getName() + " failed during " + stage + ": " + throwable);
      throwable.printStackTrace();
   }

   public void onDisable() {
   }

   public void onEnable() {
   }

   public void onToggle() {
   }

   public void onLogin() {
   }

   public void onLogout() {
   }

   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
   }

   public void onRender3D(PoseStack matrixStack) {
   }

   public void addSetting(Setting setting) {
      this.settings.add(setting);
   }

   public StringSetting add(StringSetting setting) {
      this.addSetting(setting);
      return setting;
   }

   public ColorSetting add(ColorSetting setting) {
      this.addSetting(setting);
      return setting;
   }

   public SliderSetting add(SliderSetting setting) {
      this.addSetting(setting);
      return setting;
   }

   public BooleanSetting add(BooleanSetting setting) {
      this.addSetting(setting);
      return setting;
   }

   public <T extends Enum<T>> EnumSetting<T> add(EnumSetting<T> setting) {
      this.addSetting(setting);
      return setting;
   }

   public BindSetting add(BindSetting setting) {
      this.addSetting(setting);
      return setting;
   }

   public List<Setting> getSettings() {
      return this.settings;
   }

   public static boolean nullCheck() {
      return mc == null || mc.player == null || mc.player.input == null || mc.level == null;
   }

   public static void sendSequencedPacket(PredictiveAction packetCreator) {
      if (mc.getConnection() != null && mc.level != null) {
         BlockStatePredictionHandler pendingUpdateManager = mc.level.getBlockStatePredictionHandler().startPredicting();

         try {
            int i = pendingUpdateManager.currentSequence();
            mc.getConnection().send(packetCreator.predict(i));
         } catch (Throwable error2) {
            if (pendingUpdateManager != null) {
               try {
                  pendingUpdateManager.close();
               } catch (Throwable error) {
                  error2.addSuppressed(error);
               }
            }

            throw error2;
         }

         pendingUpdateManager.close();
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "Module";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.drawn == setting) {
         return "drawn";
      } else {
         return this.bindSetting == setting ? "bindSetting" : null;
      }
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      return null;
   }

   public enum Category {
      Combat {
         @Override
         public String getIcon() {
            return "C";
         }
      },
      Misc {
         @Override
         public String getIcon() {
            return "M";
         }
      },
      Render {
         @Override
         public String getIcon() {
            return "R";
         }
      },
      Movement {
         @Override
         public String getIcon() {
            return "V";
         }
      },
      Player {
         @Override
         public String getIcon() {
            return "P";
         }
      },
      Exploit {
         @Override
         public String getIcon() {
            return "E";
         }
      },
      Client {
         @Override
         public String getIcon() {
            return "S";
         }
      },
      HUD {
         @Override
         public String getIcon() {
            return "H";
         }
      },
      Mace {
         @Override
         public String getIcon() {
            return "M";
         }
      },
      Spear {
         @Override
         public String getIcon() {
            return "S";
         }
      };

      public abstract String getIcon();
   }
}

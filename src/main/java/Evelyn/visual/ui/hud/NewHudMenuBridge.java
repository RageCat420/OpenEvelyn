package Evelyn.visual.ui.hud;

import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.visual.setting.Setting;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.setting.settings.ColorSetting;
import Evelyn.visual.setting.settings.DoubleSetting;
import Evelyn.visual.setting.settings.EnumSetting;
import Evelyn.visual.setting.settings.IntSetting;
import Evelyn.visual.setting.settings.StringSetting;
import Evelyn.visual.util.client.InputBind;
import java.awt.Color;

public final class NewHudMenuBridge extends Module {
   private final Evelyn.visual.module.Module hud;
   private BindSetting sharedBind;

   public NewHudMenuBridge(final Evelyn.visual.module.Module module2) {
      super(module2.name(), "Shared HUD module", Module.Category.Render);
      this.hud = module2;
      BindSetting bindSetting2 = super.getBindSetting();
      this.getSettings().remove(bindSetting2);
      this.sharedBind = new BindSetting("Bind", module2.keyBind()) {
         @Override
         public int getValue() {
            return module2.keyBind();
         }

         @Override
         public void setValue(int keyCode) {
            module2.setKeyBind(keyCode);
         }

         @Override
         public boolean isHoldEnable() {
            return module2.bind().action() == InputBind.BindAction.HOLD;
         }

         @Override
         public void setHoldEnable(boolean holdEnabled) {
            module2.setBind(new InputBind(module2.keyBind(), holdEnabled ? InputBind.BindAction.HOLD : InputBind.BindAction.TOGGLE, module2.bind().modifiers()));
         }
      };
      this.add(this.sharedBind);
      this.drawn.setValue(false);

      for (Setting setting : module2.settings()) {
         this.mirror(setting);
      }
   }

   @Override
   public String getDisplayName() {
      return this.hud.displayName();
   }

   @Override
   public boolean isOn() {
      return this.hud.isEnabled();
   }

   @Override
   public boolean isOff() {
      return !this.isOn();
   }

   @Override
   public boolean isEnabled() {
      return this.isOn();
   }

   @Override
   public void setState(boolean state2) {
      this.hud.setEnabled(state2);
   }

   @Override
   public void toggle() {
      this.setState(!this.isOn());
   }

   @Override
   public void enable() {
      this.setState(true);
   }

   @Override
   public void disable() {
      this.setState(false);
   }

   @Override
   public BindSetting getBindSetting() {
      return this.sharedBind == null ? super.getBindSetting() : this.sharedBind;
   }

   private void mirror(Setting<?> setting) {
      String text = setting.name();
      if (setting instanceof BooleanSetting booleanSetting) {
         this.add(new Evelyn.client.mod.modules.settings.impl.BooleanSetting(text, booleanSetting.get(), setting::visible) {
            @Override
            public boolean getValue() {
               return booleanSetting.get();
            }

            @Override
            public void setValue(boolean enabled) {
               booleanSetting.set(enabled);
            }

            @Override
            public void setValueWithoutTask(boolean enabled) {
               booleanSetting.set(enabled);
            }
         });
      } else if (setting instanceof IntSetting intSetting) {
         this.add(new SliderSetting(text, intSetting.get().intValue(), intSetting.min(), intSetting.max(), intSetting.step(), setting::visible) {
            @Override
            public double getValue() {
               return intSetting.get().intValue();
            }

            @Override
            public float getValueFloat() {
               return intSetting.get().intValue();
            }

            @Override
            public int getValueInt() {
               return intSetting.get();
            }

            @Override
            public void setValue(double value) {
               intSetting.set((int)Math.round(value));
            }
         });
      } else if (setting instanceof DoubleSetting doubleSetting) {
         this.add(new SliderSetting(text, doubleSetting.get(), doubleSetting.min(), doubleSetting.max(), doubleSetting.step(), setting::visible) {
            @Override
            public double getValue() {
               return doubleSetting.get();
            }

            @Override
            public float getValueFloat() {
               return doubleSetting.get().floatValue();
            }

            @Override
            public int getValueInt() {
               return doubleSetting.get().intValue();
            }

            @Override
            public void setValue(double value) {
               doubleSetting.set(value);
            }
         });
      } else if (setting instanceof EnumSetting enumSetting) {
         this.add(new Evelyn.client.mod.modules.settings.impl.EnumSetting(text, (Enum)enumSetting.get(), setting::visible) {
            @Override
            public Enum getValue() {
               return (Enum)enumSetting.get();
            }

            @Override
            public void setValue(Enum enum2) {
               enumSetting.set(enum2);
            }

            @Override
            public void increaseEnum() {
               enumSetting.cycle(1);
            }
         });
      } else if (setting instanceof ColorSetting colorSetting) {
         this.add((new Evelyn.client.mod.modules.settings.impl.ColorSetting(text, colorSetting.get(), setting::visible) {
            @Override
            public Color getValue() {
               return colorSetting.get();
            }

            @Override
            public void setValue(Color color) {
               colorSetting.set(color);
            }

            @Override
            public void setValue(int argb) {
               colorSetting.set(new Color(argb, true));
            }
         }).allowClientColor(false));
      } else if (setting instanceof StringSetting stringSetting) {
         this.add(new Evelyn.client.mod.modules.settings.impl.StringSetting(text, stringSetting.get(), setting::visible) {
            @Override
            public String getValue() {
               return stringSetting.get();
            }

            @Override
            public void setValue(String text) {
               stringSetting.set(text);
            }
         });
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "NewHudMenuBridge";
   }

   @Override
   public String flowerConfigSettingFieldId(Evelyn.client.mod.modules.settings.Setting setting) {
      return this.sharedBind == setting ? "sharedBind" : super.flowerConfigSettingFieldId(setting);
   }
}

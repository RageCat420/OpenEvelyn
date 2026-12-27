package Evelyn.visual.module;

import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import Evelyn.visual.setting.Setting;
import Evelyn.visual.setting.settings.DoubleSetting;
import Evelyn.visual.setting.settings.KeybindSetting;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;

final class FlowerSettings {
   static List<Setting<?>> wrap(Evelyn.client.mod.modules.Module module) {
      ArrayList list2 = new ArrayList();
      Set set2 = Collections.newSetFromMap(new IdentityHashMap());
      List list = module.getSettings()
         .stream()
         .filter(streamSetting -> streamSetting instanceof BooleanSetting parentedSetting && parentedSetting.hasParent())
         .map(mappedSetting -> (BooleanSetting)mappedSetting)
         .toList();

      for (Evelyn.client.mod.modules.settings.Setting setting2 : module.getSettings()) {
         if (setting2 != module.getBindSetting() && setting2 != module.drawn && set2.add(setting2)) {
            String text = FlowerConfigKeys.settingKey(module, setting2);
            BooleanSupplier booleanSupplier = () -> visibleInNewUi(setting2, list);
            if (setting2 instanceof ColorSetting colorSetting) {
               list2.add((new Evelyn.visual.setting.settings.BooleanSetting(text + " Sync", colorSetting.sync) {
                  public Boolean get() {
                     return colorSetting.sync;
                  }

                  public void set(Boolean boolean2) {
                     colorSetting.setSync(boolean2);
                  }
               }).visibleWhen(booleanSupplier));
            }

            if (setting2 instanceof ColorSetting colorSetting2 && colorSetting2.injectBoolean) {
               list2.add((new Evelyn.visual.setting.settings.BooleanSetting(text + " Enabled", colorSetting2.booleanValue) {
                  public Boolean get() {
                     return colorSetting2.booleanValue;
                  }

                  public void set(Boolean boolean2) {
                     colorSetting2.booleanValue = boolean2;
                  }
               }).visibleWhen(booleanSupplier));
            }

            Setting setting3 = wrap(setting2, text);
            if (setting3 != null) {
               list2.add(setting3.visibleWhen(booleanSupplier).displayAs(setting2.getName()));
            }
         }
      }

      return list2;
   }

   private static Setting<?> wrap(Evelyn.client.mod.modules.settings.Setting setting2, String text) {
      if (setting2 instanceof BooleanSetting booleanSetting) {
         return new Evelyn.visual.setting.settings.BooleanSetting(text, booleanSetting.getValue()) {
            public Boolean get() {
               return booleanSetting.getValue();
            }

            public void set(Boolean boolean2) {
               booleanSetting.setValue(boolean2);
            }
         };
      } else if (setting2 instanceof SliderSetting sliderSetting) {
         return new DoubleSetting(text, sliderSetting.getValue(), sliderSetting.getMin(), sliderSetting.getMax(), sliderSetting.getIncrement()) {
            public Double get() {
               return sliderSetting.getValue();
            }

            @Override
            public void set(Double double2) {
               if (double2 != null && Double.isFinite(double2)) {
                  double increment = sliderSetting.getIncrement();
                  double snappedValue = increment > 0.0 ? Math.round(double2 / increment) * increment : double2;
                  sliderSetting.setValue(Math.max(sliderSetting.getMin(), Math.min(sliderSetting.getMax(), snappedValue)));
               }
            }
         };
      } else if (setting2 instanceof EnumSetting enumSetting) {
         return new Evelyn.visual.setting.settings.EnumSetting(text, enumSetting.getValue()) {
            public Enum get() {
               return enumSetting.getValue();
            }

            @Override
            public void set(Object enumValue) {
               enumSetting.setValue((Enum)enumValue);
            }
         };
      } else if (setting2 instanceof ColorSetting colorSetting) {
         return new Evelyn.visual.setting.settings.ColorSetting(text, colorSetting.getValue(), true) {
            public Color get() {
               return colorSetting.getValue();
            }

            @Override
            public void set(Color color) {
               if (color != null) {
                  colorSetting.setValue(color);
               }
            }
         };
      } else if (setting2 instanceof StringSetting stringSetting) {
         return new Evelyn.visual.setting.settings.StringSetting(text, stringSetting.getValue()) {
            public String get() {
               return stringSetting.getValue();
            }

            public void set(String text) {
               stringSetting.setValue(text);
            }
         };
      } else {
         return setting2 instanceof BindSetting bindSetting2 ? new KeybindSetting(text, bindSetting2.getValue()) {
            public Integer get() {
               return bindSetting2.getValue();
            }

            public void set(Integer integer) {
               if (integer != null) {
                  bindSetting2.setValue(integer);
               }
            }
         } : null;
      }
   }

   private static boolean visibleInNewUi(Evelyn.client.mod.modules.settings.Setting setting, List<BooleanSetting> list) {
      boolean[] array = new boolean[list.size()];

      for (int index = 0; index < array.length; index++) {
         array[index] = ((BooleanSetting)list.get(index)).isOpen();
         ((BooleanSetting)list.get(index)).setOpen(true);
      }

      try {
         return setting.isVisible();
      } finally {
         for (int index2 = 0; index2 < array.length; index2++) {
            ((BooleanSetting)list.get(index2)).setOpen(array[index2]);
         }
      }
   }
}

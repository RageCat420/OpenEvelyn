package Evelyn.client.core.impl;

import Evelyn.client.FlowerClient;
import Evelyn.client.core.ConfigReaders;
import Evelyn.client.core.Manager;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import Evelyn.visual.module.FlowerConfigKeys;
import Evelyn.visual.ui.hud.NewHudMenuBridge;
import com.google.common.base.Splitter;
import java.awt.Color;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Hashtable;
import java.util.Iterator;
import java.util.regex.Pattern;
import org.apache.commons.io.IOUtils;

public class ConfigManager extends Manager {
   public static File options;
   private final Hashtable<String, String> settings = new Hashtable<>();

   public ConfigManager() {
      this.read();
   }

   public void set(String text, String text2) {
      this.settings.put(text, text2);
   }

   public void set(String text, int newValue) {
      this.settings.put(text, String.valueOf(newValue));
   }

   public void set(String text, float newValue) {
      this.settings.put(text, String.valueOf(newValue));
   }

   public void set(String text, double newValue) {
      this.settings.put(text, String.valueOf(newValue));
   }

   public void set(String text, boolean newValue) {
      this.settings.put(text, String.valueOf(newValue));
   }

   public void load() {
      for (Module module : FlowerClient.MODULE.getModules()) {
         if (module instanceof NewHudMenuBridge) {
            continue;
         }

         try {
            for (Setting setting : module.getSettings()) {
               String text = FlowerConfigKeys.moduleKey(module) + "_" + FlowerConfigKeys.settingKey(module, setting);
               this.loadSettingWithBinds(text, setting);
            }
         } catch (Throwable error) {
            System.err.println("[FlowerClient/Config] Skipping broken settings for " + FlowerConfigKeys.moduleKey(module) + ": " + error.getMessage());
         }

         this.safeSetModuleState(module, this.getBoolean(FlowerConfigKeys.moduleKey(module) + "_state", module.getCategory() == Module.Category.HUD));
         this.safeLoadHud(module);
      }
   }

   private void forceSetAlignMode(HudElement hudElement, HudElement.AlignMode alignMode) {
      hudElement.setAlignMode(alignMode);
   }

   private void forceSetAnchorX(HudElement hudElement, int anchorX) {
      try {
         if (hudElement.getAlignMode() == HudElement.AlignMode.RIGHT) {
            hudElement.setRightAnchorX(anchorX);
         } else {
            hudElement.setElementX(anchorX);
         }
      } catch (Exception error) {
         hudElement.setElementX(anchorX);
      }
   }

   public void save() {
      PrintWriter writer = null;
      try {
         writer = new PrintWriter(new OutputStreamWriter(new FileOutputStream(options), StandardCharsets.UTF_8));
         for (Module module : FlowerClient.MODULE.getModules()) {
            if (module instanceof NewHudMenuBridge) {
               continue;
            }

            for (Setting setting : module.getSettings()) {
               String text = FlowerConfigKeys.moduleKey(module) + "_" + FlowerConfigKeys.settingKey(module, setting);
               this.writeSetting(writer, text, setting);
            }

            writer.println(FlowerConfigKeys.moduleKey(module) + "_state:" + module.isOn());
            if (module instanceof HudElement hudElement) {
               int anchorX = this.getInternalAnchorX(hudElement);
               writer.println(FlowerConfigKeys.moduleKey(module) + "_hudAnchor:" + anchorX);
               writer.println(FlowerConfigKeys.moduleKey(module) + "_hudY:" + hudElement.getElementY());
               writer.println(FlowerConfigKeys.moduleKey(module) + "_hudAlign:" + hudElement.getAlignMode().name());
            }
         }
      } catch (Exception error) {
         error.printStackTrace();
         System.out.println("[Alien] Failed to save settings");
      } finally {
         IOUtils.closeQuietly(writer);
      }
   }

   private int getInternalAnchorX(HudElement hudElement) {
      try {
         return hudElement.getAlignMode() == HudElement.AlignMode.RIGHT ? hudElement.getRightAnchorX() : hudElement.getElementX();
      } catch (Exception error) {
         return hudElement.getElementX();
      }
   }

   public void saveBinds() {
      this.saveToFile(options, true, false);
   }

   public void saveModules() {
      this.saveToFile(options, false, true);
   }

   public void loadBinds() {
      for (Module module : FlowerClient.MODULE.getModules()) {
         if (module instanceof NewHudMenuBridge) {
            continue;
         }

         for (Setting setting : module.getSettings()) {
            if (setting instanceof BindSetting bind) {
               String text = FlowerConfigKeys.moduleKey(module) + "_" + FlowerConfigKeys.settingKey(module, setting);
               bind.setValue(this.getInt(text, bind.getDefaultValue()));
               bind.setHoldEnable(this.getBoolean(text + "_hold"));
            }
         }
      }
   }

   public void loadModules() {
      for (Module module : FlowerClient.MODULE.getModules()) {
         if (module instanceof NewHudMenuBridge) {
            continue;
         }

         try {
            for (Setting setting : module.getSettings()) {
               if (!(setting instanceof BindSetting)) {
                  String text = FlowerConfigKeys.moduleKey(module) + "_" + FlowerConfigKeys.settingKey(module, setting);
                  this.loadSingleSetting(text, setting);
               }
            }
         } catch (Throwable error) {
            System.err.println("[FlowerClient/Config] Skipping broken module settings for " + FlowerConfigKeys.moduleKey(module) + ": " + error.getMessage());
         }

         this.safeSetModuleState(module, this.getBoolean(FlowerConfigKeys.moduleKey(module) + "_state", module.getCategory() == Module.Category.HUD));
         this.safeLoadHud(module);
      }
   }

   private void saveToFile(File file, boolean saveBinds, boolean saveModules) {
      PrintWriter writer = null;
      try {
         writer = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8));
         for (Module module : FlowerClient.MODULE.getModules()) {
            if (module instanceof NewHudMenuBridge) {
               continue;
            }

            for (Setting setting : module.getSettings()) {
               String text = FlowerConfigKeys.moduleKey(module) + "_" + FlowerConfigKeys.settingKey(module, setting);
               if (saveBinds) {
                  if (setting instanceof BindSetting bind) {
                     writer.println(text + ":" + bind.getValue());
                     writer.println(text + "_hold:" + bind.isHoldEnable());
                  }
                  continue;
               }

               if (!saveModules || setting instanceof BindSetting) {
                  continue;
               }
               this.writeSetting(writer, text, setting);
            }

            if (!saveModules) {
               continue;
            }

            writer.println(FlowerConfigKeys.moduleKey(module) + "_state:" + module.isOn());
            if (module instanceof HudElement hudElement) {
               int anchorX = this.getInternalAnchorX(hudElement);
               writer.println(FlowerConfigKeys.moduleKey(module) + "_hudAnchor:" + anchorX);
               writer.println(FlowerConfigKeys.moduleKey(module) + "_hudY:" + hudElement.getElementY());
               writer.println(FlowerConfigKeys.moduleKey(module) + "_hudAlign:" + hudElement.getAlignMode().name());
            }
         }
      } catch (Exception error) {
         error.printStackTrace();
         System.out.println("[Alien] Failed to save settings");
      } finally {
         IOUtils.closeQuietly(writer);
      }
   }

   private void writeSetting(PrintWriter writer, String text, Setting setting) {
      if (setting instanceof BooleanSetting booleanSetting) {
         writer.println(text + ":" + booleanSetting.getValue());
      } else if (setting instanceof SliderSetting sliderSetting) {
         writer.println(text + ":" + sliderSetting.getValue());
      } else if (setting instanceof BindSetting bindSetting) {
         writer.println(text + ":" + bindSetting.getValue());
         writer.println(text + "_hold:" + bindSetting.isHoldEnable());
      } else if (setting instanceof EnumSetting enumSetting) {
         writer.println(text + ":" + enumSetting.getValue().name());
      } else if (setting instanceof ColorSetting colorSetting) {
         writer.println(text + ":" + colorSetting.getValue().getRGB());
         writer.println(text + "Sync:" + colorSetting.sync);
         if (colorSetting.injectBoolean) {
            writer.println(text + "Boolean:" + colorSetting.booleanValue);
         }
      } else if (setting instanceof StringSetting stringSetting) {
         writer.println(text + ":" + stringSetting.getValue());
      }
   }

   private void loadSingleSetting(String text, Setting setting) {
      if (setting instanceof BooleanSetting booleanSetting) {
         booleanSetting.setValueWithoutTask(this.getBoolean(text, booleanSetting.getDefaultValue()));
      } else if (setting instanceof SliderSetting sliderSetting) {
         sliderSetting.setValueUnclamped(this.getFloat(text, (float)sliderSetting.getDefaultValue()));
      } else if (setting instanceof EnumSetting enumSetting) {
         enumSetting.loadSetting(this.getString(text));
      } else if (setting instanceof ColorSetting colorSetting) {
         colorSetting.setValue(new Color(this.getInt(text, colorSetting.getDefaultValue().getRGB()), true));
         colorSetting.setSync(this.getBoolean(text + "Sync", colorSetting.getDefaultSync()));
         if (colorSetting.injectBoolean) {
            colorSetting.booleanValue = this.getBoolean(text + "Boolean", colorSetting.getDefaultBooleanValue());
         }
      } else if (setting instanceof StringSetting stringSetting) {
         stringSetting.setValue(this.getString(text, stringSetting.getDefaultValue()));
      }
   }

   private void loadSettingWithBinds(String text, Setting setting) {
      if (setting instanceof BindSetting bindSetting) {
         bindSetting.setValue(this.getInt(text, bindSetting.getDefaultValue()));
         bindSetting.setHoldEnable(this.getBoolean(text + "_hold"));
         return;
      }

      this.loadSingleSetting(text, setting);
   }

   private void safeSetModuleState(Module module, boolean flag) {
      try {
         module.setState(flag);
      } catch (Throwable error2) {
         System.err.println("[FlowerClient/Config] Failed to apply state for " + FlowerConfigKeys.moduleKey(module) + ": " + error2.getMessage());

         try {
            if (module.isOn()) {
               module.disable();
            }
         } catch (Throwable error) {
         }
      }
   }

   private void safeLoadHud(Module module) {
      if (module instanceof HudElement hudElement) {
         try {
            String text = FlowerConfigKeys.moduleKey(module) + "_hudAlign";
            String text3 = FlowerConfigKeys.moduleKey(module) + "_hudAnchor";
            String text4 = FlowerConfigKeys.moduleKey(module) + "_hudY";
            String text2 = this.getString(text);
            if (text2 != null) {
               try {
                  this.forceSetAlignMode(hudElement, HudElement.AlignMode.valueOf(text2));
               } catch (IllegalArgumentException error) {
               }
            }

            if (this.getString(text3) != null) {
               this.forceSetAnchorX(hudElement, this.getInt(text3, 0));
            }

            if (this.getString(text4) != null) {
               hudElement.setElementY(this.getInt(text4, 0));
            }
         } catch (Throwable error2) {
            System.err.println("[FlowerClient/Config] Skipping broken HUD placement for " + FlowerConfigKeys.moduleKey(module) + ": " + error2.getMessage());
         }
      }
   }

   public void read() {
      Splitter splitter = Splitter.on(':');

      try {
         if (!options.exists()) {
            return;
         }

         for (String text : ConfigReaders.readLines(new FileInputStream(options), StandardCharsets.UTF_8)) {
            try {
               Iterator<String> iterator = splitter.limit(2).split(text).iterator();
               this.settings.put(iterator.next(), iterator.next());
            } catch (Exception error) {
               System.out.println("Skipping bad option: " + text);
            }
         }
      } catch (Exception error) {
         error.printStackTrace();
         System.out.println("[Lyrae] Failed to load settings");
      }
   }

   public int getInt(String text2, int defaultValue) {
      String text = this.settings.get(text2);
      return text != null && this.isInteger(text) ? Integer.parseInt(text) : defaultValue;
   }

   public float getFloat(String text, float defaultValue) {
      String text2 = this.settings.get(text);
      return text2 != null && this.isFloat(text2) ? Float.parseFloat(text2) : defaultValue;
   }

   public boolean getBoolean(String text2) {
      String text = this.settings.get(text2);
      return Boolean.parseBoolean(text);
   }

   public boolean getBoolean(String text2, boolean defaultValue) {
      if (this.settings.get(text2) != null) {
         String text = this.settings.get(text2);
         return Boolean.parseBoolean(text);
      } else {
         return defaultValue;
      }
   }

   public String getString(String text) {
      return this.settings.get(text);
   }

   public String getString(String text, String text2) {
      return this.settings.get(text) == null ? text2 : this.settings.get(text);
   }

   public boolean isInteger(String text) {
      Pattern pattern = Pattern.compile("^[-+]?[\\d]*$");
      return pattern.matcher(text).matches();
   }

   public boolean isFloat(String text2) {
      String text = "^[-+]?[0-9]*\\.?[0-9]+([eE][-+]?[0-9]+)?$";
      return text2.matches(text);
   }



   
   static {
      options = getFile("options.txt");
   }
}

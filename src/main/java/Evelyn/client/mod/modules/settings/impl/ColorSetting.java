package Evelyn.client.mod.modules.settings.impl;

import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.mod.modules.impl.client.Colors;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.visual.ui.UiTheme;
import java.awt.Color;
import java.util.function.BooleanSupplier;

public class ColorSetting extends Setting {
   public static final Timer timer = new Timer();
   public static final float effectSpeed = 4.0F;
   private final Color defaultValue;
   public boolean sync = false;
   public boolean injectBoolean = false;
   public boolean booleanValue = false;
   private Color value;
   private boolean defaultSync = false;
   private boolean defaultBooleanValue = false;
   private boolean allowClientColor = true;

   public ColorSetting(String name) {
      this(name, new Color(255, 255, 255));
      this.defaultSync = true;
   }

   public ColorSetting(String name, BooleanSupplier visibilityIn) {
      super(name, visibilityIn);
      this.value = new Color(255, 255, 255);
      this.defaultValue = this.value;
      this.defaultSync = true;
   }

   public ColorSetting(String name, Color defaultValue) {
      super(name);
      this.value = defaultValue;
      this.defaultValue = defaultValue;
   }

   public ColorSetting(String name, Color defaultValue, BooleanSupplier visibilityIn) {
      super(name, visibilityIn);
      this.value = defaultValue;
      this.defaultValue = defaultValue;
   }

   public ColorSetting(String name, int defaultValue) {
      this(name, new Color(defaultValue, true));
   }

   public ColorSetting(String name, int defaultValue, BooleanSupplier visibilityIn) {
      this(name, new Color(defaultValue, true), visibilityIn);
   }

   public Color getValue() {
      if (this.sync) {
         if (this.allowClientColor) {
            Color preColor = Colors.INSTANCE != null ? Colors.INSTANCE.clientColor.getValue() : new Color(UiTheme.accent());
            this.setValue(new Color(preColor.getRed(), preColor.getGreen(), preColor.getBlue(), this.value.getAlpha()));
         } else {
            float[] HSB = Color.RGBtoHSB(this.value.getRed(), this.value.getGreen(), this.value.getBlue(), null);
            Color preColor = Color.getHSBColor(
               (float)timer.getMs()
                  * 0.36F
                  * 4.0F
                  / 20.0F
                  % 361.0F
                  / 360.0F,
               HSB[1],
               HSB[2]
            );
            this.setValue(new Color(preColor.getRed(), preColor.getGreen(), preColor.getBlue(), this.value.getAlpha()));
         }
      }

      return this.value;
   }

   public void setValue(Color newColor) {
      this.value = newColor;
   }

   public void setValue(int argb) {
      this.value = new Color(argb, true);
   }

   public void setSync(boolean sync) {
      this.sync = sync;
   }

   public ColorSetting injectBoolean(boolean defaultState) {
      this.injectBoolean = true;
      this.defaultBooleanValue = defaultState;
      this.booleanValue = defaultState;
      return this;
   }

   public ColorSetting allowClientColor(boolean allowed) {
      this.allowClientColor = allowed;
      return this;
   }

   public Color getDefaultValue() {
      return this.defaultValue;
   }

   public boolean getDefaultBooleanValue() {
      return this.defaultBooleanValue;
   }

   public boolean getDefaultSync() {
      return this.defaultSync;
   }
}

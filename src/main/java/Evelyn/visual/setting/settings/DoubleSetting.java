package Evelyn.visual.setting.settings;

import Evelyn.visual.setting.Setting;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class DoubleSetting extends Setting<Double> {
   private final double min;
   private final double max;
   private final double step;

   public DoubleSetting(String text, double var2, double var4, double var6, double var8) {
      super(text, var2);
      this.min = var4;
      this.max = var6;
      this.step = var8 <= 0.0 ? 0.01 : var8;
   }

   public void set(Double double2) {
      if (double2 != null && Double.isFinite(double2)) {
         super.set(this.clamp(double2));
      }
   }

   public double min() {
      return this.min;
   }

   public double max() {
      return this.max;
   }

   public double step() {
      return this.step;
   }

   public float fraction() {
      return this.max == this.min ? 0.0F : (float)((this.get() - this.min) / (this.max - this.min));
   }

   private double clamp(double var1) {
      return Math.max(this.min, Math.min(this.max, var1));
   }

   @Override
   public JsonElement toJson() {
      return new JsonPrimitive(this.get());
   }

   @Override
   public void fromJson(JsonElement json) {
      if (json != null && json.isJsonPrimitive() && json.getAsJsonPrimitive().isNumber()) {
         double var2 = json.getAsDouble();
         if (Double.isFinite(var2)) {
            this.set(var2);
         }
      }
   }
}

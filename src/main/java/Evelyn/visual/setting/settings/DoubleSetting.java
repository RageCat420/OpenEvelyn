package Evelyn.visual.setting.settings;

import Evelyn.visual.setting.Setting;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class DoubleSetting extends Setting<Double> {
   private final double min;
   private final double max;
   private final double step;

   public DoubleSetting(String text, double defaultValue, double min2, double max2, double stepSize) {
      super(text, defaultValue);
      this.min = min2;
      this.max = max2;
      this.step = stepSize <= 0.0 ? 0.01 : stepSize;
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

   private double clamp(double rawValue) {
      return Math.max(this.min, Math.min(this.max, rawValue));
   }

   @Override
   public JsonElement toJson() {
      return new JsonPrimitive(this.get());
   }

   @Override
   public void fromJson(JsonElement json) {
      if (json != null && json.isJsonPrimitive() && json.getAsJsonPrimitive().isNumber()) {
         double asDouble = json.getAsDouble();
         if (Double.isFinite(asDouble)) {
            this.set(asDouble);
         }
      }
   }
}

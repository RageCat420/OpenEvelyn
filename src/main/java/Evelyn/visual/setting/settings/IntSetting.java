package Evelyn.visual.setting.settings;

import Evelyn.visual.setting.Setting;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class IntSetting extends Setting<Integer> {
   private final int min;
   private final int max;
   private final int step;

   public IntSetting(String text, int defaultValue, int x, int y, int stepSize) {
      super(text, defaultValue);
      this.min = x;
      this.max = y;
      this.step = Math.max(1, stepSize);
   }

   public void set(Integer integer) {
      super.set(this.clamp(integer));
   }

   public int min() {
      return this.min;
   }

   public int max() {
      return this.max;
   }

   public int step() {
      return this.step;
   }

   public float fraction() {
      return this.max == this.min ? 0.0F : (float)(this.get() - this.min) / (this.max - this.min);
   }

   private int clamp(int rawValue) {
      return Math.max(this.min, Math.min(this.max, rawValue));
   }

   @Override
   public JsonElement toJson() {
      return new JsonPrimitive(this.get());
   }

   @Override
   public void fromJson(JsonElement json) {
      if (json != null && json.isJsonPrimitive()) {
         this.set(json.getAsInt());
      }
   }
}

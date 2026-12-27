package Evelyn.visual.setting.settings;

import Evelyn.visual.setting.Setting;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class IntSetting extends Setting<Integer> {
   private final int min;
   private final int max;
   private final int step;

   public IntSetting(String text, int var2, int var3, int var4, int var5) {
      super(text, var2);
      this.min = var3;
      this.max = var4;
      this.step = Math.max(1, var5);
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

   private int clamp(int var1) {
      return Math.max(this.min, Math.min(this.max, var1));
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

package Evelyn.visual.setting.settings;

import Evelyn.visual.setting.Setting;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class KeybindSetting extends Setting<Integer> {
   public static final int NONE = -1;

   public KeybindSetting(String text, int color) {
      super(text, color);
   }

   public boolean isBound() {
      return this.get() != -1;
   }

   public boolean matches(int keyCode) {
      return this.isBound() && this.get() == keyCode;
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

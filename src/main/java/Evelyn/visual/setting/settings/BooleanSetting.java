package Evelyn.visual.setting.settings;

import Evelyn.visual.setting.Setting;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class BooleanSetting extends Setting<Boolean> {
   public BooleanSetting(String text, boolean defaultValue) {
      super(text, defaultValue);
   }

   public void toggle() {
      this.set(!this.get());
   }

   @Override
   public JsonElement toJson() {
      return new JsonPrimitive(this.get());
   }

   @Override
   public void fromJson(JsonElement json) {
      if (json != null && json.isJsonPrimitive()) {
         this.set(json.getAsBoolean());
      }
   }
}

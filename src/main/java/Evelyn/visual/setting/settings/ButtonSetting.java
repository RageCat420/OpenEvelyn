package Evelyn.visual.setting.settings;

import Evelyn.visual.setting.Setting;
import com.google.gson.JsonElement;

public class ButtonSetting extends Setting<Runnable> {
   public ButtonSetting(String text, Runnable action) {
      super(text, action);
   }

   public void press() {
      Runnable action = this.get();
      if (action != null) {
         action.run();
      }
   }

   @Override
   public JsonElement toJson() {
      return null;
   }

   @Override
   public void fromJson(JsonElement json) {
   }
}

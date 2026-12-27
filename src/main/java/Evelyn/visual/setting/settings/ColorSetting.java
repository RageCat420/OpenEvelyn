package Evelyn.visual.setting.settings;

import Evelyn.visual.setting.Setting;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.awt.Color;
import java.util.Locale;

public class ColorSetting extends Setting<Color> {
   private final boolean allowAlpha;

   public ColorSetting(String text, Color color, boolean var3) {
      super(text, var3 ? color : opaque(color));
      this.allowAlpha = var3;
   }

   public ColorSetting(String text, Color color) {
      this(text, color, true);
   }

   public boolean allowAlpha() {
      return this.allowAlpha;
   }

   public void set(Color color) {
      super.set(this.allowAlpha ? color : opaque(color));
   }

   public int argb() {
      return this.get().getRGB();
   }

   public String hex() {
      return this.allowAlpha ? String.format(Locale.ROOT, "#%08X", this.get().getRGB()) : String.format(Locale.ROOT, "#%06X", this.get().getRGB() & 16777215);
   }

   public Color parseHex(String text) {
      if (text == null) {
         return null;
      }

      String text2 = text.trim();
      if (text2.startsWith("#")) {
         text2 = text2.substring(1);
      }

      if (text2.length() == 6 || this.allowAlpha && text2.length() == 8) {
         try {
            long var3 = Long.parseLong(text2, 16);
            return text2.length() == 8 ? new Color((int)var3, true) : new Color((int)var3 | 0xFF000000, true);
         } catch (NumberFormatException error) {
            return null;
         }
      } else {
         return null;
      }
   }

   private static Color opaque(Color color) {
      return new Color(color.getRed(), color.getGreen(), color.getBlue(), 255);
   }

   @Override
   public JsonElement toJson() {
      return new JsonPrimitive(this.get().getRGB());
   }

   @Override
   public void fromJson(JsonElement json) {
      if (json != null && json.isJsonPrimitive()) {
         this.set(new Color(json.getAsInt(), true));
      }
   }
}

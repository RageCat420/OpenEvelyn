package Evelyn.visual.setting.settings;

import Evelyn.visual.i18n.LocalizedText;
import Evelyn.visual.i18n.TranslationKey;
import Evelyn.visual.setting.Setting;
import Evelyn.visual.util.StringUtil;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

public class EnumSetting<E extends Enum<E>> extends Setting<E> {
   private final E[] values;
   private final Map<E, TranslationKey> valueTitles;

   public EnumSetting(String text, E defaultValue) {
      super(text, (E)defaultValue);
      this.values = (E[])defaultValue.getDeclaringClass().getEnumConstants();
      this.valueTitles = new EnumMap<>(defaultValue.getDeclaringClass());
   }

   @Override
   public void bindTitle(TranslationKey translationKey) {
      super.bindTitle(translationKey);
      this.valueTitles.clear();

      for (Enum enum2 : this.values) {
         this.valueTitles.put((E)enum2, translationKey.child(StringUtil.slug(enum2.name()), prettify(enum2)));
      }
   }

   public void cycle(int delta) {
      int count = Math.floorMod(this.get().ordinal() + delta, this.values.length);
      this.set(this.values[count]);
   }

   public E[] values() {
      return this.values;
   }

   public boolean is(E mode) {
      return this.get() == mode;
   }

   public String displayValue() {
      TranslationKey translationKey = this.valueTitles.get(this.get());
      return LocalizedText.value(translationKey, prettify(this.get()));
   }

   private static String prettify(Enum<?> enum2) {
      String text = enum2.name();
      return text.charAt(0) + text.substring(1).toLowerCase(Locale.ROOT);
   }

   @Override
   public JsonElement toJson() {
      return new JsonPrimitive(this.get().name());
   }

   @Override
   public void fromJson(JsonElement json) {
      if (json != null && json.isJsonPrimitive()) {
         String text = json.getAsString();

         for (Enum enum2 : this.values) {
            if (enum2.name().equals(text)) {
               this.set((E)enum2);
               return;
            }
         }
      }
   }
}

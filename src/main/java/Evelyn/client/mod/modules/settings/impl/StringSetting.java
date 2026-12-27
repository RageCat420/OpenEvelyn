package Evelyn.client.mod.modules.settings.impl;

import Evelyn.client.mod.modules.settings.Setting;
import java.util.function.BooleanSupplier;

public class StringSetting extends Setting {
   private final String defaultValue;
   private String value;

   public StringSetting(String name, String initialValue) {
      super(name);
      this.value = initialValue;
      this.defaultValue = initialValue;
   }

   public StringSetting(String name, String initialValue, BooleanSupplier visibilityIn) {
      super(name, visibilityIn);
      this.value = initialValue;
      this.defaultValue = initialValue;
   }

   public String getValue() {
      return this.value;
   }

   public void setValue(String text) {
      this.value = text;
   }

   public String getDefaultValue() {
      return this.defaultValue;
   }
}

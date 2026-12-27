package Evelyn.client.mod.modules.settings.impl;

import Evelyn.client.mod.modules.settings.EnumConverter;
import Evelyn.client.mod.modules.settings.Setting;
import java.util.function.BooleanSupplier;

public class EnumSetting<T extends Enum<T>> extends Setting {
   private final T defaultValue;
   private T value;
   private Runnable task = null;
   private boolean injectTask = false;

   public EnumSetting(String name, T defaultValue) {
      super(name);
      this.value = defaultValue;
      this.defaultValue = defaultValue;
   }

   public EnumSetting(String name, T defaultValue, BooleanSupplier visibilityIn) {
      super(name, visibilityIn);
      this.value = defaultValue;
      this.defaultValue = defaultValue;
   }

   public void loadSetting(String enumString) {
      EnumConverter converter = new EnumConverter();
      if (enumString == null) {
         this.value = this.defaultValue;
      } else {
         Enum<?> enumValue = converter.get(this.defaultValue, enumString);
         if (enumValue != null) {
            this.value = (T)enumValue;
         } else {
            this.value = this.defaultValue;
         }
      }
   }

   public void increaseEnum() {
      this.value = (T)EnumConverter.increaseEnum(this.value);
      if (this.injectTask) {
         this.task.run();
      }
   }

   public void resetValue() {
      this.value = this.defaultValue;
   }

   public T getValue() {
      return this.value;
   }

   public void setValue(T newValue) {
      this.value = newValue;
   }

   public void setEnumValue(String enumName) {
      for (T e : this.value.getDeclaringClass().getEnumConstants()) {
         if (e.name().equalsIgnoreCase(enumName)) {
            this.value = e;
            if (this.injectTask) {
               this.task.run();
            }
         }
      }
   }

   public EnumSetting<T> injectTask(Runnable task) {
      this.task = task;
      this.injectTask = true;
      return this;
   }

   public boolean is(T mode) {
      return this.getValue() == mode;
   }

   public T getDefaultValue() {
      return this.defaultValue;
   }
}

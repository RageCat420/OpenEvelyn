package Evelyn.visual.setting;

import Evelyn.visual.i18n.LocalizedText;
import Evelyn.visual.i18n.TranslationKey;
import com.google.gson.JsonElement;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public abstract class Setting<T> {
   private final String name;
   protected T value;
   protected final T defaultValue;
   private BooleanSupplier visibility = () -> true;
   private Consumer<T> onChange;
   private TranslationKey title;
   private String displayNameOverride;

   protected Setting(String text, T visibilityIn) {
      this.name = text;
      this.defaultValue = (T)visibilityIn;
      this.value = (T)visibilityIn;
   }

   public String name() {
      return this.name;
   }

   public T get() {
      return this.value;
   }

   public void set(T newValue) {
      if (!Objects.equals(this.value, newValue)) {
         this.value = (T)newValue;
         if (this.onChange != null) {
            this.onChange.accept(this.value);
         }
      }
   }

   public void reset() {
      this.set(this.defaultValue);
   }

   public T defaultValue() {
      return this.defaultValue;
   }

   public boolean visible() {
      return this.visibility.getAsBoolean();
   }

   public <S extends Setting<T>> S visibleWhen(BooleanSupplier booleanSupplier) {
      this.visibility = booleanSupplier;
      return (S)this;
   }

   public <S extends Setting<T>> S andVisibleWhen(BooleanSupplier booleanSupplier2) {
      BooleanSupplier booleanSupplier = this.visibility;
      this.visibility = () -> booleanSupplier.getAsBoolean() && booleanSupplier2.getAsBoolean();
      return (S)this;
   }

   public <S extends Setting<T>> S displayAs(String text) {
      this.displayNameOverride = text;
      return (S)this;
   }

   public <S extends Setting<T>> S onChange(Consumer<T> consumer) {
      this.onChange = consumer;
      return (S)this;
   }

   public void bindTitle(TranslationKey translationKey) {
      this.title = translationKey;
   }

   public TranslationKey title() {
      return this.title;
   }

   public String displayName() {
      return LocalizedText.setting(this.title, this.name, this.displayNameOverride);
   }

   public abstract JsonElement toJson();

   public abstract void fromJson(JsonElement json);
}

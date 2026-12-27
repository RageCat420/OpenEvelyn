package Evelyn.visual.setting.settings;

import java.util.List;
import java.util.function.Supplier;

public final class FontSetting extends StringSetting {
   private final Supplier<List<String>> optionsSupplier;

   public FontSetting(String text, String text2, Supplier<List<String>> supplier) {
      super(text, text2);
      this.optionsSupplier = supplier;
   }

   public List<String> options() {
      List list = this.optionsSupplier.get();
      return list != null && !list.isEmpty() ? List.copyOf(list) : List.of(this.defaultValue());
   }

   public void cycle(int var1) {
      List list = this.options();
      int var3 = indexOf(list, this.get());
      int count = Math.floorMod((var3 < 0 ? 0 : var3) + var1, list.size());
      this.set((String)list.get(count));
   }

   public void reconcile() {
      List list = this.options();
      int var2 = indexOf(list, this.get());
      this.set(var2 >= 0 ? (String)list.get(var2) : this.defaultValue());
   }

   public String displayValue() {
      return this.get();
   }

   public void set(String text) {
      List list = this.options();
      int var3 = indexOf(list, text);
      super.set(var3 >= 0 ? (String)list.get(var3) : this.defaultValue());
   }

   private static int indexOf(List<String> list, String text) {
      if (text == null) {
         return -1;
      }

      for (int index = 0; index < list.size(); index++) {
         if (((String)list.get(index)).equalsIgnoreCase(text)) {
            return index;
         }
      }

      return -1;
   }
}

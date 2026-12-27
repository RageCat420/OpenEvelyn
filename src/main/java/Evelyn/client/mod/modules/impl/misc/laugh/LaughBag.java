package Evelyn.client.mod.modules.impl.misc.laugh;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

final class LaughBag<T> {
   private final List<T> all;
   private final List<T> left = new ArrayList<>();
   private final Random random;
   private T last;

   LaughBag(List<T> list, Random random2) {
      this.all = new ArrayList<>(list);
      this.random = random2;
   }

   T next() {
      if (this.left.isEmpty()) {
         this.left.addAll(this.all);
         Collections.shuffle(this.left, this.random);
         if (this.left.size() > 1 && this.left.getLast() == this.last) {
            Collections.swap(this.left, 0, this.left.size() - 1);
         }
      }

      this.last = this.left.isEmpty() ? null : this.left.removeLast();
      return this.last;
   }

   void drop(T var1) {
      this.all.remove(var1);
      this.left.remove(var1);
   }
}

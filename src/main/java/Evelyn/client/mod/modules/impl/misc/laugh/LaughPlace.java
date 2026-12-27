package Evelyn.client.mod.modules.impl.misc.laugh;

public enum LaughPlace {
   Full,
   Center,
   Corner;

   private static final int MARGIN = 6;

   int[] box(int var1, int var2, int var3, int var4, float var5) {
      if (this == Full) {
         return new int[]{0, 0, var1, var2};
      }

      double var6 = Math.min((double)var1 / var3, (double)var2 / var4) * var5;
      int var8 = Math.max(1, (int)Math.round(var3 * var6));
      int var9 = Math.max(1, (int)Math.round(var4 * var6));
      return this == Center
         ? new int[]{(var1 - var8) / 2, (var2 - var9) / 2, var8, var9}
         : new int[]{Math.max(0, var1 - var8 - 6), Math.max(0, var2 - var9 - 6), var8, var9};
   }
}

package Evelyn.client.api.utils.combat;

public final class MaceTargetOrder {
   private MaceTargetOrder() {
   }

   public static boolean prefer(boolean var0, float var1, float var2, int var3, double var4, double var6) {
      if (var0) {
         boolean var8 = Float.isFinite(var1);
         boolean var9 = Float.isFinite(var2);
         if (var8 != var9) {
            return var8;
         }

         if (var8) {
            if (var1 < var2) {
               return true;
            }

            if (var1 > var2) {
               return false;
            }
         }
      }

      if (var3 != 0) {
         return var3 < 0;
      }

      double var12 = Double.isFinite(var4) ? var4 : Double.POSITIVE_INFINITY;
      double var10 = Double.isFinite(var6) ? var6 : Double.POSITIVE_INFINITY;
      return var12 < var10;
   }
}

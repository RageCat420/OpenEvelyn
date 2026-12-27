package Evelyn.client.mod.modules.impl.combat;

public final class ExecuteMath {
   public static final float AFTER_TOTEM = 9.0F;

   private ExecuteMath() {
   }

   private static float clamp(float var0, float var1, float var2) {
      return var0 < var1 ? var1 : Math.min(var0, var2);
   }

   private static float reduce(float var0, ExecuteMath.Gear gear, int var2, int var3, int var4) {
      if (var0 <= 0.0F) {
         return 0.0F;
      }

      float var5 = clamp(gear.armor - var0 / (2.0F + gear.toughness / 4.0F), gear.armor * 0.2F, 20.0F) / 25.0F;
      float var6 = var0 * (1.0F - clamp(var5 - 0.15F * var2, 0.0F, 1.0F));
      var6 *= Math.max(0, 25 - 5 * var4) / 25.0F;
      return var6 * (1.0F - Math.min(20, Math.max(0, var3)) / 25.0F);
   }

   public static float mace(float var0, int var1, ExecuteMath.Gear gear) {
      return reduce(var0, gear, var1, gear.prot, gear.resistance);
   }

   public static float follow(float var0, float var1, ExecuteMath.Gear gear, boolean var3) {
      return reduce(var0 - var1, gear, 0, gear.blast, var3 ? 0 : gear.resistance);
   }

   public static float drop(double var0, int var2) {
      double var3 = Math.max(0.0, var0);
      double var5 = var3 <= 3.0 ? var3 * 4.0 : (var3 <= 8.0 ? 12.0 + (var3 - 3.0) * 2.0 : 22.0 + var3 - 8.0);
      return (float)(6.0 + var5 + 0.5 * var2 * var3);
   }

   public static float crystal(double var0, float var2, float var3) {
      double var4 = (1.0 - var0 / 12.0) * var2;
      return var4 <= 0.0 ? 0.0F : (float)((var4 * var4 + var4) / 2.0 * 7.0 * 12.0 + 1.0) * var3;
   }

   public static float rawFrom(float var0, int var1, ExecuteMath.Gear gear) {
      float var3 = 0.0F;
      float var4 = 1000.0F;

      for (int index = 0; index < 40; index++) {
         float var6 = (var3 + var4) / 2.0F;
         if (mace(var6, var1, gear) < var0) {
            var3 = var6;
         } else {
            var4 = var6;
         }
      }

      return var4;
   }

   public static float needed(float var0, float var1, int var2, float var3) {
      if (var2 > 1) {
         return Float.POSITIVE_INFINITY;
      } else if (var2 == 1) {
         return var1 >= var0 + var3 ? 9.0F + var3 / 2.0F : Float.POSITIVE_INFINITY;
      } else {
         return Math.max(0.0F, var0 + var3 - var1);
      }
   }

   public static final class Gear {
      public final float armor;
      public final float toughness;
      public final int prot;
      public final int blast;
      public final int resistance;

      public Gear(float var1, float var2, int var3, int var4, int var5) {
         this.armor = var1;
         this.toughness = var2;
         this.prot = var3;
         this.blast = var4;
         this.resistance = var5;
      }
   }

   public static final class Window {
      public static final int PASS = 0;
      public static final int HOLD = 1;
      public static final int FIRE = 2;
      private static final long REST = 800L;
      private long since;
      private long blockedUntil;

      public int decide(long var1, boolean var3, long var4, long var6, boolean var8, boolean var9, long var10) {
         long var12 = Math.max(var4, var6) - var1;
         if (var8 && var1 >= this.blockedUntil && (this.since != 0L || var12 <= var10)) {
            if (this.since == 0L) {
               this.since = var1;
            }

            if (var1 - this.since > var10 + 150L) {
               this.since = 0L;
               this.blockedUntil = var1 + 800L;
               return 0;
            } else {
               return var3 && var9 && var1 >= var6 ? 2 : 1;
            }
         } else {
            this.since = 0L;
            return 0;
         }
      }

      public void fired(long var1) {
         this.since = 0L;
         this.blockedUntil = var1 + 250L;
      }

      public void reset() {
         this.since = this.blockedUntil = 0L;
      }
   }
}

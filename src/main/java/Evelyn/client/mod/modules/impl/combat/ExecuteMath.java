package Evelyn.client.mod.modules.impl.combat;

public final class ExecuteMath {
   public static final float AFTER_TOTEM = 9.0F;

   private ExecuteMath() {
   }

   private static float clamp(float num, float min2, float max) {
      return num < min2 ? min2 : Math.min(num, max);
   }

   private static float reduce(float damage, ExecuteMath.Gear gear, int breachLevel, int protectionLevel, int resistanceLevel) {
      if (damage <= 0.0F) {
         return 0.0F;
      }

      float clamped = clamp(gear.armor - damage / (2.0F + gear.toughness / 4.0F), gear.armor * 0.2F, 20.0F) / 25.0F;
      float reducedDamage = damage * (1.0F - clamp(clamped - 0.15F * breachLevel, 0.0F, 1.0F));
      reducedDamage *= Math.max(0, 25 - 5 * resistanceLevel) / 25.0F;
      return reducedDamage * (1.0F - Math.min(20, Math.max(0, protectionLevel)) / 25.0F);
   }

   public static float mace(float damage, int breachLevel, ExecuteMath.Gear gear) {
      return reduce(damage, gear, breachLevel, gear.prot, gear.resistance);
   }

   public static float follow(float crystalDamage, float maceDamage, ExecuteMath.Gear gear, boolean singleTotem) {
      return reduce(crystalDamage - maceDamage, gear, 0, gear.blast, singleTotem ? 0 : gear.resistance);
   }

   public static float drop(double fallDistance, int densityLevel) {
      double clampedFall = Math.max(0.0, fallDistance);
      double fallBonus = clampedFall <= 3.0 ? clampedFall * 4.0 : (clampedFall <= 8.0 ? 12.0 + (clampedFall - 3.0) * 2.0 : 22.0 + clampedFall - 8.0);
      return (float)(6.0 + fallBonus + 0.5 * densityLevel * clampedFall);
   }

   public static float crystal(double distance, float exposure, float scale) {
      double impact = (1.0 - distance / 12.0) * exposure;
      return impact <= 0.0 ? 0.0F : (float)((impact * impact + impact) / 2.0 * 7.0 * 12.0 + 1.0) * scale;
   }

   public static float rawFrom(float targetDamage, int breachLevel, ExecuteMath.Gear gear) {
      float low = 0.0F;
      float high = 1000.0F;

      for (int index = 0; index < 40; index++) {
         float mid = (low + high) / 2.0F;
         if (mace(mid, breachLevel, gear) < targetDamage) {
            low = mid;
         } else {
            high = mid;
         }
      }

      return high;
   }

   public static float needed(float health, float maceDamage, int totemCount, float margin) {
      if (totemCount > 1) {
         return Float.POSITIVE_INFINITY;
      } else if (totemCount == 1) {
         return maceDamage >= health + margin ? 9.0F + margin / 2.0F : Float.POSITIVE_INFINITY;
      } else {
         return Math.max(0.0F, health + margin - maceDamage);
      }
   }

   public static final class Gear {
      public final float armor;
      public final float toughness;
      public final int prot;
      public final int blast;
      public final int resistance;

      public Gear(float armorPoints, float toughnessPoints, int x, int y, int resistanceLevel) {
         this.armor = armorPoints;
         this.toughness = toughnessPoints;
         this.prot = x;
         this.blast = y;
         this.resistance = resistanceLevel;
      }
   }

   public static final class Window {
      public static final int PASS = 0;
      public static final int HOLD = 1;
      public static final int FIRE = 2;
      private static final long REST = 800L;
      private long since;
      private long blockedUntil;

      public int decide(long now, boolean canSwing, long swingAt, long freeAt, boolean hasPlan, boolean canFire, long holdWindow) {
         long waitMs = Math.max(swingAt, freeAt) - now;
         if (hasPlan && now >= this.blockedUntil && (this.since != 0L || waitMs <= holdWindow)) {
            if (this.since == 0L) {
               this.since = now;
            }

            if (now - this.since > holdWindow + 150L) {
               this.since = 0L;
               this.blockedUntil = now + 800L;
               return 0;
            } else {
               return canSwing && canFire && now >= freeAt ? 2 : 1;
            }
         } else {
            this.since = 0L;
            return 0;
         }
      }

      public void fired(long shotAt) {
         this.since = 0L;
         this.blockedUntil = shotAt + 250L;
      }

      public void reset() {
         this.since = this.blockedUntil = 0L;
      }
   }
}

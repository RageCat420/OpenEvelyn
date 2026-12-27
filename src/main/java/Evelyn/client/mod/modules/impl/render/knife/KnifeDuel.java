package Evelyn.client.mod.modules.impl.render.knife;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class KnifeDuel {
   private static final double SAME = 0.15;
   private static final double WAIT = 0.1;
   private static final double POP = 1.0;
   private static final double FIGHT = 8.0;
   private static final double BLAST = 1.5;
   private static final double DIG_SWING = 0.4;
   private static final double DIG = 0.4;
   private static final double EAT = 0.25;
   private static final double LINGER = 1.75;
   private volatile double placed = Double.NEGATIVE_INFINITY;
   private volatile double hit = Double.NEGATIVE_INFINITY;
   private volatile boolean hitWaits;
   private volatile KnifeDuel.Mood strike;
   private final Map<Integer, Double> mine = new ConcurrentHashMap<>();
   private final Map<Integer, Double> others = new ConcurrentHashMap<>();
   private final Map<Integer, Double> struck = new ConcurrentHashMap<>();
   private final Map<Integer, Double> crystals = new ConcurrentHashMap<>();
   private volatile double blast = Double.NEGATIVE_INFINITY;
   private volatile double dug = Double.NEGATIVE_INFINITY;
   private volatile double digSwing = Double.NEGATIVE_INFINITY;
   private volatile double busy = Double.NEGATIVE_INFINITY;
   private volatile double ate = Double.NEGATIVE_INFINITY;

   public void clear() {
      this.mine.clear();
      this.others.clear();
      this.struck.clear();
      this.crystals.clear();
      this.blast = Double.NEGATIVE_INFINITY;
      this.busy = Double.NEGATIVE_INFINITY;
      this.stopDigging();
      this.ate = Double.NEGATIVE_INFINITY;
      this.hitWaits = false;
      this.strike = null;
   }

   public void placed(double var1) {
      this.placed = var1;
   }

   public void hit(double var1) {
      this.hit = var1;
      this.hitWaits = true;
   }

   KnifeDuel.Swing swing(boolean var1, double var2) {
      if (this.hitWaits && (var1 || var2 - this.hit > 0.1)) {
         this.hitWaits = false;
         if (var2 - this.hit < 0.5) {
            return KnifeDuel.Swing.Slash;
         }
      }

      if (!var1) {
         return KnifeDuel.Swing.None;
      } else if (var2 - this.digSwing < 0.4) {
         return KnifeDuel.Swing.None;
      } else {
         return var2 - this.placed < 0.15 ? KnifeDuel.Swing.Nudge : KnifeDuel.Swing.Slash;
      }
   }

   public void dug(double var1) {
      this.dug = var1;
      this.digSwing = var1;
      this.busy = var1;
   }

   public void digs(double var1) {
      this.digSwing = var1;
   }

   public void stopDigging() {
      this.dug = Double.NEGATIVE_INFINITY;
      this.digSwing = Double.NEGATIVE_INFINITY;
   }

   public void ate(double var1) {
      this.ate = var1;
      this.busy = var1;
   }

   boolean occupied(double var1) {
      return var1 - this.dug < 0.4 || var1 - this.ate < 0.25;
   }

   boolean lately(double var1) {
      return var1 - this.busy < 1.75;
   }

   public void broke(int var1, double var2) {
      if (this.crystals.size() > 64) {
         this.crystals.values().removeIf(var2x -> var2 - var2x > 1.5);
      }

      this.crystals.put(var1, var2);
   }

   public void gone(int var1, double var2) {
      Double double2 = this.crystals.remove(var1);
      if (double2 != null && var2 - double2 <= 1.5) {
         this.blast = var2;
      }
   }

   boolean takeBlast(double var1) {
      boolean var3 = var1 - this.blast < 0.2;
      this.blast = Double.NEGATIVE_INFINITY;
      return var3;
   }

   public void damaged(int var1, boolean var2, double var3) {
      (var2 ? this.mine : this.others).put(var1, var3);
   }

   public void struck(int var1, double var2) {
      this.struck.put(var1, var2);
   }

   private boolean isMine(int var1, double var2, double var4, double var6) {
      Double double3 = this.mine.get(var1);
      Double double4 = this.others.get(var1);
      if (double3 != null && var6 - double3 <= var2) {
         return double4 == null || double4 <= double3;
      }

      Double double2 = this.struck.get(var1);
      return (double4 == null || var6 - double4 > var2) && double2 != null && var6 - double2 <= var4;
   }

   public boolean popped(int var1, double var2) {
      if (!this.isMine(var1, 1.0, 0.5, var2)) {
         return false;
      }

      if (this.strike != KnifeDuel.Mood.Kill) {
         this.strike = KnifeDuel.Mood.Pop;
      }

      return true;
   }

   public boolean died(int var1, double var2) {
      boolean var4 = this.isMine(var1, 8.0, 1.0, var2);
      this.mine.remove(var1);
      this.others.remove(var1);
      this.struck.remove(var1);
      if (var4) {
         this.strike = KnifeDuel.Mood.Kill;
      }

      return var4;
   }

   KnifeDuel.Mood takeStrike() {
      KnifeDuel.Mood mood = this.strike;
      if (mood != null) {
         this.strike = null;
      }

      return mood;
   }

   enum Mood {
      Normal,
      Pop,
      Kill;
   }

   enum Swing {
      None,
      Nudge,
      Slash;
   }
}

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

   public void placed(double time) {
      this.placed = time;
   }

   public void hit(double time) {
      this.hit = time;
      this.hitWaits = true;
   }

   KnifeDuel.Swing swing(boolean attackStarted, double time) {
      if (this.hitWaits && (attackStarted || time - this.hit > 0.1)) {
         this.hitWaits = false;
         if (time - this.hit < 0.5) {
            return KnifeDuel.Swing.Slash;
         }
      }

      if (!attackStarted) {
         return KnifeDuel.Swing.None;
      } else if (time - this.digSwing < 0.4) {
         return KnifeDuel.Swing.None;
      } else {
         return time - this.placed < 0.15 ? KnifeDuel.Swing.Nudge : KnifeDuel.Swing.Slash;
      }
   }

   public void dug(double time) {
      this.dug = time;
      this.digSwing = time;
      this.busy = time;
   }

   public void digs(double time) {
      this.digSwing = time;
   }

   public void stopDigging() {
      this.dug = Double.NEGATIVE_INFINITY;
      this.digSwing = Double.NEGATIVE_INFINITY;
   }

   public void ate(double time) {
      this.ate = time;
      this.busy = time;
   }

   boolean occupied(double time) {
      return time - this.dug < 0.4 || time - this.ate < 0.25;
   }

   boolean lately(double time) {
      return time - this.busy < 1.75;
   }

   public void broke(int entityId, double time) {
      if (this.crystals.size() > 64) {
         this.crystals.values().removeIf(breakTime -> time - breakTime > 1.5);
      }

      this.crystals.put(entityId, time);
   }

   public void gone(int entityId, double time) {
      Double double2 = this.crystals.remove(entityId);
      if (double2 != null && time - double2 <= 1.5) {
         this.blast = time;
      }
   }

   boolean takeBlast(double time) {
      boolean isBlastRecent = time - this.blast < 0.2;
      this.blast = Double.NEGATIVE_INFINITY;
      return isBlastRecent;
   }

   public void damaged(int entityId, boolean fromSelf, double time) {
      (fromSelf ? this.mine : this.others).put(entityId, time);
   }

   public void struck(int entityId, double time) {
      this.struck.put(entityId, time);
   }

   private boolean isMine(int entityId, double mineWindow, double struckWindow, double time) {
      Double double3 = this.mine.get(entityId);
      Double double4 = this.others.get(entityId);
      if (double3 != null && time - double3 <= mineWindow) {
         return double4 == null || double4 <= double3;
      }

      Double double2 = this.struck.get(entityId);
      return (double4 == null || time - double4 > mineWindow) && double2 != null && time - double2 <= struckWindow;
   }

   public boolean popped(int entityId, double time) {
      if (!this.isMine(entityId, 1.0, 0.5, time)) {
         return false;
      }

      if (this.strike != KnifeDuel.Mood.Kill) {
         this.strike = KnifeDuel.Mood.Pop;
      }

      return true;
   }

   public boolean died(int entityId, double time) {
      boolean wasMine = this.isMine(entityId, 8.0, 1.0, time);
      this.mine.remove(entityId);
      this.others.remove(entityId);
      this.struck.remove(entityId);
      if (wasMine) {
         this.strike = KnifeDuel.Mood.Kill;
      }

      return wasMine;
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

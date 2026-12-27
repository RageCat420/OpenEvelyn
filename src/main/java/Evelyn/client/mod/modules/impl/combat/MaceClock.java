package Evelyn.client.mod.modules.impl.combat;

public final class MaceClock {
   public static final double FLOOR = 500.0;
   private static final double LIMIT = 30000.0;
   private static final int QUICK = 2;
   private double base = -1.0;
   private double interval;
   private double low;
   private double high;
   private double delay = 150.0;
   private long lastLanded;
   private long lastSent;
   private int misses;
   private int strikes;
   private int steady;
   private int proofs;
   private double raise = 25.0;
   private int reprobe = 8;
   private int resets;
   private boolean struck;
   private boolean earlyRefused;
   private boolean fixed;
   private boolean measured;
   private boolean timed;
   private MaceClock.Attempt pending;
   private MaceClock.Attempt older;
   private MaceClock.Attempt learning;

   public void reset(double var1) {
      this.base = var1;
      this.high = Math.max(500.0, var1);
      this.low = 450.0;
      this.lastLanded = this.lastSent = 0L;
      this.misses = this.strikes = this.steady = this.proofs = this.resets = 0;
      this.reprobe = 8;
      this.raise = 25.0;
      this.struck = this.earlyRefused = this.fixed = this.measured = this.timed = false;
      this.pending = this.older = this.learning = null;
      this.delay = 150.0;
      this.plan();
   }

   public double base() {
      return this.base;
   }

   public double interval() {
      return this.interval;
   }

   public double high() {
      return this.high;
   }

   public double low() {
      return this.low;
   }

   public double delay() {
      return this.delay;
   }

   public boolean measured() {
      return this.measured;
   }

   public MaceClock.Attempt pending() {
      return this.pending;
   }

   public MaceClock.Attempt awaitingProof() {
      return this.pending != null ? this.pending : this.learning;
   }

   public void latency(int var1) {
      if (!this.timed && var1 > 0 && this.pending == null) {
         this.delay = Math.min(600.0, var1 + 50.0);
      }
   }

   private boolean tooSoon(MaceClock.Attempt attempt, long var2) {
      return this.older != null && this.older.target == attempt.target && var2 - this.older.sentAt <= 1500L && var2 - attempt.sentAt < this.delay * 0.5;
   }

   private double timeout() {
      return Math.max(160.0, Math.min(800.0, this.delay * 1.4 + 80.0));
   }

   private void plan() {
      double var1 = this.high - this.low;
      boolean var3 = this.measured && !this.fixed && this.resets < 2 && var1 > 70.0;
      this.interval = var3 ? this.high - Math.max(50.0, Math.min(250.0, var1 / 3.0)) : this.high;
   }

   public long nextAt() {
      if (this.pending != null) {
         return this.pending.sentAt + (long)this.timeout();
      }

      long var1 = this.lastLanded == 0L ? 0L : this.lastLanded + (long)this.interval;
      if (this.misses > (this.resets > 1 ? 1 : 2)) {
         var1 = Math.max(var1, this.lastSent + (long)this.high);
      }

      return var1;
   }

   public long lastSent() {
      return this.lastSent;
   }

   public boolean ready(long var1) {
      this.poll(var1, true);
      return this.pending == null && var1 >= this.nextAt();
   }

   public void sent(int var1, boolean var2, long var3) {
      if (this.pending == null || var3 - this.pending.sentAt >= 25L || this.pending.target != var1) {
         this.finishLearning();
         if (this.pending != null) {
            this.older = this.pending;
         }

         this.pending = new MaceClock.Attempt(var1, var2, var3, this.lastLanded == 0L ? Double.POSITIVE_INFINITY : var3 - this.lastLanded);
         this.lastSent = var3;
      }
   }

   public void corrected() {
      if (this.pending != null && this.pending.hitAt == 0L) {
         this.pending.corrected = true;
      }
   }

   public void refused(long var1) {
      if (this.pending != null && this.pending.hitAt == 0L && this.pending.weakAt == 0L && !this.tooSoon(this.pending, var1)) {
         this.pending.refused = true;
      }
   }

   public boolean probing() {
      MaceClock.Attempt attempt = this.awaitingProof();
      return attempt != null && attempt.smash && attempt.gap < this.high - 1.0;
   }

   public void damaged(int var1, boolean var2, long var3) {
      MaceClock.Attempt attempt = this.pending;
      if (attempt != null && attempt.target == var1 && !this.tooSoon(attempt, var3)) {
         if (var2 || !attempt.smash) {
            this.land(attempt, var3);
         } else if (attempt.weakAt == 0L) {
            attempt.weakAt = var3;
         }
      } else {
         MaceClock.Attempt attempt2 = this.older;
         if (var2 && attempt2 != null && attempt2.target == var1 && var3 - attempt2.sentAt <= 1500L) {
            attempt2.unclear = true;
            this.land(attempt2, var3);
            this.pending = null;
         }
      }
   }

   public void hurt(int var1, long var2) {
      MaceClock.Attempt attempt = this.pending != null ? this.pending : this.learning;
      if (attempt != null && attempt.target == var1 && var2 - attempt.sentAt <= 1500L && !this.tooSoon(attempt, var2)) {
         attempt.proven = true;
         if (attempt.hitAt == 0L && attempt.weakAt != 0L) {
            this.land(attempt, var2);
         }

         if (attempt.hitAt != 0L && attempt == this.learning) {
            this.finishLearning();
         }
      }
   }

   public void announced(double var1, long var3) {
      if (!(var1 < 100.0) && this.lastSent != 0L && var3 - this.lastSent <= 1500L) {
         this.high = var1;
         this.low = var1 - 50.0;
         this.fixed = this.measured = true;
         this.plan();
      }
   }

   private void land(MaceClock.Attempt attempt, long var2) {
      if (attempt.hitAt == 0L) {
         attempt.hitAt = var2;
         double var4 = var2 - attempt.sentAt;
         if (!attempt.unclear) {
            this.delay = Math.max(30.0, this.timed ? this.delay + (var4 - this.delay) * 0.35 : var4);
            this.timed = true;
         } else {
            this.delay = Math.max(this.delay, Math.min(700.0, var4));
         }

         if (this.misses > 2 && this.earlyRefused && attempt.gap < this.high * 4.0) {
            this.resets++;
         }

         this.lastLanded = attempt.sentAt;
         this.misses = 0;
         if (attempt == this.pending) {
            this.pending = null;
         }

         this.older = null;
         this.learning = attempt;
         this.plan();
      }
   }

   private void finishLearning() {
      MaceClock.Attempt attempt = this.learning;
      this.learning = null;
      if (attempt != null && !attempt.counted) {
         attempt.counted = true;
         boolean earlyRefused2 = this.earlyRefused;
         boolean struck2 = this.struck;
         this.earlyRefused = this.struck = false;
         if (!this.fixed && !attempt.unclear && !(attempt.gap > 30000.0)) {
            boolean var4 = attempt.gap < this.high - 1.0;
            boolean var5 = this.proofs >= 3;
            this.proofs = attempt.proven ? Math.min(4, this.proofs + 1) : Math.max(0, this.proofs - 1);
            if (!attempt.smash || attempt.proven || !var4 && !var5) {
               if (var4) {
                  this.high = Math.max(500.0, attempt.gap);
                  this.measured = true;
                  this.steady = 0;
               } else if (struck2) {
                  if (++this.strikes >= 2) {
                     this.strikes = 0;
                     if (attempt.gap < this.high * 2.5) {
                        this.raise = Math.min(800.0, this.raise * 2.0);
                        this.low = Math.max(this.low, this.high);
                        this.high = Math.min(attempt.gap, this.high + this.raise);
                        this.measured = true;
                     }
                  }
               } else {
                  this.strikes = 0;
                  this.raise = 25.0;
                  this.measured = this.measured | (!earlyRefused2 && attempt.gap < this.high * 1.6);
                  if (this.measured && !earlyRefused2 && this.high - this.low <= 70.0 && ++this.steady >= this.reprobe) {
                     this.steady = 0;
                     this.reprobe = Math.min(64, this.reprobe * 2);
                     this.low = Math.max(450.0, this.low - 150.0);
                  }
               }
            } else {
               this.lastLanded = attempt.sentAt - (long)attempt.gap;
               this.misses++;
               if (var4) {
                  this.low = Math.max(this.low, attempt.gap);
                  this.earlyRefused = true;
               } else {
                  this.struck = true;
               }
            }

            if (this.low > this.high - 50.0) {
               this.low = this.high - 50.0;
            }

            this.plan();
         }
      }
   }

   public void poll(long var1, boolean var3) {
      if (this.learning != null && var1 - this.learning.hitAt > 250L) {
         this.finishLearning();
      }

      MaceClock.Attempt attempt = this.pending;
      if (attempt != null) {
         long var5 = var1 - attempt.sentAt;
         boolean var7 = var5 >= this.timeout();
         boolean var8 = attempt.weakAt != 0L && var1 - attempt.weakAt >= 150L || attempt.refused || attempt.corrected && attempt.weakAt == 0L && var5 >= this.delay + 60.0;
         if ((var7 || var8) && (attempt.weakAt == 0L || var1 - attempt.weakAt >= 150L)) {
            this.pending = null;
            this.older = attempt;
            this.misses++;
            if (!attempt.corrected && attempt.weakAt == 0L && var3 && !this.fixed && this.misses <= 1) {
               if (attempt.gap < this.high - 10.0) {
                  this.low = Math.max(this.low, Math.min(attempt.gap, this.high - 50.0));
                  this.earlyRefused = true;
               } else if (attempt.gap < this.high * 1.6) {
                  this.struck = true;
               }
            }
         }
      }
   }

   public static final class Attempt {
      public final int target;
      public final boolean smash;
      public final long sentAt;
      final double gap;
      boolean corrected;
      boolean refused;
      boolean unclear;
      long hitAt;
      long weakAt;
      boolean counted;
      boolean proven;

      Attempt(int var1, boolean var2, long var3, double var5) {
         this.target = var1;
         this.smash = var2;
         this.sentAt = var3;
         this.gap = var5;
      }
   }
}

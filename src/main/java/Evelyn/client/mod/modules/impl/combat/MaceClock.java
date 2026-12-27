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

   public void reset(double newBase) {
      this.base = newBase;
      this.high = Math.max(500.0, newBase);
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

   public void latency(int latencyMs) {
      if (!this.timed && latencyMs > 0 && this.pending == null) {
         this.delay = Math.min(600.0, latencyMs + 50.0);
      }
   }

   private boolean tooSoon(MaceClock.Attempt attempt, long now) {
      return this.older != null && this.older.target == attempt.target && now - this.older.sentAt <= 1500L && now - attempt.sentAt < this.delay * 0.5;
   }

   private double timeout() {
      return Math.max(160.0, Math.min(800.0, this.delay * 1.4 + 80.0));
   }

   private void plan() {
      double high2 = this.high - this.low;
      boolean canTighten = this.measured && !this.fixed && this.resets < 2 && high2 > 70.0;
      this.interval = canTighten ? this.high - Math.max(50.0, Math.min(250.0, high2 / 3.0)) : this.high;
   }

   public long nextAt() {
      if (this.pending != null) {
         return this.pending.sentAt + (long)this.timeout();
      }

      long lastLanded2 = this.lastLanded == 0L ? 0L : this.lastLanded + (long)this.interval;
      if (this.misses > (this.resets > 1 ? 1 : 2)) {
         lastLanded2 = Math.max(lastLanded2, this.lastSent + (long)this.high);
      }

      return lastLanded2;
   }

   public long lastSent() {
      return this.lastSent;
   }

   public boolean ready(long now) {
      this.poll(now, true);
      return this.pending == null && now >= this.nextAt();
   }

   public void sent(int entityId, boolean batched, long sentTime) {
      if (this.pending == null || sentTime - this.pending.sentAt >= 25L || this.pending.target != entityId) {
         this.finishLearning();
         if (this.pending != null) {
            this.older = this.pending;
         }

         this.pending = new MaceClock.Attempt(entityId, batched, sentTime, this.lastLanded == 0L ? Double.POSITIVE_INFINITY : sentTime - this.lastLanded);
         this.lastSent = sentTime;
      }
   }

   public void corrected() {
      if (this.pending != null && this.pending.hitAt == 0L) {
         this.pending.corrected = true;
      }
   }

   public void refused(long now) {
      if (this.pending != null && this.pending.hitAt == 0L && this.pending.weakAt == 0L && !this.tooSoon(this.pending, now)) {
         this.pending.refused = true;
      }
   }

   public boolean probing() {
      MaceClock.Attempt attempt = this.awaitingProof();
      return attempt != null && attempt.smash && attempt.gap < this.high - 1.0;
   }

   public void damaged(int entityId, boolean isMaceSmash, long now) {
      MaceClock.Attempt attempt = this.pending;
      if (attempt != null && attempt.target == entityId && !this.tooSoon(attempt, now)) {
         if (isMaceSmash || !attempt.smash) {
            this.land(attempt, now);
         } else if (attempt.weakAt == 0L) {
            attempt.weakAt = now;
         }
      } else {
         MaceClock.Attempt attempt2 = this.older;
         if (isMaceSmash && attempt2 != null && attempt2.target == entityId && now - attempt2.sentAt <= 1500L) {
            attempt2.unclear = true;
            this.land(attempt2, now);
            this.pending = null;
         }
      }
   }

   public void hurt(int entityId, long now) {
      MaceClock.Attempt attempt = this.pending != null ? this.pending : this.learning;
      if (attempt != null && attempt.target == entityId && now - attempt.sentAt <= 1500L && !this.tooSoon(attempt, now)) {
         attempt.proven = true;
         if (attempt.hitAt == 0L && attempt.weakAt != 0L) {
            this.land(attempt, now);
         }

         if (attempt.hitAt != 0L && attempt == this.learning) {
            this.finishLearning();
         }
      }
   }

   public void announced(double announcedGap, long now) {
      if (!(announcedGap < 100.0) && this.lastSent != 0L && now - this.lastSent <= 1500L) {
         this.high = announcedGap;
         this.low = announcedGap - 50.0;
         this.fixed = this.measured = true;
         this.plan();
      }
   }

   private void land(MaceClock.Attempt attempt, long hitTime) {
      if (attempt.hitAt == 0L) {
         attempt.hitAt = hitTime;
         double elapsed = hitTime - attempt.sentAt;
         if (!attempt.unclear) {
            this.delay = Math.max(30.0, this.timed ? this.delay + (elapsed - this.delay) * 0.35 : elapsed);
            this.timed = true;
         } else {
            this.delay = Math.max(this.delay, Math.min(700.0, elapsed));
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
            boolean improvesHigh = attempt.gap < this.high - 1.0;
            boolean hasProofs = this.proofs >= 3;
            this.proofs = attempt.proven ? Math.min(4, this.proofs + 1) : Math.max(0, this.proofs - 1);
            if (!attempt.smash || attempt.proven || !improvesHigh && !hasProofs) {
               if (improvesHigh) {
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
               if (improvesHigh) {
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

   public void poll(long now, boolean targetValid) {
      if (this.learning != null && now - this.learning.hitAt > 250L) {
         this.finishLearning();
      }

      MaceClock.Attempt attempt = this.pending;
      if (attempt != null) {
         long elapsed = now - attempt.sentAt;
         boolean timedOut = elapsed >= this.timeout();
         boolean expired = attempt.weakAt != 0L && now - attempt.weakAt >= 150L || attempt.refused || attempt.corrected && attempt.weakAt == 0L && elapsed >= this.delay + 60.0;
         if ((timedOut || expired) && (attempt.weakAt == 0L || now - attempt.weakAt >= 150L)) {
            this.pending = null;
            this.older = attempt;
            this.misses++;
            if (!attempt.corrected && attempt.weakAt == 0L && targetValid && !this.fixed && this.misses <= 1) {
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

      Attempt(int targetId, boolean isSmash, long sentTime, double z) {
         this.target = targetId;
         this.smash = isSmash;
         this.sentAt = sentTime;
         this.gap = z;
      }
   }
}

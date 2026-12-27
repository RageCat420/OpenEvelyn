package Evelyn.client.api.utils.player;

import java.util.Objects;
import java.util.function.LongSupplier;

public final class SmartOffhandSafety {
   private final LongSupplier clock;
   private long lastPop;
   private boolean popped;

   public SmartOffhandSafety() {
      this(System::nanoTime);
   }

   public SmartOffhandSafety(LongSupplier clock) {
      this.clock = Objects.requireNonNull(clock);
   }

   public synchronized void onPop() {
      this.lastPop = this.clock.getAsLong();
      this.popped = true;
   }

   public synchronized void reset() {
      this.popped = false;
   }

   public synchronized boolean needsTotem(
      double health,
      double healthThreshold,
      boolean turtleEffect,
      boolean infiniteEffect,
      int remainingTicks,
      double effectThresholdSeconds,
      boolean maceThreat,
      double popProtectionSeconds
   ) {
      boolean lowEffect = !turtleEffect || !infiniteEffect && remainingTicks / 20.0 < effectThresholdSeconds;
      boolean popProtection = this.popped && (this.clock.getAsLong() - this.lastPop) / 1e+09 < popProtectionSeconds;
      return health < healthThreshold || lowEffect || maceThreat || popProtection;
   }
}

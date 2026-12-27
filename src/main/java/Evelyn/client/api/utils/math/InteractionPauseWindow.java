package Evelyn.client.api.utils.math;

import java.util.Objects;
import java.util.function.LongSupplier;

public final class InteractionPauseWindow {
   private final LongSupplier clock;
   private long lastInteraction;
   private boolean interacting;
   private boolean spoofed;

   public InteractionPauseWindow() {
      this(System::nanoTime);
   }

   public InteractionPauseWindow(LongSupplier clock) {
      this.clock = Objects.requireNonNull(clock);
   }

   public synchronized boolean onInteraction() {
      this.lastInteraction = this.clock.getAsLong();
      this.interacting = true;
      return this.spoofed;
   }

   public synchronized boolean isPaused(double quietMillis) {
      return this.interacting && (this.clock.getAsLong() - this.lastInteraction) / 1000000.0 < quietMillis;
   }

   public synchronized void markSpoofed() {
      this.spoofed = true;
   }

   public synchronized void markRestored() {
      this.spoofed = false;
   }

   public synchronized boolean needsRestore() {
      return this.spoofed;
   }

   public synchronized void reset() {
      this.interacting = false;
      this.spoofed = false;
   }
}

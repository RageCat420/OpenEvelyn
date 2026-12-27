package Evelyn.client.api.utils.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;

public final class DeathMarkerStore {
   private final LongSupplier clock;
   private final List<DeathMarkerStore.Marker> markers = new ArrayList<>();

   public DeathMarkerStore() {
      this(() -> System.nanoTime() / 1000000L);
   }

   public DeathMarkerStore(LongSupplier clock) {
      this.clock = Objects.requireNonNull(clock);
   }

   public synchronized boolean add(double x, double y, double z, double mergeRadius, long lifetimeMillis) {
      this.prune(lifetimeMillis);
      double radius = Math.max(0.0, mergeRadius);

      for (DeathMarkerStore.Marker marker : this.markers) {
         if (Math.abs(marker.x - x) < radius && Math.abs(marker.y - y) < radius && Math.abs(marker.z - z) < radius) {
            return false;
         }
      }

      if (this.markers.size() >= 128) {
         this.markers.removeFirst();
      }

      this.markers.add(new DeathMarkerStore.Marker(x, y, z, this.clock.getAsLong()));
      return true;
   }

   public synchronized void prune(long lifetimeMillis) {
      long now = this.clock.getAsLong();
      this.markers.removeIf(marker -> now - marker.createdAt > Math.max(1L, lifetimeMillis));
   }

   public synchronized List<DeathMarkerStore.Marker> snapshot(long lifetimeMillis) {
      this.prune(lifetimeMillis);
      return List.copyOf(this.markers);
   }

   public synchronized void clear() {
      this.markers.clear();
   }

   public record Marker(double x, double y, double z, long createdAt) {
   }
}

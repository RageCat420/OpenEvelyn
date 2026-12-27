package Evelyn.client.api.utils.combat;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class CrystalExplosionTracker {
   private final Map<Integer, CrystalExplosionTracker.Sample> crystals = new ConcurrentHashMap<>();

   public void remember(int entityId, double x, double y, double z, long nowMs) {
      this.crystals.put(entityId, new CrystalExplosionTracker.Sample(x, y, z, nowMs));
   }

   public boolean isCrystalExplosion(double x, double y, double z, double range, long nowMs, long retentionMs) {
      this.prune(nowMs, retentionMs);
      double rangeSq = range * range;

      for (CrystalExplosionTracker.Sample crystal : this.crystals.values()) {
         double dx = crystal.x - x;
         double dy = crystal.y - y;
         double dz = crystal.z - z;
         if (dx * dx + dy * dy + dz * dz <= rangeSq) {
            return true;
         }
      }

      return false;
   }

   public void prune(long nowMs, long retentionMs) {
      this.crystals.entrySet().removeIf(entry -> nowMs - entry.getValue().seenAtMs > retentionMs);
   }

   public void clear() {
      this.crystals.clear();
   }

   int size() {
      return this.crystals.size();
   }

   private record Sample(double x, double y, double z, long seenAtMs) {
   }
}

package Evelyn.client.api.utils.render;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.world.phys.Vec3;

public final class RiftTimeline {
   private final ArrayList<RiftTimeline.Rift> active = new ArrayList<>(4);
   private final List<RiftTimeline.Rift> view = Collections.unmodifiableList(this.active);
   private long lastSpawn;
   private boolean spawned;

   public static RiftTimeline.Trigger correction(Vec3 vec, double minDistance, double teleportDistance) {
      double count = vec.length();
      if (Double.isFinite(count) && !(count < minDistance)) {
         return count >= teleportDistance ? RiftTimeline.Trigger.Teleport : RiftTimeline.Trigger.Lagback;
      } else {
         return RiftTimeline.Trigger.Ignore;
      }
   }

   public boolean spawn(Vec3 vec, long now, double durationSeconds, double cooldownSeconds) {
      return this.spawn(vec, now, durationSeconds, cooldownSeconds, 0.0F, -15.0F);
   }

   public boolean spawn(Vec3 vec, long now, double durationSeconds, double cooldownSeconds, float yaw, float tilt) {
      this.expire(now);
      if (Double.isFinite(vec.x)
         && Double.isFinite(vec.y)
         && Double.isFinite(vec.z)
         && Double.isFinite(durationSeconds)
         && !(durationSeconds <= 0.0)
         && Double.isFinite(cooldownSeconds)
         && Float.isFinite(yaw)
         && Float.isFinite(tilt)) {
         if (this.spawned && now - this.lastSpawn < (long)(Math.max(0.0, cooldownSeconds) * 1e+09)) {
            return false;
         }

         if (this.active.size() == 4) {
            this.active.removeFirst();
         }

         this.active
            .add(
               new RiftTimeline.Rift(
                  vec,
                  now,
                  (long)(
                     Math.clamp(durationSeconds, 0.1, 30.0)
                        * 1e+09
                  ),
                  yaw % 360.0F,
                  tilt % 360.0F
               )
            );
         this.lastSpawn = now;
         this.spawned = true;
         return true;
      } else {
         return false;
      }
   }

   public List<RiftTimeline.Rift> active() {
      return this.view;
   }

   public void expire(long now) {
      this.active.removeIf(rift -> now - rift.start >= rift.duration);
   }

   public void clear() {
      this.active.clear();
      this.lastSpawn = 0L;
      this.spawned = false;
   }

   public record Rift(Vec3 center, long start, long duration, float yaw, float tilt) {
      public double progress(long now) {
         return Math.clamp((double)(now - this.start) / this.duration, 0.0, 1.0);
      }
   }

   public enum Trigger {
      Ignore,
      Teleport,
      Lagback;
   }
}

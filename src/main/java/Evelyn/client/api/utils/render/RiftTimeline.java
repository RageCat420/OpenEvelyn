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

   public static RiftTimeline.Trigger correction(Vec3 vec, double var1, double var3) {
      double count = vec.length();
      if (Double.isFinite(count) && !(count < var1)) {
         return count >= var3 ? RiftTimeline.Trigger.Teleport : RiftTimeline.Trigger.Lagback;
      } else {
         return RiftTimeline.Trigger.Ignore;
      }
   }

   public boolean spawn(Vec3 vec, long var2, double var4, double var6) {
      return this.spawn(vec, var2, var4, var6, 0.0F, -15.0F);
   }

   public boolean spawn(Vec3 vec, long var2, double var4, double var6, float var8, float var9) {
      this.expire(var2);
      if (Double.isFinite(vec.x)
         && Double.isFinite(vec.y)
         && Double.isFinite(vec.z)
         && Double.isFinite(var4)
         && !(var4 <= 0.0)
         && Double.isFinite(var6)
         && Float.isFinite(var8)
         && Float.isFinite(var9)) {
         if (this.spawned && var2 - this.lastSpawn < (long)(Math.max(0.0, var6) * 1e+09)) {
            return false;
         }

         if (this.active.size() == 4) {
            this.active.removeFirst();
         }

         this.active
            .add(
               new RiftTimeline.Rift(
                  vec,
                  var2,
                  (long)(
                     Math.clamp(var4, 0.1, 30.0)
                        * 1e+09
                  ),
                  var8 % 360.0F,
                  var9 % 360.0F
               )
            );
         this.lastSpawn = var2;
         this.spawned = true;
         return true;
      } else {
         return false;
      }
   }

   public List<RiftTimeline.Rift> active() {
      return this.view;
   }

   public void expire(long var1) {
      this.active.removeIf(rift -> var1 - rift.start >= rift.duration);
   }

   public void clear() {
      this.active.clear();
      this.lastSpawn = 0L;
      this.spawned = false;
   }

   public record Rift(Vec3 center, long start, long duration, float yaw, float tilt) {
      public double progress(long var1) {
         return Math.clamp((double)(var1 - this.start) / this.duration, 0.0, 1.0);
      }
   }

   public enum Trigger {
      Ignore,
      Teleport,
      Lagback;
   }
}

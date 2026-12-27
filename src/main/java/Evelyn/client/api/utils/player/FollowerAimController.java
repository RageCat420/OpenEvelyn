package Evelyn.client.api.utils.player;

public final class FollowerAimController {
   private static final FollowerAimController.Motion STILL = new FollowerAimController.Motion(
      0.0, 0.0, 0.0
   );
   private FollowerAimController.Motion motion = STILL;
   private boolean sampled;
   private double sampleX;
   private double sampleY;
   private double sampleZ;
   private long sampleTick;
   private boolean passing;
   private boolean crossed;
   private float entryYaw;
   private float entryPitch;
   private float passYaw;
   private float passPitch;

   public void reset() {
      this.sampled = false;
      this.motion = STILL;
      this.passing = this.crossed = false;
   }

   public void sample(double x, double y, double z, long tick) {
      if (this.sampled && tick >= this.sampleTick) {
         if (x == this.sampleX && y == this.sampleY && z == this.sampleZ) {
            return;
         }

         long elapsed = tick - this.sampleTick;
         if (elapsed == 0L) {
            return;
         }

         double dx = x - this.sampleX;
         double dy = y - this.sampleY;
         double dz = z - this.sampleZ;
         if (elapsed <= 20L && !(dx * dx + dy * dy + dz * dz > 4096.0)) {
            this.motion = new FollowerAimController.Motion(dx / elapsed, dy / elapsed, dz / elapsed);
         } else {
            this.motion = STILL;
            this.passing = this.crossed = false;
         }
      } else {
         this.sampled = true;
         this.motion = STILL;
      }

      this.sampleX = x;
      this.sampleY = y;
      this.sampleZ = z;
      this.sampleTick = tick;
   }

   public FollowerAimController.Motion motion(long tick) {
      return this.sampled && tick >= this.sampleTick && tick - this.sampleTick <= 4L ? this.motion : STILL;
   }

   public static double leadTicks(
      double dx, double dy, double dz, double selfVx, double selfVy, double selfVz, double targetVx, double targetVy, double targetVz, double maximum
   ) {
      double relativeVx = selfVx - targetVx;
      double relativeVy = selfVy - targetVy;
      double relativeVz = selfVz - targetVz;
      double speedSq = relativeVx * relativeVx + relativeVy * relativeVy + relativeVz * relativeVz;
      if (speedSq < 1e-08) {
         return 0.0;
      }

      double approach = dx * relativeVx + dy * relativeVy + dz * relativeVz;
      if (approach <= 0.0) {
         return 0.0;
      }

      double ownSpeedSq = selfVx * selfVx + selfVy * selfVy + selfVz * selfVz;
      if (ownSpeedSq < 1e-08) {
         return 0.0;
      }

      double a = targetVx * targetVx + targetVy * targetVy + targetVz * targetVz - ownSpeedSq;
      double b = 2.0 * (dx * targetVx + dy * targetVy + dz * targetVz);
      double c = dx * dx + dy * dy + dz * dz;
      double time = Double.POSITIVE_INFINITY;
      if (Math.abs(a) < 1e-08) {
         if (Math.abs(b) > 1e-08 && -c / b >= 0.0) {
            time = -c / b;
         }
      } else {
         double discriminant = b * b - 4.0 * a * c;
         if (discriminant >= 0.0) {
            double root = Math.sqrt(discriminant);
            double first = (-b - root) / (2.0 * a);
            double second = (-b + root) / (2.0 * a);
            if (first >= 0.0) {
               time = first;
            }

            if (second >= 0.0) {
               time = Math.min(time, second);
            }
         }
      }

      if (!Double.isFinite(time)) {
         time = approach / speedSq;
      }

      return Math.max(0.0, Math.min(maximum, time));
   }

   public FollowerAimController.Aim aim(
      double distance,
      double stopRange,
      double dx,
      double dy,
      double dz,
      float desiredYaw,
      float desiredPitch,
      float currentYaw,
      float currentPitch,
      double correction
   ) {
      if (stopRange <= 0.0 || this.passing && distance > stopRange + 0.5) {
         this.passing = this.crossed = false;
      }

      if (this.passing || !(stopRange <= 0.0) && !(distance > stopRange)) {
         if (!this.passing) {
            this.passing = true;
            this.crossed = false;
            this.entryYaw = this.passYaw = currentYaw;
            this.entryPitch = this.passPitch = currentPitch;
         }

         double yaw = Math.toRadians(this.entryYaw);
         double pitch = Math.toRadians(this.entryPitch);
         double forward = dx * -Math.sin(yaw) * Math.cos(pitch) - dy * Math.sin(pitch) + dz * Math.cos(yaw) * Math.cos(pitch);
         if (forward <= 0.0) {
            this.crossed = true;
         }

         if (!this.crossed) {
            double limit = Math.max(0.0, Math.min(89.0, correction));
            this.passYaw = (float)(this.entryYaw + Math.max(-limit, Math.min(limit, wrap(desiredYaw - this.entryYaw))));
            this.passPitch = (float)Math.max(
               -90.0,
               Math.min(90.0, this.entryPitch + Math.max(-limit, Math.min(limit, desiredPitch - this.entryPitch)))
            );
         }

         return new FollowerAimController.Aim(this.passYaw, this.passPitch);
      } else {
         return new FollowerAimController.Aim(desiredYaw, desiredPitch);
      }
   }

   private static double wrap(double angle) {
      double wrapped = angle % 360.0;
      if (wrapped >= 180.0) {
         wrapped -= 360.0;
      }

      if (wrapped < -180.0) {
         wrapped += 360.0;
      }

      return wrapped;
   }

   public record Aim(float yaw, float pitch) {
   }

   public record Motion(double x, double y, double z) {
   }
}

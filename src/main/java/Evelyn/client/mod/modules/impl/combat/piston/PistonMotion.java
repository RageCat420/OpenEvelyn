package Evelyn.client.mod.modules.impl.combat.piston;

import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

public final class PistonMotion {
   public static final double EDGE_EPS = 1.0E-4;
   public static final double NET_EPS = 2.4414062E-4F;

   private PistonMotion() {
   }

   public static double project(Vec3 vec2, Vec3 vec, Direction direction) {
      return (vec.x - vec2.x) * direction.getStepX() + (vec.z - vec2.z) * direction.getStepZ();
   }

   public static double stroke(PistonSites.Layout layout, Vec3 vec2) {
      Vec3 vec = Vec3.atBottomCenterOf(layout.crystal());
      double project2 = project(vec, vec2, layout.push());
      Direction direction = layout.outward();
      int stepZ = (layout.piston().getX() - layout.crystal().getX()) * direction.getStepX() + (layout.piston().getZ() - layout.crystal().getZ()) * direction.getStepZ();
      boolean farPiston = stepZ >= 2;
      return Math.max(0.0, Math.min(1.02, (farPiston ? 0.51 : 1.02) - project2));
   }

   public static double depth(PistonSites.Layout layout, Vec3 vec) {
      return 0.5 + project(Vec3.atBottomCenterOf(layout.goal()), vec, layout.push());
   }

   public static boolean inCorridor(PistonSites.Layout layout, Vec3 vec2) {
      Vec3 vec = Vec3.atBottomCenterOf(layout.goal());
      return Math.abs(project(vec, vec2, layout.push().getClockWise())) < 0.5
         && Math.abs(vec2.y - vec.y) < 0.25
         && depth(layout, vec2) >= -2.4414062E-4F
         && depth(layout, vec2) < 1.0002441F;
   }

   public static final class Track {
      private UUID identity;
      private final Vec3 start;
      private final Vec3 expected;
      private Vec3 last;
      private long tick = Long.MIN_VALUE;
      private boolean moved;
      private boolean settled;

      public Track(UUID uUID, Vec3 vec) {
         this(uUID, vec, null);
      }

      public Track(UUID uUID, Vec3 vec, Vec3 vec2) {
         this.identity = uUID;
         this.start = vec;
         this.expected = vec2;
      }

      public UUID id() {
         return this.identity;
      }

      public boolean bound() {
         return this.identity != null;
      }

      public boolean bind(UUID uUID, Vec3 vec, PistonSites.Layout layout) {
         if (this.identity != null) {
            return this.identity.equals(uUID);
         } else {
            double pushProjection = PistonMotion.project(this.start, vec, layout.push());
            double sideProjection = PistonMotion.project(this.start, vec, layout.push().getClockWise());
            if (!(pushProjection < -2.4414062E-4F) && !(pushProjection > 1.020244140625) && !(Math.abs(sideProjection) > 2.4414062E-4F) && !(Math.abs(vec.y - this.start.y) > 2.4414062E-4F)
               )
             {
               this.identity = uUID;
               return true;
            } else {
               return false;
            }
         }
      }

      public boolean sample(PistonSites.Layout layout, UUID uUID, Vec3 vec, long gameTick, boolean pistonFinished) {
         return this.sample(layout, uUID, vec, gameTick, pistonFinished, false);
      }

      public boolean sample(PistonSites.Layout layout, UUID uUID, Vec3 vec, long gameTick, boolean pistonFinished, boolean pistonExtended) {
         if (this.identity == null || !this.identity.equals(uUID)) {
            return false;
         }

         if (this.tick == gameTick) {
            return this.settled;
         }

         boolean matchesLast = this.last != null && vec.distanceToSqr(this.last) <= 5.9604645E-8F;
         boolean matchesExpected = this.expected != null && vec.distanceToSqr(this.expected) <= 5.9604645E-8F;
         boolean pushActive = pistonFinished || pistonExtended && matchesExpected;
         this.moved = this.moved | (pushActive && PistonMotion.project(this.start, vec, layout.push()) > 0.05);
         this.settled = this.moved && PistonMotion.inCorridor(layout, vec) && (matchesLast && pistonFinished || matchesExpected && pushActive);
         this.tick = gameTick;
         this.last = vec;
         return this.settled;
      }
   }
}

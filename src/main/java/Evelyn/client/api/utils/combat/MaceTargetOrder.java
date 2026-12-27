package Evelyn.client.api.utils.combat;

public final class MaceTargetOrder {
   private MaceTargetOrder() {
   }

   public static boolean prefer(boolean preferLowerHealth, float candidateHealth, float currentHealth, int priorityDelta, double candidateDistanceSqr, double currentDistanceSqr) {
      if (preferLowerHealth) {
         boolean finite = Float.isFinite(candidateHealth);
         boolean finite2 = Float.isFinite(currentHealth);
         if (finite != finite2) {
            return finite;
         }

         if (finite) {
            if (candidateHealth < currentHealth) {
               return true;
            }

            if (candidateHealth > currentHealth) {
               return false;
            }
         }
      }

      if (priorityDelta != 0) {
         return priorityDelta < 0;
      }

      double candidateDistance = Double.isFinite(candidateDistanceSqr) ? candidateDistanceSqr : Double.POSITIVE_INFINITY;
      double currentDistance = Double.isFinite(currentDistanceSqr) ? currentDistanceSqr : Double.POSITIVE_INFINITY;
      return candidateDistance < currentDistance;
   }
}

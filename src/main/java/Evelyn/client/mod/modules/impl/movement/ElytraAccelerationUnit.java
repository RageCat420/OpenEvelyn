package Evelyn.client.mod.modules.impl.movement;

enum ElytraAccelerationUnit {
   Milliseconds(1.0),
   Seconds(1000.0);

   private final double milliseconds;

   ElytraAccelerationUnit(double milliseconds) {
      this.milliseconds = milliseconds;
   }

   double perMillisecond(double value) {
      return value / this.milliseconds;
   }

   double convert(double value, ElytraAccelerationUnit destination) {
      return this.perMillisecond(value) * destination.milliseconds;
   }
}

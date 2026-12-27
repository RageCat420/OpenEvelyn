package Evelyn.visual.event.events;

import Evelyn.visual.event.CancellableEvent;

public final class MouseScrollEvent extends CancellableEvent {
   private final double horizontal;
   private final double vertical;
   private final double x;
   private final double y;
   private final double rawX;
   private final double rawY;

   public MouseScrollEvent(double var1, double var3, double var5, double var7, double var9, double var11) {
      this.horizontal = var1;
      this.vertical = var3;
      this.x = var5;
      this.y = var7;
      this.rawX = var9;
      this.rawY = var11;
   }

   public double horizontal() {
      return this.horizontal;
   }

   public double vertical() {
      return this.vertical;
   }

   public double x() {
      return this.x;
   }

   public double y() {
      return this.y;
   }

   public double rawX() {
      return this.rawX;
   }

   public double rawY() {
      return this.rawY;
   }
}

package Evelyn.visual.event.events;

import Evelyn.visual.event.CancellableEvent;

public final class MouseScrollEvent extends CancellableEvent {
   private final double horizontal;
   private final double vertical;
   private final double x;
   private final double y;
   private final double rawX;
   private final double rawY;

   public MouseScrollEvent(double x0, double verticalScroll, double min, double max, double rawXPos, double rawYPos) {
      this.horizontal = x0;
      this.vertical = verticalScroll;
      this.x = min;
      this.y = max;
      this.rawX = rawXPos;
      this.rawY = rawYPos;
   }

   public double horizontal() {
      return this.horizontal;
   }

   public double vertical() {
      return this.vertical;
   }

   public double scaledX() {
      return this.x;
   }

   public double scaledY() {
      return this.y;
   }

   public double rawX() {
      return this.rawX;
   }

   public double rawY() {
      return this.rawY;
   }
}

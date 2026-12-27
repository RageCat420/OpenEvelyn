package Evelyn.visual.event.events;

import Evelyn.visual.event.CancellableEvent;

public final class MouseButtonEvent extends CancellableEvent {
   private final int button;
   private final int action;
   private final int modifiers;
   private final double x;
   private final double y;
   private final double rawX;
   private final double rawY;

   public MouseButtonEvent(int x2, int action, int z) {
      this(x2, action, z, Double.NaN, Double.NaN, Double.NaN, Double.NaN);
   }

   public MouseButtonEvent(int buttonId, int actionType, int modifierFlags, double x2, double y2, double z, double rawYPos) {
      this.button = buttonId;
      this.action = actionType;
      this.modifiers = modifierFlags;
      this.x = x2;
      this.y = y2;
      this.rawX = z;
      this.rawY = rawYPos;
   }

   public int button() {
      return this.button;
   }

   public int action() {
      return this.action;
   }

   public int modifiers() {
      return this.modifiers;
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

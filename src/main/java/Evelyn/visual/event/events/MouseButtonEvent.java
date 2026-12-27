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

   public MouseButtonEvent(int var1, int var2, int var3) {
      this(var1, var2, var3, Double.NaN, Double.NaN, Double.NaN, Double.NaN);
   }

   public MouseButtonEvent(int var1, int var2, int var3, double var4, double var6, double var8, double var10) {
      this.button = var1;
      this.action = var2;
      this.modifiers = var3;
      this.x = var4;
      this.y = var6;
      this.rawX = var8;
      this.rawY = var10;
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

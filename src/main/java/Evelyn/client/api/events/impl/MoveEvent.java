package Evelyn.client.api.events.impl;

import Evelyn.client.api.events.Event;

public class MoveEvent extends Event {
   private static final MoveEvent instance = new MoveEvent();
   public boolean modify;
   private boolean horizontalModified;
   private double x;
   private double y;
   private double z;

   private MoveEvent() {
   }

   public static MoveEvent get(double var0, double var2, double var4) {
      instance.modify = false;
      instance.horizontalModified = false;
      instance.x = var0;
      instance.y = var2;
      instance.z = var4;
      instance.setCancelled(false);
      return instance;
   }

   public double getX() {
      return this.x;
   }

   public void setX(double var1) {
      this.modify = true;
      this.horizontalModified = true;
      this.x = var1;
   }

   public double getY() {
      return this.y;
   }

   public void setY(double var1) {
      this.modify = true;
      this.y = var1;
   }

   public double getZ() {
      return this.z;
   }

   public void setZ(double var1) {
      this.modify = true;
      this.horizontalModified = true;
      this.z = var1;
   }

   public boolean isHorizontalModified() {
      return this.horizontalModified;
   }
}

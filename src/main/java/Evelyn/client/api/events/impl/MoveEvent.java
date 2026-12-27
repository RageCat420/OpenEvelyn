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

   public static MoveEvent get(double newX, double newY, double newZ) {
      instance.modify = false;
      instance.horizontalModified = false;
      instance.x = newX;
      instance.y = newY;
      instance.z = newZ;
      instance.setCancelled(false);
      return instance;
   }

   public double getX() {
      return this.x;
   }

   public void setX(double x2) {
      this.modify = true;
      this.horizontalModified = true;
      this.x = x2;
   }

   public double getY() {
      return this.y;
   }

   public void setY(double y2) {
      this.modify = true;
      this.y = y2;
   }

   public double getZ() {
      return this.z;
   }

   public void setZ(double z2) {
      this.modify = true;
      this.horizontalModified = true;
      this.z = z2;
   }

   public boolean isHorizontalModified() {
      return this.horizontalModified;
   }
}

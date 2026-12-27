package Evelyn.client.api.events.impl;

import Evelyn.client.api.events.Event;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;

public class RemoveFireworkEvent extends Event {
   public static final RemoveFireworkEvent instance = new RemoveFireworkEvent();
   private FireworkRocketEntity entity;

   private RemoveFireworkEvent() {
   }

   public static RemoveFireworkEvent get(FireworkRocketEntity entity) {
      instance.entity = entity;
      instance.setCancelled(false);
      return instance;
   }

   public FireworkRocketEntity getRocketEntity() {
      return this.entity;
   }
}

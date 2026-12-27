package Evelyn.visual.event.events;

import Evelyn.visual.event.Event;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class AttackEvent extends Event {
   private final Player attacker;
   private final Entity target;

   public AttackEvent(Player targetPlayer, Entity entity) {
      this.attacker = targetPlayer;
      this.target = entity;
   }

   public Player getAttacker() {
      return this.attacker;
   }

   public Entity getTarget() {
      return this.target;
   }
}

package Evelyn.client.mod.modules.impl.combat.crystal;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class CrystalData<T> {
   private T value;
   private Vec3 crystalVec;
   private LivingEntity target;
   private double damageToTarget;
   private double damageToPlayer;
   private final long startTime = System.currentTimeMillis();
   private boolean active = true;

   public CrystalData(T payload, Vec3 crystalVec, LivingEntity target, double damageToTarget, double damageToPlayer) {
      this.value = payload;
      this.crystalVec = crystalVec;
      this.target = target;
      this.damageToTarget = damageToTarget;
      this.damageToPlayer = damageToPlayer;
   }

   public T getValue() {
      return this.value;
   }

   public Vec3 getCrystalVec() {
      return this.crystalVec;
   }

   public LivingEntity getTarget() {
      return this.target;
   }

   public double getDamageToTarget() {
      return this.damageToTarget;
   }

   public double getDamageToPlayer() {
      return this.damageToPlayer;
   }

   public long getStartTime() {
      return this.startTime;
   }

   public boolean isActive() {
      return this.active;
   }

   public void setInactive() {
      this.active = false;
   }

   public void setDamageToTarget(double damageToTarget) {
      this.damageToTarget = damageToTarget;
   }

   public void setDamageToPlayer(double damageToPlayer) {
      this.damageToPlayer = damageToPlayer;
   }

   public static class Immediate<T> extends CrystalData<T> {
      private final String tag;

      public Immediate(String tag, T payload, Vec3 crystalVec, LivingEntity target, float damageToTarget, float damageToPlayer) {
         super(payload, crystalVec, target, damageToTarget, damageToPlayer);
         this.tag = tag;
      }

      public String getTag() {
         return this.tag;
      }
   }
}

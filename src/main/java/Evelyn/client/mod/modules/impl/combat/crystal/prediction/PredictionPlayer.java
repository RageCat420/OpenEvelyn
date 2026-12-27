package Evelyn.client.mod.modules.impl.combat.crystal.prediction;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Entity.MovementEmission;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class PredictionPlayer extends RemotePlayer {
   private final Player source;

   PredictionPlayer(ClientLevel level, GameProfile profile, Player source) {
      super(level, profile);
      this.source = source;
   }

   static PredictionPlayer create(Player source) {
      if (source != null && source.level() instanceof ClientLevel level) {
         PredictionPlayer prediction = new PredictionPlayer(level, source.getGameProfile(), source);
         prediction.copyStateFrom(source);
         return prediction;
      } else {
         return null;
      }
   }

   void copyStateFrom(Player source) {
      this.copyPosition(source);
      this.setPose(source.getPose());
      this.setYHeadRot(source.getYHeadRot());
      this.setYBodyRot(source.yBodyRot);
      this.setOnGround(source.onGround());
      this.setShiftKeyDown(source.isShiftKeyDown());
      this.setSprinting(source.isSprinting());
      this.setSwimming(source.isSwimming());
      this.setNoGravity(source.isNoGravity());
      this.setDeltaMovement(source.getDeltaMovement());
      this.getAbilities().flying = source.getAbilities().flying;
      this.getAbilities().mayfly = source.getAbilities().mayfly;
      this.getAbilities().instabuild = source.getAbilities().instabuild;
      this.getAbilities().invulnerable = source.getAbilities().invulnerable;
   }

   void copyStateFrom(PredictionPlayer source) {
      this.copyPosition(source);
      this.setPose(source.getPose());
      this.setYHeadRot(source.getYHeadRot());
      this.setYBodyRot(source.yBodyRot);
      this.setOnGround(source.onGround());
      this.setShiftKeyDown(source.isShiftKeyDown());
      this.setSprinting(source.isSprinting());
      this.setSwimming(source.isSwimming());
      this.setNoGravity(source.isNoGravity());
      this.setDeltaMovement(source.getDeltaMovement());
      this.getAbilities().flying = source.getAbilities().flying;
      this.getAbilities().mayfly = source.getAbilities().mayfly;
      this.getAbilities().instabuild = source.getAbilities().instabuild;
      this.getAbilities().invulnerable = source.getAbilities().invulnerable;
   }

   void moveTo(Vec3 position) {
      this.setPos(position);
   }

   void travelWithInput(Vec3 input) {
      this.travel(input);
   }

   void moveOneTick(Vec3 velocity) {
      this.move(MoverType.SELF, velocity);
      this.clearMovementThisTick();
   }

   protected boolean isLocalClientAuthoritative() {
      return true;
   }

   public boolean canSimulateMovement() {
      return true;
   }

   protected MovementEmission getMovementEmission() {
      return MovementEmission.NONE;
   }

   public float getSpeed() {
      return this.source == null ? super.getSpeed() : (float)this.source.getAttributeValue(Attributes.MOVEMENT_SPEED);
   }

   public double getAttributeValue(Holder<Attribute> attribute) {
      return this.source == null ? super.getAttributeValue(attribute) : this.source.getAttributeValue(attribute);
   }

   public int getArmorValue() {
      return this.source == null ? super.getArmorValue() : this.source.getArmorValue();
   }

   public MobEffectInstance getEffect(Holder<MobEffect> effect) {
      return this.source == null ? super.getEffect(effect) : this.source.getEffect(effect);
   }

   public ItemStack getItemBySlot(EquipmentSlot slot) {
      return this.source == null ? super.getItemBySlot(slot) : this.source.getItemBySlot(slot);
   }

   public boolean isSpectator() {
      return false;
   }

   public boolean isCreative() {
      return false;
   }
}

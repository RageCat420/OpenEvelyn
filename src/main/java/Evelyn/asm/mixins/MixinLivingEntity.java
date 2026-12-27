package Evelyn.asm.mixins;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.Event;
import Evelyn.client.api.events.impl.JumpEvent;
import Evelyn.client.api.events.impl.SprintEvent;
import Evelyn.client.mod.modules.impl.movement.ElytraFlight;
import Evelyn.client.mod.modules.impl.movement.ElytraFlightPlus;
import Evelyn.client.mod.modules.impl.movement.NoSlow;
import Evelyn.client.mod.modules.impl.movement.Speed;
import Evelyn.client.mod.modules.impl.movement.Velocity;
import Evelyn.client.mod.modules.impl.player.AntiEffects;
import Evelyn.client.mod.modules.impl.render.ViewModel;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity extends Entity {
   @Final
   @Shadow
   private static AttributeModifier SPEED_MODIFIER_SPRINTING;
   @Unique
   private long lastLerp = 0L;

   public MixinLivingEntity(EntityType<?> type, Level world) {
      super(type, world);
   }

   @Shadow
   @Nullable
   public AttributeInstance getAttribute(Holder<Attribute> attribute) {
      return this.getAttributes().getInstance(attribute);
   }

   @Shadow
   public AttributeMap getAttributes() {
      return null;
   }

   @Shadow
   public abstract void remove(RemovalReason removalReason);

   @Inject(method = "getCurrentSwingDuration", at = @At("HEAD"), cancellable = true)
   private void getArmSwingAnimationEnd(CallbackInfoReturnable<Integer> info) {
      if (ViewModel.INSTANCE != null && ViewModel.INSTANCE.isOn() && ViewModel.INSTANCE.slowAnimation.getValue()) {
         info.setReturnValue(ViewModel.INSTANCE.slowAnimationVal.getValueInt());
      }
   }

   @Redirect(
      method = "getEffectiveGravity",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;hasEffect(Lnet/minecraft/core/Holder;)Z")
   )
   private boolean travelEffectHook(LivingEntity instance, Holder<MobEffect> effect) {
      if (instance == Minecraft.getInstance().player && AntiEffects.INSTANCE != null && AntiEffects.INSTANCE.isOn()) {
         if (effect == MobEffects.SLOW_FALLING && AntiEffects.INSTANCE.slowFalling.getValue()) {
            return false;
         }

         if (effect == MobEffects.LEVITATION && AntiEffects.INSTANCE.levitation.getValue()) {
            return false;
         }
      }

      return instance.hasEffect(effect);
   }

   @Redirect(
      method = "handleRelativeFrictionAndCalculateMovement",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;onClimbable()Z"),
      require = 0
   )
   public boolean climbingHook(LivingEntity instance) {
      return Velocity.INSTANCE != null
            && Velocity.INSTANCE.isOn()
            && Velocity.INSTANCE.noClimb.getValue()
            && LivingEntity.class.cast(this) == Minecraft.getInstance().player
         ? false
         : instance.onClimbable();
   }

   @Redirect(method = "handleOnClimbable", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;onClimbable()Z"), require = 0)
   public boolean climbingHook2(LivingEntity instance) {
      return NoSlow.INSTANCE != null && NoSlow.INSTANCE.climb() && LivingEntity.class.cast(this) == Minecraft.getInstance().player
         ? false
         : instance.onClimbable();
   }

   @Inject(method = "getFallFlyingTicks", at = @At("HEAD"), cancellable = true)
   private void getFallFlyingTicksHook(CallbackInfoReturnable<Integer> cir) {
      if (LivingEntity.class.cast(this) == Minecraft.getInstance().player) {
         if (ElytraFlight.INSTANCE != null && ElytraFlight.INSTANCE.isNoAnimationActive()
            || ElytraFlightPlus.INSTANCE != null && ElytraFlightPlus.INSTANCE.shouldSkipAnimation()) {
            cir.setReturnValue(0);
            return;
         }

         if (Speed.INSTANCE != null && Speed.INSTANCE.isElytraNoAnimation()) {
            cir.setReturnValue(0);
         }
      }
   }

   @Inject(method = "getDimensions", at = @At("HEAD"), cancellable = true)
   private void getDimensionsHook(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
      if (LivingEntity.class.cast(this) == Minecraft.getInstance().player) {
         if (ElytraFlight.INSTANCE != null && ElytraFlight.INSTANCE.isNoAnimationActive()
            || ElytraFlightPlus.INSTANCE != null && ElytraFlightPlus.INSTANCE.shouldSkipAnimation()) {
            cir.setReturnValue(EntityDimensions.scalable(0.6F, 1.8F));
            return;
         }

         if (Speed.INSTANCE != null && Speed.INSTANCE.isElytraNoAnimation()) {
            cir.setReturnValue(EntityDimensions.scalable(0.6F, 1.8F));
         }
      }
   }

   @Inject(method = "setSprinting", at = @At("HEAD"), cancellable = true)
   public void setSprintingHook(boolean sprinting, CallbackInfo ci) {
      if (LivingEntity.class.cast(this) == Minecraft.getInstance().player) {
         SprintEvent event = SprintEvent.get();
         FlowerClient.EVENT_BUS.post(event);
         if (event.isCancelled()) {
            ci.cancel();
            sprinting = event.isSprint();
            super.setSprinting(sprinting);
            AttributeInstance entityAttributeInstance = this.getAttribute(Attributes.MOVEMENT_SPEED);
            entityAttributeInstance.removeModifier(SPEED_MODIFIER_SPRINTING.id());
            if (sprinting) {
               entityAttributeInstance.addTransientModifier(SPEED_MODIFIER_SPRINTING);
            }
         }
      }
   }

   @Inject(method = "jumpFromGround", at = @At("HEAD"))
   private void onJumpPre(CallbackInfo ci) {
      if ((Object)this instanceof Player) {
         FlowerClient.EVENT_BUS.post(JumpEvent.get(Event.Stage.Pre));
      }
   }

   @Inject(method = "jumpFromGround", at = @At("RETURN"))
   private void onJumpPost(CallbackInfo ci) {
      if ((Object)this instanceof Player) {
         FlowerClient.EVENT_BUS.post(JumpEvent.get(Event.Stage.Post));
      }
   }

   @Redirect(
      method = "travelInAir",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/LivingEntity;getEffect(Lnet/minecraft/core/Holder;)Lnet/minecraft/world/effect/MobEffectInstance;"
      )
   )
   private MobEffectInstance flower$ignoreLevitation(LivingEntity entity, Holder<MobEffect> effect) {
      AntiEffects module = AntiEffects.INSTANCE;
      return module != null && module.isOn() && module.levitation.getValue() && effect == MobEffects.LEVITATION ? null : entity.getEffect(effect);
   }
}

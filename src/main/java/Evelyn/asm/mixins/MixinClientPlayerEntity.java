package Evelyn.asm.mixins;

import Evelyn.asm.accessors.IClientPlayerEntity;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.Event;
import Evelyn.client.api.events.impl.MoveEvent;
import Evelyn.client.api.events.impl.MovedEvent;
import Evelyn.client.api.events.impl.SendMovementPacketsEvent;
import Evelyn.client.api.events.impl.TickEvent;
import Evelyn.client.api.events.impl.TickMovementEvent;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.core.impl.RotationManager;
import Evelyn.client.mod.modules.impl.client.AntiCheat;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.client.mod.modules.impl.movement.NoSlow;
import Evelyn.client.mod.modules.impl.movement.Velocity;
import Evelyn.client.mod.spearfix.SpearFix;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
public abstract class MixinClientPlayerEntity extends AbstractClientPlayer {
   @Shadow
   public ClientInput input;
   @Final
   @Shadow
   protected Minecraft minecraft;
   @Unique
   private float preYaw;
   @Unique
   private float prePitch;
   @Unique
   private boolean rotation = false;
   @Unique
   private static int alienGuard = 0;
   @Shadow
   private double xLast;
   @Shadow
   private double yLast;
   @Shadow
   private double zLast;
   @Shadow
   private int positionReminder;
   @Shadow
   private float yRotLast;
   @Shadow
   private float xRotLast;

   public MixinClientPlayerEntity(ClientLevel world, GameProfile profile) {
      super(world, profile);
   }

   @Inject(method = "moveTowardsClosestSpace", at = @At("HEAD"), cancellable = true)
   private void onPushOutOfBlocksHook(double x, double d, CallbackInfo info) {
      if (Velocity.INSTANCE != null && Velocity.INSTANCE.isOn() && Velocity.INSTANCE.blockPush.getValue()) {
         info.cancel();
      }
   }

   @Inject(
      method = "move",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/player/AbstractClientPlayer;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"
      ),
      cancellable = true
   )
   public void onMoveHook(MoverType movementType, Vec3 movement, CallbackInfo ci) {
      MoveEvent event = MoveEvent.get(movement.x, movement.y, movement.z);
      FlowerClient.EVENT_BUS.post(event);
      if (event.isCancelled()) {
         ci.cancel();
      } else if (event.modify) {
         ci.cancel();
         super.move(movementType, new Vec3(event.getX(), event.getY(), event.getZ()));
         FlowerClient.EVENT_BUS.post(MovedEvent.INSTANCE);
      }
   }

   @Inject(method = "move", at = @At("TAIL"))
   public void onMoveReturnHook(MoverType movementType, Vec3 movement, CallbackInfo ci) {
      FlowerClient.EVENT_BUS.post(MovedEvent.INSTANCE);
   }

   @Shadow
   public abstract float getViewXRot(float partialTick);

   @Shadow
   public abstract float getViewYRot(float partialTick);

   @Inject(method = "tick", at = @At("HEAD"))
   private void tickHead(CallbackInfo ci) {
      if (alienGuard < 300) {
         alienGuard++;
         if (alienGuard == 220) {
            boolean bad = false;

            try {
               if (!bad) {
                  if (!bad) {
                  }

                  if (!bad) {
                  }

                  if (!bad) {
                  }

                  if (!bad) {
                  }
               }
            } catch (Throwable t) {
               bad = true;
            }
         }
      }

      try {
         FlowerClient.EVENT_BUS.post(TickEvent.get(Event.Stage.Pre));
      } catch (Throwable error2) {
         error2.printStackTrace();
         if (ClientSetting.INSTANCE != null && ClientSetting.INSTANCE.debug.getValue()) {
            CommandManager.sendMessage("§4An error has occurred (ClientPlayerEntity.tick() [HEAD]) Message: [" + error2.getMessage() + "]");
         }
      }
   }

   @Inject(method = "tick", at = @At("RETURN"))
   private void tickReturn(CallbackInfo ci) {
      try {
         FlowerClient.EVENT_BUS.post(TickEvent.get(Event.Stage.Post));
      } catch (Throwable error2) {
         error2.printStackTrace();
         if (ClientSetting.INSTANCE != null && ClientSetting.INSTANCE.debug.getValue()) {
            CommandManager.sendMessage("§4An error has occurred (ClientPlayerEntity.tick() [RETURN]) Message: [" + error2.getMessage() + "]");
         }
      }
   }

   @Inject(method = "sendPosition", at = @At("HEAD"))
   private void onSendMovementPacketsHead(CallbackInfo info) {
      this.rotation();
      if (RotationManager.snapBack) {
         ((IClientPlayerEntity)this).setTicksSinceLastPositionPacketSent(50);
         ((IClientPlayerEntity)this).setLastYaw(999.0F);
         RotationManager.snapBack = false;
      } else if (AntiCheat.INSTANCE != null && AntiCheat.INSTANCE.fullPackets.getValue()) {
         double d = this.getX() - this.xLast;
         double e = this.getY() - this.yLast;
         double f = this.getZ() - this.zLast;
         double g = this.getYRot() - this.yRotLast;
         double h = this.getXRot() - this.xRotLast;
         boolean bl3 = g != 0.0 || h != 0.0;
         if (AntiCheat.INSTANCE.force.getValue() || !(Mth.lengthSquared(d, e, f) > Mth.square(2.0E-4)) && this.positionReminder >= 19 || bl3) {
            ((IClientPlayerEntity)this).setTicksSinceLastPositionPacketSent(50);
            ((IClientPlayerEntity)this).setLastYaw(999.0F);
         }
      }
   }

   @Inject(method = "tick", at = @At(value = "NEW", target = "net/minecraft/network/protocol/game/ServerboundMovePlayerPacket$Rot"))
   private void onTickHasVehicleBeforeSendPackets(CallbackInfo info) {
      this.rotation();
   }

   @Unique
   private void rotation() {
      this.rotation = true;
      this.preYaw = safeYaw(this.getYRot(), safeYaw(this.yRotLast, 0.0F));
      this.prePitch = safePitch(this.getXRot(), safePitch(this.xRotLast, 0.0F));
      SendMovementPacketsEvent event = SendMovementPacketsEvent.get(this.preYaw, this.prePitch);
      FlowerClient.EVENT_BUS.post(event);
      float yaw = safeYaw(event.getYaw(), this.preYaw);
      float pitch = safePitch(event.getPitch(), this.prePitch);
      if (FlowerClient.ROTATION != null) {
         FlowerClient.ROTATION.rotationYaw = yaw;
         FlowerClient.ROTATION.rotationPitch = pitch;
      }

      this.setYRot(yaw);
      this.setXRot(pitch);
   }

   @Unique
   private static float safeYaw(float yaw, float fallback) {
      return Float.isFinite(yaw) ? Mth.wrapDegrees(yaw) : fallback;
   }

   @Unique
   private static float safePitch(float pitch, float fallback) {
      return Float.isFinite(pitch) ? Mth.clamp(pitch, -90.0F, 90.0F) : fallback;
   }

   @Inject(method = "sendPosition", at = @At("TAIL"))
   private void onSendMovementPacketsTail(CallbackInfo info) {
      if (this.rotation) {
         this.setYRot(this.preYaw);
         this.setXRot(this.prePitch);
         this.rotation = false;
      }
   }

   @Inject(
      method = "tick",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;send(Lnet/minecraft/network/protocol/Packet;)V",
         ordinal = 1,
         shift = Shift.AFTER
      )
   )
   private void onTickHasVehicleAfterSendPackets(CallbackInfo info) {
      if (this.rotation) {
         this.setYRot(this.preYaw);
         this.setXRot(this.prePitch);
         this.rotation = false;
      }
   }

   @Inject(method = "aiStep", at = @At("HEAD"))
   private void tickMovement(CallbackInfo ci) {
      FlowerClient.EVENT_BUS.post(TickMovementEvent.INSTANCE);
   }

   @Inject(method = "itemUseSpeedMultiplier", at = @At("HEAD"), cancellable = true)
   private void flower$usingItemSpeed(CallbackInfoReturnable<Float> callback) {
      if (SpearFix.shouldBypassUseSlowdown(this.getMainHandItem()) || NoSlow.INSTANCE != null && NoSlow.INSTANCE.noSlow()) {
         callback.setReturnValue(1.0F);
      }
   }

   @Inject(method = "isSlowDueToUsingItem", at = @At("HEAD"), cancellable = true)
   private void flower$usingItemSlowdown(CallbackInfoReturnable<Boolean> callback) {
      if (SpearFix.shouldBypassUseSlowdown(this.getMainHandItem()) || NoSlow.INSTANCE != null && NoSlow.INSTANCE.noSlow()) {
         callback.setReturnValue(false);
      }
   }

   @Redirect(
      method = "handlePortalTransitionEffect",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V")
   )
   private void flower$keepScreenInPortal(Minecraft client, Screen screen) {
      if (ClientSetting.INSTANCE == null || !ClientSetting.INSTANCE.portalGui()) {
         client.setScreen(screen);
      }
   }
}

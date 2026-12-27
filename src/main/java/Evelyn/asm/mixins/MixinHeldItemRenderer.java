package Evelyn.asm.mixins;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.HeldItemRendererEvent;
import Evelyn.client.mod.modules.impl.combat.CrystalBot;
import Evelyn.client.mod.modules.impl.render.BlockHit;
import Evelyn.client.mod.modules.impl.render.KnifeSkin;
import Evelyn.client.mod.modules.impl.render.ViewModel;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class MixinHeldItemRenderer {
   @Final
   @Shadow
   private Minecraft minecraft;
   @Unique
   private boolean flower$blockHitHand;

   @Inject(method = "swingArm", at = @At("HEAD"), cancellable = true)
   private void flower$blockHitSwing(float swing, PoseStack pose, int direction, HumanoidArm arm, CallbackInfo ci) {
      BlockHit module = BlockHit.INSTANCE;
      if (this.flower$blockHitHand && module != null && module.isOn() && module.transform(pose, arm, swing)) {
         ci.cancel();
      }
   }

   @Inject(method = "applyItemArmAttackTransform", at = @At("HEAD"), cancellable = true)
   private void onApplySwingOffset(PoseStack matrices, HumanoidArm arm, float swingProgress, CallbackInfo ci) {
      ViewModel viewModel = ViewModel.INSTANCE;
      if (viewModel != null && viewModel.isOn() && viewModel.noSway.getValue()) {
         int i = arm == HumanoidArm.RIGHT ? 1 : -1;
         float f = Mth.sin(swingProgress * swingProgress * (float) Math.PI);
         matrices.mulPose(Axis.YP.rotationDegrees(i * (45.0F + f * -20.0F)));
         float g = Mth.sin(Mth.sqrt(swingProgress) * (float) Math.PI);
         matrices.mulPose(Axis.ZP.rotationDegrees(i * g * -20.0F));
         matrices.mulPose(Axis.XP.rotationDegrees(g * -80.0F));
         matrices.mulPose(Axis.YP.rotationDegrees(i * -45.0F));
         ci.cancel();
      }
   }

   @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getItemSwapScale(F)F"))
   private float removeAttackCooldownDip(LocalPlayer player, float baseTime) {
      ViewModel viewModel = ViewModel.INSTANCE;
      return viewModel != null && viewModel.isOn() && viewModel.noAttackCooldownAnimation.getValue() ? 1.0F : player.getItemSwapScale(baseTime);
   }

   @Inject(method = "applyEatTransform", at = @At("HEAD"), cancellable = true)
   private void removeEatOrDrinkBob(PoseStack matrices, float tickDelta, HumanoidArm arm, ItemStack stack, Player player, CallbackInfo ci) {
      ViewModel viewModel = ViewModel.INSTANCE;
      if (viewModel != null && viewModel.isOn() && viewModel.noEatBob.getValue()) {
         float useTimeLeft = player.getUseItemRemainingTicks() - tickDelta + 1.0F;
         float remaining = useTimeLeft / stack.getUseDuration(player);
         float poseProgress = 1.0F - (float)Math.pow(remaining, 27.0);
         int direction = arm == HumanoidArm.RIGHT ? 1 : -1;
         matrices.translate(poseProgress * 0.6F * direction, poseProgress * -0.5F, 0.0F);
         matrices.mulPose(Axis.YP.rotationDegrees(direction * poseProgress * 90.0F));
         matrices.mulPose(Axis.XP.rotationDegrees(poseProgress * 10.0F));
         matrices.mulPose(Axis.ZP.rotationDegrees(direction * poseProgress * 30.0F));
         ci.cancel();
      }
   }

   @Inject(
      method = "renderArmWithItem",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"
      )
   )
   private void onRenderItem(
      AbstractClientPlayer player,
      float tickDelta,
      float pitch,
      InteractionHand hand,
      float swingProgress,
      ItemStack item,
      float equipProgress,
      PoseStack matrices,
      SubmitNodeCollector vertexConsumers,
      int light,
      CallbackInfo ci
   ) {
      HeldItemRendererEvent event = HeldItemRendererEvent.get(hand, item, equipProgress, matrices);
      FlowerClient.EVENT_BUS.post(event);
   }

   @WrapMethod(method = "renderArmWithItem")
   private void renderHand(
      AbstractClientPlayer player,
      float partialTick,
      float pitch,
      InteractionHand hand,
      float swing,
      ItemStack stack,
      float equip,
      PoseStack pose,
      SubmitNodeCollector nodes,
      int light,
      Operation<Void> original
   ) {
      if (hand == InteractionHand.MAIN_HAND && CrystalBot.INSTANCE != null) {
         ItemStack spoof = CrystalBot.INSTANCE.getSpoofItem();
         if (spoof != null) {
            stack = spoof;
         }
      }

      ViewModel module = ViewModel.INSTANCE;
      boolean noSway = module != null && module.isOn() && module.noSway.getValue();
      boolean previousBlockHit = this.flower$blockHitHand;
      this.flower$blockHitHand = BlockHit.INSTANCE != null && BlockHit.INSTANCE.applies(player, hand, stack);
      if (noSway) {
         pose.pushPose();
      }

      try {
         if (noSway && this.minecraft.player != null) {
            float x = (this.minecraft.player.getViewXRot(partialTick) - Mth.lerp(partialTick, this.minecraft.player.xBobO, this.minecraft.player.xBob)) * 0.1F;
            float y = (this.minecraft.player.getViewYRot(partialTick) - Mth.lerp(partialTick, this.minecraft.player.yBobO, this.minecraft.player.yBob)) * 0.1F;
            pose.mulPose(Axis.XP.rotationDegrees(-x));
            pose.mulPose(Axis.YP.rotationDegrees(-y));
         }

         if (!KnifeSkin.draw(player, partialTick, hand, swing, stack, pose, nodes, light)) {
            original.call(new Object[]{player, partialTick, pitch, hand, swing, stack, equip, pose, nodes, light});
         }
      } finally {
         this.flower$blockHitHand = previousBlockHit;
         if (noSway) {
            pose.popPose();
         }
      }
   }
}

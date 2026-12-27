package Evelyn.asm.mixins;

import Evelyn.client.api.utils.render.EntityRenderMetadata;
import Evelyn.client.api.utils.render.LivingAppearance;
import Evelyn.client.core.impl.RotationManager;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.client.mod.modules.impl.render.ModelModify;
import Evelyn.client.mod.modules.impl.render.NameTags;
import Evelyn.client.mod.modules.impl.render.NoRender;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class MixinEntityRenderer {
   @ModifyReturnValue(method = "getShadowRadius", at = @At("RETURN"))
   private float itemShadow(float original, EntityRenderState state) {
      NoRender module = NoRender.INSTANCE;
      return state instanceof ItemEntityRenderState && module != null && module.isOn() && module.fastItem.getValue() && !module.castShadow.getValue()
         ? 0.0F
         : original;
   }

   @Inject(
      method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;",
      at = @At("RETURN")
   )
   private void associateEntity(Entity entity, float partialTick, CallbackInfoReturnable<EntityRenderState> cir) {
      EntityRenderState state = (EntityRenderState)cir.getReturnValue();
      EntityRenderMetadata metadata = (EntityRenderMetadata)state;
      metadata.flowerEntity(entity);
      metadata.flowerProne(false);
      metadata.flowerOpacity(1.0F);
      LocalPlayer player = Minecraft.getInstance().player;
      if (entity == player) {
         if (state instanceof LivingEntityRenderState living && ClientSetting.INSTANCE != null && ClientSetting.INSTANCE.rotations.getValue()) {
            LivingAppearance.rotations(
               living,
               partialTick,
               RotationManager.getPrevRenderYawOffset(),
               RotationManager.getRenderYawOffset(),
               RotationManager.getPrevRotationYawHead(),
               RotationManager.getRotationYawHead(),
               RotationManager.getPrevRenderPitch(),
               RotationManager.getRenderPitch()
            );
         }

         ModelModify modifier = ModelModify.INSTANCE;
         if (state instanceof HumanoidRenderState humanoid && modifier != null && modifier.isOn()) {
            LivingAppearance.pose(humanoid, entity.isShiftKeyDown(), modifier.isSneak(), modifier.isSit(), modifier.isSwim() || modifier.isProne());
            metadata.flowerProne(modifier.isProne() && !entity.isShiftKeyDown());
         }
      } else if (entity instanceof Player
         && !entity.isInvisible()
         && player != null
         && NoRender.INSTANCE != null
         && NoRender.INSTANCE.isOn()
         && NoRender.INSTANCE.antiPlayerCollision.getValue()) {
         metadata.flowerOpacity(LivingAppearance.collisionOpacity(player.distanceToSqr(entity.position())));
      }
   }

   @Inject(
      method = "submitNameDisplay(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;I)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void customNameTag(EntityRenderState state, PoseStack matrices, SubmitNodeCollector nodes, CameraRenderState camera, int offset, CallbackInfo ci) {
      if (((EntityRenderMetadata)state).flowerEntity() instanceof Player && NameTags.INSTANCE != null && NameTags.INSTANCE.isOn()) {
         ci.cancel();
      }
   }
}

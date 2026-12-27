package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.render.CrystalChams;
import Evelyn.client.mod.modules.impl.render.CrystalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.object.crystal.EndCrystalModel;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EndCrystalModel.class)
public class MixinEndCrystalModel {
   @Shadow
   @Final
   public ModelPart outerGlass;
   @Shadow
   @Final
   public ModelPart innerGlass;
   @Shadow
   @Final
   public ModelPart cube;
   @Shadow
   @Final
   public ModelPart base;
   @Unique
   private EndCrystalRenderState evelyn$current;
   @Unique
   private float[] evelyn$before;
   @Unique
   private boolean[] evelyn$drawBefore;
   @Unique
   private boolean evelyn$owned;

   @Redirect(
      method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/EndCrystalRenderState;)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EndCrystalRenderer;getY(F)F")
   )
   private float bobHeight(float age) {
      CrystalChams crystalChams = CrystalChams.INSTANCE;
      if (crystalChams != null && crystalChams.applies(this.evelyn$current)) {
         return crystalChams.bobY(age);
      }

      CrystalModel crystalModel = CrystalModel.INSTANCE;
      return crystalModel != null && crystalModel.isOn() ? crystalModel.getYOffset(age) : EndCrystalRenderer.getY(age);
   }

   @ModifyVariable(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/EndCrystalRenderState;)V", at = @At("STORE"), ordinal = 0)
   private float crystalRotation(float degrees) {
      CrystalChams crystalChams = CrystalChams.INSTANCE;
      if (crystalChams != null && crystalChams.applies(this.evelyn$current)) {
         return crystalChams.spin.getValue() ? degrees * crystalChams.spinSpeed.getValueFloat() : degrees;
      }

      CrystalModel crystalModel = CrystalModel.INSTANCE;
      return crystalModel != null && crystalModel.isOn() ? crystalModel.transformRotation(degrees) : degrees;
   }

   @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/EndCrystalRenderState;)V", at = @At("HEAD"))
   private void evelyn$capture(EndCrystalRenderState endCrystalRenderState, CallbackInfo callbackInfo) {
      if (this.evelyn$owned) {
         ModelPart[] array = new ModelPart[]{this.outerGlass, this.innerGlass, this.cube, this.base};

         for (int index = 0; index < array.length; index++) {
            ModelPart modelPart = array[index];
            int offset = index * 4;
            modelPart.xScale = this.evelyn$before[offset];
            modelPart.yScale = this.evelyn$before[offset + 1];
            modelPart.zScale = this.evelyn$before[offset + 2];
            modelPart.y = this.evelyn$before[offset + 3];
            modelPart.skipDraw = this.evelyn$drawBefore[index];
         }

         this.evelyn$owned = false;
      }

      this.evelyn$current = endCrystalRenderState;
   }

   @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/EndCrystalRenderState;)V", at = @At("TAIL"))
   private void evelyn$layers(EndCrystalRenderState endCrystalRenderState, CallbackInfo callbackInfo) {
      CrystalChams crystalChams = CrystalChams.INSTANCE;
      if (crystalChams != null && crystalChams.applies(endCrystalRenderState)) {
         if (this.evelyn$before == null) {
            this.evelyn$before = new float[16];
            this.evelyn$drawBefore = new boolean[4];
         }

         ModelPart[] array = new ModelPart[]{this.outerGlass, this.innerGlass, this.cube, this.base};

         for (int index2 = 0; index2 < array.length; index2++) {
            ModelPart modelPart = array[index2];
            int offset = index2 * 4;
            this.evelyn$before[offset] = modelPart.xScale;
            this.evelyn$before[offset + 1] = modelPart.yScale;
            this.evelyn$before[offset + 2] = modelPart.zScale;
            this.evelyn$before[offset + 3] = modelPart.y;
            this.evelyn$drawBefore[index2] = modelPart.skipDraw;
         }

         this.evelyn$owned = true;
         float outerScale = crystalChams.transformScale(0);
         float innerScale = crystalChams.transformScale(1);
         float coreScale = crystalChams.transformScale(2);
         float[] array2 = new float[]{outerScale, innerScale / outerScale, coreScale / innerScale, crystalChams.transformScale(3)};

         for (int index = 0; index < array.length; index++) {
            ModelPart modelPart2 = array[index];
            modelPart2.xScale = modelPart2.xScale * array2[index];
            modelPart2.yScale = modelPart2.yScale * array2[index];
            modelPart2.zScale = modelPart2.zScale * array2[index];
            modelPart2.skipDraw = !crystalChams.vanilla(index);
         }

         if (crystalChams.baseHeight.getValue()) {
            this.outerGlass.y = this.outerGlass.y + crystalChams.baseHeightOffset.getValueFloat() * 8.0F;
         }
      }
   }
}

package Evelyn.asm.mixins;

import Evelyn.client.api.utils.render.EntityRenderScope;
import Evelyn.client.api.utils.render.ItemSubmissionMetadata;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage.ItemSubmit;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(SubmitNodeCollection.class)
public class MixinSubmitNodeCollection {
   @ModifyVariable(method = {"submitModel", "submitModelPart", "submitBlockModel", "submitCustomGeometry"}, at = @At("HEAD"), argsOnly = true)
   private RenderType visibleEntityType(RenderType original) {
      return EntityRenderScope.renderType(original);
   }

   @ModifyExpressionValue(method = "submitItem", at = @At(value = "NEW", target = "net/minecraft/client/renderer/SubmitNodeStorage$ItemSubmit"))
   private ItemSubmit itemAppearance(ItemSubmit submit) {
      ((ItemSubmissionMetadata)(Object)submit).flowerAppearance(EntityRenderScope.visible(), EntityRenderScope.color());
      return submit;
   }
}

package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.render.NoRender;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.EquipmentClientInfo.LayerType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EquipmentLayerRenderer.class)
public abstract class MixinArmorFeatureRenderer {
   @WrapOperation(
      method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/OrderedSubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/TextureAtlasSprite;ILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V"
      )
   )
   private void flower$filterArmor(
      OrderedSubmitNodeCollector collector,
      Model<?> model,
      Object state,
      PoseStack pose,
      RenderType type,
      int light,
      int overlay,
      int color,
      TextureAtlasSprite sprite,
      int outline,
      CrumblingOverlay crumbling,
      Operation<Void> original,
      @Local(argsOnly = true) LayerType layer
   ) {
      NoRender noRender = NoRender.INSTANCE;
      boolean humanoid = layer == LayerType.HUMANOID || layer == LayerType.HUMANOID_LEGGINGS || layer == LayerType.HUMANOID_BABY;
      if (humanoid && noRender != null && noRender.isOn()) {
         if (type == RenderTypes.armorEntityGlint()) {
            if (noRender.armorGlint.getValue()) {
               return;
            }
         } else if (sprite != null) {
            if (noRender.armorTrim.getValue()) {
               return;
            }
         } else if (noRender.armorParts.getValue()) {
            return;
         }
      }

      original.call(new Object[]{collector, model, state, pose, type, light, overlay, color, sprite, outline, crumbling});
   }
}

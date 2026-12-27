package Evelyn.asm.mixins;

import Evelyn.client.api.utils.render.EntityRenderScope;
import Evelyn.client.api.utils.render.WorldLightmap;
import Evelyn.client.mod.modules.impl.render.Chams;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ItemInHandRenderer.class)
public class MixinHandColor {
   @WrapMethod(method = "renderHandsWithItems")
   private void coloredHands(float partialTick, PoseStack pose, SubmitNodeCollector nodes, LocalPlayer player, int light, Operation<Void> original) {
      Chams module = Chams.INSTANCE;
      int color = module != null && module.isOn() && module.hand.booleanValue ? module.hand.getValue().getRGB() : -1;

      try (EntityRenderScope scope = EntityRenderScope.enter(false, WorldLightmap.modelTint(color))) {
         original.call(new Object[]{partialTick, pose, nodes, player, light});
      }
   }
}

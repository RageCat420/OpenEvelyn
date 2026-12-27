package Evelyn.asm.mixins;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.RenderEntityEvent;
import Evelyn.client.api.utils.render.EntityRenderMetadata;
import Evelyn.client.api.utils.render.EntityRenderScope;
import Evelyn.client.api.utils.render.WorldLightmap;
import Evelyn.client.mod.modules.impl.combat.CrystalBot;
import Evelyn.client.mod.modules.impl.misc.KillEffect;
import Evelyn.client.mod.modules.impl.render.Chams;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(EntityRenderDispatcher.class)
public class MixinEntityRenderDispatcher {
   @WrapMethod(method = "submit")
   private void submitEntity(
      EntityRenderState state, CameraRenderState camera, double x, double y, double z, PoseStack matrices, SubmitNodeCollector nodes, Operation<Void> original
   ) {
      Entity entity = ((EntityRenderMetadata)state).flowerEntity();
      if (entity != null) {
         if (entity instanceof EndCrystal && CrystalBot.INSTANCE != null && CrystalBot.INSTANCE.isHiddenCrystal(entity.getId())) {
            return;
         }

         RenderEntityEvent event = FlowerClient.EVENT_BUS.post(RenderEntityEvent.get(entity));
         if (event.isCancelled()) {
            return;
         }

         if (entity instanceof LivingEntity living && KillEffect.INSTANCE != null && KillEffect.INSTANCE.shouldHideDeathRender(living)) {
            return;
         }
      }

      boolean throughWall = entity != null
         && Chams.INSTANCE != null
         && Chams.INSTANCE.isOn()
         && Chams.INSTANCE.throughWall.getValue()
         && Chams.INSTANCE.chams(entity);
      int tint = WorldLightmap.modelTint(EntityRenderScope.color());
      if (throughWall == EntityRenderScope.visible() && tint == EntityRenderScope.color()) {
         original.call(new Object[]{state, camera, x, y, z, matrices, nodes});
      } else {
         try (EntityRenderScope scope = EntityRenderScope.enter(throughWall, tint)) {
            original.call(new Object[]{state, camera, x, y, z, matrices, nodes});
         }
      }
   }
}

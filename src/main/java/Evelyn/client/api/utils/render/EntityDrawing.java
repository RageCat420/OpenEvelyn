package Evelyn.client.api.utils.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class EntityDrawing {
   private EntityDrawing() {
   }

   public static void draw(Entity entity, PoseStack matrices, float partialTick) {
      submit(entity, matrices, partialTick);
      Minecraft.getInstance().gameRenderer.getFeatureRenderDispatcher().renderAllFeatures();
   }

   public static void submit(Entity entity, PoseStack matrices, float partialTick) {
      Minecraft client = Minecraft.getInstance();
      EntityRenderState state = client.getEntityRenderDispatcher().extractEntity(entity, partialTick);
      CameraRenderState camera = client.gameRenderer.getGameRenderState().levelRenderState.cameraRenderState;
      FeatureRenderDispatcher features = client.gameRenderer.getFeatureRenderDispatcher();
      Vec3 position = client.gameRenderer.getMainCamera().position();
      client.getEntityRenderDispatcher()
         .submit(state, camera, state.x - position.x, state.y - position.y, state.z - position.z, matrices, features.getSubmitNodeStorage());
   }
}

package Evelyn.client.api.utils.render;

import Evelyn.asm.accessors.ILivingEntity;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.math.MathUtil;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import java.awt.Color;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelPart.Cube;
import net.minecraft.client.model.geom.ModelPart.Polygon;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public class ModelPlayer extends PlayerModel {
   public final Player player;
   private static final Vector4f pos1 = new Vector4f();
   private static final Vector4f pos2 = new Vector4f();
   private static final Vector4f pos3 = new Vector4f();
   private static final Vector4f pos4 = new Vector4f();

   public ModelPlayer(Player player) {
      super(Wrapper.mc.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
      this.player = player;
      this.leftPants.visible = this.rightPants.visible = this.leftSleeve.visible = this.rightSleeve.visible = this.jacket.visible = this.hat.visible = false;
   }

   public void render(PoseStack matrices, ColorSetting fill, ColorSetting line) {
      this.render(
         matrices,
         fill,
         line,
         1.0,
         0.0,
         1.0,
         0.0,
         false,
         false
      );
   }

   public void render(
      PoseStack matrices, ColorSetting fill, ColorSetting line, double alpha, double yOffset, double scale, double yaw, boolean noLimb, boolean forceSneaking
   ) {
      double x = this.player.getX() - Wrapper.mc.getEntityRenderDispatcher().camera.position().x();
      double y = this.player.getY() - Wrapper.mc.getEntityRenderDispatcher().camera.position().y() + yOffset;
      double z = this.player.getZ() - Wrapper.mc.getEntityRenderDispatcher().camera.position().z();
      matrices.pushPose();
      matrices.translate((float)x, (float)y, (float)z);
      matrices.mulPose(Axis.YP.rotation(MathUtil.rad(180.0F - this.player.yBodyRot + (float)yaw)));
      float j = ((ILivingEntity)this.player).getLeaningPitch();
      if (this.player.isFallFlying()) {
         float k = this.player.getXRot();
         float l = this.player.getFallFlyingTicks() + this.player.yBodyRot + (float)yaw;
         float m = Mth.clamp(l * l / 100.0F, 0.0F, 1.0F);
         if (!this.player.isAutoSpinAttack()) {
            matrices.mulPose(Axis.XP.rotationDegrees(m * (-90.0F - k)));
         }

         Vec3 vec3d = this.player.getViewVector(1.0F);
         Vec3 vec3d2 = this.player.getDeltaMovement();
         double d = vec3d2.horizontalDistanceSqr();
         double e = vec3d.horizontalDistanceSqr();
         if (d > 0.0 && e > 0.0) {
            double n = (vec3d2.x * vec3d.x + vec3d2.z * vec3d.z) / Math.sqrt(d * e);
            double o = vec3d2.x * vec3d.z - vec3d2.z * vec3d.x;
            matrices.mulPose(Axis.YP.rotation((float)(Math.signum(o) * Math.acos(n))));
         }
      } else if (j > 0.0F) {
         float kx = this.player.getXRot();
         float lx = this.player.isInWater() ? -90.0F - kx : -90.0F;
         float mx = Mth.lerp(j, 0.0F, lx);
         matrices.mulPose(Axis.XP.rotationDegrees(mx));
         if (this.player.isVisuallySwimming()) {
            matrices.translate(0.0F, -1.0F, 0.3F);
         }
      }

      matrices.scale(-1.0F, -1.0F, 1.0F);
      matrices.translate(0.0F, -1.401F, 0.0F);
      matrices.scale(
         (float)scale * 0.93F, (float)scale * 0.93F, (float)scale * 0.93F
      );
      this.flower$setupPose(noLimb, forceSneaking, this.player.isPassenger());
      render(matrices, this.head, fill, line, alpha, false);
      render(matrices, this.body, fill, line, alpha, false);
      render(matrices, this.rightArm, fill, line, alpha, false);
      render(matrices, this.leftArm, fill, line, alpha, false);
      render(matrices, this.rightLeg, fill, line, alpha, false);
      render(matrices, this.leftLeg, fill, line, alpha, false);
      matrices.popPose();
   }

   public void renderPieces(
      PoseStack matrices,
      ColorSetting fill,
      ColorSetting line,
      double alpha,
      double yOffset,
      double scale,
      double yaw,
      double separation,
      double angleDegrees,
      double splitLength,
      double splitElapsedSeconds,
      double groundDrop
   ) {
      double x = this.player.getX() - Wrapper.mc.getEntityRenderDispatcher().camera.position().x();
      double y = this.player.getY() - Wrapper.mc.getEntityRenderDispatcher().camera.position().y() + yOffset;
      double z = this.player.getZ() - Wrapper.mc.getEntityRenderDispatcher().camera.position().z();
      matrices.pushPose();
      matrices.translate((float)x, (float)y, (float)z);
      matrices.mulPose(Axis.YP.rotation(MathUtil.rad(180.0F - this.player.yBodyRot + (float)yaw)));
      matrices.scale(-1.0F, -1.0F, 1.0F);
      matrices.translate(0.0F, -1.401F, 0.0F);
      matrices.scale(
         (float)scale * 0.93F, (float)scale * 0.93F, (float)scale * 0.93F
      );
      this.flower$setupPose(true, false, false);
      double spread = Mth.clamp(separation, 0.0, 1.0);
      double angle = Math.toRadians(angleDegrees);
      double directionX = Math.cos(angle);
      double directionY = -Math.sin(angle);
      double fallTime = Math.max(0.0, splitElapsedSeconds - 0.12);
      double gravityDistance = 4.9 * fallTime * fallTime;
      renderFallingPiece(
         matrices,
         this.head,
         fill,
         line,
         alpha,
         spread,
         directionX,
         directionY,
         splitLength,
         gravityDistance,
         groundDrop,
         -1.0,
         1.4,
         0.18,
         -58.0
      );
      renderFallingPiece(
         matrices,
         this.body,
         fill,
         line,
         alpha,
         spread,
         directionX,
         directionY,
         splitLength,
         gravityDistance,
         groundDrop,
         0.18,
         0.72,
         -0.08,
         24.0
      );
      renderFallingPiece(
         matrices,
         this.rightArm,
         fill,
         line,
         alpha,
         spread,
         directionX,
         directionY,
         splitLength,
         gravityDistance,
         groundDrop,
         -0.78,
         0.74,
         0.34,
         -76.0
      );
      renderFallingPiece(
         matrices,
         this.leftArm,
         fill,
         line,
         alpha,
         spread,
         directionX,
         directionY,
         splitLength,
         gravityDistance,
         groundDrop,
         0.92,
         0.74,
         -0.32,
         82.0
      );
      renderFallingPiece(
         matrices,
         this.rightLeg,
         fill,
         line,
         alpha,
         spread,
         directionX,
         directionY,
         splitLength,
         gravityDistance,
         groundDrop,
         -0.46,
         0.06,
         0.22,
         -38.0
      );
      renderFallingPiece(
         matrices,
         this.leftLeg,
         fill,
         line,
         alpha,
         spread,
         directionX,
         directionY,
         splitLength,
         gravityDistance,
         groundDrop,
         0.58,
         0.06,
         -0.2,
         44.0
      );
      matrices.popPose();
   }

   private static void renderFallingPiece(
      PoseStack matrices,
      ModelPart part,
      ColorSetting fill,
      ColorSetting line,
      double alpha,
      double spread,
      double directionX,
      double directionY,
      double splitLength,
      double gravityDistance,
      double groundDrop,
      double side,
      double restingDrop,
      double depth,
      double finalRoll
   ) {
      double burstX = directionX * splitLength * side * spread;
      double burstY = directionY * splitLength * side * spread;
      double restingY = groundDrop + restingDrop;
      burstY = Math.min(burstY, restingY);
      double targetFall = Math.max(0.0, restingY - burstY);
      double fall = Math.min(targetFall, gravityDistance);
      double fallProgress = targetFall <= 1e-05
         ? 1.0
         : Mth.clamp(fall / targetFall, 0.0, 1.0);
      matrices.pushPose();
      matrices.translate(burstX, burstY + fall, depth * splitLength * spread);
      part.translateAndRotate(matrices);
      matrices.mulPose(Axis.ZP.rotationDegrees((float)(finalRoll * fallProgress * spread)));

      for (Cube cuboid : part.cubes) {
         render(matrices, cuboid, fill, line, alpha, false);
      }

      for (ModelPart child : part.children.values()) {
         render(matrices, child, fill, line, alpha, false);
      }

      matrices.popPose();
   }

   public static void render(PoseStack matrices, ModelPart part, ColorSetting fill, ColorSetting line, double alpha, boolean texture) {
      if (part.visible && (!part.cubes.isEmpty() || !part.children.isEmpty())) {
         matrices.pushPose();
         part.translateAndRotate(matrices);

         for (Cube cuboid : part.cubes) {
            render(matrices, cuboid, fill, line, alpha, texture);
         }

         for (ModelPart child : part.children.values()) {
            render(matrices, child, fill, line, alpha, texture);
         }

         matrices.popPose();
      }
   }

   public static void render(PoseStack matrices, Cube cuboid, ColorSetting fill, ColorSetting line, double alpha, boolean texture) {
      Matrix4f matrix = matrices.last().pose();

      for (Polygon quad : cuboid.polygons) {
         pos1.set(
            quad.vertices()[0].x() / 16.0F,
            quad.vertices()[0].y() / 16.0F,
            quad.vertices()[0].z() / 16.0F,
            1.0F
         );
         pos1.mul(matrix);
         pos2.set(
            quad.vertices()[1].x() / 16.0F,
            quad.vertices()[1].y() / 16.0F,
            quad.vertices()[1].z() / 16.0F,
            1.0F
         );
         pos2.mul(matrix);
         pos3.set(
            quad.vertices()[2].x() / 16.0F,
            quad.vertices()[2].y() / 16.0F,
            quad.vertices()[2].z() / 16.0F,
            1.0F
         );
         pos3.mul(matrix);
         pos4.set(
            quad.vertices()[3].x() / 16.0F,
            quad.vertices()[3].y() / 16.0F,
            quad.vertices()[3].z() / 16.0F,
            1.0F
         );
         pos4.mul(matrix);
         if (fill.booleanValue) {
            Color color = fill.getValue();
            float a = (float)(color.getAlpha() / 255.0F * alpha);
            float r = color.getRed() / 255.0F;
            float g = color.getGreen() / 255.0F;
            float b = color.getBlue() / 255.0F;
            BufferBuilder buffer = Tesselator.getInstance()
               .begin(Mode.QUADS, texture ? DefaultVertexFormat.POSITION_TEX_COLOR : DefaultVertexFormat.POSITION_COLOR);
            buffer.addVertex(pos1.x, pos1.y, pos1.z).setUv(quad.vertices()[0].u(), quad.vertices()[0].v()).setColor(r, g, b, a);
            buffer.addVertex(pos2.x, pos2.y, pos2.z).setUv(quad.vertices()[1].u(), quad.vertices()[1].v()).setColor(r, g, b, a);
            buffer.addVertex(pos2.x, pos2.y, pos2.z).setUv(quad.vertices()[1].u(), quad.vertices()[1].v()).setColor(r, g, b, a);
            buffer.addVertex(pos3.x, pos3.y, pos3.z).setUv(quad.vertices()[2].u(), quad.vertices()[2].v()).setColor(r, g, b, a);
            buffer.addVertex(pos3.x, pos3.y, pos3.z).setUv(quad.vertices()[2].u(), quad.vertices()[2].v()).setColor(r, g, b, a);
            buffer.addVertex(pos4.x, pos4.y, pos4.z).setUv(quad.vertices()[3].u(), quad.vertices()[3].v()).setColor(r, g, b, a);
            buffer.addVertex(pos1.x, pos1.y, pos1.z).setUv(quad.vertices()[0].u(), quad.vertices()[0].v()).setColor(r, g, b, a);
            buffer.addVertex(pos1.x, pos1.y, pos1.z).setUv(quad.vertices()[0].u(), quad.vertices()[0].v()).setColor(r, g, b, a);
            flower$drawMesh(buffer.build(), texture);
         }

         if (line.booleanValue) {
            Color color = line.getValue();
            float a = (float)(color.getAlpha() / 255.0F * alpha);
            float r = color.getRed() / 255.0F;
            float g = color.getGreen() / 255.0F;
            float b = color.getBlue() / 255.0F;
            BufferBuilder buffer = Tesselator.getInstance()
               .begin(Mode.DEBUG_LINES, texture ? DefaultVertexFormat.POSITION_TEX_COLOR : DefaultVertexFormat.POSITION_COLOR);
            buffer.addVertex(pos1.x, pos1.y, pos1.z).setUv(quad.vertices()[0].u(), quad.vertices()[0].v()).setColor(r, g, b, a);
            buffer.addVertex(pos2.x, pos2.y, pos2.z).setUv(quad.vertices()[1].u(), quad.vertices()[1].v()).setColor(r, g, b, a);
            buffer.addVertex(pos2.x, pos2.y, pos2.z).setUv(quad.vertices()[1].u(), quad.vertices()[1].v()).setColor(r, g, b, a);
            buffer.addVertex(pos3.x, pos3.y, pos3.z).setUv(quad.vertices()[2].u(), quad.vertices()[2].v()).setColor(r, g, b, a);
            buffer.addVertex(pos3.x, pos3.y, pos3.z).setUv(quad.vertices()[2].u(), quad.vertices()[2].v()).setColor(r, g, b, a);
            buffer.addVertex(pos4.x, pos4.y, pos4.z).setUv(quad.vertices()[3].u(), quad.vertices()[3].v()).setColor(r, g, b, a);
            buffer.addVertex(pos4.x, pos4.y, pos4.z).setUv(quad.vertices()[3].u(), quad.vertices()[3].v()).setColor(r, g, b, a);
            buffer.addVertex(pos1.x, pos1.y, pos1.z).setUv(quad.vertices()[0].u(), quad.vertices()[0].v()).setColor(r, g, b, a);
            flower$drawMesh(buffer.build(), texture);
         }
      }
   }

   private void flower$setupPose(boolean noLimb, boolean forceSneaking, boolean riding) {
      float partialTick = Wrapper.mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
      AvatarRenderState state;
      if (this.player instanceof AbstractClientPlayer) {
         state = (AvatarRenderState)Wrapper.mc.getEntityRenderDispatcher().extractEntity(this.player, partialTick);
      } else {
         state = new AvatarRenderState();
         state.mainArm = this.player.getMainArm();
         state.attackArm = this.player.getMainArm();
         state.walkAnimationPos = this.player.walkAnimation.position();
         state.walkAnimationSpeed = this.player.walkAnimation.speed();
         state.swimAmount = this.player.getSwimAmount(partialTick);
         state.isFallFlying = this.player.isFallFlying();
         state.isVisuallySwimming = this.player.isVisuallySwimming();
      }

      state.isCrouching = forceSneaking || this.player.isCrouching();
      state.isPassenger = riding;
      state.attackTime = this.player.getAttackAnim(1.0F);
      state.ageInTicks = this.player.tickCount;
      state.yRot = this.player.yHeadRot - this.player.yBodyRot;
      state.xRot = this.player.getXRot();
      if (noLimb) {
         state.walkAnimationPos = state.walkAnimationSpeed = 0.0F;
      }

      state.showHat = state.showJacket = state.showLeftPants = state.showRightPants = state.showLeftSleeve = state.showRightSleeve = false;
      this.setupAnim(state);
      this.getHead().offsetScale(new Vector3f(-0.05F, -0.05F, -0.05F));
   }

   private static void flower$drawMesh(MeshData mesh, boolean texture) {
      if (texture) {
         WorldDrawing.drawTexture(mesh, Wrapper.mc.player.getSkin().body().texturePath(), false);
      } else {
         WorldDrawing.draw(mesh, false);
      }
   }
}

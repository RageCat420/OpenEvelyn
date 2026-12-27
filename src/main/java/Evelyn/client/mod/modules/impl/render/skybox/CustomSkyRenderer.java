package Evelyn.client.mod.modules.impl.render.skybox;

import Evelyn.client.api.utils.render.StaticWorldMesh;
import Evelyn.client.api.utils.world.ClientTime;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.awt.Color;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class CustomSkyRenderer {
   private static final Identifier NEBULA_1 = Identifier.fromNamespaceAndPath("better_sky", "textures/sky/nebula_2.png");
   private static final Identifier NEBULA_2 = Identifier.fromNamespaceAndPath("better_sky", "textures/sky/nebula_3.png");
   private static final Identifier HORIZON = Identifier.fromNamespaceAndPath("better_sky", "textures/sky/nebula_1.png");
   private static final Identifier STARS = Identifier.fromNamespaceAndPath("better_sky", "textures/sky/stars.png");
   private static final Identifier FOG = Identifier.fromNamespaceAndPath("better_sky", "textures/sky/fog.png");
   private StaticWorldMesh nebula1;
   private StaticWorldMesh nebula2;
   private StaticWorldMesh horizon;
   private StaticWorldMesh stars1;
   private StaticWorldMesh stars2;
   private StaticWorldMesh stars3;
   private StaticWorldMesh stars4;
   private StaticWorldMesh fog;
   private Vector3f axis1;
   private Vector3f axis2;
   private Vector3f axis3;
   private Vector3f axis4;
   private boolean initialised;

   private void initialise() {
      if (!this.initialised) {
         this.initStars();
         LegacyRandomSource random = new LegacyRandomSource(131L);
         this.axis1 = new Vector3f(random.nextFloat(), random.nextFloat(), random.nextFloat());
         this.axis2 = new Vector3f(random.nextFloat(), random.nextFloat(), random.nextFloat());
         this.axis3 = new Vector3f(random.nextFloat(), random.nextFloat(), random.nextFloat());
         this.axis4 = new Vector3f(random.nextFloat(), random.nextFloat(), random.nextFloat());
         this.axis1.normalize();
         this.axis2.normalize();
         this.axis3.normalize();
         this.axis4.normalize();
         this.initialised = true;
      }
   }

   public void render(Level world, float tickDelta, Matrix4f positionMatrix, Matrix4f projectionMatrix) {
      this.render(world, tickDelta, null, positionMatrix, projectionMatrix);
   }

   private void render(Level world, float tickDelta, PoseStack inputMatrices, Matrix4f positionMatrix, Matrix4f projectionMatrix) {
      Skybox skybox = Skybox.INSTANCE;
      if (skybox != null && skybox.isOn()) {
         this.initialise();
         PoseStack matrices = inputMatrices;
         if (matrices == null) {
            matrices = new PoseStack();
            matrices.mulPose(positionMatrix);
         }

         float time = ((float)ClientTime.dayTime(world) + tickDelta) % 360000.0F * 1.7453292e-05F;
         float time2 = time * 2.0F;
         float time3 = time * 3.0F;
         float blindA = 1.0F - BackgroundInfo.blindness;
         float blind02 = blindA * 0.2F;
         float blind06 = blindA * 0.6F;
         Color horizonColor = skybox.horizonColor.getValue();
         Color nebula1Color = skybox.nebula1Color.getValue();
         Color nebula2Color = skybox.nebula2Color.getValue();
         Color uvStars1Color = skybox.uvStars1Color.getValue();
         Color uvStars2Color = skybox.uvStars2Color.getValue();
         Color stars1Color = skybox.stars1Color.getValue();
         Color stars2Color = skybox.stars2Color.getValue();
         if (blindA > 0.0F) {
            matrices.pushPose();
            matrices.mulPose(new Quaternionf().rotationXYZ(0.0F, time, 0.0F));
            this.renderBuffer(
               matrices,
               projectionMatrix,
               this.horizon,
               DefaultVertexFormat.POSITION_TEX_COLOR,
               horizonColor.getRed() / 255.0F,
               horizonColor.getGreen() / 255.0F,
               horizonColor.getBlue() / 255.0F,
               0.7F * blindA,
               HORIZON
            );
            matrices.popPose();
            matrices.pushPose();
            matrices.mulPose(new Quaternionf().rotationXYZ(0.0F, -time, 0.0F));
            this.renderBuffer(
               matrices,
               projectionMatrix,
               this.nebula1,
               DefaultVertexFormat.POSITION_TEX_COLOR,
               nebula1Color.getRed() / 255.0F,
               nebula1Color.getGreen() / 255.0F,
               nebula1Color.getBlue() / 255.0F,
               blind02,
               NEBULA_1
            );
            matrices.popPose();
            matrices.pushPose();
            matrices.mulPose(new Quaternionf().rotationXYZ(0.0F, time2, 0.0F));
            this.renderBuffer(
               matrices,
               projectionMatrix,
               this.nebula2,
               DefaultVertexFormat.POSITION_TEX_COLOR,
               nebula2Color.getRed() / 255.0F,
               nebula2Color.getGreen() / 255.0F,
               nebula2Color.getBlue() / 255.0F,
               blind02,
               NEBULA_2
            );
            matrices.popPose();
            if (skybox.stars.getValue()) {
               matrices.pushPose();
               matrices.mulPose(new Quaternionf().setAngleAxis(time, this.axis3.x, this.axis3.y, this.axis3.z));
               this.renderBuffer(
                  matrices,
                  projectionMatrix,
                  this.stars3,
                  DefaultVertexFormat.POSITION_TEX_COLOR,
                  uvStars1Color.getRed() / 255.0F,
                  uvStars1Color.getGreen() / 255.0F,
                  uvStars1Color.getBlue() / 255.0F,
                  blind06,
                  STARS
               );
               matrices.popPose();
               matrices.pushPose();
               matrices.mulPose(new Quaternionf().setAngleAxis(time2, this.axis4.x, this.axis4.y, this.axis4.z));
               this.renderBuffer(
                  matrices,
                  projectionMatrix,
                  this.stars4,
                  DefaultVertexFormat.POSITION_TEX_COLOR,
                  uvStars2Color.getRed() / 255.0F,
                  uvStars2Color.getGreen() / 255.0F,
                  uvStars2Color.getBlue() / 255.0F,
                  blind06,
                  STARS
               );
               matrices.popPose();
            }
         }

         float a = BackgroundInfo.fogDensity - 1.0F;
         if (a > 0.0F) {
            if (a > 1.0F) {
               a = 1.0F;
            }

            this.renderBuffer(
               matrices,
               projectionMatrix,
               this.fog,
               DefaultVertexFormat.POSITION_TEX_COLOR,
               BackgroundInfo.fogColorRed,
               BackgroundInfo.fogColorGreen,
               BackgroundInfo.fogColorBlue,
               a,
               FOG
            );
         }

         if (blindA > 0.0F && skybox.stars.getValue()) {
            matrices.pushPose();
            matrices.mulPose(new Quaternionf().setAngleAxis(time3, this.axis1.x, this.axis1.y, this.axis1.z));
            this.renderBuffer(
               matrices,
               projectionMatrix,
               this.stars1,
               DefaultVertexFormat.POSITION_COLOR,
               stars1Color.getRed() / 255.0F,
               stars1Color.getGreen() / 255.0F,
               stars1Color.getBlue() / 255.0F,
               blind06,
               null
            );
            matrices.popPose();
            matrices.pushPose();
            matrices.mulPose(new Quaternionf().setAngleAxis(time2, this.axis2.x, this.axis2.y, this.axis2.z));
            this.renderBuffer(
               matrices,
               projectionMatrix,
               this.stars2,
               DefaultVertexFormat.POSITION_COLOR,
               stars2Color.getRed() / 255.0F,
               stars2Color.getGreen() / 255.0F,
               stars2Color.getBlue() / 255.0F,
               blind06,
               null
            );
            matrices.popPose();
         }
      }
   }

   private void renderBuffer(
      PoseStack matrices, Matrix4f matrix4f, StaticWorldMesh buffer, VertexFormat format, float r, float g, float b, float a, Identifier texture
   ) {
      buffer.draw(matrices.last().pose(), texture, r, g, b, a);
   }

   private void initStars() {
      Tesselator tessellator = Tesselator.getInstance();
      this.stars1 = this.buildBuffer(
         tessellator, this.stars1, 0.1F, 0.3F, 3500, 41315L, this::makeStars
      );
      this.stars2 = this.buildBuffer(
         tessellator, this.stars2, 0.1F, 0.35F, 2000, 35151L, this::makeStars
      );
      this.stars3 = this.buildBuffer(
         tessellator, this.stars3, 0.4F, 1.2F, 1000, 61354L, this::makeUVStars
      );
      this.stars4 = this.buildBuffer(
         tessellator, this.stars4, 0.4F, 1.2F, 1000, 61355L, this::makeUVStars
      );
      this.nebula1 = this.buildBuffer(
         tessellator, this.nebula1, 40.0F, 60.0F, 30, 11515L, this::makeFarFog
      );
      this.nebula2 = this.buildBuffer(
         tessellator, this.nebula2, 40.0F, 60.0F, 10, 14151L, this::makeFarFog
      );
      this.horizon = this.buildBufferHorizon(tessellator, this.horizon);
      this.fog = this.buildBufferFog(tessellator, this.fog);
   }

   private StaticWorldMesh buildBuffer(
      Tesselator tessellator, StaticWorldMesh vertexBuffer, float minSize, float maxSize, int count, long seed, CustomSkyRenderer.BufferFunction fkt
   ) {
      if (vertexBuffer != null) {
         vertexBuffer.close();
      }

      return new StaticWorldMesh(fkt.make(tessellator, minSize, maxSize, count, seed).buildOrThrow());
   }

   private StaticWorldMesh buildBufferHorizon(Tesselator tessellator, StaticWorldMesh buffer) {
      return this.buildBuffer(
         tessellator,
         buffer,
         0.0F,
         0.0F,
         0,
         0L,
         (_builder, _minSize, _maxSize, _count, _seed) -> this.makeCylinder(_builder, 16, 50.0F, 100.0F)
      );
   }

   private StaticWorldMesh buildBufferFog(Tesselator tessellator, StaticWorldMesh buffer) {
      return this.buildBuffer(
         tessellator,
         buffer,
         0.0F,
         0.0F,
         0,
         0L,
         (_builder, _minSize, _maxSize, _count, _seed) -> this.makeCylinder(_builder, 16, 50.0F, 70.0F)
      );
   }

   private BufferBuilder makeStars(Tesselator tessellator, float minSize, float maxSize, int count, long seed) {
      LegacyRandomSource random = new LegacyRandomSource(seed);
      BufferBuilder buffer = tessellator.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

      for (int i = 0; i < count; i++) {
         float posX = random.nextFloat() * 2.0F - 1.0F;
         float posY = random.nextFloat() * 2.0F - 1.0F;
         float posZ = random.nextFloat() * 2.0F - 1.0F;
         float size = this.randRange(minSize, maxSize, random);
         float length = posX * posX + posY * posY + posZ * posZ;
         if (length < 1.0F && length > 0.001F) {
            length = 1.0F / (float)Math.sqrt(length);
            posX *= length;
            posY *= length;
            posZ *= length;
            float px = posX * 100.0F;
            float py = posY * 100.0F;
            float pz = posZ * 100.0F;
            float angle = (float)Math.atan2(posX, posZ);
            float sin1 = (float)Math.sin(angle);
            float cos1 = (float)Math.cos(angle);
            angle = (float)Math.atan2((float)Math.sqrt(posX * posX + posZ * posZ), posY);
            float sin2 = (float)Math.sin(angle);
            float cos2 = (float)Math.cos(angle);
            angle = random.nextFloat() * 3.1415927F * 2.0F;
            float sin3 = (float)Math.sin(angle);
            float cos3 = (float)Math.cos(angle);

            for (int index = 0; index < 4; index++) {
               float x = ((index & 2) - 1) * size;
               float y = ((index + 1 & 2) - 1) * size;
               float aa = x * cos3 - y * sin3;
               float ab = y * cos3 + x * sin3;
               float dy = aa * sin2 + 0.0F * cos2;
               float ae = 0.0F * sin2 - aa * cos2;
               float dx = ae * sin1 - ab * cos1;
               float dz = ab * sin1 + ae * cos1;
               buffer.addVertex(px + dx, py + dy, pz + dz).setColor(-1);
            }
         }
      }

      return buffer;
   }

   private BufferBuilder makeUVStars(Tesselator tessellator, float minSize, float maxSize, int count, long seed) {
      LegacyRandomSource random = new LegacyRandomSource(seed);
      BufferBuilder buffer = tessellator.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

      for (int i = 0; i < count; i++) {
         float posX = random.nextFloat() * 2.0F - 1.0F;
         float posY = random.nextFloat() * 2.0F - 1.0F;
         float posZ = random.nextFloat() * 2.0F - 1.0F;
         float size = this.randRange(minSize, maxSize, random);
         float length = posX * posX + posY * posY + posZ * posZ;
         if (length < 1.0F && length > 0.001F) {
            length = 1.0F / (float)Math.sqrt(length);
            posX *= length;
            posY *= length;
            posZ *= length;
            float px = posX * 100.0F;
            float py = posY * 100.0F;
            float pz = posZ * 100.0F;
            float angle = (float)Math.atan2(posX, posZ);
            float sin1 = (float)Math.sin(angle);
            float cos1 = (float)Math.cos(angle);
            angle = (float)Math.atan2((float)Math.sqrt(posX * posX + posZ * posZ), posY);
            float sin2 = (float)Math.sin(angle);
            float cos2 = (float)Math.cos(angle);
            angle = random.nextFloat() * 3.1415927F * 2.0F;
            float sin3 = (float)Math.sin(angle);
            float cos3 = (float)Math.cos(angle);
            float minV = random.nextInt(4) / 4.0F;

            for (int index = 0; index < 4; index++) {
               float x = ((index & 2) - 1) * size;
               float y = ((index + 1 & 2) - 1) * size;
               float aa = x * cos3 - y * sin3;
               float ab = y * cos3 + x * sin3;
               float dy = aa * sin2 + 0.0F * cos2;
               float ae = 0.0F * sin2 - aa * cos2;
               float dx = ae * sin1 - ab * cos1;
               float dz = ab * sin1 + ae * cos1;
               float texU = index >> 1 & 1;
               float texV = (index + 1 >> 1 & 1) / 4.0F + minV;
               buffer.addVertex(px + dx, py + dy, pz + dz).setColor(-1).setUv(texU, texV);
            }
         }
      }

      return buffer;
   }

   private BufferBuilder makeFarFog(Tesselator tessellator, float minSize, float maxSize, int count, long seed) {
      LegacyRandomSource random = new LegacyRandomSource(seed);
      BufferBuilder buffer = tessellator.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

      for (int i = 0; i < count; i++) {
         float posX = random.nextFloat() * 2.0F - 1.0F;
         float posY = random.nextFloat() - 0.5F;
         float posZ = random.nextFloat() * 2.0F - 1.0F;
         float size = this.randRange(minSize, maxSize, random);
         float length = posX * posX + posY * posY + posZ * posZ;
         float distance = 2.0F;
         if (length < 1.0F && length > 0.001F) {
            length = distance / (float)Math.sqrt(length);
            size *= distance;
            posX *= length;
            posY *= length;
            posZ *= length;
            float px = posX * 100.0F;
            float py = posY * 100.0F;
            float pz = posZ * 100.0F;
            float angle = (float)Math.atan2(posX, posZ);
            float sin1 = (float)Math.sin(angle);
            float cos1 = (float)Math.cos(angle);
            angle = (float)Math.atan2((float)Math.sqrt(posX * posX + posZ * posZ), posY);
            float sin2 = (float)Math.sin(angle);
            float cos2 = (float)Math.cos(angle);
            angle = random.nextFloat() * 3.1415927F * 2.0F;
            float sin3 = (float)Math.sin(angle);
            float cos3 = (float)Math.cos(angle);

            for (int index = 0; index < 4; index++) {
               float x = ((index & 2) - 1) * size;
               float y = ((index + 1 & 2) - 1) * size;
               float aa = x * cos3 - y * sin3;
               float ab = y * cos3 + x * sin3;
               float dy = aa * sin2 + 0.0F * cos2;
               float ae = 0.0F * sin2 - aa * cos2;
               float dx = ae * sin1 - ab * cos1;
               float dz = ab * sin1 + ae * cos1;
               float texU = index >> 1 & 1;
               float texV = index + 1 >> 1 & 1;
               buffer.addVertex(px + dx, py + dy, pz + dz).setColor(-1).setUv(texU, texV);
            }
         }
      }

      return buffer;
   }

   private BufferBuilder makeCylinder(Tesselator tessellator, int segments, float height, float radius) {
      BufferBuilder buffer = tessellator.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

      for (int i = 0; i < segments; i++) {
         float a1 = i * 3.1415927F * 2.0F / segments;
         float a2 = (i + 1) * 3.1415927F * 2.0F / segments;
         float px1 = (float)Math.sin(a1) * radius;
         float pz1 = (float)Math.cos(a1) * radius;
         float px2 = (float)Math.sin(a2) * radius;
         float pz2 = (float)Math.cos(a2) * radius;
         float u0 = (float)i / segments;
         float u1 = (float)(i + 1) / segments;
         buffer.addVertex(px1, -height, pz1).setColor(-1).setUv(u0, 0.0F);
         buffer.addVertex(px1, height, pz1).setColor(-1).setUv(u0, 1.0F);
         buffer.addVertex(px2, height, pz2).setColor(-1).setUv(u1, 1.0F);
         buffer.addVertex(px2, -height, pz2).setColor(-1).setUv(u1, 0.0F);
      }

      return buffer;
   }

   private float randRange(float min, float max, LegacyRandomSource random) {
      return min + random.nextFloat() * (max - min);
   }

   public void close() {
      for (StaticWorldMesh mesh : new StaticWorldMesh[]{this.nebula1, this.nebula2, this.horizon, this.stars1, this.stars2, this.stars3, this.stars4, this.fog}) {
         if (mesh != null) {
            mesh.close();
         }
      }

      this.nebula1 = this.nebula2 = this.horizon = this.stars1 = this.stars2 = this.stars3 = this.stars4 = this.fog = null;
      this.initialised = false;
   }

   @FunctionalInterface
   interface BufferFunction {
      BufferBuilder make(Tesselator tesselator, float minSize, float maxSize, int count, long seed);
   }
}

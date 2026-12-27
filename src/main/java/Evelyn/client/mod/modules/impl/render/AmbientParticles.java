package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.utils.render.WorldDrawing;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class AmbientParticles extends PortModule {
   public static AmbientParticles INSTANCE;
   public final BooleanSetting fireflies = this.add(new BooleanSetting("Fireflies", true));
   public final ColorSetting fireflyColor = this.add(new ColorSetting("FireflyColor", new Color(255, 236, 150, 255), () -> this.fireflies.getValue()));
   public final SliderSetting fireflyCount = this.add(new SliderSetting("FireflyCount", 60, 5, 200, () -> this.fireflies.getValue()));
   public final SliderSetting fireflySize = this.add(new SliderSetting("FireflySize", 3.0, 0.5, 15.0, 0.1, () -> this.fireflies.getValue()));
   public final BooleanSetting trails = this.add(new BooleanSetting("Trails", true, () -> this.fireflies.getValue()));
   public final SliderSetting trailLength = this.add(new SliderSetting("TrailLength", 10, 3, 20, () -> this.fireflies.getValue() && this.trails.getValue()));
   public final EnumSetting<AmbientParticles.Type> type = this.add(new EnumSetting<>("Type", AmbientParticles.Type.Snowflake));
   public final ColorSetting color = this.add(new ColorSetting("Color", new Color(255, 255, 255, 220), () -> this.type.getValue() != AmbientParticles.Type.Off));
   public final SliderSetting count = this.add(new SliderSetting("Count", 60, 10, 400, () -> this.type.getValue() != AmbientParticles.Type.Off));
   public final SliderSetting size = this.add(new SliderSetting("Size", 2.5, 0.5, 15.0, 0.1, () -> this.type.getValue() != AmbientParticles.Type.Off));
   public final EnumSetting<AmbientParticles.Physics> physics = this.add(
      new EnumSetting<>("Physics", AmbientParticles.Physics.Drop, () -> this.type.getValue() != AmbientParticles.Type.Off)
   );
   public final SliderSetting cullDist = this.add(new SliderSetting("CullDist", 34.0, 10.0, 64.0, 1.0).setSuffix("m"));
   private final Random random = new Random();
   private final List<AmbientParticles.Particle> flies = new ArrayList<>();
   private final List<AmbientParticles.Particle> drifting = new ArrayList<>();
   private Object level;

   public AmbientParticles() {
      super("AmbientParticles", "环境粒子");
      INSTANCE = this;
   }

   @Override
   public void onDisable() {
      this.flies.clear();
      this.drifting.clear();
   }

   private double between(double min, double max) {
      return min + this.random.nextDouble() * (max - min);
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost()) {
         if (Module.nullCheck()) {
            this.onDisable();
         } else {
            if (this.level != mc.level) {
               this.onDisable();
               this.level = mc.level;
            }

            Vec3 vec = mc.player.position();
            this.flies.removeIf(fireflyParticle -> {
               if (vec.distanceToSqr(fireflyParticle.x, fireflyParticle.y, fireflyParticle.z) > 2500.0) {
                  fireflyParticle.life -= 5;
               } else {
                  fireflyParticle.life = fireflyParticle.life - (mc.level.getBlockState(BlockPos.containing(fireflyParticle.x, fireflyParticle.y, fireflyParticle.z)).isAir() ? 1 : 10);
               }

               fireflyParticle.step();
               fireflyParticle.vx = fireflyParticle.vx * 0.96 + this.between(-0.012, 0.012);
               fireflyParticle.vy = fireflyParticle.vy * 0.96 + this.between(-0.008, 0.008);
               fireflyParticle.vz = fireflyParticle.vz * 0.96 + this.between(-0.012, 0.012);
               return fireflyParticle.life <= 0;
            });
            boolean physics2 = this.physics.getValue() == AmbientParticles.Physics.Drop;
            this.drifting.removeIf(driftParticle -> {
               driftParticle.life = driftParticle.life - (vec.distanceToSqr(driftParticle.x, driftParticle.y, driftParticle.z) > 4096.0 ? 9 : 1);
               driftParticle.step();
               driftParticle.vx *= 0.88;
               driftParticle.vz *= 0.88;
               driftParticle.vy = physics2 ? Math.max(-0.35, driftParticle.vy - 0.002) : driftParticle.vy * 0.88 - 5.0E-4;
               return driftParticle.life <= 0;
            });
            int firefliesValue = this.fireflies.getValue() ? this.fireflyCount.getValueInt() : 0;

            while (this.flies.size() > firefliesValue) {
               this.flies.remove(this.flies.size() - 1);
            }

            for (int index2 = 0; index2 < 8 && this.flies.size() < firefliesValue; index2++) {
               this.flies
                  .add(
                     new AmbientParticles.Particle(
                        vec.x + this.between(-30.0, 30.0),
                        vec.y + this.between(1.0, 14.0),
                        vec.z + this.between(-30.0, 30.0),
                        this.between(-0.15, 0.15),
                        this.between(-0.06, 0.06),
                        this.between(-0.15, 0.15),
                        120 + this.random.nextInt(161),
                        0.0F,
                        20
                     )
                  );
            }

            int typeValue = this.type.getValue() == AmbientParticles.Type.Off ? 0 : this.count.getValueInt();

            while (this.drifting.size() > typeValue) {
               this.drifting.remove(this.drifting.size() - 1);
            }

            for (int index = 0; index < 12 && this.drifting.size() < typeValue; index++) {
               this.drifting
                  .add(
                     new AmbientParticles.Particle(
                        vec.x + this.between(-30.0, 30.0),
                        vec.y + this.between(2.0, 24.0),
                        vec.z + this.between(-30.0, 30.0),
                        physics2 ? 0.0 : this.between(-0.3, 0.3),
                        physics2 ? this.between(-0.15, -0.04) : this.between(-0.08, 0.08),
                        physics2 ? 0.0 : this.between(-0.3, 0.3),
                        120 + this.random.nextInt(161),
                        this.random.nextFloat() * 360.0F,
                        0
                     )
                  );
            }
         }
      }
   }

   @Override
   public void onRender3D(PoseStack poseStack) {
      if (!Module.nullCheck() && this.level == mc.level) {
         float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
         AmbientParticles.Type type2 = this.type.getValue();
         if (type2 != AmbientParticles.Type.Off && !this.drifting.isEmpty()) {
            this.batch(poseStack, this.drifting, type2.texture, this.color.getValue(), this.size.getValueFloat() * 0.05F, partialTick, type2 == AmbientParticles.Type.Glow, 0);
         }

         if (this.fireflies.getValue() && !this.flies.isEmpty()) {
            this.batch(
               poseStack,
               this.flies,
               AmbientParticles.Type.Glow.texture,
               this.fireflyColor.getValue(),
               this.fireflySize.getValueFloat() * 0.05F,
               partialTick,
               true,
               this.trails.getValue() ? this.trailLength.getValueInt() : 0
            );
         }
      }
   }

   private void batch(PoseStack poseStack, List<AmbientParticles.Particle> list, Identifier id, Color color2, float sizeScale, float partialTick, boolean glow, int trailLength) {
      Vec3 vec = mc.gameRenderer.getMainCamera().position();
      Quaternionf quaternionf = new Quaternionf(mc.gameRenderer.getMainCamera().rotation());
      Vector3f vector3f = new Vector3f(mc.gameRenderer.getMainCamera().forwardVector());
      double cullDistValue = this.cullDist.getValue() * this.cullDist.getValue();
      float now = sizeScale * (0.9F + 0.1F * Mth.sin((float)(System.currentTimeMillis() % 4000L) / 2000.0F * (float) (Math.PI * 2)));
      BufferBuilder bufferBuilder = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      Vector3f vector3f3 = new Vector3f();
      Vector3f vector3f2 = new Vector3f();

      for (AmbientParticles.Particle particle : list) {
         double relX = Mth.lerp(partialTick, particle.ox, particle.x) - vec.x;
         double relY = Mth.lerp(partialTick, particle.oy, particle.y) - vec.y;
         double relZ = Mth.lerp(partialTick, particle.oz, particle.z) - vec.z;
         if (!(relX * relX + relY * relY + relZ * relZ > cullDistValue) && !(relX * vector3f.x + relY * vector3f.y + relZ * vector3f.z < -2.0)) {
            float alpha2 = particle.alpha();
            quaternionf.transform(vector3f3.set(1.0F, 0.0F, 0.0F).rotateZ(particle.roll * (float) (Math.PI / 180.0)));
            quaternionf.transform(vector3f2.set(0.0F, 1.0F, 0.0F).rotateZ(particle.roll * (float) (Math.PI / 180.0)));
            quad(bufferBuilder, poseStack, relX, relY, relZ, vector3f3, vector3f2, now, RenderPorts.argb(color2, alpha2));
            if (particle.trail != null) {
               int count2 = particle.trail.length / 3;
               int trailSegments = Math.min(trailLength, particle.trailSize);

               for (int index = 1; index <= trailSegments; index++) {
                  int trailIndex = ((particle.trailHead - index) % count2 + count2) % count2 * 3;
                  float trailFade = 1.0F - (float)index / (trailSegments + 1);
                  quad(
                     bufferBuilder,
                     poseStack,
                     particle.trail[trailIndex] - vec.x,
                     particle.trail[trailIndex + 1] - vec.y,
                     particle.trail[trailIndex + 2] - vec.z,
                     vector3f3,
                     vector3f2,
                     now * 0.6F * trailFade,
                     RenderPorts.argb(color2, alpha2 * trailFade * 0.6F)
                  );
               }
            }
         }
      }

      WorldDrawing.drawTexture(bufferBuilder.build(), id, true, glow);
   }

   private static void quad(BufferBuilder bufferBuilder, PoseStack poseStack, double centerX, double centerY, double centerZ, Vector3f vector3f, Vector3f vector3f2, float halfSize, int color) {
      corner(bufferBuilder, poseStack, centerX, centerY, centerZ, vector3f, vector3f2, -halfSize, halfSize, 0.0F, 0.0F, color);
      corner(bufferBuilder, poseStack, centerX, centerY, centerZ, vector3f, vector3f2, halfSize, halfSize, 1.0F, 0.0F, color);
      corner(bufferBuilder, poseStack, centerX, centerY, centerZ, vector3f, vector3f2, halfSize, -halfSize, 1.0F, 1.0F, color);
      corner(bufferBuilder, poseStack, centerX, centerY, centerZ, vector3f, vector3f2, -halfSize, -halfSize, 0.0F, 1.0F, color);
   }

   private static void corner(
      BufferBuilder bufferBuilder,
      PoseStack poseStack,
      double centerX,
      double centerY,
      double centerZ,
      Vector3f vector3f2,
      Vector3f vector3f,
      float rightExtent,
      float upExtent,
      float u,
      float v,
      int color
   ) {
      bufferBuilder.addVertex(
            poseStack.last().pose(),
            (float)centerX + vector3f2.x * rightExtent + vector3f.x * upExtent,
            (float)centerY + vector3f2.y * rightExtent + vector3f.y * upExtent,
            (float)centerZ + vector3f2.z * rightExtent + vector3f.z * upExtent
         )
         .setUv(u, v)
         .setColor(color);
   }

   private static final class Particle {
      double x;
      double y;
      double z;
      double ox;
      double oy;
      double oz;
      double vx;
      double vy;
      double vz;
      int life;
      final int total;
      final float roll;
      final double[] trail;
      int trailSize;
      int trailHead;

      Particle(double startX, double startY, double maxMotionY, double motionX, double motionY, double motionZ, int lifetime, float rollAngle, int trailLength) {
         this.x = this.ox = startX;
         this.y = this.oy = startY;
         this.z = this.oz = maxMotionY;
         this.vx = motionX;
         this.vy = motionY;
         this.vz = motionZ;
         this.life = this.total = lifetime;
         this.roll = rollAngle;
         this.trail = trailLength > 0 ? new double[trailLength * 3] : null;
      }

      void step() {
         if (this.trail != null) {
            int count = this.trail.length / 3;
            this.trail[this.trailHead * 3] = this.x;
            this.trail[this.trailHead * 3 + 1] = this.y;
            this.trail[this.trailHead * 3 + 2] = this.z;
            this.trailHead = (this.trailHead + 1) % count;
            this.trailSize = Math.min(count, this.trailSize + 1);
         }

         this.ox = this.x;
         this.oy = this.y;
         this.oz = this.z;
         this.x = this.x + this.vx;
         this.y = this.y + this.vy;
         this.z = this.z + this.vz;
      }

      float alpha() {
         float lifeFraction = (float)this.life / this.total;
         return Math.max(0.0F, Math.min(1.0F, Math.min(lifeFraction * 3.0F, (1.0F - lifeFraction) * 8.0F)));
      }
   }

   public enum Physics {
      Drop,
      Fly;
   }

   public enum Type {
      Off(null),
      Snowflake("snowflake"),
      Star("star"),
      Heart("heart"),
      Dollar("dollar"),
      Glow("firefly");

      final Identifier texture;

      Type(String textureName) {
         this.texture = textureName == null ? null : Identifier.fromNamespaceAndPath("flower", "textures/particles/port/" + textureName + ".png");
      }
   }
}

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

   private double between(double var1, double var3) {
      return var1 + this.random.nextDouble() * (var3 - var1);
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
            this.flies.removeIf(var2x -> {
               if (vec.distanceToSqr(var2x.x, var2x.y, var2x.z) > 2500.0) {
                  var2x.life -= 5;
               } else {
                  var2x.life = var2x.life - (mc.level.getBlockState(BlockPos.containing(var2x.x, var2x.y, var2x.z)).isAir() ? 1 : 10);
               }

               var2x.step();
               var2x.vx = var2x.vx * 0.96 + this.between(-0.012, 0.012);
               var2x.vy = var2x.vy * 0.96 + this.between(-0.008, 0.008);
               var2x.vz = var2x.vz * 0.96 + this.between(-0.012, 0.012);
               return var2x.life <= 0;
            });
            boolean physics2 = this.physics.getValue() == AmbientParticles.Physics.Drop;
            this.drifting.removeIf(var2x -> {
               var2x.life = var2x.life - (vec.distanceToSqr(var2x.x, var2x.y, var2x.z) > 4096.0 ? 9 : 1);
               var2x.step();
               var2x.vx *= 0.88;
               var2x.vz *= 0.88;
               var2x.vy = physics2 ? Math.max(-0.35, var2x.vy - 0.002) : var2x.vy * 0.88 - 5.0E-4;
               return var2x.life <= 0;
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
         float var2 = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
         AmbientParticles.Type type2 = this.type.getValue();
         if (type2 != AmbientParticles.Type.Off && !this.drifting.isEmpty()) {
            this.batch(poseStack, this.drifting, type2.texture, this.color.getValue(), this.size.getValueFloat() * 0.05F, var2, type2 == AmbientParticles.Type.Glow, 0);
         }

         if (this.fireflies.getValue() && !this.flies.isEmpty()) {
            this.batch(
               poseStack,
               this.flies,
               AmbientParticles.Type.Glow.texture,
               this.fireflyColor.getValue(),
               this.fireflySize.getValueFloat() * 0.05F,
               var2,
               true,
               this.trails.getValue() ? this.trailLength.getValueInt() : 0
            );
         }
      }
   }

   private void batch(PoseStack poseStack, List<AmbientParticles.Particle> list, Identifier id, Color color2, float var5, float var6, boolean var7, int var8) {
      Vec3 vec = mc.gameRenderer.getMainCamera().position();
      Quaternionf quaternionf = new Quaternionf(mc.gameRenderer.getMainCamera().rotation());
      Vector3f vector3f = new Vector3f(mc.gameRenderer.getMainCamera().forwardVector());
      double cullDistValue = this.cullDist.getValue() * this.cullDist.getValue();
      float var14 = var5 * (0.9F + 0.1F * Mth.sin((float)(System.currentTimeMillis() % 4000L) / 2000.0F * (float) (Math.PI * 2)));
      BufferBuilder bufferBuilder = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      Vector3f vector3f3 = new Vector3f();
      Vector3f vector3f2 = new Vector3f();

      for (AmbientParticles.Particle particle : list) {
         double var20 = Mth.lerp(var6, particle.ox, particle.x) - vec.x;
         double var22 = Mth.lerp(var6, particle.oy, particle.y) - vec.y;
         double var24 = Mth.lerp(var6, particle.oz, particle.z) - vec.z;
         if (!(var20 * var20 + var22 * var22 + var24 * var24 > cullDistValue) && !(var20 * vector3f.x + var22 * vector3f.y + var24 * vector3f.z < -2.0)) {
            float var26 = particle.alpha();
            quaternionf.transform(vector3f3.set(1.0F, 0.0F, 0.0F).rotateZ(particle.roll * (float) (Math.PI / 180.0)));
            quaternionf.transform(vector3f2.set(0.0F, 1.0F, 0.0F).rotateZ(particle.roll * (float) (Math.PI / 180.0)));
            quad(bufferBuilder, poseStack, var20, var22, var24, vector3f3, vector3f2, var14, RenderPorts.argb(color2, var26));
            if (particle.trail != null) {
               int count2 = particle.trail.length / 3;
               int var28 = Math.min(var8, particle.trailSize);

               for (int index = 1; index <= var28; index++) {
                  int var30 = ((particle.trailHead - index) % count2 + count2) % count2 * 3;
                  float var31 = 1.0F - (float)index / (var28 + 1);
                  quad(
                     bufferBuilder,
                     poseStack,
                     particle.trail[var30] - vec.x,
                     particle.trail[var30 + 1] - vec.y,
                     particle.trail[var30 + 2] - vec.z,
                     vector3f3,
                     vector3f2,
                     var14 * 0.6F * var31,
                     RenderPorts.argb(color2, var26 * var31 * 0.6F)
                  );
               }
            }
         }
      }

      WorldDrawing.drawTexture(bufferBuilder.build(), id, true, var7);
   }

   private static void quad(BufferBuilder bufferBuilder, PoseStack poseStack, double var2, double var4, double var6, Vector3f vector3f, Vector3f vector3f2, float var10, int var11) {
      corner(bufferBuilder, poseStack, var2, var4, var6, vector3f, vector3f2, -var10, var10, 0.0F, 0.0F, var11);
      corner(bufferBuilder, poseStack, var2, var4, var6, vector3f, vector3f2, var10, var10, 1.0F, 0.0F, var11);
      corner(bufferBuilder, poseStack, var2, var4, var6, vector3f, vector3f2, var10, -var10, 1.0F, 1.0F, var11);
      corner(bufferBuilder, poseStack, var2, var4, var6, vector3f, vector3f2, -var10, -var10, 0.0F, 1.0F, var11);
   }

   private static void corner(
      BufferBuilder bufferBuilder,
      PoseStack poseStack,
      double var2,
      double var4,
      double var6,
      Vector3f vector3f2,
      Vector3f vector3f,
      float var10,
      float var11,
      float var12,
      float var13,
      int var14
   ) {
      bufferBuilder.addVertex(
            poseStack.last().pose(),
            (float)var2 + vector3f2.x * var10 + vector3f.x * var11,
            (float)var4 + vector3f2.y * var10 + vector3f.y * var11,
            (float)var6 + vector3f2.z * var10 + vector3f.z * var11
         )
         .setUv(var12, var13)
         .setColor(var14);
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

      Particle(double var1, double var3, double var5, double var7, double var9, double var11, int var13, float var14, int var15) {
         this.x = this.ox = var1;
         this.y = this.oy = var3;
         this.z = this.oz = var5;
         this.vx = var7;
         this.vy = var9;
         this.vz = var11;
         this.life = this.total = var13;
         this.roll = var14;
         this.trail = var15 > 0 ? new double[var15 * 3] : null;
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
         float var1 = (float)this.life / this.total;
         return Math.max(0.0F, Math.min(1.0F, Math.min(var1 * 3.0F, (1.0F - var1) * 8.0F)));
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

package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.utils.render.WorldDrawing;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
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
import java.util.ArrayDeque;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class JumpCircles extends Module {
   private static final int SEGMENT_COUNT = 64;
   private static final int MAX_RINGS = 8;
   private static final float[] COS_TABLE = new float[65];
   private static final float[] SIN_TABLE = new float[65];
   private final SliderSetting radius = this.add(
      new SliderSetting(
         "Radius",
         1.7,
         0.5,
         4.0,
         0.1
      )
   );
   private final SliderSetting lifetime = this.add(
      new SliderSetting(
            "Lifetime",
            0.9,
            0.3,
            2.5,
            0.1
         )
         .setSuffix("s")
   );
   private final SliderSetting width = this.add(
      new SliderSetting(
         "Width",
         0.045,
         0.015,
         0.15,
         0.005
      )
   );
   private final EnumSetting<JumpCircles.Palette> palette = this.add(new EnumSetting<>("ColorMode", JumpCircles.Palette.Gradient));
   private final ColorSetting color = this.add(new ColorSetting("Color", new Color(88, 225, 255, 220)));
   private final ColorSetting secondColor = this.add(new ColorSetting("SecondColor", new Color(202, 132, 255, 220), () -> this.palette.is(JumpCircles.Palette.Gradient)));
   private final BooleanSetting glow = this.add(new BooleanSetting("Glow", true));
   private final ArrayDeque<JumpCircles.Ring> arrayDeque = new ArrayDeque<>(8);
   private Object world;
   private Object player;
   private Vec3 vec;
   private boolean wasOnGround;
   private long ticks;

   public JumpCircles() {
      super("JumpCircles", "起跳时从脚下扩散并淡出的光环。", Module.Category.Render);
      this.setChinese("跳跃光环");
   }

   @Override
   public void onEnable() {
      this.clear();
   }

   @Override
   public void onDisable() {
      this.clear();
   }

   private void clear() {
      this.arrayDeque.clear();
      this.world = null;
      this.player = null;
      this.vec = null;
      this.wasOnGround = false;
      this.ticks = 0L;
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (event.isPost()) {
         if (mc.player != null && mc.level != null) {
            if (this.world != mc.level || this.player != mc.player) {
               this.clear();
               this.world = mc.level;
               this.player = mc.player;
            }

            this.ticks++;
            this.arrayDeque.removeIf(ring -> (float)(this.ticks - ring.created) > ring.duration);
            boolean onGround = mc.player.onGround();
            if (this.wasOnGround
               && !onGround
               && this.vec != null
               && mc.player.getDeltaMovement().y > 0.03
               && mc.player.getY() > this.vec.y
               && !mc.player.isInWater()
               && !mc.player.isInLava()
               && !mc.player.onClimbable()
               && !mc.player.isPassenger()
               && !mc.player.getAbilities().flying
               && !mc.player.isFallFlying()
               && mc.player.position().distanceToSqr(this.vec) < 4.0) {
               if (this.arrayDeque.size() == 8) {
                  this.arrayDeque.removeFirst();
               }

               this.arrayDeque
                  .addLast(
                     new JumpCircles.Ring(
                        this.vec.add(0.0, 0.025, 0.0),
                        this.ticks,
                        this.lifetime.getValueFloat() * 20.0F,
                        this.radius.getValueFloat(),
                        this.colors()
                     )
                  );
            }

            this.wasOnGround = onGround;
            if (onGround) {
               this.vec = mc.player.position();
            }
         } else {
            this.clear();
         }
      }
   }

   private int[] colors() {
      int[] colors = new int[65];
      Color a = this.color.getValue();
      Color b = this.secondColor.getValue();

      for (int i = 0; i < 64; i++) {
         float blend = (SIN_TABLE[i] + 1.0F) * 0.5F;

         colors[i] = switch ((JumpCircles.Palette)this.palette.getValue()) {
            case Gradient -> new Color(
                  Math.round(Mth.lerp(blend, a.getRed(), b.getRed())),
                  Math.round(Mth.lerp(blend, a.getGreen(), b.getGreen())),
                  Math.round(Mth.lerp(blend, a.getBlue(), b.getBlue())),
                  Math.round(Mth.lerp(blend, a.getAlpha(), b.getAlpha()))
               )
               .getRGB();
            case Rainbow -> a.getAlpha() << 24
               | Color.HSBtoRGB(i / 64.0F, 0.6F, 1.0F) & 16777215;
            case Single -> a.getRGB();
         };
      }

      colors[64] = colors[0];
      return colors;
   }

   @Override
   public void onRender3D(PoseStack pose) {
      if (mc.player != null && mc.level != null && mc.level == this.world && mc.player == this.player && !this.arrayDeque.isEmpty()) {
         Vec3 camera = mc.gameRenderer.getMainCamera().position();
         float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
         BufferBuilder buffer = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
         Matrix4f matrix = pose.last().pose();

         for (JumpCircles.Ring ring : this.arrayDeque) {
            float progress = Mth.clamp(
               ((float)(this.ticks - ring.created) + partial) / ring.duration, 0.0F, 1.0F
            );
            float expand = 1.0F - (1.0F - progress) * (1.0F - progress);
            float r = 0.12F + (ring.radius - 0.12F) * expand;
            float alpha = Math.min(1.0F, progress * 12.0F)
               * (1.0F - progress)
               * (1.0F - progress);
            float half = Math.min(this.width.getValueFloat() * 0.5F, r * 0.2F);
            Vec3 center = ring.position.subtract(camera);
            if (this.glow.getValue()) {
               emitRingBand(
                  buffer,
                  matrix,
                  center,
                  Math.max(0.0F, r - half * 5.0F),
                  r - half,
                  ring.colors,
                  0.0F,
                  alpha * 0.32F
               );
               emitRingBand(
                  buffer,
                  matrix,
                  center,
                  r + half,
                  r + half * 5.0F,
                  ring.colors,
                  alpha * 0.32F,
                  0.0F
               );
            }

            emitRingBand(buffer, matrix, center, r - half, r + half, ring.colors, alpha, alpha);
         }

         WorldDrawing.draw(buffer.build(), true);
      }
   }

   private static void emitRingBand(BufferBuilder buffer, Matrix4f pose, Vec3 center, float inner, float outer, int[] colors, float innerAlpha, float outerAlpha) {
      for (int i = 0; i < 64; i++) {
         addRingVertex(buffer, pose, center, inner, i, colors[i], innerAlpha);
         addRingVertex(buffer, pose, center, outer, i, colors[i], outerAlpha);
         addRingVertex(buffer, pose, center, outer, i + 1, colors[i + 1], outerAlpha);
         addRingVertex(buffer, pose, center, inner, i + 1, colors[i + 1], innerAlpha);
      }
   }

   private static void addRingVertex(BufferBuilder buffer, Matrix4f pose, Vec3 center, float radius, int index, int rgb, float alpha) {
      buffer.addVertex(pose, (float)center.x + COS_TABLE[index] * radius, (float)center.y, (float)center.z + SIN_TABLE[index] * radius)
         .setColor(Math.round((rgb >>> 24) * alpha) << 24 | rgb & 16777215);
   }

   static {
      for (int i = 0; i <= 64; i++) {
         COS_TABLE[i] = (float)Math.cos(
            i * 3.141592653589793 * 2.0 / 64.0
         );
         SIN_TABLE[i] = (float)Math.sin(
            i * 3.141592653589793 * 2.0 / 64.0
         );
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "JumpCircles";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.radius == setting) {
         return "radius";
      } else if (this.lifetime == setting) {
         return "lifetime";
      } else if (this.width == setting) {
         return "width";
      } else if (this.palette == setting) {
         return "palette";
      } else if (this.color == setting) {
         return "color";
      } else if (this.secondColor == setting) {
         return "secondColor";
      } else {
         return this.glow == setting ? "glow" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum Palette {
      Gradient,
      Rainbow,
      Single;
   }

   private record Ring(Vec3 position, long created, float duration, float radius, int[] colors) {
   }
}

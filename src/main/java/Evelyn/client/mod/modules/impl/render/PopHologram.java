package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.TotemEvent;
import Evelyn.client.api.utils.render.WorldDrawing;
import Evelyn.client.api.utils.render.WorldGeometry;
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
import com.mojang.math.Axis;
import java.awt.Color;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class PopHologram extends PortModule {
   private static final AABB WHOLE = new AABB(-0.35, 0.0, -0.35, 0.35, 1.85, 0.35);
   private static final AABB[] BODY = new AABB[]{
      new AABB(-0.22, 0.72, -0.12, 0.22, 1.42, 0.12),
      new AABB(-0.34, 0.72, -0.1, -0.22, 1.4, 0.1),
      new AABB(0.22, 0.72, -0.1, 0.34, 1.4, 0.1),
      new AABB(-0.21, 0.0, -0.1, -0.01, 0.72, 0.1),
      new AABB(0.01, 0.0, -0.1, 0.21, 0.72, 0.1)
   };
   private static final AABB HEAD = new AABB(-0.24, 0.0, -0.24, 0.24, 0.48, 0.24);
   public static PopHologram INSTANCE;
   public final EnumSetting<PopHologram.Shape> shape = this.add(new EnumSetting<>("Shape", PopHologram.Shape.Figure));
   public final EnumSetting<PopHologram.ColorMode> colorMode = this.add(new EnumSetting<>("ColorMode", PopHologram.ColorMode.Custom));
   public final ColorSetting fill = this.add(new ColorSetting("Fill", new Color(106, 175, 213, 60)).injectBoolean(true));
   public final ColorSetting line = this.add(new ColorSetting("Line", new Color(121, 193, 222, 255)).injectBoolean(true));
   public final SliderSetting width = this.add(new SliderSetting("LineWidth", 1.5, 0.5, 5.0, 0.1));
   public final SliderSetting rise = this.add(new SliderSetting("Rise", 1.0, 0.0, 5.0, 0.1));
   public final SliderSetting duration = this.add(new SliderSetting("Duration", 1500, 400, 4000).setSuffix("ms"));
   public final SliderSetting expand = this.add(new SliderSetting("Expand", 0.0, 0.0, 0.5, 0.01));
   public final SliderSetting max = this.add(new SliderSetting("MaxGhosts", 6, 1, 20));
   public final BooleanSetting self = this.add(new BooleanSetting("Self", false));
   private final CopyOnWriteArrayList<PopHologram.Ghost> ghosts = new CopyOnWriteArrayList<>();

   public PopHologram() {
      super("PopHologram", "全息爆图腾");
      INSTANCE = this;
   }

   @Override
   public void onDisable() {
      this.ghosts.clear();
   }

   @EventListener
   public void onTotem(TotemEvent event) {
      Player targetPlayer = event.getPlayer();
      if (!Module.nullCheck() && targetPlayer != null && (targetPlayer != mc.player || this.self.getValue())) {
         while (this.ghosts.size() >= this.max.getValueInt()) {
            this.ghosts.remove(0);
         }

         this.ghosts.add(new PopHologram.Ghost(targetPlayer.position(), targetPlayer.yBodyRot, targetPlayer.getYHeadRot(), targetPlayer.getXRot(), System.currentTimeMillis()));
      }
   }

   @Override
   public void onRender3D(PoseStack poseStack) {
      long now = System.currentTimeMillis();
      this.ghosts.removeIf(ghost -> now - ghost.start() >= this.duration.getValueInt());
      if (!Module.nullCheck() && !this.ghosts.isEmpty()) {
         if (this.fill.booleanValue) {
            BufferBuilder bufferBuilder2 = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            this.emit(poseStack, bufferBuilder2, now, true);
            WorldDrawing.draw(bufferBuilder2.build(), false);
         }

         if (this.line.booleanValue) {
            BufferBuilder bufferBuilder = Tesselator.getInstance().begin(Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);
            this.emit(poseStack, bufferBuilder, now, false);
            WorldDrawing.draw(bufferBuilder.build(), false);
         }
      }
   }

   private void emit(PoseStack poseStack, BufferBuilder bufferBuilder, long now, boolean filled) {
      Vec3 vec = mc.gameRenderer.getMainCamera().position();

      for (PopHologram.Ghost ghost : this.ghosts) {
         double durationValue = Math.min(1.0, (now - ghost.start()) / this.duration.getValue());
         int fillValue = RenderPorts.argb(this.color(now, ghost.start(), filled ? this.fill.getValue() : this.line.getValue()), 1.0 - durationValue);
         float expandValue = (float)(1.0 + durationValue * this.expand.getValue());
         poseStack.pushPose();
         poseStack.translate(ghost.pos().x - vec.x, ghost.pos().y + Math.sin(durationValue * Math.PI * 0.5) * this.rise.getValue() - vec.y, ghost.pos().z - vec.z);
         poseStack.mulPose(Axis.YP.rotationDegrees(-ghost.bodyYaw()));
         poseStack.scale(expandValue, expandValue, expandValue);
         if (this.shape.getValue() == PopHologram.Shape.Box) {
            this.box(poseStack, bufferBuilder, WHOLE, fillValue, filled);
         } else {
            for (AABB box2 : BODY) {
               this.box(poseStack, bufferBuilder, box2, fillValue, filled);
            }

            poseStack.translate(0.0, 1.42, 0.0);
            poseStack.mulPose(Axis.YP.rotationDegrees(ghost.bodyYaw() - ghost.headYaw()));
            poseStack.mulPose(Axis.XP.rotationDegrees(ghost.pitch()));
            this.box(poseStack, bufferBuilder, HEAD, fillValue, filled);
         }

         poseStack.popPose();
      }
   }

   private void box(PoseStack poseStack, BufferBuilder bufferBuilder, AABB box2, int color, boolean filled) {
      if (filled) {
         WorldGeometry.box(poseStack, bufferBuilder, box2, color);
      } else {
         WorldGeometry.outline(poseStack, bufferBuilder, box2, color, this.width.getValueFloat());
      }
   }

   private Color color(long now, long startTime, Color color2) {
      float hue;
      float saturation;
      if (this.colorMode.getValue() == PopHologram.ColorMode.Rainbow) {
         hue = (float)((now + startTime) % 4000L) / 4000.0F;
         saturation = 0.75F;
      } else {
         if (this.colorMode.getValue() != PopHologram.ColorMode.Astolfo) {
            return color2;
         }

         float phase = (float)((now + startTime) % 2500L) / 2500.0F;
         hue = (phase > 0.5F ? 1.0F - phase : phase) + 0.5F;
         saturation = 0.65F;
      }

      int rgb = Color.HSBtoRGB(hue, saturation, 1.0F);
      return new Color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, color2.getAlpha());
   }

   public enum ColorMode {
      Custom,
      Rainbow,
      Astolfo;
   }

   private record Ghost(Vec3 pos, float bodyYaw, float headYaw, float pitch, long start) {
   }

   public enum Shape {
      Figure,
      Box;
   }
}

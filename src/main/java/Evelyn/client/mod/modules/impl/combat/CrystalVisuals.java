package Evelyn.client.mod.modules.impl.combat;

import Evelyn.client.api.events.impl.Render3DEvent;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.api.utils.render.WorldDrawing;
import Evelyn.client.api.utils.render.WorldTextRenderer;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.text.DecimalFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CrystalVisuals {
   public static BooleanSetting slide;
   public static SliderSetting slideSpeed;
   private static final DecimalFormat DECIMAL = new DecimalFormat("0.00");
   private static double minX;
   private static double minY;
   private static double minZ;
   private static boolean has;
   private static long lastNanos;
   private static long drawnFrame = -1L;

   private CrystalVisuals() {
   }

   public static void install(CrystalBot crystalBot) {
      slide = crystalBot.add(new BooleanSetting("Slide", true, new CrystalExtras.Visible(crystalBot.page, CrystalBot.Page.RENDER, crystalBot.render)));
      slideSpeed = crystalBot.add(new SliderSetting("SlideSpeed", 12.0, 1.0, 40.0, 0.5, new CrystalExtras.Visible(crystalBot.page, CrystalBot.Page.RENDER, slide)));
   }

   public static void drawPlace(CrystalBot crystalBot, Render3DEvent event, BlockPos pos2, double textValue, float alpha) {
      if (slide != null && slide.getValue()) {
         long frame2 = WorldDrawing.frame();
         BlockPos pos = crystalBot.getPlacePos();
         if (pos != null && pos.equals(pos2)) {
            if (drawnFrame != frame2) {
               drawnFrame = frame2;
               draw(crystalBot, event, step(pos2), textValue, alpha);
            }
         } else if (pos != null) {
            if (alpha >= 0.999F) {
               draw(crystalBot, event, new AABB(pos2), textValue, alpha);
            }
         } else {
            if (has && drawnFrame != frame2) {
               drawnFrame = frame2;
               lastNanos = System.nanoTime();
               draw(crystalBot, event, new AABB(minX, minY, minZ, minX + 1.0, minY + 1.0, minZ + 1.0), textValue, alpha);
            }
         }
      } else {
         draw(crystalBot, event, new AABB(pos2), textValue, alpha);
      }
   }

   private static AABB step(BlockPos pos) {
      long now = System.nanoTime();
      double deltaTime = lastNanos == 0L ? 0.0 : Math.min(0.1, (now - lastNanos) / 1.0E9);
      lastNanos = now;
      double x = pos.getX();
      double y = pos.getY();
      double z = pos.getZ();
      double dx = x - minX;
      double dy = y - minY;
      double dz = z - minZ;
      if (has && !(dx * dx + dy * dy + dz * dz > 64.0)) {
         double slideSpeed2 = 1.0 - Math.exp(-deltaTime * slideSpeed.getValue());
         minX += dx * slideSpeed2;
         minY += dy * slideSpeed2;
         minZ += dz * slideSpeed2;
      } else {
         minX = x;
         minY = y;
         minZ = z;
         has = true;
      }

      return new AABB(minX, minY, minZ, minX + 1.0, minY + 1.0, minZ + 1.0);
   }

   private static void draw(CrystalBot crystalBot, Render3DEvent event, AABB box2, double textValue, float alpha) {
      Render3DUtil.drawFill(event.matrixStack, box2, withAlpha(crystalBot.fill.getValue(), alpha));
      Render3DUtil.drawBox(event.matrixStack, box2, withAlpha(crystalBot.box.getValue(), alpha), 1.0F);
      if (crystalBot.text.getValue() && textValue > 0.0) {
         Color color = crystalBot.textColor.getValue();
         int textAlpha = Math.max(0, Math.min(255, Math.round(color.getAlpha() * alpha)));
         Vec3 vec = box2.getCenter();
         text(vec, DECIMAL.format(textValue), textAlpha << 24 | color.getRGB() & 16777215, crystalBot.textScale.getValueFloat());
      }
   }

   private static Color withAlpha(Color color, float alpha) {
      return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.max(0, Math.min(255, Math.round(color.getAlpha() * alpha))));
   }

   private static void text(Vec3 vec, String text2, int color, float textScale) {
      Minecraft client = Minecraft.getInstance();
      PoseStack poseStack = new PoseStack();
      Vec3 vec2 = client.gameRenderer.getMainCamera().position();
      poseStack.translate(vec.x - vec2.x, vec.y - vec2.y, vec.z - vec2.z);
      poseStack.mulPose(client.gameRenderer.getMainCamera().rotation());
      poseStack.scale(-0.025F * textScale, -0.025F * textScale, 0.025F * textScale);
      WorldTextRenderer.draw(poseStack, text2, -client.font.width(text2) / 2.0F, 0.0F, color);
   }
}

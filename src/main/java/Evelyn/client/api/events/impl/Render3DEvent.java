package Evelyn.client.api.events.impl;

import Evelyn.client.api.utils.render.Render3DUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import net.minecraft.world.phys.AABB;

public class Render3DEvent {
   private static final Render3DEvent INSTANCE = new Render3DEvent();
   public PoseStack matrixStack;
   public float tickDelta;

   public static Render3DEvent get(PoseStack matrixStack, float tickDelta) {
      INSTANCE.matrixStack = matrixStack;
      INSTANCE.tickDelta = tickDelta;
      return INSTANCE;
   }

   public void drawBox(AABB box, Color color) {
      Render3DUtil.drawBox(this.matrixStack, box, color);
   }

   public void drawFill(AABB box, Color color) {
      Render3DUtil.drawFill(this.matrixStack, box, color);
   }
}

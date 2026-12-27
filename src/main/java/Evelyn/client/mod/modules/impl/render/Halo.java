package Evelyn.client.mod.modules.impl.render;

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
import com.mojang.math.Axis;
import java.awt.Color;
import java.util.Locale;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class Halo extends PortModule {
   public static Halo INSTANCE;
   public final EnumSetting<Halo.Style> style = this.add(new EnumSetting<>("Style", Halo.Style.Shiroko));
   public final BooleanSetting firstPerson = this.add(new BooleanSetting("FirstPerson", true));
   public final BooleanSetting followPitch = this.add(new BooleanSetting("FollowPitch", false));
   public final SliderSetting size = this.add(new SliderSetting("Size", 1.1, 0.1, 3.0, 0.1));
   public final SliderSetting height = this.add(new SliderSetting("Height", 0.3, -0.5, 1.5, 0.05));
   public final SliderSetting spacing = this.add(new SliderSetting("Spacing", 0.9, 0.0, 2.0, 0.05));
   public final SliderSetting tiltX = this.add(new SliderSetting("TiltX", 0.0, -180.0, 180.0, 1.0));
   public final SliderSetting tiltY = this.add(new SliderSetting("TiltY", -1.0, -180.0, 180.0, 1.0));
   public final BooleanSetting bob = this.add(new BooleanSetting("Float", true));
   public final ColorSetting color = this.add(new ColorSetting("Color", new Color(255, 255, 255, 255)));

   public Halo() {
      super("Halo", "头顶光环");
      INSTANCE = this;
   }

   @Override
   public void onRender3D(PoseStack poseStack) {
      if (!Module.nullCheck() && (!mc.options.getCameraType().isFirstPerson() || this.firstPerson.getValue())) {
         float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
         Vec3 vec2 = mc.gameRenderer.getMainCamera().position();
         double bobValue = this.bob.getValue() ? Math.sin(System.currentTimeMillis() % 4000L / 2000.0 * Math.PI) * 0.05 + 0.05 : 0.0;
         Vec3 vec = mc.player.getPosition(partialTick).add(0.0, mc.player.getBbHeight() + this.height.getValue() + bobValue, 0.0).subtract(vec2);
         poseStack.pushPose();
         poseStack.translate(vec.x, vec.y, vec.z);
         poseStack.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, mc.player.yBodyRotO, mc.player.yBodyRot)));
         if (this.followPitch.getValue()) {
            poseStack.mulPose(Axis.XP.rotationDegrees(mc.player.getViewXRot(partialTick)));
         }

         poseStack.mulPose(Axis.ZP.rotationDegrees(this.tiltX.getValueFloat()));
         poseStack.mulPose(Axis.XP.rotationDegrees(this.tiltY.getValueFloat() + 90.0F));
         Halo.Style style2 = this.style.getValue();
         float sizeValue = this.size.getValueFloat() / 2.0F;
         float sizeValue2 = style2.layerGap * this.size.getValueFloat() / 1.5F * this.spacing.getValueFloat() / 0.9F;
         int colorValue = this.color.getValue().getRGB();

         for (int index = 0; index < style2.layers.length; index++) {
            float layerOffset = -sizeValue2 * index;
            BufferBuilder bufferBuilder = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            bufferBuilder.addVertex(poseStack.last().pose(), -sizeValue, sizeValue, layerOffset).setUv(0.0F, 1.0F).setColor(colorValue);
            bufferBuilder.addVertex(poseStack.last().pose(), sizeValue, sizeValue, layerOffset).setUv(1.0F, 1.0F).setColor(colorValue);
            bufferBuilder.addVertex(poseStack.last().pose(), sizeValue, -sizeValue, layerOffset).setUv(1.0F, 0.0F).setColor(colorValue);
            bufferBuilder.addVertex(poseStack.last().pose(), -sizeValue, -sizeValue, layerOffset).setUv(0.0F, 0.0F).setColor(colorValue);
            WorldDrawing.drawTexture(bufferBuilder.build(), style2.layers[index], true);
         }

         poseStack.popPose();
      }
   }

   public enum Style {
      Shiroko(0.08F, 2),
      Serika(0.08F, 2),
      Hoshino(0.06F, 3);

      final float layerGap;
      final Identifier[] layers;

      Style(float layerGap, int layerCount) {
         this.layerGap = layerGap;
         this.layers = new Identifier[layerCount];

         for (int index = 0; index < layerCount; index++) {
            this.layers[index] = Identifier.fromNamespaceAndPath("flower", "textures/halo/" + this.name().toLowerCase(Locale.ROOT) + "/layer" + index + ".png");
         }
      }
   }
}

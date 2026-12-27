package Evelyn.client.mod.modules.impl.render;

import Evelyn.client.api.utils.render.WorldDrawing;
import Evelyn.client.api.utils.render.WorldGeometry;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.awt.Color;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.VoxelShape;

public class HighLight extends Module {
   public static HighLight INSTANCE;
   private final BooleanSetting depth = this.add(new BooleanSetting("Depth", true));
   private final ColorSetting fill = this.add(new ColorSetting("Fill", new Color(255, 0, 0, 50)).injectBoolean(true));
   private final ColorSetting boxColor = this.add(new ColorSetting("Box", new Color(255, 0, 0, 100)).injectBoolean(true));

   public HighLight() {
      super("HighLight", Module.Category.Render);
      INSTANCE = this;
      this.setChinese("方块高亮");
      RenderPorts.installHighlight(this);
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      if (!RenderPorts.drawHighlight(this, matrixStack)) {
         if (mc.hitResult instanceof BlockHitResult hitResult && mc.hitResult.getType() == Type.BLOCK && (this.fill.booleanValue || this.boxColor.booleanValue)) {
            VoxelShape shape = mc.level.getBlockState(hitResult.getBlockPos()).getShape(mc.level, hitResult.getBlockPos());
            if (!shape.isEmpty()) {
               AABB box = shape.bounds()
                  .move(hitResult.getBlockPos())
                  .inflate(0.001)
                  .move(mc.gameRenderer.getMainCamera().position().reverse());
               if (this.fill.booleanValue) {
                  BufferBuilder vertices = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
                  WorldGeometry.box(matrixStack, vertices, box, this.fill.getValue().getRGB());
                  WorldDrawing.draw(vertices.buildOrThrow(), this.depth.getValue());
               }

               if (this.boxColor.booleanValue) {
                  BufferBuilder vertices = Tesselator.getInstance().begin(Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);
                  WorldGeometry.outline(matrixStack, vertices, box, this.boxColor.getValue().getRGB(), 1.0F);
                  WorldDrawing.draw(vertices.build(), false);
               }
            }
         }
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "HighLight";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.depth == setting) {
         return "depth";
      } else if (this.fill == setting) {
         return "fill";
      } else {
         return this.boxColor == setting ? "boxColor" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

package Evelyn.client.mod.modules.impl.render;

import Evelyn.client.api.utils.render.WorldDrawing;
import Evelyn.client.api.utils.render.WorldGeometry;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.combat.crystal.CrystalPrediction;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.awt.Color;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class Predictions extends PortModule {
   public static Predictions INSTANCE;
   public final SliderSetting ticks = this.add(new SliderSetting("Ticks", 4, 1, 7));
   public final SliderSetting range = this.add(new SliderSetting("Range", 20.0, 1.0, 64.0, 0.5).setSuffix("m"));
   public final BooleanSetting self = this.add(new BooleanSetting("Self", false));
   public final ColorSetting line = this.add(new ColorSetting("Line", new Color(255, 255, 255, 255)).injectBoolean(true));
   public final ColorSetting box = this.add(new ColorSetting("Box", new Color(255, 255, 255, 120)).injectBoolean(true));
   public final SliderSetting width = this.add(new SliderSetting("Width", 1.5, 0.5, 5.0, 0.1));

   public Predictions() {
      super("Predictions", "走位预测");
      INSTANCE = this;
   }

   @Override
   public void onRender3D(PoseStack poseStack) {
      if (!Module.nullCheck()) {
         List<CrystalPrediction.PredictionPath> list = CrystalPrediction.paths(
            mc.level, mc.player, this.self.getValue(), this.ticks.getValueInt(), new CrystalPrediction.Settings(false, 1.0, 1.0, 1.0), this.range.getValue()
         );
         if (list != null && !list.isEmpty()) {
            Vec3 vec2 = mc.gameRenderer.getMainCamera().position();
            BufferBuilder bufferBuilder = Tesselator.getInstance().begin(Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);

            for (CrystalPrediction.PredictionPath predictionPath : list) {
               List list2 = predictionPath.positions();
               if (!list2.isEmpty()) {
                  for (int index = 1; this.line.booleanValue && index < list2.size(); index++) {
                     Vec3 vec4 = ((Vec3)list2.get(index - 1)).subtract(vec2);
                     Vec3 vec3 = ((Vec3)list2.get(index)).subtract(vec2);
                     if (vec4.distanceToSqr(vec3) > 1.0E-8) {
                        WorldGeometry.line(
                           poseStack, bufferBuilder, vec4.x, vec4.y, vec4.z, vec3.x, vec3.y, vec3.z, this.line.getValue().getRGB(), this.width.getValueFloat()
                        );
                     }
                  }

                  Vec3 vec = (Vec3)list2.get(list2.size() - 1);
                  if (this.box.booleanValue && ((Vec3)list2.get(0)).distanceToSqr(vec) > 1.0E-4) {
                     AABB box2 = EntityType.PLAYER.getDimensions().makeBoundingBox(vec).move(vec2.reverse());
                     WorldGeometry.outline(poseStack, bufferBuilder, box2, this.box.getValue().getRGB(), this.width.getValueFloat());
                  }
               }
            }

            WorldDrawing.draw(bufferBuilder.build(), false);
         }
      }
   }
}

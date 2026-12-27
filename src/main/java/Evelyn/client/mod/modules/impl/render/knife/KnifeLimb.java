package Evelyn.client.mod.modules.impl.render.knife;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelPart.Cube;
import net.minecraft.client.model.geom.ModelPart.Polygon;
import net.minecraft.client.model.geom.ModelPart.Vertex;
import net.minecraft.core.Direction;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class KnifeLimb {
   private static final Map<ModelPart, KnifeLimb> LIMBS = new WeakHashMap<>();
   private static final Set<Direction> SIDES = EnumSet.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST);
   private final List<KnifeLimb.Layer> layers = new ArrayList<>();
   private boolean bent;

   private KnifeLimb() {
   }

   static void bend(ModelPart modelPart, float splitY, Quaternionf quaternionf) {
      KnifeLimb knifeLimb = LIMBS.get(modelPart);
      if (knifeLimb == null) {
         knifeLimb = make(modelPart, splitY);
         LIMBS.put(modelPart, knifeLimb);
      }

      if (!knifeLimb.layers.isEmpty()) {
         Vector3f vector3f = quaternionf.getEulerAnglesZYX(new Vector3f());
         knifeLimb.bent = true;
         modelPart.skipDraw = true;

         for (KnifeLimb.Layer layer : knifeLimb.layers) {
            boolean layerVisible = !layer.child || layer.from.visible;
            layer.upper.visible = layerVisible;
            layer.lower.visible = layerVisible;
            layer.lower.setRotation(vector3f.x, vector3f.y, vector3f.z);
            if (layer.child) {
               layer.from.visible = false;
            }
         }
      }
   }

   static void straighten(ModelPart modelPart) {
      KnifeLimb knifeLimb = LIMBS.isEmpty() ? null : LIMBS.get(modelPart);
      if (knifeLimb != null && knifeLimb.bent) {
         knifeLimb.bent = false;
         modelPart.skipDraw = false;

         for (KnifeLimb.Layer layer : knifeLimb.layers) {
            layer.upper.visible = false;
            layer.lower.visible = false;
         }
      }
   }

   static void follow(ModelPart modelPart, PoseStack poseStack) {
      KnifeLimb knifeLimb = LIMBS.get(modelPart);
      if (knifeLimb != null && knifeLimb.bent) {
         ModelPart modelPart2 = knifeLimb.layers.getFirst().lower;
         modelPart2.translateAndRotate(poseStack);
         poseStack.translate(-modelPart2.x / 16.0F, -modelPart2.y / 16.0F, -modelPart2.z / 16.0F);
      }
   }

   private static KnifeLimb make(ModelPart modelPart2, float splitY) {
      KnifeLimb knifeLimb = new KnifeLimb();
      KnifePart knifePart = (KnifePart)(Object)modelPart2;
      List list3 = knifePart.evelyn$cubes();
      if (list3.isEmpty()) {
         return knifeLimb;
      }

      Cube cube2 = (Cube)list3.getFirst();
      float centerX = (cube2.minX + cube2.maxX) / 2.0F;
      float centerZ = (cube2.minZ + cube2.maxZ) / 2.0F;
      ArrayList<ModelPart> list4 = new ArrayList<>();
      list4.add(modelPart2);
      list4.addAll(knifePart.evelyn$children().values());

      for (ModelPart modelPart : list4) {
         ArrayList list = new ArrayList();
         ArrayList list2 = new ArrayList();

         for (Cube cube : ((KnifePart)(Object)modelPart).evelyn$cubes()) {
            if (!cut(cube, splitY, centerX, centerZ, list, list2)) {
               if (modelPart == modelPart2) {
                  return new KnifeLimb();
               }

               list.clear();
               list2.clear();
               break;
            }
         }

         if (!list.isEmpty() && !list2.isEmpty()) {
            ModelPart modelPart3 = new ModelPart(list, new HashMap());
            ModelPart modelPart4 = new ModelPart(list2, new HashMap());
            modelPart4.setPos(centerX, splitY, centerZ);
            knifeLimb.layers.add(new KnifeLimb.Layer(modelPart, modelPart != modelPart2, modelPart3, modelPart4));
         }
      }

      for (int index = 0; index < knifeLimb.layers.size(); index++) {
         knifePart.evelyn$children().put("evelyn_upper" + index, knifeLimb.layers.get(index).upper);
         knifePart.evelyn$children().put("evelyn_lower" + index, knifeLimb.layers.get(index).lower);
      }

      return knifeLimb;
   }

   private static boolean cut(Cube cube, float splitY, float centerX, float centerZ, List<Cube> list, List<Cube> list2) {
      float width = cube.maxX - cube.minX;
      float height = cube.maxY - cube.minY;
      float depth = cube.maxZ - cube.minZ;
      int minY2 = Math.round(splitY - cube.minY);
      if (cube.polygons.length == 6 && !(width <= 0.0F) && !(depth <= 0.0F) && minY2 > 0 && !(minY2 >= height)) {
         float minU = Float.MAX_VALUE;
         float maxU = -Float.MAX_VALUE;
         float minV = Float.MAX_VALUE;
         float maxV = -Float.MAX_VALUE;
         float minVertexX = Float.MAX_VALUE;
         float minVertexY = Float.MAX_VALUE;
         float minVertexZ = Float.MAX_VALUE;

         for (Polygon polygon : cube.polygons) {
            if (polygon == null) {
               return false;
            }

            for (Vertex vertex : polygon.vertices()) {
               minU = Math.min(minU, vertex.u());
               maxU = Math.max(maxU, vertex.u());
               minV = Math.min(minV, vertex.v());
               maxV = Math.max(maxV, vertex.v());
               minVertexX = Math.min(minVertexX, vertex.x());
               minVertexY = Math.min(minVertexY, vertex.y());
               minVertexZ = Math.min(minVertexZ, vertex.z());
            }
         }

         if (!(maxU <= minU) && !(maxV <= minV)) {
            float uScale = 2.0F * (width + depth) / (maxU - minU);
            float vScale = (height + depth) / (maxV - minV);
            int textureU = Math.round(minU * uScale);
            int textureV = Math.round(minV * vScale);
            float minX2 = cube.minX - minVertexX;
            float minY3 = cube.minY - minVertexY;
            float minZ2 = cube.minZ - minVertexZ;
            Cube cube2 = new Cube(
               textureU, textureV, cube.minX, cube.minY, cube.minZ, width, height, depth, minX2, minY3, minZ2, false, uScale, vScale, EnumSet.allOf(Direction.class)
            );
            boolean mirrored = Math.abs(cube2.polygons[0].vertices()[0].x() - cube.polygons[0].vertices()[0].x()) > 0.001F;
            float lowerHeight = height - minY2;
            list.add(
               new Cube(
                  textureU,
                  textureV,
                  cube.minX,
                  cube.minY - minY3 / 2.0F,
                  cube.minZ,
                  width,
                  minY2,
                  depth,
                  minX2,
                  minY3 / 2.0F,
                  minZ2,
                  mirrored,
                  uScale,
                  vScale,
                  sides(Direction.DOWN)
               )
            );
            list.add(new Cube(textureU, textureV, cube.minX, splitY, cube.minZ, width, 0.0F, depth, minX2, 0.0F, minZ2, mirrored, uScale, vScale, EnumSet.of(Direction.DOWN)));
            list2.add(
               new Cube(
                  textureU,
                  textureV + minY2,
                  cube.minX - centerX,
                  minY3 / 2.0F,
                  cube.minZ - centerZ,
                  width,
                  lowerHeight,
                  depth,
                  minX2,
                  minY3 / 2.0F,
                  minZ2,
                  mirrored,
                  uScale,
                  vScale,
                  SIDES
               )
            );
            list2.add(
               new Cube(
                  textureU, textureV, cube.minX - centerX, 0.0F, cube.minZ - centerZ, width, 0.0F, depth, minX2, 0.0F, minZ2, mirrored, uScale, vScale, EnumSet.of(Direction.DOWN)
               )
            );
            list2.add(
               new Cube(
                  textureU,
                  textureV,
                  cube.minX - centerX,
                  lowerHeight + minY3,
                  cube.minZ - centerZ,
                  width,
                  0.0F,
                  depth,
                  minX2,
                  0.0F,
                  minZ2,
                  mirrored,
                  uScale,
                  vScale,
                  EnumSet.of(Direction.UP)
               )
            );
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static Set<Direction> sides(Direction direction) {
      EnumSet enumSet = EnumSet.copyOf(SIDES);
      enumSet.add(direction);
      return enumSet;
   }

   private record Layer(ModelPart from, boolean child, ModelPart upper, ModelPart lower) {
   }
}

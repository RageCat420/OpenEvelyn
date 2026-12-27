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

   static void bend(ModelPart modelPart, float var1, Quaternionf quaternionf) {
      KnifeLimb knifeLimb = LIMBS.get(modelPart);
      if (knifeLimb == null) {
         knifeLimb = make(modelPart, var1);
         LIMBS.put(modelPart, knifeLimb);
      }

      if (!knifeLimb.layers.isEmpty()) {
         Vector3f vector3f = quaternionf.getEulerAnglesZYX(new Vector3f());
         knifeLimb.bent = true;
         modelPart.skipDraw = true;

         for (KnifeLimb.Layer layer : knifeLimb.layers) {
            boolean var7 = !layer.child || layer.from.visible;
            layer.upper.visible = var7;
            layer.lower.visible = var7;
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

   private static KnifeLimb make(ModelPart modelPart2, float var1) {
      KnifeLimb knifeLimb = new KnifeLimb();
      KnifePart knifePart = (KnifePart)(Object)modelPart2;
      List list3 = knifePart.evelyn$cubes();
      if (list3.isEmpty()) {
         return knifeLimb;
      }

      Cube cube2 = (Cube)list3.getFirst();
      float var6 = (cube2.minX + cube2.maxX) / 2.0F;
      float var7 = (cube2.minZ + cube2.maxZ) / 2.0F;
      ArrayList<ModelPart> list4 = new ArrayList<>();
      list4.add(modelPart2);
      list4.addAll(knifePart.evelyn$children().values());

      for (ModelPart modelPart : list4) {
         ArrayList list = new ArrayList();
         ArrayList list2 = new ArrayList();

         for (Cube cube : ((KnifePart)(Object)modelPart).evelyn$cubes()) {
            if (!cut(cube, var1, var6, var7, list, list2)) {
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
            modelPart4.setPos(var6, var1, var7);
            knifeLimb.layers.add(new KnifeLimb.Layer(modelPart, modelPart != modelPart2, modelPart3, modelPart4));
         }
      }

      for (int index = 0; index < knifeLimb.layers.size(); index++) {
         knifePart.evelyn$children().put("evelyn_upper" + index, knifeLimb.layers.get(index).upper);
         knifePart.evelyn$children().put("evelyn_lower" + index, knifeLimb.layers.get(index).lower);
      }

      return knifeLimb;
   }

   private static boolean cut(Cube cube, float var1, float var2, float var3, List<Cube> list, List<Cube> list2) {
      float var6 = cube.maxX - cube.minX;
      float var7 = cube.maxY - cube.minY;
      float var8 = cube.maxZ - cube.minZ;
      int var9 = Math.round(var1 - cube.minY);
      if (cube.polygons.length == 6 && !(var6 <= 0.0F) && !(var8 <= 0.0F) && var9 > 0 && !(var9 >= var7)) {
         float var10 = Float.MAX_VALUE;
         float var11 = -Float.MAX_VALUE;
         float var12 = Float.MAX_VALUE;
         float var13 = -Float.MAX_VALUE;
         float var14 = Float.MAX_VALUE;
         float var15 = Float.MAX_VALUE;
         float var16 = Float.MAX_VALUE;

         for (Polygon polygon : cube.polygons) {
            if (polygon == null) {
               return false;
            }

            for (Vertex vertex : polygon.vertices()) {
               var10 = Math.min(var10, vertex.u());
               var11 = Math.max(var11, vertex.u());
               var12 = Math.min(var12, vertex.v());
               var13 = Math.max(var13, vertex.v());
               var14 = Math.min(var14, vertex.x());
               var15 = Math.min(var15, vertex.y());
               var16 = Math.min(var16, vertex.z());
            }
         }

         if (!(var11 <= var10) && !(var13 <= var12)) {
            float var27 = 2.0F * (var6 + var8) / (var11 - var10);
            float var28 = (var7 + var8) / (var13 - var12);
            int var29 = Math.round(var10 * var27);
            int var30 = Math.round(var12 * var28);
            float var31 = cube.minX - var14;
            float var32 = cube.minY - var15;
            float var33 = cube.minZ - var16;
            Cube cube2 = new Cube(
               var29, var30, cube.minX, cube.minY, cube.minZ, var6, var7, var8, var31, var32, var33, false, var27, var28, EnumSet.allOf(Direction.class)
            );
            boolean var25 = Math.abs(cube2.polygons[0].vertices()[0].x() - cube.polygons[0].vertices()[0].x()) > 0.001F;
            float var26 = var7 - var9;
            list.add(
               new Cube(
                  var29,
                  var30,
                  cube.minX,
                  cube.minY - var32 / 2.0F,
                  cube.minZ,
                  var6,
                  var9,
                  var8,
                  var31,
                  var32 / 2.0F,
                  var33,
                  var25,
                  var27,
                  var28,
                  sides(Direction.DOWN)
               )
            );
            list.add(new Cube(var29, var30, cube.minX, var1, cube.minZ, var6, 0.0F, var8, var31, 0.0F, var33, var25, var27, var28, EnumSet.of(Direction.DOWN)));
            list2.add(
               new Cube(
                  var29,
                  var30 + var9,
                  cube.minX - var2,
                  var32 / 2.0F,
                  cube.minZ - var3,
                  var6,
                  var26,
                  var8,
                  var31,
                  var32 / 2.0F,
                  var33,
                  var25,
                  var27,
                  var28,
                  SIDES
               )
            );
            list2.add(
               new Cube(
                  var29, var30, cube.minX - var2, 0.0F, cube.minZ - var3, var6, 0.0F, var8, var31, 0.0F, var33, var25, var27, var28, EnumSet.of(Direction.DOWN)
               )
            );
            list2.add(
               new Cube(
                  var29,
                  var30,
                  cube.minX - var2,
                  var26 + var32,
                  cube.minZ - var3,
                  var6,
                  0.0F,
                  var8,
                  var31,
                  0.0F,
                  var33,
                  var25,
                  var27,
                  var28,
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

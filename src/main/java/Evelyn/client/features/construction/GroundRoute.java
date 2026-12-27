package Evelyn.client.features.construction;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;

public final class GroundRoute {
   private GroundRoute() {
   }

   public static List<BlockPos> find(BlockPos pos, GroundRoute.Terrain terrain, Predicate<BlockPos> predicate, Predicate<BlockPos> predicate2) {
      ArrayDeque arrayDeque = new ArrayDeque();
      HashMap map = new HashMap();
      pos = pos.immutable();
      arrayDeque.add(pos);
      map.put(pos, pos);

      while (!arrayDeque.isEmpty() && map.size() <= 8192) {
         BlockPos pos3 = (BlockPos)arrayDeque.removeFirst();
         if (predicate.test(pos3)) {
            ArrayList list = new ArrayList();

            for (BlockPos pos4 = pos3; !pos4.equals(pos); pos4 = (BlockPos)map.get(pos4)) {
               list.add(pos4);
            }

            Collections.reverse(list);
            return list;
         }

         for (int[] array : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            for (int yOffset : new int[]{0, 1, -1}) {
               BlockPos pos2 = pos3.offset(array[0], yOffset, array[1]);
               if (map.size() >= 8192) {
                  break;
               }

               if (!map.containsKey(pos2) && predicate2.test(pos2) && terrain.standable(pos2) && terrain.transition(pos3, pos2)) {
                  map.put(pos2, pos3);
                  arrayDeque.addLast(pos2);
               }
            }
         }
      }

      return null;
   }

   public interface Terrain {
      boolean standable(BlockPos pos);

      boolean transition(BlockPos pos, BlockPos pos2);
   }
}

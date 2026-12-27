package Evelyn.client.api.utils.player;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class FlightObstacleScanner {
   private FlightObstacleScanner() {
   }

   public static boolean hasObstacle(ClientLevel level, Entity entity, double var2) {
      if (level != null && entity != null && Double.isFinite(var2)) {
         var2 = Math.max(1.0, Math.min(32.0, var2));
         AABB box = entity.getBoundingBox();
         double var5 = var2 * var2;
         int var7 = Mth.floor(box.minX - var2);
         int var8 = Mth.floor(box.maxX + var2);
         int var9 = Mth.floor(box.minZ - var2);
         int var10 = Mth.floor(box.maxZ + var2);
         int var11 = Math.max(level.getMinY(), Mth.floor(box.minY) - 1);
         int var12 = Math.min(level.getMaxY() - 1, Mth.floor(box.maxY + var2));
         CollisionContext collisionContext = CollisionContext.of(entity);
         MutableBlockPos mutableBlockPos = new MutableBlockPos();

         for (int index6 = var7 >> 4; index6 <= var8 >> 4; index6++) {
            for (int index2 = var9 >> 4; index2 <= var10 >> 4; index2++) {
               LevelChunk levelChunk = level.getChunkSource().getChunk(index6, index2, ChunkStatus.FULL, false);
               if (levelChunk != null) {
                  int var18 = Math.max(var7, index6 << 4);
                  int var19 = Math.min(var8, (index6 << 4) + 15);
                  int var20 = Math.max(var9, index2 << 4);
                  int var21 = Math.min(var10, (index2 << 4) + 15);

                  for (int index4 = var11 >> 4; index4 <= var12 >> 4; index4++) {
                     LevelChunkSection levelChunkSection = levelChunk.getSection(level.getSectionIndexFromSectionY(index4));
                     if (!levelChunkSection.hasOnlyAir()) {
                        int var24 = Math.max(var11, index4 << 4);
                        int var25 = Math.min(var12, (index4 << 4) + 15);

                        for (int index5 = var24; index5 <= var25; index5++) {
                           for (int index = var18; index <= var19; index++) {
                              for (int index3 = var20; index3 <= var21; index3++) {
                                 double var29 = Math.max(0.0, Math.max(box.minX - (index + 1), index - box.maxX));
                                 double var31 = Math.max(
                                    0.0,
                                    Math.max(box.minY - (index5 + 1.5), index5 - box.maxY)
                                 );
                                 double var33 = Math.max(0.0, Math.max(box.minZ - (index3 + 1), index3 - box.maxZ));
                                 if (!(var29 * var29 + var31 * var31 + var33 * var33 > var5)) {
                                    BlockState state2 = levelChunkSection.getBlockState(index & 15, index5 & 15, index3 & 15);
                                    if (!state2.isAir()) {
                                       mutableBlockPos.set(index, index5, index3);
                                       VoxelShape voxelShape = state2.getCollisionShape(level, mutableBlockPos, collisionContext);
                                       if (!voxelShape.isEmpty()) {
                                          AABB box2 = voxelShape.bounds().move(index, index5, index3);
                                          if (isAboveFeet(box2.maxY, box.minY) && box.distanceToSqr(box2) <= var5) {
                                             return true;
                                          }
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean isAboveFeet(double var0, double var2) {
      return var0 > var2 + 1e-05;
   }
}

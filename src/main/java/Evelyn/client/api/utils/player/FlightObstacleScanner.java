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

   public static boolean hasObstacle(ClientLevel level, Entity entity, double radius) {
      if (level != null && entity != null && Double.isFinite(radius)) {
         radius = Math.max(1.0, Math.min(32.0, radius));
         AABB box = entity.getBoundingBox();
         double radiusSq = radius * radius;
         int minX2 = Mth.floor(box.minX - radius);
         int maxX2 = Mth.floor(box.maxX + radius);
         int minZ2 = Mth.floor(box.minZ - radius);
         int maxZ2 = Mth.floor(box.maxZ + radius);
         int minY2 = Math.max(level.getMinY(), Mth.floor(box.minY) - 1);
         int maxY2 = Math.min(level.getMaxY() - 1, Mth.floor(box.maxY + radius));
         CollisionContext collisionContext = CollisionContext.of(entity);
         MutableBlockPos mutableBlockPos = new MutableBlockPos();

         for (int index6 = minX2 >> 4; index6 <= maxX2 >> 4; index6++) {
            for (int index2 = minZ2 >> 4; index2 <= maxZ2 >> 4; index2++) {
               LevelChunk levelChunk = level.getChunkSource().getChunk(index6, index2, ChunkStatus.FULL, false);
               if (levelChunk != null) {
                  int sliceMinX = Math.max(minX2, index6 << 4);
                  int sliceMaxX = Math.min(maxX2, (index6 << 4) + 15);
                  int sliceMinZ = Math.max(minZ2, index2 << 4);
                  int sliceMaxZ = Math.min(maxZ2, (index2 << 4) + 15);

                  for (int index4 = minY2 >> 4; index4 <= maxY2 >> 4; index4++) {
                     LevelChunkSection levelChunkSection = levelChunk.getSection(level.getSectionIndexFromSectionY(index4));
                     if (!levelChunkSection.hasOnlyAir()) {
                        int sliceMinY = Math.max(minY2, index4 << 4);
                        int sliceMaxY = Math.min(maxY2, (index4 << 4) + 15);

                        for (int index5 = sliceMinY; index5 <= sliceMaxY; index5++) {
                           for (int index = sliceMinX; index <= sliceMaxX; index++) {
                              for (int index3 = sliceMinZ; index3 <= sliceMaxZ; index3++) {
                                 double width = Math.max(0.0, Math.max(box.minX - (index + 1), index - box.maxX));
                                 double height = Math.max(
                                    0.0,
                                    Math.max(box.minY - (index5 + 1.5), index5 - box.maxY)
                                 );
                                 double depth = Math.max(0.0, Math.max(box.minZ - (index3 + 1), index3 - box.maxZ));
                                 if (!(width * width + height * height + depth * depth > radiusSq)) {
                                    BlockState state2 = levelChunkSection.getBlockState(index & 15, index5 & 15, index3 & 15);
                                    if (!state2.isAir()) {
                                       mutableBlockPos.set(index, index5, index3);
                                       VoxelShape voxelShape = state2.getCollisionShape(level, mutableBlockPos, collisionContext);
                                       if (!voxelShape.isEmpty()) {
                                          AABB box2 = voxelShape.bounds().move(index, index5, index3);
                                          if (isAboveFeet(box2.maxY, box.minY) && box.distanceToSqr(box2) <= radiusSq) {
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

   public static boolean isAboveFeet(double topY, double feetY) {
      return topY > feetY + 1e-05;
   }
}

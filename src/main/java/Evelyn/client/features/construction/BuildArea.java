package Evelyn.client.features.construction;

import net.minecraft.core.BlockPos;

public record BuildArea(BlockPos min, BlockPos max) {
   public static final int MAX_VOLUME = 16384;

   public BuildArea(BlockPos min, BlockPos max) {
      min = min.immutable();
      max = max.immutable();
      long deltaX = (long)max.getX() - min.getX() + 1L;
      long deltaY = (long)max.getY() - min.getY() + 1L;
      long deltaZ = (long)max.getZ() - min.getZ() + 1L;
      if (deltaX < 1L || deltaY < 1L || deltaZ < 1L || deltaX > 64L || deltaY > 32L || deltaZ > 64L || deltaX * deltaY * deltaZ > 16384L) {
         throw new IllegalArgumentException("选区最大 64×32×64，总体积不能超过 16384 方块");
      }

      if (Math.abs((long)min.getX()) <= 29999980L
         && Math.abs((long)max.getX()) <= 29999980L
         && Math.abs((long)min.getZ()) <= 29999980L
         && Math.abs((long)max.getZ()) <= 29999980L) {
         this.min = min;
         this.max = max;
      } else {
         throw new IllegalArgumentException("选区坐标超出世界范围");
      }
   }

   public static BuildArea between(BlockPos pos2, BlockPos pos) {
      return new BuildArea(
         new BlockPos(Math.min(pos2.getX(), pos.getX()), Math.min(pos2.getY(), pos.getY()), Math.min(pos2.getZ(), pos.getZ())),
         new BlockPos(Math.max(pos2.getX(), pos.getX()), Math.max(pos2.getY(), pos.getY()), Math.max(pos2.getZ(), pos.getZ()))
      );
   }

   public static BlockPos parse(String text) {
      if (text != null && text.length() <= 100) {
         String[] array = text.trim().split("[\\s,，:：]+");
         if (array.length != 3) {
            throw new IllegalArgumentException("坐标应为 X Y Z，例如 100 64 200");
         }

         try {
            return new BlockPos(Integer.parseInt(array[0]), Integer.parseInt(array[1]), Integer.parseInt(array[2]));
         } catch (NumberFormatException error) {
            throw new IllegalArgumentException("坐标必须为整数");
         }
      } else {
         throw new IllegalArgumentException("坐标应为 X Y Z");
      }
   }

   public boolean contains(BlockPos pos) {
      return pos.getX() >= this.min.getX()
         && pos.getX() <= this.max.getX()
         && pos.getY() >= this.min.getY()
         && pos.getY() <= this.max.getY()
         && pos.getZ() >= this.min.getZ()
         && pos.getZ() <= this.max.getZ();
   }

   public boolean withinWorkMargin(BlockPos pos) {
      return pos.getX() >= this.min.getX() - 4
         && pos.getX() <= this.max.getX() + 4
         && pos.getZ() >= this.min.getZ() - 4
         && pos.getZ() <= this.max.getZ() + 4
         && pos.getY() >= this.min.getY() - 4
         && pos.getY() <= this.max.getY() + 3;
   }

   public int volume() {
      return (this.max.getX() - this.min.getX() + 1) * (this.max.getY() - this.min.getY() + 1) * (this.max.getZ() - this.min.getZ() + 1);
   }

   public Iterable<BlockPos> positions() {
      return BlockPos.betweenClosed(this.min, this.max);
   }
}

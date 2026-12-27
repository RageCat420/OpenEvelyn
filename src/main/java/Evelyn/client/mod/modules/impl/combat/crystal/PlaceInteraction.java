package Evelyn.client.mod.modules.impl.combat.crystal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

public class PlaceInteraction {
   private final BlockPos pos;
   private final Block block;
   private final Direction direction;
   private final InteractionHand hand;

   public PlaceInteraction(BlockPos pos, Block block, Direction direction, InteractionHand hand) {
      this.pos = pos;
      this.block = block;
      this.direction = direction;
      this.hand = hand;
   }

   public BlockPos getPos() {
      return this.pos;
   }

   public BlockPos getInteractPos() {
      return this.pos.relative(this.direction.getOpposite());
   }

   public Vec3 getInteractVec() {
      return Vec3.atCenterOf(this.getInteractPos())
         .add(
            this.direction.getStepX() * 0.5,
            this.direction.getStepY() * 0.5,
            this.direction.getStepZ() * 0.5
         );
   }

   @Override
   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else {
         return !(o instanceof PlaceInteraction that) ? false : this.pos.equals(that.pos);
      }
   }

   @Override
   public int hashCode() {
      return this.pos.hashCode();
   }
}

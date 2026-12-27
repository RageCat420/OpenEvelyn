package Evelyn.client.mod.modules.impl.combat.piston;

import Evelyn.client.api.utils.math.DamageUtils;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.impl.combat.PistonCrystalPlus;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.RedstoneWallTorchBlock;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class PistonSiteView implements PistonSites.View {
   final Minecraft mc = Minecraft.getInstance();
   final PistonCrystalPlus module;
   final Player player;
   final BlockPos origin;
   final Vec3 eye;
   final double rangeSquared;
   final boolean torch;
   private final Map<Vec3, PistonSiteView.Effects> damageCache = new HashMap<>();
   private final Map<PistonSiteView.ForecastKey, PistonSites.Landing> forecasts = new HashMap<>();
   private final Map<PistonSiteView.ForecastKey, Vec3> points = new HashMap<>();
   private final Map<BlockPos, BlockState> state = new HashMap<>();
   private final Map<BlockPos, Boolean> crystals = new HashMap<>();
   private final Map<BlockPos, Boolean> canCrystal = new HashMap<>();
   private final Map<BlockPos, Boolean> canBlock = new HashMap<>();

   public PistonSiteView(PistonCrystalPlus pistonCrystalPlus, Player targetPlayer) {
      this.module = pistonCrystalPlus;
      this.player = targetPlayer;
      this.origin = targetPlayer.blockPosition();
      this.eye = this.mc.player.getEyePosition();
      double range2 = pistonCrystalPlus.range.getValueFloat();
      this.rangeSquared = range2 * range2;
      this.torch = pistonCrystalPlus.redStoneMode.getValue() == PistonCrystalPlus.RedstoneMode.Torch;
   }

   private BlockState state(BlockPos pos) {
      return this.state.computeIfAbsent(pos, this.mc.level::getBlockState);
   }

   private PistonSiteView.Effects effects(Vec3 vec) {
      return this.damageCache
         .computeIfAbsent(
            vec,
            explosionPos -> {
               float targetDamage = DamageUtils.calculateDamage(explosionPos, this.player);
               float selfDamage = DamageUtils.calculateDamage(explosionPos, this.mc.player);
               return new PistonSiteView.Effects(
                  targetDamage,
                  selfDamage,
                  Float.isFinite(targetDamage)
                     && Float.isFinite(selfDamage)
                     && targetDamage > this.module.minDamage.getValueFloat()
                     && selfDamage <= this.module.maxSelfDmg.getValueFloat()
                     && (!this.module.noSuicide.getValue() || selfDamage < EntityUtil.getHealth(this.mc.player))
               );
            }
         );
   }

   public boolean safeAt(Vec3 vec) {
      return this.effects(vec).safe && this.eye.distanceToSqr(vec) <= this.rangeSquared;
   }

   @Override
   public PistonSites.Landing predict(PistonSites.Layout layout) {
      PistonSiteView.ForecastKey forecastKey = new PistonSiteView.ForecastKey(layout.piston(), layout.push(), layout.crystal(), layout.goal());
      return this.forecasts
         .computeIfAbsent(
            forecastKey,
            cacheKey -> {
               EndCrystal crystal2 = this.crystalHere(layout.crystal()) ? this.centerCrystal(layout.crystal()) : null;
               Vec3 vec = crystal2 == null ? Vec3.atBottomCenterOf(layout.crystal()) : crystal2.position();
               AABB box = crystal2 == null ? EntityType.END_CRYSTAL.getDimensions().makeBoundingBox(vec) : crystal2.getBoundingBox();
               Vec3 vec3 = new Vec3(layout.push().getStepX(), 0.0, layout.push().getStepZ()).scale(PistonMotion.stroke(layout, vec));
               Vec3 vec4 = Entity.collideBoundingBox(crystal2, vec3, box, this.mc.level, List.of());
               Vec3 vec2 = vec.add(vec4);
               this.points.put(cacheKey, vec2);
               double landingDepth = PistonMotion.depth(layout, vec2);
               if (PistonMotion.inCorridor(layout, vec2)
                  && !(PistonMotion.project(vec, vec2, layout.push()) <= 0.05)
                  && !(this.eye.distanceToSqr(vec2) > this.rangeSquared)) {
                  PistonSiteView.Effects effects2 = this.effects(vec2);
                  return new PistonSites.Landing(landingDepth, effects2.target, effects2.self, effects2.safe);
               } else {
                  return new PistonSites.Landing(landingDepth, 0.0F, 0.0F, false, true);
               }
            }
         );
   }

   public Vec3 landingPoint(PistonSites.Layout layout) {
      this.predict(layout);
      return this.points.get(new PistonSiteView.ForecastKey(layout.piston(), layout.push(), layout.crystal(), layout.goal()));
   }

   public Entity bindCrystal(PistonMotion.Track track, PistonSites.Layout layout) {
      AABB box = new AABB(layout.crystal()).minmax(new AABB(layout.goal())).inflate(0.5);

      for (EndCrystal crystal2 : BlockUtil.getEndCrystals(box)) {
         if (crystal2.isAlive() && track.bind(crystal2.getUUID(), crystal2.position(), layout)) {
            return crystal2;
         }
      }

      return null;
   }

   public boolean finished(PistonSites.Layout layout) {
      return this.pistonHere(layout.piston(), layout.push())
         && this.extended(layout.piston())
         && this.state(layout.piston().relative(layout.push())).getBlock() instanceof PistonHeadBlock;
   }

   @Override
   public boolean otherSignal(BlockPos pos) {
      return this.mc.level.hasNeighborSignal(pos);
   }

   @Override
   public boolean allowedDirection(Direction direction) {
      return !this.module.rotate.getValue()
         ? Direction.orderedByNearest(this.mc.player)[0] == direction
         : this.module.yawDeceive.getValue() || this.mc.player.getDirection() == direction;
   }

   public List<BlockPos> anchors() {
      ArrayList list = new ArrayList(4);
      list.add(this.origin);
      AABB box = this.player.getBoundingBox();
      int minX2 = Mth.floor(box.minX + 0.001);
      int maxX2 = Mth.floor(box.maxX - 0.001);
      int minZ2 = Mth.floor(box.minZ + 0.001);
      int maxZ2 = Mth.floor(box.maxZ - 0.001);

      for (int index2 = minX2; index2 <= maxX2; index2++) {
         for (int index = minZ2; index <= maxZ2; index++) {
            BlockPos pos = new BlockPos(index2, this.origin.getY(), index);
            if (!list.contains(pos)) {
               list.add(pos);
            }
         }
      }

      return list;
   }

   public int latency() {
      ClientPacketListener clientPacketListener = this.mc.getConnection();
      if (clientPacketListener == null) {
         return 0;
      }

      PlayerInfo info = clientPacketListener.getPlayerInfo(this.mc.player.getUUID());
      return info == null ? 0 : Mth.clamp(info.getLatency(), 0, 1000);
   }

   @Override
   public PistonSites.Reason rejection(PistonSites.Landing landing) {
      if (landing.blocked() || landing.depth() < -2.4414062E-4F || landing.depth() >= 1.0002441F) {
         return PistonSites.Reason.LANDING;
      } else {
         return !(landing.damage() > this.module.minDamage.getValueFloat()) ? PistonSites.Reason.DAMAGE : PistonSites.Reason.SELF;
      }
   }

   @Override
   public boolean inRange(BlockPos pos) {
      return this.eye.distanceToSqr(pos.getCenter()) <= this.rangeSquared;
   }

   @Override
   public boolean crystalHere(BlockPos pos) {
      return this.crystals.computeIfAbsent(pos, blockPos -> this.centerCrystal(blockPos) != null);
   }

   public EndCrystal centerCrystal(BlockPos pos) {
      for (EndCrystal crystal : BlockUtil.getEndCrystals(new AABB(pos))) {
         if (crystal.isAlive() && crystal.blockPosition().equals(pos)) {
            return crystal;
         }
      }

      return null;
   }

   @Override
   public boolean canCrystal(BlockPos pos) {
      return this.canCrystal.computeIfAbsent(pos, BlockUtil::canPlaceCrystal);
   }

   @Override
   public boolean pistonHere(BlockPos pos, Direction direction) {
      BlockState state2 = this.state(pos);
      return state2.getBlock() instanceof PistonBaseBlock && state2.getValue(PistonBaseBlock.FACING) == direction;
   }

   @Override
   public boolean extended(BlockPos pos) {
      BlockState state2 = this.state(pos);
      return state2.getBlock() instanceof PistonBaseBlock && (Boolean)state2.getValue(PistonBaseBlock.EXTENDED);
   }

   @Override
   public boolean clearHead(BlockPos pos) {
      return this.state(pos).isAir() || this.state(pos).canBeReplaced();
   }

   @Override
   public boolean ownHead(BlockPos pos, Direction direction) {
      BlockState state2 = this.state(pos);
      return (state2.getBlock() instanceof PistonHeadBlock || state2.getBlock() instanceof MovingPistonBlock) && state2.getValue(PistonHeadBlock.FACING) == direction;
   }

   @Override
   public boolean powerHere(BlockPos pos2, BlockPos pos) {
      BlockState state2 = this.state(pos2);
      return !this.torch
         ? state2.is(Blocks.REDSTONE_BLOCK)
         : state2.getBlock() instanceof RedstoneTorchBlock
            && (Boolean)state2.getValue(RedstoneTorchBlock.LIT)
            && state2.getSignal(this.mc.level, pos2, Direction.getNearest(pos2.subtract(pos), Direction.UP)) > 0;
   }

   @Override
   public boolean canBlock(BlockPos pos) {
      return this.canBlock.computeIfAbsent(pos, BlockUtil::canPlace);
   }

   private boolean possibleClick(BlockPos pos, Direction direction, BlockPos pos2) {
      BlockPos pos3 = pos.relative(direction);
      return (pos3.equals(pos2) || BlockUtil.canClick(pos3) && !BlockUtil.canReplace(pos3)) && BlockUtil.isStrictDirection(pos3, direction.getOpposite());
   }

   public Direction torchSupport(BlockPos pos, BlockPos pos2) {
      return this.torchSupport(pos, pos2, !(this.state(pos2).getBlock() instanceof PistonBaseBlock));
   }

   private Direction torchSupport(BlockPos pos2, BlockPos pos, boolean noPiston) {
      for (Direction direction : Direction.values()) {
         if (direction != Direction.UP && this.possibleClick(pos2, direction, noPiston ? null : pos)) {
            BlockState state2 = direction == Direction.DOWN
               ? Blocks.REDSTONE_TORCH.defaultBlockState()
               : (BlockState)Blocks.REDSTONE_WALL_TORCH.defaultBlockState().setValue(RedstoneWallTorchBlock.FACING, direction.getOpposite());
            if ((state2.canSurvive(this.mc.level, pos2) || !noPiston && pos2.relative(direction).equals(pos))
               && state2.getSignal(this.mc.level, pos2, Direction.getNearest(pos2.subtract(pos), Direction.UP)) > 0) {
               return direction;
            }
         }
      }

      return null;
   }

   @Override
   public boolean canPowerBefore(BlockPos pos2, BlockPos pos) {
      return this.torch ? BlockUtil.canReplace(pos2) && !BlockUtil.hasEntity(pos2, false) && this.torchSupport(pos2, pos, true) != null : this.canBlock(pos2);
   }

   @Override
   public boolean canPower(BlockPos pos2, BlockPos pos) {
      if (!this.torch) {
         if (this.canBlock(pos2)) {
            return true;
         }

         if (BlockUtil.canReplace(pos2) && !BlockUtil.hasEntity(pos2, false)) {
            for (Direction direction : Direction.values()) {
               if (pos2.relative(direction).equals(pos) && this.possibleClick(pos2, direction, pos)) {
                  return true;
               }
            }

            return false;
         } else {
            return false;
         }
      } else {
         return BlockUtil.canReplace(pos2) && !BlockUtil.hasEntity(pos2, false) && this.torchSupport(pos2, pos, false) != null;
      }
   }

   @Override
   public boolean futurePistonSupport(BlockPos pos, BlockPos pos2) {
      if (!this.torch && this.canBlock(pos2) && BlockUtil.canReplace(pos) && !BlockUtil.hasEntity(pos, false)) {
         for (Direction direction : Direction.values()) {
            if (pos.relative(direction).equals(pos2) && this.possibleClick(pos, direction, pos2)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private record Effects(float target, float self, boolean safe) {
   }

   private record ForecastKey(BlockPos piston, Direction direction, BlockPos crystal, BlockPos goal) {
   }
}

package Evelyn.client.features.construction;

import Evelyn.asm.accessors.IConstructionInput;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.MainHandPacketGuard;
import Evelyn.client.api.utils.world.BlockUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class MinecraftConstructionPort implements ConstructionTask.Port {
   private final Minecraft mc = Minecraft.getInstance();
   private final ClientPacketListener connection;
   private final LocalPlayer player;
   private final String dimension;
   private final ConstructionModules modules = new ConstructionModules();
   private final boolean packetMining;
   private final String temporaryBlock;
   private final String protectedIds;
   private boolean leased;
   private boolean manual;
   private BlockPos moving;
   private BlockPos mining;
   private float health;
   private Input ownedInput;
   private Input previousInput;
   private Vec2 previousVector;
   private int toolReserve = 10;
   private int originalToolSlot = -1;
   private int miningToolSlot = -1;
   private boolean stopWhenFull = true;

   public MinecraftConstructionPort(boolean usePacketMining, String text, String text2) {
      if (this.mc.player != null && this.mc.level != null && this.mc.getConnection() != null) {
         this.packetMining = usePacketMining;
         this.temporaryBlock = text;
         this.protectedIds = text2;
         this.connection = this.mc.getConnection();
         this.player = this.mc.player;
         this.dimension = this.mc.level.dimension().identifier().toString();
         this.health = this.player.getHealth();
      } else {
         throw new IllegalArgumentException("请先进入世界");
      }
   }

   @Override
   public BlockPos feet() {
      return this.player.blockPosition();
   }

   @Override
   public boolean arrived(BlockPos pos) {
      double deltaX = this.player.getX() - (pos.getX() + 0.5);
      double deltaZ = this.player.getZ() - (pos.getZ() + 0.5);
      return deltaX * deltaX + deltaZ * deltaZ < 0.1
         && Math.abs(this.player.getY() - pos.getY()) < 0.25
         && this.player.onGround();
   }

   @Override
   public boolean loaded(BlockPos pos) {
      return this.mc.level != null && pos.getY() >= this.mc.level.getMinY() && pos.getY() < this.mc.level.getMaxY() && this.mc.level.hasChunkAt(pos);
   }

   @Override
   public BlockState state(BlockPos pos) {
      return this.mc.level.getBlockState(pos);
   }

   @Override
   public boolean protectedBlock(BlockPos pos) {
      BlockState state2 = this.state(pos);
      String text = BuiltInRegistries.BLOCK.getKey(state2.getBlock()).toString();
      if (!state2.hasBlockEntity()
         && !(state2.getBlock() instanceof BedBlock)
         && !(state2.getBlock() instanceof DoorBlock)
         && !(state2.getBlock() instanceof TrapDoorBlock)
         && !(state2.getBlock() instanceof RedStoneWireBlock)
         && !(state2.getBlock() instanceof DiodeBlock)) {
         for (String text2 : this.protectedIds.split("[;,；，\\s]+")) {
            if (!text2.isBlank() && text.equals(text2.trim())) {
               return true;
            }
         }

         return state2.getDestroySpeed(this.mc.level, pos) < 0.0F;
      } else {
         return true;
      }
   }

   @Override
   public String breakProblem(BlockPos pos) {
      if (this.protectedBlock(pos)) {
         return "该方块受保护";
      }

      if (!new AABB(pos).intersects(this.player.getBoundingBox())
         && (pos.getY() > this.feet().getY() - 1 || Math.abs(pos.getX() - this.feet().getX()) > 1 || Math.abs(pos.getZ() - this.feet().getZ()) > 1)) {
         if (this.state(pos.above()).getBlock() instanceof FallingBlock) {
            return "上方有重力方块，请先处理";
         }

         for (Direction direction : Direction.values()) {
            BlockPos pos2 = pos.relative(direction);
            if (!this.loaded(pos2) || !this.state(pos2).getFluidState().isEmpty()) {
               return "附近有液体或未加载方块";
            }
         }

         return null;
      } else {
         return "保留玩家站位和支撑";
      }
   }

   @Override
   public boolean standable(BlockPos pos) {
      return this.loaded(pos.below()) && this.loaded(pos) && this.loaded(pos.above())
         ? this.state(pos.below()).isCollisionShapeFullBlock(this.mc.level, pos.below())
            && this.state(pos).getCollisionShape(this.mc.level, pos).isEmpty()
            && this.state(pos.above()).getCollisionShape(this.mc.level, pos.above()).isEmpty()
            && this.state(pos).getFluidState().isEmpty()
            && this.state(pos.above()).getFluidState().isEmpty()
            && !this.hazard(pos.below())
            && !this.hazard(pos)
            && !this.hazard(pos.above())
         : false;
   }

   private boolean hazard(BlockPos pos) {
      Block block = this.state(pos).getBlock();
      return block == Blocks.MAGMA_BLOCK
         || block == Blocks.CAMPFIRE
         || block == Blocks.SOUL_CAMPFIRE
         || block == Blocks.CACTUS
         || block == Blocks.FIRE
         || block == Blocks.SOUL_FIRE
         || block == Blocks.POWDER_SNOW
         || block == Blocks.LAVA;
   }

   @Override
   public boolean transition(BlockPos pos2, BlockPos pos) {
      int deltaX = Math.abs(pos2.getX() - pos.getX());
      int deltaZ = Math.abs(pos2.getZ() - pos.getZ());
      int y = pos.getY() - pos2.getY();
      if (deltaX + deltaZ == 0) {
         return Math.abs(y) <= 1 && this.standable(pos);
      } else {
         return deltaX + deltaZ == 1 && y >= -1 && y <= 1 && this.standable(pos)
            ? y <= 0 || this.loaded(pos2.above(2)) && this.state(pos2.above(2)).getCollisionShape(this.mc.level, pos2.above(2)).isEmpty()
            : false;
      }
   }

   @Override
   public boolean canAct(BlockPos pos) {
      return this.safeWorkAt(this.feet(), pos) && this.reachable(this.player.getEyePosition(), pos);
   }

   @Override
   public boolean canActFrom(BlockPos pos, BlockPos pos2) {
      return this.standable(pos)
         && this.safeWorkAt(pos, pos2)
         && this.reachable(
            new Vec3(
               pos.getX() + 0.5,
               pos.getY() + this.player.getEyeHeight(),
               pos.getZ() + 0.5
            ),
            pos2
         );
   }

   private boolean safeWorkAt(BlockPos pos2, BlockPos pos) {
      return new AABB(
               pos2.getX() + 0.2,
               pos2.getY(),
               pos2.getZ() + 0.2,
               pos2.getX() + 0.8,
               pos2.getY() + 1.8,
               pos2.getZ() + 0.8
            )
            .intersects(new AABB(pos))
         ? false
         : this.state(pos).canBeReplaced()
            || pos.getY() > pos2.getY() - 1
            || Math.abs(pos.getX() - pos2.getX()) > 1
            || Math.abs(pos.getZ() - pos2.getZ()) > 1;
   }

   private boolean reachable(Vec3 vec, BlockPos pos) {
      if (!this.loaded(pos)) {
         return false;
      }

      double interactionRange = Math.min(4.5, this.player.blockInteractionRange());
      if (this.state(pos).canBeReplaced()) {
         for (Direction direction : Direction.values()) {
            BlockPos pos2 = pos.relative(direction);
            if (this.loaded(pos2) && !this.state(pos2).canBeReplaced()) {
               Vec3 vec2 = pos2.getCenter().relative(direction.getOpposite(), 0.499);
               if (!(vec.distanceToSqr(vec2) > interactionRange * interactionRange)) {
                  BlockHitResult blockHitResult = this.mc
                     .level
                     .clip(new ClipContext(vec, vec2, net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, this.player));
                  if (blockHitResult.getBlockPos().equals(pos2)) {
                     return true;
                  }
               }
            }
         }

         return false;
      } else {
         return vec.distanceToSqr(pos.getCenter()) > interactionRange * interactionRange
            ? false
            : this.mc
               .level
               .clip(new ClipContext(vec, pos.getCenter(), net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, this.player))
               .getBlockPos()
               .equals(pos);
      }
   }

   @Override
   public boolean startBreak(BlockPos pos) {
      String text = this.inventoryProblem(pos);
      if (text != null) {
         throw new IllegalStateException(text);
      }

      this.mining = pos.immutable();
      if (this.packetMining) {
         return this.modules.mine(pos);
      }

      int toolSlot = this.plainTool(pos);
      if (toolSlot >= 0) {
         if (this.originalToolSlot < 0) {
            this.originalToolSlot = this.player.getInventory().getSelectedSlot();
         }

         this.miningToolSlot = toolSlot;
         InventoryUtil.switchToSlot(toolSlot);
      }

      return this.mc.gameMode != null && this.mc.gameMode.startDestroyBlock(pos, BlockUtil.getClickSide(pos));
   }

   public void configureInventory(int reserve, boolean stopWhenFullEnabled) {
      this.toolReserve = Math.max(1, Math.min(100, reserve));
      this.stopWhenFull = stopWhenFullEnabled;
   }

   private int plainTool(BlockPos pos) {
      int bestSlot = -1;
      float bestSpeed = 0.0F;

      for (int index = 0; index < 9; index++) {
         ItemStack stack = this.player.getInventory().getItem(index);
         if (!stack.isEmpty() && (!stack.isDamageableItem() || stack.getMaxDamage() - stack.getDamageValue() > this.toolReserve)) {
            float destroySpeed = stack.getDestroySpeed(this.state(pos));
            if (destroySpeed > bestSpeed) {
               bestSpeed = destroySpeed;
               bestSlot = index;
            }
         }
      }

      return bestSlot;
   }

   private String inventoryProblem(BlockPos pos) {
      if (this.stopWhenFull) {
         boolean hasEmptySlot = false;

         for (int index = 0; index < 36; index++) {
            if (this.player.getInventory().getItem(index).isEmpty()) {
               hasEmptySlot = true;
            }
         }

         if (!hasEmptySlot) {
            return "背包已满，请整理后继续";
         }
      }

      int packetMining2 = this.packetMining ? this.modules.miningTool(pos) : this.plainTool(pos);
      if (packetMining2 < 0) {
         packetMining2 = this.player.getInventory().getSelectedSlot();
      }

      if (packetMining2 >= 36) {
         throw new IllegalStateException("SpeedMine 返回未知工具槽，施工已停止");
      }

      if (packetMining2 >= 0) {
         ItemStack stack = this.player.getInventory().getItem(packetMining2);
         if (stack.isDamageableItem() && stack.getMaxDamage() - stack.getDamageValue() <= this.toolReserve) {
            return "挖掘工具已达到保留耐久，请更换后继续";
         }
      }

      return null;
   }

   public void pumpMining() {
      if (this.leased && !this.packetMining && this.mining != null && !this.state(this.mining).isAir() && this.canAct(this.mining) && this.mc.gameMode != null) {
         this.mc.gameMode.continueDestroyBlock(this.mining, BlockUtil.getClickSide(this.mining));
      }
   }

   @Override
   public boolean hasMaterial(BlockState state2) {
      return this.findMaterial(state2) >= 0;
   }

   private int findMaterial(BlockState state2) {
      for (int index = 0; index < 36; index++) {
         if (this.player.getInventory().getItem(index).is(state2.getBlock().asItem())) {
            return index;
         }
      }

      return -1;
   }

   @Override
   public BlockState scaffoldState() {
      Identifier id = Identifier.tryParse(this.temporaryBlock.trim());
      if (id != null && BuiltInRegistries.BLOCK.containsKey(id)) {
         BlockState state2 = ((Block)BuiltInRegistries.BLOCK.getValue(id)).defaultBlockState();
         return this.ordinary(state2, this.feet()) ? state2 : null;
      } else {
         return null;
      }
   }

   public boolean ordinary(BlockState state2, BlockPos pos) {
      return !state2.isAir()
         && !state2.hasBlockEntity()
         && state2.getFluidState().isEmpty()
         && !(state2.getBlock() instanceof FallingBlock)
         && state2.isCollisionShapeFullBlock(this.mc.level, pos)
         && state2.getBlock().asItem() != Items.AIR;
   }

   @Override
   public boolean place(BlockPos pos, BlockState state2, boolean skipProjection) {
      if (this.canAct(pos)
         && (this.state(pos).isAir() || this.state(pos).canBeReplaced())
         && !new AABB(pos).intersects(this.player.getBoundingBox())
         && this.ordinary(state2, pos)) {
         int materialSlot = this.findMaterial(state2);
         if (materialSlot < 0) {
            return false;
         }

         int selectedSlot = this.player.getInventory().getSelectedSlot();
         boolean[] array = new boolean[]{false};
         MainHandPacketGuard.run(
            () -> {
               if (this.leased
                  && this.mc.player == this.player
                  && this.mc.getConnection() == this.connection
                  && this.mc.screen == null
                  && !this.player.isUsingItem()
                  && this.player.isAlive()) {
                  boolean fromInventory = materialSlot >= 9;

                  try {
                     if (!skipProjection && this.modules.module("LitematicaPrinter") != null) {
                        array[0] = this.modules.placeProjection(pos, state2);
                     } else {
                        if (fromInventory) {
                           InventoryUtil.inventorySwap(materialSlot, selectedSlot);
                        } else {
                           InventoryUtil.switchToSlot(materialSlot);
                        }

                        array[0] = this.modules.placeScaffold(pos);
                     }
                  } finally {
                     if (fromInventory && (skipProjection || this.modules.module("LitematicaPrinter") == null)) {
                        InventoryUtil.inventorySwap(materialSlot, selectedSlot);
                     }

                     InventoryUtil.switchToSlot(selectedSlot);
                     if (FlowerClient.ROTATION != null) {
                        FlowerClient.ROTATION.snapBack();
                     }

                     if (fromInventory) {
                        EntityUtil.syncInventory();
                     }

                     if (this.player.input != null && this.mc.getConnection() == this.connection) {
                        this.connection.send(new ServerboundPlayerInputPacket(this.player.input.keyPresses));
                     }
                  }
               }
            }
         );
         return array[0];
      } else {
         return false;
      }
   }

   @Override
   public String guard() {
      if (this.mc.player != this.player
         || this.mc.level == null
         || this.mc.getConnection() != this.connection
         || !this.dimension.equals(this.mc.level.dimension().identifier().toString())) {
         return "连接、玩家或维度已变化";
      }

      if (!this.player.isAlive() || this.player.isFallFlying() || this.player.isPassenger()) {
         return "当前玩家状态不适合施工";
      }

      if (this.player.getHealth() < this.health) {
         this.health = this.player.getHealth();
         return "玩家受到伤害";
      }

      this.health = this.player.getHealth();
      if (this.mc.screen != null || this.player.isUsingItem() || !this.player.containerMenu.getCarried().isEmpty()) {
         return "界面或物品操作占用，请关闭后继续";
      }

      if (!this.manual && !this.mc.options.keyAttack.isDown() && !this.mc.options.keyUse.isDown()) {
         if (!this.leased || !this.modules.wasReenabled() && !this.modules.manualMine()) {
            if (this.mining != null && !this.state(this.mining).isAir()) {
               String text = this.inventoryProblem(this.mining);
               if (text != null) {
                  return text;
               }
            }

            return null;
         } else {
            return "其他模块或手动挖掘接管";
         }
      } else {
         return "玩家手动接管";
      }
   }

   @Override
   public void walk(BlockPos pos) {
      this.moving = pos.immutable();
      this.mining = null;
   }

   @Override
   public void stop() {
      this.moving = null;
      this.restoreInput();
   }

   @Override
   public void finishAction() {
      if (this.mining != null) {
         if (this.packetMining) {
            this.modules.stopMining();
         } else if (this.mc.gameMode != null) {
            this.mc.gameMode.stopDestroyBlock();
         }

         this.mining = null;
      }
   }

   @Override
   public void acquire() {
      if (!this.leased) {
         try {
            this.modules.acquire(this.packetMining);
            this.leased = true;
            this.manual = false;
         } catch (RuntimeException error) {
            this.modules.release();
            throw error;
         }
      }
   }

   @Override
   public void release() {
      this.stop();
      this.mining = null;
      this.leased = false;

      try {
         if (this.mc.gameMode != null) {
            this.mc.gameMode.stopDestroyBlock();
         }
      } finally {
         try {
            this.modules.release();
         } finally {
            if (this.originalToolSlot >= 0
               && this.mc.player == this.player
               && this.mc.getConnection() == this.connection
               && this.player.getInventory().getSelectedSlot() == this.miningToolSlot) {
               InventoryUtil.switchToSlot(this.originalToolSlot);
            }

            this.originalToolSlot = -1;
            this.miningToolSlot = -1;
         }
      }
   }

   public void restoreInput() {
      if (this.ownedInput != null && this.player.input != null && this.player.input.keyPresses == this.ownedInput) {
         this.player.input.keyPresses = this.previousInput;
         ((IConstructionInput)this.player.input).evelyn$setConstructionMove(this.previousVector);
      }

      this.ownedInput = null;
      this.previousInput = null;
      this.previousVector = null;
   }

   public void applyInput() {
      if (this.leased && this.mc.player == this.player && this.player.input != null) {
         Input input2 = this.player.input.keyPresses;
         if (input2.forward() || input2.backward() || input2.left() || input2.right() || input2.jump() || input2.shift() || input2.sprint()) {
            this.manual = true;
            this.stop();
         } else if (this.moving != null) {
            if (this.standable(this.moving) && this.transition(this.feet(), this.moving)) {
               double x = this.moving.getX() + 0.5 - this.player.getX();
               double z = this.moving.getZ() + 0.5 - this.player.getZ();
               this.player.setYRot((float)(Math.toDegrees(Math.atan2(z, x)) - 90.0));
               boolean needsJump = this.moving.getY() > this.player.getY() + 0.25;
               this.previousInput = input2;
               this.previousVector = this.player.input.getMoveVector();
               this.ownedInput = new Input(true, false, false, false, needsJump, false, false);
               this.player.input.keyPresses = this.ownedInput;
               ((IConstructionInput)this.player.input).evelyn$setConstructionMove(new Vec2(0.0F, 1.0F));
            } else {
               this.manual = true;
               this.stop();
            }
         }
      }
   }
}

package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.Render3DEvent;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InputCompatibility;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.PacketInput;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.core.impl.RotationManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.AntiCheat;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import fi.dy.masa.litematica.util.EasyPlaceProtocol;
import fi.dy.masa.litematica.util.PlacementHandler;
import fi.dy.masa.litematica.util.WorldUtils;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import java.awt.Color;
import net.fabricmc.loader.api.FabricLoader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class LitematicaPrinter extends Module {
   public static LitematicaPrinter INSTANCE;
   private final SliderSetting range = this.add(
      new SliderSetting(
         "Range",
         4.5,
         1.0,
         6.0,
         0.1
      )
   );
   private final SliderSetting blocksPerTick = this.add(new SliderSetting("BlocksPerTick", 2, 1, 20));
   private final SliderSetting tickDelay = this.add(new SliderSetting("TickDelay", 0, 0, 20));
   private final EnumSetting<LitematicaPrinter.Order> order = this.add(new EnumSetting<>("Order", LitematicaPrinter.Order.BottomUp));
   private final EnumSetting<LitematicaPrinter.Protocol> protocol = this.add(new EnumSetting<>("Protocol", LitematicaPrinter.Protocol.Auto));
   private final BooleanSetting inventorySwap = this.add(new BooleanSetting("InventorySwap", true));
   private final BooleanSetting rotate = this.add(new BooleanSetting("Rotate", true));
   private final BooleanSetting packetPlace = this.add(new BooleanSetting("PacketPlace", true));
   private final BooleanSetting autoSneak = this.add(new BooleanSetting("AutoSneak", true));
   private final BooleanSetting usingPause = this.add(new BooleanSetting("UsingPause", true));
   private final BooleanSetting movementPause = this.add(new BooleanSetting("MovementPause", false));
   private final BooleanSetting strictState = this.add(new BooleanSetting("StrictState", true));
   private final BooleanSetting renderTarget = this.add(new BooleanSetting("RenderTarget", true).setParent());
   private final ColorSetting targetColor = this.add(
      new ColorSetting("TargetColor", new Color(70, 210, 255, 80), this.renderTarget::isOpen).injectBoolean(true)
   );
   private int waitTicks;
   private int placedTotal;
   private int pendingCount;
   private int missingTypes;
   private BlockPos currentTarget;
   private boolean warnedNoSchematic;

   public LitematicaPrinter() {
      super("LitematicaPrinter", "Automatically places nearby blocks from the active Litematica projection", Module.Category.Player);
      this.setChinese("投影打印机");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      this.waitTicks = 0;
      this.placedTotal = 0;
      this.pendingCount = 0;
      this.missingTypes = 0;
      this.currentTarget = null;
      this.warnedNoSchematic = false;
   }

   @Override
   public void onDisable() {
      this.currentTarget = null;
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost() && !nullCheck()) {
         if (!this.usingPause.getValue() || !mc.player.isUsingItem()) {
            if (!this.movementPause.getValue()
               || InputCompatibility.forward(mc.player.input) == 0.0F
                  && InputCompatibility.strafe(mc.player.input) == 0.0F) {
               if (this.waitTicks > 0) {
                  this.waitTicks--;
               } else if (!Bridge.available()) {
                  this.currentTarget = null;
                  this.pendingCount = 0;
                  if (!this.warnedNoSchematic) {
                     this.sendMessage("§e投影打印机：需要安装 Litematica 模组。");
                     this.warnedNoSchematic = true;
                  }
               } else {
                  Bridge.tick(this);
               }
            }
         }
      }
   }

   @EventListener
   public void onRender3D(Render3DEvent event) {
      if (this.renderTarget.getValue() && this.currentTarget != null) {
         Color color = this.targetColor.getValue();
         event.drawFill(new AABB(this.currentTarget), color);
         event.drawBox(new AABB(this.currentTarget), new Color(color.getRed(), color.getGreen(), color.getBlue(), 220));
      }
   }

   private Direction findSupport(BlockPos target, BlockState wanted) {
      if (wanted.getBlock() instanceof HopperBlock && wanted.hasProperty(HopperBlock.FACING)) {
         Direction hopperFacing = (Direction)wanted.getValue(HopperBlock.FACING);
         return this.isValidSupport(target, hopperFacing) ? hopperFacing : null;
      } else if (wanted.getBlock() instanceof ChestBlock) {
         return this.isValidSupport(target, Direction.DOWN) && !BlockUtil.isClickable(mc.level.getBlockState(target.below()).getBlock())
            ? Direction.DOWN
            : this.findNearestSupport(target, true, true);
      } else {
         return this.findNearestSupport(target, false, false);
      }
   }

   private Direction findNearestSupport(BlockPos target, boolean excludeChest, boolean excludeClickable) {
      Direction best = null;
      double bestDistance = 1.7976931348623157e+308;

      for (Direction direction : Direction.values()) {
         BlockPos support = target.relative(direction);
         BlockState supportState = mc.level.getBlockState(support);
         if ((!excludeChest || !(supportState.getBlock() instanceof ChestBlock))
            && (!excludeClickable || !BlockUtil.isClickable(supportState.getBlock()))
            && this.isValidSupport(target, direction)) {
            Direction face = direction.getOpposite();
            Vec3 hit = support.getCenter()
               .add(
                  face.getStepX() * 0.5,
                  face.getStepY() * 0.5,
                  face.getStepZ() * 0.5
               );
            double distance = mc.player.getEyePosition().distanceToSqr(hit);
            if (distance <= this.range.getValue() * this.range.getValue() && distance < bestDistance) {
               best = direction;
               bestDistance = distance;
            }
         }
      }

      return best;
   }

   private boolean isValidSupport(BlockPos target, Direction direction) {
      BlockPos support = target.relative(direction);
      BlockState supportState = mc.level.getBlockState(support);
      if (supportState.canBeReplaced()) {
         return false;
      }

      if (!mc.player.isShiftKeyDown() && BlockUtil.isClickable(supportState.getBlock()) && !this.autoSneak.getValue()) {
         return false;
      }

      Direction face = direction.getOpposite();
      Vec3 hit = support.getCenter()
         .add(
            face.getStepX() * 0.5,
            face.getStepY() * 0.5,
            face.getStepZ() * 0.5
         );
      return BlockUtil.isStrictDirection(support, face) && mc.player.getEyePosition().distanceToSqr(hit) <= this.range.getValue() * this.range.getValue();
   }

   private boolean place(LitematicaPrinter.Placement placement, Direction supportDirection, int slot) {
      BlockPos supportPos = placement.pos().relative(supportDirection);
      Direction face = supportDirection.getOpposite();
      Vec3 hitVec = supportPos.getCenter()
         .add(
            face.getStepX() * 0.5,
            face.getStepY() * 0.5,
            face.getStepZ() * 0.5
         );
      hitVec = Bridge.applyProtocol(this, placement.pos(), placement.state(), hitVec);
      int oldSlot = mc.player.getInventory().getSelectedSlot();
      boolean wasSneaking = mc.player.isShiftKeyDown();
      boolean clickableSupport = BlockUtil.isClickable(mc.level.getBlockState(supportPos).getBlock());
      boolean chest = placement.state().getBlock() instanceof ChestBlock && placement.state().hasProperty(ChestBlock.TYPE);
      boolean singleChest = chest && placement.state().getValue(ChestBlock.TYPE) == ChestType.SINGLE;
      boolean pairedChest = chest && !singleChest;
      boolean pressSneak = !wasSneaking && (singleChest || this.autoSneak.getValue() && clickableSupport);
      boolean releaseSneak = wasSneaking && pairedChest && !clickableSupport;
      if (this.inventorySwap.getValue()) {
         InventoryUtil.inventorySwap(slot, oldSlot);
      } else {
         InventoryUtil.switchToSlot(slot);
      }

      if (pressSneak) {
         mc.getConnection().send(new ServerboundPlayerInputPacket(PacketInput.withSneak(mc.player.input.keyPresses, true)));
      } else if (releaseSneak) {
         mc.getConnection().send(new ServerboundPlayerInputPacket(PacketInput.withSneak(mc.player.input.keyPresses, false)));
      }

      if (this.rotate.getValue()) {
         float[] angles = RotationManager.getRotation(mc.player.getEyePosition(), hitVec);
         if (placement.state().getBlock() instanceof ChestBlock && placement.state().hasProperty(ChestBlock.FACING)) {
            Direction chestFacing = (Direction)placement.state().getValue(ChestBlock.FACING);
            angles[0] = chestFacing.getOpposite().toYRot();
         }

         FlowerClient.ROTATION.snapAt(angles[0], angles[1]);
      }

      BlockHitResult hitResult = new BlockHitResult(hitVec, face, supportPos, false);
      InteractionResult result = InteractionResult.SUCCESS;
      if (this.packetPlace.getValue()) {
         Module.sendSequencedPacket(id -> new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, hitResult, id));
      } else {
         result = mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hitResult);
      }

      EntityUtil.swingHand(InteractionHand.MAIN_HAND, AntiCheat.INSTANCE.interactSwing.getValue());
      BlockUtil.placedPos.add(placement.pos());
      mc.rightClickDelay = 4;
      if (this.rotate.getValue()) {
         FlowerClient.ROTATION.snapBack();
      }

      if (pressSneak) {
         mc.getConnection().send(new ServerboundPlayerInputPacket(PacketInput.withSneak(mc.player.input.keyPresses, false)));
      } else if (releaseSneak) {
         mc.getConnection().send(new ServerboundPlayerInputPacket(PacketInput.withSneak(mc.player.input.keyPresses, true)));
      }

      if (this.inventorySwap.getValue()) {
         InventoryUtil.inventorySwap(slot, oldSlot);
         EntityUtil.syncInventory();
      } else {
         InventoryUtil.switchToSlot(oldSlot);
      }

      return this.packetPlace.getValue() || result.consumesAction();
   }

   private int findBlock(Block block) {
      return this.inventorySwap.getValue() ? InventoryUtil.findBlockInventorySlot(block) : InventoryUtil.findBlock(block);
   }


   /** Keeps Litematica type references out of the outer class so it loads when Litematica is not installed. */
   private static final class Bridge {
      private static boolean available() {
         return FabricLoader.getInstance().isModLoaded("litematica");
      }

      private static void tick(LitematicaPrinter self) {
         WorldSchematic schematicWorld = SchematicWorldHandler.getSchematicWorld();
         if (schematicWorld == null) {
            self.currentTarget = null;
            self.pendingCount = 0;
            if (!self.warnedNoSchematic) {
               self.sendMessage("§e投影打印机：请先在 Litematica 中加载并放置一个投影。");
               self.warnedNoSchematic = true;
            }
         } else {
            self.warnedNoSchematic = false;
            List<LitematicaPrinter.Placement> placements = Bridge.collectPlacements(self, schematicWorld);
            self.pendingCount = placements.size();
            self.currentTarget = placements.isEmpty() ? null : placements.get(0).pos();
            if (placements.isEmpty()) {
               self.missingTypes = 0;
            } else {
               int placedThisTick = 0;
               Set<Block> missing = new HashSet<>();

               for (LitematicaPrinter.Placement placement : placements) {
                  if (placedThisTick >= self.blocksPerTick.getValueInt()) {
                     break;
                  }

                  int slot = self.findBlock(placement.state().getBlock());
                  if (slot == -1) {
                     missing.add(placement.state().getBlock());
                  } else {
                     Direction supportDirection = self.findSupport(placement.pos(), placement.state());
                     if (supportDirection != null && self.place(placement, supportDirection, slot)) {
                        self.currentTarget = placement.pos();
                        placedThisTick++;
                        self.placedTotal++;
                     }
                  }
               }

               self.missingTypes = missing.size();
               if (placedThisTick > 0) {
                  self.waitTicks = self.tickDelay.getValueInt();
               }
            }
         }
      }

         private static List<LitematicaPrinter.Placement> collectPlacements(LitematicaPrinter self, WorldSchematic schematicWorld) {
         int radius = (int)Math.ceil(self.range.getValue());
         double rangeSq = self.range.getValue() * self.range.getValue();
         BlockPos center = mc.player.blockPosition();
         Vec3 eyePos = mc.player.getEyePosition();
         List<LitematicaPrinter.Placement> placements = new ArrayList<>();

         for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
               for (int z = -radius; z <= radius; z++) {
                  BlockPos pos = center.offset(x, y, z);
                  if (!(eyePos.distanceToSqr(pos.getCenter()) > rangeSq)) {
                     BlockState wanted = schematicWorld.getBlockState(pos);
                     if (!wanted.isAir() && wanted.getBlock().asItem() != Items.AIR) {
                        ItemStack wantedStack = wanted.getBlock().asItem().getDefaultInstance();
                        if (wantedStack.getItem() instanceof BlockItem) {
                           BlockState actual = mc.level.getBlockState(pos);
                           boolean matches = self.strictState.getValue() ? actual.equals(wanted) : actual.getBlock() == wanted.getBlock();
                           if (!matches && actual.canBeReplaced() && !BlockUtil.hasEntity(pos, false) && self.findSupport(pos, wanted) != null) {
                              placements.add(new LitematicaPrinter.Placement(pos.immutable(), wanted));
                           }
                        }
                     }
                  }
               }
            }
         }
         Comparator<LitematicaPrinter.Placement> comparator = switch ((LitematicaPrinter.Order)self.order.getValue()) {
            case Closest -> Comparator.comparingDouble(p -> eyePos.distanceToSqr(p.pos().getCenter()));
            case BottomUp -> Comparator.<LitematicaPrinter.Placement>comparingInt(p -> p.pos().getY())
               .thenComparingDouble(p -> eyePos.distanceToSqr(p.pos().getCenter()));
            case TopDown -> Comparator.<LitematicaPrinter.Placement>comparingInt(p -> p.pos().getY())
               .reversed()
               .thenComparingDouble(p -> eyePos.distanceToSqr(p.pos().getCenter()));
         };
         placements.sort(comparator);
         return placements;
      }

         private static Vec3 applyProtocol(LitematicaPrinter self, BlockPos pos, BlockState state, Vec3 hitVec) {
         LitematicaPrinter.Protocol selected = self.protocol.getValue();
         if (selected == LitematicaPrinter.Protocol.Auto) {
            EasyPlaceProtocol effective = PlacementHandler.getEffectiveProtocolVersion();
            if (effective == EasyPlaceProtocol.V3) {
               selected = LitematicaPrinter.Protocol.LitematicaV3;
            } else if (effective == EasyPlaceProtocol.V2) {
               selected = LitematicaPrinter.Protocol.CarpetV2;
            } else {
               selected = LitematicaPrinter.Protocol.Vanilla;
            }
         }
         return switch (selected) {
            case LitematicaV3 -> WorldUtils.applyPlacementProtocolV3(pos, state, hitVec);
            case CarpetV2 -> WorldUtils.applyCarpetProtocolHitVec(pos, state, hitVec);
            default -> hitVec;
         };
      }
   }

   @Override
   public String getInfo() {
      return this.missingTypes > 0 ? "P:" + this.pendingCount + " M:" + this.missingTypes : "P:" + this.pendingCount + " B:" + this.placedTotal;
   }

   @Override
   public String flowerConfigClassId() {
      return "LitematicaPrinter";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.range == setting) {
         return "range";
      } else if (this.blocksPerTick == setting) {
         return "blocksPerTick";
      } else if (this.tickDelay == setting) {
         return "tickDelay";
      } else if (this.order == setting) {
         return "order";
      } else if (this.protocol == setting) {
         return "protocol";
      } else if (this.inventorySwap == setting) {
         return "inventorySwap";
      } else if (this.rotate == setting) {
         return "rotate";
      } else if (this.packetPlace == setting) {
         return "packetPlace";
      } else if (this.autoSneak == setting) {
         return "autoSneak";
      } else if (this.usingPause == setting) {
         return "usingPause";
      } else if (this.movementPause == setting) {
         return "movementPause";
      } else if (this.strictState == setting) {
         return "strictState";
      } else if (this.renderTarget == setting) {
         return "renderTarget";
      } else {
         return this.targetColor == setting ? "targetColor" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum Order {
      Closest,
      BottomUp,
      TopDown;
   }

   private record Placement(BlockPos pos, BlockState state) {
   }

   public enum Protocol {
      Auto,
      Vanilla,
      LitematicaV3,
      CarpetV2;
   }
}

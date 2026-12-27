package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.CrafterMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.Vec3;

public final class ContainerDump extends Module {
   private final SliderSetting range = this.add(
      new SliderSetting(
         "Range",
         4.5,
         1.0,
         6.0,
         0.1
      )
   );
   private final SliderSetting stacksPerTick = this.add(
      new SliderSetting(
         "StacksPerTick",
         4.0,
         1.0,
         16.0,
         1.0
      )
   );
   private final SliderSetting delay = this.add(
      new SliderSetting(
            "Delay",
            50.0,
            0.0,
            500.0,
            10.0
         )
         .setSuffix("ms")
   );
   private final SliderSetting timeout = this.add(
      new SliderSetting(
            "ContainerTimeout",
            8.0,
            2.0,
            30.0,
            0.5
         )
         .setSuffix("s")
   );
   private final BooleanSetting rotate = this.add(new BooleanSetting("Rotate", true));
   private final BooleanSetting enderChest = this.add(new BooleanSetting("EnderChest", true));
   private ContainerDump.Phase phase = ContainerDump.Phase.SEARCH;
   private final Set<BlockPos> set = new HashSet<>();
   private Object world;
   private BlockPos pending;
   private AbstractContainerMenu abstractContainerMenu2;
   private long phaseStartTick;
   private long nextDumpTick;
   private long emptyScanStartTick = -1L;
   private int pendingContainerId = -1;
   private int dumpedContainerCount;
   private int skippedContainerCount;
   private boolean selfOpeningContainer;
   private boolean selfSendingContainerClick;
   private volatile boolean externalInteractionDetected;

   public ContainerDump() {
      super("ContainerDump", Module.Category.Player);
      this.setChinese("一键丢弃");
   }

   @Override
   public void onEnable() {
      this.set.clear();
      this.pending = null;
      this.abstractContainerMenu2 = null;
      this.world = mc.level;
      this.phase = ContainerDump.Phase.SEARCH;
      this.pendingContainerId = -1;
      this.dumpedContainerCount = this.skippedContainerCount = 0;
      this.emptyScanStartTick = -1L;
      this.selfOpeningContainer = this.selfSendingContainerClick = this.externalInteractionDetected = false;
   }

   @Override
   public void onDisable() {
      this.closeActiveContainer();
      this.set.clear();
      this.abstractContainerMenu2 = null;
      this.pending = null;
      this.world = null;
   }

   @Override
   public String getInfo() {
      return Integer.toString(this.dumpedContainerCount);
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost()) {
         if (nullCheck() || mc.gameMode == null || this.world != mc.level || !mc.player.isAlive()) {
            this.disable();
         } else if (this.externalInteractionDetected) {
            this.stop("已停止：检测到其他容器操作。", "Stopped: another container interaction.");
         } else {
            long gameTime = mc.level.getGameTime();
            switch (this.phase) {
               case SEARCH:
                  if (mc.screen != null || mc.player.containerMenu != mc.player.inventoryMenu) {
                     this.stop("请先关闭当前界面，再开启一键丢弃。", "Close the current screen before starting.");
                     return;
                  }

                  if (mc.player.isUsingItem() || mc.player.isShiftKeyDown()) {
                     return;
                  }

                  this.pending = this.findNearestContainer();
                  if (this.pending == null) {
                     this.stop("一键丢弃完成：" + this.dumpedContainerCount + " 个容器，跳过 " + this.skippedContainerCount + " 个。", "Finished: " + this.dumpedContainerCount + " containers, " + this.skippedContainerCount + " skipped.");
                     return;
                  }

                  this.set.add(this.pending);
                  this.pendingContainerId = -1;
                  this.abstractContainerMenu2 = null;
                  this.emptyScanStartTick = -1L;
                  this.phase = ContainerDump.Phase.OPENING;
                  this.phaseStartTick = gameTime;
                  this.selfOpeningContainer = true;

                  try {
                     BlockUtil.clickBlock(this.pending, BlockUtil.getClickSide(this.pending), this.rotate.getValue(), false);
                     break;
                  } finally {
                     this.selfOpeningContainer = false;
                  }
               case OPENING:
                  AbstractContainerMenu abstractContainerMenu = mc.player.containerMenu;
                  if (abstractContainerMenu != mc.player.inventoryMenu) {
                     if (!this.isSupportedMenu(abstractContainerMenu)) {
                        this.stop("已停止：容器类型不支持。", "Stopped: unsupported container menu.");
                        return;
                     }

                     this.abstractContainerMenu2 = abstractContainerMenu;
                     if (this.pendingContainerId == abstractContainerMenu.containerId) {
                        this.phase = ContainerDump.Phase.DUMPING;
                        this.phaseStartTick = gameTime;
                        this.nextDumpTick = gameTime;
                     }
                  }

                  if (gameTime - this.phaseStartTick
                     >= Math.ceil(
                        this.clampSliderValue(
                              this.timeout,
                              8.0,
                              2.0,
                              30.0
                           )
                           * 20.0
                     )) {
                     this.finishCurrentContainer(false, gameTime);
                  }
                  break;
               case DUMPING:
                  if (this.abstractContainerMenu2 == null || mc.player.containerMenu != this.abstractContainerMenu2) {
                     this.stop("已停止：容器界面已改变。", "Stopped: the container menu changed.");
                     return;
                  }

                  if (!this.abstractContainerMenu2.getCarried().isEmpty()) {
                     this.stop("已停止：鼠标正在拿着物品。", "Stopped: an item is held by the cursor.");
                     return;
                  }

                  if (gameTime - this.phaseStartTick
                        >= Math.ceil(
                           this.clampSliderValue(
                                 this.timeout,
                                 8.0,
                                 2.0,
                                 30.0
                              )
                              * 20.0
                        )
                     || !this.isWithinReach(this.pending)) {
                     this.finishCurrentContainer(false, gameTime);
                     return;
                  }

                  if (gameTime < this.nextDumpTick) {
                     return;
                  }

                  int thrownCount = 0;
                  boolean hasItems = false;

                  for (Slot slot : this.abstractContainerMenu2.slots) {
                     if (!this.isEnvironmentValid()) {
                        if (this.isOn()) {
                           this.stop("已停止：容器操作环境已改变。", "Stopped: container interaction changed.");
                        }

                        return;
                     }

                     if (this.isContainerSlot(slot) && slot.hasItem()) {
                        hasItems = true;
                        if (slot.mayPickup(mc.player)) {
                           this.selfSendingContainerClick = true;

                           try {
                              mc.gameMode.handleContainerInput(this.abstractContainerMenu2.containerId, slot.index, 1, ContainerInput.THROW, mc.player);
                           } finally {
                              this.selfSendingContainerClick = false;
                           }

                           if (++thrownCount
                              >= (int)this.clampSliderValue(
                                 this.stacksPerTick,
                                 4.0,
                                 1.0,
                                 16.0
                              )) {
                              break;
                           }
                        }
                     }
                  }

                  if (hasItems) {
                     this.emptyScanStartTick = -1L;
                  } else if (this.emptyScanStartTick < 0L) {
                     this.emptyScanStartTick = gameTime;
                  } else if (gameTime - this.emptyScanStartTick >= 6L) {
                     this.finishCurrentContainer(true, gameTime);
                     return;
                  }

                  this.nextDumpTick = gameTime
                     + Math.max(
                        1L,
                        (long)Math.ceil(
                           this.clampSliderValue(
                                 this.delay,
                                 50.0,
                                 0.0,
                                 500.0
                              )
                              / 50.0
                        )
                     );
                  break;
               case CLOSING:
                  if (mc.player.containerMenu != mc.player.inventoryMenu || mc.screen != null) {
                     this.stop("已停止：关闭容器后出现了其他界面。", "Stopped: another screen opened.");
                     return;
                  }

                  if (gameTime - this.phaseStartTick >= 2L) {
                     this.phase = ContainerDump.Phase.SEARCH;
                  }
            }
         }
      }
   }

   @EventListener
   public void onContents(PacketEvent.MainReceive mainReceive) {
      if (this.phase == ContainerDump.Phase.OPENING && mainReceive.getPacket() instanceof ClientboundContainerSetContentPacket clientboundContainerSetContentPacket) {
         this.pendingContainerId = clientboundContainerSetContentPacket.containerId();
      }
   }

   @EventListener
   public void onSend(PacketEvent.Send send) {
      if (!this.selfOpeningContainer && this.phase != ContainerDump.Phase.SEARCH && send.getPacket() instanceof ServerboundUseItemOnPacket) {
         this.externalInteractionDetected = true;
      }

      if (!this.selfSendingContainerClick
         && (this.phase == ContainerDump.Phase.OPENING || this.phase == ContainerDump.Phase.DUMPING)
         && send.getPacket() instanceof ServerboundContainerClickPacket) {
         this.externalInteractionDetected = true;
      }
   }

   private boolean isContainerSlot(Slot slot) {
      return slot.container != mc.player.getInventory()
         && !(slot.container instanceof Inventory)
         && (!(this.abstractContainerMenu2 instanceof CrafterMenu) || !(slot.container instanceof ResultContainer));
   }

   private boolean isEnvironmentValid() {
      return this.isOn()
         && !this.externalInteractionDetected
         && !nullCheck()
         && mc.gameMode != null
         && this.world == mc.level
         && mc.player.isAlive()
         && this.abstractContainerMenu2 != null
         && mc.player.containerMenu == this.abstractContainerMenu2
         && this.abstractContainerMenu2.getCarried().isEmpty()
         && this.isWithinReach(this.pending);
   }

   private double clampSliderValue(SliderSetting sliderSetting, double y, double z, double alpha) {
      double sliderSetting2 = sliderSetting.getValue();
      return Double.isFinite(sliderSetting2) ? Math.max(z, Math.min(alpha, sliderSetting2)) : y;
   }

   private double getEffectiveRange() {
      double blockInteractionRange2 = mc.player.blockInteractionRange();
      return Double.isFinite(blockInteractionRange2)
         ? Math.min(
            this.clampSliderValue(
               this.range,
               4.5,
               1.0,
               6.0
            ),
            Math.max(0.0, Math.min(6.0, blockInteractionRange2))
         )
         : 0.0;
   }

   private boolean isSupportedMenu(AbstractContainerMenu abstractContainerMenu) {
      return abstractContainerMenu instanceof ChestMenu
         || abstractContainerMenu instanceof ShulkerBoxMenu
         || abstractContainerMenu instanceof HopperMenu
         || abstractContainerMenu instanceof DispenserMenu
         || abstractContainerMenu instanceof AbstractFurnaceMenu
         || abstractContainerMenu instanceof BrewingStandMenu
         || abstractContainerMenu instanceof CrafterMenu;
   }

   private boolean isWithinReach(BlockPos pos) {
      if (pos == null) {
         return false;
      }

      double reachRange = this.getEffectiveRange();
      return mc.player.getEyePosition().distanceToSqr(pos.getCenter()) <= reachRange * reachRange;
   }

   private BlockPos findNearestContainer() {
      BlockPos pos = null;
      double bestDistanceSqr = 1.7976931348623157e+308;
      Vec3 vec = mc.player.getEyePosition();
      BlockPos pos2 = BlockPos.containing(vec);
      int searchRange = (int)Math.ceil(this.getEffectiveRange());

      for (BlockPos pos3 : BlockPos.betweenClosed(pos2.offset(-searchRange, -searchRange, -searchRange), pos2.offset(searchRange, searchRange, searchRange))) {
         if (!this.set.contains(pos3) && this.isWithinReach(pos3) && mc.level.hasChunkAt(pos3)) {
            BlockEntity blockEntity = mc.level.getBlockEntity(pos3);
            if (blockEntity instanceof BaseContainerBlockEntity || this.enderChest.getValue() && blockEntity instanceof EnderChestBlockEntity) {
               double distanceSqr = vec.distanceToSqr(pos3.getCenter());
               if (distanceSqr < bestDistanceSqr) {
                  bestDistanceSqr = distanceSqr;
                  pos = pos3.immutable();
               }
            }
         }
      }

      return pos;
   }

   private void finishCurrentContainer(boolean positive, long gameTime) {
      if (positive) {
         this.dumpedContainerCount++;
         BlockState state2 = mc.level.getBlockState(this.pending);
         if (state2.getBlock() instanceof ChestBlock && state2.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            this.set.add(this.pending.relative(ChestBlock.getConnectedDirection(state2)));
         }
      } else {
         this.skippedContainerCount++;
      }

      this.closeActiveContainer();
      this.abstractContainerMenu2 = null;
      this.phase = ContainerDump.Phase.CLOSING;
      this.phaseStartTick = gameTime;
   }

   private void closeActiveContainer() {
      if (mc.player != null && this.world == mc.level && this.abstractContainerMenu2 != null && mc.player.containerMenu == this.abstractContainerMenu2) {
         mc.player.closeContainer();
      }
   }

   private void stop(String text, String text2) {
      this.sendMessage(ClientSetting.INSTANCE.chinese.getValue() ? text : text2);
      this.disable();
   }

   @Override
   public String flowerConfigClassId() {
      return "ContainerDump";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.range == setting) {
         return "range";
      } else if (this.stacksPerTick == setting) {
         return "stacksPerTick";
      } else if (this.delay == setting) {
         return "delay";
      } else if (this.timeout == setting) {
         return "timeout";
      } else if (this.rotate == setting) {
         return "rotate";
      } else {
         return this.enderChest == setting ? "enderChest" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private enum Phase {
      SEARCH,
      OPENING,
      DUMPING,
      CLOSING;
   }
}

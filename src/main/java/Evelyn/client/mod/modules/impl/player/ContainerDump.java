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
   private long i;
   private long j;
   private long k = -1L;
   private int l = -1;
   private int m;
   private int n;
   private boolean o;
   private boolean p;
   private volatile boolean q;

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
      this.l = -1;
      this.m = this.n = 0;
      this.k = -1L;
      this.o = this.p = this.q = false;
   }

   @Override
   public void onDisable() {
      this.d();
      this.set.clear();
      this.abstractContainerMenu2 = null;
      this.pending = null;
      this.world = null;
   }

   @Override
   public String getInfo() {
      return Integer.toString(this.m);
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost()) {
         if (nullCheck() || mc.gameMode == null || this.world != mc.level || !mc.player.isAlive()) {
            this.disable();
         } else if (this.q) {
            this.stop("已停止：检测到其他容器操作。", "Stopped: another container interaction.");
         } else {
            long var2 = mc.level.getGameTime();
            switch (this.phase) {
               case SEARCH:
                  if (mc.screen != null || mc.player.containerMenu != mc.player.inventoryMenu) {
                     this.stop("请先关闭当前界面，再开启一键丢弃。", "Close the current screen before starting.");
                     return;
                  }

                  if (mc.player.isUsingItem() || mc.player.isShiftKeyDown()) {
                     return;
                  }

                  this.pending = this.c();
                  if (this.pending == null) {
                     this.stop("一键丢弃完成：" + this.m + " 个容器，跳过 " + this.n + " 个。", "Finished: " + this.m + " containers, " + this.n + " skipped.");
                     return;
                  }

                  this.set.add(this.pending);
                  this.l = -1;
                  this.abstractContainerMenu2 = null;
                  this.k = -1L;
                  this.phase = ContainerDump.Phase.OPENING;
                  this.i = var2;
                  this.o = true;

                  try {
                     BlockUtil.clickBlock(this.pending, BlockUtil.getClickSide(this.pending), this.rotate.getValue(), false);
                     break;
                  } finally {
                     this.o = false;
                  }
               case OPENING:
                  AbstractContainerMenu abstractContainerMenu = mc.player.containerMenu;
                  if (abstractContainerMenu != mc.player.inventoryMenu) {
                     if (!this.a(abstractContainerMenu)) {
                        this.stop("已停止：容器类型不支持。", "Stopped: unsupported container menu.");
                        return;
                     }

                     this.abstractContainerMenu2 = abstractContainerMenu;
                     if (this.l == abstractContainerMenu.containerId) {
                        this.phase = ContainerDump.Phase.DUMPING;
                        this.i = var2;
                        this.j = var2;
                     }
                  }

                  if (var2 - this.i
                     >= Math.ceil(
                        this.a(
                              this.timeout,
                              8.0,
                              2.0,
                              30.0
                           )
                           * 20.0
                     )) {
                     this.a(false, var2);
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

                  if (var2 - this.i
                        >= Math.ceil(
                           this.a(
                                 this.timeout,
                                 8.0,
                                 2.0,
                                 30.0
                              )
                              * 20.0
                        )
                     || !this.a(this.pending)) {
                     this.a(false, var2);
                     return;
                  }

                  if (var2 < this.j) {
                     return;
                  }

                  int var5 = 0;
                  boolean var6 = false;

                  for (Slot slot : this.abstractContainerMenu2.slots) {
                     if (!this.a()) {
                        if (this.isOn()) {
                           this.stop("已停止：容器操作环境已改变。", "Stopped: container interaction changed.");
                        }

                        return;
                     }

                     if (this.a(slot) && slot.hasItem()) {
                        var6 = true;
                        if (slot.mayPickup(mc.player)) {
                           this.p = true;

                           try {
                              mc.gameMode.handleContainerInput(this.abstractContainerMenu2.containerId, slot.index, 1, ContainerInput.THROW, mc.player);
                           } finally {
                              this.p = false;
                           }

                           if (++var5
                              >= (int)this.a(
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

                  if (var6) {
                     this.k = -1L;
                  } else if (this.k < 0L) {
                     this.k = var2;
                  } else if (var2 - this.k >= 6L) {
                     this.a(true, var2);
                     return;
                  }

                  this.j = var2
                     + Math.max(
                        1L,
                        (long)Math.ceil(
                           this.a(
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

                  if (var2 - this.i >= 2L) {
                     this.phase = ContainerDump.Phase.SEARCH;
                  }
            }
         }
      }
   }

   @EventListener
   public void onContents(PacketEvent.MainReceive mainReceive) {
      if (this.phase == ContainerDump.Phase.OPENING && mainReceive.getPacket() instanceof ClientboundContainerSetContentPacket clientboundContainerSetContentPacket) {
         this.l = clientboundContainerSetContentPacket.containerId();
      }
   }

   @EventListener
   public void onSend(PacketEvent.Send send) {
      if (!this.o && this.phase != ContainerDump.Phase.SEARCH && send.getPacket() instanceof ServerboundUseItemOnPacket) {
         this.q = true;
      }

      if (!this.p
         && (this.phase == ContainerDump.Phase.OPENING || this.phase == ContainerDump.Phase.DUMPING)
         && send.getPacket() instanceof ServerboundContainerClickPacket) {
         this.q = true;
      }
   }

   private boolean a(Slot slot) {
      return slot.container != mc.player.getInventory()
         && !(slot.container instanceof Inventory)
         && (!(this.abstractContainerMenu2 instanceof CrafterMenu) || !(slot.container instanceof ResultContainer));
   }

   private boolean a() {
      return this.isOn()
         && !this.q
         && !nullCheck()
         && mc.gameMode != null
         && this.world == mc.level
         && mc.player.isAlive()
         && this.abstractContainerMenu2 != null
         && mc.player.containerMenu == this.abstractContainerMenu2
         && this.abstractContainerMenu2.getCarried().isEmpty()
         && this.a(this.pending);
   }

   private double a(SliderSetting sliderSetting, double var2, double var4, double var6) {
      double var8 = sliderSetting.getValue();
      return Double.isFinite(var8) ? Math.max(var4, Math.min(var6, var8)) : var2;
   }

   private double b() {
      double var1 = mc.player.blockInteractionRange();
      return Double.isFinite(var1)
         ? Math.min(
            this.a(
               this.range,
               4.5,
               1.0,
               6.0
            ),
            Math.max(0.0, Math.min(6.0, var1))
         )
         : 0.0;
   }

   private boolean a(AbstractContainerMenu abstractContainerMenu) {
      return abstractContainerMenu instanceof ChestMenu
         || abstractContainerMenu instanceof ShulkerBoxMenu
         || abstractContainerMenu instanceof HopperMenu
         || abstractContainerMenu instanceof DispenserMenu
         || abstractContainerMenu instanceof AbstractFurnaceMenu
         || abstractContainerMenu instanceof BrewingStandMenu
         || abstractContainerMenu instanceof CrafterMenu;
   }

   private boolean a(BlockPos pos) {
      if (pos == null) {
         return false;
      }

      double var2 = this.b();
      return mc.player.getEyePosition().distanceToSqr(pos.getCenter()) <= var2 * var2;
   }

   private BlockPos c() {
      BlockPos pos = null;
      double var2 = 1.7976931348623157e+308;
      Vec3 vec = mc.player.getEyePosition();
      BlockPos pos2 = BlockPos.containing(vec);
      int var6 = (int)Math.ceil(this.b());

      for (BlockPos pos3 : BlockPos.betweenClosed(pos2.offset(-var6, -var6, -var6), pos2.offset(var6, var6, var6))) {
         if (!this.set.contains(pos3) && this.a(pos3) && mc.level.hasChunkAt(pos3)) {
            BlockEntity blockEntity = mc.level.getBlockEntity(pos3);
            if (blockEntity instanceof BaseContainerBlockEntity || this.enderChest.getValue() && blockEntity instanceof EnderChestBlockEntity) {
               double var10 = vec.distanceToSqr(pos3.getCenter());
               if (var10 < var2) {
                  var2 = var10;
                  pos = pos3.immutable();
               }
            }
         }
      }

      return pos;
   }

   private void a(boolean var1, long var2) {
      if (var1) {
         this.m++;
         BlockState state2 = mc.level.getBlockState(this.pending);
         if (state2.getBlock() instanceof ChestBlock && state2.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            this.set.add(this.pending.relative(ChestBlock.getConnectedDirection(state2)));
         }
      } else {
         this.n++;
      }

      this.d();
      this.abstractContainerMenu2 = null;
      this.phase = ContainerDump.Phase.CLOSING;
      this.i = var2;
   }

   private void d() {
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

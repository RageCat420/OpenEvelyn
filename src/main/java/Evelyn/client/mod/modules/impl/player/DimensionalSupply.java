package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.MainHandPacketGuard;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class DimensionalSupply extends Module {
   public static DimensionalSupply INSTANCE;
   private final StringSetting botName = this.add(new StringSetting("BotName", ""));
   private final StringSetting homeKey = this.add(new StringSetting("HomeKey", ""));
   private final StringSetting boxNames = this.add(new StringSetting("BoxNames", ""));
   private final SliderSetting boxLimit = this.add(
      new SliderSetting(
         "BoxLimit",
         27.0,
         1.0,
         27.0,
         1.0
      )
   );
   private final SliderSetting range = this.add(
      new SliderSetting(
            "ContainerRange",
            4.5,
            1.0,
            6.0,
            0.1
         )
         .setSuffix("m")
   );
   private final SliderSetting actions = this.add(
      new SliderSetting(
         "ActionsPerTick",
         4.0,
         1.0,
         16.0,
         1.0
      )
   );
   private final SliderSetting actionDelay = this.add(
      new SliderSetting(
            "ActionDelay",
            50.0,
            0.0,
            500.0,
            10.0
         )
         .setSuffix("ms")
   );
   private final SliderSetting homeDistance = this.add(
      new SliderSetting(
            "HomeDistance",
            32.0,
            16.0,
            256.0,
            1.0
         )
         .setSuffix("m")
   );
   private final SliderSetting returnRange = this.add(
      new SliderSetting(
            "ReturnRange",
            8.0,
            1.0,
            15.0,
            0.5
         )
         .setSuffix("m")
   );
   private final SliderSetting clearance = this.add(
      new SliderSetting(
            "PearlClearance",
            32.0,
            4.0,
            128.0,
            1.0
         )
         .setSuffix("m")
   );
   private final SliderSetting homeTimeout = this.add(
      new SliderSetting(
            "HomeTimeout",
            10.0,
            2.0,
            60.0,
            0.5
         )
         .setSuffix("s")
   );
   private final SliderSetting stepTimeout = this.add(
      new SliderSetting(
            "StepTimeout",
            5.0,
            1.0,
            30.0,
            0.5
         )
         .setSuffix("s")
   );
   private final SliderSetting returnTimeout = this.add(
      new SliderSetting(
            "ReturnTimeout",
            20.0,
            3.0,
            120.0,
            1.0
         )
         .setSuffix("s")
   );
   private final SliderSetting minTurtleTime = this.add(
      new SliderSetting(
            "MinTurtleTime",
            3.0,
            0.5,
            15.0,
            0.5
         )
         .setSuffix("s")
   );
   private DimensionalSupply.Phase phase = DimensionalSupply.Phase.START;
   private long phaseAt;
   private int tick;
   private int nextAction;
   private int lastTeleportTick = -100;
   private int pearlOwner;
   private int nextSearch;
   private boolean pearlConfirmed;
   private boolean homeReached;
   private boolean ownPacket;
   private boolean interrupted;
   private boolean opening;
   private boolean stored;
   private boolean fetchStarted;
   private int loadedMenu = -1;
   private int planned;
   private int enderBefore;
   private int dropStable = -1;
   private BlockPos sourcePos;
   private BlockPos enderPos;
   private AbstractContainerMenu ownedMenu;
   private Object connection;
   private ResourceKey<Level> originDimension;
   private ResourceKey<Level> homeDimension;
   private Vec3 origin;
   private Vec3 home;
   private Set<String> requested = Set.of();
   private final List<Module> paused = new ArrayList<>();
   private static final Set<String> CONFLICTS = Set.of(
      "Offhand",
      "AutoArmor",
      "AutoPot",
      "InteractTweaks",
      "Bot",
      "Replenish",
      "Sorter",
      "AutoRegear",
      "ContainerDump",
      "PearlRun",
      "AutoLog",
      "CrystalAura",
      "CrystalBot+",
      "Follower",
      "AutoMend",
      "AutoArrow",
      "Quiver",
      "BowSpam"
   );

   public DimensionalSupply() {
      super("DimensionalSupply", "One-shot pearl return supply route", Module.Category.Player);
      this.setChinese("跨纬度补给");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      this.paused.clear();
      this.phase = DimensionalSupply.Phase.START;
      this.tick = this.nextAction = this.nextSearch = 0;
      this.lastTeleportTick = -100;
      this.pearlConfirmed = this.homeReached = this.ownPacket = this.interrupted = this.opening = this.stored = this.fetchStarted = false;
      this.ownedMenu = null;
      this.sourcePos = this.enderPos = null;
      this.loadedMenu = -1;
      this.planned = this.enderBefore = 0;
      this.dropStable = -1;
      this.connection = mc.getConnection();
      this.origin = this.home = null;
      this.originDimension = this.homeDimension = null;
      this.requested = parseNames(this.boxNames.getValue());
      this.phaseAt = System.nanoTime();
      if (!nullCheck() && mc.gameMode != null) {
         if (!validBot(this.botName.getValue())
            || this.homeKey.getValue().isBlank()
            || this.homeKey.getValue().contains("\n")
            || this.homeKey.getValue().codePoints().anyMatch(Character::isISOControl)
            || this.homeKey.getValue().length() > 160
            || this.requested.isEmpty()) {
            this.stop("请先填写 BotName、HomeKey、BoxNames；多个盒名用分号分隔。");
         }
      } else {
         this.stop("请进入服务器后再开启跨纬度补给。");
      }
   }

   @Override
   public void onDisable() {
      this.closeOwned();
      ArrayList<Module> list = new ArrayList<>(this.paused);
      this.paused.clear();

      for (Module module : list) {
         if (module.isOff()) {
            module.enable();
         }
      }

      this.ownedMenu = null;
      this.opening = false;
   }

   @Override
   public String getInfo() {
      return switch (this.phase) {
         case START, PEARL -> "抛珠";
         case HOME -> "回家";
         case INSPECT_SOURCE, INSPECT_ENDER -> "检查补给";
         case POTION -> "神龟";
         case DROP -> "清理背包";
         case FETCH -> "拿取";
         case STORE, VERIFY -> "存入";
         case RETURN -> "等待回传";
      };
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost()) {
         this.tick++;
         if (mc.getConnection() == this.connection && mc.getConnection() != null && mc.gameMode != null && (mc.player == null || mc.player.isAlive())) {
            if (!nullCheck() && !(mc.screen instanceof LevelLoadingScreen)) {
               if (this.homeReached) {
                  if (this.originDimension.equals(mc.level.dimension())
                     && mc.player.position().distanceToSqr(this.origin) <= this.returnRange.getValue() * this.returnRange.getValue()) {
                     this.stop(this.stored ? "跨纬度补给完成，已回到出发点。" : "珍珠提前回传，补给已停止；不会继续丢物品。");
                     return;
                  }

                  if (!this.homeDimension.equals(mc.level.dimension())
                     || mc.player.position().distanceToSqr(this.home) > this.homeDistance.getValue() * this.homeDistance.getValue()) {
                     this.stop("补给已停止：离开补给地点或发生其他传送。");
                     return;
                  }
               }

               if (!this.interrupted) {
                  double homeTimeoutValue = this.phase == DimensionalSupply.Phase.HOME
                     ? this.homeTimeout.getValue()
                     : (this.phase == DimensionalSupply.Phase.RETURN ? this.returnTimeout.getValue() : this.stepTimeout.getValue());
                  if ((System.nanoTime() - this.phaseAt) / 1e+09 > homeTimeoutValue) {
                     if (this.phase == DimensionalSupply.Phase.INSPECT_SOURCE && (this.sourcePos == null || this.enderPos == null)) {
                        String text = this.sourcePos == null ? (this.enderPos == null ? "普通箱子和末影箱" : "普通箱子") : "末影箱";
                        this.stop("等待箱子加载超时：未找到可触及、无遮挡的" + text + "。请检查 ContainerRange 和补给点摆放。");
                     } else {
                        this.stop("补给超时（" + this.getInfo() + "），已停止自动操作。");
                     }
                  } else {
                     switch (this.phase) {
                        case START:
                           this.launch();
                           break;
                        case PEARL:
                           if (this.pearlConfirmed) {
                              mc.getConnection().sendCommand("tell " + this.botName.getValue().trim() + " " + this.homeKey.getValue().trim());
                              this.move(DimensionalSupply.Phase.HOME);
                           }
                           break;
                        case HOME:
                           boolean matches2 = !this.originDimension.equals(mc.level.dimension());
                           if ((matches2 || this.tick - this.lastTeleportTick <= 2)
                              && (matches2 || mc.player.position().distanceToSqr(this.origin) >= this.homeDistance.getValue() * this.homeDistance.getValue())) {
                              this.homeReached = true;
                              this.home = mc.player.position();
                              this.homeDimension = mc.level.dimension();
                              this.move(DimensionalSupply.Phase.INSPECT_SOURCE);
                           }
                           break;
                        case INSPECT_SOURCE:
                           if (this.sourcePos == null || this.enderPos == null) {
                              if (this.tick < this.nextSearch) {
                                 return;
                              }

                              this.nextSearch = this.tick + 4;
                              this.sourcePos = this.nearest(false);
                              this.enderPos = this.nearest(true);
                              if (this.sourcePos == null || this.enderPos == null) {
                                 return;
                              }
                           }

                           if (!this.readyMenu(this.sourcePos)) {
                              return;
                           }

                           int availableBoxes = this.storageCount(this.ownedMenu);
                           this.planned = Math.min(availableBoxes, this.boxLimit.getValueInt());
                           if (this.planned == 0) {
                              this.stop("最近箱子中没有指定名字的潜影盒。");
                              return;
                           }

                           if (this.ownedMenu
                              .slots
                              .stream()
                              .anyMatch(storageSlot -> this.storage(storageSlot) && this.matches(storageSlot.getItem()) && storageSlot.getItem().getCount() != 1)) {
                              this.stop("暂不支持叠放的潜影盒，请将补给盒分为每格一个。");
                              return;
                           }

                           this.closeOwned();
                           this.move(DimensionalSupply.Phase.INSPECT_ENDER);
                           break;
                        case INSPECT_ENDER:
                           if (!this.readyMenu(this.enderPos)) {
                              return;
                           }

                           int emptySlots = 0;

                           for (Slot slot : this.ownedMenu.slots) {
                              if (this.storage(slot) && slot.getItem().isEmpty()) {
                                 emptySlots++;
                              }
                           }

                           if (emptySlots < this.planned) {
                              this.stop("末影箱空位不足，需要 " + this.planned + " 格；未丢弃背包物品。");
                              return;
                           }

                           this.enderBefore = this.storageCount(this.ownedMenu);
                           this.closeOwned();
                           this.move(DimensionalSupply.Phase.POTION);
                           if (!this.throwItem(DimensionalSupply::turtlePotion, 90.0F)) {
                              this.stop("找不到可投掷的神龟喷溅药水，未丢弃物品。");
                           }
                           break;
                        case POTION:
                           if (this.protectedNow()) {
                              this.move(DimensionalSupply.Phase.DROP);
                              this.dropStable = -1;
                           }
                           break;
                        case DROP:
                           this.dropInventory();
                           break;
                        case FETCH:
                           this.fetch();
                           break;
                        case STORE:
                           this.store();
                           break;
                        case VERIFY:
                           if (!this.readyMenu(this.enderPos)) {
                              return;
                           }

                           if (this.inventoryBoxCount() != 0 || this.storageCount(this.ownedMenu) < this.enderBefore + this.planned) {
                              this.stop("服务器未确认全部补给盒存入，已停止；请检查背包和末影箱。");
                              return;
                           }

                           if (this.ownedMenu.slots.stream().anyMatch(inventorySlot -> this.playerSlot(inventorySlot) && !inventorySlot.getItem().isEmpty() && !keep(inventorySlot.getItem()))) {
                              this.stop("检测到重新拾取的物品，补给盒已存入；请检查清理区。");
                              return;
                           }

                           this.closeOwned();
                           this.stored = true;
                           this.move(DimensionalSupply.Phase.RETURN);
                           this.sendMessage("补给盒已存入末影箱，等待上抛珍珠回传。");
                        case RETURN:
                     }
                  }
               } else {
                  this.stop("补给已停止：检测到其他物品或容器操作。");
               }
            } else if ((System.nanoTime() - this.phaseAt) / 1e+09 > this.homeTimeout.getValue()) {
               this.stop("跨维度加载超时，补给已停止。");
            }
         } else {
            this.stop("补给已停止：连接中断或玩家死亡。");
         }
      }
   }

   private void launch() {
      if (mc.screen == null && mc.player.containerMenu == mc.player.inventoryMenu && mc.player.inventoryMenu.getCarried().isEmpty()) {
         int pearlSlot = this.find(stack3 -> stack3.is(Items.ENDER_PEARL));
         if (pearlSlot >= 0 && this.find(DimensionalSupply::turtlePotion) >= 0) {
            if (mc.player.getCooldowns().isOnCooldown(this.stack(pearlSlot))) {
               this.stop("末影珍珠冷却中，请稍后重试。");
            } else if (mc.player.getDeltaMovement().horizontalDistanceSqr() > 0.01) {
               this.stop("请先停止水平移动，避免上抛珍珠偏离出发点。");
            } else {
               Vec3 vec = mc.player.getEyePosition();
               if (mc.level
                     .clip(
                        new ClipContext(
                           vec,
                           vec.add(0.0, this.clearance.getValue(), 0.0),
                           Block.COLLIDER,
                           Fluid.NONE,
                           mc.player
                        )
                     )
                     .getType()
                  != Type.MISS) {
                  this.stop("正上方空间不足，无法安全上抛珍珠。");
               } else {
                  List<Module> list = FlowerClient.MODULE != null ? FlowerClient.MODULE.getModules() : Evelyn.visual.module.LocalVisualModules.modules();
                  for (Module module2 : list) {
                     if (module2 != this && module2.isOn() && CONFLICTS.contains(module2.getName())) {
                        this.paused.add(module2);
                        module2.disable();
                     }
                  }

                  if (mc.player.isUsingItem()) {
                     this.stop("请先结束手动使用物品，再开启补给。");
                  } else {
                     this.origin = mc.player.position();
                     this.originDimension = mc.level.dimension();
                     this.pearlOwner = mc.player.getId();
                     this.move(DimensionalSupply.Phase.PEARL);
                     if (!this.throwItem(stack2 -> stack2.is(Items.ENDER_PEARL), -90.0F)) {
                        this.stop("末影珍珠投掷失败。");
                     }
                  }
               }
            }
         } else {
            this.stop("需要一颗末影珍珠和一瓶神龟喷溅药水。");
         }
      } else {
         this.stop("请先关闭界面并清空鼠标上的物品。");
      }
   }

   private void dropInventory() {
      if (!this.protectedNow()) {
         this.stop("神龟保护不足，已停止丢弃物品。");
      } else if (mc.player.containerMenu != mc.player.inventoryMenu || mc.screen != null || !mc.player.inventoryMenu.getCarried().isEmpty()) {
         this.stop("清理背包时界面或鼠标物品发生变化。");
      } else if (this.tick >= this.nextAction) {
         int droppedCount = 0;
         boolean lookDownSent = false;
         this.ownPacket = true;

         try {
            for (int index = 0; index < 36 && droppedCount < this.actions.getValueInt(); index++) {
               ItemStack stack2 = mc.player.getInventory().getItem(index);
               if (!stack2.isEmpty() && !keep(stack2)) {
                  if (!lookDownSent) {
                     lookDownSent = true;
                     mc.getConnection()
                        .send(new Rot(mc.player.getYRot(), 90.0F, mc.player.onGround(), MovementPackets.horizontalCollision()));
                  }

                  mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, index < 9 ? index + 36 : index, 1, ContainerInput.THROW, mc.player);
                  droppedCount++;
               }
            }
         } finally {
            if (lookDownSent && mc.getConnection() == this.connection) {
               mc.getConnection().send(new Rot(mc.player.getYRot(), mc.player.getXRot(), mc.player.onGround(), MovementPackets.horizontalCollision()));
            }

            this.ownPacket = false;
         }

         if (droppedCount > 0) {
            this.dropStable = -1;
         } else if (this.dropStable < 0) {
            this.dropStable = this.tick;
         } else if (this.tick > this.dropStable) {
            this.move(DimensionalSupply.Phase.FETCH);
            return;
         }

         this.throttle();
      }
   }

   private void fetch() {
      if (!this.protectedNow()) {
         this.stop("神龟保护不足，已停止补给。");
      } else if (this.readyMenu(this.sourcePos)) {
         if (!this.fetchStarted) {
            if (this.ownedMenu.slots.stream().anyMatch(inventorySlot -> this.playerSlot(inventorySlot) && !inventorySlot.getItem().isEmpty() && !keep(inventorySlot.getItem()))) {
               this.stop("服务器未确认背包清理，或重新拾取了物品；已停止拿取。");
               return;
            }

            this.fetchStarted = true;
         }

         int inventoryBoxCount2 = this.inventoryBoxCount();
         if (inventoryBoxCount2 >= this.planned) {
            this.closeOwned();
            this.move(DimensionalSupply.Phase.STORE);
         } else if (this.tick >= this.nextAction) {
            int fetchedCount = 0;

            for (Slot slot : this.ownedMenu.slots) {
               if (this.storage(slot) && this.matches(slot.getItem()) && slot.mayPickup(mc.player)) {
                  if (slot.getItem().getCount() != 1) {
                     this.stop("箱内潜影盒发生变化，已停止。");
                     return;
                  }

                  int inventoryBoxCount3 = this.inventoryBoxCount();
                  this.click(this.ownedMenu, slot.index, 0, ContainerInput.QUICK_MOVE);
                  int inventoryBoxCount4 = this.inventoryBoxCount();
                  if (inventoryBoxCount4 <= inventoryBoxCount3) {
                     this.stop("背包空间不足，或服务器拒绝拿取补给盒。");
                     return;
                  }

                  if (inventoryBoxCount4 < this.planned) {
                     if (++fetchedCount < this.actions.getValueInt()) {
                        continue;
                     }
                  }
                  break;
               }
            }

            if (this.inventoryBoxCount() < this.planned && fetchedCount == 0) {
               this.stop("补给盒数量发生变化，未取满；已停止。");
               return;
            }

            this.throttle();
            return;
         }
      }
   }

   private void store() {
      if (!this.protectedNow()) {
         this.stop("神龟保护不足，已停止存入补给。");
      } else if (this.readyMenu(this.enderPos) && this.tick >= this.nextAction) {
         int inventoryBoxCount2 = this.inventoryBoxCount();
         if (this.nextAction == 0 && inventoryBoxCount2 != this.planned) {
            this.stop("服务器未确认拿取数量，已停止存入。");
         } else {
            int storedCount = 0;

            for (Slot slot : this.ownedMenu.slots) {
               if (this.playerSlot(slot) && this.matches(slot.getItem())) {
                  this.click(this.ownedMenu, slot.index, 0, ContainerInput.QUICK_MOVE);
                  if (++storedCount >= this.actions.getValueInt()) {
                     break;
                  }
               }
            }

            if (storedCount == 0) {
               this.closeOwned();
               this.move(DimensionalSupply.Phase.VERIFY);
            } else if (this.inventoryBoxCount() >= inventoryBoxCount2) {
               this.stop("末影箱已满或拒绝存入，补给盒保留在背包。");
            } else {
               this.throttle();
            }
         }
      }
   }

   private boolean readyMenu(BlockPos pos) {
      if (!this.inRange(pos)) {
         this.stop("补给容器已超出触及范围或被移除。");
         return false;
      }

      if (!this.opening) {
         if (mc.screen != null || mc.player.containerMenu != mc.player.inventoryMenu) {
            this.stop("请勿在补给时手动打开其他界面。");
            return false;
         }

         if (mc.player.isShiftKeyDown()) {
            this.stop("请松开潜行键后重试补给。");
            return false;
         }

         this.loadedMenu = -1;
         this.ownedMenu = null;
         this.opening = true;
         BlockHitResult blockHitResult = this.hit(pos);
         if (blockHitResult == null) {
            this.stop("补给容器被方块遮挡。");
            return false;
         }

         this.ownPacket = true;

         try {
            FlowerClient.ROTATION.snapAt(blockHitResult.getLocation());
            sendSequencedPacket(sequenceId -> new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, blockHitResult, sequenceId));
            FlowerClient.ROTATION.snapBack();
         } finally {
            this.ownPacket = false;
         }

         return false;
      } else {
         AbstractContainerMenu abstractContainerMenu = mc.player.containerMenu;
         if (abstractContainerMenu == mc.player.inventoryMenu) {
            if (this.ownedMenu != null) {
               this.stop("补给容器已被关闭。");
            }

            return false;
         } else if (!(abstractContainerMenu instanceof ChestMenu)) {
            this.stop("补给容器不是普通箱子界面。");
            return false;
         } else if (this.ownedMenu != null && this.ownedMenu != abstractContainerMenu) {
            this.stop("补给容器界面已改变。");
            return false;
         } else {
            this.ownedMenu = abstractContainerMenu;
            if (!abstractContainerMenu.getCarried().isEmpty()) {
               this.stop("鼠标持有物品，补给已停止。");
               return false;
            } else {
               return this.loadedMenu == abstractContainerMenu.containerId;
            }
         }
      }
   }

   private boolean throwItem(Predicate<ItemStack> predicate, float pitch) {
      int itemSlot = this.find(predicate);
      if (itemSlot >= 0 && mc.player.containerMenu == mc.player.inventoryMenu && mc.player.inventoryMenu.getCarried().isEmpty()) {
         MainHandPacketGuard.run(() -> {
            if (!this.isOff() && !nullCheck() && mc.getConnection() == this.connection) {
               int selectedSlot = mc.player.getInventory().getSelectedSlot();
               boolean inInventory = itemSlot >= 9 && itemSlot < 36;
               this.ownPacket = true;

               try {
                  if (inInventory) {
                     mc.gameMode.handleContainerInput(0, itemSlot, selectedSlot, ContainerInput.SWAP, mc.player);
                  } else if (itemSlot < 9 && itemSlot != selectedSlot) {
                     InventoryUtil.switchToSlot(itemSlot);
                  }

                  InteractionHand interactionHand = itemSlot == 40 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
                  mc.getConnection().send(new Rot(mc.player.getYRot(), pitch, mc.player.onGround(), MovementPackets.horizontalCollision()));
                  sendSequencedPacket(sequenceId -> new ServerboundUseItemPacket(interactionHand, sequenceId, mc.player.getYRot(), pitch));
               } finally {
                  if (mc.getConnection() == this.connection && mc.player != null) {
                     if (inInventory) {
                        mc.gameMode.handleContainerInput(0, itemSlot, selectedSlot, ContainerInput.SWAP, mc.player);
                     } else if (mc.player.getInventory().getSelectedSlot() != selectedSlot) {
                        InventoryUtil.switchToSlot(selectedSlot);
                     }

                     mc.getConnection().send(new Rot(mc.player.getYRot(), mc.player.getXRot(), mc.player.onGround(), MovementPackets.horizontalCollision()));
                  }

                  this.ownPacket = false;
               }
            }
         });
         return true;
      } else {
         return false;
      }
   }

   @EventListener
   public void onReceive(PacketEvent.MainReceive mainReceive) {
      if (mc.player != null) {
         if (this.phase == DimensionalSupply.Phase.PEARL
            && mainReceive.getPacket() instanceof ClientboundAddEntityPacket clientboundAddEntityPacket
            && clientboundAddEntityPacket.getType() == EntityType.ENDER_PEARL
            && clientboundAddEntityPacket.getData() == this.pearlOwner) {
            this.pearlConfirmed = true;
         }

         if (this.phase == DimensionalSupply.Phase.HOME && mainReceive.getPacket() instanceof ClientboundPlayerPositionPacket) {
            this.lastTeleportTick = this.tick;
         }

         if (this.opening
            && mainReceive.getPacket() instanceof ClientboundContainerSetContentPacket clientboundContainerSetContentPacket
            && mc.player.containerMenu != mc.player.inventoryMenu
            && clientboundContainerSetContentPacket.containerId() == mc.player.containerMenu.containerId) {
            this.loadedMenu = clientboundContainerSetContentPacket.containerId();
         }
      }
   }

   @EventListener
   public void onSend(PacketEvent.Send send) {
      if (!this.ownPacket
         && this.phase != DimensionalSupply.Phase.START
         && this.phase != DimensionalSupply.Phase.RETURN
         && (
            send.getPacket() instanceof ServerboundContainerClickPacket
               || send.getPacket() instanceof ServerboundUseItemOnPacket
               || send.getPacket() instanceof ServerboundUseItemPacket
         )) {
         this.interrupted = true;
      }
   }

   private void click(AbstractContainerMenu abstractContainerMenu, int slotIndex, int button, ContainerInput containerInput) {
      this.ownPacket = true;

      try {
         mc.gameMode.handleContainerInput(abstractContainerMenu.containerId, slotIndex, button, containerInput, mc.player);
      } finally {
         this.ownPacket = false;
      }
   }

   private void closeOwned() {
      if (mc.player != null && this.ownedMenu != null && mc.player.containerMenu == this.ownedMenu) {
         this.ownPacket = true;

         try {
            mc.player.closeContainer();
         } finally {
            this.ownPacket = false;
         }
      }

      this.ownedMenu = null;
      this.opening = false;
      this.loadedMenu = -1;
   }

   private void move(DimensionalSupply.Phase phase2) {
      this.phase = phase2;
      this.phaseAt = System.nanoTime();
      this.nextAction = 0;
   }

   private void throttle() {
      this.nextAction = this.tick + Math.max(1, (int)Math.ceil(this.actionDelay.getValue() / 50.0));
   }

   private void stop(String text) {
      if (mc.player != null) {
         this.sendMessage(text);
      }

      this.disable();
   }

   private boolean storage(Slot slot) {
      return slot.container != mc.player.getInventory() && !(slot.container instanceof Inventory);
   }

   private boolean playerSlot(Slot slot) {
      return slot.container == mc.player.getInventory() && slot.getContainerSlot() < 36;
   }

   private int storageCount(AbstractContainerMenu abstractContainerMenu) {
      int count = 0;

      for (Slot slot : abstractContainerMenu.slots) {
         if (this.storage(slot) && this.matches(slot.getItem()) && slot.mayPickup(mc.player)) {
            count += slot.getItem().getCount();
         }
      }

      return count;
   }

   private int inventoryBoxCount() {
      int count = 0;

      for (int index = 0; index < 36; index++) {
         if (this.matches(this.stack(index))) {
            count += this.stack(index).getCount();
         }
      }

      return count;
   }

   private boolean matches(ItemStack stack2) {
      return !stack2.isEmpty()
         && stack2.getItem() instanceof BlockItem blockItem
         && blockItem.getBlock() instanceof ShulkerBoxBlock
         && this.requested.contains(cleanName(stack2.getHoverName().getString()));
   }

   private boolean protectedNow() {
      MobEffectInstance effect2 = mc.player.getEffect(MobEffects.RESISTANCE);
      MobEffectInstance effect = mc.player.getEffect(MobEffects.SLOWNESS);
      return effect2 != null && effect2.getAmplifier() >= 2 && this.longEnough(effect2) && effect != null && effect.getAmplifier() >= 3 && this.longEnough(effect);
   }

   private boolean longEnough(MobEffectInstance effect) {
      return effect.isInfiniteDuration() || effect.getDuration() >= this.minTurtleTime.getValue() * 20.0;
   }

   private ItemStack stack(int slot) {
      return slot == 40 ? mc.player.getOffhandItem() : mc.player.getInventory().getItem(slot);
   }

   private int find(Predicate<ItemStack> predicate) {
      for (int index = 0; index < 36; index++) {
         if (predicate.test(this.stack(index))) {
            return index;
         }
      }

      return predicate.test(this.stack(40)) ? 40 : -1;
   }

   private BlockPos nearest(boolean wantEnderChest) {
      Vec3 vec = mc.player.getEyePosition();
      BlockPos pos = BlockPos.containing(vec);
      BlockPos pos2 = null;
      double bestDistanceSqr = 1.7976931348623157e+308;
      int rangeValue = (int)Math.ceil(Math.min(this.range.getValue(), mc.player.blockInteractionRange()));

      for (BlockPos pos3 : BlockPos.betweenClosed(pos.offset(-rangeValue, -rangeValue, -rangeValue), pos.offset(rangeValue, rangeValue, rangeValue))) {
         if (this.inRange(pos3) && mc.level.hasChunkAt(pos3)) {
            BlockState state2 = mc.level.getBlockState(pos3);
            if (wantEnderChest ? state2.is(Blocks.ENDER_CHEST) : state2.getBlock() instanceof ChestBlock) {
               BlockHitResult blockHitResult = this.hit(pos3);
               if (blockHitResult != null) {
                  double distanceSqr = vec.distanceToSqr(blockHitResult.getLocation());
                  if (distanceSqr < bestDistanceSqr) {
                     bestDistanceSqr = distanceSqr;
                     pos2 = pos3.immutable();
                  }
               }
            }
         }
      }

      return pos2;
   }

   private boolean inRange(BlockPos pos) {
      if (pos != null && mc.level.hasChunkAt(pos)) {
         double rangeValue = Math.min(this.range.getValue(), mc.player.blockInteractionRange());
         BlockState state2 = mc.level.getBlockState(pos);
         if (!state2.is(Blocks.ENDER_CHEST) && !(state2.getBlock() instanceof ChestBlock)) {
            return false;
         }

         Vec3 vec = mc.player.getEyePosition();

         for (AABB box2 : state2.getShape(mc.level, pos).toAabbs()) {
            AABB box = box2.move(pos.getX(), pos.getY(), pos.getZ());
            if (vec.distanceToSqr(closestPoint(box, vec)) <= rangeValue * rangeValue) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private BlockHitResult hit(BlockPos pos) {
      Vec3 vec2 = mc.player.getEyePosition();
      double rangeValue = Math.min(this.range.getValue(), mc.player.blockInteractionRange());

      for (AABB box : mc.level.getBlockState(pos).getShape(mc.level, pos).toAabbs()) {
         AABB box2 = box.move(pos.getX(), pos.getY(), pos.getZ());
         AABB box3 = box2.deflate(0.0001);
         BlockHitResult blockHitResult2 = this.clipContainer(pos, closestPoint(box3, vec2), vec2, rangeValue);
         if (blockHitResult2 != null) {
            return blockHitResult2;
         }

         blockHitResult2 = this.clipContainer(pos, box2.getCenter(), vec2, rangeValue);
         if (blockHitResult2 != null) {
            return blockHitResult2;
         }

         for (double xFraction : new double[]{
            0.15, 0.5, 0.85
         }) {
            for (double zFraction : new double[]{
               0.15, 0.5, 0.85
            }) {
               double width = box3.minX + (box3.maxX - box3.minX) * xFraction;
               double height = box3.minY + (box3.maxY - box3.minY) * xFraction;
               double depth = box3.minZ + (box3.maxZ - box3.minZ) * zFraction;

               for (Vec3 vec : new Vec3[]{
                  new Vec3(box3.minX, height, depth),
                  new Vec3(box3.maxX, height, depth),
                  new Vec3(width, box3.minY, depth),
                  new Vec3(width, box3.maxY, depth),
                  new Vec3(width, box3.minY + (box3.maxY - box3.minY) * zFraction, box3.minZ),
                  new Vec3(width, box3.minY + (box3.maxY - box3.minY) * zFraction, box3.maxZ)
               }) {
                  BlockHitResult blockHitResult = this.clipContainer(pos, vec, vec2, rangeValue);
                  if (blockHitResult != null) {
                     return blockHitResult;
                  }
               }
            }
         }
      }

      return null;
   }

   private BlockHitResult clipContainer(BlockPos pos, Vec3 vec, Vec3 vec2, double range) {
      BlockHitResult blockHitResult = mc.level.clip(new ClipContext(vec2, vec, Block.OUTLINE, Fluid.NONE, mc.player));
      return blockHitResult.getType() == Type.BLOCK && blockHitResult.getBlockPos().equals(pos) && vec2.distanceToSqr(blockHitResult.getLocation()) <= range * range ? blockHitResult : null;
   }

   private static Vec3 closestPoint(AABB box, Vec3 vec) {
      return new Vec3(Math.clamp(vec.x, box.minX, box.maxX), Math.clamp(vec.y, box.minY, box.maxY), Math.clamp(vec.z, box.minZ, box.maxZ));
   }

   public static boolean keep(ItemStack stack2) {
      return stack2.is(ItemTags.SWORDS)
         || stack2.is(ItemTags.SPEARS)
         || stack2.is(ItemTags.AXES)
         || stack2.is(ItemTags.PICKAXES)
         || stack2.is(ItemTags.SHOVELS)
         || stack2.is(ItemTags.HOES)
         || stack2.is(Items.MACE)
         || stack2.is(Items.TRIDENT)
         || stack2.is(Items.BOW)
         || stack2.is(Items.CROSSBOW)
         || stack2.is(Items.SHIELD)
         || stack2.is(Items.ELYTRA)
         || stack2.is(Items.ENDER_PEARL)
         || stack2.is(Items.FISHING_ROD)
         || stack2.is(Items.SHEARS)
         || stack2.is(Items.FLINT_AND_STEEL)
         || stack2.has(DataComponents.KINETIC_WEAPON)
         || stack2.has(DataComponents.PIERCING_WEAPON);
   }

   public static boolean turtlePotion(ItemStack stack2) {
      if (!stack2.is(Items.SPLASH_POTION)) {
         return false;
      }

      boolean hasResistance = false;
      boolean hasSlowness = false;

      for (MobEffectInstance effect : ((PotionContents)stack2.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY)).getAllEffects()) {
         if (effect.getEffect().equals(MobEffects.RESISTANCE) && effect.getAmplifier() >= 2) {
            hasResistance = true;
         }

         if (effect.getEffect().equals(MobEffects.SLOWNESS) && effect.getAmplifier() >= 3) {
            hasSlowness = true;
         }
      }

      return hasResistance && hasSlowness;
   }

   public static String cleanName(String text) {
      return text.replaceAll("§[0-9A-FK-ORa-fk-or]", "").trim();
   }

   public static Set<String> parseNames(String text) {
      LinkedHashSet set = new LinkedHashSet();

      for (String text2 : text.split("[;；,，\\n]")) {
         if (!cleanName(text2).isEmpty()) {
            set.add(cleanName(text2));
         }
      }

      return Set.copyOf(set);
   }

   private static boolean validBot(String text) {
      return !text.isBlank()
         && text.length() <= 32
         && text.codePoints().noneMatch(codePoint -> Character.isWhitespace(codePoint) || Character.isISOControl(codePoint) || codePoint == 47);
   }

   @Override
   public String flowerConfigClassId() {
      return "DimensionalSupply";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (setting == this.botName) {
         return "botName";
      } else if (setting == this.homeKey) {
         return "homeKey";
      } else if (setting == this.boxNames) {
         return "boxNames";
      } else if (setting == this.boxLimit) {
         return "boxLimit";
      } else if (setting == this.range) {
         return "range";
      } else if (setting == this.actions) {
         return "actions";
      } else if (setting == this.actionDelay) {
         return "actionDelay";
      } else if (setting == this.homeDistance) {
         return "homeDistance";
      } else if (setting == this.returnRange) {
         return "returnRange";
      } else if (setting == this.clearance) {
         return "clearance";
      } else if (setting == this.homeTimeout) {
         return "homeTimeout";
      } else if (setting == this.stepTimeout) {
         return "stepTimeout";
      } else if (setting == this.returnTimeout) {
         return "returnTimeout";
      } else if (setting == this.minTurtleTime) {
         return "minTurtleTime";
      } else if (setting == this.drawn) {
         return "drawn";
      } else {
         return setting == this.getBindSetting() ? "bindSetting" : null;
      }
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      return null;
   }

   private enum Phase {
      START,
      PEARL,
      HOME,
      INSPECT_SOURCE,
      INSPECT_ENDER,
      POTION,
      DROP,
      FETCH,
      STORE,
      VERIFY,
      RETURN;
   }
}

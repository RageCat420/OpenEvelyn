package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.PlaceBlockEvent;
import Evelyn.client.api.events.impl.Render2DEvent;
import Evelyn.client.api.events.impl.Render3DEvent;
import Evelyn.client.api.events.impl.RotationEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityPackets;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.render.ProjectionUtils;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.core.Manager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.movement.ElytraFlight;
import Evelyn.client.mod.modules.impl.movement.Velocity;
import Evelyn.client.mod.modules.impl.player.SpeedMine;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.enums.SwingSide;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import java.awt.Color;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix3x2fc;
import org.joml.Vector3f;

public class AntiRegear extends Module {
   public static AntiRegear INSTANCE;
   public final EnumSetting<AntiRegear.AntiMode> antiMode = this.add(new EnumSetting<>("Mode", AntiRegear.AntiMode.Smart));
   public final EnumSetting<AntiRegear.ActionPriority> actionPriority = this.add(new EnumSetting<>("PriorityMode", AntiRegear.ActionPriority.MineAndSteal));
   public final StringSetting kitName = this.add(new StringSetting("KitName", "default", () -> this.antiMode.getValue() != AntiRegear.AntiMode.Throw));
   private final SliderSetting range = this.add(
      new SliderSetting(
         "SearchRange",
         8.0,
         3.0,
         15.0,
         0.1
      )
   );
   private final SliderSetting interactRange = this.add(
      new SliderSetting(
         "InteractRange",
         4.5,
         3.0,
         6.0,
         0.1
      )
   );
   private final SliderSetting safeTime = this.add(
      new SliderSetting(
            "SafeTime",
            10.0,
            1.0,
            30.0,
            1.0
         )
         .setSuffix("s")
   );
   private final SliderSetting friendRange = this.add(
      new SliderSetting(
         "FriendRange",
         8.0,
         0.0,
         20.0,
         0.5
      )
   );
   private final BooleanSetting checkEnemy = this.add(new BooleanSetting("CheckEnemy", true).setParent());
   private final SliderSetting enemyRange = this.add(
      new SliderSetting(
            "EnemyRange",
            15.0,
            5.0,
            50.0,
            0.5,
            () -> this.checkEnemy.isOpen()
         )
         .setSuffix("m")
   );
   private final BooleanSetting mineSync = this.add(new BooleanSetting("MineSync", true));
   private final SliderSetting closeDelay = this.add(
      new SliderSetting(
            "CloseDelay",
            1000.0,
            100.0,
            3000.0,
            10.0
         )
         .setSuffix("ms")
   );
   private final SliderSetting weaponCoin = this.add(
      new SliderSetting(
         "WeaponCoin",
         100.0,
         1.0,
         1000.0,
         1.0,
         () -> this.antiMode.getValue() == AntiRegear.AntiMode.Smart
      )
   );
   private final SliderSetting armorCoin = this.add(
      new SliderSetting(
         "ArmorCoin",
         50.0,
         1.0,
         1000.0,
         1.0,
         () -> this.antiMode.getValue() == AntiRegear.AntiMode.Smart
      )
   );
   private final SliderSetting potCoin = this.add(
      new SliderSetting(
         "PotCoin",
         10.0,
         1.0,
         1000.0,
         1.0,
         () -> this.antiMode.getValue() == AntiRegear.AntiMode.Smart
      )
   );
   private final SliderSetting itemCoin = this.add(
      new SliderSetting(
         "ItemCoin",
         1.0,
         1.0,
         1000.0,
         1.0,
         () -> this.antiMode.getValue() == AntiRegear.AntiMode.Smart
      )
   );
   private final SliderSetting stealThreshold = this.add(
      new SliderSetting(
         "StealThreshold",
         200.0,
         0.0,
         5000.0,
         10.0,
         () -> this.antiMode.getValue() == AntiRegear.AntiMode.Smart
      )
   );
   private final BooleanSetting regearArmor = this.add(new BooleanSetting("RegearArmor", true, () -> this.antiMode.getValue() != AntiRegear.AntiMode.Throw));
   private final BooleanSetting returnExtras = this.add(new BooleanSetting("ReturnExtras", true, () -> this.antiMode.getValue() != AntiRegear.AntiMode.Throw));
   private final BooleanSetting mineAfter = this.add(new BooleanSetting("MineAfter", true, () -> this.antiMode.getValue() == AntiRegear.AntiMode.Stealer));
   private final BooleanSetting continuous = this.add(new BooleanSetting("Continuous", true));
   private final BooleanSetting rotate = this.add(new BooleanSetting("Rotate", true));
   private final BooleanSetting eatingPause = this.add(new BooleanSetting("EatingPause", true));
   private final BooleanSetting yawStep = this.add(new BooleanSetting("YawStep", false, () -> this.rotate.isOpen()).setParent());
   private final BooleanSetting whenElytra = this.add(new BooleanSetting("FallFlying", true, () -> this.rotate.isOpen() && this.yawStep.isOpen()));
   private final SliderSetting steps = this.add(
      new SliderSetting(
         "Steps",
         0.05,
         0.0,
         1.0,
         0.01,
         () -> this.rotate.isOpen() && this.yawStep.isOpen()
      )
   );
   private final BooleanSetting checkFov = this.add(new BooleanSetting("OnlyLooking", true, () -> this.rotate.isOpen() && this.yawStep.isOpen()));
   private final SliderSetting fov = this.add(
      new SliderSetting(
         "Fov",
         20.0,
         0.0,
         360.0,
         0.1,
         () -> this.rotate.isOpen() && this.yawStep.isOpen() && this.checkFov.getValue()
      )
   );
   private final SliderSetting priority = this.add(new SliderSetting("Priority", 10, 0, 100, () -> this.rotate.isOpen() && this.yawStep.isOpen()));
   public final BooleanSetting silentDisplay = this.add(new BooleanSetting("SilentDisplay", true));
   private final SliderSetting height = this.add(
      new SliderSetting(
         "Height",
         1.5,
         0.0,
         3.0,
         0.1,
         () -> this.silentDisplay.getValue()
      )
   );
   private final SliderSetting sliderSetting = this.add(
      new SliderSetting(
         "Scale",
         1.0,
         0.5,
         2.0,
         0.1,
         () -> this.silentDisplay.getValue()
      )
   );
   private final BooleanSetting friendSync = this.add(new BooleanSetting("FriendSync", false));
   private final StringSetting syncServer = this.add(new StringSetting("SyncServer", "103.40.14.229:24398", () -> this.friendSync.getValue()));
   private final Timer timer2 = new Timer();
   private final Map<BlockPos, Long> map = new ConcurrentHashMap<>();
   private final List<BlockPos> list = new ArrayList<>();
   private final Set<BlockPos> set = new HashSet<>();
   private final Map<Integer, Item> map2 = new HashMap<>();
   private BlockPos pos2 = null;
   private BlockPos pos3 = null;
   public boolean silentScreenActive = false;
   private Vector3f vector3f = null;
   public Vec3 directionVec = null;
   private BlockPos pos4 = null;
   private final Timer timer3 = new Timer();
   private final Timer timer4 = new Timer();
   private final Timer timer5 = new Timer();
   private final Timer timer6 = new Timer();
   private final Timer timer7 = new Timer();
   private final Timer timer8 = new Timer();
   private final Timer timer9 = new Timer();
   private boolean sessionStarted = false;
   private boolean armorRegearComplete = false;
   private final List<Runnable> list2 = new ArrayList<>();
   private int armorTaskIndex = 0;
   private final List<AntiRegear.Pulse> list3 = new ArrayList<>();
   private AntiRegear.AntiMode antiMode2 = null;
   private boolean stealerMode = false;
   private boolean shulkerEmptied = false;

   public AntiRegear() {
      super("AntiRegear", Module.Category.Combat);
      this.setChinese("反补给");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      this.map.clear();
      this.list.clear();
      this.set.clear();
      this.pos2 = null;
      this.pos3 = null;
      this.silentScreenActive = false;
      this.vector3f = null;
      this.timer2.reset();
      this.sessionStarted = false;
      this.directionVec = null;
      this.armorRegearComplete = false;
      this.list2.clear();
      this.armorTaskIndex = 0;
      this.list3.clear();
      this.timer8.reset();
      this.timer9.reset();
      this.pos4 = null;
      this.antiMode2 = null;
      this.stealerMode = false;
      this.shulkerEmptied = false;
      if (this.antiMode.getValue() != AntiRegear.AntiMode.Throw && !this.loadKit(this.kitName.getValue())) {
         this.disable();
      } else {
         this.initFriendSync();
      }
   }

   private void initFriendSync() {
      if (this.friendSync.getValue()) {
         String addr = this.syncServer.getValue();
         if (addr != null && !addr.isBlank()) {
            String[] parts = addr.split(":", 2);
            if (parts.length == 2) {
               try {
                  int port = Integer.parseInt(parts[1].trim());
               } catch (NumberFormatException error) {
               }
            }
         }
      }
   }

   private void markPlacedPos(BlockPos pos) {
      if (pos != null) {
         this.map.put(pos, System.currentTimeMillis());
      }
   }

   public void notifyPlace(BlockPos pos) {
      if (pos != null) {
         this.markPlacedPos(pos);
      }
   }

   @Override
   public void onDisable() {
      if (this.silentScreenActive && mc.player != null) {
         mc.player.closeContainer();
      }

      this.silentScreenActive = false;
      this.vector3f = null;
      this.pos2 = null;
      this.pos3 = null;
      this.sessionStarted = false;
      this.directionVec = null;
      this.list2.clear();
      this.armorTaskIndex = 0;
      this.list3.clear();
      this.antiMode2 = null;
      this.stealerMode = false;
      this.shulkerEmptied = false;
   }

   @EventListener
   public void onPlace(PlaceBlockEvent event) {
      if (event.block instanceof ShulkerBoxBlock) {
         this.map.put(event.blockPos, System.currentTimeMillis());
      }
   }

   @EventListener
   public void onRotate(RotationEvent event) {
      if (this.rotate.getValue() && this.isYawStepActive() && this.directionVec != null) {
         event.setTarget(this.directionVec, this.steps.getValueFloat(), this.priority.getValueFloat());
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (mc.player != null && mc.level != null) {
         if (AutoRegear.INSTANCE == null || !AutoRegear.INSTANCE.isOn()) {
            this.cleanupTrackedPos();
            if (this.checkEnemy.getValue() && !this.isEnemyNearby()) {
               if (this.pos3 != null) {
                  if (mc.player.containerMenu instanceof ShulkerBoxMenu) {
                     mc.player.closeContainer();
                  }

                  this.resetSession();
                  this.silentScreenActive = false;
               }
            } else {
               if (mc.player.containerMenu instanceof ShulkerBoxMenu shulker) {
                  this.handleShulker(shulker);
               } else {
                  this.searchAndOpenShulker();
               }
            }
         }
      }
   }

   private boolean isEnemyNearby() {
      if (mc.level != null && mc.player != null) {
         Iterator iterator2 = mc.level.players().iterator();

         while (true) {
            Player player;
            while (true) {
               if (!iterator2.hasNext()) {
                  return false;
               }

               player = (Player)iterator2.next();
               if (player != mc.player && player.isAlive()) {
                  try {
                     if (FlowerClient.FRIEND.isFriend(player)) {
                        continue;
                     }
                  } catch (Exception error) {
                  }
                  break;
               }
            }

            if (mc.player.distanceTo(player) <= this.enemyRange.getValue()) {
               return true;
            }
         }
      } else {
         return false;
      }
   }

   private void cleanupTrackedPos() {
      long currentTime = System.currentTimeMillis();
      long safeDuration = (long)(this.safeTime.getValue() * 1000.0);
      if (AutoRegear.INSTANCE != null && AutoRegear.INSTANCE.placePos != null) {
         BlockPos autoRegearPos = AutoRegear.INSTANCE.placePos;
         if (!autoRegearPos.equals(this.pos4)) {
            this.map.put(autoRegearPos, currentTime);
            this.pos4 = autoRegearPos;
         }
      }

      this.map.entrySet().removeIf(entry -> {
         BlockPos pos = entry.getKey();
         long placedTime = entry.getValue();
         boolean timeExpired = currentTime - placedTime > safeDuration;
         boolean notShulker = !(mc.level.getBlockState(pos).getBlock() instanceof ShulkerBoxBlock);
         return timeExpired || notShulker;
      });
      this.list.removeIf(pos -> !(mc.level.getBlockState(pos).getBlock() instanceof ShulkerBoxBlock));
   }

   private void handleShulker(ShulkerBoxMenu shulker) {
      if (this.pos3 != null && this.pos2 != null) {
         if (!this.sessionStarted) {
            this.timer5.reset();
            this.sessionStarted = true;
            this.timer2.reset();
            if (this.antiMode.getValue() == AntiRegear.AntiMode.Smart) {
               AntiRegear.AntiMode decided = this.decideSmartMode();
               this.antiMode2 = decided;
               this.stealerMode = decided == AntiRegear.AntiMode.Stealer;
               this.shulkerEmptied = false;
            } else {
               this.antiMode2 = this.antiMode.getValue();
               this.stealerMode = false;
               this.shulkerEmptied = false;
            }
         }

         if (this.sessionStarted && this.timer5.passed((long)this.closeDelay.getValue())) {
            this.finishShulker();
         } else {
            if (this.silentDisplay.getValue()) {
               this.silentScreenActive = true;
            }

            AntiRegear.AntiMode effectiveMode = this.antiMode2 != null ? this.antiMode2 : this.antiMode.getValue();
            if (effectiveMode != AntiRegear.AntiMode.Throw && !this.shulkerEmptied) {
               this.processShulker(shulker);
            } else {
               this.throwShulkerItems(shulker);
            }
         }
      }
   }

   private void throwShulkerItems(ShulkerBoxMenu shulker) {
      if (this.timer5.passed(50L) && this.timer4.passed(50L)) {
         boolean hasItems = false;

         for (int i = 0; i < 27; i++) {
            if (!shulker.getSlot(i).getItem().isEmpty()) {
               mc.gameMode.handleContainerInput(shulker.containerId, i, 1, ContainerInput.THROW, mc.player);
               hasItems = true;
            }
         }

         if (!hasItems) {
            this.finishShulker();
         }

         this.timer4.reset();
      }
   }

   private void processShulker(ShulkerBoxMenu shulker) {
      if (this.regearArmor.getValue() && !this.armorRegearComplete) {
         this.runArmorTasks(shulker);
      } else {
         boolean acted = false;
         if (this.returnExtras.getValue()) {
            acted |= this.returnExtraItems(shulker);
         }

         if (!acted) {
            acted |= this.withdrawDesiredItems(shulker);
         }

         if (!acted) {
            acted |= this.topUpStacks(shulker);
         }

         if (!acted) {
            boolean shulkerEmpty = true;

            for (int i = 0; i < 27; i++) {
               if (!shulker.getSlot(i).getItem().isEmpty()) {
                  shulkerEmpty = false;
                  break;
               }
            }

            if (shulkerEmpty && this.stealerMode && !this.shulkerEmptied) {
               this.shulkerEmptied = true;
               this.timer4.reset();
               this.timer5.reset();
               this.timer2.reset();
               return;
            }

            if (this.timer2.passed(75L)) {
               if (this.stealerMode && !this.shulkerEmptied) {
                  this.shulkerEmptied = true;
                  this.timer4.reset();
                  this.timer5.reset();
                  this.timer2.reset();
               } else {
                  this.finishShulker();
               }
            }
         } else {
            this.timer2.reset();
         }
      }
   }

   private AntiRegear.AntiMode decideSmartMode() {
      int totalMissingValue = 0;

      for (Entry<Integer, Item> entry : this.map2.entrySet()) {
         int slot = entry.getKey();
         Item desired = entry.getValue();
         if (desired != Items.AIR && slot < 40) {
            ItemStack current = mc.player.getInventory().getItem(slot);
            if (!this.itemsMatch(current.getItem(), desired)) {
               totalMissingValue += this.getItemValue(desired);
            } else if (current.isStackable() && current.getCount() < current.getMaxStackSize()) {
               totalMissingValue += this.getItemValue(desired) / 2;
            }
         }
      }

      return totalMissingValue >= this.stealThreshold.getValueInt() ? AntiRegear.AntiMode.Stealer : AntiRegear.AntiMode.Throw;
   }

   private int getItemValue(Item item) {
      if (this.isWeapon(item)) {
         return this.weaponCoin.getValueInt();
      } else if (this.isArmor(item)) {
         return this.armorCoin.getValueInt();
      } else {
         return this.isPotion(item) ? this.potCoin.getValueInt() : this.itemCoin.getValueInt();
      }
   }

   private void finishShulker() {
      this.list.add(this.pos3);
      this.set.add(this.pos3);
      mc.player.closeContainer();
      this.silentScreenActive = false;
      this.vector3f = null;
      boolean shouldMine = false;
      if (this.mineAfter.getValue()) {
         if (this.antiMode.getValue() == AntiRegear.AntiMode.Stealer) {
            shouldMine = true;
         } else if (this.antiMode.getValue() == AntiRegear.AntiMode.Smart && this.antiMode2 == AntiRegear.AntiMode.Stealer && !this.stealerMode) {
            shouldMine = true;
         }
      }

      if (shouldMine
         && this.pos3 != null
         && mc.level.getBlockState(this.pos3).getBlock() instanceof ShulkerBoxBlock
         && SpeedMine.INSTANCE != null
         && SpeedMine.INSTANCE.isOn()) {
         SpeedMine.INSTANCE.mine(this.pos3);
      }

      if (this.continuous.getValue()) {
         this.resetSession();
      } else {
         this.disable();
      }
   }

   private void searchAndOpenShulker() {
      this.silentScreenActive = false;
      this.vector3f = null;
      this.sessionStarted = false;
      if (this.pos2 != null && this.timer6.passed(1000L)) {
         this.pos2 = null;
      }

      if (!this.eatingPause.getValue() || !this.isEating()) {
         this.directionVec = null;
         if (this.timer8.passed(100L)) {
            this.timer8.reset();
            if (this.pos2 == null) {
               BlockPos target = this.findTargetShulker();
               if (target != null && this.timer3.passed(200L)) {
                  boolean canInteract = mc.player.getEyePosition().distanceTo(target.getCenter()) <= this.interactRange.getValue();
                  if (this.actionPriority.getValue() == AntiRegear.ActionPriority.Crystal) {
                     if (this.tryCrystalBreak(target)) {
                        return;
                     }

                     if (canInteract) {
                        this.openShulker(target);
                     }
                  } else if (canInteract) {
                     this.openShulker(target);
                  } else if (this.tryCrystalBreak(target)) {
                     return;
                  }
               }
            } else if (this.timer3.passed(200L)) {
               Vec3 vec = this.pos2.getCenter();
               if (!this.rotate.getValue() || this.rotateTo(vec)) {
                  BlockUtil.clickBlock(this.pos2, BlockUtil.getClickSide(this.pos2), true);
                  this.timer3.reset();
                  if (this.rotate.getValue() && !this.isYawStepActive()) {
                     FlowerClient.ROTATION.snapBack();
                  }
               }
            }
         }
      }
   }

   private void openShulker(BlockPos target) {
      Vec3 vec = target.getCenter();
      if (!this.rotate.getValue() || this.rotateTo(vec)) {
         this.pos2 = target;
         this.pos3 = target;
         this.timer6.reset();
         if (this.mineSync.getValue() && SpeedMine.INSTANCE != null && SpeedMine.INSTANCE.isOn()) {
            SpeedMine.INSTANCE.mine(target);
         }

         BlockUtil.clickBlock(target, BlockUtil.getClickSide(target), true);
         this.timer3.reset();
         if (this.rotate.getValue() && !this.isYawStepActive()) {
            FlowerClient.ROTATION.snapBack();
         }
      }
   }

   private boolean tryCrystalBreak(BlockPos shulkerPos) {
      if (!this.timer9.passed(250L)) {
         return true;
      }

      for (Entity entity : mc.level.entitiesForRendering()) {
         if (entity instanceof EndCrystal crystal && this.canCrystalHit(crystal.position(), shulkerPos) && mc.player.distanceTo(crystal) <= this.interactRange.getValue()) {
            mc.getConnection().send(EntityPackets.attack(entity, mc.player.isShiftKeyDown()));
            mc.player.swing(InteractionHand.MAIN_HAND);
            this.timer9.reset();
            return true;
         }
      }

      int crystalSlot = InventoryUtil.findItem(Items.END_CRYSTAL);
      if (crystalSlot == -1) {
         return false;
      }

      BlockPos bestSpot = null;
      double bestDist = 1.7976931348623157e+308;
      int r = (int)this.interactRange.getValue() + 1;
      BlockPos playerPos = mc.player.blockPosition();

      for (int x = -r; x <= r; x++) {
         for (int y = -r; y <= r; y++) {
            for (int z = -r; z <= r; z++) {
               BlockPos obsPos = playerPos.offset(x, y, z);
               if (!(mc.player.getEyePosition().distanceTo(obsPos.getCenter()) > this.interactRange.getValue())
                  && (mc.level.getBlockState(obsPos).is(Blocks.OBSIDIAN) || mc.level.getBlockState(obsPos).is(Blocks.BEDROCK))
                  && this.isValidCrystalBase(obsPos)) {
                  Vec3 crystalPos = obsPos.getCenter()
                     .add(0.0, 0.5, 0.0);
                  if (this.canCrystalHit(crystalPos, shulkerPos)) {
                     double dist = mc.player.getEyePosition().distanceToSqr(obsPos.getCenter());
                     if (dist < bestDist) {
                        bestDist = dist;
                        bestSpot = obsPos;
                     }
                  }
               }
            }
         }
      }

      if (bestSpot != null) {
         int oldSlot = mc.player.getInventory().getSelectedSlot();
         InventoryUtil.switchToSlot(crystalSlot);
         BlockUtil.clickBlock(bestSpot, Direction.UP, false, InteractionHand.MAIN_HAND, SwingSide.All);
         InventoryUtil.switchToSlot(oldSlot);
         this.timer9.reset();
         return true;
      } else {
         return false;
      }
   }

   private boolean canCrystalHit(Vec3 crystalPos, BlockPos shulkerPos) {
      if (crystalPos.distanceTo(shulkerPos.getCenter()) > 6.0) {
         return false;
      }

      HitResult result = mc.level.clip(new ClipContext(crystalPos, shulkerPos.getCenter(), Block.COLLIDER, Fluid.NONE, mc.player));
      if (result.getType() == Type.BLOCK) {
         BlockPos hitPos = ((BlockHitResult)result).getBlockPos();
         if (hitPos.equals(shulkerPos)) {
            return true;
         }

         if (mc.level.getBlockState(hitPos).is(Blocks.OBSIDIAN)
            || mc.level.getBlockState(hitPos).is(Blocks.BEDROCK)
            || mc.level.getBlockState(hitPos).is(Blocks.RESPAWN_ANCHOR)) {
            return false;
         }
      }

      return true;
   }

   private boolean isValidCrystalBase(BlockPos pos) {
      BlockPos up1 = pos.above();
      BlockPos up2 = pos.above(2);
      return mc.level.isEmptyBlock(up1) && mc.level.isEmptyBlock(up2) && mc.level.getEntities((Entity)null, new AABB(up1)).isEmpty();
   }

   private void resetSession() {
      this.pos2 = null;
      this.pos3 = null;
      this.list2.clear();
      this.armorTaskIndex = 0;
      this.armorRegearComplete = false;
      this.antiMode2 = null;
      this.stealerMode = false;
      this.shulkerEmptied = false;
      this.timer8.reset();
   }

   private boolean isEating() {
      if (mc.player == null) {
         return false;
      } else {
         return mc.player.isUsingItem() && this.isConsumable(mc.player.getUseItem())
            ? true
            : mc.options.keyUse.isDown() && (this.isConsumable(mc.player.getMainHandItem()) || this.isConsumable(mc.player.getOffhandItem()));
      }
   }

   private boolean isConsumable(ItemStack stack) {
      return stack != null && !stack.isEmpty()
         ? stack.has(DataComponents.FOOD) || stack.getItem() instanceof PotionItem || stack.getItem() == Items.MILK_BUCKET
         : false;
   }

   private boolean isYawStepActive() {
      return (this.whenElytra.getValue() || !mc.player.isFallFlying() && (!ElytraFlight.INSTANCE.isOn() || !ElytraFlight.INSTANCE.isFallFlying()))
         && this.yawStep.getValue()
         && !Velocity.INSTANCE.noRotation();
   }

   private boolean rotateTo(Vec3 directionVec) {
      if (directionVec == null) {
         return false;
      } else if (!this.isYawStepActive()) {
         FlowerClient.ROTATION.lookAt(directionVec);
         return true;
      } else {
         this.directionVec = directionVec;
         return FlowerClient.ROTATION.inFov(directionVec, this.fov.getValueFloat()) ? true : !this.checkFov.getValue();
      }
   }

   private BlockPos findTargetShulker() {
      BlockPos bestPos = null;
      double bestDist = this.range.getValue() * this.range.getValue();

      for (BlockPos pos : BlockUtil.getSphere((float)this.range.getValue())) {
         if (mc.level.getBlockState(pos).getBlock() instanceof ShulkerBoxBlock
            && !this.map.containsKey(pos)
            && !this.list.contains(pos)
            && !this.set.contains(pos)
            && (AutoRegear.INSTANCE == null || !pos.equals(AutoRegear.INSTANCE.placePos))
            && (mc.level.isEmptyBlock(pos.above()) || BlockUtil.canReplace(pos.above()))) {
            boolean friendNearby = false;
            double friendRangeSq = this.friendRange.getValue() * this.friendRange.getValue();

            for (Player player : mc.level.players()) {
               if (player != mc.player && FlowerClient.FRIEND.isFriend(player) && player.distanceToSqr(pos.getCenter()) <= friendRangeSq) {
                  friendNearby = true;
                  break;
               }
            }

            if (!friendNearby) {
               double dist = mc.player.distanceToSqr(pos.getCenter());
               if (dist <= bestDist) {
                  bestDist = dist;
                  bestPos = pos;
               }
            }
         }
      }

      return bestPos;
   }

   private boolean isWeapon(Item item) {
      return item == Items.NETHERITE_SWORD
         || item == Items.DIAMOND_SWORD
         || item == Items.NETHERITE_PICKAXE
         || item == Items.DIAMOND_PICKAXE
         || item == Items.NETHERITE_AXE
         || item == Items.DIAMOND_AXE
         || item == Items.NETHERITE_SHOVEL
         || item == Items.DIAMOND_SHOVEL;
   }

   private boolean isArmor(Item item) {
      return item == Items.NETHERITE_HELMET
         || item == Items.NETHERITE_CHESTPLATE
         || item == Items.NETHERITE_LEGGINGS
         || item == Items.NETHERITE_BOOTS
         || item == Items.DIAMOND_HELMET
         || item == Items.DIAMOND_CHESTPLATE
         || item == Items.DIAMOND_LEGGINGS
         || item == Items.DIAMOND_BOOTS
         || item == Items.ELYTRA;
   }

   private boolean isPotion(Item item) {
      return item instanceof PotionItem || item == Items.POTION || item == Items.SPLASH_POTION || item == Items.LINGERING_POTION;
   }

   private boolean itemsMatch(Item item1, Item item2) {
      if (item1 == item2) {
         return true;
      }

      boolean p1 = item1 == Items.PISTON || item1 == Items.STICKY_PISTON;
      boolean p2 = item2 == Items.PISTON || item2 == Items.STICKY_PISTON;
      return p1 && p2;
   }

   private boolean isSameItem(Item item1, Item item2) {
      return item1 == item2;
   }

   private boolean isShulkerBox(ItemStack stack) {
      return !stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof ShulkerBoxBlock;
   }

   private void runArmorTasks(ShulkerBoxMenu shulker) {
      if (this.list2.isEmpty() && this.armorTaskIndex == 0) {
         this.buildArmorTasks(shulker);
         this.timer7.reset();
         if (this.list2.isEmpty()) {
            this.armorRegearComplete = true;
            return;
         }
      }

      if (this.armorTaskIndex >= this.list2.size()) {
         this.armorRegearComplete = true;
         this.list2.clear();
         this.armorTaskIndex = 0;
         this.timer6.reset();
      } else {
         if (this.timer7.passed(50L)) {
            this.list2.get(this.armorTaskIndex).run();
            this.armorTaskIndex++;
            this.timer7.reset();
            this.timer6.reset();
         }
      }
   }

   private void buildArmorTasks(ShulkerBoxMenu shulker) {
      this.list2.clear();

      for (int i = 36; i < 40; i++) {
         if (this.map2.containsKey(i)) {
            Item desired = this.map2.get(i);
            if (desired != Items.AIR) {
               ItemStack current = mc.player.getInventory().getItem(i);
               if (current.getItem() != desired) {
                  int slotId = -1;

                  for (int j = 0; j < 27; j++) {
                     if (shulker.getSlot(j).getItem().getItem() == desired) {
                        slotId = j;
                        break;
                     }
                  }

                  if (slotId != -1) {
                     int finalSlotId = slotId;
                     int hotbar = mc.player.getInventory().getSelectedSlot();
                     this.list2.add(() -> this.sendContainerInput(shulker.containerId, finalSlotId, hotbar, ContainerInput.SWAP));
                     this.list2
                        .add(
                           () -> mc.getConnection()
                              .send(
                                 new ServerboundUseItemPacket(
                                    InteractionHand.MAIN_HAND, 0, FlowerClient.ROTATION.getLastYaw(), FlowerClient.ROTATION.getLastPitch()
                                 )
                              )
                        );
                     this.list2.add(() -> this.sendContainerInput(shulker.containerId, finalSlotId, hotbar, ContainerInput.SWAP));
                  }
               }
            }
         }
      }
   }

   private boolean returnExtraItems(ShulkerBoxMenu shulker) {
      boolean acted = false;

      for (int playerSlot = 0; playerSlot < 36; playerSlot++) {
         int windowSlot = playerSlot < 9 ? 54 + playerSlot : 27 + (playerSlot - 9);
         ItemStack currentStack = shulker.getSlot(windowSlot).getItem();
         if (!currentStack.isEmpty()) {
            Item currentItem = currentStack.getItem();
            Item desiredItem = this.map2.getOrDefault(playerSlot, Items.AIR);
            if (!this.itemsMatch(currentItem, desiredItem)
               && !this.isItemNeededElsewhere(currentItem, playerSlot)
               && !(currentItem instanceof BlockItem blockItem && blockItem.getBlock() instanceof ShulkerBoxBlock)) {
               int emptyShulkerSlot = this.findEmptyShulkerSlot(shulker);
               if (emptyShulkerSlot != -1) {
                  this.sendContainerInput(shulker.containerId, windowSlot, 0, ContainerInput.QUICK_MOVE);
                  acted = true;
               }
            }
         }
      }

      return acted;
   }

   private boolean withdrawDesiredItems(ShulkerBoxMenu shulker) {
      boolean acted = false;

      for (int playerSlot = 0; playerSlot < 36; playerSlot++) {
         Item desiredItem = this.map2.getOrDefault(playerSlot, Items.AIR);
         if (desiredItem != Items.AIR) {
            int windowSlot = playerSlot < 9 ? 54 + playerSlot : 27 + (playerSlot - 9);
            ItemStack currentStack = shulker.getSlot(windowSlot).getItem();
            if (!this.itemsMatch(currentStack.getItem(), desiredItem)) {
               int sourcePlayerSlot = this.findSourcePlayerSlot(shulker, desiredItem, playerSlot);
               if (sourcePlayerSlot != -1) {
                  int sourceWindowSlot = sourcePlayerSlot < 9 ? 54 + sourcePlayerSlot : 27 + (sourcePlayerSlot - 9);
                  this.sendContainerInput(shulker.containerId, windowSlot, 0, ContainerInput.PICKUP);
                  this.sendContainerInput(shulker.containerId, sourceWindowSlot, 0, ContainerInput.PICKUP);
                  this.sendContainerInput(shulker.containerId, windowSlot, 0, ContainerInput.PICKUP);
                  acted = true;
               }
            }
         }
      }

      return acted;
   }

   private boolean topUpStacks(ShulkerBoxMenu shulker) {
      boolean acted = false;

      for (Entry<Integer, Item> entry : this.map2.entrySet()) {
         int playerSlot = entry.getKey();
         if (playerSlot < 36) {
            Item desired = entry.getValue();
            if (desired != Items.AIR) {
               int windowSlot = playerSlot < 9 ? 54 + playerSlot : 27 + (playerSlot - 9);
               ItemStack currentStack = shulker.getSlot(windowSlot).getItem();
               if (!currentStack.isEmpty()) {
                  if (this.itemsMatch(currentStack.getItem(), desired) && currentStack.getCount() < currentStack.getMaxStackSize()) {
                     int shulkerSlot = this.findMatchingShulkerSlot(shulker, currentStack);
                     if (shulkerSlot != -1) {
                        this.sendContainerInput(shulker.containerId, shulkerSlot, 0, ContainerInput.PICKUP);
                        this.sendContainerInput(shulker.containerId, windowSlot, 0, ContainerInput.PICKUP);
                        if (!shulker.getCarried().isEmpty()) {
                           this.sendContainerInput(shulker.containerId, shulkerSlot, 0, ContainerInput.PICKUP);
                        }

                        acted = true;
                     }
                  }
               } else {
                  int shulkerSlot = this.findShulkerSlotForItem(shulker, desired);
                  if (shulkerSlot != -1) {
                     this.sendContainerInput(shulker.containerId, shulkerSlot, 0, ContainerInput.PICKUP);
                     this.sendContainerInput(shulker.containerId, windowSlot, 0, ContainerInput.PICKUP);
                     if (!shulker.getCarried().isEmpty()) {
                        this.sendContainerInput(shulker.containerId, shulkerSlot, 0, ContainerInput.PICKUP);
                     }

                     acted = true;
                  }
               }
            }
         }
      }

      return acted;
   }

   private boolean isItemNeededElsewhere(Item item, int currentSlot) {
      for (Entry<Integer, Item> entry : this.map2.entrySet()) {
         int slotIndex = entry.getKey();
         if (slotIndex < 36 && slotIndex != currentSlot) {
            Item needed = entry.getValue();
            if (this.itemsMatch(needed, item)) {
               int windowSlot = slotIndex < 9 ? 54 + slotIndex : 27 + (slotIndex - 9);
               if (mc.player.containerMenu instanceof ShulkerBoxMenu shulker) {
                  ItemStack stackInSlot = shulker.getSlot(windowSlot).getItem();
                  if (!this.itemsMatch(stackInSlot.getItem(), needed)) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   private int findSourcePlayerSlot(ShulkerBoxMenu shulker, Item item, int ignoreSlot) {
      for (int i = 0; i < 36; i++) {
         if (i != ignoreSlot) {
            int windowSlot = i < 9 ? 54 + i : 27 + (i - 9);
            ItemStack stack = shulker.getSlot(windowSlot).getItem();
            if (this.itemsMatch(stack.getItem(), item)) {
               Item neededAtSource = this.map2.getOrDefault(i, Items.AIR);
               if (!this.itemsMatch(neededAtSource, item)) {
                  return i;
               }
            }
         }
      }

      return -1;
   }

   private int findShulkerSlotForItem(ShulkerBoxMenu shulker, Item desired) {
      int bestSlot = -1;
      int bestCount = -1;

      for (int i = 0; i < 27; i++) {
         ItemStack stack = shulker.getSlot(i).getItem();
         if (this.itemsMatch(stack.getItem(), desired) && stack.getCount() > bestCount) {
            bestCount = stack.getCount();
            bestSlot = i;
         }
      }

      return bestSlot;
   }

   private int findMatchingShulkerSlot(ShulkerBoxMenu shulker, ItemStack targetStack) {
      for (int i = 0; i < 27; i++) {
         ItemStack shulkerStack = shulker.getSlot(i).getItem();
         if (this.isSameItem(shulkerStack.getItem(), targetStack.getItem()) && ItemStack.isSameItemSameComponents(shulkerStack, targetStack)) {
            return i;
         }
      }

      return -1;
   }

   private int findEmptyShulkerSlot(ShulkerBoxMenu shulker) {
      for (int i = 0; i < 27; i++) {
         if (shulker.getSlot(i).getItem().isEmpty()) {
            return i;
         }
      }

      return -1;
   }

   private boolean loadKit(String name) {
      this.map2.clear();

      try {
         File file = Manager.getFile(name + ".kit");
         if (!file.exists()) {
            return false;
         }

         BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8));

         String line;
         while ((line = reader.readLine()) != null) {
            String[] parts = line.split(":");
            if (parts.length >= 3) {
               int slot = Integer.parseInt(parts[0]);
               if (slot != 40) {
                  String idStr = parts[1] + ":" + parts[2];
                  this.map2.put(slot, (Item)BuiltInRegistries.ITEM.getValue(Identifier.parse(idStr)));
               }
            }
         }

         reader.close();
         return true;
      } catch (Exception e) {
         return false;
      }
   }

   private void sendContainerInput(int syncId, int slotId, int button, ContainerInput type) {
      mc.gameMode.handleContainerInput(syncId, slotId, button, type, mc.player);
      if (slotId >= 0 && slotId < 27) {
         this.list3.add(new AntiRegear.Pulse(slotId));
      }
   }

   @EventListener
   public void onRender3D(Render3DEvent event) {
      this.vector3f = null;
      if (this.silentScreenActive && this.silentDisplay.getValue() && mc.player != null) {
         if (mc.player.containerMenu instanceof ShulkerBoxMenu) {
            BlockPos renderPos = this.pos3 != null ? this.pos3 : this.pos2;
            if (renderPos != null) {
               Vec3 worldCenter = renderPos.getCenter().add(0.0, this.height.getValue(), 0.0);
               this.vector3f = ProjectionUtils.project(worldCenter);
            }
         }
      }
   }

   @EventListener
   public void onRender2D(Render2DEvent event) {
      if (this.silentScreenActive) {
         if (this.vector3f != null && this.silentDisplay.getValue()) {
            if (mc.player != null) {
               if (mc.player.containerMenu instanceof ShulkerBoxMenu handler) {
                  GuiGraphicsExtractor context = event.drawContext;
                  Matrix3x2fStack matrices = context.pose();
                  float screenX = this.vector3f.x;
                  float screenY = this.vector3f.y;
                  if (!(screenX < -200.0F)
                     && !(screenX > mc.getWindow().getGuiScaledWidth() + 200)
                     && !(screenY < -200.0F)
                     && !(screenY > mc.getWindow().getGuiScaledHeight() + 200)) {
                     int gridWidth = 162;
                     int gridHeight = 54;
                     int padding = 6;
                     float totalWidth = gridWidth + padding * 2;
                     float totalHeight = gridHeight + padding * 2;
                     float currentScale = (float)this.sliderSetting.getValue();
                     matrices.pushMatrix();
                     matrices.translate(screenX, screenY);
                     matrices.scale(currentScale, currentScale);
                     int startX = (int)(-totalWidth / 2.0F);
                     int startY = (int)(-totalHeight / 2.0F);
                     int endX = (int)(startX + totalWidth);
                     int endY = (int)(startY + totalHeight);
                     int bgColor = new Color(20, 20, 20, 160).getRGB();
                     int borderColor = new Color(100, 100, 100, 200).getRGB();
                     context.fill(startX, startY, endX, endY, bgColor);
                     context.outline(startX, startY, (int)totalWidth, (int)totalHeight, borderColor);

                     for (int i = 0; i < 27; i++) {
                        ItemStack stack = handler.getSlot(i).getItem();
                        int row = i / 9;
                        int col = i % 9;
                        int slotX = startX + padding + col * 18;
                        int slotY = startY + padding + row * 18;
                        if (!stack.isEmpty()) {
                           context.item(stack, slotX, slotY);
                           context.itemDecorations(mc.font, stack, slotX, slotY);
                        }

                        this.renderSlotPulse(matrices, slotX + 9, slotY + 9, i);
                     }

                     matrices.popMatrix();
                     this.list3.removeIf(p -> p.timer.getMs() > p.maxTime);
                  }
               }
            }
         }
      }
   }

   private void renderSlotPulse(Matrix3x2fc ms, float centerX, float centerY, int slotId) {
      for (AntiRegear.Pulse p : this.list3) {
         if (p.slotId == slotId) {
            float progress = Math.min(1.0F, (float)p.timer.getMs() / (float)p.maxTime);
            float radius = progress * 10.0F;
            int maxAlpha = 80;
            int alpha = (int)((1.0F - progress) * maxAlpha);
            if (alpha > 0) {
               Color pulseColor = new Color(255, 255, 255, alpha);
               Render2DUtil.drawCircle(ms, centerX, centerY, radius, pulseColor, 12);
            }
         }
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "AntiRegear";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.antiMode == setting) {
         return "antiMode";
      } else if (this.actionPriority == setting) {
         return "actionPriority";
      } else if (this.kitName == setting) {
         return "kitName";
      } else if (this.range == setting) {
         return "range";
      } else if (this.interactRange == setting) {
         return "interactRange";
      } else if (this.safeTime == setting) {
         return "safeTime";
      } else if (this.friendRange == setting) {
         return "friendRange";
      } else if (this.checkEnemy == setting) {
         return "checkEnemy";
      } else if (this.enemyRange == setting) {
         return "enemyRange";
      } else if (this.mineSync == setting) {
         return "mineSync";
      } else if (this.closeDelay == setting) {
         return "closeDelay";
      } else if (this.weaponCoin == setting) {
         return "weaponCoin";
      } else if (this.armorCoin == setting) {
         return "armorCoin";
      } else if (this.potCoin == setting) {
         return "potCoin";
      } else if (this.itemCoin == setting) {
         return "itemCoin";
      } else if (this.stealThreshold == setting) {
         return "stealThreshold";
      } else if (this.regearArmor == setting) {
         return "regearArmor";
      } else if (this.returnExtras == setting) {
         return "returnExtras";
      } else if (this.mineAfter == setting) {
         return "mineAfter";
      } else if (this.continuous == setting) {
         return "continuous";
      } else if (this.rotate == setting) {
         return "rotate";
      } else if (this.eatingPause == setting) {
         return "eatingPause";
      } else if (this.yawStep == setting) {
         return "yawStep";
      } else if (this.whenElytra == setting) {
         return "whenElytra";
      } else if (this.steps == setting) {
         return "steps";
      } else if (this.checkFov == setting) {
         return "checkFov";
      } else if (this.fov == setting) {
         return "fov";
      } else if (this.priority == setting) {
         return "priority";
      } else if (this.silentDisplay == setting) {
         return "silentDisplay";
      } else if (this.height == setting) {
         return "height";
      } else if (this.sliderSetting == setting) {
         return "scale";
      } else if (this.friendSync == setting) {
         return "friendSync";
      } else {
         return this.syncServer == setting ? "syncServer" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum ActionPriority {
      MineAndSteal,
      Crystal;
   }

   public enum AntiMode {
      Stealer,
      Throw,
      Smart;
   }

   private static class Pulse {
      public final int slotId;
      public final Timer timer;
      public final long maxTime;

      public Pulse(int slotId) {
         this.slotId = slotId;
         this.timer = new Timer();
         this.timer.reset();
         this.maxTime = 400L;
      }
   }
}

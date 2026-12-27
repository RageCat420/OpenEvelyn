package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.Render2DEvent;
import Evelyn.client.api.events.impl.Render3DEvent;
import Evelyn.client.api.events.impl.RotationEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.ContainerContents;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.InventoryView;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.api.utils.render.ProjectionUtils;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.api.utils.world.BlockPosX;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.core.Manager;
import Evelyn.client.core.impl.BreakManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.movement.ElytraFlight;
import Evelyn.client.mod.modules.impl.player.AutoArmor;
import Evelyn.client.mod.modules.impl.player.SpeedMine;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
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
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix3x2fc;
import org.joml.Vector3f;

public class AutoRegear extends Module {
   public static AutoRegear INSTANCE;
   public final StringSetting kitName = this.add(new StringSetting("KitName", "default"));
   public final BooleanSetting rotate = this.add(new BooleanSetting("Rotate", true));
   private final SliderSetting rotateSpeed = this.add(
      new SliderSetting(
         "RotateSpeed",
         0.7,
         0.1,
         1.0,
         0.01,
         () -> this.rotate.getValue()
      )
   );
   private final SliderSetting rotatePriority = this.add(
      new SliderSetting(
         "RotatePriority",
         100.0,
         1.0,
         100.0,
         1.0,
         () -> this.rotate.getValue()
      )
   );
   public final EnumSetting<AutoRegear.PlaceType> placeType = this.add(new EnumSetting<>("PlaceType", AutoRegear.PlaceType.Random));
   private final SliderSetting placeTryCount = this.add(
      new SliderSetting(
         "TryCount", 5, 1, 20, () -> this.placeType.getValue() == AutoRegear.PlaceType.Burrow || this.placeType.getValue() == AutoRegear.PlaceType.Tower
      )
   );
   private final SliderSetting smartX = this.add(
      new SliderSetting(
         "SmartXZ",
         3.0,
         0.0,
         10.0,
         0.1,
         () -> this.placeType.getValue() == AutoRegear.PlaceType.Burrow
      )
   );
   private final SliderSetting smartUp = this.add(
      new SliderSetting(
         "SmartUp",
         3.0,
         0.0,
         10.0,
         0.1,
         () -> this.placeType.getValue() == AutoRegear.PlaceType.Burrow
      )
   );
   private final SliderSetting smartDown = this.add(
      new SliderSetting(
         "SmartDown",
         3.0,
         0.0,
         10.0,
         0.1,
         () -> this.placeType.getValue() == AutoRegear.PlaceType.Burrow
      )
   );
   private final SliderSetting smartDistance = this.add(
      new SliderSetting(
         "SmartDistance",
         2.0,
         0.0,
         10.0,
         0.1,
         () -> this.placeType.getValue() == AutoRegear.PlaceType.Burrow
      )
   );
   private final SliderSetting regearDelay = this.add(
      new SliderSetting(
         "RegearDelay",
         50.0,
         0.0,
         1000.0,
         1.0
      )
   );
   private final SliderSetting perAction = this.add(
      new SliderSetting(
         "PerAction",
         1.0,
         1.0,
         10.0,
         1.0
      )
   );
   private final SliderSetting placeDelay = this.add(
      new SliderSetting(
         "PlaceDelay",
         200.0,
         0.0,
         500.0,
         10.0
      )
   );
   private final SliderSetting enderChestDelay = this.add(
      new SliderSetting(
         "EnderChestDelay",
         150.0,
         0.0,
         300.0,
         10.0
      )
   );
   private final SliderSetting openDelay = this.add(
      new SliderSetting(
         "OpenDelay",
         200.0,
         0.0,
         500.0,
         10.0
      )
   );
   private final BooleanSetting enderChest = this.add(new BooleanSetting("EnderChest", true));
   private final BooleanSetting autoContinue = this.add(new BooleanSetting("AutoContinue", true));
   private final BooleanSetting checkKitType = this.add(new BooleanSetting("SmartSearch", true));
   private final BooleanSetting autoDisable = this.add(new BooleanSetting("AutoDisable", true));
   private final SliderSetting disableTime = this.add(new SliderSetting("DisableTime", 500, 0, 1000));
   private final BooleanSetting place = this.add(new BooleanSetting("Place", true));
   private final BooleanSetting inventory = this.add(new BooleanSetting("InventorySwap", true));
   private final BooleanSetting open = this.add(new BooleanSetting("Open", true));
   private final SliderSetting range = this.add(
      new SliderSetting(
         "MaxRange",
         4.0,
         0.0,
         6.0,
         0.1
      )
   );
   private final BooleanSetting booleanSetting = this.add(new BooleanSetting("Mine", true));
   private final BooleanSetting take = this.add(new BooleanSetting("Take", true));
   private final BooleanSetting regearArmor = this.add(new BooleanSetting("RegearArmor", true));
   private final BooleanSetting returnExtras = this.add(new BooleanSetting("ReturnExtras", true));
   private final BindSetting placeKey = this.add(new BindSetting("PlaceKey", -1));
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
   private final SliderSetting armorCoin = this.add(
      new SliderSetting(
         "ArmorCoin",
         1000.0,
         1.0,
         5000.0,
         1.0,
         () -> this.checkKitType.getValue()
      )
   );
   private final SliderSetting weaponCoin = this.add(
      new SliderSetting(
         "WeaponCoin",
         1000.0,
         1.0,
         5000.0,
         1.0,
         () -> this.checkKitType.getValue()
      )
   );
   private final SliderSetting regearItemCoin = this.add(
      new SliderSetting(
         "RegearItemCoin",
         1.0,
         1.0,
         5000.0,
         1.0,
         () -> this.checkKitType.getValue()
      )
   );
   private final BooleanSetting xCarryRegear = this.add(new BooleanSetting("XCarryRegear", false));
   private final Timer timer2 = new Timer();
   public final Timer timeoutTimer = new Timer();
   private final Timer timer3 = new Timer();
   private final Timer timer4 = new Timer();
   private final Timer timer5 = new Timer();
   public BlockPos placePos = null;
   private BlockPos pos2;
   private boolean shulkerScreenOpen = false;
   private boolean placeKeyPressed = false;
   private boolean timedOut = false;
   private boolean enderChestMode = false;
   private boolean armorRegearDone = false;
   private boolean xCarryHandled = false;
   private int placeAttempts = 0;
   private final Map<Integer, Item> map = new HashMap<>();
   private Vector3f vector3f = null;
   private final List<AutoRegear.Pulse> list2 = new ArrayList<>();
   private final List<Runnable> list3 = new ArrayList<>();
   private int actionIndex = 0;
   public boolean silentScreenActive = false;

   public AutoRegear() {
      super("AutoRegear", Module.Category.Combat);
      this.setChinese("自动补给");
      INSTANCE = this;
   }

   private boolean isAutoElytraActive() {
      return ElytraFlight.INSTANCE != null
         && ElytraFlight.INSTANCE.isOn()
         && AutoArmor.INSTANCE != null
         && AutoArmor.INSTANCE.isOn()
         && AutoArmor.INSTANCE.autoElytra.getValue();
   }

   private Map<Integer, Item> buildEffectiveKit() {
      Map<Integer, Item> effective = new HashMap<>(this.map);
      if (!this.isAutoElytraActive()) {
         return effective;
      }

      Item chestItem = effective.getOrDefault(38, Items.AIR);
      if (chestItem != Items.ELYTRA && chestItem != Items.ELYTRA) {
         int elytraSlot = -1;

         for (Entry<Integer, Item> entry : effective.entrySet()) {
            if (entry.getKey() < 36 && entry.getValue() == Items.ELYTRA) {
               elytraSlot = entry.getKey();
               break;
            }
         }

         if (elytraSlot != -1) {
            effective.put(38, Items.ELYTRA);
            effective.put(elytraSlot, chestItem);
         } else if (chestItem != Items.AIR) {
            effective.put(38, Items.ELYTRA);

            for (int i = 0; i < 36; i++) {
               if (!effective.containsKey(i)) {
                  effective.put(i, chestItem);
                  break;
               }
            }
         }

         return effective;
      } else {
         return effective;
      }
   }

   private boolean isArmorItem(Item item) {
      return item == Items.NETHERITE_HELMET
         || item == Items.NETHERITE_CHESTPLATE
         || item == Items.NETHERITE_LEGGINGS
         || item == Items.NETHERITE_BOOTS
         || item == Items.DIAMOND_HELMET
         || item == Items.DIAMOND_CHESTPLATE
         || item == Items.DIAMOND_LEGGINGS
         || item == Items.DIAMOND_BOOTS
         || item == Items.IRON_HELMET
         || item == Items.IRON_CHESTPLATE
         || item == Items.IRON_LEGGINGS
         || item == Items.IRON_BOOTS
         || item == Items.GOLDEN_HELMET
         || item == Items.GOLDEN_CHESTPLATE
         || item == Items.GOLDEN_LEGGINGS
         || item == Items.GOLDEN_BOOTS
         || item == Items.CHAINMAIL_HELMET
         || item == Items.CHAINMAIL_CHESTPLATE
         || item == Items.CHAINMAIL_LEGGINGS
         || item == Items.CHAINMAIL_BOOTS
         || item == Items.LEATHER_HELMET
         || item == Items.LEATHER_CHESTPLATE
         || item == Items.LEATHER_LEGGINGS
         || item == Items.LEATHER_BOOTS
         || item == Items.TURTLE_HELMET
         || item == Items.ELYTRA;
   }

   private boolean isWeaponItem(Item item) {
      return item == Items.NETHERITE_SWORD
         || item == Items.DIAMOND_SWORD
         || item == Items.IRON_SWORD
         || item == Items.GOLDEN_SWORD
         || item == Items.STONE_SWORD
         || item == Items.WOODEN_SWORD
         || item == Items.NETHERITE_PICKAXE
         || item == Items.DIAMOND_PICKAXE
         || item == Items.IRON_PICKAXE
         || item == Items.GOLDEN_PICKAXE
         || item == Items.STONE_PICKAXE
         || item == Items.WOODEN_PICKAXE;
   }

   private int getItemCoinValue(Item item) {
      if (this.isArmorItem(item)) {
         return this.armorCoin.getValueInt();
      } else {
         return this.isWeaponItem(item) ? this.weaponCoin.getValueInt() : this.regearItemCoin.getValueInt();
      }
   }

   private boolean isCompatibleItem(Item item1, Item item2) {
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

   public boolean hasActiveShulkerScreen() {
      return mc.player == null ? false : mc.player.containerMenu instanceof ShulkerBoxMenu;
   }

   public boolean isWorking() {
      return this.isOn()
         && (this.hasActiveShulkerScreen() || this.silentScreenActive || this.enderChestMode || this.shulkerScreenOpen || this.placeKeyPressed || !this.timer2.passed(2000L) || !this.timer3.passed(2000L));
   }

   @EventListener
   public void onRotate(RotationEvent event) {
      if (this.rotate.getValue()) {
         BlockPos targetPos = null;
         if (this.pos2 != null) {
            targetPos = this.pos2;
         } else if (this.placePos != null) {
            targetPos = this.placePos;
         }

         if (targetPos != null && this.isWorking()) {
            event.setTarget(targetPos.getCenter(), this.rotateSpeed.getValueFloat(), this.rotatePriority.getValueFloat());
         }
      }
   }

   private void closeSilentScreen() {
      if (mc.player != null) {
         mc.player.closeContainer();
      }

      this.silentScreenActive = false;
   }

   private BlockPos findNearbyShulker() {
      for (BlockPos pos : BlockUtil.getSphere((float)this.range.getValue())) {
         if (mc.level.getBlockState(pos).getBlock() instanceof ShulkerBoxBlock && (mc.level.isEmptyBlock(pos.above()) || BlockUtil.canReplace(pos.above()))) {
            return pos;
         }
      }

      return null;
   }

   private BlockPos findNearbyEnderChest() {
      for (BlockPos pos : BlockUtil.getSphere((float)this.range.getValue())) {
         if (mc.level.getBlockState(pos).getBlock() == Blocks.ENDER_CHEST && (mc.level.isEmptyBlock(pos.above()) || BlockUtil.canReplace(pos.above()))) {
            return pos;
         }
      }

      return null;
   }

   @Override
   public void onEnable() {
      this.shulkerScreenOpen = false;
      this.pos2 = null;
      this.timeoutTimer.reset();
      this.timer2.reset();
      this.timer3.reset();
      this.timer4.reset();
      this.timer5.reset();
      this.placePos = null;
      this.timedOut = false;
      this.enderChestMode = false;
      this.armorRegearDone = false;
      this.xCarryHandled = false;
      this.list3.clear();
      this.actionIndex = 0;
      this.list2.clear();
      this.vector3f = null;
      this.silentScreenActive = false;
      this.placeAttempts = 0;
      if (!this.loadKit(this.kitName.getValue()) && this.take.getValue()) {
         this.disable();
      } else if (!this.xCarryRegear.getValue() || !this.hasShulkerInCraftSlots()) {
         if (!nullCheck()) {
            BlockPos nearbyShulker = this.findNearbyShulker();
            if (nearbyShulker != null) {
               this.placePos = nearbyShulker;
            } else if (this.place.getValue()) {
               this.tryOpenOrPlaceShulker();
            }
         }
      }
   }

   @Override
   public void onDisable() {
      if (this.booleanSetting.getValue()) {
         BlockPos targetPos = this.pos2 != null ? this.pos2 : this.placePos;
         if (targetPos != null && mc.level.getBlockState(targetPos).getBlock() instanceof ShulkerBoxBlock) {
            if (SpeedMine.INSTANCE != null && !SpeedMine.INSTANCE.isOn()) {
               SpeedMine.INSTANCE.enable();
            }

            if (SpeedMine.INSTANCE != null) {
               SpeedMine.INSTANCE.mine(targetPos);
            }
         }
      }

      this.shulkerScreenOpen = false;
      this.pos2 = null;
      this.enderChestMode = false;
      this.armorRegearDone = false;
      this.xCarryHandled = false;
      this.list3.clear();
      this.actionIndex = 0;
      this.list2.clear();
      this.vector3f = null;
      this.placeAttempts = 0;
      if (this.silentScreenActive && mc.player != null) {
         mc.player.closeContainer();
      }

      this.silentScreenActive = false;
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.placeKey.isPressed() && mc.screen == null && !this.silentScreenActive) {
         if (!this.placeKeyPressed) {
            this.shulkerScreenOpen = false;
            this.pos2 = null;
            this.timeoutTimer.reset();
            this.timer2.reset();
            this.timer3.reset();
            this.timer4.reset();
            this.timer5.reset();
            this.enderChestMode = false;
            this.armorRegearDone = false;
            this.xCarryHandled = false;
            this.list3.clear();
            this.actionIndex = 0;
            this.placeAttempts = 0;
            this.tryOpenOrPlaceShulker();
         }

         this.placeKeyPressed = true;
      } else {
         this.placeKeyPressed = false;
      }

      if (this.xCarryRegear.getValue() && !this.xCarryHandled) {
         if (this.handleXCarryMove()) {
            return;
         }

         this.xCarryHandled = true;
         if (!nullCheck()) {
            BlockPos nearbyShulker = this.findNearbyShulker();
            if (nearbyShulker != null) {
               this.placePos = nearbyShulker;
            } else if (this.place.getValue()) {
               this.tryOpenOrPlaceShulker();
            }
         }
      }

      if (this.enderChestMode) {
         if (mc.player.containerMenu instanceof ChestMenu container) {
            if (this.findBestShulker() != -1) {
               mc.player.closeContainer();
               this.enderChestMode = false;
               this.pos2 = null;
               this.timer2.reset();
               if (!this.autoContinue.getValue()) {
                  this.disable();
               }

               return;
            }

            if (this.timer2.passed(this.enderChestDelay.getValueInt())) {
               int bestSlot = -1;
               if (this.checkKitType.getValue()) {
                  Map<Integer, Item> effectiveKit = this.buildEffectiveKit();
                  List<Item> missingItems = this.findMissingKitItems(effectiveKit);
                  int maxScore = -1;

                  for (int i = 0; i < container.getContainer().getContainerSize(); i++) {
                     ItemStack stack = container.getSlot(i).getItem();
                     if (this.isShulkerBoxStack(stack)) {
                        int score = this.scoreShulkerContents(stack, missingItems);
                        if (score > maxScore) {
                           maxScore = score;
                           bestSlot = i;
                        }
                     }
                  }
               } else {
                  for (int i = 0; i < container.getContainer().getContainerSize(); i++) {
                     if (this.isShulkerBoxStack(container.getSlot(i).getItem())) {
                        bestSlot = i;
                        break;
                     }
                  }
               }

               if (bestSlot != -1) {
                  boolean hasSpace = false;

                  for (int i = 0; i < 36; i++) {
                     if (mc.player.getInventory().getItem(i).isEmpty()) {
                        hasSpace = true;
                        break;
                     }
                  }

                  if (!hasSpace) {
                     mc.player.closeContainer();
                     this.pos2 = null;
                     this.disable();
                     return;
                  }

                  mc.gameMode.handleContainerInput(container.containerId, bestSlot, 0, ContainerInput.QUICK_MOVE, mc.player);
                  this.timer2.reset();
               } else {
                  mc.player.closeContainer();
                  this.pos2 = null;
                  this.disable();
               }
            }

            return;
         }

         this.enderChestMode = false;
         this.pos2 = null;
      }

      if (this.hasActiveShulkerScreen()) {
         ShulkerBoxMenu shulker = (ShulkerBoxMenu)mc.player.containerMenu;
         this.shulkerScreenOpen = true;
         this.pos2 = this.pos2 == null ? this.placePos : this.pos2;
         if (this.silentDisplay.getValue()) {
            this.silentScreenActive = true;
         }

         if (this.take.getValue()) {
            Map<Integer, Item> effectiveKit = this.buildEffectiveKit();
            if (!this.timer4.passed((long)this.regearDelay.getValue())) {
               return;
            }

            if (this.regearArmor.getValue() && !this.armorRegearDone) {
               this.processArmorRegear(shulker, effectiveKit);
               return;
            }

            int actionsThisCycle = 0;

            boolean totalActed;
            for (totalActed = false; actionsThisCycle < this.perAction.getValueInt(); totalActed = true) {
               boolean actedThisStep = false;
               if (this.returnExtras.getValue() && !actedThisStep) {
                  actedThisStep = this.returnExtraItems(shulker, effectiveKit);
               }

               if (!actedThisStep) {
                  actedThisStep = this.takeDesiredItem(shulker, effectiveKit);
               }

               if (!actedThisStep) {
                  actedThisStep = this.refillOrFillSlot(shulker, effectiveKit);
               }

               if (!actedThisStep) {
                  break;
               }

               actionsThisCycle++;
            }

            if (totalActed) {
               this.timeoutTimer.reset();
               this.timer4.reset();
            } else if (this.autoDisable.getValue() && this.timeoutTimer.passed(this.disableTime.getValueInt())) {
               this.timedOut = true;
               if (this.silentScreenActive) {
                  this.closeSilentScreen();
               } else {
                  mc.player.closeContainer();
               }

               this.disable();
            }
         }
      } else if (this.shulkerScreenOpen) {
         this.shulkerScreenOpen = false;
         this.silentScreenActive = false;
         this.armorRegearDone = false;
         this.list3.clear();
         this.actionIndex = 0;
         if (this.booleanSetting.getValue() && this.pos2 != null && mc.level.getBlockState(this.pos2).getBlock() instanceof ShulkerBoxBlock && SpeedMine.INSTANCE != null) {
            SpeedMine.INSTANCE.mine(this.pos2);
         }

         if (this.autoDisable.getValue()) {
            this.disable();
         }
      } else {
         boolean foundExisting = false;
         if (this.open.getValue() && !this.enderChestMode && this.timer3.passed(this.openDelay.getValueInt())) {
            foundExisting = this.tryOpenNearbyContainer();
            if (foundExisting) {
               this.timer3.reset();
            }
         }

         if (!foundExisting && this.place.getValue()) {
            this.tryOpenOrPlaceShulker();
         }
      }
   }

   private boolean hasShulkerInCraftSlots() {
      if (mc.player == null) {
         return false;
      }

      for (int craftSlot = 1; craftSlot <= 4; craftSlot++) {
         ItemStack stack = mc.player.inventoryMenu.getSlot(craftSlot).getItem();
         if (this.isShulkerBoxStack(stack)) {
            return true;
         }
      }

      return false;
   }

   private boolean handleXCarryMove() {
      if (mc.player == null) {
         return false;
      }

      if (!this.timer5.passed((long)this.regearDelay.getValue())) {
         return true;
      }

      for (int craftSlot = 1; craftSlot <= 4; craftSlot++) {
         ItemStack craftStack = mc.player.inventoryMenu.getSlot(craftSlot).getItem();
         if (this.isShulkerBoxStack(craftStack)) {
            int emptySlot = this.findEmptyInventorySlot();
            if (emptySlot == -1) {
               this.xCarryHandled = true;
               return false;
            }

            int syncId = mc.player.inventoryMenu.containerId;
            mc.gameMode.handleContainerInput(syncId, craftSlot, 0, ContainerInput.PICKUP, mc.player);
            mc.gameMode.handleContainerInput(syncId, emptySlot, 0, ContainerInput.PICKUP, mc.player);
            if (!mc.player.inventoryMenu.getCarried().isEmpty()) {
               mc.gameMode.handleContainerInput(syncId, craftSlot, 0, ContainerInput.PICKUP, mc.player);
            }

            this.timer5.reset();
            return true;
         }
      }

      return false;
   }

   private int findEmptyInventorySlot() {
      if (mc.player == null) {
         return -1;
      }

      for (int slot = 9; slot <= 44; slot++) {
         if (mc.player.inventoryMenu.getSlot(slot).getItem().isEmpty()) {
            return slot;
         }
      }

      return -1;
   }

   private void processArmorRegear(ShulkerBoxMenu shulker, Map<Integer, Item> kit) {
      if (this.list3.isEmpty() && this.actionIndex == 0) {
         this.buildArmorSwapActions(shulker, kit);
         if (this.list3.isEmpty()) {
            this.armorRegearDone = true;
            return;
         }
      }

      if (this.actionIndex >= this.list3.size()) {
         this.armorRegearDone = true;
         this.list3.clear();
         this.actionIndex = 0;
         this.timeoutTimer.reset();
      } else {
         for (int actionsThisCycle = 0; actionsThisCycle < this.perAction.getValueInt() && this.actionIndex < this.list3.size(); actionsThisCycle++) {
            this.list3.get(this.actionIndex).run();
            this.actionIndex++;
         }

         this.timer4.reset();
         this.timeoutTimer.reset();
      }
   }

   private boolean isPosBeingMined(BlockPos pos) {
      if (SpeedMine.INSTANCE != null && SpeedMine.INSTANCE.isOn() && pos.equals(SpeedMine.getBreakPos())) {
         return true;
      }

      if (FlowerClient.BREAK != null) {
         for (BreakManager.BreakData data : FlowerClient.BREAK.breakMap.values()) {
            if (data != null && pos.equals(data.pos)) {
               return true;
            }
         }

         for (BreakManager.BreakData data : FlowerClient.BREAK.doubleMap.values()) {
            if (data != null && pos.equals(data.pos)) {
               return true;
            }
         }
      }

      return false;
   }

   private void buildArmorSwapActions(ShulkerBoxMenu shulker, Map<Integer, Item> kit) {
      this.list3.clear();

      for (int i = 36; i < 40; i++) {
         if (kit.containsKey(i)) {
            Item desired = kit.get(i);
            if (desired != Items.AIR) {
               ItemStack current = mc.player.getInventory().getItem(i);
               if (current.getItem() != desired
                  && (i != 38 || desired != Items.ELYTRA || current.getItem() != Items.ELYTRA || !InventoryView.isFlyEnabled(current))) {
                  int slotId = -1;

                  for (int j = 0; j < 27; j++) {
                     if (shulker.getSlot(j).getItem().getItem() == desired) {
                        slotId = j;
                        break;
                     }
                  }

                  if (slotId != -1) {
                     int finalSlotId = slotId;
                     int armorSlot = i;
                     int hotbar = mc.player.getInventory().getSelectedSlot();
                     this.list3.add(() -> this.sendContainerInput(shulker.containerId, finalSlotId, hotbar, ContainerInput.SWAP));
                     this.list3
                        .add(
                           () -> {
                              if (armorSlot == 40) {
                                 mc.getConnection().send(new ServerboundPlayerActionPacket(Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
                              } else {
                                 mc.getConnection()
                                    .send(
                                       new ServerboundUseItemPacket(
                                          InteractionHand.MAIN_HAND, 0, FlowerClient.ROTATION.getLastYaw(), FlowerClient.ROTATION.getLastPitch()
                                       )
                                    );
                              }
                           }
                        );
                     this.list3.add(() -> this.sendContainerInput(shulker.containerId, finalSlotId, hotbar, ContainerInput.SWAP));
                  }
               }
            }
         }
      }
   }

   private List<Item> findMissingKitItems(Map<Integer, Item> kit) {
      List<Item> missing = new ArrayList<>();

      for (Entry<Integer, Item> entry : kit.entrySet()) {
         int slot = entry.getKey();
         Item desired = entry.getValue();
         if (desired != Items.AIR && slot >= 0 && slot < mc.player.getInventory().getContainerSize()) {
            ItemStack currentStack = mc.player.getInventory().getItem(slot);
            boolean isMissing = false;
            if (!this.isCompatibleItem(currentStack.getItem(), desired)) {
               isMissing = true;
            } else if (currentStack.isStackable() && currentStack.getCount() < currentStack.getMaxStackSize()) {
               isMissing = true;
            }

            if (isMissing) {
               boolean alreadyListed = false;

               for (Item m : missing) {
                  if (this.isCompatibleItem(m, desired)) {
                     alreadyListed = true;
                     break;
                  }
               }

               if (!alreadyListed) {
                  missing.add(desired);
               }
            }
         }
      }

      return missing;
   }

   private int scoreShulkerContents(ItemStack shulkerStack, List<Item> missingItems) {
      int score = 0;

      for (ItemStack itemInBox : this.readShulkerContents(shulkerStack)) {
         if (!itemInBox.isEmpty()) {
            Item item = itemInBox.getItem();
            boolean isNeeded = false;

            for (Item missing : missingItems) {
               if (this.isCompatibleItem(missing, item)) {
                  isNeeded = true;
                  break;
               }
            }

            if (isNeeded) {
               score += this.getItemCoinValue(item);
            }
         }
      }

      return score;
   }

   public int findBestShulker() {
      if (!this.checkKitType.getValue()) {
         for (int i = 0; i < 36; i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (this.isShulkerBoxStack(stack)) {
               return i < 9 ? i + 36 : i;
            }
         }

         return -1;
      } else {
         Map<Integer, Item> effectiveKit = this.buildEffectiveKit();
         List<Item> missingItems = this.findMissingKitItems(effectiveKit);
         int bestSlot = -1;
         int maxScore = -1;

         for (int i = 0; i < 36; i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (this.isShulkerBoxStack(stack)) {
               int score = this.scoreShulkerContents(stack, missingItems);
               if (score > maxScore) {
                  maxScore = score;
                  bestSlot = i < 9 ? i + 36 : i;
               }
            }
         }

         return bestSlot;
      }
   }

   public int findEnderChestItem() {
      for (int i = 0; i < 36; i++) {
         ItemStack stack = mc.player.getInventory().getItem(i);
         if (stack.getItem() == Items.ENDER_CHEST) {
            return i < 9 ? i + 36 : i;
         }
      }

      return -1;
   }

   private boolean isShulkerBoxStack(ItemStack stack) {
      return !stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof ShulkerBoxBlock;
   }

   private List<ItemStack> readShulkerContents(ItemStack itemStack) {
      return new ArrayList<>(Arrays.asList(ContainerContents.read(itemStack, 27, mc.player.registryAccess())));
   }

   @EventListener
   public void onRender3D(Render3DEvent event) {
      this.vector3f = null;
      if (this.silentDisplay.getValue() && this.shulkerScreenOpen && mc.player != null) {
         if (this.hasActiveShulkerScreen()) {
            BlockPos targetPos = this.pos2 != null ? this.pos2 : this.placePos;
            if (targetPos != null) {
               Vec3 worldCenter = targetPos.getCenter().add(0.0, this.height.getValue(), 0.0);
               this.vector3f = ProjectionUtils.project(worldCenter);
            }
         }
      }
   }

   @EventListener
   public void onRender2D(Render2DEvent event) {
      if (this.vector3f != null && this.silentDisplay.getValue() && this.shulkerScreenOpen) {
         if (this.hasActiveShulkerScreen()) {
            ShulkerBoxMenu handler = (ShulkerBoxMenu)mc.player.containerMenu;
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

                  this.drawSlotPulse(matrices, slotX + 9, slotY + 9, i);
               }

               matrices.popMatrix();
               this.list2.removeIf(p -> p.timer.getMs() > p.maxTime);
            }
         }
      }
   }

   private void drawSlotPulse(Matrix3x2fc ms, float centerX, float centerY, int slotId) {
      for (AutoRegear.Pulse p : this.list2) {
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

   private void sendContainerInput(int syncId, int slotId, int button, ContainerInput type) {
      mc.gameMode.handleContainerInput(syncId, slotId, button, type, mc.player);
      if (slotId >= 0 && slotId < 27) {
         this.list2.add(new AutoRegear.Pulse(slotId));
      }
   }

   private boolean loadKit(String name) {
      this.map.clear();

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
                  this.map.put(slot, (Item)BuiltInRegistries.ITEM.getValue(Identifier.parse(idStr)));
               }
            }
         }

         reader.close();
         return true;
      } catch (Exception e) {
         return false;
      }
   }

   private boolean returnExtraItems(ShulkerBoxMenu shulker, Map<Integer, Item> kit) {
      for (int playerSlot = 0; playerSlot < 36; playerSlot++) {
         int windowSlot = playerSlot < 9 ? 54 + playerSlot : 27 + (playerSlot - 9);
         ItemStack currentStack = shulker.getSlot(windowSlot).getItem();
         if (!currentStack.isEmpty()) {
            Item currentItem = currentStack.getItem();
            Item desiredItem = kit.getOrDefault(playerSlot, Items.AIR);
            if (!this.isCompatibleItem(currentItem, desiredItem)
               && !this.isItemNeededAtOtherSlot(currentItem, playerSlot, kit)
               && !(currentItem instanceof BlockItem blockItem && blockItem.getBlock() instanceof ShulkerBoxBlock)) {
               int emptyShulkerSlot = this.findEmptyShulkerSlot(shulker);
               if (emptyShulkerSlot != -1) {
                  this.sendContainerInput(shulker.containerId, windowSlot, 0, ContainerInput.QUICK_MOVE);
                  return true;
               }
            }
         }
      }

      return false;
   }

   private boolean takeDesiredItem(ShulkerBoxMenu shulker, Map<Integer, Item> kit) {
      for (int playerSlot = 0; playerSlot < 36; playerSlot++) {
         Item desiredItem = kit.getOrDefault(playerSlot, Items.AIR);
         if (desiredItem != Items.AIR) {
            int windowSlot = playerSlot < 9 ? 54 + playerSlot : 27 + (playerSlot - 9);
            ItemStack currentStack = shulker.getSlot(windowSlot).getItem();
            if (!this.isCompatibleItem(currentStack.getItem(), desiredItem)) {
               int sourcePlayerSlot = this.findSourcePlayerSlot(shulker, desiredItem, playerSlot, kit);
               if (sourcePlayerSlot != -1) {
                  int sourceWindowSlot = sourcePlayerSlot < 9 ? 54 + sourcePlayerSlot : 27 + (sourcePlayerSlot - 9);
                  this.sendContainerInput(shulker.containerId, windowSlot, 0, ContainerInput.PICKUP);
                  this.sendContainerInput(shulker.containerId, sourceWindowSlot, 0, ContainerInput.PICKUP);
                  this.sendContainerInput(shulker.containerId, windowSlot, 0, ContainerInput.PICKUP);
                  return true;
               }
            }
         }
      }

      return false;
   }

   private boolean refillOrFillSlot(ShulkerBoxMenu shulker, Map<Integer, Item> kit) {
      for (Entry<Integer, Item> entry : kit.entrySet()) {
         int playerSlot = entry.getKey();
         if (playerSlot < 36) {
            Item desired = entry.getValue();
            if (desired != Items.AIR) {
               int windowSlot = playerSlot < 9 ? 54 + playerSlot : 27 + (playerSlot - 9);
               ItemStack currentStack = shulker.getSlot(windowSlot).getItem();
               if (!currentStack.isEmpty()) {
                  if (this.isCompatibleItem(currentStack.getItem(), desired) && currentStack.getCount() < currentStack.getMaxStackSize()) {
                     int shulkerSlot = this.findMatchingShulkerSlot(shulker, currentStack);
                     if (shulkerSlot != -1) {
                        this.sendContainerInput(shulker.containerId, shulkerSlot, 0, ContainerInput.PICKUP);
                        this.sendContainerInput(shulker.containerId, windowSlot, 0, ContainerInput.PICKUP);
                        if (!shulker.getCarried().isEmpty()) {
                           this.sendContainerInput(shulker.containerId, shulkerSlot, 0, ContainerInput.PICKUP);
                        }

                        return true;
                     }
                  }
               } else {
                  int shulkerSlot = this.findBestShulkerSlotFor(shulker, desired);
                  if (shulkerSlot != -1) {
                     this.sendContainerInput(shulker.containerId, shulkerSlot, 0, ContainerInput.PICKUP);
                     this.sendContainerInput(shulker.containerId, windowSlot, 0, ContainerInput.PICKUP);
                     if (!shulker.getCarried().isEmpty()) {
                        this.sendContainerInput(shulker.containerId, shulkerSlot, 0, ContainerInput.PICKUP);
                     }

                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   private boolean isItemNeededAtOtherSlot(Item item, int currentSlot, Map<Integer, Item> kit) {
      for (Entry<Integer, Item> entry : kit.entrySet()) {
         int slotIndex = entry.getKey();
         if (slotIndex < 36 && slotIndex != currentSlot) {
            Item needed = entry.getValue();
            if (this.isCompatibleItem(needed, item)) {
               int windowSlot = slotIndex < 9 ? 54 + slotIndex : 27 + (slotIndex - 9);
               if (mc.player.containerMenu instanceof ShulkerBoxMenu shulker) {
                  ItemStack stackInSlot = shulker.getSlot(windowSlot).getItem();
                  if (!this.isCompatibleItem(stackInSlot.getItem(), needed)) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   private int findSourcePlayerSlot(ShulkerBoxMenu shulker, Item item, int ignoreSlot, Map<Integer, Item> kit) {
      for (int i = 0; i < 36; i++) {
         if (i != ignoreSlot) {
            int windowSlot = i < 9 ? 54 + i : 27 + (i - 9);
            ItemStack stack = shulker.getSlot(windowSlot).getItem();
            if (this.isCompatibleItem(stack.getItem(), item)) {
               Item neededAtSource = kit.getOrDefault(i, Items.AIR);
               if (!this.isCompatibleItem(neededAtSource, item)) {
                  return i;
               }
            }
         }
      }

      return -1;
   }

   private int findBestShulkerSlotFor(ShulkerBoxMenu shulker, Item desired) {
      int bestSlot = -1;
      int bestCount = -1;

      for (int i = 0; i < 27; i++) {
         ItemStack stack = shulker.getSlot(i).getItem();
         if (this.isCompatibleItem(stack.getItem(), desired) && stack.getCount() > bestCount) {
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

   private boolean canPlaceAt(BlockPos pos) {
      return mc.level.isEmptyBlock(pos) && mc.level.isEmptyBlock(pos.above());
   }

   private boolean tryOpenNearbyContainer() {
      if (this.placePos != null) {
         boolean isShulker = mc.level.getBlockState(this.placePos).getBlock() instanceof ShulkerBoxBlock;
         boolean isEChest = mc.level.getBlockState(this.placePos).getBlock() == Blocks.ENDER_CHEST;
         if ((isShulker || isEChest && this.enderChest.getValue() && this.enderChestMode)
            && (!(mc.level.getBlockState(this.placePos).getBlock() instanceof EnderChestBlock) || this.enderChestMode)
            && (mc.level.isEmptyBlock(this.placePos.above()) || BlockUtil.canReplace(this.placePos.above()))) {
            this.pos2 = this.placePos;
            BlockUtil.clickBlock(this.placePos, BlockUtil.getClickSide(this.placePos), false);
            return true;
         }
      }

      for (BlockPos pos : BlockUtil.getSphere((float)this.range.getValue())) {
         if (mc.level.getBlockState(pos).getBlock() instanceof ShulkerBoxBlock && (mc.level.isEmptyBlock(pos.above()) || BlockUtil.canReplace(pos.above()))) {
            this.pos2 = pos;
            this.placePos = pos;
            BlockUtil.clickBlock(pos, BlockUtil.getClickSide(pos), false);
            return true;
         }
      }

      return false;
   }

   private BlockPos findBestPlacePos() {
      BlockPos bestPos = null;
      double bestScore = -1000.0;

      for (BlockPos pos : BlockUtil.getSphere((float)this.range.getValue())) {
         if (mc.level.getBlockState(pos).canBeReplaced()
            && mc.level.getBlockState(pos.below()).isRedstoneConductor(mc.level, pos.below())
            && (mc.level.isEmptyBlock(pos.above()) || BlockUtil.canReplace(pos.above()))
            && mc.level.getEntities((Entity)null, new AABB(pos)).isEmpty()) {
            double dist = Mth.sqrt((float)mc.player.distanceToSqr(pos.getCenter()));
            if (!(dist < 1.0) && !this.isPosBeingMined(pos)) {
               int surroundCount = 0;
               if (!mc.level.getBlockState(pos.north()).canBeReplaced()) {
                  surroundCount++;
               }

               if (!mc.level.getBlockState(pos.south()).canBeReplaced()) {
                  surroundCount++;
               }

               if (!mc.level.getBlockState(pos.east()).canBeReplaced()) {
                  surroundCount++;
               }

               if (!mc.level.getBlockState(pos.west()).canBeReplaced()) {
                  surroundCount++;
               }

               double score = surroundCount * 0.5 - dist;
               if (bestPos == null || score > bestScore) {
                  bestScore = score;
                  bestPos = pos;
               }
            }
         }
      }

      return bestPos;
   }

   private void placeFromSlot(int targetSlot, int oldSlot, BlockPos targetPos) {
      if (this.inventory.getValue()) {
         InventoryUtil.inventorySwap(targetSlot, oldSlot);
         BlockUtil.clickBlock(targetPos.below(), Direction.UP, false);
         InventoryUtil.inventorySwap(targetSlot, oldSlot);
      } else {
         InventoryUtil.switchToSlot(targetSlot);
         BlockUtil.clickBlock(targetPos.below(), Direction.UP, false);
         InventoryUtil.switchToSlot(oldSlot);
      }

      if (AntiRegear.INSTANCE != null) {
         AntiRegear.INSTANCE.notifyPlace(targetPos);
      }
   }

   private void tryOpenOrPlaceShulker() {
      if (this.findNearbyShulker() == null) {
         if (this.placePos == null || !(mc.level.getBlockState(this.placePos).getBlock() instanceof ShulkerBoxBlock)) {
            if (this.timer2.passed(this.placeDelay.getValueInt())) {
               int shulkerSlot = this.findBestShulker();
               if (shulkerSlot == -1) {
                  if (this.enderChest.getValue()) {
                     BlockPos existingEChest = this.findNearbyEnderChest();
                     if (existingEChest != null) {
                        this.enderChestMode = true;
                        this.pos2 = existingEChest;
                        this.placePos = existingEChest;
                        BlockUtil.clickBlock(existingEChest, BlockUtil.getClickSide(existingEChest), false);
                        this.timer2.reset();
                        return;
                     }

                     int eChestSlot = this.findEnderChestItem();
                     if (eChestSlot != -1) {
                        this.placeEnderChest(eChestSlot);
                        return;
                     }
                  }
               } else {
                  int oldSlot = mc.player.getInventory().getSelectedSlot();
                  BlockPos playerFeet = EntityUtil.getPlayerPos(true);
                  AutoRegear.PlaceType effectiveType = this.placeType.getValue();
                  if (effectiveType != AutoRegear.PlaceType.Random && EntityUtil.isInsideBlock()) {
                     effectiveType = AutoRegear.PlaceType.Random;
                  }

                  switch (effectiveType) {
                     case Random:
                        this.placeShulkerRandom(shulkerSlot, oldSlot);
                        break;
                     case Burrow:
                        this.placeShulkerBurrow(shulkerSlot, oldSlot, playerFeet);
                        break;
                     case Tower:
                        this.placeShulkerTower(shulkerSlot, oldSlot, playerFeet);
                  }
               }
            }
         }
      }
   }

   private void placeEnderChest(int eChestSlot) {
      int oldSlot = mc.player.getInventory().getSelectedSlot();
      BlockPos bestPos = this.findBestPlacePos();
      if (bestPos != null) {
         this.enderChestMode = true;
         this.placeFromSlot(eChestSlot, oldSlot, bestPos);
         this.placePos = bestPos;
         this.timer2.reset();
      }
   }

   private void placeShulkerBurrow(int shulkerSlot, int oldSlot, BlockPos playerFeet) {
      if (mc.player.onGround() && mc.level.getBlockState(playerFeet).canBeReplaced() && !this.isPosBeingMined(playerFeet)) {
         this.placeAttempts++;
         if (this.placeAttempts > this.placeTryCount.getValueInt()) {
            this.disable();
         } else {
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 0.4199999868869781,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 0.7531999805212017,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 0.9999957640154541,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 1.1661092609382138,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
            this.placeFromSlot(shulkerSlot, oldSlot, playerFeet);
            List<BlockPos> list = new ArrayList<>();

            for (double x = mc.player.position().x() - this.smartX.getValue();
               x < mc.player.position().x() + this.smartX.getValue();
               x += 1.0
            ) {
               for (double z = mc.player.position().z() - this.smartX.getValue();
                  z < mc.player.position().z() + this.smartX.getValue();
                  z += 1.0
               ) {
                  for (double y = mc.player.position().y() - this.smartDown.getValue();
                     y < mc.player.position().y() + this.smartUp.getValue();
                     y += 1.0
                  ) {
                     list.add(new BlockPosX(x, y, z));
                  }
               }
            }

            double distance = 0.0;
            BlockPos bestSmartPos = null;

            for (BlockPos pos : list) {
               if (this.canPlaceAt(pos)
                  && !(
                     Mth.sqrt(
                           (float)mc.player
                              .distanceToSqr(
                                 pos.getCenter().add(0.0, -0.5, 0.0)
                              )
                        )
                        < this.smartDistance.getValue()
                  )
                  && (bestSmartPos == null || mc.player.distanceToSqr(pos.getCenter()) < distance)) {
                  bestSmartPos = pos;
                  distance = mc.player.distanceToSqr(pos.getCenter());
               }
            }

            if (bestSmartPos != null) {
               mc.getConnection()
                  .send(
                     new Pos(
                        bestSmartPos.getX() + 0.5,
                        bestSmartPos.getY(),
                        bestSmartPos.getZ() + 0.5,
                        false,
                        MovementPackets.horizontalCollision()
                     )
                  );
            } else {
               mc.getConnection()
                  .send(
                     new Pos(
                        mc.player.getX(),
                        mc.player.getY() + 2.3400880035762786,
                        mc.player.getZ(),
                        false,
                        MovementPackets.horizontalCollision()
                     )
                  );
            }

            this.placePos = playerFeet;
            this.timer2.reset();
         }
      }
   }

   private void placeShulkerTower(int shulkerSlot, int oldSlot, BlockPos playerFeet) {
      if (mc.player.onGround()
         && mc.level.getBlockState(playerFeet).canBeReplaced()
         && mc.level.getBlockState(playerFeet.above(2)).canBeReplaced()
         && !this.isPosBeingMined(playerFeet)) {
         this.placeAttempts++;
         if (this.placeAttempts > this.placeTryCount.getValueInt()) {
            this.disable();
         } else {
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 0.42,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 0.75,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 1.0,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 1.16,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
            mc.player.setPos(mc.player.getX(), mc.player.getY() + 1.0, mc.player.getZ());
            this.placeFromSlot(shulkerSlot, oldSlot, playerFeet);
            this.placePos = playerFeet;
            this.timer2.reset();
         }
      }
   }

   private void placeShulkerRandom(int shulkerSlot, int oldSlot) {
      BlockPos bestPos = this.findBestPlacePos();
      if (bestPos != null) {
         this.placeFromSlot(shulkerSlot, oldSlot, bestPos);
         this.placePos = bestPos;
         this.timer2.reset();
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "AutoRegear";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.kitName == setting) {
         return "kitName";
      } else if (this.rotate == setting) {
         return "rotate";
      } else if (this.rotateSpeed == setting) {
         return "rotateSpeed";
      } else if (this.rotatePriority == setting) {
         return "rotatePriority";
      } else if (this.placeType == setting) {
         return "placeType";
      } else if (this.placeTryCount == setting) {
         return "placeTryCount";
      } else if (this.smartX == setting) {
         return "smartX";
      } else if (this.smartUp == setting) {
         return "smartUp";
      } else if (this.smartDown == setting) {
         return "smartDown";
      } else if (this.smartDistance == setting) {
         return "smartDistance";
      } else if (this.regearDelay == setting) {
         return "regearDelay";
      } else if (this.perAction == setting) {
         return "perAction";
      } else if (this.placeDelay == setting) {
         return "placeDelay";
      } else if (this.enderChestDelay == setting) {
         return "enderChestDelay";
      } else if (this.openDelay == setting) {
         return "openDelay";
      } else if (this.enderChest == setting) {
         return "enderChest";
      } else if (this.autoContinue == setting) {
         return "autoContinue";
      } else if (this.checkKitType == setting) {
         return "checkKitType";
      } else if (this.autoDisable == setting) {
         return "autoDisable";
      } else if (this.disableTime == setting) {
         return "disableTime";
      } else if (this.place == setting) {
         return "place";
      } else if (this.inventory == setting) {
         return "inventory";
      } else if (this.open == setting) {
         return "open";
      } else if (this.range == setting) {
         return "range";
      } else if (this.booleanSetting == setting) {
         return "mine";
      } else if (this.take == setting) {
         return "take";
      } else if (this.regearArmor == setting) {
         return "regearArmor";
      } else if (this.returnExtras == setting) {
         return "returnExtras";
      } else if (this.placeKey == setting) {
         return "placeKey";
      } else if (this.silentDisplay == setting) {
         return "silentDisplay";
      } else if (this.height == setting) {
         return "height";
      } else if (this.sliderSetting == setting) {
         return "scale";
      } else if (this.armorCoin == setting) {
         return "armorCoin";
      } else if (this.weaponCoin == setting) {
         return "weaponCoin";
      } else if (this.regearItemCoin == setting) {
         return "regearItemCoin";
      } else {
         return this.xCarryRegear == setting ? "xCarryRegear" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum PlaceType {
      Random,
      Burrow,
      Tower;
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

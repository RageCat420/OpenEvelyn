package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.core.Manager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;

public class Sorter extends Module {
   public static Sorter INSTANCE;
   private final StringSetting kitName = this.add(new StringSetting("KitName", "default"));
   private final SliderSetting delay = this.add(new SliderSetting("Delay", 100, 0, 1000).setSuffix("ms"));
   private final SliderSetting safeRange = this.add(new SliderSetting("Range", 10, 0, 64).setSuffix("m"));
   private final BooleanSetting dropExtras = this.add(new BooleanSetting("DropExtras", false));
   private final BooleanSetting xCarry = this.add(new BooleanSetting("XCarry", false, () -> FlowerClient.MODULE != null).setParent());
   private final EnumSetting<Sorter.XCarryMode> xCarryMode = this.add(new EnumSetting<>("XCarryMode", Sorter.XCarryMode.NetheriteArmor, this.xCarry::isOpen));
   private final SliderSetting xCarryDelay = this.add(new SliderSetting("XCarryDelay", 50, 0, 500, this.xCarry::isOpen).setSuffix("ms"));
   private final SliderSetting armorKeepSets = this.add(new SliderSetting("ArmorKeepSets", 1, 0, 5, () -> this.xCarry.isOpen() && this.xCarryMode.is(Sorter.XCarryMode.NetheriteArmor)));
   private final SliderSetting crystalKeepStacks = this.add(new SliderSetting("CrystalKeepStacks", 1, 0, 10, () -> this.xCarry.isOpen() && this.xCarryMode.is(Sorter.XCarryMode.Crystal)));
   private final SliderSetting turtleKeepAmount = this.add(new SliderSetting("TurtleKeepAmount", 1, 0, 10, () -> this.xCarry.isOpen() && this.xCarryMode.is(Sorter.XCarryMode.TurtlePotion)));
   private final SliderSetting totemKeepAmount = this.add(new SliderSetting("TotemKeepAmount", 2, 0, 10, () -> this.xCarry.isOpen() && this.xCarryMode.is(Sorter.XCarryMode.Totem)));
   private final Timer timer = new Timer();
   private final Timer timer2 = new Timer();
   private final Map<Integer, Item> map = new HashMap<>();

   public Sorter() {
      super("Sorter", Module.Category.Player);
      this.setChinese("背包整理");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      if (mc.player != null) {
         this.loadKit(this.kitName.getValue());
      }
   }

   @Override
   public void onLogin() {
      this.loadKit(this.kitName.getValue());
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (mc.player != null && mc.level != null && mc.gameMode != null && !this.map.isEmpty()) {
         if (mc.player.containerMenu == mc.player.inventoryMenu && mc.player.inventoryMenu.getCarried().isEmpty()) {
            if (this.isSafeArea()) {
               if (FlowerClient.MODULE != null && this.xCarry.getValue() && this.timer2.passed(this.xCarryDelay.getValueInt()) && this.processXCarry()) {
                  this.timer2.reset();
               } else {
                  if (this.timer.passed(this.delay.getValueInt())) {
                     if (this.dropExtraItems()) {
                        this.timer.reset();
                     } else if (this.moveToDesiredSlot()) {
                        this.timer.reset();
                     }
                  }
               }
            }
         }
      }
   }

   private boolean processXCarry() {
      switch ((Sorter.XCarryMode)this.xCarryMode.getValue()) {
         case NetheriteArmor:
            return this.processNetheriteArmor();
         case Crystal:
            return this.processCrystalKeep(Items.END_CRYSTAL);
         case TurtlePotion:
            return this.processTurtlePotion();
         case Totem:
            return this.processTotem();
         default:
            return false;
      }
   }

   private boolean processNetheriteArmor() {
      Item[] targets = new Item[]{Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS};
      int targetSets = this.armorKeepSets.getValueInt();

      for (int i = 0; i < 4; i++) {
         int craftSlot = i + 1;
         Item target = targets[i];
         ItemStack craftStack = mc.player.inventoryMenu.getSlot(craftSlot).getItem();
         int count = this.countArmorItems(target);
         if (count < targetSets) {
            if (craftStack.getItem() == target) {
               this.quickMoveSlot(craftSlot);
               return true;
            }
         } else if (count > targetSets) {
            if (craftStack.isEmpty()) {
               int invSlot = this.findInventorySlot(target);
               if (invSlot != -1) {
                  this.moveSlotToSlot(invSlot, craftSlot);
                  return true;
               }
            } else if (craftStack.getItem() != target) {
               this.quickMoveSlot(craftSlot);
               return true;
            }
         } else if (!craftStack.isEmpty() && craftStack.getItem() != target) {
            this.quickMoveSlot(craftSlot);
            return true;
         }
      }

      return false;
   }

   private boolean processCrystalKeep(Item targetItem) {
      int total = this.countInventoryItems(targetItem);
      int targetCount = this.crystalKeepStacks.getValueInt() * 64;

      for (int i = 1; i <= 4; i++) {
         ItemStack craftStack = mc.player.inventoryMenu.getSlot(i).getItem();
         if (total < targetCount) {
            if (craftStack.is(targetItem)) {
               this.quickMoveSlot(i);
               return true;
            }
         } else if (total > targetCount) {
            if (!craftStack.isEmpty() && !craftStack.is(targetItem)) {
               this.quickMoveSlot(i);
               return true;
            }

            int invSlot = this.findBestStackSlot(targetItem, total, targetCount);
            if (invSlot != -1) {
               if (craftStack.isEmpty()) {
                  this.moveSlotToSlot(invSlot, i);
                  return true;
               }

               if (craftStack.getCount() < 64) {
                  this.swapSlots(invSlot, i);
                  return true;
               }
            }
         } else if (!craftStack.isEmpty() && !craftStack.is(targetItem)) {
            this.quickMoveSlot(i);
            return true;
         }
      }

      return false;
   }

   private boolean processTurtlePotion() {
      int count = this.countTurtlePotions();
      int targetCount = this.turtleKeepAmount.getValueInt();

      for (int i = 1; i <= 4; i++) {
         ItemStack craftStack = mc.player.inventoryMenu.getSlot(i).getItem();
         boolean isTurtle = this.isTurtlePotion(craftStack);
         if (count < targetCount) {
            if (isTurtle) {
               this.quickMoveSlot(i);
               return true;
            }
         } else if (count > targetCount) {
            if (craftStack.isEmpty()) {
               int invSlot = this.findTurtlePotionSlot();
               if (invSlot != -1) {
                  this.moveSlotToSlot(invSlot, i);
                  return true;
               }
            } else if (!isTurtle) {
               this.quickMoveSlot(i);
               return true;
            }
         } else if (!craftStack.isEmpty() && !isTurtle) {
            this.quickMoveSlot(i);
            return true;
         }
      }

      return false;
   }

   private boolean processTotem() {
      int count = this.countTotems();
      int targetCount = this.totemKeepAmount.getValueInt();

      for (int i = 1; i <= 4; i++) {
         ItemStack craftStack = mc.player.inventoryMenu.getSlot(i).getItem();
         boolean isTotem = craftStack.getItem() == Items.TOTEM_OF_UNDYING;
         if (count < targetCount) {
            if (isTotem) {
               this.quickMoveSlot(i);
               return true;
            }
         } else if (count > targetCount) {
            if (craftStack.isEmpty()) {
               int invSlot = this.findTotemSlot();
               if (invSlot != -1) {
                  this.moveSlotToSlot(invSlot, i);
                  return true;
               }
            } else if (!isTotem) {
               this.quickMoveSlot(i);
               return true;
            }
         } else if (!craftStack.isEmpty() && !isTotem) {
            this.quickMoveSlot(i);
            return true;
         }
      }

      return false;
   }

   private void quickMoveSlot(int slot) {
      mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, slot, 0, ContainerInput.QUICK_MOVE, mc.player);
   }

   private void moveSlotToSlot(int invSlot, int emptyCraftSlot) {
      int syncId = mc.player.inventoryMenu.containerId;
      mc.gameMode.handleContainerInput(syncId, invSlot, 0, ContainerInput.PICKUP, mc.player);
      mc.gameMode.handleContainerInput(syncId, emptyCraftSlot, 0, ContainerInput.PICKUP, mc.player);
   }

   private void swapSlots(int invSlot, int craftSlot) {
      int syncId = mc.player.inventoryMenu.containerId;
      mc.gameMode.handleContainerInput(syncId, invSlot, 0, ContainerInput.PICKUP, mc.player);
      mc.gameMode.handleContainerInput(syncId, craftSlot, 0, ContainerInput.PICKUP, mc.player);
      mc.gameMode.handleContainerInput(syncId, invSlot, 0, ContainerInput.PICKUP, mc.player);
   }

   private int countArmorItems(Item item) {
      int count = 0;

      for (int i = 5; i <= 44; i++) {
         if (mc.player.inventoryMenu.getSlot(i).getItem().getItem() == item) {
            count++;
         }
      }

      return count;
   }

   private int countInventoryItems(Item item) {
      int count = 0;

      for (int i = 9; i <= 44; i++) {
         ItemStack stack = mc.player.inventoryMenu.getSlot(i).getItem();
         if (stack.getItem() == item) {
            count += stack.getCount();
         }
      }

      return count;
   }

   private int countTurtlePotions() {
      int count = 0;

      for (int i = 9; i <= 44; i++) {
         if (this.isTurtlePotion(mc.player.inventoryMenu.getSlot(i).getItem())) {
            count++;
         }
      }

      return count;
   }

   private int countTotems() {
      int count = 0;

      for (int i = 9; i <= 45; i++) {
         if (mc.player.inventoryMenu.getSlot(i).getItem().getItem() == Items.TOTEM_OF_UNDYING) {
            count++;
         }
      }

      return count;
   }

   private int findInventorySlot(Item item) {
      for (int i = 9; i <= 44; i++) {
         if (mc.player.inventoryMenu.getSlot(i).getItem().getItem() == item) {
            return i;
         }
      }

      return -1;
   }

   private int findBestStackSlot(Item targetItem, int total, int targetCount) {
      int bestSlot = -1;
      int maxCount = -1;

      for (int i = 9; i <= 44; i++) {
         ItemStack stack = mc.player.inventoryMenu.getSlot(i).getItem();
         if (stack.getItem() == targetItem && total - stack.getCount() >= targetCount && stack.getCount() > maxCount) {
            maxCount = stack.getCount();
            bestSlot = i;
         }
      }

      return bestSlot;
   }

   private int findTurtlePotionSlot() {
      for (int i = 9; i <= 44; i++) {
         if (this.isTurtlePotion(mc.player.inventoryMenu.getSlot(i).getItem())) {
            return i;
         }
      }

      return -1;
   }

   private int findTotemSlot() {
      for (int i = 9; i <= 44; i++) {
         if (mc.player.inventoryMenu.getSlot(i).getItem().getItem() == Items.TOTEM_OF_UNDYING) {
            return i;
         }
      }

      return -1;
   }

   private boolean isTurtlePotion(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      }

      if (stack.getItem() == Items.POTION || stack.getItem() == Items.SPLASH_POTION || stack.getItem() == Items.LINGERING_POTION) {
         PotionContents potionContents = (PotionContents)stack.get(DataComponents.POTION_CONTENTS);
         if (potionContents != null && potionContents.potion().isPresent()) {
            String potionId = ((ResourceKey)((Holder)potionContents.potion().get()).unwrapKey().get()).identifier().toString();
            return potionId.contains("turtle_master");
         }
      }

      return false;
   }

   private boolean isSafeArea() {
      if (this.safeRange.getValue() <= 0.0) {
         return true;
      }

      double rangeSq = Math.pow(this.safeRange.getValue(), 2.0);

      for (Player player : mc.level.players()) {
         if (player != mc.player && !FlowerClient.FRIEND.isFriend(player) && mc.player.distanceToSqr(player.position()) < rangeSq) {
            return false;
         }
      }

      return true;
   }

   public static boolean canMerge(ItemStack stack1, ItemStack stack2) {
      if (stack1.isEmpty() || stack2.isEmpty()) {
         return false;
      } else if (!stack1.is(stack2.getItem())) {
         return false;
      } else {
         return !ItemStack.isSameItemSameComponents(stack1, stack2) ? false : stack1.isStackable() && stack1.getCount() < stack1.getMaxStackSize();
      }
   }

   private boolean isPiston(Item item) {
      return item == Items.PISTON || item == Items.STICKY_PISTON;
   }

   private boolean isLeatherChestplate(Item item) {
      return item == Items.LEATHER_CHESTPLATE;
   }

   private boolean isChainmailChestplate(Item item) {
      return item == Items.CHAINMAIL_CHESTPLATE;
   }

   private boolean isIronChestplate(Item item) {
      return item == Items.IRON_CHESTPLATE;
   }

   private boolean isGoldenChestplate(Item item) {
      return item == Items.GOLDEN_CHESTPLATE;
   }

   private boolean isDiamondChestplate(Item item) {
      return item == Items.DIAMOND_CHESTPLATE;
   }

   private boolean isNetheriteChestplate(Item item) {
      return item == Items.NETHERITE_CHESTPLATE;
   }

   private boolean isShulkerBox(Item item) {
      return BuiltInRegistries.ITEM.getKey(item).getPath().contains("shulker_box");
   }

   private boolean isChestplateOrElytra(Item item) {
      return item == Items.ELYTRA || this.isLeatherChestplate(item) || this.isChainmailChestplate(item) || this.isIronChestplate(item) || this.isGoldenChestplate(item) || this.isDiamondChestplate(item) || this.isNetheriteChestplate(item);
   }

   private boolean areItemsEquivalent(Item item1, Item item2) {
      if (item1 == item2) {
         return true;
      } else if (this.isPiston(item1) && this.isPiston(item2)) {
         return true;
      } else {
         return this.isChestplateOrElytra(item1) && this.isChestplateOrElytra(item2) ? true : this.isShulkerBox(item1) && this.isShulkerBox(item2);
      }
   }

   private boolean dropExtraItems() {
      if (!this.dropExtras.getValue()) {
         return false;
      }

      for (int slot = 0; slot < 36; slot++) {
         ItemStack stack = mc.player.getInventory().getItem(slot);
         if (!stack.isEmpty()) {
            Item currentItem = stack.getItem();
            Item desiredItem = this.map.getOrDefault(slot, Items.AIR);
            if (!this.areItemsEquivalent(currentItem, desiredItem) && !this.isNeededElsewhere(currentItem)) {
               this.dropSlot(slot);
               return true;
            }
         }
      }

      return false;
   }

   private boolean moveToDesiredSlot() {
      for (int i = 0; i < 36; i++) {
         if (this.map.containsKey(i)) {
            Item targetItem = this.map.get(i);
            ItemStack currentStack = mc.player.getInventory().getItem(i);
            if (!this.areItemsEquivalent(currentStack.getItem(), targetItem) && targetItem != Items.AIR) {
               int sourceSlot = this.findSourceSlot(targetItem, i);
               if (sourceSlot != -1) {
                  this.swapInventorySlots(i, sourceSlot);
                  return true;
               }
            }
         }
      }

      return false;
   }

   private boolean isNeededElsewhere(Item item) {
      for (Entry<Integer, Item> entry : this.map.entrySet()) {
         int slotIndex = entry.getKey();
         if (slotIndex < 36) {
            Item needed = entry.getValue();
            boolean isNeeded = this.areItemsEquivalent(needed, item);
            if (isNeeded) {
               ItemStack stackInSlot = mc.player.getInventory().getItem(slotIndex);
               boolean hasNeeded = this.areItemsEquivalent(stackInSlot.getItem(), needed);
               if (!hasNeeded) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   private int findSourceSlot(Item targetItem, int ignoreSlot) {
      for (int i = 0; i < 36; i++) {
         if (i != ignoreSlot) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            boolean itemMatches = this.areItemsEquivalent(stack.getItem(), targetItem);
            if (itemMatches) {
               Item neededAtSource = this.map.getOrDefault(i, Items.AIR);
               boolean sourceNeedsThis = this.areItemsEquivalent(neededAtSource, targetItem);
               if (!sourceNeedsThis) {
                  return i;
               }
            }
         }
      }

      return -1;
   }

   private void dropSlot(int slot) {
      int uiSlot = this.toMenuSlot(slot);
      if (uiSlot != -1) {
         mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, uiSlot, 1, ContainerInput.THROW, mc.player);
      }
   }

   private void swapInventorySlots(int slotA, int slotB) {
      int uiSlotA = this.toMenuSlot(slotA);
      int uiSlotB = this.toMenuSlot(slotB);
      if (uiSlotA != -1 && uiSlotB != -1) {
         int syncId = mc.player.inventoryMenu.containerId;
         mc.gameMode.handleContainerInput(syncId, uiSlotA, 0, ContainerInput.PICKUP, mc.player);
         mc.gameMode.handleContainerInput(syncId, uiSlotB, 0, ContainerInput.PICKUP, mc.player);
         mc.gameMode.handleContainerInput(syncId, uiSlotA, 0, ContainerInput.PICKUP, mc.player);
      }
   }

   private int toMenuSlot(int inventoryIndex) {
      if (inventoryIndex < 0 || inventoryIndex > 35) {
         return -1;
      } else {
         return inventoryIndex < 9 ? 36 + inventoryIndex : inventoryIndex;
      }
   }

   private void loadKit(String name) {
      this.map.clear();

      if (!name.matches("[a-zA-Z0-9_ .-]+") || name.equals(".") || name.equals("..")) {
         this.sendMessage("§cInvalid kit name");
         return;
      }

      try {
         File file = Manager.getFile(name + ".kit");
         if (!file.exists()) {
            this.sendMessage("§cKit not found: " + name);
            return;
         }

         BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8));

         String line;
         while ((line = reader.readLine()) != null) {
            String[] parts = line.split(":");
            if (parts.length >= 3) {
               try {
                  int slot = Integer.parseInt(parts[0]);
                  if (slot >= 0 && slot < 36) {
                     String idStr = parts[1] + ":" + parts[2];
                     Identifier identifier = Identifier.parse(idStr);
                     Item item = (Item)BuiltInRegistries.ITEM.getValue(identifier);
                     if (item != null && item != Items.AIR) {
                        this.map.put(slot, item);
                     }
                  }
               } catch (NumberFormatException error) {
               }
            }
         }

         reader.close();
         this.sendMessage("§aSorter loaded kit: " + name);
      } catch (Exception e) {
         this.map.clear();
         e.printStackTrace();
         this.sendMessage("§cError loading kit!");
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "Sorter";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.kitName == setting) {
         return "kitName";
      } else if (this.delay == setting) {
         return "delay";
      } else if (this.safeRange == setting) {
         return "safeRange";
      } else if (this.dropExtras == setting) {
         return "dropExtras";
      } else if (this.xCarry == setting) {
         return "xCarry";
      } else if (this.xCarryMode == setting) {
         return "xCarryMode";
      } else if (this.xCarryDelay == setting) {
         return "xCarryDelay";
      } else if (this.armorKeepSets == setting) {
         return "armorKeepSets";
      } else if (this.crystalKeepStacks == setting) {
         return "crystalKeepStacks";
      } else if (this.turtleKeepAmount == setting) {
         return "turtleKeepAmount";
      } else {
         return this.totemKeepAmount == setting ? "totemKeepAmount" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum XCarryMode {
      NetheriteArmor,
      Crystal,
      TurtlePotion,
      Totem;
   }
}

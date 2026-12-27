package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.Render2DEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.player.ClientMessage;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.InventoryView;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.combat.Aura;
import Evelyn.client.mod.modules.impl.movement.ElytraFlight;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.Holder.Reference;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public class AutoArmor extends Module {
   public static AutoArmor INSTANCE;
   private final EnumSetting<AutoArmor.EnchantPriority> head = this.add(new EnumSetting<>("Head", AutoArmor.EnchantPriority.Protection));
   private final EnumSetting<AutoArmor.EnchantPriority> body = this.add(new EnumSetting<>("Body", AutoArmor.EnchantPriority.Protection));
   private final EnumSetting<AutoArmor.EnchantPriority> tights = this.add(new EnumSetting<>("Tights", AutoArmor.EnchantPriority.Protection));
   private final EnumSetting<AutoArmor.EnchantPriority> feet = this.add(new EnumSetting<>("Feet", AutoArmor.EnchantPriority.Protection));
   private final BooleanSetting ignoreCurse = this.add(new BooleanSetting("IgnoreCurse", true));
   private final BooleanSetting noMove = this.add(new BooleanSetting("NoMove", false));
   private final SliderSetting delay = this.add(
      new SliderSetting(
         "Delay",
         3.0,
         0.0,
         10.0,
         1.0
      )
   );
   public final BooleanSetting autoElytra = this.add(new BooleanSetting("AutoElytra", true));
   private final EnumSetting<AutoArmor.HotbarSwapMode> hotbarSwap = this.add(new EnumSetting<>("HotbarSwap", AutoArmor.HotbarSwapMode.Swap));
   private final EnumSetting<AutoArmor.InventorySwapMode> inventorySwap = this.add(new EnumSetting<>("InventorySwap", AutoArmor.InventorySwapMode.ClickSlot));
   private final BooleanSetting switchArmor = this.add(new BooleanSetting("SwitchArmor", false).setParent());
   private final EnumSetting<AutoArmor.NotifyMode> notifyMode = this.add(new EnumSetting<>("NotifyMode", AutoArmor.NotifyMode.Hud, this.switchArmor::isOpen));
   private final SliderSetting hudX = this.add(
      new SliderSetting(
            "HudX",
            50.0,
            0.0,
            100.0,
            0.1,
            () -> this.switchArmor.isOpen() && this.notifyMode.is(AutoArmor.NotifyMode.Hud)
         )
         .setSuffix("%")
   );
   private final SliderSetting hudY = this.add(
      new SliderSetting(
            "HudY",
            85.0,
            0.0,
            100.0,
            0.1,
            () -> this.switchArmor.isOpen() && this.notifyMode.is(AutoArmor.NotifyMode.Hud)
         )
         .setSuffix("%")
   );
   private final BooleanSetting autoSwitch = this.add(new BooleanSetting("AutoSwitch", false, this.switchArmor::isOpen));
   private final EnumSetting<AutoArmor.AutoSwitchMode> switchMode = this.add(
      new EnumSetting<>("SwitchMode", AutoArmor.AutoSwitchMode.Item, () -> this.switchArmor.isOpen() && this.autoSwitch.getValue())
   );
   private final SliderSetting switchRange = this.add(
      new SliderSetting(
         "EnemySwordRange",
         10.0,
         1.0,
         20.0,
         0.1,
         () -> this.switchArmor.isOpen() && this.autoSwitch.getValue() && this.switchMode.is(AutoArmor.AutoSwitchMode.Item)
      )
   );
   private final BindSetting switchArmorKey = this.add(new BindSetting("SwitchArmorKey", -1, () -> this.switchArmor.isOpen() && !this.autoSwitch.getValue()));
   private final BooleanSetting switchHead = this.add(new BooleanSetting("SwitchHead", true, this.switchArmor::isOpen));
   private final BooleanSetting switchChest = this.add(new BooleanSetting("SwitchChest", true, this.switchArmor::isOpen));
   private final BooleanSetting switchLegs = this.add(new BooleanSetting("SwitchLegs", true, this.switchArmor::isOpen));
   private final BooleanSetting switchFeet = this.add(new BooleanSetting("SwitchFeet", true, this.switchArmor::isOpen));
   private final SliderSetting switchDelay = this.add(
      new SliderSetting(
            "SwitchDelay",
            1.0,
            0.0,
            5.0,
            1.0,
            this.switchArmor::isOpen
         )
         .setSuffix("ticks")
   );
   private int equipDelayTicks = 0;
   private boolean switchKeyHeld = false;
   private boolean switchInProgress = false;
   private List<AutoArmor.SwitchTask> list = new ArrayList<>();
   private int switchDelayTicks = 0;
   private AutoArmor.EnchantType enchantType = AutoArmor.EnchantType.NONE;
   private AutoArmor.EnchantType enchantType2 = AutoArmor.EnchantType.NONE;
   private AutoArmor.EnchantType enchantType3 = AutoArmor.EnchantType.NONE;

   public AutoArmor() {
      super("AutoArmor", Module.Category.Player);
      this.setChinese("自动穿甲");
      INSTANCE = this;
      FlowerClient.EVENT_BUS.subscribe(new AutoArmor.SwitchArmorTick());
   }

   @Override
   public void onDisable() {
      this.switchInProgress = false;
      this.list.clear();
      this.enchantType2 = AutoArmor.EnchantType.NONE;
      this.enchantType3 = AutoArmor.EnchantType.NONE;
   }

   private boolean isHoldingWeapon() {
      if (mc.player == null) {
         return false;
      } else {
         return Aura.INSTANCE != null && Aura.INSTANCE.isOn() && Aura.target != null && Aura.INSTANCE.switchMode.getValue() == Aura.SwitchMode.Silent
            ? true
            : mc.player.getMainHandItem().getItem().builtInRegistryHolder().is(ItemTags.SWORDS) || mc.player.getMainHandItem().getItem() instanceof AxeItem;
      }
   }

   private void sendChatMessage(Component message) {
      if (mc.player != null) {
         ClientMessage.display(
            Component.literal("")
               .append(Component.literal("[").withStyle(ChatFormatting.DARK_GRAY))
               .append(Component.literal("FlowerClient").withStyle(ChatFormatting.LIGHT_PURPLE))
               .append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY))
               .append(Component.literal("AutoArmor").withStyle(ChatFormatting.AQUA))
               .append(Component.literal(" >> ").withStyle(ChatFormatting.GRAY))
               .append(message),
            false
         );
      }
   }

   private Component formatEnchantType(AutoArmor.EnchantType type) {
      return switch (type) {
         case PROTECTION -> Component.literal("Protection").withStyle(ChatFormatting.GREEN);
         case BLAST_PROTECTION -> Component.literal("Blast Protection").withStyle(ChatFormatting.RED);
         case NONE -> Component.literal("None").withStyle(ChatFormatting.GRAY);
      };
   }

   private boolean isElytraFlightEnabled() {
      return ElytraFlight.INSTANCE != null && ElytraFlight.INSTANCE.isOn();
   }

   private boolean isGrimElytraMode() {
      return ElytraFlight.INSTANCE != null && ElytraFlight.INSTANCE.isOn() && ElytraFlight.INSTANCE.mode.is(ElytraFlight.Mode.Grim);
   }

   private boolean isAutoElytraAllowed() {
      return this.autoElytra.getValue() && this.isElytraFlightEnabled() && !this.isGrimElytraMode();
   }

   private void tickAutoSwitch() {
      if (mc.player != null && mc.level != null) {
         if (!this.switchInProgress) {
            if (mc.player.inventoryMenu == mc.player.containerMenu) {
               AutoArmor.EnchantType desired = AutoArmor.EnchantType.BLAST_PROTECTION;
               if (this.switchMode.is(AutoArmor.AutoSwitchMode.Item)) {
                  if (this.isHoldingWeapon()) {
                     desired = AutoArmor.EnchantType.PROTECTION;
                  } else if (mc.player.isUsingItem()) {
                     boolean enemyHoldingSword = false;
                     double range = this.switchRange.getValue();

                     for (AbstractClientPlayer target : FlowerClient.THREAD.getPlayers()) {
                        if (target != null
                           && target != mc.player
                           && target.isAlive()
                           && !FlowerClient.FRIEND.isFriend(target)
                           && mc.player.distanceTo(target) <= range
                           && (
                              target.getMainHandItem().getItem().builtInRegistryHolder().is(ItemTags.SWORDS)
                                 || target.getOffhandItem().getItem().builtInRegistryHolder().is(ItemTags.SWORDS)
                           )) {
                           enemyHoldingSword = true;
                           break;
                        }
                     }

                     if (enemyHoldingSword) {
                        desired = AutoArmor.EnchantType.PROTECTION;
                     }
                  }
               } else if (this.switchMode.is(AutoArmor.AutoSwitchMode.InsideBlock)) {
                  if (EntityUtil.isInsideBlock()) {
                     desired = AutoArmor.EnchantType.PROTECTION;
                  } else {
                     desired = AutoArmor.EnchantType.BLAST_PROTECTION;
                  }
               }

               if (desired != this.enchantType2) {
                  AutoArmor.EnchantType currentWearing = this.getEquippedEnchantType();
                  if (currentWearing == desired) {
                     this.enchantType2 = desired;
                  } else {
                     this.enchantType2 = desired;
                     this.startArmorSwitch(desired);
                  }
               }
            }
         }
      }
   }

   private void startArmorSwitch(AutoArmor.EnchantType forceTarget) {
      if (mc.player != null && mc.level != null) {
         if (mc.player.inventoryMenu == mc.player.containerMenu) {
            this.list.clear();
            AutoArmor.EnchantType targetType;
            if (forceTarget != null) {
               targetType = forceTarget;
            } else {
               AutoArmor.EnchantType current = this.getEquippedEnchantType();
               targetType = current == AutoArmor.EnchantType.BLAST_PROTECTION ? AutoArmor.EnchantType.PROTECTION : AutoArmor.EnchantType.BLAST_PROTECTION;
            }

            if (this.switchHead.getValue()) {
               this.queueBestArmorForSlot(EquipmentSlot.HEAD, 39, targetType);
            }

            if (this.switchChest.getValue()) {
               this.queueBestArmorForSlot(EquipmentSlot.CHEST, 38, targetType);
            }

            if (this.switchLegs.getValue()) {
               this.queueBestArmorForSlot(EquipmentSlot.LEGS, 37, targetType);
            }

            if (this.switchFeet.getValue()) {
               this.queueBestArmorForSlot(EquipmentSlot.FEET, 36, targetType);
            }

            if (!this.list.isEmpty()) {
               this.switchInProgress = true;
               this.switchDelayTicks = 0;
               this.enchantType = targetType;
               this.applyEnchantPriority(targetType);
            }
         }
      }
   }

   private void applyEnchantPriority(AutoArmor.EnchantType targetType) {
      AutoArmor.EnchantPriority newPriority = targetType == AutoArmor.EnchantType.BLAST_PROTECTION
         ? AutoArmor.EnchantPriority.Blast
         : AutoArmor.EnchantPriority.Protection;
      if (this.switchHead.getValue()) {
         this.head.setValue(newPriority);
      }

      if (this.switchChest.getValue()) {
         this.body.setValue(newPriority);
      }

      if (this.switchLegs.getValue()) {
         this.tights.setValue(newPriority);
      }

      if (this.switchFeet.getValue()) {
         this.feet.setValue(newPriority);
      }
   }

   private AutoArmor.EnchantType getEquippedEnchantType() {
      int protCount = 0;
      int blastCount = 0;
      int[][] slots = new int[][]{
         {39, this.switchHead.getValue() ? 1 : 0}, {38, this.switchChest.getValue() ? 1 : 0}, {37, this.switchLegs.getValue() ? 1 : 0}, {36, this.switchFeet.getValue() ? 1 : 0}
      };

      for (int[] s : slots) {
         if (s[1] != 0) {
            AutoArmor.EnchantType t = this.getEnchantType(mc.player.getInventory().getItem(s[0]));
            if (t == AutoArmor.EnchantType.PROTECTION) {
               protCount++;
            } else if (t == AutoArmor.EnchantType.BLAST_PROTECTION) {
               blastCount++;
            }
         }
      }

      return blastCount > protCount ? AutoArmor.EnchantType.BLAST_PROTECTION : AutoArmor.EnchantType.PROTECTION;
   }

   private void queueBestArmorForSlot(EquipmentSlot slot, int armorInventoryIndex, AutoArmor.EnchantType targetType) {
      ItemStack currentArmor = mc.player.getInventory().getItem(armorInventoryIndex);
      if (!currentArmor.isEmpty() && InventoryView.isArmor(currentArmor)) {
         AutoArmor.EnchantType currentType = this.getEnchantType(currentArmor);
         if (currentType != targetType) {
            int bestSlot = -1;
            int bestProtection = -1;

            for (int i = 0; i < 36; i++) {
               ItemStack stack = mc.player.getInventory().getItem(i);
               if (!stack.isEmpty() && InventoryView.isArmor(stack) && InventoryView.equipmentSlot(stack) == slot) {
                  AutoArmor.EnchantType stackType = this.getEnchantType(stack);
                  if (stackType == targetType && (!this.ignoreCurse.getValue() || !this.hasBindingCurse(stack))) {
                     int prot = this.getEnchantmentScore(stack);
                     if (prot > bestProtection) {
                        bestProtection = prot;
                        bestSlot = i;
                     }
                  }
               }
            }

            if (bestSlot != -1) {
               this.list.add(new AutoArmor.SwitchTask(slot, armorInventoryIndex, bestSlot));
            }
         }
      }
   }

   private int getEnchantmentScore(ItemStack is) {
      if (!InventoryView.isArmor(is)) {
         return 0;
      }

      int prot = InventoryView.armorDefense(is);
      if (is.isEnchanted()) {
         ItemEnchantments enchants = EnchantmentHelper.getEnchantmentsForCrafting(is);

         try {
            Optional<Reference<Enchantment>> protEntry = mc.level
               .registryAccess()
               .lookupOrThrow(Enchantments.PROTECTION.registryKey())
               .get(Enchantments.PROTECTION);
            if (protEntry.isPresent() && enchants.keySet().contains(protEntry.get())) {
               prot += enchants.getLevel((Holder)protEntry.get());
            }

            Optional<Reference<Enchantment>> blastEntry = mc.level
               .registryAccess()
               .lookupOrThrow(Enchantments.BLAST_PROTECTION.registryKey())
               .get(Enchantments.BLAST_PROTECTION);
            if (blastEntry.isPresent() && enchants.keySet().contains(blastEntry.get())) {
               prot += enchants.getLevel((Holder)blastEntry.get());
            }
         } catch (Exception error) {
         }
      }

      return prot;
   }

   private AutoArmor.EnchantType getEnchantType(ItemStack stack) {
      if (!stack.isEmpty() && stack.isEnchanted()) {
         ItemEnchantments enchants = EnchantmentHelper.getEnchantmentsForCrafting(stack);
         int protLevel = 0;
         int blastLevel = 0;

         try {
            Optional<Reference<Enchantment>> protEntry = mc.level
               .registryAccess()
               .lookupOrThrow(Enchantments.PROTECTION.registryKey())
               .get(Enchantments.PROTECTION);
            if (protEntry.isPresent() && enchants.keySet().contains(protEntry.get())) {
               protLevel = enchants.getLevel((Holder)protEntry.get());
            }

            Optional<Reference<Enchantment>> blastEntry = mc.level
               .registryAccess()
               .lookupOrThrow(Enchantments.BLAST_PROTECTION.registryKey())
               .get(Enchantments.BLAST_PROTECTION);
            if (blastEntry.isPresent() && enchants.keySet().contains(blastEntry.get())) {
               blastLevel = enchants.getLevel((Holder)blastEntry.get());
            }
         } catch (Exception e) {
            return AutoArmor.EnchantType.NONE;
         }

         if (blastLevel > protLevel) {
            return AutoArmor.EnchantType.BLAST_PROTECTION;
         } else if (protLevel > 0) {
            return AutoArmor.EnchantType.PROTECTION;
         } else {
            return blastLevel > 0 ? AutoArmor.EnchantType.BLAST_PROTECTION : AutoArmor.EnchantType.NONE;
         }
      } else {
         return AutoArmor.EnchantType.NONE;
      }
   }

   private boolean hasBindingCurse(ItemStack stack) {
      if (!stack.isEnchanted()) {
         return false;
      }

      try {
         ItemEnchantments enchants = EnchantmentHelper.getEnchantmentsForCrafting(stack);
         Optional<Reference<Enchantment>> bindingEntry = mc.level
            .registryAccess()
            .lookupOrThrow(Enchantments.BINDING_CURSE.registryKey())
            .get(Enchantments.BINDING_CURSE);
         return bindingEntry.isPresent() && enchants.keySet().contains(bindingEntry.get());
      } catch (Exception e) {
         return false;
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (mc.player != null && mc.level != null) {
         if (this.switchArmor.getValue()) {
            this.enchantType3 = this.getEquippedEnchantType();
         }

         if (this.switchInProgress && !this.list.isEmpty()) {
            if (mc.player.inventoryMenu == mc.player.containerMenu) {
               if (this.switchDelayTicks > 0) {
                  this.switchDelayTicks--;
               } else {
                  AutoArmor.SwitchTask task = this.list.remove(0);
                  this.executeSwitchTask(task);
                  this.switchDelayTicks = this.switchDelay.getValueInt();
                  if (this.list.isEmpty()) {
                     this.switchInProgress = false;
                     if (this.notifyMode.is(AutoArmor.NotifyMode.Chat)) {
                        this.sendChatMessage(Component.literal("Switched to ").withStyle(ChatFormatting.WHITE).append(this.formatEnchantType(this.enchantType)));
                     }
                  }
               }
            }
         } else {
            if (EntityUtil.inInventory() && mc.player.inventoryMenu == mc.player.containerMenu && (!MovementUtil.isMoving() || !this.noMove.getValue())) {
               if (this.equipDelayTicks > 0) {
                  this.equipDelayTicks--;
               } else {
                  this.equipDelayTicks = this.delay.getValueInt();
                  Map<EquipmentSlot, int[]> armorMap = new HashMap<>(4);
                  armorMap.put(EquipmentSlot.FEET, new int[]{36, this.getArmorScore(mc.player.getInventory().getItem(36)), -1, -1});
                  armorMap.put(EquipmentSlot.LEGS, new int[]{37, this.getArmorScore(mc.player.getInventory().getItem(37)), -1, -1});
                  armorMap.put(EquipmentSlot.CHEST, new int[]{38, this.getArmorScore(mc.player.getInventory().getItem(38)), -1, -1});
                  armorMap.put(EquipmentSlot.HEAD, new int[]{39, this.getArmorScore(mc.player.getInventory().getItem(39)), -1, -1});

                  for (int s = 0; s < 36; s++) {
                     ItemStack stack = mc.player.getInventory().getItem(s);
                     if (InventoryView.isArmor(stack) || stack.getItem() == Items.ELYTRA) {
                        boolean allowElytra = stack.getItem() != Items.ELYTRA || this.isAutoElytraAllowed();
                        if (allowElytra) {
                           int protection = this.getArmorScore(stack);
                           EquipmentSlot slot = stack.getItem() == Items.ELYTRA ? EquipmentSlot.CHEST : InventoryView.equipmentSlot(stack);

                           for (Entry<EquipmentSlot, int[]> e : armorMap.entrySet()) {
                              if (this.isAutoElytraAllowed() && e.getKey() == EquipmentSlot.CHEST) {
                                 if ((
                                       mc.player.getInventory().getItem(38).isEmpty()
                                          || mc.player.getInventory().getItem(38).getItem() != Items.ELYTRA
                                          || !InventoryView.isFlyEnabled(mc.player.getInventory().getItem(38))
                                    )
                                    && (
                                       e.getValue()[2] == -1
                                          || mc.player.getInventory().getItem(e.getValue()[2]).isEmpty()
                                          || mc.player.getInventory().getItem(e.getValue()[2]).getItem() != Items.ELYTRA
                                          || !InventoryView.isFlyEnabled(mc.player.getInventory().getItem(e.getValue()[2]))
                                    )
                                    && !stack.isEmpty()
                                    && stack.getItem() == Items.ELYTRA
                                    && InventoryView.isFlyEnabled(stack)) {
                                    e.getValue()[2] = s;
                                 }
                              } else if (protection > 0 && e.getKey() == slot && protection > e.getValue()[1] && protection > e.getValue()[3]) {
                                 e.getValue()[2] = s;
                                 e.getValue()[3] = protection;
                              }
                           }
                        }
                     }
                  }

                  for (Entry<EquipmentSlot, int[]> equipmentSlotEntry : armorMap.entrySet()) {
                     if (equipmentSlotEntry.getValue()[2] != -1) {
                        if (equipmentSlotEntry.getValue()[2] < 9) {
                           switch ((AutoArmor.HotbarSwapMode)this.hotbarSwap.getValue()) {
                              case Swap:
                                 int armorSlot = 44 - equipmentSlotEntry.getValue()[0];
                                 mc.gameMode
                                    .handleContainerInput(
                                       mc.player.containerMenu.containerId, armorSlot, equipmentSlotEntry.getValue()[2], ContainerInput.SWAP, mc.player
                                    );
                                 EntityUtil.syncInventory();
                                 break;
                              case Switch:
                                 int old = mc.player.getInventory().getSelectedSlot();
                                 InventoryUtil.switchToSlot(equipmentSlotEntry.getValue()[2]);
                                 sendSequencedPacket(
                                    id -> new ServerboundUseItemPacket(
                                       InteractionHand.MAIN_HAND, id, FlowerClient.ROTATION.getLastYaw(), FlowerClient.ROTATION.getLastPitch()
                                    )
                                 );
                                 InventoryUtil.switchToSlot(old);
                           }
                        } else if (mc.player.inventoryMenu == mc.player.containerMenu) {
                           int armorSlot = 44 - equipmentSlotEntry.getValue()[0];
                           int newArmorSlot = equipmentSlotEntry.getValue()[2];
                           switch ((AutoArmor.InventorySwapMode)this.inventorySwap.getValue()) {
                              case ClickSlot:
                                 mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, newArmorSlot, 0, ContainerInput.PICKUP, mc.player);
                                 mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, armorSlot, 0, ContainerInput.PICKUP, mc.player);
                                 if (equipmentSlotEntry.getValue()[1] != -1) {
                                    mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, newArmorSlot, 0, ContainerInput.PICKUP, mc.player);
                                 }
                                 break;
                              case Pick:
                                 InventoryView.pickMenuSlot(newArmorSlot);
                                 sendSequencedPacket(
                                    id -> new ServerboundUseItemPacket(
                                       InteractionHand.MAIN_HAND, id, FlowerClient.ROTATION.getLastYaw(), FlowerClient.ROTATION.getLastPitch()
                                    )
                                 );
                                 InventoryView.pickMenuSlot(newArmorSlot);
                           }

                           EntityUtil.syncInventory();
                        }

                        return;
                     }
                  }
               }
            }
         }
      }
   }

   @EventListener
   public void onRender2D(Render2DEvent event) {
      if (mc.player != null && mc.level != null) {
         if (this.switchArmor.getValue() && this.notifyMode.is(AutoArmor.NotifyMode.Hud)) {
            if (this.enchantType3 != AutoArmor.EnchantType.NONE) {
               String text = "Armor: ";
               int color = 16777215;
               if (this.enchantType3 == AutoArmor.EnchantType.PROTECTION) {
                  text = text + "Protection";
                  color = 5635925;
               } else if (this.enchantType3 == AutoArmor.EnchantType.BLAST_PROTECTION) {
                  text = text + "Blast Protection";
                  color = 16733525;
               }

               int textWidth = mc.font.width(text);
               int screenWidth = mc.getWindow().getGuiScaledWidth();
               int screenHeight = mc.getWindow().getGuiScaledHeight();
               int x = (int)(screenWidth * (this.hudX.getValue() / 100.0)) - textWidth / 2;
               int y = (int)(screenHeight * (this.hudY.getValue() / 100.0));
               x = Math.max(0, Math.min(x, screenWidth - textWidth));
               y = Math.max(0, Math.min(y, screenHeight - 9));
               event.drawContext.text(mc.font, text, x, y, color);
            }
         }
      }
   }

   private void executeSwitchTask(AutoArmor.SwitchTask task) {
      int armorScreenSlot = 44 - task.armorInventoryIndex;
      int itemSlot = task.inventorySlot;
      if (itemSlot < 9) {
         switch ((AutoArmor.HotbarSwapMode)this.hotbarSwap.getValue()) {
            case Swap:
               mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, armorScreenSlot, itemSlot, ContainerInput.SWAP, mc.player);
               EntityUtil.syncInventory();
               break;
            case Switch:
               int old = mc.player.getInventory().getSelectedSlot();
               InventoryUtil.switchToSlot(itemSlot);
               sendSequencedPacket(
                  id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, FlowerClient.ROTATION.getLastYaw(), FlowerClient.ROTATION.getLastPitch())
               );
               InventoryUtil.switchToSlot(old);
         }
      } else {
         switch ((AutoArmor.InventorySwapMode)this.inventorySwap.getValue()) {
            case ClickSlot:
               mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, itemSlot, 0, ContainerInput.PICKUP, mc.player);
               mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, armorScreenSlot, 0, ContainerInput.PICKUP, mc.player);
               mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, itemSlot, 0, ContainerInput.PICKUP, mc.player);
               break;
            case Pick:
               InventoryView.pickMenuSlot(itemSlot);
               sendSequencedPacket(
                  id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, FlowerClient.ROTATION.getLastYaw(), FlowerClient.ROTATION.getLastPitch())
               );
               InventoryView.pickMenuSlot(itemSlot);
         }

         EntityUtil.syncInventory();
      }
   }

   private int getArmorScore(ItemStack is) {
      if (!InventoryView.isArmor(is) && is.getItem() != Items.ELYTRA) {
         return !is.isEmpty() ? 0 : -1;
      }

      int prot = 0;
      EquipmentSlot slot = InventoryView.isArmor(is) ? InventoryView.equipmentSlot(is) : EquipmentSlot.BODY;
      if (is.getItem() == Items.ELYTRA) {
         if (!InventoryView.isFlyEnabled(is)) {
            return 0;
         }

         prot = 1;
      }

      int blastMultiplier = 1;
      int protectionMultiplier = 1;
      switch (slot) {
         case HEAD:
            if (this.head.is(AutoArmor.EnchantPriority.Protection)) {
               protectionMultiplier *= 2;
            } else {
               blastMultiplier *= 2;
            }
            break;
         case BODY:
            if (this.body.is(AutoArmor.EnchantPriority.Protection)) {
               protectionMultiplier *= 2;
            } else {
               blastMultiplier *= 2;
            }
            break;
         case LEGS:
            if (this.tights.is(AutoArmor.EnchantPriority.Protection)) {
               protectionMultiplier *= 2;
            } else {
               blastMultiplier *= 2;
            }
            break;
         case FEET:
            if (this.feet.is(AutoArmor.EnchantPriority.Protection)) {
               protectionMultiplier *= 2;
            } else {
               blastMultiplier *= 2;
            }
      }

      if (is.isEnchanted()) {
         ItemEnchantments enchants = EnchantmentHelper.getEnchantmentsForCrafting(is);
         if (enchants.keySet().contains(mc.level.registryAccess().lookupOrThrow(Enchantments.PROTECTION.registryKey()).get(Enchantments.PROTECTION).get())) {
            prot += enchants.getLevel((Holder)mc.level.registryAccess().lookupOrThrow(Enchantments.PROTECTION.registryKey()).get(Enchantments.PROTECTION).get())
               * protectionMultiplier;
         }

         if (enchants.keySet()
            .contains(mc.level.registryAccess().lookupOrThrow(Enchantments.BLAST_PROTECTION.registryKey()).get(Enchantments.BLAST_PROTECTION).get())) {
            prot += enchants.getLevel(
                  (Holder)mc.level.registryAccess().lookupOrThrow(Enchantments.BLAST_PROTECTION.registryKey()).get(Enchantments.BLAST_PROTECTION).get()
               )
               * blastMultiplier;
         }

         if (enchants.keySet()
               .contains(mc.level.registryAccess().lookupOrThrow(Enchantments.BLAST_PROTECTION.registryKey()).get(Enchantments.BINDING_CURSE).get())
            && this.ignoreCurse.getValue()) {
            prot = -999;
         }
      }

      return (InventoryView.isArmor(is) ? InventoryView.armorDefense(is) : 0) + prot;
   }

   @Override
   public String flowerConfigClassId() {
      return "AutoArmor";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.head == setting) {
         return "head";
      } else if (this.body == setting) {
         return "body";
      } else if (this.tights == setting) {
         return "tights";
      } else if (this.feet == setting) {
         return "feet";
      } else if (this.ignoreCurse == setting) {
         return "ignoreCurse";
      } else if (this.noMove == setting) {
         return "noMove";
      } else if (this.delay == setting) {
         return "delay";
      } else if (this.autoElytra == setting) {
         return "autoElytra";
      } else if (this.hotbarSwap == setting) {
         return "hotbarSwap";
      } else if (this.inventorySwap == setting) {
         return "inventorySwap";
      } else if (this.switchArmor == setting) {
         return "switchArmor";
      } else if (this.notifyMode == setting) {
         return "notifyMode";
      } else if (this.hudX == setting) {
         return "hudX";
      } else if (this.hudY == setting) {
         return "hudY";
      } else if (this.autoSwitch == setting) {
         return "autoSwitch";
      } else if (this.switchMode == setting) {
         return "switchMode";
      } else if (this.switchRange == setting) {
         return "switchRange";
      } else if (this.switchArmorKey == setting) {
         return "switchArmorKey";
      } else if (this.switchHead == setting) {
         return "switchHead";
      } else if (this.switchChest == setting) {
         return "switchChest";
      } else if (this.switchLegs == setting) {
         return "switchLegs";
      } else if (this.switchFeet == setting) {
         return "switchFeet";
      } else {
         return this.switchDelay == setting ? "switchDelay" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum AutoSwitchMode {
      Item,
      InsideBlock;
   }

   private enum EnchantPriority {
      Blast,
      Protection;
   }

   private enum EnchantType {
      PROTECTION,
      BLAST_PROTECTION,
      NONE;
   }

   public enum HotbarSwapMode {
      Swap,
      Switch;
   }

   public enum InventorySwapMode {
      ClickSlot,
      Pick;
   }

   public enum NotifyMode {
      Chat,
      Hud,
      None;
   }

   public class SwitchArmorTick {
      @EventListener
      public void onTick(ClientTickEvent event) {
         if (!Module.nullCheck() && !event.isPost()) {
            if (AutoArmor.this.switchArmor.getValue()) {
               if (AutoArmor.this.autoSwitch.getValue()) {
                  AutoArmor.this.tickAutoSwitch();
               } else if (Wrapper.mc.screen != null) {
                  AutoArmor.this.switchKeyHeld = false;
               } else {
                  if (AutoArmor.this.switchArmorKey.isPressed()) {
                     if (!AutoArmor.this.switchKeyHeld) {
                        AutoArmor.this.switchKeyHeld = true;
                        AutoArmor.this.startArmorSwitch((AutoArmor.EnchantType)null);
                     }
                  } else {
                     AutoArmor.this.switchKeyHeld = false;
                  }
               }
            }
         }
      }
   }

   private static class SwitchTask {
      final EquipmentSlot slot;
      final int armorInventoryIndex;
      final int inventorySlot;

      SwitchTask(EquipmentSlot slot, int armorInventoryIndex, int inventorySlot) {
         this.slot = slot;
         this.armorInventoryIndex = armorInventoryIndex;
         this.inventorySlot = inventorySlot;
      }
   }
}

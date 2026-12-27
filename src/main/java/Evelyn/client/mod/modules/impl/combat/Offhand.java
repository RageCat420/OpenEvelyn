package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.TotemEvent;
import Evelyn.client.api.utils.math.ExplosionUtil;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.InventoryView;
import Evelyn.client.api.utils.player.MainHandPacketGuard;
import Evelyn.client.api.utils.player.SmartOffhandSafety;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.enums.Timing;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class Offhand extends Module {
   private final EnumSetting<Offhand.OffhandItem> enumSetting = this.add(new EnumSetting<>("Item", Offhand.OffhandItem.Totem));
   private final SliderSetting smartHealth = this.add(
      new SliderSetting(
         "SmartHealth",
         10.0,
         0.0,
         36.0,
         0.1,
         this::isSmartMode
      )
   );
   private final SliderSetting turtleTime = this.add(
      new SliderSetting(
            "TurtleTime",
            3.0,
            0.0,
            30.0,
            0.1,
            this::isSmartMode
         )
         .setSuffix("s")
   );
   private final SliderSetting maceRange = this.add(
      new SliderSetting(
            "MaceRange",
            6.0,
            1.0,
            20.0,
            0.1,
            this::isSmartMode
         )
         .setSuffix("m")
   );
   private final SliderSetting popTime = this.add(
      new SliderSetting(
            "PopTime",
            3.0,
            0.0,
            30.0,
            0.1,
            this::isSmartMode
         )
         .setSuffix("s")
   );
   private final BooleanSetting maceDog = this.add(new BooleanSetting("MaceDog", true, this::isSmartMode));
   private final SliderSetting maceDogRange = this.add(
      new SliderSetting(
            "MaceDogRange",
            6.0,
            0.0,
            64.0,
            0.1,
            () -> this.isSmartMode() && this.maceDog.getValue()
         )
         .setSuffix("m")
   );
   private final BooleanSetting antiMiss = this.add(new BooleanSetting("AntiMiss", false));
   private final SliderSetting antiMissRange = this.add(
      new SliderSetting(
            "AntiMissRange",
            6.0,
            0.0,
            64.0,
            0.1,
            this.antiMiss::getValue
         )
         .setSuffix("m")
   );
   private final SliderSetting antiMissCount = this.add(
      new SliderSetting(
         "AntiMissCount",
         2.0,
         1.0,
         20.0,
         1.0,
         this.antiMiss::getValue
      )
   );
   private int lastMinePacketTick = Integer.MIN_VALUE;
   private final SmartOffhandSafety smartOffhandSafety = new SmartOffhandSafety();
   private Player targetPlayer;
   private final BooleanSetting safe = this.add(new BooleanSetting("Safe", true).setParent());
   private final SliderSetting safeHealth = this.add(
      new SliderSetting(
         "Health",
         16.0,
         0.0,
         36.0,
         0.1,
         this.safe::isOpen
      )
   );
   private final BooleanSetting lethalCrystal = this.add(new BooleanSetting("LethalCrystal", true, this.safe::isOpen));
   private final BooleanSetting gapSwitch = this.add(new BooleanSetting("GapSwitch", true).setParent());
   private final BooleanSetting always = this.add(new BooleanSetting("Always", false, this.gapSwitch::isOpen));
   private final BooleanSetting gapOnTotem = this.add(new BooleanSetting("Gap-Totem", false, this.gapSwitch::isOpen));
   private final BooleanSetting gapOnSword = this.add(new BooleanSetting("Gap-Sword", true, this.gapSwitch::isOpen));
   private final BooleanSetting gapOnPick = this.add(new BooleanSetting("Gap-Pickaxe", false, this.gapSwitch::isOpen));
   private final BooleanSetting mainHandTotem = this.add(new BooleanSetting("MainHandTotem", false).setParent());
   private final SliderSetting sliderSetting = this.add(
      new SliderSetting(
         "Slot",
         1.0,
         1.0,
         9.0,
         1.0,
         this.mainHandTotem::isOpen
      )
   );
   private final BooleanSetting forceUpdate = this.add(new BooleanSetting("ForceUpdate", false, this.mainHandTotem::isOpen));
   private final BooleanSetting withOffhand = this.add(new BooleanSetting("WithOffhand", false, this.mainHandTotem::isOpen));
   private final EnumSetting<Offhand.SwapMode> swapMode = this.add(new EnumSetting<>("SwapMode", Offhand.SwapMode.OffhandSwap));
   private final SliderSetting packetConfirm = this.add(
      new SliderSetting(
            "PacketConfirm",
            150.0,
            50.0,
            1000.0,
            10.0,
            this::isPickSwapMode
         )
         .setSuffix("ms")
   );
   private final SliderSetting delay = this.add(
      new SliderSetting(
         "Delay",
         50.0,
         0.0,
         500.0,
         1.0
      )
   );
   private final EnumSetting<Timing> timing = this.add(new EnumSetting<>("Timing", Timing.All));
   private final Timer timer = new Timer();
   private final Timer timer2 = new Timer();
   private boolean swapPending = false;
   private Item item2 = Items.AIR;

   @EventListener
   public void antiMissMining(PacketEvent.Send event) {
      if (this.antiMiss.getValue() && !nullCheck()) {
         if (event.getPacket() instanceof ServerboundPlayerActionPacket packet
            && (packet.getAction() == Action.START_DESTROY_BLOCK || packet.getAction() == Action.STOP_DESTROY_BLOCK)
            && mc.player.getMainHandItem().is(ItemTags.PICKAXES)) {
            this.lastMinePacketTick = mc.player.tickCount;
         }
      }
   }

   private boolean isAntiMissTriggered() {
      if (this.antiMiss.getValue() && FlowerClient.MACE_DOG != null) {
         int count = 0;
         double rangeSq = this.antiMissRange.getValue() * this.antiMissRange.getValue();

         for (Player player : mc.level.players()) {
            if (player != mc.player
               && player.isAlive()
               && !player.isSpectator()
               && FlowerClient.MACE_DOG.contains(player.getGameProfile().name())
               && mc.player.distanceToSqr(player) <= rangeSq) {
               if (++count >= this.antiMissCount.getValueInt()) {
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private boolean isEatingOrMining() {
      DataComponentType<FoodProperties> food = DataComponents.FOOD;
      if (mc.player.isUsingItem() && mc.player.getUseItem().has(food)) {
         return true;
      } else if (!mc.options.keyUse.isDown() || !mc.player.getMainHandItem().has(food) && !mc.player.getOffhandItem().has(food)) {
         return this.lastMinePacketTick == mc.player.tickCount
            ? true
            : mc.options.keyAttack.isDown()
               && mc.player.getMainHandItem().is(ItemTags.PICKAXES)
               && mc.hitResult instanceof BlockHitResult hit
               && !mc.level.getBlockState(hit.getBlockPos()).isAir();
      } else {
         return true;
      }
   }

   @EventListener(priority = -10000)
   public void antiMissHold(ClientTickEvent event) {
      if (!nullCheck() && this.isAntiMissTriggered() && !this.isEatingOrMining()) {
         MainHandPacketGuard.run(
            () -> {
               if (!nullCheck() && !this.isEatingOrMining() && !mc.player.getMainHandItem().is(Items.TOTEM_OF_UNDYING)) {
                  int hotbar = InventoryUtil.findItem(Items.TOTEM_OF_UNDYING);
                  if (hotbar >= 0) {
                     InventoryUtil.switchToSlot(hotbar);
                  } else if (EntityUtil.inInventory() && mc.player.containerMenu.getCarried().isEmpty()) {
                     int slot = InventoryUtil.findItemInventorySlot(Items.TOTEM_OF_UNDYING);
                     if (slot >= 0) {
                        mc.gameMode
                           .handleContainerInput(
                              mc.player.containerMenu.containerId, slot, mc.player.getInventory().getSelectedSlot(), ContainerInput.SWAP, mc.player
                           );
                        EntityUtil.syncInventory();
                     }
                  }
               }
            }
         );
      }
   }

   public Offhand() {
      super("Offhand", Module.Category.Combat);
      this.setChinese("副手物品");
   }

   @Override
   public void onEnable() {
      this.lastMinePacketTick = Integer.MIN_VALUE;
      this.smartOffhandSafety.reset();
      this.targetPlayer = mc.player;
      this.swapPending = false;
      this.item2 = Items.AIR;
      this.timer2.reset();
   }

   @Override
   public void onDisable() {
      this.smartOffhandSafety.reset();
      this.targetPlayer = null;
      this.swapPending = false;
      this.item2 = Items.AIR;
   }

   @EventListener
   public void totem(TotemEvent event) {
      if (mc.player != null && event.getPlayer() == mc.player) {
         this.targetPlayer = mc.player;
         this.smartOffhandSafety.onPop();
         if (mc.player.getMainHandItem().getItem() == Items.TOTEM_OF_UNDYING) {
            mc.player.getInventory().removeItemNoUpdate(mc.player.getInventory().getSelectedSlot());
         } else if (mc.player.getOffhandItem().getItem() == Items.TOTEM_OF_UNDYING) {
            mc.player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
         }

         this.swapPending = false;
         this.item2 = Items.AIR;
      }
   }

   private boolean hasLethalCrystal() {
      if (!this.lethalCrystal.getValue()) {
         return false;
      }

      for (Entity entity : FlowerClient.THREAD.getEntities()) {
         if (entity instanceof EndCrystal && mc.player.distanceTo(entity) <= 12.0F) {
            float damage = ExplosionUtil.calculateDamage(
               new Vec3(entity.getX(), entity.getY(), entity.getZ()), mc.player, mc.player, 6.0F
            );
            if (damage >= EntityUtil.getHealth(mc.player)) {
               return true;
            }
         }
      }

      return false;
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (nullCheck()) {
         this.smartOffhandSafety.reset();
         this.targetPlayer = null;
      } else {
         if (this.targetPlayer != mc.player) {
            this.smartOffhandSafety.reset();
            this.targetPlayer = mc.player;
         }

         if (this.isSmartMode()) {
            if ((!this.timing.is(Timing.Pre) || !event.isPost()) && (!this.timing.is(Timing.Post) || !event.isPre())) {
               MainHandPacketGuard.run(this::updateSmartOffhand);
            }
         } else {
            if (!nullCheck()
               && (!this.timing.is(Timing.Pre) || !event.isPost())
               && (!this.timing.is(Timing.Post) || !event.isPre())
               && this.timer.passed(this.delay.getValueInt())
               && (EntityUtil.inInventory() || this.isPickSwapMode())) {
               boolean switchMainHandTotem = mc.player.getOffhandItem().getItem() != Items.TOTEM_OF_UNDYING || this.withOffhand.getValue();
               boolean unsafe = EntityUtil.getHealth(mc.player) < this.safeHealth.getValue() || this.hasLethalCrystal();
               if (this.mainHandTotem.getValue()) {
                  int totemSlot = InventoryUtil.findItemInventorySlot(Items.TOTEM_OF_UNDYING);
                  if (totemSlot != -1 && mc.player.getInventory().getItem(this.sliderSetting.getValueInt() - 1).getItem() != Items.TOTEM_OF_UNDYING) {
                     switch ((Offhand.SwapMode)this.swapMode.getValue()) {
                        case ClickSlot:
                           mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, totemSlot, 0, ContainerInput.PICKUP, mc.player);
                           mc.gameMode
                              .handleContainerInput(mc.player.containerMenu.containerId, this.sliderSetting.getValueInt() - 1 + 36, 0, ContainerInput.PICKUP, mc.player);
                           mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, totemSlot, 0, ContainerInput.PICKUP, mc.player);
                           EntityUtil.syncInventory();
                           break;
                        case OffhandSwap:
                           mc.gameMode
                              .handleContainerInput(mc.player.containerMenu.containerId, totemSlot, this.sliderSetting.getValueInt() - 1, ContainerInput.SWAP, mc.player);
                           EntityUtil.syncInventory();
                           break;
                        case Pick:
                        case PacketSwap:
                           int old = mc.player.getInventory().getSelectedSlot();
                           InventoryUtil.switchToSlot(this.sliderSetting.getValueInt() - 1);
                           InventoryView.pickMenuSlot(totemSlot);
                           InventoryUtil.switchToSlot(old);
                     }

                     if (switchMainHandTotem
                        && (!this.safe.getValue() || unsafe)
                        && (this.sliderSetting.getValueInt() - 1 != mc.player.getInventory().getSelectedSlot() || this.forceUpdate.getValue())) {
                        InventoryUtil.switchToSlot(this.sliderSetting.getValueInt() - 1);
                     }

                     this.timer.reset();
                     return;
                  }
               }

               if (this.safe.getValue()) {
                  if (unsafe) {
                     if (!this.mainHandTotem.getValue() || !switchMainHandTotem) {
                        this.swapToOffhand(Items.TOTEM_OF_UNDYING);
                        this.timer.reset();
                        return;
                     }

                     int hotBarSlot = InventoryUtil.findItem(Items.TOTEM_OF_UNDYING);
                     if (hotBarSlot != -1 && (hotBarSlot != mc.player.getInventory().getSelectedSlot() || this.forceUpdate.getValue())) {
                        InventoryUtil.switchToSlot(hotBarSlot);
                     }
                  }
               } else if (this.mainHandTotem.getValue() && switchMainHandTotem) {
                  int hotBarSlot = InventoryUtil.findItem(Items.TOTEM_OF_UNDYING);
                  if (hotBarSlot != -1 && (hotBarSlot != mc.player.getInventory().getSelectedSlot() || this.forceUpdate.getValue())) {
                     InventoryUtil.switchToSlot(hotBarSlot);
                  }
               }

               if ((
                     this.gapOnSword.getValue() && mc.player.getMainHandItem().getItem().builtInRegistryHolder().is(ItemTags.SWORDS)
                        || this.always.getValue()
                           && mc.player.getMainHandItem().getItem() != Items.GOLDEN_APPLE
                           && mc.player.getMainHandItem().getItem() != Items.ENCHANTED_GOLDEN_APPLE
                        || this.gapOnPick.getValue() && mc.player.getMainHandItem().getItem().builtInRegistryHolder().is(ItemTags.PICKAXES)
                        || this.gapOnTotem.getValue() && mc.player.getMainHandItem().getItem() == Items.TOTEM_OF_UNDYING
                  )
                  && mc.options.keyUse.isDown()
                  && this.gapSwitch.getValue()) {
                  this.swapToOffhand(Items.GOLDEN_APPLE);
                  this.timer.reset();
               } else {
                  EnumSetting<Offhand.OffhandItem> item = this.enumSetting;
                  Offhand.OffhandItem i = item.getValue();
                  if (i == Offhand.OffhandItem.Shield) {
                     this.swapToOffhand(Items.SHIELD);
                     this.timer.reset();
                  } else if (i == Offhand.OffhandItem.Chorus) {
                     this.swapToOffhand(Items.CHORUS_FRUIT);
                     this.timer.reset();
                  } else if (i == Offhand.OffhandItem.Crystal) {
                     this.swapToOffhand(Items.END_CRYSTAL);
                     this.timer.reset();
                  } else if (i == Offhand.OffhandItem.Totem) {
                     this.swapToOffhand(Items.TOTEM_OF_UNDYING);
                     this.timer.reset();
                  } else if (i == Offhand.OffhandItem.Gapple) {
                     this.swapToOffhand(Items.GOLDEN_APPLE);
                     this.timer.reset();
                  }
               }
            }
         }
      }
   }

   private boolean isSmartMode() {
      return this.enumSetting.is(Offhand.OffhandItem.Smart);
   }

   private boolean hasMaceDogNearby() {
      if (this.maceDog.getValue() && FlowerClient.MACE_DOG != null) {
         double rangeSq = this.maceDogRange.getValue() * this.maceDogRange.getValue();

         for (Player player : mc.level.players()) {
            if (player != mc.player
               && player.isAlive()
               && !player.isSpectator()
               && FlowerClient.MACE_DOG.contains(player.getGameProfile().name())
               && mc.player.distanceToSqr(player) <= rangeSq) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private boolean hasMaceEnemyNearby() {
      double rangeSq = this.maceRange.getValue() * this.maceRange.getValue();

      for (Player player : mc.level.players()) {
         if (player != mc.player
            && player.isAlive()
            && !player.isSpectator()
            && !FlowerClient.FRIEND.isFriend(player)
            && mc.player.distanceToSqr(player) <= rangeSq
            && (player.getMainHandItem().is(Items.MACE) || player.getOffhandItem().is(Items.MACE))) {
            return true;
         }
      }

      return false;
   }

   private void updateSmartOffhand() {
      if (this.isOn() && !nullCheck() && this.isSmartMode() && mc.getConnection() != null) {
         if (EntityUtil.inInventory() || this.isPickSwapMode()) {
            Item desired = this.getDesiredOffhandItem();
            boolean danger = desired == Items.TOTEM_OF_UNDYING;
            if (danger || this.timer.passed(this.delay.getValueInt())) {
               if (danger && this.swapPending && this.item2 != desired) {
                  this.swapPending = false;
                  this.item2 = Items.AIR;
               }

               this.swapToOffhand(desired);
               this.timer.reset();
            }
         }
      }
   }

   private Item getDesiredOffhandItem() {
      MobEffectInstance resistance = mc.player.getEffect(MobEffects.RESISTANCE);
      boolean turtleEffect = resistance != null && resistance.getAmplifier() >= 2;
      boolean danger = this.hasMaceDogNearby()
         || CrystalBot.INSTANCE == null
         || !CrystalBot.INSTANCE.isOn()
         || this.smartOffhandSafety
            .needsTotem(
               EntityUtil.getHealth(mc.player),
               this.smartHealth.getValue(),
               turtleEffect,
               resistance != null && resistance.isInfiniteDuration(),
               resistance == null ? 0 : resistance.getDuration(),
               this.turtleTime.getValue(),
               this.hasMaceEnemyNearby(),
               this.popTime.getValue()
            );
      return danger ? Items.TOTEM_OF_UNDYING : Items.END_CRYSTAL;
   }

   private void swapToOffhand(Item item) {
      int itemSlot = item == Items.GOLDEN_APPLE ? this.findGoldenAppleSlot() : this.findItemInventorySlot(item);
      if (itemSlot != -1) {
         switch ((Offhand.SwapMode)this.swapMode.getValue()) {
            case ClickSlot:
               mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, itemSlot, 0, ContainerInput.PICKUP, mc.player);
               mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 45, 0, ContainerInput.PICKUP, mc.player);
               mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, itemSlot, 0, ContainerInput.PICKUP, mc.player);
               EntityUtil.syncInventory();
               break;
            case OffhandSwap:
               mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, itemSlot, 40, ContainerInput.SWAP, mc.player);
               EntityUtil.syncInventory();
               break;
            case Pick:
            case PacketSwap:
               if (this.swapPending) {
                  if (mc.player.getOffhandItem().getItem() == this.item2) {
                     this.swapPending = false;
                     this.item2 = Items.AIR;
                     return;
                  }

                  if (!this.timer2.passed(this.packetConfirm.getValueInt())) {
                     return;
                  }

                  this.swapPending = false;
               }

               InventoryView.pickMenuSlot(itemSlot);
               mc.getConnection().send(new ServerboundPlayerActionPacket(Action.SWAP_ITEM_WITH_OFFHAND, new BlockPos(0, 0, 0), Direction.DOWN, 0));
               InventoryView.pickMenuSlot(itemSlot);
               this.swapPending = true;
               this.item2 = item;
               this.timer2.reset();
         }
      }
   }

   private boolean isPickSwapMode() {
      return this.swapMode.is(Offhand.SwapMode.Pick) || this.swapMode.is(Offhand.SwapMode.PacketSwap);
   }

   private int findGoldenAppleSlot() {
      return this.findItemInventorySlot(Items.ENCHANTED_GOLDEN_APPLE) != -1
         ? this.findItemInventorySlot(Items.ENCHANTED_GOLDEN_APPLE)
         : this.findItemInventorySlot(Items.GOLDEN_APPLE);
   }

   @Override
   public String getInfo() {
      return this.enumSetting.getValue().name();
   }

   public int findItemInventorySlot(Item item) {
      if (mc.player.getOffhandItem().getItem() == Items.GOLDEN_APPLE && item == Items.GOLDEN_APPLE) {
         return -1;
      }

      if (mc.player.getOffhandItem().getItem() != Items.ENCHANTED_GOLDEN_APPLE || item != Items.GOLDEN_APPLE && item != Items.ENCHANTED_GOLDEN_APPLE) {
         if (item == mc.player.getOffhandItem().getItem()) {
            return -1;
         }

         switch ((Offhand.SwapMode)this.swapMode.getValue()) {
            case ClickSlot:
            case OffhandSwap:
               for (int i = 44; i >= 0; i--) {
                  ItemStack stack = mc.player.getInventory().getItem(i);
                  if (stack.getItem() == item) {
                     return i < 9 ? i + 36 : i;
                  }
               }
               break;
            case Pick:
            case PacketSwap:
               for (int ixx = 35; ixx >= 0; ixx--) {
                  ItemStack s = mc.player.getInventory().getItem(ixx);
                  if (s.getItem() == item) {
                     return ixx;
                  }
               }
         }

         return -1;
      } else {
         return -1;
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "Offhand";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.enumSetting == setting) {
         return "item";
      } else if (this.smartHealth == setting) {
         return "smartHealth";
      } else if (this.turtleTime == setting) {
         return "turtleTime";
      } else if (this.maceRange == setting) {
         return "maceRange";
      } else if (this.popTime == setting) {
         return "popTime";
      } else if (this.maceDog == setting) {
         return "maceDog";
      } else if (this.maceDogRange == setting) {
         return "maceDogRange";
      } else if (this.antiMiss == setting) {
         return "antiMiss";
      } else if (this.antiMissRange == setting) {
         return "antiMissRange";
      } else if (this.antiMissCount == setting) {
         return "antiMissCount";
      } else if (this.safe == setting) {
         return "safe";
      } else if (this.safeHealth == setting) {
         return "safeHealth";
      } else if (this.lethalCrystal == setting) {
         return "lethalCrystal";
      } else if (this.gapSwitch == setting) {
         return "gapSwitch";
      } else if (this.always == setting) {
         return "always";
      } else if (this.gapOnTotem == setting) {
         return "gapOnTotem";
      } else if (this.gapOnSword == setting) {
         return "gapOnSword";
      } else if (this.gapOnPick == setting) {
         return "gapOnPick";
      } else if (this.mainHandTotem == setting) {
         return "mainHandTotem";
      } else if (this.sliderSetting == setting) {
         return "slot";
      } else if (this.forceUpdate == setting) {
         return "forceUpdate";
      } else if (this.withOffhand == setting) {
         return "withOffhand";
      } else if (this.swapMode == setting) {
         return "swapMode";
      } else if (this.packetConfirm == setting) {
         return "packetConfirm";
      } else if (this.delay == setting) {
         return "delay";
      } else {
         return this.timing == setting ? "timing" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum OffhandItem {
      None,
      Totem,
      Crystal,
      Gapple,
      Shield,
      Chorus,
      Smart;
   }

   public enum SwapMode {
      ClickSlot,
      OffhandSwap,
      Pick,
      PacketSwap;
   }
}

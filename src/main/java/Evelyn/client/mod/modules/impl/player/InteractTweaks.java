package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.combat.MaceTempo;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EnderChestBlock;

public class InteractTweaks extends Module {
   public static InteractTweaks INSTANCE;
   public final BooleanSetting noEntityTrace = this.add(new BooleanSetting("NoEntityTrace", true).setParent());
   public final BooleanSetting onlyPickaxe = this.add(new BooleanSetting("OnlyPickaxe", true, this.noEntityTrace::isOpen));
   public final BooleanSetting multiTask = this.add(new BooleanSetting("MultiTask", true));
   public final BooleanSetting respawn = this.add(new BooleanSetting("Respawn", true));
   public final BooleanSetting ghostHand = this.add(new BooleanSetting("IgnoreBedrock", false));
   private final BooleanSetting booleanSetting = this.add(new BooleanSetting("NoMineAbort", false));
   private final BooleanSetting booleanSetting2 = this.add(new BooleanSetting("NoMineReset", false));
   private final BooleanSetting booleanSetting3 = this.add(new BooleanSetting("NoMineDelay", false));
   private final BooleanSetting noInteract = this.add(new BooleanSetting("NoInteract", false));
   public final BooleanSetting pickaxeSwitch = this.add(new BooleanSetting("SwitchEat", false).setParent());
   public final BooleanSetting allowSword = this.add(new BooleanSetting("Sword", true, this.pickaxeSwitch::isOpen));
   public final BooleanSetting allowPickaxe = this.add(new BooleanSetting("Pickaxe", true, this.pickaxeSwitch::isOpen));
   public final BooleanSetting allowCrystal = this.add(new BooleanSetting("Crystal", true, this.pickaxeSwitch::isOpen));
   public final BooleanSetting allowTotem = this.add(new BooleanSetting("Totem", true, this.pickaxeSwitch::isOpen));
   private final BooleanSetting booleanSetting4;
   public final SliderSetting blockRange;
   public final SliderSetting entityRange;
   private final SliderSetting delay;
   private final BooleanSetting autoGapple;
   private final SliderSetting gappleHealth;
   private final BooleanSetting gappleOffhand;
   private final SliderSetting gappleCooldown;
   private final SliderSetting gappleTimeout;
   private final SliderSetting effectWait;
   public boolean isActive;
   private boolean pickaxeSwitched;
   private int pickaxeSavedSlot;
   private boolean eatingGapple;
   private boolean waitingForEffect;
   private int gappleSavedSlot;
   private boolean useKeyWasDown;
   private int cooldownTicks;
   private int eatingTicks;
   private int effectWaitTicks;
   private boolean hadAbsorptionBefore;
   private float absorptionBefore;
   private int gappleCountBefore;

   public InteractTweaks() {
      super("InteractTweaks", Module.Category.Player);
      MaceTempo.installEat(this);
      this.booleanSetting4 = this.add(new BooleanSetting("Reach", false));
      this.blockRange = this.add(
         new SliderSetting(
            "BlockRange",
            5.0,
            0.0,
            15.0,
            0.1,
            this.booleanSetting4::getValue
         )
      );
      this.entityRange = this.add(
         new SliderSetting(
            "EntityRange",
            5.0,
            0.0,
            15.0,
            0.1,
            this.booleanSetting4::getValue
         )
      );
      this.delay = this.add(
         new SliderSetting(
            "UseDelay",
            4.0,
            0.0,
            4.0,
            1.0
         )
      );
      this.autoGapple = this.add(new BooleanSetting("AutoGapple", false).setParent());
      this.gappleHealth = this.add(
         new SliderSetting(
            "Health",
            10.0,
            1.0,
            20.0,
            0.5,
            this.autoGapple::isOpen
         )
      );
      this.gappleOffhand = this.add(new BooleanSetting("Offhand", true, this.autoGapple::isOpen));
      this.gappleCooldown = this.add(
         new SliderSetting(
               "Cooldown",
               20.0,
               0.0,
               60.0,
               1.0,
               this.autoGapple::isOpen
            )
            .setSuffix("tick")
      );
      this.gappleTimeout = this.add(
         new SliderSetting(
               "Timeout",
               60.0,
               30.0,
               100.0,
               1.0,
               this.autoGapple::isOpen
            )
            .setSuffix("tick")
      );
      this.effectWait = this.add(
         new SliderSetting(
               "EffectWait",
               5.0,
               0.0,
               20.0,
               1.0,
               this.autoGapple::isOpen
            )
            .setSuffix("tick")
      );
      this.pickaxeSwitched = false;
      this.pickaxeSavedSlot = 0;
      this.eatingGapple = false;
      this.waitingForEffect = false;
      this.gappleSavedSlot = -1;
      this.useKeyWasDown = false;
      this.cooldownTicks = 0;
      this.eatingTicks = 0;
      this.effectWaitTicks = 0;
      this.hadAbsorptionBefore = false;
      this.absorptionBefore = 0.0F;
      this.gappleCountBefore = -1;
      this.setChinese("交互调整");
      INSTANCE = this;
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!nullCheck()) {
         if (this.cooldownTicks > 0) {
            this.cooldownTicks--;
         }

         if (this.respawn.getValue()
            && mc.screen instanceof DeathScreen
            && (Evelyn.client.mod.modules.impl.exploit.InPlaceRespawn.INSTANCE == null || Evelyn.client.mod.modules.impl.exploit.InPlaceRespawn.INSTANCE.isOff())) {
            mc.player.respawn();
            mc.setScreen(null);
         }

         if (mc.rightClickDelay <= 4 - this.delay.getValueInt()) {
            mc.rightClickDelay = 0;
         }

         if (!this.handleAutoGapple()) {
            this.handleSwitchEat();
         }
      }
   }

   private boolean handleAutoGapple() {
      if (this.autoGapple.getValue()) {
         if (this.waitingForEffect) {
            this.effectWaitTicks++;
            if (this.effectWaitTicks >= this.effectWait.getValueInt()) {
               this.stopAutoGapple(true);
               return false;
            } else {
               return true;
            }
         } else {
            if (this.eatingGapple) {
               this.continueEatingGapple();
               return true;
            }

            if (this.cooldownTicks > 0) {
               return true;
            }

            float health = mc.player.getHealth() + mc.player.getAbsorptionAmount();
            return health <= this.gappleHealth.getValue() && this.hasGappleAvailable() ? this.startEatingGapple() : false;
         }
      } else {
         if (this.eatingGapple || this.waitingForEffect) {
            this.stopAutoGapple(false);
         }

         return false;
      }
   }

   private boolean startEatingGapple() {
      this.hadAbsorptionBefore = mc.player.hasEffect(MobEffects.ABSORPTION);
      this.absorptionBefore = mc.player.getAbsorptionAmount();
      this.gappleCountBefore = this.countGapples();
      this.useKeyWasDown = mc.options.keyUse.isDown();
      this.eatingTicks = 0;
      if (this.gappleOffhand.getValue() && this.isGappleItem(mc.player.getOffhandItem().getItem())) {
         this.eatingGapple = true;
         this.gappleSavedSlot = -1;
         mc.options.keyUse.setDown(true);
         mc.gameMode.useItem(mc.player, InteractionHand.OFF_HAND);
         return true;
      }

      if (this.isGappleItem(mc.player.getMainHandItem().getItem())) {
         this.eatingGapple = true;
         this.gappleSavedSlot = -1;
         mc.options.keyUse.setDown(true);
         mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
         return true;
      }

      int gappleSlot = this.findGappleSlot();
      if (gappleSlot == -1) {
         return false;
      }

      this.gappleSavedSlot = mc.player.getInventory().getSelectedSlot();
      InventoryUtil.switchToSlot(gappleSlot);
      this.eatingGapple = true;
      mc.options.keyUse.setDown(true);
      mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
      return true;
   }

   private void continueEatingGapple() {
      this.eatingTicks++;
      if (this.isGappleEatingComplete()) {
         this.eatingGapple = false;
         this.waitingForEffect = true;
         this.effectWaitTicks = 0;
         mc.options.keyUse.setDown(false);
         if (this.gappleSavedSlot != -1 && this.gappleSavedSlot != mc.player.getInventory().getSelectedSlot()) {
            InventoryUtil.switchToSlot(this.gappleSavedSlot);
            this.gappleSavedSlot = -1;
         }
      } else if (this.eatingTicks >= this.gappleTimeout.getValueInt()) {
         this.stopAutoGapple(true);
      } else {
         boolean mainHandGapple = this.isGappleItem(mc.player.getMainHandItem().getItem());
         boolean offHandGapple = this.gappleOffhand.getValue() && this.isGappleItem(mc.player.getOffhandItem().getItem());
         if (!mainHandGapple && !offHandGapple) {
            int gappleSlot = this.findGappleSlot();
            if (gappleSlot == -1) {
               this.stopAutoGapple(false);
               return;
            }

            InventoryUtil.switchToSlot(gappleSlot);
         }

         mc.options.keyUse.setDown(true);
         if (!mc.player.isUsingItem()) {
            InteractionHand hand = offHandGapple ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            mc.gameMode.useItem(mc.player, hand);
         }
      }
   }

   private boolean isGappleEatingComplete() {
      if (this.eatingTicks < 10) {
         return false;
      } else if (this.gappleCountBefore >= 0 && this.countGapples() < this.gappleCountBefore) {
         return true;
      } else if (this.eatingTicks >= 28 && !mc.player.isUsingItem()) {
         boolean hasAbsorption = mc.player.hasEffect(MobEffects.ABSORPTION);
         float currentAbsorption = mc.player.getAbsorptionAmount();
         return !this.hadAbsorptionBefore && hasAbsorption ? true : this.hadAbsorptionBefore && hasAbsorption && currentAbsorption > this.absorptionBefore;
      } else {
         return false;
      }
   }

   private void stopAutoGapple(boolean setCooldown) {
      if (setCooldown) {
         this.cooldownTicks = this.gappleCooldown.getValueInt();
      }

      if (this.gappleSavedSlot != -1 && mc.player != null && this.gappleSavedSlot != mc.player.getInventory().getSelectedSlot()) {
         InventoryUtil.switchToSlot(this.gappleSavedSlot);
      }

      if (!this.useKeyWasDown) {
         mc.options.keyUse.setDown(false);
      }

      this.eatingGapple = false;
      this.waitingForEffect = false;
      this.gappleSavedSlot = -1;
      this.useKeyWasDown = false;
      this.eatingTicks = 0;
      this.effectWaitTicks = 0;
      this.hadAbsorptionBefore = false;
      this.absorptionBefore = 0.0F;
      this.gappleCountBefore = -1;
   }

   private int countGapples() {
      int count = 0;

      for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
         ItemStack stack = mc.player.getInventory().getItem(i);
         if (this.isGappleItem(stack.getItem())) {
            count += stack.getCount();
         }
      }

      return count;
   }

   private int findGappleSlot() {
      int slot = InventoryUtil.findItem(Items.ENCHANTED_GOLDEN_APPLE);
      if (slot == -1) {
         slot = InventoryUtil.findItem(Items.GOLDEN_APPLE);
      }

      return slot;
   }

   private boolean isGappleItem(Item item) {
      return item == Items.ENCHANTED_GOLDEN_APPLE || item == Items.GOLDEN_APPLE;
   }

   private boolean hasGappleAvailable() {
      if (this.gappleOffhand.getValue() && this.isGappleItem(mc.player.getOffhandItem().getItem())) {
         return true;
      } else {
         return this.isGappleItem(mc.player.getMainHandItem().getItem()) ? true : this.findGappleSlot() != -1;
      }
   }

   private void handleSwitchEat() {
      if (!this.pickaxeSwitch.getValue()) {
         if (this.pickaxeSwitched) {
            InventoryUtil.switchToSlot(this.pickaxeSavedSlot);
            this.pickaxeSwitched = false;
         }
      } else if (this.pickaxeSwitched) {
         if (mc.options.keyUse.isDown()) {
            if (!this.isGappleItem(mc.player.getMainHandItem().getItem())) {
               int gappleSlot = this.findGappleSlot();
               if (gappleSlot != -1) {
                  InventoryUtil.switchToSlot(gappleSlot);
               } else {
                  InventoryUtil.switchToSlot(this.pickaxeSavedSlot);
                  this.pickaxeSwitched = false;
               }
            }
         } else {
            InventoryUtil.switchToSlot(this.pickaxeSavedSlot);
            this.pickaxeSwitched = false;
         }
      } else {
         Item mainItem = mc.player.getMainHandItem().getItem();
         boolean canSwitch = MaceTempo.canSwitch(
            mainItem.builtInRegistryHolder().is(ItemTags.PICKAXES) && this.allowPickaxe.getValue()
               || mainItem.builtInRegistryHolder().is(ItemTags.SWORDS) && this.allowSword.getValue()
               || mainItem == Items.END_CRYSTAL && this.allowCrystal.getValue()
               || mainItem == Items.TOTEM_OF_UNDYING && this.allowTotem.getValue(),
            mainItem
         );
         if (canSwitch && mc.options.keyUse.isDown()) {
            if (!this.isGappleItem(mc.player.getOffhandItem().getItem())) {
               int gappleSlot = this.findGappleSlot();
               if (gappleSlot != -1) {
                  this.pickaxeSavedSlot = mc.player.getInventory().getSelectedSlot();
                  this.pickaxeSwitched = true;
                  InventoryUtil.switchToSlot(gappleSlot);
               }
            }
         }
      }
   }

   @EventListener
   public void onPacket(PacketEvent.Send event) {
      if (!nullCheck()) {
         if (this.noInteract.getValue() && event.getPacket() instanceof ServerboundUseItemOnPacket packet) {
            Block block = mc.level.getBlockState(packet.getHitResult().getBlockPos()).getBlock();
            if (!mc.player.isShiftKeyDown() && (block instanceof ChestBlock || block instanceof EnderChestBlock || block instanceof AnvilBlock)) {
               event.cancel();
            }
         }
      }
   }

   @Override
   public void onDisable() {
      this.isActive = false;
      if (this.eatingGapple || this.waitingForEffect) {
         this.stopAutoGapple(false);
      }

      if (this.pickaxeSwitched && mc.player != null) {
         InventoryUtil.switchToSlot(this.pickaxeSavedSlot);
         this.pickaxeSwitched = false;
      }

      this.cooldownTicks = 0;
   }

   @Override
   public String getInfo() {
      if (this.eatingGapple) {
         return "Eating " + this.eatingTicks + "t";
      } else if (this.waitingForEffect) {
         return "Wait " + this.effectWaitTicks + "/" + this.effectWait.getValueInt();
      } else {
         return this.cooldownTicks > 0 ? "CD:" + this.cooldownTicks : null;
      }
   }

   public boolean shouldPauseCombat() {
      if (!this.isOn()) {
         return false;
      }

      boolean autoGapplePause = this.autoGapple.getValue() && (this.eatingGapple || this.waitingForEffect);
      boolean switchEatPause = this.pickaxeSwitch.getValue() && this.pickaxeSwitched;
      return autoGapplePause || switchEatPause;
   }

   public boolean isAutoEating() {
      return this.eatingGapple || this.waitingForEffect;
   }

   public int getCooldownTicks() {
      return this.cooldownTicks;
   }

   public boolean reach() {
      return this.isOn() && this.booleanSetting4.getValue();
   }

   public boolean noAbort() {
      return this.isOn() && this.booleanSetting.getValue() && !mc.options.keyUse.isDown();
   }

   public boolean noReset() {
      return this.isOn() && this.booleanSetting2.getValue();
   }

   public boolean noDelay() {
      return this.isOn() && this.booleanSetting3.getValue();
   }

   public boolean multiTask() {
      return this.isOn() && this.multiTask.getValue();
   }

   public boolean noEntityTrace() {
      if (this.isOff() || !this.noEntityTrace.getValue()) {
         return false;
      }

      if (!this.onlyPickaxe.getValue()) {
         return true;
      }

      Item mainItem = mc.player.getMainHandItem().getItem();
      return mainItem.builtInRegistryHolder().is(ItemTags.PICKAXES) || mc.player.isUsingItem() && !mainItem.builtInRegistryHolder().is(ItemTags.SWORDS);
   }

   public boolean ghostHand() {
      return this.isOn() && this.ghostHand.getValue() && !mc.options.keyUse.isDown() && !mc.options.keyShift.isDown();
   }

   @Override
   public String flowerConfigClassId() {
      return "InteractTweaks";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.noEntityTrace == setting) {
         return "noEntityTrace";
      } else if (this.onlyPickaxe == setting) {
         return "onlyPickaxe";
      } else if (this.multiTask == setting) {
         return "multiTask";
      } else if (this.respawn == setting) {
         return "respawn";
      } else if (this.ghostHand == setting) {
         return "ghostHand";
      } else if (this.booleanSetting == setting) {
         return "noAbort";
      } else if (this.booleanSetting2 == setting) {
         return "noReset";
      } else if (this.booleanSetting3 == setting) {
         return "noDelay";
      } else if (this.noInteract == setting) {
         return "noInteract";
      } else if (this.pickaxeSwitch == setting) {
         return "pickaxeSwitch";
      } else if (this.allowSword == setting) {
         return "allowSword";
      } else if (this.allowPickaxe == setting) {
         return "allowPickaxe";
      } else if (this.allowCrystal == setting) {
         return "allowCrystal";
      } else if (this.allowTotem == setting) {
         return "allowTotem";
      } else if (this.booleanSetting4 == setting) {
         return "reach";
      } else if (this.blockRange == setting) {
         return "blockRange";
      } else if (this.entityRange == setting) {
         return "entityRange";
      } else if (this.delay == setting) {
         return "delay";
      } else if (this.autoGapple == setting) {
         return "autoGapple";
      } else if (this.gappleHealth == setting) {
         return "gappleHealth";
      } else if (this.gappleOffhand == setting) {
         return "gappleOffhand";
      } else if (this.gappleCooldown == setting) {
         return "gappleCooldown";
      } else if (this.gappleTimeout == setting) {
         return "gappleTimeout";
      } else {
         return this.effectWait == setting ? "effectWait" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

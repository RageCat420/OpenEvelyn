package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.InteractItemEvent;
import Evelyn.client.api.events.impl.KeyboardInputEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.player.InputCompatibility;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.LinkedList;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

public class NoSlow extends Module {
   public static NoSlow INSTANCE;
   final Queue<ServerboundContainerClickPacket> storedClicks = new LinkedList<>();
   final AtomicBoolean pause = new AtomicBoolean();
   private final EnumSetting<NoSlow.Mode> mode = this.add(new EnumSetting<>("Mode", NoSlow.Mode.Vanilla));
   private final BooleanSetting booleanSetting = this.add(new BooleanSetting("SoulSand", true));
   private final BooleanSetting sneak = this.add(new BooleanSetting("Sneak", false));
   private final BooleanSetting booleanSetting2 = this.add(new BooleanSetting("Climb", false));
   private final BooleanSetting gui = this.add(new BooleanSetting("Gui", true));
   private final BooleanSetting allowSneak = this.add(new BooleanSetting("AllowSneak", false, this.gui::getValue));
   private final EnumSetting<NoSlow.Bypass> clickBypass = this.add(new EnumSetting<>("GuiMoveBypass", NoSlow.Bypass.None));
   private final EnumSetting<NoSlow.GrimTickSpeed> grimTickSpeed = this.add(
      new EnumSetting<>("GT Speed", NoSlow.GrimTickSpeed.NORMAL, () -> this.mode.is(NoSlow.Mode.GrimTick))
   );
   private final BooleanSetting grimTickFood = this.add(new BooleanSetting("GT Food", true, () -> this.mode.is(NoSlow.Mode.GrimTick)));
   private final BooleanSetting grimTickBow = this.add(new BooleanSetting("GT Bow", true, () -> this.mode.is(NoSlow.Mode.GrimTick)));
   private final BooleanSetting grimTickCrossbow = this.add(new BooleanSetting("GT Crossbow", true, () -> this.mode.is(NoSlow.Mode.GrimTick)));
   boolean using = false;
   int delay = 0;
   private NoSlow.GrimStep grimStep = NoSlow.GrimStep.NONE;
   private int grimEatEndTicks = 0;
   private final Queue<Packet<?>> queue = new ConcurrentLinkedQueue<>();
   private boolean grimTickActive = false;
   private boolean grimTickWaiting = false;
   private int grimTickCountdown = 0;
   private static final int NO_DELAY = 0;

   public NoSlow() {
      super("NoSlow", Module.Category.Movement);
      this.setChinese("无减速");
      INSTANCE = this;
   }

   private static float computeAxis(boolean positive, boolean negative) {
      if (positive == negative) {
         return 0.0F;
      } else {
         return positive ? 1.0F : -1.0F;
      }
   }

   @Override
   public String getInfo() {
      return this.mode.is(NoSlow.Mode.GrimTick) ? "GrimTick-" + this.grimTickSpeed.getValue().name() : this.mode.getValue().name();
   }

   private boolean isConsumableAnimation(ItemUseAnimation useAction) {
      return useAction == ItemUseAnimation.EAT || useAction == ItemUseAnimation.DRINK;
   }

   private boolean isHoldingFastConsumable() {
      if (mc.player == null) {
         return false;
      }

      ItemStack mainHandItem = mc.player.getMainHandItem();
      ItemStack offhandItem = mc.player.getOffhandItem();
      return mainHandItem.is(Items.GOLDEN_APPLE)
         || offhandItem.is(Items.GOLDEN_APPLE)
         || mainHandItem.is(Items.ENCHANTED_GOLDEN_APPLE)
         || offhandItem.is(Items.ENCHANTED_GOLDEN_APPLE)
         || mainHandItem.is(Items.POTION)
         || offhandItem.is(Items.POTION);
   }

   private void flushGrimQueue() {
      this.grimStep = NoSlow.GrimStep.NONE;

      while (!this.queue.isEmpty()) {
         Packet<?> p = this.queue.poll();
         if (p != null && mc.getConnection() != null) {
            mc.getConnection().send(p);
         }
      }

      if (mc.getConnection() != null) {
         mc.getConnection().send(new ServerboundPlayerActionPacket(Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
      }
   }

   public boolean isGrimWorking() {
      return this.grimStep != NoSlow.GrimStep.NONE;
   }

   public boolean handleGrimSlowdown() {
      if (mc.player != null && mc.player.getUseItem() != null) {
         ItemUseAnimation activeUseAction = mc.player.getUseItem().getUseAnimation();
         if (this.isConsumableAnimation(activeUseAction) && mc.player.getUseItemRemainingTicks() > 0) {
            InteractionHand oppositeHand = mc.player.getUsedItemHand() == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            if (this.isConsumableAnimation(mc.player.getItemInHand(oppositeHand).getUseAnimation())) {
               return false;
            }

            if (this.grimStep != NoSlow.GrimStep.EATING) {
               mc.options.keyUse.setDown(false);
            }

            if (this.grimStep == NoSlow.GrimStep.NONE) {
               this.grimStep = NoSlow.GrimStep.CANCEL_C0F;
               boolean isInventoryOpenServerSide = mc.player.containerMenu != mc.player.inventoryMenu;
               if (isInventoryOpenServerSide) {
                  mc.getConnection().send(new ServerboundContainerClosePacket(mc.player.containerMenu.containerId));
               }

               return false;
            } else if (this.grimStep == NoSlow.GrimStep.EATING) {
               mc.player.setSprinting(true);
               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean isHoldingConsumable() {
      if (mc.player == null) {
         return false;
      }

      ItemStack mainHandItem = mc.player.getMainHandItem();
      ItemStack offhandItem = mc.player.getOffhandItem();
      return mainHandItem.is(Items.GOLDEN_APPLE)
         || offhandItem.is(Items.GOLDEN_APPLE)
         || mainHandItem.is(Items.ENCHANTED_GOLDEN_APPLE)
         || offhandItem.is(Items.ENCHANTED_GOLDEN_APPLE)
         || mainHandItem.is(Items.POTION)
         || offhandItem.is(Items.POTION);
   }

   private boolean isHoldingItem(Item item) {
      if (mc.player == null) {
         return false;
      }

      ItemStack mainHandItem = mc.player.getMainHandItem();
      ItemStack offhandItem = mc.player.getOffhandItem();
      return mainHandItem.is(item) || offhandItem.is(item);
   }

   private void resetGrimTickState() {
      this.grimTickActive = false;
      this.grimTickWaiting = false;
      this.grimTickCountdown = 0;
   }

   public boolean handleGrimTickSlowdown() {
      if (mc.player == null) {
         return false;
      }

      if (!mc.player.isUsingItem()) {
         return false;
      }

      if (!this.grimTickFood.getValue() && this.isHoldingConsumable()) {
         return false;
      }

      if (!this.grimTickBow.getValue() && this.isHoldingItem(Items.BOW)) {
         return false;
      }

      if (!this.grimTickCrossbow.getValue() && this.isHoldingItem(Items.CROSSBOW)) {
         return false;
      }

      if (this.isHoldingConsumable() && mc.player.getUseItemRemainingTicks() > 30) {
         return false;
      }

      int remainingTicks = mc.player.getUseItemRemainingTicks();
      boolean shouldCancelSlow = this.grimTickSpeed.getValue().shouldCancelSlowdown(remainingTicks);
      if (shouldCancelSlow) {
         if (!this.grimTickActive) {
            this.grimTickWaiting = true;
            this.grimTickCountdown = 0;
            this.grimTickActive = true;
            return false;
         }

         if (this.grimTickWaiting) {
            this.grimTickCountdown--;
            if (this.grimTickCountdown <= 0) {
               this.grimTickWaiting = false;
               mc.player.setSprinting(true);
               return true;
            } else {
               return false;
            }
         } else {
            mc.player.setSprinting(true);
            return true;
         }
      } else {
         this.grimTickActive = false;
         this.grimTickWaiting = false;
         this.grimTickCountdown = 0;
         return false;
      }
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.grimStep = NoSlow.GrimStep.NONE;
      this.grimEatEndTicks = 0;
      this.flushGrimQueue();
      this.resetGrimTickState();
   }

   private boolean isKeyDown(KeyMapping keyBinding) {
      if (mc.getWindow() == null) {
         return false;
      }

      Key boundKey = InputConstants.getKey(keyBinding.saveString());
      int keyCode = boundKey.getValue();
      if (keyCode != -1 && boundKey != InputConstants.UNKNOWN) {
         if (boundKey.getType() == Type.KEYSYM) {
            return InputConstants.isKeyDown(mc.getWindow(), keyCode);
         } else {
            return boundKey.getType() == Type.MOUSE ? GLFW.glfwGetMouseButton(mc.getWindow().handle(), keyCode) == 1 : false;
         }
      } else {
         return false;
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      this.using = mc.player.isUsingItem();
      this.delay--;
      if (this.using) {
         this.delay = 2;
      }

      if (this.using && !mc.player.isHandsBusy() && !mc.player.isFallFlying() && this.mode.is(NoSlow.Mode.NCP)) {
         mc.getConnection().send(new ServerboundSetCarriedItemPacket(mc.player.getInventory().getSelectedSlot()));
      }

      if (this.mode.is(NoSlow.Mode.Grim)) {
         if (this.grimStep != NoSlow.GrimStep.EATING) {
            this.grimEatEndTicks = 0;
         } else if (mc.player.isUsingItem()) {
            this.grimEatEndTicks = 0;
         } else {
            this.grimEatEndTicks++;
            if (this.grimEatEndTicks >= 5) {
               this.flushGrimQueue();
            }
         }
      }

      if (this.mode.is(NoSlow.Mode.GrimTick) && !mc.player.isUsingItem()) {
         this.resetGrimTickState();
      }

      if (this.gui.getValue() && !(mc.screen instanceof ChatScreen)) {
         for (KeyMapping k : new KeyMapping[]{mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight}) {
            k.setDown(this.isKeyDown(k));
         }

         mc.options.keyJump.setDown(this.isKeyDown(mc.options.keyJump));
         mc.options.keyUp.setDown(AutoWalk.INSTANCE.forward() || this.isKeyDown(mc.options.keyUp));
         mc.options.keySprint.setDown(Sprint.INSTANCE.isOn() && !Sprint.INSTANCE.inWater() || this.isKeyDown(mc.options.keySprint));
         if (this.allowSneak.getValue()) {
            mc.options.keyShift.setDown(this.isKeyDown(mc.options.keyShift));
         }
      }
   }

   @EventListener(priority = 100)
   public void keyboard(KeyboardInputEvent event) {
      if (this.sneak.getValue()) {
         event.cancel();
      }

      if (this.gui.getValue() && !(mc.screen instanceof ChatScreen)) {
         for (KeyMapping k : new KeyMapping[]{mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight}) {
            k.setDown(this.isKeyDown(k));
         }

         mc.options.keyJump.setDown(this.isKeyDown(mc.options.keyJump));
         mc.options.keyUp.setDown(AutoWalk.INSTANCE.forward() || this.isKeyDown(mc.options.keyUp));
         mc.options.keySprint.setDown(Sprint.INSTANCE.isOn() && !Sprint.INSTANCE.inWater() || this.isKeyDown(mc.options.keySprint));
         if (this.allowSneak.getValue()) {
            mc.options.keyShift.setDown(this.isKeyDown(mc.options.keyShift));
         }

         InputCompatibility.setForwardKey(mc.player.input, mc.options.keyUp.isDown());
         InputCompatibility.setBackwardKey(mc.player.input, mc.options.keyDown.isDown());
         InputCompatibility.setLeftKey(mc.player.input, mc.options.keyLeft.isDown());
         InputCompatibility.setRightKey(mc.player.input, mc.options.keyRight.isDown());
         InputCompatibility.setForward(mc.player.input, computeAxis(InputCompatibility.forwardKey(mc.player.input), InputCompatibility.backwardKey(mc.player.input)));
         InputCompatibility.setStrafe(mc.player.input, computeAxis(InputCompatibility.leftKey(mc.player.input), InputCompatibility.rightKey(mc.player.input)));
         InputCompatibility.setJumping(mc.player.input, mc.options.keyJump.isDown());
         InputCompatibility.setSneaking(mc.player.input, mc.options.keyShift.isDown());
      }
   }

   @EventListener
   public void onUse(InteractItemEvent event) {
      if (event.isPre()) {
         if (Evelyn.client.mod.modules.impl.exploit.BowSpam.INSTANCE != null && Evelyn.client.mod.modules.impl.exploit.BowSpam.INSTANCE.isOn()) {
            return;
         }

         if (this.delay > 0) {
            mc.rightClickDelay = 0;
            event.cancel();
         }
      }
   }

   @EventListener
   public void onPacketSend(PacketEvent.Send e) {
      if (!nullCheck()) {
         if (this.mode.is(NoSlow.Mode.Grim)) {
            Packet<?> packet = e.getPacket();
            if (packet instanceof ServerboundPongPacket && this.grimStep != NoSlow.GrimStep.NONE) {
               e.cancel();
               this.queue.add(packet);
               if (this.grimStep == NoSlow.GrimStep.CANCEL_C0F) {
                  this.grimStep = NoSlow.GrimStep.SWAP_HANDS;
                  mc.getConnection().send(new ServerboundPlayerActionPacket(Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
               }
            }

            if (packet instanceof ServerboundPlayerActionPacket actionPacket
               && actionPacket.getAction() == Action.RELEASE_USE_ITEM
               && this.grimStep == NoSlow.GrimStep.EATING) {
               this.flushGrimQueue();
            }
         }

         if (this.mode.is(NoSlow.Mode.Drop)
            && e.getPacket() instanceof ServerboundUseItemPacket packet
            && packet.getHand() == InteractionHand.MAIN_HAND
            && mc.player.getMainHandItem().getItem().components().has(DataComponents.FOOD)) {
            mc.getConnection().send(new ServerboundPlayerActionPacket(Action.DROP_ITEM, BlockPos.ZERO, Direction.DOWN));
         }

         if (MovementUtil.isMoving() && !this.pause.get()) {
            if (e.getPacket() instanceof ServerboundContainerClickPacket click) {
               switch ((NoSlow.Bypass)this.clickBypass.getValue()) {
                  case NCP:
                     if (mc.player.onGround()
                        && !mc.level
                           .getBlockCollisions(
                              mc.player,
                              mc.player
                                 .getBoundingBox()
                                 .move(0.0, 0.0656, 0.0)
                           )
                           .iterator()
                           .hasNext()) {
                        if (mc.player.isSprinting()) {
                           mc.getConnection()
                              .send(
                                 new ServerboundPlayerCommandPacket(
                                    mc.player, net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.STOP_SPRINTING
                                 )
                              );
                        }

                        mc.getConnection()
                           .send(
                              new Pos(
                                 mc.player.getX(),
                                 mc.player.getY() + 0.0656,
                                 mc.player.getZ(),
                                 false,
                                 MovementPackets.horizontalCollision()
                              )
                           );
                     }
                     break;
                  case NCP2:
                     if (mc.player.onGround()
                        && !mc.level
                           .getBlockCollisions(
                              mc.player,
                              mc.player
                                 .getBoundingBox()
                                 .move(0.0, 2.71875e-07, 0.0)
                           )
                           .iterator()
                           .hasNext()) {
                        if (mc.player.isSprinting()) {
                           mc.getConnection()
                              .send(
                                 new ServerboundPlayerCommandPacket(
                                    mc.player, net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.STOP_SPRINTING
                                 )
                              );
                        }

                        mc.getConnection()
                           .send(
                              new Pos(
                                 mc.player.getX(),
                                 mc.player.getY() + 2.71875e-07,
                                 mc.player.getZ(),
                                 false,
                                 MovementPackets.horizontalCollision()
                              )
                           );
                     }
                     break;
                  case Grim:
                     if (click.containerInput() != ContainerInput.PICKUP && click.containerInput() != ContainerInput.PICKUP_ALL) {
                        mc.getConnection().send(new ServerboundContainerClosePacket(0));
                     }
                     break;
                  case Delay:
                     this.storedClicks.add(click);
                     e.cancel();
               }
            }

            if (e.getPacket() instanceof ServerboundContainerClosePacket && this.clickBypass.is(NoSlow.Bypass.Delay)) {
               this.pause.set(true);

               while (!this.storedClicks.isEmpty()) {
                  mc.getConnection().send((Packet)this.storedClicks.poll());
               }

               this.pause.set(false);
            }
         }
      }
   }

   @EventListener
   public void onPacketReceive(PacketEvent.Receive e) {
      if (this.mode.is(NoSlow.Mode.Grim)) {
         Packet<?> packet = e.getPacket();
         if (packet instanceof ClientboundContainerSetSlotPacket && this.grimStep == NoSlow.GrimStep.SWAP_HANDS) {
            mc.options.keyUse.setDown(true);
            this.grimStep = NoSlow.GrimStep.EATING;
         }
      }
   }

   @EventListener
   public void onPacketSendPost(PacketEvent.Sent e) {
      if (e.getPacket() instanceof ServerboundContainerClickPacket && mc.player.isSprinting() && this.clickBypass.is(NoSlow.Bypass.NCP)) {
         mc.getConnection()
            .send(new ServerboundPlayerCommandPacket(mc.player, net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.START_SPRINTING));
      }
   }

   public boolean noSlow() {
      if (!this.isOn()) {
         return false;
      }

      if (this.mode.getValue() == NoSlow.Mode.None) {
         return false;
      }

      switch ((NoSlow.Mode)this.mode.getValue()) {
         case Vanilla:
         case NCP:
            return true;
         case Grim:
            return this.handleGrimSlowdown();
         case GrimTick:
            return this.handleGrimTickSlowdown();
         case Drop:
            return this.using;
         default:
            return false;
      }
   }

   public boolean soulSand() {
      return this.isOn() && this.booleanSetting.getValue();
   }

   public boolean climb() {
      return this.isOn() && this.booleanSetting2.getValue();
   }

   @Override
   public String flowerConfigClassId() {
      return "NoSlow";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.booleanSetting == setting) {
         return "soulSand";
      } else if (this.sneak == setting) {
         return "sneak";
      } else if (this.booleanSetting2 == setting) {
         return "climb";
      } else if (this.gui == setting) {
         return "gui";
      } else if (this.allowSneak == setting) {
         return "allowSneak";
      } else if (this.clickBypass == setting) {
         return "clickBypass";
      } else if (this.grimTickSpeed == setting) {
         return "grimTickSpeed";
      } else if (this.grimTickFood == setting) {
         return "grimTickFood";
      } else if (this.grimTickBow == setting) {
         return "grimTickBow";
      } else {
         return this.grimTickCrossbow == setting ? "grimTickCrossbow" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private enum Bypass {
      None,
      NCP,
      NCP2,
      Grim,
      Delay;
   }

   private enum GrimStep {
      NONE,
      CANCEL_C0F,
      SWAP_HANDS,
      EATING;
   }

   public enum GrimTickSpeed {
      NORMAL {
         @Override
         public boolean shouldCancelSlowdown(int remainingTicks) {
            return remainingTicks % 3 != 0;
         }
      },
      AGGRESSIVE {
         @Override
         public boolean shouldCancelSlowdown(int remainingTicks) {
            return remainingTicks % 4 != 0;
         }
      },
      FAST {
         @Override
         public boolean shouldCancelSlowdown(int remainingTicks) {
            return remainingTicks % 5 != 0;
         }
      },
      EXTREME {
         @Override
         public boolean shouldCancelSlowdown(int remainingTicks) {
            return remainingTicks % 6 != 0;
         }
      },
      FULL {
         @Override
         public boolean shouldCancelSlowdown(int remainingTicks) {
            return true;
         }
      };

      public abstract boolean shouldCancelSlowdown(int remainingTicks);
   }

   public enum Mode {
      Vanilla,
      NCP,
      Grim,
      GrimTick,
      Drop,
      None;
   }
}

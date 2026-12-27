package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.KeyboardInputEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InputCompatibility;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.PiercingWeapon;

public class Fly extends Module {
   public static Fly INSTANCE;
   private final EnumSetting<Fly.Mode> mode = this.add(new EnumSetting<>("Mode", Fly.Mode.Normal));
   private final SliderSetting speedConfig = this.add(
      new SliderSetting(
         "Speed",
         2.5,
         0.1,
         10.0,
         () -> this.mode.is(Fly.Mode.Normal)
      )
   );
   private final SliderSetting vspeedConfig = this.add(
      new SliderSetting(
         "VerticalSpeed",
         1.0,
         0.1,
         5.0,
         this::isHorizontalFlightMode
      )
   );
   private final BooleanSetting antiKickConfig = this.add(new BooleanSetting("AntiKick", true, this::isHorizontalFlightMode).setParent());
   private final BooleanSetting up = this.add(new BooleanSetting("Up", true, () -> this.isHorizontalFlightMode() && this.antiKickConfig.isOpen()));
   private final BooleanSetting allowSneak = this.add(new BooleanSetting("AllowSneak", false, this::isHorizontalFlightMode));
   private final SliderSetting thrustInterval = this.add(
      new SliderSetting(
            "ThrustInterval",
            1.0,
            0.1,
            10.0,
            0.1,
            () -> this.mode.is(Fly.Mode.SpearFly)
         )
         .setSuffix("s")
   );
   private final SliderSetting thrustCount = this.add(
      new SliderSetting(
            "ThrustCount",
            1.0,
            1.0,
            20.0,
            1.0,
            () -> this.mode.is(Fly.Mode.SpearFly)
         )
         .setSuffix("x")
   );
   private final SliderSetting startSpeed = this.add(
      new SliderSetting(
         "StartSpeed",
         0.5,
         0.1,
         10.0,
         0.1,
         () -> this.mode.is(Fly.Mode.SpearFly)
      )
   );
   private final SliderSetting endSpeed = this.add(
      new SliderSetting(
         "EndSpeed",
         2.5,
         0.1,
         10.0,
         0.1,
         () -> this.mode.is(Fly.Mode.SpearFly)
      )
   );
   private final SliderSetting rampTime = this.add(
      new SliderSetting(
            "RampTime",
            3.0,
            0.1,
            30.0,
            0.1,
            () -> this.mode.is(Fly.Mode.SpearFly)
         )
         .setSuffix("s")
   );
   private final SliderSetting throwDelay = this.add(
      new SliderSetting(
            "ThrowDelay",
            300.0,
            0.0,
            2000.0,
            10.0,
            () -> this.mode.is(Fly.Mode.WindJump)
         )
         .setSuffix(" ms")
   );
   private final SliderSetting upJumpSpeed = this.add(
      new SliderSetting(
         "UpSpeed",
         1.2,
         0.1,
         5.0,
         0.1,
         () -> this.mode.is(Fly.Mode.WindJump)
      )
   );
   private final SliderSetting forwardSpeed = this.add(
      new SliderSetting(
         "ForwardSpeed",
         2.0,
         0.0,
         10.0,
         0.1,
         () -> this.mode.is(Fly.Mode.WindJump)
      )
   );
   private final SliderSetting maintainTime = this.add(
      new SliderSetting(
            "MaintainTime",
            1000.0,
            100.0,
            5000.0,
            10.0,
            () -> this.mode.is(Fly.Mode.WindJump)
         )
         .setSuffix(" ms")
   );
   private final Timer timer = new Timer();
   private final Timer timer2 = new Timer();
   private Fly.Mode mode2;
   private LocalPlayer player2;
   private ClientLevel clientLevel;
   private int spearSlot = -1;
   private int originalSlot = -1;
   private long lastThrustTime;
   private long rampStartTime;
   private boolean rampStarted;
   private long windJumpStartTime = 0L;
   private boolean windJumpActive = false;
   private boolean jumpBoostApplied = false;

   public Fly() {
      super("Fly", Module.Category.Movement);
      this.setChinese("飞行");
      INSTANCE = this;
   }

   @Override
   public String getInfo() {
      return this.mode.getValue().name();
   }

   @Override
   public void onLogin() {
      this.resetState();
   }

   @Override
   public void onLogout() {
      this.resetState();
   }

   private boolean isHorizontalFlightMode() {
      return this.mode.is(Fly.Mode.Normal) || this.mode.is(Fly.Mode.SpearFly);
   }

   private void resetState() {
      this.timer.reset();
      this.timer2.reset();
      this.mode2 = null;
      this.player2 = null;
      this.clientLevel = null;
      this.spearSlot = -1;
      this.originalSlot = -1;
      this.lastThrustTime = 0L;
      this.rampStartTime = 0L;
      this.rampStarted = false;
      this.windJumpActive = false;
      this.jumpBoostApplied = false;
      this.windJumpStartTime = 0L;
   }

   @Override
   public void onEnable() {
      this.resetState();
      if (!nullCheck() && mc.getConnection() != null && mc.gameMode != null) {
         this.startFlightSession();
      }
   }

   private void startFlightSession() {
      this.resetState();
      this.mode2 = this.mode.getValue();
      this.player2 = mc.player;
      this.clientLevel = mc.level;
      if (this.mode.is(Fly.Mode.SpearFly)) {
         this.originalSlot = mc.player.getInventory().getSelectedSlot();
         this.lastThrustTime = System.nanoTime();
         this.ensureSpearSelected();
      } else if (this.mode.is(Fly.Mode.WindJump)) {
         if (!this.useWindCharge()) {
            this.disable();
            return;
         }

         this.windJumpActive = true;
         this.windJumpStartTime = System.currentTimeMillis();
      }
   }

   @Override
   public void onDisable() {
      this.restoreOriginalSlot();
      if (this.mode2 == Fly.Mode.WindJump && mc.player != null) {
         MovementUtil.setMotionX(0.0);
         MovementUtil.setMotionZ(0.0);
      }

      this.resetState();
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!nullCheck() && mc.getConnection() != null && mc.gameMode != null) {
         if (this.mode2 != this.mode.getValue() || this.player2 != mc.player || this.clientLevel != mc.level) {
            this.restoreOriginalSlot();
            this.startFlightSession();
            if (!this.isOn()) {
               return;
            }
         }

         if (this.mode.is(Fly.Mode.Normal)) {
            this.applyHorizontalFlight(this.speedConfig.getValue());
         } else if (this.mode.is(Fly.Mode.SpearFly)) {
            this.tickSpearFly();
         } else if (this.mode.is(Fly.Mode.WindJump)) {
            this.tickWindJump();
         }
      } else {
         this.resetState();
      }
   }

   private void applyHorizontalFlight(double horizontalSpeed) {
      if (this.timer.passed(3900L) && this.antiKickConfig.getValue() && !mc.player.onGround()) {
         MovementUtil.setMotionY(-0.04);
         this.timer.reset();
      } else if (this.timer2.passed(4000L) && this.antiKickConfig.getValue() && !mc.player.onGround() && this.up.getValue()) {
         MovementUtil.setMotionY(0.04);
         this.timer2.reset();
      } else {
         MovementUtil.setMotionY(0.0);
         if (mc.options.keyJump.isDown()) {
            MovementUtil.setMotionY(this.vspeedConfig.getValue());
         } else if (mc.options.keyShift.isDown()) {
            MovementUtil.setMotionY(-this.vspeedConfig.getValue());
         }
      }

      double[] move = MovementUtil.directionSpeed(horizontalSpeed);
      MovementUtil.setMotionX(move[0]);
      MovementUtil.setMotionZ(move[1]);
   }

   private boolean ensureSpearSelected() {
      if (this.spearSlot < 0 || !mc.player.getInventory().getItem(this.spearSlot).has(DataComponents.PIERCING_WEAPON)) {
         this.spearSlot = -1;
         if (mc.player.getMainHandItem().has(DataComponents.PIERCING_WEAPON)) {
            this.spearSlot = mc.player.getInventory().getSelectedSlot();
         } else {
            for (int slot = 0; slot < 9; slot++) {
               if (mc.player.getInventory().getItem(slot).has(DataComponents.PIERCING_WEAPON)) {
                  this.spearSlot = slot;
                  break;
               }
            }
         }
      }

      if (this.spearSlot == -1) {
         this.sendMessage("快捷栏中没有可突刺的长矛，长矛Fly已关闭。");
         this.disable();
         return false;
      }

      if (mc.player.getInventory().getSelectedSlot() != this.spearSlot) {
         InventoryUtil.switchToSlot(this.spearSlot);
      }

      return true;
   }

   private void restoreOriginalSlot() {
      if (this.mode2 == Fly.Mode.SpearFly
         && this.player2 == mc.player
         && this.clientLevel == mc.level
         && mc.player != null
         && mc.getConnection() != null
         && this.originalSlot >= 0
         && mc.player.getInventory().getSelectedSlot() == this.spearSlot
         && this.spearSlot != this.originalSlot) {
         InventoryUtil.switchToSlot(this.originalSlot);
      }
   }

   private void tickSpearFly() {
      long now = System.nanoTime();
      if (mc.screen == null && !mc.player.isUsingItem()) {
         if (!this.ensureSpearSelected()) {
            return;
         }

         if (now - this.lastThrustTime >= Math.max(0.1, this.thrustInterval.getValue()) * 1e+09) {
            PiercingWeapon weapon = (PiercingWeapon)mc.player.getMainHandItem().get(DataComponents.PIERCING_WEAPON);
            if (weapon != null) {
               int packets = Math.clamp(this.thrustCount.getValueInt(), 1, 20);

               for (int i = 0; i < packets; i++) {
                  mc.gameMode.piercingAttack(weapon);
               }

               this.lastThrustTime = now;
               if (!this.rampStarted) {
                  this.rampStartTime = now;
                  this.rampStarted = true;
               }
            }
         }
      }

      double progress = this.rampStarted
         ? Math.clamp(
            (now - this.rampStartTime) / (Math.max(0.1, this.rampTime.getValue()) * 1e+09),
            0.0,
            1.0
         )
         : 0.0;
      double horizontalSpeed = this.startSpeed.getValue() + (this.endSpeed.getValue() - this.startSpeed.getValue()) * progress;
      this.applyHorizontalFlight(horizontalSpeed);
   }

   private void tickWindJump() {
      if (mc.player != null && this.windJumpActive && this.windJumpStartTime != 0L) {
         long now = System.currentTimeMillis();
         long elapsed = now - this.windJumpStartTime;
         long waitTime = (long)this.throwDelay.getValue();
         long totalTime = waitTime + (long)this.maintainTime.getValue();
         if (elapsed >= waitTime && elapsed < totalTime) {
            if (!this.jumpBoostApplied) {
               if (mc.player.onGround()) {
                  mc.player.jumpFromGround();
               }

               MovementUtil.setMotionY(this.upJumpSpeed.getValue());
               this.jumpBoostApplied = true;
            }

            double yaw = Math.toRadians(mc.player.getYRot());
            double speed = this.forwardSpeed.getValue();
            MovementUtil.setMotionX(-Math.sin(yaw) * speed);
            MovementUtil.setMotionZ(Math.cos(yaw) * speed);
         } else if (elapsed >= totalTime) {
            this.disable();
         }
      }
   }

   @EventListener(priority = -100)
   public void keyboard(KeyboardInputEvent event) {
      if (!nullCheck()) {
         if (this.isHorizontalFlightMode() && !this.allowSneak.getValue()) {
            InputCompatibility.setSneaking(mc.player.input, false);
         }
      }
   }

   private boolean useWindCharge() {
      int windChargeSlot = -1;
      boolean fromInventory = false;
      if (mc.player.getMainHandItem().getItem() == Items.WIND_CHARGE) {
         windChargeSlot = mc.player.getInventory().getSelectedSlot();
      } else if ((windChargeSlot = InventoryUtil.findItem(Items.WIND_CHARGE)) == -1
         && (windChargeSlot = InventoryUtil.findItemInventorySlotFromZero(Items.WIND_CHARGE)) != -1) {
         fromInventory = true;
      }

      if (windChargeSlot == -1) {
         return false;
      }

      float yaw = mc.player.getYRot();
      float pitch = 90.0F;
      FlowerClient.ROTATION.snapAt(yaw, pitch);
      if (mc.player.getMainHandItem().getItem() == Items.WIND_CHARGE) {
         sendSequencedPacket(id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, yaw, pitch));
         mc.player.swing(InteractionHand.MAIN_HAND);
      } else if (fromInventory) {
         InventoryUtil.inventorySwap(windChargeSlot, mc.player.getInventory().getSelectedSlot());
         sendSequencedPacket(id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, yaw, pitch));
         mc.player.swing(InteractionHand.MAIN_HAND);
         InventoryUtil.inventorySwap(windChargeSlot, mc.player.getInventory().getSelectedSlot());
         EntityUtil.syncInventory();
      } else {
         int oldSlot = mc.player.getInventory().getSelectedSlot();
         InventoryUtil.switchToSlot(windChargeSlot);
         sendSequencedPacket(id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, yaw, pitch));
         mc.player.swing(InteractionHand.MAIN_HAND);
         InventoryUtil.switchToSlot(oldSlot);
      }

      FlowerClient.ROTATION.snapBack();
      return true;
   }

   @Override
   public String flowerConfigClassId() {
      return "Fly";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.speedConfig == setting) {
         return "speedConfig";
      } else if (this.vspeedConfig == setting) {
         return "vspeedConfig";
      } else if (this.antiKickConfig == setting) {
         return "antiKickConfig";
      } else if (this.up == setting) {
         return "up";
      } else if (this.allowSneak == setting) {
         return "allowSneak";
      } else if (this.thrustInterval == setting) {
         return "thrustInterval";
      } else if (this.thrustCount == setting) {
         return "thrustCount";
      } else if (this.startSpeed == setting) {
         return "startSpeed";
      } else if (this.endSpeed == setting) {
         return "endSpeed";
      } else if (this.rampTime == setting) {
         return "rampTime";
      } else if (this.throwDelay == setting) {
         return "throwDelay";
      } else if (this.upJumpSpeed == setting) {
         return "upJumpSpeed";
      } else if (this.forwardSpeed == setting) {
         return "forwardSpeed";
      } else {
         return this.maintainTime == setting ? "maintainTime" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum Mode {
      Normal,
      WindJump,
      SpearFly;
   }
}

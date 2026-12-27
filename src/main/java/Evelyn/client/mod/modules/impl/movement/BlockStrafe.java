package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.MoveEvent;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InputCompatibility;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.combat.AutoAnchor;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.Random;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.world.effect.MobEffects;

public class BlockStrafe extends Module {
   public static BlockStrafe INSTANCE;
   private final SliderSetting sliderSetting = this.add(
      new SliderSetting(
            "Speed",
            10.0,
            0.0,
            20.0,
            1.0
         )
         .setSuffix("%")
   );
   private final SliderSetting aSpeed = this.add(
      new SliderSetting(
            "AnchorSpeed",
            3.0,
            0.0,
            20.0,
            1.0
         )
         .setSuffix("%")
   );
   private final BooleanSetting antiSlowFalling = this.add(new BooleanSetting("AntiSlowFalling", false));
   private final EnumSetting<BlockStrafe.AntiSlowFallingMode> antiSlowFallingMode = this.add(
      new EnumSetting<>("ASF Mode", BlockStrafe.AntiSlowFallingMode.NCPAlign, () -> this.antiSlowFalling.getValue())
   );
   private final SliderSetting asfPushUp = this.add(
      new SliderSetting(
         "ASF PushUp",
         0.05,
         0.01,
         0.2,
         0.001,
         () -> this.antiSlowFalling.getValue() && this.antiSlowFallingMode.getValue() == BlockStrafe.AntiSlowFallingMode.SendOffsetPacket
      )
   );
   private final SliderSetting asfPushDown = this.add(
      new SliderSetting(
         "ASF PushDown",
         0.05,
         0.01,
         0.2,
         0.001,
         () -> this.antiSlowFalling.getValue() && this.antiSlowFallingMode.getValue() == BlockStrafe.AntiSlowFallingMode.SendOffsetPacket
      )
   );
   private final SliderSetting asfPushDelay = this.add(
      new SliderSetting(
         "ASF PushDelay",
         10.0,
         1.0,
         50.0,
         1.0,
         () -> this.antiSlowFalling.getValue() && this.antiSlowFallingMode.getValue() == BlockStrafe.AntiSlowFallingMode.SendOffsetPacket
      )
   );
   private final BooleanSetting asfExtraPackets = this.add(
      new BooleanSetting("ASF ExtraPackets", false, () -> this.antiSlowFalling.getValue() && this.antiSlowFallingMode.getValue() == BlockStrafe.AntiSlowFallingMode.SendOffsetPacket)
   );
   private final SliderSetting asfAlignY = this.add(
      new SliderSetting(
         "ASF AlignY",
         0.015625,
         0.001,
         0.1,
         1e-06,
         () -> this.antiSlowFalling.getValue() && this.antiSlowFallingMode.getValue() == BlockStrafe.AntiSlowFallingMode.NCPAlign
      )
   );
   private final BooleanSetting asfAutoJump = this.add(
      new BooleanSetting("ASF AutoJump", true, () -> this.antiSlowFalling.getValue() && this.antiSlowFallingMode.getValue() == BlockStrafe.AntiSlowFallingMode.NCPAlign)
   );
   private final SliderSetting asfJumpHeight = this.add(
      new SliderSetting(
         "ASF JumpHeight",
         0.2,
         0.01,
         0.42,
         0.01,
         () -> this.antiSlowFalling.getValue() && this.antiSlowFallingMode.getValue() == BlockStrafe.AntiSlowFallingMode.NCPAlign && this.asfAutoJump.getValue()
      )
   );
   private final BooleanSetting asfAutoSneak = this.add(new BooleanSetting("ASF AutoSneak", false, () -> this.antiSlowFalling.getValue()));
   private boolean antiSlowFallingActive = false;
   private boolean autoSneakActive = false;
   private int pushDelayTicks = 0;
   private boolean pushPacketsActive = false;
   private Random random = new Random();

   public BlockStrafe() {
      super("BlockStrafe", Module.Category.Movement);
      this.setChinese("方块灵活移动");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      this.antiSlowFallingActive = false;
      this.autoSneakActive = false;
      this.pushPacketsActive = false;
      this.pushDelayTicks = 0;
      this.random = new Random();
   }

   @Override
   public void onDisable() {
      if (this.antiSlowFallingActive) {
         this.sendCurrentPosition();
      }

      if (this.autoSneakActive) {
         this.setSneakDown(false);
      }
   }

   @EventListener
   public void onMove(MoveEvent event) {
      if (EntityUtil.isInsideBlock()) {
         double speed = AutoAnchor.INSTANCE.currentPos == null ? this.sliderSetting.getValue() : this.aSpeed.getValue();
         double moveSpeed = 0.002873 * speed;
         double n = InputCompatibility.forward(mc.player.input);
         double n2 = InputCompatibility.strafe(mc.player.input);
         double n3 = mc.player.getYRot();
         if (n == 0.0 && n2 == 0.0) {
            event.setX(0.0);
            event.setZ(0.0);
         } else {
            if (n != 0.0 && n2 != 0.0) {
               n *= Math.sin(0.7853981633974483);
               n2 *= Math.cos(0.7853981633974483);
            }

            event.setX(n * moveSpeed * -Math.sin(Math.toRadians(n3)) + n2 * moveSpeed * Math.cos(Math.toRadians(n3)));
            event.setZ(n * moveSpeed * Math.cos(Math.toRadians(n3)) - n2 * moveSpeed * -Math.sin(Math.toRadians(n3)));
         }
      }
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (event.isPre() && mc.player != null && this.antiSlowFalling.getValue()) {
         boolean hasSlowFalling = mc.player.hasEffect(MobEffects.SLOW_FALLING);
         boolean isInsideBlock = EntityUtil.isInsideBlock();
         if (hasSlowFalling && isInsideBlock) {
            this.handleAntiSlowFalling();
         } else {
            this.resetAntiSlowFalling();
         }

         if (this.autoSneakActive && !mc.options.keyShift.isDown()) {
            mc.options.keyShift.setDown(true);
         }
      }
   }

   private void handleAntiSlowFalling() {
      if (!this.antiSlowFallingActive) {
         this.antiSlowFallingActive = true;
         this.pushDelayTicks = 0;
         this.pushPacketsActive = false;
         if (this.asfAutoSneak.getValue()) {
            this.setSneakDown(true);
         }

         if (this.antiSlowFallingMode.getValue() == BlockStrafe.AntiSlowFallingMode.SendOffsetPacket) {
            this.sendCurrentPosition();
            this.sendOffsetPackets();
            this.pushPacketsActive = true;
         }
      }

      switch ((BlockStrafe.AntiSlowFallingMode)this.antiSlowFallingMode.getValue()) {
         case SendOffsetPacket:
            if (this.pushPacketsActive && this.pushDelayTicks++ >= this.asfPushDelay.getValueInt()) {
               this.sendOffsetPackets();
               this.pushDelayTicks = 0;
            }
            break;
         case NCPAlign:
            this.handleNcpAlign();
      }
   }

   private void resetAntiSlowFalling() {
      if (this.antiSlowFallingActive) {
         this.sendCurrentPosition();
         if (this.asfAutoSneak.getValue() && this.autoSneakActive) {
            this.setSneakDown(false);
         }

         this.antiSlowFallingActive = false;
         this.pushPacketsActive = false;
      }

      this.pushDelayTicks = 0;
   }

   private void handleNcpAlign() {
      if (mc.player != null && mc.getConnection() != null) {
         if (this.asfAutoJump.getValue() && this.isMovementKeyPressed() && mc.player.onGround()) {
            double height = this.asfJumpHeight.getValue();
            mc.player.setDeltaMovement(mc.player.getDeltaMovement().x, height, mc.player.getDeltaMovement().z);
         } else {
            double y = mc.player.getY();
            double offset = this.asfAlignY.getValue();
            double newY = Math.floor(y / offset) * offset;
            double diff = y - newY;
            if (diff > offset * 0.6 && diff < 0.05) {
               mc.player.setPos(mc.player.getX(), newY, mc.player.getZ());
               mc.getConnection().send(new Pos(mc.player.getX(), newY, mc.player.getZ(), mc.player.onGround(), MovementPackets.horizontalCollision()));
            }
         }
      }
   }

   private boolean isMovementKeyPressed() {
      return mc.options.keyUp.isDown() || mc.options.keyDown.isDown() || mc.options.keyLeft.isDown() || mc.options.keyRight.isDown();
   }

   private void sendOffsetPackets() {
      if (mc.getConnection() != null && mc.player != null) {
         double baseX = mc.player.getX();
         double baseY = mc.player.getY();
         double baseZ = mc.player.getZ();
         float yaw = mc.player.getYRot();
         float pitch = mc.player.getXRot();
         double upOffset = this.asfPushUp.getValue();
         double downOffset = this.asfPushDown.getValue();
         this.sendVerticalOffsetPackets(baseX, baseY, baseZ, upOffset, downOffset);
         if (this.asfExtraPackets.getValue()) {
            this.sendExtraOffsetPackets(baseX, baseY, baseZ, upOffset, downOffset, yaw, pitch);
         }

         this.sendPositionPacket(baseX, baseY - downOffset * 0.2, baseZ, true);
      }
   }

   private void sendVerticalOffsetPackets(double x, double y, double z, double up, double down) {
      this.sendPositionPacket(x, y + up, z, false);
      if (this.random.nextBoolean() && mc.getConnection() != null) {
         mc.getConnection().send(new Rot(mc.player.getYRot(), mc.player.getXRot(), false, MovementPackets.horizontalCollision()));
      }

      this.sendPositionPacket(x, y - down, z, true);
   }

   private void sendExtraOffsetPackets(double baseX, double baseY, double baseZ, double up, double down, float yaw, float pitch) {
      int extraCount = this.random.nextInt(3);

      for (int i = 0; i < extraCount; i++) {
         double offsetX = (this.random.nextDouble() - 0.5) * up * 0.3;
         double offsetZ = (this.random.nextDouble() - 0.5) * up * 0.3;
         double offsetY = this.random.nextBoolean()
            ? this.random.nextDouble() * up * 0.5
            : -this.random.nextDouble() * down * 0.3;
         boolean onGround = this.random.nextDouble() < 0.3;
         this.sendPositionPacket(baseX + offsetX, baseY + offsetY, baseZ + offsetZ, onGround);
         if (this.random.nextFloat() < 0.4F && mc.getConnection() != null) {
            mc.getConnection()
               .send(
                  new Rot(
                     yaw + (this.random.nextFloat() - 0.5F) * 10.0F,
                     pitch + (this.random.nextFloat() - 0.5F) * 10.0F,
                     onGround,
                     MovementPackets.horizontalCollision()
                  )
               );
         }
      }
   }

   private void sendPositionPacket(double x, double y, double z, boolean onGround) {
      if (mc.getConnection() != null) {
         mc.getConnection().send(new Pos(x, y, z, onGround, MovementPackets.horizontalCollision()));
      }
   }

   private void sendCurrentPosition() {
      if (mc.player != null && mc.getConnection() != null) {
         mc.getConnection().send(new Pos(mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.onGround(), MovementPackets.horizontalCollision()));
      }
   }

   private void setSneakDown(boolean pressed) {
      if (mc.options != null) {
         mc.options.keyShift.setDown(pressed);
         this.autoSneakActive = pressed;
      }
   }

   @Override
   public String getInfo() {
      return this.antiSlowFalling.getValue() && this.antiSlowFallingActive ? "ASF:" + this.antiSlowFallingMode.getValue().toString() : null;
   }

   @Override
   public String flowerConfigClassId() {
      return "BlockStrafe";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.sliderSetting == setting) {
         return "speed";
      } else if (this.aSpeed == setting) {
         return "aSpeed";
      } else if (this.antiSlowFalling == setting) {
         return "antiSlowFalling";
      } else if (this.antiSlowFallingMode == setting) {
         return "antiSlowFallingMode";
      } else if (this.asfPushUp == setting) {
         return "asfPushUp";
      } else if (this.asfPushDown == setting) {
         return "asfPushDown";
      } else if (this.asfPushDelay == setting) {
         return "asfPushDelay";
      } else if (this.asfExtraPackets == setting) {
         return "asfExtraPackets";
      } else if (this.asfAlignY == setting) {
         return "asfAlignY";
      } else if (this.asfAutoJump == setting) {
         return "asfAutoJump";
      } else if (this.asfJumpHeight == setting) {
         return "asfJumpHeight";
      } else {
         return this.asfAutoSneak == setting ? "asfAutoSneak" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum AntiSlowFallingMode {
      SendOffsetPacket("SendOffsetPacket"),
      NCPAlign("NCPAlign");

      private final String name;

      AntiSlowFallingMode(String name) {
         this.name = name;
      }

      @Override
      public String toString() {
         return this.name;
      }
   }
}

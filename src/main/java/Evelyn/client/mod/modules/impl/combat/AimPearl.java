package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.combat.TargetPriority;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.core.impl.RotationManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.lwjgl.glfw.GLFW;

public class AimPearl extends Module {
   private final BindSetting aimBind = this.add(new BindSetting("AimBind", -1));
   private final SliderSetting targetRange = this.add(
      new SliderSetting(
            "TargetRange",
            10.0,
            1.0,
            50.0,
            0.5
         )
         .setSuffix("b")
   );
   private final EnumSetting<AimPearl.TargetMode> targetMode = this.add(new EnumSetting<>("TargetMode", AimPearl.TargetMode.Nearest));
   private final BooleanSetting doSwitch = this.add(new BooleanSetting("Switch", true).setParent());
   private final BooleanSetting silentSwitch = this.add(new BooleanSetting("SilentSwitch", true, this.doSwitch::isOpen));
   private boolean aimKeyPressed = false;
   private static final double THROW_SPEED = 1.5;
   private static final double GRAVITY = 0.03;
   private static final double AIR_DRAG = 0.99;
   private static final double WATER_DRAG = 0.8;

   public AimPearl() {
      super("AimPearl", Module.Category.Combat);
      this.setChinese("自瞄珍珠");
   }

   @Override
   public void onEnable() {
      this.aimKeyPressed = false;
   }

   @Override
   public void onDisable() {
      this.aimKeyPressed = false;
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!nullCheck()) {
         int key = this.aimBind.getValue();
         if (key != -1) {
            long handle = mc.getWindow().handle();
            boolean pressed = GLFW.glfwGetKey(handle, key) == 1;
            if (pressed && !this.aimKeyPressed) {
               this.aimKeyPressed = true;
               this.aimAndThrow();
            }

            if (!pressed) {
               this.aimKeyPressed = false;
            }
         }
      }
   }

   private void aimAndThrow() {
      Player target = this.findTarget();
      if (target != null) {
         Vec3 targetPos = target.position()
            .add(0.0, target.getBbHeight() / 2.0, 0.0);
         float[] rots = this.computeRotation(targetPos);
         if (rots != null) {
            if (!this.isAimMissed(rots[0], rots[1], targetPos)) {
               if (this.hasPearl()) {
                  this.throwPearl(rots[0], rots[1]);
               }
            }
         }
      }
   }

   private Player findTarget() {
      double maxDist = this.targetRange.getValue();
      Player best = null;
      double bestScore = 1.7976931348623157e+308;
      Vec3 myPos = mc.player.getEyePosition();
      float myYaw = mc.player.getYRot();
      float myPitch = mc.player.getXRot();

      for (Player p : FlowerClient.THREAD.getPlayers()) {
         if (p != mc.player && !FlowerClient.FRIEND.isFriend(p)) {
            double dist = mc.player.distanceTo(p);
            if (p.isAlive() && !(dist > maxDist)) {
               int dogPriority = TargetPriority.compare(p, best);
               if (dogPriority <= 0) {
                  if (dogPriority < 0) {
                     bestScore = 1.7976931348623157e+308;
                  }

                  switch ((AimPearl.TargetMode)this.targetMode.getValue()) {
                     case Nearest:
                        if (dist < bestScore) {
                           bestScore = dist;
                           best = p;
                        }
                        break;
                     case FOV:
                        float[] rx = RotationManager.getRotation(
                           myPos,
                           p.position()
                              .add(0.0, p.getBbHeight() / 2.0, 0.0)
                        );
                        float dyx = Math.abs(Mth.wrapDegrees(rx[0] - myYaw));
                        float dp = Math.abs(rx[1] - myPitch);
                        double fov = Math.sqrt(dyx * dyx + dp * dp);
                        if (fov < bestScore) {
                           bestScore = fov;
                           best = p;
                        }
                        break;
                     case Angle:
                        float[] r = RotationManager.getRotation(
                           myPos,
                           p.position()
                              .add(0.0, p.getBbHeight() / 2.0, 0.0)
                        );
                        float dy = Math.abs(Mth.wrapDegrees(r[0] - myYaw));
                        if (dy < bestScore) {
                           bestScore = dy;
                           best = p;
                        }
                  }
               }
            }
         }
      }

      return best;
   }

   private boolean isAimMissed(float yaw, float pitch, Vec3 target) {
      Vec3 hit = this.simulateLanding(yaw, pitch);
      return hit == null ? true : hit.distanceToSqr(target) > 4.0;
   }

   private Vec3 simulateLanding(float yaw, float pitch) {
      double x = mc.player.getX();
      double y = mc.player.getY() + mc.player.getEyeHeight(mc.player.getPose()) - 0.1000000014901161;
      double z = mc.player.getZ();
      float yawRad = yaw / 180.0F * 3.1415927F;
      float pitchRad = pitch / 180.0F * 3.1415927F;
      x -= Mth.cos(yawRad) * 0.16F;
      z -= Mth.sin(yawRad) * 0.16F;
      double mx = -Mth.sin(yawRad) * Mth.cos(pitchRad) * 1.5 + mc.player.getDeltaMovement().x;
      double my = -Mth.sin(pitchRad) * 1.5 + mc.player.getDeltaMovement().y;
      double mz = Mth.cos(yawRad) * Mth.cos(pitchRad) * 1.5 + mc.player.getDeltaMovement().z;

      for (int i = 0; i < 200; i++) {
         Vec3 last = new Vec3(x, y, z);
         x += mx;
         y += my;
         z += mz;
         if (mc.level.getBlockState(BlockPos.containing(x, y, z)).getBlock() == Blocks.WATER) {
            mx *= 0.8;
            my *= 0.8;
            mz *= 0.8;
         } else {
            mx *= 0.99;
            my *= 0.99;
            mz *= 0.99;
         }

         my -= 0.03;
         Vec3 pos = new Vec3(x, y, z);
         BlockHitResult bhr = mc.level.clip(new ClipContext(last, pos, Block.OUTLINE, Fluid.NONE, mc.player));
         if (bhr != null && bhr.getType() == Type.BLOCK) {
            return bhr.getLocation();
         }

         if (y <= -65.0) {
            return null;
         }
      }

      return null;
   }

   private float[] computeRotation(Vec3 target) {
      float yaw = (float)Math.toDegrees(Math.atan2(target.z - mc.player.getZ(), target.x - mc.player.getX())) - 90.0F;
      float bestPitch = -45.0F;
      double bestError = 1.7976931348623157e+308;

      for (float pitch = -45.0F; pitch <= 60.0F; pitch += 2.0F) {
         double error = this.computeAimError(yaw, pitch, target);
         if (error < bestError) {
            bestError = error;
            bestPitch = pitch;
         }
      }

      for (float pitch = bestPitch - 3.0F;
         pitch <= bestPitch + 3.0F;
         pitch += 0.5F
      ) {
         double error = this.computeAimError(yaw, pitch, target);
         if (error < bestError) {
            bestError = error;
            bestPitch = pitch;
         }
      }

      return new float[]{yaw, bestPitch};
   }

   private double computeAimError(float yaw, float pitch, Vec3 target) {
      Vec3 landing = this.simulateLanding(yaw, pitch);
      return landing == null ? 1.7976931348623157e+308 : landing.distanceToSqr(target);
   }

   private boolean hasPearl() {
      if (InventoryUtil.findItem(Items.ENDER_PEARL) != -1) {
         return true;
      } else {
         return this.doSwitch.getValue() && this.silentSwitch.getValue() ? InventoryUtil.findItemInventorySlotFromZero(Items.ENDER_PEARL) != -1 : false;
      }
   }

   private void throwPearl(float yaw, float pitch) {
      if (mc.player.getMainHandItem().getItem() == Items.ENDER_PEARL) {
         FlowerClient.ROTATION.snapAt(yaw, pitch);
         sendSequencedPacket(id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, yaw, pitch));
         FlowerClient.ROTATION.snapBack();
      } else if (this.doSwitch.getValue()) {
         if (this.silentSwitch.getValue()) {
            int pearlInv = InventoryUtil.findItemInventorySlotFromZero(Items.ENDER_PEARL);
            if (pearlInv == -1) {
               return;
            }

            InventoryUtil.inventorySwap(pearlInv, mc.player.getInventory().getSelectedSlot());
            FlowerClient.ROTATION.snapAt(yaw, pitch);
            sendSequencedPacket(id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, yaw, pitch));
            FlowerClient.ROTATION.snapBack();
            InventoryUtil.inventorySwap(pearlInv, mc.player.getInventory().getSelectedSlot());
            EntityUtil.syncInventory();
         } else {
            int pearlSlot = InventoryUtil.findItem(Items.ENDER_PEARL);
            if (pearlSlot == -1) {
               return;
            }

            int old = mc.player.getInventory().getSelectedSlot();
            InventoryUtil.switchToSlot(pearlSlot);
            FlowerClient.ROTATION.snapAt(yaw, pitch);
            sendSequencedPacket(id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, yaw, pitch));
            FlowerClient.ROTATION.snapBack();
            InventoryUtil.switchToSlot(old);
         }
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "AimPearl";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.aimBind == setting) {
         return "aimBind";
      } else if (this.targetRange == setting) {
         return "targetRange";
      } else if (this.targetMode == setting) {
         return "targetMode";
      } else if (this.doSwitch == setting) {
         return "doSwitch";
      } else {
         return this.silentSwitch == setting ? "silentSwitch" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private enum TargetMode {
      Nearest,
      FOV,
      Angle;
   }
}

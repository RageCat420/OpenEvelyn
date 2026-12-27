package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.combat.TargetPriority;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class AntiMonkey extends Module {
   public static AntiMonkey INSTANCE;
   private final BooleanSetting follow = this.add(new BooleanSetting("Follow", true).setParent());
   private final SliderSetting range = this.add(
      new SliderSetting(
            "Range",
            20.0,
            5.0,
            100.0,
            0.5,
            this.follow::isOpen
         )
         .setSuffix("b")
   );
   private final SliderSetting cooldown = this.add(
      new SliderSetting(
            "Cooldown",
            1.0,
            0.0,
            10.0,
            0.1,
            this.follow::isOpen
         )
         .setSuffix("s")
   );
   private final BooleanSetting followPlayer = this.add(new BooleanSetting("FollowPlayer", false, this.follow::isOpen).setParent());
   private final SliderSetting followPlayerRange = this.add(
      new SliderSetting(
            "FPRange",
            10.0,
            2.0,
            50.0,
            0.5,
            () -> this.follow.isOpen() && this.followPlayer.isOpen()
         )
         .setSuffix("b")
   );
   private final BooleanSetting deathLock = this.add(new BooleanSetting("DeathLock", false).setParent());
   private final SliderSetting dlRange = this.add(
      new SliderSetting(
            "DLRange",
            10.0,
            1.0,
            50.0,
            0.5,
            this.deathLock::isOpen
         )
         .setSuffix("b")
   );
   private final SliderSetting dlCooldown = this.add(
      new SliderSetting(
            "DLCooldown",
            1.0,
            0.0,
            10.0,
            0.1,
            this.deathLock::isOpen
         )
         .setSuffix("s")
   );
   private final BooleanSetting doSwitch = this.add(new BooleanSetting("Switch", true).setParent());
   private final BooleanSetting silentSwitch = this.add(new BooleanSetting("SilentSwitch", true, this.doSwitch::isOpen));
   private final Set<UUID> set = new HashSet<>();
   private final Timer timer = new Timer();
   private final Timer timer2 = new Timer();
   private static final double PEARL_LAUNCH_SPEED = 1.5;
   private static final double PEARL_GRAVITY = 0.03;
   private static final double PEARL_AIR_DRAG = 0.99;
   private static final double PEARL_WATER_DRAG = 0.8;

   public AntiMonkey() {
      super("AntiMonkey", Module.Category.Misc);
      this.setChinese("防猴子");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      this.set.clear();
   }

   @Override
   public void onDisable() {
      this.set.clear();
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!nullCheck()) {
         if (this.follow.getValue()) {
            this.handleFollow();
         }

         if (this.deathLock.getValue()) {
            this.handleDeathLock();
         }
      }
   }

   private void handleFollow() {
      if (this.timer.passedMs(this.cooldown.getValue() * 1000.0)) {
         Player lockTarget = null;
         if (this.followPlayer.getValue()) {
            lockTarget = this.findTarget(this.followPlayerRange.getValue());
         }

         for (Entity e : FlowerClient.THREAD.getEntities()) {
            if (e instanceof ThrownEnderpearl pearl && !this.set.contains(e.getUUID()) && pearl.getOwner() instanceof Player pearlOwner) {
               if (pearlOwner != mc.player && !FlowerClient.FRIEND.isFriend(pearlOwner)) {
                  if (lockTarget == null || pearlOwner.getUUID().equals(lockTarget.getUUID())) {
                     Vec3 landing = this.predictPearlLanding(pearl);
                     if (landing != null) {
                        if (mc.player.position().distanceTo(landing) < this.range.getValue()) {
                           this.set.add(e.getUUID());
                        } else if (this.hasEnderPearl()) {
                           float[] rots = this.computeAimRotations(landing);
                           if (rots != null && this.throwPearl(rots[0], rots[1])) {
                              this.set.add(e.getUUID());
                              this.timer.reset();
                              break;
                           }
                        }
                     }
                  }
               } else {
                  this.set.add(e.getUUID());
               }
            }
         }

         if (this.set.size() > 2048) {
            this.set.clear();
         }
      }
   }

   private void handleDeathLock() {
      if (this.timer2.passedMs(this.dlCooldown.getValue() * 1000.0)) {
         Player target = this.findTarget(this.dlRange.getValue());
         if (target != null) {
            Vec3 targetPos = target.position()
               .add(0.0, target.getBbHeight() / 2.0, 0.0);
            float[] rots = this.computeAimRotations(targetPos);
            if (rots != null) {
               if (!this.isAimMissed(rots[0], rots[1], targetPos)) {
                  if (this.hasEnderPearl()) {
                     if (this.throwPearl(rots[0], rots[1])) {
                        this.timer2.reset();
                     }
                  }
               }
            }
         }
      }
   }

   private Player findTarget(double maxDist) {
      Player best = null;
      double bestDist = 1.7976931348623157e+308;

      for (Player p : FlowerClient.THREAD.getPlayers()) {
         if (p != mc.player && p.isAlive() && !p.isRemoved() && !FlowerClient.FRIEND.isFriend(p)) {
            double d = mc.player.distanceTo(p);
            if (d < maxDist && (TargetPriority.compare(p, best) < 0 || TargetPriority.compare(p, best) == 0 && d < bestDist)) {
               bestDist = d;
               best = p;
            }
         }
      }

      return best;
   }

   private Vec3 predictPearlLanding(ThrownEnderpearl entity) {
      double x = entity.getX();
      double y = entity.getY();
      double z = entity.getZ();
      double mx = entity.getDeltaMovement().x;
      double my = entity.getDeltaMovement().y;
      double mz = entity.getDeltaMovement().z;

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
         BlockHitResult bhr = mc.level.clip(new ClipContext(last, pos, Block.OUTLINE, Fluid.NONE, entity));
         if (bhr != null && bhr.getType() == Type.BLOCK) {
            return bhr.getLocation();
         }

         if (y <= -65.0) {
            return null;
         }
      }

      return null;
   }

   private boolean isAimMissed(float yaw, float pitch, Vec3 target) {
      Vec3 hit = this.predictPlayerPearlLanding(yaw, pitch);
      return hit == null ? true : hit.distanceToSqr(target) > 4.0;
   }

   private Vec3 predictPlayerPearlLanding(float yaw, float pitch) {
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

   private float[] computeAimRotations(Vec3 target) {
      float yaw = (float)Math.toDegrees(Math.atan2(target.z - mc.player.getZ(), target.x - mc.player.getX())) - 90.0F;
      float bestPitch = -45.0F;
      double bestError = 1.7976931348623157e+308;

      for (float pitch = -45.0F; pitch <= 60.0F; pitch += 2.0F) {
         double error = this.computeLandingError(yaw, pitch, target);
         if (error < bestError) {
            bestError = error;
            bestPitch = pitch;
         }
      }

      for (float pitch = bestPitch - 3.0F;
         pitch <= bestPitch + 3.0F;
         pitch += 0.5F
      ) {
         double error = this.computeLandingError(yaw, pitch, target);
         if (error < bestError) {
            bestError = error;
            bestPitch = pitch;
         }
      }

      return new float[]{yaw, bestPitch};
   }

   private double computeLandingError(float yaw, float pitch, Vec3 target) {
      Vec3 landing = this.predictPlayerPearlLanding(yaw, pitch);
      return landing == null ? 1.7976931348623157e+308 : landing.distanceToSqr(target);
   }

   private boolean hasEnderPearl() {
      if (mc.player.getMainHandItem().is(Items.ENDER_PEARL) || mc.player.getOffhandItem().is(Items.ENDER_PEARL)) {
         return true;
      } else if (!this.doSwitch.getValue()) {
         return false;
      } else {
         return this.silentSwitch.getValue() ? InventoryUtil.findItemInventorySlotFromZero(Items.ENDER_PEARL) != -1 : InventoryUtil.findItem(Items.ENDER_PEARL) != -1;
      }
   }

   private boolean throwPearl(float yaw, float pitch) {
      if (mc.player.getMainHandItem().getItem() == Items.ENDER_PEARL) {
         FlowerClient.ROTATION.snapAt(yaw, pitch);
         sendSequencedPacket(id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, yaw, pitch));
         FlowerClient.ROTATION.snapBack();
         return true;
      }

      if (mc.player.getOffhandItem().getItem() == Items.ENDER_PEARL) {
         FlowerClient.ROTATION.snapAt(yaw, pitch);
         sendSequencedPacket(id -> new ServerboundUseItemPacket(InteractionHand.OFF_HAND, id, yaw, pitch));
         FlowerClient.ROTATION.snapBack();
         return true;
      }

      if (!this.doSwitch.getValue()) {
         return false;
      }

      if (this.silentSwitch.getValue()) {
         int pearlInv = InventoryUtil.findItemInventorySlotFromZero(Items.ENDER_PEARL);
         if (pearlInv == -1) {
            return false;
         }

         InventoryUtil.inventorySwap(pearlInv, mc.player.getInventory().getSelectedSlot());
         FlowerClient.ROTATION.snapAt(yaw, pitch);
         sendSequencedPacket(id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, yaw, pitch));
         FlowerClient.ROTATION.snapBack();
         InventoryUtil.inventorySwap(pearlInv, mc.player.getInventory().getSelectedSlot());
         EntityUtil.syncInventory();
         return true;
      } else {
         int pearlSlot = InventoryUtil.findItem(Items.ENDER_PEARL);
         if (pearlSlot == -1) {
            return false;
         }

         int old = mc.player.getInventory().getSelectedSlot();
         InventoryUtil.switchToSlot(pearlSlot);
         FlowerClient.ROTATION.snapAt(yaw, pitch);
         sendSequencedPacket(id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, yaw, pitch));
         FlowerClient.ROTATION.snapBack();
         InventoryUtil.switchToSlot(old);
         return true;
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "AntiMonkey";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.follow == setting) {
         return "follow";
      } else if (this.range == setting) {
         return "range";
      } else if (this.cooldown == setting) {
         return "cooldown";
      } else if (this.followPlayer == setting) {
         return "followPlayer";
      } else if (this.followPlayerRange == setting) {
         return "followPlayerRange";
      } else if (this.deathLock == setting) {
         return "deathLock";
      } else if (this.dlRange == setting) {
         return "dlRange";
      } else if (this.dlCooldown == setting) {
         return "dlCooldown";
      } else if (this.doSwitch == setting) {
         return "doSwitch";
      } else {
         return this.silentSwitch == setting ? "silentSwitch" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

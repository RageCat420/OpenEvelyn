package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.RotationEvent;
import Evelyn.client.api.events.impl.TickEvent;
import Evelyn.client.api.utils.combat.TargetPriority;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.visual.module.FlowerPortRuntime;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class AutoArrow extends Module {
   public static AutoArrow INSTANCE;
   private final EnumSetting<AutoArrow.Page> page = this.add(new EnumSetting<>("Page", AutoArrow.Page.AimBot));
   private final SliderSetting aimRange = this.add(
      new SliderSetting(
            "AimRange",
            60.0,
            10.0,
            120.0,
            () -> this.page.is(AutoArrow.Page.AimBot)
         )
         .setSuffix("m")
   );
   private final BooleanSetting ignoreFriends = this.add(new BooleanSetting("IgnoreFriends", true, () -> this.page.is(AutoArrow.Page.AimBot)));
   private final SliderSetting rotateSpeed = this.add(
      new SliderSetting(
         "RotateSpeed",
         0.7,
         0.1,
         1.0,
         0.01,
         () -> this.page.is(AutoArrow.Page.AimBot)
      )
   );
   private final SliderSetting aimPredictTicks = this.add(
      new SliderSetting(
            "PredictTicks",
            3.0,
            0.0,
            10.0,
            0.1,
            () -> this.page.is(AutoArrow.Page.AimBot)
         )
         .setSuffix("t")
   );
   private final SliderSetting gravityComp = this.add(
      new SliderSetting(
         "GravityComp",
         0.03,
         0.0,
         0.2,
         0.001,
         () -> this.page.is(AutoArrow.Page.AimBot)
      )
   );
   private final EnumSetting<AutoArrow.Priority> priority = this.add(
      new EnumSetting<>("Priority", AutoArrow.Priority.CROSSHAIR, () -> this.page.is(AutoArrow.Page.AimBot))
   );
   private final SliderSetting bowRange = this.add(
      new SliderSetting(
            "BowRange",
            60.0,
            10.0,
            120.0,
            () -> this.page.is(AutoArrow.Page.AutoBow)
         )
         .setSuffix("m")
   );
   private final BooleanSetting smart = this.add(new BooleanSetting("Smart", true, () -> this.page.is(AutoArrow.Page.Release)));
   private final SliderSetting releaseTicks = this.add(new SliderSetting("Ticks", 5, 0, 20, () -> this.page.is(AutoArrow.Page.Release) && !this.smart.getValue()));
   private final SliderSetting minTicks = this.add(new SliderSetting("MinTicks", 4, 0, 20, () -> this.page.is(AutoArrow.Page.Release) && this.smart.getValue()));
   private final SliderSetting maxTicks = this.add(new SliderSetting("MaxTicks", 20, 0, 20, () -> this.page.is(AutoArrow.Page.Release) && this.smart.getValue()));
   private final SliderSetting smartRange = this.add(new SliderSetting("SmartRange", 50, 5, 120, () -> this.page.is(AutoArrow.Page.Release) && this.smart.getValue()));
   private final BooleanSetting aimCheck = this.add(new BooleanSetting("AimCheck", true, () -> this.page.is(AutoArrow.Page.Release)));
   private final SliderSetting aimFov = this.add(
      new SliderSetting(
         "AimFov",
         3.0,
         0.1,
         20.0,
         0.1,
         () -> this.page.is(AutoArrow.Page.Release) && this.aimCheck.getValue()
      )
   );
   private final BooleanSetting tpsSync = this.add(new BooleanSetting("TPS-Sync", false, () -> this.page.is(AutoArrow.Page.Release)));
   private final BooleanSetting crossbow = this.add(new BooleanSetting("Crossbow", false, () -> this.page.is(AutoArrow.Page.Release)));
   private Player currentTarget = null;
   private Vec3 vec = null;
   private int previousSlot = -1;
   private boolean bowSwitched = false;
   private boolean autoUsingBow = false;

   public AutoArrow() {
      super("AutoArrow", Module.Category.Combat);
      this.setChinese("自动弓箭");
      INSTANCE = this;
   }

   @Override
   public String getInfo() {
      return this.currentTarget != null ? this.currentTarget.getName().getString() : null;
   }

   @Override
   public void onEnable() {
      this.currentTarget = null;
      this.vec = null;
      this.previousSlot = -1;
      this.bowSwitched = false;
      this.autoUsingBow = false;
   }

   @Override
   public void onDisable() {
      this.currentTarget = null;
      this.vec = null;
      if (mc.player != null) {
         if (this.autoUsingBow) {
            mc.options.keyUse.setDown(false);
            this.autoUsingBow = false;
         }

         if (this.bowSwitched && this.previousSlot != -1) {
            mc.player.getInventory().setSelectedSlot(this.previousSlot);
            this.previousSlot = -1;
            this.bowSwitched = false;
         }
      }
   }

   @EventListener
   public void onClientTick(ClientTickEvent event) {
      if (!nullCheck()) {
         if (!event.isPost()) {
            this.vec = null;
            if (!this.isUsingBow()) {
               this.currentTarget = null;
            } else {
               Player target = this.findBestTarget();
               this.currentTarget = target;
               if (target != null) {
                  Vec3 visible = this.findVisibleAimPoint(target);
                  if (visible != null) {
                     this.vec = this.predictAimPoint(visible, target);
                  }
               }
            }
         }
      }
   }

   @EventListener
   public void onRotate(RotationEvent event) {
      if (this.vec != null) {
         event.setTarget(this.vec, this.rotateSpeed.getValueFloat(), 10.0F);
      }
   }

   @EventListener
   public void onTick(TickEvent event) {
      if (!nullCheck()) {
         if (event.isPost()) {
            if (mc.player != null && mc.level != null) {
               this.updateBowUsage();
               this.handleRelease();
            }
         }
      }
   }

   private void updateBowUsage() {
      if (this.hasPlayerInBowRange()) {
         if (mc.player.getMainHandItem().getItem() != Items.BOW) {
            int bowSlot = this.findBowSlot();
            if (bowSlot == -1) {
               return;
            }

            if (!this.bowSwitched) {
               this.previousSlot = mc.player.getInventory().getSelectedSlot();
            }

            if (bowSlot < 9) {
               mc.player.getInventory().setSelectedSlot(bowSlot);
            } else {
               this.swapToHotbar(bowSlot, mc.player.getInventory().getSelectedSlot());
            }

            this.bowSwitched = true;
            return;
         }

         if (!this.autoUsingBow) {
            if (mc.gameMode != null) {
               mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            }

            mc.options.keyUse.setDown(true);
            this.autoUsingBow = true;
         }
      } else if (this.autoUsingBow) {
         mc.options.keyUse.setDown(false);
         this.autoUsingBow = false;
      }
   }

   private void handleRelease() {
      if (mc.player != null) {
         ItemStack mainhand = mc.player.getMainHandItem();
         if (mainhand.getItem() == Items.BOW) {
            if (!mc.player.isUsingItem()) {
               return;
            }

            float tpsOffset = this.tpsSync.getValue() ? this.getTpsOffset() : 0.0F;
            float needTicks = this.getRequiredChargeTicks();
            if (mc.player.getTicksUsingItem() + tpsOffset >= needTicks) {
               if (this.aimCheck.getValue() && this.vec != null && !FlowerClient.ROTATION.inFov(this.vec, this.aimFov.getValueFloat())) {
                  return;
               }

               this.sendReleasePacket();
               mc.player.releaseUsingItem();
            }
         } else if (this.crossbow.getValue()
            && mainhand.getItem() == Items.CROSSBOW
            && (float)mc.player.getTicksUsingItem() / CrossbowItem.getChargeDuration(mainhand, mc.player) > 1.0F) {
            this.sendReleasePacket();
            mc.player.releaseUsingItem();
            if (mc.gameMode != null) {
               mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            }
         }
      }
   }

   private void sendReleasePacket() {
      mc.getConnection().send(new ServerboundPlayerActionPacket(Action.RELEASE_USE_ITEM, BlockPos.ZERO, Direction.DOWN));
   }

   private float getRequiredChargeTicks() {
      if (!this.smart.getValue()) {
         return this.releaseTicks.getValueFloat();
      } else {
         return this.vec == null
            ? this.maxTicks.getValueFloat()
            : this.getRecommendedBowChargeTicks(this.minTicks.getValueFloat(), this.maxTicks.getValueFloat(), this.smartRange.getValueFloat());
      }
   }

   public float getRecommendedBowChargeTicks(float minT, float maxT, float sRange) {
      if (mc.player != null && this.vec != null) {
         double distance = mc.player.getEyePosition().distanceTo(this.vec);
         float ratio = (float)Mth.clamp(distance / sRange, 0.0, 1.0);
         return Mth.lerp(ratio, minT, maxT);
      } else {
         return maxT;
      }
   }

   private float getTpsOffset() {
      try {
         return 20.0F - FlowerClient.SERVER.getTPS();
      } catch (Exception e) {
         return 0.0F;
      }
   }

   private Player findBestTarget() {
      return mc.level == null
         ? null
         : mc.level
            .players()
            .stream()
            .filter(p -> p != mc.player)
            .filter(LivingEntity::isAlive)
            .filter(p -> !this.ignoreFriends.getValue() || !this.isFriend(p))
            .filter(p -> p.distanceTo(mc.player) <= this.aimRange.getValue())
            .filter(p -> this.findVisibleAimPoint(p) != null)
            .min(TargetPriority.comparator().thenComparingDouble(p -> {
               if (this.priority.getValue() == AutoArrow.Priority.DISTANCE) {
                  return p.distanceTo(mc.player);
               }

               Vec3 visible = this.findVisibleAimPoint((Player)p);
               if (visible == null) {
                  return 1.7976931348623157e+308;
               }

               Vec3 dir = visible.subtract(mc.player.getEyePosition()).normalize();
               Vec3 look = mc.player.getViewVector(1.0F);
               return -look.dot(dir);
            }))
            .orElse(null);
   }

   private Vec3 findVisibleAimPoint(Player target) {
      Vec3 head = new Vec3(target.getX(), target.getEyeY(), target.getZ());
      if (this.isVisible(head)) {
         return head;
      }

      Vec3 chest = new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ());
      if (this.isVisible(chest)) {
         return chest;
      }

      Vec3 feet = target.position();
      return this.isVisible(feet) ? feet : null;
   }

   private boolean isVisible(Vec3 pos) {
      Vec3 eyePos = mc.player.getEyePosition();
      ClipContext ctx = new ClipContext(eyePos, pos, Block.COLLIDER, Fluid.NONE, mc.player);
      HitResult result = mc.level.clip(ctx);
      return result.getType() == Type.MISS;
   }

   private Vec3 predictAimPoint(Vec3 targetPos, Player target) {
      Vec3 result = targetPos;
      Vec3 velocity = target.getDeltaMovement();
      Vec3 hVel = new Vec3(velocity.x, 0.0, velocity.z);
      if (hVel.lengthSqr() > 0.0001 && this.aimPredictTicks.getValue() > 0.0) {
         result = result.add(hVel.scale(this.aimPredictTicks.getValue()));
      }

      double distance = mc.player.getEyePosition().distanceTo(result);
      double yComp = distance * this.gravityComp.getValue();
      return result.add(0.0, yComp, 0.0);
   }

   private boolean isUsingBow() {
      return mc.player.isUsingItem() && mc.player.getUseItem().getItem() == Items.BOW;
   }

   private boolean hasPlayerInBowRange() {
      return mc.level == null
         ? false
         : mc.level.players().stream().filter(p -> p != mc.player).filter(LivingEntity::isAlive).anyMatch(p -> p.distanceTo(mc.player) <= this.bowRange.getValue());
   }

   private int findBowSlot() {
      for (int i = 0; i < 9; i++) {
         if (mc.player.getInventory().getItem(i).getItem() == Items.BOW) {
            return i;
         }
      }

      for (int i = 9; i < 36; i++) {
         if (mc.player.getInventory().getItem(i).getItem() == Items.BOW) {
            return i;
         }
      }

      return -1;
   }

   private void swapToHotbar(int from, int hotbarSlot) {
      if (mc.gameMode != null) {
         mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, from, hotbarSlot, ContainerInput.SWAP, mc.player);
      }
   }

   private boolean isFriend(Player player) {
      try {
         return FlowerClient.FRIEND.isFriend(player);
      } catch (Exception e) {
         return false;
      }
   }

   public boolean isActive() {
      return this.isOn() && (this.autoUsingBow || this.bowSwitched);
   }

   public Player getCurrentTarget() {
      return this.currentTarget;
   }

   public Vec3 getAimVec() {
      return this.vec;
   }

   @Override
   public String flowerConfigClassId() {
      return "AutoArrow";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.page == setting) {
         return "page";
      } else if (this.aimRange == setting) {
         return "aimRange";
      } else if (this.ignoreFriends == setting) {
         return "ignoreFriends";
      } else if (this.rotateSpeed == setting) {
         return "rotateSpeed";
      } else if (this.aimPredictTicks == setting) {
         return "aimPredictTicks";
      } else if (this.gravityComp == setting) {
         return "gravityComp";
      } else if (this.priority == setting) {
         return "priority";
      } else if (this.bowRange == setting) {
         return "bowRange";
      } else if (this.smart == setting) {
         return "smart";
      } else if (this.releaseTicks == setting) {
         return "releaseTicks";
      } else if (this.minTicks == setting) {
         return "minTicks";
      } else if (this.maxTicks == setting) {
         return "maxTicks";
      } else if (this.smartRange == setting) {
         return "smartRange";
      } else if (this.aimCheck == setting) {
         return "aimCheck";
      } else if (this.aimFov == setting) {
         return "aimFov";
      } else if (this.tpsSync == setting) {
         return "tpsSync";
      } else {
         return this.crossbow == setting ? "crossbow" : super.flowerConfigSettingFieldId(setting);
      }
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      LivingEntity target = FlowerPortRuntime.validTarget(this.currentTarget);
      return target != null ? target : super.evelyn$runtimeTarget();
   }

   private enum Page {
      AimBot,
      AutoBow,
      Release;
   }

   private enum Priority {
      CROSSHAIR,
      DISTANCE;
   }
}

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
   private int s = -1;
   private boolean t = false;
   private boolean u = false;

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
      this.s = -1;
      this.t = false;
      this.u = false;
   }

   @Override
   public void onDisable() {
      this.currentTarget = null;
      this.vec = null;
      if (mc.player != null) {
         if (this.u) {
            mc.options.keyUse.setDown(false);
            this.u = false;
         }

         if (this.t && this.s != -1) {
            mc.player.getInventory().setSelectedSlot(this.s);
            this.s = -1;
            this.t = false;
         }
      }
   }

   @EventListener
   public void onClientTick(ClientTickEvent event) {
      if (!nullCheck()) {
         if (!event.isPost()) {
            this.vec = null;
            if (!this.g()) {
               this.currentTarget = null;
            } else {
               Player target = this.f();
               this.currentTarget = target;
               if (target != null) {
                  Vec3 visible = this.a(target);
                  if (visible != null) {
                     this.vec = this.a(visible, target);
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
               this.a();
               this.b();
            }
         }
      }
   }

   private void a() {
      if (this.h()) {
         if (mc.player.getMainHandItem().getItem() != Items.BOW) {
            int bowSlot = this.i();
            if (bowSlot == -1) {
               return;
            }

            if (!this.t) {
               this.s = mc.player.getInventory().getSelectedSlot();
            }

            if (bowSlot < 9) {
               mc.player.getInventory().setSelectedSlot(bowSlot);
            } else {
               this.a(bowSlot, mc.player.getInventory().getSelectedSlot());
            }

            this.t = true;
            return;
         }

         if (!this.u) {
            if (mc.gameMode != null) {
               mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            }

            mc.options.keyUse.setDown(true);
            this.u = true;
         }
      } else if (this.u) {
         mc.options.keyUse.setDown(false);
         this.u = false;
      }
   }

   private void b() {
      if (mc.player != null) {
         ItemStack mainhand = mc.player.getMainHandItem();
         if (mainhand.getItem() == Items.BOW) {
            if (!mc.player.isUsingItem()) {
               return;
            }

            float tpsOffset = this.tpsSync.getValue() ? this.e() : 0.0F;
            float needTicks = this.d();
            if (mc.player.getTicksUsingItem() + tpsOffset >= needTicks) {
               if (this.aimCheck.getValue() && this.vec != null && !FlowerClient.ROTATION.inFov(this.vec, this.aimFov.getValueFloat())) {
                  return;
               }

               this.c();
               mc.player.releaseUsingItem();
            }
         } else if (this.crossbow.getValue()
            && mainhand.getItem() == Items.CROSSBOW
            && (float)mc.player.getTicksUsingItem() / CrossbowItem.getChargeDuration(mainhand, mc.player) > 1.0F) {
            this.c();
            mc.player.releaseUsingItem();
            if (mc.gameMode != null) {
               mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            }
         }
      }
   }

   private void c() {
      mc.getConnection().send(new ServerboundPlayerActionPacket(Action.RELEASE_USE_ITEM, BlockPos.ZERO, Direction.DOWN));
   }

   private float d() {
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

   private float e() {
      try {
         return 20.0F - FlowerClient.SERVER.getTPS();
      } catch (Exception e) {
         return 0.0F;
      }
   }

   private Player f() {
      return mc.level == null
         ? null
         : mc.level
            .players()
            .stream()
            .filter(p -> p != mc.player)
            .filter(LivingEntity::isAlive)
            .filter(p -> !this.ignoreFriends.getValue() || !this.b(p))
            .filter(p -> p.distanceTo(mc.player) <= this.aimRange.getValue())
            .filter(p -> this.a(p) != null)
            .min(TargetPriority.comparator().thenComparingDouble(p -> {
               if (this.priority.getValue() == AutoArrow.Priority.DISTANCE) {
                  return p.distanceTo(mc.player);
               }

               Vec3 visible = this.a((Player)p);
               if (visible == null) {
                  return 1.7976931348623157e+308;
               }

               Vec3 dir = visible.subtract(mc.player.getEyePosition()).normalize();
               Vec3 look = mc.player.getViewVector(1.0F);
               return -look.dot(dir);
            }))
            .orElse(null);
   }

   private Vec3 a(Player target) {
      Vec3 head = new Vec3(target.getX(), target.getEyeY(), target.getZ());
      if (this.a(head)) {
         return head;
      }

      Vec3 chest = new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ());
      if (this.a(chest)) {
         return chest;
      }

      Vec3 feet = target.position();
      return this.a(feet) ? feet : null;
   }

   private boolean a(Vec3 pos) {
      Vec3 eyePos = mc.player.getEyePosition();
      ClipContext ctx = new ClipContext(eyePos, pos, Block.COLLIDER, Fluid.NONE, mc.player);
      HitResult result = mc.level.clip(ctx);
      return result.getType() == Type.MISS;
   }

   private Vec3 a(Vec3 targetPos, Player target) {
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

   private boolean g() {
      return mc.player.isUsingItem() && mc.player.getUseItem().getItem() == Items.BOW;
   }

   private boolean h() {
      return mc.level == null
         ? false
         : mc.level.players().stream().filter(p -> p != mc.player).filter(LivingEntity::isAlive).anyMatch(p -> p.distanceTo(mc.player) <= this.bowRange.getValue());
   }

   private int i() {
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

   private void a(int from, int hotbarSlot) {
      if (mc.gameMode != null) {
         mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, from, hotbarSlot, ContainerInput.SWAP, mc.player);
      }
   }

   private boolean b(Player player) {
      try {
         return FlowerClient.FRIEND.isFriend(player);
      } catch (Exception e) {
         return false;
      }
   }

   public boolean isActive() {
      return this.isOn() && (this.u || this.t);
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

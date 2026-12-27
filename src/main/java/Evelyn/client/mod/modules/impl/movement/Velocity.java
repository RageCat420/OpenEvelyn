package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.EntityVelocityUpdateEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.TickEvent;
import Evelyn.client.api.events.impl.UpdateRotateEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.exploit.Blink;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

public class Velocity extends Module {
   public static Velocity INSTANCE;
   private final EnumSetting<Velocity.Mode> mode = this.add(new EnumSetting<>("Mode", Velocity.Mode.Plain));
   private final SliderSetting lagPause = this.add(
      new SliderSetting("LagPause", 50, 0, 500, () -> this.mode.is(Velocity.Mode.Grim) || this.mode.is(Velocity.Mode.Wall))
   );
   public final BooleanSetting ignorePearlLag = this.add(
      new BooleanSetting("IgnorePearlLag", true, () -> this.mode.is(Velocity.Mode.Grim) || this.mode.is(Velocity.Mode.Wall)).setParent()
   );
   private final SliderSetting phaseTime = this.add(
      new SliderSetting("PhaseTime", 250, 0, 1000, () -> (this.mode.is(Velocity.Mode.Grim) || this.mode.is(Velocity.Mode.Wall)) && this.ignorePearlLag.isOpen())
   );
   public final BooleanSetting noRotation = this.add(
      new BooleanSetting("NoRotation", false, () -> this.mode.is(Velocity.Mode.Grim) || this.mode.is(Velocity.Mode.Wall))
   );
   public final BooleanSetting flagInWall = this.add(
      new BooleanSetting("FlagInWall", false, () -> this.mode.is(Velocity.Mode.Grim) || this.mode.is(Velocity.Mode.Wall)).setParent()
   );
   public final BooleanSetting whenPushOutOfBlocks = this.add(
      new BooleanSetting("WhilePushOut", false, () -> (this.mode.is(Velocity.Mode.Grim) || this.mode.is(Velocity.Mode.Wall)) && this.flagInWall.isOpen())
   );
   public final BooleanSetting staticSetting = this.add(new BooleanSetting("Static", false, () -> this.mode.is(Velocity.Mode.Grim)));
   public final BooleanSetting cancelAll = this.add(new BooleanSetting("CancelAll", false, () -> !this.mode.is(Velocity.Mode.None)));
   private final SliderSetting horizontal = this.add(
      new SliderSetting(
         "Horizontal",
         0.0,
         0.0,
         100.0,
         1.0,
         () -> !this.mode.is(Velocity.Mode.None) && !this.cancelAll.getValue()
      )
   );
   private final SliderSetting vertical = this.add(
      new SliderSetting(
         "Vertical",
         0.0,
         0.0,
         100.0,
         1.0,
         () -> !this.mode.is(Velocity.Mode.None) && !this.cancelAll.getValue()
      )
   );
   public final BooleanSetting whileLiquid = this.add(new BooleanSetting("WhileLiquid", false));
   public final BooleanSetting whileElytra = this.add(new BooleanSetting("FallFlying", false));
   public final BooleanSetting noClimb = this.add(new BooleanSetting("NoClimb", false));
   public final BooleanSetting waterPush = this.add(new BooleanSetting("NoWaterPush", false));
   public final BooleanSetting entityPush = this.add(new BooleanSetting("NoEntityPush", true));
   public final BooleanSetting blockPush = this.add(new BooleanSetting("NoBlockPush", true));
   public final BooleanSetting fishBob = this.add(new BooleanSetting("NoFishBob", true));
   public final Timer pearlTimer = new Timer();
   private final Timer timer = new Timer();
   private boolean pendingVelocityFlag;
   static boolean pushOutOfBlocks = false;

   public Velocity() {
      super("Velocity", Module.Category.Movement);
      this.setChinese("反击退");
      INSTANCE = this;
   }

   @Override
   public String getInfo() {
      return this.mode.is(Velocity.Mode.None)
         ? null
         : this.mode.getValue().name() + ", " + (this.cancelAll.getValue() ? "Cancel" : this.horizontal.getValueInt() + "%, " + this.vertical.getValueInt() + "%");
   }

   @EventListener
   public void onRotate(UpdateRotateEvent event) {
      if (this.noRotation()) {
         event.setRotation(FlowerClient.ROTATION.rotationYaw, 89.0F);
      }
   }

   public boolean noRotation() {
      return this.isOn() && (this.mode.is(Velocity.Mode.Grim) || this.mode.is(Velocity.Mode.Wall)) && EntityUtil.isInsideBlock() && this.noRotation.getValue();
   }

   @EventListener
   public void onVelocity(EntityVelocityUpdateEvent event) {
      if (!nullCheck()
         && event.getEntity() == mc.player
         && !this.mode.is(Velocity.Mode.None)
         && (!mc.player.isInLiquid() || this.whileLiquid.getValue())
         && (!mc.player.isFallFlying() || this.whileElytra.getValue())) {
         switch ((Velocity.Mode)this.mode.getValue()) {
            case Plain:
            default:
               break;
            case Grim:
               if (!this.timer.passedMs(this.lagPause.getValue())) {
                  return;
               }

               if (!EntityUtil.isInsideBlock() && this.getPos() == null && (!this.staticSetting.getValue() || !MovementUtil.isStatic())) {
                  return;
               }

               if (event.getX() != 0.0 || event.getZ() != 0.0) {
                  this.pendingVelocityFlag = true;
               }
               break;
            case Wall:
               if (!this.timer.passedMs(this.lagPause.getValue())) {
                  return;
               }

               if (!EntityUtil.isInsideBlock()) {
                  return;
               }

               if (event.getX() != 0.0 || event.getZ() != 0.0) {
                  this.pendingVelocityFlag = true;
               }
         }

         if (this.cancelAll.getValue()) {
            event.cancel();
         } else {
            double h = this.horizontal.getValueInt() / 100.0;
            double v = this.vertical.getValueInt() / 100.0;
            event.setX(event.getX() * h);
            event.setZ(event.getZ() * h);
            event.setY(event.getY() * v);
         }
      }
   }

   @EventListener
   public void onReceivePacket(PacketEvent.Receive event) {
      if (event.getPacket() instanceof ClientboundPlayerPositionPacket && (!this.ignorePearlLag.getValue() || this.pearlTimer.passed(this.phaseTime.getValueInt()))) {
         this.timer.reset();
      }

      if (!nullCheck()
         && (!mc.player.isInLiquid() || this.whileLiquid.getValue())
         && this.fishBob.getValue()
         && event.getPacket() instanceof ClientboundEntityEventPacket packet
         && packet.getEventId() == 31
         && packet.getEntity(mc.level) instanceof FishingHook fishHook
         && fishHook.getHookedIn() == mc.player) {
         event.setCancelled(true);
      }
   }

   @EventListener
   public void onUpdate(TickEvent event) {
      if (!nullCheck() && !event.isPost() && (!mc.player.isInLiquid() || this.whileLiquid.getValue())) {
         if (this.flagInWall.getValue()) {
            pushOutOfBlocks = false;
            checkPushOutOfBlocks(
               mc.player.getX() - mc.player.getBbWidth() * 0.35,
               mc.player.getZ() + mc.player.getBbWidth() * 0.35
            );
            checkPushOutOfBlocks(
               mc.player.getX() - mc.player.getBbWidth() * 0.35,
               mc.player.getZ() - mc.player.getBbWidth() * 0.35
            );
            checkPushOutOfBlocks(
               mc.player.getX() + mc.player.getBbWidth() * 0.35,
               mc.player.getZ() - mc.player.getBbWidth() * 0.35
            );
            checkPushOutOfBlocks(
               mc.player.getX() + mc.player.getBbWidth() * 0.35,
               mc.player.getZ() + mc.player.getBbWidth() * 0.35
            );
         }

         if ((!Blink.INSTANCE.isOn() || !Blink.INSTANCE.pauseModule.getValue()) && this.pendingVelocityFlag) {
            if (this.timer.passedMs(this.lagPause.getValue())
               && (this.flagInWall.getValue() && (!pushOutOfBlocks || this.whenPushOutOfBlocks.getValue()) || !EntityUtil.isInsideBlock())) {
               mc.getConnection()
                  .send(
                     new PosRot(
                        mc.player.getX(),
                        mc.player.getY(),
                        mc.player.getZ(),
                        FlowerClient.ROTATION.rotationYaw,
                        FlowerClient.ROTATION.rotationPitch,
                        mc.player.onGround(),
                        MovementPackets.horizontalCollision()
                     )
                  );
               BlockPos pos = this.getPos();
               if (pos != null) {
                  mc.getConnection().send(new ServerboundPlayerActionPacket(Action.STOP_DESTROY_BLOCK, pos, mc.player.getDirection().getOpposite()));
               }
            }

            this.pendingVelocityFlag = false;
         }
      }
   }

   public BlockPos getPos() {
      return mc.level.getBlockState(mc.player.blockPosition().below()).getBlock() == Blocks.OBSIDIAN ? mc.player.blockPosition().below() : null;
   }

   private static void checkPushOutOfBlocks(double x, double z) {
      BlockPos blockPos = BlockPos.containing(x, mc.player.getY(), z);
      if (collidesWithPlayer(blockPos)) {
         double d = x - blockPos.getX();
         double e = z - blockPos.getZ();
         Direction direction = null;
         double f = 1.7976931348623157e+308;
         Direction[] directions = new Direction[]{Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH};

         for (Direction direction2 : directions) {
            double g = direction2.getAxis().choose(d, 0.0, e);
            double h = direction2.getAxisDirection() == AxisDirection.POSITIVE ? 1.0 - g : g;
            if (h < f && !collidesWithPlayer(blockPos.relative(direction2))) {
               f = h;
               direction = direction2;
            }
         }

         if (direction != null) {
            pushOutOfBlocks = true;
         }
      }
   }

   private static boolean collidesWithPlayer(BlockPos pos) {
      AABB box = mc.player.getBoundingBox();
      AABB box2 = new AABB(
            pos.getX(),
            box.minY,
            pos.getZ(),
            pos.getX() + 1.0,
            box.maxY,
            pos.getZ() + 1.0
         )
         .deflate(1e-07);
      return mc.player.level().collidesWithSuffocatingBlock(mc.player, box2);
   }

   @Override
   public String flowerConfigClassId() {
      return "Velocity";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.lagPause == setting) {
         return "lagPause";
      } else if (this.ignorePearlLag == setting) {
         return "ignorePearlLag";
      } else if (this.phaseTime == setting) {
         return "phaseTime";
      } else if (this.noRotation == setting) {
         return "noRotation";
      } else if (this.flagInWall == setting) {
         return "flagInWall";
      } else if (this.whenPushOutOfBlocks == setting) {
         return "whenPushOutOfBlocks";
      } else if (this.staticSetting == setting) {
         return "staticSetting";
      } else if (this.cancelAll == setting) {
         return "cancelAll";
      } else if (this.horizontal == setting) {
         return "horizontal";
      } else if (this.vertical == setting) {
         return "vertical";
      } else if (this.whileLiquid == setting) {
         return "whileLiquid";
      } else if (this.whileElytra == setting) {
         return "whileElytra";
      } else if (this.noClimb == setting) {
         return "noClimb";
      } else if (this.waterPush == setting) {
         return "waterPush";
      } else if (this.entityPush == setting) {
         return "entityPush";
      } else if (this.blockPush == setting) {
         return "blockPush";
      } else {
         return this.fishBob == setting ? "fishBob" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum Mode {
      Plain,
      Grim,
      Wall,
      None;
   }
}

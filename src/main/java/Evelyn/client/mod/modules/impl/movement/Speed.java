package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.asm.accessors.IFireworkRocketEntity;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.MoveEvent;
import Evelyn.client.api.events.impl.MovedEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.TravelEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.path.BaritoneUtil;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InputCompatibility;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.InventoryView;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.api.utils.player.PacketMotion;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public class Speed extends Module {
   public static Speed INSTANCE;
   private final EnumSetting<Speed.Mode> mode = this.add(new EnumSetting<>("Mode", Speed.Mode.Strafe));
   private final BooleanSetting windChargeBoost = this.add(new BooleanSetting("WindChargeBoost", false, () -> this.mode.is(Speed.Mode.Strafe)));
   private final SliderSetting timeUntilBoost = this.add(
      new SliderSetting(
            "TimeUntilBoost",
            50.0,
            0.0,
            1000.0,
            10.0,
            () -> this.mode.is(Speed.Mode.Strafe) && this.windChargeBoost.getValue()
         )
         .setSuffix("ms")
   );
   private final SliderSetting boostDelay = this.add(
      new SliderSetting(
            "BoostDelay",
            2000.0,
            500.0,
            10000.0,
            10.0,
            () -> this.mode.is(Speed.Mode.Strafe) && this.windChargeBoost.getValue()
         )
         .setSuffix("ms")
   );
   private final SliderSetting boostTime = this.add(
      new SliderSetting(
            "BoostTime",
            1000.0,
            100.0,
            5000.0,
            10.0,
            () -> this.mode.is(Speed.Mode.Strafe) && this.windChargeBoost.getValue()
         )
         .setSuffix("ms")
   );
   private final SliderSetting boostSpeed = this.add(
      new SliderSetting(
         "BoostSpeed",
         0.6,
         0.1,
         2.0,
         0.01,
         () -> this.mode.is(Speed.Mode.Strafe) && this.windChargeBoost.getValue()
      )
   );
   public final SliderSetting collideSpeed = this.add(
      new SliderSetting(
         "CollideSpeed",
         0.08,
         0.0,
         0.08,
         0.01,
         () -> this.mode.is(Speed.Mode.Grim)
      )
   );
   private final BooleanSetting strict = this.add(new BooleanSetting("Strict", true, () -> this.mode.is(Speed.Mode.Grim)));
   private final BooleanSetting boat = this.add(new BooleanSetting("BoatLongJump", true, () -> this.mode.is(Speed.Mode.Grim)));
   public final SliderSetting boatExpand = this.add(
      new SliderSetting(
         "BoatExpand",
         0.2,
         0.0,
         1.0,
         0.01,
         () -> this.mode.is(Speed.Mode.Grim)
      )
   );
   public final SliderSetting boatSpeed = this.add(
      new SliderSetting(
         "BoatSpeed",
         0.2,
         -2.0,
         2.0,
         0.01,
         () -> this.mode.is(Speed.Mode.Grim)
      )
   );
   public final SliderSetting boatJump = this.add(
      new SliderSetting(
         "BoatJump",
         0.2,
         0.0,
         2.0,
         0.01,
         () -> this.mode.is(Speed.Mode.Grim)
      )
   );
   private final BooleanSetting inWater = this.add(new BooleanSetting("InWater", false, () -> !this.mode.is(Speed.Mode.Grim) && !this.mode.is(Speed.Mode.Elytra)));
   private final BooleanSetting inBlock = this.add(new BooleanSetting("InBlock", false, () -> !this.mode.is(Speed.Mode.Grim) && !this.mode.is(Speed.Mode.Elytra)));
   private final BooleanSetting airStop = this.add(new BooleanSetting("AirStop", false, () -> !this.mode.is(Speed.Mode.Grim) && !this.mode.is(Speed.Mode.Elytra)));
   private final SliderSetting lagTime = this.add(
      new SliderSetting(
         "LagTime",
         500.0,
         0.0,
         1000.0,
         1.0,
         () -> !this.mode.is(Speed.Mode.Grim) && !this.mode.is(Speed.Mode.Elytra)
      )
   );
   private final BooleanSetting jump = this.add(new BooleanSetting("Jump", true, () -> this.mode.is(Speed.Mode.Strafe)));
   private final SliderSetting strafeSpeed = this.add(
      new SliderSetting(
         "NormalSpeed",
         0.2873,
         0.0,
         1.0,
         0.0001,
         () -> this.mode.is(Speed.Mode.Strafe)
      )
   );
   private final BooleanSetting explosions = this.add(new BooleanSetting("ExplosionsBoost", false, () -> this.mode.is(Speed.Mode.Strafe)));
   private final BooleanSetting velocity = this.add(new BooleanSetting("VelocityBoost", true, () -> this.mode.is(Speed.Mode.Strafe)));
   private final SliderSetting multiplier = this.add(
      new SliderSetting(
         "H-Factor",
         1.0,
         0.0,
         5.0,
         0.01,
         () -> this.mode.is(Speed.Mode.Strafe)
      )
   );
   private final SliderSetting vertical = this.add(
      new SliderSetting(
         "V-Factor",
         1.0,
         0.0,
         5.0,
         0.01,
         () -> this.mode.is(Speed.Mode.Strafe)
      )
   );
   private final SliderSetting coolDown = this.add(
      new SliderSetting(
         "CoolDown",
         1000.0,
         0.0,
         5000.0,
         1.0,
         () -> this.mode.is(Speed.Mode.Strafe)
      )
   );
   private final BooleanSetting slow = this.add(new BooleanSetting("Slowness", false, () -> this.mode.is(Speed.Mode.Strafe)));
   private final SliderSetting elytraSpeed = this.add(
      new SliderSetting(
         "Speed",
         1.0,
         0.1,
         10.0,
         () -> this.mode.is(Speed.Mode.Elytra)
      )
   );
   private final SliderSetting elytraFireworkDelay = this.add(
      new SliderSetting(
            "FireworkDelay",
            1500.0,
            200.0,
            10000.0,
            50.0,
            () -> this.mode.is(Speed.Mode.Elytra)
         )
         .setSuffix("ms")
   );
   private final SliderSetting elytraDownSpeed = this.add(
      new SliderSetting(
         "DownSpeed",
         1.0,
         0.1,
         10.0,
         () -> this.mode.is(Speed.Mode.Elytra)
      )
   );
   private final Timer timer = new Timer();
   private final Timer timer2 = new Timer();
   private boolean hasElytra = false;
   private boolean elytraFlightActive = false;
   private final Timer timer3 = new Timer();
   private final Timer timer4 = new Timer();
   private boolean stop;
   private double currentSpeed;
   private double distance;
   private int strictTickCounter;
   private int strictStage = 4;
   private int strafeStage;
   private double knockbackBoost;
   private boolean jumpBoostToggle;
   private long windChargeTime = 0L;
   private boolean windChargeReady = true;

   public Speed() {
      super("Speed", Module.Category.Movement);
      this.setChinese("加速");
      INSTANCE = this;
   }

   @Override
   public String getInfo() {
      return this.mode.getValue().name();
   }

   @Override
   public void onEnable() {
      if (mc.player != null) {
         this.currentSpeed = MovementUtil.getSpeed(false);
         this.distance = MovementUtil.getDistance2D();
      }

      this.strafeStage = 4;
      if (this.mode.is(Speed.Mode.Elytra)) {
         this.hasElytra = false;
         this.elytraFlightActive = false;
         this.timer.setMs(99999999L);
      }

      this.timer2.reset();
      this.windChargeReady = true;
      this.windChargeTime = 0L;
   }

   @Override
   public void onDisable() {
      if (this.mode.is(Speed.Mode.Elytra)) {
         this.hasElytra = false;
         this.elytraFlightActive = false;
      }
   }

   @EventListener(priority = 100)
   public void invoke(PacketEvent.Receive event) {
      if (!BaritoneUtil.isActive()) {
         if (this.mode.is(Speed.Mode.Strafe)) {
            if (event.getPacket() instanceof ClientboundSetEntityMotionPacket packet) {
               if (mc.player != null && packet.id() == mc.player.getId() && this.velocity.getValue()) {
                  double spd = Math.sqrt(packet.movement().x * packet.movement().x + packet.movement().z * packet.movement().z);
                  this.knockbackBoost = this.timer3.passed(this.coolDown.getValueInt()) ? spd : spd - this.knockbackBoost;
                  if (this.knockbackBoost > 0.0) {
                     this.timer3.reset();
                     this.currentSpeed = this.currentSpeed + this.knockbackBoost * this.multiplier.getValue();
                     this.distance = this.distance + this.knockbackBoost * this.multiplier.getValue();
                     if (MovementUtil.getMotionY() > 0.0 && this.vertical.getValue() != 0.0) {
                        MovementUtil.setMotionY(MovementUtil.getMotionY() * this.vertical.getValue());
                     }
                  }
               }
            } else if (event.getPacket() instanceof ClientboundExplodePacket packetx
               && this.explosions.getValue()
               && mc.player.position().distanceTo(new Vec3(packetx.center().x, packetx.center().y, packetx.center().z))
                  < 15.0) {
               double spd = Math.sqrt(
                  PacketMotion.explosion(packetx).x * PacketMotion.explosion(packetx).x + PacketMotion.explosion(packetx).z * PacketMotion.explosion(packetx).z
               );
               this.knockbackBoost = this.timer3.passed(this.coolDown.getValueInt()) ? spd : spd - this.knockbackBoost;
               if (this.knockbackBoost > 0.0) {
                  this.timer3.reset();
                  this.currentSpeed = this.currentSpeed + this.knockbackBoost * this.multiplier.getValue();
                  this.distance = this.distance + this.knockbackBoost * this.multiplier.getValue();
                  if (MovementUtil.getMotionY() > 0.0) {
                     MovementUtil.setMotionY(MovementUtil.getMotionY() * this.vertical.getValue());
                  }
               }
            }
         }

         if (event.getPacket() instanceof ClientboundPlayerPositionPacket) {
            this.timer4.reset();
            this.resetStrafe();
         }
      }
   }

   @EventListener
   public void onMove(MovedEvent event) {
      if (!nullCheck()) {
         double dx = mc.player.getX() - mc.player.xo;
         double dz = mc.player.getZ() - mc.player.zo;
         this.distance = Math.sqrt(dx * dx + dz * dz);
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.mode.is(Speed.Mode.Strafe) && this.windChargeBoost.getValue() && MovementUtil.isMoving()) {
         boolean canThrow = this.windChargeReady;
         if (!canThrow) {
            canThrow = this.timer2.passed(this.boostDelay.getValueInt());
         }

         if (canThrow) {
            this.useWindCharge();
            this.windChargeReady = false;
         }
      }

      if (this.mode.is(Speed.Mode.Grim)) {
         if (MovementUtil.isMoving()) {
            int collisions = 0;
            AABB box = this.strict.getValue() ? mc.player.getBoundingBox() : mc.player.getBoundingBox().inflate(1.0);

            for (Entity entity : FlowerClient.THREAD.getEntities()) {
               AABB entityBox = entity.getBoundingBox();
               if (this.boat.getValue() && mc.player.onGround() && entity instanceof Boat && box.intersects(entityBox.inflate(this.boatExpand.getValue()))) {
                  double yaw = Math.toRadians(Sprint.getSprintYaw(mc.player.getYRot()));
                  double b = this.boatSpeed.getValue();
                  mc.player.setDeltaMovement(-Math.sin(yaw) * b, this.boatJump.getValue(), Math.cos(yaw) * b);
                  return;
               }

               if (box.intersects(entityBox) && this.isCollidableEntity(entity)) {
                  collisions++;
               }
            }

            double yaw = Math.toRadians(Sprint.getSprintYaw(mc.player.getYRot()));
            double b = this.collideSpeed.getValue() * collisions;
            mc.player.push(-Math.sin(yaw) * b, 0.0, Math.cos(yaw) * b);
         }
      } else {
         if (this.mode.is(Speed.Mode.Elytra)) {
            this.updateElytra();
         }
      }
   }

   private void useWindCharge() {
      if (mc.level != null && mc.player != null) {
         int windChargeSlot = -1;
         boolean fromInventory = false;
         if (mc.player.getMainHandItem().getItem() == Items.WIND_CHARGE) {
            windChargeSlot = mc.player.getInventory().getSelectedSlot();
         } else if ((windChargeSlot = InventoryUtil.findItem(Items.WIND_CHARGE)) == -1
            && (windChargeSlot = InventoryUtil.findItemInventorySlotFromZero(Items.WIND_CHARGE)) != -1) {
            fromInventory = true;
         }

         if (windChargeSlot != -1) {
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
            this.timer2.reset();
            this.windChargeTime = System.currentTimeMillis();
         }
      }
   }

   private void updateElytra() {
      if (mc.player != null && mc.level != null) {
         this.hasElytra = false;

         for (ItemStack is : InventoryView.armor(mc.player)) {
            if (is.getItem() == Items.ELYTRA) {
               this.hasElytra = true;
               break;
            }
         }

         if (!this.hasElytra) {
            this.hasElytra = InventoryUtil.findItemInventorySlot(Items.ELYTRA) != -1;
         }

         if (this.hasElytra) {
            if (!mc.player.onGround()) {
               if (!mc.player.isFallFlying() && mc.player.getDeltaMovement().y() < 0.0) {
                  this.equipElytraAndFly();
               }

               if (mc.player.isFallFlying() && MovementUtil.isMoving()) {
                  this.tryUseFirework();
               }
            }
         }
      }
   }

   private void equipElytraAndFly() {
      if (mc.player != null) {
         ItemStack chestItem = InventoryView.armor(mc.player.getInventory()).get(2);
         if (chestItem.getItem() == Items.ELYTRA) {
            this.startFallFlying();
         } else {
            int elytraHotbar = InventoryUtil.findItem(Items.ELYTRA);
            if (elytraHotbar != -1) {
               mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 6, elytraHotbar, ContainerInput.SWAP, mc.player);
               this.startFallFlying();
               mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 6, elytraHotbar, ContainerInput.SWAP, mc.player);
            } else {
               int elytraInventory = InventoryUtil.findItemInventorySlot(Items.ELYTRA);
               if (elytraInventory == -1) {
                  return;
               }

               mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, elytraInventory, 0, ContainerInput.PICKUP, mc.player);
               mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 6, 0, ContainerInput.PICKUP, mc.player);
               this.startFallFlying();
               mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 6, 0, ContainerInput.PICKUP, mc.player);
               mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, elytraInventory, 0, ContainerInput.PICKUP, mc.player);
            }
         }
      }
   }

   private void startFallFlying() {
      mc.getConnection().send(new ServerboundPlayerCommandPacket(mc.player, Action.START_FALL_FLYING));
      mc.player.startFallFlying();
   }

   @EventListener
   public void onElytraTravel(TravelEvent event) {
      if (!nullCheck()) {
         if (this.mode.is(Speed.Mode.Elytra)) {
            if (this.hasElytra) {
               if (mc.player.isFallFlying()) {
                  if (!event.isPost()) {
                     if (!mc.player.onGround() && mc.player.getDeltaMovement().y < -0.05) {
                        this.setMotionY(0.0);
                     }

                     if (mc.options.keyShift.isDown() && InputCompatibility.jumping(mc.player.input)) {
                        this.setMotionY(0.0);
                     } else if (mc.options.keyShift.isDown()) {
                        this.setMotionY(-this.elytraDownSpeed.getValue());
                     } else if (InputCompatibility.jumping(mc.player.input)) {
                        this.setMotionY(1.0);
                     } else {
                        this.setMotionY(-3e-11);
                     }

                     double[] dir = MovementUtil.directionSpeed(this.elytraSpeed.getValue());
                     this.setMotionX(dir[0]);
                     this.setMotionZ(dir[1]);
                     this.setMotionY(this.getMotionY() * 0.99);
                     this.setMotionX(this.getMotionX() * 0.98);
                     this.setMotionZ(this.getMotionZ() * 0.99);
                     event.cancel();
                     mc.player.move(MoverType.SELF, mc.player.getDeltaMovement());
                  }
               }
            }
         }
      }
   }

   private void tryUseFirework() {
      if (!mc.player.isUsingItem()) {
         if (this.timer.passed((long)this.elytraFireworkDelay.getValue())) {
            for (Entity entity : FlowerClient.THREAD.getEntities()) {
               if (entity instanceof FireworkRocketEntity frw && ((IFireworkRocketEntity)frw).getShooter() == mc.player) {
                  return;
               }
            }

            this.useFirework();
            this.timer.reset();
         }
      }
   }

   private void useFirework() {
      if (mc.player.getMainHandItem().is(Items.FIREWORK_ROCKET)) {
         this.sendUseItemPacket();
      } else {
         int firework = InventoryUtil.findItemInventorySlot(Items.FIREWORK_ROCKET);
         if (firework != -1) {
            InventoryUtil.inventorySwap(firework, mc.player.getInventory().getSelectedSlot());
            this.sendUseItemPacket();
            InventoryUtil.inventorySwap(firework, mc.player.getInventory().getSelectedSlot());
            EntityUtil.syncInventory();
         } else {
            firework = InventoryUtil.findItem(Items.FIREWORK_ROCKET);
            if (firework != -1) {
               int oldSlot = mc.player.getInventory().getSelectedSlot();
               InventoryUtil.switchToSlot(firework);
               this.sendUseItemPacket();
               InventoryUtil.switchToSlot(oldSlot);
            }
         }
      }
   }

   private void sendUseItemPacket() {
      sendSequencedPacket(
         id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, FlowerClient.ROTATION.getLastYaw(), FlowerClient.ROTATION.getLastPitch())
      );
   }

   public boolean isElytraNoAnimation() {
      return this.isOn() && this.mode.is(Speed.Mode.Elytra) && mc.player != null && mc.player.isFallFlying();
   }

   private boolean isCollidableEntity(Entity entity) {
      return entity != mc.player && entity instanceof LivingEntity && !(entity instanceof ArmorStand);
   }

   @EventListener
   public void invoke(MoveEvent event) {
      if (!this.mode.is(Speed.Mode.Elytra)) {
         if (!MovementUtil.isMoving() && this.airStop.getValue() && !this.mode.is(Speed.Mode.Grim)) {
            MovementUtil.setMotionX(0.0);
            MovementUtil.setMotionZ(0.0);
         }

         if ((this.inWater.getValue() || !mc.player.isUnderWater() && !mc.player.isInWater() && !mc.player.isInLava())
            && !mc.player.isHandsBusy()
            && !mc.player.isSuppressingSlidingDownLadder()
            && (this.inBlock.getValue() || !EntityUtil.isInsideBlock())
            && !mc.player.getAbilities().flying
            && !mc.player.isFallFlying()
            && MovementUtil.isMoving()) {
            if (!this.mode.is(Speed.Mode.Strafe)) {
               double speedEffect = 1.0;
               double slowEffect = 1.0;
               if (mc.player.hasEffect(MobEffects.SPEED)) {
                  double amp = mc.player.getEffect(MobEffects.SPEED).getAmplifier();
                  speedEffect = 1.0
                     + 0.2 * (amp + 1.0);
               }

               if (mc.player.hasEffect(MobEffects.SLOWNESS)) {
                  double amp = mc.player.getEffect(MobEffects.SLOWNESS).getAmplifier();
                  slowEffect = 1.0
                     + 0.2 * (amp + 1.0);
               }

               double base = 0.2872999906539917 * speedEffect / slowEffect;
               float jumpEffect = 0.0F;
               if (mc.player.hasEffect(MobEffects.JUMP_BOOST)) {
                  jumpEffect += (mc.player.getEffect(MobEffects.JUMP_BOOST).getAmplifier() + 1) * 0.1F;
               }

               if (this.mode.getValue() == Speed.Mode.StrafeStrict) {
                  if (!this.timer4.passed(this.lagTime.getValueInt())) {
                     return;
                  }

                  if (this.strictStage == 1) {
                     this.currentSpeed = 1.350000023841858 * base - 0.009999999776482582;
                  } else if (this.strictStage == 2) {
                     if (InputCompatibility.jumping(mc.player.input) || !mc.player.onGround()) {
                        return;
                     }

                     float j = 0.39999995F + jumpEffect;
                     event.setY(j);
                     MovementUtil.setMotionY(j);
                     this.currentSpeed = this.currentSpeed * 2.149;
                  } else if (this.strictStage == 3) {
                     this.currentSpeed = this.distance - 0.66 * (this.distance - base);
                  } else {
                     if ((
                           !mc.level
                                 .noCollision(
                                    mc.player,
                                    mc.player.getBoundingBox().move(0.0, mc.player.getDeltaMovement().y(), 0.0)
                                 )
                              || mc.player.verticalCollision
                        )
                        && this.strictStage > 0) {
                        this.strictStage = 1;
                     }

                     this.currentSpeed = this.distance - this.distance / 159.0;
                  }

                  this.strictTickCounter++;
                  this.currentSpeed = Math.max(this.currentSpeed, base);
                  double baseMax = 0.465 * speedEffect / slowEffect;
                  double baseMin = 0.44 * speedEffect / slowEffect;
                  this.currentSpeed = Math.min(this.currentSpeed, this.strictTickCounter > 25 ? baseMax : baseMin);
                  if (this.strictTickCounter > 50) {
                     this.strictTickCounter = 0;
                  }

                  Vec2 motion = this.handleStrafeMotion((float)this.currentSpeed);
                  event.setX(motion.x);
                  event.setZ(motion.y);
                  this.strictStage++;
               }
            } else if (this.stop) {
               this.stop = false;
            } else if (this.timer4.passed(this.lagTime.getValueInt())) {
               if (this.strafeStage == 1) {
                  this.currentSpeed = 1.35 * MovementUtil.getSpeed(this.slow.getValue(), this.strafeSpeed.getValue())
                     - 0.01;
               } else if (this.strafeStage != 2 || !mc.player.onGround() || !mc.options.keyJump.isDown() && !this.jump.getValue()) {
                  if (this.strafeStage == 3) {
                     this.currentSpeed = this.distance
                        - 0.66 * (this.distance - MovementUtil.getSpeed(this.slow.getValue(), this.strafeSpeed.getValue()));
                     this.jumpBoostToggle = !this.jumpBoostToggle;
                  } else {
                     if ((
                           BlockUtil.canCollide(
                                 null, mc.player.getBoundingBox().move(0.0, MovementUtil.getMotionY(), 0.0)
                              )
                              || mc.player.minorHorizontalCollision
                        )
                        && this.strafeStage > 0) {
                        this.strafeStage = 1;
                     }

                     this.currentSpeed = this.distance - this.distance / 159.0;
                  }
               } else {
                  double yMotion = 0.3999 + MovementUtil.getJumpSpeed();
                  MovementUtil.setMotionY(yMotion);
                  event.setY(yMotion);
                  this.currentSpeed = this.currentSpeed * (this.jumpBoostToggle ? 1.6835 : 1.395);
               }

               this.currentSpeed = Math.min(this.currentSpeed, 10.0);
               this.currentSpeed = Math.max(this.currentSpeed, MovementUtil.getSpeed(this.slow.getValue(), this.strafeSpeed.getValue()));
               if (this.windChargeBoost.getValue() && this.windChargeTime != 0L) {
                  long now = System.currentTimeMillis();
                  long waitTime = (long)this.timeUntilBoost.getValue();
                  long totalTime = waitTime + (long)this.boostTime.getValue();
                  long elapsed = now - this.windChargeTime;
                  if (elapsed >= waitTime && elapsed < totalTime) {
                     this.currentSpeed = this.boostSpeed.getValue();
                  } else if (elapsed >= totalTime) {
                     this.windChargeTime = 0L;
                  }
               }

               double n = InputCompatibility.forward(mc.player.input);
               double n2 = InputCompatibility.strafe(mc.player.input);
               double n3 = mc.player.getYRot();
               if (n == 0.0 && n2 == 0.0) {
                  event.setX(0.0);
                  event.setZ(0.0);
               } else if (n != 0.0 && n2 != 0.0) {
                  n *= Math.sin(0.7853981633974483);
                  n2 *= Math.cos(0.7853981633974483);
               }

               event.setX(
                  (n * this.currentSpeed * -Math.sin(Math.toRadians(n3)) + n2 * this.currentSpeed * Math.cos(Math.toRadians(n3))) * 0.99
               );
               event.setZ(
                  (n * this.currentSpeed * Math.cos(Math.toRadians(n3)) - n2 * this.currentSpeed * -Math.sin(Math.toRadians(n3))) * 0.99
               );
               this.strafeStage++;
            }
         } else {
            this.resetStrafe();
            this.stop = true;
         }
      }
   }

   public Vec2 handleStrafeMotion(float spd) {
      float forward = InputCompatibility.forward(mc.player.input);
      float strafeSide = InputCompatibility.strafe(mc.player.input);
      float yaw = mc.player.yRotO + (mc.player.getYRot() - mc.player.yRotO) * mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
      if (forward == 0.0F && strafeSide == 0.0F) {
         return Vec2.ZERO;
      }

      if (forward != 0.0F) {
         if (strafeSide >= 1.0F) {
            yaw += forward > 0.0F ? -45.0F : 45.0F;
            strafeSide = 0.0F;
         } else if (strafeSide <= -1.0F) {
            yaw += forward > 0.0F ? 45.0F : -45.0F;
            strafeSide = 0.0F;
         }

         forward = forward > 0.0F ? 1.0F : -1.0F;
      }

      float rx = (float)Math.cos(Math.toRadians(yaw));
      float rz = (float)(-Math.sin(Math.toRadians(yaw)));
      return new Vec2(forward * spd * rz + strafeSide * spd * rx, forward * spd * rx - strafeSide * spd * rz);
   }

   public void resetStrafe() {
      this.strictStage = 4;
      this.strictTickCounter = 0;
      this.currentSpeed = 0.0;
      this.distance = 0.0;
   }

   private double getMotionX() {
      return MovementUtil.getMotionX();
   }

   private void setMotionX(double v) {
      MovementUtil.setMotionX(v);
   }

   private double getMotionY() {
      return MovementUtil.getMotionY();
   }

   private void setMotionY(double v) {
      MovementUtil.setMotionY(v);
   }

   private double getMotionZ() {
      return MovementUtil.getMotionZ();
   }

   private void setMotionZ(double v) {
      MovementUtil.setMotionZ(v);
   }

   @Override
   public String flowerConfigClassId() {
      return "Speed";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.windChargeBoost == setting) {
         return "windChargeBoost";
      } else if (this.timeUntilBoost == setting) {
         return "timeUntilBoost";
      } else if (this.boostDelay == setting) {
         return "boostDelay";
      } else if (this.boostTime == setting) {
         return "boostTime";
      } else if (this.boostSpeed == setting) {
         return "boostSpeed";
      } else if (this.collideSpeed == setting) {
         return "collideSpeed";
      } else if (this.strict == setting) {
         return "strict";
      } else if (this.boat == setting) {
         return "boat";
      } else if (this.boatExpand == setting) {
         return "boatExpand";
      } else if (this.boatSpeed == setting) {
         return "boatSpeed";
      } else if (this.boatJump == setting) {
         return "boatJump";
      } else if (this.inWater == setting) {
         return "inWater";
      } else if (this.inBlock == setting) {
         return "inBlock";
      } else if (this.airStop == setting) {
         return "airStop";
      } else if (this.lagTime == setting) {
         return "lagTime";
      } else if (this.jump == setting) {
         return "jump";
      } else if (this.strafeSpeed == setting) {
         return "strafeSpeed";
      } else if (this.explosions == setting) {
         return "explosions";
      } else if (this.velocity == setting) {
         return "velocity";
      } else if (this.multiplier == setting) {
         return "multiplier";
      } else if (this.vertical == setting) {
         return "vertical";
      } else if (this.coolDown == setting) {
         return "coolDown";
      } else if (this.slow == setting) {
         return "slow";
      } else if (this.elytraSpeed == setting) {
         return "elytraSpeed";
      } else if (this.elytraFireworkDelay == setting) {
         return "elytraFireworkDelay";
      } else {
         return this.elytraDownSpeed == setting ? "elytraDownSpeed" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum Mode {
      Strafe,
      StrafeStrict,
      Grim,
      Elytra;
   }
}

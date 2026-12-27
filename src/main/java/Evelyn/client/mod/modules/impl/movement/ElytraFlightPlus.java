package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.asm.accessors.IFireworkRocketEntity;
import Evelyn.asm.accessors.ILivingEntity;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.MoveEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.TravelEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.events.impl.UpdateRotateEvent;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.math.MathUtil;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InputCompatibility;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.AntiCheat;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.navigation.FlightHooks;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public class ElytraFlightPlus extends Module {
   public static ElytraFlightPlus INSTANCE;
   public final EnumSetting<ElytraFlightPlus.Mode> mode = this.add(new EnumSetting<>("Mode", ElytraFlightPlus.Mode.Control));
   public final BooleanSetting autoElytra = this.add(new BooleanSetting("AutoElytra", true));
   public final BooleanSetting infiniteDura = this.add(new BooleanSetting("InfiniteDura", false));
   public final BooleanSetting packet = this.add(new BooleanSetting("Packet", false).setParent());
   private final SliderSetting packetDelay = this.add(
      new SliderSetting(
         "PacketDelay",
         0.0,
         0.0,
         20.0,
         1.0,
         this.packet::isOpen
      )
   );
   private final BooleanSetting setFlag = this.add(new BooleanSetting("SetFlag", false, () -> !this.mode.is(ElytraFlightPlus.Mode.Bounce)));
   private final BooleanSetting firework = this.add(new BooleanSetting("Firework", false).setParent());
   public final BindSetting fireWork = this.add(new BindSetting("FireWorkBind", -1, this.firework::isOpen));
   public final BooleanSetting packetInteract = this.add(new BooleanSetting("PacketInteract", true, this.firework::isOpen));
   public final BooleanSetting inventory = this.add(new BooleanSetting("InventorySwap", true, this.firework::isOpen));
   public final BooleanSetting onlyOne = this.add(new BooleanSetting("OnlyOne", true, this.firework::isOpen));
   private final BooleanSetting usingPause = this.add(new BooleanSetting("UsingPause", true, this.firework::isOpen));
   public final BooleanSetting autoJump = this.add(new BooleanSetting("AutoJump", true, () -> this.mode.is(ElytraFlightPlus.Mode.Bounce)));
   public final SliderSetting upPitch = this.add(
      new SliderSetting(
         "UpPitch",
         0.0,
         0.0,
         90.0,
         () -> this.mode.getValue() == ElytraFlightPlus.Mode.Control
      )
   );
   public final SliderSetting upFactor = this.add(
      new SliderSetting(
         "UpFactor",
         1.8,
         0.0,
         10.0,
         () -> this.mode.getValue() == ElytraFlightPlus.Mode.Control
      )
   );
   public final SliderSetting downFactor = this.add(
      new SliderSetting(
         "FallSpeed",
         0.0,
         0.0,
         10.0,
         () -> this.mode.getValue() == ElytraFlightPlus.Mode.Control
      )
   );
   public final SliderSetting speed = this.add(
      new SliderSetting(
         "Speed",
         1.8,
         0.10000000149011612,
         10.0,
         0.01,
         () -> this.mode.getValue() == ElytraFlightPlus.Mode.Control
      )
   );
   public final BooleanSetting speedLimit = this.add(new BooleanSetting("SpeedLimit", false, () -> this.mode.getValue() == ElytraFlightPlus.Mode.Control));
   public final SliderSetting maxSpeed = this.add(
      new SliderSetting(
         "MaxSpeed",
         10.0,
         0.10000000149011612,
         10.0,
         () -> this.speedLimit.getValue() && this.mode.getValue() == ElytraFlightPlus.Mode.Control
      )
   );
   public final BooleanSetting noDrag = this.add(new BooleanSetting("NoDrag", false, () -> this.mode.getValue() == ElytraFlightPlus.Mode.Control));
   public final Timer fireworkTimer = new Timer();
   private final BooleanSetting autoStop = this.add(new BooleanSetting("AutoStop", true));
   private final BooleanSetting sprint = this.add(new BooleanSetting("Sprint", true, () -> this.mode.is(ElytraFlightPlus.Mode.Bounce)));
   private final SliderSetting pitch = this.add(
      new SliderSetting(
         "Pitch",
         88.0,
         -90.0,
         90.0,
         0.1,
         () -> this.mode.is(ElytraFlightPlus.Mode.Bounce)
      )
   );
   private final BooleanSetting instantFly = this.add(new BooleanSetting("AutoStart", true, () -> !this.mode.is(ElytraFlightPlus.Mode.Bounce)));
   private final BooleanSetting checkSpeed = this.add(new BooleanSetting("CheckSpeed", false, () -> !this.mode.is(ElytraFlightPlus.Mode.Bounce)));
   public final SliderSetting minSpeed = this.add(
      new SliderSetting(
         "MinSpeed",
         70.0,
         0.1,
         200.0,
         () -> !this.mode.is(ElytraFlightPlus.Mode.Bounce)
      )
   );
   private final SliderSetting delay = this.add(
      new SliderSetting(
         "Delay",
         1500.0,
         0.0,
         20000.0,
         50.0,
         () -> !this.mode.is(ElytraFlightPlus.Mode.Bounce)
      )
   );
   private final SliderSetting timeout = this.add(
      new SliderSetting(
         "Timeout",
         0.0,
         0.1,
         1.0,
         0.1,
         () -> !this.mode.is(ElytraFlightPlus.Mode.Bounce)
      )
   );
   private final SliderSetting sneakDownSpeed = this.add(
      new SliderSetting(
         "DownSpeed",
         3.5,
         0.1,
         10.0,
         () -> this.mode.getValue() == ElytraFlightPlus.Mode.Control
      )
   );
   private final SliderSetting boost = this.add(
      new SliderSetting(
         "Boost",
         1.0,
         0.1,
         4.0,
         () -> this.mode.getValue() == ElytraFlightPlus.Mode.Boost
      )
   );
   private final BooleanSetting freeze = this.add(new BooleanSetting("Freeze", false, () -> this.mode.is(ElytraFlightPlus.Mode.Rotation)));
   private final BooleanSetting motionStop = this.add(new BooleanSetting("MotionStop", false, () -> this.mode.is(ElytraFlightPlus.Mode.Rotation)));
   private final SliderSetting infiniteMaxSpeed = this.add(
      new SliderSetting(
         "InfiniteMaxSpeed",
         150.0,
         50.0,
         170.0,
         () -> this.mode.getValue() == ElytraFlightPlus.Mode.Pitch
      )
   );
   private final SliderSetting infiniteMinSpeed = this.add(
      new SliderSetting(
         "InfiniteMinSpeed",
         25.0,
         10.0,
         70.0,
         () -> this.mode.getValue() == ElytraFlightPlus.Mode.Pitch
      )
   );
   private final SliderSetting infiniteMaxHeight = this.add(
      new SliderSetting("InfiniteMaxHeight", 200, -50, 360, () -> this.mode.getValue() == ElytraFlightPlus.Mode.Pitch)
   );
   public final BooleanSetting releaseSneak = this.add(new BooleanSetting("ReleaseSneak", false));
   private final BooleanSetting resistanceAdapt = this.add(new BooleanSetting("ResistanceAdapt", false).setParent());
   private final SliderSetting resistanceInitialSpeed = this.add(
      new SliderSetting(
         "ResistanceInitSpeed",
         0.7,
         0.1,
         10.0,
         this.resistanceAdapt::isOpen
      )
   );
   private final SliderSetting resistanceStep = this.add(
      new SliderSetting(
         "ResistanceStep",
         0.1,
         0.01,
         1.0,
         this.resistanceAdapt::isOpen
      )
   );
   private final SliderSetting resistanceDelay = this.add(
      new SliderSetting(
         "ResistanceDelay",
         500.0,
         100.0,
         5000.0,
         this.resistanceAdapt::isOpen
      )
   );
   private final SliderSetting resistanceMaxSpeed = this.add(
      new SliderSetting(
         "ResistanceMaxSpeed",
         3.0,
         0.1,
         10.0,
         this.resistanceAdapt::isOpen
      )
   );
   private final BooleanSetting resistanceAdaptMinus = this.add(new BooleanSetting("ResistanceAdapt-", false).setParent());
   private final SliderSetting resistanceMinusInitialSpeed = this.add(
      new SliderSetting(
         "ResistanceMinusInitSpeed",
         0.7,
         0.1,
         10.0,
         this.resistanceAdaptMinus::isOpen
      )
   );
   private final SliderSetting resistanceMinusStep = this.add(
      new SliderSetting(
         "ResistanceMinusStep",
         0.1,
         0.01,
         1.0,
         this.resistanceAdaptMinus::isOpen
      )
   );
   private final SliderSetting resistanceMinusDelay = this.add(
      new SliderSetting(
         "ResistanceMinusDelay",
         500.0,
         100.0,
         5000.0,
         this.resistanceAdaptMinus::isOpen
      )
   );
   private final SliderSetting resistanceMinusMaxSpeed = this.add(
      new SliderSetting(
         "ResistanceMinusMaxSpeed",
         3.0,
         0.1,
         10.0,
         this.resistanceAdaptMinus::isOpen
      )
   );
   private final Timer instantFlyTimer = new Timer();
   boolean prev;
   float prePitch;
   private boolean hasElytra = false;
   float yaw = 0.0F;
   float rotationPitch = 0.0F;
   boolean flying = false;
   int packetDelayInt = 0;
   private boolean down;
   private float lastInfinitePitch;
   private float infinitePitch;
   private boolean resistanceActive = false;
   private double resistanceSpeed = 0.7;
   private final Timer resistanceTimer = new Timer();
   private ItemStack lastChestplate = null;
   private boolean resistanceMinusActive = false;
   private double resistanceMinusSpeed = 0.7;
   private final Timer resistanceMinusTimer = new Timer();
   private ItemStack lastChestplateMinus = null;
   private boolean forcedJump;
   private final BooleanSetting noAnimation = this.add(new BooleanSetting("NoAnimation", false));

   public ElytraFlightPlus() {
      super("ElytraFlight+", Module.Category.Movement);
      this.setChinese("鞘翅飞行＋");
      INSTANCE = this;
      FlowerClient.EVENT_BUS.subscribe(new ElytraFlightPlus.FireWorkTweak());
   }

   public void off() {
      if (FlightHooks.suppressAcceleration()) {
         this.releaseJump();
      } else {
         if (!nullCheck() && mc.gameMode != null && (!this.inventory.getValue() || EntityUtil.inInventory())) {
            if (this.onlyOne.getValue()) {
               for (Entity entity : FlowerClient.THREAD.getEntities()) {
                  FireworkRocketEntity firework2;
                  if (entity instanceof FireworkRocketEntity && ((IFireworkRocketEntity)(firework2 = (FireworkRocketEntity)entity)).getShooter() == mc.player) {
                     return;
                  }
               }
            }

            INSTANCE.fireworkTimer.reset();
            if (mc.player.getMainHandItem().getItem() == Items.FIREWORK_ROCKET) {
               if (this.packetInteract.getValue()) {
                  sendSequencedPacket(
                     sequence -> new ServerboundUseItemPacket(
                        InteractionHand.MAIN_HAND, sequence, FlowerClient.ROTATION.getLastYaw(), FlowerClient.ROTATION.getLastPitch()
                     )
                  );
               } else {
                  mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
               }
            } else {
               int fireworkSlot;
               if (this.inventory.getValue() && (fireworkSlot = InventoryUtil.findItemInventorySlot(Items.FIREWORK_ROCKET)) != -1) {
                  InventoryUtil.inventorySwap(fireworkSlot, mc.player.getInventory().getSelectedSlot());
                  if (this.packetInteract.getValue()) {
                     sendSequencedPacket(
                        swapSequence -> new ServerboundUseItemPacket(
                           InteractionHand.MAIN_HAND, swapSequence, FlowerClient.ROTATION.getLastYaw(), FlowerClient.ROTATION.getLastPitch()
                        )
                     );
                  } else {
                     mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                  }

                  InventoryUtil.inventorySwap(fireworkSlot, mc.player.getInventory().getSelectedSlot());
                  EntityUtil.syncInventory();
               } else {
                  fireworkSlot = InventoryUtil.findItem(Items.FIREWORK_ROCKET);
                  if (fireworkSlot != -1) {
                     int selectedSlot = mc.player.getInventory().getSelectedSlot();
                     InventoryUtil.switchToSlot(fireworkSlot);
                     if (this.packetInteract.getValue()) {
                        sendSequencedPacket(
                           switchSequence -> new ServerboundUseItemPacket(
                              InteractionHand.MAIN_HAND, switchSequence, FlowerClient.ROTATION.getLastYaw(), FlowerClient.ROTATION.getLastPitch()
                           )
                        );
                     } else {
                        mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                     }

                     InventoryUtil.switchToSlot(selectedSlot);
                  }
               }
            }
         }
      }
   }

   public static boolean recastElytra(LocalPlayer player2) {
      if (checkConditions(player2) && ignoreGround(player2)) {
         player2.connection.send(new ServerboundPlayerCommandPacket(player2, Action.START_FALL_FLYING));
         if (INSTANCE.setFlag.getValue()) {
            mc.player.startFallFlying();
         }

         return true;
      } else {
         return false;
      }
   }

   public static boolean checkConditions(LocalPlayer player) {
      ItemStack stack = player.getItemBySlot(EquipmentSlot.CHEST);
      return !player.getAbilities().flying && !player.isPassenger() && !player.onClimbable() && stack.is(Items.ELYTRA) && !stack.nextDamageWillBreak();
   }

   private static boolean ignoreGround(LocalPlayer player) {
      if (!player.isInWater() && !player.hasEffect(MobEffects.LEVITATION)) {
         ItemStack stack = player.getItemBySlot(EquipmentSlot.CHEST);
         if (stack.is(Items.ELYTRA) && !stack.nextDamageWillBreak()) {
            player.startFallFlying();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   @Override
   public String getInfo() {
      return this.mode.getValue().name();
   }

   @Override
   public void onEnable() {
      this.resetFlightState();
      if (!nullCheck()) {
         this.hasElytra = false;
         this.yaw = mc.player.getYRot();
         this.rotationPitch = mc.player.getXRot();
         this.resistanceActive = false;
         this.resistanceMinusActive = false;
      }
   }

   @Override
   public void onDisable() {
      this.resetFlightState();
      if (!nullCheck()) {
         if (this.releaseSneak.getValue()) {
            Input input2 = mc.player.input.keyPresses;
            mc.getConnection()
               .send(new ServerboundPlayerInputPacket(new Input(input2.forward(), input2.backward(), input2.left(), input2.right(), input2.jump(), false, input2.sprint())));
         }

         this.resistanceActive = false;
         this.resistanceMinusActive = false;
      }
   }

   @Override
   public void onLogout() {
      this.resetFlightState();
   }

   private void resetFlightState() {
      this.releaseJump();
      if (this.prev && mc.player != null) {
         mc.player.setXRot(this.prePitch);
      }

      this.prev = false;
      this.hasElytra = false;
      this.flying = false;
      this.packetDelayInt = 0;
      this.down = false;
      this.infinitePitch = this.lastInfinitePitch = 0.0F;
      this.resistanceActive = this.resistanceMinusActive = false;
      this.lastChestplate = this.lastChestplateMinus = null;
      this.instantFlyTimer.reset();
      this.resistanceTimer.reset();
      this.resistanceMinusTimer.reset();
   }

   private void releaseJump() {
      if (this.forcedJump) {
         this.forcedJump = false;
         Key key = InputConstants.getKey(mc.options.keyJump.saveString());
         boolean jumpHeld = false;
         if (mc.getWindow() != null && key != InputConstants.UNKNOWN && key.getValue() >= 0) {
            jumpHeld = key.getType() == Type.MOUSE
               ? GLFW.glfwGetMouseButton(mc.getWindow().handle(), key.getValue()) == 1
               : key.getType() == Type.KEYSYM && InputConstants.isKeyDown(mc.getWindow(), key.getValue());
         }

         mc.options.keyJump.setDown(jumpHeld);
      }
   }

   private void boost() {
      if (this.hasElytra) {
         if (!this.isFallFlying()) {
            return;
         }

         float yawRadians = (float)Math.toRadians(mc.player.getYRot());
         if (mc.options.keyUp.isDown()) {
            mc.player
               .push(
                  -Mth.sin(yawRadians) * this.boost.getValueFloat() / 10.0F,
                  0.0,
                  Mth.cos(yawRadians) * this.boost.getValueFloat() / 10.0F
               );
         }
      }
   }

   @EventListener(priority = -9999)
   public void onRotation(UpdateRotateEvent event) {
      if (FlightHooks.suppressAcceleration()) {
         this.releaseJump();
      } else {
         if (!nullCheck()) {
            if (this.mode.is(ElytraFlightPlus.Mode.Rotation)) {
               if (this.isFallFlying()) {
                  if (MovementUtil.isMoving()) {
                     if (mc.options.keyJump.isDown()) {
                        this.rotationPitch = -45.0F;
                     } else if (mc.options.keyShift.isDown()) {
                        this.rotationPitch = 45.0F;
                     } else {
                        this.rotationPitch = -1.9F;
                        if (this.motionStop.getValue()) {
                           this.setY(0.0);
                        }
                     }
                  } else if (mc.options.keyJump.isDown()) {
                     this.rotationPitch = -89.0F;
                  } else if (mc.options.keyShift.isDown()) {
                     this.rotationPitch = 89.0F;
                  } else if (this.motionStop.getValue()) {
                     this.setY(0.0);
                  }

                  if (mc.options.keyUp.isDown() || mc.options.keyDown.isDown() || mc.options.keyLeft.isDown() || mc.options.keyRight.isDown()) {
                     this.yaw = Sprint.getSprintYaw(mc.player.getYRot());
                  } else if (this.motionStop.getValue()) {
                     this.setX(0.0);
                     this.setZ(0.0);
                  }

                  event.setYaw(this.yaw);
                  event.setPitch(this.rotationPitch);
               }
            } else if (this.mode.is(ElytraFlightPlus.Mode.Pitch)) {
               if (this.isFallFlying()) {
                  event.setPitch(this.infinitePitch);
               }
            } else if (this.mode.is(ElytraFlightPlus.Mode.Bounce) && this.isFallFlying()) {
               event.setPitch(this.pitch.getValueFloat());
            }
         }
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (FlightHooks.suppressAcceleration()) {
         this.releaseJump();
      } else {
         if (!nullCheck()) {
            this.getInfinitePitch();
            this.flying = false;
            if (!this.resistanceAdapt.getValue()) {
               this.resistanceActive = false;
            } else {
               boolean hasResistance = mc.player.hasEffect(MobEffects.RESISTANCE) && mc.player.getEffect(MobEffects.RESISTANCE).getAmplifier() >= 2;
               if (hasResistance) {
                  if (!this.resistanceActive) {
                     this.resistanceActive = true;
                     this.resistanceSpeed = this.resistanceInitialSpeed.getValue();
                     this.resistanceTimer.reset();
                     this.lastChestplate = mc.player.getItemBySlot(EquipmentSlot.CHEST);
                  }

                  ItemStack stack3 = mc.player.getItemBySlot(EquipmentSlot.CHEST);
                  boolean chestplateChanged = this.lastChestplate == null || stack3.getItem() != this.lastChestplate.getItem();
                  double x = Math.hypot(mc.player.getX() - mc.player.xo, mc.player.getZ() - mc.player.zo) * 72.0;
                  boolean lowSpeed = x < 20.0;
                  if (chestplateChanged || lowSpeed) {
                     this.resistanceSpeed = this.resistanceInitialSpeed.getValue();
                     this.resistanceTimer.reset();
                     this.lastChestplate = stack3;
                  }

                  if (this.resistanceTimer.passed(this.resistanceDelay.getValueInt())) {
                     this.resistanceSpeed = Math.min(this.resistanceSpeed + this.resistanceStep.getValue(), this.resistanceMaxSpeed.getValue());
                     this.resistanceTimer.reset();
                  }
               } else {
                  this.resistanceActive = false;
                  this.lastChestplate = null;
               }
            }

            if (this.resistanceAdaptMinus.getValue()) {
               if (!this.resistanceMinusActive) {
                  this.resistanceMinusActive = true;
                  this.resistanceMinusSpeed = this.resistanceMinusInitialSpeed.getValue();
                  this.resistanceMinusTimer.reset();
                  this.lastChestplateMinus = mc.player.getItemBySlot(EquipmentSlot.CHEST);
               }

               ItemStack stack = mc.player.getItemBySlot(EquipmentSlot.CHEST);
               boolean minusChestplateChanged = this.lastChestplateMinus == null || stack.getItem() != this.lastChestplateMinus.getItem();
               double x2 = Math.hypot(mc.player.getX() - mc.player.xo, mc.player.getZ() - mc.player.zo) * 72.0;
               boolean lowMinusSpeed = x2 < 20.0;
               if (minusChestplateChanged || lowMinusSpeed) {
                  this.resistanceMinusSpeed = this.resistanceMinusInitialSpeed.getValue();
                  this.resistanceMinusTimer.reset();
                  this.lastChestplateMinus = stack;
               }

               if (this.resistanceMinusTimer.passed(this.resistanceMinusDelay.getValueInt())) {
                  this.resistanceMinusSpeed = Math.min(this.resistanceMinusSpeed + this.resistanceMinusStep.getValue(), this.resistanceMinusMaxSpeed.getValue());
                  this.resistanceMinusTimer.reset();
               }
            } else {
               this.resistanceMinusActive = false;
            }

            if (this.packet.getValue()) {
               this.hasElytra = InventoryUtil.findItemInventorySlot(Items.ELYTRA) != -1;
            } else {
               this.hasElytra = false;

               for (ItemStack stack2 : new ItemStack[]{
                  mc.player.getItemBySlot(EquipmentSlot.FEET),
                  mc.player.getItemBySlot(EquipmentSlot.LEGS),
                  mc.player.getItemBySlot(EquipmentSlot.CHEST),
                  mc.player.getItemBySlot(EquipmentSlot.HEAD)
               }) {
                  if (stack2.is(Items.ELYTRA)) {
                     this.hasElytra = true;
                     break;
                  }
               }

               if (this.infiniteDura.getValue() && !mc.player.onGround() && this.hasElytra) {
                  this.flying = true;
                  mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 6, 0, ContainerInput.PICKUP, mc.player);
                  mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 6, 0, ContainerInput.PICKUP, mc.player);
                  mc.getConnection().send(new ServerboundPlayerCommandPacket(mc.player, Action.START_FALL_FLYING));
                  if (this.setFlag.getValue()) {
                     mc.player.startFallFlying();
                  }
               }

               if (this.mode.is(ElytraFlightPlus.Mode.Bounce)) {
                  ((ILivingEntity)mc.player).setLastJumpCooldown(0);
                  return;
               }
            }

            double x3 = mc.player.getX() - mc.player.xo;
            double y2 = mc.player.getY() - mc.player.yo;
            double z = mc.player.getZ() - mc.player.zo;
            double distance = Math.sqrt(x3 * x3 + z * z + y2 * y2) / 1000.0;
            double hoursPerTick = 1.388888888888889e-05;
            float timerFactor = FlowerClient.TIMER.get();
            double speedKmh = distance / hoursPerTick * timerFactor;
            if (this.mode.getValue() == ElytraFlightPlus.Mode.Boost) {
               this.boost();
            }

            if (this.packet.getValue()) {
               if (!mc.player.onGround()) {
                  this.packetDelayInt++;
                  if (!(this.packetDelayInt <= this.packetDelay.getValue())) {
                     int elytraSlot = InventoryUtil.findItem(Items.ELYTRA);
                     if (elytraSlot != -1) {
                        mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 6, elytraSlot, ContainerInput.SWAP, mc.player);
                        mc.getConnection().send(new ServerboundPlayerCommandPacket(mc.player, Action.START_FALL_FLYING));
                        mc.player.startFallFlying();
                        if ((!this.checkSpeed.getValue() || speedKmh <= this.minSpeed.getValue())
                           && this.firework.getValue()
                           && this.fireworkTimer.passed(this.delay.getValueInt())
                           && (MovementUtil.isMoving() || this.mode.is(ElytraFlightPlus.Mode.Rotation) && mc.options.keyJump.isDown())
                           && (!mc.player.isUsingItem() || !this.usingPause.getValue())
                           && this.isFallFlying()) {
                           this.off();
                           this.fireworkTimer.reset();
                        }

                        mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 6, elytraSlot, ContainerInput.SWAP, mc.player);
                        this.packetDelayInt = 0;
                     } else {
                        elytraSlot = InventoryUtil.findItemInventorySlot(Items.ELYTRA);
                        if (elytraSlot != -1) {
                           mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, elytraSlot, 0, ContainerInput.PICKUP, mc.player);
                           mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 6, 0, ContainerInput.PICKUP, mc.player);
                           mc.getConnection().send(new ServerboundPlayerCommandPacket(mc.player, Action.START_FALL_FLYING));
                           mc.player.startFallFlying();
                           if ((!this.checkSpeed.getValue() || speedKmh <= this.minSpeed.getValue())
                              && this.firework.getValue()
                              && this.fireworkTimer.passed(this.delay.getValueInt())
                              && (MovementUtil.isMoving() || this.mode.is(ElytraFlightPlus.Mode.Rotation) && mc.options.keyJump.isDown())
                              && (!mc.player.isUsingItem() || !this.usingPause.getValue())
                              && this.isFallFlying()) {
                              this.off();
                              this.fireworkTimer.reset();
                           }

                           mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 6, 0, ContainerInput.PICKUP, mc.player);
                           mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, elytraSlot, 0, ContainerInput.PICKUP, mc.player);
                           this.packetDelayInt = 0;
                        }
                     }
                  }
               }
            } else {
               if ((!this.checkSpeed.getValue() || speedKmh <= this.minSpeed.getValue())
                  && this.firework.getValue()
                  && this.fireworkTimer.passed(this.delay.getValueInt())
                  && (MovementUtil.isMoving() || this.mode.is(ElytraFlightPlus.Mode.Rotation) && mc.options.keyJump.isDown())
                  && (!mc.player.isUsingItem() || !this.usingPause.getValue())
                  && this.isFallFlying()) {
                  this.off();
                  this.fireworkTimer.reset();
               }

               if (!this.isFallFlying() && this.hasElytra) {
                  this.fireworkTimer.setMs(99999999L);
                  if (!mc.player.onGround()
                     && this.instantFly.getValue()
                     && mc.player.getDeltaMovement().y < 0.0
                     && !this.infiniteDura.getValue()) {
                     if (!this.instantFlyTimer.passed((long)(1000.0 * this.timeout.getValue()))) {
                        return;
                     }

                     this.instantFlyTimer.reset();
                     mc.getConnection().send(new ServerboundPlayerCommandPacket(mc.player, Action.START_FALL_FLYING));
                     if (this.setFlag.getValue()) {
                        mc.player.startFallFlying();
                     }
                  }
               }
            }
         }
      }
   }

   protected final Vec3 getRotationVector(float yaw2, float pitch2) {
      float yawRad = yaw2 * 0.017453292F;
      float negPitchRad = -pitch2 * 0.017453292F;
      float cosPitch = Mth.cos(negPitchRad);
      float sinPitch = Mth.sin(negPitchRad);
      float cosYaw = Mth.cos(yawRad);
      float sinYaw = Mth.sin(yawRad);
      return new Vec3(sinPitch * cosYaw, -sinYaw, cosPitch * cosYaw);
   }

   public Vec3 getRotationVec(float partialTick) {
      return this.getRotationVector(-this.upPitch.getValueFloat(), mc.player.getViewYRot(partialTick));
   }

   @EventListener
   private void onPlayerMove(MoveEvent event) {
      if (FlightHooks.suppressAcceleration()) {
         this.releaseJump();
      } else {
         if (!nullCheck() && this.autoStop.getValue() && this.isFallFlying()) {
            int chunkX = mc.player.chunkPosition().x();
            int chunkZ = mc.player.chunkPosition().z();
            if (!mc.level.getChunkSource().hasChunk(chunkX, chunkZ)) {
               event.cancel();
            }
         }
      }
   }

   @EventListener
   private void onTick(ClientTickEvent event) {
      if (FlightHooks.suppressAcceleration()) {
         this.releaseJump();
      } else {
         if (!this.mode.is(ElytraFlightPlus.Mode.Bounce) || !this.hasElytra || !this.autoJump.getValue() || nullCheck()) {
            this.releaseJump();
         }

         if (!nullCheck() && this.mode.is(ElytraFlightPlus.Mode.Bounce) && this.hasElytra) {
            if (this.autoJump.getValue()) {
               this.forcedJump = true;
               mc.options.keyJump.setDown(true);
            }

            if (event.isPost()) {
               if (!this.isFallFlying()) {
                  mc.getConnection().send(new ServerboundPlayerCommandPacket(mc.player, Action.START_FALL_FLYING));
               }

               if (checkConditions(mc.player) && !this.sprint.getValue()) {
                  if (this.isFallFlying()) {
                     mc.player.setSprinting(mc.player.onGround());
                  } else {
                     mc.player.setSprinting(true);
                  }
               }
            } else if (checkConditions(mc.player) && this.sprint.getValue()) {
               mc.player.setSprinting(true);
            }
         }
      }
   }

   @EventListener
   private void onPacketSend(PacketEvent.Send send) {
      if (FlightHooks.suppressAcceleration()) {
         this.releaseJump();
      } else {
         if (!nullCheck()
            && this.mode.is(ElytraFlightPlus.Mode.Bounce)
            && this.hasElytra
            && send.getPacket() instanceof ServerboundPlayerCommandPacket
            && ((ServerboundPlayerCommandPacket)send.getPacket()).getAction().equals(Action.START_FALL_FLYING)
            && !this.sprint.getValue()) {
            mc.player.setSprinting(true);
         }
      }
   }

   @EventListener
   private void onPacketReceive(PacketEvent.MainReceive mainReceive) {
      if (!FlightHooks.suppressAcceleration()) {
         if (!nullCheck() && this.mode.is(ElytraFlightPlus.Mode.Bounce) && this.hasElytra && mainReceive.getPacket() instanceof ClientboundPlayerPositionPacket) {
            mc.player.stopFallFlying();
         }
      }
   }

   @EventListener
   public void travel(TravelEvent event) {
      if (FlightHooks.suppressAcceleration()) {
         this.releaseJump();
      } else {
         if (event.getEntity() == mc.player && !nullCheck()) {
            if (event.isPost() && this.prev) {
               this.prev = false;
               mc.player.setXRot(this.prePitch);
            } else if (!AntiCheat.INSTANCE.movementSync()) {
               if (this.mode.is(ElytraFlightPlus.Mode.Bounce) && this.hasElytra) {
                  if (event.isPre()) {
                     this.prev = true;
                     this.prePitch = mc.player.getXRot();
                     mc.player.setXRot(this.pitch.getValueFloat());
                  } else if (this.prev) {
                     this.prev = false;
                     mc.player.setXRot(this.prePitch);
                  }
               } else if (this.mode.is(ElytraFlightPlus.Mode.Pitch) && this.isFallFlying()) {
                  if (event.isPre()) {
                     this.prev = true;
                     this.prePitch = mc.player.getXRot();
                     mc.player.setXRot(this.lastInfinitePitch);
                  } else if (this.prev) {
                     this.prev = false;
                     mc.player.setXRot(this.prePitch);
                  }
               }
            }
         }
      }
   }

   @EventListener
   public void onMove(TravelEvent event) {
      if (FlightHooks.suppressAcceleration()) {
         this.releaseJump();
      } else {
         if (!nullCheck() && event.getEntity() == mc.player && this.hasElytra && this.isFallFlying() && !event.isPost()) {
            if ((this.mode.is(ElytraFlightPlus.Mode.Freeze) || this.mode.is(ElytraFlightPlus.Mode.Rotation) && this.freeze.getValue())
               && !MovementUtil.isMoving()
               && !mc.options.keyJump.isDown()
               && !mc.options.keyShift.isDown()) {
               event.cancel();
            } else if (this.mode.getValue() == ElytraFlightPlus.Mode.Control) {
               if (this.firework.getValue()) {
                  if (mc.options.keyShift.isDown() && InputCompatibility.jumping(mc.player.input)) {
                     this.setY(0.0);
                  } else if (mc.options.keyShift.isDown()) {
                     this.setY(-this.sneakDownSpeed.getValue());
                  } else if (InputCompatibility.jumping(mc.player.input)) {
                     this.setY(this.upFactor.getValue());
                  } else {
                     this.setY(-3e-11 * this.downFactor.getValue());
                  }

                  double[] array3 = MovementUtil.directionSpeed(this.getCurrentSpeed());
                  this.setX(array3[0]);
                  this.setZ(array3[1]);
               } else {
                  Vec3 vec = this.getRotationVec(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
                  double distance = Math.sqrt(vec.x * vec.x + vec.z * vec.z);
                  double distance2 = Math.sqrt(this.getX() * this.getX() + this.getZ() * this.getZ());
                  if (InputCompatibility.sneaking(mc.player.input)) {
                     this.setY(-this.sneakDownSpeed.getValue());
                  } else if (!InputCompatibility.jumping(mc.player.input)) {
                     this.setY(-3e-11 * this.downFactor.getValue());
                  }

                  if (InputCompatibility.jumping(mc.player.input)) {
                     if (distance2 > this.upFactor.getValue() / this.upFactor.getMax()) {
                        double boostAmount = distance2 * 0.01325;
                        this.setY(this.getY() + boostAmount * 3.2);
                        this.setX(this.getX() - vec.x * boostAmount / distance);
                        this.setZ(this.getZ() - vec.z * boostAmount / distance);
                     } else {
                        double[] array2 = MovementUtil.directionSpeed(this.getCurrentSpeed());
                        this.setX(array2[0]);
                        this.setZ(array2[1]);
                     }
                  }

                  if (distance > 0.0) {
                     this.setX(this.getX() + (vec.x / distance * distance2 - this.getX()) * 0.1);
                     this.setZ(this.getZ() + (vec.z / distance * distance2 - this.getZ()) * 0.1);
                  }

                  if (!InputCompatibility.jumping(mc.player.input)) {
                     double[] array = MovementUtil.directionSpeed(this.getCurrentSpeed());
                     this.setX(array[0]);
                     this.setZ(array[1]);
                  }

                  if (!this.noDrag.getValue()) {
                     this.setY(this.getY() * 0.9900000095367432);
                     this.setX(this.getX() * 0.9800000190734863);
                     this.setZ(this.getZ() * 0.9900000095367432);
                  }

                  double distance3 = Math.sqrt(this.getX() * this.getX() + this.getZ() * this.getZ());
                  if (this.speedLimit.getValue() && distance3 > this.maxSpeed.getValue()) {
                     this.setX(this.getX() * this.maxSpeed.getValue() / distance3);
                     this.setZ(this.getZ() * this.maxSpeed.getValue() / distance3);
                  }

                  event.cancel();
                  mc.player.move(MoverType.SELF, mc.player.getDeltaMovement());
               }
            }
         }
      }
   }

   private double getX() {
      return MovementUtil.getMotionX();
   }

   private void setX(double x) {
      MovementUtil.setMotionX(x);
   }

   private double getY() {
      return MovementUtil.getMotionY();
   }

   private void setY(double y) {
      MovementUtil.setMotionY(y);
   }

   private double getZ() {
      return MovementUtil.getMotionZ();
   }

   private void setZ(double z) {
      MovementUtil.setMotionZ(z);
   }

   private double getCurrentSpeed() {
      if (this.resistanceActive) {
         return this.resistanceSpeed;
      } else {
         return this.resistanceMinusActive ? this.resistanceMinusSpeed : this.speed.getValue();
      }
   }

   private void getInfinitePitch() {
      this.lastInfinitePitch = this.infinitePitch;
      double x = Math.hypot(mc.player.getX() - mc.player.xo, mc.player.getZ() - mc.player.zo);
      if (mc.player.getY() < this.infiniteMaxHeight.getValue()) {
         if (x * 72.0 < this.infiniteMinSpeed.getValue() && !this.down) {
            this.down = true;
         }

         if (x * 72.0 > this.infiniteMaxSpeed.getValue() && this.down) {
            this.down = false;
         }
      } else {
         this.down = true;
      }

      this.infinitePitch = this.down
         ? (this.infinitePitch = this.infinitePitch + 3.0F)
         : (this.infinitePitch = this.infinitePitch - 3.0F);
      this.infinitePitch = MathUtil.clamp(this.infinitePitch, -40.0F, 40.0F);
   }

   public boolean isFallFlying() {
      return mc.player != null && (mc.player.isFallFlying() || this.packet.getValue() && this.hasElytra && !mc.player.onGround() || this.flying);
   }

   public boolean shouldSkipAnimation() {
      return this.isOn() && this.noAnimation.getValue() && this.isFallFlying() && !FlightHooks.suppressAcceleration();
   }

   @Override
   public String flowerConfigClassId() {
      return "ElytraFlightPlus";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.autoElytra == setting) {
         return "autoElytra";
      } else if (this.infiniteDura == setting) {
         return "infiniteDura";
      } else if (this.packet == setting) {
         return "packet";
      } else if (this.packetDelay == setting) {
         return "packetDelay";
      } else if (this.setFlag == setting) {
         return "setFlag";
      } else if (this.firework == setting) {
         return "firework";
      } else if (this.fireWork == setting) {
         return "fireWork";
      } else if (this.packetInteract == setting) {
         return "packetInteract";
      } else if (this.inventory == setting) {
         return "inventory";
      } else if (this.onlyOne == setting) {
         return "onlyOne";
      } else if (this.usingPause == setting) {
         return "usingPause";
      } else if (this.autoJump == setting) {
         return "autoJump";
      } else if (this.upPitch == setting) {
         return "upPitch";
      } else if (this.upFactor == setting) {
         return "upFactor";
      } else if (this.downFactor == setting) {
         return "downFactor";
      } else if (this.speed == setting) {
         return "speed";
      } else if (this.speedLimit == setting) {
         return "speedLimit";
      } else if (this.maxSpeed == setting) {
         return "maxSpeed";
      } else if (this.noDrag == setting) {
         return "noDrag";
      } else if (this.autoStop == setting) {
         return "autoStop";
      } else if (this.sprint == setting) {
         return "sprint";
      } else if (this.pitch == setting) {
         return "pitch";
      } else if (this.instantFly == setting) {
         return "instantFly";
      } else if (this.checkSpeed == setting) {
         return "checkSpeed";
      } else if (this.minSpeed == setting) {
         return "minSpeed";
      } else if (this.delay == setting) {
         return "delay";
      } else if (this.timeout == setting) {
         return "timeout";
      } else if (this.sneakDownSpeed == setting) {
         return "sneakDownSpeed";
      } else if (this.boost == setting) {
         return "boost";
      } else if (this.freeze == setting) {
         return "freeze";
      } else if (this.motionStop == setting) {
         return "motionStop";
      } else if (this.infiniteMaxSpeed == setting) {
         return "infiniteMaxSpeed";
      } else if (this.infiniteMinSpeed == setting) {
         return "infiniteMinSpeed";
      } else if (this.infiniteMaxHeight == setting) {
         return "infiniteMaxHeight";
      } else if (this.releaseSneak == setting) {
         return "releaseSneak";
      } else if (this.resistanceAdapt == setting) {
         return "resistanceAdapt";
      } else if (this.resistanceInitialSpeed == setting) {
         return "resistanceInitialSpeed";
      } else if (this.resistanceStep == setting) {
         return "resistanceStep";
      } else if (this.resistanceDelay == setting) {
         return "resistanceDelay";
      } else if (this.resistanceMaxSpeed == setting) {
         return "resistanceMaxSpeed";
      } else if (this.resistanceAdaptMinus == setting) {
         return "resistanceAdaptMinus";
      } else if (this.resistanceMinusInitialSpeed == setting) {
         return "resistanceMinusInitialSpeed";
      } else if (this.resistanceMinusStep == setting) {
         return "resistanceMinusStep";
      } else if (this.resistanceMinusDelay == setting) {
         return "resistanceMinusDelay";
      } else if (this.resistanceMinusMaxSpeed == setting) {
         return "resistanceMinusMaxSpeed";
      } else {
         return this.noAnimation == setting ? "noAnimation" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public class FireWorkTweak {
      boolean press;

      @EventListener
      public void onTick(ClientTickEvent event) {
         if (FlightHooks.suppressAcceleration()) {
            this.press = false;
         } else {
            if (!Module.nullCheck() && !event.isPost()) {
               if (ElytraFlightPlus.this.inventory.getValue() && !EntityUtil.inInventory()) {
                  this.press = false;
               } else if (Wrapper.mc.screen == null) {
                  if (ElytraFlightPlus.this.fireWork.isPressed()) {
                     if (!this.press
                        && ElytraFlightPlus.this.fireworkTimer.passed(ElytraFlightPlus.this.delay.getValueInt())
                        && (!Wrapper.mc.player.isUsingItem() || !ElytraFlightPlus.this.usingPause.getValue())
                        && ElytraFlightPlus.this.isFallFlying()) {
                        ElytraFlightPlus.this.off();
                        ElytraFlightPlus.this.fireworkTimer.reset();
                     }

                     this.press = true;
                  } else {
                     this.press = false;
                  }
               } else {
                  this.press = false;
               }
            } else if (Module.nullCheck()) {
               this.press = false;
            }
         }
      }
   }

   public enum Mode {
      Control,
      Boost,
      Bounce,
      Freeze,
      None,
      Rotation,
      Pitch;
   }
}

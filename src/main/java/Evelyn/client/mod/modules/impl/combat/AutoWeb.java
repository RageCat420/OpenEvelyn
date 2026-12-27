package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.RotationEvent;
import Evelyn.client.api.utils.combat.CombatUtil;
import Evelyn.client.api.utils.math.PredictUtil;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.world.BlockPosX;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.AntiCheat;
import Evelyn.client.mod.modules.impl.exploit.Blink;
import Evelyn.client.mod.modules.impl.exploit.Phase;
import Evelyn.client.mod.modules.impl.movement.ElytraFlight;
import Evelyn.client.mod.modules.impl.movement.Velocity;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.enums.Timing;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class AutoWeb extends Module {
   public static AutoWeb INSTANCE;
   public static boolean force = false;
   public static boolean ignore = false;
   public final EnumSetting<AutoWeb.Page> page = this.add(new EnumSetting<>("Page", AutoWeb.Page.General));
   public final SliderSetting placeDelay = this.add(new SliderSetting("PlaceDelay", 50, 0, 500, () -> this.page.getValue() == AutoWeb.Page.General));
   public final SliderSetting blocksPer = this.add(new SliderSetting("BlocksPer", 2, 1, 10, () -> this.page.getValue() == AutoWeb.Page.General));
   public final SliderSetting predictTicks = this.add(
      new SliderSetting(
         "PredictTicks",
         2.0,
         0.0,
         50.0,
         1.0,
         () -> this.page.getValue() == AutoWeb.Page.General
      )
   );
   public final SliderSetting maxWebs = this.add(
      new SliderSetting(
         "MaxWebs",
         2.0,
         1.0,
         8.0,
         1.0,
         () -> this.page.getValue() == AutoWeb.Page.General
      )
   );
   public final SliderSetting offset = this.add(
      new SliderSetting(
         "Offset",
         0.25,
         0.0,
         0.3,
         0.01,
         () -> this.page.getValue() == AutoWeb.Page.General
      )
   );
   public final SliderSetting placeRange = this.add(
      new SliderSetting(
         "PlaceRange",
         5.0,
         0.0,
         6.0,
         0.1,
         () -> this.page.getValue() == AutoWeb.Page.General
      )
   );
   public final SliderSetting targetRange = this.add(
      new SliderSetting(
         "TargetRange",
         8.0,
         0.0,
         8.0,
         0.1,
         () -> this.page.getValue() == AutoWeb.Page.General
      )
   );
   public final SliderSetting minTargetSpeed = this.add(
      new SliderSetting(
            "MinTargetSpeed",
            0.0,
            0.0,
            100.0,
            0.1,
            () -> this.page.getValue() == AutoWeb.Page.General
         )
         .setSuffix("m/s")
   );
   final ArrayList<BlockPos> pos = new ArrayList<>();
   private final BooleanSetting preferAnchor = this.add(new BooleanSetting("PreferAnchor", true, () -> this.page.getValue() == AutoWeb.Page.General));
   private final BooleanSetting detectMining = this.add(new BooleanSetting("DetectMining", true, () -> this.page.getValue() == AutoWeb.Page.General));
   private final EnumSetting<Timing> timing = this.add(new EnumSetting<>("Timing", Timing.All, () -> this.page.getValue() == AutoWeb.Page.General));
   private final BooleanSetting feet = this.add(new BooleanSetting("Feet", true, () -> this.page.getValue() == AutoWeb.Page.General));
   private final BooleanSetting feetExtend = this.add(new BooleanSetting("FeetExtend", true, () -> this.page.getValue() == AutoWeb.Page.General));
   private final BooleanSetting face = this.add(new BooleanSetting("Face", true, () -> this.page.getValue() == AutoWeb.Page.General));
   private final BooleanSetting down = this.add(new BooleanSetting("Down", true, () -> this.page.getValue() == AutoWeb.Page.General));
   private final BooleanSetting inventorySwap = this.add(new BooleanSetting("InventorySwap", true, () -> this.page.getValue() == AutoWeb.Page.General));
   private final BooleanSetting usingPause = this.add(new BooleanSetting("UsingPause", true, () -> this.page.getValue() == AutoWeb.Page.General));
   private final BooleanSetting phasePause = this.add(new BooleanSetting("PhasePause", true, () -> this.page.getValue() == AutoWeb.Page.General));
   private final BooleanSetting rotate = this.add(new BooleanSetting("Rotate", true, () -> this.page.getValue() == AutoWeb.Page.Rotate).setParent());
   private final BooleanSetting yawStep = this.add(
      new BooleanSetting("YawStep", false, () -> this.rotate.isOpen() && this.page.getValue() == AutoWeb.Page.Rotate).setParent()
   );
   private final BooleanSetting whenElytra = this.add(
      new BooleanSetting("FallFlying", true, () -> this.rotate.isOpen() && this.yawStep.isOpen() && this.page.getValue() == AutoWeb.Page.Rotate)
   );
   private final SliderSetting steps = this.add(
      new SliderSetting(
         "Steps",
         0.3,
         0.1,
         1.0,
         0.01,
         () -> this.rotate.isOpen() && this.yawStep.isOpen() && this.page.getValue() == AutoWeb.Page.Rotate
      )
   );
   private final BooleanSetting checkFov = this.add(
      new BooleanSetting("OnlyLooking", true, () -> this.rotate.isOpen() && this.yawStep.isOpen() && this.page.getValue() == AutoWeb.Page.Rotate)
   );
   private final SliderSetting fov = this.add(
      new SliderSetting(
         "Fov",
         20.0,
         0.0,
         360.0,
         0.1,
         () -> this.rotate.isOpen() && this.yawStep.isOpen() && this.checkFov.getValue() && this.page.getValue() == AutoWeb.Page.Rotate
      )
   );
   private final SliderSetting priority = this.add(
      new SliderSetting("Priority", 10, 0, 100, () -> this.rotate.isOpen() && this.yawStep.isOpen() && this.page.getValue() == AutoWeb.Page.Rotate)
   );
   private final Timer timer = new Timer();
   public Vec3 directionVec = null;
   int progress = 0;

   public AutoWeb() {
      super("AutoWeb", Module.Category.Combat);
      this.setChinese("蜘蛛网光环");
      INSTANCE = this;
   }

   @Override
   public String getInfo() {
      return this.pos.isEmpty() ? null : "Working";
   }

   private boolean shouldYawStep() {
      return this.whenElytra.getValue() || !mc.player.isFallFlying() && (!ElytraFlight.INSTANCE.isOn() || !ElytraFlight.INSTANCE.isFallFlying())
         ? this.yawStep.getValue() && !Velocity.INSTANCE.noRotation()
         : false;
   }

   @EventListener
   public void onRotate(RotationEvent event) {
      if (this.rotate.getValue() && this.shouldYawStep() && this.directionVec != null) {
         event.setTarget(this.directionVec, this.steps.getValueFloat(), this.priority.getValueFloat());
      }
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!nullCheck() && (!this.timing.is(Timing.Pre) || !event.isPost()) && (!this.timing.is(Timing.Post) || !event.isPre())) {
         if (this.phasePause.getValue() && Phase.INSTANCE != null && Phase.INSTANCE.isOn()) {
            return;
         }

         if (force) {
            ignore = true;
         }

         this.update();
         ignore = false;
      }
   }

   @Override
   public void onDisable() {
      force = false;
   }

   private void update() {
      if ((this.timer.passed(this.placeDelay.getValueInt()) || force) && (!this.inventorySwap.getValue() || EntityUtil.inInventory())) {
         this.pos.clear();
         this.progress = 0;
         this.directionVec = null;
         if ((!this.preferAnchor.getValue() || AutoAnchor.INSTANCE.currentPos == null)
            && this.getWebSlot() != -1
            && (!Blink.INSTANCE.isOn() || !Blink.INSTANCE.pauseModule.getValue())
            && (!this.usingPause.getValue() || !mc.player.isUsingItem())) {
            targetLoop:
            for (Player player : CombatUtil.getEnemies(this.targetRange.getValue())) {
               double dx = player.getX() - player.xo;
               double dz = player.getZ() - player.zo;
               if (!(this.minTargetSpeed.getValue() > 0.0)
                  || !(Math.hypot(dx, dz) * 20.0 <= this.minTargetSpeed.getValue())) {
                  Vec3 playerPos = this.predictTicks.getValue() > 0.0
                     ? PredictUtil.getPos(player, this.predictTicks.getValueInt())
                     : player.position();
                  int webs = 0;
                  if (this.feet.getValue() && this.placeWeb(new BlockPosX(playerPos.x(), playerPos.y(), playerPos.z()))) {
                     webs++;
                  }

                  if (this.down.getValue()) {
                     this.placeWeb(new BlockPosX(playerPos.x(), playerPos.y() - 0.8, playerPos.z()));
                  }

                  ArrayList<BlockPosX> list = new ArrayList<>();

                  for (float x : new float[]{0.0F, this.offset.getValueFloat(), -this.offset.getValueFloat()}) {
                     for (float z : new float[]{0.0F, this.offset.getValueFloat(), -this.offset.getValueFloat()}) {
                        for (float y : new float[]{0.0F, 1.0F, -1.0F}) {
                           BlockPosX pos = new BlockPosX(playerPos.x() + x, playerPos.y() + y, playerPos.z() + z);
                           if (!list.contains(pos)) {
                              list.add(pos);
                              if (this.isTargetHere(pos, player)
                                 && mc.level.getBlockState(pos).getBlock() == Blocks.COBWEB
                                 && !FlowerClient.BREAK.isMining(pos)) {
                                 webs++;
                              }
                           }
                        }
                     }
                  }

                  if (!(webs >= this.maxWebs.getValueFloat()) || ignore) {
                     boolean skip = false;
                     if (this.feetExtend.getValue()) {
                        feetLoop:
                        for (float x : new float[]{0.0F, this.offset.getValueFloat(), -this.offset.getValueFloat()}) {
                           for (float z : new float[]{0.0F, this.offset.getValueFloat(), -this.offset.getValueFloat()}) {
                              BlockPosX pos = new BlockPosX(playerPos.x() + x, playerPos.y(), playerPos.z() + z);
                              if (this.isTargetHere(pos, player) && this.placeWeb(pos)) {
                                 if (++webs >= this.maxWebs.getValueFloat()) {
                                    skip = true;
                                    break feetLoop;
                                 }
                              }
                           }
                        }
                     }

                     if (!skip && this.face.getValue()) {
                        for (float x : new float[]{0.0F, this.offset.getValueFloat(), -this.offset.getValueFloat()}) {
                           for (float zx : new float[]{0.0F, this.offset.getValueFloat(), -this.offset.getValueFloat()}) {
                              BlockPosX pos = new BlockPosX(
                                 playerPos.x() + x, playerPos.y() + 1.1, playerPos.z() + zx
                              );
                              if (this.isTargetHere(pos, player) && this.placeWeb(pos)) {
                                 if (++webs >= this.maxWebs.getValueFloat()) {
                                    continue targetLoop;
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private boolean isTargetHere(BlockPos pos, Player target) {
      return new AABB(pos).intersects(target.getBoundingBox());
   }

   private boolean placeWeb(BlockPos pos) {
      if (this.pos.contains(pos)) {
         return false;
      }

      this.pos.add(pos);
      if (this.progress >= this.blocksPer.getValueInt()) {
         return false;
      }

      if (this.getWebSlot() == -1) {
         return false;
      }

      if (this.detectMining.getValue() && FlowerClient.BREAK.isMining(pos)) {
         return false;
      }

      if (BlockUtil.getPlaceSide(pos, this.placeRange.getValue()) != null
         && (mc.level.isEmptyBlock(pos) || ignore && BlockUtil.getBlock(pos) == Blocks.COBWEB)
         && pos.getY() < 320) {
         int oldSlot = mc.player.getInventory().getSelectedSlot();
         int webSlot = this.getWebSlot();
         if (!this.placeBlock(pos, this.rotate.getValue(), webSlot)) {
            return false;
         }

         BlockUtil.placedPos.add(pos);
         this.progress++;
         if (this.inventorySwap.getValue()) {
            this.doSwap(webSlot);
            EntityUtil.syncInventory();
         } else {
            this.doSwap(oldSlot);
         }

         force = false;
         this.timer.reset();
         return true;
      } else {
         return false;
      }
   }

   public boolean placeBlock(BlockPos pos, boolean rotate, int slot) {
      Direction side = BlockUtil.getPlaceSide(pos);
      return side == null ? false : this.clickBlock(pos.relative(side), side.getOpposite(), rotate, slot);
   }

   public boolean clickBlock(BlockPos pos, Direction side, boolean rotate, int slot) {
      Vec3 directionVec = new Vec3(
         pos.getX() + 0.5 + side.getStepX() * 0.5,
         pos.getY() + 0.5 + side.getStepY() * 0.5,
         pos.getZ() + 0.5 + side.getStepZ() * 0.5
      );
      if (rotate && !this.faceVector(directionVec)) {
         return false;
      }

      this.doSwap(slot);
      EntityUtil.swingHand(InteractionHand.MAIN_HAND, AntiCheat.INSTANCE.interactSwing.getValue());
      BlockHitResult result = new BlockHitResult(directionVec, side, pos, false);
      Module.sendSequencedPacket(id -> new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, result, id));
      if (rotate && !this.shouldYawStep()) {
         FlowerClient.ROTATION.snapBack();
      }

      return true;
   }

   private boolean faceVector(Vec3 directionVec) {
      if (!this.shouldYawStep()) {
         FlowerClient.ROTATION.lookAt(directionVec);
         return true;
      } else {
         this.directionVec = directionVec;
         return FlowerClient.ROTATION.inFov(directionVec, this.fov.getValueFloat()) ? true : !this.checkFov.getValue();
      }
   }

   private void doSwap(int slot) {
      if (this.inventorySwap.getValue()) {
         InventoryUtil.inventorySwap(slot, mc.player.getInventory().getSelectedSlot());
      } else {
         InventoryUtil.switchToSlot(slot);
      }
   }

   private int getWebSlot() {
      return this.inventorySwap.getValue() ? InventoryUtil.findBlockInventorySlot(Blocks.COBWEB) : InventoryUtil.findBlock(Blocks.COBWEB);
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      return null;
   }

   @Override
   public String flowerConfigClassId() {
      return "AutoWeb";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.page == setting) {
         return "page";
      } else if (this.placeDelay == setting) {
         return "placeDelay";
      } else if (this.blocksPer == setting) {
         return "blocksPer";
      } else if (this.predictTicks == setting) {
         return "predictTicks";
      } else if (this.maxWebs == setting) {
         return "maxWebs";
      } else if (this.offset == setting) {
         return "offset";
      } else if (this.placeRange == setting) {
         return "placeRange";
      } else if (this.targetRange == setting) {
         return "targetRange";
      } else if (this.minTargetSpeed == setting) {
         return "minTargetSpeed";
      } else if (this.preferAnchor == setting) {
         return "preferAnchor";
      } else if (this.detectMining == setting) {
         return "detectMining";
      } else if (this.timing == setting) {
         return "timing";
      } else if (this.feet == setting) {
         return "feet";
      } else if (this.feetExtend == setting) {
         return "feetExtend";
      } else if (this.face == setting) {
         return "face";
      } else if (this.down == setting) {
         return "down";
      } else if (this.inventorySwap == setting) {
         return "inventorySwap";
      } else if (this.usingPause == setting) {
         return "usingPause";
      } else if (this.phasePause == setting) {
         return "phasePause";
      } else if (this.rotate == setting) {
         return "rotate";
      } else if (this.yawStep == setting) {
         return "yawStep";
      } else if (this.whenElytra == setting) {
         return "whenElytra";
      } else if (this.steps == setting) {
         return "steps";
      } else if (this.checkFov == setting) {
         return "checkFov";
      } else if (this.fov == setting) {
         return "fov";
      } else if (this.priority == setting) {
         return "priority";
      } else if (this.drawn == setting) {
         return "drawn";
      } else {
         return this.getBindSetting() == setting ? "bindSetting" : null;
      }
   }

   public enum Page {
      General,
      Rotate;
   }
}

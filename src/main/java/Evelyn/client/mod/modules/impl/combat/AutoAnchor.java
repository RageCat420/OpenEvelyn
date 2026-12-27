package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.Render3DEvent;
import Evelyn.client.api.events.impl.RotationEvent;
import Evelyn.client.api.utils.combat.CombatUtil;
import Evelyn.client.api.utils.combat.TargetPriority;
import Evelyn.client.api.utils.entity.PlayerEntityPredict;
import Evelyn.client.api.utils.math.AnimateUtil;
import Evelyn.client.api.utils.math.ExplosionUtil;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.render.ColorUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.exploit.Blink;
import Evelyn.client.mod.modules.impl.movement.ElytraFlight;
import Evelyn.client.mod.modules.impl.movement.Velocity;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.enums.SwingSide;
import Evelyn.client.mod.modules.settings.enums.Timing;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class AutoAnchor extends Module {
   public static AutoAnchor INSTANCE;
   static Vec3 placeVec3d;
   static Vec3 curVec3d;
   public final EnumSetting<AutoAnchor.Page> page = this.add(new EnumSetting<>("Page", AutoAnchor.Page.General));
   public final SliderSetting range = this.add(
      new SliderSetting(
            "Range",
            5.0,
            0.0,
            6.0,
            0.1,
            () -> this.page.getValue() == AutoAnchor.Page.General
         )
         .setSuffix("m")
   );
   public final SliderSetting targetRange = this.add(
      new SliderSetting(
            "TargetRange",
            8.0,
            0.1,
            12.0,
            0.1,
            () -> this.page.getValue() == AutoAnchor.Page.General
         )
         .setSuffix("m")
   );
   public final SliderSetting minDamage = this.add(
      new SliderSetting(
            "Min",
            4.0,
            0.0,
            36.0,
            0.1,
            () -> this.page.getValue() == AutoAnchor.Page.Interact
         )
         .setSuffix("dmg")
   );
   public final SliderSetting breakMin = this.add(
      new SliderSetting(
            "ExplosionMin",
            4.0,
            0.0,
            36.0,
            0.1,
            () -> this.page.getValue() == AutoAnchor.Page.Interact
         )
         .setSuffix("dmg")
   );
   public final SliderSetting headDamage = this.add(
      new SliderSetting(
            "ForceHead",
            7.0,
            0.0,
            36.0,
            0.1,
            () -> this.page.getValue() == AutoAnchor.Page.Interact
         )
         .setSuffix("dmg")
   );
   private final SliderSetting selfPredict = this.add(
      new SliderSetting("SelfPredict", 4, 0, 10, () -> this.page.getValue() == AutoAnchor.Page.Predict).setSuffix("ticks")
   );
   private final SliderSetting predictTicks = this.add(new SliderSetting("Predict", 4, 0, 10, () -> this.page.getValue() == AutoAnchor.Page.Predict).setSuffix("ticks"));
   private final SliderSetting simulation = this.add(
      new SliderSetting(
         "Simulation",
         5.0,
         0.0,
         20.0,
         1.0,
         () -> this.page.getValue() == AutoAnchor.Page.Predict
      )
   );
   private final SliderSetting maxMotionY = this.add(
      new SliderSetting(
         "MaxMotionY",
         0.34,
         0.0,
         2.0,
         0.01,
         () -> this.page.getValue() == AutoAnchor.Page.Predict
      )
   );
   private final BooleanSetting step = this.add(new BooleanSetting("Step", false, () -> this.page.getValue() == AutoAnchor.Page.Predict));
   private final BooleanSetting doubleStep = this.add(new BooleanSetting("DoubleStep", false, () -> this.page.getValue() == AutoAnchor.Page.Predict));
   private final BooleanSetting jump = this.add(new BooleanSetting("Jump", false, () -> this.page.getValue() == AutoAnchor.Page.Predict));
   private final BooleanSetting inBlockPause = this.add(new BooleanSetting("InBlockPause", true, () -> this.page.getValue() == AutoAnchor.Page.Predict));
   final ArrayList<BlockPos> chargeList = new ArrayList<>();
   private final BooleanSetting assist = this.add(new BooleanSetting("Assist", true, () -> this.page.getValue() == AutoAnchor.Page.Assist));
   private final BooleanSetting obsidian = this.add(new BooleanSetting("Obsidian", true, () -> this.page.getValue() == AutoAnchor.Page.Assist));
   private final BooleanSetting checkMine = this.add(new BooleanSetting("DetectMining", false, () -> this.page.getValue() == AutoAnchor.Page.Assist));
   private final SliderSetting assistRange = this.add(
      new SliderSetting(
            "AssistRange",
            5.0,
            0.0,
            6.0,
            0.1,
            () -> this.page.getValue() == AutoAnchor.Page.Assist
         )
         .setSuffix("m")
   );
   private final SliderSetting assistDamage = this.add(
      new SliderSetting(
            "AssistDamage",
            6.0,
            0.0,
            36.0,
            0.1,
            () -> this.page.getValue() == AutoAnchor.Page.Assist
         )
         .setSuffix("h")
   );
   private final SliderSetting delay = this.add(
      new SliderSetting(
            "AssistDelay",
            0.1,
            0.0,
            1.0,
            0.01,
            () -> this.page.getValue() == AutoAnchor.Page.Assist
         )
         .setSuffix("s")
   );
   private final BooleanSetting preferCrystal = this.add(new BooleanSetting("PreferCrystal", false, () -> this.page.getValue() == AutoAnchor.Page.General));
   private final BooleanSetting thread = this.add(new BooleanSetting("Thread", false, () -> this.page.getValue() == AutoAnchor.Page.General));
   private final BooleanSetting light = this.add(new BooleanSetting("LessCPU", true, () -> this.page.getValue() == AutoAnchor.Page.General));
   private final BooleanSetting booleanSetting = this.add(new BooleanSetting("InventorySwap", true, () -> this.page.getValue() == AutoAnchor.Page.General));
   private final BooleanSetting breakCrystal = this.add(new BooleanSetting("BreakCrystal", true, () -> this.page.getValue() == AutoAnchor.Page.General).setParent());
   private final BooleanSetting spam = this.add(new BooleanSetting("Spam", true, () -> this.page.getValue() == AutoAnchor.Page.General).setParent());
   private final BooleanSetting mineSpam = this.add(new BooleanSetting("OnlyMining", true, () -> this.page.getValue() == AutoAnchor.Page.General && this.spam.isOpen()));
   private final BooleanSetting spamPlace = this.add(new BooleanSetting("Fast", true, () -> this.page.getValue() == AutoAnchor.Page.General).setParent());
   private final BooleanSetting inSpam = this.add(new BooleanSetting("WhenSpamming", true, () -> this.page.getValue() == AutoAnchor.Page.General && this.spamPlace.isOpen()));
   private final BooleanSetting usingPause = this.add(new BooleanSetting("UsingPause", true, () -> this.page.getValue() == AutoAnchor.Page.General));
   private final EnumSetting<SwingSide> swingMode = this.add(new EnumSetting<>("Swing", SwingSide.All, () -> this.page.getValue() == AutoAnchor.Page.General));
   private final EnumSetting<Timing> timing = this.add(new EnumSetting<>("Timing", Timing.All, () -> this.page.getValue() == AutoAnchor.Page.General));
   private final SliderSetting placeDelay = this.add(
      new SliderSetting(
            "PlaceDelay",
            100.0,
            0.0,
            500.0,
            1.0,
            () -> this.page.getValue() == AutoAnchor.Page.General
         )
         .setSuffix("ms")
   );
   private final SliderSetting fillDelay = this.add(
      new SliderSetting(
            "FillDelay",
            100.0,
            0.0,
            500.0,
            1.0,
            () -> this.page.getValue() == AutoAnchor.Page.General
         )
         .setSuffix("ms")
   );
   private final SliderSetting breakDelay = this.add(
      new SliderSetting(
            "BreakDelay",
            100.0,
            0.0,
            500.0,
            1.0,
            () -> this.page.getValue() == AutoAnchor.Page.General
         )
         .setSuffix("ms")
   );
   private final SliderSetting spamDelay = this.add(
      new SliderSetting(
            "SpamDelay",
            200.0,
            0.0,
            1000.0,
            1.0,
            () -> this.page.getValue() == AutoAnchor.Page.General
         )
         .setSuffix("ms")
   );
   private final SliderSetting updateDelay = this.add(
      new SliderSetting(
            "UpdateDelay",
            200.0,
            0.0,
            1000.0,
            1.0,
            () -> this.page.getValue() == AutoAnchor.Page.General
         )
         .setSuffix("ms")
   );
   private final BooleanSetting booleanSetting2 = this.add(new BooleanSetting("Rotate", true, () -> this.page.getValue() == AutoAnchor.Page.Rotate).setParent());
   private final BooleanSetting yawStep = this.add(
      new BooleanSetting("YawStep", true, () -> this.booleanSetting2.isOpen() && this.page.getValue() == AutoAnchor.Page.Rotate).setParent()
   );
   private final BooleanSetting whenElytra = this.add(
      new BooleanSetting("FallFlying", true, () -> this.booleanSetting2.isOpen() && this.yawStep.isOpen() && this.page.getValue() == AutoAnchor.Page.Rotate)
   );
   private final SliderSetting steps = this.add(
      new SliderSetting(
         "Steps",
         0.05,
         0.0,
         1.0,
         0.01,
         () -> this.booleanSetting2.isOpen() && this.yawStep.isOpen() && this.page.getValue() == AutoAnchor.Page.Rotate
      )
   );
   private final BooleanSetting checkFov = this.add(
      new BooleanSetting("OnlyLooking", true, () -> this.booleanSetting2.isOpen() && this.yawStep.isOpen() && this.page.getValue() == AutoAnchor.Page.Rotate)
   );
   private final SliderSetting fov = this.add(
      new SliderSetting(
         "Fov",
         20.0,
         0.0,
         360.0,
         0.1,
         () -> this.booleanSetting2.isOpen() && this.yawStep.isOpen() && this.checkFov.getValue() && this.page.getValue() == AutoAnchor.Page.Rotate
      )
   );
   private final SliderSetting priority = this.add(
      new SliderSetting("Priority", 10, 0, 100, () -> this.booleanSetting2.isOpen() && this.yawStep.isOpen() && this.page.getValue() == AutoAnchor.Page.Rotate)
   );
   private final BooleanSetting noSuicide = this.add(new BooleanSetting("NoSuicide", true, () -> this.page.getValue() == AutoAnchor.Page.Interact));
   private final BooleanSetting smart = this.add(new BooleanSetting("Smart", true, () -> this.page.getValue() == AutoAnchor.Page.Interact));
   private final BooleanSetting terrainIgnore = this.add(new BooleanSetting("TerrainIgnore", true, () -> this.page.getValue() == AutoAnchor.Page.Interact));
   private final SliderSetting minPrefer = this.add(
      new SliderSetting(
            "Prefer",
            7.0,
            0.0,
            36.0,
            0.1,
            () -> this.page.getValue() == AutoAnchor.Page.Interact
         )
         .setSuffix("dmg")
   );
   private final SliderSetting maxSelfDamage = this.add(
      new SliderSetting(
            "MaxSelf",
            8.0,
            0.0,
            36.0,
            0.1,
            () -> this.page.getValue() == AutoAnchor.Page.Interact
         )
         .setSuffix("dmg")
   );
   private final EnumSetting<Aura.TargetESP> mode = this.add(
      new EnumSetting<>("TargetESP", Aura.TargetESP.Jello, () -> this.page.getValue() == AutoAnchor.Page.Render)
   );
   private final ColorSetting color = this.add(
      new ColorSetting("TargetColor", new Color(255, 255, 255, 250), () -> this.page.getValue() == AutoAnchor.Page.Render)
   );
   private final ColorSetting outlineColor = this.add(
      new ColorSetting("TargetOutlineColor", new Color(255, 255, 255, 250), () -> this.page.getValue() == AutoAnchor.Page.Render)
   );
   private final BooleanSetting render = this.add(new BooleanSetting("Render", true, () -> this.page.getValue() == AutoAnchor.Page.Render));
   private final BooleanSetting shrink = this.add(new BooleanSetting("Shrink", true, () -> this.page.getValue() == AutoAnchor.Page.Render && this.render.getValue()));
   private final ColorSetting box = this.add(
      new ColorSetting("Box", new Color(255, 255, 255, 255), () -> this.page.getValue() == AutoAnchor.Page.Render && this.render.getValue()).injectBoolean(true)
   );
   private final ColorSetting fill = this.add(
      new ColorSetting("Fill", new Color(255, 255, 255, 100), () -> this.page.getValue() == AutoAnchor.Page.Render && this.render.getValue()).injectBoolean(true)
   );
   private final SliderSetting sliderSpeed = this.add(
      new SliderSetting(
         "SliderSpeed",
         0.2,
         0.0,
         1.0,
         0.01,
         () -> this.page.getValue() == AutoAnchor.Page.Render && this.render.getValue()
      )
   );
   private final SliderSetting startFadeTime = this.add(
      new SliderSetting(
            "StartFade",
            0.3,
            0.0,
            2.0,
            0.01,
            () -> this.page.getValue() == AutoAnchor.Page.Render && this.render.getValue()
         )
         .setSuffix("s")
   );
   private final SliderSetting fadeSpeed = this.add(
      new SliderSetting(
         "FadeSpeed",
         0.2,
         0.01,
         1.0,
         0.01,
         () -> this.page.getValue() == AutoAnchor.Page.Render && this.render.getValue()
      )
   );
   private final Timer timer = new Timer();
   private final Timer timer2 = new Timer();
   private final Timer timer3 = new Timer();
   private final Timer assistDelayTimer = new Timer();
   public Vec3 directionVec = null;
   public Player displayTarget;
   public BlockPos currentPos;
   public BlockPos tempPos;
   public double lastDamage;
   double fade = 0.0;
   BlockPos assistPos;

   public AutoAnchor() {
      super("AutoAnchor", Module.Category.Combat);
      this.setChinese("重生锚光环");
      INSTANCE = this;
      FlowerClient.EVENT_BUS.subscribe(new AutoAnchor.AnchorRender());
   }

   public static boolean canSee(Vec3 from, Vec3 to) {
      BlockHitResult result = mc.level.clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, mc.player));
      return result == null || result.getType() == Type.MISS;
   }

   @Override
   public String getInfo() {
      return this.displayTarget != null && this.currentPos != null ? this.displayTarget.getName().getString() : null;
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      if (this.displayTarget != null && this.currentPos != null) {
         Aura.doRender(
            matrixStack,
            mc.getDeltaTracker().getGameTimeDeltaPartialTick(true),
            this.displayTarget,
            this.color.getValue(),
            this.outlineColor.getValue(),
            this.mode.getValue()
         );
      }
   }

   @EventListener
   public void onRotate(RotationEvent event) {
      if (this.currentPos != null && this.booleanSetting2.getValue() && this.shouldYawStep() && this.directionVec != null) {
         event.setTarget(this.directionVec, this.steps.getValueFloat(), this.priority.getValueFloat());
      }
   }

   @Override
   public void onDisable() {
      this.tempPos = null;
      this.currentPos = null;
   }

   public void onThread() {
      if (!this.isOff() && !nullCheck()) {
         if (this.thread.getValue()) {
            if (Blink.INSTANCE.isOn() && Blink.INSTANCE.pauseModule.getValue()) {
               this.currentPos = null;
               return;
            }

            if (CrystalBot.INSTANCE != null && CrystalBot.INSTANCE.isOn() && CrystalBot.INSTANCE.getPlacePos() != null && this.preferCrystal.getValue()) {
               this.currentPos = null;
               return;
            }

            int anchor = this.booleanSetting.getValue() ? InventoryUtil.findBlockInventorySlot(Blocks.RESPAWN_ANCHOR) : InventoryUtil.findBlock(Blocks.RESPAWN_ANCHOR);
            int glowstone = this.booleanSetting.getValue() ? InventoryUtil.findBlockInventorySlot(Blocks.GLOWSTONE) : InventoryUtil.findBlock(Blocks.GLOWSTONE);
            int unBlock = this.booleanSetting.getValue() ? anchor : InventoryUtil.findUnBlock();
            if (anchor == -1) {
               this.currentPos = null;
               return;
            }

            if (glowstone == -1) {
               this.currentPos = null;
               return;
            }

            if (unBlock == -1) {
               this.currentPos = null;
               return;
            }

            if (mc.player.isShiftKeyDown()) {
               this.currentPos = null;
               return;
            }

            if (this.usingPause.getValue() && mc.player.isUsingItem()) {
               this.currentPos = null;
               return;
            }

            this.updateTargetPos();
         }
      }
   }

   private boolean shouldYawStep() {
      return this.whenElytra.getValue() || !mc.player.isFallFlying() && (!ElytraFlight.INSTANCE.isOn() || !ElytraFlight.INSTANCE.isFallFlying())
         ? this.yawStep.getValue() && !Velocity.INSTANCE.noRotation()
         : false;
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!nullCheck()) {
         if ((!this.timing.is(Timing.Pre) || !event.isPost()) && (!this.timing.is(Timing.Post) || !event.isPre())) {
            int anchor = this.booleanSetting.getValue() ? InventoryUtil.findBlockInventorySlot(Blocks.RESPAWN_ANCHOR) : InventoryUtil.findBlock(Blocks.RESPAWN_ANCHOR);
            int glowstone = this.booleanSetting.getValue() ? InventoryUtil.findBlockInventorySlot(Blocks.GLOWSTONE) : InventoryUtil.findBlock(Blocks.GLOWSTONE);
            int unBlock = this.booleanSetting.getValue() ? anchor : InventoryUtil.findUnBlock();
            int old = mc.player.getInventory().getSelectedSlot();
            if (Blink.INSTANCE.isOn() && Blink.INSTANCE.pauseModule.getValue()) {
               this.currentPos = null;
            } else if (CrystalBot.INSTANCE != null && CrystalBot.INSTANCE.isOn() && CrystalBot.INSTANCE.getPlacePos() != null) {
               this.currentPos = null;
            } else if (anchor == -1) {
               this.currentPos = null;
            } else if (glowstone == -1) {
               this.currentPos = null;
            } else if (unBlock == -1) {
               this.currentPos = null;
            } else if (mc.player.isShiftKeyDown()) {
               this.currentPos = null;
            } else if (this.usingPause.getValue() && mc.player.isUsingItem()) {
               this.currentPos = null;
            } else if (!this.booleanSetting.getValue() || EntityUtil.inInventory()) {
               if (this.assist.getValue()) {
                  this.onAssist();
               }

               if (!this.thread.getValue()) {
                  this.updateTargetPos();
               }

               BlockPos pos = this.currentPos;
               if (this.currentPos != null) {
                  if (this.breakCrystal.getValue()) {
                     CombatUtil.attackCrystal(new BlockPos(pos), this.booleanSetting2.getValue(), false);
                  }

                  boolean shouldSpam = this.spam.getValue() && (!this.mineSpam.getValue() || FlowerClient.BREAK.isMining(pos));
                  if (shouldSpam) {
                     if (!this.timer.passed((long)this.spamDelay.getValueFloat())) {
                        return;
                     }

                     this.timer.reset();
                     if (BlockUtil.canPlace(pos, this.range.getValue(), this.breakCrystal.getValue())) {
                        this.placeBlock(pos, this.booleanSetting2.getValue(), anchor);
                     }

                     if (!this.chargeList.contains(pos)) {
                        this.timer.reset();
                        this.clickBlock(pos, BlockUtil.getClickSide(pos), this.booleanSetting2.getValue(), glowstone);
                        this.chargeList.add(pos);
                     }

                     this.chargeList.remove(pos);
                     this.clickBlock(pos, BlockUtil.getClickSide(pos), this.booleanSetting2.getValue(), unBlock);
                     if (this.spamPlace.getValue() && this.inSpam.getValue()) {
                        if (this.shouldYawStep() && this.checkFov.getValue()) {
                           Direction side = BlockUtil.getClickSide(pos);
                           Vec3 directionVec = new Vec3(
                              pos.getX() + 0.5 + side.getStepX() * 0.5,
                              pos.getY() + 0.5 + side.getStepY() * 0.5,
                              pos.getZ() + 0.5 + side.getStepZ() * 0.5
                           );
                           if (FlowerClient.ROTATION.inFov(directionVec, this.fov.getValueFloat())) {
                              CombatUtil.modifyPos = pos;
                              CombatUtil.modifyBlockState = Blocks.AIR.defaultBlockState();
                              this.placeBlock(pos, this.booleanSetting2.getValue(), anchor);
                              CombatUtil.modifyPos = null;
                           }
                        } else {
                           CombatUtil.modifyPos = pos;
                           CombatUtil.modifyBlockState = Blocks.AIR.defaultBlockState();
                           this.placeBlock(pos, this.booleanSetting2.getValue(), anchor);
                           CombatUtil.modifyPos = null;
                        }
                     }
                  } else if (BlockUtil.canPlace(pos, this.range.getValue(), this.breakCrystal.getValue())) {
                     if (!this.timer.passed((long)this.placeDelay.getValueFloat())) {
                        return;
                     }

                     this.timer.reset();
                     this.placeBlock(pos, this.booleanSetting2.getValue(), anchor);
                  } else if (BlockUtil.getBlock(pos) == Blocks.RESPAWN_ANCHOR) {
                     if (!this.chargeList.contains(pos)) {
                        if (!this.timer.passed((long)this.fillDelay.getValueFloat())) {
                           return;
                        }

                        this.timer.reset();
                        this.clickBlock(pos, BlockUtil.getClickSide(pos), this.booleanSetting2.getValue(), glowstone);
                        this.chargeList.add(pos);
                     } else {
                        if (!this.timer.passed((long)this.breakDelay.getValueFloat())) {
                           return;
                        }

                        this.timer.reset();
                        this.chargeList.remove(pos);
                        this.clickBlock(pos, BlockUtil.getClickSide(pos), this.booleanSetting2.getValue(), unBlock);
                        if (this.spamPlace.getValue()) {
                           if (this.shouldYawStep() && this.checkFov.getValue()) {
                              Direction side = BlockUtil.getClickSide(pos);
                              Vec3 directionVec = new Vec3(
                                 pos.getX() + 0.5 + side.getStepX() * 0.5,
                                 pos.getY() + 0.5 + side.getStepY() * 0.5,
                                 pos.getZ() + 0.5 + side.getStepZ() * 0.5
                              );
                              if (FlowerClient.ROTATION.inFov(directionVec, this.fov.getValueFloat())) {
                                 CombatUtil.modifyPos = pos;
                                 CombatUtil.modifyBlockState = Blocks.AIR.defaultBlockState();
                                 this.placeBlock(pos, this.booleanSetting2.getValue(), anchor);
                                 CombatUtil.modifyPos = null;
                              }
                           } else {
                              CombatUtil.modifyPos = pos;
                              CombatUtil.modifyBlockState = Blocks.AIR.defaultBlockState();
                              this.placeBlock(pos, this.booleanSetting2.getValue(), anchor);
                              CombatUtil.modifyPos = null;
                           }
                        }
                     }
                  }

                  if (!this.booleanSetting.getValue()) {
                     this.switchInventorySlot(old);
                  }
               }
            }
         }
      }
   }

   private void updateTargetPos() {
      if (!nullCheck()) {
         if (this.timer2.passed((long)this.updateDelay.getValueFloat())) {
            this.timer2.reset();
            PlayerEntityPredict selfPredict = new PlayerEntityPredict(
               mc.player,
               this.maxMotionY.getValue(),
               this.selfPredict.getValueInt(),
               this.simulation.getValueInt(),
               this.step.getValue(),
               this.doubleStep.getValue(),
               this.jump.getValue(),
               this.inBlockPause.getValue()
            );
            this.tempPos = null;
            double placeDamage = this.minDamage.getValue();
            double breakDamage = this.breakMin.getValue();
            boolean anchorFound = false;
            List<Player> enemies = CombatUtil.getEnemies(this.targetRange.getValue());
            ArrayList<PlayerEntityPredict> list = new ArrayList<>();

            for (Player player : enemies) {
               list.add(
                  new PlayerEntityPredict(
                     player,
                     this.maxMotionY.getValue(),
                     this.predictTicks.getValueInt(),
                     this.simulation.getValueInt(),
                     this.step.getValue(),
                     this.doubleStep.getValue(),
                     this.jump.getValue(),
                     this.inBlockPause.getValue()
                  )
               );
            }

            for (PlayerEntityPredict pap : list) {
               if (this.tempPos == null || TargetPriority.compare(pap.player, this.displayTarget) <= 0) {
                  BlockPos pos = EntityUtil.getEntityPos(pap.player, true).above(2);
                  double selfDamage;
                  if ((
                        BlockUtil.canPlace(pos, this.range.getValue(), this.breakCrystal.getValue())
                           || BlockUtil.getBlock(pos) == Blocks.RESPAWN_ANCHOR && BlockUtil.getClickSideStrict(pos) != null
                     )
                     && !((selfDamage = this.getAnchorDamage(pos, selfPredict.player, selfPredict.predict)) > this.maxSelfDamage.getValue())
                     && (!this.noSuicide.getValue() || !(selfDamage > mc.player.getHealth() + mc.player.getAbsorptionAmount()))) {
                     double damage = this.getAnchorDamage(pos, pap.player, pap.predict);
                     if (damage > this.headDamage.getValueFloat() && (!this.smart.getValue() || !(selfDamage > damage))) {
                        this.lastDamage = damage;
                        this.displayTarget = pap.player;
                        this.tempPos = pos;
                        break;
                     }
                  }
               }
            }

            if (this.tempPos == null) {
               for (BlockPos pos : BlockUtil.getSphere(this.range.getValueFloat() + 1.0F, mc.player.getEyePosition())) {
                  for (PlayerEntityPredict pap : list) {
                     if (this.tempPos == null || TargetPriority.compare(pap.player, this.displayTarget) <= 0) {
                        if (this.light.getValue()) {
                           CombatUtil.modifyPos = pos;
                           CombatUtil.modifyBlockState = Blocks.AIR.defaultBlockState();
                           boolean skip = !canSee(pos.getCenter(), pap.predict.position());
                           CombatUtil.modifyPos = null;
                           if (skip) {
                              continue;
                           }
                        }

                        if (BlockUtil.getBlock(pos) != Blocks.RESPAWN_ANCHOR) {
                           if (!anchorFound && BlockUtil.canPlace(pos, this.range.getValue(), this.breakCrystal.getValue())) {
                              CombatUtil.modifyPos = pos;
                              CombatUtil.modifyBlockState = Blocks.OBSIDIAN.defaultBlockState();
                              boolean skip = BlockUtil.getClickSideStrict(pos) == null;
                              CombatUtil.modifyPos = null;
                              double damage;
                              double selfDamage2;
                              if (!skip
                                 && (damage = this.getAnchorDamage(pos, pap.player, pap.predict)) >= placeDamage
                                 && (
                                    CrystalBot.INSTANCE == null
                                       || !CrystalBot.INSTANCE.isOn()
                                       || CrystalBot.INSTANCE.getPlacePos() == null
                                       || CrystalBot.INSTANCE.getCurrentDamage() < damage
                                 )
                                 && !((selfDamage2 = this.getAnchorDamage(pos, selfPredict.player, selfPredict.predict)) > this.maxSelfDamage.getValue())
                                 && (!this.noSuicide.getValue() || !(selfDamage2 > mc.player.getHealth() + mc.player.getAbsorptionAmount()))
                                 && (!this.smart.getValue() || !(selfDamage2 > damage))) {
                                 this.lastDamage = damage;
                                 this.displayTarget = pap.player;
                                 placeDamage = damage;
                                 this.tempPos = pos;
                              }
                           }
                        } else {
                           double damage2 = this.getAnchorDamage(pos, pap.player, pap.predict);
                           if (BlockUtil.getClickSideStrict(pos) != null && damage2 >= breakDamage) {
                              if (damage2 >= this.minPrefer.getValue()) {
                                 anchorFound = true;
                              }

                              double selfDamage;
                              if ((anchorFound || !(damage2 < placeDamage))
                                 && (
                                    CrystalBot.INSTANCE == null
                                       || !CrystalBot.INSTANCE.isOn()
                                       || CrystalBot.INSTANCE.getPlacePos() == null
                                       || CrystalBot.INSTANCE.getCurrentDamage() < damage2
                                 )
                                 && !((selfDamage = this.getAnchorDamage(pos, selfPredict.player, selfPredict.predict)) > this.maxSelfDamage.getValue())
                                 && (!this.noSuicide.getValue() || !(selfDamage > mc.player.getHealth() + mc.player.getAbsorptionAmount()))
                                 && (!this.smart.getValue() || !(selfDamage > damage2))) {
                                 this.lastDamage = damage2;
                                 this.displayTarget = pap.player;
                                 breakDamage = damage2;
                                 this.tempPos = pos;
                              }
                           }
                        }
                     }
                  }
               }
            }
         }

         this.currentPos = this.tempPos;
      }
   }

   public double getAnchorDamage(BlockPos anchorPos, Player target, Player predict) {
      if (this.terrainIgnore.getValue()) {
         CombatUtil.terrainIgnore = true;
      }

      double damage = ExplosionUtil.anchorDamage(anchorPos, target, predict);
      CombatUtil.terrainIgnore = false;
      return damage;
   }

   public void placeBlock(BlockPos pos, boolean rotate, int slot) {
      Direction side = BlockUtil.getPlaceSide(pos);
      if (side != null) {
         this.clickBlock(pos.relative(side), side.getOpposite(), rotate, slot);
      }
   }

   public void clickBlock(BlockPos pos, Direction side, boolean rotate, int slot) {
      if (pos != null) {
         Vec3 directionVec = new Vec3(
            pos.getX() + 0.5 + side.getStepX() * 0.5,
            pos.getY() + 0.5 + side.getStepY() * 0.5,
            pos.getZ() + 0.5 + side.getStepZ() * 0.5
         );
         if (!rotate || this.faceVector(directionVec)) {
            this.switchInventorySlot(slot);
            EntityUtil.swingHand(InteractionHand.MAIN_HAND, this.swingMode.getValue());
            BlockHitResult result = new BlockHitResult(directionVec, side, pos, false);
            Module.sendSequencedPacket(id -> new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, result, id));
            if (this.booleanSetting.getValue()) {
               this.switchInventorySlot(slot);
            }

            if (rotate && !this.shouldYawStep()) {
               FlowerClient.ROTATION.snapBack();
            }
         }
      }
   }

   private void switchInventorySlot(int slot) {
      if (this.booleanSetting.getValue()) {
         InventoryUtil.inventorySwap(slot, mc.player.getInventory().getSelectedSlot());
      } else {
         InventoryUtil.switchToSlot(slot);
      }
   }

   public boolean faceVector(Vec3 directionVec) {
      if (!this.shouldYawStep()) {
         FlowerClient.ROTATION.lookAt(directionVec);
         return true;
      } else {
         this.directionVec = directionVec;
         return FlowerClient.ROTATION.inFov(directionVec, this.fov.getValueFloat()) ? true : !this.checkFov.getValue();
      }
   }

   public void onAssist() {
      this.assistPos = null;
      int anchor = this.booleanSetting.getValue() ? InventoryUtil.findBlockInventorySlot(Blocks.RESPAWN_ANCHOR) : InventoryUtil.findBlock(Blocks.RESPAWN_ANCHOR);
      int glowstone = this.booleanSetting.getValue() ? InventoryUtil.findBlockInventorySlot(Blocks.GLOWSTONE) : InventoryUtil.findBlock(Blocks.GLOWSTONE);
      int old = mc.player.getInventory().getSelectedSlot();
      if (anchor != -1) {
         if (this.obsidian.getValue()) {
            anchor = this.booleanSetting.getValue() ? InventoryUtil.findBlockInventorySlot(Blocks.OBSIDIAN) : InventoryUtil.findBlock(Blocks.OBSIDIAN);
            if (anchor == -1) {
               return;
            }
         }

         if (glowstone != -1) {
            if (!mc.player.isShiftKeyDown()) {
               if (!this.usingPause.getValue() || !mc.player.isUsingItem()) {
                  if (!Blink.INSTANCE.isOn() || !Blink.INSTANCE.pauseModule.getValue()) {
                     if (this.assistDelayTimer.passed((long)(this.delay.getValueFloat() * 1000.0F))) {
                        this.assistDelayTimer.reset();
                        ArrayList<PlayerEntityPredict> list = new ArrayList<>();

                        for (Player player : CombatUtil.getEnemies(this.assistRange.getValue())) {
                           list.add(
                              new PlayerEntityPredict(
                                 player,
                                 this.maxMotionY.getValue(),
                                 this.predictTicks.getValueInt(),
                                 this.simulation.getValueInt(),
                                 this.step.getValue(),
                                 this.doubleStep.getValue(),
                                 this.jump.getValue(),
                                 this.inBlockPause.getValue()
                              )
                           );
                        }

                        double bestDamage = this.assistDamage.getValue();

                        for (PlayerEntityPredict pap : list) {
                           BlockPos pos = EntityUtil.getEntityPos(pap.player, true).above(2);
                           if (mc.level.getBlockState(pos).getBlock() == Blocks.RESPAWN_ANCHOR) {
                              return;
                           }

                           double damage;
                           if (BlockUtil.clientCanPlace(pos, false) && (damage = this.getAnchorDamage(pos, pap.player, pap.predict)) >= bestDamage) {
                              bestDamage = damage;
                              this.assistPos = pos;
                           }

                           for (Direction i : Direction.values()) {
                              double damage2;
                              if (i != Direction.UP
                                 && i != Direction.DOWN
                                 && BlockUtil.clientCanPlace(pos.relative(i), false)
                                 && (damage2 = this.getAnchorDamage(pos.relative(i), pap.player, pap.predict)) >= bestDamage) {
                                 bestDamage = damage2;
                                 this.assistPos = pos.relative(i);
                              }
                           }
                        }

                        BlockPos placePos;
                        if (this.assistPos != null
                           && BlockUtil.getPlaceSide(this.assistPos, this.range.getValue()) == null
                           && (placePos = this.getHelper(this.assistPos)) != null) {
                           this.switchInventorySlot(anchor);
                           BlockUtil.placeBlock(placePos, this.booleanSetting2.getValue());
                           if (this.booleanSetting.getValue()) {
                              this.switchInventorySlot(anchor);
                           } else {
                              this.switchInventorySlot(old);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public BlockPos getHelper(BlockPos pos) {
      for (Direction i : Direction.values()) {
         if ((!this.checkMine.getValue() || !FlowerClient.BREAK.isMining(pos.relative(i)))
            && BlockUtil.isStrictDirection(pos.relative(i), i.getOpposite())
            && BlockUtil.canPlace(pos.relative(i))) {
            return pos.relative(i);
         }
      }

      return null;
   }

   @Override
   public String flowerConfigClassId() {
      return "AutoAnchor";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.page == setting) {
         return "page";
      } else if (this.range == setting) {
         return "range";
      } else if (this.targetRange == setting) {
         return "targetRange";
      } else if (this.minDamage == setting) {
         return "minDamage";
      } else if (this.breakMin == setting) {
         return "breakMin";
      } else if (this.headDamage == setting) {
         return "headDamage";
      } else if (this.selfPredict == setting) {
         return "selfPredict";
      } else if (this.predictTicks == setting) {
         return "predictTicks";
      } else if (this.simulation == setting) {
         return "simulation";
      } else if (this.maxMotionY == setting) {
         return "maxMotionY";
      } else if (this.step == setting) {
         return "step";
      } else if (this.doubleStep == setting) {
         return "doubleStep";
      } else if (this.jump == setting) {
         return "jump";
      } else if (this.inBlockPause == setting) {
         return "inBlockPause";
      } else if (this.assist == setting) {
         return "assist";
      } else if (this.obsidian == setting) {
         return "obsidian";
      } else if (this.checkMine == setting) {
         return "checkMine";
      } else if (this.assistRange == setting) {
         return "assistRange";
      } else if (this.assistDamage == setting) {
         return "assistDamage";
      } else if (this.delay == setting) {
         return "delay";
      } else if (this.preferCrystal == setting) {
         return "preferCrystal";
      } else if (this.thread == setting) {
         return "thread";
      } else if (this.light == setting) {
         return "light";
      } else if (this.booleanSetting == setting) {
         return "inventorySwap";
      } else if (this.breakCrystal == setting) {
         return "breakCrystal";
      } else if (this.spam == setting) {
         return "spam";
      } else if (this.mineSpam == setting) {
         return "mineSpam";
      } else if (this.spamPlace == setting) {
         return "spamPlace";
      } else if (this.inSpam == setting) {
         return "inSpam";
      } else if (this.usingPause == setting) {
         return "usingPause";
      } else if (this.swingMode == setting) {
         return "swingMode";
      } else if (this.timing == setting) {
         return "timing";
      } else if (this.placeDelay == setting) {
         return "placeDelay";
      } else if (this.fillDelay == setting) {
         return "fillDelay";
      } else if (this.breakDelay == setting) {
         return "breakDelay";
      } else if (this.spamDelay == setting) {
         return "spamDelay";
      } else if (this.updateDelay == setting) {
         return "updateDelay";
      } else if (this.booleanSetting2 == setting) {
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
      } else if (this.noSuicide == setting) {
         return "noSuicide";
      } else if (this.smart == setting) {
         return "smart";
      } else if (this.terrainIgnore == setting) {
         return "terrainIgnore";
      } else if (this.minPrefer == setting) {
         return "minPrefer";
      } else if (this.maxSelfDamage == setting) {
         return "maxSelfDamage";
      } else if (this.mode == setting) {
         return "mode";
      } else if (this.color == setting) {
         return "color";
      } else if (this.outlineColor == setting) {
         return "outlineColor";
      } else if (this.render == setting) {
         return "render";
      } else if (this.shrink == setting) {
         return "shrink";
      } else if (this.box == setting) {
         return "box";
      } else if (this.fill == setting) {
         return "fill";
      } else if (this.sliderSpeed == setting) {
         return "sliderSpeed";
      } else if (this.startFadeTime == setting) {
         return "startFadeTime";
      } else {
         return this.fadeSpeed == setting ? "fadeSpeed" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public class AnchorRender {
      @EventListener
      public void onRender3D(Render3DEvent event) {
         BlockPos currentPos = AutoAnchor.INSTANCE.currentPos;
         if (currentPos != null) {
            AutoAnchor.this.timer3.reset();
            AutoAnchor.placeVec3d = currentPos.getCenter();
         }

         if (AutoAnchor.placeVec3d != null) {
            AutoAnchor.this.fade = AutoAnchor.this.fadeSpeed.getValue() >= 1.0
               ? (
                  AutoAnchor.this.timer3.passed((long)(AutoAnchor.this.startFadeTime.getValue() * 1000.0))
                     ? 0.0
                     : 0.5
               )
               : AnimateUtil.animate(
                  AutoAnchor.this.fade,
                  AutoAnchor.this.timer3.passed((long)(AutoAnchor.this.startFadeTime.getValue() * 1000.0))
                     ? 0.0
                     : 0.5,
                  AutoAnchor.this.fadeSpeed.getValue() / 10.0
               );
            if (AutoAnchor.this.fade == 0.0) {
               AutoAnchor.curVec3d = null;
            } else {
               AutoAnchor.curVec3d = AutoAnchor.curVec3d != null && !(AutoAnchor.this.sliderSpeed.getValue() >= 1.0)
                  ? new Vec3(
                     AnimateUtil.animate(
                        AutoAnchor.curVec3d.x, AutoAnchor.placeVec3d.x, AutoAnchor.this.sliderSpeed.getValue() / 10.0
                     ),
                     AnimateUtil.animate(
                        AutoAnchor.curVec3d.y, AutoAnchor.placeVec3d.y, AutoAnchor.this.sliderSpeed.getValue() / 10.0
                     ),
                     AnimateUtil.animate(
                        AutoAnchor.curVec3d.z, AutoAnchor.placeVec3d.z, AutoAnchor.this.sliderSpeed.getValue() / 10.0
                     )
                  )
                  : AutoAnchor.placeVec3d;
               if (AutoAnchor.this.render.getValue()) {
                  AABB cbox = new AABB(AutoAnchor.curVec3d, AutoAnchor.curVec3d);
                  cbox = AutoAnchor.this.shrink.getValue() ? cbox.inflate(AutoAnchor.this.fade) : cbox.inflate(0.5);
                  if (AutoAnchor.this.fill.booleanValue) {
                     event.drawFill(
                        cbox,
                        ColorUtil.injectAlpha(
                           AutoAnchor.this.fill.getValue(),
                           (int)(AutoAnchor.this.fill.getValue().getAlpha() * AutoAnchor.this.fade * 2.0)
                        )
                     );
                  }

                  if (AutoAnchor.this.box.booleanValue) {
                     event.drawBox(
                        cbox,
                        ColorUtil.injectAlpha(
                           AutoAnchor.this.box.getValue(),
                           (int)(AutoAnchor.this.box.getValue().getAlpha() * AutoAnchor.this.fade * 2.0)
                        )
                     );
                  }
               }
            }
         }
      }
   }

   public enum Page {
      General,
      Interact,
      Predict,
      Rotate,
      Assist,
      Render;
   }
}

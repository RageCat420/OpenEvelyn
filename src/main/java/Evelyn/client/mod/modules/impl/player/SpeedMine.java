package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.asm.accessors.IPlayerMoveC2SPacket;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClickBlockEvent;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.RotationEvent;
import Evelyn.client.api.utils.combat.CombatUtil;
import Evelyn.client.api.utils.math.Easing;
import Evelyn.client.api.utils.math.FadeUtils;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.MainHandPacketGuard;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.core.impl.RotationManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.AntiCheat;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.client.mod.modules.impl.combat.AutoAnchor;
import Evelyn.client.mod.modules.impl.combat.Criticals;
import Evelyn.client.mod.modules.impl.combat.CrystalBot;
import Evelyn.client.mod.modules.impl.combat.HoleKick;
import Evelyn.client.mod.modules.impl.exploit.Blink;
import Evelyn.client.mod.modules.impl.movement.ElytraFlight;
import Evelyn.client.mod.modules.impl.movement.Velocity;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.enums.SwingSide;
import Evelyn.client.mod.modules.settings.enums.Timing;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.DecimalFormat;
import java.util.Locale;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.AirItem;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class SpeedMine extends Module {
   public static SpeedMine INSTANCE;
   public static BlockPos secondPos;
   public static double progress = 0.0;
   public static boolean ghost = false;
   public static boolean complete = false;
   private final FadeUtils fade = new FadeUtils(1000L);
   private final FadeUtils fade2 = new FadeUtils(1000L);
   private final DecimalFormat format2 = new DecimalFormat("0.0");
   private final EnumSetting<SpeedMine.Page> page = this.add(new EnumSetting<>("Page", SpeedMine.Page.General));
   public final BooleanSetting noGhostHand = this.add(new BooleanSetting("1.21", false, () -> this.page.is(SpeedMine.Page.General)));
   public final BooleanSetting noCollide = this.add(new BooleanSetting("NoCollide", true, () -> this.page.is(SpeedMine.Page.General)));
   public final SliderSetting range = this.add(
      new SliderSetting(
         "Range",
         6.0,
         3.0,
         10.0,
         0.1,
         () -> this.page.is(SpeedMine.Page.General)
      )
   );
   public final BooleanSetting crystal = this.add(new BooleanSetting("Crystal", false, () -> this.page.is(SpeedMine.Page.Place)).setParent());
   private final BooleanSetting onlyHeadBomber = this.add(new BooleanSetting("OnlyCev", true, () -> this.page.is(SpeedMine.Page.Place) && this.crystal.isOpen()));
   private final BooleanSetting waitPlace = this.add(new BooleanSetting("WaitPlace", true, () -> this.page.is(SpeedMine.Page.Place) && this.crystal.isOpen()));
   private final BooleanSetting spamPlace = this.add(new BooleanSetting("SpamPlace", false, () -> this.page.is(SpeedMine.Page.Place) && this.crystal.isOpen()));
   private final BooleanSetting afterBreak = this.add(new BooleanSetting("AfterBreak", true, () -> this.page.is(SpeedMine.Page.Place) && this.crystal.isOpen()));
   private final BooleanSetting checkDamage = this.add(new BooleanSetting("DetectProgress", true, () -> this.page.is(SpeedMine.Page.Place) && this.crystal.isOpen()));
   private final SliderSetting crystalDamage = this.add(
      new SliderSetting(
         "Progress",
         0.8999999761581421,
         0.0,
         1.0,
         0.01,
         () -> this.page.is(SpeedMine.Page.Place) && this.crystal.isOpen() && this.checkDamage.getValue()
      )
   );
   public final BindSetting obsidian = this.add(new BindSetting("Obsidian", -1, () -> this.page.is(SpeedMine.Page.Place)));
   private final SliderSetting stopDelay = this.add(
      new SliderSetting(
         "StopDelay",
         50.0,
         0.0,
         500.0,
         1.0,
         () -> this.page.is(SpeedMine.Page.General)
      )
   );
   private final SliderSetting startDelay = this.add(
      new SliderSetting(
         "StartDelay",
         200.0,
         0.0,
         500.0,
         1.0,
         () -> this.page.is(SpeedMine.Page.General)
      )
   );
   private final SliderSetting sliderSetting = this.add(
      new SliderSetting(
         "Damage",
         0.699999988079071,
         0.0,
         2.0,
         0.01,
         () -> this.page.is(SpeedMine.Page.General)
      )
   );
   private final SliderSetting maxBreak = this.add(
      new SliderSetting(
         "MaxBreak",
         3.0,
         0.0,
         20.0,
         1.0,
         () -> this.page.is(SpeedMine.Page.General)
      )
   );
   private final EnumSetting<Timing> timing = this.add(new EnumSetting<>("Timing", Timing.All, () -> this.page.getValue() == SpeedMine.Page.General));
   private final BooleanSetting grimDisabler = this.add(new BooleanSetting("GrimDisabler", false, () -> this.page.is(SpeedMine.Page.General)));
   private final BooleanSetting instant = this.add(new BooleanSetting("Instant", false, () -> this.page.is(SpeedMine.Page.General)));
   private final BooleanSetting wait = this.add(new BooleanSetting("Wait", true, () -> !this.instant.getValue() && this.page.is(SpeedMine.Page.General)));
   private final BooleanSetting mineAir = this.add(
      new BooleanSetting("MineAir", true, () -> this.wait.getValue() && !this.instant.getValue() && this.page.is(SpeedMine.Page.General))
   );
   private final BooleanSetting hotBar = this.add(new BooleanSetting("HotbarSwap", false, () -> this.page.is(SpeedMine.Page.General)));
   public final BooleanSetting doubleBreak = this.add(new BooleanSetting("DoubleBreak", true, () -> this.page.is(SpeedMine.Page.General))).setParent();
   public final BooleanSetting autoSwitch = this.add(
      new BooleanSetting("AutoSwitch", true, () -> this.page.is(SpeedMine.Page.General) && this.doubleBreak.isOpen())
   );
   public final BooleanSetting silent = this.add(
      new BooleanSetting("Silent", false, () -> this.page.is(SpeedMine.Page.General) && this.doubleBreak.isOpen() && this.autoSwitch.getValue())
   );
   public final SliderSetting doubleBreakDelay = this.add(
      new SliderSetting("DoubleDelay", 50, 0, 500, () -> this.page.is(SpeedMine.Page.General) && this.doubleBreak.isOpen())
   );
   private final SliderSetting start = this.add(
      new SliderSetting(
         "Start",
         0.8999999761581421,
         0.0,
         2.0,
         0.01,
         () -> this.page.is(SpeedMine.Page.General) && this.doubleBreak.isOpen()
      )
   );
   private final SliderSetting timeOut = this.add(
      new SliderSetting(
         "TimeOut",
         1.2000000476837158,
         0.0,
         2.0,
         0.01,
         () -> this.page.is(SpeedMine.Page.General) && this.doubleBreak.isOpen()
      )
   );
   private final ColorSetting doubleColor = this.add(
      new ColorSetting("DoubleFill", new Color(88, 94, 255, 100), () -> this.doubleBreak.getValue() && this.page.is(SpeedMine.Page.Render))
   );
   private final ColorSetting doubleOutlineColor = this.add(
      new ColorSetting("DoubleOutline", new Color(88, 94, 255, 100), () -> this.doubleBreak.getValue() && this.page.is(SpeedMine.Page.Render))
   );
   private final BooleanSetting setAir = this.add(new BooleanSetting("SetAir", false, () -> this.page.is(SpeedMine.Page.General)));
   private final BooleanSetting swing = this.add(new BooleanSetting("Swing", true, () -> this.page.is(SpeedMine.Page.General)));
   private final BooleanSetting endSwing = this.add(new BooleanSetting("EndSwing", false, () -> this.page.is(SpeedMine.Page.General)));
   private final EnumSetting<SwingSide> swingMode = this.add(new EnumSetting<>("SwingSide", SwingSide.All, () -> this.page.is(SpeedMine.Page.General)));
   private final BooleanSetting unbreakableCancel = this.add(new BooleanSetting("UnbreakableCancel", true, () -> this.page.is(SpeedMine.Page.Check)));
   private final BooleanSetting switchReset = this.add(new BooleanSetting("SwitchReset", false, () -> this.page.is(SpeedMine.Page.Check)));
   private final BooleanSetting preferWeb = this.add(new BooleanSetting("PreferWeb", true, () -> this.page.is(SpeedMine.Page.Check)));
   private final BooleanSetting preferHead = this.add(new BooleanSetting("PreferHead", true, () -> this.page.is(SpeedMine.Page.Check)));
   private final BooleanSetting farCancel = this.add(new BooleanSetting("FarCancel", false, () -> this.page.is(SpeedMine.Page.Check)));
   private final BooleanSetting onlyGround = this.add(new BooleanSetting("OnlyGround", true, () -> this.page.is(SpeedMine.Page.Check)));
   private final BooleanSetting booleanSetting = this.add(new BooleanSetting("WebBypass", false, () -> this.page.is(SpeedMine.Page.Check)));
   private final BooleanSetting noWeb = this.add(new BooleanSetting("NoWeb", false, () -> this.page.is(SpeedMine.Page.Check)));
   private final BooleanSetting checkWeb = this.add(new BooleanSetting("CheckWeb", true, () -> this.page.is(SpeedMine.Page.Check)));
   private final BooleanSetting checkGround = this.add(new BooleanSetting("CheckGround", true, () -> this.page.is(SpeedMine.Page.Check)));
   private final BooleanSetting smart = this.add(new BooleanSetting("Smart", true, () -> this.page.is(SpeedMine.Page.Check) && this.checkGround.getValue()));
   private final BooleanSetting usingPause = this.add(new BooleanSetting("UsingPause", false, () -> this.page.is(SpeedMine.Page.Check)).setParent());
   private final BooleanSetting allowOffhand = this.add(new BooleanSetting("AllowOffhand", true, () -> this.page.is(SpeedMine.Page.Check) && this.usingPause.isOpen()));
   private final BooleanSetting bypassGround = this.add(new BooleanSetting("BypassGround", true, () -> this.page.is(SpeedMine.Page.Check)));
   private final SliderSetting bypassTime = this.add(new SliderSetting("BypassTime", 400, 0, 2000, () -> this.bypassGround.getValue() && this.page.is(SpeedMine.Page.Check)));
   private final BindSetting pause = this.add(new BindSetting("Pause", -1, () -> this.page.is(SpeedMine.Page.Check)));
   private final BooleanSetting rotate = this.add(new BooleanSetting("StartRotate", true, () -> this.page.is(SpeedMine.Page.Rotation)));
   private final BooleanSetting endRotate = this.add(new BooleanSetting("EndRotate", false, () -> this.page.is(SpeedMine.Page.Rotation)));
   public final BooleanSetting doubleEndRotate = this.add(
      new BooleanSetting("DoubleEndRotate", false, () -> this.page.is(SpeedMine.Page.Rotation) && this.doubleBreak.getValue())
   );
   public final BooleanSetting doubleStartRotate = this.add(
      new BooleanSetting("DoubleStartRotate", false, () -> this.page.is(SpeedMine.Page.Rotation) && this.doubleBreak.getValue())
   );
   private final SliderSetting syncTime = this.add(new SliderSetting("Sync", 300, 0, 1000, () -> this.page.is(SpeedMine.Page.Rotation)));
   private final BooleanSetting yawStep = this.add(new BooleanSetting("YawStep", false, () -> this.page.is(SpeedMine.Page.Rotation)).setParent());
   private final BooleanSetting whenElytra = this.add(new BooleanSetting("FallFlying", true, () -> this.page.is(SpeedMine.Page.Rotation) && this.yawStep.isOpen()));
   private final SliderSetting steps = this.add(
      new SliderSetting(
         "Steps",
         0.05,
         0.0,
         1.0,
         0.01,
         () -> this.page.is(SpeedMine.Page.Rotation) && this.yawStep.isOpen()
      )
   );
   private final BooleanSetting checkFov = this.add(new BooleanSetting("OnlyLooking", true, () -> this.page.is(SpeedMine.Page.Rotation) && this.yawStep.isOpen()));
   private final SliderSetting fov = this.add(
      new SliderSetting(
         "Fov",
         20.0,
         0.0,
         360.0,
         0.1,
         () -> this.page.is(SpeedMine.Page.Rotation) && this.yawStep.isOpen()
      )
   );
   public final SliderSetting priority = this.add(new SliderSetting("Priority", 10, 0, 100, () -> this.page.is(SpeedMine.Page.Rotation) && this.yawStep.isOpen()));
   private final BindSetting enderChest = this.add(new BindSetting("EnderChest", -1, () -> this.page.is(SpeedMine.Page.Place)));
   private final BooleanSetting placeRotate = this.add(new BooleanSetting("PlaceRotate", true, () -> this.page.is(SpeedMine.Page.Place)));
   private final BooleanSetting inventory = this.add(new BooleanSetting("InventorySwap", true, () -> this.page.is(SpeedMine.Page.Place)));
   private final SliderSetting placeDelay = this.add(new SliderSetting("PlaceDelay", 100, 0, 1000, () -> this.page.is(SpeedMine.Page.Place)));
   private final BooleanSetting checkDouble = this.add(new BooleanSetting("CheckDouble", false, () -> this.page.is(SpeedMine.Page.Render)));
   private final EnumSetting<SpeedMine.Animation> animation = this.add(new EnumSetting<>("Animation", SpeedMine.Animation.Up, () -> this.page.is(SpeedMine.Page.Render)));
   private final EnumSetting<Easing> easeSetting = this.add(new EnumSetting<>("Ease", Easing.CubicInOut, () -> this.page.is(SpeedMine.Page.Render)));
   private final EnumSetting<Easing> fadeEase = this.add(new EnumSetting<>("FadeEase", Easing.CubicInOut, () -> this.page.is(SpeedMine.Page.Render)));
   private final SliderSetting expandLine = this.add(
      new SliderSetting(
         "ExpandLine",
         0.0,
         0.0,
         1.0,
         () -> this.page.is(SpeedMine.Page.Render)
      )
   );
   private final ColorSetting startColor = this.add(new ColorSetting("StartFill", new Color(255, 255, 255, 100), () -> this.page.is(SpeedMine.Page.Render)));
   private final ColorSetting startOutlineColor = this.add(new ColorSetting("StartOutline", new Color(255, 255, 255, 100), () -> this.page.is(SpeedMine.Page.Render)));
   private final ColorSetting endColor = this.add(new ColorSetting("EndFill", new Color(255, 255, 255, 100), () -> this.page.is(SpeedMine.Page.Render)));
   private final ColorSetting endOutlineColor = this.add(new ColorSetting("EndOutline", new Color(255, 255, 255, 100), () -> this.page.is(SpeedMine.Page.Render)));
   private final BooleanSetting text = this.add(new BooleanSetting("Text", true, () -> this.page.is(SpeedMine.Page.Render)));
   private final BooleanSetting font = this.add(new BooleanSetting("Font", true, () -> this.page.is(SpeedMine.Page.Render) && this.text.getValue()));
   private final SliderSetting textScale = this.add(
      new SliderSetting(
         "TextScale",
         1.0,
         0.1,
         5.0,
         0.1,
         () -> this.page.is(SpeedMine.Page.Render) && this.text.getValue()
      )
   );
   private final BooleanSetting box = this.add(new BooleanSetting("Box", true, () -> this.page.is(SpeedMine.Page.Render)));
   private final BooleanSetting outline = this.add(new BooleanSetting("Outline", true, () -> this.page.is(SpeedMine.Page.Render)));
   private final Timer breakTimer = new Timer();
   private final Timer sync = new Timer();
   private final Timer secondBreakTimer = new Timer();
   private final Timer stopDelayTimer = new Timer();
   private final Timer placeDelayTimer = new Timer();
   private final Timer startDelayTimer = new Timer();
   int lastSlot = -1;
   Vec3 directionVec = null;
   Runnable switchBack;
   Runnable secondSwitchBack;
   BlockPos breakPos;
   Direction breakSide;
   Direction secondSide;
   boolean startPacket = false;
   int breakNumber = 0;
   double breakFinalTime;
   double secondFinalTime;
   boolean sendGroundPacket = false;
   boolean swapped = false;
   public boolean secondSent = false;
   public boolean secondStartSent = false;
   public boolean pendingDoubleRotateAfterMain = false;
   public long lastSecondRotateTime = 0L;
   public long lastEndBreakTime = 0L;
   int mainSlot = 0;
   int currentPriority = -1;
   private boolean manualTarget = false;

   public SpeedMine() {
      super("SpeedMine", Module.Category.Player);
      this.setChinese("快速挖掘");
      INSTANCE = this;
      MineHold.install(this);
   }

   public static BlockPos getBreakPos() {
      return INSTANCE.isOn() ? INSTANCE.breakPos : null;
   }

   public static boolean isPacketMiningActive() {
      if (INSTANCE != null && !INSTANCE.isOff() && mc.player != null && mc.level != null) {
         boolean mainActive = INSTANCE.breakPos != null && !INSTANCE.isAir(INSTANCE.breakPos);
         boolean secondActive = secondPos != null && !INSTANCE.isAir(secondPos);
         return mainActive || secondActive;
      } else {
         return false;
      }
   }

   public static int getPacketMiningToolSlot() {
      if (!isPacketMiningActive()) {
         return -1;
      }

      BlockPos activePos = INSTANCE.breakPos != null && !INSTANCE.isAir(INSTANCE.breakPos) ? INSTANCE.breakPos : secondPos;
      if (activePos == null) {
         return -1;
      }

      int slot = INSTANCE.getTool(activePos);
      return slot >= 0 && slot < 9 ? slot : INSTANCE.findHotbarToolSlot(activePos);
   }

   public static int getPendingMiningToolSlot(BlockPos pos) {
      if (INSTANCE != null && !INSTANCE.isOff() && mc.player != null && mc.level != null && pos != null) {
         int slot = INSTANCE.getTool(pos);
         return slot >= 0 && slot < 9 ? slot : INSTANCE.findHotbarToolSlot(pos);
      } else {
         return -1;
      }
   }

   public void cancelAutomatedMining() {
      MainHandPacketGuard.run(this::abortMining);
   }

   private void abortMining() {
      if (!nullCheck() && !this.manualTarget) {
         BlockPos main = this.breakPos;
         BlockPos secondary = secondPos;
         boolean abortMain = main != null && this.startPacket;
         boolean abortSecondary = secondary != null && this.secondStartSent && !secondary.equals(main);
         Direction mainAbortSide = abortMain ? this.resolveFacing(main, this.breakSide) : null;
         Direction secondaryAbortSide = abortSecondary ? this.resolveFacing(secondary, this.secondSide) : null;
         if (this.switchBack != null) {
            this.switchBack.run();
         }

         setSecondPos(null);
         if (this.secondSwitchBack != null) {
            this.secondSwitchBack.run();
         }

         if (this.swapped) {
            if (this.silent.getValue()) {
               mc.player.connection.send(new ServerboundSetCarriedItemPacket(this.mainSlot));
            } else {
               InventoryUtil.switchToSlot(this.mainSlot);
            }
         }

         if (abortMain && mainAbortSide != null) {
            mc.getConnection().send(new ServerboundPlayerActionPacket(Action.ABORT_DESTROY_BLOCK, main, mainAbortSide));
         }

         if (abortSecondary && secondaryAbortSide != null) {
            mc.getConnection().send(new ServerboundPlayerActionPacket(Action.ABORT_DESTROY_BLOCK, secondary, secondaryAbortSide));
         }

         this.startPacket = false;
         ghost = false;
         complete = false;
         progress = 0.0;
         this.breakNumber = 0;
         this.breakPos = null;
         this.breakSide = null;
         this.secondSide = null;
         this.secondSent = false;
         this.secondStartSent = false;
         this.pendingDoubleRotateAfterMain = false;
         this.switchBack = null;
         this.secondSwitchBack = null;
         this.swapped = false;
         this.directionVec = null;
         this.currentPriority = -1;
      }
   }

   public static double getBreakTime(BlockPos pos) {
      int slot = INSTANCE.getTool(pos);
      if (slot == -1) {
         slot = mc.player.getInventory().getSelectedSlot();
      }

      return INSTANCE.getBreakTime(pos, slot);
   }

   public static void setSecondPos(BlockPos pos) {
      secondPos = pos;
      if (INSTANCE != null) {
         INSTANCE.secondStartSent = false;
         INSTANCE.secondSent = false;
         INSTANCE.secondBreakTimer.reset();
         INSTANCE.secondSide = pos != null && pos.equals(INSTANCE.breakPos) ? INSTANCE.breakSide : null;
      }
   }

   public static boolean unbreakable(BlockPos blockPos) {
      Block block = mc.level.getBlockState(blockPos).getBlock();
      return !(block instanceof AirBlock)
         && (block.defaultDestroyTime() == -1.0F || block.defaultDestroyTime() == 100.0F);
   }

   @Override
   public String getInfo() {
      return progress >= 1.0 ? "Done" : this.format2.format(progress * 100.0) + "%";
   }

   @EventListener
   public void onRotate(RotationEvent event) {
      boolean anyEndRotate = this.endRotate.getValue() || this.doubleBreak.getValue() && this.doubleEndRotate.getValue();
      if ((this.rotate.getValue() || anyEndRotate || this.doubleStartRotate.getValue())
         && this.shouldYawStep()
         && this.directionVec != null
         && !this.sync.passedMs(this.syncTime.getValue())) {
         if (this.shouldBoostRotationPriority()) {
            event.setTarget(this.directionVec, this.steps.getValueFloat(), 3.4028235e+38F);
         } else {
            float rotationPriority = this.priority.getValueFloat();
            if (anyEndRotate && this.currentPriority == 2) {
               rotationPriority = Math.nextUp(rotationPriority);
            }

            event.setTarget(this.directionVec, this.steps.getValueFloat(), rotationPriority);
         }
      }
   }

   @Override
   public void onLogin() {
      MineHold.reset(this);
      this.startPacket = false;
      ghost = false;
      complete = false;
      this.breakPos = null;
      this.breakSide = null;
      this.manualTarget = false;
      secondPos = null;
      this.secondSide = null;
      this.secondSent = false;
      this.secondStartSent = false;
      this.pendingDoubleRotateAfterMain = false;
   }

   @Override
   public void onDisable() {
      MineHold.reset(this);
      this.startPacket = false;
      ghost = false;
      complete = false;
      this.breakPos = null;
      this.breakSide = null;
      this.manualTarget = false;
      this.secondSide = null;
      this.secondSent = false;
      this.secondStartSent = false;
      this.pendingDoubleRotateAfterMain = false;
   }

   private void updateDoubleBreakAutoSwitch() {
      if (!MineHold.second(this)) {
         if (this.autoSwitch.getValue() && this.doubleBreak.getValue()) {
            if (this.isMainEndDue()) {
               return;
            }

            if (this.breakPos != null && !this.startPacket && !this.pendingDoubleRotateAfterMain) {
               return;
            }

            if (secondPos != null && secondPos.equals(this.breakPos)) {
               return;
            }

            if (this.swapped && secondPos != null && this.isAir(secondPos)) {
               if (this.silent.getValue()) {
                  mc.player.connection.send(new ServerboundSetCarriedItemPacket(this.mainSlot));
               } else {
                  InventoryUtil.switchToSlot(this.mainSlot);
               }

               this.swapped = false;
               return;
            }

            int index = -1;
            if (secondPos != null && !this.isAir(secondPos)) {
               float CurrentFastest = 1.0F;

               for (int i = 0; i < 9; i++) {
                  ItemStack stack = mc.player.getInventory().getItem(i);
                  if (stack != ItemStack.EMPTY) {
                     float digSpeed = EnchantmentHelper.getItemEnchantmentLevel(
                        (Holder)mc.level.registryAccess().lookupOrThrow(Enchantments.EFFICIENCY.registryKey()).get(Enchantments.EFFICIENCY).get(), stack
                     );
                     float destroySpeed = stack.getDestroySpeed(mc.level.getBlockState(secondPos));
                     if (digSpeed + destroySpeed > CurrentFastest) {
                        CurrentFastest = digSpeed + destroySpeed;
                        index = i;
                     }
                  }
               }
            }

            if (index != -1
               && !mc.options.keyUse.isDown()
               && !mc.options.keyAttack.isDown()
               && !mc.player.isUsingItem()
               && HoleKick.canFinishMining(secondPos)
               && !this.secondSent
               && this.secondStartSent
               && this.secondBreakTimer.passedMs(this.getBreakTime(secondPos, index, this.start.getValue()))) {
               if (System.currentTimeMillis() - this.lastEndBreakTime < this.doubleBreakDelay.getValue()) {
                  return;
               }

               Direction secondFacing = this.resolveSecondSide();
               Vec3 secondEndVec = secondPos.getCenter().relative(secondFacing, 0.5);
               boolean secondEndAllowed = true;
               boolean anyEndRotate = this.endRotate.getValue() || this.doubleBreak.getValue() && this.doubleEndRotate.getValue();
               if (anyEndRotate && this.shouldYawStep()) {
                  secondEndAllowed = this.faceVector(secondEndVec, 2) && this.isRotationWithinFov(secondEndVec);
                  if (!secondEndAllowed) {
                     this.lastSecondRotateTime = System.currentTimeMillis();
                  }

                  if (Boolean.getBoolean("flower.speedmine.debug")) {
                     this.sendDebugEvent(
                        "B",
                        "SpeedMine.autoSwitch:326",
                        "double-end-gate",
                        "{\"secondPos\":\""
                           + this.formatPos(secondPos)
                           + "\",\"secondSent\":"
                           + this.secondSent
                           + ",\"secondStartSent\":"
                           + this.secondStartSent
                           + ",\"swapped\":"
                           + this.swapped
                           + ",\"currentPriority\":"
                           + this.currentPriority
                           + ",\"directionVec\":\""
                           + this.formatVec(this.directionVec)
                           + "\",\"targetVec\":\""
                           + this.formatVec(secondEndVec)
                           + "\",\"allowed\":"
                           + secondEndAllowed
                           + "}"
                     );
                  }

                  if (!secondEndAllowed && !this.pendingDoubleRotateAfterMain) {
                     return;
                  }
               }

               if (index != mc.player.getInventory().getSelectedSlot()) {
                  this.mainSlot = mc.player.getInventory().getSelectedSlot();
                  if (this.silent.getValue()) {
                     mc.player.connection.send(new ServerboundSetCarriedItemPacket(index));
                  } else {
                     InventoryUtil.switchToSlot(index);
                  }

                  this.swapped = true;
               }

               BlockPos pendingSecondPos = secondPos;
               this.secondSwitchBack = () -> {
                  if (pendingSecondPos != null && secondPos != null && pendingSecondPos.equals(secondPos)) {
                     Direction retryFacing = this.resolveFacing(pendingSecondPos, this.secondSide);
                     if (retryFacing == null) {
                        if (this.swapped) {
                           if (this.silent.getValue()) {
                              mc.player.connection.send(new ServerboundSetCarriedItemPacket(this.mainSlot));
                           } else {
                              InventoryUtil.switchToSlot(this.mainSlot);
                           }

                           this.swapped = false;
                        }

                        this.pendingDoubleRotateAfterMain = false;
                        this.secondSwitchBack = null;
                     } else {
                        this.secondSide = retryFacing;
                        Vec3 secondRetryVec = pendingSecondPos.getCenter().relative(retryFacing, 0.5);
                        boolean secondRetryAllowed = true;
                        if (anyEndRotate) {
                           secondRetryAllowed = this.faceVector(secondRetryVec, 2) && (!this.shouldYawStep() || this.isRotationWithinFov(secondRetryVec));
                        }

                        if (HoleKick.canFinishMining(pendingSecondPos)) {
                           if (anyEndRotate && !secondRetryAllowed) {
                              this.lastSecondRotateTime = System.currentTimeMillis();
                              if (Boolean.getBoolean("flower.speedmine.debug")) {
                                 this.sendDebugEvent(
                                    "C",
                                    "SpeedMine.secondSwitchBack:359",
                                    "double-end-retry-blocked",
                                    "{\"secondPos\":\""
                                       + this.formatPos(secondPos)
                                       + "\",\"swapped\":"
                                       + this.swapped
                                       + ",\"currentPriority\":"
                                       + this.currentPriority
                                       + ",\"directionVec\":\""
                                       + this.formatVec(this.directionVec)
                                       + "\",\"targetVec\":\""
                                       + this.formatVec(secondRetryVec)
                                       + "\",\"pendingAfterMain\":"
                                       + this.pendingDoubleRotateAfterMain
                                       + "}"
                                 );
                              }
                           } else {
                              if (anyEndRotate) {
                                 FlowerClient.ROTATION.snapAt(secondRetryVec);
                              }

                              sendSequencedPacket(id -> new ServerboundPlayerActionPacket(Action.STOP_DESTROY_BLOCK, pendingSecondPos, retryFacing, id));
                              this.lastEndBreakTime = System.currentTimeMillis();
                              if (this.endSwing.getValue()) {
                                 EntityUtil.swingHand(InteractionHand.MAIN_HAND, this.swingMode.getValue());
                              }

                              if (this.swapped) {
                                 if (this.silent.getValue()) {
                                    mc.player.connection.send(new ServerboundSetCarriedItemPacket(this.mainSlot));
                                 } else {
                                    InventoryUtil.switchToSlot(this.mainSlot);
                                 }

                                 this.swapped = false;
                              }

                              if (anyEndRotate && !this.shouldYawStep()) {
                                 FlowerClient.ROTATION.snapBack();
                              }

                              this.pendingDoubleRotateAfterMain = false;
                              this.secondSent = true;
                              if (Boolean.getBoolean("flower.speedmine.debug")) {
                                 this.sendDebugEvent(
                                    "D",
                                    "SpeedMine.secondSwitchBack:393",
                                    "double-end-stop-sent",
                                    "{\"secondPos\":\""
                                       + this.formatPos(secondPos)
                                       + "\",\"mainSlot\":"
                                       + this.mainSlot
                                       + ",\"swapped\":"
                                       + this.swapped
                                       + ",\"directionVec\":\""
                                       + this.formatVec(this.directionVec)
                                       + "\",\"targetVec\":\""
                                       + this.formatVec(secondRetryVec)
                                       + "\"}"
                                 );
                              }

                              if (anyEndRotate) {
                                 this.currentPriority = -1;
                              }

                              this.secondSwitchBack = null;
                           }
                        }
                     }
                  } else {
                     if (this.swapped) {
                        if (this.silent.getValue()) {
                           mc.player.connection.send(new ServerboundSetCarriedItemPacket(this.mainSlot));
                        } else {
                           InventoryUtil.switchToSlot(this.mainSlot);
                        }

                        this.swapped = false;
                     }

                     this.pendingDoubleRotateAfterMain = false;
                     this.secondSwitchBack = null;
                  }
               };
               if (!this.noGhostHand.getValue()) {
                  this.secondSwitchBack.run();
               }
            } else if (this.swapped && (index == -1 || this.isAir(secondPos))) {
               if (this.silent.getValue()) {
                  mc.player.connection.send(new ServerboundSetCarriedItemPacket(this.mainSlot));
               } else {
                  InventoryUtil.switchToSlot(this.mainSlot);
               }

               this.swapped = false;
            }
         }
      }
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      boolean pre = event.isPre();
      MainHandPacketGuard.run(() -> this.tickMining(pre));
   }

   private void tickMining(boolean pre) {
      if (pre) {
         this.currentPriority = -1;
      }

      if (mc.level != null && mc.player != null) {
         if (Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE == null || !Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.shouldPauseCombat()) {
            MineHold.tick(this);
            if (!nullCheck()) {
               if (this.noWeb.getValue() && this.isCobweb(this.breakPos)) {
                  if (this.breakPos != null && this.breakPos.equals(secondPos)) {
                     setSecondPos(null);
                  }

                  this.startPacket = false;
                  ghost = false;
                  complete = false;
                  this.breakNumber = 0;
                  this.breakPos = null;
                  this.breakSide = null;
                  progress = 0.0;
                  return;
               }

               if (this.noWeb.getValue() && this.isCobweb(secondPos)) {
                  setSecondPos(null);
               }

               if (this.breakPos != null && mc.level.isEmptyBlock(this.breakPos)) {
                  complete = true;
               }

               if (secondPos != null) {
                  int secondSlot = this.getTool(secondPos);
                  if (secondSlot == -1) {
                     secondSlot = mc.player.getInventory().getSelectedSlot();
                  }

                  this.secondFinalTime = this.getBreakTime(secondPos, secondSlot, 1.0);
                  if (!this.isAir(secondPos) && !unbreakable(secondPos)) {
                     double time = this.getBreakTime(secondPos, mc.player.getInventory().getSelectedSlot(), 1.0);
                     if (this.secondBreakTimer.passedMs(time * this.timeOut.getValue()) && System.currentTimeMillis() - this.lastSecondRotateTime > 500L) {
                        if (Boolean.getBoolean("flower.speedmine.debug")) {
                           this.sendDebugEvent(
                              "E",
                              "SpeedMine.onTick:440",
                              "second-pos-timeout-reset",
                              "{\"secondPos\":\""
                                 + this.formatPos(secondPos)
                                 + "\",\"secondStartSent\":"
                                 + this.secondStartSent
                                 + ",\"secondSent\":"
                                 + this.secondSent
                                 + ",\"pendingAfterMain\":"
                                 + this.pendingDoubleRotateAfterMain
                                 + "}"
                           );
                        }

                        setSecondPos(null);
                        this.pendingDoubleRotateAfterMain = false;
                     }
                  } else {
                     if (Boolean.getBoolean("flower.speedmine.debug")) {
                        this.sendDebugEvent(
                           "E",
                           "SpeedMine.onTick:452",
                           "second-pos-invalid-reset",
                           "{\"secondPos\":\""
                              + this.formatPos(secondPos)
                              + "\",\"isAir\":"
                              + this.isAir(secondPos)
                              + ",\"unbreakable\":"
                              + unbreakable(secondPos)
                              + ",\"secondStartSent\":"
                              + this.secondStartSent
                              + ",\"secondSent\":"
                              + this.secondSent
                              + "}"
                        );
                     }

                     setSecondPos(null);
                     this.pendingDoubleRotateAfterMain = false;
                  }

                  if (this.isSecondEndRotateDue()) {
                     int rotatePriority = this.getSecondBreakRemainingMs() < this.getMainBreakRemainingMs() ? 2 : 1;
                     Vec3 secondEndVec = secondPos.getCenter().relative(this.resolveSecondSide(), 0.5);
                     if (!this.faceVector(secondEndVec, rotatePriority) || !this.isRotationWithinFov(secondEndVec)) {
                        this.lastSecondRotateTime = System.currentTimeMillis();
                     }
                  }
               }

               if (secondPos != null && !this.secondStartSent) {
                  boolean canStart = true;
                  Direction secondFacing = this.resolveSecondSide();
                  if (this.doubleStartRotate.getValue() && this.shouldYawStep()) {
                     canStart = this.faceVector(secondPos.getCenter().relative(secondFacing, 0.5), 0);
                     if (!canStart) {
                        this.lastSecondRotateTime = System.currentTimeMillis();
                     }
                  }

                  if (Boolean.getBoolean("flower.speedmine.debug")) {
                     this.sendDebugEvent(
                        "A",
                        "SpeedMine.onTick:468",
                        "double-start-check",
                        "{\"secondPos\":\""
                           + this.formatPos(secondPos)
                           + "\",\"breakPos\":\""
                           + this.formatPos(this.breakPos)
                           + "\",\"secondStartSent\":"
                           + this.secondStartSent
                           + ",\"secondSent\":"
                           + this.secondSent
                           + ",\"currentPriority\":"
                           + this.currentPriority
                           + ",\"directionVec\":\""
                           + this.formatVec(this.directionVec)
                           + "\",\"canStart\":"
                           + canStart
                           + ",\"doubleStartRotate\":"
                           + this.doubleStartRotate.getValue()
                           + ",\"yawStep\":"
                           + this.shouldYawStep()
                           + "}"
                     );
                  }

                  if (canStart) {
                     this.secondBreakTimer.reset();
                     if (!secondPos.equals(this.breakPos)) {
                        CrystalBot.prepareMiningHand(secondPos);
                        sendSequencedPacket(id -> new ServerboundPlayerActionPacket(Action.START_DESTROY_BLOCK, secondPos, secondFacing, id));
                     }

                     this.secondStartSent = true;
                     if (this.doubleStartRotate.getValue() && !this.shouldYawStep()) {
                        FlowerClient.ROTATION.snapBack();
                     }
                  }
               }

               if (this.switchBack != null && pre) {
                  this.switchBack.run();
               }

               if (this.secondSwitchBack != null && pre) {
                  this.secondSwitchBack.run();
               }

               if ((!this.timing.is(Timing.Pre) || pre) && (!this.timing.is(Timing.Post) || !pre)) {
                  if (mc.player.isDeadOrDying()) {
                     setSecondPos(null);
                  }

                  this.updateDoubleBreakAutoSwitch();
                  if (mc.player.isCreative()) {
                     this.startPacket = false;
                     ghost = false;
                     complete = false;
                     this.breakNumber = 0;
                     this.breakPos = null;
                     this.breakSide = null;
                     progress = 0.0;
                  } else if (this.breakPos == null) {
                     this.breakNumber = 0;
                     this.startPacket = false;
                     ghost = false;
                     complete = false;
                     this.breakSide = null;
                     progress = 0.0;
                  } else {
                     int slot = this.getTool(this.breakPos);
                     if (slot == -1) {
                        slot = mc.player.getInventory().getSelectedSlot();
                     }

                     this.breakFinalTime = this.getBreakTime(this.breakPos, slot);
                     progress = this.breakTimer.getMs() / this.breakFinalTime;
                     if (this.isAir(this.breakPos)) {
                        this.breakNumber = 0;
                     }

                     boolean anyEndRotate = this.endRotate.getValue() || this.doubleBreak.getValue() && this.doubleEndRotate.getValue();
                     int rotatePriority = this.getMainBreakRemainingMs() <= this.getSecondBreakRemainingMs() ? 2 : 1;
                     if (this.isMainEndRotateDue(anyEndRotate)) {
                        this.faceVector(this.breakPos.getCenter().relative(this.resolveBreakSide(), 0.5), rotatePriority);
                     }

                     if ((
                           !(this.breakNumber > this.maxBreak.getValue() - 1.0)
                              || !(this.maxBreak.getValue() > 0.0)
                              || complete
                        )
                        && (this.wait.getValue() || !this.isAir(this.breakPos) || this.instant.getValue())) {
                        if (unbreakable(this.breakPos)) {
                           if (this.unbreakableCancel.getValue()) {
                              this.breakPos = null;
                              this.breakSide = null;
                              this.startPacket = false;
                              ghost = false;
                              complete = false;
                           }

                           this.breakNumber = 0;
                        } else if (Mth.sqrt((float)mc.player.getEyePosition().distanceToSqr(this.breakPos.getCenter())) > this.range.getValue()) {
                           if (this.farCancel.getValue()) {
                              this.startPacket = false;
                              ghost = false;
                              complete = false;
                              this.breakNumber = 0;
                              this.breakPos = null;
                              this.breakSide = null;
                           }
                        } else if ((
                              !this.usingPause.getValue() || !mc.player.isUsingItem() || this.allowOffhand.getValue() && mc.player.getUsedItemHand() != InteractionHand.MAIN_HAND
                           )
                           && !this.pause.isPressed()
                           && (!Blink.INSTANCE.isOn() || !Blink.INSTANCE.pauseModule.getValue())
                           && (!this.breakPos.equals(AutoAnchor.INSTANCE.currentPos) || !(BlockUtil.getBlock(getBreakPos()) instanceof RespawnAnchorBlock))
                           && (this.hotBar.getValue() || EntityUtil.inInventory())) {
                           if (this.isAir(this.breakPos)) {
                              if (this.shouldCrystal()) {
                                 for (Direction facing : Direction.values()) {
                                    CombatUtil.attackCrystal(this.breakPos.relative(facing), this.placeRotate.getValue(), true);
                                 }
                              }

                              if (this.placeDelayTimer.passedMs(this.placeDelay.getValue()) && BlockUtil.canPlace(this.breakPos) && mc.screen == null) {
                                 if (this.enderChest.isPressed()) {
                                    int eChest = this.findBlock(Blocks.ENDER_CHEST);
                                    if (eChest != -1) {
                                       int oldSlot = mc.player.getInventory().getSelectedSlot();
                                       this.doSwap(eChest, eChest);
                                       BlockUtil.placeBlock(this.breakPos, this.placeRotate.getValue(), true);
                                       this.doSwap(oldSlot, eChest);
                                       this.placeDelayTimer.reset();
                                    }
                                 } else if (this.obsidian.isPressed()) {
                                    int obsidian = this.findBlock(Blocks.OBSIDIAN);
                                    if (obsidian != -1) {
                                       boolean hasCrystal = false;
                                       if (this.shouldCrystal()) {
                                          for (Entity entity : BlockUtil.getEntities(new AABB(this.breakPos.above()))) {
                                             if (entity instanceof EndCrystal) {
                                                hasCrystal = true;
                                                break;
                                             }
                                          }
                                       }

                                       if (!hasCrystal || this.spamPlace.getValue()) {
                                          int oldSlot = mc.player.getInventory().getSelectedSlot();
                                          this.doSwap(obsidian, obsidian);
                                          BlockUtil.placeBlock(this.breakPos, this.placeRotate.getValue(), true);
                                          this.doSwap(oldSlot, obsidian);
                                          this.placeDelayTimer.reset();
                                       }
                                    }
                                 }
                              }

                              this.breakNumber = 0;
                           } else if (this.canPlaceCrystal(this.breakPos.above()) && this.shouldCrystal()) {
                              if (this.placeDelayTimer.passedMs(this.placeDelay.getValue())) {
                                 if (this.checkDamage.getValue()) {
                                    if (this.breakTimer.getMs() / this.breakFinalTime >= this.crystalDamage.getValue() && !this.placeCrystal()) {
                                       return;
                                    }
                                 } else if (!this.placeCrystal()) {
                                    return;
                                 }
                              } else if (this.startPacket) {
                                 return;
                              }
                           }

                           if (this.shouldCrystal() && this.waitPlace.getValue()) {
                              for (Direction i : Direction.values()) {
                                 if (this.breakPos.relative(i).equals(CrystalBot.INSTANCE.crystalPos)) {
                                    if (CrystalBot.INSTANCE.canPlaceCrystal(this.breakPos)) {
                                       return;
                                    }
                                    break;
                                 }
                              }
                           }

                           if (this.stopDelayTimer.passed((long)this.stopDelay.getValue())) {
                              if (System.currentTimeMillis() - this.lastEndBreakTime < this.doubleBreakDelay.getValue()) {
                                 return;
                              }

                              if (this.startPacket) {
                                 if (this.isAir(this.breakPos)) {
                                    return;
                                 }

                                 if (this.onlyGround.getValue() && !mc.player.onGround()) {
                                    return;
                                 }

                                 if (HoleKick.canFinishMining(this.breakPos) && this.breakTimer.passed((long)this.breakFinalTime)) {
                                    Direction endFacing = this.resolveBreakSide();
                                    if (anyEndRotate
                                       && this.shouldYawStep()
                                       && (
                                          !this.faceVector(
                                                this.breakPos.getCenter().relative(endFacing, 0.5), rotatePriority
                                             )
                                             || !this.isRotationWithinFov(this.breakPos.getCenter().relative(endFacing, 0.5))
                                       )) {
                                       return;
                                    }

                                    int old = mc.player.getInventory().getSelectedSlot();
                                    boolean shouldSwitch;
                                    if (this.hotBar.getValue()) {
                                       shouldSwitch = slot != old;
                                    } else {
                                       if (slot < 9) {
                                          slot += 36;
                                       }

                                       shouldSwitch = old + 36 != slot;
                                    }

                                    if (shouldSwitch) {
                                       if (this.hotBar.getValue()) {
                                          InventoryUtil.switchToSlot(slot);
                                       } else {
                                          mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, slot, old, ContainerInput.SWAP, mc.player);
                                       }
                                    }

                                    int finalSlot = slot;
                                    this.switchBack = () -> {
                                       if (!anyEndRotate
                                          || this.faceVector(
                                                this.breakPos.getCenter().relative(endFacing, 0.5), rotatePriority
                                             )
                                             && this.isRotationWithinFov(this.breakPos.getCenter().relative(endFacing, 0.5))) {
                                          if (anyEndRotate) {
                                             FlowerClient.ROTATION
                                                .snapAt(this.breakPos.getCenter().relative(endFacing, 0.5));
                                          }

                                          sendSequencedPacket(id -> new ServerboundPlayerActionPacket(Action.STOP_DESTROY_BLOCK, this.breakPos, endFacing, id));
                                          this.lastEndBreakTime = System.currentTimeMillis();
                                          if (this.endSwing.getValue()) {
                                             EntityUtil.swingHand(InteractionHand.MAIN_HAND, this.swingMode.getValue());
                                          }

                                          if (shouldSwitch) {
                                             if (this.hotBar.getValue()) {
                                                InventoryUtil.switchToSlot(old);
                                             } else {
                                                mc.gameMode
                                                   .handleContainerInput(mc.player.containerMenu.containerId, finalSlot, old, ContainerInput.SWAP, mc.player);
                                                EntityUtil.syncInventory();
                                             }
                                          }

                                          this.breakNumber++;
                                          this.stopDelayTimer.reset();
                                          this.startDelayTimer.reset();
                                          if (this.afterBreak.getValue() && this.shouldCrystal()) {
                                             for (Direction facing : Direction.values()) {
                                                CombatUtil.attackCrystal(this.breakPos.relative(facing), this.placeRotate.getValue(), true);
                                             }
                                          }

                                          if (this.setAir.getValue()) {
                                             mc.level.setBlockAndUpdate(this.breakPos, Blocks.AIR.defaultBlockState());
                                          }

                                          if (anyEndRotate && !this.shouldYawStep()) {
                                             FlowerClient.ROTATION.snapBack();
                                          }

                                          this.pendingDoubleRotateAfterMain = this.doubleBreak.getValue()
                                             && anyEndRotate
                                             && secondPos != null
                                             && !secondPos.equals(this.breakPos)
                                             && !this.isAir(secondPos)
                                             && !this.secondSent;
                                          if (this.pendingDoubleRotateAfterMain) {
                                             this.currentPriority = -1;
                                          }

                                          ghost = true;
                                          this.switchBack = null;
                                       } else if (shouldSwitch) {
                                          if (this.hotBar.getValue()) {
                                             InventoryUtil.switchToSlot(old);
                                          } else {
                                             mc.gameMode
                                                .handleContainerInput(mc.player.containerMenu.containerId, finalSlot, old, ContainerInput.SWAP, mc.player);
                                             EntityUtil.syncInventory();
                                          }
                                       }
                                    };
                                    if (!this.noGhostHand.getValue()) {
                                       this.switchBack.run();
                                    }
                                 }
                              } else {
                                 if (!this.startDelayTimer.passed(this.startDelay.getValueInt())) {
                                    return;
                                 }

                                 if (!this.mineAir.getValue() && this.isAir(this.breakPos)) {
                                    return;
                                 }

                                 Direction side = BlockUtil.getClickSide(this.breakPos);
                                 this.breakSide = side;
                                 if (this.rotate.getValue()) {
                                    Vec3i vec3i = side.getUnitVec3i();
                                    if (!this.faceVector(
                                       this.breakPos
                                          .getCenter()
                                          .add(
                                             new Vec3(
                                                vec3i.getX() * 0.5,
                                                vec3i.getY() * 0.5,
                                                vec3i.getZ() * 0.5
                                             )
                                          ),
                                       0
                                    )) {
                                       return;
                                    }
                                 }

                                 this.breakTimer.reset();
                                 this.fade.reset();
                                 if (this.swing.getValue()) {
                                    EntityUtil.swingHand(InteractionHand.MAIN_HAND, this.swingMode.getValue());
                                 }

                                 if (this.doubleBreak.getValue()) {
                                    if (secondPos == null || this.isAir(secondPos)) {
                                       double breakTime = this.getBreakTime(this.breakPos, slot, 1.0);
                                       this.fade2.reset();
                                       this.fade2.setLength((long)breakTime);
                                       setSecondPos(this.breakPos);
                                    }

                                    this.doDoubleBreak(side);
                                 }

                                 CrystalBot.prepareMiningHand(this.breakPos);
                                 sendSequencedPacket(id -> new ServerboundPlayerActionPacket(Action.START_DESTROY_BLOCK, this.breakPos, side, id));
                                 if (this.rotate.getValue() && !this.shouldYawStep()) {
                                    FlowerClient.ROTATION.snapBack();
                                 }

                                 this.startDelayTimer.reset();
                              }
                           }
                        }
                     } else {
                        if (this.breakPos.equals(secondPos)) {
                           setSecondPos(null);
                        }

                        this.startPacket = false;
                        ghost = false;
                        complete = false;
                        this.breakNumber = 0;
                        this.breakPos = null;
                        this.breakSide = null;
                     }
                  }
               }
            }
         }
      }
   }

   private void notifyPlayerWillDestroy(BlockPos breakPos) {
      mc.level.getBlockState(breakPos).getBlock().playerWillDestroy(mc.level, breakPos, mc.level.getBlockState(breakPos), mc.player);
   }

   private boolean isMainEndDue() {
      boolean anyEndRotate = this.endRotate.getValue() || this.doubleBreak.getValue() && this.doubleEndRotate.getValue();
      if (!anyEndRotate || !this.shouldYawStep() || this.breakPos == null || !this.startPacket || this.isAir(this.breakPos)) {
         return false;
      } else if (this.switchBack == null) {
         return false;
      } else {
         return !this.stopDelayTimer.passed((long)this.stopDelay.getValue()) || !this.breakTimer.passed((long)this.breakFinalTime) ? false : !this.onlyGround.getValue() || mc.player.onGround();
      }
   }

   private void sendDebugEvent(String hypothesisId, String location, String msg, String dataJson) {
      if (Boolean.getBoolean("flower.speedmine.debug")) {
         CompletableFuture.runAsync(
            () -> {
               try {
                  String url = "http://127.0.0.1:7777/event";
                  String sessionId = "double-end-rotate";
                  Path envPath = Paths.get(".dbg", "double-end-rotate.env");
                  if (Files.exists(envPath)) {
                     for (String line : Files.readAllLines(envPath)) {
                        if (line.startsWith("DEBUG_SERVER_URL=")) {
                           url = line.substring("DEBUG_SERVER_URL=".length());
                        } else if (line.startsWith("DEBUG_SESSION_ID=")) {
                           sessionId = line.substring("DEBUG_SESSION_ID=".length());
                        }
                     }
                  }

                  String body = "{\"sessionId\":\""
                     + sessionId
                     + "\",\"runId\":\"pre-fix\",\"hypothesisId\":\""
                     + hypothesisId
                     + "\",\"location\":\""
                     + location
                     + "\",\"msg\":\"[DEBUG] "
                     + msg
                     + "\",\"data\":"
                     + dataJson
                     + "}";
                  HttpClient.newHttpClient()
                     .send(
                        HttpRequest.newBuilder(URI.create(url)).header("Content-Type", "application/json").POST(BodyPublishers.ofString(body)).build(),
                        BodyHandlers.discarding()
                     );
               } catch (Exception error) {
               }
            }
         );
      }
   }

   private String formatPos(BlockPos pos) {
      return pos == null ? "null" : pos.toShortString();
   }

   private String formatVec(Vec3 vec) {
      return vec == null ? "null" : String.format(Locale.ROOT, "%.3f,%.3f,%.3f", vec.x, vec.y, vec.z);
   }

   void doDoubleBreak(Direction side) {
      CrystalBot.prepareMiningHand(this.breakPos);
      sendSequencedPacket(id -> new ServerboundPlayerActionPacket(Action.START_DESTROY_BLOCK, this.breakPos, side, id));
      if (HoleKick.canFinishMining(this.breakPos)) {
         sendSequencedPacket(id -> new ServerboundPlayerActionPacket(Action.STOP_DESTROY_BLOCK, this.breakPos, side, id));
      }
   }

   boolean placeCrystal() {
      int crystal = this.findCrystal();
      if (crystal != -1) {
         int oldSlot = mc.player.getInventory().getSelectedSlot();
         this.doSwap(crystal, crystal);
         BlockUtil.placeCrystal(this.breakPos.above(), this.placeRotate.getValue());
         this.doSwap(oldSlot, crystal);
         this.placeDelayTimer.reset();
         return !this.waitPlace.getValue();
      } else {
         return true;
      }
   }

   @EventListener
   public void onAttackBlock(ClickBlockEvent event) {
      if (!nullCheck() && !mc.player.isCreative()) {
         event.cancel();
         BlockPos pos = event.getPos().immutable();
         MainHandPacketGuard.run(() -> this.handleAttackBlock(pos));
      }
   }

   private void handleAttackBlock(BlockPos pos) {
      if (!nullCheck() && !mc.player.isCreative()) {
         if (this.noWeb.getValue() && this.isCobweb(pos)) {
            return;
         }

         if (!pos.equals(this.breakPos)
            && !unbreakable(pos)
            && (this.breakPos == null || !this.preferWeb.getValue() || BlockUtil.getBlock(this.breakPos) != Blocks.COBWEB)
            && (this.breakPos == null || !this.preferHead.getValue() || !mc.player.isVisuallyCrawling() || !EntityUtil.getPlayerPos(true).above().equals(this.breakPos))
            && BlockUtil.getClickSide(pos) != null
            && !(Mth.sqrt((float)mc.player.getEyePosition().distanceToSqr(pos.getCenter())) > this.range.getValue())) {
            this.breakPos = pos;
            this.breakSide = null;
            this.manualTarget = true;
            this.breakNumber = 0;
            this.startPacket = false;
            ghost = false;
            complete = false;
            this.breakTimer.reset();
            this.fade.reset();
            if (!Blink.INSTANCE.isOn() || !Blink.INSTANCE.pauseModule.getValue()) {
               Direction side = BlockUtil.getClickSide(this.breakPos);
               this.breakSide = side;
               if (this.rotate.getValue()) {
                  Vec3i vec3i = side.getUnitVec3i();
                  if (!this.faceVector(
                     this.breakPos
                        .getCenter()
                        .add(
                           new Vec3(
                              vec3i.getX() * 0.5,
                              vec3i.getY() * 0.5,
                              vec3i.getZ() * 0.5
                           )
                        ),
                     0
                  )) {
                     return;
                  }
               }

               if (this.startDelayTimer.passed(this.startDelay.getValueInt())) {
                  if (this.swing.getValue()) {
                     EntityUtil.swingHand(InteractionHand.MAIN_HAND, this.swingMode.getValue());
                  }

                  if (this.doubleBreak.getValue()) {
                     if (secondPos == null || this.isAir(secondPos)) {
                        int slot = this.getTool(this.breakPos);
                        if (slot == -1) {
                           slot = mc.player.getInventory().getSelectedSlot();
                        }

                        this.secondFinalTime = this.getBreakTime(this.breakPos, slot, 1.0);
                        this.fade2.reset();
                        this.fade2.setLength((long)this.secondFinalTime);
                        setSecondPos(this.breakPos);
                     }

                     this.doDoubleBreak(side);
                  }

                  int slot = this.getTool(this.breakPos);
                  if (slot == -1) {
                     slot = mc.player.getInventory().getSelectedSlot();
                  }

                  this.breakFinalTime = this.getBreakTime(this.breakPos, slot);
                  CrystalBot.prepareMiningHand(this.breakPos);
                  sendSequencedPacket(id -> new ServerboundPlayerActionPacket(Action.START_DESTROY_BLOCK, this.breakPos, side, id));
                  if (this.rotate.getValue() && !this.shouldYawStep()) {
                     FlowerClient.ROTATION.snapBack();
                  }

                  this.startDelayTimer.reset();
               }
            }
         }
      }
   }

   public void mine(BlockPos pos) {
      MainHandPacketGuard.run(() -> this.setMiningTarget(pos));
   }

   private void setMiningTarget(BlockPos pos) {
      if (!nullCheck()) {
         if (mc.player.isCreative()) {
            mc.gameMode.startDestroyBlock(pos, BlockUtil.getClickSide(pos));
         } else if (this.isOff()) {
            mc.gameMode.startDestroyBlock(pos, BlockUtil.getClickSide(pos));
         } else {
            if (this.noWeb.getValue() && this.isCobweb(pos)) {
               return;
            }

            if (!pos.equals(this.breakPos)
               && !unbreakable(pos)
               && (this.breakPos == null || !this.preferWeb.getValue() || BlockUtil.getBlock(this.breakPos) != Blocks.COBWEB)
               && (
                  this.breakPos == null
                     || !this.preferHead.getValue()
                     || !mc.player.isVisuallyCrawling()
                     || !EntityUtil.getPlayerPos(true).above().equals(this.breakPos)
               )
               && BlockUtil.getClickSideStrict(pos) != null
               && !(Mth.sqrt((float)mc.player.getEyePosition().distanceToSqr(pos.getCenter())) > this.range.getValue())) {
               this.breakPos = pos;
               this.breakSide = null;
               this.manualTarget = false;
               this.breakNumber = 0;
               this.startPacket = false;
               ghost = false;
               complete = false;
               this.breakTimer.reset();
               this.fade.reset();
            }
         }
      }
   }

   public boolean shouldPauseForManualTarget() {
      if (!this.manualTarget) {
         return false;
      }

      if (this.breakPos != null
         && !unbreakable(this.breakPos)
         && !this.isAir(this.breakPos)
         && !(Mth.sqrt((float)mc.player.getEyePosition().distanceToSqr(this.breakPos.getCenter())) > this.range.getValue())) {
         return true;
      }

      this.manualTarget = false;
      return false;
   }

   boolean faceVector(Vec3 directionVec, int priority) {
      if (!this.shouldYawStep()) {
         FlowerClient.ROTATION.lookAt(directionVec);
         return true;
      }

      if (this.directionVec == null || priority > this.currentPriority) {
         this.currentPriority = priority;
         this.sync.reset();
         this.directionVec = directionVec;
      } else if (priority == this.currentPriority) {
         this.sync.reset();
         if (this.directionVec != null && !this.directionVec.equals(directionVec)) {
            this.directionVec = directionVec;
         }
      } else if (this.directionVec != null && !this.directionVec.equals(directionVec)) {
         return false;
      }

      float requiredFov = this.checkFov.getValue() ? this.fov.getValueFloat() : 2.0F;
      return FlowerClient.ROTATION.inFov(directionVec, requiredFov);
   }

   private Direction resolveBreakSide() {
      this.breakSide = this.resolveFacing(this.breakPos, this.breakSide);
      return this.breakSide;
   }

   private Direction resolveSecondSide() {
      this.secondSide = this.resolveFacing(secondPos, this.secondSide);
      return this.secondSide;
   }

   private Direction resolveFacing(BlockPos pos, Direction cachedFacing) {
      if (pos == null) {
         return null;
      } else {
         return cachedFacing != null ? cachedFacing : BlockUtil.getClickSide(pos);
      }
   }

   private boolean isRotationWithinFov(Vec3 targetVec) {
      float[] angle = RotationManager.getRotation(targetVec);
      float requiredFov = this.checkFov.getValue() ? this.fov.getValueFloat() : 2.0F;
      float yawDifferent = Mth.degreesDifferenceAbs(angle[0], FlowerClient.ROTATION.getLastYaw());
      float pitchDifferent = Math.abs(angle[1] - FlowerClient.ROTATION.getLastPitch());
      return yawDifferent * yawDifferent + pitchDifferent * pitchDifferent <= requiredFov * requiredFov;
   }

   private double getMainBreakRemainingMs() {
      return this.breakPos != null && this.startPacket && !this.isAir(this.breakPos)
         ? this.breakFinalTime - this.breakTimer.getMs()
         : 1.7976931348623157e+308;
   }

   private double getSecondBreakRemainingMs() {
      if (secondPos != null && this.secondStartSent && !this.secondSent && !this.isAir(secondPos)) {
         int secondSlot = this.getTool(secondPos);
         if (secondSlot == -1) {
            secondSlot = mc.player.getInventory().getSelectedSlot();
         }

         return this.getBreakTime(secondPos, secondSlot, this.start.getValue()) - this.secondBreakTimer.getMs();
      } else {
         return 1.7976931348623157e+308;
      }
   }

   private boolean shouldBoostRotationPriority() {
      boolean anyEndRotate = this.endRotate.getValue() || this.doubleBreak.getValue() && this.doubleEndRotate.getValue();
      if (!anyEndRotate) {
         return false;
      } else {
         boolean mainFirst = this.getMainBreakRemainingMs() <= this.getSecondBreakRemainingMs();
         if (this.currentPriority == 2) {
            return mainFirst ? this.isMainBreakEndImminent() : this.isSecondBreakEndImminent();
         } else if (this.currentPriority == 1) {
            return mainFirst ? this.isSecondBreakEndImminent() : this.isMainBreakEndImminent();
         } else {
            return false;
         }
      }
   }

   private boolean isMainEndRotateDue(boolean anyEndRotate) {
      if (anyEndRotate && this.shouldYawStep() && this.breakPos != null && this.startPacket && !this.isAir(this.breakPos)) {
         if (!this.stopDelayTimer.passed((long)this.stopDelay.getValue())) {
            return false;
         }

         double remaining = this.breakFinalTime - this.breakTimer.getMs();
         Vec3 targetVec = this.breakPos.getCenter().relative(this.resolveBreakSide(), 0.5);
         return remaining > 0.0 && remaining <= this.estimateRotationLeadMs(targetVec);
      } else {
         return false;
      }
   }

   private boolean isSecondEndRotateDue() {
      boolean anyEndRotate = this.endRotate.getValue() || this.doubleBreak.getValue() && this.doubleEndRotate.getValue();
      if (!anyEndRotate || !this.shouldYawStep() || secondPos == null || !this.secondStartSent || this.secondSent || this.isAir(secondPos)) {
         return false;
      }

      if (this.breakPos != null && secondPos.equals(this.breakPos)) {
         return false;
      }

      if (this.isMainBreakActive() && !this.pendingDoubleRotateAfterMain) {
         return false;
      }

      int secondSlot = this.getTool(secondPos);
      if (secondSlot == -1) {
         secondSlot = mc.player.getInventory().getSelectedSlot();
      }

      double secondStopTime = this.getBreakTime(secondPos, secondSlot, this.start.getValue());
      double remaining = secondStopTime - this.secondBreakTimer.getMs();
      Vec3 targetVec = secondPos.getCenter().relative(this.resolveSecondSide(), 0.5);
      return remaining > 0.0 && remaining <= this.estimateRotationLeadMs(targetVec);
   }

   private long estimateRotationLeadMs(Vec3 targetVec) {
      float[] targetAngle = RotationManager.getRotation(targetVec);
      float currentYaw = AntiCheat.INSTANCE.serverSide.getValue() ? FlowerClient.ROTATION.getLastYaw() : FlowerClient.ROTATION.rotationYaw;
      float currentPitch = AntiCheat.INSTANCE.serverSide.getValue() ? FlowerClient.ROTATION.getLastPitch() : FlowerClient.ROTATION.rotationPitch;
      float yawDelta = Math.abs(Mth.wrapDegrees(targetAngle[0] - currentYaw));
      float pitchDelta = Math.abs(targetAngle[1] - currentPitch);
      float yawPerTick = Math.max(this.steps.getValueFloat() * 180.0F, 0.1F);
      float pitchPerTick = Math.max(this.steps.getValueFloat() * 90.0F, 0.1F);
      int ticksNeeded = (int)Math.ceil(Math.max(yawDelta / yawPerTick, pitchDelta / pitchPerTick));
      long estimatedMs = ticksNeeded * 50L + 25L;
      return Mth.clamp(estimatedMs, 50L, this.syncTime.getValueInt() + 150L);
   }

   private boolean isMainBreakEndImminent() {
      if (!this.shouldYawStep() || this.breakPos == null || !this.startPacket || this.isAir(this.breakPos)) {
         return false;
      }

      if (!HoleKick.canFinishMining(this.breakPos)) {
         return false;
      }

      if (!this.stopDelayTimer.passed((long)this.stopDelay.getValue())) {
         return false;
      }

      Vec3 targetVec = this.breakPos.getCenter().relative(this.resolveBreakSide(), 0.5);
      double remaining = this.breakFinalTime - this.breakTimer.getMs();
      return remaining <= this.getHalfRotationLeadMs(targetVec);
   }

   private boolean isSecondBreakEndImminent() {
      boolean anyEndRotate = this.endRotate.getValue() || this.doubleBreak.getValue() && this.doubleEndRotate.getValue();
      if (!anyEndRotate || !this.shouldYawStep() || secondPos == null || !this.secondStartSent || this.secondSent || this.isAir(secondPos)) {
         return false;
      }

      if (!HoleKick.canFinishMining(secondPos)) {
         return false;
      }

      if (this.breakPos != null && secondPos.equals(this.breakPos)) {
         return false;
      }

      if (this.isMainBreakActive() && !this.pendingDoubleRotateAfterMain) {
         return false;
      }

      int secondSlot = this.getTool(secondPos);
      if (secondSlot == -1) {
         secondSlot = mc.player.getInventory().getSelectedSlot();
      }

      Vec3 targetVec = secondPos.getCenter().relative(this.resolveSecondSide(), 0.5);
      double remaining = this.getBreakTime(secondPos, secondSlot, this.start.getValue()) - this.secondBreakTimer.getMs();
      return remaining <= this.getHalfRotationLeadMs(targetVec);
   }

   private long getHalfRotationLeadMs(Vec3 targetVec) {
      long leadMs = this.estimateRotationLeadMs(targetVec);
      return Mth.clamp(leadMs / 2L, 50L, 125L);
   }

   private boolean isMainBreakActive() {
      return this.breakPos != null && this.startPacket && !this.isAir(this.breakPos);
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      if (this.breakPos != null && mc.level.isEmptyBlock(this.breakPos)) {
         complete = true;
      }

      if (!mc.player.isCreative()) {
         if (secondPos != null) {
            if (this.isAir(secondPos)) {
               setSecondPos(null);
               return;
            }

            if (!this.checkDouble.getValue() || !secondPos.equals(this.breakPos)) {
               this.fade2.setLength((long)this.secondFinalTime);
               double ease = this.fade2.ease(this.easeSetting.getValue());
               if (this.box.getValue()) {
                  Render3DUtil.drawFill(matrixStack, this.buildFillBox(secondPos, ease), this.doubleColor.getValue());
               }

               if (this.outline.getValue()) {
                  Render3DUtil.drawBox(matrixStack, this.buildOutlineBox(secondPos, ease), this.doubleOutlineColor.getValue());
               }
            }
         }

         if (this.breakPos != null) {
            progress = this.breakTimer.getMs() / this.breakFinalTime;
            this.fade.setLength((long)this.breakFinalTime);
            double easex = this.fade.ease(this.easeSetting.getValue());
            if (unbreakable(this.breakPos)) {
               if (this.box.getValue()) {
                  Render3DUtil.drawFill(matrixStack, new AABB(this.breakPos), this.startColor.getValue());
               }

               if (this.outline.getValue()) {
                  Render3DUtil.drawBox(matrixStack, new AABB(this.breakPos), this.startOutlineColor.getValue());
               }

               return;
            }

            if (this.box.getValue()) {
               Render3DUtil.drawFill(matrixStack, this.buildFillBox(this.breakPos, easex), this.getColor(this.fade.ease(this.fadeEase.getValue())));
            }

            if (this.outline.getValue()) {
               Render3DUtil.drawBox(matrixStack, this.buildOutlineBox(this.breakPos, easex), this.getOutlineColor(this.fade.ease(this.fadeEase.getValue())));
            }

            if (this.text.getValue()) {
               if (this.isAir(this.breakPos)) {
                  Render3DUtil.drawText3D(
                     Component.nullToEmpty("Waiting"),
                     this.breakPos.getCenter().x,
                     this.breakPos.getCenter().y,
                     this.breakPos.getCenter().z,
                     0.0,
                     0.0,
                     this.textScale.getValue(),
                     -1
                  );
               } else if ((int)this.breakTimer.getMs() < this.breakFinalTime) {
                  Render3DUtil.drawText3D(
                     Component.nullToEmpty(this.format2.format(progress * 100.0) + "%"),
                     this.breakPos.getCenter().x,
                     this.breakPos.getCenter().y,
                     this.breakPos.getCenter().z,
                     0.0,
                     0.0,
                     this.textScale.getValue(),
                     -1
                  );
               } else {
                  Render3DUtil.drawText3D(
                     Component.nullToEmpty("100.0%"),
                     this.breakPos.getCenter().x,
                     this.breakPos.getCenter().y,
                     this.breakPos.getCenter().z,
                     0.0,
                     0.0,
                     this.textScale.getValue(),
                     -1
                  );
               }
            }
         } else {
            progress = 0.0;
         }
      } else {
         progress = 0.0;
      }
   }

   private AABB buildFillBox(BlockPos pos, double ease) {
      switch ((SpeedMine.Animation)this.animation.getValue()) {
         case Center:
            ease = (1.0 - ease) / 2.0;
            return new AABB(pos).contract(ease, ease, ease).contract(-ease, -ease, -ease);
         case Grow:
            ease = (1.0 - ease) / 2.0;
            return new AABB(pos).contract(ease, 0.0, ease).contract(-ease, 0.0, -ease);
         case Up:
            return new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + ease, pos.getZ() + 1);
         case Down:
            return new AABB(pos.getX(), pos.getY() + 1 - ease, pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1);
         case Oscillation:
            return new AABB(pos).contract(ease, ease, ease).contract(-ease, -ease, -ease);
         default:
            return new AABB(pos);
      }
   }

   private AABB buildOutlineBox(BlockPos pos, double ease) {
      ease = Math.min(ease + this.expandLine.getValue(), 1.0);
      switch ((SpeedMine.Animation)this.animation.getValue()) {
         case Center:
            ease = (1.0 - ease) / 2.0;
            return new AABB(pos).contract(ease, ease, ease).contract(-ease, -ease, -ease);
         case Grow:
            ease = (1.0 - ease) / 2.0;
            return new AABB(pos).contract(ease, 0.0, ease).contract(-ease, 0.0, -ease);
         case Up:
            return new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + ease, pos.getZ() + 1);
         case Down:
            return new AABB(pos.getX(), pos.getY() + 1 - ease, pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1);
         case Oscillation:
            return new AABB(pos).contract(ease, ease, ease).contract(-ease, -ease, -ease);
         default:
            return new AABB(pos);
      }
   }

   @EventListener(priority = -200)
   public void onPacketSend(PacketEvent.Send event) {
      if (!nullCheck() && !mc.player.isCreative()) {
         if (event.getPacket() instanceof ServerboundMovePlayerPacket) {
            boolean bypass = this.isWebBypassActive();
            if (this.bypassGround.getValue() && !mc.player.isFallFlying() && this.bypassTime.getValue() > 0.0) {
               if (this.breakPos != null
                  && !this.isAir(this.breakPos)
                  && Mth.sqrt((float)this.breakPos.getCenter().distanceToSqr(mc.player.getEyePosition()))
                     <= this.range.getValueFloat() + 2.0F) {
                  int slot = this.getTool(this.breakPos);
                  if (slot == -1) {
                     slot = mc.player.getInventory().getSelectedSlot();
                  }

                  double breakTime = this.getBreakTime(this.breakPos, slot) - this.bypassTime.getValue();
                  if (breakTime <= 0.0 || this.breakTimer.passedMs((long)breakTime)) {
                     bypass = true;
                  }
               }

               if (!bypass
                  && secondPos != null
                  && !this.isAir(secondPos)
                  && Mth.sqrt((float)secondPos.getCenter().distanceToSqr(mc.player.getEyePosition()))
                     <= this.range.getValueFloat() + 2.0F) {
                  int slot = this.getTool(secondPos);
                  if (slot == -1) {
                     slot = mc.player.getInventory().getSelectedSlot();
                  }

                  double breakTime = this.getBreakTime(secondPos, slot, 1.0) - this.bypassTime.getValue();
                  if (breakTime <= 0.0 || this.secondBreakTimer.passedMs((long)breakTime)) {
                     bypass = true;
                  }
               }
            }

            if (bypass) {
               this.sendGroundPacket = true;
               ((IPlayerMoveC2SPacket)event.getPacket()).setOnGround(true);
            } else {
               this.sendGroundPacket = false;
            }
         } else if (event.getPacket() instanceof ServerboundSetCarriedItemPacket packet) {
            if (packet.getSlot() != this.lastSlot) {
               this.lastSlot = packet.getSlot();
               if (this.switchReset.getValue()) {
                  this.startPacket = false;
                  ghost = false;
                  complete = false;
                  this.breakTimer.reset();
                  this.fade.reset();
               }
            }
         } else if (event.getPacket() instanceof ServerboundPlayerActionPacket packetx) {
            if ((packetx.getAction() == Action.START_DESTROY_BLOCK || packetx.getAction() == Action.STOP_DESTROY_BLOCK)
               && (packetx.getPos().equals(this.breakPos) || packetx.getPos().equals(secondPos))) {
               int toolSlot = this.hotBar.getValue() ? this.findHotbarToolSlot(packetx.getPos()) : -1;
               if (toolSlot == -1) {
                  toolSlot = mc.player.getInventory().getSelectedSlot();
               }

               InventoryUtil.switchToSlot(toolSlot);
            }

            if (packetx.getAction() == Action.START_DESTROY_BLOCK) {
               if (!packetx.getPos().equals(this.breakPos)) {
                  return;
               }

               if (this.grimDisabler.getValue()) {
                  mc.getConnection().send(new ServerboundPlayerActionPacket(Action.STOP_DESTROY_BLOCK, packetx.getPos(), packetx.getDirection()));
               }

               this.startPacket = true;
            } else if (packetx.getAction() == Action.STOP_DESTROY_BLOCK) {
               if (!packetx.getPos().equals(this.breakPos)) {
                  return;
               }

               if (!this.instant.getValue()) {
                  this.startPacket = false;
                  ghost = false;
                  complete = false;
               }
            }
         }
      }
   }

   boolean canPlaceCrystal(BlockPos pos) {
      BlockPos obsPos = pos.below();
      BlockPos boost = obsPos.above();
      return (BlockUtil.getBlock(obsPos) == Blocks.BEDROCK || BlockUtil.getBlock(obsPos) == Blocks.OBSIDIAN)
         && BlockUtil.getClickSideStrict(obsPos) != null
         && this.noEntity(boost)
         && this.noEntity(boost.above())
         && (!ClientSetting.INSTANCE.lowVersion.getValue() || mc.level.isEmptyBlock(boost.above()));
   }

   boolean noEntity(BlockPos pos) {
      for (Entity entity : BlockUtil.getEntities(new AABB(pos))) {
         if (!(entity instanceof ItemEntity) && (!(entity instanceof ArmorStand) || !AntiCheat.INSTANCE.ignoreArmorStand.getValue())) {
            return false;
         }
      }

      return true;
   }

   void doSwap(int slot, int inv) {
      if (!this.inventory.getValue()) {
         InventoryUtil.switchToSlot(slot);
      } else {
         InventoryUtil.inventorySwap(inv, mc.player.getInventory().getSelectedSlot());
      }
   }

   int findCrystal() {
      return this.inventory.getValue() ? InventoryUtil.findItemInventorySlot(Items.END_CRYSTAL) : InventoryUtil.findItem(Items.END_CRYSTAL);
   }

   int findBlock(Block block) {
      return this.inventory.getValue() ? InventoryUtil.findBlockInventorySlot(block) : InventoryUtil.findBlock(block);
   }

   boolean shouldCrystal() {
      return this.crystal.getValue() && (!this.onlyHeadBomber.getValue() || this.obsidian.isPressed());
   }

   double getBreakTime(BlockPos pos, int slot) {
      return this.getBreakTime(pos, slot, this.sliderSetting.getValue());
   }

   double getBreakTime(BlockPos pos, int slot, double damage) {
      return 1.0F
            / this.getBlockStrength(pos, mc.player.getInventory().getItem(slot))
            / 20.0F
            * 1000.0F
         * damage;
   }

   float getBlockStrength(BlockPos position, ItemStack itemStack) {
      BlockState state = mc.level.getBlockState(position);
      float hardness = state.getDestroySpeed(mc.level, position);
      if (hardness < 0.0F) {
         return 0.0F;
      }

      float i = state.requiresCorrectToolForDrops() && !itemStack.isCorrectToolForDrops(state)
         ? 100.0F
         : 30.0F;
      return this.getDigSpeed(position, state, itemStack) / hardness / i;
   }

   float getDigSpeed(BlockPos pos, BlockState state, ItemStack itemStack) {
      float digSpeed = this.getDestroySpeed(state, itemStack);
      if (digSpeed > 1.0F) {
         int efficiencyModifier = EnchantmentHelper.getItemEnchantmentLevel(
            (Holder)mc.level.registryAccess().lookupOrThrow(Enchantments.EFFICIENCY.registryKey()).get(Enchantments.EFFICIENCY).get(), itemStack
         );
         if (efficiencyModifier > 0 && !itemStack.isEmpty()) {
            digSpeed += (float)(
               StrictMath.pow(efficiencyModifier, 2.0) + 1.0
            );
         }
      }

      if (mc.player.hasEffect(MobEffects.HASTE)) {
         digSpeed *= 1.0F + (mc.player.getEffect(MobEffects.HASTE).getAmplifier() + 1) * 0.2F;
      }

      if (mc.player.hasEffect(MobEffects.MINING_FATIGUE)) {
         digSpeed *= switch (mc.player.getEffect(MobEffects.MINING_FATIGUE).getAmplifier()) {
            case 0 -> 0.3F;
            case 1 -> 0.09F;
            case 2 -> 0.0027F;
            default -> 0.00081F;
         };
      }

      if (mc.player.isUnderWater()) {
         digSpeed *= (float)mc.player.getAttribute(Attributes.SUBMERGED_MINING_SPEED).getValue();
      }

      boolean webBypass = this.isWebBypassAt(pos);
      boolean groundBypass = webBypass || this.sendGroundPacket;
      boolean inWeb = this.checkWeb.getValue() && !groundBypass && FlowerClient.PLAYER.isInWeb(mc.player) && this.isCobweb(pos);
      boolean groundedForMining = mc.player.onGround() || groundBypass;
      if ((!groundedForMining || inWeb)
         && INSTANCE.checkGround.getValue()
         && (!this.smart.getValue() || Criticals.INSTANCE.mode.is(Criticals.Mode.Ground) && Criticals.INSTANCE.isOn() || mc.player.isFallFlying() || inWeb)) {
         digSpeed /= 5.0F;
      }

      return digSpeed < 0.0F ? 0.0F : digSpeed;
   }

   private boolean isWebBypassActive() {
      return this.booleanSetting.getValue() && this.hasActiveBreakTarget() && FlowerClient.PLAYER.isInWeb(mc.player);
   }

   private boolean isWebBypassAt(BlockPos pos) {
      return this.booleanSetting.getValue() && this.isValidBreakTarget(pos) && FlowerClient.PLAYER.isInWeb(mc.player);
   }

   private boolean hasActiveBreakTarget() {
      return this.isValidBreakTarget(this.breakPos) || this.isValidBreakTarget(secondPos);
   }

   private boolean isValidBreakTarget(BlockPos pos) {
      return pos != null && !this.isAir(pos);
   }

   private boolean isCobweb(BlockPos pos) {
      return pos != null && mc.level.getBlockState(pos).getBlock() == Blocks.COBWEB;
   }

   float getDestroySpeed(BlockState state, ItemStack itemStack) {
      float destroySpeed = 1.0F;
      if (itemStack != null && !itemStack.isEmpty()) {
         destroySpeed *= itemStack.getDestroySpeed(state);
      }

      return destroySpeed;
   }

   Color getColor(double quad) {
      int sR = this.startColor.getValue().getRed();
      int sG = this.startColor.getValue().getGreen();
      int sB = this.startColor.getValue().getBlue();
      int sA = this.startColor.getValue().getAlpha();
      int eR = this.endColor.getValue().getRed();
      int eG = this.endColor.getValue().getGreen();
      int eB = this.endColor.getValue().getBlue();
      int eA = this.endColor.getValue().getAlpha();
      return new Color((int)(sR + (eR - sR) * quad), (int)(sG + (eG - sG) * quad), (int)(sB + (eB - sB) * quad), (int)(sA + (eA - sA) * quad));
   }

   Color getOutlineColor(double quad) {
      int sR = this.startOutlineColor.getValue().getRed();
      int sG = this.startOutlineColor.getValue().getGreen();
      int sB = this.startOutlineColor.getValue().getBlue();
      int sA = this.startOutlineColor.getValue().getAlpha();
      int eR = this.endOutlineColor.getValue().getRed();
      int eG = this.endOutlineColor.getValue().getGreen();
      int eB = this.endOutlineColor.getValue().getBlue();
      int eA = this.endOutlineColor.getValue().getAlpha();
      return new Color((int)(sR + (eR - sR) * quad), (int)(sG + (eG - sG) * quad), (int)(sB + (eB - sB) * quad), (int)(sA + (eA - sA) * quad));
   }

   int getTool(BlockPos pos) {
      if (this.hotBar.getValue()) {
         return this.findHotbarToolSlot(pos);
      }

      AtomicInteger slot = new AtomicInteger();
      slot.set(-1);
      float CurrentFastest = 1.0F;

      for (Entry<Integer, ItemStack> entry : InventoryUtil.getInventoryAndHotbarSlots().entrySet()) {
         if (!(entry.getValue().getItem() instanceof AirItem)) {
            float digSpeed = EnchantmentHelper.getItemEnchantmentLevel(
               (Holder)mc.level.registryAccess().lookupOrThrow(Enchantments.EFFICIENCY.registryKey()).get(Enchantments.EFFICIENCY).get(),
               (ItemInstance)entry.getValue()
            );
            float destroySpeed = entry.getValue().getDestroySpeed(mc.level.getBlockState(pos));
            if (digSpeed + destroySpeed > CurrentFastest) {
               CurrentFastest = digSpeed + destroySpeed;
               slot.set(entry.getKey());
            }
         }
      }

      return slot.get();
   }

   private int findHotbarToolSlot(BlockPos pos) {
      int index = -1;
      float currentFastest = 1.0F;

      for (int i = 0; i < 9; i++) {
         ItemStack stack = mc.player.getInventory().getItem(i);
         if (stack != ItemStack.EMPTY) {
            float digSpeed = EnchantmentHelper.getItemEnchantmentLevel(
               (Holder)mc.level.registryAccess().lookupOrThrow(Enchantments.EFFICIENCY.registryKey()).get(Enchantments.EFFICIENCY).get(), stack
            );
            float destroySpeed = stack.getDestroySpeed(mc.level.getBlockState(pos));
            if (digSpeed + destroySpeed > currentFastest) {
               currentFastest = digSpeed + destroySpeed;
               index = i;
            }
         }
      }

      return index;
   }

   private boolean shouldYawStep() {
      return (this.whenElytra.getValue() || !mc.player.isFallFlying() && (!ElytraFlight.INSTANCE.isOn() || !ElytraFlight.INSTANCE.isFallFlying()))
         && this.yawStep.getValue()
         && !Velocity.INSTANCE.noRotation();
   }

   boolean isAir(BlockPos breakPos) {
      return mc.level.isEmptyBlock(breakPos)
         || BlockUtil.getBlock(breakPos) == Blocks.FIRE && BlockUtil.hasCrystal(breakPos)
         || BlockUtil.getBlock(breakPos) == Blocks.COBWEB;
   }

   @Override
   public String flowerConfigClassId() {
      return "SpeedMine";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.page == setting) {
         return "page";
      } else if (this.noGhostHand == setting) {
         return "noGhostHand";
      } else if (this.noCollide == setting) {
         return "noCollide";
      } else if (this.range == setting) {
         return "range";
      } else if (this.crystal == setting) {
         return "crystal";
      } else if (this.onlyHeadBomber == setting) {
         return "onlyHeadBomber";
      } else if (this.waitPlace == setting) {
         return "waitPlace";
      } else if (this.spamPlace == setting) {
         return "spamPlace";
      } else if (this.afterBreak == setting) {
         return "afterBreak";
      } else if (this.checkDamage == setting) {
         return "checkDamage";
      } else if (this.crystalDamage == setting) {
         return "crystalDamage";
      } else if (this.obsidian == setting) {
         return "obsidian";
      } else if (this.stopDelay == setting) {
         return "stopDelay";
      } else if (this.startDelay == setting) {
         return "startDelay";
      } else if (this.sliderSetting == setting) {
         return "damage";
      } else if (this.maxBreak == setting) {
         return "maxBreak";
      } else if (this.timing == setting) {
         return "timing";
      } else if (this.grimDisabler == setting) {
         return "grimDisabler";
      } else if (this.instant == setting) {
         return "instant";
      } else if (this.wait == setting) {
         return "wait";
      } else if (this.mineAir == setting) {
         return "mineAir";
      } else if (this.hotBar == setting) {
         return "hotBar";
      } else if (this.doubleBreak == setting) {
         return "doubleBreak";
      } else if (this.autoSwitch == setting) {
         return "autoSwitch";
      } else if (this.silent == setting) {
         return "silent";
      } else if (this.doubleBreakDelay == setting) {
         return "doubleBreakDelay";
      } else if (this.start == setting) {
         return "start";
      } else if (this.timeOut == setting) {
         return "timeOut";
      } else if (this.doubleColor == setting) {
         return "doubleColor";
      } else if (this.doubleOutlineColor == setting) {
         return "doubleOutlineColor";
      } else if (this.setAir == setting) {
         return "setAir";
      } else if (this.swing == setting) {
         return "swing";
      } else if (this.endSwing == setting) {
         return "endSwing";
      } else if (this.swingMode == setting) {
         return "swingMode";
      } else if (this.unbreakableCancel == setting) {
         return "unbreakableCancel";
      } else if (this.switchReset == setting) {
         return "switchReset";
      } else if (this.preferWeb == setting) {
         return "preferWeb";
      } else if (this.preferHead == setting) {
         return "preferHead";
      } else if (this.farCancel == setting) {
         return "farCancel";
      } else if (this.onlyGround == setting) {
         return "onlyGround";
      } else if (this.booleanSetting == setting) {
         return "webBypass";
      } else if (this.noWeb == setting) {
         return "noWeb";
      } else if (this.checkWeb == setting) {
         return "checkWeb";
      } else if (this.checkGround == setting) {
         return "checkGround";
      } else if (this.smart == setting) {
         return "smart";
      } else if (this.usingPause == setting) {
         return "usingPause";
      } else if (this.allowOffhand == setting) {
         return "allowOffhand";
      } else if (this.bypassGround == setting) {
         return "bypassGround";
      } else if (this.bypassTime == setting) {
         return "bypassTime";
      } else if (this.pause == setting) {
         return "pause";
      } else if (this.rotate == setting) {
         return "rotate";
      } else if (this.endRotate == setting) {
         return "endRotate";
      } else if (this.doubleEndRotate == setting) {
         return "doubleEndRotate";
      } else if (this.doubleStartRotate == setting) {
         return "doubleStartRotate";
      } else if (this.syncTime == setting) {
         return "syncTime";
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
      } else if (this.enderChest == setting) {
         return "enderChest";
      } else if (this.placeRotate == setting) {
         return "placeRotate";
      } else if (this.inventory == setting) {
         return "inventory";
      } else if (this.placeDelay == setting) {
         return "placeDelay";
      } else if (this.checkDouble == setting) {
         return "checkDouble";
      } else if (this.animation == setting) {
         return "animation";
      } else if (this.easeSetting == setting) {
         return "ease";
      } else if (this.fadeEase == setting) {
         return "fadeEase";
      } else if (this.expandLine == setting) {
         return "expandLine";
      } else if (this.startColor == setting) {
         return "startColor";
      } else if (this.startOutlineColor == setting) {
         return "startOutlineColor";
      } else if (this.endColor == setting) {
         return "endColor";
      } else if (this.endOutlineColor == setting) {
         return "endOutlineColor";
      } else if (this.text == setting) {
         return "text";
      } else if (this.font == setting) {
         return "font";
      } else if (this.textScale == setting) {
         return "textScale";
      } else if (this.box == setting) {
         return "box";
      } else {
         return this.outline == setting ? "outline" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private enum Animation {
      Center,
      Grow,
      Up,
      Down,
      Oscillation,
      None;
   }

   public enum Page {
      General,
      Check,
      Place,
      Rotation,
      Render;
   }
}

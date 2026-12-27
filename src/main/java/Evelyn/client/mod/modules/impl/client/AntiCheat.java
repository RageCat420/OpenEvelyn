package Evelyn.client.mod.modules.impl.client;

import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.movement.MovementSync;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.enums.Placement;
import Evelyn.client.mod.modules.settings.enums.SnapBack;
import Evelyn.client.mod.modules.settings.enums.SwingSide;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;

public class AntiCheat extends Module {
   public static AntiCheat INSTANCE;
   public final EnumSetting<AntiCheat.Page> page = this.add(new EnumSetting<>("Page", AntiCheat.Page.General));
   public final BooleanSetting attackCDFix = this.add(new BooleanSetting("TrueAttackCD", false, () -> this.page.is(AntiCheat.Page.General)));
   public final BooleanSetting multiPlace = this.add(new BooleanSetting("MultiPlace", true, () -> this.page.is(AntiCheat.Page.General)));
   public final BooleanSetting packetPlace = this.add(new BooleanSetting("PacketPlace", true, () -> this.page.is(AntiCheat.Page.General)));
   public final BooleanSetting attackRotate = this.add(new BooleanSetting("AttackRotation", false, () -> this.page.is(AntiCheat.Page.General)));
   public final BooleanSetting invSwapBypass = this.add(new BooleanSetting("PickSwap", false, () -> this.page.is(AntiCheat.Page.General)));
   public final BooleanSetting priorHotbar = this.add(new BooleanSetting("PriorHotbar", false, () -> this.page.is(AntiCheat.Page.General)));
   public final SliderSetting ieRange = this.add(
      new SliderSetting(
         "InteractEntityRange",
         3.0,
         0.0,
         8.0,
         0.1,
         () -> this.page.is(AntiCheat.Page.General)
      )
   );
   public final SliderSetting boxSize = this.add(
      new SliderSetting(
         "HitBoxSize",
         0.6,
         0.0,
         1.0,
         0.01,
         () -> this.page.is(AntiCheat.Page.General)
      )
   );
   public final SliderSetting attackDelay = this.add(
      new SliderSetting(
            "BreakDelay",
            0.2,
            0.0,
            1.0,
            0.01,
            () -> this.page.is(AntiCheat.Page.General)
         )
         .setSuffix("s")
   );
   public final BooleanSetting noBadSlot = this.add(new BooleanSetting("NoBadSlot", false, () -> this.page.is(AntiCheat.Page.General)));
   public final EnumSetting<Placement> placement = this.add(new EnumSetting<>("Placement", Placement.Vanilla, () -> this.page.is(AntiCheat.Page.General)));
   public final BooleanSetting upDirectionLimit = this.add(
      new BooleanSetting("UPDirectionLimit", true, () -> this.page.is(AntiCheat.Page.General) && this.placement.is(Placement.NCP))
   );
   public final EnumSetting<SwingSide> interactSwing = this.add(new EnumSetting<>("InteractSwing", SwingSide.All, () -> this.page.is(AntiCheat.Page.General)));
   public final EnumSetting<SwingSide> attackSwing = this.add(new EnumSetting<>("AttackSwing", SwingSide.All, () -> this.page.is(AntiCheat.Page.General)));
   public final BooleanSetting grimRotation = this.add(new BooleanSetting("GrimRotation", false, () -> this.page.is(AntiCheat.Page.Rotation)));
   public final EnumSetting<SnapBack> snapBackEnum = this.add(new EnumSetting<>("SnapBack", SnapBack.None, () -> this.page.is(AntiCheat.Page.Rotation)));
   public final BooleanSetting look = this.add(new BooleanSetting("Look", true, () -> this.page.is(AntiCheat.Page.Rotation)));
   public final SliderSetting rotateTime = this.add(
      new SliderSetting(
         "LookTime",
         0.5,
         0.0,
         1.0,
         0.01,
         () -> this.page.is(AntiCheat.Page.Rotation)
      )
   );
   public final BooleanSetting random = this.add(new BooleanSetting("Random", true, () -> this.page.is(AntiCheat.Page.Rotation)));
   public final SliderSetting steps = this.add(
      new SliderSetting(
         "Steps",
         0.6,
         0.0,
         1.0,
         0.01,
         () -> this.page.is(AntiCheat.Page.Rotation)
      )
   );
   public final BooleanSetting serverSide = this.add(new BooleanSetting("ServerSide", false, () -> this.page.is(AntiCheat.Page.Rotation)));
   public final BooleanSetting fullPackets = this.add(new BooleanSetting("FullPackets", false, () -> this.page.is(AntiCheat.Page.Rotation)).setParent());
   public final BooleanSetting force = this.add(
      new BooleanSetting("AlwaysSend", false, () -> this.page.is(AntiCheat.Page.Rotation) && this.fullPackets.isOpen())
   );
   public final BooleanSetting forceSync = this.add(new BooleanSetting("ForceSync", true, () -> this.page.is(AntiCheat.Page.Rotation)));
   public final BooleanSetting interactRotation = this.add(new BooleanSetting("InteractRotation", false, () -> this.page.is(AntiCheat.Page.Rotation)));
   public final BooleanSetting detectDouble = this.add(new BooleanSetting("DetectDouble", true, () -> this.page.is(AntiCheat.Page.Misc)));
   public final SliderSetting doubleMineTimeout = this.add(
      new SliderSetting(
            "DoubleTimeout",
            2.0,
            0.0,
            3.0,
            0.1,
            () -> this.page.is(AntiCheat.Page.Misc)
         )
         .setSuffix("*")
   );
   public final SliderSetting minTimeout = this.add(
      new SliderSetting(
            "MinTimeout",
            2.0,
            0.0,
            10.0,
            0.1,
            () -> this.page.is(AntiCheat.Page.Misc)
         )
         .setSuffix("s")
   );
   public final SliderSetting breakTimeout = this.add(
      new SliderSetting(
            "BreakFailed",
            1.5,
            0.0,
            3.0,
            0.1,
            () -> this.page.is(AntiCheat.Page.Misc)
         )
         .setSuffix("*")
   );
   public final BooleanSetting ignoreArmorStand = this.add(new BooleanSetting("IgnoreArmorStand", false, () -> this.page.is(AntiCheat.Page.Misc)));
   public final BooleanSetting closeScreen = this.add(new BooleanSetting("CloseScreen", false, () -> this.page.is(AntiCheat.Page.Misc)));
   public final EnumSetting<AntiCheat.Motion> motion = this.add(
      new EnumSetting<>("Motion", AntiCheat.Motion.Position, () -> this.page.getValue() == AntiCheat.Page.Predict)
   );
   public final SliderSetting predictTicks = this.add(
      new SliderSetting("Predict", 4, 0, 10, () -> this.page.getValue() == AntiCheat.Page.Predict).setSuffix("ticks")
   );
   public final SliderSetting simulation = this.add(
      new SliderSetting(
         "Simulation",
         5.0,
         0.0,
         20.0,
         1.0,
         () -> this.page.getValue() == AntiCheat.Page.Predict
      )
   );
   public final SliderSetting maxMotionY = this.add(
      new SliderSetting(
         "MaxMotionY",
         0.34,
         0.0,
         2.0,
         0.01,
         () -> this.page.getValue() == AntiCheat.Page.Predict
      )
   );
   public final BooleanSetting step = this.add(new BooleanSetting("Step", false, () -> this.page.getValue() == AntiCheat.Page.Predict));
   public final BooleanSetting doubleStep = this.add(new BooleanSetting("DoubleStep", false, () -> this.page.getValue() == AntiCheat.Page.Predict));
   public final BooleanSetting jump = this.add(new BooleanSetting("Jump", false, () -> this.page.getValue() == AntiCheat.Page.Predict));
   public final BooleanSetting inBlockPause = this.add(new BooleanSetting("InBlockPause", true, () -> this.page.getValue() == AntiCheat.Page.Predict));
   public final BooleanSetting packetPrediction = this.add(new BooleanSetting("PacketPrediction", true, () -> this.page.is(AntiCheat.Page.Predict)));
   public final SliderSetting packetPredictionFactor = this.add(
      new SliderSetting(
         "PacketPredictionFactor",
         1.0,
         0.1,
         3.0,
         0.1,
         () -> this.page.is(AntiCheat.Page.Predict) && this.packetPrediction.getValue()
      )
   );

   public AntiCheat() {
      super("AntiCheat", Module.Category.Client);
      this.setChinese("反作弊选项");
      INSTANCE = this;
   }

   public boolean movementSync() {
      return MovementSync.INSTANCE.isOn();
   }

   public static double getOffset() {
      return INSTANCE != null ? INSTANCE.boxSize.getValue() / 2.0 : 0.3;
   }

   @Override
   public void enable() {
      this.state = true;
   }

   @Override
   public void disable() {
      this.state = true;
   }

   @Override
   public boolean isOn() {
      return true;
   }

   public static boolean predictionEnabled() {
      return INSTANCE != null && INSTANCE.packetPrediction.getValue();
   }

   public static double predictionFactor() {
      return INSTANCE == null ? 1.0 : INSTANCE.packetPredictionFactor.getValue();
   }

   @Override
   public String flowerConfigClassId() {
      return "AntiCheat";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.page == setting) {
         return "page";
      } else if (this.attackCDFix == setting) {
         return "attackCDFix";
      } else if (this.multiPlace == setting) {
         return "multiPlace";
      } else if (this.packetPlace == setting) {
         return "packetPlace";
      } else if (this.attackRotate == setting) {
         return "attackRotate";
      } else if (this.invSwapBypass == setting) {
         return "invSwapBypass";
      } else if (this.priorHotbar == setting) {
         return "priorHotbar";
      } else if (this.ieRange == setting) {
         return "ieRange";
      } else if (this.boxSize == setting) {
         return "boxSize";
      } else if (this.attackDelay == setting) {
         return "attackDelay";
      } else if (this.noBadSlot == setting) {
         return "noBadSlot";
      } else if (this.placement == setting) {
         return "placement";
      } else if (this.upDirectionLimit == setting) {
         return "upDirectionLimit";
      } else if (this.interactSwing == setting) {
         return "interactSwing";
      } else if (this.attackSwing == setting) {
         return "attackSwing";
      } else if (this.grimRotation == setting) {
         return "grimRotation";
      } else if (this.snapBackEnum == setting) {
         return "snapBackEnum";
      } else if (this.look == setting) {
         return "look";
      } else if (this.rotateTime == setting) {
         return "rotateTime";
      } else if (this.random == setting) {
         return "random";
      } else if (this.steps == setting) {
         return "steps";
      } else if (this.serverSide == setting) {
         return "serverSide";
      } else if (this.fullPackets == setting) {
         return "fullPackets";
      } else if (this.force == setting) {
         return "force";
      } else if (this.forceSync == setting) {
         return "forceSync";
      } else if (this.interactRotation == setting) {
         return "interactRotation";
      } else if (this.detectDouble == setting) {
         return "detectDouble";
      } else if (this.doubleMineTimeout == setting) {
         return "doubleMineTimeout";
      } else if (this.minTimeout == setting) {
         return "minTimeout";
      } else if (this.breakTimeout == setting) {
         return "breakTimeout";
      } else if (this.ignoreArmorStand == setting) {
         return "ignoreArmorStand";
      } else if (this.closeScreen == setting) {
         return "closeScreen";
      } else if (this.motion == setting) {
         return "motion";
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
      } else if (this.packetPrediction == setting) {
         return "packetPrediction";
      } else {
         return this.packetPredictionFactor == setting ? "packetPredictionFactor" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum Motion {
      Velocity,
      Position;
   }

   public enum Page {
      General,
      Rotation,
      Misc,
      Predict;
   }
}

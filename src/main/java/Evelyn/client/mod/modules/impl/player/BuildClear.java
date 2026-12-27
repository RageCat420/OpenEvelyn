package Evelyn.client.mod.modules.impl.player;

import Evelyn.client.features.construction.ConstructionTask;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.Map;

public final class BuildClear extends ConstructionModule {
   public final EnumSetting<BuildClear.Mode> mode = this.setting(new EnumSetting<>("Mode", BuildClear.Mode.Flat), "mode");
   public final SliderSetting groundY = this.setting(
      new SliderSetting(
         "GroundY",
         64.0,
         -64.0,
         319.0,
         1.0
      ),
      "groundY"
   );

   public BuildClear() {
      super("BuildClear", "Clears a bounded building area with protected ground and resumable work.", "建筑清场");
   }

   @Override
   public String planFingerprint() {
      return super.planFingerprint() + "|" + this.mode.getValue() + "|" + this.groundY.getValueInt();
   }

   @Override
   public ConstructionTask createTask() {
      return new ConstructionTask(
         ConstructionTask.Kind.Clear,
         this.area(),
         Map.of(),
         this.mode.getValue() == BuildClear.Mode.Flat,
         this.groundY.getValueInt(),
         false,
         this.autoWalk.getValue(),
         this.scaffold.getValue(),
         this.cleanup.getValue()
      );
   }

   public enum Mode {
      Flat,
      Space;
   }
}

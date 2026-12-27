package Evelyn.client.mod.modules.impl.player;

import Evelyn.client.features.construction.BuildArea;
import Evelyn.client.features.construction.ConstructionTask;
import Evelyn.client.features.construction.ProjectionBlueprint;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class AutoBuilder extends ConstructionModule {
   public final EnumSetting<AutoBuilder.Source> source = this.setting(new EnumSetting<>("Source", AutoBuilder.Source.Projection), "source");
   public final StringSetting material = this.setting(new StringSetting("TemplateMaterial", "minecraft:stone_bricks"), "material");
   public final BooleanSetting clearFirst = this.setting(new BooleanSetting("ClearFirst", false), "clearFirst");

   public AutoBuilder() {
      super("AutoBuilder", "Builds a bounded projection or template with coordinated placement and safe ground routes.", "自动建筑");
   }

   @Override
   public String planFingerprint() {
      return super.planFingerprint() + "|" + this.source.getValue() + "|" + this.material.getValue() + "|" + this.clearFirst.getValue();
   }

   @Override
   public ConstructionTask createTask() {
      BuildArea buildArea = this.area();
      Map map;
      if (this.source.getValue() == AutoBuilder.Source.Projection) {
         map = ProjectionBlueprint.capture(buildArea);
      } else {
         Identifier id = Identifier.tryParse(this.material.getValue().trim());
         if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) {
            throw new IllegalArgumentException("模板材料无效");
         }

         BlockState state2 = ((Block)BuiltInRegistries.BLOCK.getValue(id)).defaultBlockState();
         map = new LinkedHashMap();

         for (BlockPos pos : buildArea.positions()) {
            BlockPos pos2 = pos.immutable();
            boolean isFloor = pos2.getY() == buildArea.min().getY();
            boolean isEdge = pos2.getX() == buildArea.min().getX()
               || pos2.getX() == buildArea.max().getX()
               || pos2.getZ() == buildArea.min().getZ()
               || pos2.getZ() == buildArea.max().getZ();
            boolean isDoorway = pos2.getZ() == buildArea.min().getZ()
               && pos2.getX() == (buildArea.min().getX() + buildArea.max().getX()) / 2
               && pos2.getY() > buildArea.min().getY()
               && pos2.getY() <= buildArea.min().getY() + 2;
            if (isFloor || this.source.getValue() == AutoBuilder.Source.Shell && (pos2.getY() == buildArea.max().getY() || isEdge) && !isDoorway) {
               map.put(pos2, state2);
            }
         }
      }

      return new ConstructionTask(
         ConstructionTask.Kind.Build,
         buildArea,
         map,
         false,
         buildArea.min().getY() - 1,
         this.clearFirst.getValue(),
         this.autoWalk.getValue(),
         this.scaffold.getValue(),
         this.cleanup.getValue()
      );
   }

   public enum Source {
      Projection,
      Platform,
      Shell;
   }
}

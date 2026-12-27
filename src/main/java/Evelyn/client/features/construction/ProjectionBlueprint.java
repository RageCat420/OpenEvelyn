package Evelyn.client.features.construction;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public final class ProjectionBlueprint {
   private ProjectionBlueprint() {
   }

   public static Map<BlockPos, BlockState> capture(BuildArea buildArea) {
      if (!FabricLoader.getInstance().isModLoaded("litematica")) {
         throw new IllegalArgumentException("请安装对应版本 Litematica 并加载、定位投影；或选择内置建筑模板");
      }

      try {
         Class type = Class.forName("fi.dy.masa.litematica.world.SchematicWorldHandler");
         Object schematicWorld = type.getMethod("getSchematicWorld").invoke(null);
         if (schematicWorld == null) {
            throw new IllegalArgumentException("请先加载并放置投影");
         }

         Method method = schematicWorld.getClass().getMethod("getBlockState", BlockPos.class);
         LinkedHashMap map = new LinkedHashMap();

         for (BlockPos pos2 : buildArea.positions()) {
            BlockPos pos = pos2.immutable();
            BlockState state2 = (BlockState)method.invoke(schematicWorld, pos);
            if (!state2.isAir()) {
               map.put(pos, state2);
            }
         }

         return map;
      } catch (InvocationTargetException error) {
         throw new IllegalArgumentException("读取投影失败", error.getCause());
      } catch (ReflectiveOperationException error2) {
         throw new IllegalArgumentException("Litematica 版本接口不兼容", error2);
      }
   }
}

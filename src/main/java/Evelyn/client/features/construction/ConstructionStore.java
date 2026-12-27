package Evelyn.client.features.construction;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

public final class ConstructionStore {
   private ConstructionStore() {
   }

   public static void save(Path path, ConstructionTask constructionTask, String text) throws IOException {
      JsonObject json = new JsonObject();
      json.addProperty("schema", 1);
      json.addProperty("context", text);
      json.addProperty("kind", constructionTask.kind.name());
      json.addProperty("a", ConstructionTask.coordinates(constructionTask.area.min()));
      json.addProperty("b", ConstructionTask.coordinates(constructionTask.area.max()));
      json.addProperty("flatten", constructionTask.flatten);
      json.addProperty("groundY", constructionTask.groundY);
      json.addProperty("clearFirst", constructionTask.clearFirst);
      json.addProperty("autoWalk", constructionTask.autoWalk);
      json.addProperty("scaffold", constructionTask.useScaffold);
      json.addProperty("cleanup", constructionTask.removeScaffold);
      json.addProperty("stage", constructionTask.stage().name());
      json.addProperty("phase", constructionTask.phase().name());
      json.addProperty("completed", constructionTask.completed());
      json.add("blueprint", states(constructionTask.blueprint));
      json.add("temporary", states(constructionTask.temporary()));
      json.add("uncertainTemporary", states(constructionTask.uncertainTemporary()));
      byte[] array = new GsonBuilder().setPrettyPrinting().create().toJson(json).getBytes(StandardCharsets.UTF_8);
      if (array.length > 4194304) {
         throw new IOException("施工记录过大");
      }

      Files.createDirectories(path.getParent());
      Path path2 = path.resolveSibling(path.getFileName() + ".tmp");

      try {
         Files.write(path2, array, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
         Files.move(path2, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } finally {
         Files.deleteIfExists(path2);
      }
   }

   public static ConstructionTask load(Path path, String text) throws IOException {
      if (Files.isRegularFile(path) && Files.size(path) <= 4194304L) {
         try {
            JsonObject json = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            if (json.get("schema").getAsInt() == 1 && json.get("context").getAsString().equals(text)) {
               String text2 = json.get("phase").getAsString();
               if (!text2.equals("Complete") && !text2.equals("Cancelled")) {
                  BuildArea buildArea = BuildArea.between(BuildArea.parse(json.get("a").getAsString()), BuildArea.parse(json.get("b").getAsString()));
                  ConstructionTask constructionTask = new ConstructionTask(
                     ConstructionTask.Kind.valueOf(json.get("kind").getAsString()),
                     buildArea,
                     readStates(json.getAsJsonArray("blueprint")),
                     json.get("flatten").getAsBoolean(),
                     json.get("groundY").getAsInt(),
                     json.get("clearFirst").getAsBoolean(),
                     json.get("autoWalk").getAsBoolean(),
                     json.get("scaffold").getAsBoolean(),
                     json.get("cleanup").getAsBoolean()
                  );
                  constructionTask.restorePaused(
                     ConstructionTask.Stage.valueOf(json.get("stage").getAsString()),
                     json.get("completed").getAsInt(),
                     readStates(json.getAsJsonArray("temporary"))
                  );
                  constructionTask.restoreUncertain(readStates(json.getAsJsonArray("uncertainTemporary")));
                  return constructionTask;
               } else {
                  throw new IllegalArgumentException("该任务已结束，请重新预览");
               }
            } else {
               throw new IllegalArgumentException("施工记录属于其他服务器、维度或游戏账号");
            }
         } catch (RuntimeException error) {
            throw new IOException("施工记录无效：" + error.getMessage(), error);
         }
      } else {
         throw new IOException("没有可恢复记录或文件过大");
      }
   }

   private static JsonArray states(Map<BlockPos, BlockState> map) {
      JsonArray array = new JsonArray();
      map.forEach((blockPos, state2) -> {
         JsonObject json2 = new JsonObject();
         json2.addProperty("pos", ConstructionTask.coordinates(blockPos));
         json2.addProperty("block", BuiltInRegistries.BLOCK.getKey(state2.getBlock()).toString());
         JsonObject json = new JsonObject();

         for (Property property2 : state2.getProperties()) {
            json.addProperty(property2.getName(), value(property2, state2.getValue(property2)));
         }

         json2.add("properties", json);
         array.add(json2);
      });
      return array;
   }

   private static Map<BlockPos, BlockState> readStates(JsonArray array) {
      if (array.size() > 8192) {
         throw new IllegalArgumentException("施工方块列表超限");
      }

      LinkedHashMap map = new LinkedHashMap();

      for (JsonElement json2 : array) {
         JsonObject json = json2.getAsJsonObject();
         Identifier id = Identifier.parse(json.get("block").getAsString());
         if (!BuiltInRegistries.BLOCK.containsKey(id)) {
            throw new IllegalArgumentException("未知方块");
         }

         BlockState state2 = ((Block)BuiltInRegistries.BLOCK.getValue(id)).defaultBlockState();

         for (Entry entry : json.getAsJsonObject("properties").entrySet()) {
            Property property2 = state2.getBlock().getStateDefinition().getProperty((String)entry.getKey());
            if (property2 == null) {
               throw new IllegalArgumentException("未知方块属性");
            }

            state2 = property(state2, property2, ((JsonElement)entry.getValue()).getAsString());
         }

         if (state2.isAir() || map.put(BuildArea.parse(json.get("pos").getAsString()), state2) != null) {
            throw new IllegalArgumentException("重复或空气方块记录");
         }
      }

      return map;
   }

   private static <T extends Comparable<T>> BlockState property(BlockState state2, Property<T> property2, String text) {
      return state2.setValue(property2, property2.getValue(text).orElseThrow(() -> new IllegalArgumentException("无效方块属性")));
   }

   private static String value(Property property2, Comparable comparable) {
      return property2.getName(comparable);
   }
}

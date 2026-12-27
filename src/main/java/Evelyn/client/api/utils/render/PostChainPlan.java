package Evelyn.client.api.utils.render;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record PostChainPlan(List<PostChainPlan.Target> targets, List<PostChainPlan.Pass> passes) {
   public static PostChainPlan parse(JsonObject json) {
      List<PostChainPlan.Target> targets = new ArrayList<>();

      for (JsonElement passElement : json.getAsJsonArray("targets")) {
         if (passElement.isJsonPrimitive()) {
            targets.add(new PostChainPlan.Target(passElement.getAsString(), 0, 0));
         } else {
            JsonObject target = passElement.getAsJsonObject();
            targets.add(
               new PostChainPlan.Target(
                  target.get("name").getAsString(),
                  target.has("width") ? target.get("width").getAsInt() : 0,
                  target.has("height") ? target.get("height").getAsInt() : 0
               )
            );
         }
      }

      List<PostChainPlan.Pass> passes = new ArrayList<>();

      for (JsonElement passElement : json.getAsJsonArray("passes")) {
         JsonObject pass = passElement.getAsJsonObject();
         List<PostChainPlan.Auxiliary> auxiliary = new ArrayList<>();
         if (pass.has("auxtargets")) {
            for (JsonElement element : pass.getAsJsonArray("auxtargets")) {
               JsonObject input = element.getAsJsonObject();
               auxiliary.add(
                  new PostChainPlan.Auxiliary(
                     input.get("name").getAsString(), input.get("id").getAsString(), input.has("bilinear") && input.get("bilinear").getAsBoolean()
                  )
               );
            }
         }

         Map<String, List<Float>> uniforms = new LinkedHashMap<>();
         if (pass.has("uniforms")) {
            for (JsonElement element : pass.getAsJsonArray("uniforms")) {
               JsonObject uniform = element.getAsJsonObject();
               List<Float> values = new ArrayList<>();

               for (JsonElement number : uniform.getAsJsonArray("values")) {
                  values.add(number.getAsFloat());
               }

               uniforms.put(uniform.get("name").getAsString(), List.copyOf(values));
            }
         }

         passes.add(
            new PostChainPlan.Pass(
               pass.get("name").getAsString(),
               pass.get("intarget").getAsString(),
               pass.get("outtarget").getAsString(),
               List.copyOf(auxiliary),
               Map.copyOf(uniforms)
            )
         );
      }

      return new PostChainPlan(List.copyOf(targets), List.copyOf(passes));
   }

   public record Auxiliary(String name, String id, boolean bilinear) {
   }

   public record Pass(String program, String input, String output, List<PostChainPlan.Auxiliary> auxiliary, Map<String, List<Float>> defaults) {
      public Map<String, float[]> parameters(Map<String, float[]> overrides) {
         Map<String, float[]> result = new HashMap<>();
         this.defaults.forEach((name, values) -> {
            float[] data = new float[values.size()];

            for (int i = 0; i < data.length; i++) {
               data[i] = values.get(i);
            }

            result.put(name, data);
         });
         overrides.forEach((name, overrideValues) -> result.put(name, (float[])overrideValues.clone()));
         return result;
      }
   }

   public record Target(String name, int width, int height) {
   }
}

package Evelyn.client.api.utils.render;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PostUniformLayout {
   private static final Pattern UNIFORM = Pattern.compile("(?m)^\\s*uniform\\s+(\\w+)\\s+(\\w+)\\s*(?:=[^;]*)?;");
   private final List<PostUniformLayout.Field> fields;
   private final int size;

   public PostUniformLayout(String fragment) {
      LinkedHashMap<String, String> declarations = new LinkedHashMap<>();
      declarations.put("OutSize", "vec2");
      Matcher matcher = UNIFORM.matcher(fragment);

      while (matcher.find()) {
         if (!matcher.group(1).startsWith("sampler")) {
            declarations.put(matcher.group(2), matcher.group(1));
         }
      }

      List<PostUniformLayout.Field> result = new ArrayList<>();
      int offset = 0;

      for (Entry<String, String> entry : declarations.entrySet()) {
         String type = entry.getValue();

         int count = switch (type) {
            case "float", "int", "bool" -> 1;
            case "vec2", "ivec2" -> 2;
            case "vec3", "ivec3" -> 3;
            case "vec4", "ivec4" -> 4;
            case "mat4" -> 16;
            default -> throw new IllegalArgumentException("Unsupported post uniform type " + type);
         };
         int alignment = count >= 3 ? 16 : count * 4;
         offset = align(offset, alignment);
         result.add(new PostUniformLayout.Field(type, entry.getKey(), offset, count));
         offset += count * 4;
      }

      this.fields = List.copyOf(result);
      this.size = align(offset, 16);
   }

   private static int align(int n, int alignment) {
      return (n + alignment - 1) / alignment * alignment;
   }

   public List<PostUniformLayout.Field> fields() {
      return this.fields;
   }

   public int size() {
      return this.size;
   }

   public String block() {
      StringBuilder result = new StringBuilder("layout(std140) uniform FlowerPost {\n");

      for (PostUniformLayout.Field field : this.fields) {
         result.append("    ").append(field.type).append(' ').append(field.name).append(";\n");
      }

      return result.append("};\n").toString();
   }

   public String fragment(String original) {
      Matcher matcher = UNIFORM.matcher(original);
      StringBuilder result = new StringBuilder();

      while (matcher.find()) {
         matcher.appendReplacement(result, matcher.group(1).startsWith("sampler") ? matcher.group() : "");
      }

      matcher.appendTail(result);
      String source = result.toString().replace("\ufeff", "").replaceFirst("(?m)^\\s*#version\\s+\\d+(?:[ \\t]+(?:core|compatibility|es))?[ \\t]*", "");
      source = source.replaceAll("\\bvarying\\b", "in").replaceAll("\\btexture2D\\s*\\(", "texture(");
      String output = "";
      if (source.contains("gl_FragColor")) {
         source = source.replace("gl_FragColor", "flowerFragColor");
         output = "out vec4 flowerFragColor;\n";
      }

      return "#version 330 core\n" + this.block() + output + source;
   }

   public String vertex() {
      return "#version 330 core\n"
         + this.block()
         + "out vec2 texCoord;\nout vec2 oneTexel;\nout vec2 v_TexCoord;\nout vec2 v_OneTexel;\nout vec2 vUv;\nvoid main() {\n    vec2 uv = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);\n    gl_Position = vec4(uv * 2.0 - 1.0, 0.0, 1.0);\n    texCoord = uv; v_TexCoord = uv;\n    vUv = uv;\n    oneTexel = 1.0 / OutSize; v_OneTexel = oneTexel;\n}\n";
   }

   public byte[] pack(Map<String, float[]> values) {
      ByteBuffer bytes = ByteBuffer.allocate(this.size).order(ByteOrder.nativeOrder());

      for (PostUniformLayout.Field field : this.fields) {
         float[] uniformValues = values.get(field.name);
         if (uniformValues != null) {
            if (uniformValues.length != field.components) {
               throw new IllegalArgumentException("Uniform " + field.name + " requires " + field.components + " components");
            }

            for (int i = 0; i < uniformValues.length; i++) {
               int position = field.offset + i * 4;
               if (field.integer()) {
                  bytes.putInt(position, (int)uniformValues[i]);
               } else {
                  bytes.putFloat(position, uniformValues[i]);
               }
            }
         }
      }

      return bytes.array();
   }

   public record Field(String type, String name, int offset, int components) {
      public boolean integer() {
         return this.type.equals("int") || this.type.equals("bool") || this.type.startsWith("ivec");
      }
   }
}

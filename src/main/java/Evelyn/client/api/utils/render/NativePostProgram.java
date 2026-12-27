package Evelyn.client.api.utils.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DynamicUniformStorage;
import net.minecraft.client.renderer.DynamicUniformStorage.DynamicUniform;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

public final class NativePostProgram implements AutoCloseable {
   private final PostUniformLayout layout;
   private final Map<String, float[]> defaults = new HashMap<>();
   private final RenderPipeline pipeline;
   private final List<String> samplers;
   private final DynamicUniformStorage<NativePostProgram.Payload> uniforms;

   public NativePostProgram(String name) throws IOException {
      this(Identifier.parse(name));
   }

   public NativePostProgram(Identifier id) throws IOException {
      this(id.withPath("shaders/program/" + id.getPath()), id.getNamespace().equals("minecraft") ? id.getPath() : id.getNamespace() + "_" + id.getPath(), true);
   }

   public NativePostProgram(Identifier source, String outputName, boolean blendPass) throws IOException {
      String name = source.getPath();
      ResourceManager resources = Minecraft.getInstance().getResourceManager();

      String original;
      try (BufferedReader reader = resources.openAsReader(source.withPath(name + ".fsh"))) {
         original = new String(reader.lines().collect(Collectors.joining("\n")));
      }

      this.layout = new PostUniformLayout(original);

      JsonObject description;
      try (BufferedReader reader = resources.openAsReader(source.withPath(name + ".json"))) {
         description = JsonParser.parseReader(reader).getAsJsonObject();
      }

      for (JsonElement entry : description.getAsJsonArray("uniforms")) {
         JsonObject uniform = entry.getAsJsonObject();
         JsonArray values = uniform.getAsJsonArray("values");
         float[] data = new float[values.size()];

         for (int i = 0; i < data.length; i++) {
            data[i] = values.get(i).getAsFloat();
         }

         this.defaults.put(uniform.get("name").getAsString(), data);
      }

      List<String> names = new ArrayList<>();
      Builder builder = RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("flower", "pipeline/post/" + name))
         .withVertexShader(Identifier.fromNamespaceAndPath("flower", "core/post/" + outputName))
         .withFragmentShader(Identifier.fromNamespaceAndPath("flower", "core/post/" + outputName))
         .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
         .withCull(false)
         .withDepthStencilState(Optional.empty())
         .withUniform("FlowerPost", UniformType.UNIFORM_BUFFER);
      if (description.has("samplers")) {
         for (JsonElement sampler : description.getAsJsonArray("samplers")) {
            String key = sampler.getAsJsonObject().get("name").getAsString();
            names.add(key);
            builder.withSampler(key);
         }
      }

      this.samplers = List.copyOf(names);
      JsonObject blend = description.getAsJsonObject("blend");
      if (blend != null && blendPass) {
         if (!blend.get("func").getAsString().equals("add")) {
            throw new IllegalArgumentException("Unsupported post blend equation");
         }

         String blendSource = blend.get("srcrgb").getAsString();
         String destination = blend.get("dstrgb").getAsString();
         BlendFunction function;
         if (blendSource.equals("one") && destination.equals("zero")) {
            function = new BlendFunction(SourceFactor.ONE, DestFactor.ZERO);
         } else {
            if (!blendSource.equals("srcalpha") || !destination.equals("1-srcalpha")) {
               throw new IllegalArgumentException("Unsupported post blend factors " + blendSource + " / " + destination);
            }

            function = new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA);
         }

         builder.withColorTargetState(new ColorTargetState(function));
      } else {
         builder.withColorTargetState(new ColorTargetState(Optional.empty(), 15));
      }

      this.pipeline = builder.build();
      this.uniforms = new DynamicUniformStorage("FlowerClient post " + name, this.layout.size(), 16);
   }

   public void draw(
      RenderTarget source, RenderTarget output, Map<String, float[]> parameters, Map<String, GpuTextureView> textures, Map<String, Boolean> bilinear
   ) {
      RenderSystem.assertOnRenderThread();
      if (source.getColorTexture() == output.getColorTexture()) {
         throw new IllegalArgumentException("Post pass cannot sample its output attachment");
      }

      Map<String, float[]> values = new HashMap<>(this.defaults);
      values.putAll(parameters);
      values.put("OutSize", new float[]{output.width, output.height});
      values.put("InSize", new float[]{source.width, source.height});
      GpuBufferSlice payload = this.uniforms.writeUniform(new NativePostProgram.Payload(this.layout.pack(values)));
      RenderPass pass = RenderSystem.getDevice()
         .createCommandEncoder()
         .createRenderPass(() -> "FlowerClient post pass", output.getColorTextureView(), OptionalInt.of(0));

      try {
         pass.setPipeline(this.pipeline);
         pass.setUniform("FlowerPost", payload);
         ScreenEffectBounds.apply(pass, output.width, output.height);

         for (String key : this.samplers) {
            GpuTextureView texture = key.equals("DiffuseSampler") ? source.getColorTextureView() : textures.get(key);
            if (texture == null) {
               throw new IllegalArgumentException("Missing post sampler " + key);
            }

            if (texture.texture() == output.getColorTexture()) {
               throw new IllegalArgumentException("Post sampler aliases output attachment: " + key);
            }

            GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(bilinear.getOrDefault(key, false) ? FilterMode.LINEAR : FilterMode.NEAREST);
            pass.bindTexture(key, texture, sampler);
         }

         pass.draw(0, 3);
      } catch (Throwable error) {
         if (pass != null) {
            try {
               pass.close();
            } catch (Throwable error2) {
               error.addSuppressed(error2);
            }
         }

         throw error;
      }

      if (pass != null) {
         pass.close();
      }
   }

   public void endFrame() {
      this.uniforms.endFrame();
   }

   @Override
   public void close() {
      this.uniforms.close();
   }

   private record Payload(byte[] data) implements DynamicUniform {
      public void write(ByteBuffer target) {
         target.put(this.data);
      }

      @Override
      public boolean equals(Object other) {
         return other instanceof NativePostProgram.Payload p && Arrays.equals(this.data, p.data);
      }

      @Override
      public int hashCode() {
         return Arrays.hashCode(this.data);
      }
   }
}

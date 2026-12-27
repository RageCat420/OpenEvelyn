package Evelyn.client.api.utils.render;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class NativePostEffect implements AutoCloseable {
   private static final Set<NativePostEffect> LIVE = Collections.newSetFromMap(new IdentityHashMap<>());
   private final Identifier resource;
   private final Map<String, float[]> parameters = new HashMap<>();
   private final Map<String, NativePostProgram> programs = new HashMap<>();
   private final Map<String, RenderTarget> targets = new HashMap<>();
   private PostChainPlan plan;
   private boolean closed;

   public NativePostEffect(Identifier resource) {
      this.resource = resource;
      LIVE.add(this);
   }

   public static NativePostEffect of(String name) {
      return new NativePostEffect(Identifier.withDefaultNamespace("shaders/post/" + name + ".json"));
   }

   public void setUniformValue(String name, float... values) {
      this.parameters.put(name, (float[])values.clone());
   }

   public Map<String, float[]> snapshot() {
      Map<String, float[]> result = new HashMap<>();
      this.parameters.forEach((key, floatValues) -> result.put(key, (float[])floatValues.clone()));
      return result;
   }

   public RenderTarget process(RenderTarget input) {
      return this.process(Map.of("bufIn", input), this.snapshot());
   }

   public RenderTarget process(Map<String, RenderTarget> external, Map<String, float[]> parameters) {
      RenderSystem.assertOnRenderThread();
      if (this.closed) {
         throw new IllegalStateException("Closed post effect " + this.resource);
      }

      try {
         Minecraft client = Minecraft.getInstance();
         RenderTarget main = client.getMainRenderTarget();
         if (this.plan == null) {
            try (BufferedReader reader = client.getResourceManager().openAsReader(this.resource)) {
               this.plan = PostChainPlan.parse(JsonParser.parseReader(reader).getAsJsonObject());
            }
         }

         for (PostChainPlan.Target target : this.plan.targets()) {
            int w = target.width() > 0 ? target.width() : main.width;
            int h = target.height() > 0 ? target.height() : main.height;
            RenderTarget buffer = this.targets.get(target.name());
            if (buffer == null) {
               RenderTarget renderTarget = new TextureTarget("FlowerClient " + this.resource + " / " + target.name(), w, h, false);
               this.targets.put(target.name(), renderTarget);
               RenderSystem.getDevice().createCommandEncoder().clearColorTexture(renderTarget.getColorTexture(), 0);
            } else if (buffer.width != w || buffer.height != h) {
               buffer.resize(w, h);
               RenderSystem.getDevice().createCommandEncoder().clearColorTexture(buffer.getColorTexture(), 0);
            }
         }

         Map<String, RenderTarget> buffers = new HashMap<>(this.targets);
         buffers.put("minecraft:main", main);
         buffers.put("bufIn", main);
         buffers.putAll(external);
         RenderTarget result = main;

         for (PostChainPlan.Pass pass : this.plan.passes()) {
            RenderTarget source = Objects.requireNonNull(buffers.get(pass.input()), "Missing input " + pass.input());
            RenderTarget output = Objects.requireNonNull(buffers.get(pass.output()), "Missing output " + pass.output());
            if (pass.program().equals("blit")) {
               if (source.getColorTexture() != output.getColorTexture()) {
                  RenderSystem.getDevice().createCommandEncoder().clearColorTexture(output.getColorTexture(), 0);
                  NativeCompositor.copy(source, output);
               }
            } else {
               NativePostProgram program = this.programs.get(pass.program());
               if (program == null) {
                  program = new NativePostProgram(Identifier.parse(pass.program()));
                  this.programs.put(pass.program(), program);
               }

               Map<String, GpuTextureView> textures = new HashMap<>();
               Map<String, Boolean> filters = new HashMap<>();

               for (PostChainPlan.Auxiliary auxiliary : pass.auxiliary()) {
                  RenderTarget buffer = buffers.get(auxiliary.id());
                  GpuTextureView view = buffer != null
                     ? buffer.getColorTextureView()
                     : client.getTextureManager()
                        .getTexture(Identifier.parse(auxiliary.id()).withPath(path -> "textures/effect/" + path + ".png"))
                        .getTextureView();
                  textures.put(auxiliary.name(), view);
                  filters.put(auxiliary.name(), auxiliary.bilinear());
               }

               program.draw(source, output, pass.parameters(parameters), textures, filters);
            }

            result = output;
         }

         return result;
      } catch (IOException exception) {
         throw new IllegalStateException("Unable to load post effect " + this.resource, exception);
      }
   }

   public void render(float partialTick) {
      RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
      RenderTarget output = this.process(Map.of(), this.snapshot());
      if (output != main) {
         NativeCompositor.overlay(output, main.getColorTextureView(), true);
      }
   }

   private void invalidate() {
      this.programs.values().forEach(NativePostProgram::close);
      this.programs.clear();
      this.targets.values().forEach(RenderTarget::destroyBuffers);
      this.targets.clear();
      this.plan = null;
   }

   public static void invalidateAll() {
      for (NativePostEffect effect : List.copyOf(LIVE)) {
         effect.invalidate();
      }
   }

   public static void endFrameAll() {
      for (NativePostEffect effect : List.copyOf(LIVE)) {
         effect.programs.values().forEach(NativePostProgram::endFrame);
      }
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.invalidate();
         LIVE.remove(this);
         this.closed = true;
      }
   }
}

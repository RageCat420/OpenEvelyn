package Evelyn.client.api.utils.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class NativeSurfaceProgram {
   private static final Set<NativeSurfaceProgram> LIVE = Collections.newSetFromMap(new IdentityHashMap<>());
   private final Identifier source;
   private final String outputName;
   private NativePostProgram program;
   private RenderTarget buffer;

   public NativeSurfaceProgram(String source, String outputName) {
      this.source = Identifier.parse(source);
      this.outputName = outputName;
      LIVE.add(this);
   }

   public RenderTarget draw(Map<String, float[]> parameters) {
      RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
      if (this.buffer == null) {
         this.buffer = new TextureTarget("FlowerClient procedural GUI " + this.outputName, main.width, main.height, false);
      } else if (this.buffer.width != main.width || this.buffer.height != main.height) {
         this.buffer.resize(main.width, main.height);
      }

      try {
         if (this.program == null) {
            this.program = new NativePostProgram(this.source, this.outputName, false);
         }

         Map<String, float[]> values = new HashMap<>(parameters);
         values.put("InputResolution", new float[]{main.width, main.height});
         values.put("resolution", new float[]{main.width, main.height});
         this.program.draw(main, this.buffer, values, Map.of(), Map.of());
         return this.buffer;
      } catch (IOException e) {
         throw new IllegalStateException("Unable to load GUI shader " + this.source, e);
      }
   }

   private void invalidate() {
      if (this.program != null) {
         this.program.close();
         this.program = null;
      }

      if (this.buffer != null) {
         this.buffer.destroyBuffers();
         this.buffer = null;
      }
   }

   public static void invalidateAll() {
      LIVE.forEach(NativeSurfaceProgram::invalidate);
   }

   public static void endFrameAll() {
      for (NativeSurfaceProgram surface : LIVE) {
         if (surface.program != null) {
            surface.program.endFrame();
         }
      }
   }
}

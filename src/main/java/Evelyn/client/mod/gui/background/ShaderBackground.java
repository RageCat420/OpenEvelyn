package Evelyn.client.mod.gui.background;

import Evelyn.client.api.utils.render.GuiDrawing;
import Evelyn.client.api.utils.render.NativeGuiPostState;
import Evelyn.client.api.utils.render.NativeSurfaceProgram;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2f;

public final class ShaderBackground {
   private static final ShaderBackground INSTANCE = new ShaderBackground();
   private final NativeSurfaceProgram program = new NativeSurfaceProgram("flower:shaders/core/procedural_background", "flower_procedural_background");
   private long startTime;

   private ShaderBackground() {
   }

   public static ShaderBackground getInstance() {
      return INSTANCE;
   }

   public void init() {
      if (this.startTime == 0L) {
         this.startTime = System.currentTimeMillis();
      }
   }

   public void render(GuiGraphicsExtractor context) {
      GuiDrawing.bind(context);
      this.init();
      Minecraft client = Minecraft.getInstance();
      int width = client.getWindow().getGuiScaledWidth();
      int height = client.getWindow().getGuiScaledHeight();
      float time = (float)(System.currentTimeMillis() - this.startTime) / 1000.0F;
      NativeGuiPostState.submit(0, 0, width, height, new Matrix3x2f(), () -> this.program.draw(Map.of("time", new float[]{time})), false);
   }
}

package Evelyn.asm.accessors;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GameRenderer.class)
public interface IGameRenderer {
   @Invoker("renderItemInHand")
   void IRenderHand(CameraRenderState cameraRenderState, float partialTick, Matrix4fc matrix4fc);
}

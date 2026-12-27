package Evelyn.visual.mixin;

import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.ui.prism.PrismNative;
import java.awt.Color;
import org.joml.Matrix3x2fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "Evelyn.client.mod.gui.windows.WindowBase", remap = false)
abstract class PrismLegacyWindowMixin {
   @Redirect(
      method = "render",
      at = @At(value = "INVOKE", target = "LEvelyn/client/api/utils/render/Render2DUtil;drawRect(Lorg/joml/Matrix3x2fc;FFFFI)V"),
      require = 1
   )
   private void prism$paint0(Matrix3x2fc matrix3x2fc, float var2, float var3, float var4, float var5, int var6) {
      Render2DUtil.drawRect(matrix3x2fc, var2, var3, var4, var5, MenuThemes.prismForScreen() ? PrismNative.materialColor(var6) : var6);
   }

   @Redirect(
      method = "render",
      at = @At(value = "INVOKE", target = "LEvelyn/client/api/utils/render/Render2DUtil;drawRect(Lorg/joml/Matrix3x2fc;FFFFLjava/awt/Color;)V"),
      require = 1
   )
   private void prism$paint1(Matrix3x2fc matrix3x2fc, float var2, float var3, float var4, float var5, Color color) {
      Render2DUtil.drawRect(matrix3x2fc, var2, var3, var4, var5, MenuThemes.prismForScreen() ? new Color(PrismNative.materialColor(color.getRGB()), true) : color);
   }

   @Redirect(
      method = "render",
      at = @At(
         value = "INVOKE",
         target = "LEvelyn/client/api/utils/render/Render2DUtil;drawRectWithOutline(Lorg/joml/Matrix3x2fc;FFFFLjava/awt/Color;Ljava/awt/Color;)V"
      ),
      require = 1
   )
   private void prism$paint2(Matrix3x2fc matrix3x2fc, float var2, float var3, float var4, float var5, Color color, Color color2) {
      Render2DUtil.drawRectWithOutline(
         matrix3x2fc,
         var2,
         var3,
         var4,
         var5,
         MenuThemes.prismForScreen() ? new Color(PrismNative.materialColor(color.getRGB()), true) : color,
         MenuThemes.prismForScreen() ? new Color(color2.getRGB() & 0xFF000000 | 8942495, true) : color2
      );
   }
}

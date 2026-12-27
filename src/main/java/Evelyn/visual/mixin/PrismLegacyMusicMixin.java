package Evelyn.visual.mixin;

import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.ui.prism.PrismNative;
import java.awt.Color;
import org.joml.Matrix3x2fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "Evelyn.client.mod.gui.music.MusicPlayerScreen", remap = false)
abstract class PrismLegacyMusicMixin {
   @Redirect(
      method = {"extractRenderState", "renderSidebar", "renderBottomControlBar", "drawSearchField", "renderMainContent"},
      at = @At(value = "INVOKE", target = "LEvelyn/client/api/utils/render/Render2DUtil;drawRect(Lorg/joml/Matrix3x2fc;FFFFI)V"),
      require = 1
   )
   private void prism$paint0(Matrix3x2fc matrix3x2fc, float var2, float var3, float var4, float var5, int var6) {
      Render2DUtil.drawRect(matrix3x2fc, var2, var3, var4, var5, MenuThemes.prismForScreen() ? PrismNative.materialColor(var6) : var6);
   }

   @Redirect(
      method = {
            "drawHistoryChips",
            "drawLoginDialog",
            "drawSearchField",
            "drawSongTable",
            "drawUserTable",
            "extractRenderState",
            "renderBottomControlBar",
            "renderSidebar"
      },
      at = @At(value = "INVOKE", target = "LEvelyn/client/api/utils/render/Render2DUtil;drawRoundedRect(Lorg/joml/Matrix3x2fc;FFFFFLjava/awt/Color;)V"),
      require = 1
   )
   private void prism$paint1(Matrix3x2fc matrix3x2fc, float var2, float var3, float var4, float var5, float var6, Color color) {
      Render2DUtil.drawRoundedRect(
         matrix3x2fc, var2, var3, var4, var5, var6, MenuThemes.prismForScreen() ? new Color(PrismNative.materialColor(color.getRGB()), true) : color
      );
   }
}

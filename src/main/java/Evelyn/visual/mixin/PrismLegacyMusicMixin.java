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
   private void prism$paint0(Matrix3x2fc matrix3x2fc, float x, float y, float width, float height, int color) {
      Render2DUtil.drawRect(matrix3x2fc, x, y, width, height, MenuThemes.prismForScreen() ? PrismNative.materialColor(color) : color);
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
   private void prism$paint1(Matrix3x2fc matrix3x2fc, float x, float y, float width, float height, float radius, Color color) {
      Render2DUtil.drawRoundedRect(
         matrix3x2fc, x, y, width, height, radius, MenuThemes.prismForScreen() ? new Color(PrismNative.materialColor(color.getRGB()), true) : color
      );
   }
}

package Evelyn.client.mod.gui.repository;

import Evelyn.client.api.utils.render.GuiOpacity;
import Evelyn.client.mod.modules.Module;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class RepositoryCategoryIcons {
   private static final Map<Module.Category, Identifier> TEXTURES = new EnumMap<>(Module.Category.class);

   private RepositoryCategoryIcons() {
   }

   public static void draw(GuiGraphicsExtractor context, Module.Category category, int x, int y) {
      context.blit(
         RenderPipelines.GUI_TEXTURED,
         TEXTURES.get(category),
         x,
         y,
         0.0F,
         0.0F,
         8,
         8,
         64,
         64,
         64,
         64,
         GuiOpacity.apply(-1)
      );
   }

   static {
      for (Module.Category category : Module.Category.values()) {
         TEXTURES.put(category, Identifier.fromNamespaceAndPath("flower", "textures/gui/repository/" + category.name().toLowerCase(Locale.ROOT) + ".png"));
      }
   }
}

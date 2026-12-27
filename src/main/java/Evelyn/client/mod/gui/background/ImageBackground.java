package Evelyn.client.mod.gui.background;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public final class ImageBackground {
   private static final ImageBackground INSTANCE = new ImageBackground();
   private static final String DEFAULT_IMAGE = "/assets/flower/textures/gui/background.png";
   private Identifier texture;
   private int imageWidth;
   private int imageHeight;
   private boolean attempted;

   private ImageBackground() {
   }

   public static ImageBackground getInstance() {
      return INSTANCE;
   }

   private void load() {
      this.attempted = true;
      Minecraft client = Minecraft.getInstance();
      Path customImage = client.gameDirectory.toPath().resolve("lyrae").resolve("background.png");
      if (Files.isRegularFile(customImage)) {
         try {
            try (InputStream stream = Files.newInputStream(customImage)) {
               this.register(client, stream);
            }

            return;
         } catch (Exception exception) {
            System.err.println("[FlowerClient] Could not load menu background.png; using bundled image");
         }
      }

      try (InputStream stream = ImageBackground.class.getResourceAsStream("/assets/flower/textures/gui/background.png")) {
         if (stream != null) {
            this.register(client, stream);
         }
      } catch (Exception exception) {
         System.err.println("[FlowerClient] Could not load bundled menu image: " + exception.getMessage());
      }
   }

   private void register(Minecraft client, InputStream stream) throws Exception {
      NativeImage image = NativeImage.read(stream);
      DynamicTexture uploaded = new DynamicTexture(() -> "FlowerClient dynamic image", image);

      try {
         Identifier id = Identifier.fromNamespaceAndPath("flower", "dynamic/main_menu_image");
         client.getTextureManager().register(id, uploaded);
         this.imageWidth = image.getWidth();
         this.imageHeight = image.getHeight();
         this.texture = id;
      } catch (Exception exception) {
         uploaded.close();
         throw exception;
      }
   }

   public void render(GuiGraphicsExtractor context, int width, int height) {
      if (width > 0 && height > 0) {
         if (!this.attempted) {
            this.load();
         }

         if (this.texture == null) {
            context.fillGradient(0, 0, width, height, -16250088, -15265750);
         } else {
            float scale = Math.max((float)width / this.imageWidth, (float)height / this.imageHeight);
            int regionWidth = Math.max(1, Math.min(this.imageWidth, Math.round(width / scale)));
            int regionHeight = Math.max(1, Math.min(this.imageHeight, Math.round(height / scale)));
            float u = (this.imageWidth - regionWidth) / 2.0F;
            float v = (this.imageHeight - regionHeight) / 2.0F;
            context.blit(RenderPipelines.GUI_TEXTURED, this.texture, 0, 0, u, v, width, height, regionWidth, regionHeight, this.imageWidth, this.imageHeight);
         }
      }
   }
}

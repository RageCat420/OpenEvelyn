package Evelyn.client.mod.modules.impl.hud;

import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.blaze3d.systems.RenderSystem;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.stream.ImageInputStream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

public class GifHud extends Module implements HudElement {
   public static GifHud INSTANCE;
   private int elementX = 20;
   private int elementY = 20;
   private HudElement.AlignMode alignMode = HudElement.AlignMode.LEFT;
   public final EnumSetting<GifHud.GifMode> mode = this.add(new EnumSetting<>("Mode", GifHud.GifMode.cat).injectTask(this::loadGif));
   public final SliderSetting size = this.add(
      new SliderSetting(
         "WidthSize",
         100.0,
         50.0,
         500.0,
         1.0
      )
   );
   private final List<GifHud.FrameData> list = new ArrayList<>();
   private boolean loaded = false;
   private int gifWidth = 100;
   private int gifHeight = 100;
   private int totalDurationMs = 0;

   public GifHud() {
      super("AnimatedGif", Module.Category.HUD);
      this.setChinese("屏幕动图");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      if (!this.loaded) {
         this.loadGif();
      }
   }

   @Override
   public void onDisable() {
      this.releaseFrames();
      this.loaded = false;
   }

   private void releaseFrames() {
      if (mc != null && mc.getTextureManager() != null) {
         for (GifHud.FrameData frame : this.list) {
            mc.getTextureManager().release(frame.textureId);
         }
      }

      this.list.clear();
      this.totalDurationMs = 0;
   }

   private void loadGif() {
      if (mc != null && mc.getResourceManager() != null && mc.getTextureManager() != null) {
         if (!RenderSystem.isOnRenderThread()) {
            mc.execute(this::loadGif);
         } else {
            this.loaded = true;
            this.releaseFrames();

            try {
               String currentFileName = this.mode.getValue().getFileName();
               Identifier gifId = Identifier.fromNamespaceAndPath("alienclient", "gif/" + currentFileName);
               Optional<Resource> resourceOpt = mc.getResourceManager().getResource(gifId);
               if (resourceOpt.isEmpty()) {
                  System.out.println("[GifHud] 未找到 GIF: " + currentFileName);
               } else {
                  try (
                     InputStream is = resourceOpt.get().open();
                     ImageInputStream iis = ImageIO.createImageInputStream(is);
                  ) {
                     Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName("gif");
                     if (readers.hasNext()) {
                        ImageReader reader = readers.next();
                        reader.setInput(iis, false);
                        int numFrames = reader.getNumImages(true);
                        BufferedImage masterCanvas = null;
                        Graphics2D g2d = null;
                        BufferedImage backupCanvas = null;

                        for (int i = 0; i < numFrames; i++) {
                           BufferedImage rawFrame = reader.read(i);
                           IIOMetadata metadata = reader.getImageMetadata(i);
                           Node root = metadata.getAsTree(metadata.getNativeMetadataFormatName());
                           int offsetX = 0;
                           int offsetY = 0;
                           int delayTime = 10;
                           String disposalMethod = "none";
                           NodeList children = root.getChildNodes();

                           for (int j = 0; j < children.getLength(); j++) {
                              Node node = children.item(j);
                              if (node.getNodeName().equalsIgnoreCase("ImageDescriptor")) {
                                 NamedNodeMap attrs = node.getAttributes();
                                 offsetX = Integer.parseInt(attrs.getNamedItem("imageLeftPosition").getNodeValue());
                                 offsetY = Integer.parseInt(attrs.getNamedItem("imageTopPosition").getNodeValue());
                                 if (masterCanvas == null) {
                                    this.gifWidth = Integer.parseInt(attrs.getNamedItem("imageWidth").getNodeValue()) + offsetX;
                                    this.gifHeight = Integer.parseInt(attrs.getNamedItem("imageHeight").getNodeValue()) + offsetY;
                                 }
                              } else if (node.getNodeName().equalsIgnoreCase("GraphicControlExtension")) {
                                 NamedNodeMap attrs = node.getAttributes();
                                 disposalMethod = attrs.getNamedItem("disposalMethod").getNodeValue();
                                 delayTime = Integer.parseInt(attrs.getNamedItem("delayTime").getNodeValue());
                              }
                           }

                           int frameDelayMs = delayTime == 0 ? 100 : delayTime * 10;
                           if (masterCanvas == null) {
                              this.gifWidth = Math.max(this.gifWidth, rawFrame.getWidth());
                              this.gifHeight = Math.max(this.gifHeight, rawFrame.getHeight());
                              masterCanvas = new BufferedImage(this.gifWidth, this.gifHeight, 2);
                              g2d = masterCanvas.createGraphics();
                              g2d.setBackground(new Color(0, 0, 0, 0));
                           }

                           if (disposalMethod.equals("restoreToPrevious")) {
                              backupCanvas = new BufferedImage(this.gifWidth, this.gifHeight, 2);
                              Graphics2D bg = backupCanvas.createGraphics();
                              bg.drawImage(masterCanvas, 0, 0, null);
                              bg.dispose();
                           }

                           g2d.drawImage(rawFrame, offsetX, offsetY, null);
                           NativeImage nativeImage = new NativeImage(Format.RGBA, this.gifWidth, this.gifHeight, false);

                           for (int x = 0; x < this.gifWidth; x++) {
                              for (int y = 0; y < this.gifHeight; y++) {
                                 int argb = masterCanvas.getRGB(x, y);
                                 int a = argb >> 24 & 0xFF;
                                 int r = argb >> 16 & 0xFF;
                                 int g = argb >> 8 & 0xFF;
                                 int b = argb & 0xFF;
                                 int abgr = a << 24 | b << 16 | g << 8 | r;
                                 nativeImage.setPixelABGR(x, y, abgr);
                              }
                           }

                           Identifier frameId = Identifier.fromNamespaceAndPath(
                              "alienclient", "dyn_gif_" + currentFileName.replace(".gif", "") + "_" + i + "_" + System.currentTimeMillis()
                           );
                           mc.getTextureManager().register(frameId, new DynamicTexture(() -> "FlowerClient dynamic image", nativeImage));
                           this.list.add(new GifHud.FrameData(frameId, frameDelayMs));
                           this.totalDurationMs += frameDelayMs;
                           if (disposalMethod.equals("restoreToBackgroundColor")) {
                              g2d.setComposite(AlphaComposite.Clear);
                              g2d.fillRect(offsetX, offsetY, rawFrame.getWidth(), rawFrame.getHeight());
                              g2d.setComposite(AlphaComposite.SrcOver);
                           } else if (disposalMethod.equals("restoreToPrevious") && backupCanvas != null) {
                              g2d.setComposite(AlphaComposite.Clear);
                              g2d.fillRect(0, 0, this.gifWidth, this.gifHeight);
                              g2d.setComposite(AlphaComposite.SrcOver);
                              g2d.drawImage(backupCanvas, 0, 0, null);
                           }
                        }

                        if (g2d != null) {
                           g2d.dispose();
                        }

                        System.out.println("[GifHud] 解析完毕！共 " + numFrames + " 帧。");
                        return;
                     }
                  }
               }
            } catch (Exception e) {
               e.printStackTrace();
               System.out.println("[GifHud] GIF解析严重失败！");
               this.loaded = false;
            }
         }
      }
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
      this.renderElement(drawContext, tickDelta);
   }

   @Override
   public void renderElement(GuiGraphicsExtractor context, float tickDelta) {
      if (!this.loaded) {
         this.loadGif();
      }

      if (mc.player != null && mc.level != null && !this.list.isEmpty() && this.totalDurationMs != 0) {
         int drawW = this.size.getValueInt();
         int drawH = (int)(drawW * ((float)this.gifHeight / this.gifWidth));
         int x = this.getElementX();
         int y = this.getElementY();
         long currentTimeInLoop = System.currentTimeMillis() % this.totalDurationMs;
         long timeAccumulator = 0L;
         Identifier currentTexture = this.list.get(0).textureId;

         for (GifHud.FrameData frame : this.list) {
            timeAccumulator += frame.delayMs;
            if (currentTimeInLoop < timeAccumulator) {
               currentTexture = frame.textureId;
               break;
            }
         }

         context.blit(currentTexture, x, y, 0, 0, drawW, drawH, drawW, drawH);
      }
   }

   @Override
   public String getElementName() {
      return this.getChinese() != null ? this.getChinese() : this.getName();
   }

   @Override
   public int getElementX() {
      return this.alignMode == HudElement.AlignMode.RIGHT ? this.elementX - this.getElementWidth() : this.elementX;
   }

   @Override
   public void setElementX(int x) {
      this.elementX = this.alignMode == HudElement.AlignMode.RIGHT ? x + this.getElementWidth() : x;
   }

   @Override
   public int getElementY() {
      return this.elementY;
   }

   @Override
   public void setElementY(int y) {
      this.elementY = y;
   }

   @Override
   public int getElementWidth() {
      return this.size.getValueInt();
   }

   @Override
   public int getElementHeight() {
      return (int)(this.size.getValueInt() * ((float)this.gifHeight / this.gifWidth));
   }

   @Override
   public boolean isElementVisible() {
      return this.isOn();
   }

   @Override
   public HudElement.AlignMode getAlignMode() {
      return this.alignMode;
   }

   @Override
   public void setAlignMode(HudElement.AlignMode mode) {
      if (mode != this.alignMode) {
         if (mode == HudElement.AlignMode.RIGHT && this.alignMode == HudElement.AlignMode.LEFT) {
            this.elementX = this.elementX + this.getElementWidth();
         } else if (mode == HudElement.AlignMode.LEFT && this.alignMode == HudElement.AlignMode.RIGHT) {
            this.elementX = this.elementX - this.getElementWidth();
         }

         this.alignMode = mode;
      }
   }

   @Override
   public int getRightAnchorX() {
      return this.alignMode == HudElement.AlignMode.RIGHT ? this.elementX : this.elementX + this.getElementWidth();
   }

   @Override
   public void setRightAnchorX(int rightX) {
      this.elementX = this.alignMode == HudElement.AlignMode.RIGHT ? rightX : rightX - this.getElementWidth();
   }

   @Override
   public String flowerConfigClassId() {
      return "GifHud";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else {
         return this.size == setting ? "size" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private static class FrameData {
      Identifier textureId;
      int delayMs;

      FrameData(Identifier textureId, int delayMs) {
         this.textureId = textureId;
         this.delayMs = delayMs;
      }
   }

   public enum GifMode {
      cat("cat.gif"),
      kou("kou.gif"),
      kiss_cum("kiss_cum.gif"),
      shazi("shazi.gif");

      private final String fileName;

      GifMode(String fileName) {
         this.fileName = fileName;
      }

      public String getFileName() {
         return this.fileName;
      }
   }
}

package Evelyn.client.mod.modules.impl.hud;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.render.GuiQuadBatch;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.core.Manager;
import Evelyn.client.core.impl.BlurManager;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.misc.Punctuation;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix3x2fc;

public class MiniMap extends Module implements HudElement {
   public static MiniMap INSTANCE;
   private int hudX = 10;
   private int hudY = 10;
   private HudElement.AlignMode alignMode = HudElement.AlignMode.LEFT;
   public final SliderSetting size = this.add(
      new SliderSetting(
         "Size",
         80.0,
         50.0,
         200.0,
         1.0
      )
   );
   public final SliderSetting bgAlpha = this.add(
      new SliderSetting(
         "BgAlpha",
         100.0,
         0.0,
         255.0,
         1.0
      )
   );
   public final ColorSetting outlineColor = this.add(new ColorSetting("OutlineColor", new Color(255, 255, 255)).allowClientColor(true));
   public final BooleanSetting blurBg = this.add(new BooleanSetting("BlurBg", true));
   public final SliderSetting blurRadius = this.add(
      new SliderSetting(
         "BlurRadius",
         5.0,
         1.0,
         20.0,
         0.5
      )
   );
   public final BooleanSetting crosshair = this.add(new BooleanSetting("Crosshair", true));
   public final SliderSetting crossLength = this.add(
      new SliderSetting(
         "CrossLength",
         0.17,
         0.05,
         1.0,
         0.01,
         () -> this.crosshair.getValue()
      )
   );
   public final SliderSetting range = this.add(
      new SliderSetting(
         "Range",
         50.0,
         10.0,
         200.0,
         1.0
      )
   );
   public final BooleanSetting rotate = this.add(new BooleanSetting("Rotate", true));
   public final SliderSetting dotSize = this.add(
      new SliderSetting(
         "DotSize",
         2.0,
         0.5,
         6.0,
         0.5
      )
   );
   public final BooleanSetting showWaypoints = this.add(new BooleanSetting("ShowWaypoints", true));
   public final BindSetting uiBind = this.add(new BindSetting("WaypointUI", -1));
   private boolean uiPressed = false;
   public static final List<MiniMap.Waypoint> WAYPOINTS = new CopyOnWriteArrayList<>();

   public MiniMap() {
      super("Map", Module.Category.HUD);
      this.setChinese("小地图");
      INSTANCE = this;
      loadWaypoints();
   }

   public static void saveWaypoints() {
      try {
         File file = Manager.getFile("minimap_waypoints.txt");
         PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8));

         for (MiniMap.Waypoint wp : WAYPOINTS) {
            pw.println(wp.name + ":" + wp.x + ":" + wp.y + ":" + wp.z + ":" + wp.color.getRGB());
         }

         pw.close();
      } catch (Exception e) {
         e.printStackTrace();
      }
   }

   public static void loadWaypoints() {
      WAYPOINTS.clear();

      try {
         File file = Manager.getFile("minimap_waypoints.txt");
         if (!file.exists()) {
            return;
         }

         BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8));

         String line;
         while ((line = br.readLine()) != null) {
            String[] parts = line.split(":");
            if (parts.length >= 5) {
               String name = parts[0];
               double x = Double.parseDouble(parts[1]);
               double y = Double.parseDouble(parts[2]);
               double z = Double.parseDouble(parts[3]);
               Color color = new Color(Integer.parseInt(parts[4]), true);
               WAYPOINTS.add(new MiniMap.Waypoint(name, x, y, z, color));
            }
         }

         br.close();
      } catch (Exception e) {
         e.printStackTrace();
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.uiBind.isPressed()) {
         if (!this.uiPressed && mc.screen == null && !Evelyn.client.mod.modules.impl.client.StreamerMode.isActive()) {
            mc.setScreen(new MiniMap.WaypointScreen());
         }

         this.uiPressed = true;
      } else {
         this.uiPressed = false;
      }
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
      this.renderElement(drawContext, tickDelta);
   }

   @Override
   public String getElementName() {
      return this.getChinese() != null ? this.getChinese() : this.getName();
   }

   @Override
   public int getElementX() {
      return this.alignMode == HudElement.AlignMode.RIGHT ? this.hudX - this.getElementWidth() : this.hudX;
   }

   @Override
   public void setElementX(int x) {
      this.hudX = this.alignMode == HudElement.AlignMode.RIGHT ? x + this.getElementWidth() : x;
   }

   @Override
   public int getElementY() {
      return this.hudY;
   }

   @Override
   public void setElementY(int y) {
      this.hudY = y;
   }

   @Override
   public int getElementWidth() {
      return this.size.getValueInt();
   }

   @Override
   public int getElementHeight() {
      return this.size.getValueInt();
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
            this.hudX = this.hudX + this.getElementWidth();
         } else if (mode == HudElement.AlignMode.LEFT && this.alignMode == HudElement.AlignMode.RIGHT) {
            this.hudX = this.hudX - this.getElementWidth();
         }

         this.alignMode = mode;
      }
   }

   @Override
   public int getRightAnchorX() {
      return this.alignMode == HudElement.AlignMode.RIGHT ? this.hudX : this.hudX + this.getElementWidth();
   }

   @Override
   public void setRightAnchorX(int rightX) {
      this.hudX = this.alignMode == HudElement.AlignMode.RIGHT ? rightX : rightX - this.getElementWidth();
   }

   @Override
   public void renderElement(GuiGraphicsExtractor context, float tickDelta) {
      if (mc.player != null && mc.level != null) {
         Matrix3x2fStack matrices = context.pose();
         int x = this.getElementX();
         int y = this.getElementY();
         int mapSize = this.size.getValueInt();
         double maxRadius = mapSize / 2.0 - 2.0;
         if (this.blurBg.getValue()) {
            new BlurManager().applyBlur(this.blurRadius.getValueFloat(), x, y, mapSize, mapSize);
         }

         Render2DUtil.drawRect(matrices, x, y, mapSize, mapSize, new Color(0, 0, 0, this.bgAlpha.getValueInt()));
         this.drawOutline(matrices, x, y, mapSize, mapSize, 0.5F, this.outlineColor.getValue());
         double centerX = x + mapSize / 2.0;
         double centerY = y + mapSize / 2.0;
         float currentDotSize = this.dotSize.getValueFloat();
         if (this.crosshair.getValue()) {
            this.drawFadedCrosshair(matrices, (float)centerX, (float)centerY, mapSize / 2.0F);
         }

         for (Player player : mc.level.players()) {
            if (player != mc.player && player.isAlive()) {
               Color dotColor = this.isFriend(player) ? Color.GREEN : Color.RED;
               this.drawMapDot(matrices, player.getX(), player.getZ(), centerX, centerY, x, y, mapSize, maxRadius, dotColor, currentDotSize);
            }
         }

         if (this.showWaypoints.getValue()) {
            for (MiniMap.Waypoint wp : WAYPOINTS) {
               this.drawMapDot(matrices, wp.x, wp.z, centerX, centerY, x, y, mapSize, maxRadius, wp.color, currentDotSize);
            }

            if (Punctuation.INSTANCE != null && Punctuation.INSTANCE.isOn()) {
               for (Punctuation.Spot spot : Punctuation.INSTANCE.waypoint.values()) {
                  this.drawMapDot(matrices, spot.pos().getX(), spot.pos().getZ(), centerX, centerY, x, y, mapSize, maxRadius, spot.color(), currentDotSize);
               }
            }
         }
      }
   }

   private void drawFadedCrosshair(Matrix3x2fc matrices, float cx, float cy, float radius) {
      float maxDist = radius * this.crossLength.getValueFloat();
      float thickness = 0.5F;
      float halfT = thickness / 2.0F;
      Matrix3x2fc matrix = matrices;
      int r = 255;
      int g = 255;
      int b = 255;
      int aCenter = 100;
      int aEdge = 0;
      GuiQuadBatch bufferBuilder = new GuiQuadBatch();
      bufferBuilder.vertex(matrix, cx, cy - halfT).color(r, g, b, aCenter);
      bufferBuilder.vertex(matrix, cx, cy + halfT).color(r, g, b, aCenter);
      bufferBuilder.vertex(matrix, cx + maxDist, cy + halfT).color(r, g, b, aEdge);
      bufferBuilder.vertex(matrix, cx + maxDist, cy - halfT).color(r, g, b, aEdge);
      bufferBuilder.vertex(matrix, cx - maxDist, cy - halfT).color(r, g, b, aEdge);
      bufferBuilder.vertex(matrix, cx - maxDist, cy + halfT).color(r, g, b, aEdge);
      bufferBuilder.vertex(matrix, cx, cy + halfT).color(r, g, b, aCenter);
      bufferBuilder.vertex(matrix, cx, cy - halfT).color(r, g, b, aCenter);
      bufferBuilder.vertex(matrix, cx - halfT, cy).color(r, g, b, aCenter);
      bufferBuilder.vertex(matrix, cx - halfT, cy + maxDist).color(r, g, b, aEdge);
      bufferBuilder.vertex(matrix, cx + halfT, cy + maxDist).color(r, g, b, aEdge);
      bufferBuilder.vertex(matrix, cx + halfT, cy).color(r, g, b, aCenter);
      bufferBuilder.vertex(matrix, cx - halfT, cy - maxDist).color(r, g, b, aEdge);
      bufferBuilder.vertex(matrix, cx - halfT, cy).color(r, g, b, aCenter);
      bufferBuilder.vertex(matrix, cx + halfT, cy).color(r, g, b, aCenter);
      bufferBuilder.vertex(matrix, cx + halfT, cy - maxDist).color(r, g, b, aEdge);
      bufferBuilder.submit();
   }

   private void drawMapDot(
      Matrix3x2fc matrices,
      double targetX,
      double targetZ,
      double centerX,
      double centerY,
      int mapX,
      int mapY,
      int mapSize,
      double maxRadius,
      Color color,
      float dSize
   ) {
      double diffX = targetX - mc.player.getX();
      double diffZ = targetZ - mc.player.getZ();
      double screenOffsetX;
      double screenOffsetZ;
      if (this.rotate.getValue()) {
         double yawRad = Math.toRadians(mc.player.getYRot());
         double sin = Math.sin(yawRad);
         double cos = Math.cos(yawRad);
         screenOffsetX = -diffX * cos - diffZ * sin;
         screenOffsetZ = diffX * sin - diffZ * cos;
      } else {
         screenOffsetX = diffX;
         screenOffsetZ = diffZ;
      }

      double mapRatio = maxRadius / this.range.getValue();
      double drawX = centerX + screenOffsetX * mapRatio;
      double drawY = centerY + screenOffsetZ * mapRatio;
      float radius = dSize / 2.0F;
      drawX = Math.max(mapX + radius + 1.0F, Math.min(mapX + mapSize - radius - 1.0F, drawX));
      drawY = Math.max(mapY + radius + 1.0F, Math.min(mapY + mapSize - radius - 1.0F, drawY));
      this.drawCircle(matrices, (float)drawX, (float)drawY, radius, color);
   }

   private void drawCircle(Matrix3x2fc matrices, float x, float y, float radius, Color color) {
      GuiQuadBatch vertices = new GuiQuadBatch();

      for (int i = 0; i < 360; i += 10) {
         double a = Math.toRadians(i);
         double b = Math.toRadians(i + 10);
         vertices.vertex(matrices, x, y).color(color.getRGB());
         vertices.vertex(matrices, x + (float)Math.sin(a) * radius, y + (float)Math.cos(a) * radius).color(color.getRGB());
         vertices.vertex(matrices, x + (float)Math.sin(b) * radius, y + (float)Math.cos(b) * radius).color(color.getRGB());
         vertices.vertex(matrices, x, y).color(color.getRGB());
      }

      vertices.submit();
   }

   private boolean isFriend(Player player) {
      return FlowerClient.FRIEND != null && FlowerClient.FRIEND.isFriend(player);
   }

   private void drawOutline(Matrix3x2fc matrices, float x, float y, float w, float h, float t, Color c) {
      Render2DUtil.drawRect(matrices, x, y, w, t, c);
      Render2DUtil.drawRect(matrices, x, y + h - t, w, t, c);
      Render2DUtil.drawRect(matrices, x, y, t, h, c);
      Render2DUtil.drawRect(matrices, x + w - t, y, t, h, c);
   }

   @Override
   public String flowerConfigClassId() {
      return "MiniMap";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.size == setting) {
         return "size";
      } else if (this.bgAlpha == setting) {
         return "bgAlpha";
      } else if (this.outlineColor == setting) {
         return "outlineColor";
      } else if (this.blurBg == setting) {
         return "blurBg";
      } else if (this.blurRadius == setting) {
         return "blurRadius";
      } else if (this.crosshair == setting) {
         return "crosshair";
      } else if (this.crossLength == setting) {
         return "crossLength";
      } else if (this.range == setting) {
         return "range";
      } else if (this.rotate == setting) {
         return "rotate";
      } else if (this.dotSize == setting) {
         return "dotSize";
      } else if (this.showWaypoints == setting) {
         return "showWaypoints";
      } else {
         return this.uiBind == setting ? "uiBind" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public static class Waypoint {
      public String name;
      public double x;
      public double y;
      public double z;
      public Color color;

      public Waypoint(String name, double x, double y, double z, Color color) {
         this.name = name;
         this.x = x;
         this.y = y;
         this.z = z;
         this.color = color;
      }
   }

   public static class WaypointScreen extends Screen {
      public WaypointScreen() {
         super(Component.literal("Waypoint Manager"));
      }

      public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
         String title = "=== MiniMap WayPointManager ===";
         context.text(this.font, title, this.width / 2 - this.font.width(title) / 2, 20, -1, true);
         int yOffset = 50;
         if (MiniMap.WAYPOINTS.isEmpty()) {
            String emptyTip = "No WayPoint.Pls Input .minimap waypoint create <name> To Save。";
            context.text(this.font, emptyTip, this.width / 2 - this.font.width(emptyTip) / 2, yOffset, Color.GRAY.getRGB(), true);
         } else {
            for (MiniMap.Waypoint wp : MiniMap.WAYPOINTS) {
               String text = String.format("[%s] X:%.0f Y:%.0f Z:%.0f", wp.name, wp.x, wp.y, wp.z);
               context.text(this.font, text, this.width / 2 - this.font.width(text) / 2, yOffset, wp.color.getRGB(), true);
               yOffset += 15;
            }
         }

         String escTip = "ESC To Close Screen";
         context.text(this.font, escTip, this.width / 2 - this.font.width(escTip) / 2, this.height - 20, Color.LIGHT_GRAY.getRGB(), true);
         super.extractRenderState(context, mouseX, mouseY, delta);
      }

      public boolean isPauseScreen() {
         return false;
      }
   }
}

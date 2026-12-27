package Evelyn.visual.ui.screen;

import Evelyn.visual.module.MenuThemes;
import java.io.BufferedReader;
import java.io.IOException;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.IdentityHashMap;
import java.util.Properties;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

public final class PauseControls {
   private static PauseScreen page;
   private static final IdentityHashMap<Button, PauseControls.Bounds> items = new IdentityHashMap<>();
   private static Button toggle;
   private static int percent = 115;
   private static Path preference;
   private static float applied = 1.0F;
   private static final Logger LOG = System.getLogger("Evelyn/PauseControls");

   private PauseControls() {
   }

   private static void read() {
      Minecraft client = Minecraft.getInstance();
      if (client != null && client.gameDirectory != null) {
         Path path = client.gameDirectory.toPath().resolve("Evelyncfg/visual/pause-scale.properties");
         if (!path.equals(preference)) {
            preference = path;
            percent = 115;

            try {
               if (Files.isRegularFile(path)) {
                  Properties properties2 = new Properties();

                  try (BufferedReader bufferedReader = Files.newBufferedReader(path)) {
                     properties2.load(bufferedReader);
                  }

                  percent = "100".equals(properties2.getProperty("scale")) ? 100 : 115;
               }
            } catch (IOException | IllegalArgumentException error) {
               LOG.log(Level.WARNING, "Could not read Esc scale preference");
            }
         }
      }
   }

   private static void save() {
      if (preference != null) {
         Path path = null;

         try {
            Files.createDirectories(preference.getParent());
            path = Files.createTempFile(preference.getParent(), "pause-scale-", ".tmp");
            Files.writeString(path, "scale=" + percent + "\n");

            try {
               Files.move(path, preference, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException error2) {
               Files.move(path, preference, StandardCopyOption.REPLACE_EXISTING);
            }
         } catch (IOException error) {
            LOG.log(Level.WARNING, "Could not save Esc scale preference");
         } finally {
            if (path != null) {
               try {
                  Files.deleteIfExists(path);
               } catch (IOException error3) {
               }
            }
         }
      }
   }

   private static Component description() {
      return Component.literal("菜单缩放  " + percent + "%");
   }

   public static Button attach(PauseScreen pauseScreen) {
      page = pauseScreen;
      items.clear();
      toggle = null;
      applied = 1.0F;
      read();

      for (GuiEventListener guiEventListener : pauseScreen.children()) {
         if (guiEventListener instanceof Button button2) {
            items.put(button2, new PauseControls.Bounds(button2.getX(), button2.getY(), button2.getWidth(), button2.getHeight()));
         }
      }

      if (items.isEmpty()) {
         return null;
      }

      toggle = Button.builder(description(), button -> {
         percent = percent == 115 ? 100 : 115;
         save();
         button.setMessage(description());
         layout(pauseScreen);
      }).bounds(0, 0, 92, 18).build();
      layout(pauseScreen);
      return toggle;
   }

   public static void detach(PauseScreen pauseScreen) {
      if (page == pauseScreen) {
         items.clear();
         toggle = null;
         page = null;
         applied = 1.0F;
      }
   }

   private static void layout(PauseScreen pauseScreen) {
      int minX = Integer.MAX_VALUE;
      int minY = minX;
      int maxX = Integer.MIN_VALUE;
      int maxY = maxX;

      for (PauseControls.Bounds bounds : items.values()) {
         minX = Math.min(minX, bounds.x);
         maxX = Math.max(maxX, bounds.x + bounds.width);
         minY = Math.min(minY, bounds.y);
         maxY = Math.max(maxY, bounds.y + bounds.height);
      }

      int width2 = pauseScreen.width;
      int height2 = pauseScreen.height;
      applied = Math.min(percent / 100.0F, Math.max(0.5F, Math.min((width2 - 8.0F) / Math.max(1, maxX - minX), (height2 - 32.0F) / Math.max(1, maxY - minY))));
      float offsetX = (width2 - (maxX - minX) * applied) / 2.0F;
      float offsetY = Math.max(2.0F, Math.min((minY + maxY - (maxY - minY) * applied) / 2.0F, height2 - 26 - (maxY - minY) * applied));

      for (Entry entry : items.entrySet()) {
         PauseControls.Bounds bounds2 = (PauseControls.Bounds)entry.getValue();
         Button button = (Button)entry.getKey();
         int newX = Math.round(offsetX + (bounds2.x - minX) * applied);
         int newY = Math.round(offsetY + (bounds2.y - minY) * applied);
         button.setPosition(newX, newY);
         button.setSize(
            Math.max(1, Math.round(offsetX + (bounds2.x + bounds2.width - minX) * applied) - newX),
            Math.max(1, Math.round(offsetY + (bounds2.y + bounds2.height - minY) * applied) - newY)
         );
      }

      int toggleWidth = Math.min(108, Math.max(58, width2 - 12));
      toggle.setSize(toggleWidth, 18);
      toggle.setPosition(Math.max(0, width2 - toggleWidth - 6), Math.max(0, height2 - 22));
   }

   public static boolean active(Button button) {
      return page != null && Minecraft.getInstance().screen == page && (button == toggle || items.containsKey(button));
   }

   public static void draw(GuiGraphicsExtractor graphics, Button button, int x, int y) {
      Minecraft client = Minecraft.getInstance();
      int x2 = button.getX();
      int y2 = button.getY();
      int width2 = button.getWidth();
      int height = button.getHeight();
      boolean hovered = x >= x2 && x < x2 + width2 && y >= y2 && y < y2 + height;
      boolean keyboardFocused = button.isFocused() && client.getLastInputType().isKeyboard();
      if (MenuThemes.prismForScreen() && button.active && (hovered || keyboardFocused)) {
         int baseColor = -5048341;
         int accentColor = -4745748;
         if (keyboardFocused) {
            graphics.outline(x2, y2, width2, height, baseColor);
            graphics.fill(x2 + width2 / 2 - 8, y2 + height - 2, x2 + width2 / 2 + 8, y2 + height - 1, accentColor);
         }

         if (hovered) {
            int edgeDistance = Math.min(Math.min(x - x2, x2 + width2 - 1 - x), Math.min(y - y2, y2 + height - 1 - y));
            boolean onHorizontalEdge = edgeDistance == y - y2 || edgeDistance == y2 + height - 1 - y;
            int edgeCoord = onHorizontalEdge ? x : y;
            int edgeStart = onHorizontalEdge ? x2 + 1 : y2 + 1;
            int edgeEnd = onHorizontalEdge ? x2 + width2 - 1 : y2 + height - 1;
            int edgePosition = onHorizontalEdge
               ? (y - y2 <= y2 + height - 1 - y ? y2 : y2 + height - 1)
               : (x - x2 <= x2 + width2 - 1 - x ? x2 : x2 + width2 - 1);

            for (int index = -5; index <= 5; index++) {
               int segmentStart = Math.max(edgeStart, edgeCoord + index * 2);
               int segmentEnd = Math.min(edgeEnd, edgeCoord + index * 2 + 2);
               if (segmentEnd > segmentStart) {
                  int segmentAlpha = 245 - 40 * Math.abs(index);
                  int segmentRgb = (index < 0 ? accentColor : baseColor) & 16777215;
                  int segmentColor = segmentAlpha << 24 | segmentRgb;
                  if (onHorizontalEdge) {
                     graphics.fill(segmentStart, edgePosition, segmentEnd, edgePosition + 1, segmentColor);
                  } else {
                     graphics.fill(edgePosition, segmentStart, edgePosition + 1, segmentEnd, segmentColor);
                  }
               }
            }
         }
      }

      Component component = button.getMessage();
      int textWidth = client.font.width(component);
      float textScale = button == toggle ? 1.0F : applied;
      textScale = Math.min(textScale, (width2 - 6.0F) / Math.max(1, textWidth));
      textScale = Math.max(0.5F, textScale);
      Matrix3x2fStack matrix3x2fStack = graphics.pose();
      matrix3x2fStack.pushMatrix();

      try {
         matrix3x2fStack.translate(x2 + width2 * 0.5F, y2 + height * 0.5F);
         matrix3x2fStack.scale(textScale, textScale);
         int textAlpha = Math.round(255.0F * button.getAlpha());
         graphics.centeredText(client.font, component, 0, -9 / 2, textAlpha << 24 | (button.active ? 16777215 : 10526880));
      } finally {
         matrix3x2fStack.popMatrix();
      }
   }

   private record Bounds(int x, int y, int width, int height) {
   }
}

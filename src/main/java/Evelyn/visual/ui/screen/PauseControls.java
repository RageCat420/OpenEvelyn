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
            } catch (IOException | IllegalArgumentException var8) {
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
      int var1 = Integer.MAX_VALUE;
      int var2 = var1;
      int var3 = Integer.MIN_VALUE;
      int var4 = var3;

      for (PauseControls.Bounds bounds : items.values()) {
         var1 = Math.min(var1, bounds.x);
         var3 = Math.max(var3, bounds.x + bounds.w);
         var2 = Math.min(var2, bounds.y);
         var4 = Math.max(var4, bounds.y + bounds.h);
      }

      int var15 = pauseScreen.width;
      int var16 = pauseScreen.height;
      applied = Math.min(percent / 100.0F, Math.max(0.5F, Math.min((var15 - 8.0F) / Math.max(1, var3 - var1), (var16 - 32.0F) / Math.max(1, var4 - var2))));
      float var7 = (var15 - (var3 - var1) * applied) / 2.0F;
      float var8 = Math.max(2.0F, Math.min((var2 + var4 - (var4 - var2) * applied) / 2.0F, var16 - 26 - (var4 - var2) * applied));

      for (Entry entry : items.entrySet()) {
         PauseControls.Bounds bounds2 = (PauseControls.Bounds)entry.getValue();
         Button button = (Button)entry.getKey();
         int var13 = Math.round(var7 + (bounds2.x - var1) * applied);
         int var14 = Math.round(var8 + (bounds2.y - var2) * applied);
         button.setPosition(var13, var14);
         button.setSize(
            Math.max(1, Math.round(var7 + (bounds2.x + bounds2.w - var1) * applied) - var13),
            Math.max(1, Math.round(var8 + (bounds2.y + bounds2.h - var2) * applied) - var14)
         );
      }

      int var17 = Math.min(108, Math.max(58, var15 - 12));
      toggle.setSize(var17, 18);
      toggle.setPosition(Math.max(0, var15 - var17 - 6), Math.max(0, var16 - 22));
   }

   public static boolean active(Button button) {
      return page != null && Minecraft.getInstance().screen == page && (button == toggle || items.containsKey(button));
   }

   public static void draw(GuiGraphicsExtractor graphics, Button button, int var2, int var3) {
      Minecraft client = Minecraft.getInstance();
      int var5 = button.getX();
      int var6 = button.getY();
      int var7 = button.getWidth();
      int var8 = button.getHeight();
      boolean var9 = var2 >= var5 && var2 < var5 + var7 && var3 >= var6 && var3 < var6 + var8;
      boolean var10 = button.isFocused() && client.getLastInputType().isKeyboard();
      if (MenuThemes.prismForScreen() && button.active && (var9 || var10)) {
         int var11 = -5048341;
         int var12 = -4745748;
         if (var10) {
            graphics.outline(var5, var6, var7, var8, var11);
            graphics.fill(var5 + var7 / 2 - 8, var6 + var8 - 2, var5 + var7 / 2 + 8, var6 + var8 - 1, var12);
         }

         if (var9) {
            int var13 = Math.min(Math.min(var2 - var5, var5 + var7 - 1 - var2), Math.min(var3 - var6, var6 + var8 - 1 - var3));
            boolean var14 = var13 == var3 - var6 || var13 == var6 + var8 - 1 - var3;
            int var15 = var14 ? var2 : var3;
            int var16 = var14 ? var5 + 1 : var6 + 1;
            int var17 = var14 ? var5 + var7 - 1 : var6 + var8 - 1;
            int var18 = var14
               ? (var3 - var6 <= var6 + var8 - 1 - var3 ? var6 : var6 + var8 - 1)
               : (var2 - var5 <= var5 + var7 - 1 - var2 ? var5 : var5 + var7 - 1);

            for (int index = -5; index <= 5; index++) {
               int var20 = Math.max(var16, var15 + index * 2);
               int var21 = Math.min(var17, var15 + index * 2 + 2);
               if (var21 > var20) {
                  int var22 = 245 - 40 * Math.abs(index);
                  int var23 = (index < 0 ? var12 : var11) & 16777215;
                  int var24 = var22 << 24 | var23;
                  if (var14) {
                     graphics.fill(var20, var18, var21, var18 + 1, var24);
                  } else {
                     graphics.fill(var18, var20, var18 + 1, var21, var24);
                  }
               }
            }
         }
      }

      Component component = button.getMessage();
      int var29 = client.font.width(component);
      float var30 = button == toggle ? 1.0F : applied;
      var30 = Math.min(var30, (var7 - 6.0F) / Math.max(1, var29));
      var30 = Math.max(0.5F, var30);
      Matrix3x2fStack matrix3x2fStack = graphics.pose();
      matrix3x2fStack.pushMatrix();

      try {
         matrix3x2fStack.translate(var5 + var7 * 0.5F, var6 + var8 * 0.5F);
         matrix3x2fStack.scale(var30, var30);
         int var34 = Math.round(255.0F * button.getAlpha());
         graphics.centeredText(client.font, component, 0, -9 / 2, var34 << 24 | (button.active ? 16777215 : 10526880));
      } finally {
         matrix3x2fStack.popMatrix();
      }
   }

   private record Bounds(int x, int y, int w, int h) {
   }
}

package Evelyn.visual.ui.clickgui;

import Evelyn.visual.Setsuna;
import Evelyn.visual.config.ConfigManager;
import Evelyn.visual.i18n.TranslationKey;
import Evelyn.visual.module.Category;
import Evelyn.visual.module.Module;
import Evelyn.visual.module.ModuleManager;
import Evelyn.visual.module.OfflineModuleCatalog;
import Evelyn.visual.module.modules.ClickGui;
import Evelyn.visual.notification.NotificationManager;
import Evelyn.visual.render.SkijaRenderer;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.setting.Setting;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.setting.settings.ButtonSetting;
import Evelyn.visual.setting.settings.ColorSetting;
import Evelyn.visual.setting.settings.DoubleSetting;
import Evelyn.visual.setting.settings.EnumSetting;
import Evelyn.visual.setting.settings.FontSetting;
import Evelyn.visual.setting.settings.IntSetting;
import Evelyn.visual.setting.settings.KeybindSetting;
import Evelyn.visual.setting.settings.StringSetting;
import Evelyn.visual.ui.CategoryGlyphs;
import Evelyn.visual.ui.SkijaScreen;
import Evelyn.visual.ui.hud.EpsilonHudModule;
import Evelyn.visual.ui.hud.HUD;
import Evelyn.visual.util.KeyBindText;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.Shader;
import io.github.humbleui.types.Rect;
import java.awt.Color;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class WindowClickGuiScreen extends Screen implements SkijaScreen {
   private static final float PANEL_WIDTH = 112.0F;
   private static final float MARGIN = 12.0F;
   private static final float HEADER_HEIGHT = 20.0F;
   private static final float MODULE_HEIGHT = 17.0F;
   private static final float SETTING_HEIGHT = 17.0F;
   private static final float NUMBER_HEIGHT = 30.0F;
   private static final float COLOR_CHANNEL_HEIGHT = 10.0F;
   private static final float MAX_BODY_HEIGHT = 310.0F;
   private static final float SCROLL_STEP = 22.0F;
   private static final float BODY_INSET = 3.0F;
   private static final float SECTION_INSET = 4.0F;
   private static final float SLIDER_FADE_WIDTH = 5.0F;
   private static final float EXPAND_SPEED = 14.0F;
   private static final float MIN_SIX_COLUMN_WIDTH = 736.0F;
   private static final float FONT = 9.0F;
   private static final float FONT_SMALL = 7.5F;
   private static final int BACKDROP = argb(52, 2, 8, 13);
   private static final int BODY = argb(224, 38, 39, 41);
   private static final int PANEL_EDGE = argb(135, 8, 10, 13);
   private static final int SETTING_BACKGROUND = argb(188, 31, 33, 36);
   private static final int TEXT = argb(255, 255, 255, 255);
   private static final int TEXT_DIM = argb(255, 170, 170, 170);
   private static final int TEXT_OFF = argb(255, 85, 85, 85);
   private static final int TRACK = argb(255, 67, 71, 82);
   private static final int CONFIG_GREEN = argb(255, 85, 255, 85);
   private static final int DELETE_BACKGROUND = argb(230, 145, 38, 38);
   private static final Paint GRADIENT_PAINT = new Paint().setAntiAlias(false);
   private static final Gson STATE_GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final String STATE_FILE_NAME = "drop-clickgui-state.json";
   private static final WindowClickGuiScreen.ConfigProvider DEFAULT_CONFIG_PROVIDER = new WindowClickGuiScreen.ConfigProvider() {
      @Override
      public String currentName() {
         return ConfigManager.INSTANCE.currentProfile();
      }

      @Override
      public List<String> profiles() {
         return ConfigManager.INSTANCE.listProfiles();
      }

      @Override
      public void save(String text) {
         try {
            ConfigManager.INSTANCE.saveProfile(text);
         } catch (Exception error2) {
            Setsuna.LOGGER.error("Failed to save Drop ClickGUI profile {}", text, error2);
         }
      }

      @Override
      public void load(String text) {
         try {
            ConfigManager.INSTANCE.loadProfile(text);
         } catch (Exception error2) {
            Setsuna.LOGGER.error("Failed to load Drop ClickGUI profile {}", text, error2);
         }
      }

      @Override
      public void delete(String text) {
         try {
            ConfigManager.INSTANCE.deleteProfile(text);
         } catch (Exception error2) {
            Setsuna.LOGGER.error("Failed to delete Drop ClickGUI profile {}", text, error2);
         }
      }

      @Override
      public void persist() {
         ConfigManager.INSTANCE.save();
      }
   };
   private static volatile WindowClickGuiScreen.ConfigProvider configProvider = DEFAULT_CONFIG_PROVIDER;
   private static final Map<String, WindowClickGuiScreen.PanelMemory> PANEL_MEMORY = new HashMap<>();
   private static final List<String> PANEL_ORDER_MEMORY = new ArrayList<>();
   private static boolean panelMemorySaved;
   private static boolean panelMemoryDiskLoaded;
   private final List<WindowClickGuiScreen.Panel> panels = new ArrayList<>();
   private ModuleSearchBox searchBox;
   private WindowClickGuiScreen.Panel searchResults;
   private WindowClickGuiScreen.Panel draggingPanel;
   private float dragOffsetX;
   private float dragOffsetY;
   private Setting<?> draggingNumber;
   private float draggingTrackX;
   private float draggingTrackWidth;
   private ColorSetting draggingColor;
   private int draggingColorChannel = -1;
   private Module capturingModule;
   private KeybindSetting capturingKeybind;
   private WindowClickGuiScreen.TextTarget textTarget = WindowClickGuiScreen.TextTarget.NONE;
   private StringSetting editingString;
   private ColorSetting editingColor;
   private Color colorBeforeEdit;
   private String editText = "";
   private int editCursor;
   private boolean selectAll;
   private float activeScale = 1.0F;
   private float animationDelta;
   private float renderMouseX;
   private float renderMouseY;
   private long lastFrame = System.nanoTime();
   private final Screen parent;

   public static void installConfigProvider(WindowClickGuiScreen.ConfigProvider configProvider2) {
      configProvider = configProvider2 == null ? DEFAULT_CONFIG_PROVIDER : configProvider2;
   }

   public WindowClickGuiScreen() {
      this(null);
   }

   public WindowClickGuiScreen(Screen screen) {
      super(Component.literal(tr("title", "Setsuna ClickGUI")));
      this.parent = screen;
   }

   protected void init() {
      this.activeScale = this.configuredScale();
      this.lastFrame = System.nanoTime();
      if (this.panels.isEmpty()) {
         loadPanelMemoryFromDisk();
         Category[] array = new Category[]{Category.COMBAT, Category.MISC, Category.RENDER, Category.MOVEMENT, Category.PLAYER, Category.CLIENT};
         float var2 = 12.0F;

         for (int index = 0; index < array.length; index++) {
            Category category2 = array[index];
            this.panels.add(new WindowClickGuiScreen.ModulePanel(category2, ModuleManager.INSTANCE.menuModulesIn(category2), 12.0F, var2));
            var2 += 24.0F;
         }

         this.panels.add(new WindowClickGuiScreen.ConfigPanel(12.0F, var2));
         this.restorePanelMemory();
      }

      this.clampPanels();
      String query = this.searchBox == null ? "" : this.searchBox.getValue();
      this.searchBox = this.addWidget(new ModuleSearchBox(this.font, true, this::updateSearch));
      this.searchBox.place(this.width);
      this.searchBox.setValue(query);
   }

   private void updateSearch(String query) {
      this.searchResults = query.isEmpty() ? null
         : new ModulePanel(ModuleManager.INSTANCE.searchMenuModules(query));
      if (this.searchResults != null) {
         this.searchResults.collapsed = false;
         this.searchResults.expandProgress = 1.0F;
         this.placeSearchResults();
      }
   }

   private void placeSearchResults() {
      this.searchResults.x = Math.max(0.0F, this.logicalWidth() - this.searchResults.panelWidth - 8.0F);
      this.searchResults.y = (this.searchBox.getY() + this.searchBox.getHeight() + 6.0F) / this.activeScale;
      this.searchResults.clampScroll(this.logicalHeight());
   }

   public void extractBackground(GuiGraphicsExtractor graphics, int var2, int var3, float var4) {
      graphics.blurBeforeThisStratum();
      graphics.fill(0, 0, this.width, this.height, 604047887);
   }

   public void extractRenderState(GuiGraphicsExtractor graphics, int var2, int var3, float var4) {
      this.renderMouseX = (float)this.logical(var2);
      this.renderMouseY = (float)this.logical(var3);
      if (SkijaRenderer.hasFailed()) {
         graphics.fill(0, 0, this.width, this.height, BACKDROP);
         graphics.text(this.font, "Skija renderer failed - check latest.log", 8, 8, TEXT, false);
         this.searchBox.extractRenderState(graphics, var2, var3, var4);
      }
   }

   @Override
   public void renderSkija(Canvas canvas) {
      long var2 = System.nanoTime();
      this.animationDelta = Math.min(
         0.05F, Math.max(0.0F, (float)(var2 - this.lastFrame) / 1e+09F)
      );
      this.lastFrame = var2;
      float var4 = this.logicalWidth();
      float var5 = this.logicalHeight();
      this.clampPanels();
      canvas.save();
      canvas.scale(this.activeScale, this.activeScale);
      SkijaUi.fill(
         canvas, 0.0F, 0.0F, var4 + 1.0F, var5 + 1.0F, BACKDROP
      );

      if (this.searchResults != null) {
         this.placeSearchResults();
         this.searchResults.render(canvas, var5);
      } else {
         for (WindowClickGuiScreen.Panel panel : this.panels) {
            panel.render(canvas, var5);
         }
      }

      canvas.restore();
      this.searchBox.draw(canvas, accent());
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean var2) {
      float var3 = (float)this.logical(event.x());
      float var4 = (float)this.logical(event.y());
      int var5 = event.button();
      this.finishTextEditing();
      this.capturingModule = null;
      this.capturingKeybind = null;
      if (this.searchBox.handleClick(this, event, var2)) {
         return true;
      }
      if (this.searchResults != null) {
         return this.searchResults.mouseClicked(var3, var4, var5, this.logicalHeight());
      }

      for (int index = this.panels.size() - 1; index >= 0; index--) {
         WindowClickGuiScreen.Panel panel = this.panels.get(index);
         if (panel.mouseClicked(var3, var4, var5, this.logicalHeight())) {
            this.panels.remove(index);
            this.panels.add(panel);
            return true;
         }
      }

      return super.mouseClicked(event, var2);
   }

   public boolean mouseDragged(MouseButtonEvent event, double var2, double var4) {
      float var6 = (float)this.logical(event.x());
      float var7 = (float)this.logical(event.y());
      if (this.draggingPanel != null) {
         this.draggingPanel.x = var6 - this.dragOffsetX;
         this.draggingPanel.y = var7 - this.dragOffsetY;
         this.draggingPanel.clampPosition(this.logicalWidth(), this.logicalHeight());
         return true;
      } else if (this.draggingNumber != null) {
         this.updateNumber(var6);
         return true;
      } else if (this.draggingColor != null) {
         this.updateColor(var6);
         return true;
      } else {
         return super.mouseDragged(event, var2, var4);
      }
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      this.draggingPanel = null;
      this.draggingNumber = null;
      this.draggingColor = null;
      this.draggingColorChannel = -1;
      this.activeScale = this.configuredScale();
      this.clampPanels();
      return super.mouseReleased(event);
   }

   public boolean mouseScrolled(double var1, double var3, double var5, double var7) {
      float var9 = (float)this.logical(var1);
      float var10 = (float)this.logical(var3);
      if (this.searchBox.isMouseOver(var1, var3)) {
         return true;
      }
      if (this.searchResults != null) {
         return this.searchResults.scrollAt(var9, var10, (float)var7, this.logicalHeight());
      }

      for (int index = this.panels.size() - 1; index >= 0; index--) {
         WindowClickGuiScreen.Panel panel = this.panels.get(index);
         if (panel.scrollAt(var9, var10, (float)var7, this.logicalHeight())) {
            return true;
         }
      }

      return super.mouseScrolled(var1, var3, var5, var7);
   }

   public boolean keyPressed(KeyEvent keyEvent) {
      if (this.searchBox.handleKey(this, keyEvent)) {
         return true;
      }
      if (this.searchResults != null && keyEvent.key() == 256 && this.capturingKeybind == null
         && this.capturingModule == null && this.textTarget == WindowClickGuiScreen.TextTarget.NONE) {
         this.searchBox.setValue("");
         return true;
      }
      if (this.capturingKeybind != null) {
         if (keyEvent.key() == 256) {
            this.capturingKeybind = null;
         } else if (keyEvent.key() == 261 || keyEvent.key() == 259) {
            this.capturingKeybind.set(-1);
            this.capturingKeybind = null;
         } else if (keyEvent.key() != -1) {
            this.capturingKeybind.set(keyEvent.key());
            this.capturingKeybind = null;
         }

         return true;
      } else {
         if (this.capturingModule == null) {
            return this.textTarget != WindowClickGuiScreen.TextTarget.NONE && this.handleTextKey(keyEvent) ? true : super.keyPressed(keyEvent);
         }

         if (keyEvent.key() == 256) {
            this.capturingModule = null;
         } else if (keyEvent.key() == 261 || keyEvent.key() == 259) {
            this.capturingModule.setKeyBind(-1);
            this.capturingModule = null;
         } else if (keyEvent.key() != -1) {
            this.capturingModule.setKeyBind(keyEvent.key());
            this.capturingModule = null;
         }

         return true;
      }
   }

   public boolean charTyped(CharacterEvent characterEvent) {
      if (this.textTarget != WindowClickGuiScreen.TextTarget.NONE && characterEvent.isAllowedChatCharacter()) {
         this.insertText(characterEvent.codepointAsString());
         return true;
      } else {
         return super.charTyped(characterEvent);
      }
   }

   public void onClose() {
      this.finishTextEditing();
      this.savePanelMemory();
      configProvider.persist();
      if (this.parent != null) {
         this.minecraft.setScreen(this.parent);
      } else {
         super.onClose();
      }
   }

   public void removed() {
      this.savePanelMemory();
      super.removed();
   }

   public boolean isPauseScreen() {
      return false;
   }

   private void beginNumberDrag(Setting<?> setting, float var2, float var3, float var4) {
      this.draggingNumber = setting;
      this.draggingTrackX = var2;
      this.draggingTrackWidth = var3;
      this.updateNumber(var4);
   }

   private void updateNumber(float var1) {
      float var2 = clamp((var1 - this.draggingTrackX) / this.draggingTrackWidth, 0.0F, 1.0F);
      if (this.draggingNumber instanceof IntSetting intSetting) {
         double var9 = Math.round((intSetting.max() - intSetting.min()) * var2 / intSetting.step());
         intSetting.set((int)Math.round(intSetting.min() + var9 * intSetting.step()));
      } else if (this.draggingNumber instanceof DoubleSetting doubleSetting) {
         double var11 = doubleSetting.min() + (doubleSetting.max() - doubleSetting.min()) * var2;
         double var7 = Math.round((var11 - doubleSetting.min()) / doubleSetting.step());
         doubleSetting.set(doubleSetting.min() + var7 * doubleSetting.step());
      }
   }

   private void updateColor(float var1) {
      if (this.draggingColor != null && this.draggingColorChannel >= 0) {
         int var2 = Math.round(
            clamp((var1 - this.draggingTrackX) / this.draggingTrackWidth, 0.0F, 1.0F)
               * 255.0F
         );
         Color color = this.draggingColor.get();
         int var4 = this.draggingColorChannel == 0 ? var2 : color.getRed();
         int var5 = this.draggingColorChannel == 1 ? var2 : color.getGreen();
         int var6 = this.draggingColorChannel == 2 ? var2 : color.getBlue();
         int var7 = this.draggingColorChannel == 3 ? var2 : color.getAlpha();
         this.draggingColor.set(new Color(var4, var5, var6, var7));
      }
   }

   private void focusString(StringSetting stringSetting) {
      this.textTarget = WindowClickGuiScreen.TextTarget.STRING;
      this.editingString = stringSetting;
      this.editingColor = null;
      this.colorBeforeEdit = null;
      this.editText = stringSetting.get();
      this.editCursor = this.editText.length();
      this.selectAll = false;
   }

   private void focusConfigName(String text) {
      this.textTarget = WindowClickGuiScreen.TextTarget.CONFIG;
      this.editingString = null;
      this.editingColor = null;
      this.colorBeforeEdit = null;
      this.editText = text;
      this.editCursor = this.editText.length();
      this.selectAll = false;
   }

   private void focusColor(ColorSetting colorSetting) {
      this.textTarget = WindowClickGuiScreen.TextTarget.COLOR;
      this.editingString = null;
      this.editingColor = colorSetting;
      this.colorBeforeEdit = colorSetting.get();
      this.editText = colorSetting.hex();
      this.editCursor = this.editText.length();
      this.selectAll = true;
   }

   private boolean handleTextKey(KeyEvent keyEvent) {
      if (keyEvent.key() == 256 || keyEvent.key() == 257 || keyEvent.key() == 335) {
         this.finishTextEditing();
         return true;
      }

      if (keyEvent.isSelectAll()) {
         this.selectAll = true;
         this.editCursor = this.editText.length();
         return true;
      }

      if (keyEvent.isCopy()) {
         this.minecraft.keyboardHandler.setClipboard(this.editText);
         return true;
      }

      if (keyEvent.isCut()) {
         this.minecraft.keyboardHandler.setClipboard(this.editText);
         this.editText = "";
         this.editCursor = 0;
         this.selectAll = false;
         this.applyEditedText();
         return true;
      }

      if (keyEvent.isPaste()) {
         this.insertText(this.minecraft.keyboardHandler.getClipboard());
         return true;
      }

      switch (keyEvent.key()) {
         case 259:
            if (this.selectAll) {
               this.editText = "";
               this.editCursor = 0;
            } else if (this.editCursor > 0) {
               this.editText = this.editText.substring(0, this.editCursor - 1) + this.editText.substring(this.editCursor);
               this.editCursor--;
            }

            this.applyEditedText();
            break;
         case 260:
         case 264:
         case 265:
         case 266:
         case 267:
         default:
            return false;
         case 261:
            if (this.selectAll) {
               this.editText = "";
               this.editCursor = 0;
            } else if (this.editCursor < this.editText.length()) {
               this.editText = this.editText.substring(0, this.editCursor) + this.editText.substring(this.editCursor + 1);
            }

            this.applyEditedText();
            break;
         case 262:
            this.editCursor = Math.min(this.editText.length(), this.editCursor + 1);
            break;
         case 263:
            this.editCursor = Math.max(0, this.editCursor - 1);
            break;
         case 268:
            this.editCursor = 0;
            break;
         case 269:
            this.editCursor = this.editText.length();
      }

      this.selectAll = false;
      return true;
   }

   private void insertText(String text) {
      if (text != null && !text.isEmpty()) {
         StringBuilder builder = new StringBuilder();
         text.codePoints().filter(var0 -> var0 >= 32 && var0 != 127).forEach(builder::appendCodePoint);
         if (this.selectAll) {
            this.editText = "";
            this.editCursor = 0;
         }

         int var3 = this.textTarget == WindowClickGuiScreen.TextTarget.COLOR ? 9 : 128;
         int count = var3 - this.editText.length();
         if (count <= 0) {
            this.selectAll = false;
         } else {
            String text2 = builder.length() > count ? builder.substring(0, count) : builder.toString();
            this.editText = this.editText.substring(0, this.editCursor) + text2 + this.editText.substring(this.editCursor);
            this.editCursor = this.editCursor + text2.length();
            this.selectAll = false;
            this.applyEditedText();
         }
      }
   }

   private void applyEditedText() {
      if (this.textTarget == WindowClickGuiScreen.TextTarget.STRING && this.editingString != null) {
         this.editingString.set(this.editText);
      } else if (this.textTarget == WindowClickGuiScreen.TextTarget.CONFIG) {
         for (WindowClickGuiScreen.Panel panel : this.panels) {
            if (panel instanceof WindowClickGuiScreen.ConfigPanel configPanel) {
               configPanel.name = this.editText;
               break;
            }
         }
      } else if (this.textTarget == WindowClickGuiScreen.TextTarget.COLOR && this.editingColor != null) {
         Color color = this.editingColor.parseHex(this.editText);
         if (color != null) {
            this.editingColor.set(color);
         }
      }
   }

   private String textWithCursor() {
      int count = Math.max(0, Math.min(this.editCursor, this.editText.length()));
      return this.editText.substring(0, count) + "|" + this.editText.substring(count);
   }

   private void finishTextEditing() {
      if (this.textTarget != WindowClickGuiScreen.TextTarget.NONE) {
         if (this.textTarget == WindowClickGuiScreen.TextTarget.COLOR && this.editingColor != null) {
            Color color = this.editingColor.parseHex(this.editText);
            this.editingColor.set(color != null ? color : this.colorBeforeEdit);
         } else {
            this.applyEditedText();
         }

         this.textTarget = WindowClickGuiScreen.TextTarget.NONE;
         this.editingString = null;
         this.editingColor = null;
         this.colorBeforeEdit = null;
         this.editText = "";
         this.editCursor = 0;
         this.selectAll = false;
      }
   }

   private void clampPanels() {
      float var1 = this.logicalWidth();
      float var2 = this.logicalHeight();

      for (WindowClickGuiScreen.Panel panel : this.panels) {
         panel.clampPosition(var1, var2);
      }
   }

   private static void loadPanelMemoryFromDisk() {
      if (!panelMemoryDiskLoaded) {
         panelMemoryDiskLoaded = true;
         if (!panelMemorySaved) {
            try {
               Path path = ConfigManager.INSTANCE.configDirectory().resolve("drop-clickgui-state.json");
               if (Files.isRegularFile(path)) {
                  try (BufferedReader bufferedReader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                     WindowClickGuiScreen.DropMemoryFile dropMemoryFile = (WindowClickGuiScreen.DropMemoryFile)STATE_GSON.fromJson(
                        bufferedReader, WindowClickGuiScreen.DropMemoryFile.class
                     );
                     if (dropMemoryFile != null && dropMemoryFile.panels != null && !dropMemoryFile.panels.isEmpty()) {
                        PANEL_MEMORY.clear();

                        for (Map.Entry entry : dropMemoryFile.panels.entrySet()) {
                           WindowClickGuiScreen.PanelMemory panelMemory = (WindowClickGuiScreen.PanelMemory)entry.getValue();
                           if (entry.getKey() != null && panelMemory != null) {
                              panelMemory.normalize();
                              PANEL_MEMORY.put((String)entry.getKey(), panelMemory);
                           }
                        }

                        PANEL_ORDER_MEMORY.clear();
                        if (dropMemoryFile.order != null) {
                           PANEL_ORDER_MEMORY.addAll(dropMemoryFile.order);
                        }

                        panelMemorySaved = !PANEL_MEMORY.isEmpty();
                        return;
                     }
                  }
               }
            } catch (Exception error) {
               Setsuna.LOGGER.warn("Failed to load Drop ClickGUI state; using defaults", error);
            }
         }
      }
   }

   private static void writePanelMemoryToDisk() {
      if (panelMemorySaved) {
         try {
            Path path = ConfigManager.INSTANCE.configDirectory().resolve("drop-clickgui-state.json");
            WindowClickGuiScreen.DropMemoryFile dropMemoryFile = new WindowClickGuiScreen.DropMemoryFile();
            dropMemoryFile.panels.putAll(PANEL_MEMORY);
            dropMemoryFile.order.addAll(PANEL_ORDER_MEMORY);

            try (BufferedWriter bufferedWriter = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
               STATE_GSON.toJson(dropMemoryFile, bufferedWriter);
            }
         } catch (Exception error) {
            Setsuna.LOGGER.warn("Failed to save Drop ClickGUI state", error);
         }
      }
   }

   private void restorePanelMemory() {
      if (panelMemorySaved) {
         HashMap map = new HashMap();

         for (WindowClickGuiScreen.Panel panel : this.panels) {
            map.put(panel.memoryId, panel);
            WindowClickGuiScreen.PanelMemory panelMemory = PANEL_MEMORY.get(panel.memoryId);
            if (panelMemory != null) {
               panel.x = panelMemory.x;
               panel.y = panelMemory.y;
               panel.scroll = panelMemory.scroll;
               panel.collapsed = panelMemory.collapsed;
               panel.expandProgress = panelMemory.collapsed ? 0.0F : 1.0F;
               if (panel instanceof WindowClickGuiScreen.ModulePanel modulePanel) {
                  for (WindowClickGuiScreen.Entry entry : modulePanel.entries) {
                     entry.expanded = panelMemory.expandedModules.contains(entry.module.id());
                     entry.expandProgress = entry.expanded ? 1.0F : 0.0F;
                  }

                  modulePanel.expandedHudComponents.clear();

                  for (EpsilonHudModule epsilonHudModule : HUD.INSTANCE.components()) {
                     if (panelMemory.expandedHudComponents.contains(epsilonHudModule.id())) {
                        modulePanel.expandedHudComponents.add(epsilonHudModule);
                        modulePanel.hudExpandProgress.put(epsilonHudModule, 1.0F);
                     }
                  }
               } else if (panel instanceof WindowClickGuiScreen.ConfigPanel configPanel) {
                  configPanel.name = panelMemory.configName;
               }
            }
         }

         ArrayList list = new ArrayList();

         for (String text : PANEL_ORDER_MEMORY) {
            WindowClickGuiScreen.Panel panel2 = (WindowClickGuiScreen.Panel)map.remove(text);
            if (panel2 != null) {
               list.add(panel2);
            }
         }

         list.addAll(map.values());
         this.panels.clear();
         this.panels.addAll(list);
      }
   }

   private void savePanelMemory() {
      if (!this.panels.isEmpty()) {
         PANEL_MEMORY.clear();
         PANEL_ORDER_MEMORY.clear();

         for (WindowClickGuiScreen.Panel panel : this.panels) {
            WindowClickGuiScreen.PanelMemory panelMemory = new WindowClickGuiScreen.PanelMemory();
            panelMemory.x = panel.x;
            panelMemory.y = panel.y;
            panelMemory.scroll = panel.scroll;
            panelMemory.collapsed = panel.collapsed;
            if (!(panel instanceof WindowClickGuiScreen.ModulePanel modulePanel)) {
               if (panel instanceof WindowClickGuiScreen.ConfigPanel configPanel) {
                  panelMemory.configName = configPanel.name;
               }
            } else {
               for (WindowClickGuiScreen.Entry entry : modulePanel.entries) {
                  if (entry.expanded) {
                     panelMemory.expandedModules.add(entry.module.id());
                  }
               }

               for (EpsilonHudModule epsilonHudModule : modulePanel.expandedHudComponents) {
                  panelMemory.expandedHudComponents.add(epsilonHudModule.id());
               }
            }

            PANEL_MEMORY.put(panel.memoryId, panelMemory);
            PANEL_ORDER_MEMORY.add(panel.memoryId);
         }

         panelMemorySaved = true;
         writePanelMemoryToDisk();
      }
   }

   private float configuredScale() {
      float var1 = clamp(
         ClickGui.INSTANCE.guiScale.get().intValue() / 100.0F, 0.65F, 1.25F
      );
      if (this.width <= 0) {
         return var1;
      }

      float var2 = this.width / 736.0F;
      return clamp(Math.min(var1, var2), 0.5F, 1.25F);
   }

   private double logical(double var1) {
      return var1 / this.activeScale;
   }

   private float logicalWidth() {
      return Math.max(1.0F, this.width / this.activeScale);
   }

   private float logicalHeight() {
      return Math.max(1.0F, this.height / this.activeScale);
   }

   private static float settingHeight(Setting<?> setting) {
      if (setting instanceof IntSetting || setting instanceof DoubleSetting) {
         return 30.0F;
      } else if (setting instanceof ColorSetting colorSetting) {
         return 17.0F + (colorSetting.allowAlpha() ? 4 : 3) * 10.0F;
      } else {
         return MusicPresetPreview.matches(setting) ? 40.0F : 17.0F;
      }
   }

   private static String categoryMemoryId(Category category2) {
      return switch (category2) {
         case COMBAT -> "Combat";
         case MISC -> "Misc";
         case HUD -> "HUD";
         case RENDER -> "Render";
         case MOVEMENT -> "Movement";
         case PLAYER -> "Player";
         case CLIENT -> "Client";
      };
   }

   private static String categoryIcon(Category category2) {
      return CategoryGlyphs.forCategory(category2);
   }

   private static int categoryColor(Category category2) {
      return switch (category2) {
         case COMBAT -> -12207894;
         case MISC -> -9402893;
         case HUD -> -6916882;
         case RENDER -> -11545147;
         case MOVEMENT -> -12335902;
         case PLAYER -> -9864974;
         case CLIENT -> -11871834;
      };
   }

   private static String currentConfigName() {
      String text = configProvider.currentName();
      return text != null && !text.isBlank() ? text : "default";
   }

   private static List<String> configProfiles() {
      List list = configProvider.profiles();
      return list == null ? List.of() : List.copyOf(list);
   }

   private static int accent() {
      Color color = ClickGui.INSTANCE.accent.get();
      return argb(255, color.getRed(), color.getGreen(), color.getBlue());
   }

   private static String fit(String text2, float var1, boolean var2) {
      String text = Objects.requireNonNullElse(text2, "");
      if (var1 <= 0.0F) {
         return "";
      }

      if (textWidth(text, var2) <= var1) {
         return text;
      }

      String text3 = "...";

      while (!text.isEmpty() && textWidth(text + text3, var2) > var1) {
         text = text.substring(0, text.length() - 1);
      }

      return text.isEmpty() ? "" : text + text3;
   }

   private static float textWidth(String text, boolean var1) {
      return var1 ? SkijaUi.boldTextWidth(text, 9.0F) : SkijaUi.textWidth(text, 9.0F);
   }

   private static void drawText(Canvas canvas, String text2, float var2, float var3, float var4, int var5, float var6) {
      SkijaUi.text(canvas, text2, var2 + 1.0F, var3 + 1.0F, var4, shadowColor(var5), var6);
      SkijaUi.text(canvas, text2, var2, var3, var4, var5, var6);
   }

   private static void drawBoldText(Canvas canvas, String text, float var2, float var3, float var4, int var5, float var6) {
      SkijaUi.boldText(canvas, text, var2 + 1.0F, var3 + 1.0F, var4, shadowColor(var5), var6);
      SkijaUi.boldText(canvas, text, var2, var3, var4, var5, var6);
   }

   private static int shadowColor(int var0) {
      return var0 & 0xFF000000 | (var0 & 16579836) >> 2;
   }

   private static void drawCentered(Canvas canvas, String text, float var2, float var3, float var4, float var5, int var6) {
      float var7 = SkijaUi.textWidth(text, 9.0F);
      drawText(canvas, text, var2 + (var4 - var7) * 0.5F, var3, var5, var6, 9.0F);
   }

   private static void drawGradientRect(Canvas canvas, float var1, float var2, float var3, float var4, int var5, int var6) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F)) {
         try {
            Shader shader = Shader.makeLinearGradient(var1, var2, var1 + var3, var2, new int[]{var5, var6});

            try {
               GRADIENT_PAINT.setShader(shader).setColor(-1).setAlpha(255);
               canvas.drawRect(Rect.makeXYWH(var1, var2, var3, var4), GRADIENT_PAINT);
            } catch (Throwable error) {
               if (shader != null) {
                  try {
                     shader.close();
                  } catch (Throwable error2) {
                     error.addSuppressed(error2);
                  }
               }

               throw error;
            }

            if (shader != null) {
               shader.close();
            }
         } finally {
            GRADIENT_PAINT.setShader(null).setAlpha(255);
         }
      }
   }

   private static void drawSliderLayer(Canvas canvas, float var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      if (!(var2 <= var1)) {
         if (!(var4 <= var1) && !(var3 >= var2)) {
            float var8 = Math.min(var2, var3);
            if (var8 > var1) {
               float var9 = Math.max(var1, var8 - 5.0F);
               if (var9 > var1) {
                  SkijaUi.fill(canvas, var1, var5, var9 - var1, var6, var7);
               }

               drawGradientRect(canvas, var9, var5, var8 - var9, var6, var7, withAlpha(var7, 0));
            }

            float var11 = Math.max(var1, var4);
            if (var2 > var11) {
               float var10 = Math.min(var2, var11 + 5.0F);
               drawGradientRect(canvas, var11, var5, var10 - var11, var6, withAlpha(var7, 0), var7);
               if (var2 > var10) {
                  SkijaUi.fill(canvas, var10, var5, var2 - var10, var6, var7);
               }
            }
         } else {
            SkijaUi.fill(canvas, var1, var5, var2 - var1, var6, var7);
         }
      }
   }

   private static String trimZeros(String text) {
      int count = text.length();

      while (count > 0 && text.charAt(count - 1) == '0') {
         count--;
      }

      if (count > 0 && text.charAt(count - 1) == '.') {
         count--;
      }

      return text.substring(0, count);
   }

   private static String tr(String text2, String text) {
      return TranslationKey.of("setsuna.gui." + text2, text).get();
   }

   private static boolean inside(double var0, double var2, float var4, float var5, float var6, float var7) {
      return var0 >= var4 && var0 < var4 + var6 && var2 >= var5 && var2 < var5 + var7;
   }

   private static float clamp(float var0, float var1, float var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   private static float animateTowards(float var0, float var1, float var2, float var3) {
      if (Math.abs(var1 - var0) < 0.002F) {
         return var1;
      }

      float var4 = 1.0F - (float)Math.exp(-var2 * Math.max(0.0F, var3));
      return var0 + (var1 - var0) * var4;
   }

   private static int argb(int var0, int var1, int var2, int var3) {
      return var0 << 24 | var1 << 16 | var2 << 8 | var3;
   }

   private static int withAlpha(int var0, int var1) {
      return Math.max(0, Math.min(255, var1)) << 24 | var0 & 16777215;
   }

   private static int mixColor(int var0, int var1, float var2) {
      float var3 = clamp(var2, 0.0F, 1.0F);
      int var4 = Math.round((var0 >>> 24 & 0xFF) + ((var1 >>> 24 & 0xFF) - (var0 >>> 24 & 0xFF)) * var3);
      int var5 = Math.round((var0 >>> 16 & 0xFF) + ((var1 >>> 16 & 0xFF) - (var0 >>> 16 & 0xFF)) * var3);
      int var6 = Math.round((var0 >>> 8 & 0xFF) + ((var1 >>> 8 & 0xFF) - (var0 >>> 8 & 0xFF)) * var3);
      int var7 = Math.round((var0 & 0xFF) + ((var1 & 0xFF) - (var0 & 0xFF)) * var3);
      return argb(var4, var5, var6, var7);
   }

   private final class ConfigPanel extends WindowClickGuiScreen.Panel {
      private static final float TOP_HEIGHT = 50.0F;
      private String name = "";

      private ConfigPanel(float x, float y) {
         super("Configs", WindowClickGuiScreen.tr("configs", "Configs"), "N", -12011042, x, y);
      }

      @Override
      protected float contentHeight() {
         return 50.0F + WindowClickGuiScreen.configProfiles().size() * 17.0F;
      }

      @Override
      protected void renderContent(Canvas canvas, float var2, float var3, float var4) {
         WindowClickGuiScreen.drawText(
            canvas,
            WindowClickGuiScreen.tr("current_colon", "Current:"),
            this.x + 5.0F,
            var2,
            16.0F,
            WindowClickGuiScreen.TEXT_DIM,
            9.0F
         );
         WindowClickGuiScreen.drawText(
            canvas,
            WindowClickGuiScreen.fit(WindowClickGuiScreen.currentConfigName(), 60.0F, false),
            this.x + 52.0F,
            var2,
            16.0F,
            WindowClickGuiScreen.CONFIG_GREEN,
            9.0F
         );
         float var5 = var2 + 16.0F;
         SkijaUi.fill(
            canvas,
            this.x + 5.0F,
            var5 + 1.0F,
            this.panelWidth - 10.0F,
            14.0F,
            WindowClickGuiScreen.argb(235, 42, 44, 50)
         );
         String text = WindowClickGuiScreen.this.textTarget == WindowClickGuiScreen.TextTarget.CONFIG ? WindowClickGuiScreen.this.textWithCursor() : this.name;
         if (text.isEmpty()) {
            text = WindowClickGuiScreen.tr("enter_name", "Enter name...");
         }

         WindowClickGuiScreen.drawText(
            canvas,
            WindowClickGuiScreen.fit(text, this.panelWidth - 16.0F, false),
            this.x + 7.0F,
            var5,
            16.0F,
            this.name.isEmpty() ? WindowClickGuiScreen.TEXT_OFF : WindowClickGuiScreen.TEXT,
            9.0F
         );
         float var7 = var2 + 32.0F;
         float var8 = (this.panelWidth - 17.0F) * 0.5F;
         SkijaUi.fill(
            canvas,
            this.x + 5.0F,
            var7 + 1.0F,
            var8,
            14.0F,
            WindowClickGuiScreen.argb(240, 48, 116, 60)
         );
         SkijaUi.fill(
            canvas,
            this.x + 12.0F + var8,
            var7 + 1.0F,
            var8,
            14.0F,
            WindowClickGuiScreen.argb(240, 55, 90, 139)
         );
         WindowClickGuiScreen.drawCentered(
            canvas,
            WindowClickGuiScreen.tr("save", "Save"),
            this.x + 5.0F,
            var7,
            var8,
            16.0F,
            WindowClickGuiScreen.TEXT
         );
         WindowClickGuiScreen.drawCentered(
            canvas,
            WindowClickGuiScreen.tr("load", "Load"),
            this.x + 12.0F + var8,
            var7,
            var8,
            16.0F,
            WindowClickGuiScreen.TEXT
         );
         float var9 = var2 + 50.0F;

         for (String text2 : WindowClickGuiScreen.configProfiles()) {
            this.drawSettingSection(canvas, var9, 17.0F);
            WindowClickGuiScreen.drawText(
               canvas,
               WindowClickGuiScreen.fit(text2, this.panelWidth - 24.0F, false),
               this.x + 7.0F,
               var9,
               17.0F,
               WindowClickGuiScreen.TEXT,
               9.0F
            );
            float var12 = this.x + this.panelWidth - 21.0F;
            SkijaUi.fill(
               canvas,
               var12,
               var9 + 2.0F,
               15.0F,
               13.0F,
               WindowClickGuiScreen.DELETE_BACKGROUND
            );
            WindowClickGuiScreen.drawCentered(
               canvas, "x", var12, var9, 15.0F, 17.0F, WindowClickGuiScreen.TEXT
            );
            var9 += 17.0F;
         }
      }

      @Override
      protected boolean clickContent(float var1, float var2, int var3) {
         float var4 = this.y + 20.0F;
         if (WindowClickGuiScreen.inside(
               var1,
               var2,
               this.x + 5.0F,
               var4 + 16.0F,
               this.panelWidth - 10.0F,
               16.0F
            )
            && var3 == 0) {
            WindowClickGuiScreen.this.focusConfigName(this.name);
            return true;
         }

         float var5 = (this.panelWidth - 17.0F) * 0.5F;
         if (WindowClickGuiScreen.inside(
               var1, var2, this.x + 5.0F, var4 + 32.0F, var5, 16.0F
            )
            && var3 == 0) {
            WindowClickGuiScreen.configProvider.save(this.configTargetName());
            return true;
         }

         if (WindowClickGuiScreen.inside(
               var1, var2, this.x + 12.0F + var5, var4 + 32.0F, var5, 16.0F
            )
            && var3 == 0) {
            WindowClickGuiScreen.configProvider.load(this.configTargetName());
            return true;
         }

         float var6 = var4 + 50.0F;

         for (String text : WindowClickGuiScreen.configProfiles()) {
            if (WindowClickGuiScreen.inside(var1, var2, this.x, var6, this.panelWidth, 17.0F)) {
               if (var3 == 1 || var1 >= this.x + this.panelWidth - 22.0F) {
                  WindowClickGuiScreen.configProvider.delete(text);
               } else if (var3 == 0) {
                  this.name = text;
               }

               return true;
            }

            var6 += 17.0F;
         }

         return false;
      }

      private String configTargetName() {
         return this.name.isBlank() ? WindowClickGuiScreen.currentConfigName() : this.name.trim();
      }
   }

   public interface ConfigProvider {
      default String currentName() {
         return "default";
      }

      default List<String> profiles() {
         return List.of();
      }

      default void save(String text) {
      }

      default void load(String text) {
      }

      default void delete(String text) {
      }

      default void persist() {
      }
   }

   private static final class DropMemoryFile {
      private Map<String, WindowClickGuiScreen.PanelMemory> panels = new HashMap<>();
      private List<String> order = new ArrayList<>();
   }

   private final class EmptyPanel extends WindowClickGuiScreen.Panel {
      private EmptyPanel(String title, float x, float y) {
         super(title, title, "N", WindowClickGuiScreen.accent(), x, y);
      }

      @Override
      protected float contentHeight() {
         return 0.0F;
      }

      @Override
      protected void renderContent(Canvas canvas, float var2, float var3, float var4) {
      }

      @Override
      protected boolean clickContent(float var1, float var2, int var3) {
         return false;
      }
   }

   private static final class Entry {
      private final Module module;
      private boolean expanded;
      private float expandProgress;

      private Entry(Module module2, boolean var2) {
         this.module = module2;
         this.expanded = var2;
      }
   }

   private final class ModulePanel extends WindowClickGuiScreen.Panel {
      private final List<WindowClickGuiScreen.Entry> entries = new ArrayList<>();
      private final Set<EpsilonHudModule> expandedHudComponents = new HashSet<>();
      private final Map<EpsilonHudModule, Float> hudExpandProgress = new HashMap<>();

      private ModulePanel(Category category, List<Module> modules, float x, float y) {
         this(categoryMemoryId(category), category.displayName(), categoryIcon(category), categoryColor(category), modules, x, y);
      }

      private ModulePanel(List<Module> modules) {
         this("Search", "Search results", categoryIcon(Category.CLIENT), accent(), modules, 0.0F, 0.0F);
      }

      private ModulePanel(String id, String title, String icon, int color, List<Module> modules, float x, float y) {
         super(id, title, icon, color, x, y);

         for (Module module : modules) {
            this.entries.add(new WindowClickGuiScreen.Entry(module, false));
         }
      }

      @Override
      protected float contentHeight() {
         float var1 = this.entries.isEmpty() ? 17.0F : 0.0F;

         for (WindowClickGuiScreen.Entry entry : this.entries) {
            var1 += 17.0F;
            var1 += this.entryDetailsHeight(entry) * entry.expandProgress;
         }

         return var1;
      }

      @Override
      protected void updateAnimations() {
         for (WindowClickGuiScreen.Entry entry : this.entries) {
            entry.expandProgress = WindowClickGuiScreen.animateTowards(
               entry.expandProgress,
               entry.expanded ? 1.0F : 0.0F,
               14.0F,
               WindowClickGuiScreen.this.animationDelta
            );
         }

         for (EpsilonHudModule epsilonHudModule : HUD.INSTANCE.components()) {
            float var3 = this.hudExpandProgress.getOrDefault(epsilonHudModule, 0.0F);
            float var4 = this.expandedHudComponents.contains(epsilonHudModule) ? 1.0F : 0.0F;
            this.hudExpandProgress
               .put(epsilonHudModule, WindowClickGuiScreen.animateTowards(var3, var4, 14.0F, WindowClickGuiScreen.this.animationDelta));
         }
      }

      @Override
      protected void renderContent(Canvas canvas, float var2, float var3, float var4) {
         float var5 = var2;
         if (this.entries.isEmpty()) {
            drawText(canvas, "No modules found", this.x + 7.0F, var2, 17.0F, TEXT_DIM, 8.0F);
         }

         for (WindowClickGuiScreen.Entry entry : this.entries) {
            this.renderModule(canvas, entry, var5, var3, var4);
            var5 += 17.0F;
            float var8 = this.entryDetailsHeight(entry) * entry.expandProgress;
            if (!(var8 <= 0.1F)) {
               canvas.save();
               canvas.clipRect(Rect.makeXYWH(this.x + 3.0F, var5, this.panelWidth - 6.0F, var8));
               this.renderEntryDetails(canvas, entry, var5, var3, var4);
               canvas.restore();
               var5 += var8;
            }
         }
      }

      private float renderEntryDetails(Canvas canvas, WindowClickGuiScreen.Entry entry, float var3, float var4, float var5) {
         float var6 = var3;
         this.renderModuleKeybind(canvas, entry.module, var3, var4, var5);
         var3 += 17.0F;
         if (entry.module == HUD.INSTANCE) {
            for (EpsilonHudModule epsilonHudModule : HUD.INSTANCE.components()) {
               this.renderHudComponent(canvas, epsilonHudModule, var3, var4, var5);
               var3 += 17.0F;
               float var9 = this.componentSettingsHeight(epsilonHudModule) * this.hudExpandProgress.getOrDefault(epsilonHudModule, 0.0F);
               if (!(var9 <= 0.1F)) {
                  canvas.save();
                  canvas.clipRect(Rect.makeXYWH(this.x + 3.0F, var3, this.panelWidth - 6.0F, var9));
                  float var10 = var3;

                  for (Setting setting2 : epsilonHudModule.settings()) {
                     if (!this.isHudPosition(epsilonHudModule, setting2) && setting2.visible()) {
                        this.renderSetting(canvas, setting2, var10, var4, var5, true);
                        var10 += WindowClickGuiScreen.settingHeight(setting2);
                     }
                  }

                  canvas.restore();
                  var3 += var9;
               }
            }
         } else {
            for (Setting setting : entry.module.settings()) {
               if (setting.visible()) {
                  this.renderSetting(canvas, setting, var3, var4, var5);
                  var3 += WindowClickGuiScreen.settingHeight(setting);
               }
            }
         }

         return var3 - var6;
      }

      private float entryDetailsHeight(WindowClickGuiScreen.Entry entry) {
         float var2 = 17.0F;
         if (entry.module != HUD.INSTANCE) {
            for (Setting setting : entry.module.settings()) {
               if (setting.visible()) {
                  var2 += WindowClickGuiScreen.settingHeight(setting);
               }
            }

            return var2;
         } else {
            for (EpsilonHudModule epsilonHudModule : HUD.INSTANCE.components()) {
               var2 += 17.0F
                  + this.componentSettingsHeight(epsilonHudModule) * this.hudExpandProgress.getOrDefault(epsilonHudModule, 0.0F);
            }

            return var2;
         }
      }

      private float componentSettingsHeight(EpsilonHudModule epsilonHudModule) {
         float var2 = 0.0F;

         for (Setting setting : epsilonHudModule.settings()) {
            if (!this.isHudPosition(epsilonHudModule, setting) && setting.visible()) {
               var2 += WindowClickGuiScreen.settingHeight(setting);
            }
         }

         return var2;
      }

      private void renderModule(Canvas canvas, WindowClickGuiScreen.Entry entry, float var3, float var4, float var5) {
         Module module2 = entry.module;
         if (OfflineModuleCatalog.isEntry(module2)) {
            float rowHeight = 17.0F;
            String label = OfflineModuleCatalog.statusLabel();
            float nameWidth = this.panelWidth - SkijaUi.textWidth(label, 7.0F) - 16.0F;
            WindowClickGuiScreen.drawText(canvas, WindowClickGuiScreen.fit(module2.displayName(), nameWidth, false),
               this.x + 6.0F, var3, rowHeight, TEXT, 8.0F);
            this.drawRight(canvas, label, this.x + this.panelWidth - 5.0F, var3, TEXT, 7.0F);
            return;
         }
         int var7 = module2.isEnabled() ? this.headerColor : -1775639;
         String text2 = module2.displayName();
         WindowClickGuiScreen.drawText(
            canvas,
            WindowClickGuiScreen.fit(text2, this.panelWidth - 22.0F, false),
            this.x + 7.0F,
            var3,
            17.0F,
            var7,
            9.0F
         );
         String text;
         if (WindowClickGuiScreen.this.capturingModule == module2) {
            text = "...";
         } else {
            text = entry.expanded ? "^" : "v";
         }

         if (!text.isEmpty()) {
            float var10 = SkijaUi.textWidth(text, 9.0F);
            WindowClickGuiScreen.drawText(
               canvas,
               text,
               this.x + this.panelWidth - 6.0F - var10,
               var3,
               17.0F,
               WindowClickGuiScreen.TEXT,
               9.0F
            );
         }
      }

      private void renderModuleKeybind(Canvas canvas, Module module, float var3, float var4, float var5) {
         this.drawSettingSection(canvas, var3, 17.0F);
         WindowClickGuiScreen.drawText(
            canvas,
            WindowClickGuiScreen.tr("keybind", "Keybind"),
            this.x + 7.0F,
            var3,
            17.0F,
            WindowClickGuiScreen.TEXT_DIM,
            7.5F
         );
         String text = WindowClickGuiScreen.this.capturingModule == module ? "..." : KeyBindText.of(module.keyBind());
         if (text == null || text.isBlank()) {
            text = WindowClickGuiScreen.tr("none", "NONE");
         }

         this.drawRight(
            canvas,
            WindowClickGuiScreen.fit(text, 45.0F, false),
            var3,
            17.0F,
            WindowClickGuiScreen.this.capturingModule == module ? this.headerColor : WindowClickGuiScreen.TEXT,
            7.5F
         );
      }

      private void renderHudComponent(Canvas canvas, EpsilonHudModule epsilonHudModule, float var3, float var4, float var5) {
         this.drawSettingSection(canvas, var3, 17.0F);
         BooleanSetting booleanSetting = HUD.INSTANCE.componentSetting(epsilonHudModule);
         String text = epsilonHudModule.displayName();
         WindowClickGuiScreen.drawText(
            canvas,
            WindowClickGuiScreen.fit(text, 65.0F, false),
            this.x + 7.0F,
            var3,
            17.0F,
            booleanSetting.get() ? WindowClickGuiScreen.TEXT : WindowClickGuiScreen.TEXT_DIM,
            7.5F
         );
         String text2 = this.expandedHudComponents.contains(epsilonHudModule) ? "-" : "+";
         WindowClickGuiScreen.drawText(
            canvas,
            text2,
            this.x + this.panelWidth - 31.0F,
            var3,
            17.0F,
            WindowClickGuiScreen.TEXT_DIM,
            7.5F
         );
         SkijaUi.fill(
            canvas,
            this.x + this.panelWidth - 14.0F,
            var3 + 4.0F,
            8.0F,
            8.0F,
            booleanSetting.get() ? this.headerColor : WindowClickGuiScreen.TRACK
         );
      }

      private void renderSetting(Canvas canvas, Setting<?> setting, float var3, float var4, float var5) {
         this.renderSetting(canvas, setting, var3, var4, var5, false);
      }

      private void renderSetting(Canvas canvas, Setting<?> setting, float var3, float var4, float var5, boolean var6) {
         float var7 = WindowClickGuiScreen.settingHeight(setting);
         this.drawSettingSection(canvas, var3, var7);
         if (setting instanceof ButtonSetting) {
            String text2 = WindowClickGuiScreen.fit(setting.displayName(), this.panelWidth - 10.0F, false);
            float var25 = SkijaUi.textWidth(text2, 9.0F);
            WindowClickGuiScreen.drawText(
               canvas,
               text2,
               this.x + (this.panelWidth - var25) * 0.5F,
               var3,
               17.0F,
               this.headerColor,
               9.0F
            );
         } else {
            float var8 = setting instanceof ColorSetting
               ? (var6 ? 28.0F : 34.0F)
               : (
                  setting instanceof StringSetting && !(setting instanceof FontSetting)
                     ? (var6 ? 34.0F : 38.0F)
                     : (var6 ? 56.0F : 62.0F)
               );
            WindowClickGuiScreen.drawText(
               canvas,
               WindowClickGuiScreen.fit(setting.displayName(), var8, false),
               this.x + (var6 ? 10.0F : 7.0F),
               var3,
               17.0F,
               WindowClickGuiScreen.TEXT_DIM,
               7.5F
            );
            if (setting instanceof BooleanSetting booleanSetting) {
               float var17 = this.x + this.panelWidth - 14.0F;
               float var18 = var3 + 4.0F;
               SkijaUi.fill(
                  canvas,
                  var17,
                  var18,
                  8.0F,
                  8.0F,
                  booleanSetting.get() ? this.headerColor : WindowClickGuiScreen.TRACK
               );
            } else if (setting instanceof FontSetting fontSetting) {
               this.drawRight(
                  canvas,
                  WindowClickGuiScreen.fit(fontSetting.displayValue(), 42.0F, false),
                  var3,
                  17.0F,
                  this.headerColor,
                  7.5F
               );
            } else if (setting instanceof EnumSetting enumSetting) {
               this.drawRight(
                  canvas,
                  WindowClickGuiScreen.fit(enumSetting.displayValue(), 42.0F, false),
                  var3,
                  17.0F,
                  this.headerColor,
                  7.5F
               );
               if (MusicPresetPreview.matches(setting)) {
                  MusicPresetPreview.draw(
                     canvas,
                     this.x + 4.0F,
                     var3 + 17.0F,
                     Math.max(1.0F, this.panelWidth - 8.0F),
                     var7 - 17.0F,
                     1.0F
                  );
               }
            } else if (setting instanceof IntSetting intSetting) {
               this.renderNumberSlider(canvas, var3, intSetting.fraction(), Integer.toString(intSetting.get()));
            } else if (setting instanceof DoubleSetting doubleSetting) {
               this.renderNumberSlider(canvas, var3, doubleSetting.fraction(), WindowClickGuiScreen.trimZeros(String.format(Locale.ROOT, "%.3f", doubleSetting.get())));
            } else if (setting instanceof ColorSetting colorSetting) {
               this.renderColor(canvas, colorSetting, var3);
            } else if (setting instanceof KeybindSetting keybindSetting) {
               String text = WindowClickGuiScreen.this.capturingKeybind == keybindSetting ? "..." : KeyBindText.of(keybindSetting.get());
               this.drawRight(
                  canvas,
                  text.isEmpty() ? WindowClickGuiScreen.tr("none", "NONE") : WindowClickGuiScreen.fit(text, 43.0F, false),
                  var3,
                  17.0F,
                  this.headerColor,
                  7.5F
               );
            } else if (setting instanceof StringSetting stringSetting) {
               boolean var27 = WindowClickGuiScreen.this.textTarget == WindowClickGuiScreen.TextTarget.STRING
                  && WindowClickGuiScreen.this.editingString == stringSetting;
               String text3 = WindowClickGuiScreen.this.textTarget == WindowClickGuiScreen.TextTarget.STRING
                     && WindowClickGuiScreen.this.editingString == stringSetting
                  ? WindowClickGuiScreen.this.textWithCursor()
                  : stringSetting.get();
               float var19 = this.x + this.panelWidth - 60.0F;
               float var20 = var3 + 2.0F;
               float var21 = 54.0F;
               float var22 = 12.0F;
               SkijaUi.fill(canvas, var19, var20, var21, var22, var27 ? this.headerColor : WindowClickGuiScreen.TRACK);
               SkijaUi.fill(
                  canvas,
                  var19 + 1.0F,
                  var20 + 1.0F,
                  var21 - 2.0F,
                  var22 - 2.0F,
                  WindowClickGuiScreen.BODY
               );
               String text4 = text3.isEmpty() ? WindowClickGuiScreen.tr("empty", "Empty") : text3;
               WindowClickGuiScreen.drawText(
                  canvas,
                  WindowClickGuiScreen.fit(text4, var21 - 8.0F, false),
                  var19 + 4.0F,
                  var20,
                  var22,
                  text3.isEmpty() ? WindowClickGuiScreen.TEXT_OFF : WindowClickGuiScreen.TEXT,
                  7.5F
               );
            }
         }
      }

      private void renderNumberSlider(Canvas canvas, float var2, float var3, String text) {
         float var5 = this.numberTrackX();
         float var6 = this.numberTrackWidth();
         float var7 = var2 + 22.0F;
         this.renderMovingValueSlider(canvas, var5, var7, var6, var3, text, this.headerColor, 14.0F);
      }

      private void renderColor(Canvas canvas, ColorSetting colorSetting, float var3) {
         Color color = colorSetting.get();
         float var5 = this.x + this.panelWidth - 72.0F;
         float var6 = var3 + 2.0F;
         float var7 = 52.0F;
         float var8 = 12.0F;
         boolean var9 = WindowClickGuiScreen.this.textTarget == WindowClickGuiScreen.TextTarget.COLOR && WindowClickGuiScreen.this.editingColor == colorSetting;
         String text = var9 ? WindowClickGuiScreen.this.textWithCursor() : colorSetting.hex();
         SkijaUi.fill(canvas, var5, var6, var7, var8, var9 ? this.headerColor : WindowClickGuiScreen.TRACK);
         SkijaUi.fill(
            canvas,
            var5 + 1.0F,
            var6 + 1.0F,
            var7 - 2.0F,
            var8 - 2.0F,
            WindowClickGuiScreen.BODY
         );
         WindowClickGuiScreen.drawText(
            canvas,
            WindowClickGuiScreen.fit(text, var7 - 6.0F, false),
            var5 + 3.0F,
            var6,
            var8,
            var9 ? WindowClickGuiScreen.TEXT : WindowClickGuiScreen.TEXT_DIM,
            7.5F
         );
         SkijaUi.fill(
            canvas,
            this.x + this.panelWidth - 16.0F,
            var3 + 4.0F,
            10.0F,
            8.0F,
            colorSetting.argb()
         );
         int[] array3 = new int[]{color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha()};
         int[] array = new int[]{
            WindowClickGuiScreen.argb(255, 232, 84, 84),
            WindowClickGuiScreen.argb(255, 84, 218, 117),
            WindowClickGuiScreen.argb(255, 84, 151, 235),
            WindowClickGuiScreen.argb(255, 226, 228, 233)
         };
         String[] array2 = new String[]{"R", "G", "B", "A"};
         int var14 = colorSetting.allowAlpha() ? 4 : 3;

         for (int index = 0; index < var14; index++) {
            float var16 = var3 + 17.0F + index * 10.0F;
            WindowClickGuiScreen.drawBoldText(
               canvas,
               array2[index],
               this.x + 6.0F,
               var16,
               10.0F,
               array[index],
               7.5F
            );
            float var17 = this.colorTrackX();
            float var18 = this.colorTrackWidth();
            String text2 = Integer.toString(array3[index]);
            this.renderMovingValueSlider(
               canvas,
               var17,
               var16 + 5.0F,
               var18,
               array3[index] / 255.0F,
               text2,
               array[index],
               10.0F
            );
         }
      }

      private void renderMovingValueSlider(Canvas canvas, float var2, float var3, float var4, float var5, String text, int var7, float var8) {
         float var9 = WindowClickGuiScreen.clamp(var5, 0.0F, 1.0F);
         float var10 = var2 + var4;
         float var11 = var2 + var4 * var9;
         float var12 = SkijaUi.textWidth(text, 7.5F);
         float var13 = var11 + 5.0F;
         if (var13 + var12 > var10) {
            var13 = var11 - 5.0F - var12;
         }

         var13 = WindowClickGuiScreen.clamp(var13, var2, Math.max(var2, var10 - var12));
         float var14 = var13 - 2.5F;
         float var15 = var13 + var12 + 2.5F;
         WindowClickGuiScreen.drawSliderLayer(canvas, var2, var10, var14, var15, var3, 2.0F, WindowClickGuiScreen.TRACK);
         WindowClickGuiScreen.drawSliderLayer(canvas, var2, var11, var14, var15, var3, 2.0F, var7);
         SkijaUi.fill(
            canvas,
            var11 - 1.5F,
            var3 - 3.0F,
            3.0F,
            8.0F,
            var7
         );
         WindowClickGuiScreen.drawText(
            canvas, text, var13, var3 - 7.0F, var8, WindowClickGuiScreen.TEXT, 7.5F
         );
      }

      private void drawRight(Canvas canvas, String text, float var3, float var4, int var5, float var6) {
         float var7 = SkijaUi.textWidth(text, var6);
         WindowClickGuiScreen.drawText(canvas, text, this.x + this.panelWidth - 6.0F - var7, var3, var4, var5, var6);
      }

      private float numberTrackX() {
         return this.x + 7.0F;
      }

      private float numberTrackWidth() {
         return Math.max(12.0F, this.panelWidth - 14.0F);
      }

      private float colorTrackX() {
         return this.x + 16.0F;
      }

      private float colorTrackWidth() {
         return Math.max(12.0F, this.panelWidth - 23.0F);
      }

      @Override
      protected boolean clickContent(float var1, float var2, int var3) {
         float var4 = this.y + 20.0F;

         for (WindowClickGuiScreen.Entry entry : this.entries) {
            if (WindowClickGuiScreen.inside(var1, var2, this.x, var4, this.panelWidth, 17.0F)) {
               if (OfflineModuleCatalog.isEntry(entry.module)) {
                  return true;
               }
               if (var3 == 2) {
                  WindowClickGuiScreen.this.capturingModule = entry.module;
               } else if (var3 == 1) {
                  entry.expanded = !entry.expanded;
               } else if (var3 == 0) {
                  entry.module.interactFromClickGui();
               }

               this.clampScroll(WindowClickGuiScreen.this.logicalHeight());
               return true;
            }

            var4 += 17.0F;
            float var7 = this.entryDetailsHeight(entry) * entry.expandProgress;
            if (!(var7 <= 0.1F)) {
               if (entry.expandProgress < 0.995F) {
                  var4 += var7;
               } else {
                  if (WindowClickGuiScreen.inside(var1, var2, this.x, var4, this.panelWidth, 17.0F)) {
                     if (var3 == 0) {
                        WindowClickGuiScreen.this.capturingModule = entry.module;
                     } else if (var3 == 1) {
                        entry.module.setKeyBind(-1);
                        WindowClickGuiScreen.this.capturingModule = null;
                     }

                     return true;
                  }

                  var4 += 17.0F;
                  if (entry.module != HUD.INSTANCE) {
                     for (Setting setting2 : entry.module.settings()) {
                        if (setting2.visible()) {
                           float var18 = WindowClickGuiScreen.settingHeight(setting2);
                           if (WindowClickGuiScreen.inside(var1, var2, this.x, var4, this.panelWidth, var18)) {
                              this.clickSetting(setting2, var4, var1, var2, var3);
                              this.clampScroll(WindowClickGuiScreen.this.logicalHeight());
                              return true;
                           }

                           var4 += var18;
                        }
                     }
                  } else {
                     for (EpsilonHudModule epsilonHudModule : HUD.INSTANCE.components()) {
                        if (WindowClickGuiScreen.inside(var1, var2, this.x, var4, this.panelWidth, 17.0F)) {
                           BooleanSetting booleanSetting = HUD.INSTANCE.componentSetting(epsilonHudModule);
                           boolean var19 = var1 >= this.x + this.panelWidth - 38.0F
                              && var1 < this.x + this.panelWidth - 17.0F;
                           if (var3 == 1 || var3 == 0 && var19) {
                              if (!this.expandedHudComponents.add(epsilonHudModule)) {
                                 this.expandedHudComponents.remove(epsilonHudModule);
                              }
                           } else if (var3 == 0) {
                              NotificationManager.INSTANCE.withoutModuleFeedback(booleanSetting::toggle);
                           }

                           this.clampScroll(WindowClickGuiScreen.this.logicalHeight());
                           return true;
                        }

                        var4 += 17.0F;
                        float var10 = this.hudExpandProgress.getOrDefault(epsilonHudModule, 0.0F);
                        float var11 = this.componentSettingsHeight(epsilonHudModule) * var10;
                        if (!(var11 <= 0.1F)) {
                           if (var10 < 0.995F) {
                              var4 += var11;
                           } else {
                              for (Setting setting : epsilonHudModule.settings()) {
                                 if (!this.isHudPosition(epsilonHudModule, setting) && setting.visible()) {
                                    float var14 = WindowClickGuiScreen.settingHeight(setting);
                                    if (WindowClickGuiScreen.inside(var1, var2, this.x, var4, this.panelWidth, var14)) {
                                       this.clickSetting(setting, var4, var1, var2, var3);
                                       this.clampScroll(WindowClickGuiScreen.this.logicalHeight());
                                       return true;
                                    }

                                    var4 += var14;
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }

         return false;
      }

      private void clickSetting(Setting<?> setting, float var2, float var3, float var4, int var5) {
         if (setting instanceof BooleanSetting booleanSetting) {
            if (var5 == 0 || var5 == 1) {
               NotificationManager.INSTANCE.withoutModuleFeedback(booleanSetting::toggle);
            }
         } else if (setting instanceof FontSetting fontSetting) {
            if (var5 == 0 || var5 == 1) {
               fontSetting.cycle(var5 == 1 ? -1 : 1);
            }
         } else if (setting instanceof EnumSetting enumSetting) {
            if (var5 == 0 || var5 == 1) {
               enumSetting.cycle(var5 == 1 ? -1 : 1);
            }
         } else if (setting instanceof IntSetting intSetting) {
            if (var5 == 1) {
               intSetting.set(intSetting.get() - intSetting.step());
            } else if (var5 == 0) {
               WindowClickGuiScreen.this.beginNumberDrag(setting, this.numberTrackX(), this.numberTrackWidth(), var3);
            }
         } else if (setting instanceof DoubleSetting doubleSetting) {
            if (var5 == 1) {
               doubleSetting.set(doubleSetting.get() - doubleSetting.step());
            } else if (var5 == 0) {
               WindowClickGuiScreen.this.beginNumberDrag(setting, this.numberTrackX(), this.numberTrackWidth(), var3);
            }
         } else if (setting instanceof ColorSetting colorSetting) {
            float var15 = this.x + this.panelWidth - 72.0F;
            if (var5 == 0
               && WindowClickGuiScreen.inside(
                  var3, var4, var15, var2 + 2.0F, 52.0F, 12.0F
               )) {
               WindowClickGuiScreen.this.focusColor(colorSetting);
            } else if (var5 == 1) {
               colorSetting.reset();
            } else if (var5 == 0 && var4 >= var2 + 17.0F) {
               int var16 = (int)((var4 - var2 - 17.0F) / 10.0F);
               int var17 = colorSetting.allowAlpha() ? 4 : 3;
               if (var16 >= 0 && var16 < var17) {
                  WindowClickGuiScreen.this.draggingColor = colorSetting;
                  WindowClickGuiScreen.this.draggingColorChannel = var16;
                  WindowClickGuiScreen.this.draggingTrackX = this.colorTrackX();
                  WindowClickGuiScreen.this.draggingTrackWidth = this.colorTrackWidth();
                  WindowClickGuiScreen.this.updateColor(var3);
               }
            }
         } else if (setting instanceof KeybindSetting keybindSetting) {
            if (var5 == 1) {
               keybindSetting.set(-1);
            } else if (var5 == 0) {
               WindowClickGuiScreen.this.capturingKeybind = keybindSetting;
            }
         } else if (setting instanceof StringSetting stringSetting) {
            if (var5 == 1) {
               stringSetting.reset();
            } else if (var5 == 0) {
               WindowClickGuiScreen.this.focusString(stringSetting);
            }
         } else if (setting instanceof ButtonSetting buttonSetting && var5 == 0) {
            buttonSetting.press();
         }
      }

      private boolean isHudPosition(EpsilonHudModule epsilonHudModule, Setting<?> setting) {
         return setting == epsilonHudModule.xPosition || setting == epsilonHudModule.yPosition;
      }
   }

   private abstract class Panel {
      private final String memoryId;
      private final String title;
      private final String icon;
      protected final int headerColor;
      protected final float panelWidth;
      protected float x;
      protected float y;
      private float scroll;
      private boolean collapsed = true;
      private float expandProgress;

      private Panel(String memoryId, String title, String icon, int headerColor, float x, float y) {
         this.memoryId = memoryId;
         this.title = title;
         this.icon = icon;
         this.headerColor = headerColor;
         this.x = x;
         this.y = y;
         this.panelWidth = 112.0F;
      }

      private void render(Canvas canvas, float var2) {
         this.updateAnimations();
         this.expandProgress = WindowClickGuiScreen.animateTowards(
            this.expandProgress,
            this.collapsed ? 0.0F : 1.0F,
            14.0F,
            WindowClickGuiScreen.this.animationDelta
         );
         float var3 = this.bodyHeight(var2);
         SkijaUi.fill(
            canvas,
            this.x - 1.0F,
            this.y - 1.0F,
            this.panelWidth + 2.0F,
            22.0F,
            WindowClickGuiScreen.PANEL_EDGE
         );
         WindowClickGuiScreen.drawGradientRect(
            canvas,
            this.x,
            this.y,
            this.panelWidth,
            20.0F,
            WindowClickGuiScreen.mixColor(this.headerColor, -15261143, 0.24F),
            this.headerColor
         );
         SkijaUi.icon(
            canvas,
            this.icon,
            this.x + 5.0F,
            this.y,
            20.0F,
            WindowClickGuiScreen.TEXT,
            11.5F,
            SkijaUi.IconSet.LUCIDE
         );
         WindowClickGuiScreen.drawBoldText(
            canvas,
            WindowClickGuiScreen.fit(this.title, this.panelWidth - 39.0F, true),
            this.x + 23.0F,
            this.y,
            20.0F,
            WindowClickGuiScreen.TEXT,
            9.0F
         );
         String text = this.collapsed ? "v" : "^";
         float var5 = SkijaUi.textWidth(text, 9.0F);
         WindowClickGuiScreen.drawText(
            canvas,
            text,
            this.x + this.panelWidth - 7.0F - var5,
            this.y,
            20.0F,
            WindowClickGuiScreen.TEXT,
            9.0F
         );
         if (!(var3 <= 0.1F)) {
            float var6 = this.y + 20.0F;
            float var7 = this.bodyX();
            float var8 = this.bodyWidth();
            SkijaUi.fill(
               canvas,
               var7 - 1.0F,
               var6,
               var8 + 2.0F,
               var3 + 1.0F,
               WindowClickGuiScreen.PANEL_EDGE
            );
            SkijaUi.fill(canvas, var7, var6, var8, var3, WindowClickGuiScreen.BODY);
            canvas.save();
            canvas.clipRect(Rect.makeXYWH(var7, var6, var8, var3));
            this.renderContent(canvas, var6 - this.scroll, var6, var3);
            canvas.restore();
            this.renderScrollbar(canvas, var6, var3);
         }
      }

      private boolean mouseClicked(float var1, float var2, int var3, float var4) {
         if (!WindowClickGuiScreen.inside(var1, var2, this.x, this.y, this.panelWidth, 20.0F)) {
            return !this.collapsed
                  && WindowClickGuiScreen.inside(var1, var2, this.bodyX(), this.y + 20.0F, this.bodyWidth(), this.bodyHeight(var4))
               ? this.clickContent(var1, var2 + this.scroll, var3)
               : false;
         }

         if (this == WindowClickGuiScreen.this.searchResults) {
            return true;
         }

         if (var3 == 1 || var3 == 0 && var1 >= this.x + this.panelWidth - 20.0F) {
            this.collapsed = !this.collapsed;
            this.clampScroll(var4);
         } else if (var3 == 0) {
            WindowClickGuiScreen.this.draggingPanel = this;
            WindowClickGuiScreen.this.dragOffsetX = var1 - this.x;
            WindowClickGuiScreen.this.dragOffsetY = var2 - this.y;
         }

         return true;
      }

      private boolean scrollAt(float var1, float var2, float var3, float var4) {
         float var5 = this.bodyHeight(var4);
         if (!this.collapsed
            && !(var5 <= 0.0F)
            && WindowClickGuiScreen.inside(var1, var2, this.bodyX(), this.y + 20.0F, this.bodyWidth(), var5)) {
            this.scroll = this.scroll - var3 * 22.0F;
            this.clampScroll(var4);
            return true;
         } else {
            return false;
         }
      }

      private float bodyHeight(float var1) {
         return this.expandedBodyHeight(var1) * this.expandProgress;
      }

      private float expandedBodyHeight(float var1) {
         float var2 = Math.max(0.0F, var1 - this.y - 20.0F - 12.0F);
         return Math.min(this.contentHeight(), Math.min(310.0F, var2));
      }

      private void clampPosition(float var1, float var2) {
         this.x = WindowClickGuiScreen.clamp(this.x, 0.0F, Math.max(0.0F, var1 - this.panelWidth));
         this.y = WindowClickGuiScreen.clamp(this.y, 0.0F, Math.max(0.0F, var2 - 20.0F));
         this.clampScroll(var2);
      }

      protected final void clampScroll(float var1) {
         this.scroll = WindowClickGuiScreen.clamp(
            this.scroll, 0.0F, Math.max(0.0F, this.contentHeight() - this.expandedBodyHeight(var1))
         );
      }

      protected void updateAnimations() {
      }

      private void renderScrollbar(Canvas canvas, float var2, float var3) {
         float var4 = this.contentHeight();
         if (!(var4 <= var3) && !(var3 <= 0.0F)) {
            float var5 = Math.max(10.0F, var3 * var3 / var4);
            float var6 = var3 - var5;
            float var7 = var4 - var3;
            float var8 = var2 + (var7 <= 0.0F ? 0.0F : this.scroll / var7 * var6);
            float var9 = this.bodyX() + this.bodyWidth() - 2.0F;
            SkijaUi.fill(canvas, var9, var2, 2.0F, var3, WindowClickGuiScreen.argb(100, 0, 0, 0));
            SkijaUi.fill(canvas, var9, var8, 2.0F, var5, this.headerColor);
         }
      }

      protected final void drawSettingSection(Canvas canvas, float var2, float var3) {
         SkijaUi.fill(
            canvas,
            this.x + 4.0F,
            var2 + 1.0F,
            this.panelWidth - 8.0F,
            Math.max(1.0F, var3 - 2.0F),
            WindowClickGuiScreen.SETTING_BACKGROUND
         );
      }

      private float bodyX() {
         return this.x + 3.0F;
      }

      private float bodyWidth() {
         return this.panelWidth - 6.0F;
      }

      protected abstract float contentHeight();

      protected abstract void renderContent(Canvas canvas, float var2, float var3, float var4);

      protected abstract boolean clickContent(float var1, float var2, int var3);
   }

   private static final class PanelMemory {
      private float x;
      private float y;
      private float scroll;
      private boolean collapsed;
      private Set<String> expandedModules = new HashSet<>();
      private Set<String> expandedHudComponents = new HashSet<>();
      private String configName = "";

      private void normalize() {
         if (!Float.isFinite(this.x)) {
            this.x = 12.0F;
         }

         if (!Float.isFinite(this.y)) {
            this.y = 12.0F;
         }

         if (!Float.isFinite(this.scroll) || this.scroll < 0.0F) {
            this.scroll = 0.0F;
         }

         if (this.expandedModules == null) {
            this.expandedModules = new HashSet<>();
         }

         if (this.expandedHudComponents == null) {
            this.expandedHudComponents = new HashSet<>();
         }

         if (this.configName == null) {
            this.configName = "";
         }
      }
   }

   private enum TextTarget {
      NONE,
      STRING,
      CONFIG,
      COLOR;
   }
}

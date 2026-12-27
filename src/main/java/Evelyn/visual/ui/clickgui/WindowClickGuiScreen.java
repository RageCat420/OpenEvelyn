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
         float panelY = 12.0F;

         for (int index = 0; index < array.length; index++) {
            Category category2 = array[index];
            this.panels.add(new WindowClickGuiScreen.ModulePanel(category2, ModuleManager.INSTANCE.menuModulesIn(category2), 12.0F, panelY));
            panelY += 24.0F;
         }

         this.panels.add(new WindowClickGuiScreen.ConfigPanel(12.0F, panelY));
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

   public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      graphics.blurBeforeThisStratum();
      graphics.fill(0, 0, this.width, this.height, 604047887);
   }

   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      this.renderMouseX = (float)this.logical(mouseX);
      this.renderMouseY = (float)this.logical(mouseY);
      if (SkijaRenderer.hasFailed()) {
         graphics.fill(0, 0, this.width, this.height, BACKDROP);
         graphics.text(this.font, "Skija renderer failed - check latest.log", 8, 8, TEXT, false);
         this.searchBox.extractRenderState(graphics, mouseX, mouseY, delta);
      }
   }

   @Override
   public void renderSkija(Canvas canvas) {
      long now = System.nanoTime();
      this.animationDelta = Math.min(
         0.05F, Math.max(0.0F, (float)(now - this.lastFrame) / 1e+09F)
      );
      this.lastFrame = now;
      float logicalWidth2 = this.logicalWidth();
      float logicalHeight2 = this.logicalHeight();
      this.clampPanels();
      canvas.save();
      canvas.scale(this.activeScale, this.activeScale);
      SkijaUi.fill(
         canvas, 0.0F, 0.0F, logicalWidth2 + 1.0F, logicalHeight2 + 1.0F, BACKDROP
      );

      if (this.searchResults != null) {
         this.placeSearchResults();
         this.searchResults.render(canvas, logicalHeight2);
      } else {
         for (WindowClickGuiScreen.Panel panel : this.panels) {
            panel.render(canvas, logicalHeight2);
         }
      }

      canvas.restore();
      this.searchBox.draw(canvas, accent());
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      float mouseX = (float)this.logical(event.x());
      float mouseY = (float)this.logical(event.y());
      int button2 = event.button();
      this.finishTextEditing();
      this.capturingModule = null;
      this.capturingKeybind = null;
      if (this.searchBox.handleClick(this, event, doubleClick)) {
         return true;
      }
      if (this.searchResults != null) {
         return this.searchResults.mouseClicked(mouseX, mouseY, button2, this.logicalHeight());
      }

      for (int index = this.panels.size() - 1; index >= 0; index--) {
         WindowClickGuiScreen.Panel panel = this.panels.get(index);
         if (panel.mouseClicked(mouseX, mouseY, button2, this.logicalHeight())) {
            this.panels.remove(index);
            this.panels.add(panel);
            return true;
         }
      }

      return super.mouseClicked(event, doubleClick);
   }

   public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
      float mouseX = (float)this.logical(event.x());
      float mouseY = (float)this.logical(event.y());
      if (this.draggingPanel != null) {
         this.draggingPanel.x = mouseX - this.dragOffsetX;
         this.draggingPanel.y = mouseY - this.dragOffsetY;
         this.draggingPanel.clampPosition(this.logicalWidth(), this.logicalHeight());
         return true;
      } else if (this.draggingNumber != null) {
         this.updateNumber(mouseX);
         return true;
      } else if (this.draggingColor != null) {
         this.updateColor(mouseX);
         return true;
      } else {
         return super.mouseDragged(event, deltaX, deltaY);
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

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      float logicalMouseX = (float)this.logical(mouseX);
      float logicalMouseY = (float)this.logical(mouseY);
      if (this.searchBox.isMouseOver(mouseX, mouseY)) {
         return true;
      }
      if (this.searchResults != null) {
         return this.searchResults.scrollAt(logicalMouseX, logicalMouseY, (float)verticalAmount, this.logicalHeight());
      }

      for (int index = this.panels.size() - 1; index >= 0; index--) {
         WindowClickGuiScreen.Panel panel = this.panels.get(index);
         if (panel.scrollAt(logicalMouseX, logicalMouseY, (float)verticalAmount, this.logicalHeight())) {
            return true;
         }
      }

      return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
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

   private void beginNumberDrag(Setting<?> setting, float trackX, float trackWidth, float mouseX) {
      this.draggingNumber = setting;
      this.draggingTrackX = trackX;
      this.draggingTrackWidth = trackWidth;
      this.updateNumber(mouseX);
   }

   private void updateNumber(float mouseX) {
      float clamped = clamp((mouseX - this.draggingTrackX) / this.draggingTrackWidth, 0.0F, 1.0F);
      if (this.draggingNumber instanceof IntSetting intSetting) {
         double intStepCount = Math.round((intSetting.max() - intSetting.min()) * clamped / intSetting.step());
         intSetting.set((int)Math.round(intSetting.min() + intStepCount * intSetting.step()));
      } else if (this.draggingNumber instanceof DoubleSetting doubleSetting) {
         double rawValue = doubleSetting.min() + (doubleSetting.max() - doubleSetting.min()) * clamped;
         double doubleStepCount = Math.round((rawValue - doubleSetting.min()) / doubleSetting.step());
         doubleSetting.set(doubleSetting.min() + doubleStepCount * doubleSetting.step());
      }
   }

   private void updateColor(float mouseX) {
      if (this.draggingColor != null && this.draggingColorChannel >= 0) {
         int channelValue = Math.round(
            clamp((mouseX - this.draggingTrackX) / this.draggingTrackWidth, 0.0F, 1.0F)
               * 255.0F
         );
         Color color = this.draggingColor.get();
         int red = this.draggingColorChannel == 0 ? channelValue : color.getRed();
         int green = this.draggingColorChannel == 1 ? channelValue : color.getGreen();
         int blue = this.draggingColorChannel == 2 ? channelValue : color.getBlue();
         int alpha = this.draggingColorChannel == 3 ? channelValue : color.getAlpha();
         this.draggingColor.set(new Color(red, green, blue, alpha));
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
         text.codePoints().filter(codePoint -> codePoint >= 32 && codePoint != 127).forEach(builder::appendCodePoint);
         if (this.selectAll) {
            this.editText = "";
            this.editCursor = 0;
         }

         int textTarget2 = this.textTarget == WindowClickGuiScreen.TextTarget.COLOR ? 9 : 128;
         int count = textTarget2 - this.editText.length();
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
      float logicalWidth2 = this.logicalWidth();
      float logicalHeight2 = this.logicalHeight();

      for (WindowClickGuiScreen.Panel panel : this.panels) {
         panel.clampPosition(logicalWidth2, logicalHeight2);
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
      float guiScale2 = clamp(
         ClickGui.INSTANCE.guiScale.get().intValue() / 100.0F, 0.65F, 1.25F
      );
      if (this.width <= 0) {
         return guiScale2;
      }

      float width2 = this.width / 736.0F;
      return clamp(Math.min(guiScale2, width2), 0.5F, 1.25F);
   }

   private double logical(double screenCoord) {
      return screenCoord / this.activeScale;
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

   private static String fit(String text2, float maxWidth, boolean bold) {
      String text = Objects.requireNonNullElse(text2, "");
      if (maxWidth <= 0.0F) {
         return "";
      }

      if (textWidth(text, bold) <= maxWidth) {
         return text;
      }

      String text3 = "...";

      while (!text.isEmpty() && textWidth(text + text3, bold) > maxWidth) {
         text = text.substring(0, text.length() - 1);
      }

      return text.isEmpty() ? "" : text + text3;
   }

   private static float textWidth(String text, boolean bold) {
      return bold ? SkijaUi.boldTextWidth(text, 9.0F) : SkijaUi.textWidth(text, 9.0F);
   }

   private static void drawText(Canvas canvas, String text2, float x, float y, float height, int color, float fontSize) {
      SkijaUi.text(canvas, text2, x + 1.0F, y + 1.0F, height, shadowColor(color), fontSize);
      SkijaUi.text(canvas, text2, x, y, height, color, fontSize);
   }

   private static void drawBoldText(Canvas canvas, String text, float x, float y, float height, int color, float fontSize) {
      SkijaUi.boldText(canvas, text, x + 1.0F, y + 1.0F, height, shadowColor(color), fontSize);
      SkijaUi.boldText(canvas, text, x, y, height, color, fontSize);
   }

   private static int shadowColor(int color) {
      return color & 0xFF000000 | (color & 16579836) >> 2;
   }

   private static void drawCentered(Canvas canvas, String text, float x, float y, float width, float height, int color) {
      float textW = SkijaUi.textWidth(text, 9.0F);
      drawText(canvas, text, x + (width - textW) * 0.5F, y, height, color, 9.0F);
   }

   private static void drawGradientRect(Canvas canvas, float top, float right, float bottom, float height, int endColor, int gradientEndColor) {
      if (!(bottom <= 0.0F) && !(height <= 0.0F)) {
         try {
            Shader shader = Shader.makeLinearGradient(top, right, top + bottom, right, new int[]{endColor, gradientEndColor});

            try {
               GRADIENT_PAINT.setShader(shader).setColor(-1).setAlpha(255);
               canvas.drawRect(Rect.makeXYWH(top, right, bottom, height), GRADIENT_PAINT);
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

   private static void drawSliderLayer(Canvas canvas, float trackStartX, float trackEndX, float knobLeft, float knobRight, float y, float height, int color) {
      if (!(trackEndX <= trackStartX)) {
         if (!(knobRight <= trackStartX) && !(knobLeft >= trackEndX)) {
            float leftFillEnd = Math.min(trackEndX, knobLeft);
            if (leftFillEnd > trackStartX) {
               float leftFadeStart = Math.max(trackStartX, leftFillEnd - 5.0F);
               if (leftFadeStart > trackStartX) {
                  SkijaUi.fill(canvas, trackStartX, y, leftFadeStart - trackStartX, height, color);
               }

               drawGradientRect(canvas, leftFadeStart, y, leftFillEnd - leftFadeStart, height, color, withAlpha(color, 0));
            }

            float rightFillStart = Math.max(trackStartX, knobRight);
            if (trackEndX > rightFillStart) {
               float rightFadeEnd = Math.min(trackEndX, rightFillStart + 5.0F);
               drawGradientRect(canvas, rightFillStart, y, rightFadeEnd - rightFillStart, height, withAlpha(color, 0), color);
               if (trackEndX > rightFadeEnd) {
                  SkijaUi.fill(canvas, rightFadeEnd, y, trackEndX - rightFadeEnd, height, color);
               }
            }
         } else {
            SkijaUi.fill(canvas, trackStartX, y, trackEndX - trackStartX, height, color);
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

   private static boolean inside(double pointX, double pointY, float rectX, float rectY, float rectWidth, float rectHeight) {
      return pointX >= rectX && pointX < rectX + rectWidth && pointY >= rectY && pointY < rectY + rectHeight;
   }

   private static float clamp(float num, float min2, float max2) {
      return Math.max(min2, Math.min(max2, num));
   }

   private static float animateTowards(float current, float target, float speed, float deltaTime) {
      if (Math.abs(target - current) < 0.002F) {
         return target;
      }

      float factor = 1.0F - (float)Math.exp(-speed * Math.max(0.0F, deltaTime));
      return current + (target - current) * factor;
   }

   private static int argb(int alpha, int red, int green, int blue) {
      return alpha << 24 | red << 16 | green << 8 | blue;
   }

   private static int withAlpha(int color, int alpha) {
      return Math.max(0, Math.min(255, alpha)) << 24 | color & 16777215;
   }

   private static int mixColor(int fromColor, int toColor, float progress) {
      float clamped = clamp(progress, 0.0F, 1.0F);
      int alpha = Math.round((fromColor >>> 24 & 0xFF) + ((toColor >>> 24 & 0xFF) - (fromColor >>> 24 & 0xFF)) * clamped);
      int red = Math.round((fromColor >>> 16 & 0xFF) + ((toColor >>> 16 & 0xFF) - (fromColor >>> 16 & 0xFF)) * clamped);
      int green = Math.round((fromColor >>> 8 & 0xFF) + ((toColor >>> 8 & 0xFF) - (fromColor >>> 8 & 0xFF)) * clamped);
      int blue = Math.round((fromColor & 0xFF) + ((toColor & 0xFF) - (fromColor & 0xFF)) * clamped);
      return argb(alpha, red, green, blue);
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
      protected void renderContent(Canvas canvas, float contentY, float bodyTop, float bodyHeight) {
         WindowClickGuiScreen.drawText(
            canvas,
            WindowClickGuiScreen.tr("current_colon", "Current:"),
            this.x + 5.0F,
            contentY,
            16.0F,
            WindowClickGuiScreen.TEXT_DIM,
            9.0F
         );
         WindowClickGuiScreen.drawText(
            canvas,
            WindowClickGuiScreen.fit(WindowClickGuiScreen.currentConfigName(), 60.0F, false),
            this.x + 52.0F,
            contentY,
            16.0F,
            WindowClickGuiScreen.CONFIG_GREEN,
            9.0F
         );
         float nameFieldY = contentY + 16.0F;
         SkijaUi.fill(
            canvas,
            this.x + 5.0F,
            nameFieldY + 1.0F,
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
            nameFieldY,
            16.0F,
            this.name.isEmpty() ? WindowClickGuiScreen.TEXT_OFF : WindowClickGuiScreen.TEXT,
            9.0F
         );
         float buttonsY = contentY + 32.0F;
         float buttonWidth = (this.panelWidth - 17.0F) * 0.5F;
         SkijaUi.fill(
            canvas,
            this.x + 5.0F,
            buttonsY + 1.0F,
            buttonWidth,
            14.0F,
            WindowClickGuiScreen.argb(240, 48, 116, 60)
         );
         SkijaUi.fill(
            canvas,
            this.x + 12.0F + buttonWidth,
            buttonsY + 1.0F,
            buttonWidth,
            14.0F,
            WindowClickGuiScreen.argb(240, 55, 90, 139)
         );
         WindowClickGuiScreen.drawCentered(
            canvas,
            WindowClickGuiScreen.tr("save", "Save"),
            this.x + 5.0F,
            buttonsY,
            buttonWidth,
            16.0F,
            WindowClickGuiScreen.TEXT
         );
         WindowClickGuiScreen.drawCentered(
            canvas,
            WindowClickGuiScreen.tr("load", "Load"),
            this.x + 12.0F + buttonWidth,
            buttonsY,
            buttonWidth,
            16.0F,
            WindowClickGuiScreen.TEXT
         );
         float listY = contentY + 50.0F;

         for (String text2 : WindowClickGuiScreen.configProfiles()) {
            this.drawSettingSection(canvas, listY, 17.0F);
            WindowClickGuiScreen.drawText(
               canvas,
               WindowClickGuiScreen.fit(text2, this.panelWidth - 24.0F, false),
               this.x + 7.0F,
               listY,
               17.0F,
               WindowClickGuiScreen.TEXT,
               9.0F
            );
            float deleteX = this.x + this.panelWidth - 21.0F;
            SkijaUi.fill(
               canvas,
               deleteX,
               listY + 2.0F,
               15.0F,
               13.0F,
               WindowClickGuiScreen.DELETE_BACKGROUND
            );
            WindowClickGuiScreen.drawCentered(
               canvas, "x", deleteX, listY, 15.0F, 17.0F, WindowClickGuiScreen.TEXT
            );
            listY += 17.0F;
         }
      }

      @Override
      protected boolean clickContent(float mouseX, float mouseY, int button) {
         float contentTop = this.y + 20.0F;
         if (WindowClickGuiScreen.inside(
               mouseX,
               mouseY,
               this.x + 5.0F,
               contentTop + 16.0F,
               this.panelWidth - 10.0F,
               16.0F
            )
            && button == 0) {
            WindowClickGuiScreen.this.focusConfigName(this.name);
            return true;
         }

         float buttonWidth = (this.panelWidth - 17.0F) * 0.5F;
         if (WindowClickGuiScreen.inside(
               mouseX, mouseY, this.x + 5.0F, contentTop + 32.0F, buttonWidth, 16.0F
            )
            && button == 0) {
            WindowClickGuiScreen.configProvider.save(this.configTargetName());
            return true;
         }

         if (WindowClickGuiScreen.inside(
               mouseX, mouseY, this.x + 12.0F + buttonWidth, contentTop + 32.0F, buttonWidth, 16.0F
            )
            && button == 0) {
            WindowClickGuiScreen.configProvider.load(this.configTargetName());
            return true;
         }

         float itemY = contentTop + 50.0F;

         for (String text : WindowClickGuiScreen.configProfiles()) {
            if (WindowClickGuiScreen.inside(mouseX, mouseY, this.x, itemY, this.panelWidth, 17.0F)) {
               if (button == 1 || mouseX >= this.x + this.panelWidth - 22.0F) {
                  WindowClickGuiScreen.configProvider.delete(text);
               } else if (button == 0) {
                  this.name = text;
               }

               return true;
            }

            itemY += 17.0F;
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
      protected void renderContent(Canvas canvas, float contentY, float bodyTop, float bodyHeight) {
      }

      @Override
      protected boolean clickContent(float mouseX, float mouseY, int button) {
         return false;
      }
   }

   private static final class Entry {
      private final Module module;
      private boolean expanded;
      private float expandProgress;

      private Entry(Module module2, boolean initiallyExpanded) {
         this.module = module2;
         this.expanded = initiallyExpanded;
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
         float entries2 = this.entries.isEmpty() ? 17.0F : 0.0F;

         for (WindowClickGuiScreen.Entry entry : this.entries) {
            entries2 += 17.0F;
            entries2 += this.entryDetailsHeight(entry) * entry.expandProgress;
         }

         return entries2;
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
            float hudExpandProgress2 = this.hudExpandProgress.getOrDefault(epsilonHudModule, 0.0F);
            float expandedHudComponents2 = this.expandedHudComponents.contains(epsilonHudModule) ? 1.0F : 0.0F;
            this.hudExpandProgress
               .put(epsilonHudModule, WindowClickGuiScreen.animateTowards(hudExpandProgress2, expandedHudComponents2, 14.0F, WindowClickGuiScreen.this.animationDelta));
         }
      }

      @Override
      protected void renderContent(Canvas canvas, float contentY, float bodyTop, float bodyHeight) {
         float rowY = contentY;
         if (this.entries.isEmpty()) {
            drawText(canvas, "No modules found", this.x + 7.0F, contentY, 17.0F, TEXT_DIM, 8.0F);
         }

         for (WindowClickGuiScreen.Entry entry : this.entries) {
            this.renderModule(canvas, entry, rowY, bodyTop, bodyHeight);
            rowY += 17.0F;
            float detailsHeight = this.entryDetailsHeight(entry) * entry.expandProgress;
            if (!(detailsHeight <= 0.1F)) {
               canvas.save();
               canvas.clipRect(Rect.makeXYWH(this.x + 3.0F, rowY, this.panelWidth - 6.0F, detailsHeight));
               this.renderEntryDetails(canvas, entry, rowY, bodyTop, bodyHeight);
               canvas.restore();
               rowY += detailsHeight;
            }
         }
      }

      private float renderEntryDetails(Canvas canvas, WindowClickGuiScreen.Entry entry, float contentY, float bodyTop, float bodyHeight) {
         float startY = contentY;
         this.renderModuleKeybind(canvas, entry.module, contentY, bodyTop, bodyHeight);
         contentY += 17.0F;
         if (entry.module == HUD.INSTANCE) {
            for (EpsilonHudModule epsilonHudModule : HUD.INSTANCE.components()) {
               this.renderHudComponent(canvas, epsilonHudModule, contentY, bodyTop, bodyHeight);
               contentY += 17.0F;
               float settingsHeight = this.componentSettingsHeight(epsilonHudModule) * this.hudExpandProgress.getOrDefault(epsilonHudModule, 0.0F);
               if (!(settingsHeight <= 0.1F)) {
                  canvas.save();
                  canvas.clipRect(Rect.makeXYWH(this.x + 3.0F, contentY, this.panelWidth - 6.0F, settingsHeight));
                  float settingY = contentY;

                  for (Setting setting2 : epsilonHudModule.settings()) {
                     if (!this.isHudPosition(epsilonHudModule, setting2) && setting2.visible()) {
                        this.renderSetting(canvas, setting2, settingY, bodyTop, bodyHeight, true);
                        settingY += WindowClickGuiScreen.settingHeight(setting2);
                     }
                  }

                  canvas.restore();
                  contentY += settingsHeight;
               }
            }
         } else {
            for (Setting setting : entry.module.settings()) {
               if (setting.visible()) {
                  this.renderSetting(canvas, setting, contentY, bodyTop, bodyHeight);
                  contentY += WindowClickGuiScreen.settingHeight(setting);
               }
            }
         }

         return contentY - startY;
      }

      private float entryDetailsHeight(WindowClickGuiScreen.Entry entry) {
         float totalHeight = 17.0F;
         if (entry.module != HUD.INSTANCE) {
            for (Setting setting : entry.module.settings()) {
               if (setting.visible()) {
                  totalHeight += WindowClickGuiScreen.settingHeight(setting);
               }
            }

            return totalHeight;
         } else {
            for (EpsilonHudModule epsilonHudModule : HUD.INSTANCE.components()) {
               totalHeight += 17.0F
                  + this.componentSettingsHeight(epsilonHudModule) * this.hudExpandProgress.getOrDefault(epsilonHudModule, 0.0F);
            }

            return totalHeight;
         }
      }

      private float componentSettingsHeight(EpsilonHudModule epsilonHudModule) {
         float totalHeight = 0.0F;

         for (Setting setting : epsilonHudModule.settings()) {
            if (!this.isHudPosition(epsilonHudModule, setting) && setting.visible()) {
               totalHeight += WindowClickGuiScreen.settingHeight(setting);
            }
         }

         return totalHeight;
      }

      private void renderModule(Canvas canvas, WindowClickGuiScreen.Entry entry, float rowY, float bodyTop, float bodyHeight) {
         Module module2 = entry.module;
         if (OfflineModuleCatalog.isEntry(module2)) {
            float rowHeight = 17.0F;
            String label = OfflineModuleCatalog.statusLabel();
            float nameWidth = this.panelWidth - SkijaUi.textWidth(label, 7.0F) - 16.0F;
            WindowClickGuiScreen.drawText(canvas, WindowClickGuiScreen.fit(module2.displayName(), nameWidth, false),
               this.x + 6.0F, rowY, rowHeight, TEXT, 8.0F);
            this.drawRight(canvas, label, this.x + this.panelWidth - 5.0F, rowY, TEXT, 7.0F);
            return;
         }
         int labelColor = module2.isEnabled() ? this.headerColor : -1775639;
         String text2 = module2.displayName();
         WindowClickGuiScreen.drawText(
            canvas,
            WindowClickGuiScreen.fit(text2, this.panelWidth - 22.0F, false),
            this.x + 7.0F,
            rowY,
            17.0F,
            labelColor,
            9.0F
         );
         String text;
         if (WindowClickGuiScreen.this.capturingModule == module2) {
            text = "...";
         } else {
            text = entry.expanded ? "^" : "v";
         }

         if (!text.isEmpty()) {
            float arrowWidth = SkijaUi.textWidth(text, 9.0F);
            WindowClickGuiScreen.drawText(
               canvas,
               text,
               this.x + this.panelWidth - 6.0F - arrowWidth,
               rowY,
               17.0F,
               WindowClickGuiScreen.TEXT,
               9.0F
            );
         }
      }

      private void renderModuleKeybind(Canvas canvas, Module module, float rowY, float bodyTop, float bodyHeight) {
         this.drawSettingSection(canvas, rowY, 17.0F);
         WindowClickGuiScreen.drawText(
            canvas,
            WindowClickGuiScreen.tr("keybind", "Keybind"),
            this.x + 7.0F,
            rowY,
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
            rowY,
            17.0F,
            WindowClickGuiScreen.this.capturingModule == module ? this.headerColor : WindowClickGuiScreen.TEXT,
            7.5F
         );
      }

      private void renderHudComponent(Canvas canvas, EpsilonHudModule epsilonHudModule, float rowY, float bodyTop, float bodyHeight) {
         this.drawSettingSection(canvas, rowY, 17.0F);
         BooleanSetting booleanSetting = HUD.INSTANCE.componentSetting(epsilonHudModule);
         String text = epsilonHudModule.displayName();
         WindowClickGuiScreen.drawText(
            canvas,
            WindowClickGuiScreen.fit(text, 65.0F, false),
            this.x + 7.0F,
            rowY,
            17.0F,
            booleanSetting.get() ? WindowClickGuiScreen.TEXT : WindowClickGuiScreen.TEXT_DIM,
            7.5F
         );
         String text2 = this.expandedHudComponents.contains(epsilonHudModule) ? "-" : "+";
         WindowClickGuiScreen.drawText(
            canvas,
            text2,
            this.x + this.panelWidth - 31.0F,
            rowY,
            17.0F,
            WindowClickGuiScreen.TEXT_DIM,
            7.5F
         );
         SkijaUi.fill(
            canvas,
            this.x + this.panelWidth - 14.0F,
            rowY + 4.0F,
            8.0F,
            8.0F,
            booleanSetting.get() ? this.headerColor : WindowClickGuiScreen.TRACK
         );
      }

      private void renderSetting(Canvas canvas, Setting<?> setting, float rowY, float bodyTop, float bodyHeight) {
         this.renderSetting(canvas, setting, rowY, bodyTop, bodyHeight, false);
      }

      private void renderSetting(Canvas canvas, Setting<?> setting, float rowY, float bodyTop, float bodyHeight, boolean nested) {
         float rowHeight = WindowClickGuiScreen.settingHeight(setting);
         this.drawSettingSection(canvas, rowY, rowHeight);
         if (setting instanceof ButtonSetting) {
            String text2 = WindowClickGuiScreen.fit(setting.displayName(), this.panelWidth - 10.0F, false);
            float buttonLabelWidth = SkijaUi.textWidth(text2, 9.0F);
            WindowClickGuiScreen.drawText(
               canvas,
               text2,
               this.x + (this.panelWidth - buttonLabelWidth) * 0.5F,
               rowY,
               17.0F,
               this.headerColor,
               9.0F
            );
         } else {
            float labelMaxWidth = setting instanceof ColorSetting
               ? (nested ? 28.0F : 34.0F)
               : (
                  setting instanceof StringSetting && !(setting instanceof FontSetting)
                     ? (nested ? 34.0F : 38.0F)
                     : (nested ? 56.0F : 62.0F)
               );
            WindowClickGuiScreen.drawText(
               canvas,
               WindowClickGuiScreen.fit(setting.displayName(), labelMaxWidth, false),
               this.x + (nested ? 10.0F : 7.0F),
               rowY,
               17.0F,
               WindowClickGuiScreen.TEXT_DIM,
               7.5F
            );
            if (setting instanceof BooleanSetting booleanSetting) {
               float toggleX = this.x + this.panelWidth - 14.0F;
               float toggleY = rowY + 4.0F;
               SkijaUi.fill(
                  canvas,
                  toggleX,
                  toggleY,
                  8.0F,
                  8.0F,
                  booleanSetting.get() ? this.headerColor : WindowClickGuiScreen.TRACK
               );
            } else if (setting instanceof FontSetting fontSetting) {
               this.drawRight(
                  canvas,
                  WindowClickGuiScreen.fit(fontSetting.displayValue(), 42.0F, false),
                  rowY,
                  17.0F,
                  this.headerColor,
                  7.5F
               );
            } else if (setting instanceof EnumSetting enumSetting) {
               this.drawRight(
                  canvas,
                  WindowClickGuiScreen.fit(enumSetting.displayValue(), 42.0F, false),
                  rowY,
                  17.0F,
                  this.headerColor,
                  7.5F
               );
               if (MusicPresetPreview.matches(setting)) {
                  MusicPresetPreview.draw(
                     canvas,
                     this.x + 4.0F,
                     rowY + 17.0F,
                     Math.max(1.0F, this.panelWidth - 8.0F),
                     rowHeight - 17.0F,
                     1.0F
                  );
               }
            } else if (setting instanceof IntSetting intSetting) {
               this.renderNumberSlider(canvas, rowY, intSetting.fraction(), Integer.toString(intSetting.get()));
            } else if (setting instanceof DoubleSetting doubleSetting) {
               this.renderNumberSlider(canvas, rowY, doubleSetting.fraction(), WindowClickGuiScreen.trimZeros(String.format(Locale.ROOT, "%.3f", doubleSetting.get())));
            } else if (setting instanceof ColorSetting colorSetting) {
               this.renderColor(canvas, colorSetting, rowY);
            } else if (setting instanceof KeybindSetting keybindSetting) {
               String text = WindowClickGuiScreen.this.capturingKeybind == keybindSetting ? "..." : KeyBindText.of(keybindSetting.get());
               this.drawRight(
                  canvas,
                  text.isEmpty() ? WindowClickGuiScreen.tr("none", "NONE") : WindowClickGuiScreen.fit(text, 43.0F, false),
                  rowY,
                  17.0F,
                  this.headerColor,
                  7.5F
               );
            } else if (setting instanceof StringSetting stringSetting) {
               boolean isEditing = WindowClickGuiScreen.this.textTarget == WindowClickGuiScreen.TextTarget.STRING
                  && WindowClickGuiScreen.this.editingString == stringSetting;
               String text3 = WindowClickGuiScreen.this.textTarget == WindowClickGuiScreen.TextTarget.STRING
                     && WindowClickGuiScreen.this.editingString == stringSetting
                  ? WindowClickGuiScreen.this.textWithCursor()
                  : stringSetting.get();
               float fieldX = this.x + this.panelWidth - 60.0F;
               float fieldY = rowY + 2.0F;
               float fieldWidth = 54.0F;
               float fieldHeight = 12.0F;
               SkijaUi.fill(canvas, fieldX, fieldY, fieldWidth, fieldHeight, isEditing ? this.headerColor : WindowClickGuiScreen.TRACK);
               SkijaUi.fill(
                  canvas,
                  fieldX + 1.0F,
                  fieldY + 1.0F,
                  fieldWidth - 2.0F,
                  fieldHeight - 2.0F,
                  WindowClickGuiScreen.BODY
               );
               String text4 = text3.isEmpty() ? WindowClickGuiScreen.tr("empty", "Empty") : text3;
               WindowClickGuiScreen.drawText(
                  canvas,
                  WindowClickGuiScreen.fit(text4, fieldWidth - 8.0F, false),
                  fieldX + 4.0F,
                  fieldY,
                  fieldHeight,
                  text3.isEmpty() ? WindowClickGuiScreen.TEXT_OFF : WindowClickGuiScreen.TEXT,
                  7.5F
               );
            }
         }
      }

      private void renderNumberSlider(Canvas canvas, float rowY, float fraction, String text) {
         float numberTrackX2 = this.numberTrackX();
         float numberTrackWidth2 = this.numberTrackWidth();
         float sliderY = rowY + 22.0F;
         this.renderMovingValueSlider(canvas, numberTrackX2, sliderY, numberTrackWidth2, fraction, text, this.headerColor, 14.0F);
      }

      private void renderColor(Canvas canvas, ColorSetting colorSetting, float rowY) {
         Color color = colorSetting.get();
         float hexFieldX = this.x + this.panelWidth - 72.0F;
         float hexFieldY = rowY + 2.0F;
         float hexFieldWidth = 52.0F;
         float hexFieldHeight = 12.0F;
         boolean isEditing = WindowClickGuiScreen.this.textTarget == WindowClickGuiScreen.TextTarget.COLOR && WindowClickGuiScreen.this.editingColor == colorSetting;
         String text = isEditing ? WindowClickGuiScreen.this.textWithCursor() : colorSetting.hex();
         SkijaUi.fill(canvas, hexFieldX, hexFieldY, hexFieldWidth, hexFieldHeight, isEditing ? this.headerColor : WindowClickGuiScreen.TRACK);
         SkijaUi.fill(
            canvas,
            hexFieldX + 1.0F,
            hexFieldY + 1.0F,
            hexFieldWidth - 2.0F,
            hexFieldHeight - 2.0F,
            WindowClickGuiScreen.BODY
         );
         WindowClickGuiScreen.drawText(
            canvas,
            WindowClickGuiScreen.fit(text, hexFieldWidth - 6.0F, false),
            hexFieldX + 3.0F,
            hexFieldY,
            hexFieldHeight,
            isEditing ? WindowClickGuiScreen.TEXT : WindowClickGuiScreen.TEXT_DIM,
            7.5F
         );
         SkijaUi.fill(
            canvas,
            this.x + this.panelWidth - 16.0F,
            rowY + 4.0F,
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
         int channelCount = colorSetting.allowAlpha() ? 4 : 3;

         for (int index = 0; index < channelCount; index++) {
            float channelY = rowY + 17.0F + index * 10.0F;
            WindowClickGuiScreen.drawBoldText(
               canvas,
               array2[index],
               this.x + 6.0F,
               channelY,
               10.0F,
               array[index],
               7.5F
            );
            float colorTrackX2 = this.colorTrackX();
            float colorTrackWidth2 = this.colorTrackWidth();
            String text2 = Integer.toString(array3[index]);
            this.renderMovingValueSlider(
               canvas,
               colorTrackX2,
               channelY + 5.0F,
               colorTrackWidth2,
               array3[index] / 255.0F,
               text2,
               array[index],
               10.0F
            );
         }
      }

      private void renderMovingValueSlider(Canvas canvas, float trackX, float trackY, float trackWidth, float fraction, String text, int color, float fontSize) {
         float clampedFraction = WindowClickGuiScreen.clamp(fraction, 0.0F, 1.0F);
         float trackEndX = trackX + trackWidth;
         float fillX = trackX + trackWidth * clampedFraction;
         float labelWidth = SkijaUi.textWidth(text, 7.5F);
         float labelX = fillX + 5.0F;
         if (labelX + labelWidth > trackEndX) {
            labelX = fillX - 5.0F - labelWidth;
         }

         labelX = WindowClickGuiScreen.clamp(labelX, trackX, Math.max(trackX, trackEndX - labelWidth));
         float knobLeft = labelX - 2.5F;
         float knobRight = labelX + labelWidth + 2.5F;
         WindowClickGuiScreen.drawSliderLayer(canvas, trackX, trackEndX, knobLeft, knobRight, trackY, 2.0F, WindowClickGuiScreen.TRACK);
         WindowClickGuiScreen.drawSliderLayer(canvas, trackX, fillX, knobLeft, knobRight, trackY, 2.0F, color);
         SkijaUi.fill(
            canvas,
            fillX - 1.5F,
            trackY - 3.0F,
            3.0F,
            8.0F,
            color
         );
         WindowClickGuiScreen.drawText(
            canvas, text, labelX, trackY - 7.0F, fontSize, WindowClickGuiScreen.TEXT, 7.5F
         );
      }

      private void drawRight(Canvas canvas, String text, float y, float height, int color, float fontSize) {
         float labelWidth = SkijaUi.textWidth(text, fontSize);
         WindowClickGuiScreen.drawText(canvas, text, this.x + this.panelWidth - 6.0F - labelWidth, y, height, color, fontSize);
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
      protected boolean clickContent(float mouseX, float mouseY, int button) {
         float rowY = this.y + 20.0F;

         for (WindowClickGuiScreen.Entry entry : this.entries) {
            if (WindowClickGuiScreen.inside(mouseX, mouseY, this.x, rowY, this.panelWidth, 17.0F)) {
               if (OfflineModuleCatalog.isEntry(entry.module)) {
                  return true;
               }
               if (button == 2) {
                  WindowClickGuiScreen.this.capturingModule = entry.module;
               } else if (button == 1) {
                  entry.expanded = !entry.expanded;
               } else if (button == 0) {
                  entry.module.interactFromClickGui();
               }

               this.clampScroll(WindowClickGuiScreen.this.logicalHeight());
               return true;
            }

            rowY += 17.0F;
            float detailsHeight = this.entryDetailsHeight(entry) * entry.expandProgress;
            if (!(detailsHeight <= 0.1F)) {
               if (entry.expandProgress < 0.995F) {
                  rowY += detailsHeight;
               } else {
                  if (WindowClickGuiScreen.inside(mouseX, mouseY, this.x, rowY, this.panelWidth, 17.0F)) {
                     if (button == 0) {
                        WindowClickGuiScreen.this.capturingModule = entry.module;
                     } else if (button == 1) {
                        entry.module.setKeyBind(-1);
                        WindowClickGuiScreen.this.capturingModule = null;
                     }

                     return true;
                  }

                  rowY += 17.0F;
                  if (entry.module != HUD.INSTANCE) {
                     for (Setting setting2 : entry.module.settings()) {
                        if (setting2.visible()) {
                           float settingRowHeight = WindowClickGuiScreen.settingHeight(setting2);
                           if (WindowClickGuiScreen.inside(mouseX, mouseY, this.x, rowY, this.panelWidth, settingRowHeight)) {
                              this.clickSetting(setting2, rowY, mouseX, mouseY, button);
                              this.clampScroll(WindowClickGuiScreen.this.logicalHeight());
                              return true;
                           }

                           rowY += settingRowHeight;
                        }
                     }
                  } else {
                     for (EpsilonHudModule epsilonHudModule : HUD.INSTANCE.components()) {
                        if (WindowClickGuiScreen.inside(mouseX, mouseY, this.x, rowY, this.panelWidth, 17.0F)) {
                           BooleanSetting booleanSetting = HUD.INSTANCE.componentSetting(epsilonHudModule);
                           boolean overExpandButton = mouseX >= this.x + this.panelWidth - 38.0F
                              && mouseX < this.x + this.panelWidth - 17.0F;
                           if (button == 1 || button == 0 && overExpandButton) {
                              if (!this.expandedHudComponents.add(epsilonHudModule)) {
                                 this.expandedHudComponents.remove(epsilonHudModule);
                              }
                           } else if (button == 0) {
                              NotificationManager.INSTANCE.withoutModuleFeedback(booleanSetting::toggle);
                           }

                           this.clampScroll(WindowClickGuiScreen.this.logicalHeight());
                           return true;
                        }

                        rowY += 17.0F;
                        float hudExpandProgress2 = this.hudExpandProgress.getOrDefault(epsilonHudModule, 0.0F);
                        float hudSettingsHeight = this.componentSettingsHeight(epsilonHudModule) * hudExpandProgress2;
                        if (!(hudSettingsHeight <= 0.1F)) {
                           if (hudExpandProgress2 < 0.995F) {
                              rowY += hudSettingsHeight;
                           } else {
                              for (Setting setting : epsilonHudModule.settings()) {
                                 if (!this.isHudPosition(epsilonHudModule, setting) && setting.visible()) {
                                    float hudSettingHeight = WindowClickGuiScreen.settingHeight(setting);
                                    if (WindowClickGuiScreen.inside(mouseX, mouseY, this.x, rowY, this.panelWidth, hudSettingHeight)) {
                                       this.clickSetting(setting, rowY, mouseX, mouseY, button);
                                       this.clampScroll(WindowClickGuiScreen.this.logicalHeight());
                                       return true;
                                    }

                                    rowY += hudSettingHeight;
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

      private void clickSetting(Setting<?> setting, float rowY, float mouseX, float mouseY, int button) {
         if (setting instanceof BooleanSetting booleanSetting) {
            if (button == 0 || button == 1) {
               NotificationManager.INSTANCE.withoutModuleFeedback(booleanSetting::toggle);
            }
         } else if (setting instanceof FontSetting fontSetting) {
            if (button == 0 || button == 1) {
               fontSetting.cycle(button == 1 ? -1 : 1);
            }
         } else if (setting instanceof EnumSetting enumSetting) {
            if (button == 0 || button == 1) {
               enumSetting.cycle(button == 1 ? -1 : 1);
            }
         } else if (setting instanceof IntSetting intSetting) {
            if (button == 1) {
               intSetting.set(intSetting.get() - intSetting.step());
            } else if (button == 0) {
               WindowClickGuiScreen.this.beginNumberDrag(setting, this.numberTrackX(), this.numberTrackWidth(), mouseX);
            }
         } else if (setting instanceof DoubleSetting doubleSetting) {
            if (button == 1) {
               doubleSetting.set(doubleSetting.get() - doubleSetting.step());
            } else if (button == 0) {
               WindowClickGuiScreen.this.beginNumberDrag(setting, this.numberTrackX(), this.numberTrackWidth(), mouseX);
            }
         } else if (setting instanceof ColorSetting colorSetting) {
            float hexFieldX = this.x + this.panelWidth - 72.0F;
            if (button == 0
               && WindowClickGuiScreen.inside(
                  mouseX, mouseY, hexFieldX, rowY + 2.0F, 52.0F, 12.0F
               )) {
               WindowClickGuiScreen.this.focusColor(colorSetting);
            } else if (button == 1) {
               colorSetting.reset();
            } else if (button == 0 && mouseY >= rowY + 17.0F) {
               int channelIndex = (int)((mouseY - rowY - 17.0F) / 10.0F);
               int channelCount = colorSetting.allowAlpha() ? 4 : 3;
               if (channelIndex >= 0 && channelIndex < channelCount) {
                  WindowClickGuiScreen.this.draggingColor = colorSetting;
                  WindowClickGuiScreen.this.draggingColorChannel = channelIndex;
                  WindowClickGuiScreen.this.draggingTrackX = this.colorTrackX();
                  WindowClickGuiScreen.this.draggingTrackWidth = this.colorTrackWidth();
                  WindowClickGuiScreen.this.updateColor(mouseX);
               }
            }
         } else if (setting instanceof KeybindSetting keybindSetting) {
            if (button == 1) {
               keybindSetting.set(-1);
            } else if (button == 0) {
               WindowClickGuiScreen.this.capturingKeybind = keybindSetting;
            }
         } else if (setting instanceof StringSetting stringSetting) {
            if (button == 1) {
               stringSetting.reset();
            } else if (button == 0) {
               WindowClickGuiScreen.this.focusString(stringSetting);
            }
         } else if (setting instanceof ButtonSetting buttonSetting && button == 0) {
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

      private void render(Canvas canvas, float viewportHeight) {
         this.updateAnimations();
         this.expandProgress = WindowClickGuiScreen.animateTowards(
            this.expandProgress,
            this.collapsed ? 0.0F : 1.0F,
            14.0F,
            WindowClickGuiScreen.this.animationDelta
         );
         float visibleBodyHeight = this.bodyHeight(viewportHeight);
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
         float arrowWidth = SkijaUi.textWidth(text, 9.0F);
         WindowClickGuiScreen.drawText(
            canvas,
            text,
            this.x + this.panelWidth - 7.0F - arrowWidth,
            this.y,
            20.0F,
            WindowClickGuiScreen.TEXT,
            9.0F
         );
         if (!(visibleBodyHeight <= 0.1F)) {
            float bodyTop = this.y + 20.0F;
            float bodyX2 = this.bodyX();
            float bodyWidth2 = this.bodyWidth();
            SkijaUi.fill(
               canvas,
               bodyX2 - 1.0F,
               bodyTop,
               bodyWidth2 + 2.0F,
               visibleBodyHeight + 1.0F,
               WindowClickGuiScreen.PANEL_EDGE
            );
            SkijaUi.fill(canvas, bodyX2, bodyTop, bodyWidth2, visibleBodyHeight, WindowClickGuiScreen.BODY);
            canvas.save();
            canvas.clipRect(Rect.makeXYWH(bodyX2, bodyTop, bodyWidth2, visibleBodyHeight));
            this.renderContent(canvas, bodyTop - this.scroll, bodyTop, visibleBodyHeight);
            canvas.restore();
            this.renderScrollbar(canvas, bodyTop, visibleBodyHeight);
         }
      }

      private boolean mouseClicked(float mouseX, float mouseY, int button, float viewportHeight) {
         if (!WindowClickGuiScreen.inside(mouseX, mouseY, this.x, this.y, this.panelWidth, 20.0F)) {
            return !this.collapsed
                  && WindowClickGuiScreen.inside(mouseX, mouseY, this.bodyX(), this.y + 20.0F, this.bodyWidth(), this.bodyHeight(viewportHeight))
               ? this.clickContent(mouseX, mouseY + this.scroll, button)
               : false;
         }

         if (this == WindowClickGuiScreen.this.searchResults) {
            return true;
         }

         if (button == 1 || button == 0 && mouseX >= this.x + this.panelWidth - 20.0F) {
            this.collapsed = !this.collapsed;
            this.clampScroll(viewportHeight);
         } else if (button == 0) {
            WindowClickGuiScreen.this.draggingPanel = this;
            WindowClickGuiScreen.this.dragOffsetX = mouseX - this.x;
            WindowClickGuiScreen.this.dragOffsetY = mouseY - this.y;
         }

         return true;
      }

      private boolean scrollAt(float mouseX, float mouseY, float scrollDelta, float viewportHeight) {
         float visibleBodyHeight = this.bodyHeight(viewportHeight);
         if (!this.collapsed
            && !(visibleBodyHeight <= 0.0F)
            && WindowClickGuiScreen.inside(mouseX, mouseY, this.bodyX(), this.y + 20.0F, this.bodyWidth(), visibleBodyHeight)) {
            this.scroll = this.scroll - scrollDelta * 22.0F;
            this.clampScroll(viewportHeight);
            return true;
         } else {
            return false;
         }
      }

      private float bodyHeight(float viewportHeight) {
         return this.expandedBodyHeight(viewportHeight) * this.expandProgress;
      }

      private float expandedBodyHeight(float viewportHeight) {
         float availableHeight = Math.max(0.0F, viewportHeight - this.y - 20.0F - 12.0F);
         return Math.min(this.contentHeight(), Math.min(310.0F, availableHeight));
      }

      private void clampPosition(float viewportWidth, float viewportHeight) {
         this.x = WindowClickGuiScreen.clamp(this.x, 0.0F, Math.max(0.0F, viewportWidth - this.panelWidth));
         this.y = WindowClickGuiScreen.clamp(this.y, 0.0F, Math.max(0.0F, viewportHeight - 20.0F));
         this.clampScroll(viewportHeight);
      }

      protected final void clampScroll(float viewportHeight) {
         this.scroll = WindowClickGuiScreen.clamp(
            this.scroll, 0.0F, Math.max(0.0F, this.contentHeight() - this.expandedBodyHeight(viewportHeight))
         );
      }

      protected void updateAnimations() {
      }

      private void renderScrollbar(Canvas canvas, float bodyTop, float bodyAreaHeight) {
         float contentHeight2 = this.contentHeight();
         if (!(contentHeight2 <= bodyAreaHeight) && !(bodyAreaHeight <= 0.0F)) {
            float thumbHeight = Math.max(10.0F, bodyAreaHeight * bodyAreaHeight / contentHeight2);
            float maxScroll = bodyAreaHeight - thumbHeight;
            float scrollableHeight = contentHeight2 - bodyAreaHeight;
            float thumbY = bodyTop + (scrollableHeight <= 0.0F ? 0.0F : this.scroll / scrollableHeight * maxScroll);
            float scrollbarX = this.bodyX() + this.bodyWidth() - 2.0F;
            SkijaUi.fill(canvas, scrollbarX, bodyTop, 2.0F, bodyAreaHeight, WindowClickGuiScreen.argb(100, 0, 0, 0));
            SkijaUi.fill(canvas, scrollbarX, thumbY, 2.0F, thumbHeight, this.headerColor);
         }
      }

      protected final void drawSettingSection(Canvas canvas, float rowY, float rowHeight) {
         SkijaUi.fill(
            canvas,
            this.x + 4.0F,
            rowY + 1.0F,
            this.panelWidth - 8.0F,
            Math.max(1.0F, rowHeight - 2.0F),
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

      protected abstract void renderContent(Canvas canvas, float contentY, float bodyTop, float bodyHeight);

      protected abstract boolean clickContent(float mouseX, float mouseY, int button);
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

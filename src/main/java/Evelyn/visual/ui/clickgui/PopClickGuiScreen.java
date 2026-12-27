package Evelyn.visual.ui.clickgui;

import Evelyn.visual.config.ConfigManager;
import Evelyn.visual.module.Category;
import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.module.Module;
import Evelyn.visual.module.ModuleManager;
import Evelyn.visual.module.OfflineModuleCatalog;
import Evelyn.visual.module.modules.ClickGui;
import Evelyn.visual.module.modules.render.ESP;
import Evelyn.visual.module.modules.render.KillEffect;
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
import Evelyn.visual.ui.EvelynUiPolicy;
import Evelyn.visual.ui.SkijaScreen;
import Evelyn.visual.ui.hud.TargetHud;
import Evelyn.visual.ui.hud.WatermarkHUD;
import Evelyn.visual.ui.prism.PopWarmup;
import Evelyn.visual.ui.prism.PrismStyle;
import Evelyn.visual.util.KeyBindText;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.ClipMode;
import io.github.humbleui.skija.Image;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.PaintMode;
import io.github.humbleui.skija.Path;
import io.github.humbleui.skija.PathBuilder;
import io.github.humbleui.skija.SamplingMode;
import io.github.humbleui.types.Rect;
import java.awt.Color;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class PopClickGuiScreen extends Screen implements SkijaScreen {
   private static final Path LOGO_E = createLogoE();
   private static final Path LOGO_CYAN_REGION = createLogoCyanRegion();
   private static final Category[] CATEGORIES = new Category[]{
      Category.COMBAT, Category.MISC, Category.RENDER, Category.MOVEMENT, Category.PLAYER, Category.CLIENT
   };
   private static final float BUBBLE_RADIUS = 27.0F;
   private static final float HEADER_HEIGHT = 44.0F;
   private static final float MODULE_ROW_HEIGHT = 25.0F;
   private static final float SETTING_ROW_HEIGHT = 31.0F;
   private static final float NUMBER_ROW_HEIGHT = 42.0F;
   private static final float COLOR_CHANNEL_HEIGHT = 18.0F;
   private static final float PANEL_GAP = 10.0F;
   private static final float SCROLL_STEP = 24.0F;
   private static final int BACKDROP = argb(70, 2, 8, 12);
   private static final int PANEL = argb(224, 17, 23, 28);
   private static final int PANEL_INNER = argb(205, 25, 32, 38);
   private static final int PANEL_EDGE = argb(155, 102, 210, 238);
   private static final int ROW = argb(92, 255, 255, 255);
   private static final int ROW_HOVER = argb(24, 122, 214, 238);
   private static final int TEXT = -788488;
   private static final int TEXT_DIM = -6049868;
   private static final int TEXT_FAINT = -9931140;
   private static final int TRACK = -12958131;
   private static final int LIGHT_PANEL = argb(240, 248, 250, 252);
   private static final int LIGHT_PANEL_INNER = argb(224, 235, 240, 243);
   private static final int LIGHT_ROW_HOVER = argb(58, 82, 174, 214);
   private static final int LIGHT_TEXT = -14866386;
   private static final int LIGHT_TEXT_DIM = -10917777;
   private static final int LIGHT_TEXT_FAINT = -7168606;
   private static final int LIGHT_TRACK = -3550248;
   private static final Paint RING_PAINT = new Paint().setAntiAlias(true).setMode(PaintMode.STROKE);
   private static final Paint SKIN_PAINT = new Paint().setAntiAlias(true);
   private static final Paint PREVIEW_OUTLINE_PAINT = new Paint().setAntiAlias(true).setMode(PaintMode.STROKE);
   private final Screen parent;
   private final Map<Category, Float> bubbleHover = new EnumMap<>(Category.class);
   private final Map<Module, Float> moduleEnabled = new IdentityHashMap<>();
   private final Map<Setting<?>, Float> toggleProgress = new IdentityHashMap<>();
   private ModuleSearchBox searchBox;
   private List<Module> searchResults;
   private boolean searchFromRing;
   private Category selectedCategory;
   private Module selectedModule;
   private boolean categoryRequested;
   private boolean settingsRequested;
   private float introProgress;
   private float categoryProgress;
   private float settingsProgress;
   private float daylightProgress;
   private float moduleScroll;
   private float settingScroll;
   private Setting<?> draggingNumber;
   private ColorSetting draggingColor;
   private int draggingColorChannel = -1;
   private float draggingTrackX;
   private float draggingTrackWidth;
   private final List<PopClickGuiScreen.EspPreviewHit> espPreviewHits = new ArrayList<>();
   private PopClickGuiScreen.EspPreviewPart draggingEspPreview;
   private float espDragStartX;
   private float espDragStartY;
   private double espOffsetStartX;
   private double espOffsetStartY;
   private float espViewportX;
   private float espViewportY;
   private float espViewportWidth;
   private float espViewportHeight;
   private Module capturingModule;
   private KeybindSetting capturingKeybind;
   private StringSetting editingString;
   private ColorSetting editingColor;
   private Color colorBeforeEdit;
   private String editText = "";
   private int editCursor;
   private boolean selectAll;
   private float activeScale = 1.0F;
   private float pointerX;
   private float pointerY;
   private float delta;
   private long lastFrame = System.nanoTime();
   private Integer originalMenuBlur;
   private boolean closing;
   private boolean closeFinished;
   private Setting<?> editingNumber;
   private int touchArea;
   private boolean previewPage;
   private float touchStartX;
   private float touchStartY;
   private float touchStartScroll;
   private boolean touchMoved;
   private NotificationManager.Entry swipeEntry;
   private float swipeX;
   private float swipeY;
   private float moduleScrollGoal;
   private float settingScrollGoal;
   private float departingX;
   private float departingY;
   private float departingWidth;
   private float departingHeight;
   private boolean departingPreview;
   private float tabPosition;
   private float tabGoal;
   private float categoryShift;
   private boolean readingFrame;
   private Category frameCategory;
   private Module frameModule;
   private List<Module> frameModules;
   private List<Setting<?>> frameSettings;
   private float[] frameOffsets;

   public PopClickGuiScreen() {
      this(null);
   }

   public PopClickGuiScreen(Screen screen) {
      super(Component.literal("Evelyn ClickGUI / Pop"));
      this.parent = screen;

      for (Category category2 : CATEGORIES) {
         this.bubbleHover.put(category2, 0.0F);
      }
   }

   protected void init() {
      this.activeScale = this.configuredScale();
      this.introProgress = 0.0F;
      this.categoryProgress = 0.0F;
      this.settingsProgress = 0.0F;
      this.daylightProgress = ClickGui.INSTANCE.daylightMode.get() ? 1.0F : 0.0F;
      this.categoryRequested = false;
      this.settingsRequested = false;
      this.selectedCategory = null;
      this.selectedModule = null;
      this.moduleScroll = this.moduleScrollGoal = 0.0F;
      this.settingScroll = this.settingScrollGoal = 0.0F;
      this.departingWidth = 0.0F;
      this.departingPreview = false;
      this.draggingEspPreview = null;
      this.espPreviewHits.clear();
      this.closing = false;
      this.closeFinished = false;
      this.editingNumber = null;
      this.touchArea = 0;
      this.previewPage = false;
      this.swipeEntry = null;
      this.lastFrame = System.nanoTime();
      String query = this.searchBox == null ? "" : this.searchBox.getValue();
      this.searchResults = null;
      this.searchFromRing = false;
      this.searchBox = this.addWidget(new ModuleSearchBox(this.font, true, this::updateSearch));
      this.searchBox.place(this.width);
      if (prism()) {
         this.selectPrismCategory(Category.CLIENT);
         if (!this.singleColumn()) {
            this.selectedModule = ClickGui.INSTANCE;
            this.settingsRequested = true;
            this.settingsProgress = 1.0F;
         }
      }
      this.searchBox.setValue(query);
   }

   private void updateSearch(String query) {
      if (query.isEmpty()) {
         this.searchResults = null;
         if (this.searchFromRing) {
            this.categoryRequested = false;
            this.searchFromRing = false;
         }
      } else {
         this.searchResults = ModuleManager.INSTANCE.searchMenuModules(query);
         if (!this.categoryRequested) {
            this.searchFromRing = true;
            this.selectedCategory = Category.CLIENT;
         }
         this.categoryRequested = true;
      }
      this.selectedModule = null;
      this.settingsRequested = false;
      this.settingsProgress = 0.0F;
      this.previewPage = false;
      this.departingWidth = 0.0F;
      this.departingPreview = false;
      this.moduleScroll = this.moduleScrollGoal = 0.0F;
      this.settingScroll = this.settingScrollGoal = 0.0F;
   }

   public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta2) {
      int blurStrength = ClickGui.INSTANCE.popBackgroundBlur.get();
      if (blurStrength > 0) {
         this.applyMenuBlur(blurStrength);
         graphics.blurBeforeThisStratum();
      } else {
         this.restoreMenuBlur();
      }

      graphics.fill(0, 0, this.width, this.height, 637601805);
   }

   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta2) {
      this.pointerX = this.logical(mouseX);
      this.pointerY = this.logical(mouseY);
      if (SkijaRenderer.hasFailed()) {
         graphics.fill(0, 0, this.width, this.height, -653783791);
         graphics.text(this.font, "Skija renderer failed - check latest.log", 8, 8, this.themeText(), false);
         if (!this.closing) {
            this.searchBox.extractRenderState(graphics, mouseX, mouseY, delta2);
         }
      }
   }

   @Override
   public void renderSkija(Canvas canvas) {
      this.readingFrame = prism();

      try {
         this.drawPopFrame(canvas);
         if (!this.closing) {
            this.searchBox.draw(canvas, accent());
         }
      } finally {
         this.readingFrame = false;
         this.frameModules = null;
         this.frameSettings = null;
         this.frameCategory = null;
         this.frameModule = null;
      }
   }

   private void updateAnimations() {
      long now = System.nanoTime();
      this.delta = Math.min(0.05F, Math.max(0.0F, (float)(now - this.lastFrame) / 1.0E9F));
      this.lastFrame = now;
      this.introProgress = this.animate(this.introProgress, this.closing ? 0.0F : 1.0F, this.closing ? 13.5F : 7.5F);
      this.categoryProgress = this.animate(this.categoryProgress, this.categoryRequested ? 1.0F : 0.0F, this.closing ? 16.5F : 9.5F);
      this.settingsProgress = this.animate(this.settingsProgress, this.settingsRequested ? 1.0F : 0.0F, this.closing ? 18.0F : 10.5F);
      this.daylightProgress = this.animate(this.daylightProgress, ClickGui.INSTANCE.daylightMode.get() ? 1.0F : 0.0F, 7.0F);
      if (!this.categoryRequested && this.categoryProgress < 0.01F && this.selectedCategory != null) {
         this.selectedCategory = null;
         this.selectedModule = null;
      }

      if (!this.settingsRequested && this.settingsProgress < 0.01F) {
         this.selectedModule = null;
         this.settingScroll = this.settingScrollGoal = 0.0F;
      }

      if (prism() || EvelynUiPolicy.TOUCH || this.singleColumn()) {
         this.moduleScroll = this.scrollFrame(this.moduleScroll, this.moduleScrollGoal);
         this.settingScroll = this.scrollFrame(this.settingScroll, this.settingScrollGoal);
      }

      if (prism()) {
         this.tabPosition = this.animate(this.tabPosition, this.tabGoal, 21.0F);
         this.categoryShift = this.animate(this.categoryShift, 0.0F, 22.0F);
         if (Math.abs(this.categoryShift) < 0.02F) {
            this.categoryShift = 0.0F;
         }

         if (this.settingsRequested || this.settingsProgress < 0.01F) {
            this.departingWidth = 0.0F;
            this.departingPreview = false;
         }

         if (!this.settingsRequested && this.settingsProgress < 0.001F) {
            this.settingsProgress = 0.0F;
         }

         if (this.settingsRequested && this.settingsProgress > 0.999F) {
            this.settingsProgress = 1.0F;
         }

         this.clampScrolls(this.layout(this.logicalWidth(), this.logicalHeight()));
      } else {
         for (Category category2 : CATEGORIES) {
            PopClickGuiScreen.Bubble bubble2 = this.bubble(category2, this.logicalWidth(), this.logicalHeight());
            boolean bubbleHovered = this.selectedCategory == null && distance(this.pointerX, this.pointerY, bubble2.x(), bubble2.y()) <= 31.0F;
            this.bubbleHover.put(category2, this.animate(this.bubbleHover.getOrDefault(category2, 0.0F), bubbleHovered ? 1.0F : 0.0F, 12.0F));
         }

         for (Module module : ModuleManager.INSTANCE.modules()) {
            this.moduleEnabled
               .put(module, this.animate(this.moduleEnabled.getOrDefault(module, module.isEnabled() ? 1.0F : 0.0F), module.isEnabled() ? 1.0F : 0.0F, 13.0F));

            for (Setting setting : module.settings()) {
               if (setting instanceof BooleanSetting booleanSetting) {
                  this.toggleProgress
                     .put(setting, this.animate(this.toggleProgress.getOrDefault(setting, booleanSetting.get() ? 1.0F : 0.0F), booleanSetting.get() ? 1.0F : 0.0F, 14.0F));
               }
            }
         }

         this.clampScrolls(this.layout(this.logicalWidth(), this.logicalHeight()));
      }
   }

   private void renderRing(Canvas canvas, float width, float height) {
      float centerX = width * 0.5F;
      float centerY = height * 0.5F;
      float ringRadius2 = ringRadius(width, height);
      float smooth2 = smooth(this.introProgress);
      float smooth3 = smooth(this.categoryProgress);
      RING_PAINT.setStrokeWidth(1.0F)
         .setColor(withAlpha(accent(), Math.round(70.0F * smooth2 * (1.0F - smooth3))));
      canvas.drawCircle(centerX, centerY, ringRadius2 * smooth2, RING_PAINT);

      for (Category category2 : CATEGORIES) {
         PopClickGuiScreen.Bubble bubble2 = this.bubble(category2, width, height);
         boolean selected = category2 == this.selectedCategory;
         float bubbleOpacity = selected ? 1.0F : 1.0F - smooth3;
         if (!(bubbleOpacity <= 0.01F)) {
            float bubbleHover2 = this.bubbleHover.getOrDefault(category2, 0.0F);
            float bubbleRadius = 27.0F + bubbleHover2 * 4.0F;
            float lerp2 = lerp(centerX, bubble2.x(), smooth2);
            float lerp3 = lerp(centerY, bubble2.y(), smooth2);
            if (selected) {
               PopClickGuiScreen.PopLayout popLayout = this.layout(width, height);
               lerp2 = lerp(lerp2, popLayout.listX() + popLayout.panelWidth() * 0.5F, smooth3);
               lerp3 = lerp(lerp3, popLayout.listY() + 22.0F, smooth3);
               bubbleRadius = lerp(bubbleRadius, 15.0F, smooth3);
            }

            int categoryColor2 = categoryColor(category2);
            SkijaUi.rounded(
               canvas,
               lerp2 - bubbleRadius - 1.0F,
               lerp3 - bubbleRadius - 1.0F,
               bubbleRadius * 2.0F + 2.0F,
               bubbleRadius * 2.0F + 2.0F,
               bubbleRadius + 1.0F,
               withAlpha(categoryColor2, Math.round(120.0F * bubbleOpacity))
            );
            SkijaUi.rounded(
               canvas,
               lerp2 - bubbleRadius,
               lerp3 - bubbleRadius,
               bubbleRadius * 2.0F,
               bubbleRadius * 2.0F,
               bubbleRadius,
               withAlpha(this.theme(-15656674, -525830), Math.round(238.0F * bubbleOpacity))
            );
            float contentAlpha = bubbleOpacity * (selected ? 1.0F - smooth(smooth3) : 1.0F);
            drawCenteredIcon(
               canvas,
               categoryIcon(category2),
               lerp2,
               lerp3 - 6.0F,
               withAlpha(categoryColor2, Math.round(255.0F * contentAlpha)),
               14.0F
            );
            if (!selected || smooth3 < 0.35F) {
               drawCenteredText(
                  canvas,
                  categoryTitle(category2),
                  lerp2,
                  lerp3 + 8.0F,
                  withAlpha(this.themeText(), Math.round(220.0F * contentAlpha)),
                  6.5F,
                  true
               );
            }
         }
      }

      if (this.selectedCategory == null && !watermarkLogoTransferActive()) {
         this.drawPopLogo(canvas, centerX, centerY, smooth2);
      }
   }

   private static boolean watermarkLogoTransferActive() {
      return WatermarkHUD.INSTANCE.isEnabled() && WatermarkHUD.INSTANCE.logo.get();
   }

   private void drawPopLogo(Canvas canvas, float centerX, float centerY, float progress) {
      boolean transferActive = watermarkLogoTransferActive();
      if (transferActive || !(progress <= 0.001F)) {
         float smooth2 = smooth(progress);
         float logoX = centerX;
         float logoY = centerY;
         float logoSize = 38.0F * lerp(0.78F, 1.0F, smooth2);
         int logoAlpha = Math.round(255.0F * progress);
         if (transferActive) {
            float scale2 = WatermarkHUD.INSTANCE.scale.get().floatValue();
            float targetSize = 11.0F * scale2 * 1.28F / this.activeScale;
            float targetX = (
                  WatermarkHUD.INSTANCE.hudX(this.width)
                     + 5.0F * scale2
                     + targetSize * this.activeScale * 0.5F
               )
               / this.activeScale;
            float targetY = (
                  WatermarkHUD.INSTANCE.hudY(this.height)
                     + 2.0F * scale2
                     + targetSize * this.activeScale * 0.5F
               )
               / this.activeScale;
            logoX = lerp(targetX, centerX, smooth2);
            logoY = lerp(targetY, centerY, smooth2);
            logoSize = lerp(targetSize, 38.0F, smooth2);
            logoAlpha = 255;
         }

         Rect rect = Rect.makeXYWH(logoX - logoSize * 0.5F, logoY - logoSize * 0.5F, logoSize, logoSize);
         float drawX = logoX;
         float drawY = logoY;
         float drawSize = logoSize;
         int drawAlpha = logoAlpha;
         Runnable action = () -> drawLogoE(canvas, drawX, drawY, drawSize, drawAlpha);
         float glowStrength = transferActive ? smooth2 : progress;
         if (glowStrength > 0.01F) {
            SkijaUi.glowLayer(
               canvas,
               rect.getLeft(),
               rect.getTop(),
               rect.getWidth(),
               rect.getHeight(),
               8.0F * glowStrength,
               Math.max(1, Math.round(6.0F * glowStrength)),
               action
            );
         }

         action.run();
      }
   }

   private static Path createLogoE() {
      PathBuilder pathBuilder = new PathBuilder();

      Path path;
      try {
         path = pathBuilder.moveTo(64.0F, 0.0F)
            .lineTo(256.0F, 0.0F)
            .lineTo(194.0F, 54.0F)
            .lineTo(106.0F, 54.0F)
            .lineTo(94.0F, 101.0F)
            .lineTo(224.0F, 101.0F)
            .lineTo(162.0F, 155.0F)
            .lineTo(82.0F, 155.0F)
            .lineTo(70.0F, 202.0F)
            .lineTo(208.0F, 202.0F)
            .lineTo(146.0F, 256.0F)
            .lineTo(0.0F, 256.0F)
            .closePath()
            .detach();
      } catch (Throwable error2) {
         try {
            pathBuilder.close();
         } catch (Throwable error) {
            error2.addSuppressed(error);
         }

         throw error2;
      }

      pathBuilder.close();
      return path;
   }

   private static Path createLogoCyanRegion() {
      PathBuilder pathBuilder = new PathBuilder();

      Path path;
      try {
         path = pathBuilder.moveTo(0.0F, 0.0F)
            .lineTo(256.0F, 0.0F)
            .lineTo(256.0F, 64.8F)
            .lineTo(0.0F, 180.0F)
            .closePath()
            .detach();
      } catch (Throwable error) {
         try {
            pathBuilder.close();
         } catch (Throwable error2) {
            error.addSuppressed(error2);
         }

         throw error;
      }

      pathBuilder.close();
      return path;
   }

   private static void drawLogoE(Canvas canvas, float centerX, float centerY, float size, int alpha) {
      int save2 = canvas.save();

      try {
         canvas.translate(centerX - size * 0.5F, centerY - size * 0.5F);
         canvas.scale(size / 256.0F, size / 256.0F);
         int save3 = canvas.save();

         try {
            canvas.clipPath(LOGO_CYAN_REGION, ClipMode.DIFFERENCE, true);
            SkijaUi.fillPath(canvas, LOGO_E, withAlpha(-724770, alpha));
         } finally {
            canvas.restoreToCount(save3);
         }

         canvas.clipPath(LOGO_CYAN_REGION, true);
         SkijaUi.fillPath(canvas, LOGO_E, withAlpha(-10299440, alpha));
      } finally {
         canvas.restoreToCount(save2);
      }
   }

   private void renderModulePanel(Canvas canvas, PopClickGuiScreen.PopLayout popLayout) {
      float smooth2 = smooth(this.categoryProgress);
      PopClickGuiScreen.Bubble bubble2 = this.bubble(this.selectedCategory, popLayout.screenWidth(), popLayout.screenHeight());
      float bubbleX = bubble2.x() - 27.0F;
      float bubbleY = bubble2.y() - 27.0F;
      float bubbleSize = 54.0F;
      float lerp2 = lerp(bubbleX, popLayout.listX(), smooth2);
      float lerp3 = lerp(bubbleY, popLayout.listY(), smooth2);
      float lerp4 = lerp(bubbleSize, popLayout.panelWidth(), smooth2);
      float lerp5 = lerp(bubbleSize, popLayout.listHeight(), smooth2);
      float lerp6 = lerp(27.0F, 9.0F, smooth2);
      int categoryColor2 = categoryColor(this.selectedCategory);
      if (prism()) {
         PrismStyle.panelGlass(canvas, lerp2, lerp3, lerp4, lerp5, lerp6, this.pointerX, this.pointerY, smooth2, this.day());
      } else {
         SkijaUi.rounded(canvas, lerp2 - 1.0F, lerp3 - 1.0F, lerp4 + 2.0F, lerp5 + 2.0F, lerp6 + 1.0F, withAlpha(categoryColor2, Math.round(150.0F * smooth2)));
         SkijaUi.rounded(canvas, lerp2, lerp3, lerp4, lerp5, lerp6, withAlpha(this.themePanel(), Math.round(255.0F * smooth2)));
      }

      if (!(smooth2 < 0.36F)) {
         float smooth3 = smooth((smooth2 - 0.36F) / 0.64F);
         this.renderPanelHeader(canvas, lerp2, lerp3, lerp4, this.selectedCategory,
            this.searchResults == null ? categoryTitle(this.selectedCategory) : "Search results", smooth3, true);
         float listTop = lerp3 + 44.0F;
         float listViewHeight = lerp5 - 44.0F;
         canvas.save();
         canvas.clipRect(Rect.makeXYWH(lerp2, listTop, lerp4, listViewHeight));
         float moduleRowHeight2 = this.moduleRowHeight();
         float prism2 = prism() ? this.categoryShift : 0.0F;
         List<Module> list = this.categoryModules();
         if (this.searchResults != null && list.isEmpty()) {
            drawCenteredText(canvas, "No modules found", lerp2 + lerp4 / 2.0F, listTop + 12.0F, this.themeText(), 9.0F, false);
         }
         int firstVisibleIndex = Math.max(0, (int)Math.floor(this.moduleScroll / moduleRowHeight2));
         int count = Math.min(list.size(), (int)Math.ceil((this.moduleScroll + listViewHeight) / moduleRowHeight2));

         for (int index = firstVisibleIndex; index < count; index++) {
            float rowY = listTop + index * moduleRowHeight2 - this.moduleScroll;
            this.renderModuleRow(canvas, list.get(index), lerp2 + prism2, rowY, lerp4, smooth3);
         }

         canvas.restore();
         this.renderScrollbar(canvas, lerp2, listTop, lerp4, listViewHeight, list.size() * this.moduleRowHeight(), this.moduleScroll, categoryColor2);
      }
   }

   private void renderPanelHeader(Canvas canvas, float x, float y, float width, Category category2, String text2, float alpha, boolean isModuleList) {
      int categoryColor2 = categoryColor(category2);
      if (prism()) {
         boolean isSettings = !isModuleList;
         PrismStyle.panelGlass(canvas, x + 8.0F, y + 8.0F, 28.0F, 28.0F, 6.0F, this.pointerX, this.pointerY, alpha, this.day());
         if (isSettings) {
            this.renderModuleKeybindBadge(canvas, x + 22.0F, y + 22.0F, alpha);
         } else {
            drawCenteredIcon(canvas, categoryIcon(category2), x + 22.0F, y + 22.0F, withAlpha(this.themeValue(), Math.round(255.0F * alpha)), 11.0F);
         }

         float reservedWidth = isSettings && this.singleColumn() ? (this.hasCompactPreview() ? 143 : 91) : 51.0F;
         SkijaUi.text(canvas, isSettings ? "参数设置" : "模块列表", x + 43.0F, y + 5.0F, 10.0F, withAlpha(this.themeTextDim(), Math.round(235.0F * alpha)), 6.0F);
         SkijaUi.boldText(
            canvas,
            fit(isSettings ? text2 : prismLabel(category2), Math.max(0.0F, width - reservedWidth), 9.0F, true),
            x + 43.0F,
            y + 15.0F,
            21.0F,
            withAlpha(this.themeText(), Math.round(255.0F * alpha)),
            9.0F
         );
         SkijaUi.fill(canvas, x + 8.0F, y + 44.0F - 1.0F, Math.max(0.0F, width - 16.0F), 0.65F, withAlpha(this.themeValue(), Math.round(91.0F * alpha)));
      } else {
         SkijaUi.rounded(canvas, x + 8.0F, y + 8.0F, 28.0F, 28.0F, 14.0F, withAlpha(categoryColor2, Math.round(205.0F * alpha)));
         if (isModuleList) {
            drawCenteredIcon(canvas, categoryIcon(category2), x + 22.0F, y + 22.0F, withAlpha(this.themeText(), Math.round(255.0F * alpha)), 11.0F);
         } else {
            this.renderModuleKeybindBadge(canvas, x + 22.0F, y + 22.0F, alpha);
         }

         SkijaUi.boldText(
            canvas,
            fit(text2, Math.max(0.0F, width - (!isModuleList && this.singleColumn() ? (this.hasCompactPreview() ? 151.0F : 99.0F) : 58.0F)), 8.6F, true),
            x + 44.0F,
            y,
            44.0F,
            withAlpha(this.themeText(), Math.round(255.0F * alpha)),
            8.6F
         );
         SkijaUi.fill(canvas, x + 12.0F, y + 44.0F - 1.0F, Math.max(0.0F, width - 24.0F), 1.0F, withAlpha(categoryColor2, Math.round(105.0F * alpha)));
      }
   }

   private void renderModuleRow(Canvas canvas, Module module, float x, float y, float rowWidth, float alpha) {
      float moduleRowHeight2 = this.moduleRowHeight();
      boolean unavailable = OfflineModuleCatalog.isEntry(module);
      boolean isSelected = this.settingsRequested && module == this.selectedModule;
      boolean hovered = !unavailable && !EvelynUiPolicy.TOUCH && inside(this.pointerX, this.pointerY, x + 5.0F, y + 1.0F, rowWidth - 10.0F, moduleRowHeight2 - 2.0F);
      int rowAlpha = Math.round(alpha * 255.0F);
      if (prism()) {
         PrismStyle.markRow(canvas, x, y, rowWidth, moduleRowHeight2, isSelected, hovered, alpha, this.day());
      } else if (isSelected || hovered) {
         SkijaUi.rounded(
            canvas,
            x + 6.0F,
            y + 1.0F,
            rowWidth - 12.0F,
            moduleRowHeight2 - 2.0F,
            5.0F,
            isSelected ? withAlpha(accent(), Math.round(42.0F * alpha)) : withAlpha(this.themeTrack(), Math.round(100.0F * alpha))
         );
      }

      if (isSelected && !prism()) {
         SkijaUi.rounded(canvas, x + 6.0F, y + 5.0F, 2.0F, moduleRowHeight2 - 10.0F, 1.0F, withAlpha(accent(), rowAlpha));
      }

      int textColor = withAlpha(unavailable ? this.themeTextDim() : this.themeText(), rowAlpha);
      SkijaUi.text(canvas, fit(module.displayName(), rowWidth - 75.0F, 7.6F, false), x + 13.0F, y, moduleRowHeight2, textColor, 7.6F);
      float rightX = x + rowWidth - 12.0F;
      float centerY = y + moduleRowHeight2 * 0.5F;
      if (unavailable) {
         drawRight(canvas, OfflineModuleCatalog.statusLabel(), rightX, y, moduleRowHeight2, textColor, 6.8F);
      } else if (!module.isToggleable()) {
         drawRight(canvas, "OPEN", rightX, y, moduleRowHeight2, withAlpha(this.themeTextDim(), rowAlpha), 6.8F);
      } else {
         boolean enabled = module.isEnabled();
         float moduleEnabled2 = this.moduleEnabled.getOrDefault(module, enabled ? 1.0F : 0.0F);
         if (prism()) {
            float enabledProgress = this.animate(moduleEnabled2, enabled ? 1.0F : 0.0F, 14.0F);
            if (Math.abs(enabledProgress - (enabled ? 1 : 0)) < 0.003F) {
               enabledProgress = enabled ? 1.0F : 0.0F;
            }

            if (enabledProgress != moduleEnabled2 || !this.moduleEnabled.containsKey(module)) {
               this.moduleEnabled.put(module, enabledProgress);
            }

            moduleEnabled2 = enabledProgress;
         }

         float toggleX = rightX - 30.0F;
         SkijaUi.rounded(canvas, toggleX, centerY - 6.0F, 30.0F, 12.0F, 6.0F, withAlpha(mix(this.themeTrack(), accent(), moduleEnabled2), rowAlpha));
         SkijaUi.rounded(canvas, toggleX + 2.0F + moduleEnabled2 * 18.0F, centerY - 4.0F, 8.0F, 8.0F, 4.0F, withAlpha(this.themeText(), rowAlpha));
         drawCenteredText(canvas, enabled ? "I" : "O", toggleX + (enabled ? 8 : 22), centerY, withAlpha(this.themeText(), rowAlpha), 6.0F, true);
      }
   }

   private void renderSettingsPanel(Canvas canvas, PopClickGuiScreen.PopLayout popLayout) {
      float smooth2 = smooth(this.settingsProgress);
      float panelX = this.currentSettingsX(popLayout);
      float panelY = this.currentSettingsY(popLayout);
      float panelHeight = this.currentSettingsHeight(popLayout);
      int categoryColor2 = categoryColor(this.selectedCategory);
      if (prism()) {
         PrismStyle.panelGlass(canvas, panelX, panelY, popLayout.panelWidth(), panelHeight, 8.0F, this.pointerX, this.pointerY, smooth2, this.day());
      } else {
         SkijaUi.rounded(canvas, panelX - 1.0F, panelY - 1.0F, popLayout.panelWidth() + 2.0F, panelHeight + 2.0F, 10.0F, withAlpha(categoryColor2, Math.round(145.0F * smooth2)));
         SkijaUi.rounded(canvas, panelX, panelY, popLayout.panelWidth(), panelHeight, 9.0F, withAlpha(this.themePanel(), Math.round(255.0F * smooth2)));
      }

      if (!(smooth2 < 0.18F)) {
         float smooth3 = smooth((smooth2 - 0.18F) / 0.82F);
         this.renderPanelHeader(canvas, panelX, panelY, popLayout.panelWidth(), this.selectedCategory, this.selectedModule.displayName(), smooth3, false);
         if (this.singleColumn()) {
            float rightX = panelX + popLayout.panelWidth() - 8.0F;
            SkijaUi.rounded(canvas, rightX - 38.0F, panelY + 8.0F, 38.0F, 28.0F, 5.0F, withAlpha(this.themeTrack(), Math.round(230.0F * smooth3)));
            drawCenteredText(canvas, "< List", rightX - 19.0F, panelY + 22.0F, withAlpha(this.themeText(), Math.round(255.0F * smooth3)), 6.8F, true);
            if (this.hasCompactPreview()) {
               SkijaUi.rounded(canvas, rightX - 92.0F, panelY + 8.0F, 49.0F, 28.0F, 5.0F, withAlpha(this.themeTrack(), Math.round(230.0F * smooth3)));
               drawCenteredText(
                  canvas,
                  this.inPreview() ? "Settings" : "Preview",
                  rightX - 67.0F,
                  panelY + 22.0F,
                  withAlpha(this.themeText(), Math.round(255.0F * smooth3)),
                  6.8F,
                  true
               );
            }
         }

         if (!this.inPreview()) {
            float contentTop = panelY + 44.0F;
            float contentHeight = panelHeight - 44.0F;
            canvas.save();
            canvas.clipRect(Rect.makeXYWH(panelX, contentTop, popLayout.panelWidth(), contentHeight));
            float rowY = contentTop - this.settingScroll;
            float contentBottom = contentTop + contentHeight;
            List list = this.visibleSettings();
            int startIndex = 0;
            if (this.readingFrame) {
               int count = list.size();

               while (startIndex < count) {
                  int midIndex = startIndex + count >>> 1;
                  if (this.frameOffsets[midIndex + 1] <= this.settingScroll) {
                     startIndex = midIndex + 1;
                  } else {
                     count = midIndex;
                  }
               }

               rowY += this.frameOffsets[startIndex];
            }

            for (int index = startIndex; index < list.size() && rowY < contentBottom; index++) {
               Setting setting = (Setting)list.get(index);
               float readingFrame2 = this.readingFrame ? this.frameOffsets[index + 1] - this.frameOffsets[index] : settingHeight(setting);
               if (rowY + readingFrame2 > contentTop) {
                  this.renderSetting(canvas, setting, panelX, rowY, popLayout.panelWidth(), smooth3);
               }

               rowY += readingFrame2;
            }

            canvas.restore();
            this.renderScrollbar(canvas, panelX, contentTop, popLayout.panelWidth(), contentHeight, this.settingsContentHeight(), this.settingScroll, categoryColor2);
         }
      }
   }

   private void renderEspPreview(Canvas canvas, PopClickGuiScreen.PopLayout popLayout) {
      this.espPreviewHits.clear();
      this.espViewportWidth = this.espViewportHeight = 0.0F;
      boolean isEsp = this.selectedModule == ESP.INSTANCE;
      boolean isTargetHud = this.selectedModule == TargetHud.INSTANCE;
      if (isEsp || isTargetHud || this.selectedModule == KillEffect.INSTANCE) {
         if (!(popLayout.previewWidth() < 80.0F)) {
            float smooth2 = smooth(this.settingsProgress);
            if (!(smooth2 <= 0.01F)) {
               float lerp2 = lerp(this.currentSettingsX(popLayout) + popLayout.panelWidth() - popLayout.previewWidth(), popLayout.previewX(), smooth2);
               float previewY2 = popLayout.previewY();
               float previewWidth2 = popLayout.previewWidth();
               float previewHeight2 = popLayout.previewHeight();
               int categoryColor2 = categoryColor(Category.RENDER);
               SkijaUi.rounded(canvas, lerp2 - 1.0F, previewY2 - 1.0F, previewWidth2 + 2.0F, previewHeight2 + 2.0F, 10.0F, withAlpha(categoryColor2, Math.round(145.0F * smooth2)));
               SkijaUi.rounded(canvas, lerp2, previewY2, previewWidth2, previewHeight2, 9.0F, withAlpha(this.themePanel(), Math.round(255.0F * smooth2)));
               float smooth3 = smooth((smooth2 - 0.16F) / 0.84F);
               String text = isEsp ? "ESP PREVIEW" : (isTargetHud ? "TARGET HUD PREVIEW" : "KILL EFFECT PREVIEW");
               SkijaUi.boldText(canvas, text, lerp2 + 12.0F, previewY2, 36.0F, withAlpha(this.themeText(), Math.round(240.0F * smooth3)), 7.4F);
               SkijaUi.fill(canvas, lerp2 + 12.0F, previewY2 + 35.0F, previewWidth2 - 24.0F, 1.0F, withAlpha(categoryColor2, Math.round(95.0F * smooth3)));
               float viewportX = lerp2 + 10.0F;
               float viewportY = previewY2 + 45.0F;
               float viewportWidth = previewWidth2 - 20.0F;
               float viewportHeight = previewHeight2 - 55.0F;
               this.espViewportX = viewportX;
               this.espViewportY = viewportY;
               this.espViewportWidth = viewportWidth;
               this.espViewportHeight = viewportHeight;
               SkijaUi.rounded(canvas, viewportX, viewportY, viewportWidth, viewportHeight, 6.0F, withAlpha(this.themePanelInner(), Math.round(215.0F * smooth3)));
               canvas.save();
               canvas.clipRect(Rect.makeXYWH(viewportX, viewportY, viewportWidth, viewportHeight));
               if (isEsp) {
                  this.drawEspPlayer(canvas, viewportX, viewportY, viewportWidth, viewportHeight, smooth3);
                  this.drawPreviewChest(canvas, viewportX, viewportY, viewportWidth, viewportHeight, smooth3);
                  this.drawEspPreviewHover(canvas, smooth3);
               } else if (isTargetHud) {
                  int targetHudLayer = canvas.saveLayerAlpha(null, Math.round(255.0F * smooth3));
                  TargetHud.INSTANCE.renderPreview(canvas, viewportX, viewportY, viewportWidth, viewportHeight);
                  canvas.restoreToCount(targetHudLayer);
               } else {
                  int killEffectLayer = canvas.saveLayerAlpha(null, Math.round(255.0F * smooth3));
                  KillEffect.INSTANCE.renderPreview(canvas, viewportX, viewportY, viewportWidth, viewportHeight);
                  canvas.restoreToCount(killEffectLayer);
               }

               canvas.restore();
            }
         }
      }
   }

   private void drawEspPlayer(Canvas canvas, float viewportX, float viewportY, float viewportWidth, float viewportHeight, float alpha) {
      float figureScale = Math.max(
         1.0F,
         Math.min(
            (viewportWidth - 42.0F) / 16.0F,
            (viewportHeight - 34.0F) / 32.0F
         )
      );
      float figureWidth = 16.0F * figureScale;
      float figureHeight = 32.0F * figureScale;
      float figureX = viewportX + (viewportWidth - figureWidth) * 0.5F;
      float figureY = viewportY + (viewportHeight - figureHeight) * 0.5F;
      float boxPadding = Math.max(3.0F, figureScale * 0.8F);
      boolean skinDrawn = false;
      if (this.minecraft.player != null && this.minecraft.player.getSkin() != null && this.minecraft.player.getSkin().body() != null) {
         Identifier id = this.minecraft.player.getSkin().body().texturePath();

         try (SkijaRenderer.BorrowedImage borrowedImage = SkijaRenderer.borrowTexture(id)) {
            if (borrowedImage != null) {
               drawSkinFigure(canvas, borrowedImage.image(), figureX, figureY, figureScale, alpha);
               skinDrawn = true;
            }
         } catch (Throwable error) {
         }
      }

      if (!skinDrawn) {
         this.drawFallbackFigure(canvas, figureX, figureY, figureScale, alpha);
      }

      if (ESP.INSTANCE.players.get()) {
         int multiplyAlpha2 = multiplyAlpha(ESP.INSTANCE.playerColor.argb(), alpha);
         float boxX = figureX - boxPadding;
         float boxY = figureY - boxPadding;
         float boxWidth = figureWidth + boxPadding * 2.0F;
         float boxHeight = figureHeight + boxPadding * 2.0F;
         switch ((ESP.PlayerMode)ESP.INSTANCE.playerMode.get()) {
            case CSGO:
               this.drawPreviewCsgo(canvas, boxX, boxY, boxWidth, boxHeight, multiplyAlpha2, alpha);
               break;
            case Outline:
               drawPreviewPlayerOutline(canvas, figureX, figureY, figureScale, multiplyAlpha2);
               break;
            case Box2D:
               float playerOffsetX2 = boxX + ESP.INSTANCE.playerOffsetX.get().floatValue();
               float playerOffsetY2 = boxY + ESP.INSTANCE.playerOffsetY.get().floatValue();
               drawPreviewBox(canvas, playerOffsetX2, playerOffsetY2, boxWidth, boxHeight, multiplyAlpha2);
               this.addEspPreviewHit(
                  PopClickGuiScreen.EspPreviewPart.PLAYER,
                  playerOffsetX2 - 2.0F,
                  playerOffsetY2 - 2.0F,
                  boxWidth + 4.0F,
                  boxHeight + 4.0F
               );
               break;
            case Box3D:
               drawPreview3DBox(canvas, boxX, boxY, boxWidth, boxHeight, multiplyAlpha2);
               break;
            case Cylinder:
               drawPreviewCylinder(canvas, boxX, boxY, boxWidth, boxHeight, multiplyAlpha2);
         }

         this.drawPreviewEquipment(canvas, boxX, boxY, boxWidth, alpha);
         this.drawPreviewEffects(canvas, boxX, boxY, boxWidth, alpha);
      }
   }

   private void drawPreviewEquipment(Canvas canvas, float x, float y, float width, float alpha) {
      if (ESP.INSTANCE.showEquipment.get()) {
         int slotCount = ESP.INSTANCE.showHands.get() ? 6 : 4;
         float slotSize = 8.0F;
         float slotGap = 1.5F;
         float totalWidth = slotCount * slotSize + (slotCount - 1) * slotGap;
         float equipmentOffsetX2 = x
            + width * 0.5F
            - totalWidth * 0.5F
            + ESP.INSTANCE.equipmentOffsetX.get().floatValue();
         float equipmentOffsetY2 = y - slotSize - 4.0F + ESP.INSTANCE.equipmentOffsetY.get().floatValue();
         int[] array = new int[]{-3549731, -7419941, -9401435, -10127989, -6520861, -2629145};

         for (int index = 0; index < slotCount; index++) {
            float slotX = equipmentOffsetX2 + index * (slotSize + slotGap);
            SkijaUi.rounded(canvas, slotX, equipmentOffsetY2, slotSize, slotSize, 1.5F, multiplyAlpha(-1340991459, alpha));
            float inset = index != 0 && index != slotCount - 1 ? 1.7F : 2.2F;
            SkijaUi.rounded(
               canvas,
               slotX + inset,
               equipmentOffsetY2 + inset,
               slotSize - inset * 2.0F,
               slotSize - inset * 2.0F,
               0.8F,
               multiplyAlpha(array[index], alpha)
            );
         }

         this.addEspPreviewHit(
            PopClickGuiScreen.EspPreviewPart.EQUIPMENT,
            equipmentOffsetX2 - 2.0F,
            equipmentOffsetY2 - 2.0F,
            totalWidth + 4.0F,
            slotSize + 4.0F
         );
      }
   }

   private void drawPreviewEffects(Canvas canvas, float x, float y, float width, float alpha) {
      if (ESP.INSTANCE.showEffects.get()) {
         String[] array2 = new String[]{"Speed II 1:24", "Strength I 0:48"};
         int[] array = new int[]{-8599822, -1018764};
         float fontSize = 5.8F;
         float rowHeight = 8.0F;
         float rowGap = 1.0F;
         float effectsOffsetX2 = x + width * 0.5F + ESP.INSTANCE.effectsOffsetX.get().floatValue();
         float effectsOffsetY2 = y + 2.0F + ESP.INSTANCE.effectsOffsetY.get().floatValue();
         float minX = 3.4028235e+38F;
         float maxX = -3.4028235e+38F;

         for (int index = 0; index < array2.length; index++) {
            float labelWidth = SkijaUi.textWidth(array2[index], fontSize) + 5.0F;
            float labelX = effectsOffsetX2 - labelWidth * 0.5F;
            float labelY = effectsOffsetY2 + index * (rowHeight + rowGap);
            SkijaUi.fill(canvas, labelX, labelY, labelWidth, rowHeight, multiplyAlpha(ESP.INSTANCE.infoBackgroundColor.argb(), alpha));
            SkijaUi.text(canvas, array2[index], labelX + 2.5F, labelY, rowHeight, multiplyAlpha(array[index], alpha), fontSize);
            minX = Math.min(minX, labelX);
            maxX = Math.max(maxX, labelX + labelWidth);
         }

         this.addEspPreviewHit(
            PopClickGuiScreen.EspPreviewPart.EFFECTS,
            minX - 2.0F,
            effectsOffsetY2 - 2.0F,
            maxX - minX + 4.0F,
            array2.length * rowHeight + (array2.length - 1) * rowGap + 4.0F
         );
      }
   }

   private void drawPreviewChest(Canvas canvas, float x, float y, float width, float height, float alpha) {
      if (ESP.INSTANCE.chests.get()) {
         float chestWidth = 23.0F;
         float chestHeight = 15.0F;
         float chestX = x + width - chestWidth - 8.0F;
         float chestY = y + height - chestHeight - 7.0F;
         SkijaUi.fill(canvas, chestX, chestY, chestWidth, chestHeight, multiplyAlpha(ESP.INSTANCE.color.argb(), alpha));
         SkijaUi.fill(
            canvas, chestX, chestY + 4.0F, chestWidth, 1.0F, multiplyAlpha(ESP.INSTANCE.outlineColor.argb(), alpha)
         );
         SkijaUi.fill(
            canvas,
            chestX + chestWidth * 0.5F - 1.5F,
            chestY + 5.0F,
            3.0F,
            4.0F,
            multiplyAlpha(ESP.INSTANCE.outlineColor.argb(), alpha)
         );
         if (ESP.INSTANCE.outline.get()) {
            PREVIEW_OUTLINE_PAINT.setStrokeWidth(ESP.INSTANCE.outlineThickness.get().floatValue())
               .setColor(multiplyAlpha(ESP.INSTANCE.outlineColor.argb(), alpha));
            canvas.drawRect(Rect.makeXYWH(chestX, chestY, chestWidth, chestHeight), PREVIEW_OUTLINE_PAINT);
         }

         if (ESP.INSTANCE.minecartChests.get()) {
            SkijaUi.fill(
               canvas,
               chestX - 2.0F,
               chestY + chestHeight + 2.0F,
               chestWidth + 4.0F,
               1.0F,
               multiplyAlpha(ESP.INSTANCE.outlineColor.argb(), alpha)
            );
            SkijaUi.rounded(
               canvas,
               chestX + 2.0F,
               chestY + chestHeight,
               4.0F,
               4.0F,
               2.0F,
               multiplyAlpha(-9338229, alpha)
            );
            SkijaUi.rounded(
               canvas,
               chestX + chestWidth - 6.0F,
               chestY + chestHeight,
               4.0F,
               4.0F,
               2.0F,
               multiplyAlpha(-9338229, alpha)
            );
         }
      }
   }

   private void addEspPreviewHit(PopClickGuiScreen.EspPreviewPart espPreviewPart, float x, float y, float width, float height) {
      this.espPreviewHits.add(new PopClickGuiScreen.EspPreviewHit(espPreviewPart, x, y, width, height));
   }

   private void drawEspPreviewHover(Canvas canvas, float alpha) {
      for (int index = this.espPreviewHits.size() - 1; index >= 0; index--) {
         PopClickGuiScreen.EspPreviewHit espPreviewHit = this.espPreviewHits.get(index);
         if (espPreviewHit.part() == this.draggingEspPreview || inside(this.pointerX, this.pointerY, espPreviewHit.x(), espPreviewHit.y(), espPreviewHit.width(), espPreviewHit.height())) {
            drawPreviewOutline(canvas, espPreviewHit.x(), espPreviewHit.y(), espPreviewHit.width(), espPreviewHit.height(), multiplyAlpha(accent(), alpha * 0.7F));
            return;
         }
      }
   }

   private void drawPreviewCsgo(Canvas canvas, float x, float y, float width, float height, int color, float alpha) {
      if (ESP.INSTANCE.playerBox.get()) {
         float playerOffsetX2 = x + ESP.INSTANCE.playerOffsetX.get().floatValue();
         float playerOffsetY2 = y + ESP.INSTANCE.playerOffsetY.get().floatValue();
         drawPreviewBox(canvas, playerOffsetX2, playerOffsetY2, width, height, color);
         this.addEspPreviewHit(
            PopClickGuiScreen.EspPreviewPart.PLAYER,
            playerOffsetX2 - 2.0F,
            playerOffsetY2 - 2.0F,
            width + 4.0F,
            height + 4.0F
         );
      }

      if (ESP.INSTANCE.healthBar.get()) {
         float healthOffsetX2 = x - 7.0F + ESP.INSTANCE.healthOffsetX.get().floatValue();
         float healthOffsetY2 = y + ESP.INSTANCE.healthOffsetY.get().floatValue();
         SkijaUi.fill(canvas, healthOffsetX2, healthOffsetY2, 4.0F, height, multiplyAlpha(-16777216, alpha));
         SkijaUi.fill(
            canvas,
            healthOffsetX2 + 1.0F,
            healthOffsetY2 + 1.0F,
            2.0F,
            height - 2.0F,
            multiplyAlpha(-14406866, alpha)
         );
         float healthFraction = 0.72F;
         float healthFillHeight = (height - 2.0F) * healthFraction;
         SkijaUi.fill(
            canvas,
            healthOffsetX2 + 1.0F,
            healthOffsetY2 + height - 1.0F - healthFillHeight,
            2.0F,
            healthFillHeight,
            multiplyAlpha(-8527009, alpha)
         );
         this.addEspPreviewHit(PopClickGuiScreen.EspPreviewPart.HEALTH, healthOffsetX2 - 3.0F, healthOffsetY2, 10.0F, height);
      }

      if (ESP.INSTANCE.armorBar.get()) {
         float armorOffsetX2 = x + width + 3.0F + ESP.INSTANCE.armorOffsetX.get().floatValue();
         float armorOffsetY2 = y + ESP.INSTANCE.armorOffsetY.get().floatValue();
         float armorGap = 1.0F;
         float armorSegmentHeight = (height - armorGap * 3.0F) / 4.0F;

         for (int index = 0; index < 4; index++) {
            float armorSegmentY = armorOffsetY2 + index * (armorSegmentHeight + armorGap);
            SkijaUi.fill(canvas, armorOffsetX2, armorSegmentY, 4.0F, armorSegmentHeight, multiplyAlpha(-16777216, alpha));
            float armorFillRatio = 1.0F - index * 0.12F;
            float armorFillHeight = Math.max(1.0F, (armorSegmentHeight - 2.0F) * armorFillRatio);
            SkijaUi.fill(
               canvas,
               armorOffsetX2 + 1.0F,
               armorSegmentY + armorSegmentHeight - 1.0F - armorFillHeight,
               2.0F,
               armorFillHeight,
               multiplyAlpha(-11612443, alpha)
            );
         }

         this.addEspPreviewHit(PopClickGuiScreen.EspPreviewPart.ARMOR, armorOffsetX2 - 2.0F, armorOffsetY2, 8.0F, height);
      }
   }

   private static void drawPreviewBox(Canvas canvas, float x, float y, float width, float height, int color) {
      drawPreviewOutline(
         canvas,
         x - 1.0F,
         y - 1.0F,
         width + 2.0F,
         height + 2.0F,
         multiplyAlpha(-16777216, (color >>> 24 & 0xFF) / 255.0F)
      );
      drawPreviewOutline(canvas, x, y, width, height, color);
      drawPreviewOutline(
         canvas,
         x + 1.0F,
         y + 1.0F,
         width - 2.0F,
         height - 2.0F,
         multiplyAlpha(-16777216, (color >>> 24 & 0xFF) / 255.0F)
      );
   }

   private static void drawPreviewPlayerOutline(Canvas canvas, float x, float y, float scale, int color) {
      PREVIEW_OUTLINE_PAINT.setStrokeWidth(Math.max(1.0F, scale * 0.38F)).setColor(color);
      canvas.drawRect(
         Rect.makeXYWH(x + 4.0F * scale, y, 8.0F * scale, 8.0F * scale),
         PREVIEW_OUTLINE_PAINT
      );
      canvas.drawRect(
         Rect.makeXYWH(
            x + 4.0F * scale,
            y + 8.0F * scale,
            8.0F * scale,
            12.0F * scale
         ),
         PREVIEW_OUTLINE_PAINT
      );
      canvas.drawRect(
         Rect.makeXYWH(x, y + 8.0F * scale, 4.0F * scale, 12.0F * scale),
         PREVIEW_OUTLINE_PAINT
      );
      canvas.drawRect(
         Rect.makeXYWH(
            x + 12.0F * scale,
            y + 8.0F * scale,
            4.0F * scale,
            12.0F * scale
         ),
         PREVIEW_OUTLINE_PAINT
      );
      canvas.drawRect(
         Rect.makeXYWH(
            x + 4.0F * scale,
            y + 20.0F * scale,
            4.0F * scale,
            12.0F * scale
         ),
         PREVIEW_OUTLINE_PAINT
      );
      canvas.drawRect(
         Rect.makeXYWH(
            x + 8.0F * scale,
            y + 20.0F * scale,
            4.0F * scale,
            12.0F * scale
         ),
         PREVIEW_OUTLINE_PAINT
      );
   }

   private static void drawPreview3DBox(Canvas canvas, float x, float y, float width, float height, int color) {
      float depthOffset = Math.max(4.0F, width * 0.16F);
      PREVIEW_OUTLINE_PAINT.setStrokeWidth(1.2F).setColor(color);
      Rect rect2 = Rect.makeXYWH(x, y + depthOffset, width - depthOffset, height - depthOffset);
      Rect rect = Rect.makeXYWH(x + depthOffset, y, width - depthOffset, height - depthOffset);
      canvas.drawRect(rect2, PREVIEW_OUTLINE_PAINT);
      canvas.drawRect(rect, PREVIEW_OUTLINE_PAINT);
      canvas.drawLine(rect2.getLeft(), rect2.getTop(), rect.getLeft(), rect.getTop(), PREVIEW_OUTLINE_PAINT);
      canvas.drawLine(rect2.getRight(), rect2.getTop(), rect.getRight(), rect.getTop(), PREVIEW_OUTLINE_PAINT);
      canvas.drawLine(rect2.getLeft(), rect2.getBottom(), rect.getLeft(), rect.getBottom(), PREVIEW_OUTLINE_PAINT);
      canvas.drawLine(rect2.getRight(), rect2.getBottom(), rect.getRight(), rect.getBottom(), PREVIEW_OUTLINE_PAINT);
   }

   private static void drawPreviewCylinder(Canvas canvas, float x, float y, float width, float height, int color) {
      float capHeight = Math.max(5.0F, width * 0.28F);
      PREVIEW_OUTLINE_PAINT.setStrokeWidth(1.2F).setColor(color);
      canvas.drawOval(Rect.makeXYWH(x, y, width, capHeight), PREVIEW_OUTLINE_PAINT);
      canvas.drawOval(Rect.makeXYWH(x, y + height - capHeight, width, capHeight), PREVIEW_OUTLINE_PAINT);
      canvas.drawLine(x, y + capHeight * 0.5F, x, y + height - capHeight * 0.5F, PREVIEW_OUTLINE_PAINT);
      canvas.drawLine(
         x + width, y + capHeight * 0.5F, x + width, y + height - capHeight * 0.5F, PREVIEW_OUTLINE_PAINT
      );
   }

   private static void drawPreviewOutline(Canvas canvas, float x, float y, float width, float height, int color) {
      SkijaUi.fill(canvas, x, y, width, 1.0F, color);
      SkijaUi.fill(canvas, x, y + height - 1.0F, width, 1.0F, color);
      SkijaUi.fill(canvas, x, y + 1.0F, 1.0F, height - 2.0F, color);
      SkijaUi.fill(
         canvas,
         x + width - 1.0F,
         y + 1.0F,
         1.0F,
         height - 2.0F,
         color
      );
   }

   private static void drawSkinFigure(Canvas canvas, Image image, float x, float y, float scale, float alpha) {
      SKIN_PAINT.setColor(-1).setAlpha(Math.round(255.0F * alpha));
      drawSkinPart(
         canvas,
         image,
         8.0F,
         8.0F,
         8.0F,
         8.0F,
         x + 4.0F * scale,
         y,
         8.0F * scale,
         8.0F * scale
      );
      drawSkinPart(
         canvas,
         image,
         20.0F,
         20.0F,
         8.0F,
         12.0F,
         x + 4.0F * scale,
         y + 8.0F * scale,
         8.0F * scale,
         12.0F * scale
      );
      drawSkinPart(
         canvas,
         image,
         44.0F,
         20.0F,
         4.0F,
         12.0F,
         x,
         y + 8.0F * scale,
         4.0F * scale,
         12.0F * scale
      );
      drawSkinPart(
         canvas,
         image,
         36.0F,
         52.0F,
         4.0F,
         12.0F,
         x + 12.0F * scale,
         y + 8.0F * scale,
         4.0F * scale,
         12.0F * scale
      );
      drawSkinPart(
         canvas,
         image,
         4.0F,
         20.0F,
         4.0F,
         12.0F,
         x + 4.0F * scale,
         y + 20.0F * scale,
         4.0F * scale,
         12.0F * scale
      );
      drawSkinPart(
         canvas,
         image,
         20.0F,
         52.0F,
         4.0F,
         12.0F,
         x + 8.0F * scale,
         y + 20.0F * scale,
         4.0F * scale,
         12.0F * scale
      );
      drawSkinPart(
         canvas,
         image,
         40.0F,
         8.0F,
         8.0F,
         8.0F,
         x + 4.0F * scale,
         y,
         8.0F * scale,
         8.0F * scale
      );
      drawSkinPart(
         canvas,
         image,
         20.0F,
         36.0F,
         8.0F,
         12.0F,
         x + 4.0F * scale,
         y + 8.0F * scale,
         8.0F * scale,
         12.0F * scale
      );
      drawSkinPart(
         canvas,
         image,
         44.0F,
         36.0F,
         4.0F,
         12.0F,
         x,
         y + 8.0F * scale,
         4.0F * scale,
         12.0F * scale
      );
      drawSkinPart(
         canvas,
         image,
         52.0F,
         52.0F,
         4.0F,
         12.0F,
         x + 12.0F * scale,
         y + 8.0F * scale,
         4.0F * scale,
         12.0F * scale
      );
      drawSkinPart(
         canvas,
         image,
         4.0F,
         36.0F,
         4.0F,
         12.0F,
         x + 4.0F * scale,
         y + 20.0F * scale,
         4.0F * scale,
         12.0F * scale
      );
      drawSkinPart(
         canvas,
         image,
         4.0F,
         52.0F,
         4.0F,
         12.0F,
         x + 8.0F * scale,
         y + 20.0F * scale,
         4.0F * scale,
         12.0F * scale
      );
      SKIN_PAINT.setAlpha(255);
   }

   private static void drawSkinPart(Canvas canvas, Image image, float srcX, float srcY, float srcWidth, float srcHeight, float destX, float destY, float destWidth, float destHeight) {
      float width = image.getWidth();
      float height = image.getHeight();
      Rect rect = Rect.makeLTRB(
         srcX / 64.0F * width,
         srcY / 64.0F * height,
         (srcX + srcWidth) / 64.0F * width,
         (srcY + srcHeight) / 64.0F * height
      );
      canvas.drawImageRect(image, rect, Rect.makeXYWH(destX, destY, destWidth, destHeight), SamplingMode.DEFAULT, SKIN_PAINT, true);
   }

   private void drawFallbackFigure(Canvas canvas, float x, float y, float scale, float alpha) {
      int withAlpha2 = withAlpha(this.themeTextDim(), Math.round(170.0F * alpha));
      SkijaUi.rounded(
         canvas,
         x + 4.0F * scale,
         y,
         8.0F * scale,
         8.0F * scale,
         scale,
         withAlpha2
      );
      SkijaUi.rounded(
         canvas,
         x,
         y + 8.0F * scale,
         16.0F * scale,
         12.0F * scale,
         scale,
         withAlpha2
      );
      SkijaUi.rounded(
         canvas,
         x + 4.0F * scale,
         y + 20.0F * scale,
         8.0F * scale,
         12.0F * scale,
         scale,
         withAlpha2
      );
   }

   private void renderModuleKeybindBadge(Canvas canvas, float centerX, float centerY, float alpha) {
      int withAlpha2 = withAlpha(this.themeText(), Math.round(255.0F * alpha));
      if (this.capturingModule == this.selectedModule) {
         drawCenteredText(canvas, "...", centerX, centerY, withAlpha2, 7.4F, true);
      } else {
         String text = KeyBindText.of(this.selectedModule.keyBind());
         if (text != null && !text.isBlank()) {
            String text2 = text.toUpperCase(Locale.ROOT);
            if (prism()) {
               text2 = text2.replace("RIGHT SHIFT", "R⇧").replace("LEFT SHIFT", "L⇧");
            }

            float count = text2.length() <= 2 ? 8.0F : (text2.length() <= 4 ? 6.5F : 5.1F);
            drawCenteredText(canvas, fit(text2, 20.0F, count, true), centerX, centerY, withAlpha2, count, true);
         } else {
            this.drawKeyboardIcon(canvas, centerX, centerY, withAlpha2);
         }
      }
   }

   private void drawKeyboardIcon(Canvas canvas, float centerX, float centerY, int color) {
      SkijaUi.rounded(
         canvas,
         centerX - 7.5F,
         centerY - 5.0F,
         15.0F,
         10.0F,
         2.0F,
         color
      );
      SkijaUi.rounded(
         canvas,
         centerX - 6.3F,
         centerY - 3.8F,
         12.6F,
         7.6F,
         1.2F,
         this.theme(-15064022, -525830)
      );

      for (int index = 0; index < 2; index++) {
         for (int index2 = 0; index2 < 4; index2++) {
            SkijaUi.rounded(
               canvas,
               centerX - 5.2F + index2 * 2.8F,
               centerY - 2.8F + index * 2.8F,
               1.7F,
               1.5F,
               0.4F,
               color
            );
         }
      }

      SkijaUi.rounded(
         canvas,
         centerX - 3.7F,
         centerY + 2.4F,
         7.4F,
         1.0F,
         0.4F,
         color
      );
   }

   private void renderSetting(Canvas canvas, Setting<?> setting, float x, float y, float width, float alpha) {
      float settingHeight2 = settingHeight(setting);
      this.renderSettingSurface(canvas, x, y, width, settingHeight2, alpha);
      int withAlpha2 = withAlpha(this.themeTextDim(), Math.round(255.0F * alpha));
      int withAlpha3 = withAlpha(this.themeValue(), Math.round(255.0F * alpha));
      if (setting instanceof ButtonSetting) {
         drawCenteredText(canvas, setting.name(), x + width * 0.5F, y + settingHeight2 * 0.5F, withAlpha3, 7.4F, true);
      } else {
         float reservedWidth = setting instanceof ColorSetting ? 112.0F : (!(setting instanceof IntSetting) && !(setting instanceof DoubleSetting) ? 68.0F : 102.0F);
         SkijaUi.text(canvas, fit(setting.name(), width - reservedWidth, 7.2F, false), x + 13.0F, y, 31.0F, withAlpha2, 7.2F);
         if (setting instanceof BooleanSetting booleanSetting) {
            float targetToggle = booleanSetting.get() ? 1.0F : 0.0F;
            float toggleProgress2 = this.toggleProgress.getOrDefault(setting, targetToggle);
            if (prism()) {
               float animatedToggle = this.animate(toggleProgress2, targetToggle, 14.0F);
               if (Math.abs(animatedToggle - targetToggle) < 0.003F) {
                  animatedToggle = targetToggle;
               }

               if (animatedToggle != toggleProgress2 || !this.toggleProgress.containsKey(setting)) {
                  this.toggleProgress.put(setting, animatedToggle);
               }

               toggleProgress2 = animatedToggle;
            }

            float toggleX = x + width - 40.0F;
            float toggleY = y + 10.0F;
            SkijaUi.rounded(canvas, toggleX, toggleY, 27.0F, 12.0F, 6.0F, mix(this.themeTrack(), accent(), toggleProgress2));
            SkijaUi.rounded(canvas, toggleX + 2.0F + toggleProgress2 * 15.0F, toggleY + 2.0F, 8.0F, 8.0F, 4.0F, this.themeText());
         } else if (setting instanceof FontSetting fontSetting) {
            drawRight(canvas, fit(fontSetting.displayValue(), 66.0F, 7.0F, false), x + width - 13.0F, y, 31.0F, withAlpha3, 7.0F);
         } else if (setting instanceof EnumSetting enumSetting) {
            drawRight(canvas, fit(((Enum)enumSetting.get()).name(), 66.0F, 7.0F, false), x + width - 13.0F, y, 31.0F, withAlpha3, 7.0F);
            if (MusicPresetPreview.matches(setting)) {
               MusicPresetPreview.draw(canvas, x + 13.0F, y + 31.0F, Math.max(1.0F, width - 26.0F), settingHeight2 - 31.0F, alpha);
            }
         } else if (!(setting instanceof IntSetting) && !(setting instanceof DoubleSetting)) {
            if (setting instanceof ColorSetting colorSetting) {
               this.renderColor(canvas, colorSetting, x, y, width, alpha);
            } else if (setting instanceof KeybindSetting keybindSetting) {
               String text2 = this.capturingKeybind == keybindSetting ? "..." : KeyBindText.of(keybindSetting.get());
               drawRight(canvas, text2 != null && !text2.isBlank() ? text2 : "NONE", x + width - 13.0F, y, 31.0F, withAlpha3, 7.0F);
            } else if (setting instanceof StringSetting stringSetting) {
               String text3 = this.editingString == stringSetting ? this.textWithCursor() : stringSetting.get();
               float stringFieldX = x + width - 78.0F;
               SkijaUi.rounded(canvas, stringFieldX, y + 7.0F, 65.0F, 17.0F, 4.0F, this.editingString == stringSetting ? withAlpha(accent(), 92) : this.themeTrack());
               SkijaUi.text(
                  canvas,
                  fit(text3.isEmpty() ? "Empty" : text3, 57.0F, 6.8F, false),
                  stringFieldX + 4.0F,
                  y + 7.0F,
                  17.0F,
                  text3.isEmpty() ? this.themeTextFaint() : this.themeText(),
                  6.8F
               );
            }
         } else {
            String text4 = this.editingNumber == setting ? this.textWithCursor() : numberLabel(setting);
            float stepperRightX = x + width - 8.0F;
            SkijaUi.rounded(canvas, stepperRightX - 88.0F, y + 5.0F, 88.0F, 20.0F, 4.0F, withAlpha(this.themeTrack(), Math.round(alpha * 220.0F)));
            drawCenteredText(canvas, "−", stepperRightX - 77.0F, y + 15.0F, withAlpha3, 9.0F, true);
            drawCenteredText(canvas, fit(text4, 44.0F, 7.0F, false), stepperRightX - 44.0F, y + 15.0F, withAlpha3, 7.0F, true);
            drawCenteredText(canvas, "+", stepperRightX - 11.0F, y + 15.0F, withAlpha3, 9.0F, true);
            float fraction2 = setting instanceof IntSetting intSetting ? intSetting.fraction() : ((DoubleSetting)setting).fraction();
            this.renderSlider(canvas, x + 13.0F, y + 33.0F, width - 26.0F, fraction2, withAlpha3);
         }
      }
   }

   private void renderSettingSurface(Canvas canvas, float x, float y, float width, float height, float alpha) {
      boolean hovered = inside(this.pointerX, this.pointerY, x + 7.0F, y + 2.0F, width - 14.0F, height - 4.0F);
      if (!prism()) {
         SkijaUi.rounded(
            canvas,
            x + 7.0F,
            y + 2.0F,
            width - 14.0F,
            Math.max(1.0F, height - 4.0F),
            5.0F,
            withAlpha(hovered ? this.theme(ROW_HOVER, LIGHT_ROW_HOVER) : this.themePanelInner(), Math.round((hovered ? 155.0F : 205.0F) * alpha))
         );
      } else {
         if (hovered && !EvelynUiPolicy.TOUCH) {
            PrismStyle.markRow(canvas, x, y, width, height, false, true, alpha, this.day());
         } else {
            SkijaUi.fill(canvas, x + 12.0F, y + height - 1.0F, Math.max(0.0F, width - 24.0F), 0.65F, withAlpha(this.themeTrack(), Math.round(110.0F * alpha)));
         }
      }
   }

   private void renderSlider(Canvas canvas, float x, float y, float width, float fraction, int color) {
      float clamped = clamp(fraction, 0.0F, 1.0F);
      float thumbX = x + width * clamped;
      SkijaUi.rounded(canvas, x, y, width, 2.0F, 1.0F, this.themeTrack());
      SkijaUi.rounded(canvas, x, y, width * clamped, 2.0F, 1.0F, color);
      SkijaUi.rounded(
         canvas,
         thumbX - 3.0F,
         y - 3.0F,
         6.0F,
         8.0F,
         3.0F,
         color
      );
   }

   private void renderColor(Canvas canvas, ColorSetting colorSetting, float x, float y, float width, float alpha) {
      Color color = colorSetting.get();
      float hexFieldX = x + width - 105.0F;
      float hexFieldY = y + 7.0F;
      float hexFieldWidth = 68.0F;
      float hexFieldHeight = 17.0F;
      boolean isEditing = this.editingColor == colorSetting;
      String text2 = isEditing ? this.textWithCursor() : colorSetting.hex();
      SkijaUi.rounded(canvas, hexFieldX, hexFieldY, hexFieldWidth, hexFieldHeight, 4.0F, isEditing ? withAlpha(accent(), 92) : this.themeTrack());
      SkijaUi.text(
         canvas,
         fit(text2, hexFieldWidth - 8.0F, 6.6F, false),
         hexFieldX + 4.0F,
         hexFieldY,
         hexFieldHeight,
         isEditing ? this.themeText() : this.themeTextDim(),
         6.6F
      );
      SkijaUi.rounded(
         canvas,
         x + width - 31.0F,
         y + 8.0F,
         18.0F,
         15.0F,
         4.0F,
         colorSetting.argb()
      );
      int[] array3 = new int[]{color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha()};
      int[] array2 = new int[]{-1549477, -11151488, -10838037, -1644310};
      String[] array = new String[]{"R", "G", "B", "A"};
      int channelCount = colorSetting.allowAlpha() ? 4 : 3;

      for (int index = 0; index < channelCount; index++) {
         float channelY = y + 31.0F + index * 18.0F;
         SkijaUi.boldText(
            canvas,
            array[index],
            x + 13.0F,
            channelY,
            18.0F,
            withAlpha(array2[index], Math.round(255.0F * alpha)),
            6.6F
         );
         drawRight(
            canvas,
            Integer.toString(array3[index]),
            x + width - 13.0F,
            channelY,
            18.0F,
            this.themeText(),
            6.4F
         );
         this.renderSlider(
            canvas,
            x + 28.0F,
            channelY + 10.0F,
            width - 76.0F,
            array3[index] / 255.0F,
            withAlpha(array2[index], Math.round(255.0F * alpha))
         );
      }
   }

   private void renderScrollbar(Canvas canvas, float x, float y, float width, float height, float contentHeight, float scroll, int color) {
      if (!(contentHeight <= height) && !(height <= 0.0F)) {
         float thumbHeight = Math.max(18.0F, height * height / contentHeight);
         float scrollRange = contentHeight - height;
         float thumbY = y + scroll / scrollRange * (height - thumbHeight);
         SkijaUi.rounded(
            canvas,
            x + width - 3.0F,
            y + 4.0F,
            2.0F,
            height - 8.0F,
            1.0F,
            withAlpha(this.themeTrack(), 150)
         );
         SkijaUi.rounded(
            canvas, x + width - 3.0F, thumbY, 2.0F, thumbHeight, 1.0F, color
         );
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (this.closing) {
         return true;
      }

      float clickX = this.logical(event.x());
      float clickY = this.logical(event.y());
      int button2 = event.button();
      if (EvelynUiPolicy.TOUCH && button2 == 0) {
         this.swipeEntry = NotificationManager.INSTANCE.menuHit((float)event.x(), (float)event.y(), this);
         if (this.swipeEntry != null) {
            this.swipeX = (float)event.x();
            this.swipeY = (float)event.y();
            return true;
         }
      }

      this.touchArea = 0;
      this.finishTextEditing();
      this.capturingModule = null;
      this.capturingKeybind = null;
      if (this.searchBox.handleClick(this, event, doubleClick)) {
         return true;
      }
      if (prism() && button2 == 0 && inside(clickX, clickY, this.tabLeft(), this.tabTop(), this.tabWidth() * CATEGORIES.length, this.tabHeight())) {
         int count = Math.clamp((int)((clickX - this.tabLeft()) / this.tabWidth()), 0, CATEGORIES.length - 1);
         this.searchBox.setValue("");
         this.selectPrismCategory(CATEGORIES[count]);
         return true;
      }

      if (this.selectedCategory == null) {
         if (button2 != 0) {
            return false;
         }

         for (Category category2 : CATEGORIES) {
            PopClickGuiScreen.Bubble bubble2 = this.bubble(category2, this.logicalWidth(), this.logicalHeight());
            if (distance(clickX, clickY, bubble2.x(), bubble2.y()) <= 33.0F) {
               this.selectedCategory = category2;
               this.categoryRequested = true;
               this.moduleScroll = this.moduleScrollGoal = 0.0F;
               return true;
            }
         }

         return false;
      } else {
         PopClickGuiScreen.PopLayout popLayout = this.layout(this.logicalWidth(), this.logicalHeight());
         if ((!this.singleColumn() || this.inPreview()) && button2 == 0 && this.settingsProgress > 0.7F && this.beginEspPreviewDrag(clickX, clickY)) {
            return true;
         }

         if (!this.detailPage() && this.categoryProgress > 0.75F && inside(clickX, clickY, popLayout.listX() + 8.0F, popLayout.listY() + 8.0F, 28.0F, 28.0F)) {
            if (this.searchResults != null) {
               this.searchBox.setValue("");
               return true;
            }
            if (prism()) {
               this.selectPrismCategory(this.selectedCategory);
               return true;
            } else {
               this.settingsRequested = false;
               this.categoryRequested = false;
               return true;
            }
         } else {
            if (this.settingsRequested && this.settingsProgress > 0.7F && this.selectedModule != null) {
               float settingsX = this.currentSettingsX(popLayout);
               float settingsY = this.currentSettingsY(popLayout);
               if (this.singleColumn() && button2 == 0 && inside(clickX, clickY, settingsX + popLayout.panelWidth() - 50.0F, settingsY, 50.0F, 44.0F)) {
                  this.settingsRequested = false;
                  this.previewPage = false;
                  return true;
               }

               if (this.hasCompactPreview() && button2 == 0 && inside(clickX, clickY, settingsX + popLayout.panelWidth() - 103.0F, settingsY, 53.0F, 44.0F)) {
                  this.previewPage = !this.previewPage;
                  this.espPreviewHits.clear();
                  return true;
               }

               if (inside(clickX, clickY, settingsX + 8.0F, settingsY + 8.0F, 28.0F, 28.0F)) {
                  if (button2 == 1) {
                     this.selectedModule.setKeyBind(-1);
                     this.capturingModule = null;
                  } else if (button2 == 0) {
                     this.capturingModule = this.selectedModule;
                  }

                  return true;
               }

               if (this.inPreview()) {
                  return true;
               }

               if (EvelynUiPolicy.TOUCH
                  && button2 == 0
                  && inside(clickX, clickY, settingsX, settingsY + 44.0F, popLayout.panelWidth(), this.currentSettingsHeight(popLayout) - 44.0F)
                  && !this.directSettingDrag(popLayout, clickX, clickY)) {
                  this.armTouch(2, clickX, clickY);
                  return true;
               }

               if (this.handleSettingClick(popLayout, clickX, clickY, button2)) {
                  return true;
               }
            }

            if (this.detailPage()) {
               return true;
            } else if (EvelynUiPolicy.TOUCH
               && button2 == 0
               && this.categoryProgress > 0.75F
               && inside(clickX, clickY, popLayout.listX(), popLayout.listY() + 44.0F, popLayout.panelWidth(), popLayout.listHeight() - 44.0F)) {
               this.armTouch(1, clickX, clickY);
               return true;
            } else {
               return this.categoryProgress > 0.75F && this.handleModuleClick(popLayout, clickX, clickY, button2) ? true : super.mouseClicked(event, doubleClick);
            }
         }
      }
   }

   private boolean beginEspPreviewDrag(float pointerX, float pointerY) {
      if (this.selectedModule == ESP.INSTANCE && inside(pointerX, pointerY, this.espViewportX, this.espViewportY, this.espViewportWidth, this.espViewportHeight)) {
         for (int index = this.espPreviewHits.size() - 1; index >= 0; index--) {
            PopClickGuiScreen.EspPreviewHit espPreviewHit = this.espPreviewHits.get(index);
            if (inside(pointerX, pointerY, espPreviewHit.x(), espPreviewHit.y(), espPreviewHit.width(), espPreviewHit.height())) {
               this.draggingEspPreview = espPreviewHit.part();
               this.espDragStartX = pointerX;
               this.espDragStartY = pointerY;
               this.espOffsetStartX = espOffsetX(espPreviewHit.part()).get();
               this.espOffsetStartY = espOffsetY(espPreviewHit.part()).get();
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private void updateEspPreviewDrag(float pointerX, float pointerY) {
      if (this.draggingEspPreview != null) {
         float clamped = clamp(
            pointerX, this.espViewportX + 1.0F, this.espViewportX + this.espViewportWidth - 1.0F
         );
         float clamped2 = clamp(
            pointerY, this.espViewportY + 1.0F, this.espViewportY + this.espViewportHeight - 1.0F
         );
         espOffsetX(this.draggingEspPreview).set(this.espOffsetStartX + clamped - this.espDragStartX);
         espOffsetY(this.draggingEspPreview).set(this.espOffsetStartY + clamped2 - this.espDragStartY);
      }
   }

   private static DoubleSetting espOffsetX(PopClickGuiScreen.EspPreviewPart espPreviewPart) {
      return switch (espPreviewPart) {
         case PLAYER -> ESP.INSTANCE.playerOffsetX;
         case HEALTH -> ESP.INSTANCE.healthOffsetX;
         case ARMOR -> ESP.INSTANCE.armorOffsetX;
         case EQUIPMENT -> ESP.INSTANCE.equipmentOffsetX;
         case EFFECTS -> ESP.INSTANCE.effectsOffsetX;
      };
   }

   private static DoubleSetting espOffsetY(PopClickGuiScreen.EspPreviewPart espPreviewPart) {
      return switch (espPreviewPart) {
         case PLAYER -> ESP.INSTANCE.playerOffsetY;
         case HEALTH -> ESP.INSTANCE.healthOffsetY;
         case ARMOR -> ESP.INSTANCE.armorOffsetY;
         case EQUIPMENT -> ESP.INSTANCE.equipmentOffsetY;
         case EFFECTS -> ESP.INSTANCE.effectsOffsetY;
      };
   }

   private boolean handleModuleClick(PopClickGuiScreen.PopLayout popLayout, float clickX, float clickY, int button) {
      if (!inside(clickX, clickY, popLayout.listX(), popLayout.listY() + 44.0F, popLayout.panelWidth(), popLayout.listHeight() - 44.0F)) {
         return false;
      }

      if (prism()) {
         clickX -= this.categoryShift;
      }

      float rowY = popLayout.listY() + 44.0F - this.moduleScroll;

      for (Module module : this.categoryModules()) {
         if (inside(clickX, clickY, popLayout.listX(), rowY, popLayout.panelWidth(), this.moduleRowHeight())) {
            if (OfflineModuleCatalog.isEntry(module)) {
               return true;
            }
            if (button == 0 && EvelynUiPolicy.actionZone(clickX, popLayout.listX(), popLayout.panelWidth())) {
               module.interactFromClickGui();
            } else if (button == 0 || button == 1) {
               if (button == 1 && this.selectedModule == module && this.settingsRequested) {
                  this.settingsRequested = false;
               } else {
                  if (this.selectedModule != module || !this.settingsRequested) {
                     this.settingScroll = this.settingScrollGoal = 0.0F;
                     this.previewPage = false;
                  }

                  this.selectedModule = module;
                  this.settingsRequested = true;
               }
            }

            return true;
         }

         rowY += this.moduleRowHeight();
      }

      return false;
   }

   private boolean handleSettingClick(PopClickGuiScreen.PopLayout popLayout, float clickX, float clickY, int button) {
      float panelX = this.currentSettingsX(popLayout);
      float panelY = this.currentSettingsY(popLayout);
      float panelHeight = this.currentSettingsHeight(popLayout);
      float contentTop = panelY + 44.0F;
      if (!inside(clickX, clickY, panelX, contentTop, popLayout.panelWidth(), panelHeight - 44.0F)) {
         return false;
      }

      float rowY = contentTop - this.settingScroll;

      for (Setting setting : this.visibleSettings()) {
         float settingHeight2 = settingHeight(setting);
         if (inside(clickX, clickY, panelX, rowY, popLayout.panelWidth(), settingHeight2)) {
            this.clickSetting(setting, popLayout, rowY, clickX, clickY, button);
            return true;
         }

         rowY += settingHeight2;
      }

      return false;
   }

   private void clickSetting(Setting<?> setting, PopClickGuiScreen.PopLayout popLayout, float rowY, float clickX, float clickY, int button) {
      if (setting instanceof BooleanSetting booleanSetting) {
         if (button == 0 || button == 1) {
            NotificationManager.INSTANCE.withoutModuleFeedback(booleanSetting::toggle);
         }
      } else if (setting instanceof FontSetting fontSetting) {
         fontSetting.cycle(button == 1 ? -1 : 1);
      } else if (setting instanceof EnumSetting enumSetting) {
         enumSetting.cycle(button == 1 ? -1 : 1);
      } else if (setting instanceof IntSetting || setting instanceof DoubleSetting) {
         float stepperRightX = this.currentSettingsX(popLayout) + popLayout.panelWidth() - 8.0F;
         if (button == 1) {
            nudge(setting, -1);
         } else if (button == 0 && clickY < rowY + 26.0F && clickX >= stepperRightX - 88.0F && clickX <= stepperRightX) {
            if (clickX < stepperRightX - 66.0F) {
               nudge(setting, -1);
            } else if (clickX >= stepperRightX - 22.0F) {
               nudge(setting, 1);
            } else {
               this.focusNumber(setting);
            }
         } else if (button == 0 && clickY >= rowY + 26.0F) {
            this.beginNumberDrag(setting, this.currentSettingsX(popLayout) + 13.0F, popLayout.panelWidth() - 26.0F, clickX);
         }
      } else if (setting instanceof ColorSetting colorSetting) {
         float hexFieldX = this.currentSettingsX(popLayout) + popLayout.panelWidth() - 105.0F;
         if (button == 0 && inside(clickX, clickY, hexFieldX, rowY + 7.0F, 68.0F, 17.0F)) {
            this.focusColor(colorSetting);
         } else if (button == 1) {
            colorSetting.reset();
         } else if (button == 0 && clickY >= rowY + 31.0F) {
            int channelIndex = (int)((clickY - rowY - 31.0F) / 18.0F);
            int channelCount = colorSetting.allowAlpha() ? 4 : 3;
            if (channelIndex >= 0 && channelIndex < channelCount) {
               this.draggingColor = colorSetting;
               this.draggingColorChannel = channelIndex;
               this.draggingTrackX = this.currentSettingsX(popLayout) + 28.0F;
               this.draggingTrackWidth = popLayout.panelWidth() - 76.0F;
               this.updateColor(clickX);
            }
         }
      } else if (setting instanceof KeybindSetting keybindSetting) {
         if (button == 1) {
            keybindSetting.set(-1);
         } else if (button == 0) {
            this.capturingKeybind = keybindSetting;
         }
      } else if (setting instanceof StringSetting stringSetting) {
         if (button == 1) {
            stringSetting.reset();
         } else if (button == 0) {
            this.focusString(stringSetting);
         }
      } else if (setting instanceof ButtonSetting buttonSetting && button == 0) {
         buttonSetting.press();
      }
   }

   public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
      if (this.closing || this.swipeEntry != null) {
         return true;
      }

      if (this.touchArea == 0) {
         float pointerX = this.logical(event.x());
         float pointerY = this.logical(event.y());
         if (this.draggingEspPreview != null) {
            this.updateEspPreviewDrag(pointerX, pointerY);
            return true;
         } else if (this.draggingNumber != null) {
            this.updateNumber(pointerX);
            return true;
         } else if (this.draggingColor != null) {
            this.updateColor(pointerX);
            return true;
         } else {
            return super.mouseDragged(event, deltaX, deltaY);
         }
      } else {
         float touchX = this.logical(event.x());
         float touchY = this.logical(event.y());
         if (Math.abs(touchX - this.touchStartX) > 5.0F || Math.abs(touchY - this.touchStartY) > 5.0F) {
            this.touchMoved = true;
         }

         if (this.touchMoved) {
            if (this.touchArea == 1) {
               this.moduleScrollGoal = this.moduleScroll = this.touchStartScroll + this.touchStartY - touchY;
            } else {
               this.settingScrollGoal = this.settingScroll = this.touchStartScroll + this.touchStartY - touchY;
            }

            this.clampScrolls(this.layout(this.logicalWidth(), this.logicalHeight()));
         }

         return true;
      }
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      if (this.closing) {
         return true;
      }

      if (this.swipeEntry != null) {
         if (EvelynUiPolicy.swipe((float)event.x() - this.swipeX, (float)event.y() - this.swipeY)) {
            NotificationManager.INSTANCE.dismiss(this.swipeEntry);
         }

         this.swipeEntry = null;
         return true;
      } else if (this.touchArea != 0) {
         int touchArea2 = this.touchArea;
         this.touchArea = 0;
         if (!this.touchMoved && Math.abs(this.logical(event.x()) - this.touchStartX) <= 5.0F && Math.abs(this.logical(event.y()) - this.touchStartY) <= 5.0F) {
            PopClickGuiScreen.PopLayout popLayout = this.layout(this.logicalWidth(), this.logicalHeight());
            if (touchArea2 == 1) {
               this.handleModuleClick(popLayout, this.touchStartX, this.touchStartY, event.button());
            } else if (this.settingsRequested && this.selectedModule != null) {
               this.handleSettingClick(popLayout, this.touchStartX, this.touchStartY, event.button());
            }
         }

         return true;
      } else {
         this.draggingNumber = null;
         this.draggingColor = null;
         this.draggingColorChannel = -1;
         this.draggingEspPreview = null;
         this.activeScale = this.configuredScale();
         return super.mouseReleased(event);
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      if (this.closing || this.searchBox.isMouseOver(mouseX, mouseY)) {
         return true;
      }

      float pointerX = this.logical(mouseX);
      float pointerY = this.logical(mouseY);
      PopClickGuiScreen.PopLayout popLayout = this.layout(this.logicalWidth(), this.logicalHeight());
      if (this.inPreview()) {
         return true;
      }

      if (this.settingsRequested
         && this.settingsProgress > 0.65F
         && inside(pointerX, pointerY, this.currentSettingsX(popLayout), this.currentSettingsY(popLayout), popLayout.panelWidth(), this.currentSettingsHeight(popLayout))) {
         if (!prism() && !EvelynUiPolicy.TOUCH && !this.singleColumn()) {
            this.settingScrollGoal = this.settingScroll -= (float)verticalAmount * 24.0F;
         } else {
            this.settingScrollGoal -= (float)verticalAmount * 24.0F;
         }

         this.clampScrolls(popLayout);
         return true;
      } else if (!this.detailPage()
         && this.selectedCategory != null
         && this.categoryProgress > 0.65F
         && inside(pointerX, pointerY, popLayout.listX(), popLayout.listY(), popLayout.panelWidth(), popLayout.listHeight())) {
         if (!prism() && !EvelynUiPolicy.TOUCH && !this.singleColumn()) {
            this.moduleScrollGoal = this.moduleScroll -= (float)verticalAmount * 24.0F;
         } else {
            this.moduleScrollGoal -= (float)verticalAmount * 24.0F;
         }

         this.clampScrolls(popLayout);
         return true;
      } else {
         return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
      }
   }

   public boolean keyPressed(KeyEvent keyEvent) {
      if (this.closing || this.searchBox.handleKey(this, keyEvent)) {
         return true;
      }

      if (this.capturingKeybind != null) {
         this.captureKey(keyEvent, this.capturingKeybind);
         return true;
      }

      if (this.capturingModule != null) {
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
      } else {
         if (this.hasTextInput() && this.handleTextKey(keyEvent)) {
            return true;
         }

         if (keyEvent.key() != 256) {
            return super.keyPressed(keyEvent);
         }

         if (this.inPreview()) {
            this.previewPage = false;
         } else if (this.settingsRequested) {
            this.settingsRequested = false;
         } else if (this.searchResults != null) {
            this.searchBox.setValue("");
         } else if (this.categoryRequested && !prism()) {
            this.categoryRequested = false;
         } else {
            this.onClose();
         }

         return true;
      }
   }

   private void captureKey(KeyEvent keyEvent, KeybindSetting keybindSetting) {
      if (keyEvent.key() == 256) {
         this.capturingKeybind = null;
      } else if (keyEvent.key() == 261 || keyEvent.key() == 259) {
         keybindSetting.set(-1);
         this.capturingKeybind = null;
      } else if (keyEvent.key() != -1) {
         keybindSetting.set(keyEvent.key());
         this.capturingKeybind = null;
      }
   }

   public boolean charTyped(CharacterEvent characterEvent) {
      if (this.hasTextInput() && characterEvent.isAllowedChatCharacter()) {
         this.insertText(characterEvent.codepointAsString());
         return true;
      } else {
         return super.charTyped(characterEvent);
      }
   }

   private boolean handleTextKey(KeyEvent keyEvent) {
      if (this.editingNumber != null && keyEvent.key() == 256) {
         this.editingNumber = null;
         this.finishTextEditing();
         return true;
      }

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

   private void focusString(StringSetting stringSetting) {
      this.editingString = stringSetting;
      this.editingColor = null;
      this.colorBeforeEdit = null;
      this.editText = stringSetting.get();
      this.editCursor = this.editText.length();
      this.selectAll = false;
   }

   private void focusColor(ColorSetting colorSetting) {
      this.editingString = null;
      this.editingColor = colorSetting;
      this.colorBeforeEdit = colorSetting.get();
      this.editText = colorSetting.hex();
      this.editCursor = this.editText.length();
      this.selectAll = true;
   }

   private boolean hasTextInput() {
      return this.editingString != null || this.editingColor != null || this.editingNumber != null;
   }

   private void insertText(String text) {
      if (text != null && !text.isEmpty()) {
         StringBuilder builder = new StringBuilder();
         text.codePoints().filter(codePoint -> codePoint >= 32 && codePoint != 127).forEach(builder::appendCodePoint);
         if (this.selectAll) {
            this.editText = "";
            this.editCursor = 0;
         }

         int editingColor2 = this.editingColor != null ? 9 : (this.editingNumber != null ? 24 : 128);
         int count = editingColor2 - this.editText.length();
         if (count > 0) {
            String text2 = builder.length() > count ? builder.substring(0, count) : builder.toString();
            this.editText = this.editText.substring(0, this.editCursor) + text2 + this.editText.substring(this.editCursor);
            this.editCursor = this.editCursor + text2.length();
            this.selectAll = false;
            this.applyEditedText();
         }
      }
   }

   private void applyEditedText() {
      if (this.editingString != null) {
         this.editingString.set(this.editText);
      } else if (this.editingColor != null) {
         Color color = this.editingColor.parseHex(this.editText);
         if (color != null) {
            this.editingColor.set(color);
         }
      }
   }

   private void finishTextEditing() {
      if (this.editingNumber != null) {
         try {
            setNumber(this.editingNumber, Double.parseDouble(this.editText.trim()));
         } catch (NumberFormatException error) {
         }

         this.editingNumber = null;
      } else if (this.editingColor != null) {
         Color color = this.editingColor.parseHex(this.editText);
         this.editingColor.set(color != null ? color : this.colorBeforeEdit);
      } else {
         this.applyEditedText();
      }

      this.editingString = null;
      this.editingColor = null;
      this.colorBeforeEdit = null;
      this.editText = "";
      this.editCursor = 0;
      this.selectAll = false;
   }

   private String textWithCursor() {
      int count = Math.max(0, Math.min(this.editCursor, this.editText.length()));
      return this.editText.substring(0, count) + "|" + this.editText.substring(count);
   }

   private void beginNumberDrag(Setting<?> setting, float trackX, float trackWidth, float pointerX) {
      this.draggingNumber = setting;
      this.draggingTrackX = trackX;
      this.draggingTrackWidth = trackWidth;
      this.updateNumber(pointerX);
   }

   private void updateNumber(float pointerX) {
      float clamped = clamp((pointerX - this.draggingTrackX) / this.draggingTrackWidth, 0.0F, 1.0F);
      if (this.draggingNumber instanceof IntSetting intSetting) {
         double intStepIndex = Math.round((intSetting.max() - intSetting.min()) * clamped / intSetting.step());
         intSetting.set((int)Math.round(intSetting.min() + intStepIndex * intSetting.step()));
      } else if (this.draggingNumber instanceof DoubleSetting doubleSetting) {
         double rawValue = doubleSetting.min() + (doubleSetting.max() - doubleSetting.min()) * clamped;
         double doubleStepIndex = Math.round((rawValue - doubleSetting.min()) / doubleSetting.step());
         doubleSetting.set(doubleSetting.min() + doubleStepIndex * doubleSetting.step());
      }
   }

   private void updateColor(float pointerX) {
      if (this.draggingColor != null && this.draggingColorChannel >= 0) {
         int channelValue = Math.round(
            clamp((pointerX - this.draggingTrackX) / this.draggingTrackWidth, 0.0F, 1.0F)
               * 255.0F
         );
         Color color = this.draggingColor.get();
         this.draggingColor
            .set(
               new Color(
                  this.draggingColorChannel == 0 ? channelValue : color.getRed(),
                  this.draggingColorChannel == 1 ? channelValue : color.getGreen(),
                  this.draggingColorChannel == 2 ? channelValue : color.getBlue(),
                  this.draggingColorChannel == 3 ? channelValue : color.getAlpha()
               )
            );
      }
   }

   public void onClose() {
      if (!this.closing && !this.closeFinished) {
         this.finishTextEditing();
         this.capturingModule = null;
         this.capturingKeybind = null;
         this.draggingNumber = null;
         this.draggingColor = null;
         this.draggingColorChannel = -1;
         this.settingsRequested = false;
         this.categoryRequested = false;
         this.closing = true;
      }
   }

   private boolean completeCloseWhenReady() {
      if (this.closing
         && !(this.introProgress > 0.055F)
         && !(this.categoryProgress > 0.055F)
         && !(this.settingsProgress > 0.055F)) {
         this.closeFinished = true;
         this.restoreMenuBlur();
         ConfigManager.INSTANCE.save();
         if (this.parent != null) {
            this.minecraft.setScreen(this.parent);
         } else {
            super.onClose();
         }

         return true;
      } else {
         return false;
      }
   }

   public void removed() {
      if (prism()) {
         PopWarmup.leftMenu();
      }

      this.restoreMenuBlur();
      ConfigManager.INSTANCE.save();
      super.removed();
   }

   private void applyMenuBlur(int blurStrength) {
      if (this.originalMenuBlur == null) {
         this.originalMenuBlur = this.minecraft.options.getMenuBackgroundBlurriness();
      }

      if (this.minecraft.options.getMenuBackgroundBlurriness() != blurStrength) {
         this.minecraft.options.menuBackgroundBlurriness().set(blurStrength);
      }
   }

   private void restoreMenuBlur() {
      if (this.originalMenuBlur != null) {
         if (this.minecraft.options.getMenuBackgroundBlurriness() != this.originalMenuBlur) {
            this.minecraft.options.menuBackgroundBlurriness().set(this.originalMenuBlur);
         }

         this.originalMenuBlur = null;
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   private List<Setting<?>> visibleSettings() {
      if (!this.readingFrame) {
         return this.collectSettings();
      }

      if (this.frameSettings == null || this.frameModule != this.selectedModule) {
         this.frameModule = this.selectedModule;
         this.frameSettings = this.collectSettings();
         int count = this.frameSettings.size();
         if (this.frameOffsets == null || this.frameOffsets.length <= count) {
            this.frameOffsets = new float[Math.max(16, count + 1)];
         }

         this.frameOffsets[0] = 0.0F;

         for (int index = 0; index < count; index++) {
            this.frameOffsets[index + 1] = this.frameOffsets[index] + settingHeight(this.frameSettings.get(index));
         }
      }

      return this.frameSettings;
   }

   private float settingsContentHeight() {
      if (this.readingFrame) {
         int count = this.visibleSettings().size();
         return this.frameOffsets[count];
      }

      float totalHeight = 0.0F;

      for (Setting setting : this.visibleSettings()) {
         totalHeight += settingHeight(setting);
      }

      return totalHeight;
   }

   private static float settingHeight(Setting<?> setting) {
      if (setting instanceof IntSetting || setting instanceof DoubleSetting) {
         return 42.0F;
      } else if (setting instanceof ColorSetting colorSetting) {
         return 31.0F
            + (colorSetting.allowAlpha() ? 4.0F : 3.0F) * 18.0F;
      } else {
         return MusicPresetPreview.matches(setting) ? 54.0F : 31.0F;
      }
   }

   private void clampScrolls(PopClickGuiScreen.PopLayout popLayout) {
      float count = this.selectedCategory == null ? 0.0F : this.categoryModules().size() * this.moduleRowHeight();
      float maxModuleScroll = Math.max(0.0F, count - (popLayout.listHeight() - 44.0F));
      float maxSettingScroll = Math.max(0.0F, this.settingsContentHeight() - (popLayout.settingsHeight() - 44.0F));
      this.moduleScroll = clamp(this.moduleScroll, 0.0F, maxModuleScroll);
      this.moduleScrollGoal = clamp(this.moduleScrollGoal, 0.0F, maxModuleScroll);
      this.settingScroll = clamp(this.settingScroll, 0.0F, maxSettingScroll);
      this.settingScrollGoal = clamp(this.settingScrollGoal, 0.0F, maxSettingScroll);
   }

   private PopClickGuiScreen.PopLayout layout(float screenWidth, float screenHeight) {
      if (prism()) {
         return this.prismLayout(screenWidth, screenHeight);
      }

      float panelTop = this.searchBottom();
      float panelSpace = Math.max(1.0F, screenHeight - panelTop - 6.0F);
      if (EvelynUiPolicy.singleColumn(screenWidth)) {
         float panelWidth = Math.max(1.0F, Math.min(288.0F, screenWidth - 12.0F));
         float panelHeight = Math.min(407.0F, panelSpace);
         float panelX = (screenWidth - panelWidth) / 2.0F;
         float panelY = Math.max(panelTop, (screenHeight - panelHeight) / 2.0F);
         boolean previewVisible = this.previewPage && this.settingsRequested && this.selectedModule != null && panelHeight >= 146.0F && panelWidth >= 124.0F;
         return new PopClickGuiScreen.PopLayout(
            screenWidth,
            screenHeight,
            panelWidth,
            panelHeight,
            panelHeight,
            panelX,
            panelX,
            panelY,
            panelX,
            panelY,
            panelX + 3.0F,
            panelY + 44.0F + 2.0F,
            previewVisible ? panelWidth - 6.0F : 0.0F,
            previewVisible ? panelHeight - 44.0F - 5.0F : 0.0F
         );
      }

      float maxLayoutWidth = Math.max(220.0F, screenWidth - 28.0F);
      float clamped = clamp(screenWidth * 0.23F, 142.0F, 196.0F);
      clamped = Math.min(clamped, (maxLayoutWidth - 10.0F) * 0.5F);
      float clamped2 = clamp(screenHeight * 0.61F, 218.0F, 322.0F);
      clamped2 = Math.min(clamped2, panelSpace);
      float clamped3 = clamp(screenHeight * 0.75F, 260.0F, 405.0F);
      clamped3 = Math.min(clamped3, panelSpace);
      float closedListX = (screenWidth - clamped) * 0.5F;
      float previewWidth = 0.0F;
      if (this.selectedModule == ESP.INSTANCE || this.selectedModule == TargetHud.INSTANCE || this.selectedModule == KillEffect.INSTANCE) {
         float previewSpace = screenWidth - 16.0F - clamped * 2.0F - 20.0F;
         float selectedModule2 = this.selectedModule == TargetHud.INSTANCE
            ? clamp(clamped * 0.95F, 128.0F, 176.0F)
            : (this.selectedModule == KillEffect.INSTANCE ? clamp(clamped * 0.9F, 128.0F, 170.0F) : clamp(clamped * 0.76F, 112.0F, 148.0F));
         previewWidth = Math.min(selectedModule2, Math.max(0.0F, previewSpace));
         if (previewWidth < 92.0F) {
            previewWidth = 0.0F;
         }
      }

      float totalWidth = clamped * 2.0F + 10.0F;
      if (previewWidth > 0.0F) {
         totalWidth += 10.0F + previewWidth;
      }

      float expandedListX = (screenWidth - totalWidth) * 0.5F;
      float lerp2 = lerp(closedListX, expandedListX, smooth(this.settingsProgress));
      float listY = Math.max(panelTop, (screenHeight - clamped2) * 0.5F);
      float settingsX = expandedListX + clamped + 10.0F;
      float settingsY = Math.max(panelTop, (screenHeight - clamped3) * 0.5F);
      float previewHeight = previewWidth > 0.0F ? Math.min(clamp(clamped3 * 0.62F, 190.0F, 250.0F), panelSpace) : 0.0F;
      float previewX = settingsX + clamped + 10.0F;
      float previewY = Math.max(panelTop, (screenHeight - previewHeight) * 0.5F);
      return new PopClickGuiScreen.PopLayout(screenWidth, screenHeight, clamped, clamped2, clamped3, closedListX, lerp2, listY, settingsX, settingsY, previewX, previewY, previewWidth, previewHeight);
   }

   private float currentSettingsX(PopClickGuiScreen.PopLayout popLayout) {
      return lerp(popLayout.closedListX(), popLayout.settingsX(), smooth(this.settingsProgress));
   }

   private float currentSettingsY(PopClickGuiScreen.PopLayout popLayout) {
      return lerp(popLayout.listY(), popLayout.settingsY(), smooth(this.settingsProgress));
   }

   private float currentSettingsHeight(PopClickGuiScreen.PopLayout popLayout) {
      return lerp(popLayout.listHeight(), popLayout.settingsHeight(), smooth(this.settingsProgress));
   }

   private PopClickGuiScreen.Bubble bubble(Category category2, float width, float height) {
      int categoryIndex = 0;

      while (categoryIndex < CATEGORIES.length && CATEGORIES[categoryIndex] != category2) {
         categoryIndex++;
      }

      float count = -90.0F + categoryIndex * (360.0F / CATEGORIES.length);
      double angleRadians = Math.toRadians(count);
      float ringRadius2 = ringRadius(width, height);
      return new PopClickGuiScreen.Bubble(
         width * 0.5F + (float)Math.cos(angleRadians) * ringRadius2, height * 0.5F + (float)Math.sin(angleRadians) * ringRadius2
      );
   }

   private static float ringRadius(float width, float height) {
      return clamp(Math.min(width, height) * 0.27F, 78.0F, 135.0F);
   }

   private float animate(float current, float target, float speed) {
      return current + (target - current) * (1.0F - (float)Math.exp(-speed * this.delta));
   }

   private float configuredScale() {
      return clamp(
         ClickGui.INSTANCE.guiScale.get().intValue() / 100.0F, 0.65F, 1.25F
      );
   }

   private float logical(double screenValue) {
      return (float)(screenValue / this.activeScale);
   }

   private float logicalWidth() {
      return this.width / this.activeScale;
   }

   private float logicalHeight() {
      return this.height / this.activeScale;
   }

   private static void drawCenteredIcon(Canvas canvas, String text, float centerX, float centerY, int color, float iconSize) {
      float glyphWidth = SkijaUi.iconWidth(text, iconSize, SkijaUi.IconSet.LUCIDE);
      SkijaUi.icon(
         canvas, text, centerX - glyphWidth * 0.5F, centerY - iconSize * 0.5F, iconSize, color, iconSize, SkijaUi.IconSet.LUCIDE
      );
   }

   private static void drawCenteredText(Canvas canvas, String text2, float centerX, float centerY, int color, float fontSize, boolean bold) {
      float labelWidth = bold ? SkijaUi.boldTextWidth(text2, fontSize) : SkijaUi.textWidth(text2, fontSize);
      if (bold) {
         SkijaUi.boldText(canvas, text2, centerX - labelWidth * 0.5F, centerY - fontSize * 0.5F, fontSize, color, fontSize);
      } else {
         SkijaUi.text(canvas, text2, centerX - labelWidth * 0.5F, centerY - fontSize * 0.5F, fontSize, color, fontSize);
      }
   }

   private static void drawRight(Canvas canvas, String text2, float rightX, float y, float height, int color, float fontSize) {
      SkijaUi.text(canvas, text2, rightX - SkijaUi.textWidth(text2, fontSize), y, height, color, fontSize);
   }

   private static String fit(String text2, float maxWidth, float fontSize, boolean bold) {
      if (text2 != null && !(maxWidth <= 0.0F)) {
         if ((bold ? SkijaUi.boldTextWidth(text2, fontSize) : SkijaUi.textWidth(text2, fontSize)) <= maxWidth) {
            return text2;
         }

         for (String text3 = text2; !text3.isEmpty(); text3 = text3.substring(0, text3.length() - 1)) {
            String text = text3 + "...";
            float truncatedWidth = bold ? SkijaUi.boldTextWidth(text, fontSize) : SkijaUi.textWidth(text, fontSize);
            if (truncatedWidth <= maxWidth) {
               return text;
            }
         }

         return "";
      } else {
         return "";
      }
   }

   private static String trim(double number) {
      String text = String.format(Locale.ROOT, "%.3f", number);

      while (text.contains(".") && (text.endsWith("0") || text.endsWith("."))) {
         text = text.substring(0, text.length() - 1);
      }

      return text;
   }

   private static String categoryTitle(Category category2) {
      return switch (category2) {
         case COMBAT -> "Combat";
         case MISC -> "Misc";
         case RENDER -> "Render";
         case MOVEMENT -> "Movement";
         case PLAYER -> "Player";
         case CLIENT -> "Client";
         case HUD -> "HUD";
      };
   }

   private static String categoryIcon(Category category2) {
      return CategoryGlyphs.forCategory(category2);
   }

   private static int categoryColor(Category category2) {
      return switch (category2) {
         case COMBAT -> -12207894;
         case MISC -> -9336076;
         case RENDER -> -11414330;
         case MOVEMENT -> -12335902;
         case PLAYER -> -8945166;
         case CLIENT -> -11871834;
         case HUD -> -6916882;
      };
   }

   private static int accent() {
      if (prism()) {
         return ClickGui.INSTANCE.daylightMode.get() ? -12175778 : -6426396;
      }

      Color color = ClickGui.INSTANCE.accent.get();
      return argb(255, color.getRed(), color.getGreen(), color.getBlue());
   }

   private int theme(int darkColor, int lightColor) {
      return mix(darkColor, lightColor, smooth(this.daylightProgress));
   }

   private int themePanel() {
      return prism() ? this.theme(-14672587, -790278) : this.theme(PANEL, LIGHT_PANEL);
   }

   private int themePanelInner() {
      return prism() ? this.theme(-13949119, -1712145) : this.theme(PANEL_INNER, LIGHT_PANEL_INNER);
   }

   private int themeText() {
      return prism() ? this.theme(-593158, -14410696) : this.theme(-788488, -14866386);
   }

   private int themeTextDim() {
      return prism() ? this.theme(-3488804, -12175778) : this.theme(-6049868, -10917777);
   }

   private int themeTextFaint() {
      return prism() ? this.theme(-5726787, -10069130) : this.theme(-9931140, -7168606);
   }

   private int themeTrack() {
      return prism() ? this.theme(-12041378, -3818285) : this.theme(-12958131, -3550248);
   }

   private int themeValue() {
      return this.theme(accent(), -14866386);
   }

   private static float distance(float x1, float y1, float x2, float y2) {
      return (float)Math.hypot(x1 - x2, y1 - y2);
   }

   private static boolean inside(float pointX, float pointY, float rectX, float rectY, float rectWidth, float rectHeight) {
      return pointX >= rectX && pointX < rectX + rectWidth && pointY >= rectY && pointY < rectY + rectHeight;
   }

   private static float smooth(float progress) {
      float clamped = clamp(progress, 0.0F, 1.0F);
      return clamped * clamped * (3.0F - 2.0F * clamped);
   }

   private static float lerp(float start, float end, float t) {
      return start + (end - start) * t;
   }

   private static float clamp(float num, float min2, float max2) {
      return Math.max(min2, Math.min(max2, num));
   }

   private static int withAlpha(int color, int alpha) {
      return clamp(alpha, 0, 255) << 24 | color & 16777215;
   }

   private static int multiplyAlpha(int color, float factor) {
      return withAlpha(color, Math.round((color >>> 24 & 0xFF) * clamp(factor, 0.0F, 1.0F)));
   }

   private static int mix(int fromColor, int toColor, float progress) {
      float clamped = clamp(progress, 0.0F, 1.0F);
      int alpha = Math.round((fromColor >>> 24 & 0xFF) + ((toColor >>> 24 & 0xFF) - (fromColor >>> 24 & 0xFF)) * clamped);
      int red = Math.round((fromColor >>> 16 & 0xFF) + ((toColor >>> 16 & 0xFF) - (fromColor >>> 16 & 0xFF)) * clamped);
      int green = Math.round((fromColor >>> 8 & 0xFF) + ((toColor >>> 8 & 0xFF) - (fromColor >>> 8 & 0xFF)) * clamped);
      int blue = Math.round((fromColor & 0xFF) + ((toColor & 0xFF) - (fromColor & 0xFF)) * clamped);
      return argb(alpha, red, green, blue);
   }

   private static int argb(int alpha, int red, int green, int blue) {
      return clamp(alpha, 0, 255) << 24 | clamp(red, 0, 255) << 16 | clamp(green, 0, 255) << 8 | clamp(blue, 0, 255);
   }

   private static int clamp(int input, int lowerBound, int upperBound) {
      return Math.max(lowerBound, Math.min(upperBound, input));
   }

   private float moduleRowHeight() {
      return EvelynUiPolicy.TOUCH ? 37.0F : 25.0F;
   }

   private boolean singleColumn() {
      return EvelynUiPolicy.singleColumn(this.logicalWidth());
   }

   private boolean detailPage() {
      return this.singleColumn() && this.selectedModule != null && this.settingsRequested;
   }

   private boolean hasCompactPreview() {
      return this.singleColumn() && this.selectedModule != null && !(this.logicalHeight() < 158.0F) && !(this.logicalWidth() < 136.0F)
         ? this.selectedModule == ESP.INSTANCE || this.selectedModule == TargetHud.INSTANCE || this.selectedModule == KillEffect.INSTANCE
         : false;
   }

   private boolean inPreview() {
      return this.detailPage() && this.previewPage && this.hasCompactPreview();
   }

   private void armTouch(int area, float startX, float startY) {
      if (area == 1) {
         this.moduleScrollGoal = this.moduleScroll;
      } else {
         this.settingScrollGoal = this.settingScroll;
      }

      this.touchArea = area;
      this.touchStartX = startX;
      this.touchStartY = startY;
      this.touchStartScroll = area == 1 ? this.moduleScroll : this.settingScroll;
      this.touchMoved = false;
   }

   private boolean directSettingDrag(PopClickGuiScreen.PopLayout popLayout, float clickX, float clickY) {
      float rowY = this.currentSettingsY(popLayout) + 44.0F - this.settingScroll;

      for (Setting setting : this.visibleSettings()) {
         float settingHeight2 = settingHeight(setting);
         if (clickY >= rowY && clickY < rowY + settingHeight2) {
            return (setting instanceof IntSetting || setting instanceof DoubleSetting) && clickY >= rowY + 26.0F
               || setting instanceof ColorSetting && clickY >= rowY + 31.0F;
         }

         rowY += settingHeight2;
      }

      return false;
   }

   private static String numberLabel(Setting<?> setting) {
      return setting instanceof IntSetting intSetting ? Integer.toString(intSetting.get()) : trim(((DoubleSetting)setting).get());
   }

   private void focusNumber(Setting<?> setting) {
      this.editingNumber = setting;
      this.editingString = null;
      this.editingColor = null;
      this.editText = numberLabel(setting);
      this.editCursor = this.editText.length();
      this.selectAll = true;
   }

   private static void nudge(Setting<?> setting, int direction) {
      if (setting instanceof IntSetting intSetting) {
         setNumber(intSetting, intSetting.get().intValue() + (double)direction * intSetting.step());
      } else if (setting instanceof DoubleSetting doubleSetting) {
         setNumber(doubleSetting, doubleSetting.get() + direction * doubleSetting.step());
      }
   }

   private static void setNumber(Setting<?> setting, double targetValue) {
      if (Double.isFinite(targetValue)) {
         if (setting instanceof IntSetting intSetting) {
            intSetting.set((int)Math.round(EvelynUiPolicy.snap(targetValue, intSetting.min(), intSetting.max(), intSetting.step())));
         } else if (setting instanceof DoubleSetting doubleSetting) {
            doubleSetting.set(EvelynUiPolicy.snap(targetValue, doubleSetting.min(), doubleSetting.max(), doubleSetting.step()));
         }
      }
   }

   private static boolean prism() {
      return MenuThemes.isPrism();
   }

   private float tabWidth() {
      return Math.max(1.0F, Math.min(82.0F, (this.logicalWidth() - 12.0F) / CATEGORIES.length));
   }

   private float tabLeft() {
      return (this.logicalWidth() - this.tabWidth() * CATEGORIES.length) * 0.5F;
   }

   private float tabTop() {
      float tabsRight = this.tabLeft() + this.tabWidth() * CATEGORIES.length;
      return tabsRight + 6.0F <= this.logical(this.searchBox.getX())
         ? (this.logicalHeight() < 220.0F ? 4.0F : 8.0F) : this.searchBottom();
   }

   private float searchBottom() {
      return this.logical(this.searchBox.getY() + this.searchBox.getHeight() + 6.0F);
   }

   private float tabHeight() {
      return EvelynUiPolicy.TOUCH ? 27.0F : 21.0F;
   }

   private boolean day() {
      return this.daylightProgress > 0.5F;
   }

   private void drawPrismTabs(Canvas canvas) {
      float tabWidth2 = this.tabWidth();
      float tabLeft2 = this.tabLeft();
      float tabTop2 = this.tabTop();
      float tabHeight2 = this.tabHeight();
      PrismStyle.panelGlass(canvas, tabLeft2 - 1.0F, tabTop2 - 1.0F, tabWidth2 * CATEGORIES.length + 2.0F, tabHeight2 + 2.0F, 5.0F, -1.0F, -1.0F, 0.95F, this.day());
      PrismStyle.panelGlass(
         canvas, tabLeft2 + this.tabPosition * tabWidth2 + 1.0F, tabTop2 + 1.0F, tabWidth2 - 2.0F, tabHeight2 - 2.0F, 4.0F, this.pointerX, this.pointerY, 1.0F, this.day()
      );

      for (int index = 0; index < CATEGORIES.length; index++) {
         Category category2 = CATEGORIES[index];
         PrismStyle.tab(
            canvas, tabLeft2 + index * tabWidth2 + 1.0F, tabTop2 + 1.0F, tabWidth2 - 2.0F, tabHeight2 - 2.0F, prismLabel(category2), false, this.pointerX, this.pointerY, this.day()
         );
      }

      float indicatorX = tabLeft2 + this.tabPosition * tabWidth2 + 6.0F;
      SkijaUi.rounded(canvas, indicatorX, tabTop2 + tabHeight2 - 2.0F, Math.max(1.0F, tabWidth2 - 12.0F), 1.4F, 0.7F, this.day() ? -12175778 : -6426396);
   }

   private static String prismLabel(Category category2) {
      if (category2 == Category.COMBAT) {
         return "战斗";
      } else if (category2 == Category.MISC) {
         return "杂项";
      } else if (category2 == Category.RENDER) {
         return "渲染";
      } else if (category2 == Category.MOVEMENT) {
         return "移动";
      } else if (category2 == Category.PLAYER) {
         return "玩家";
      } else {
         return category2 == Category.CLIENT ? "客户端" : "HUD";
      }
   }

   private void selectPrismCategory(Category category2) {
      boolean isFirstSelection = this.selectedCategory == null;
      boolean categoryChanged = this.selectedCategory != category2;
      int categoryIndex = 0;

      while (categoryIndex < CATEGORIES.length - 1 && CATEGORIES[categoryIndex] != category2) {
         categoryIndex++;
      }

      if (isFirstSelection) {
         this.tabPosition = categoryIndex;
      }

      this.categoryShift = !isFirstSelection && categoryChanged ? Math.copySign(5.0F, categoryIndex - this.tabGoal) : 0.0F;
      this.tabGoal = categoryIndex;
      if (!isFirstSelection && !this.singleColumn() && this.selectedModule != null && this.settingsProgress > 0.01F) {
         PopClickGuiScreen.PopLayout popLayout = this.layout(this.logicalWidth(), this.logicalHeight());
         this.departingX = this.currentSettingsX(popLayout);
         this.departingY = this.currentSettingsY(popLayout);
         this.departingWidth = popLayout.panelWidth();
         this.departingHeight = this.currentSettingsHeight(popLayout);
         this.departingPreview = this.selectedModule == ESP.INSTANCE || this.selectedModule == TargetHud.INSTANCE || this.selectedModule == KillEffect.INSTANCE;
      }

      this.selectedCategory = category2;
      this.categoryRequested = true;
      this.categoryProgress = 1.0F;
      this.selectedModule = null;
      this.settingsRequested = false;
      this.settingScroll = this.settingScrollGoal = 0.0F;
      this.moduleScroll = this.moduleScrollGoal = 0.0F;
      this.previewPage = false;
   }

   private PopClickGuiScreen.PopLayout prismLayout(float screenWidth, float screenHeight) {
      float contentTop = Math.max(this.searchBottom(), this.tabTop() + this.tabHeight() + 6.0F);
      float availableHeight = Math.max(1.0F, screenHeight - contentTop - 6.0F);
      if (this.singleColumn()) {
         float compactPanelWidth = Math.max(1.0F, Math.min(370.0F, screenWidth - 12.0F));
         float compactPanelHeight = Math.min(430.0F, availableHeight);
         float panelX = (screenWidth - compactPanelWidth) * 0.5F;
         boolean previewVisible = this.previewPage && this.settingsRequested && this.selectedModule != null && compactPanelHeight >= 120.0F && compactPanelWidth >= 124.0F;
         return new PopClickGuiScreen.PopLayout(
            screenWidth,
            screenHeight,
            compactPanelWidth,
            compactPanelHeight,
            compactPanelHeight,
            panelX,
            panelX,
            contentTop,
            panelX,
            contentTop,
            panelX + 4.0F,
            contentTop + 44.0F + 2.0F,
            previewVisible ? compactPanelWidth - 8.0F : 0.0F,
            previewVisible ? compactPanelHeight - 44.0F - 6.0F : 0.0F
         );
      }

      float panelGap = 10.0F;
      float listPanelWidth = Math.max(1.0F, Math.min(260.0F, (screenWidth - 28.0F - panelGap) * 0.47F));
      float listPanelHeight = Math.min(400.0F, availableHeight);
      float panelY = contentTop + (availableHeight - listPanelHeight) * 0.34F;
      float previewSpace = screenWidth - 24.0F - listPanelWidth * 2.0F - 2.0F * panelGap;
      boolean previewSupported = this.selectedModule == ESP.INSTANCE
         || this.selectedModule == TargetHud.INSTANCE
         || this.selectedModule == KillEffect.INSTANCE
         || this.departingPreview && !this.settingsRequested && this.settingsProgress > 0.01F;
      float basePanelWidth = listPanelWidth;
      if (previewSupported && screenWidth >= 520.0F) {
         float narrowPanelWidth = Math.min(listPanelWidth, (screenWidth - 36.0F - 2.0F * panelGap) / 2.72F);
         listPanelWidth = this.departingPreview && !this.settingsRequested ? lerp(basePanelWidth, narrowPanelWidth, smooth(this.settingsProgress)) : narrowPanelWidth;
         previewSpace = screenWidth - 24.0F - listPanelWidth * 2.0F - 2.0F * panelGap;
      }

      float previewWidth = previewSupported && previewSpace >= 95.0F ? Math.min(170.0F, previewSpace) : 0.0F;
      if (this.departingPreview && !this.settingsRequested) {
         previewWidth *= smooth(this.settingsProgress);
      }

      float totalWidth = listPanelWidth * 2.0F + panelGap + (previewWidth > 0.0F ? previewWidth + panelGap : 0.0F);
      float expandedListX = (screenWidth - totalWidth) * 0.5F;
      float closedListX = (screenWidth - listPanelWidth) * 0.5F;
      return new PopClickGuiScreen.PopLayout(
         screenWidth,
         screenHeight,
         listPanelWidth,
         listPanelHeight,
         listPanelHeight,
         closedListX,
         lerp(closedListX, expandedListX, smooth(this.settingsProgress)),
         panelY,
         expandedListX + listPanelWidth + panelGap,
         panelY,
         expandedListX + 2.0F * (listPanelWidth + panelGap),
         panelY,
         previewWidth,
         previewWidth > 0.0F ? Math.min(listPanelHeight, 224.0F) : 0.0F
      );
   }

   private float scrollFrame(float current, float target) {
      float animated = this.animate(current, target, 21.0F);
      return Math.abs(animated - target) < 0.09F ? target : animated;
   }

   private void drawPopFrame(Canvas canvas) {
      this.updateAnimations();
      if (!this.completeCloseWhenReady()) {
         float logicalWidth2 = this.logicalWidth();
         float logicalHeight2 = this.logicalHeight();
         canvas.save();
         canvas.scale(this.activeScale, this.activeScale);
         if (prism()) {
            PrismStyle.backdrop(canvas, logicalWidth2, logicalHeight2, this.pointerX, this.pointerY, true, this.day());
         } else {
            SkijaUi.fill(canvas, 0.0F, 0.0F, logicalWidth2 + 1.0F, logicalHeight2 + 1.0F, multiplyAlpha(BACKDROP, smooth(this.introProgress)));
         }

         canvas.save();
         if (this.closing) {
            float lerp2 = lerp(0.16F, 1.0F, smooth(this.introProgress));
            canvas.translate(logicalWidth2 * 0.5F, logicalHeight2 * 0.5F);
            canvas.scale(lerp2, lerp2);
            canvas.translate(-logicalWidth2 * 0.5F, -logicalHeight2 * 0.5F);
         }

         if (prism()) {
            this.drawPrismTabs(canvas);
         } else {
            this.renderRing(canvas, logicalWidth2, logicalHeight2);
         }

         if (this.selectedCategory != null) {
            PopClickGuiScreen.PopLayout popLayout = this.layout(logicalWidth2, logicalHeight2);
            if (prism() && !this.settingsRequested && !this.singleColumn() && this.departingWidth > 0.0F && this.settingsProgress > 0.01F) {
               float smooth2 = smooth(this.settingsProgress);
               PrismStyle.panelGlass(
                  canvas,
                  this.departingX + (1.0F - smooth2) * 8.0F,
                  this.departingY,
                  this.departingWidth,
                  this.departingHeight,
                  9.0F,
                  -1.0F,
                  -1.0F,
                  smooth2,
                  this.day()
               );
            }

            if (!this.detailPage()) {
               this.renderModulePanel(canvas, popLayout);
            }

            if (this.settingsProgress > 0.01F && this.selectedModule != null && (!this.singleColumn() || this.settingsRequested)) {
               this.renderSettingsPanel(canvas, popLayout);
               this.renderEspPreview(canvas, popLayout);
            }
         }

         canvas.restore();
         if (!prism() && watermarkLogoTransferActive() && (this.closing || this.selectedCategory == null)) {
            this.drawPopLogo(canvas, logicalWidth2 * 0.5F, logicalHeight2 * 0.5F, smooth(this.introProgress));
         }

         canvas.restore();
      }
   }

   private List<Module> categoryModules() {
      if (this.searchResults != null) {
         return this.searchResults;
      }
      if (!this.readingFrame) {
         return ModuleManager.INSTANCE.menuModulesIn(this.selectedCategory);
      }

      if (this.frameModules == null || this.frameCategory != this.selectedCategory) {
         this.frameCategory = this.selectedCategory;
         this.frameModules = ModuleManager.INSTANCE.menuModulesIn(this.selectedCategory);
      }

      return this.frameModules;
   }

   private List<Setting<?>> collectSettings() {
      if (this.selectedModule == null) {
         return List.of();
      }

      if (prism() && this.selectedModule == ClickGui.INSTANCE) {
         ClickGui clickGui = ClickGui.INSTANCE;
         ArrayList list = new ArrayList();

         for (Setting setting : this.selectedModule.settings()) {
            if (setting != clickGui.mode && setting != clickGui.accent && (setting == clickGui.daylightMode || setting == clickGui.popBackgroundBlur || setting.visible())) {
               list.add(setting);
            }
         }

         return list;
      } else {
         return this.selectedModule.settings().stream().filter(Setting::visible).toList();
      }
   }

   private record Bubble(float x, float y) {
   }

   private record EspPreviewHit(PopClickGuiScreen.EspPreviewPart part, float x, float y, float width, float height) {
   }

   private enum EspPreviewPart {
      PLAYER,
      HEALTH,
      ARMOR,
      EQUIPMENT,
      EFFECTS;
   }

   private record PopLayout(
      float screenWidth,
      float screenHeight,
      float panelWidth,
      float listHeight,
      float settingsHeight,
      float closedListX,
      float listX,
      float listY,
      float settingsX,
      float settingsY,
      float previewX,
      float previewY,
      float previewWidth,
      float previewHeight
   ) {
   }
}

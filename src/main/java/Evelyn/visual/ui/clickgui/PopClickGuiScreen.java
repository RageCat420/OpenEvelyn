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

   public void extractBackground(GuiGraphicsExtractor graphics, int var2, int var3, float var4) {
      int var5 = ClickGui.INSTANCE.popBackgroundBlur.get();
      if (var5 > 0) {
         this.applyMenuBlur(var5);
         graphics.blurBeforeThisStratum();
      } else {
         this.restoreMenuBlur();
      }

      graphics.fill(0, 0, this.width, this.height, 637601805);
   }

   public void extractRenderState(GuiGraphicsExtractor graphics, int var2, int var3, float var4) {
      this.pointerX = this.logical(var2);
      this.pointerY = this.logical(var3);
      if (SkijaRenderer.hasFailed()) {
         graphics.fill(0, 0, this.width, this.height, -653783791);
         graphics.text(this.font, "Skija renderer failed - check latest.log", 8, 8, this.themeText(), false);
         if (!this.closing) {
            this.searchBox.extractRenderState(graphics, var2, var3, var4);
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
      long var1 = System.nanoTime();
      this.delta = Math.min(0.05F, Math.max(0.0F, (float)(var1 - this.lastFrame) / 1.0E9F));
      this.lastFrame = var1;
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
            boolean var8 = this.selectedCategory == null && distance(this.pointerX, this.pointerY, bubble2.x(), bubble2.y()) <= 31.0F;
            this.bubbleHover.put(category2, this.animate(this.bubbleHover.getOrDefault(category2, 0.0F), var8 ? 1.0F : 0.0F, 12.0F));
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

   private void renderRing(Canvas canvas, float var2, float var3) {
      float var4 = var2 * 0.5F;
      float var5 = var3 * 0.5F;
      float var6 = ringRadius(var2, var3);
      float var7 = smooth(this.introProgress);
      float var8 = smooth(this.categoryProgress);
      RING_PAINT.setStrokeWidth(1.0F)
         .setColor(withAlpha(accent(), Math.round(70.0F * var7 * (1.0F - var8))));
      canvas.drawCircle(var4, var5, var6 * var7, RING_PAINT);

      for (Category category2 : CATEGORIES) {
         PopClickGuiScreen.Bubble bubble2 = this.bubble(category2, var2, var3);
         boolean var14 = category2 == this.selectedCategory;
         float var15 = var14 ? 1.0F : 1.0F - var8;
         if (!(var15 <= 0.01F)) {
            float var16 = this.bubbleHover.getOrDefault(category2, 0.0F);
            float var17 = 27.0F + var16 * 4.0F;
            float var18 = lerp(var4, bubble2.x(), var7);
            float var19 = lerp(var5, bubble2.y(), var7);
            if (var14) {
               PopClickGuiScreen.PopLayout popLayout = this.layout(var2, var3);
               var18 = lerp(var18, popLayout.listX() + popLayout.panelWidth() * 0.5F, var8);
               var19 = lerp(var19, popLayout.listY() + 22.0F, var8);
               var17 = lerp(var17, 15.0F, var8);
            }

            int var22 = categoryColor(category2);
            SkijaUi.rounded(
               canvas,
               var18 - var17 - 1.0F,
               var19 - var17 - 1.0F,
               var17 * 2.0F + 2.0F,
               var17 * 2.0F + 2.0F,
               var17 + 1.0F,
               withAlpha(var22, Math.round(120.0F * var15))
            );
            SkijaUi.rounded(
               canvas,
               var18 - var17,
               var19 - var17,
               var17 * 2.0F,
               var17 * 2.0F,
               var17,
               withAlpha(this.theme(-15656674, -525830), Math.round(238.0F * var15))
            );
            float var21 = var15 * (var14 ? 1.0F - smooth(var8) : 1.0F);
            drawCenteredIcon(
               canvas,
               categoryIcon(category2),
               var18,
               var19 - 6.0F,
               withAlpha(var22, Math.round(255.0F * var21)),
               14.0F
            );
            if (!var14 || var8 < 0.35F) {
               drawCenteredText(
                  canvas,
                  categoryTitle(category2),
                  var18,
                  var19 + 8.0F,
                  withAlpha(this.themeText(), Math.round(220.0F * var21)),
                  6.5F,
                  true
               );
            }
         }
      }

      if (this.selectedCategory == null && !watermarkLogoTransferActive()) {
         this.drawPopLogo(canvas, var4, var5, var7);
      }
   }

   private static boolean watermarkLogoTransferActive() {
      return WatermarkHUD.INSTANCE.isEnabled() && WatermarkHUD.INSTANCE.logo.get();
   }

   private void drawPopLogo(Canvas canvas, float var2, float var3, float var4) {
      boolean var5 = watermarkLogoTransferActive();
      if (var5 || !(var4 <= 0.001F)) {
         float var6 = smooth(var4);
         float var7 = var2;
         float var8 = var3;
         float var9 = 38.0F * lerp(0.78F, 1.0F, var6);
         int var10 = Math.round(255.0F * var4);
         if (var5) {
            float var11 = WatermarkHUD.INSTANCE.scale.get().floatValue();
            float var12 = 11.0F * var11 * 1.28F / this.activeScale;
            float var13 = (
                  WatermarkHUD.INSTANCE.hudX(this.width)
                     + 5.0F * var11
                     + var12 * this.activeScale * 0.5F
               )
               / this.activeScale;
            float var14 = (
                  WatermarkHUD.INSTANCE.hudY(this.height)
                     + 2.0F * var11
                     + var12 * this.activeScale * 0.5F
               )
               / this.activeScale;
            var7 = lerp(var13, var2, var6);
            var8 = lerp(var14, var3, var6);
            var9 = lerp(var12, 38.0F, var6);
            var10 = 255;
         }

         Rect rect = Rect.makeXYWH(var7 - var9 * 0.5F, var8 - var9 * 0.5F, var9, var9);
         float var19 = var7;
         float var20 = var8;
         float var21 = var9;
         int var15 = var10;
         Runnable action = () -> drawLogoE(canvas, var19, var20, var21, var15);
         float var17 = var5 ? var6 : var4;
         if (var17 > 0.01F) {
            SkijaUi.glowLayer(
               canvas,
               rect.getLeft(),
               rect.getTop(),
               rect.getWidth(),
               rect.getHeight(),
               8.0F * var17,
               Math.max(1, Math.round(6.0F * var17)),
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

   private static void drawLogoE(Canvas canvas, float var1, float var2, float var3, int var4) {
      int var5 = canvas.save();

      try {
         canvas.translate(var1 - var3 * 0.5F, var2 - var3 * 0.5F);
         canvas.scale(var3 / 256.0F, var3 / 256.0F);
         int var6 = canvas.save();

         try {
            canvas.clipPath(LOGO_CYAN_REGION, ClipMode.DIFFERENCE, true);
            SkijaUi.fillPath(canvas, LOGO_E, withAlpha(-724770, var4));
         } finally {
            canvas.restoreToCount(var6);
         }

         canvas.clipPath(LOGO_CYAN_REGION, true);
         SkijaUi.fillPath(canvas, LOGO_E, withAlpha(-10299440, var4));
      } finally {
         canvas.restoreToCount(var5);
      }
   }

   private void renderModulePanel(Canvas canvas, PopClickGuiScreen.PopLayout popLayout) {
      float var3 = smooth(this.categoryProgress);
      PopClickGuiScreen.Bubble bubble2 = this.bubble(this.selectedCategory, popLayout.screenWidth(), popLayout.screenHeight());
      float var5 = bubble2.x() - 27.0F;
      float var6 = bubble2.y() - 27.0F;
      float var7 = 54.0F;
      float var8 = lerp(var5, popLayout.listX(), var3);
      float var9 = lerp(var6, popLayout.listY(), var3);
      float var10 = lerp(var7, popLayout.panelWidth(), var3);
      float var11 = lerp(var7, popLayout.listHeight(), var3);
      float var12 = lerp(27.0F, 9.0F, var3);
      int var13 = categoryColor(this.selectedCategory);
      if (prism()) {
         PrismStyle.panelGlass(canvas, var8, var9, var10, var11, var12, this.pointerX, this.pointerY, var3, this.day());
      } else {
         SkijaUi.rounded(canvas, var8 - 1.0F, var9 - 1.0F, var10 + 2.0F, var11 + 2.0F, var12 + 1.0F, withAlpha(var13, Math.round(150.0F * var3)));
         SkijaUi.rounded(canvas, var8, var9, var10, var11, var12, withAlpha(this.themePanel(), Math.round(255.0F * var3)));
      }

      if (!(var3 < 0.36F)) {
         float var14 = smooth((var3 - 0.36F) / 0.64F);
         this.renderPanelHeader(canvas, var8, var9, var10, this.selectedCategory,
            this.searchResults == null ? categoryTitle(this.selectedCategory) : "Search results", var14, true);
         float var15 = var9 + 44.0F;
         float var16 = var11 - 44.0F;
         canvas.save();
         canvas.clipRect(Rect.makeXYWH(var8, var15, var10, var16));
         float var17 = this.moduleRowHeight();
         float var18 = prism() ? this.categoryShift : 0.0F;
         List<Module> list = this.categoryModules();
         if (this.searchResults != null && list.isEmpty()) {
            drawCenteredText(canvas, "No modules found", var8 + var10 / 2.0F, var15 + 12.0F, this.themeText(), 9.0F, false);
         }
         int var20 = Math.max(0, (int)Math.floor(this.moduleScroll / var17));
         int count = Math.min(list.size(), (int)Math.ceil((this.moduleScroll + var16) / var17));

         for (int index = var20; index < count; index++) {
            float var23 = var15 + index * var17 - this.moduleScroll;
            this.renderModuleRow(canvas, list.get(index), var8 + var18, var23, var10, var14);
         }

         canvas.restore();
         this.renderScrollbar(canvas, var8, var15, var10, var16, list.size() * this.moduleRowHeight(), this.moduleScroll, var13);
      }
   }

   private void renderPanelHeader(Canvas canvas, float var2, float var3, float var4, Category category2, String text2, float var7, boolean var8) {
      int var9 = categoryColor(category2);
      if (prism()) {
         boolean var10 = !var8;
         PrismStyle.panelGlass(canvas, var2 + 8.0F, var3 + 8.0F, 28.0F, 28.0F, 6.0F, this.pointerX, this.pointerY, var7, this.day());
         if (var10) {
            this.renderModuleKeybindBadge(canvas, var2 + 22.0F, var3 + 22.0F, var7);
         } else {
            drawCenteredIcon(canvas, categoryIcon(category2), var2 + 22.0F, var3 + 22.0F, withAlpha(this.themeValue(), Math.round(255.0F * var7)), 11.0F);
         }

         float var11 = var10 && this.singleColumn() ? (this.hasCompactPreview() ? 143 : 91) : 51.0F;
         SkijaUi.text(canvas, var10 ? "参数设置" : "模块列表", var2 + 43.0F, var3 + 5.0F, 10.0F, withAlpha(this.themeTextDim(), Math.round(235.0F * var7)), 6.0F);
         SkijaUi.boldText(
            canvas,
            fit(var10 ? text2 : prismLabel(category2), Math.max(0.0F, var4 - var11), 9.0F, true),
            var2 + 43.0F,
            var3 + 15.0F,
            21.0F,
            withAlpha(this.themeText(), Math.round(255.0F * var7)),
            9.0F
         );
         SkijaUi.fill(canvas, var2 + 8.0F, var3 + 44.0F - 1.0F, Math.max(0.0F, var4 - 16.0F), 0.65F, withAlpha(this.themeValue(), Math.round(91.0F * var7)));
      } else {
         SkijaUi.rounded(canvas, var2 + 8.0F, var3 + 8.0F, 28.0F, 28.0F, 14.0F, withAlpha(var9, Math.round(205.0F * var7)));
         if (var8) {
            drawCenteredIcon(canvas, categoryIcon(category2), var2 + 22.0F, var3 + 22.0F, withAlpha(this.themeText(), Math.round(255.0F * var7)), 11.0F);
         } else {
            this.renderModuleKeybindBadge(canvas, var2 + 22.0F, var3 + 22.0F, var7);
         }

         SkijaUi.boldText(
            canvas,
            fit(text2, Math.max(0.0F, var4 - (!var8 && this.singleColumn() ? (this.hasCompactPreview() ? 151.0F : 99.0F) : 58.0F)), 8.6F, true),
            var2 + 44.0F,
            var3,
            44.0F,
            withAlpha(this.themeText(), Math.round(255.0F * var7)),
            8.6F
         );
         SkijaUi.fill(canvas, var2 + 12.0F, var3 + 44.0F - 1.0F, Math.max(0.0F, var4 - 24.0F), 1.0F, withAlpha(var9, Math.round(105.0F * var7)));
      }
   }

   private void renderModuleRow(Canvas canvas, Module module, float var3, float var4, float var5, float var6) {
      float var7 = this.moduleRowHeight();
      boolean unavailable = OfflineModuleCatalog.isEntry(module);
      boolean var8 = this.settingsRequested && module == this.selectedModule;
      boolean var9 = !unavailable && !EvelynUiPolicy.TOUCH && inside(this.pointerX, this.pointerY, var3 + 5.0F, var4 + 1.0F, var5 - 10.0F, var7 - 2.0F);
      int var10 = Math.round(var6 * 255.0F);
      if (prism()) {
         PrismStyle.markRow(canvas, var3, var4, var5, var7, var8, var9, var6, this.day());
      } else if (var8 || var9) {
         SkijaUi.rounded(
            canvas,
            var3 + 6.0F,
            var4 + 1.0F,
            var5 - 12.0F,
            var7 - 2.0F,
            5.0F,
            var8 ? withAlpha(accent(), Math.round(42.0F * var6)) : withAlpha(this.themeTrack(), Math.round(100.0F * var6))
         );
      }

      if (var8 && !prism()) {
         SkijaUi.rounded(canvas, var3 + 6.0F, var4 + 5.0F, 2.0F, var7 - 10.0F, 1.0F, withAlpha(accent(), var10));
      }

      int textColor = withAlpha(unavailable ? this.themeTextDim() : this.themeText(), var10);
      SkijaUi.text(canvas, fit(module.displayName(), var5 - 75.0F, 7.6F, false), var3 + 13.0F, var4, var7, textColor, 7.6F);
      float var11 = var3 + var5 - 12.0F;
      float var12 = var4 + var7 * 0.5F;
      if (unavailable) {
         drawRight(canvas, OfflineModuleCatalog.statusLabel(), var11, var4, var7, textColor, 6.8F);
      } else if (!module.isToggleable()) {
         drawRight(canvas, "OPEN", var11, var4, var7, withAlpha(this.themeTextDim(), var10), 6.8F);
      } else {
         boolean var13 = module.isEnabled();
         float var14 = this.moduleEnabled.getOrDefault(module, var13 ? 1.0F : 0.0F);
         if (prism()) {
            float var15 = this.animate(var14, var13 ? 1.0F : 0.0F, 14.0F);
            if (Math.abs(var15 - (var13 ? 1 : 0)) < 0.003F) {
               var15 = var13 ? 1.0F : 0.0F;
            }

            if (var15 != var14 || !this.moduleEnabled.containsKey(module)) {
               this.moduleEnabled.put(module, var15);
            }

            var14 = var15;
         }

         float var16 = var11 - 30.0F;
         SkijaUi.rounded(canvas, var16, var12 - 6.0F, 30.0F, 12.0F, 6.0F, withAlpha(mix(this.themeTrack(), accent(), var14), var10));
         SkijaUi.rounded(canvas, var16 + 2.0F + var14 * 18.0F, var12 - 4.0F, 8.0F, 8.0F, 4.0F, withAlpha(this.themeText(), var10));
         drawCenteredText(canvas, var13 ? "I" : "O", var16 + (var13 ? 8 : 22), var12, withAlpha(this.themeText(), var10), 6.0F, true);
      }
   }

   private void renderSettingsPanel(Canvas canvas, PopClickGuiScreen.PopLayout popLayout) {
      float var3 = smooth(this.settingsProgress);
      float var4 = this.currentSettingsX(popLayout);
      float var5 = this.currentSettingsY(popLayout);
      float var6 = this.currentSettingsHeight(popLayout);
      int var7 = categoryColor(this.selectedCategory);
      if (prism()) {
         PrismStyle.panelGlass(canvas, var4, var5, popLayout.panelWidth(), var6, 8.0F, this.pointerX, this.pointerY, var3, this.day());
      } else {
         SkijaUi.rounded(canvas, var4 - 1.0F, var5 - 1.0F, popLayout.panelWidth() + 2.0F, var6 + 2.0F, 10.0F, withAlpha(var7, Math.round(145.0F * var3)));
         SkijaUi.rounded(canvas, var4, var5, popLayout.panelWidth(), var6, 9.0F, withAlpha(this.themePanel(), Math.round(255.0F * var3)));
      }

      if (!(var3 < 0.18F)) {
         float var8 = smooth((var3 - 0.18F) / 0.82F);
         this.renderPanelHeader(canvas, var4, var5, popLayout.panelWidth(), this.selectedCategory, this.selectedModule.displayName(), var8, false);
         if (this.singleColumn()) {
            float var9 = var4 + popLayout.panelWidth() - 8.0F;
            SkijaUi.rounded(canvas, var9 - 38.0F, var5 + 8.0F, 38.0F, 28.0F, 5.0F, withAlpha(this.themeTrack(), Math.round(230.0F * var8)));
            drawCenteredText(canvas, "< List", var9 - 19.0F, var5 + 22.0F, withAlpha(this.themeText(), Math.round(255.0F * var8)), 6.8F, true);
            if (this.hasCompactPreview()) {
               SkijaUi.rounded(canvas, var9 - 92.0F, var5 + 8.0F, 49.0F, 28.0F, 5.0F, withAlpha(this.themeTrack(), Math.round(230.0F * var8)));
               drawCenteredText(
                  canvas,
                  this.inPreview() ? "Settings" : "Preview",
                  var9 - 67.0F,
                  var5 + 22.0F,
                  withAlpha(this.themeText(), Math.round(255.0F * var8)),
                  6.8F,
                  true
               );
            }
         }

         if (!this.inPreview()) {
            float var18 = var5 + 44.0F;
            float var10 = var6 - 44.0F;
            canvas.save();
            canvas.clipRect(Rect.makeXYWH(var4, var18, popLayout.panelWidth(), var10));
            float var11 = var18 - this.settingScroll;
            float var12 = var18 + var10;
            List list = this.visibleSettings();
            int var14 = 0;
            if (this.readingFrame) {
               int count = list.size();

               while (var14 < count) {
                  int var16 = var14 + count >>> 1;
                  if (this.frameOffsets[var16 + 1] <= this.settingScroll) {
                     var14 = var16 + 1;
                  } else {
                     count = var16;
                  }
               }

               var11 += this.frameOffsets[var14];
            }

            for (int index = var14; index < list.size() && var11 < var12; index++) {
               Setting setting = (Setting)list.get(index);
               float var17 = this.readingFrame ? this.frameOffsets[index + 1] - this.frameOffsets[index] : settingHeight(setting);
               if (var11 + var17 > var18) {
                  this.renderSetting(canvas, setting, var4, var11, popLayout.panelWidth(), var8);
               }

               var11 += var17;
            }

            canvas.restore();
            this.renderScrollbar(canvas, var4, var18, popLayout.panelWidth(), var10, this.settingsContentHeight(), this.settingScroll, var7);
         }
      }
   }

   private void renderEspPreview(Canvas canvas, PopClickGuiScreen.PopLayout popLayout) {
      this.espPreviewHits.clear();
      this.espViewportWidth = this.espViewportHeight = 0.0F;
      boolean var3 = this.selectedModule == ESP.INSTANCE;
      boolean var4 = this.selectedModule == TargetHud.INSTANCE;
      if (var3 || var4 || this.selectedModule == KillEffect.INSTANCE) {
         if (!(popLayout.previewWidth() < 80.0F)) {
            float var5 = smooth(this.settingsProgress);
            if (!(var5 <= 0.01F)) {
               float var6 = lerp(this.currentSettingsX(popLayout) + popLayout.panelWidth() - popLayout.previewWidth(), popLayout.previewX(), var5);
               float var7 = popLayout.previewY();
               float var8 = popLayout.previewWidth();
               float var9 = popLayout.previewHeight();
               int var10 = categoryColor(Category.RENDER);
               SkijaUi.rounded(canvas, var6 - 1.0F, var7 - 1.0F, var8 + 2.0F, var9 + 2.0F, 10.0F, withAlpha(var10, Math.round(145.0F * var5)));
               SkijaUi.rounded(canvas, var6, var7, var8, var9, 9.0F, withAlpha(this.themePanel(), Math.round(255.0F * var5)));
               float var11 = smooth((var5 - 0.16F) / 0.84F);
               String text = var3 ? "ESP PREVIEW" : (var4 ? "TARGET HUD PREVIEW" : "KILL EFFECT PREVIEW");
               SkijaUi.boldText(canvas, text, var6 + 12.0F, var7, 36.0F, withAlpha(this.themeText(), Math.round(240.0F * var11)), 7.4F);
               SkijaUi.fill(canvas, var6 + 12.0F, var7 + 35.0F, var8 - 24.0F, 1.0F, withAlpha(var10, Math.round(95.0F * var11)));
               float var13 = var6 + 10.0F;
               float var14 = var7 + 45.0F;
               float var15 = var8 - 20.0F;
               float var16 = var9 - 55.0F;
               this.espViewportX = var13;
               this.espViewportY = var14;
               this.espViewportWidth = var15;
               this.espViewportHeight = var16;
               SkijaUi.rounded(canvas, var13, var14, var15, var16, 6.0F, withAlpha(this.themePanelInner(), Math.round(215.0F * var11)));
               canvas.save();
               canvas.clipRect(Rect.makeXYWH(var13, var14, var15, var16));
               if (var3) {
                  this.drawEspPlayer(canvas, var13, var14, var15, var16, var11);
                  this.drawPreviewChest(canvas, var13, var14, var15, var16, var11);
                  this.drawEspPreviewHover(canvas, var11);
               } else if (var4) {
                  int var17 = canvas.saveLayerAlpha(null, Math.round(255.0F * var11));
                  TargetHud.INSTANCE.renderPreview(canvas, var13, var14, var15, var16);
                  canvas.restoreToCount(var17);
               } else {
                  int var18 = canvas.saveLayerAlpha(null, Math.round(255.0F * var11));
                  KillEffect.INSTANCE.renderPreview(canvas, var13, var14, var15, var16);
                  canvas.restoreToCount(var18);
               }

               canvas.restore();
            }
         }
      }
   }

   private void drawEspPlayer(Canvas canvas, float var2, float var3, float var4, float var5, float var6) {
      float var7 = Math.max(
         1.0F,
         Math.min(
            (var4 - 42.0F) / 16.0F,
            (var5 - 34.0F) / 32.0F
         )
      );
      float var8 = 16.0F * var7;
      float var9 = 32.0F * var7;
      float var10 = var2 + (var4 - var8) * 0.5F;
      float var11 = var3 + (var5 - var9) * 0.5F;
      float var12 = Math.max(3.0F, var7 * 0.8F);
      boolean var13 = false;
      if (this.minecraft.player != null && this.minecraft.player.getSkin() != null && this.minecraft.player.getSkin().body() != null) {
         Identifier id = this.minecraft.player.getSkin().body().texturePath();

         try (SkijaRenderer.BorrowedImage borrowedImage = SkijaRenderer.borrowTexture(id)) {
            if (borrowedImage != null) {
               drawSkinFigure(canvas, borrowedImage.image(), var10, var11, var7, var6);
               var13 = true;
            }
         } catch (Throwable error) {
         }
      }

      if (!var13) {
         this.drawFallbackFigure(canvas, var10, var11, var7, var6);
      }

      if (ESP.INSTANCE.players.get()) {
         int var24 = multiplyAlpha(ESP.INSTANCE.playerColor.argb(), var6);
         float var25 = var10 - var12;
         float var16 = var11 - var12;
         float var17 = var8 + var12 * 2.0F;
         float var18 = var9 + var12 * 2.0F;
         switch ((ESP.PlayerMode)ESP.INSTANCE.playerMode.get()) {
            case CSGO:
               this.drawPreviewCsgo(canvas, var25, var16, var17, var18, var24, var6);
               break;
            case Outline:
               drawPreviewPlayerOutline(canvas, var10, var11, var7, var24);
               break;
            case Box2D:
               float var19 = var25 + ESP.INSTANCE.playerOffsetX.get().floatValue();
               float var20 = var16 + ESP.INSTANCE.playerOffsetY.get().floatValue();
               drawPreviewBox(canvas, var19, var20, var17, var18, var24);
               this.addEspPreviewHit(
                  PopClickGuiScreen.EspPreviewPart.PLAYER,
                  var19 - 2.0F,
                  var20 - 2.0F,
                  var17 + 4.0F,
                  var18 + 4.0F
               );
               break;
            case Box3D:
               drawPreview3DBox(canvas, var25, var16, var17, var18, var24);
               break;
            case Cylinder:
               drawPreviewCylinder(canvas, var25, var16, var17, var18, var24);
         }

         this.drawPreviewEquipment(canvas, var25, var16, var17, var6);
         this.drawPreviewEffects(canvas, var25, var16, var17, var6);
      }
   }

   private void drawPreviewEquipment(Canvas canvas, float var2, float var3, float var4, float var5) {
      if (ESP.INSTANCE.showEquipment.get()) {
         int var6 = ESP.INSTANCE.showHands.get() ? 6 : 4;
         float var7 = 8.0F;
         float var8 = 1.5F;
         float var9 = var6 * var7 + (var6 - 1) * var8;
         float var10 = var2
            + var4 * 0.5F
            - var9 * 0.5F
            + ESP.INSTANCE.equipmentOffsetX.get().floatValue();
         float var11 = var3 - var7 - 4.0F + ESP.INSTANCE.equipmentOffsetY.get().floatValue();
         int[] array = new int[]{-3549731, -7419941, -9401435, -10127989, -6520861, -2629145};

         for (int index = 0; index < var6; index++) {
            float var14 = var10 + index * (var7 + var8);
            SkijaUi.rounded(canvas, var14, var11, var7, var7, 1.5F, multiplyAlpha(-1340991459, var5));
            float var15 = index != 0 && index != var6 - 1 ? 1.7F : 2.2F;
            SkijaUi.rounded(
               canvas,
               var14 + var15,
               var11 + var15,
               var7 - var15 * 2.0F,
               var7 - var15 * 2.0F,
               0.8F,
               multiplyAlpha(array[index], var5)
            );
         }

         this.addEspPreviewHit(
            PopClickGuiScreen.EspPreviewPart.EQUIPMENT,
            var10 - 2.0F,
            var11 - 2.0F,
            var9 + 4.0F,
            var7 + 4.0F
         );
      }
   }

   private void drawPreviewEffects(Canvas canvas, float var2, float var3, float var4, float var5) {
      if (ESP.INSTANCE.showEffects.get()) {
         String[] array2 = new String[]{"Speed II 1:24", "Strength I 0:48"};
         int[] array = new int[]{-8599822, -1018764};
         float var8 = 5.8F;
         float var9 = 8.0F;
         float var10 = 1.0F;
         float var11 = var2 + var4 * 0.5F + ESP.INSTANCE.effectsOffsetX.get().floatValue();
         float var12 = var3 + 2.0F + ESP.INSTANCE.effectsOffsetY.get().floatValue();
         float var13 = 3.4028235e+38F;
         float var14 = -3.4028235e+38F;

         for (int index = 0; index < array2.length; index++) {
            float var16 = SkijaUi.textWidth(array2[index], var8) + 5.0F;
            float var17 = var11 - var16 * 0.5F;
            float var18 = var12 + index * (var9 + var10);
            SkijaUi.fill(canvas, var17, var18, var16, var9, multiplyAlpha(ESP.INSTANCE.infoBackgroundColor.argb(), var5));
            SkijaUi.text(canvas, array2[index], var17 + 2.5F, var18, var9, multiplyAlpha(array[index], var5), var8);
            var13 = Math.min(var13, var17);
            var14 = Math.max(var14, var17 + var16);
         }

         this.addEspPreviewHit(
            PopClickGuiScreen.EspPreviewPart.EFFECTS,
            var13 - 2.0F,
            var12 - 2.0F,
            var14 - var13 + 4.0F,
            array2.length * var9 + (array2.length - 1) * var10 + 4.0F
         );
      }
   }

   private void drawPreviewChest(Canvas canvas, float var2, float var3, float var4, float var5, float var6) {
      if (ESP.INSTANCE.chests.get()) {
         float var7 = 23.0F;
         float var8 = 15.0F;
         float var9 = var2 + var4 - var7 - 8.0F;
         float var10 = var3 + var5 - var8 - 7.0F;
         SkijaUi.fill(canvas, var9, var10, var7, var8, multiplyAlpha(ESP.INSTANCE.color.argb(), var6));
         SkijaUi.fill(
            canvas, var9, var10 + 4.0F, var7, 1.0F, multiplyAlpha(ESP.INSTANCE.outlineColor.argb(), var6)
         );
         SkijaUi.fill(
            canvas,
            var9 + var7 * 0.5F - 1.5F,
            var10 + 5.0F,
            3.0F,
            4.0F,
            multiplyAlpha(ESP.INSTANCE.outlineColor.argb(), var6)
         );
         if (ESP.INSTANCE.outline.get()) {
            PREVIEW_OUTLINE_PAINT.setStrokeWidth(ESP.INSTANCE.outlineThickness.get().floatValue())
               .setColor(multiplyAlpha(ESP.INSTANCE.outlineColor.argb(), var6));
            canvas.drawRect(Rect.makeXYWH(var9, var10, var7, var8), PREVIEW_OUTLINE_PAINT);
         }

         if (ESP.INSTANCE.minecartChests.get()) {
            SkijaUi.fill(
               canvas,
               var9 - 2.0F,
               var10 + var8 + 2.0F,
               var7 + 4.0F,
               1.0F,
               multiplyAlpha(ESP.INSTANCE.outlineColor.argb(), var6)
            );
            SkijaUi.rounded(
               canvas,
               var9 + 2.0F,
               var10 + var8,
               4.0F,
               4.0F,
               2.0F,
               multiplyAlpha(-9338229, var6)
            );
            SkijaUi.rounded(
               canvas,
               var9 + var7 - 6.0F,
               var10 + var8,
               4.0F,
               4.0F,
               2.0F,
               multiplyAlpha(-9338229, var6)
            );
         }
      }
   }

   private void addEspPreviewHit(PopClickGuiScreen.EspPreviewPart espPreviewPart, float var2, float var3, float var4, float var5) {
      this.espPreviewHits.add(new PopClickGuiScreen.EspPreviewHit(espPreviewPart, var2, var3, var4, var5));
   }

   private void drawEspPreviewHover(Canvas canvas, float var2) {
      for (int index = this.espPreviewHits.size() - 1; index >= 0; index--) {
         PopClickGuiScreen.EspPreviewHit espPreviewHit = this.espPreviewHits.get(index);
         if (espPreviewHit.part() == this.draggingEspPreview || inside(this.pointerX, this.pointerY, espPreviewHit.x(), espPreviewHit.y(), espPreviewHit.width(), espPreviewHit.height())) {
            drawPreviewOutline(canvas, espPreviewHit.x(), espPreviewHit.y(), espPreviewHit.width(), espPreviewHit.height(), multiplyAlpha(accent(), var2 * 0.7F));
            return;
         }
      }
   }

   private void drawPreviewCsgo(Canvas canvas, float var2, float var3, float var4, float var5, int var6, float var7) {
      if (ESP.INSTANCE.playerBox.get()) {
         float var8 = var2 + ESP.INSTANCE.playerOffsetX.get().floatValue();
         float var9 = var3 + ESP.INSTANCE.playerOffsetY.get().floatValue();
         drawPreviewBox(canvas, var8, var9, var4, var5, var6);
         this.addEspPreviewHit(
            PopClickGuiScreen.EspPreviewPart.PLAYER,
            var8 - 2.0F,
            var9 - 2.0F,
            var4 + 4.0F,
            var5 + 4.0F
         );
      }

      if (ESP.INSTANCE.healthBar.get()) {
         float var16 = var2 - 7.0F + ESP.INSTANCE.healthOffsetX.get().floatValue();
         float var18 = var3 + ESP.INSTANCE.healthOffsetY.get().floatValue();
         SkijaUi.fill(canvas, var16, var18, 4.0F, var5, multiplyAlpha(-16777216, var7));
         SkijaUi.fill(
            canvas,
            var16 + 1.0F,
            var18 + 1.0F,
            2.0F,
            var5 - 2.0F,
            multiplyAlpha(-14406866, var7)
         );
         float var10 = 0.72F;
         float var11 = (var5 - 2.0F) * var10;
         SkijaUi.fill(
            canvas,
            var16 + 1.0F,
            var18 + var5 - 1.0F - var11,
            2.0F,
            var11,
            multiplyAlpha(-8527009, var7)
         );
         this.addEspPreviewHit(PopClickGuiScreen.EspPreviewPart.HEALTH, var16 - 3.0F, var18, 10.0F, var5);
      }

      if (ESP.INSTANCE.armorBar.get()) {
         float var17 = var2 + var4 + 3.0F + ESP.INSTANCE.armorOffsetX.get().floatValue();
         float var19 = var3 + ESP.INSTANCE.armorOffsetY.get().floatValue();
         float var20 = 1.0F;
         float var21 = (var5 - var20 * 3.0F) / 4.0F;

         for (int index = 0; index < 4; index++) {
            float var13 = var19 + index * (var21 + var20);
            SkijaUi.fill(canvas, var17, var13, 4.0F, var21, multiplyAlpha(-16777216, var7));
            float var14 = 1.0F - index * 0.12F;
            float var15 = Math.max(1.0F, (var21 - 2.0F) * var14);
            SkijaUi.fill(
               canvas,
               var17 + 1.0F,
               var13 + var21 - 1.0F - var15,
               2.0F,
               var15,
               multiplyAlpha(-11612443, var7)
            );
         }

         this.addEspPreviewHit(PopClickGuiScreen.EspPreviewPart.ARMOR, var17 - 2.0F, var19, 8.0F, var5);
      }
   }

   private static void drawPreviewBox(Canvas canvas, float var1, float var2, float var3, float var4, int var5) {
      drawPreviewOutline(
         canvas,
         var1 - 1.0F,
         var2 - 1.0F,
         var3 + 2.0F,
         var4 + 2.0F,
         multiplyAlpha(-16777216, (var5 >>> 24 & 0xFF) / 255.0F)
      );
      drawPreviewOutline(canvas, var1, var2, var3, var4, var5);
      drawPreviewOutline(
         canvas,
         var1 + 1.0F,
         var2 + 1.0F,
         var3 - 2.0F,
         var4 - 2.0F,
         multiplyAlpha(-16777216, (var5 >>> 24 & 0xFF) / 255.0F)
      );
   }

   private static void drawPreviewPlayerOutline(Canvas canvas, float var1, float var2, float var3, int var4) {
      PREVIEW_OUTLINE_PAINT.setStrokeWidth(Math.max(1.0F, var3 * 0.38F)).setColor(var4);
      canvas.drawRect(
         Rect.makeXYWH(var1 + 4.0F * var3, var2, 8.0F * var3, 8.0F * var3),
         PREVIEW_OUTLINE_PAINT
      );
      canvas.drawRect(
         Rect.makeXYWH(
            var1 + 4.0F * var3,
            var2 + 8.0F * var3,
            8.0F * var3,
            12.0F * var3
         ),
         PREVIEW_OUTLINE_PAINT
      );
      canvas.drawRect(
         Rect.makeXYWH(var1, var2 + 8.0F * var3, 4.0F * var3, 12.0F * var3),
         PREVIEW_OUTLINE_PAINT
      );
      canvas.drawRect(
         Rect.makeXYWH(
            var1 + 12.0F * var3,
            var2 + 8.0F * var3,
            4.0F * var3,
            12.0F * var3
         ),
         PREVIEW_OUTLINE_PAINT
      );
      canvas.drawRect(
         Rect.makeXYWH(
            var1 + 4.0F * var3,
            var2 + 20.0F * var3,
            4.0F * var3,
            12.0F * var3
         ),
         PREVIEW_OUTLINE_PAINT
      );
      canvas.drawRect(
         Rect.makeXYWH(
            var1 + 8.0F * var3,
            var2 + 20.0F * var3,
            4.0F * var3,
            12.0F * var3
         ),
         PREVIEW_OUTLINE_PAINT
      );
   }

   private static void drawPreview3DBox(Canvas canvas, float var1, float var2, float var3, float var4, int var5) {
      float var6 = Math.max(4.0F, var3 * 0.16F);
      PREVIEW_OUTLINE_PAINT.setStrokeWidth(1.2F).setColor(var5);
      Rect rect2 = Rect.makeXYWH(var1, var2 + var6, var3 - var6, var4 - var6);
      Rect rect = Rect.makeXYWH(var1 + var6, var2, var3 - var6, var4 - var6);
      canvas.drawRect(rect2, PREVIEW_OUTLINE_PAINT);
      canvas.drawRect(rect, PREVIEW_OUTLINE_PAINT);
      canvas.drawLine(rect2.getLeft(), rect2.getTop(), rect.getLeft(), rect.getTop(), PREVIEW_OUTLINE_PAINT);
      canvas.drawLine(rect2.getRight(), rect2.getTop(), rect.getRight(), rect.getTop(), PREVIEW_OUTLINE_PAINT);
      canvas.drawLine(rect2.getLeft(), rect2.getBottom(), rect.getLeft(), rect.getBottom(), PREVIEW_OUTLINE_PAINT);
      canvas.drawLine(rect2.getRight(), rect2.getBottom(), rect.getRight(), rect.getBottom(), PREVIEW_OUTLINE_PAINT);
   }

   private static void drawPreviewCylinder(Canvas canvas, float var1, float var2, float var3, float var4, int var5) {
      float var6 = Math.max(5.0F, var3 * 0.28F);
      PREVIEW_OUTLINE_PAINT.setStrokeWidth(1.2F).setColor(var5);
      canvas.drawOval(Rect.makeXYWH(var1, var2, var3, var6), PREVIEW_OUTLINE_PAINT);
      canvas.drawOval(Rect.makeXYWH(var1, var2 + var4 - var6, var3, var6), PREVIEW_OUTLINE_PAINT);
      canvas.drawLine(var1, var2 + var6 * 0.5F, var1, var2 + var4 - var6 * 0.5F, PREVIEW_OUTLINE_PAINT);
      canvas.drawLine(
         var1 + var3, var2 + var6 * 0.5F, var1 + var3, var2 + var4 - var6 * 0.5F, PREVIEW_OUTLINE_PAINT
      );
   }

   private static void drawPreviewOutline(Canvas canvas, float var1, float var2, float var3, float var4, int var5) {
      SkijaUi.fill(canvas, var1, var2, var3, 1.0F, var5);
      SkijaUi.fill(canvas, var1, var2 + var4 - 1.0F, var3, 1.0F, var5);
      SkijaUi.fill(canvas, var1, var2 + 1.0F, 1.0F, var4 - 2.0F, var5);
      SkijaUi.fill(
         canvas,
         var1 + var3 - 1.0F,
         var2 + 1.0F,
         1.0F,
         var4 - 2.0F,
         var5
      );
   }

   private static void drawSkinFigure(Canvas canvas, Image image, float var2, float var3, float var4, float var5) {
      SKIN_PAINT.setColor(-1).setAlpha(Math.round(255.0F * var5));
      drawSkinPart(
         canvas,
         image,
         8.0F,
         8.0F,
         8.0F,
         8.0F,
         var2 + 4.0F * var4,
         var3,
         8.0F * var4,
         8.0F * var4
      );
      drawSkinPart(
         canvas,
         image,
         20.0F,
         20.0F,
         8.0F,
         12.0F,
         var2 + 4.0F * var4,
         var3 + 8.0F * var4,
         8.0F * var4,
         12.0F * var4
      );
      drawSkinPart(
         canvas,
         image,
         44.0F,
         20.0F,
         4.0F,
         12.0F,
         var2,
         var3 + 8.0F * var4,
         4.0F * var4,
         12.0F * var4
      );
      drawSkinPart(
         canvas,
         image,
         36.0F,
         52.0F,
         4.0F,
         12.0F,
         var2 + 12.0F * var4,
         var3 + 8.0F * var4,
         4.0F * var4,
         12.0F * var4
      );
      drawSkinPart(
         canvas,
         image,
         4.0F,
         20.0F,
         4.0F,
         12.0F,
         var2 + 4.0F * var4,
         var3 + 20.0F * var4,
         4.0F * var4,
         12.0F * var4
      );
      drawSkinPart(
         canvas,
         image,
         20.0F,
         52.0F,
         4.0F,
         12.0F,
         var2 + 8.0F * var4,
         var3 + 20.0F * var4,
         4.0F * var4,
         12.0F * var4
      );
      drawSkinPart(
         canvas,
         image,
         40.0F,
         8.0F,
         8.0F,
         8.0F,
         var2 + 4.0F * var4,
         var3,
         8.0F * var4,
         8.0F * var4
      );
      drawSkinPart(
         canvas,
         image,
         20.0F,
         36.0F,
         8.0F,
         12.0F,
         var2 + 4.0F * var4,
         var3 + 8.0F * var4,
         8.0F * var4,
         12.0F * var4
      );
      drawSkinPart(
         canvas,
         image,
         44.0F,
         36.0F,
         4.0F,
         12.0F,
         var2,
         var3 + 8.0F * var4,
         4.0F * var4,
         12.0F * var4
      );
      drawSkinPart(
         canvas,
         image,
         52.0F,
         52.0F,
         4.0F,
         12.0F,
         var2 + 12.0F * var4,
         var3 + 8.0F * var4,
         4.0F * var4,
         12.0F * var4
      );
      drawSkinPart(
         canvas,
         image,
         4.0F,
         36.0F,
         4.0F,
         12.0F,
         var2 + 4.0F * var4,
         var3 + 20.0F * var4,
         4.0F * var4,
         12.0F * var4
      );
      drawSkinPart(
         canvas,
         image,
         4.0F,
         52.0F,
         4.0F,
         12.0F,
         var2 + 8.0F * var4,
         var3 + 20.0F * var4,
         4.0F * var4,
         12.0F * var4
      );
      SKIN_PAINT.setAlpha(255);
   }

   private static void drawSkinPart(Canvas canvas, Image image, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9) {
      float var10 = image.getWidth();
      float var11 = image.getHeight();
      Rect rect = Rect.makeLTRB(
         var2 / 64.0F * var10,
         var3 / 64.0F * var11,
         (var2 + var4) / 64.0F * var10,
         (var3 + var5) / 64.0F * var11
      );
      canvas.drawImageRect(image, rect, Rect.makeXYWH(var6, var7, var8, var9), SamplingMode.DEFAULT, SKIN_PAINT, true);
   }

   private void drawFallbackFigure(Canvas canvas, float var2, float var3, float var4, float var5) {
      int var6 = withAlpha(this.themeTextDim(), Math.round(170.0F * var5));
      SkijaUi.rounded(
         canvas,
         var2 + 4.0F * var4,
         var3,
         8.0F * var4,
         8.0F * var4,
         var4,
         var6
      );
      SkijaUi.rounded(
         canvas,
         var2,
         var3 + 8.0F * var4,
         16.0F * var4,
         12.0F * var4,
         var4,
         var6
      );
      SkijaUi.rounded(
         canvas,
         var2 + 4.0F * var4,
         var3 + 20.0F * var4,
         8.0F * var4,
         12.0F * var4,
         var4,
         var6
      );
   }

   private void renderModuleKeybindBadge(Canvas canvas, float var2, float var3, float var4) {
      int var5 = withAlpha(this.themeText(), Math.round(255.0F * var4));
      if (this.capturingModule == this.selectedModule) {
         drawCenteredText(canvas, "...", var2, var3, var5, 7.4F, true);
      } else {
         String text = KeyBindText.of(this.selectedModule.keyBind());
         if (text != null && !text.isBlank()) {
            String text2 = text.toUpperCase(Locale.ROOT);
            if (prism()) {
               text2 = text2.replace("RIGHT SHIFT", "R⇧").replace("LEFT SHIFT", "L⇧");
            }

            float count = text2.length() <= 2 ? 8.0F : (text2.length() <= 4 ? 6.5F : 5.1F);
            drawCenteredText(canvas, fit(text2, 20.0F, count, true), var2, var3, var5, count, true);
         } else {
            this.drawKeyboardIcon(canvas, var2, var3, var5);
         }
      }
   }

   private void drawKeyboardIcon(Canvas canvas, float var2, float var3, int var4) {
      SkijaUi.rounded(
         canvas,
         var2 - 7.5F,
         var3 - 5.0F,
         15.0F,
         10.0F,
         2.0F,
         var4
      );
      SkijaUi.rounded(
         canvas,
         var2 - 6.3F,
         var3 - 3.8F,
         12.6F,
         7.6F,
         1.2F,
         this.theme(-15064022, -525830)
      );

      for (int index = 0; index < 2; index++) {
         for (int index2 = 0; index2 < 4; index2++) {
            SkijaUi.rounded(
               canvas,
               var2 - 5.2F + index2 * 2.8F,
               var3 - 2.8F + index * 2.8F,
               1.7F,
               1.5F,
               0.4F,
               var4
            );
         }
      }

      SkijaUi.rounded(
         canvas,
         var2 - 3.7F,
         var3 + 2.4F,
         7.4F,
         1.0F,
         0.4F,
         var4
      );
   }

   private void renderSetting(Canvas canvas, Setting<?> setting, float var3, float var4, float var5, float var6) {
      float var7 = settingHeight(setting);
      this.renderSettingSurface(canvas, var3, var4, var5, var7, var6);
      int var8 = withAlpha(this.themeTextDim(), Math.round(255.0F * var6));
      int var9 = withAlpha(this.themeValue(), Math.round(255.0F * var6));
      if (setting instanceof ButtonSetting) {
         drawCenteredText(canvas, setting.name(), var3 + var5 * 0.5F, var4 + var7 * 0.5F, var9, 7.4F, true);
      } else {
         float var10 = setting instanceof ColorSetting ? 112.0F : (!(setting instanceof IntSetting) && !(setting instanceof DoubleSetting) ? 68.0F : 102.0F);
         SkijaUi.text(canvas, fit(setting.name(), var5 - var10, 7.2F, false), var3 + 13.0F, var4, 31.0F, var8, 7.2F);
         if (setting instanceof BooleanSetting booleanSetting) {
            float var17 = booleanSetting.get() ? 1.0F : 0.0F;
            float var18 = this.toggleProgress.getOrDefault(setting, var17);
            if (prism()) {
               float var19 = this.animate(var18, var17, 14.0F);
               if (Math.abs(var19 - var17) < 0.003F) {
                  var19 = var17;
               }

               if (var19 != var18 || !this.toggleProgress.containsKey(setting)) {
                  this.toggleProgress.put(setting, var19);
               }

               var18 = var19;
            }

            float var26 = var3 + var5 - 40.0F;
            float var20 = var4 + 10.0F;
            SkijaUi.rounded(canvas, var26, var20, 27.0F, 12.0F, 6.0F, mix(this.themeTrack(), accent(), var18));
            SkijaUi.rounded(canvas, var26 + 2.0F + var18 * 15.0F, var20 + 2.0F, 8.0F, 8.0F, 4.0F, this.themeText());
         } else if (setting instanceof FontSetting fontSetting) {
            drawRight(canvas, fit(fontSetting.displayValue(), 66.0F, 7.0F, false), var3 + var5 - 13.0F, var4, 31.0F, var9, 7.0F);
         } else if (setting instanceof EnumSetting enumSetting) {
            drawRight(canvas, fit(((Enum)enumSetting.get()).name(), 66.0F, 7.0F, false), var3 + var5 - 13.0F, var4, 31.0F, var9, 7.0F);
            if (MusicPresetPreview.matches(setting)) {
               MusicPresetPreview.draw(canvas, var3 + 13.0F, var4 + 31.0F, Math.max(1.0F, var5 - 26.0F), var7 - 31.0F, var6);
            }
         } else if (!(setting instanceof IntSetting) && !(setting instanceof DoubleSetting)) {
            if (setting instanceof ColorSetting colorSetting) {
               this.renderColor(canvas, colorSetting, var3, var4, var5, var6);
            } else if (setting instanceof KeybindSetting keybindSetting) {
               String text2 = this.capturingKeybind == keybindSetting ? "..." : KeyBindText.of(keybindSetting.get());
               drawRight(canvas, text2 != null && !text2.isBlank() ? text2 : "NONE", var3 + var5 - 13.0F, var4, 31.0F, var9, 7.0F);
            } else if (setting instanceof StringSetting stringSetting) {
               String text3 = this.editingString == stringSetting ? this.textWithCursor() : stringSetting.get();
               float var25 = var3 + var5 - 78.0F;
               SkijaUi.rounded(canvas, var25, var4 + 7.0F, 65.0F, 17.0F, 4.0F, this.editingString == stringSetting ? withAlpha(accent(), 92) : this.themeTrack());
               SkijaUi.text(
                  canvas,
                  fit(text3.isEmpty() ? "Empty" : text3, 57.0F, 6.8F, false),
                  var25 + 4.0F,
                  var4 + 7.0F,
                  17.0F,
                  text3.isEmpty() ? this.themeTextFaint() : this.themeText(),
                  6.8F
               );
            }
         } else {
            String text4 = this.editingNumber == setting ? this.textWithCursor() : numberLabel(setting);
            float var24 = var3 + var5 - 8.0F;
            SkijaUi.rounded(canvas, var24 - 88.0F, var4 + 5.0F, 88.0F, 20.0F, 4.0F, withAlpha(this.themeTrack(), Math.round(var6 * 220.0F)));
            drawCenteredText(canvas, "−", var24 - 77.0F, var4 + 15.0F, var9, 9.0F, true);
            drawCenteredText(canvas, fit(text4, 44.0F, 7.0F, false), var24 - 44.0F, var4 + 15.0F, var9, 7.0F, true);
            drawCenteredText(canvas, "+", var24 - 11.0F, var4 + 15.0F, var9, 9.0F, true);
            float var27 = setting instanceof IntSetting intSetting ? intSetting.fraction() : ((DoubleSetting)setting).fraction();
            this.renderSlider(canvas, var3 + 13.0F, var4 + 33.0F, var5 - 26.0F, var27, var9);
         }
      }
   }

   private void renderSettingSurface(Canvas canvas, float var2, float var3, float var4, float var5, float var6) {
      boolean var7 = inside(this.pointerX, this.pointerY, var2 + 7.0F, var3 + 2.0F, var4 - 14.0F, var5 - 4.0F);
      if (!prism()) {
         SkijaUi.rounded(
            canvas,
            var2 + 7.0F,
            var3 + 2.0F,
            var4 - 14.0F,
            Math.max(1.0F, var5 - 4.0F),
            5.0F,
            withAlpha(var7 ? this.theme(ROW_HOVER, LIGHT_ROW_HOVER) : this.themePanelInner(), Math.round((var7 ? 155.0F : 205.0F) * var6))
         );
      } else {
         if (var7 && !EvelynUiPolicy.TOUCH) {
            PrismStyle.markRow(canvas, var2, var3, var4, var5, false, true, var6, this.day());
         } else {
            SkijaUi.fill(canvas, var2 + 12.0F, var3 + var5 - 1.0F, Math.max(0.0F, var4 - 24.0F), 0.65F, withAlpha(this.themeTrack(), Math.round(110.0F * var6)));
         }
      }
   }

   private void renderSlider(Canvas canvas, float var2, float var3, float var4, float var5, int var6) {
      float var7 = clamp(var5, 0.0F, 1.0F);
      float var8 = var2 + var4 * var7;
      SkijaUi.rounded(canvas, var2, var3, var4, 2.0F, 1.0F, this.themeTrack());
      SkijaUi.rounded(canvas, var2, var3, var4 * var7, 2.0F, 1.0F, var6);
      SkijaUi.rounded(
         canvas,
         var8 - 3.0F,
         var3 - 3.0F,
         6.0F,
         8.0F,
         3.0F,
         var6
      );
   }

   private void renderColor(Canvas canvas, ColorSetting colorSetting, float var3, float var4, float var5, float var6) {
      Color color = colorSetting.get();
      float var8 = var3 + var5 - 105.0F;
      float var9 = var4 + 7.0F;
      float var10 = 68.0F;
      float var11 = 17.0F;
      boolean var12 = this.editingColor == colorSetting;
      String text2 = var12 ? this.textWithCursor() : colorSetting.hex();
      SkijaUi.rounded(canvas, var8, var9, var10, var11, 4.0F, var12 ? withAlpha(accent(), 92) : this.themeTrack());
      SkijaUi.text(
         canvas,
         fit(text2, var10 - 8.0F, 6.6F, false),
         var8 + 4.0F,
         var9,
         var11,
         var12 ? this.themeText() : this.themeTextDim(),
         6.6F
      );
      SkijaUi.rounded(
         canvas,
         var3 + var5 - 31.0F,
         var4 + 8.0F,
         18.0F,
         15.0F,
         4.0F,
         colorSetting.argb()
      );
      int[] array3 = new int[]{color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha()};
      int[] array2 = new int[]{-1549477, -11151488, -10838037, -1644310};
      String[] array = new String[]{"R", "G", "B", "A"};
      int var17 = colorSetting.allowAlpha() ? 4 : 3;

      for (int index = 0; index < var17; index++) {
         float var19 = var4 + 31.0F + index * 18.0F;
         SkijaUi.boldText(
            canvas,
            array[index],
            var3 + 13.0F,
            var19,
            18.0F,
            withAlpha(array2[index], Math.round(255.0F * var6)),
            6.6F
         );
         drawRight(
            canvas,
            Integer.toString(array3[index]),
            var3 + var5 - 13.0F,
            var19,
            18.0F,
            this.themeText(),
            6.4F
         );
         this.renderSlider(
            canvas,
            var3 + 28.0F,
            var19 + 10.0F,
            var5 - 76.0F,
            array3[index] / 255.0F,
            withAlpha(array2[index], Math.round(255.0F * var6))
         );
      }
   }

   private void renderScrollbar(Canvas canvas, float var2, float var3, float var4, float var5, float var6, float var7, int var8) {
      if (!(var6 <= var5) && !(var5 <= 0.0F)) {
         float var9 = Math.max(18.0F, var5 * var5 / var6);
         float var10 = var6 - var5;
         float var11 = var3 + var7 / var10 * (var5 - var9);
         SkijaUi.rounded(
            canvas,
            var2 + var4 - 3.0F,
            var3 + 4.0F,
            2.0F,
            var5 - 8.0F,
            1.0F,
            withAlpha(this.themeTrack(), 150)
         );
         SkijaUi.rounded(
            canvas, var2 + var4 - 3.0F, var11, 2.0F, var9, 1.0F, var8
         );
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean var2) {
      if (this.closing) {
         return true;
      }

      float var3 = this.logical(event.x());
      float var4 = this.logical(event.y());
      int var5 = event.button();
      if (EvelynUiPolicy.TOUCH && var5 == 0) {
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
      if (this.searchBox.handleClick(this, event, var2)) {
         return true;
      }
      if (prism() && var5 == 0 && inside(var3, var4, this.tabLeft(), this.tabTop(), this.tabWidth() * CATEGORIES.length, this.tabHeight())) {
         int count = Math.clamp((int)((var3 - this.tabLeft()) / this.tabWidth()), 0, CATEGORIES.length - 1);
         this.searchBox.setValue("");
         this.selectPrismCategory(CATEGORIES[count]);
         return true;
      }

      if (this.selectedCategory == null) {
         if (var5 != 0) {
            return false;
         }

         for (Category category2 : CATEGORIES) {
            PopClickGuiScreen.Bubble bubble2 = this.bubble(category2, this.logicalWidth(), this.logicalHeight());
            if (distance(var3, var4, bubble2.x(), bubble2.y()) <= 33.0F) {
               this.selectedCategory = category2;
               this.categoryRequested = true;
               this.moduleScroll = this.moduleScrollGoal = 0.0F;
               return true;
            }
         }

         return false;
      } else {
         PopClickGuiScreen.PopLayout popLayout = this.layout(this.logicalWidth(), this.logicalHeight());
         if ((!this.singleColumn() || this.inPreview()) && var5 == 0 && this.settingsProgress > 0.7F && this.beginEspPreviewDrag(var3, var4)) {
            return true;
         }

         if (!this.detailPage() && this.categoryProgress > 0.75F && inside(var3, var4, popLayout.listX() + 8.0F, popLayout.listY() + 8.0F, 28.0F, 28.0F)) {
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
               float var7 = this.currentSettingsX(popLayout);
               float var8 = this.currentSettingsY(popLayout);
               if (this.singleColumn() && var5 == 0 && inside(var3, var4, var7 + popLayout.panelWidth() - 50.0F, var8, 50.0F, 44.0F)) {
                  this.settingsRequested = false;
                  this.previewPage = false;
                  return true;
               }

               if (this.hasCompactPreview() && var5 == 0 && inside(var3, var4, var7 + popLayout.panelWidth() - 103.0F, var8, 53.0F, 44.0F)) {
                  this.previewPage = !this.previewPage;
                  this.espPreviewHits.clear();
                  return true;
               }

               if (inside(var3, var4, var7 + 8.0F, var8 + 8.0F, 28.0F, 28.0F)) {
                  if (var5 == 1) {
                     this.selectedModule.setKeyBind(-1);
                     this.capturingModule = null;
                  } else if (var5 == 0) {
                     this.capturingModule = this.selectedModule;
                  }

                  return true;
               }

               if (this.inPreview()) {
                  return true;
               }

               if (EvelynUiPolicy.TOUCH
                  && var5 == 0
                  && inside(var3, var4, var7, var8 + 44.0F, popLayout.panelWidth(), this.currentSettingsHeight(popLayout) - 44.0F)
                  && !this.directSettingDrag(popLayout, var3, var4)) {
                  this.armTouch(2, var3, var4);
                  return true;
               }

               if (this.handleSettingClick(popLayout, var3, var4, var5)) {
                  return true;
               }
            }

            if (this.detailPage()) {
               return true;
            } else if (EvelynUiPolicy.TOUCH
               && var5 == 0
               && this.categoryProgress > 0.75F
               && inside(var3, var4, popLayout.listX(), popLayout.listY() + 44.0F, popLayout.panelWidth(), popLayout.listHeight() - 44.0F)) {
               this.armTouch(1, var3, var4);
               return true;
            } else {
               return this.categoryProgress > 0.75F && this.handleModuleClick(popLayout, var3, var4, var5) ? true : super.mouseClicked(event, var2);
            }
         }
      }
   }

   private boolean beginEspPreviewDrag(float var1, float var2) {
      if (this.selectedModule == ESP.INSTANCE && inside(var1, var2, this.espViewportX, this.espViewportY, this.espViewportWidth, this.espViewportHeight)) {
         for (int index = this.espPreviewHits.size() - 1; index >= 0; index--) {
            PopClickGuiScreen.EspPreviewHit espPreviewHit = this.espPreviewHits.get(index);
            if (inside(var1, var2, espPreviewHit.x(), espPreviewHit.y(), espPreviewHit.width(), espPreviewHit.height())) {
               this.draggingEspPreview = espPreviewHit.part();
               this.espDragStartX = var1;
               this.espDragStartY = var2;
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

   private void updateEspPreviewDrag(float var1, float var2) {
      if (this.draggingEspPreview != null) {
         float var3 = clamp(
            var1, this.espViewportX + 1.0F, this.espViewportX + this.espViewportWidth - 1.0F
         );
         float var4 = clamp(
            var2, this.espViewportY + 1.0F, this.espViewportY + this.espViewportHeight - 1.0F
         );
         espOffsetX(this.draggingEspPreview).set(this.espOffsetStartX + var3 - this.espDragStartX);
         espOffsetY(this.draggingEspPreview).set(this.espOffsetStartY + var4 - this.espDragStartY);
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

   private boolean handleModuleClick(PopClickGuiScreen.PopLayout popLayout, float var2, float var3, int var4) {
      if (!inside(var2, var3, popLayout.listX(), popLayout.listY() + 44.0F, popLayout.panelWidth(), popLayout.listHeight() - 44.0F)) {
         return false;
      }

      if (prism()) {
         var2 -= this.categoryShift;
      }

      float var5 = popLayout.listY() + 44.0F - this.moduleScroll;

      for (Module module : this.categoryModules()) {
         if (inside(var2, var3, popLayout.listX(), var5, popLayout.panelWidth(), this.moduleRowHeight())) {
            if (OfflineModuleCatalog.isEntry(module)) {
               return true;
            }
            if (var4 == 0 && EvelynUiPolicy.actionZone(var2, popLayout.listX(), popLayout.panelWidth())) {
               module.interactFromClickGui();
            } else if (var4 == 0 || var4 == 1) {
               if (var4 == 1 && this.selectedModule == module && this.settingsRequested) {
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

         var5 += this.moduleRowHeight();
      }

      return false;
   }

   private boolean handleSettingClick(PopClickGuiScreen.PopLayout popLayout, float var2, float var3, int var4) {
      float var5 = this.currentSettingsX(popLayout);
      float var6 = this.currentSettingsY(popLayout);
      float var7 = this.currentSettingsHeight(popLayout);
      float var8 = var6 + 44.0F;
      if (!inside(var2, var3, var5, var8, popLayout.panelWidth(), var7 - 44.0F)) {
         return false;
      }

      float var9 = var8 - this.settingScroll;

      for (Setting setting : this.visibleSettings()) {
         float var12 = settingHeight(setting);
         if (inside(var2, var3, var5, var9, popLayout.panelWidth(), var12)) {
            this.clickSetting(setting, popLayout, var9, var2, var3, var4);
            return true;
         }

         var9 += var12;
      }

      return false;
   }

   private void clickSetting(Setting<?> setting, PopClickGuiScreen.PopLayout popLayout, float var3, float var4, float var5, int var6) {
      if (setting instanceof BooleanSetting booleanSetting) {
         if (var6 == 0 || var6 == 1) {
            NotificationManager.INSTANCE.withoutModuleFeedback(booleanSetting::toggle);
         }
      } else if (setting instanceof FontSetting fontSetting) {
         fontSetting.cycle(var6 == 1 ? -1 : 1);
      } else if (setting instanceof EnumSetting enumSetting) {
         enumSetting.cycle(var6 == 1 ? -1 : 1);
      } else if (setting instanceof IntSetting || setting instanceof DoubleSetting) {
         float var17 = this.currentSettingsX(popLayout) + popLayout.panelWidth() - 8.0F;
         if (var6 == 1) {
            nudge(setting, -1);
         } else if (var6 == 0 && var5 < var3 + 26.0F && var4 >= var17 - 88.0F && var4 <= var17) {
            if (var4 < var17 - 66.0F) {
               nudge(setting, -1);
            } else if (var4 >= var17 - 22.0F) {
               nudge(setting, 1);
            } else {
               this.focusNumber(setting);
            }
         } else if (var6 == 0 && var5 >= var3 + 26.0F) {
            this.beginNumberDrag(setting, this.currentSettingsX(popLayout) + 13.0F, popLayout.panelWidth() - 26.0F, var4);
         }
      } else if (setting instanceof ColorSetting colorSetting) {
         float var14 = this.currentSettingsX(popLayout) + popLayout.panelWidth() - 105.0F;
         if (var6 == 0 && inside(var4, var5, var14, var3 + 7.0F, 68.0F, 17.0F)) {
            this.focusColor(colorSetting);
         } else if (var6 == 1) {
            colorSetting.reset();
         } else if (var6 == 0 && var5 >= var3 + 31.0F) {
            int var15 = (int)((var5 - var3 - 31.0F) / 18.0F);
            int var16 = colorSetting.allowAlpha() ? 4 : 3;
            if (var15 >= 0 && var15 < var16) {
               this.draggingColor = colorSetting;
               this.draggingColorChannel = var15;
               this.draggingTrackX = this.currentSettingsX(popLayout) + 28.0F;
               this.draggingTrackWidth = popLayout.panelWidth() - 76.0F;
               this.updateColor(var4);
            }
         }
      } else if (setting instanceof KeybindSetting keybindSetting) {
         if (var6 == 1) {
            keybindSetting.set(-1);
         } else if (var6 == 0) {
            this.capturingKeybind = keybindSetting;
         }
      } else if (setting instanceof StringSetting stringSetting) {
         if (var6 == 1) {
            stringSetting.reset();
         } else if (var6 == 0) {
            this.focusString(stringSetting);
         }
      } else if (setting instanceof ButtonSetting buttonSetting && var6 == 0) {
         buttonSetting.press();
      }
   }

   public boolean mouseDragged(MouseButtonEvent event, double var2, double var4) {
      if (this.closing || this.swipeEntry != null) {
         return true;
      }

      if (this.touchArea == 0) {
         float var8 = this.logical(event.x());
         float var9 = this.logical(event.y());
         if (this.draggingEspPreview != null) {
            this.updateEspPreviewDrag(var8, var9);
            return true;
         } else if (this.draggingNumber != null) {
            this.updateNumber(var8);
            return true;
         } else if (this.draggingColor != null) {
            this.updateColor(var8);
            return true;
         } else {
            return super.mouseDragged(event, var2, var4);
         }
      } else {
         float var6 = this.logical(event.x());
         float var7 = this.logical(event.y());
         if (Math.abs(var6 - this.touchStartX) > 5.0F || Math.abs(var7 - this.touchStartY) > 5.0F) {
            this.touchMoved = true;
         }

         if (this.touchMoved) {
            if (this.touchArea == 1) {
               this.moduleScrollGoal = this.moduleScroll = this.touchStartScroll + this.touchStartY - var7;
            } else {
               this.settingScrollGoal = this.settingScroll = this.touchStartScroll + this.touchStartY - var7;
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
         int var2 = this.touchArea;
         this.touchArea = 0;
         if (!this.touchMoved && Math.abs(this.logical(event.x()) - this.touchStartX) <= 5.0F && Math.abs(this.logical(event.y()) - this.touchStartY) <= 5.0F) {
            PopClickGuiScreen.PopLayout popLayout = this.layout(this.logicalWidth(), this.logicalHeight());
            if (var2 == 1) {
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

   public boolean mouseScrolled(double var1, double var3, double var5, double var7) {
      if (this.closing || this.searchBox.isMouseOver(var1, var3)) {
         return true;
      }

      float var9 = this.logical(var1);
      float var10 = this.logical(var3);
      PopClickGuiScreen.PopLayout popLayout = this.layout(this.logicalWidth(), this.logicalHeight());
      if (this.inPreview()) {
         return true;
      }

      if (this.settingsRequested
         && this.settingsProgress > 0.65F
         && inside(var9, var10, this.currentSettingsX(popLayout), this.currentSettingsY(popLayout), popLayout.panelWidth(), this.currentSettingsHeight(popLayout))) {
         if (!prism() && !EvelynUiPolicy.TOUCH && !this.singleColumn()) {
            this.settingScrollGoal = this.settingScroll -= (float)var7 * 24.0F;
         } else {
            this.settingScrollGoal -= (float)var7 * 24.0F;
         }

         this.clampScrolls(popLayout);
         return true;
      } else if (!this.detailPage()
         && this.selectedCategory != null
         && this.categoryProgress > 0.65F
         && inside(var9, var10, popLayout.listX(), popLayout.listY(), popLayout.panelWidth(), popLayout.listHeight())) {
         if (!prism() && !EvelynUiPolicy.TOUCH && !this.singleColumn()) {
            this.moduleScrollGoal = this.moduleScroll -= (float)var7 * 24.0F;
         } else {
            this.moduleScrollGoal -= (float)var7 * 24.0F;
         }

         this.clampScrolls(popLayout);
         return true;
      } else {
         return super.mouseScrolled(var1, var3, var5, var7);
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
         text.codePoints().filter(var0 -> var0 >= 32 && var0 != 127).forEach(builder::appendCodePoint);
         if (this.selectAll) {
            this.editText = "";
            this.editCursor = 0;
         }

         int var3 = this.editingColor != null ? 9 : (this.editingNumber != null ? 24 : 128);
         int count = var3 - this.editText.length();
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
         this.draggingColor
            .set(
               new Color(
                  this.draggingColorChannel == 0 ? var2 : color.getRed(),
                  this.draggingColorChannel == 1 ? var2 : color.getGreen(),
                  this.draggingColorChannel == 2 ? var2 : color.getBlue(),
                  this.draggingColorChannel == 3 ? var2 : color.getAlpha()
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

   private void applyMenuBlur(int var1) {
      if (this.originalMenuBlur == null) {
         this.originalMenuBlur = this.minecraft.options.getMenuBackgroundBlurriness();
      }

      if (this.minecraft.options.getMenuBackgroundBlurriness() != var1) {
         this.minecraft.options.menuBackgroundBlurriness().set(var1);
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

      float var1 = 0.0F;

      for (Setting setting : this.visibleSettings()) {
         var1 += settingHeight(setting);
      }

      return var1;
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
      float var3 = Math.max(0.0F, count - (popLayout.listHeight() - 44.0F));
      float var4 = Math.max(0.0F, this.settingsContentHeight() - (popLayout.settingsHeight() - 44.0F));
      this.moduleScroll = clamp(this.moduleScroll, 0.0F, var3);
      this.moduleScrollGoal = clamp(this.moduleScrollGoal, 0.0F, var3);
      this.settingScroll = clamp(this.settingScroll, 0.0F, var4);
      this.settingScrollGoal = clamp(this.settingScrollGoal, 0.0F, var4);
   }

   private PopClickGuiScreen.PopLayout layout(float var1, float var2) {
      if (prism()) {
         return this.prismLayout(var1, var2);
      }

      float panelTop = this.searchBottom();
      float panelSpace = Math.max(1.0F, var2 - panelTop - 6.0F);
      if (EvelynUiPolicy.singleColumn(var1)) {
         float var18 = Math.max(1.0F, Math.min(288.0F, var1 - 12.0F));
         float var20 = Math.min(407.0F, panelSpace);
         float var22 = (var1 - var18) / 2.0F;
         float var24 = Math.max(panelTop, (var2 - var20) / 2.0F);
         boolean var25 = this.previewPage && this.settingsRequested && this.selectedModule != null && var20 >= 146.0F && var18 >= 124.0F;
         return new PopClickGuiScreen.PopLayout(
            var1,
            var2,
            var18,
            var20,
            var20,
            var22,
            var22,
            var24,
            var22,
            var24,
            var22 + 3.0F,
            var24 + 44.0F + 2.0F,
            var25 ? var18 - 6.0F : 0.0F,
            var25 ? var20 - 44.0F - 5.0F : 0.0F
         );
      }

      float var3 = Math.max(220.0F, var1 - 28.0F);
      float var4 = clamp(var1 * 0.23F, 142.0F, 196.0F);
      var4 = Math.min(var4, (var3 - 10.0F) * 0.5F);
      float var5 = clamp(var2 * 0.61F, 218.0F, 322.0F);
      var5 = Math.min(var5, panelSpace);
      float var6 = clamp(var2 * 0.75F, 260.0F, 405.0F);
      var6 = Math.min(var6, panelSpace);
      float var7 = (var1 - var4) * 0.5F;
      float var8 = 0.0F;
      if (this.selectedModule == ESP.INSTANCE || this.selectedModule == TargetHud.INSTANCE || this.selectedModule == KillEffect.INSTANCE) {
         float var9 = var1 - 16.0F - var4 * 2.0F - 20.0F;
         float var10 = this.selectedModule == TargetHud.INSTANCE
            ? clamp(var4 * 0.95F, 128.0F, 176.0F)
            : (this.selectedModule == KillEffect.INSTANCE ? clamp(var4 * 0.9F, 128.0F, 170.0F) : clamp(var4 * 0.76F, 112.0F, 148.0F));
         var8 = Math.min(var10, Math.max(0.0F, var9));
         if (var8 < 92.0F) {
            var8 = 0.0F;
         }
      }

      float var26 = var4 * 2.0F + 10.0F;
      if (var8 > 0.0F) {
         var26 += 10.0F + var8;
      }

      float var27 = (var1 - var26) * 0.5F;
      float var11 = lerp(var7, var27, smooth(this.settingsProgress));
      float var12 = Math.max(panelTop, (var2 - var5) * 0.5F);
      float var13 = var27 + var4 + 10.0F;
      float var14 = Math.max(panelTop, (var2 - var6) * 0.5F);
      float var15 = var8 > 0.0F ? Math.min(clamp(var6 * 0.62F, 190.0F, 250.0F), panelSpace) : 0.0F;
      float var16 = var13 + var4 + 10.0F;
      float var17 = Math.max(panelTop, (var2 - var15) * 0.5F);
      return new PopClickGuiScreen.PopLayout(var1, var2, var4, var5, var6, var7, var11, var12, var13, var14, var16, var17, var8, var15);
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

   private PopClickGuiScreen.Bubble bubble(Category category2, float var2, float var3) {
      int var4 = 0;

      while (var4 < CATEGORIES.length && CATEGORIES[var4] != category2) {
         var4++;
      }

      float count = -90.0F + var4 * (360.0F / CATEGORIES.length);
      double var6 = Math.toRadians(count);
      float var8 = ringRadius(var2, var3);
      return new PopClickGuiScreen.Bubble(
         var2 * 0.5F + (float)Math.cos(var6) * var8, var3 * 0.5F + (float)Math.sin(var6) * var8
      );
   }

   private static float ringRadius(float var0, float var1) {
      return clamp(Math.min(var0, var1) * 0.27F, 78.0F, 135.0F);
   }

   private float animate(float var1, float var2, float var3) {
      return var1 + (var2 - var1) * (1.0F - (float)Math.exp(-var3 * this.delta));
   }

   private float configuredScale() {
      return clamp(
         ClickGui.INSTANCE.guiScale.get().intValue() / 100.0F, 0.65F, 1.25F
      );
   }

   private float logical(double var1) {
      return (float)(var1 / this.activeScale);
   }

   private float logicalWidth() {
      return this.width / this.activeScale;
   }

   private float logicalHeight() {
      return this.height / this.activeScale;
   }

   private static void drawCenteredIcon(Canvas canvas, String text, float var2, float var3, int var4, float var5) {
      float var6 = SkijaUi.iconWidth(text, var5, SkijaUi.IconSet.LUCIDE);
      SkijaUi.icon(
         canvas, text, var2 - var6 * 0.5F, var3 - var5 * 0.5F, var5, var4, var5, SkijaUi.IconSet.LUCIDE
      );
   }

   private static void drawCenteredText(Canvas canvas, String text2, float var2, float var3, int var4, float var5, boolean var6) {
      float var7 = var6 ? SkijaUi.boldTextWidth(text2, var5) : SkijaUi.textWidth(text2, var5);
      if (var6) {
         SkijaUi.boldText(canvas, text2, var2 - var7 * 0.5F, var3 - var5 * 0.5F, var5, var4, var5);
      } else {
         SkijaUi.text(canvas, text2, var2 - var7 * 0.5F, var3 - var5 * 0.5F, var5, var4, var5);
      }
   }

   private static void drawRight(Canvas canvas, String text2, float var2, float var3, float var4, int var5, float var6) {
      SkijaUi.text(canvas, text2, var2 - SkijaUi.textWidth(text2, var6), var3, var4, var5, var6);
   }

   private static String fit(String text2, float var1, float var2, boolean var3) {
      if (text2 != null && !(var1 <= 0.0F)) {
         if ((var3 ? SkijaUi.boldTextWidth(text2, var2) : SkijaUi.textWidth(text2, var2)) <= var1) {
            return text2;
         }

         for (String text3 = text2; !text3.isEmpty(); text3 = text3.substring(0, text3.length() - 1)) {
            String text = text3 + "...";
            float var6 = var3 ? SkijaUi.boldTextWidth(text, var2) : SkijaUi.textWidth(text, var2);
            if (var6 <= var1) {
               return text;
            }
         }

         return "";
      } else {
         return "";
      }
   }

   private static String trim(double var0) {
      String text = String.format(Locale.ROOT, "%.3f", var0);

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

   private int theme(int var1, int var2) {
      return mix(var1, var2, smooth(this.daylightProgress));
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

   private static float distance(float var0, float var1, float var2, float var3) {
      return (float)Math.hypot(var0 - var2, var1 - var3);
   }

   private static boolean inside(float var0, float var1, float var2, float var3, float var4, float var5) {
      return var0 >= var2 && var0 < var2 + var4 && var1 >= var3 && var1 < var3 + var5;
   }

   private static float smooth(float var0) {
      float var1 = clamp(var0, 0.0F, 1.0F);
      return var1 * var1 * (3.0F - 2.0F * var1);
   }

   private static float lerp(float var0, float var1, float var2) {
      return var0 + (var1 - var0) * var2;
   }

   private static float clamp(float var0, float var1, float var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   private static int withAlpha(int var0, int var1) {
      return clamp(var1, 0, 255) << 24 | var0 & 16777215;
   }

   private static int multiplyAlpha(int var0, float var1) {
      return withAlpha(var0, Math.round((var0 >>> 24 & 0xFF) * clamp(var1, 0.0F, 1.0F)));
   }

   private static int mix(int var0, int var1, float var2) {
      float var3 = clamp(var2, 0.0F, 1.0F);
      int var4 = Math.round((var0 >>> 24 & 0xFF) + ((var1 >>> 24 & 0xFF) - (var0 >>> 24 & 0xFF)) * var3);
      int var5 = Math.round((var0 >>> 16 & 0xFF) + ((var1 >>> 16 & 0xFF) - (var0 >>> 16 & 0xFF)) * var3);
      int var6 = Math.round((var0 >>> 8 & 0xFF) + ((var1 >>> 8 & 0xFF) - (var0 >>> 8 & 0xFF)) * var3);
      int var7 = Math.round((var0 & 0xFF) + ((var1 & 0xFF) - (var0 & 0xFF)) * var3);
      return argb(var4, var5, var6, var7);
   }

   private static int argb(int var0, int var1, int var2, int var3) {
      return clamp(var0, 0, 255) << 24 | clamp(var1, 0, 255) << 16 | clamp(var2, 0, 255) << 8 | clamp(var3, 0, 255);
   }

   private static int clamp(int var0, int var1, int var2) {
      return Math.max(var1, Math.min(var2, var0));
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

   private void armTouch(int var1, float var2, float var3) {
      if (var1 == 1) {
         this.moduleScrollGoal = this.moduleScroll;
      } else {
         this.settingScrollGoal = this.settingScroll;
      }

      this.touchArea = var1;
      this.touchStartX = var2;
      this.touchStartY = var3;
      this.touchStartScroll = var1 == 1 ? this.moduleScroll : this.settingScroll;
      this.touchMoved = false;
   }

   private boolean directSettingDrag(PopClickGuiScreen.PopLayout popLayout, float var2, float var3) {
      float var4 = this.currentSettingsY(popLayout) + 44.0F - this.settingScroll;

      for (Setting setting : this.visibleSettings()) {
         float var7 = settingHeight(setting);
         if (var3 >= var4 && var3 < var4 + var7) {
            return (setting instanceof IntSetting || setting instanceof DoubleSetting) && var3 >= var4 + 26.0F
               || setting instanceof ColorSetting && var3 >= var4 + 31.0F;
         }

         var4 += var7;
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

   private static void nudge(Setting<?> setting, int var1) {
      if (setting instanceof IntSetting intSetting) {
         setNumber(intSetting, intSetting.get().intValue() + (double)var1 * intSetting.step());
      } else if (setting instanceof DoubleSetting doubleSetting) {
         setNumber(doubleSetting, doubleSetting.get() + var1 * doubleSetting.step());
      }
   }

   private static void setNumber(Setting<?> setting, double var1) {
      if (Double.isFinite(var1)) {
         if (setting instanceof IntSetting intSetting) {
            intSetting.set((int)Math.round(EvelynUiPolicy.snap(var1, intSetting.min(), intSetting.max(), intSetting.step())));
         } else if (setting instanceof DoubleSetting doubleSetting) {
            doubleSetting.set(EvelynUiPolicy.snap(var1, doubleSetting.min(), doubleSetting.max(), doubleSetting.step()));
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
      float var2 = this.tabWidth();
      float var3 = this.tabLeft();
      float var4 = this.tabTop();
      float var5 = this.tabHeight();
      PrismStyle.panelGlass(canvas, var3 - 1.0F, var4 - 1.0F, var2 * CATEGORIES.length + 2.0F, var5 + 2.0F, 5.0F, -1.0F, -1.0F, 0.95F, this.day());
      PrismStyle.panelGlass(
         canvas, var3 + this.tabPosition * var2 + 1.0F, var4 + 1.0F, var2 - 2.0F, var5 - 2.0F, 4.0F, this.pointerX, this.pointerY, 1.0F, this.day()
      );

      for (int index = 0; index < CATEGORIES.length; index++) {
         Category category2 = CATEGORIES[index];
         PrismStyle.tab(
            canvas, var3 + index * var2 + 1.0F, var4 + 1.0F, var2 - 2.0F, var5 - 2.0F, prismLabel(category2), false, this.pointerX, this.pointerY, this.day()
         );
      }

      float var8 = var3 + this.tabPosition * var2 + 6.0F;
      SkijaUi.rounded(canvas, var8, var4 + var5 - 2.0F, Math.max(1.0F, var2 - 12.0F), 1.4F, 0.7F, this.day() ? -12175778 : -6426396);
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
      boolean var2 = this.selectedCategory == null;
      boolean var3 = this.selectedCategory != category2;
      int var4 = 0;

      while (var4 < CATEGORIES.length - 1 && CATEGORIES[var4] != category2) {
         var4++;
      }

      if (var2) {
         this.tabPosition = var4;
      }

      this.categoryShift = !var2 && var3 ? Math.copySign(5.0F, var4 - this.tabGoal) : 0.0F;
      this.tabGoal = var4;
      if (!var2 && !this.singleColumn() && this.selectedModule != null && this.settingsProgress > 0.01F) {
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

   private PopClickGuiScreen.PopLayout prismLayout(float var1, float var2) {
      float var3 = Math.max(this.searchBottom(), this.tabTop() + this.tabHeight() + 6.0F);
      float var4 = Math.max(1.0F, var2 - var3 - 6.0F);
      if (this.singleColumn()) {
         float var16 = Math.max(1.0F, Math.min(370.0F, var1 - 12.0F));
         float var17 = Math.min(430.0F, var4);
         float var18 = (var1 - var16) * 0.5F;
         boolean var19 = this.previewPage && this.settingsRequested && this.selectedModule != null && var17 >= 120.0F && var16 >= 124.0F;
         return new PopClickGuiScreen.PopLayout(
            var1,
            var2,
            var16,
            var17,
            var17,
            var18,
            var18,
            var3,
            var18,
            var3,
            var18 + 4.0F,
            var3 + 44.0F + 2.0F,
            var19 ? var16 - 8.0F : 0.0F,
            var19 ? var17 - 44.0F - 6.0F : 0.0F
         );
      }

      float var5 = 10.0F;
      float var6 = Math.max(1.0F, Math.min(260.0F, (var1 - 28.0F - var5) * 0.47F));
      float var7 = Math.min(400.0F, var4);
      float var8 = var3 + (var4 - var7) * 0.34F;
      float var9 = var1 - 24.0F - var6 * 2.0F - 2.0F * var5;
      boolean var10 = this.selectedModule == ESP.INSTANCE
         || this.selectedModule == TargetHud.INSTANCE
         || this.selectedModule == KillEffect.INSTANCE
         || this.departingPreview && !this.settingsRequested && this.settingsProgress > 0.01F;
      float var11 = var6;
      if (var10 && var1 >= 520.0F) {
         float var12 = Math.min(var6, (var1 - 36.0F - 2.0F * var5) / 2.72F);
         var6 = this.departingPreview && !this.settingsRequested ? lerp(var11, var12, smooth(this.settingsProgress)) : var12;
         var9 = var1 - 24.0F - var6 * 2.0F - 2.0F * var5;
      }

      float var20 = var10 && var9 >= 95.0F ? Math.min(170.0F, var9) : 0.0F;
      if (this.departingPreview && !this.settingsRequested) {
         var20 *= smooth(this.settingsProgress);
      }

      float var13 = var6 * 2.0F + var5 + (var20 > 0.0F ? var20 + var5 : 0.0F);
      float var14 = (var1 - var13) * 0.5F;
      float var15 = (var1 - var6) * 0.5F;
      return new PopClickGuiScreen.PopLayout(
         var1,
         var2,
         var6,
         var7,
         var7,
         var15,
         lerp(var15, var14, smooth(this.settingsProgress)),
         var8,
         var14 + var6 + var5,
         var8,
         var14 + 2.0F * (var6 + var5),
         var8,
         var20,
         var20 > 0.0F ? Math.min(var7, 224.0F) : 0.0F
      );
   }

   private float scrollFrame(float var1, float var2) {
      float var3 = this.animate(var1, var2, 21.0F);
      return Math.abs(var3 - var2) < 0.09F ? var2 : var3;
   }

   private void drawPopFrame(Canvas canvas) {
      this.updateAnimations();
      if (!this.completeCloseWhenReady()) {
         float var2 = this.logicalWidth();
         float var3 = this.logicalHeight();
         canvas.save();
         canvas.scale(this.activeScale, this.activeScale);
         if (prism()) {
            PrismStyle.backdrop(canvas, var2, var3, this.pointerX, this.pointerY, true, this.day());
         } else {
            SkijaUi.fill(canvas, 0.0F, 0.0F, var2 + 1.0F, var3 + 1.0F, multiplyAlpha(BACKDROP, smooth(this.introProgress)));
         }

         canvas.save();
         if (this.closing) {
            float var4 = lerp(0.16F, 1.0F, smooth(this.introProgress));
            canvas.translate(var2 * 0.5F, var3 * 0.5F);
            canvas.scale(var4, var4);
            canvas.translate(-var2 * 0.5F, -var3 * 0.5F);
         }

         if (prism()) {
            this.drawPrismTabs(canvas);
         } else {
            this.renderRing(canvas, var2, var3);
         }

         if (this.selectedCategory != null) {
            PopClickGuiScreen.PopLayout popLayout = this.layout(var2, var3);
            if (prism() && !this.settingsRequested && !this.singleColumn() && this.departingWidth > 0.0F && this.settingsProgress > 0.01F) {
               float var5 = smooth(this.settingsProgress);
               PrismStyle.panelGlass(
                  canvas,
                  this.departingX + (1.0F - var5) * 8.0F,
                  this.departingY,
                  this.departingWidth,
                  this.departingHeight,
                  9.0F,
                  -1.0F,
                  -1.0F,
                  var5,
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
            this.drawPopLogo(canvas, var2 * 0.5F, var3 * 0.5F, smooth(this.introProgress));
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

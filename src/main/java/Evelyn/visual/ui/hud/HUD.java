package Evelyn.visual.ui.hud;

import Evelyn.visual.module.Category;
import Evelyn.visual.module.Module;
import Evelyn.visual.module.modules.render.TeamViewer;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.setting.settings.ColorSetting;
import Evelyn.visual.setting.settings.EnumSetting;
import com.google.gson.JsonObject;
import java.awt.Color;
import java.util.List;

public final class HUD extends Module {
   public static final HUD INSTANCE = new HUD();
   public final EnumSetting<HUD.ColorMode> colorMode = this.add(new EnumSetting<>("Color Mode", HUD.ColorMode.RAINBOW));
   public final ColorSetting mainColor = this.add(
      new ColorSetting("Main Color", Color.getHSBColor(0.53F, 1.0F, 1.0F))
   );
   public final ColorSetting secondColor = this.add(
      new ColorSetting("Second Color", Color.getHSBColor(0.83F, 1.0F, 1.0F))
         .visibleWhen(() -> this.colorMode.is(HUD.ColorMode.FADE))
   );
   public final BooleanSetting whiteMode = this.add(new BooleanSetting("White Mode", false));
   public final BooleanSetting watermark = this.control("Watermark", true, WatermarkHUD.INSTANCE);
   public final BooleanSetting arrayList = this.control("Array List", true, ModuleListHUD.INSTANCE);
   public final BooleanSetting fps = this.control("FPS", false, FPSHUD.INSTANCE);
   public final BooleanSetting bps = this.control("BPS", false, BPSHUD.INSTANCE);
   public final BooleanSetting coordinates = this.control("Coordinates", false, CoordinatesHUD.INSTANCE);
   public final BooleanSetting inventory = this.control("Inventory", false, InventoryHUD.INSTANCE);
   public final BooleanSetting keybindOverlay = this.control("Keybind Overlay", false, KeybindOverlayHUD.INSTANCE);
   public final BooleanSetting potion = this.control("Potion", false, PotionHUD.INSTANCE);
   public final BooleanSetting radar = this.control("Radar", false, RadarHUD.INSTANCE);
   public final BooleanSetting teamViewer = this.control("Team Viewer", false, TeamViewer.INSTANCE);
   public final BooleanSetting scaffoldBlocks = this.control("Scaffold Blocks", false, ScaffoldBlockHUD.INSTANCE);
   public final BooleanSetting scoreboard = this.control("Scoreboard", false, ScoreboardHUD.INSTANCE);
   public final BooleanSetting musicLyrics = this.control("Music Lyrics", false, MusicLyricsHUD.INSTANCE).displayAs("Music HUD");
   public final BooleanSetting notifications = this.control("Notifications", true, Notifications.INSTANCE);
   private boolean synchronizing;

   @Override
   public String name() {
      return "NEW " + super.name();
   }

   @Override
   public String displayName() {
      return "NEW " + super.displayName();
   }

   @Override
   public JsonObject toJson() {
      if (this.isEnabled()) {
         this.captureChildStates();
      }

      return super.toJson();
   }

   private HUD() {
      super("HUD", Category.MISC);
      this.setEnabled(true);
   }

   private BooleanSetting control(String text, boolean var2, EpsilonHudModule epsilonHudModule) {
      return this.add(new BooleanSetting(text, var2).onChange(var2x -> {
         if (!this.synchronizing && this.isEnabled()) {
            epsilonHudModule.setEnabled(var2x);
         }
      }));
   }

   @Override
   protected void onEnable() {
      this.applyControls();
   }

   @Override
   protected void onDisable() {
      disableHudModules();
   }

   public void reconcileAfterConfigLoad(boolean var1) {
      if (var1) {
         if (this.isEnabled()) {
            this.applyControls();
         } else {
            disableHudModules();
         }
      } else {
         this.captureChildStates();
         if (this.isEnabled()) {
            this.applyControls();
         } else {
            this.setEnabled(true);
         }
      }
   }

   public void captureChildStates() {
      this.synchronizing = true;

      try {
         this.watermark.set(WatermarkHUD.INSTANCE.isEnabled());
         this.arrayList.set(ModuleListHUD.INSTANCE.isEnabled());
         this.fps.set(FPSHUD.INSTANCE.isEnabled());
         this.bps.set(BPSHUD.INSTANCE.isEnabled());
         this.coordinates.set(CoordinatesHUD.INSTANCE.isEnabled());
         this.inventory.set(InventoryHUD.INSTANCE.isEnabled());
         this.keybindOverlay.set(KeybindOverlayHUD.INSTANCE.isEnabled());
         this.potion.set(PotionHUD.INSTANCE.isEnabled());
         this.radar.set(RadarHUD.INSTANCE.isEnabled());
         this.teamViewer.set(TeamViewer.INSTANCE.isEnabled());
         this.scaffoldBlocks.set(ScaffoldBlockHUD.INSTANCE.isEnabled());
         this.scoreboard.set(ScoreboardHUD.INSTANCE.isEnabled());
         this.musicLyrics.set(MusicLyricsHUD.INSTANCE.isEnabled());
         this.notifications.set(Notifications.INSTANCE.isEnabled());
      } finally {
         this.synchronizing = false;
      }
   }

   public BooleanSetting componentSetting(Module module) {
      if (module == WatermarkHUD.INSTANCE) {
         return this.watermark;
      } else if (module == ModuleListHUD.INSTANCE) {
         return this.arrayList;
      } else if (module == FPSHUD.INSTANCE) {
         return this.fps;
      } else if (module == BPSHUD.INSTANCE) {
         return this.bps;
      } else if (module == CoordinatesHUD.INSTANCE) {
         return this.coordinates;
      } else if (module == InventoryHUD.INSTANCE) {
         return this.inventory;
      } else if (module == KeybindOverlayHUD.INSTANCE) {
         return this.keybindOverlay;
      } else if (module == PotionHUD.INSTANCE) {
         return this.potion;
      } else if (module == RadarHUD.INSTANCE) {
         return this.radar;
      } else if (module == TeamViewer.INSTANCE) {
         return this.teamViewer;
      } else if (module == ScaffoldBlockHUD.INSTANCE) {
         return this.scaffoldBlocks;
      } else if (module == ScoreboardHUD.INSTANCE) {
         return this.scoreboard;
      } else if (module == MusicLyricsHUD.INSTANCE) {
         return this.musicLyrics;
      } else {
         return module == Notifications.INSTANCE ? this.notifications : null;
      }
   }

   public List<EpsilonHudModule> components() {
      return List.of(
         WatermarkHUD.INSTANCE,
         ModuleListHUD.INSTANCE,
         FPSHUD.INSTANCE,
         BPSHUD.INSTANCE,
         CoordinatesHUD.INSTANCE,
         InventoryHUD.INSTANCE,
         KeybindOverlayHUD.INSTANCE,
         PotionHUD.INSTANCE,
         RadarHUD.INSTANCE,
         TeamViewer.INSTANCE,
         ScaffoldBlockHUD.INSTANCE,
         ScoreboardHUD.INSTANCE,
         MusicLyricsHUD.INSTANCE,
         Notifications.INSTANCE
      );
   }

   public void setComponentEnabled(EpsilonHudModule epsilonHudModule, boolean var2) {
      BooleanSetting booleanSetting = this.componentSetting(epsilonHudModule);
      if (booleanSetting != null) {
         booleanSetting.set(var2);
         if (var2 && !this.isEnabled()) {
            this.setEnabled(true);
         }
      }
   }

   private void applyControls() {
      WatermarkHUD.INSTANCE.setEnabled(this.watermark.get());
      ModuleListHUD.INSTANCE.setEnabled(this.arrayList.get());
      FPSHUD.INSTANCE.setEnabled(this.fps.get());
      BPSHUD.INSTANCE.setEnabled(this.bps.get());
      CoordinatesHUD.INSTANCE.setEnabled(this.coordinates.get());
      InventoryHUD.INSTANCE.setEnabled(this.inventory.get());
      KeybindOverlayHUD.INSTANCE.setEnabled(this.keybindOverlay.get());
      PotionHUD.INSTANCE.setEnabled(this.potion.get());
      RadarHUD.INSTANCE.setEnabled(this.radar.get());
      TeamViewer.INSTANCE.setEnabled(this.teamViewer.get());
      ScaffoldBlockHUD.INSTANCE.setEnabled(this.scaffoldBlocks.get());
      ScoreboardHUD.INSTANCE.setEnabled(this.scoreboard.get());
      MusicLyricsHUD.INSTANCE.setEnabled(this.musicLyrics.get());
      Notifications.INSTANCE.setEnabled(this.notifications.get());
   }

   private static void disableHudModules() {
      WatermarkHUD.INSTANCE.setEnabled(false);
      ModuleListHUD.INSTANCE.setEnabled(false);
      FPSHUD.INSTANCE.setEnabled(false);
      BPSHUD.INSTANCE.setEnabled(false);
      CoordinatesHUD.INSTANCE.setEnabled(false);
      InventoryHUD.INSTANCE.setEnabled(false);
      KeybindOverlayHUD.INSTANCE.setEnabled(false);
      PotionHUD.INSTANCE.setEnabled(false);
      RadarHUD.INSTANCE.setEnabled(false);
      TeamViewer.INSTANCE.setEnabled(false);
      ScaffoldBlockHUD.INSTANCE.setEnabled(false);
      ScoreboardHUD.INSTANCE.setEnabled(false);
      MusicLyricsHUD.INSTANCE.setEnabled(false);
      Notifications.INSTANCE.setEnabled(false);
   }

   public int getColor() {
      return this.getColor(0);
   }

   public int getColor(int var1) {
      return this.getColor(var1, 255);
   }

   public int getColor(int var1, int var2) {
      return switch ((HUD.ColorMode)this.colorMode.get()) {
         case RAINBOW -> this.rainbow(var1, var2);
         case FADE -> this.fade(var1, var2);
         case CUSTOM -> this.custom(var2);
      };
   }

   private int custom(int var1) {
      return clampAlpha(var1) << 24 | this.mainColor.argb() & 16777215;
   }

   private int rainbow(int var1, int var2) {
      float[] array = Color.RGBtoHSB(this.mainColor.get().getRed(), this.mainColor.get().getGreen(), this.mainColor.get().getBlue(), null);
      double var4 = Math.ceil(System.currentTimeMillis() - var1 * 110L)
         / 11.0
         % 360.0;
      int var6 = Color.HSBtoRGB((float)(var4 / 360.0), array[1], array[2]);
      return clampAlpha(var2) << 24 | var6 & 16777215;
   }

   private int fade(int var1, int var2) {
      int var3 = this.mainColor.argb();
      int var4 = this.secondColor.argb();
      long var5 = 2000L;
      long var7 = System.currentTimeMillis() - var1 * 110L;
      boolean var9 = Math.floorMod(var7, var5 * 2L) < var5;
      int var10 = var9 ? var3 : var4;
      int var11 = var9 ? var4 : var3;
      float var12 = (float)Math.floorMod(var7, var5) / (float)var5;
      int var13 = interpolate(var10, var11, var12);
      return clampAlpha(var2) << 24 | var13 & 16777215;
   }

   private static int interpolate(int var0, int var1, float var2) {
      float var3 = 1.0F - var2;
      int var4 = (int)((var0 >> 16 & 0xFF) * var3 + (var1 >> 16 & 0xFF) * var2);
      int var5 = (int)((var0 >> 8 & 0xFF) * var3 + (var1 >> 8 & 0xFF) * var2);
      int var6 = (int)((var0 & 0xFF) * var3 + (var1 & 0xFF) * var2);
      return var4 << 16 | var5 << 8 | var6;
   }

   private static int clampAlpha(int var0) {
      return Math.max(0, Math.min(255, var0));
   }

   public enum ColorMode {
      RAINBOW,
      FADE,
      CUSTOM;
   }
}

package Evelyn.visual.module;

import Evelyn.client.FlowerClient;
import Evelyn.client.mod.gui.FlowerClientTitleScreen;
import Evelyn.client.mod.gui.PhobosLoadingScreen;
import Evelyn.client.mod.gui.repository.RepositoryGuiScreen;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.impl.client.ClickGui;
import Evelyn.client.mod.modules.impl.client.HudEditor;
import Evelyn.client.mod.modules.impl.hud.ArrayListHud;
import Evelyn.client.mod.modules.impl.hud.CoordsHud;
import Evelyn.client.mod.modules.impl.hud.FPSHud;
import Evelyn.client.mod.modules.impl.hud.NotificationHud;
import Evelyn.client.mod.modules.impl.hud.PlayerInfo;
import Evelyn.client.mod.modules.impl.hud.PotionHud;
import Evelyn.client.mod.modules.impl.hud.WaterMarkHud;
import Evelyn.client.mod.modules.impl.hud.BackpackContents;
import Evelyn.client.mod.modules.impl.hud.SpeedHud;
import Evelyn.client.mod.modules.impl.misc.KillEffect;
import Evelyn.client.mod.modules.impl.render.ESP;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.visual.config.ConfigManager;
import Evelyn.visual.render.SkijaRenderer;
import Evelyn.visual.ui.clickgui.PopClickGuiScreen;
import Evelyn.visual.ui.clickgui.WindowClickGuiScreen;
import Evelyn.visual.ui.hud.HudEditorScreen;
import Evelyn.visual.ui.screen.MainMenuScreen;
import Evelyn.visual.ui.screen.TitleScreenMode;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class FlowerPortRuntime {
   public static void install(Evelyn.client.core.impl.ModuleManager moduleManager) {
      ModuleManager.INSTANCE.init();
   }

   public static boolean isReplacedHud(Evelyn.client.mod.modules.Module module) {
      if (module.getCategory() == Evelyn.client.mod.modules.Module.Category.HUD) {
         return true;
      }

      Class type = module.getClass();
      return type == WaterMarkHud.class
         || type == ArrayListHud.class
         || type == FPSHud.class
         || type == SpeedHud.class
         || type == CoordsHud.class
         || type == PotionHud.class
         || type == BackpackContents.class
         || type == NotificationHud.class
         || type == PlayerInfo.class;
   }

   public static boolean isLegacyEsp(Evelyn.client.mod.modules.Module module) {
      return module.getClass() == ESP.class;
   }

   public static boolean isLegacyKillEffect(Evelyn.client.mod.modules.Module module) {
      return module.getClass() == KillEffect.class;
   }

   public static boolean isModuleScreen(Object screen) {
      return screen instanceof RepositoryGuiScreen
         || screen instanceof PopClickGuiScreen
         || screen instanceof WindowClickGuiScreen
         || screen instanceof HudEditorScreen;
   }

   public static Screen route(Screen screen) {
      if (!MenuThemes.isMainMenuSetsuna() && screen instanceof MainMenuScreen) {
         return new FlowerClientTitleScreen();
      }

      if (screen instanceof RepositoryGuiScreen) {
         ModuleManager.INSTANCE.init();
         if (!MenuThemes.usesVisualMenu()) {
            if (Minecraft.getInstance().player == null) {
               ClickGui.getInstance().repositoryStyle.alphaValue = 1.0;
            }

            return screen;
         } else {
            HudEditor hudEditor = HudEditor.INSTANCE;
            return hudEditor != null && hudEditor.isOn() ? hudEditor.createThemeScreen() : Evelyn.visual.module.modules.ClickGui.INSTANCE.createScreen(null);
         }
      } else {
         return (screen instanceof FlowerClientTitleScreen || screen instanceof PhobosLoadingScreen)
               && MenuThemes.isMainMenuSetsuna()
               && !TitleScreenMode.isVanilla()
            ? new MainMenuScreen()
            : screen;
      }
   }

   public static void beginFrame(GuiGraphicsExtractor graphics) {
      ModuleManager.INSTANCE.init();
   }

   public static boolean ownsInput() {
      return ModuleManager.INSTANCE.isInitialized();
   }

   public static void updatePressed(int keyCode, boolean pressed) {
      if (keyCode != -1 && keyCode != 0) {
         var legacy = FlowerClient.MODULE;
         var modules = legacy != null ? legacy.getModules() : LocalVisualModules.modules();
         for (Evelyn.client.mod.modules.Module module : modules) {
            for (Setting setting : module.getSettings()) {
               if (setting instanceof BindSetting bindSetting2 && bindSetting2.getValue() == keyCode) {
                  bindSetting2.setPressed(pressed);
               }
            }
         }
      }
   }

   public static void renderModule3D(Evelyn.client.mod.modules.Module module, PoseStack poseStack) {
      if (MenuThemes.isSetsuna() && isLegacyEsp(module) && !SkijaRenderer.hasFailed()) {
         ArrayList list2 = new ArrayList();
         ArrayList list = new ArrayList();

         try {
            for (ColorSetting colorSetting : ((RuntimeVisualAccess)module).evelyn$runtimeColors()) {
               list2.add(colorSetting);
               list.add(colorSetting.booleanValue);
               colorSetting.booleanValue = false;
            }

            module.onRender3D(poseStack);
         } finally {
            for (int index = 0; index < list2.size(); index++) {
               ((ColorSetting)list2.get(index)).booleanValue = (Boolean)list.get(index);
            }
         }
      } else {
         module.onRender3D(poseStack);
      }
   }

   public static boolean shouldRenderLegacyHud(Evelyn.client.mod.modules.Module module) {
      return !(Minecraft.getInstance().screen instanceof HudEditorScreen) || !(module instanceof HudElement);
   }

   public static void renderModule(Evelyn.client.mod.modules.Module module, GuiGraphicsExtractor graphics, float tickDelta) {
      if (shouldRenderLegacyHud(module)) {
         module.onRender2D(graphics, tickDelta);
      }
   }

   public static void legacyFade(RepositoryGuiScreen repositoryGuiScreen, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      if (!MenuThemes.isSetsuna() || SkijaRenderer.hasFailed()) {
         repositoryGuiScreen.extractRenderState(graphics, mouseX, mouseY, delta);
      }
   }

   public static boolean legacyMenuOpen(ClickGui clickGui) {
      return clickGui.isOn() || !MenuThemes.isSetsuna() && Minecraft.getInstance().screen instanceof RepositoryGuiScreen;
   }

   public static void save() {
      ConfigManager.INSTANCE.save();
      if (FlowerClient.CONFIG != null) {
         FlowerClient.CONFIG.save();
      }
   }

   public static LivingEntity validTarget(Entity entity) {
      return entity instanceof LivingEntity target2 && target2.isAlive() && target2 != Minecraft.getInstance().player ? target2 : null;
   }

   public static LivingEntity target() {
      Evelyn.client.core.impl.ModuleManager moduleManager = FlowerClient.MODULE;
      if (moduleManager == null) {
         return null;
      }

      for (Evelyn.client.mod.modules.Module module : moduleManager.getModules()) {
         if (module.isOn() && module.getCategory() == Evelyn.client.mod.modules.Module.Category.Combat) {
            LivingEntity target2 = module.evelyn$runtimeTarget();
            if (target2 != null) {
               return target2;
            }
         }
      }

      return null;
   }
}

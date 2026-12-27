package Evelyn.visual.module.modules.render;

import Evelyn.client.mod.modules.impl.client.HudEditor;
import Evelyn.visual.module.Category;
import Evelyn.visual.module.Module;
import Evelyn.visual.ui.hud.HudEditorScreen;

public final class HudEditorModule extends Module {
   public static final HudEditorModule INSTANCE = new HudEditorModule();

   private HudEditorModule() {
      super("HUD Editor", Category.CLIENT);
      this.setToggleable(false);
   }

   @Override
   protected void onTrigger() {
      HudEditor legacyEditor = HudEditor.INSTANCE;
      if (legacyEditor == null) {
         this.mc.setScreen(new HudEditorScreen());
      } else if (legacyEditor.isOn()) {
         this.mc.setScreen(legacyEditor.createThemeScreen());
      } else {
         legacyEditor.enable();
      }
   }
}

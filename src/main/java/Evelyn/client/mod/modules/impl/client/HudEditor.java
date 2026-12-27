package Evelyn.client.mod.modules.impl.client;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.TickEvent;
import Evelyn.client.mod.gui.repository.RepositoryGuiScreen;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.visual.module.FlowerPortRuntime;
import Evelyn.visual.ui.hud.HudEditorScreen;
import net.minecraft.client.gui.screens.Screen;

public class HudEditor extends Module {
   public static HudEditor INSTANCE;

   public HudEditor() {
      super("HudEditor", "HudEditor", Module.Category.Client);
      this.setChinese("界面编辑器");
      INSTANCE = this;
   }

   public Screen createThemeScreen() {
      return new HudEditorScreen();
   }

   public boolean isEditorScreen(Screen screen) {
      return screen instanceof HudEditorScreen || screen instanceof RepositoryGuiScreen;
   }

   @Override
   public void onEnable() {
      super.onEnable();
      mc.execute(() -> {
         if (this.isOn()) {
            mc.setScreen(this.createThemeScreen());
         }
      });
   }

   @Override
   public void onDisable() {
      super.onDisable();
      if (this.isEditorScreen(mc.screen)) {
         mc.execute(() -> mc.setScreen(null));
      }

      FlowerPortRuntime.save();
   }

   @EventListener
   public void onTick(TickEvent event) {
      if (!this.isEditorScreen(mc.screen)) {
         this.disable();
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "HudEditor";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return super.flowerConfigSettingFieldId(setting);
   }
}

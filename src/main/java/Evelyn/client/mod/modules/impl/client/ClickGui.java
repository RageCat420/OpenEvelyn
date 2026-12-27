package Evelyn.client.mod.modules.impl.client;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.Render2DEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.math.Animation;
import Evelyn.client.mod.gui.repository.RepositoryGuiScreen;
import Evelyn.client.mod.gui.repository.RepositoryGuiStyle;
import Evelyn.client.mod.gui.repository.items.Component;
import Evelyn.client.mod.gui.repository.items.Item;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.visual.module.FlowerPortRuntime;
import Evelyn.visual.module.MenuThemes;

public class ClickGui extends Module {
   private static ClickGui INSTANCE;
   public final RepositoryGuiStyle repositoryStyle;
   private final Animation animation = new Animation();

   public ClickGui() {
      super("ClickGui", Module.Category.Client);
      this.setChinese("点击界面");
      INSTANCE = this;
      this.repositoryStyle = new RepositoryGuiStyle();
      FlowerClient.EVENT_BUS.subscribe(new ClickGui.FadeOut());
      FlowerClient.EVENT_BUS.subscribe(new ClickGui.Q());
      MenuThemes.attach(this);
   }

   public static ClickGui getInstance() {
      return INSTANCE;
   }

   public void prepareRepositoryScreen() {
      for (Component component : RepositoryGuiScreen.getInstance().getComponents()) {
         component.setHeight(18);

         for (Item item : component.getItems()) {
            item.setHeight(10 + this.repositoryStyle.height.getValueInt());
         }
      }
   }

   @Override
   public void onEnable() {
      if (nullCheck()) {
         this.disable();
      } else {
         this.prepareRepositoryScreen();
         mc.setScreen(RepositoryGuiScreen.getInstance());
      }
   }

   @Override
   public void onDisable() {
      if (FlowerPortRuntime.isModuleScreen(mc.screen)) {
         mc.screen.onClose();
      }

      if (this.repositoryStyle.autoSave.getValue()) {
         FlowerClient.save();
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!FlowerPortRuntime.isModuleScreen(mc.screen)) {
         this.disable();
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "ClickGui";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return super.flowerConfigSettingFieldId(setting);
   }

   public final class FadeOut {
      @EventListener(priority = -99999)
      public void onRender2D(Render2DEvent event) {
         boolean open = FlowerPortRuntime.legacyMenuOpen(ClickGui.this) || HudEditor.INSTANCE != null && HudEditor.INSTANCE.isOn();
         ClickGui.this.repositoryStyle.alphaValue = ClickGui.this.repositoryStyle.fade.getValue()
            ? ClickGui.this.animation
               .get(
                  open ? 1.0 : 0.0,
                  ClickGui.this.repositoryStyle.length.getValueInt(),
                  ClickGui.this.repositoryStyle.easing.getValue()
               )
            : (open ? 1.0 : 0.0);
         if (ClickGui.this.repositoryStyle.alphaValue > 0.0 && Wrapper.mc.screen == null) {
            FlowerPortRuntime.legacyFade(RepositoryGuiScreen.getInstance(), event.drawContext, 0, 0, event.tickDelta);
         }
      }
   }

   public final class Q {
      private boolean checked;

      @EventListener
      public void onUpdate(UpdateEvent event) {
         if (!this.checked && Wrapper.mc.level != null && Wrapper.mc.player != null) {
            try {

               this.checked = true;
            } catch (Exception e){
            }
         }
      }
   }
}

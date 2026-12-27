package Evelyn.client.mod.modules.impl.client;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.hud.CoordsHud;
import Evelyn.client.mod.modules.impl.misc.Punctuation;
import Evelyn.client.mod.modules.settings.Setting;

public class StreamerMode extends Module {
   public static StreamerMode INSTANCE;
   private boolean coordsWasEnabled;
   private boolean punctuationWasEnabled;

   public StreamerMode() {
      super("StreamerMode", "Hides location-sensitive information while streaming", Module.Category.Client);
      this.setChinese("直播模式");
      INSTANCE = this;
   }

   public static boolean isActive() {
      return INSTANCE != null && INSTANCE.isOn();
   }

   @Override
   public void onEnable() {
      this.coordsWasEnabled = CoordsHud.INSTANCE != null && CoordsHud.INSTANCE.isOn();
      this.punctuationWasEnabled = Punctuation.INSTANCE != null && Punctuation.INSTANCE.isOn();
      this.hideSensitiveModules();
   }

   @Override
   public void onDisable() {
      boolean enableCoords = this.coordsWasEnabled;
      boolean enablePunctuation = this.punctuationWasEnabled;
      this.coordsWasEnabled = false;
      this.punctuationWasEnabled = false;
      if (enableCoords && CoordsHud.INSTANCE != null && CoordsHud.INSTANCE.isOff()) {
         CoordsHud.INSTANCE.enable();
      }

      if (enablePunctuation && Punctuation.INSTANCE != null && Punctuation.INSTANCE.isOff()) {
         Punctuation.INSTANCE.enable();
      }
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost()) {
         this.hideSensitiveModules();
      }
   }

   public void rememberBlocked(Module module) {
      if (module instanceof CoordsHud) {
         this.coordsWasEnabled = true;
      } else if (module instanceof Punctuation) {
         this.punctuationWasEnabled = true;
      }
   }

   private void hideSensitiveModules() {
      if (CoordsHud.INSTANCE != null && CoordsHud.INSTANCE.isOn()) {
         this.coordsWasEnabled = true;
         CoordsHud.INSTANCE.disable();
      }

      if (Punctuation.INSTANCE != null && Punctuation.INSTANCE.isOn()) {
         this.punctuationWasEnabled = true;
         Punctuation.INSTANCE.disable();
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "StreamerMode";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return super.flowerConfigSettingFieldId(setting);
   }
}

package Evelyn.client.mod.modules.impl.client;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.hud.CoordsHud;
import Evelyn.client.mod.modules.impl.misc.Punctuation;
import Evelyn.client.mod.modules.settings.Setting;

public class StreamerMode extends Module {
   public static StreamerMode INSTANCE;
   private boolean a;
   private boolean b;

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
      this.a = CoordsHud.INSTANCE != null && CoordsHud.INSTANCE.isOn();
      this.b = Punctuation.INSTANCE != null && Punctuation.INSTANCE.isOn();
      this.a();
   }

   @Override
   public void onDisable() {
      boolean enableCoords = this.a;
      boolean enablePunctuation = this.b;
      this.a = false;
      this.b = false;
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
         this.a();
      }
   }

   public void rememberBlocked(Module module) {
      if (module instanceof CoordsHud) {
         this.a = true;
      } else if (module instanceof Punctuation) {
         this.b = true;
      }
   }

   private void a() {
      if (CoordsHud.INSTANCE != null && CoordsHud.INSTANCE.isOn()) {
         this.a = true;
         CoordsHud.INSTANCE.disable();
      }

      if (Punctuation.INSTANCE != null && Punctuation.INSTANCE.isOn()) {
         this.b = true;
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

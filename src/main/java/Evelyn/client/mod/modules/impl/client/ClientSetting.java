package Evelyn.client.mod.modules.impl.client;

import Evelyn.client.api.utils.math.Animation;
import Evelyn.client.api.utils.math.Easing;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import java.awt.Color;

public class ClientSetting extends Module {
   public static final Animation animation = new Animation();
   public static ClientSetting INSTANCE;
   public static final ClientSetting.MainMenuBg DEFAULT_MAIN_MENU_BG = ClientSetting.MainMenuBg.IMAGE;
   public final EnumSetting<ClientSetting.Page> page = this.add(new EnumSetting<>("Page", ClientSetting.Page.Game));
   public final EnumSetting<ClientSetting.MainMenuBg> mainMenuBg = this.add(
      new EnumSetting<ClientSetting.MainMenuBg>("MainMenuBg", DEFAULT_MAIN_MENU_BG, () -> this.page.is(ClientSetting.Page.Gui)) {
         @Override
         public void loadSetting(String value) {
            super.loadSetting("VIDEO".equalsIgnoreCase(value) ? "IMAGE" : value);
         }

         @Override
         public void setEnumValue(String value) {
            super.setEnumValue("VIDEO".equalsIgnoreCase(value) ? "IMAGE" : value);
         }
      }
   );
   public final BooleanSetting lowVersion = this.add(new BooleanSetting("1.12", false, () -> this.page.is(ClientSetting.Page.Game)));
   public final BooleanSetting crawl = this.add(new BooleanSetting("Crawl", true, () -> this.page.is(ClientSetting.Page.Game)));
   public final BooleanSetting rotations = this.add(new BooleanSetting("ShowRotations", true, () -> this.page.is(ClientSetting.Page.Game)).setParent());
   public final BooleanSetting sync = this.add(new BooleanSetting("Sync", false, () -> this.page.is(ClientSetting.Page.Game) && this.rotations.isOpen()));
   public final BooleanSetting titleFix = this.add(new BooleanSetting("TitleFix", true, () -> this.page.is(ClientSetting.Page.Game)));
   public final BooleanSetting fuckFPSLimit = this.add(new BooleanSetting("FuckFPSLimit", true, () -> this.page.is(ClientSetting.Page.Game)));
   private final BooleanSetting booleanSetting = this.add(new BooleanSetting("BlockTickNausea", true, () -> this.page.is(ClientSetting.Page.Game)));
   public final BooleanSetting optimizedCalc = this.add(new BooleanSetting("OptimizedCalc", false, () -> this.page.is(ClientSetting.Page.Game)));
   public final BooleanSetting mioCompatible = this.add(new BooleanSetting("MioCompatible", false, () -> this.page.is(ClientSetting.Page.Game)));
   public final StringSetting prefix = this.add(new StringSetting("Prefix", ";", () -> this.page.is(ClientSetting.Page.Misc)));
   public final BooleanSetting chinese = this.add(new BooleanSetting("Chinese", false, () -> this.page.is(ClientSetting.Page.Misc)));
   public final BooleanSetting debug = this.add(new BooleanSetting("DebugException", true, () -> this.page.is(ClientSetting.Page.Misc)));
   public final BooleanSetting caughtException = this.add(new BooleanSetting("CaughtException", false, () -> this.page.is(ClientSetting.Page.Misc)).setParent());
   public final BooleanSetting log = this.add(new BooleanSetting("Log", true, () -> this.page.is(ClientSetting.Page.Misc) && this.caughtException.isOpen()));
   private final BooleanSetting booleanSetting2 = this.add(new BooleanSetting("HotbarAnim", true, () -> this.page.is(ClientSetting.Page.Gui)));
   public final SliderSetting hotbarTime = this.add(new SliderSetting("HotbarTime", 100, 0, 1000, () -> this.page.is(ClientSetting.Page.Gui)));
   public final EnumSetting<Easing> animEase = this.add(new EnumSetting<>("AnimEase", Easing.CubicInOut, () -> this.page.is(ClientSetting.Page.Gui)));
   public final BooleanSetting darkening = this.add(new BooleanSetting("Darkening", true, () -> this.page.is(ClientSetting.Page.Gui)));
   public final StringSetting hackName = this.add(new StringSetting("Notification", "[Lyrae]", () -> this.page.getValue() == ClientSetting.Page.Notification));
   public final ColorSetting color = this.add(new ColorSetting("Color", new Color(255, 38, 38), () -> this.page.getValue() == ClientSetting.Page.Notification));
   public final EnumSetting<ClientSetting.Style> messageStyle = this.add(
      new EnumSetting<>("Style", ClientSetting.Style.Mio, () -> this.page.getValue() == ClientSetting.Page.Notification)
   );
   public final BooleanSetting toggle = this.add(
      new BooleanSetting("ModuleToggle", true, () -> this.page.getValue() == ClientSetting.Page.Notification).setParent()
   );
   public final BooleanSetting onlyOne = this.add(
      new BooleanSetting("OnlyOne", false, () -> this.page.getValue() == ClientSetting.Page.Notification && this.toggle.isOpen())
   );
   public final BooleanSetting banner = this.add(
      new BooleanSetting("ToggleBanner", true, () -> this.page.getValue() == ClientSetting.Page.Notification).setParent()
   );
   public final EnumSetting<ClientSetting.BannerStyle> bannerStyle = this.add(
      new EnumSetting<>("BannerStyle", ClientSetting.BannerStyle.iOS, () -> this.page.getValue() == ClientSetting.Page.Notification && this.banner.isOpen())
   );
   public final EnumSetting<ClientSetting.StackDir> bannerStack = this.add(
      new EnumSetting<>("BannerStack", ClientSetting.StackDir.Down, () -> this.page.getValue() == ClientSetting.Page.Notification && this.banner.isOpen())
   );
   public final SliderSetting bannerFade = this.add(
      new SliderSetting("BannerFade", 160, 0, 1000, () -> this.page.getValue() == ClientSetting.Page.Notification && this.banner.isOpen())
   );
   public final SliderSetting bannerHold = this.add(
      new SliderSetting("BannerHold", 1000, 0, 3000, () -> this.page.getValue() == ClientSetting.Page.Notification && this.banner.isOpen())
   );
   public final BooleanSetting bannerSound = this.add(
      new BooleanSetting("BannerSound", true, () -> this.page.getValue() == ClientSetting.Page.Notification && this.banner.isOpen()).setParent()
   );
   public final SliderSetting bannerSoundPitch = this.add(
      new SliderSetting(
         "BannerPitch",
         1.0,
         0.5,
         2.0,
         0.05,
         () -> this.page.getValue() == ClientSetting.Page.Notification && this.banner.isOpen() && this.bannerSound.getValue()
      )
   );
   public final BooleanSetting keepHistory = this.add(new BooleanSetting("KeepHistory", true, () -> this.page.getValue() == ClientSetting.Page.ChatHud));
   public final BooleanSetting infiniteChat = this.add(new BooleanSetting("InfiniteChat", true, () -> this.page.getValue() == ClientSetting.Page.ChatHud));
   public final BooleanSetting hideIndicator = this.add(new BooleanSetting("HideIndicator", true, () -> this.page.getValue() == ClientSetting.Page.ChatHud));
   public final SliderSetting animationTime = this.add(
      new SliderSetting("AnimationTime", 300, 0, 1000, () -> this.page.getValue() == ClientSetting.Page.ChatHud)
   );
   public final EnumSetting<Easing> ease = this.add(new EnumSetting<>("Ease", Easing.CubicInOut, () -> this.page.getValue() == ClientSetting.Page.ChatHud));
   public final SliderSetting animateOffset = this.add(new SliderSetting("Offset", -40, -200, 100, () -> this.page.getValue() == ClientSetting.Page.ChatHud));
   public final BooleanSetting fade = this.add(new BooleanSetting("Fade", true, () -> this.page.getValue() == ClientSetting.Page.ChatHud));
   public final BooleanSetting chatFrame = this.add(new BooleanSetting("ChatFrame", true, () -> this.page.getValue() == ClientSetting.Page.ChatHud).setParent());
   public final BooleanSetting chatDynamicWidth = this.add(
      new BooleanSetting("DynamicWidth", true, () -> this.page.getValue() == ClientSetting.Page.ChatHud && this.chatFrame.isOpen())
   );
   public final SliderSetting chatFrameRadius = this.add(
      new SliderSetting(
         "FrameRadius",
         4.0,
         0.0,
         8.0,
         0.5,
         () -> this.page.getValue() == ClientSetting.Page.ChatHud && this.chatFrame.isOpen()
      )
   );
   public final ColorSetting chatFrameColor = this.add(
      new ColorSetting("FrameColor", new Color(9, 15, 20, 155), () -> this.page.getValue() == ClientSetting.Page.ChatHud && this.chatFrame.isOpen())
   );
   public final ColorSetting chatBorderColor = this.add(
      new ColorSetting("FrameBorder", new Color(88, 206, 218, 105), () -> this.page.getValue() == ClientSetting.Page.ChatHud && this.chatFrame.isOpen())
   );

   public ClientSetting() {
      super("ClientSetting", Module.Category.Client);
      this.setChinese("客户端设置");
      INSTANCE = this;
   }

   public boolean portalGui() {
      return this.isOn() && this.booleanSetting.getValue();
   }

   public boolean hotbar() {
      return this.isOn() && this.booleanSetting2.getValue();
   }

   @Override
   public void enable() {
      this.state = true;
   }

   @Override
   public void disable() {
      this.state = true;
   }

   @Override
   public boolean isOn() {
      return true;
   }

   @Override
   public String flowerConfigClassId() {
      return "ClientSetting";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.page == setting) {
         return "page";
      } else if (this.mainMenuBg == setting) {
         return "mainMenuBg";
      } else if (this.lowVersion == setting) {
         return "lowVersion";
      } else if (this.crawl == setting) {
         return "crawl";
      } else if (this.rotations == setting) {
         return "rotations";
      } else if (this.sync == setting) {
         return "sync";
      } else if (this.titleFix == setting) {
         return "titleFix";
      } else if (this.fuckFPSLimit == setting) {
         return "fuckFPSLimit";
      } else if (this.booleanSetting == setting) {
         return "portalGui";
      } else if (this.optimizedCalc == setting) {
         return "optimizedCalc";
      } else if (this.mioCompatible == setting) {
         return "mioCompatible";
      } else if (this.prefix == setting) {
         return "prefix";
      } else if (this.chinese == setting) {
         return "chinese";
      } else if (this.debug == setting) {
         return "debug";
      } else if (this.caughtException == setting) {
         return "caughtException";
      } else if (this.log == setting) {
         return "log";
      } else if (this.booleanSetting2 == setting) {
         return "hotbar";
      } else if (this.hotbarTime == setting) {
         return "hotbarTime";
      } else if (this.animEase == setting) {
         return "animEase";
      } else if (this.darkening == setting) {
         return "darkening";
      } else if (this.hackName == setting) {
         return "hackName";
      } else if (this.color == setting) {
         return "color";
      } else if (this.messageStyle == setting) {
         return "messageStyle";
      } else if (this.toggle == setting) {
         return "toggle";
      } else if (this.onlyOne == setting) {
         return "onlyOne";
      } else if (this.banner == setting) {
         return "banner";
      } else if (this.bannerStyle == setting) {
         return "bannerStyle";
      } else if (this.bannerStack == setting) {
         return "bannerStack";
      } else if (this.bannerFade == setting) {
         return "bannerFade";
      } else if (this.bannerHold == setting) {
         return "bannerHold";
      } else if (this.bannerSound == setting) {
         return "bannerSound";
      } else if (this.bannerSoundPitch == setting) {
         return "bannerSoundPitch";
      } else if (this.keepHistory == setting) {
         return "keepHistory";
      } else if (this.infiniteChat == setting) {
         return "infiniteChat";
      } else if (this.hideIndicator == setting) {
         return "hideIndicator";
      } else if (this.animationTime == setting) {
         return "animationTime";
      } else if (this.ease == setting) {
         return "ease";
      } else if (this.animateOffset == setting) {
         return "animateOffset";
      } else if (this.fade == setting) {
         return "fade";
      } else if (this.chatFrame == setting) {
         return "chatFrame";
      } else if (this.chatDynamicWidth == setting) {
         return "chatDynamicWidth";
      } else if (this.chatFrameRadius == setting) {
         return "chatFrameRadius";
      } else if (this.chatFrameColor == setting) {
         return "chatFrameColor";
      } else {
         return this.chatBorderColor == setting ? "chatBorderColor" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum BannerStyle {
      iOS,
      Classic;
   }

   public enum MainMenuBg {
      SHADER,
      IMAGE,
      PHOBOS;
   }

   public enum Page {
      Game,
      Gui,
      Misc,
      Notification,
      ChatHud;
   }

   public enum StackDir {
      Down,
      Up;
   }

   public enum Style {
      Mio,
      Nami,
      Debug,
      Lowercase,
      Normal,
      Future,
      Earth,
      Moon,
      Melon,
      Chinese,
      None;
   }
}

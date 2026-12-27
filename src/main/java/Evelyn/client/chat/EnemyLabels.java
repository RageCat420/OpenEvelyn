package Evelyn.client.chat;

import Evelyn.client.FlowerClient;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class EnemyLabels {
   public static final String DEFAULT_PREFIX = "[野狗]";
   public static final int DEFAULT_COLOR = 16733525;
   private static StringSetting prefix;
   private static ColorSetting color;
   private static BooleanSetting tab;
   private static BooleanSetting nameTags;
   private static BooleanSetting tabTop;
   private static Module extraTab;
   private static SliderSetting extraSize;
   private static boolean bound;
   private static long lastTry;

   private EnemyLabels() {
   }

   private static void bind() {
      if (!bound && FlowerClient.MODULE != null) {
         long now = System.currentTimeMillis();
         if (now - lastTry >= 1000L) {
            lastTry = now;
            boolean hasDog = false;

            for (Module module : FlowerClient.MODULE.getModules()) {
               if ("ExtraTab".equals(module.getName())) {
                  extraTab = module;

                  for (Setting setting : module.getSettings()) {
                     if ("Size".equals(setting.getName()) && setting instanceof SliderSetting sliderSetting) {
                        extraSize = sliderSetting;
                     }
                  }
               } else if ("Dog".equals(module.getName())) {
                  hasDog = true;

                  for (Setting setting2 : module.getSettings()) {
                     String text = setting2.getName();
                     if ("Prefix".equals(text) && setting2 instanceof StringSetting stringSetting) {
                        prefix = stringSetting;
                     } else if ("Color".equals(text) && setting2 instanceof ColorSetting colorSetting) {
                        color = colorSetting;
                     } else if ("Tab".equals(text) && setting2 instanceof BooleanSetting booleanSetting2) {
                        tab = booleanSetting2;
                     } else if ("NameTags".equals(text) && setting2 instanceof BooleanSetting booleanSetting3) {
                        nameTags = booleanSetting3;
                     } else if ("TabTop".equals(text) && setting2 instanceof BooleanSetting booleanSetting) {
                        tabTop = booleanSetting;
                     }
                  }
               }
            }

            bound = hasDog;
         }
      }
   }

   public static boolean isEnemy(String text) {
      return text != null && FlowerClient.DOG != null && FlowerClient.DOG.contains(text)
         ? FlowerClient.FRIEND == null || !FlowerClient.FRIEND.isFriend(text)
         : false;
   }

   public static String label() {
      bind();
      String text = prefix == null ? "[野狗]" : prefix.getValue();
      text = text == null ? "" : text.strip();
      return text.isEmpty() ? "" : text + " ";
   }

   public static int rgb() {
      bind();
      return color != null && color.getValue() != null ? color.getValue().getRGB() & 16777215 : 16733525;
   }

   private static boolean tabOn() {
      bind();
      return tab == null || tab.getValue();
   }

   private static boolean nameTagsOn() {
      bind();
      return nameTags == null || nameTags.getValue();
   }

   private static boolean tabTopOn() {
      bind();
      return tabTop == null || tabTop.getValue();
   }

   public static int tabRank(String text) {
      if (isEnemy(text)) {
         return 0;
      } else {
         return FlowerClient.FRIEND != null && text != null && FlowerClient.FRIEND.isFriend(text) ? 1 : 2;
      }
   }

   public static boolean sortTab(CallbackInfoReturnable<List<PlayerInfo>> callbackInfoReturnable, Comparator<PlayerInfo> comparator2) {
      if (callbackInfoReturnable != null && comparator2 != null && tabTopOn()) {
         Minecraft client = Minecraft.getInstance();
         if (client.player != null && client.player.connection != null) {
            long extraSize2 = extraTab != null && extraTab.isOn() && extraSize != null ? Math.max(1, extraSize.getValueInt()) : 80L;
            IdentityHashMap<PlayerInfo, Integer> map = new IdentityHashMap<>();

            for (PlayerInfo info : client.player.connection.getListedOnlinePlayers()) {
               map.put(info, info.getProfile() == null ? 2 : tabRank(info.getProfile().name()));
            }

            Comparator<PlayerInfo> comparator = Comparator.<PlayerInfo>comparingInt(map::get).thenComparing(comparator2);
            callbackInfoReturnable.setReturnValue(map.keySet().stream().sorted(comparator).limit(extraSize2).toList());
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean decorateTab(PlayerInfo info, CallbackInfoReturnable<Component> callbackInfoReturnable) {
      if (info != null && info.getProfile() != null && callbackInfoReturnable != null) {
         String text2 = info.getProfile().name();
         if (isEnemy(text2) && tabOn()) {
            Component component = (Component)callbackInfoReturnable.getReturnValue();
            String text = component != null ? component.getString() : text2;
            callbackInfoReturnable.setReturnValue(Component.literal(label() + text).withColor(rgb()));
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean hasNameTagPrefix(String text) {
      return isEnemy(text) && nameTagsOn();
   }

   public static String nameTagPrefix(String text) {
      return label();
   }

   public static boolean hasNameTagColor(Player targetPlayer) {
      return targetPlayer != null && isEnemy(targetPlayer.getGameProfile().name()) && nameTagsOn();
   }

   public static int nameTagColor(Player targetPlayer) {
      return 0xFF000000 | rgb();
   }
}

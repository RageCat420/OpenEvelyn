package Evelyn.api.core.impl;

import Evelyn.api.gui.fonts.FontRenderer;
import Evelyn.api.gui.fonts.MinecraftFontRenderer;
import Evelyn.client.mod.modules.impl.client.Fonts;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.NotNull;

public class FontManager {
   public static final float NOTIF_TITLE_SIZE = 14.0F;
   public static final float NOTIF_MSG_SIZE = 11.0F;
   public static final String ICON_DISABLED = "-";
   public static final String ICON_ENABLED = "+";
   private static final ConcurrentHashMap<String, FontRenderer> cache = new ConcurrentHashMap<>();
   @Deprecated
   public static FontRenderer ui;
   @Deprecated
   public static FontRenderer small;
   @Deprecated
   public static FontRenderer icon;
   @Deprecated
   public static FontRenderer iconn;
   @Deprecated
   public static FontRenderer misans;
   @Deprecated
   public static FontRenderer artist;

   public static void init() {
      refresh();
   }

   @NotNull
   private static FontRenderer renderer(float size, boolean offset) {
      return cache.computeIfAbsent(size + "_" + offset, key -> new MinecraftFontRenderer(size, offset));
   }

   @NotNull
   public static FontRenderer get() {
      return get(getSize());
   }

   @NotNull
   public static FontRenderer get(float size) {
      return renderer(size, true);
   }

   @NotNull
   public static FontRenderer getSmall() {
      return get(6.0F);
   }

   @NotNull
   public static FontRenderer getIcon() {
      return getIconFont(8.0F);
   }

   @NotNull
   public static FontRenderer getIconFont(float size) {
      return renderer(size, false);
   }

   @NotNull
   public static FontRenderer getIconNewFont(float size) {
      return renderer(size, false);
   }

   @NotNull
   public static FontRenderer getNotificationTitleFont() {
      return getNotificationFont(14.0F);
   }

   @NotNull
   public static FontRenderer getNotificationMessageFont() {
      return getNotificationFont(11.0F);
   }

   @NotNull
   public static FontRenderer getNotificationFont(float size) {
      return renderer(size, false);
   }

   @NotNull
   public static FontRenderer getMiSansFont(float size) {
      return renderer(size, false);
   }

   @NotNull
   public static FontRenderer getHywFont(float size) {
      return renderer(size, false);
   }

   @NotNull
   public static FontRenderer getCustomOtfFont(float size) {
      return renderer(size, false);
   }

   @NotNull
   public static FontRenderer getOxaniumFont(float size) {
      return renderer(size, false);
   }

   @NotNull
   public static FontRenderer getOrbitronFont(float size) {
      return renderer(size, false);
   }

   @NotNull
   public static FontRenderer getArtistFont(float size) {
      return renderer(size, false);
   }

   public static boolean isCustom() {
      return false;
   }

   @NotNull
   public static Fonts.FontMode getMode() {
      return Fonts.FontMode.MINECRAFT;
   }

   public static float getSize() {
      return Fonts.INSTANCE == null ? 8.0F : Fonts.INSTANCE.size.getValueFloat();
   }

   public static float getWidth(String text) {
      Minecraft mc = Minecraft.getInstance();
      if (text == null) {
         return 0.0F;
      } else {
         return mc.font == null ? text.length() * 6.0F : mc.font.width(text);
      }
   }

   public static float getFontHeight() {
      Minecraft mc = Minecraft.getInstance();
      return mc.font == null ? 9.0F : 9.0F;
   }

   public static float getFontHeight(String text) {
      return getFontHeight() * (text == null ? 1 : text.split("\n", -1).length);
   }

   public static void refresh() {
      clearCache();
      ui = get();
      small = getSmall();
      icon = getIcon();
      iconn = getIconNewFont(8.0F);
      misans = ui;
      artist = null;
   }

   public static void clearCache() {
      cache.clear();
   }
}

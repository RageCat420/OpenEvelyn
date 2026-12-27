package Evelyn.client.mod.spearfix;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SpearFix {
   public static final String MOD_ID = "spearfix";
   public static final Logger LOGGER = LoggerFactory.getLogger("spearfix");
   private static final Map<Item, String> SWORD_TO_SPEAR_TYPE = new HashMap<>();
   private static final String NOSLOW_KEY = "noslow";
   private static boolean noslowEnabled = true;
   private static boolean loaded;

   private SpearFix() {
   }

   public static void init() {
      load();
      LOGGER.info("[SpearFix] Embedded spear compatibility loaded");
   }

   public static boolean isNoslowEnabled() {
      return noslowEnabled;
   }

   public static void setNoslowEnabled(boolean enabled) {
      noslowEnabled = enabled;
      save();
   }

   public static boolean isRemappedSpear(ItemStack stack) {
      return stack != null && !stack.is(ItemTags.SPEARS) && getSpearType(stack) != null;
   }

   public static String getSpearType(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         String customName = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
         if (!isSpearName(customName)) {
            return null;
         } else {
            String type = SWORD_TO_SPEAR_TYPE.get(stack.getItem());
            if (type != null) {
               return type;
            } else if (customName.contains("copper")) {
               return "copper";
            } else if (customName.contains("wooden") || customName.contains("wood") || customName.contains("木")) {
               return "wooden";
            } else if (customName.contains("golden") || customName.contains("gold") || customName.contains("金")) {
               return "golden";
            } else if (customName.contains("stone") || customName.contains("石")) {
               return "stone";
            } else if (customName.contains("iron") || customName.contains("铁")) {
               return "iron";
            } else if (customName.contains("diamond") || customName.contains("钻石")) {
               return "diamond";
            } else {
               return !customName.contains("netherite") && !customName.contains("下界合金") ? "diamond" : "netherite";
            }
         }
      } else {
         return null;
      }
   }

   private static boolean isSpearName(String customName) {
      return customName.contains("spear") || customName.contains("长矛") || customName.contains("矛");
   }

   public static boolean shouldBypassUseSlowdown(ItemStack stack) {
      return noslowEnabled && isSpear(stack);
   }

   private static void load() {
      if (!loaded) {
         loaded = true;
         Path path = configPath();
         Properties properties = new Properties();
         if (Files.exists(path)) {
            try (InputStream input = Files.newInputStream(path)) {
               properties.load(input);
            } catch (IOException e) {
               LOGGER.warn("[SpearFix] Failed to load config, using defaults", e);
            }
         }

         noslowEnabled = Boolean.parseBoolean(properties.getProperty("noslow", Boolean.toString(noslowEnabled)));
         save();
      }
   }

   private static void save() {
      Path path = configPath();
      Properties properties = new Properties();
      properties.setProperty("noslow", Boolean.toString(noslowEnabled));

      try {
         Files.createDirectories(path.getParent());

         try (OutputStream output = Files.newOutputStream(path)) {
            properties.store(output, "FlowerClient embedded SpearFix config");
         }
      } catch (IOException e) {
         LOGGER.warn("[SpearFix] Failed to save config", e);
      }
   }

   private static Path configPath() {
      return Minecraft.getInstance().gameDirectory.toPath().resolve("alien").resolve("cfg").resolve("spearfix.properties");
   }

   public static boolean isSpear(ItemStack stack) {
      return stack != null && !stack.isEmpty() && (stack.is(ItemTags.SPEARS) || isRemappedSpear(stack));
   }

   static {
      SWORD_TO_SPEAR_TYPE.put(Items.WOODEN_SWORD, "wooden");
      SWORD_TO_SPEAR_TYPE.put(Items.GOLDEN_SWORD, "golden");
      SWORD_TO_SPEAR_TYPE.put(Items.STONE_SWORD, "stone");
      SWORD_TO_SPEAR_TYPE.put(Items.IRON_SWORD, "iron");
      SWORD_TO_SPEAR_TYPE.put(Items.DIAMOND_SWORD, "diamond");
      SWORD_TO_SPEAR_TYPE.put(Items.NETHERITE_SWORD, "netherite");
   }
}

package Evelyn.visual;

import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Setsuna {
   public static final String MOD_ID = "setsuna";
   public static final String NAME = "Evelyn";
   public static final String VERSION = "26.1";
   public static final String DEVELOPER = "Flower";
   public static final Logger LOGGER = LoggerFactory.getLogger("Flower-Setsuna-Visual");

   public static Minecraft mc() {
      return Minecraft.getInstance();
   }
}

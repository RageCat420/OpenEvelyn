package Evelyn.client.core;

import java.io.File;
import java.io.IOException;
import net.minecraft.client.Minecraft;

public class Manager {
   public static final Minecraft mc = Minecraft.getInstance();
   private static volatile File configurationFolder;

   public static File getFile(String text) {
      return new File(getFolder(), text);
   }

   public static File getFolder() {
      File file = configurationFolder;
      if (file != null) {
         return file;
      }

      synchronized (Manager.class) {
         if (configurationFolder == null) {
            try {
               configurationFolder = EvelynConfigDirectory.resolve(mc.gameDirectory.toPath()).toFile();
               EvelynConfigDirectory.ImportReport importReport = EvelynConfigDirectory.lastImportReport();
               if (importReport.failures() != 0) {
                  System.err
                     .println(
                        "[Evelyn/Config] Legacy import incomplete; existing configuration remains usable. Retry on next launch. Failures: " + importReport.failures()
                     );
               }
            } catch (IOException error) {
               throw new IllegalStateException("Cannot prepare Evelyn configuration directory", error);
            }
         }

         return configurationFolder;
      }
   }
}

package Evelyn.client.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

public final class ConfigReaders {
   private ConfigReaders() {
   }

   public static List<String> readLines(InputStream inputStream, Charset charset) throws IOException {
      BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, charset));
      try {
         List<String> lines = new ArrayList<>();
         String line;
         while ((line = reader.readLine()) != null) {
            lines.add(line);
         }
         return ConfigMigration.compatible(lines);
      } finally {
         reader.close();
      }
   }
}

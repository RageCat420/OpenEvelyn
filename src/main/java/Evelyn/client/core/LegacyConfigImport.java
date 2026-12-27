package Evelyn.client.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.stream.Stream;

public final class LegacyConfigImport {
   private LegacyConfigImport() {
   }

   public static synchronized Path resolve(Path gameDirectory) throws IOException {
      Path root = gameDirectory.toAbsolutePath().normalize();
      Path destination = root.resolve("flower");
      Path legacy = root.resolve("lyrae");
      Path marker = destination.resolve(".legacy-imported");
      Files.createDirectories(destination);
      if (!Files.exists(marker, LinkOption.NOFOLLOW_LINKS) && Files.isDirectory(legacy, LinkOption.NOFOLLOW_LINKS)) {
         try (Stream<Path> entries = Files.walk(legacy)) {
            for (Path entry : entries.toList()) {
               if (!Files.isSymbolicLink(entry)) {
                  Path target = destination.resolve(legacy.relativize(entry)).normalize();
                  if (!target.startsWith(destination)) {
                     throw new IOException("Invalid legacy configuration path");
                  }

                  if (Files.isDirectory(entry, LinkOption.NOFOLLOW_LINKS)) {
                     Files.createDirectories(target);
                  } else if (Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS) && !Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
                     Files.copy(entry, target);
                  }
               }
            }
         }

         Files.writeString(marker, "Imported existing Lyrae configuration without replacing files.\n", StandardOpenOption.CREATE_NEW);
         return destination;
      } else {
         return destination;
      }
   }
}

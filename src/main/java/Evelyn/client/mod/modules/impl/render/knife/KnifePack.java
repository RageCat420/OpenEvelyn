package Evelyn.client.mod.modules.impl.render.knife;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.Closeable;
import java.io.DataInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class KnifePack implements Closeable {
   public static final String FILE = "blockdelta-config-assets.zip";
   private static final int LARGEST = 67108864;
   private final ZipFile zip;
   private final Path folder;
   private final String root;

   private KnifePack(ZipFile zipFile, Path path, String text) {
      this.zip = zipFile;
      this.folder = path;
      this.root = text;
   }

   public static Path home(Path path) {
      return path.resolve("config").resolve("model");
   }

   public static KnifePack find(Path path3) {
      for (Path path : new Path[]{home(path3), path3.resolve("config"), path3}) {
         KnifePack knifePack2 = openFolder(path);
         if (knifePack2 == null) {
            knifePack2 = openZip(path.resolve("blockdelta-config-assets.zip"));
         }

         if (knifePack2 != null) {
            return knifePack2;
         }
      }

      ArrayList<Path> list = new ArrayList<>();

      try (DirectoryStream<Path> directoryStream = Files.newDirectoryStream(home(path3), "*.zip")) {
         directoryStream.forEach(list::add);
      } catch (IOException | RuntimeException error) {
         return null;
      }

      for (Path path2 : list) {
         KnifePack knifePack = openZip(path2);
         if (knifePack != null) {
            return knifePack;
         }
      }

      return null;
   }

   private static KnifePack openFolder(Path path) {
      for (String text : new String[]{"augustus/blockdelta/", "blockdelta/"}) {
         if (Files.isDirectory(path.resolve(text + "weapon"))) {
            return new KnifePack(null, path, text);
         }
      }

      return null;
   }

   private static KnifePack openZip(Path path) {
      if (!Files.isRegularFile(path)) {
         return null;
      }

      ZipFile zipFile = null;

      try {
         zipFile = new ZipFile(path.toFile());
         Enumeration enumeration = zipFile.entries();

         while (enumeration.hasMoreElements()) {
            String text = ((ZipEntry)enumeration.nextElement()).getName();
            int weaponIndex = text.indexOf("weapon/w");
            if (weaponIndex >= 0 && text.endsWith("/hands.bin")) {
               return new KnifePack(zipFile, null, text.substring(0, weaponIndex));
            }
         }

         zipFile.close();
      } catch (IOException | RuntimeException error2) {
         if (zipFile != null) {
            try {
               zipFile.close();
            } catch (IOException error) {
            }
         }
      }

      return null;
   }

   public boolean has(String text) {
      return this.zip != null ? this.zip.getEntry(this.root + text) != null : Files.isRegularFile(this.folder.resolve(this.root + text));
   }

   public byte[] read(String text) throws IOException {
      if (text.contains("..")) {
         throw new IOException("bad path " + text);
      }

      if (this.zip == null) {
         return Files.readAllBytes(this.folder.resolve(this.root + text));
      }

      ZipEntry zipEntry = this.zip.getEntry(this.root + text);
      if (zipEntry == null) {
         throw new FileNotFoundException(text);
      }

      try (InputStream inputStream = this.zip.getInputStream(zipEntry)) {
         byte[] array = inputStream.readNBytes(67108865);
         if (array.length > 67108864) {
            throw new IOException("too large: " + text);
         } else {
            return array;
         }
      }
   }

   DataInputStream data(String text) throws IOException {
      return new DataInputStream(new ByteArrayInputStream(this.read(text)));
   }

   JsonObject json(String text) throws IOException {
      return !this.has(text) ? new JsonObject() : JsonParser.parseString(new String(this.read(text), StandardCharsets.UTF_8)).getAsJsonObject();
   }

   @Override
   public void close() throws IOException {
      if (this.zip != null) {
         this.zip.close();
      }
   }
}

package Evelyn.client.mod.gui.accounts;

import Evelyn.client.vault.TokenVault;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

public final class MinecraftTokenAccountStore {
   private static final SecureRandom RANDOM = new SecureRandom();
   private final Path accountsFile;
   private final Path keyFile;

   public MinecraftTokenAccountStore(Path directory) {
      this.accountsFile = directory.resolve("minecraft-token-accounts.json");
      this.keyFile = directory.resolve("minecraft-token-accounts.key");
   }

   public synchronized List<MinecraftTokenAccountStore.SavedAccount> list() throws Exception {
      List<MinecraftTokenAccountStore.SavedAccount> result = new ArrayList<>();

      for (MinecraftTokenAccountStore.StoredAccount account : this.read()) {
         result.add(new MinecraftTokenAccountStore.SavedAccount(account.name, account.uuid));
      }

      return result;
   }

   public synchronized void put(String name, UUID uuid, String token) throws Exception {
      if (token != null && !token.isBlank()) {
         String encrypted = TokenVault.encrypt(token, this.readKey(true));
         List<MinecraftTokenAccountStore.StoredAccount> accounts = this.read();
         accounts.removeIf(account -> account.uuid.equals(uuid));
         accounts.add(new MinecraftTokenAccountStore.StoredAccount(name, uuid, encrypted));
         this.write(accounts);
      } else {
         throw new IllegalArgumentException("empty token");
      }
   }

   public synchronized String token(UUID uuid) throws Exception {
      for (MinecraftTokenAccountStore.StoredAccount account : this.read()) {
         if (account.uuid.equals(uuid)) {
            return TokenVault.decrypt(account.encryptedToken, this.readKey(false));
         }
      }

      throw new IllegalArgumentException("account not found");
   }

   public synchronized void remove(UUID uuid) throws Exception {
      List<MinecraftTokenAccountStore.StoredAccount> accounts = this.read();
      if (accounts.removeIf(account -> account.uuid.equals(uuid))) {
         this.write(accounts);
      }
   }

   private List<MinecraftTokenAccountStore.StoredAccount> read() throws Exception {
      List<MinecraftTokenAccountStore.StoredAccount> result = new ArrayList<>();
      if (!Files.isRegularFile(this.accountsFile)) {
         return result;
      }

      if (Files.size(this.accountsFile) > 1048576L) {
         throw new IllegalStateException("account file too large");
      }

      JsonElement parsed = JsonParser.parseString(Files.readString(this.accountsFile, StandardCharsets.UTF_8));
      if (!parsed.isJsonArray()) {
         throw new IllegalStateException("invalid account file");
      }

      for (JsonElement element : parsed.getAsJsonArray()) {
         if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();

            try {
               String name = object.get("name").getAsString();
               UUID uuid = UUID.fromString(object.get("uuid").getAsString());
               String encrypted = object.get("token").getAsString();
               if (name.length() <= 16 && TokenVault.isEncrypted(encrypted)) {
                  result.add(new MinecraftTokenAccountStore.StoredAccount(name, uuid, encrypted));
               }
            } catch (RuntimeException error) {
            }
         }
      }

      return result;
   }

   private void write(List<MinecraftTokenAccountStore.StoredAccount> accounts) throws Exception {
      Files.createDirectories(this.accountsFile.getParent());
      JsonArray array = new JsonArray();

      for (MinecraftTokenAccountStore.StoredAccount account : accounts) {
         JsonObject object = new JsonObject();
         object.addProperty("name", account.name);
         object.addProperty("uuid", account.uuid.toString());
         object.addProperty("token", account.encryptedToken);
         array.add(object);
      }

      Path temporary = Files.createTempFile(this.accountsFile.getParent(), "minecraft-accounts-", ".tmp");

      try {
         restrictPermissions(temporary);
         Files.writeString(temporary, array.toString(), StandardCharsets.UTF_8);

         try {
            Files.move(temporary, this.accountsFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (AtomicMoveNotSupportedException ignored) {
            Files.move(temporary, this.accountsFile, StandardCopyOption.REPLACE_EXISTING);
         }

         restrictPermissions(this.accountsFile);
      } finally {
         Files.deleteIfExists(temporary);
      }
   }

   private String readKey(boolean create) throws Exception {
      if (!Files.isRegularFile(this.keyFile)) {
         if (!create) {
            throw new IllegalStateException("account key is missing");
         }

         Files.createDirectories(this.keyFile.getParent());
         byte[] bytes = new byte[32];
         RANDOM.nextBytes(bytes);

         try {
            Files.writeString(this.keyFile, Base64.getEncoder().encodeToString(bytes), StandardCharsets.US_ASCII, StandardOpenOption.CREATE_NEW);
         } catch (FileAlreadyExistsException error) {
         }

         restrictPermissions(this.keyFile);
      }

      String key = Files.readString(this.keyFile, StandardCharsets.US_ASCII).trim();
      if (Base64.getDecoder().decode(key).length != 32) {
         throw new IllegalStateException("invalid account key");
      } else {
         return key;
      }
   }

   private static void restrictPermissions(Path file) {
      try {
         Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-------"));
      } catch (Exception error) {
      }
   }

   public record SavedAccount(String name, UUID uuid) {
   }

   private record StoredAccount(String name, UUID uuid, String encryptedToken) {
   }
}

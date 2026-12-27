package Evelyn.client.core.impl;

import Evelyn.client.core.Manager;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class PlayerNameList {
   private final Path file;
   private volatile Map<String, String> names = Map.of();

   public PlayerNameList(String filename) {
      this(Manager.getFile(filename).toPath());
   }

   public PlayerNameList(Path file) {
      this.file = file;

      try {
         if (Files.exists(file)) {
            Map<String, String> loaded = new LinkedHashMap<>();

            for (String name : Files.readAllLines(file, StandardCharsets.UTF_8)) {
               name = name.trim();
               if (!name.isEmpty()) {
                  loaded.put(key(name), name);
               }
            }

            this.names = Collections.unmodifiableMap(loaded);
         }
      } catch (IOException e) {
         throw new IllegalStateException("Cannot load player list: " + file, e);
      }
   }

   private static String key(String name) {
      return name.toLowerCase(Locale.ROOT);
   }

   public boolean contains(String name) {
      return name != null && this.names.containsKey(key(name));
   }

   public List<String> names() {
      return List.copyOf(this.names.values());
   }

   public synchronized boolean add(String name) {
      if (name == null || name.isBlank() || name.chars().anyMatch(Character::isWhitespace)) {
         throw new IllegalArgumentException("Invalid player name");
      }

      if (this.contains(name)) {
         return false;
      }

      Map<String, String> updated = new LinkedHashMap<>(this.names);
      updated.put(key(name), name);
      this.store(updated);
      return true;
   }

   public synchronized boolean remove(String name) {
      Map<String, String> updated = new LinkedHashMap<>(this.names);
      if (updated.remove(key(name)) == null) {
         return false;
      }

      this.store(updated);
      return true;
   }

   public synchronized void clear() {
      this.store(new LinkedHashMap<>());
   }

   private void store(Map<String, String> updated) {
      Path temp = this.file.resolveSibling(this.file.getFileName() + ".tmp");

      try {
         Files.createDirectories(this.file.toAbsolutePath().getParent());
         Files.write(temp, updated.values(), StandardCharsets.UTF_8);

         try {
            Files.move(temp, this.file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
         } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, this.file, StandardCopyOption.REPLACE_EXISTING);
         }

         this.names = Collections.unmodifiableMap(updated);
      } catch (IOException e) {
         throw new IllegalStateException("Cannot save player list: " + this.file, e);
      }
   }
}

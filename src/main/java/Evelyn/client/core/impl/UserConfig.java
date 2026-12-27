package Evelyn.client.core.impl;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class UserConfig {
   private static final File CONFIG_FILE;
   private static final Gson GSON;
   private String lastUsername = "";
   private long lastLoginTime = 0L;
   public static int a;

   public static UserConfig load() {
      if (!CONFIG_FILE.exists()) {
         return new UserConfig();
      }

      try (FileReader fileReader = new FileReader(CONFIG_FILE)) {
         return (UserConfig)GSON.fromJson(fileReader, UserConfig.class);
      } catch (Exception error) {
         return new UserConfig();
      }
   }

   public void save() {
      try {
         CONFIG_FILE.getParentFile().mkdirs();

         try (FileWriter fileWriter = new FileWriter(CONFIG_FILE)) {
            GSON.toJson(this, fileWriter);
         }
      } catch (IOException error) {
         error.printStackTrace();
      }
   }

   public String getLastUsername() {
      return this.lastUsername;
   }

   public void setLastUsername(String username) {
      this.lastUsername = username;
   }

   static {
      CONFIG_FILE = new File("config\\flower_user.json");
      GSON = new GsonBuilder().setPrettyPrinting().create();
   }
}

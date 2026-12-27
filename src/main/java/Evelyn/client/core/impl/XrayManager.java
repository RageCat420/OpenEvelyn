package Evelyn.client.core.impl;

import Evelyn.client.core.Manager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.render.Xray;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import net.minecraft.world.level.block.Blocks;
import org.apache.commons.io.IOUtils;

public class XrayManager extends Manager {
   private final ArrayList<String> list = new ArrayList<>();
   public static boolean a;

   public XrayManager() {
      this.read();
   }

   public ArrayList<String> getList() {
      return this.list;
   }

   public boolean inWhitelist(String name) {
      return this.list.contains(name) || this.list.contains(name.replace("block.minecraft.", "").replace("item.minecraft.", ""));
   }

   public void clear() {
      this.list.clear();
   }

   public void remove(String name) {
      name = name.replace("block.minecraft.", "").replace("item.minecraft.", "");
      if (this.list.remove(name)) {
         refreshRendererIfActive();
      }
   }

   public void add(String name) {
      name = name.replace("block.minecraft.", "").replace("item.minecraft.", "");
      if (!this.list.contains(name)) {
         this.list.add(name);
         refreshRendererIfActive();
      }
   }

   private static void refreshRendererIfActive() {
      Xray xray = Xray.INSTANCE;
      if (xray != null && xray.isOn() && !Module.nullCheck()) {
         mc.levelRenderer.allChanged();
      }
   }

   public void read() {
      boolean var1 = a;

      try {
         File file = getFile("xrays.txt");
         if (!file.exists()) {
            this.add(Blocks.DIAMOND_ORE.getDescriptionId());
            this.add(Blocks.DEEPSLATE_DIAMOND_ORE.getDescriptionId());
            this.add(Blocks.GOLD_ORE.getDescriptionId());
            this.add(Blocks.NETHER_GOLD_ORE.getDescriptionId());
            this.add(Blocks.IRON_ORE.getDescriptionId());
            this.add(Blocks.DEEPSLATE_IRON_ORE.getDescriptionId());
            this.add(Blocks.REDSTONE_ORE.getDescriptionId());
            this.add(Blocks.EMERALD_ORE.getDescriptionId());
            this.add(Blocks.DEEPSLATE_EMERALD_ORE.getDescriptionId());
            this.add(Blocks.DEEPSLATE_REDSTONE_ORE.getDescriptionId());
            this.add(Blocks.COAL_ORE.getDescriptionId());
            this.add(Blocks.DEEPSLATE_COAL_ORE.getDescriptionId());
            this.add(Blocks.ANCIENT_DEBRIS.getDescriptionId());
            this.add(Blocks.NETHER_QUARTZ_ORE.getDescriptionId());
            this.add(Blocks.LAPIS_ORE.getDescriptionId());
            this.add(Blocks.DEEPSLATE_LAPIS_ORE.getDescriptionId());
            return;
         }

         for (String text : IOUtils.readLines(new FileInputStream(file), StandardCharsets.UTF_8)) {
            this.add(text);
            if (var1 || var1) {
               break;
            }
         }
      } catch (Exception error) {
         error.printStackTrace();
      }
   }

   public void save() {
      boolean var1 = a;

      try {
         File file = getFile("xrays.txt");
         PrintWriter printWriter = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8));

         for (String text : this.list) {
            if (var1) {
               return;
            }

            printWriter.println(text);
            if (var1) {
               break;
            }
         }

         printWriter.close();
      } catch (Exception error) {
         System.out.println("[Alien] Failed to save xrays");
      }
   }



   
}

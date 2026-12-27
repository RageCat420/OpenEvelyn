package Evelyn.client.mod.modules.impl.misc.laugh;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;

public final class LaughShow {
   private static final Identifier[] IDS = new Identifier[]{
      Identifier.fromNamespaceAndPath("evelyn", "killlaugh/a"), Identifier.fromNamespaceAndPath("evelyn", "killlaugh/b")
   };
   private int round;
   private LaughBag<Path> pictures;
   private LaughBag<LaughSound> sounds;
   private LaughShow.Slot next;
   private LaughShow.Slot shown;
   private double since;
   private int turn;
   private SoundInstance running;
   private LaughShow.Wish wish;
   private String problem;

   public String takeProblem() {
      String text = this.problem;
      this.problem = null;
      return text;
   }

   public void open(Path path) {
      this.close();
      int var2 = this.round;
      Minecraft client = Minecraft.getInstance();
      CompletableFuture.<LaughShow.Found>supplyAsync(() -> find(path)).whenComplete((var3x, error) -> client.execute(() -> {
         if (var2 != this.round) {
            if (var3x != null && var3x.first != null) {
               var3x.first.close();
            }
         } else if (var3x == null) {
            this.problem = "读取素材出错：" + error;
         } else {
            this.pictures = var3x.pictures;
            this.sounds = var3x.sounds;
            this.problem = var3x.problem;
            this.ready(var3x.first);
            LaughShow.Wish var4x = this.wish;
            this.wish = null;
            double var5 = System.nanoTime() / 1.0E9;
            if (var4x != null && var5 - var4x.at < 3.0) {
               this.play(var4x.picture, var4x.volume, var5);
            }
         }
      }));
   }

   public void close() {
      this.round++;
      this.stopLaugh();
      this.pictures = null;
      this.sounds = null;
      this.next = null;
      this.shown = null;
      this.wish = null;
      this.problem = null;
      Minecraft client = Minecraft.getInstance();
      client.execute(() -> {
         for (Identifier id2 : IDS) {
            if ((this.next == null || !this.next.id.equals(id2)) && (this.shown == null || !this.shown.id.equals(id2))) {
               client.getTextureManager().release(id2);
            }
         }
      });
   }

   public void play(boolean var1, float var2, double var3) {
      if (this.sounds == null) {
         this.wish = new LaughShow.Wish(var1, var2, var3);
      } else {
         if (var1) {
            this.since = var3;
            if (this.next != null) {
               this.shown = this.next;
               this.next = null;
               this.readAhead();
            }
         }

         this.stopLaugh();
         LaughSound laughSound = var2 > 0.0F && FabricLoader.getInstance().isModLoaded("fabric-sound-api-v1") ? this.sounds.next() : null;
         if (laughSound != null) {
            this.running = laughSound.at(var2);
            Minecraft.getInstance().getSoundManager().play(this.running);
         }
      }
   }

   private void stopLaugh() {
      if (this.running != null) {
         Minecraft.getInstance().getSoundManager().stop(this.running);
         this.running = null;
      }
   }

   public void draw(GuiGraphicsExtractor graphics, LaughPlace laughPlace, float var3, double var4, float var6, double var7) {
      double var9 = 1.0 - (var7 - this.since) / var4;
      if (this.shown != null && !(var9 <= 0.0)) {
         int var11 = (int)(255.0 * var6 * Math.min(1.0, var9));
         int[] array = laughPlace.box(graphics.guiWidth(), graphics.guiHeight(), this.shown.width, this.shown.height, var3);
         if (var11 > 0) {
            graphics.nextStratum();
            graphics.blit(
               RenderPipelines.GUI_TEXTURED,
               this.shown.id,
               array[0],
               array[1],
               0.0F,
               0.0F,
               array[2],
               array[3],
               this.shown.width,
               this.shown.height,
               this.shown.width,
               this.shown.height,
               var11 << 24 | 16777215
            );
         }
      }
   }

   private void readAhead() {
      int var1 = this.round;
      LaughBag laughBag = this.pictures;
      Minecraft client = Minecraft.getInstance();
      CompletableFuture.<NativeImage>supplyAsync(() -> read(laughBag, new ArrayList<>())).whenComplete((var3x, error) -> client.execute(() -> {
         if (var1 == this.round) {
            this.ready(var3x);
         } else if (var3x != null) {
            var3x.close();
         }
      }));
   }

   private void ready(NativeImage nativeImage) {
      if (nativeImage != null) {
         Identifier id = IDS[this.turn];
         this.turn = 1 - this.turn;
         LaughShow.Slot slot = new LaughShow.Slot(id, nativeImage.getWidth(), nativeImage.getHeight());
         Minecraft.getInstance().getTextureManager().register(id, new LaughPicture.Smooth(id, nativeImage));
         this.next = slot;
      }
   }

   static NativeImage read(LaughBag<Path> laughBag, List<String> list) {
      for (Path path = (Path)laughBag.next(); path != null; path = (Path)laughBag.next()) {
         try {
            return LaughPicture.read(path);
         } catch (IOException | RuntimeException var4) {
            list.add(path.getFileName() + "：" + var4.getMessage());
            System.out.println("[KillLaugh] " + path.getFileName() + ": " + var4);
            laughBag.drop(path);
         }
      }

      return null;
   }

   private static LaughShow.Found find(Path path2) {
      ArrayList list2 = new ArrayList();
      ArrayList list5 = new ArrayList();
      ArrayList list3 = new ArrayList();

      try {
         Files.createDirectories(path2);

         List<Path> list4;
         try (Stream<Path> stream = Files.list(path2)) {
            list4 = stream.filter(var0x -> Files.isRegularFile(var0x)).sorted().toList();
         }

         for (Path path : list4) {
            String text = path.getFileName().toString().toLowerCase(Locale.ROOT);
            if (text.endsWith(".png") || text.endsWith(".jpg") || text.endsWith(".jpeg")) {
               list2.add(path);
            } else if (text.endsWith(".wav") || text.endsWith(".ogg")) {
               try {
                  list5.add(LaughSound.read(path));
               } catch (IOException | RuntimeException var10) {
                  list3.add(path.getFileName() + "：" + var10.getMessage());
               }
            }
         }
      } catch (IOException error) {
         list3.add("打不开文件夹：" + error.getMessage());
      }

      LaughBag laughBag = new LaughBag(list2, new Random());
      NativeImage nativeImage = read(laughBag, list3);
      String text2 = list3.isEmpty() ? null : "有文件用不了，已跳过：" + String.join("；", list3);
      if (nativeImage == null && list5.isEmpty()) {
         text2 = "没有素材。把图片（png/jpg）和笑声（wav/ogg）放进 " + path2 + "，再重新打开本功能" + (text2 == null ? "" : "。" + text2);
      }

      return new LaughShow.Found(laughBag, new LaughBag<>(list5, new Random()), nativeImage, text2);
   }

   private record Found(LaughBag<Path> pictures, LaughBag<LaughSound> sounds, NativeImage first, String problem) {
   }

   private record Slot(Identifier id, int width, int height) {
   }

   private record Wish(boolean picture, float volume, double at) {
   }
}

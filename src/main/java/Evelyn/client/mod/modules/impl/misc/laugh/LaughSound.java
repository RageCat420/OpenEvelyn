package Evelyn.client.mod.modules.impl.misc.laugh;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import javax.sound.sampled.AudioFormat;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.Sound.Type;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.valueproviders.ConstantFloat;
import org.lwjgl.BufferUtils;

final class LaughSound {
   private static final Identifier ID = Identifier.fromNamespaceAndPath("evelyn", "killlaugh");
   private final AudioFormat format;
   private final byte[] data;

   private LaughSound(AudioFormat audioFormat, byte[] array) {
      this.format = audioFormat;
      this.data = array;
   }

   static LaughSound read(Path path) throws IOException {
      if (Files.size(path) > 20000000L) {
         throw new IOException("文件超过 20 MB");
      } else {
         byte[] array = Files.readAllBytes(path);
         if (array.length > 4 && new String(array, 0, 4, StandardCharsets.ISO_8859_1).equals("OggS")) {
            LaughSound laughSound = new LaughSound(null, array);
            laughSound.open().close();
            return laughSound;
         } else {
            return wav(array);
         }
      }
   }

   private static LaughSound wav(byte[] array2) throws IOException {
      ByteBuffer byteBuffer = ByteBuffer.wrap(array2).order(ByteOrder.LITTLE_ENDIAN);
      if (array2.length >= 12 && byteBuffer.getInt(0) == 1179011410 && byteBuffer.getInt(8) == 1163280727) {
         int var2 = 0;
         int var3 = 0;
         int var4 = 0;
         int var5 = 0;
         long var6 = 12L;

         while (true) {
            long var10;
            int var12;
            label112: {
               if (var6 + 8L <= array2.length) {
                  int var8 = (int)var6;
                  int var9 = byteBuffer.getInt(var8);
                  var10 = byteBuffer.getInt(var8 + 4) & 4294967295L;
                  var12 = var8 + 8;
                  int count = (int)Math.min(var10, array2.length - var12);
                  if (var9 == 544501094 && count >= 16) {
                     var2 = byteBuffer.getShort(var12) & '￿';
                     var3 = byteBuffer.getShort(var12 + 2) & '￿';
                     var4 = byteBuffer.getInt(var12 + 4);
                     var5 = byteBuffer.getShort(var12 + 14) & '￿';
                     if (var2 == 65534 && count >= 26) {
                        var2 = byteBuffer.getShort(var12 + 24) & '￿';
                     }
                     break label112;
                  }

                  if (var9 != 1635017060) {
                     break label112;
                  }

                  boolean var14 = var2 == 3 && var5 == 32;
                  if (var3 < 1 || var3 > 8 || var4 < 4000 || var4 > 192000 || !var14 && (var2 != 1 || var5 != 8 && var5 != 16 && var5 != 24 && var5 != 32)) {
                     throw new IOException("不支持这种 wav 编码");
                  }

                  int var15 = var5 / 8;
                  int var16 = count / (var15 * var3);
                  int var17 = Math.min(2, var3);
                  ByteBuffer byteBuffer2 = ByteBuffer.allocate(var16 * var17 * 2).order(ByteOrder.LITTLE_ENDIAN);

                  for (int index = 0; index < var16; index++) {
                     for (int index2 = 0; index2 < var17; index2++) {
                        int var21 = var12 + (index * var3 + index2) * var15;
                        byteBuffer2.putShort(
                           (short)(
                              var14
                                 ? Math.round(Math.clamp(byteBuffer.getFloat(var21), -1.0F, 1.0F) * 32767.0F)
                                 : (var5 == 8 ? (byteBuffer.get(var21) & 255) - 128 << 8 : byteBuffer.getShort(var21 + var15 - 2))
                           )
                        );
                     }
                  }

                  if (var16 != 0) {
                     return new LaughSound(new AudioFormat(var4, 16, var17, true, false), byteBuffer2.array());
                  }
               }

               throw new IOException("wav 里没有声音");
            }

            var6 = var12 + var10 + (var10 & 1L);
         }
      } else {
         throw new IOException("不是 wav 或 ogg 声音");
      }
   }

   AudioStream open() throws IOException {
      return (AudioStream)(this.format == null ? new JOrbisAudioStream(new ByteArrayInputStream(this.data)) : new LaughSound.Samples(this.format, this.data));
   }

   SoundInstance at(float var1) {
      return new LaughSound.Instance(this, var1);
   }

   private static final class Instance extends AbstractSoundInstance {
      private final LaughSound source;

      Instance(LaughSound laughSound, float var2) {
         super(LaughSound.ID, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
         this.source = laughSound;
         this.volume = var2;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
      }

      public WeighedSoundEvents resolve(SoundManager soundManager) {
         this.sound = new Sound(LaughSound.ID, ConstantFloat.of(1.0F), ConstantFloat.of(1.0F), 1, Type.FILE, true, false, 16);
         return new WeighedSoundEvents(LaughSound.ID, null);
      }

      public CompletableFuture<AudioStream> getAudioStream(SoundBufferLibrary soundBufferLibrary, Identifier id, boolean var3) {
         try {
            return CompletableFuture.completedFuture(this.source.open());
         } catch (IOException error) {
            return CompletableFuture.failedFuture(error);
         }
      }
   }

   private static final class Samples implements AudioStream {
      private final AudioFormat format;
      private final byte[] data;
      private int at;

      Samples(AudioFormat audioFormat, byte[] array) {
         this.format = audioFormat;
         this.data = array;
      }

      public AudioFormat getFormat() {
         return this.format;
      }

      public ByteBuffer read(int var1) {
         int count = Math.min(var1, this.data.length - this.at);
         count -= count % this.format.getFrameSize();
         if (count <= 0) {
            return null;
         }

         ByteBuffer byteBuffer = BufferUtils.createByteBuffer(count).put(this.data, this.at, count).flip();
         this.at += count;
         return byteBuffer;
      }

      public void close() {
      }
   }
}

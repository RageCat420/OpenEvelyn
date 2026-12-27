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
         int audioFormat = 0;
         int channels = 0;
         int sampleRate = 0;
         int blockAlign = 0;
         long chunkOffset = 12L;

         while (true) {
            long chunkSize;
            int dataOffset;
            chunkBlock: {
               if (chunkOffset + 8L <= array2.length) {
                  int headerOffset = (int)chunkOffset;
                  int chunkId = byteBuffer.getInt(headerOffset);
                  chunkSize = byteBuffer.getInt(headerOffset + 4) & 4294967295L;
                  dataOffset = headerOffset + 8;
                  int count = (int)Math.min(chunkSize, array2.length - dataOffset);
                  if (chunkId == 544501094 && count >= 16) {
                     audioFormat = byteBuffer.getShort(dataOffset) & '￿';
                     channels = byteBuffer.getShort(dataOffset + 2) & '￿';
                     sampleRate = byteBuffer.getInt(dataOffset + 4);
                     blockAlign = byteBuffer.getShort(dataOffset + 14) & '￿';
                     if (audioFormat == 65534 && count >= 26) {
                        audioFormat = byteBuffer.getShort(dataOffset + 24) & '￿';
                     }
                     break chunkBlock;
                  }

                  if (chunkId != 1635017060) {
                     break chunkBlock;
                  }

                  boolean isFloat32 = audioFormat == 3 && blockAlign == 32;
                  if (channels < 1 || channels > 8 || sampleRate < 4000 || sampleRate > 192000 || !isFloat32 && (audioFormat != 1 || blockAlign != 8 && blockAlign != 16 && blockAlign != 24 && blockAlign != 32)) {
                     throw new IOException("不支持这种 wav 编码");
                  }

                  int bytesPerSample = blockAlign / 8;
                  int frameCount = count / (bytesPerSample * channels);
                  int outputChannels = Math.min(2, channels);
                  ByteBuffer byteBuffer2 = ByteBuffer.allocate(frameCount * outputChannels * 2).order(ByteOrder.LITTLE_ENDIAN);

                  for (int index = 0; index < frameCount; index++) {
                     for (int index2 = 0; index2 < outputChannels; index2++) {
                        int sampleOffset = dataOffset + (index * channels + index2) * bytesPerSample;
                        byteBuffer2.putShort(
                           (short)(
                              isFloat32
                                 ? Math.round(Math.clamp(byteBuffer.getFloat(sampleOffset), -1.0F, 1.0F) * 32767.0F)
                                 : (blockAlign == 8 ? (byteBuffer.get(sampleOffset) & 255) - 128 << 8 : byteBuffer.getShort(sampleOffset + bytesPerSample - 2))
                           )
                        );
                     }
                  }

                  if (frameCount != 0) {
                     return new LaughSound(new AudioFormat(sampleRate, 16, outputChannels, true, false), byteBuffer2.array());
                  }
               }

               throw new IOException("wav 里没有声音");
            }

            chunkOffset = dataOffset + chunkSize + (chunkSize & 1L);
         }
      } else {
         throw new IOException("不是 wav 或 ogg 声音");
      }
   }

   AudioStream open() throws IOException {
      return (AudioStream)(this.format == null ? new JOrbisAudioStream(new ByteArrayInputStream(this.data)) : new LaughSound.Samples(this.format, this.data));
   }

   SoundInstance at(float volume) {
      return new LaughSound.Instance(this, volume);
   }

   private static final class Instance extends AbstractSoundInstance {
      private final LaughSound source;

      Instance(LaughSound laughSound, float y) {
         super(LaughSound.ID, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
         this.source = laughSound;
         this.volume = y;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
      }

      public WeighedSoundEvents resolve(SoundManager soundManager) {
         this.sound = new Sound(LaughSound.ID, ConstantFloat.of(1.0F), ConstantFloat.of(1.0F), 1, Type.FILE, true, false, 16);
         return new WeighedSoundEvents(LaughSound.ID, null);
      }

      public CompletableFuture<AudioStream> getAudioStream(SoundBufferLibrary soundBufferLibrary, Identifier id, boolean looping) {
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

      public ByteBuffer read(int size) {
         int count = Math.min(size, this.data.length - this.at);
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

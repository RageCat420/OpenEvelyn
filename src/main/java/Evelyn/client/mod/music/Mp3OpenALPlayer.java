package Evelyn.client.mod.music;

import java.io.InputStream;
import java.nio.Buffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.BitstreamException;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.DecoderException;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.JavaLayerException;
import javazoom.jl.decoder.SampleBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.openal.AL10;

public final class Mp3OpenALPlayer {
   private final Decoder decoder = new Decoder();
   private final Bitstream bitstream;
   private IntBuffer source;
   private IntBuffer buffer;
   private float gain = 1.0F;
   private volatile boolean playing;

   public Mp3OpenALPlayer(InputStream stream) {
      this.bitstream = new Bitstream(stream);
   }

   public void play(boolean fadeIn) throws JavaLayerException {
      this.source = BufferUtils.createIntBuffer(1);
      AL10.alGenSources(this.source);
      this.alCheck();
      AL10.alSourcei(this.source.get(0), 4103, 0);
      AL10.alSourcef(this.source.get(0), 4099, 1.0F);
      this.applyGain(fadeIn ? 0.0F : 1.0F);
      this.alCheck();
      this.playing = true;
      long fadeStart = System.currentTimeMillis();

      while (this.playing) {
         if (fadeIn) {
            float p = Math.min(1.0F, (float)(System.currentTimeMillis() - fadeStart) / 1200.0F);
            this.applyGain(p);
            if (p >= 1.0F) {
               fadeIn = false;
            }
         }

         try {
            if (!this.decodeAndQueueFrame()) {
               break;
            }
         } catch (JavaLayerException e) {
            this.close();
            throw e;
         }
      }

      this.close();
   }

   public void stop() {
      this.playing = false;
      if (this.source != null) {
         try {
            AL10.alSourceStop(this.source.get(0));
            this.alCheck();
         } catch (Throwable error) {
         }
      }
   }

   public boolean isPlaying() {
      return this.playing;
   }

   public void setGain(float gain) {
      this.gain = Math.max(0.0F, Math.min(1.0F, gain));
      if (this.source != null) {
         this.applyGain(1.0F);
      }
   }

   private boolean decodeAndQueueFrame() throws BitstreamException, DecoderException {
      Header header;
      try {
         header = this.bitstream.readFrame();
      } catch (BitstreamException e) {
         if (e.getErrorCode() != 258 && e.getErrorCode() != 259 && e.getErrorCode() != 260) {
            throw e;
         }

         return false;
      }

      if (header == null) {
         return false;
      }

      SampleBuffer output = (SampleBuffer)this.decoder.decodeFrame(header, this.bitstream);
      short[] samples = output.getBuffer();
      if (this.buffer == null) {
         this.buffer = BufferUtils.createIntBuffer(1);
      } else {
         int processed = AL10.alGetSourcei(this.source.get(0), 4118);
         this.alCheck();

         while (processed-- > 0) {
            AL10.alSourceUnqueueBuffers(this.source.get(0), this.buffer);
         }
      }

      AL10.alGenBuffers(this.buffer);
      ShortBuffer shortBuffer = BufferUtils.createShortBuffer(output.getBufferLength()).put(samples, 0, output.getBufferLength());
      ShortBuffer data = (ShortBuffer)((Buffer)shortBuffer).flip();
      int format = output.getChannelCount() > 1 ? 4355 : 4353;
      AL10.alBufferData(this.buffer.get(0), format, data, output.getSampleFrequency());
      AL10.alSourceQueueBuffers(this.source.get(0), this.buffer);
      this.alCheck();
      int state = AL10.alGetSourcei(this.source.get(0), 4112);
      if (this.playing && state != 4114) {
         AL10.alSourcePlay(this.source.get(0));
      }

      this.alCheck();
      this.bitstream.closeFrame();
      return true;
   }

   private void applyGain(float multiplier) {
      if (this.source != null) {
         float m = Math.max(0.0F, Math.min(1.0F, multiplier));
         float gainValue = (float)((Math.exp(m * this.gain) - 1.0) / 1.718281828459045);
         AL10.alSourcef(this.source.get(0), 4106, gainValue);
      }
   }

   private void alCheck() {
      int err = AL10.alGetError();
      if (err != 0) {
      }
   }

   public void close() {
      try {
         if (this.source != null) {
            AL10.alSourceStop(this.source.get(0));
            AL10.alDeleteSources(this.source);
            this.source = null;
         }

         if (this.buffer != null) {
            AL10.alDeleteBuffers(this.buffer);
            this.buffer = null;
         }
      } catch (Throwable error2) {
      }

      try {
         this.bitstream.close();
      } catch (Throwable error) {
      }
   }
}

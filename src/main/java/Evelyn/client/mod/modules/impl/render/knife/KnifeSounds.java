package Evelyn.client.mod.modules.impl.render.knife;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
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

final class KnifeSounds {
   private static final Identifier ID = Identifier.fromNamespaceAndPath("evelyn", "knife");
   private final List<SoundInstance> running = new ArrayList<>();
   private String clip = "";
   private double heard = -1.0;

   void follow(KnifeWeapon knifeWeapon, KnifeAnimator knifeAnimator, double var3, double var5, float var7) {
      double var8 = knifeAnimator.elapsed(var3, var5);
      if (!knifeAnimator.clip().equals(this.clip) || var8 < this.heard) {
         this.stop();
         this.clip = knifeAnimator.clip();
         this.heard = var8 > 0.0 ? var8 : -1.0;
      }

      for (KnifeWeapon.Cue cue : knifeWeapon.cues.getOrDefault(this.clip, List.of())) {
         if (cue.at() > this.heard && cue.at() <= var8 && var7 > 0.0F) {
            List list = knifeWeapon.sounds.get(cue.event());
            this.play((byte[])list.get(ThreadLocalRandom.current().nextInt(list.size())), var7, cue.stops());
         }
      }

      this.heard = var8;
   }

   void stop() {
      SoundManager soundManager = Minecraft.getInstance().getSoundManager();
      this.running.forEach(soundManager::stop);
      this.running.clear();
   }

   private void play(byte[] array, float var2, boolean var3) {
      if (FabricLoader.getInstance().isModLoaded("fabric-sound-api-v1")) {
         KnifeSounds.Sample sample = new KnifeSounds.Sample(array, var2);
         Minecraft.getInstance().getSoundManager().play(sample);
         if (var3) {
            this.running.add(sample);
         }
      }
   }

   static final class Sample extends AbstractSoundInstance {
      private final byte[] ogg;

      Sample(byte[] array, float var2) {
         super(KnifeSounds.ID, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
         this.ogg = array;
         this.volume = var2;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
      }

      public WeighedSoundEvents resolve(SoundManager soundManager) {
         this.sound = new Sound(KnifeSounds.ID, ConstantFloat.of(1.0F), ConstantFloat.of(1.0F), 1, Type.FILE, true, false, 16);
         return new WeighedSoundEvents(KnifeSounds.ID, null);
      }

      public CompletableFuture<AudioStream> getAudioStream(SoundBufferLibrary soundBufferLibrary, Identifier id, boolean var3) {
         try {
            return CompletableFuture.completedFuture(new JOrbisAudioStream(new ByteArrayInputStream(this.ogg)));
         } catch (IOException error) {
            return CompletableFuture.failedFuture(error);
         }
      }
   }
}

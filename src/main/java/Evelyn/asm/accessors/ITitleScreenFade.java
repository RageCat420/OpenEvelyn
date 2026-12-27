package Evelyn.asm.accessors;

import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TitleScreen.class)
public interface ITitleScreenFade {
   @Accessor("fading")
   boolean flower$getDoBackgroundFade();

   @Accessor("fadeInStart")
   long flower$getBackgroundFadeStart();
}

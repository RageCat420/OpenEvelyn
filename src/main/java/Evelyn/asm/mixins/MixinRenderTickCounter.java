package Evelyn.asm.mixins;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.TimerEvent;
import Evelyn.client.mod.gui.background.MainMenuModePreference;
import Evelyn.client.mod.gui.background.PhobosBackground;
import net.minecraft.client.DeltaTracker.Timer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Timer.class)
public class MixinRenderTickCounter {
   @Shadow
   private float deltaTicks;
   @Shadow
   private float deltaTickResidual;
   @Shadow
   private long lastMs;
   @Final
   @Shadow
   private float msPerTick;

   @Inject(method = "advanceGameTime(J)I", at = @At("HEAD"), cancellable = true)
   private void beginRenderTickHook(long timeMillis, CallbackInfoReturnable<Integer> cir) {
      TimerEvent event = TimerEvent.getEvent();
      FlowerClient.EVENT_BUS.post(event);
      if (MainMenuModePreference.isPhobosSelected()) {
         PhobosBackground.getInstance().advanceTick();
      }

      if (!event.isCancelled()) {
         float timer;
         if (event.isModified()) {
            timer = event.get();
         } else if (FlowerClient.TIMER == null) {
            timer = 1.0F;
         } else {
            timer = FlowerClient.TIMER.get();
         }

         if (timer == 1.0F) {
            return;
         }

         this.deltaTicks = (float)(timeMillis - this.lastMs) / this.msPerTick * timer;
         this.lastMs = timeMillis;
         this.deltaTickResidual = this.deltaTickResidual + this.deltaTicks;
         int i = (int)this.deltaTickResidual;
         this.deltaTickResidual -= i;
         cir.setReturnValue(i);
      }
   }
}

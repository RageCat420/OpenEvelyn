package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.combat.crystal.prediction.RemotePredictionAccess;
import Evelyn.client.mod.modules.impl.combat.crystal.prediction.RemotePredictionState;
import net.minecraft.client.player.RemotePlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(RemotePlayer.class)
public abstract class MixinRemotePredictionPlayer implements RemotePredictionAccess {
   @Unique
   private RemotePredictionState flower$prediction;

   @Override
   public RemotePredictionState lalahack$getRemotePredictionState() {
      if (this.flower$prediction == null) {
         this.flower$prediction = new RemotePredictionState();
      }

      return this.flower$prediction;
   }
}

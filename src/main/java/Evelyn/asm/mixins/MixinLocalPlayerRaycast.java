package Evelyn.asm.mixins;

import Evelyn.client.api.utils.world.InteractUtil;
import Evelyn.client.mod.modules.impl.player.Freecam;
import Evelyn.client.mod.modules.impl.player.InteractTweaks;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.ConcurrentModificationException;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LocalPlayer.class)
public abstract class MixinLocalPlayerRaycast {
   @WrapMethod(method = "raycastHitResult")
   private HitResult flower$raycast(float partialTick, Entity camera, Operation<HitResult> original) {
      if (Freecam.INSTANCE != null && Freecam.INSTANCE.isOn()) {
         return InteractUtil.getRtxTarget(
            Freecam.INSTANCE.getFakeYaw(), Freecam.INSTANCE.getFakePitch(), Freecam.INSTANCE.getFakeX(), Freecam.INSTANCE.getFakeY(), Freecam.INSTANCE.getFakeZ()
         );
      }

      InteractTweaks tweaks = InteractTweaks.INSTANCE;
      if (tweaks == null) {
         return (HitResult)original.call(new Object[]{partialTick, camera});
      }

      boolean previous = tweaks.isActive;
      tweaks.isActive = tweaks.ghostHand();

      try {
         return tweaks.noEntityTrace()
            ? camera.pick(((LocalPlayer)(Object)this).blockInteractionRange(), partialTick, false)
            : (HitResult)original.call(new Object[]{partialTick, camera});
      } catch (ConcurrentModificationException changedWorld) {
         return BlockHitResult.miss(camera.position(), Direction.UP, BlockPos.containing(camera.position()));
      } finally {
         tweaks.isActive = previous;
      }
   }
}

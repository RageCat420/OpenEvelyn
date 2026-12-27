package Evelyn.asm.mixins;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.combat.CombatUtil;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.client.mod.modules.impl.combat.SelfTrap;
import Evelyn.client.mod.modules.impl.player.InteractTweaks;
import Evelyn.client.mod.modules.impl.render.NoRender;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class MixinWorld {
   @Inject(method = {"getRainLevel", "getThunderLevel"}, at = @At("HEAD"), cancellable = true)
   private void hideClientWeather(float delta, CallbackInfoReturnable<Float> cir) {
      NoRender module = NoRender.INSTANCE;
      if ((Object)this instanceof ClientLevel && module != null && module.isOn() && module.weather.getValue()) {
         cir.setReturnValue(0.0F);
      }
   }

   @Inject(method = "getBlockState", at = @At("HEAD"), cancellable = true)
   public void blockStateHook(BlockPos pos, CallbackInfoReturnable<BlockState> cir) {
      if (Wrapper.mc.level != null && Wrapper.mc.level.isInWorldBounds(pos)) {
         if (SelfTrap.airList.contains(pos)) {
            cir.setReturnValue(Blocks.AIR.defaultBlockState());
            return;
         }

         if (ClientSetting.INSTANCE != null && !ClientSetting.INSTANCE.mioCompatible.getValue()) {
            boolean terrainIgnore = CombatUtil.terrainIgnore;
            BlockPos modifyPos = CombatUtil.modifyPos;
            BlockState modifyBlockState = CombatUtil.modifyBlockState;
            if (terrainIgnore || modifyPos != null) {
               LevelChunk worldChunk = Wrapper.mc.level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
               BlockState tempState = worldChunk.getBlockState(pos);
               if (modifyPos != null && modifyBlockState != null && pos.equals(modifyPos)) {
                  cir.setReturnValue(modifyBlockState);
                  return;
               }

               if (terrainIgnore) {
                  if (FlowerClient.HOLE != null && FlowerClient.HOLE.isHard(tempState.getBlock())) {
                     return;
                  }

                  cir.setReturnValue(Blocks.AIR.defaultBlockState());
               }
            } else if (InteractTweaks.INSTANCE != null && InteractTweaks.INSTANCE.isActive) {
               LevelChunk worldChunkx = Wrapper.mc.level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
               BlockState tempStatex = worldChunkx.getBlockState(pos);
               if (tempStatex.getBlock() == Blocks.BEDROCK) {
                  cir.setReturnValue(Blocks.AIR.defaultBlockState());
               }
            }
         }
      }
   }
}

package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.render.knife.KnifePart;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelPart.Cube;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ModelPart.class)
public abstract class MixinKnifeModelPart implements KnifePart {
   @Shadow
   @Final
   private List<Cube> cubes;
   @Shadow
   @Final
   private Map<String, ModelPart> children;

   @Override
   public List<Cube> evelyn$cubes() {
      return this.cubes;
   }

   @Override
   public Map<String, ModelPart> evelyn$children() {
      return this.children;
   }
}

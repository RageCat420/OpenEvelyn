package Evelyn.asm.mixins;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ModelPart.class)
public abstract class MixinModelPartStreamFix {
   @Shadow
   @Final
   private Map<String, ModelPart> children;

   @Overwrite
   public List<ModelPart> getAllParts() {
      List<ModelPart> parts = new ArrayList<>();
      parts.add((ModelPart)(Object)this);

      for (ModelPart child : this.children.values()) {
         child.getAllParts().forEach(parts::add);
      }

      return parts;
   }
}

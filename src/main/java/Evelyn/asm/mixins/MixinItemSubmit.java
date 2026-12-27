package Evelyn.asm.mixins;

import Evelyn.client.api.utils.render.ItemSubmissionMetadata;
import net.minecraft.client.renderer.SubmitNodeStorage.ItemSubmit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemSubmit.class)
public class MixinItemSubmit implements ItemSubmissionMetadata {
   @Unique
   private boolean flowerVisible;
   @Unique
   private int flowerColor = -1;

   @Override
   public boolean flowerVisible() {
      return this.flowerVisible;
   }

   @Override
   public int flowerColor() {
      return this.flowerColor;
   }

   @Override
   public void flowerAppearance(boolean visible, int color) {
      this.flowerVisible = visible;
      this.flowerColor = color;
   }
}

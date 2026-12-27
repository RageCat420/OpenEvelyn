package Evelyn.asm.accessors;

import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractWidget.class)
public interface IClickableWidget {
   @Accessor("alpha")
   float flower$getAlpha();

   @Accessor("active")
   boolean flower$isActive();
}

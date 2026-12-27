package Evelyn.asm.accessors;

import java.util.List;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage.Line;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChatComponent.class)
public interface IChatHud {
   @Mutable
   @Accessor("trimmedMessages")
   void setVisibleMessages(List<Line> list);

   @Mutable
   @Accessor("allMessages")
   void setMessages(List<Line> list);
}

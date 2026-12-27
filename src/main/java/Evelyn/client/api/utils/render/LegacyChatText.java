package Evelyn.client.api.utils.render;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.StringDecomposer;

public final class LegacyChatText {
   private LegacyChatText() {
   }

   public static MutableComponent parse(String text) {
      MutableComponent output = Component.empty();
      if (text != null && !text.isEmpty()) {
         StringBuilder run = new StringBuilder();
         Style[] current = new Style[]{Style.EMPTY};
         StringDecomposer.iterateFormatted(text, Style.EMPTY, (index, style, codepoint) -> {
            if (!style.equals(current[0])) {
               if (!run.isEmpty()) {
                  output.append(Component.literal(run.toString()).setStyle(current[0]));
               }

               run.setLength(0);
               current[0] = style;
            }

            run.appendCodePoint(codepoint);
            return true;
         });
         if (!run.isEmpty()) {
            output.append(Component.literal(run.toString()).setStyle(current[0]));
         }

         return output;
      } else {
         return output;
      }
   }
}

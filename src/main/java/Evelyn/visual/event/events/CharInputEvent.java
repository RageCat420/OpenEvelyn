package Evelyn.visual.event.events;

import Evelyn.visual.event.CancellableEvent;

public final class CharInputEvent extends CancellableEvent {
   private final int codepoint;
   private final String text;
   private final boolean allowedChatCharacter;

   public CharInputEvent(int var1, String text2, boolean var3) {
      this.codepoint = var1;
      this.text = text2;
      this.allowedChatCharacter = var3;
   }

   public int codepoint() {
      return this.codepoint;
   }

   public String text() {
      return this.text;
   }

   public boolean allowedChatCharacter() {
      return this.allowedChatCharacter;
   }
}

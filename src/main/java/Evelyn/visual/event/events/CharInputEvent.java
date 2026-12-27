package Evelyn.visual.event.events;

import Evelyn.visual.event.CancellableEvent;

public final class CharInputEvent extends CancellableEvent {
   private final int codepoint;
   private final String text;
   private final boolean allowedChatCharacter;

   public CharInputEvent(int x, String text2, boolean arg2) {
      this.codepoint = x;
      this.text = text2;
      this.allowedChatCharacter = arg2;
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

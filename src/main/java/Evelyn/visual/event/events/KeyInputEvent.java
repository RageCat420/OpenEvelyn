package Evelyn.visual.event.events;

import Evelyn.visual.event.CancellableEvent;

public final class KeyInputEvent extends CancellableEvent {
   private final int key;
   private final int scancode;
   private final int action;
   private final int modifiers;

   public KeyInputEvent(int keyCode, int scanCode, int actionType, int modifierFlags) {
      this.key = keyCode;
      this.scancode = scanCode;
      this.action = actionType;
      this.modifiers = modifierFlags;
   }

   public int key() {
      return this.key;
   }

   public int scancode() {
      return this.scancode;
   }

   public int action() {
      return this.action;
   }

   public int modifiers() {
      return this.modifiers;
   }
}

package Evelyn.visual.event.events;

import Evelyn.visual.event.CancellableEvent;

public final class KeyInputEvent extends CancellableEvent {
   private final int key;
   private final int scancode;
   private final int action;
   private final int modifiers;

   public KeyInputEvent(int var1, int var2, int var3, int var4) {
      this.key = var1;
      this.scancode = var2;
      this.action = var3;
      this.modifiers = var4;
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

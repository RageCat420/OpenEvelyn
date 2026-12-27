package Evelyn.visual.event.events;

import Evelyn.visual.event.Event;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class VanillaHudRenderEvent extends Event {
   private final GuiGraphicsExtractor graphics;
   private final DeltaTracker deltaTracker;
   private final float width;
   private final float height;

   public VanillaHudRenderEvent(GuiGraphicsExtractor graphics2, DeltaTracker deltaTracker2, float width2, float height2) {
      this.graphics = graphics2;
      this.deltaTracker = deltaTracker2;
      this.width = width2;
      this.height = height2;
   }

   public GuiGraphicsExtractor graphics() {
      return this.graphics;
   }

   public DeltaTracker deltaTracker() {
      return this.deltaTracker;
   }

   public float width() {
      return this.width;
   }

   public float height() {
      return this.height;
   }
}

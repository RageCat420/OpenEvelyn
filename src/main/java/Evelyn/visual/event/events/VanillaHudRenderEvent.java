package Evelyn.visual.event.events;

import Evelyn.visual.event.Event;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class VanillaHudRenderEvent extends Event {
   private final GuiGraphicsExtractor graphics;
   private final DeltaTracker deltaTracker;
   private final float width;
   private final float height;

   public VanillaHudRenderEvent(GuiGraphicsExtractor graphics2, DeltaTracker deltaTracker2, float var3, float var4) {
      this.graphics = graphics2;
      this.deltaTracker = deltaTracker2;
      this.width = var3;
      this.height = var4;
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

package Evelyn.visual.event.events;

import Evelyn.visual.event.Event;
import io.github.humbleui.skija.Canvas;

public final class Render2DEvent extends Event {
   private final Canvas canvas;
   private final float width;
   private final float height;
   private final double guiScale;

   public Render2DEvent(Canvas canvas2, float y, float width2, double z) {
      this.canvas = canvas2;
      this.width = y;
      this.height = width2;
      this.guiScale = z;
   }

   public Canvas canvas() {
      return this.canvas;
   }

   public float width() {
      return this.width;
   }

   public float height() {
      return this.height;
   }

   public double guiScale() {
      return this.guiScale;
   }
}

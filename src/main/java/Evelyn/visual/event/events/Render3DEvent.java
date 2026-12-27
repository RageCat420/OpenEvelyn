package Evelyn.visual.event.events;

import Evelyn.visual.event.Event;
import com.mojang.blaze3d.vertex.PoseStack;

public final class Render3DEvent extends Event {
   private final PoseStack poseStack;

   public Render3DEvent(PoseStack poseStack2) {
      this.poseStack = poseStack2;
   }

   public PoseStack getPoseStack() {
      return this.poseStack;
   }
}

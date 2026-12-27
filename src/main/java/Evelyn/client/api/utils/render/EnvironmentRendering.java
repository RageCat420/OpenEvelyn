package Evelyn.client.api.utils.render;

import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.core.Holder;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;

public final class EnvironmentRendering {
   private EnvironmentRendering() {
   }

   public static void applyFog(FogData fog, Integer color, Float start, Float end, boolean disabled, float viewDistance) {
      if (color != null) {
         fog.color
            .set(
               (color >>> 16 & 0xFF) / 255.0F,
               (color >>> 8 & 0xFF) / 255.0F,
               (color & 0xFF) / 255.0F,
               (color >>> 24 & 0xFF) / 255.0F
            );
      }

      if (start != null && end != null) {
         fog.environmentalStart = fog.renderDistanceStart = start;
         fog.environmentalEnd = fog.renderDistanceEnd = end;
      }

      if (disabled) {
         fog.environmentalStart = fog.renderDistanceStart = viewDistance * 4.0F;
         fog.environmentalEnd = fog.renderDistanceEnd = viewDistance * 4.25F;
      }
   }

   public static void applyLightmap(LightmapRenderState state, boolean fullBright, boolean removeDarkness, float userBrightness) {
      if (fullBright) {
         state.nightVisionEffectIntensity = 1.0F;
      }

      if (removeDarkness) {
         state.darknessEffectScale = 0.0F;
         state.brightness = Math.max(0.0F, userBrightness);
      }
   }

   public static long displayedTime(Holder<WorldClock> clock, long serverTime, boolean customTime, long time) {
      return customTime && clock.is(WorldClocks.OVERWORLD) ? time : serverTime;
   }
}

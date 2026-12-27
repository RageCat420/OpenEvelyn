package Evelyn.client.api.utils.world;

import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.Level;

public final class ClientTime {
   private ClientTime() {
   }

   public static long dayTime(Level level) {
      Reference<WorldClock> clock = level.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).getOrThrow(WorldClocks.OVERWORLD);
      return level.clockManager().getTotalTicks(clock);
   }
}

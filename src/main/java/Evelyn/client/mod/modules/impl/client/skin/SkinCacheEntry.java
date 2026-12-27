package Evelyn.client.mod.modules.impl.client.skin;

import net.minecraft.resources.Identifier;

public record SkinCacheEntry(Identifier identifier, boolean slim, String playerName, long timestamp) {
   private static final long EXPIRE_TIME = 1800000L;

   public boolean isExpired() {
      return System.currentTimeMillis() - this.timestamp > 1800000L;
   }
}

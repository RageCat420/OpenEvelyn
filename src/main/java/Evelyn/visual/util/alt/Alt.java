package Evelyn.visual.util.alt;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;

public final class Alt {
   public static final Codec<Alt> CODEC = RecordCodecBuilder.create(
      instance -> instance.group(
            Codec.STRING.fieldOf("username").forGetter(Alt::getUsername),
            Codec.STRING.optionalFieldOf("refreshToken", "").forGetter(Alt::getRefreshToken),
            Codec.STRING.optionalFieldOf("accessToken", "").forGetter(Alt::getAccessToken),
            Codec.STRING.optionalFieldOf("userUUID", "").forGetter(Alt::getUserUUID),
            Codec.LONG.optionalFieldOf("lastRefreshedTime", 0L).forGetter(Alt::getLastRefreshedTime),
            Codec.STRING.optionalFieldOf("xuid", "").forGetter(Alt::getXuid)
         )
         .apply(instance, Alt::new)
   );
   private final String username;
   private final String refreshToken;
   private final String accessToken;
   private final String userUUID;
   private final long lastRefreshedTime;
   private final String xuid;

   public Alt(String text) {
      this(text, "", "", "", 0L, "");
   }

   public Alt(String text3, String text2, String text, String text4, long refreshedAt) {
      this(text3, text2, text, text4, refreshedAt, "");
   }

   public Alt(String text5, String text3, String text2, String text, long refreshedAt, String text4) {
      this.username = text5 == null ? "" : text5;
      this.refreshToken = text3 == null ? "" : text3;
      this.accessToken = text2 == null ? "" : text2;
      this.userUUID = text == null ? "" : text;
      this.lastRefreshedTime = refreshedAt;
      this.xuid = text4 == null ? "" : text4;
   }

   public String getUsername() {
      return this.username;
   }

   public String getRefreshToken() {
      return this.refreshToken;
   }

   public String getAccessToken() {
      return this.accessToken;
   }

   public String getUserUUID() {
      return this.userUUID;
   }

   public long getLastRefreshedTime() {
      return this.lastRefreshedTime;
   }

   public String getXuid() {
      return this.xuid;
   }

   public boolean isMicrosoft() {
      return !this.accessToken.isBlank() && !this.userUUID.isBlank();
   }

   public boolean canRefresh() {
      return !this.refreshToken.isBlank() && !this.userUUID.isBlank();
   }

   public boolean isExpired() {
      return this.isMicrosoft() && this.getLeftExpiringTime() <= 0L;
   }

   public long getLeftExpiringTime() {
      return !this.isMicrosoft() ? 0L : Math.max(0L, 86400L - (System.currentTimeMillis() / 1000L - this.lastRefreshedTime));
   }

   public UUID getProfileId() {
      if (this.isMicrosoft()) {
         try {
            String text = this.userUUID.trim();
            if (text.length() == 32) {
               text = text.substring(0, 8)
                  + "-"
                  + text.substring(8, 12)
                  + "-"
                  + text.substring(12, 16)
                  + "-"
                  + text.substring(16, 20)
                  + "-"
                  + text.substring(20);
            }

            return UUID.fromString(text);
         } catch (Exception error) {
         }
      }

      return UUIDUtil.createOfflinePlayerUUID(this.username);
   }
}

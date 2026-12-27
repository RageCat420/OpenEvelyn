package Evelyn.asm.accessors;

import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.minecraft.UserApiService.UserProperties;
import com.mojang.authlib.yggdrasil.ProfileResult;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import net.minecraft.client.telemetry.ClientTelemetryManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Minecraft.class)
public interface ITokenSession {
   @Accessor("profileFuture")
   CompletableFuture<ProfileResult> flowerProfileFuture();

   @Mutable
   @Accessor("user")
   void flowerUser(User user2);

   @Mutable
   @Accessor("profileFuture")
   void flowerProfile(CompletableFuture<ProfileResult> completableFuture);

   @Mutable
   @Accessor("userApiService")
   void flowerApi(UserApiService userApiService);

   @Mutable
   @Accessor("userPropertiesFuture")
   void flowerProperties(CompletableFuture<UserProperties> completableFuture);

   @Mutable
   @Accessor("playerSocialManager")
   void flowerSocial(PlayerSocialManager playerSocialManager2);

   @Mutable
   @Accessor("telemetryManager")
   void flowerTelemetry(ClientTelemetryManager clientTelemetryManager);

   @Mutable
   @Accessor("profileKeyPairManager")
   void flowerKeys(ProfileKeyPairManager profileKeyPairManager2);

   @Accessor("reportingContext")
   void flowerReports(ReportingContext reportingContext2);
}

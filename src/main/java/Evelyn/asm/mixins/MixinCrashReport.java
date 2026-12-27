package Evelyn.asm.mixins;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.CrashReport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(CrashReport.class)
public abstract class MixinCrashReport {
   @Inject(method = "getDetails()Ljava/lang/String;", at = @At("RETURN"), cancellable = true)
   private void confuseStackTrace(CallbackInfoReturnable<String> cir) {
      String s = (String)cir.getReturnValue();
      if (s != null && !s.isEmpty()) {
         String t = s.replace("dev/kissoo/", "a/c/")
            .replace("Evelyn.client.", "a.c.")
            .replace("Evelyn/", "b/d/")
            .replace("Evelyn.", "b.d.")
            .replace("skidonion/", "c/e/");
         cir.setReturnValue(t);
      }
   }
}

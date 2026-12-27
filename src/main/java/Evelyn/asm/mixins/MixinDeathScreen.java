package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.exploit.InPlaceRespawn;
import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DeathScreen.class)
public abstract class MixinDeathScreen extends Screen {
   @Shadow
   @Final
   private boolean hardcore;
   @Shadow
   @Final
   private List<Button> exitButtons;
   @Shadow
   private Button exitToTitleButton;

   protected MixinDeathScreen(Component title) {
      super(title);
   }

   @Inject(method = "init", at = @At("TAIL"))
   private void addInPlaceRespawnButton(CallbackInfo ci) {
      InPlaceRespawn module = InPlaceRespawn.INSTANCE;
      if (!this.hardcore && module != null && module.isOn()) {
         if (this.exitToTitleButton != null) {
            this.exitToTitleButton.setY(this.height / 4 + 120);
         }

         Button button = Button.builder(Component.literal("原地复活"), ignored -> module.respawnInPlace())
            .bounds(this.width / 2 - 100, this.height / 4 + 96, 200, 20)
            .build();
         button.active = false;
         this.exitButtons.add((Button)this.addRenderableWidget(button));
      }
   }
}

package Evelyn.asm.mixins;

import Evelyn.api.core.impl.FontManager;
import Evelyn.api.utils.memory.FramebufferLeakTracker;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.Event;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.DoAttackEvent;
import Evelyn.client.api.events.impl.GameLeftEvent;
import Evelyn.client.api.events.impl.OpenScreenEvent;
import Evelyn.client.api.events.impl.ResizeEvent;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.render.LateMenuOverlay;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.client.mod.modules.impl.combat.AutoRegear;
import Evelyn.client.mod.modules.impl.misc.IRC;
import Evelyn.client.mod.modules.impl.player.InteractTweaks;
import Evelyn.client.optimizations.FrameInterpolation;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.FramerateLimiter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.main.GameConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MixinMinecraftClient implements LateMenuOverlay {
   @Shadow
   @Final
   public Gui gui;
   @Shadow
   public int missTime;
   @Shadow
   public LocalPlayer player;
   @Shadow
   public HitResult hitResult;
   @Shadow
   public MultiPlayerGameMode gameMode;
   @Final
   @Shadow
   public ParticleEngine particleEngine;
   @Shadow
   public ClientLevel level;
   @Shadow
   private IntegratedServer singleplayerServer;
   @Shadow
   public Screen screen;
   @Shadow
   @Final
   private Window window;
   @Unique
   private static long alienStartTs = 0L;
   @Unique
   private static String currentBetaUser = null;

   @Inject(method = "resizeGui", at = @At("TAIL"))
   private void captureResize(CallbackInfo ci) {
      FlowerClient.EVENT_BUS.post(new ResizeEvent(this.window));
   }

   @Redirect(method = "renderFrame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/FramerateLimiter;limitDisplayFPS(I)V"), require = 0)
   public void fpsHook(int fps) {
      if (ClientSetting.INSTANCE != null && !ClientSetting.INSTANCE.fuckFPSLimit.getValue()) {
         FramerateLimiter.limitDisplayFPS(fps);
      }
   }

   @Inject(method = "<init>", at = @At("TAIL"))
   private void postWindowInit(GameConfig args, CallbackInfo ci) {
      try {
         FontManager.init();
      } catch (Throwable t) {
         System.err.println("[FlowerClient] FontManager init failed; continuing startup.");
         t.printStackTrace();
      }

      alienStartTs = System.currentTimeMillis();
      if (currentBetaUser == null) {
         currentBetaUser = System.getProperty("flowerClient.betaUser", "Unknown");
      }
   }

   @Inject(method = "run", at = @At("HEAD"))
   private void touchWrapperMcBeforeInit(CallbackInfo ci) {
      Object _mc = Wrapper.mc;
   }

   @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
   private void onSetScreen(Screen screen, CallbackInfo info) {
      if (screen instanceof InventoryScreen
         && AutoRegear.INSTANCE != null
         && AutoRegear.INSTANCE.silentScreenActive
         && this.player != null
         && this.player.containerMenu instanceof ShulkerBoxMenu) {
         info.cancel();
      } else {
         if (screen instanceof ShulkerBoxScreen) {
            if (AutoRegear.INSTANCE != null && AutoRegear.INSTANCE.isOn()) {
               if (AutoRegear.INSTANCE.silentDisplay.getValue()) {
                  if (this.screen instanceof InventoryScreen) {
                     return;
                  }

                  AutoRegear.INSTANCE.silentScreenActive = true;
                  info.cancel();
               }

               return;
            }

            OpenScreenEvent event = OpenScreenEvent.get(screen);
            FlowerClient.EVENT_BUS.post(event);
            if (event.isCancelled()) {
               info.cancel();
            }
         }
      }
   }

   @Inject(method = "runTick", at = @At("HEAD"))
   private void onRenderHead(boolean tick, CallbackInfo ci) {
      FramebufferLeakTracker.INSTANCE.onRenderTick();
   }

   @Inject(
      method = "renderFrame",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;flipFrame(Lcom/mojang/blaze3d/TracyFrameCapture;)V")
   )
   private void beforeSwapBuffers(boolean tick, CallbackInfo ci) {
      FrameInterpolation.interp();
   }

   @Inject(at = @At("HEAD"), method = "tick()V")
   public void tickHead(CallbackInfo info) {
      FramebufferLeakTracker.INSTANCE.tick();
      if (AutoRegear.INSTANCE != null
         && AutoRegear.INSTANCE.silentScreenActive
         && (this.player == null || !(this.player.containerMenu instanceof ShulkerBoxMenu))) {
         AutoRegear.INSTANCE.silentScreenActive = false;
      }

      try {
         FlowerClient.EVENT_BUS.post(ClientTickEvent.get(Event.Stage.Pre));
      } catch (Exception error2) {
         error2.printStackTrace();
         if (ClientSetting.INSTANCE != null && ClientSetting.INSTANCE.debug.getValue()) {
            CommandManager.sendMessage("§4An error has occurred (MinecraftClient.tick() [HEAD]) Message: [" + error2.getMessage() + "]");
         }
      }
   }

   @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
   private void flower$blockIrcAttack(CallbackInfoReturnable<Boolean> cir) {
      if (this.hitResult instanceof EntityHitResult ehr && ehr.getEntity() instanceof Player target && IRC.shouldProtectIrcUser(target.getGameProfile().name())) {
         cir.setReturnValue(false);
      }
   }

   @Inject(
      method = "startAttack",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/HitResult;getType()Lnet/minecraft/world/phys/HitResult$Type;", shift = Shift.BEFORE)
   )
   public void onAttack(CallbackInfoReturnable<Boolean> cir) {
      FlowerClient.EVENT_BUS.post(DoAttackEvent.getPre());
   }

   @Inject(
      method = "startAttack",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;swing(Lnet/minecraft/world/InteractionHand;)V", shift = Shift.AFTER)
   )
   public void onAttackPost(CallbackInfoReturnable<Boolean> cir) {
      FlowerClient.EVENT_BUS.post(DoAttackEvent.getPost());
   }

   @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At("HEAD"))
   private void onDisconnect(Screen screen, boolean keepResourcePacks, boolean stopSound, CallbackInfo info) {
      if (this.level != null) {
         FlowerClient.EVENT_BUS.post(GameLeftEvent.INSTANCE);
      }
   }

   @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At("HEAD"))
   private void clearTitleMixin(Screen screen, boolean keepResourcePacks, boolean stopSound, CallbackInfo info) {
      if (ClientSetting.INSTANCE != null && ClientSetting.INSTANCE.titleFix.getValue()) {
         this.gui.clearTitles();
         this.gui.resetTitleTimes();
      }
   }

   @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
   private void handleBlockBreaking(boolean breaking, CallbackInfo ci) {
      if (this.missTime <= 0 && this.player.isUsingItem() && InteractTweaks.INSTANCE != null && InteractTweaks.INSTANCE.multiTask()) {
         if (breaking && this.hitResult != null && this.hitResult.getType() == Type.BLOCK) {
            BlockHitResult blockHitResult = (BlockHitResult)this.hitResult;
            BlockPos blockPos = blockHitResult.getBlockPos();
            if (!this.level.getBlockState(blockPos).isAir()) {
               Direction direction = blockHitResult.getDirection();
               if (this.gameMode.continueDestroyBlock(blockPos, direction)) {
                  this.level.addBreakingBlockEffect(blockPos, direction);
                  this.player.swing(InteractionHand.MAIN_HAND);
               }
            }
         } else {
            this.gameMode.stopDestroyBlock();
         }

         ci.cancel();
      }
   }

   @Inject(at = @At("TAIL"), method = "tick()V")
   public void tickTail(CallbackInfo info) {
      try {
         FlowerClient.EVENT_BUS.post(ClientTickEvent.get(Event.Stage.Post));
      } catch (Exception error2) {
         error2.printStackTrace();
         if (ClientSetting.INSTANCE != null && ClientSetting.INSTANCE.debug.getValue()) {
            CommandManager.sendMessage("§4An error has occurred (MinecraftClient.tick() [TAIL]) Message: [" + error2.getMessage() + "]");
         }
      }
   }

   @Overwrite
   private String createTitle() {
      return "Evelyn";
   }

   @Shadow
   public ClientPacketListener getConnection() {
      return null;
   }

   @Shadow
   public ServerData getCurrentServer() {
      return null;
   }

   @Override
   public void flowerExtractMenuOverlay(GuiGraphicsExtractor graphics) {
   }

   @Override
   public void flowerRenderMenuOverlay() {
   }
}

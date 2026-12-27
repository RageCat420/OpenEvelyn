package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.DeathEvent;
import Evelyn.client.api.utils.render.EntityDrawing;
import Evelyn.client.api.utils.render.ModelPlayer;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;

public class DeadESP extends PortModule {
   public static DeadESP INSTANCE;
   public final EnumSetting<DeadESP.Mode> mode = this.add(new EnumSetting<>("Mode", DeadESP.Mode.Sleep));
   public final SliderSetting sleepTime = this.add(
      new SliderSetting("SleepTime", 2.5, 1.0, 30.0, 0.5, () -> this.mode.getValue() == DeadESP.Mode.Sleep).setSuffix("s")
   );
   public final SliderSetting sleepY = this.add(new SliderSetting("SleepY", 0.35, 0.0, 1.0, 0.05, () -> this.mode.getValue() == DeadESP.Mode.Sleep));
   public final SliderSetting alphaTime = this.add(
      new SliderSetting("AlphaTime", 3.0, 0.5, 10.0, 0.1, () -> this.mode.getValue() == DeadESP.Mode.Alpha).setSuffix("s")
   );
   public final ColorSetting fill = this.add(
      new ColorSetting("Fill", new Color(255, 255, 255, 110), () -> this.mode.getValue() == DeadESP.Mode.Alpha).injectBoolean(true)
   );
   public final ColorSetting line = this.add(
      new ColorSetting("Line", new Color(255, 255, 255, 160), () -> this.mode.getValue() == DeadESP.Mode.Alpha).injectBoolean(true)
   );
   private final CopyOnWriteArrayList<DeadESP.Ghost> ghosts = new CopyOnWriteArrayList<>();

   public DeadESP() {
      super("DeadESP", "死亡残影");
      INSTANCE = this;
   }

   @Override
   public void onDisable() {
      this.ghosts.clear();
   }

   @EventListener
   public void onDeath(DeathEvent event) {
      Player targetPlayer = event.getPlayer();
      if (!Module.nullCheck() && targetPlayer != null && targetPlayer != mc.player) {
         boolean mode2 = this.mode.getValue() == DeadESP.Mode.Sleep;
         RemotePlayer remotePlayer = new RemotePlayer(mc.level, new GameProfile(targetPlayer.getGameProfile().id(), "", targetPlayer.getGameProfile().properties()));
         remotePlayer.copyPosition(targetPlayer);
         if (mode2) {
            remotePlayer.setPos(targetPlayer.getX(), targetPlayer.getY() + this.sleepY.getValue(), targetPlayer.getZ());
         }

         remotePlayer.setOldPosAndRot();
         remotePlayer.yBodyRot = remotePlayer.yBodyRotO = targetPlayer.yBodyRot;
         remotePlayer.yHeadRot = remotePlayer.yHeadRotO = targetPlayer.yHeadRot;
         remotePlayer.setHealth(20.0F);
         remotePlayer.setItemInHand(InteractionHand.MAIN_HAND, targetPlayer.getMainHandItem().copy());
         remotePlayer.setItemInHand(InteractionHand.OFF_HAND, targetPlayer.getOffhandItem().copy());
         remotePlayer.setPose(mode2 ? Pose.SLEEPING : Pose.STANDING);
         long sleepTimeValue = (long)((mode2 ? this.sleepTime.getValue() : this.alphaTime.getValue()) * 1000.0);
         this.ghosts.add(new DeadESP.Ghost(remotePlayer, mode2 ? null : new ModelPlayer(remotePlayer), mc.level, System.currentTimeMillis(), sleepTimeValue));
      }
   }

   @Override
   public void onRender3D(PoseStack poseStack) {
      long now = System.currentTimeMillis();
      this.ghosts.removeIf(candidateGhost -> now - candidateGhost.start() >= candidateGhost.life() || candidateGhost.level() != mc.level);
      if (!Module.nullCheck() && !this.ghosts.isEmpty()) {
         float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
         boolean needsFlush = false;

         for (DeadESP.Ghost ghost : this.ghosts) {
            if (ghost.model() == null) {
               EntityDrawing.submit(ghost.player(), poseStack, partialTick);
               needsFlush = true;
            } else {
               ghost.model().render(poseStack, this.fill, this.line, pulse((double)(now - ghost.start()) / ghost.life()), 0.0, 1.0, 0.0, true, false);
            }
         }

         if (needsFlush) {
            mc.gameRenderer.getFeatureRenderDispatcher().renderAllFeatures();
            mc.renderBuffers().bufferSource().endBatch();
         }
      }
   }

   private static double pulse(double progress) {
      double phase = Math.max(0.0, Math.min(1.0, progress)) * 3.0;
      if (phase < 1.0) {
         return 0.75 - 0.5 * phase;
      } else {
         return phase < 2.0 ? 0.25 + 0.5 * (phase - 1.0) : 0.75 * (3.0 - phase);
      }
   }

   private record Ghost(RemotePlayer player, ModelPlayer model, ClientLevel level, long start, long life) {
   }

   public enum Mode {
      Sleep,
      Alpha;
   }
}

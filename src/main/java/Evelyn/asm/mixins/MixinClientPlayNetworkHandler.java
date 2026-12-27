package Evelyn.asm.mixins;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.EntityVelocityUpdateEvent;
import Evelyn.client.api.events.impl.GameLeftEvent;
import Evelyn.client.api.events.impl.InventoryS2CPacketEvent;
import Evelyn.client.api.events.impl.S2CCloseScreenEvent;
import Evelyn.client.api.events.impl.SendMessageEvent;
import Evelyn.client.api.events.impl.ServerChangePositionEvent;
import Evelyn.client.api.utils.player.PacketMotion;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.core.impl.RotationManager;
import Evelyn.client.mod.commands.impl.SpearFixCommand;
import Evelyn.client.mod.modules.impl.exploit.AntiPacket;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.CommonListenerCookie;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundStartConfigurationPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class MixinClientPlayNetworkHandler extends ClientCommonPacketListenerImpl {
   @Shadow
   private ClientLevel level;
   @Unique
   private boolean alien$worldNotNull;
   @Unique
   private boolean ignore;
   @Unique
   private static final int FLOWER_MAX_PARTICLES_PER_PACKET = 1024;
   @Unique
   private static final int FLOWER_MAX_PACKET_PARTICLES_PER_TICK = 4096;
   @Unique
   private ClientLevel flower$particleBudgetLevel;
   @Unique
   private int flower$particleBudgetTick = Integer.MIN_VALUE;
   @Unique
   private int flower$packetParticlesUsed;
   @Unique
   private int flower$particlePacketCount;
   @Unique
   private long flower$lastParticleLimitNotice;
   @Unique
   private boolean flower$noRotate;
   @Unique
   private float flower$correctionYaw;
   @Unique
   private float flower$correctionPitch;

   protected MixinClientPlayNetworkHandler(Minecraft client, Connection connection, CommonListenerCookie connectionState) {
      super(client, connection, connectionState);
   }

   @Inject(
      method = "handleParticleEvent",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
         shift = Shift.AFTER
      ),
      cancellable = true
   )
   private void flower$limitParticlePacket(ClientboundLevelParticlesPacket packet, CallbackInfo ci) {
      int requested = packet.getCount();
      if (this.level != null
         && requested >= 0
         && Double.isFinite(packet.getX())
         && Double.isFinite(packet.getY())
         && Double.isFinite(packet.getZ())
         && Float.isFinite(packet.getXDist())
         && Float.isFinite(packet.getYDist())
         && Float.isFinite(packet.getZDist())
         && Float.isFinite(packet.getMaxSpeed())) {
         int tick = this.minecraft.gui.getGuiTicks();
         if (this.flower$particleBudgetLevel != this.level || this.flower$particleBudgetTick != tick) {
            this.flower$particleBudgetLevel = this.level;
            this.flower$particleBudgetTick = tick;
            this.flower$packetParticlesUsed = 0;
         }

         int remaining = 4096 - this.flower$packetParticlesUsed;
         int allowed = Math.min(requested == 0 ? 1 : requested, Math.min(1024, remaining));
         if (allowed <= 0) {
            this.flower$noticeParticleLimit(requested, 0);
            ci.cancel();
         } else {
            this.flower$particlePacketCount = requested == 0 ? 0 : allowed;
            this.flower$packetParticlesUsed += allowed;
            if (requested > allowed) {
               this.flower$noticeParticleLimit(requested, allowed);
            }
         }
      } else {
         this.flower$noticeParticleLimit(requested, 0);
         ci.cancel();
      }
   }

   @Redirect(
      method = "handleParticleEvent",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/game/ClientboundLevelParticlesPacket;getCount()I"),
      require = 2
   )
   private int flower$boundedParticleCount(ClientboundLevelParticlesPacket packet) {
      return this.flower$particlePacketCount;
   }

   @Unique
   private void flower$noticeParticleLimit(int requested, int allowed) {
      long now = System.nanoTime();
      if (now - this.flower$lastParticleLimitNotice >= 5000000000L) {
         this.flower$lastParticleLimitNotice = now;
         System.err.println("[FlowerClient/Particles] Limited server particle count " + requested + " to " + allowed);
      }
   }

   @Inject(
      method = "handleConfigurationStart",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
         shift = Shift.AFTER
      )
   )
   private void onEnterReconfiguration(ClientboundStartConfigurationPacket packet, CallbackInfo info) {
      FlowerClient.EVENT_BUS.post(GameLeftEvent.INSTANCE);
   }

   @Inject(method = "handleLogin", at = @At("HEAD"))
   private void onGameJoinHead(ClientboundLoginPacket packet, CallbackInfo info) {
      this.alien$worldNotNull = this.level != null;
   }

   @Inject(method = "handleLogin", at = @At("TAIL"))
   private void onGameJoinTail(ClientboundLoginPacket packet, CallbackInfo info) {
      if (this.alien$worldNotNull) {
         FlowerClient.EVENT_BUS.post(GameLeftEvent.INSTANCE);
      }
   }

   @Shadow
   public abstract void sendChat(String text);

   @Inject(
      method = "handleContainerContent",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
         shift = Shift.AFTER
      ),
      cancellable = true
   )
   public void onInventoryS2CPacket(ClientboundContainerSetContentPacket packet, CallbackInfo ci) {
      InventoryS2CPacketEvent event = InventoryS2CPacketEvent.get(packet);
      FlowerClient.EVENT_BUS.post(event);
      if (event.isCancelled()) {
         ci.cancel();
      }
   }

   @Inject(method = "sendChat", at = @At("HEAD"), cancellable = true)
   private void onSendChatMessage(String message, CallbackInfo ci) {
      if (!this.ignore) {
         if (message.equals(".spearfix") || message.startsWith(".spearfix ")) {
            String[] parts = message.trim().split("\\s+");
            String[] parameters = new String[Math.max(0, parts.length - 1)];
            if (parameters.length > 0) {
               System.arraycopy(parts, 1, parameters, 0, parameters.length);
            }

            if (!SpearFixCommand.handle(parameters, CommandManager::sendMessage)) {
               CommandManager.sendMessage("§4Parameter error §r.spearfix §7noslow <true|false>");
            }

            ci.cancel();
         } else if (message.startsWith(FlowerClient.getPrefix()) && FlowerClient.COMMAND != null) {
            FlowerClient.COMMAND.command(message.split(" "));
            ci.cancel();
         } else {
            SendMessageEvent event = SendMessageEvent.get(message);
            FlowerClient.EVENT_BUS.post(event);
            if (event.isCancelled()) {
               ci.cancel();
            } else if (!event.message.equals(event.defaultMessage)) {
               this.ignore = true;
               this.sendChat(event.message);
               this.ignore = false;
               ci.cancel();
            }
         }
      }
   }

   @Inject(
      method = "handleContainerClose",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
         shift = Shift.AFTER
      ),
      cancellable = true
   )
   public void onCloseScreen(ClientboundContainerClosePacket packet, CallbackInfo ci) {
      S2CCloseScreenEvent event = S2CCloseScreenEvent.get();
      FlowerClient.EVENT_BUS.post(event);
      if (event.isCancelled()) {
         ci.cancel();
      }
   }

   @Redirect(
      method = "handleSetEntityMotion",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;lerpMotion(Lnet/minecraft/world/phys/Vec3;)V")
   )
   private void velocityHook(Entity instance, Vec3 motion) {
      EntityVelocityUpdateEvent event = EntityVelocityUpdateEvent.get(instance, motion.x, motion.y, motion.z, false);
      FlowerClient.EVENT_BUS.post(event);
      if (!event.isCancelled()) {
         instance.lerpMotion(new Vec3(event.getX(), event.getY(), event.getZ()));
      }
   }

   @Redirect(method = "handleExplosion", at = @At(value = "INVOKE", target = "Ljava/util/Optional;ifPresent(Ljava/util/function/Consumer;)V"))
   private void explosionVelocityHook(Optional<Vec3> knockback, Consumer<Vec3> vanillaConsumer) {
      if (!knockback.isEmpty()) {
         Vec3 motion = knockback.orElseThrow();
         EntityVelocityUpdateEvent event = EntityVelocityUpdateEvent.get(this.minecraft.player, motion.x, motion.y, motion.z, true);
         FlowerClient.EVENT_BUS.post(event);
         if (!event.isCancelled()) {
            vanillaConsumer.accept(new Vec3(event.getX(), event.getY(), event.getZ()));
         }
      }
   }

   @Shadow
   private static boolean setValuesFromPositionPacket(PositionMoveRotation change, Set<Relative> relatives, Entity entity, boolean interpolate) {
      throw new AssertionError("Mixin shadow");
   }

   @Inject(
      method = "handleMovePlayer",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
         shift = Shift.AFTER
      )
   )
   private void prepareCorrection(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
      this.flower$noRotate = AntiPacket.INSTANCE != null
         && FlowerClient.SERVER != null
         && FlowerClient.ROTATION != null
         && this.minecraft.player != null
         && AntiPacket.INSTANCE.isOn()
         && AntiPacket.INSTANCE.s2CRotate.getValue()
         && FlowerClient.SERVER.playerNull.passedS(0.25);
   }

   @Redirect(
      method = "handleMovePlayer",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;setValuesFromPositionPacket(Lnet/minecraft/world/entity/PositionMoveRotation;Ljava/util/Set;Lnet/minecraft/world/entity/Entity;Z)Z"
      )
   )
   private boolean applyCorrection(PositionMoveRotation change, Set<Relative> relatives, Entity entity, boolean interpolate) {
      if (!this.flower$noRotate) {
         return setValuesFromPositionPacket(change, relatives, entity, interpolate);
      }

      PositionMoveRotation current = PositionMoveRotation.of(entity);
      PositionMoveRotation absolute = PositionMoveRotation.calculateAbsolute(
         current.withRotation(FlowerClient.ROTATION.getLastYaw(), FlowerClient.ROTATION.getLastPitch()), change, relatives
      );
      boolean applyYaw = AntiPacket.INSTANCE.applyYaw.getValue();
      this.flower$correctionYaw = RotationManager.sanitizeYaw(applyYaw ? absolute.yRot() : FlowerClient.ROTATION.getLastYaw(), entity.getYRot());
      this.flower$correctionPitch = RotationManager.sanitizePitch(applyYaw ? absolute.xRot() : FlowerClient.ROTATION.getLastPitch(), entity.getXRot());
      return setValuesFromPositionPacket(
         PacketMotion.preservingView(current, change, relatives, FlowerClient.ROTATION.getLastYaw(), FlowerClient.ROTATION.getLastPitch()),
         Set.of(),
         entity,
         interpolate
      );
   }

   @Redirect(method = "handleMovePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getYRot()F"))
   private float correctionYaw(Player player) {
      return this.flower$noRotate && !player.isPassenger() ? this.flower$correctionYaw : player.getYRot();
   }

   @Redirect(method = "handleMovePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getXRot()F"))
   private float correctionPitch(Player player) {
      return this.flower$noRotate && !player.isPassenger() ? this.flower$correctionPitch : player.getXRot();
   }

   @Inject(method = "handleMovePlayer", at = @At("TAIL"))
   private void finishCorrection(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
      if (this.flower$noRotate) {
         FlowerClient.EVENT_BUS.post(ServerChangePositionEvent.INSTANCE);
      }
   }
}

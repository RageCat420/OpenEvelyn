package Evelyn.asm.mixins;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.EntitySpawnEvent;
import Evelyn.client.api.events.impl.EntitySpawnedEvent;
import Evelyn.client.api.events.impl.RemoveEntityEvent;
import Evelyn.client.api.events.impl.TickEntityEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class MixinClientWorld {
   @Shadow
   public abstract Entity getEntity(int entityId);

   @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
   public void onTickEntity(Entity entity, CallbackInfo ci) {
      TickEntityEvent event = TickEntityEvent.get(entity);
      FlowerClient.EVENT_BUS.post(event);
      if (event.isCancelled()) {
         ci.cancel();
      }
   }

   @Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
   public void onAddEntity(Entity entity, CallbackInfo ci) {
      EntitySpawnEvent event = EntitySpawnEvent.get(entity);
      FlowerClient.EVENT_BUS.post(event);
      if (event.isCancelled()) {
         ci.cancel();
      }
   }

   @Inject(method = "removeEntity", at = @At("HEAD"))
   private void hookRemoveEntity(int entityId, RemovalReason removalReason, CallbackInfo ci) {
      Entity entity = this.getEntity(entityId);
      if (entity != null) {
         RemoveEntityEvent removeEntityEvent = RemoveEntityEvent.get(entity, removalReason);
         FlowerClient.EVENT_BUS.post(removeEntityEvent);
      }
   }

   @Inject(method = "addEntity", at = @At("TAIL"))
   public void onAddEntityTail(Entity entity, CallbackInfo ci) {
      EntitySpawnedEvent event = EntitySpawnedEvent.get(entity);
      FlowerClient.EVENT_BUS.post(event);
   }
}

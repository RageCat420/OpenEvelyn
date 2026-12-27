package Evelyn.asm.mixins;

import Evelyn.client.api.utils.render.EntityRenderMetadata;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(EntityRenderState.class)
public class MixinEntityRenderState implements EntityRenderMetadata {
   @Unique
   private Entity flowerEntity;
   @Unique
   private boolean flowerProne;
   @Unique
   private float flowerOpacity = 1.0F;

   @Override
   public Entity flowerEntity() {
      return this.flowerEntity;
   }

   @Override
   public void flowerEntity(Entity entity) {
      this.flowerEntity = entity;
   }

   @Override
   public boolean flowerProne() {
      return this.flowerProne;
   }

   @Override
   public void flowerProne(boolean prone) {
      this.flowerProne = prone;
   }

   @Override
   public float flowerOpacity() {
      return this.flowerOpacity;
   }

   @Override
   public void flowerOpacity(float opacity) {
      this.flowerOpacity = opacity;
   }
}

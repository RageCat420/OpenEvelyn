package Evelyn.client.api.utils.render;

import net.minecraft.world.entity.Entity;

public interface EntityRenderMetadata {
   Entity flowerEntity();

   void flowerEntity(Entity entity);

   boolean flowerProne();

   void flowerProne(boolean prone);

   float flowerOpacity();

   void flowerOpacity(float opacity);
}

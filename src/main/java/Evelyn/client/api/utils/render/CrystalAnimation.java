package Evelyn.client.api.utils.render;

import net.minecraft.util.Mth;

public final class CrystalAnimation {
   private CrystalAnimation() {
   }

   public static float yOffset(float age, boolean bobbing, float speed, float height, float offset) {
      if (!bobbing) {
         return -1.0F + offset;
      }

      float wave = Mth.sin(age * speed * 0.2F) / 2.0F + 0.5F;
      float vanilla = (wave * wave + wave) * 0.4F - 1.4F;
      return -1.0F + (vanilla + 1.0F) * height + offset;
   }

   public static float rotation(float degrees, float speed, float offset) {
      return degrees * speed + offset;
   }
}

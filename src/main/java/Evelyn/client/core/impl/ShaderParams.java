package Evelyn.client.core.impl;

import java.awt.Color;

public interface ShaderParams {
   float getSpeed();

   Color getFillColor();

   float getMaxSample();

   float getDivider();

   float getRadius();

   float getSmoothness();

   float getAlpha();

   default boolean isOuterGlowOnly() {
      return false;
   }

   Color getPulseColor();

   float getPulseSpeed();

   Color getSmoke1();

   Color getSmoke2();

   Color getSmoke3();

   Color getSmoke4();

   float getStep();

   int getOctaves();

   static ShaderParams defaults() {
      return new ShaderParams() {
         private final Color white = new Color(255, 255, 255);

         @Override
         public float getSpeed() {
            return 4.0F;
         }

         @Override
         public Color getFillColor() {
            return this.white;
         }

         @Override
         public float getMaxSample() {
            return 10.0F;
         }

         @Override
         public float getDivider() {
            return 150.0F;
         }

         @Override
         public float getRadius() {
            return 2.0F;
         }

         @Override
         public float getSmoothness() {
            return 1.0F;
         }

         @Override
         public float getAlpha() {
            return 255.0F;
         }

         @Override
         public Color getPulseColor() {
            return this.white;
         }

         @Override
         public float getPulseSpeed() {
            return 10.0F;
         }

         @Override
         public Color getSmoke1() {
            return this.white;
         }

         @Override
         public Color getSmoke2() {
            return this.white;
         }

         @Override
         public Color getSmoke3() {
            return this.white;
         }

         @Override
         public Color getSmoke4() {
            return this.white;
         }

         @Override
         public float getStep() {
            return 0.5F;
         }

         @Override
         public int getOctaves() {
            return 10;
         }
      };
   }
}

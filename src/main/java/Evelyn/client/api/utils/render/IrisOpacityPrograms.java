package Evelyn.client.api.utils.render;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

public final class IrisOpacityPrograms {
   private IrisOpacityPrograms() {
   }

   public static Object select(Object world) {
      try {
         if ((Boolean)IrisOpacityPrograms.Access.shadows.invoke(null)) {
            return null;
         }

         String key;
         if ((Boolean)IrisOpacityPrograms.Access.handActive.invoke(IrisOpacityPrograms.Access.hand)) {
            key = "HAND_WATER_DIFFUSE";
         } else {
            key = (Boolean)IrisOpacityPrograms.Access.blockEntities.invoke(null, world) ? "BE_TRANSLUCENT" : "ENTITIES_TRANSLUCENT";
         }

         return IrisOpacityPrograms.Access.keys.get(key);
      } catch (ReflectiveOperationException error) {
         throw new IllegalStateException("Iris translucent model program", error);
      }
   }

   private static final class Access {
      static final Object hand;
      static final Method handActive;
      static final Method shadows;
      static final Method blockEntities;
      static final Map<String, Object> keys = new HashMap<>();

      static {
         try {
            Class<?> handType = Class.forName("net.irisshaders.iris.pathways.HandRenderer");
            hand = handType.getField("INSTANCE").get(null);
            handActive = handType.getMethod("isActive");
            shadows = Class.forName("net.irisshaders.iris.shadows.ShadowRenderingState").getMethod("areShadowsCurrentlyBeingRendered");
            blockEntities = Class.forName("net.irisshaders.iris.pipeline.programs.ShaderOverrides")
               .getMethod("isBlockEntities", Class.forName("net.irisshaders.iris.pipeline.IrisRenderingPipeline"));
            Class<?> keyType = Class.forName("net.irisshaders.iris.pipeline.programs.ShaderKey");

            for (String name : new String[]{"HAND_WATER_DIFFUSE", "BE_TRANSLUCENT", "ENTITIES_TRANSLUCENT"}) {
               keys.put(name, keyType.getField(name).get(null));
            }
         } catch (ReflectiveOperationException error) {
            throw new ExceptionInInitializerError(error);
         }
      }
   }
}

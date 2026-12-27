package Evelyn.client.api.utils.render;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;

public final class PresentationBuffers {
   private static final List<ByteBufferBuilder> ALLOCATED = new ArrayList<>();

   private PresentationBuffers() {
   }

   public static ByteBufferBuilder allocate(int nativeSize) {
      ByteBufferBuilder memory = new ByteBufferBuilder(Math.min(65536, Math.max(4096, nativeSize)));
      ALLOCATED.add(memory);
      return memory;
   }

   static {
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)client -> {
         ALLOCATED.forEach(ByteBufferBuilder::close);
         ALLOCATED.clear();
      });
   }
}

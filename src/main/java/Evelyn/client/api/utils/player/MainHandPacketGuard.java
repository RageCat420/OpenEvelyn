package Evelyn.client.api.utils.player;

import java.util.ArrayDeque;
import java.util.Objects;

public final class MainHandPacketGuard {
   private static final Object LOCK = new Object();
   private static final ArrayDeque<Runnable> PENDING = new ArrayDeque<>();
   private static boolean running;

   private MainHandPacketGuard() {
   }

   public static void run(Runnable action) {
      Objects.requireNonNull(action);
      synchronized (LOCK) {
         if (running) {
            PENDING.addLast(action);
         } else {
            running = true;

            try {
               action.run();

               while (!PENDING.isEmpty()) {
                  PENDING.removeFirst().run();
               }
            } finally {
               PENDING.clear();
               running = false;
            }
         }
      }
   }
}

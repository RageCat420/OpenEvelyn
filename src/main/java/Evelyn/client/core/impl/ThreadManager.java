package Evelyn.client.core.impl;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.render.JelloUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.client.mod.modules.impl.combat.AutoAnchor;
import Evelyn.client.mod.modules.impl.render.HoleESP;
import Evelyn.client.mod.modules.impl.render.PlaceRender;
import com.google.common.collect.Lists;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;

public class ThreadManager implements Wrapper {
   private static volatile boolean shuttingDown;
   public static final ExecutorService EXECUTOR = Executors.newCachedThreadPool(r -> {
      Thread thread = new Thread(r, "FlowerClient-Worker");
      thread.setDaemon(true);
      return thread;
   });
   public static ThreadManager.ClientService clientService;
   public volatile Iterable<Entity> threadSafeEntityList = Collections.emptyList();
   public volatile List<AbstractClientPlayer> threadSafePlayersList = Collections.emptyList();
   public volatile boolean tickRunning = false;

   public ThreadManager() {
      this(false);
   }

   /** Offline mode skips the legacy event subscription and scanner thread; {@link #updateOffline} fills the snapshots. */
   public ThreadManager(boolean offline) {
      if (!offline) {
         this.init();
      }
   }

   public void init() {
      FlowerClient.EVENT_BUS.subscribe(this);
      clientService = new ThreadManager.ClientService();
      clientService.setName("AlienClientService");
      clientService.setDaemon(true);
      clientService.start();
   }

   public void updateOffline(net.minecraft.client.multiplayer.ClientLevel level) {
      if (level == null || mc.player == null) {
         this.threadSafeEntityList = Collections.emptyList();
         this.threadSafePlayersList = Collections.emptyList();
      } else {
         this.threadSafeEntityList = Lists.newArrayList(level.entitiesForRendering());
         this.threadSafePlayersList = Lists.newArrayList(level.players());
      }
   }

   public Iterable<Entity> getEntities() {
      return this.threadSafeEntityList;
   }

   public List<AbstractClientPlayer> getPlayers() {
      return this.threadSafePlayersList;
   }

   public void execute(Runnable runnable) {
      if (!shuttingDown) {
         EXECUTOR.execute(runnable);
      }
   }

   public static void shutdown() {
      shuttingDown = true;
      if (clientService != null) {
         clientService.interrupt();
      }

      EXECUTOR.shutdownNow();
   }

   @EventListener(priority = 200)
   public void onEvent(ClientTickEvent event) {
      FlowerClient.POP.onUpdate();
      FlowerClient.SERVER.onUpdate();
      if (event.isPre()) {
         JelloUtil.updateJello();
         this.tickRunning = true;
         BlockUtil.placedPos.forEach(pos -> PlaceRender.INSTANCE.create(pos));
         BlockUtil.placedPos.clear();
         FlowerClient.PLAYER.onUpdate();
         if (!Module.nullCheck()) {
            FlowerClient.EVENT_BUS.post(UpdateEvent.INSTANCE);
         }
      } else {
         this.tickRunning = false;
         if (mc.level == null || mc.player == null) {
            return;
         }

         this.threadSafeEntityList = Lists.newArrayList(mc.level.entitiesForRendering());
         this.threadSafePlayersList = Lists.newArrayList(mc.level.players());
      }

      if (!shuttingDown && (!clientService.isAlive() || clientService.isInterrupted())) {
         clientService = new ThreadManager.ClientService();
         clientService.setName("AlienService");
         clientService.setDaemon(true);
         clientService.start();
      }
   }

   public class ClientService extends Thread {
      @Override
      public void run() {
         while (!Thread.currentThread().isInterrupted() && !ThreadManager.shuttingDown) {
            try {
               while (ThreadManager.this.tickRunning && !Thread.currentThread().isInterrupted() && !ThreadManager.shuttingDown) {
                  Thread.sleep(1L);
               }

               if (Thread.currentThread().isInterrupted() || ThreadManager.shuttingDown) {
                  break;
               }

               if (HoleESP.INSTANCE != null) {
                  HoleESP.INSTANCE.onThread();
               }

               if (AutoAnchor.INSTANCE != null) {
                  AutoAnchor.INSTANCE.onThread();
               }

               boolean scannerActive = HoleESP.INSTANCE != null && HoleESP.INSTANCE.isOn() || AutoAnchor.INSTANCE != null && AutoAnchor.INSTANCE.isOn();
               Thread.sleep(scannerActive ? 1L : 25L);
            } catch (InterruptedException interrupted) {
               Thread.currentThread().interrupt();
               break;
            } catch (Exception error2) {
               error2.printStackTrace();
               if (ClientSetting.INSTANCE != null && ClientSetting.INSTANCE.debug.getValue()) {
                  CommandManager.sendMessage("§4An error has occurred [Thread] Message: [" + error2.getMessage() + "]");
               }

               try {
                  Thread.sleep(500L);
               } catch (InterruptedException interrupted) {
                  Thread.currentThread().interrupt();
                  break;
               }
            }
         }
      }
   }
}

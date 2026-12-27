package Evelyn.client;

import Evelyn.api.core.impl.ShaderManager;
import Evelyn.api.events.eventbus.EventBus;
import Evelyn.client.api.events.impl.InitEvent;
import Evelyn.client.api.utils.platform.PlatformCompat;
import Evelyn.client.api.utils.render.CrystalRenderer;
import Evelyn.client.chat.ChatClient;
import Evelyn.client.core.impl.BlurManager;
import Evelyn.client.core.impl.BreakManager;
import Evelyn.client.core.impl.CleanerManager;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.core.impl.ConfigManager;
import Evelyn.client.core.impl.FPSManager;
import Evelyn.client.core.impl.FriendManager;
import Evelyn.client.core.impl.HoleManager;
import Evelyn.client.core.impl.ModuleManager;
import Evelyn.client.core.impl.PlayerManager;
import Evelyn.client.core.impl.PlayerNameList;
import Evelyn.client.core.impl.PlayerWindowIcon;
import Evelyn.client.core.impl.PopManager;
import Evelyn.client.core.impl.PotionManager;
import Evelyn.client.core.impl.RotationManager;
import Evelyn.client.core.impl.ServerManager;
import Evelyn.client.core.impl.ThreadManager;
import Evelyn.client.core.impl.TimerManager;
import Evelyn.client.core.impl.TradeManager;
import Evelyn.client.core.impl.XrayManager;
import Evelyn.client.mod.gui.background.PhobosBackground;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.client.mod.spearfix.SpearFix;
import java.io.File;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodHandles.Lookup;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStarted;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.minecraft.client.Minecraft;

public final class FlowerClient {
   public static final String NAME = "FlowerClient";
   public static final EventBus EVENT_BUS = new EventBus();
   public static HoleManager HOLE;
   public static PlayerManager PLAYER;
   public static TradeManager TRADE;
   public static CleanerManager CLEANER;
   public static XrayManager XRAY;
   public static ModuleManager MODULE;
   public static CommandManager COMMAND;
   public static ConfigManager CONFIG;
   public static RotationManager ROTATION;
   public static BreakManager BREAK;
   public static PopManager POP;
   public static PotionManager POTION;
   public static FriendManager FRIEND;
   public static PlayerNameList DOG;
   public static PlayerNameList MACE_DOG;
   public static TimerManager TIMER;
   public static ShaderManager SHADER;
   public static BlurManager BLUR;
   public static FPSManager FPS;
   public static ServerManager SERVER;
   public static ThreadManager THREAD;
   public static boolean loaded;
   public static long initTime;

   private FlowerClient() {
   }

   public static String getPrefix() {
      return ClientSetting.INSTANCE != null ? ClientSetting.INSTANCE.prefix.getValue() : ";";
   }

   public static void save() {
      System.out.println("[FlowerClient] Saving");
      CONFIG.save();
      CLEANER.save();
      FRIEND.save();
      XRAY.save();
      TRADE.save();
      System.out.println("[FlowerClient] Saved");
   }

   private static void register() {
      EVENT_BUS.registerLambdaFactory((lookupInMethod, klass) -> (Lookup)lookupInMethod.invoke(null, klass, MethodHandles.lookup()));
      Runtime.getRuntime().addShutdownHook(new Thread(() -> {
         cleanupOnExit();
         if (loaded) {
            save();
         }
      }, "FlowerClient-Shutdown"));
   }

   private static void cleanupOnExit() {
      if (!PlatformCompat.usesReducedModuleSet()) {
         try {
            ChatClient.stop();
         } catch (Throwable error) {
         }
      }

      try {
         ThreadManager.shutdown();
      } catch (Throwable error2) {
      }
   }

   public static synchronized boolean initializeCore(Minecraft mc) {

      if (loaded) {
         return true;
      }

      if (mc == null) {
         return false;
      }

      CONFIG = new ConfigManager();
      SpearFix.init();
      HOLE = new HoleManager();
      MODULE = new ModuleManager();
      COMMAND = new CommandManager();
      FRIEND = new FriendManager();
      DOG = new PlayerNameList("dogs.txt");
      MACE_DOG = new PlayerNameList("macedogs.txt");
      XRAY = new XrayManager();
      CLEANER = new CleanerManager();
      TRADE = new TradeManager();
      ROTATION = new RotationManager();
      BREAK = new BreakManager();
      PLAYER = new PlayerManager();
      POP = new PopManager();
      POTION = new PotionManager();
      TIMER = new TimerManager();
      SHADER = new ShaderManager();
      BLUR = new BlurManager();
      FPS = new FPSManager();
      SERVER = new ServerManager();
      THREAD = new ThreadManager();
      CONFIG.load();
      File folder = new File(mc.gameDirectory.getPath() + File.separator + "Alien".toLowerCase() + File.separator + "cfg");
      if (!folder.exists()) {
         folder.mkdirs();
      }

      initTime = System.currentTimeMillis();
      loaded = true;
      EVENT_BUS.post(new InitEvent());
      return true;
   }

   public static void initialize() {
      if (PlatformCompat.usesReducedModuleSet()) {
         System.out.println("[FlowerClient] " + PlatformCompat.current() + " compatibility mode: non-combat modules are disabled.");
      }

      if (!PlatformCompat.usesReducedModuleSet()) {
         PhobosBackground.registerShaders();
      }

      CrystalRenderer.registerShaders();
      register();
      PlayerWindowIcon.initialize();
   }
}

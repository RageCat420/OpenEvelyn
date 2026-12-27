package Evelyn.visual.module;

import Evelyn.client.FlowerClient;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.visual.Setsuna;
import Evelyn.visual.config.ConfigManager;
import Evelyn.visual.event.EventBus;
import Evelyn.visual.event.Listen;
import Evelyn.visual.event.events.KeyInputEvent;
import Evelyn.visual.event.events.MouseButtonEvent;
import Evelyn.visual.module.modules.ClickGui;
import Evelyn.visual.module.modules.FontModule;
import Evelyn.visual.module.modules.player.NetEaseMusicModule;
import Evelyn.visual.module.modules.render.ESP;
import Evelyn.visual.module.modules.render.HudEditorModule;
import Evelyn.visual.module.modules.render.KillEffect;
import Evelyn.visual.notification.NotificationManager;
import Evelyn.visual.ui.hud.EpsilonHudModule;
import Evelyn.visual.ui.hud.HUD;
import Evelyn.visual.ui.hud.HudFusionManager;
import Evelyn.visual.ui.hud.LegacyHudModule;
import Evelyn.visual.ui.hud.NewHudMenuBridge;
import Evelyn.visual.ui.hud.SessionInfoHUD;
import Evelyn.visual.ui.hud.TargetHud;
import Evelyn.visual.ui.hud.WatermarkHUD;
import Evelyn.visual.util.client.InputBind;
import Evelyn.visual.util.client.KeybindUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;

public final class ModuleManager {
   public static final ModuleManager INSTANCE = new ModuleManager();
   private static final Comparator<Module> MENU_ORDER = Comparator.comparing(Module::name, String.CASE_INSENSITIVE_ORDER);
   private final List<Module> modules = new ArrayList<>();
   private List<EpsilonHudModule> hudModules = List.of();
   private Minecraft mc;
   private final Map<Module, ModuleManager.SmartKeyboardState> smartKeyboardStates = new IdentityHashMap<>();
   private final Map<Module, ModuleManager.SmartMouseState> smartMouseStates = new IdentityHashMap<>();
   private final Set<Module> heldKeyboard = Collections.newSetFromMap(new IdentityHashMap<>());
   private final Set<Module> heldMouse = Collections.newSetFromMap(new IdentityHashMap<>());
   private static final long SMART_MOUSE_HOLD_THRESHOLD_NANOS = 200000000L;
   private boolean initialized;

   public synchronized void init() {
      Minecraft client = Setsuna.mc();
      if (!this.initialized && client != null) {
         this.mc = client;
         this.initialized = true;
         MenuThemes.restorePreference();
         this.modules.add(ClickGui.INSTANCE);
         this.modules.add(FontModule.INSTANCE);
         this.modules.add(HudEditorModule.INSTANCE);
         this.modules.add(NetEaseMusicModule.INSTANCE);
         this.modules.add(HUD.INSTANCE);
         this.modules.addAll(HUD.INSTANCE.components());
         WatermarkHUD.INSTANCE.rename.set("Evelyn");
         this.modules.add(TargetHud.INSTANCE);
         this.modules.add(SessionInfoHUD.INSTANCE);
         this.modules.add(KillEffect.INSTANCE);

         // The visual menus are usable even when the legacy core is not running.
         var legacyModules = FlowerClient.MODULE;
         if (legacyModules != null) {
            for (Evelyn.client.mod.modules.Module module : legacyModules.getModules()) {
               if (module.getName().equalsIgnoreCase("ClickGui")) {
                  ClickGui.INSTANCE.attachFlowerAction(module);
               } else if (module.getName().equalsIgnoreCase("HudEditor")) {
                  HudEditorModule.INSTANCE.attachFlowerAction(module);
               } else if (FlowerPortRuntime.isReplacedHud(module)) {
                  this.modules.add(module instanceof HudElement hud ? new LegacyHudModule(module, hud) : new FlowerModuleAdapter(module));
               } else if (FlowerPortRuntime.isLegacyEsp(module)) {
                  ESP.INSTANCE.attachFlowerVisual(module);
                  this.modules.add(ESP.INSTANCE);
               } else if (FlowerPortRuntime.isLegacyKillEffect(module)) {
                  KillEffect.INSTANCE.attachFlowerVisual(module);
               } else {
                  this.modules.add(new FlowerModuleAdapter(module));
               }
            }
         } else {
            this.modules.addAll(LocalVisualModules.install());
         }

         this.hudModules = this.modules.stream().filter(EpsilonHudModule.class::isInstance).map(EpsilonHudModule.class::cast).toList();

         if (legacyModules != null) {
            for (EpsilonHudModule hud : this.hudModules) {
               if (!(hud instanceof LegacyHudModule)) {
                  legacyModules.addModule(new NewHudMenuBridge(hud));
               }
            }

            legacyModules.addModule(new NewHudMenuBridge(HUD.INSTANCE));
         }

         for (Module module2 : this.modules) {
            module2.bindI18n();
            module2.captureConfigDefaults();
         }

         EventBus.INSTANCE.subscribe(HudFusionManager.INSTANCE);
         EventBus.INSTANCE.subscribe(this);
         ConfigManager.INSTANCE.load();
         NotificationManager.INSTANCE.start();
      }
   }

   public boolean isInitialized() {
      return this.initialized;
   }

   public void clearInputOwnership() {
      this.heldKeyboard.clear();
      this.heldMouse.clear();
      this.smartKeyboardStates.clear();
      this.smartMouseStates.clear();
   }

   public List<Module> modules() {
      return List.copyOf(this.modules);
   }

   public List<Module> modulesIn(Category category) {
      return this.modules.stream().filter(module -> module.category() == category).toList();
   }

   public List<Module> menuModulesIn(Category category) {
      List<Module> loaded = this.modulesIn(category);
      if (category == null || FlowerClient.MODULE != null) {
         return loaded.stream().sorted(MENU_ORDER).toList();
      }

      Set<String> loadedNames = new HashSet<>();
      for (Module module : this.modules) {
         loadedNames.add(module.name().toLowerCase(Locale.ROOT));
      }

      // Catalog entries belong only to the menu, not keybinds, profiles, or events.
      List<Module> rows = new ArrayList<>(loaded);
      for (Module entry : OfflineModuleCatalog.entriesIn(category)) {
         if (loadedNames.add(entry.name().toLowerCase(Locale.ROOT))) {
            rows.add(entry);
         }
      }
      rows.sort(MENU_ORDER);
      return List.copyOf(rows);
   }

   public List<Module> searchMenuModules(String query) {
      List<Module> results = new ArrayList<>();
      for (Category category : Category.values()) {
         if (category.guiVisible()) {
            for (Module module : this.menuModulesIn(category)) {
               if (ModuleSearch.matches(query, module.name(), module.displayName())) {
                  results.add(module);
               }
            }
         }
      }
      results.sort(MENU_ORDER);
      return results;
   }

   public synchronized void registerDynamic(Module module) {
      if (!this.modules.contains(module)) {
         this.modules.add(module);
      }
   }

   public synchronized void unregisterDynamic(Module module) {
      this.modules.remove(module);
   }

   public List<EpsilonHudModule> hudModules() {
      return this.hudModules;
   }

   private List<Module> inputModules(boolean pressed) {
      return this.modules();
   }

   public void disableAll() {
      for (Module module : this.modules) {
         if (module.isEnabled()) {
            module.setEnabled(false);
         }
      }
   }

   @Listen
   private void onKey(KeyInputEvent event) {
      if (event.action() != 2) {
         FlowerPortRuntime.updatePressed(event.key(), event.action() == 1);
      }

      if (event.key() != -1) {
         switch (event.action()) {
            case 0:
               for (Module module2 : this.inputModules(false)) {
                  InputBind inputBind3 = module2.bind();
                  if (module2.isToggleable() && inputBind3.isAffectedByKeyRelease(event.key())) {
                     switch (inputBind3.action()) {
                        case HOLD:
                           if (this.heldKeyboard.remove(module2)) {
                              module2.setEnabled(false);
                           }
                           break;
                        case SMART:
                           ModuleManager.SmartKeyboardState smartKeyboardState = this.smartKeyboardStates.remove(module2);
                           if (smartKeyboardState != null) {
                              module2.setEnabled(smartKeyboardState == ModuleManager.SmartKeyboardState.PENDING_DISABLED);
                           }
                        case TOGGLE:
                     }
                  }
               }
               break;
            case 1:
               if (this.mc.screen != null || this.mc.options.keyDebugModifier.isDown()) {
                  return;
               }

               for (Module module : this.inputModules(true)) {
                  InputBind inputBind = module.bind();
                  if (inputBind.matchesKey(event.key()) && inputBind.matchesModifiers(event.modifiers())) {
                     this.handleKeyboardPress(module, inputBind);
                  }
               }
               break;
            case 2:
               for (Module module3 : this.inputModules(false)) {
                  InputBind inputBind2 = module3.bind();
                  if (inputBind2.action() == InputBind.BindAction.SMART && inputBind2.matchesKey(event.key()) && this.smartKeyboardStates.containsKey(module3)) {
                     this.smartKeyboardStates.put(module3, ModuleManager.SmartKeyboardState.HOLDING);
                  }
               }
         }
      }
   }

   private void handleKeyboardPress(Module module, InputBind inputBind) {
      if (!module.isToggleable()) {
         module.trigger();
      } else {
         switch (inputBind.action()) {
            case HOLD:
               this.heldKeyboard.add(module);
               module.setEnabled(true);
               break;
            case SMART:
               this.smartKeyboardStates
                  .put(module, module.isEnabled() ? ModuleManager.SmartKeyboardState.PENDING_ENABLED : ModuleManager.SmartKeyboardState.PENDING_DISABLED);
               module.setEnabled(true);
               break;
            case TOGGLE:
               module.toggle();
         }
      }
   }

   @Listen
   private void onMouse(MouseButtonEvent event) {
      FlowerPortRuntime.updatePressed(KeybindUtils.encodeMouseButton(event.button()), event.action() == 1);
      switch (event.action()) {
         case 0:
            for (Module module : this.inputModules(false)) {
               InputBind inputBind = module.bind();
               if (module.isToggleable() && inputBind.matchesMouse(event.button())) {
                  switch (inputBind.action()) {
                     case HOLD:
                        if (this.heldMouse.remove(module)) {
                           module.setEnabled(false);
                        }
                        break;
                     case SMART:
                        ModuleManager.SmartMouseState smartMouseState = this.smartMouseStates.remove(module);
                        if (smartMouseState != null) {
                           boolean now = System.nanoTime() - smartMouseState.pressTimeNanos() >= 200000000L;
                           module.setEnabled(now ? false : !smartMouseState.previouslyEnabled());
                        }
                     case TOGGLE:
                  }
               }
            }
            break;
         case 1:
            if (this.mc.screen != null) {
               return;
            }

            for (Module module2 : this.inputModules(true)) {
               InputBind inputBind2 = module2.bind();
               if (inputBind2.matchesMouse(event.button()) && inputBind2.matchesModifiers(event.modifiers())) {
                  if (!module2.isToggleable()) {
                     module2.trigger();
                  } else {
                     switch (inputBind2.action()) {
                        case HOLD:
                           this.heldMouse.add(module2);
                           module2.setEnabled(true);
                           break;
                        case SMART:
                           this.smartMouseStates.put(module2, new ModuleManager.SmartMouseState(module2.isEnabled(), System.nanoTime()));
                           module2.setEnabled(true);
                           break;
                        case TOGGLE:
                           module2.toggle();
                     }
                  }
               }
            }
      }
   }

   private enum SmartKeyboardState {
      PENDING_ENABLED,
      PENDING_DISABLED,
      HOLDING;
   }

   private record SmartMouseState(boolean previouslyEnabled, long pressTimeNanos) {
   }
}

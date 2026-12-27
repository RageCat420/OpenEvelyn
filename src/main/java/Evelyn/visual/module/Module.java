package Evelyn.visual.module;

import Evelyn.visual.Setsuna;
import Evelyn.visual.event.EventBus;
import Evelyn.visual.i18n.TranslationKey;
import Evelyn.visual.notification.NotificationManager;
import Evelyn.visual.setting.Setting;
import Evelyn.visual.util.StringUtil;
import Evelyn.visual.util.client.InputBind;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import net.minecraft.client.Minecraft;

public abstract class Module {
   protected final Minecraft mc = Setsuna.mc();
   private final String name;
   private final Category category;
   private final List<Setting<?>> settings = new ArrayList<>();
   private InputBind bind = InputBind.UNBOUND;
   private boolean enabled;
   private boolean hidden;
   private InputBind defaultBind = InputBind.UNBOUND;
   private boolean defaultEnabled;
   private boolean toggleable = true;
   private TranslationKey title;
   private Evelyn.client.mod.modules.Module flower;
   private boolean visualDelegate;
   private boolean actionDelegate;
   private InputBind flowerBind;
   private final Set<Setting<?>> flowerSettings = Collections.newSetFromMap(new IdentityHashMap<>());

   public final void attachFlower(Evelyn.client.mod.modules.Module module) {
      this.flower = Objects.requireNonNull(module);
      this.settings.clear();
      this.flowerSettings.clear();
      this.settings.addAll(FlowerSettings.wrap(module));
      this.flowerSettings.addAll(this.settings);
   }

   public final void attachFlowerVisual(Evelyn.client.mod.modules.Module module) {
      this.flower = Objects.requireNonNull(module);
      this.visualDelegate = true;
      List list = FlowerSettings.wrap(module).stream().filter(setting -> {
         String settingName = setting.name().toLowerCase(Locale.ROOT);
         return !settingName.equals("box") && !settingName.startsWith("player") && !settingName.startsWith("chest") && !settingName.startsWith("shulker");
      }).toList();
      this.settings.addAll(list);
      this.flowerSettings.addAll(list);
      this.syncVisualState();
   }

   public final void attachFlowerAction(Evelyn.client.mod.modules.Module module) {
      this.flower = Objects.requireNonNull(module);
      this.actionDelegate = true;
   }

   public final void syncVisualState() {
      if (this.visualDelegate && this.flower != null) {
         this.changeVisualState(this.flower.isOn());
      }
   }

   public final boolean isFlowerDelegate() {
      return this.flower != null;
   }

   protected Module(String text, Category category2) {
      this.name = text;
      this.category = category2;
   }

   protected <T extends Setting<?>> T add(T setting) {
      this.settings.add(setting);
      return (T)setting;
   }

   protected <T extends Setting<?>> T addFlowerSetting(T setting) {
      this.flowerSettings.add(setting);
      return this.add((T)setting);
   }

   public List<Setting<?>> settings() {
      return this.settings;
   }

   public boolean isEnabled() {
      return this.flower == null ? this.enabled : this.flower.isOn();
   }

   public void toggle() {
      this.setEnabled(!this.isEnabled());
   }

   public void interactFromClickGui() {
      NotificationManager.INSTANCE.withoutModuleFeedback(() -> {
         if (this.toggleable) {
            this.toggle();
         } else {
            this.trigger();
         }
      });
   }

   public final void setEnabled(boolean newState) {
      if (this.flower != null) {
         if (this.flower.isOn() != newState) {
            this.flower.setState(newState);
         }

         if (this.visualDelegate) {
            this.changeVisualState(this.flower.isOn());
         }
      } else {
         this.changeVisualState(newState);
      }
   }

   private void changeVisualState(boolean newState) {
      if (this.enabled != newState) {
         boolean enabled2 = this.enabled;
         this.beforeEnabledStateChange(newState, enabled2);
         this.enabled = newState;
         if (this.enabled) {
            EventBus.INSTANCE.subscribe(this);
            this.onEnable();
         } else {
            this.onDisable();
            EventBus.INSTANCE.unsubscribe(this);
         }

         this.afterEnabledStateChange(newState, enabled2);
         NotificationManager.INSTANCE.moduleState(this.name(), this.enabled);
      }
   }

   public void trigger() {
      if (!this.actionDelegate || this.flower.isPlatformActivationAllowed()) {
         this.onTrigger();
         NotificationManager.INSTANCE.moduleAction(this.name());
      }
   }

   protected void onEnable() {
   }

   protected void onDisable() {
   }

   protected void onTrigger() {
   }

   protected void beforeEnabledStateChange(boolean newState, boolean previousState) {
   }

   protected void afterEnabledStateChange(boolean newState, boolean previousState) {
   }

   protected boolean noPlayer() {
      return this.mc.player == null || this.mc.level == null;
   }

   public String name() {
      return this.name;
   }

   public String id() {
      return StringUtil.slug(this.flower != null && !this.actionDelegate && !this.visualDelegate ? FlowerConfigKeys.legacyClassId(this.flower) : this.name);
   }

   public Category category() {
      return this.category;
   }

   public int keyBind() {
      return this.flower == null ? this.bind.keyBind() : this.flower.getBindSetting().getValue();
   }

   public void setKeyBind(int keyCode) {
      this.bind = this.bind.withKey(keyCode);
      if (this.flowerBind != null) {
         this.flowerBind = this.flowerBind.withKey(keyCode);
      }

      if (this.flower != null) {
         this.flower.getBindSetting().setValue(keyCode);
      }
   }

   public InputBind bind() {
      if (this.flower == null) {
         return this.bind;
      }

      if (this.flowerBind != null) {
         if (this.flowerBind.keyBind() == this.flower.getBindSetting().getValue()
            && this.flowerBind.action() == InputBind.BindAction.HOLD == this.flower.getBindSetting().isHoldEnable()) {
            return this.flowerBind.withKey(this.flower.getBindSetting().getValue());
         }

         this.flowerBind = null;
      }

      return new InputBind(
         this.flower.getBindSetting().getValue(),
         this.flower.getBindSetting().isHoldEnable() ? InputBind.BindAction.HOLD : InputBind.BindAction.TOGGLE,
         Set.of()
      );
   }

   public void setBind(InputBind inputBind) {
      this.bind = inputBind == null ? InputBind.UNBOUND : inputBind;
      if (this.flower != null) {
         this.flowerBind = this.bind;
         this.flower.getBindSetting().setValue(this.bind.keyBind());
         this.flower.getBindSetting().setHoldEnable(this.bind.action() == InputBind.BindAction.HOLD);
      }
   }

   public boolean isToggleable() {
      return this.toggleable;
   }

   public boolean isHidden() {
      return this.flower == null ? this.hidden : this.flower.isHidden() || !this.flower.drawn.getValue();
   }

   public void setHidden(boolean hidden2) {
      this.hidden = hidden2;
      if (this.flower != null) {
         this.flower.drawn.setValue(!hidden2);
      }
   }

   protected void setToggleable(boolean canToggle) {
      this.toggleable = canToggle;
   }

   protected void setDefaultKeyBind(int keyCode) {
      this.bind = new InputBind(keyCode);
      this.defaultBind = this.bind;
   }

   public void captureConfigDefaults() {
      this.defaultBind = this.bind();
      this.defaultEnabled = this.isEnabled();
   }

   public void resetConfig() {
      this.resetConfig(true);
   }

   public void resetConfig(boolean restoreFlowerSettings) {
      boolean ownSettings = restoreFlowerSettings || this.flower == null;
      if (ownSettings && this.toggleable && this.isEnabled() && !this.defaultEnabled) {
         this.setEnabled(false);
      }

      if (ownSettings) {
         this.setHidden(false);
      }

      for (Setting setting2 : this.settings) {
         if (restoreFlowerSettings || !this.flowerSettings.contains(setting2)) {
            try {
               setting2.reset();
            } catch (RuntimeException error) {
               Setsuna.LOGGER.warn("Failed to reset setting {} for module {}", setting2.name(), this.id(), error);
            }
         }
      }

      if (ownSettings) {
         this.setBind(this.defaultBind);
      }

      if (ownSettings && this.toggleable && this.defaultEnabled && !this.isEnabled()) {
         this.setEnabled(true);
      }
   }

   public void bindI18n() {
      this.title = TranslationKey.of("setsuna.module." + this.id(), this.name);

      for (Setting setting : this.settings) {
         setting.bindTitle(this.title.child(StringUtil.slug(setting.name()), setting.name()));
      }
   }

   public String displayName() {
      return this.flower != null ? this.flower.getDisplayName() : (this.title != null ? this.title.get() : this.name);
   }

   public String getInfo() {
      return this.flower == null ? null : this.flower.getInfo();
   }

   public JsonObject toJson() {
      JsonObject json = new JsonObject();
      json.addProperty("enabled", this.isEnabled());
      json.addProperty("keyBind", this.keyBind());
      json.add("bind", this.bind().toJson());
      json.addProperty("hidden", this.isHidden());
      JsonObject json2 = new JsonObject();

      for (Setting setting2 : this.settings) {
         try {
            JsonElement json3 = setting2.toJson();
            if (json3 != null) {
               json2.add(setting2.name(), json3);
            }
         } catch (RuntimeException error) {
            Setsuna.LOGGER.warn("Failed to serialize setting {} for module {}", setting2.name(), this.id(), error);
         }
      }

      json.add("settings", json2);
      return json;
   }

   public void fromJson(JsonObject json) {
      this.fromJson(json, true);
   }

   public void fromJson(JsonObject json2, boolean restoreFlowerSettings) {
      boolean ownSettings = restoreFlowerSettings || this.flower == null;
      if (!ownSettings && json2.has("bind")) {
         try {
            InputBind inputBind = InputBind.fromJson(json2.get("bind"));
            if (inputBind.keyBind() == this.flower.getBindSetting().getValue()
               && inputBind.action() == InputBind.BindAction.HOLD == this.flower.getBindSetting().isHoldEnable()) {
               this.flowerBind = inputBind;
            }
         } catch (RuntimeException error2) {
            Setsuna.LOGGER.warn("Ignoring invalid binding metadata for {}", this.id(), error2);
         }
      }

      if (ownSettings && json2.has("bind")) {
         try {
            this.setBind(InputBind.fromJson(json2.get("bind")));
         } catch (RuntimeException error) {
            Setsuna.LOGGER.warn("Ignoring invalid keybind for module {}", this.id(), error);
         }
      } else if (ownSettings && json2.has("keyBind") && json2.get("keyBind").isJsonPrimitive()) {
         try {
            this.setBind(new InputBind(json2.get("keyBind").getAsInt()));
         } catch (RuntimeException error4) {
            Setsuna.LOGGER.warn("Ignoring invalid legacy keybind for module {}", this.id(), error4);
         }
      }

      if (ownSettings && json2.has("hidden") && json2.get("hidden").isJsonPrimitive()) {
         try {
            this.setHidden(json2.get("hidden").getAsBoolean());
         } catch (RuntimeException error3) {
            Setsuna.LOGGER.warn("Ignoring invalid hidden state for module {}", this.id(), error3);
         }
      }

      if (json2.has("settings") && json2.get("settings").isJsonObject()) {
         JsonObject json = json2.getAsJsonObject("settings");

         for (Setting setting2 : this.settings) {
            if ((restoreFlowerSettings || !this.flowerSettings.contains(setting2)) && json.has(setting2.name())) {
               try {
                  setting2.fromJson(json.get(setting2.name()));
               } catch (RuntimeException error5) {
                  Setsuna.LOGGER.warn("Ignoring invalid setting {} for module {}", setting2.name(), this.id(), error5);
               }
            }
         }
      }

      if (ownSettings && this.toggleable && json2.has("enabled") && json2.get("enabled").isJsonPrimitive()) {
         try {
            this.setEnabled(json2.get("enabled").getAsBoolean());
         } catch (RuntimeException error6) {
            Setsuna.LOGGER.warn("Ignoring invalid enabled state for module {}", this.id(), error6);
         }
      }
   }
}

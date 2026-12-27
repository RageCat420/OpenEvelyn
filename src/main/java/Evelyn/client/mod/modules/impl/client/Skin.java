package Evelyn.client.mod.modules.impl.client;

import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.skin.SkinCacheEntry;
import Evelyn.client.mod.modules.impl.client.skin.SkinFetcher;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;

public class Skin extends Module {
   public static Skin INSTANCE;
   private final StringSetting stringSetting = this.add(new StringSetting("Name", "Notch"));
   private final EnumSetting<Skin.ModelType> modelType = this.add(new EnumSetting<>("Model", Skin.ModelType.AUTO));
   private final BooleanSetting cape = this.add(new BooleanSetting("Cape", true));
   private final EnumSetting<Skin.CapeType> capeType = this.add(new EnumSetting<>("CapeType", Skin.CapeType.MELON, () -> this.cape.getValue()));
   private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
      Thread thread = new Thread(r, "FlowerClient-SkinFetcher");
      thread.setDaemon(true);
      return thread;
   });
   private Future<?> future;
   private SkinCacheEntry skinCacheEntry;
   private Skin.LoadState loadState = Skin.LoadState.IDLE;
   private String text = "";

   public Skin() {
      super("Skin", Module.Category.Client);
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      this.loadSkin();
   }

   @Override
   public void onDisable() {
      if (this.future != null) {
         this.future.cancel(true);
      }

      this.skinCacheEntry = null;
      this.loadState = Skin.LoadState.IDLE;
      this.text = "";
   }

   @Override
   public void onLogin() {
      if (this.isOn()) {
         this.loadSkin();
      }
   }

   public Identifier getSkinTexture() {
      return this.isOn() && this.skinCacheEntry != null ? this.skinCacheEntry.identifier() : null;
   }

   public PlayerModelType getModel() {
      if (this.modelType.getValue() == Skin.ModelType.SLIM) {
         return PlayerModelType.SLIM;
      } else if (this.modelType.getValue() == Skin.ModelType.DEFAULT) {
         return PlayerModelType.WIDE;
      } else {
         return this.skinCacheEntry != null && this.skinCacheEntry.slim() ? PlayerModelType.SLIM : PlayerModelType.WIDE;
      }
   }

   public boolean hasSkin() {
      return this.isOn() && this.skinCacheEntry != null;
   }

   public boolean hasCape() {
      return this.isOn() && this.cape.getValue();
   }

   public Identifier getCapeTexture() {
      return Identifier.fromNamespaceAndPath("flower", "cape/" + this.capeType.getValue().path);
   }

   public void refresh() {
      String name = this.stringSetting.getValue().trim();
      if (!name.isEmpty()) {
         SkinFetcher.clearCache(name);
         this.skinCacheEntry = null;
         this.loadSkin();
      }
   }

   @Override
   public String getInfo() {
      return switch (this.loadState) {
         case IDLE -> "";
         case LOADING -> "...";
         case SUCCESS -> this.skinCacheEntry != null ? this.skinCacheEntry.playerName() : "";
         case FAILED -> "Failed";
      };
   }

   private void loadSkin() {
      String name = this.stringSetting.getValue().trim();
      if (name.isEmpty()) {
         this.loadState = Skin.LoadState.FAILED;
         this.text = "Empty player name";
      } else {
         SkinCacheEntry cached = SkinFetcher.getCached(name);
         if (cached != null) {
            this.skinCacheEntry = cached;
            this.loadState = Skin.LoadState.SUCCESS;
            this.text = cached.playerName();
         } else {
            if (this.future != null) {
               this.future.cancel(true);
            }

            this.loadState = Skin.LoadState.LOADING;
            this.text = "Loading " + name;
            this.future = this.executor.submit(() -> {
               try {
                  SkinCacheEntry entry = SkinFetcher.fetchSkin(name);
                  if (entry != null) {
                     this.skinCacheEntry = entry;
                     this.loadState = Skin.LoadState.SUCCESS;
                     this.text = entry.playerName();
                  } else {
                     this.loadState = Skin.LoadState.FAILED;
                     this.text = "Load failed";
                  }
               } catch (Exception e) {
                  this.loadState = Skin.LoadState.FAILED;
                  this.text = "Error: " + e.getMessage();
                  e.printStackTrace();
               }
            });
         }
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "Skin";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.stringSetting == setting) {
         return "playerName";
      } else if (this.modelType == setting) {
         return "modelType";
      } else if (this.cape == setting) {
         return "cape";
      } else {
         return this.capeType == setting ? "capeType" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum CapeType {
      MELON("luna.png"),
      VAPE("vape_cape.png"),
      Chicken("chicken_cape.png"),
      BadLion("badlion_cape.png"),
      Creeper("creeper_cape.png"),
      Dragon("dragon_cape.png"),
      Elaina("elaina_cape.png"),
      FDP("fdp_cape.png"),
      LUNAR_LIGHT("lunar_light_cape.png"),
      LUNAR_DARK("lunar_dark_cape.png"),
      Mojang("mojang_cape.png"),
      NovoLine("novoline_cape.png"),
      Sagiri("sagiri_cape.png");

      private final String path;

      CapeType(String path) {
         this.path = path;
      }
   }

   public enum LoadState {
      IDLE,
      LOADING,
      SUCCESS,
      FAILED;
   }

   public enum ModelType {
      AUTO,
      DEFAULT,
      SLIM;
   }
}

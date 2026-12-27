package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.InventoryView;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.music.Mp3JavaSoundPlayer;
import java.io.InputStream;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ItemAlert extends Module {
   private final BooleanSetting totemAlert = this.add(new BooleanSetting("TotemAlert", true));
   private final SliderSetting totemThreshold = this.add(
      new SliderSetting(
         "TotemThreshold",
         3.0,
         0.0,
         10.0,
         1.0
      )
   );
   private final BooleanSetting potionAlert = this.add(new BooleanSetting("PotionAlert", true));
   private final SliderSetting potionThreshold = this.add(
      new SliderSetting(
         "PotionThreshold",
         5.0,
         0.0,
         20.0,
         1.0
      )
   );
   private final BooleanSetting armorAlert = this.add(new BooleanSetting("ArmorAlert", true).setParent());
   private final SliderSetting armorThreshold = this.add(
      new SliderSetting(
         "ArmorThreshold",
         20.0,
         0.0,
         100.0,
         1.0,
         this.armorAlert::isOpen
      )
   );
   private final BooleanSetting armorSmart = this.add(new BooleanSetting("Smart", true, this.armorAlert::isOpen));
   private final SliderSetting armorRange = this.add(
      new SliderSetting(
         "SmartRange",
         10.0,
         1.0,
         30.0,
         1.0,
         () -> this.armorAlert.isOpen() && this.armorSmart.getValue()
      )
   );
   private final SliderSetting volume = this.add(
      new SliderSetting(
         "Volume",
         80.0,
         0.0,
         100.0,
         5.0
      )
   );
   private final SliderSetting cooldown = this.add(
      new SliderSetting(
         "Cooldown",
         5.0,
         1.0,
         30.0,
         1.0
      )
   );
   private long lastTotemAlertTime = 0L;
   private long lastPotionAlertTime = 0L;
   private long lastArmorAlertTime = 0L;
   private boolean totemLow = false;
   private boolean potionLow = false;
   private boolean armorLow = false;

   public ItemAlert() {
      super("ItemAlert", Module.Category.Player);
      this.setChinese("物品预警");
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!nullCheck()) {
         long now = System.currentTimeMillis();
         long cooldownValue = this.cooldown.getValueInt() * 1000L;
         if (this.totemAlert.getValue()) {
            int totemCount = InventoryUtil.getItemCount(Items.TOTEM_OF_UNDYING);
            boolean totemThreshold2 = totemCount <= this.totemThreshold.getValueInt();
            if (totemThreshold2 && !this.totemLow && now - this.lastTotemAlertTime > cooldownValue) {
               this.playSound("low_totem.mp3");
               this.lastTotemAlertTime = now;
            }

            this.totemLow = totemThreshold2;
         }

         if (this.potionAlert.getValue()) {
            int potionCount = InventoryUtil.getItemCount(Items.SPLASH_POTION);
            boolean potionThreshold2 = potionCount <= this.potionThreshold.getValueInt();
            if (potionThreshold2 && !this.potionLow && now - this.lastPotionAlertTime > cooldownValue) {
               this.playSound("shengui.mp3");
               this.lastPotionAlertTime = now;
            }

            this.potionLow = potionThreshold2;
         }

         if (this.armorAlert.isOpen()) {
            if (this.armorSmart.getValue() && !this.isEnemyNearby()) {
               this.armorLow = false;
               return;
            }

            boolean isArmorLow = false;

            for (ItemStack stack : InventoryView.armor(mc.player)) {
               if (stack != null && !stack.isEmpty()) {
                  int damagePercent = EntityUtil.getDamagePercent(stack);
                  if (damagePercent <= this.armorThreshold.getValue()) {
                     isArmorLow = true;
                     break;
                  }
               }
            }

            if (isArmorLow && !this.armorLow && now - this.lastArmorAlertTime > cooldownValue) {
               this.playSound("low_armor.mp3");
               this.lastArmorAlertTime = now;
            }

            this.armorLow = isArmorLow;
         }
      }
   }

   private boolean isEnemyNearby() {
      double armorRangeValue = this.armorRange.getValue();

      for (Player targetPlayer : mc.level.players()) {
         if (targetPlayer != mc.player && targetPlayer.isAlive() && !FlowerClient.FRIEND.isFriend(targetPlayer) && mc.player.distanceTo(targetPlayer) <= armorRangeValue) {
            return true;
         }
      }

      return false;
   }

   private void playSound(String text) {
      float volumeValue = this.volume.getValueFloat() / 100.0F;
      new Thread(() -> {
         try {
            InputStream inputStream = this.getClass().getClassLoader().getResourceAsStream("assets/flower/sounds/" + text);
            if (inputStream == null) {
               return;
            }

            Mp3JavaSoundPlayer mp3JavaSoundPlayer = new Mp3JavaSoundPlayer(inputStream);
            mp3JavaSoundPlayer.setVolume01(volumeValue);
            mp3JavaSoundPlayer.play();
            mp3JavaSoundPlayer.close();
         } catch (Exception error) {
         }
      }, "ItemAlert-Audio").start();
   }

   @Override
   public void onDisable() {
      this.totemLow = false;
      this.potionLow = false;
      this.armorLow = false;
      this.lastTotemAlertTime = 0L;
      this.lastPotionAlertTime = 0L;
      this.lastArmorAlertTime = 0L;
   }

   @Override
   public String flowerConfigClassId() {
      return "ItemAlert";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.totemAlert == setting) {
         return "totemAlert";
      } else if (this.totemThreshold == setting) {
         return "totemThreshold";
      } else if (this.potionAlert == setting) {
         return "potionAlert";
      } else if (this.potionThreshold == setting) {
         return "potionThreshold";
      } else if (this.armorAlert == setting) {
         return "armorAlert";
      } else if (this.armorThreshold == setting) {
         return "armorThreshold";
      } else if (this.armorSmart == setting) {
         return "armorSmart";
      } else if (this.armorRange == setting) {
         return "armorRange";
      } else if (this.volume == setting) {
         return "volume";
      } else {
         return this.cooldown == setting ? "cooldown" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

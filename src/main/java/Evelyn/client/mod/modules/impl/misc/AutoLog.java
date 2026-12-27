package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.TotemEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.player.EntityPackets;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.InventoryView;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.Random;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class AutoLog extends Module {
   public static boolean loggedOut = false;
   private final BooleanSetting logOnEnable = this.add(new BooleanSetting("LogOnEnable", false));
   private final BooleanSetting booleanSetting = this.add(new BooleanSetting("OnPop", true));
   private final BooleanSetting lowArmor = this.add(new BooleanSetting("LowArmor", true));
   private final BooleanSetting totemLess = this.add(new BooleanSetting("TotemLess", true).setParent());
   private final SliderSetting totems = this.add(
      new SliderSetting(
         "Totems",
         2.0,
         0.0,
         20.0,
         1.0,
         this.totemLess::isOpen
      )
   );
   private final BooleanSetting antiMace = this.add(new BooleanSetting("AntiMace", true).setParent());
   private final SliderSetting antiRange = this.add(
      new SliderSetting(
         "AntiRange",
         15.0,
         3.0,
         30.0,
         0.5,
         this.antiMace::isOpen
      )
   );
   private final SliderSetting safeRange = this.add(
      new SliderSetting(
         "SafeRange",
         3.0,
         1.0,
         20.0,
         0.5,
         this.antiMace::isOpen
      )
   );
   private final SliderSetting antiHRange = this.add(
      new SliderSetting(
         "AntiHRange",
         8.0,
         1.0,
         20.0,
         0.5,
         this.antiMace::isOpen
      )
   );
   private final BooleanSetting ignoreElytra = this.add(new BooleanSetting("IgnoreElytra", true, this.antiMace::isOpen));
   private final BooleanSetting antiMaceMsg = this.add(new BooleanSetting("SendMessage", true, this.antiMace::isOpen));
   private final SliderSetting randomLen = this.add(
      new SliderSetting(
         "MsgRandomLen",
         4.0,
         0.0,
         10.0,
         1.0,
         () -> this.antiMace.isOpen() && this.antiMaceMsg.getValue()
      )
   );
   private final BooleanSetting autoDisable = this.add(new BooleanSetting("AutoDisable", true));
   private static final String ALPHANUMERIC_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
   private final Random random = new Random();

   public AutoLog() {
      super("AutoLog", Module.Category.Misc);
      this.setChinese("自动下线");
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!nullCheck()) {
         if (this.antiMace.getValue()) {
            for (Player player : mc.level.players()) {
               if (player != mc.player && !FlowerClient.FRIEND.isFriend(player) && player.isAlive() && player.getMainHandItem().getItem() == Items.MACE) {
                  Vec3 myPos = mc.player.position();
                  Vec3 enemyPos = player.position();
                  double yDiff = enemyPos.y - myPos.y;
                  double horizontalDist = Math.sqrt(
                     Math.pow(enemyPos.x - myPos.x, 2.0)
                        + Math.pow(enemyPos.z - myPos.z, 2.0)
                  );
                  if (!(yDiff <= this.safeRange.getValue())
                     && !(yDiff > this.antiRange.getValue())
                     && !(horizontalDist > this.antiHRange.getValue())
                     && (!this.ignoreElytra.getValue() || !this.isWearingElytra(player))) {
                     this.handleMaceAttacker(player);
                     return;
                  }
               }
            }
         }

         this.checkLogoutConditions();
      }
   }

   private boolean isWearingElytra(Player player) {
      ItemStack chestplate = player.getItemBySlot(EquipmentSlot.CHEST);
      return chestplate.getItem() == Items.ELYTRA;
   }

   private void handleMaceAttacker(Player attacker) {
      if (mc.getConnection() != null) {
         String name = attacker.getGameProfile().name();
         mc.getConnection().send(EntityPackets.attack(mc.player, false));
         CommandManager.sendMessage("§4[AutoLog] §fMace: " + name);
         if (this.antiMaceMsg.getValue()) {
            try {
               mc.getConnection().sendChat("@" + name + " 牺牲自己的老冯尝试使用重锤砸我被我巧妙地躲开了. " + this.generateRandomSuffix(this.randomLen.getValueInt()));
            } catch (Exception error) {
            }
         }
      }
   }

   private void triggerLogout(String reason) {
      if (mc.getConnection() != null) {
         loggedOut = true;
         CommandManager.sendMessage("§4[AutoLog] §f" + reason);
         mc.getConnection().send(EntityPackets.attack(mc.player, false));
      }
   }

   private void checkLogoutConditions() {
      if (this.totemLess.getValue()) {
         int totem = InventoryUtil.getItemCount(Items.TOTEM_OF_UNDYING);
         if (totem <= this.totems.getValueInt()) {
            this.triggerLogout("Low Totems (" + totem + ")");
         }
      }

      if (this.lowArmor.getValue()) {
         for (ItemStack armor : InventoryView.armor(mc.player.getInventory())) {
            if (!armor.isEmpty() && EntityUtil.getDamagePercent(armor) < 5) {
               this.triggerLogout("Armor Durability Low");
            }
         }
      }
   }

   @EventListener
   public void onPop(TotemEvent event) {
      if (this.booleanSetting.getValue() && event.getPlayer() == mc.player) {
         this.triggerLogout("Totem Popped");
      }
   }

   @Override
   public void onLogout() {
      if (this.autoDisable.getValue()) {
         this.disable();
      }
   }

   @Override
   public void onEnable() {
      if (this.logOnEnable.getValue()) {
         this.triggerLogout("Enabled");
      }
   }

   private String generateRandomSuffix(int length) {
      if (length <= 0) {
         return "";
      }

      StringBuilder sb = new StringBuilder("[");

      for (int i = 0; i < length; i++) {
         sb.append(
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
               .charAt(this.random.nextInt("ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789".length()))
         );
      }

      return sb.append("]").toString();
   }

   @Override
   public String flowerConfigClassId() {
      return "AutoLog";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.logOnEnable == setting) {
         return "logOnEnable";
      } else if (this.booleanSetting == setting) {
         return "onPop";
      } else if (this.lowArmor == setting) {
         return "lowArmor";
      } else if (this.totemLess == setting) {
         return "totemLess";
      } else if (this.totems == setting) {
         return "totems";
      } else if (this.antiMace == setting) {
         return "antiMace";
      } else if (this.antiRange == setting) {
         return "antiRange";
      } else if (this.safeRange == setting) {
         return "safeRange";
      } else if (this.antiHRange == setting) {
         return "antiHRange";
      } else if (this.ignoreElytra == setting) {
         return "ignoreElytra";
      } else if (this.antiMaceMsg == setting) {
         return "antiMaceMsg";
      } else if (this.randomLen == setting) {
         return "randomLen";
      } else {
         return this.autoDisable == setting ? "autoDisable" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

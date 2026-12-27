package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

public class Friend extends Module {
   public static Friend INSTANCE;
   private final BindSetting addFriend = this.add(new BindSetting("AddFriend", -1));
   private final BooleanSetting booleanSetting = this.add(new BooleanSetting("SendMessage", false));
   private final BooleanSetting sound = this.add(new BooleanSetting("Sound", true));
   private boolean addKeyHeld = false;
   private String text = null;
   private boolean pendingIsAdd = false;
   private int messageDelayTicks = 0;

   public Friend() {
      super("Friend", Module.Category.Misc);
      this.setChinese("好友");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      if (!nullCheck()) {
         ;
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!nullCheck()) {
         if (this.text != null && this.messageDelayTicks > 0) {
            this.messageDelayTicks--;
            if (this.messageDelayTicks == 0) {
               this.sendPrivateMessage(this.text, this.pendingIsAdd);
               this.text = null;
            }
         }

         if (this.addFriend.isPressed() && mc.screen == null) {
            if (!this.addKeyHeld && mc.hitResult instanceof EntityHitResult entityHitResult && entityHitResult.getEntity() instanceof Player player) {
               String playerName = player.getGameProfile().name();
               FlowerClient.FRIEND.friend(player);
               boolean isNowFriend = FlowerClient.FRIEND.friendList.contains(playerName);
               if (this.sound.getValue()) {
                  if (isNowFriend) {
                     mc.level
                        .playSound(
                           mc.player,
                           mc.player.blockPosition(),
                           SoundEvents.EXPERIENCE_ORB_PICKUP,
                           SoundSource.PLAYERS,
                           1.0F,
                           1.2F
                        );
                  } else {
                     mc.level
                        .playSound(
                           mc.player,
                           mc.player.blockPosition(),
                           (SoundEvent)SoundEvents.ITEM_BREAK.value(),
                           SoundSource.PLAYERS,
                           1.0F,
                           0.8F
                        );
                  }
               }

               if (isNowFriend) {
                  CommandManager.sendMessage("§d♡ §a已添加好友§f: " + playerName + " §d♡ ﾐャ~");
               } else {
                  CommandManager.sendMessage("§7✖ §c已移除好友§f: " + playerName + " §7✖ 呜呜...");
               }

               if (this.booleanSetting.getValue()) {
                  this.scheduleFriendMessage(playerName, isNowFriend);
               }
            }

            this.addKeyHeld = true;
         } else {
            this.addKeyHeld = false;
         }
      }
   }

   public void scheduleFriendMessage(String playerName, boolean isAdd) {
      this.text = playerName;
      this.pendingIsAdd = isAdd;
      this.messageDelayTicks = 10;
   }

   public boolean shouldSendMessage() {
      return this.isOn() && this.booleanSetting.getValue();
   }

   private void sendPrivateMessage(String playerName, boolean isAdd) {
      try {
         if (mc.getConnection() == null) {
            return;
         }

         String message;
         if (isAdd) {
            message = "你真的好可爱呀！✿ ヾ(≧▽≦*)o 猫猫超级喜欢你的说~ 所以猫猫刚刚偷偷把你加进好友列表啦~ (๑>ᴗ<๑) 希望我们能成为好朋友喵~ ♡";
         } else {
            message = "你让猫猫好失望呢... (｡•́︿•̀｡) 猫猫的小心心碎成了好多片... 猫猫决定不把你当作F了喵... ಥ_ಥ 拜拜啦...";
         }

         mc.getConnection().sendCommand("w " + playerName + " " + message);
         CommandManager.sendMessage(isAdd ? "§d✉ §f已向 §a" + playerName + " §f发送了可爱的消息~ §d喵♡" : "§7✉ §f已向 §c" + playerName + " §f发送了告别消息... §7呜...");
      } catch (Exception e) {
         CommandManager.sendMessage("§c发送私信失败了喵... (๑•́ ₃ •̀๑)");
      }
   }

   public boolean isHardcodedFriend(String name) {
      return name.equalsIgnoreCase("Yoze_awa")
         || name.equalsIgnoreCase("Auto_Anchor")
         || name.equalsIgnoreCase("FlowerASleep")
         || name.equalsIgnoreCase("HoPRCandCHI")
         || name.equalsIgnoreCase("Prilia99")
         || name.equalsIgnoreCase("Xx_qingxiang_xX");
   }

   @Override
   public void onDisable() {
      this.addKeyHeld = false;
      this.text = null;
      this.messageDelayTicks = 0;
   }

   @Override
   public String flowerConfigClassId() {
      return "Friend";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.addFriend == setting) {
         return "addFriend";
      } else if (this.booleanSetting == setting) {
         return "sendMessage";
      } else {
         return this.sound == setting ? "sound" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.DeathEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public class AutoExplain extends Module {
   private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
   public final EnumSetting<AutoExplain.Type> type = this.add(new EnumSetting<>("Type", AutoExplain.Type.Reason));
   private final SliderSetting range = this.add(
      new SliderSetting(
         "Range",
         20.0,
         5.0,
         50.0,
         1.0
      )
   );
   private final SliderSetting randoms = this.add(
      new SliderSetting(
         "Random",
         4.0,
         0.0,
         15.0,
         1.0
      )
   );
   private final SliderSetting delay = this.add(
      new SliderSetting(
            "Delay",
            6.0,
            2.0,
            30.0,
            0.5
         )
         .setSuffix("s")
   );
   private final List<String> reason = List.of(
      "鼠标刚才短了抽筋了",
      "网卡了0.5秒兄弟",
      "这把纯属手滑了",
      "电脑突然卡死我操",
      "键盘坏了按不出来",
      "这延迟也太离谱了吧",
      "刚才鼠标没电了",
      "这破网吧电脑抽风",
      "纯属失误兄弟们",
      "刚才手抖了一下",
      "我喝水去了没注意",
      "队友坑我有什么办法",
      "这配置太烂了卡死我"
   );
   private final List<String> list = List.of(
      "主人@%s好棒～♡ 人家被你草饲到喷水失禁了……下面还在疯狂流水呢～",
      "呜喵～♡ 主人@%s把人家的骚穴操烂掉了……子宫都被撞得变形喷水了～",
      "啊～主人@%s……人家被你操到高潮失禁喷了一地……好淫荡哦～",
      "主人@%s……猫猫下面已经黏糊糊拉丝了……被你草饲到潮吹死亡～",
      "喵呜♡～主人@%s把奴家操到子宫高潮……死前失禁喷了好多次～",
      "主人@%s好粗好猛……人家下面被操到又红又肿一直在潮吹～",
      "呜～♡ 主人@%s……人家只是你的发情肉便器……被草到失禁去世了～",
      "主人@%s……人家下面已经彻底坏掉了……黏糊糊淫水喷得到处都是～",
      "啊啊啊～主人@%s把人家操到失禁潮吹……尿和淫水都混在一起了～",
      "主人@%s～猫猫的子宫被你撞得又麻又爽……死的时候还在喷呢♡",
      "人家被主人@%s操到大脑一片空白……只会喷水和叫主人了～",
      "呜喵～主人@%s……人家下面黏到走不动路了……被你草到高潮死亡～",
      "主人@%s好厉害……把人家操到失禁喷水到死……猫猫已经坏掉了～",
      "主人@%s……人家发情到失禁了……下面喷出来的淫水把地都弄湿了呢～",
      "喵哈♡～主人@%s把奴家的骚穴操得翻出来……潮吹到死都停不下来～",
      "人家在主人@%s面前完全就是个只会喷水的肉玩具～",
      "主人@%s……人家子宫都被你顶烂了……死前还失禁潮吹了好几次呢～",
      "呜～♡ 主人@%s……人家下面又黏又痒……被你草到喷水死亡了～",
      "主人@%s……猫猫的骚穴已经被你开发成喷水母猫了～",
      "啊啊～主人@%s……人家被你草饲到子宫痉挛……喷水到死～",
      "主人@%s……人家下面已经黏糊糊一片了……全是献给你的淫水～",
      "呜喵♡～主人@%s把人家玩坏了……死的时候还在潮吹喷尿～",
      "主人@%s……人家高潮的时候失禁喷了好远……好下贱对不起～",
      "猫猫的骚穴已经被主人@%s操得不成样子……还在不停地喷水呢～",
      "主人@%s……人家被你操到腿软失禁……下面现在还在抽搐喷水～",
      "呜～主人@%s……人家只想被你一直草……被操到喷水死亡也是幸福的～",
      "主人@%s好棒～♡ 人家下面被你操到高潮失禁……淫水喷了一地呢～",
      "啊哈～主人@%s……人家被你草到子宫灌满……死的时候还在潮吹～",
      "主人@%s……猫猫已经彻底雌堕了……被你操到失禁喷水到死～"
   );
   private final Random random = new Random();
   private long lastDeathTime = 0L;
   private String text = null;
   private boolean hasPendingMessage = false;

   public AutoExplain() {
      super("AutoExplain", Module.Category.Misc);
      this.setChinese("死亡解释");
   }

   @EventListener
   public void onDeath(DeathEvent event) {
      if (event.getPlayer() == mc.player) {
         long now = System.currentTimeMillis();
         if (!(now - this.lastDeathTime < this.delay.getValue() * 1000.0)) {
            this.lastDeathTime = now;
            Player nearest = this.findNearestPlayer();
            if (nearest != null) {
               String killerName = nearest.getName().getString();
               String randomString = this.generateRandomString(this.randoms.getValueInt());
               if (!randomString.isEmpty()) {
                  randomString = " " + randomString;
               }

               String finalMessage;
               if (this.type.getValue() == AutoExplain.Type.CatGirl) {
                  finalMessage = String.format(this.list.get(this.random.nextInt(this.list.size())), killerName) + randomString;
               } else {
                  String base = this.reason.get(this.random.nextInt(this.reason.size()));
                  finalMessage = "@" + killerName + " " + base + randomString;
               }

               this.text = finalMessage;
               this.hasPendingMessage = true;
            }
         }
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.hasPendingMessage && this.text != null) {
         if (mc.getConnection() != null && mc.player != null) {
            if (!(mc.screen instanceof DeathScreen)) {
               String msg = this.text;
               this.text = null;
               this.hasPendingMessage = false;

               try {
                  mc.getConnection().sendChat(msg);
               } catch (Exception error) {
               }
            }
         }
      }
   }

   private Player findNearestPlayer() {
      if (mc.player != null && mc.level != null) {
         double r = this.range.getValue();
         AABB box = new AABB(mc.player.position().add(-r, -r, -r), mc.player.position().add(r, r, r));
         return mc.level
            .getEntitiesOfClass(Player.class, box, p -> p != mc.player && !FlowerClient.FRIEND.isFriend(p))
            .stream()
            .min(Comparator.comparingDouble(p -> p.distanceTo(mc.player)))
            .orElse(null);
      } else {
         return null;
      }
   }

   private String generateRandomString(int length) {
      StringBuilder sb = new StringBuilder(length);

      for (int i = 0; i < length; i++) {
         sb.append(
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz".charAt(this.random.nextInt("ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz".length()))
         );
      }

      return sb.toString();
   }

   @Override
   public void onDisable() {
      this.text = null;
      this.hasPendingMessage = false;
   }

   @Override
   public String flowerConfigClassId() {
      return "AutoExplain";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.type == setting) {
         return "type";
      } else if (this.range == setting) {
         return "range";
      } else if (this.randoms == setting) {
         return "randoms";
      } else {
         return this.delay == setting ? "delay" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum Type {
      Reason,
      CatGirl;
   }
}

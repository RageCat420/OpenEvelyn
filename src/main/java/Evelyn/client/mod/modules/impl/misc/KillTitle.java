package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.DeathEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;

public class KillTitle extends Module {
   public static KillTitle INSTANCE;
   public final EnumSetting<KillTitle.Look> look = this.add(new EnumSetting<>("Style", KillTitle.Look.Title));
   public final StringSetting message = this.add(new StringSetting("Message", "你击败了 {player}!"));
   public final EnumSetting<KillTitle.Quotes> quotes = this.add(new EnumSetting<>("Quote", KillTitle.Quotes.Japanese, () -> this.look.is(KillTitle.Look.Title)));
   public final StringSetting custom = this.add(
      new StringSetting("CustomQuote", "第一句|第二句", () -> this.look.is(KillTitle.Look.Title) && this.quotes.is(KillTitle.Quotes.Custom))
   );
   public final SliderSetting time = this.add(new SliderSetting("Time", 2.0, 0.5, 6.0, 0.1, () -> !this.look.is(KillTitle.Look.ActionBar)).setSuffix("s"));
   public final BooleanSetting bold = this.add(new BooleanSetting("Bold", false));
   public final BooleanSetting friends = this.add(new BooleanSetting("Friends", false));
   public final ColorSetting text = this.add(new ColorSetting("Text", new Color(255, 85, 255)));
   public final ColorSetting nameColor = this.add(new ColorSetting("Name", new Color(255, 255, 85)));
   public final ColorSetting quoteColor = this.add(new ColorSetting("QuoteColor", new Color(85, 255, 85), () -> this.look.is(KillTitle.Look.Title)));
   private static final String[] JAPANESE = new String[]{
      "間違っているのは私ではなく、この世界です!",
      "これで終わりです!",
      "おやすみなさい、良い夢を。",
      "次はもっと頑張ってね!",
      "勝負あり!",
      "まだまだ修行が足りません!",
      "星になって、見守っていてね。",
      "ごめんね、手加減できなくて。",
      "あなたの冒険はここまでです。",
      "また来世で会いましょう!"
   };
   private static final String[] CHINESE = new String[]{
      "错的不是我，是这个世界!", "到此为止了!", "晚安，做个好梦。", "下次再努力一点吧!", "胜负已分!", "你的修行还远远不够!", "变成星星，看着我吧。", "抱歉，没能手下留情。", "你的冒险到此结束。", "我们来世再见!"
   };
   private static final int FADE_IN = 4;
   private static final int FADE_OUT = 10;
   private static final long TOGETHER = 1500L;
   private final KillTitle.Credit credit = new KillTitle.Credit();
   private final List<String> names = new ArrayList<>();
   private String lastQuote = "";
   private long shownAt;
   private Object level;
   private int serverIn = 10;
   private int serverStay = 70;
   private int serverOut = 20;
   private boolean ours;
   private boolean serverSubtitle;

   public KillTitle() {
      super("KillTitle", Module.Category.Misc);
      this.setChinese("击杀播报");
      INSTANCE = this;
   }

   @Override
   public void onDisable() {
      this.credit.clear();
      this.names.clear();
      this.finish();
   }

   @EventListener
   public void onSend(PacketEvent.Send event) {
      this.recordAttack(event.getPacket());
   }

   @EventListener
   public void onSent(PacketEvent.Sent event) {
      if (FlowerClient.MODULE == null) {
         this.recordAttack(event.getPacket());
      }
   }

   private void recordAttack(Packet<?> packet) {
      if (packet instanceof ServerboundAttackPacket serverboundAttackPacket && !Module.nullCheck()) {
         Entity entity = mc.level.getEntity(serverboundAttackPacket.entityId());
         long now = System.currentTimeMillis();
         if (entity instanceof Player && entity != mc.player) {
            this.credit.struck(entity.getId(), now);
         } else if (entity instanceof EndCrystal) {
            for (Player targetPlayer : mc.level.players()) {
               if (targetPlayer != mc.player && targetPlayer.distanceToSqr(entity) <= 64.0) {
                  this.credit.struck(targetPlayer.getId(), now);
               }
            }
         }
      }
   }

   @EventListener
   public void onPacket(PacketEvent.MainReceive mainReceive) {
      Packet packet = mainReceive.getPacket();
      if (packet instanceof ClientboundDamageEventPacket clientboundDamageEventPacket) {
         if (Module.nullCheck() || clientboundDamageEventPacket.entityId() == mc.player.getId()) {
            return;
         }

         int sourceCauseId2 = clientboundDamageEventPacket.sourceCauseId();
         if (sourceCauseId2 == mc.player.getId()) {
            this.credit.damagedByMe(clientboundDamageEventPacket.entityId(), System.currentTimeMillis());
         } else if (sourceCauseId2 != clientboundDamageEventPacket.entityId() && mc.level.getEntity(sourceCauseId2) instanceof Player) {
            this.credit.damagedByOther(clientboundDamageEventPacket.entityId(), System.currentTimeMillis());
         }
      } else if (packet instanceof ClientboundSetTitlesAnimationPacket clientboundSetTitlesAnimationPacket) {
         this.serverIn = clientboundSetTitlesAnimationPacket.getFadeIn();
         this.serverStay = clientboundSetTitlesAnimationPacket.getStay();
         this.serverOut = clientboundSetTitlesAnimationPacket.getFadeOut();
         this.ours = false;
      } else if (packet instanceof ClientboundSetSubtitleTextPacket) {
         this.serverSubtitle = true;
      } else if (packet instanceof ClientboundSetTitleTextPacket && this.ours) {
         if (!this.serverSubtitle) {
            mc.gui.setSubtitle(Component.empty());
         }

         this.finish();
      }
   }

   @EventListener
   public void onDeath(DeathEvent event) {
      Player targetPlayer = event.getPlayer();
      if (!Module.nullCheck() && targetPlayer != null && targetPlayer != mc.player && !targetPlayer.getUUID().equals(mc.player.getUUID())) {
         if (this.credit.died(targetPlayer.getId(), System.currentTimeMillis())) {
            if (this.friends.getValue() || FlowerClient.FRIEND == null || !FlowerClient.FRIEND.isFriend(targetPlayer)) {
               this.announce(targetPlayer.getGameProfile().name());
            }
         }
      }
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost()) {
         if (Module.nullCheck() || this.level != mc.level) {
            this.credit.clear();
            this.names.clear();
            this.level = mc.level;
         }

         if (this.ours && System.currentTimeMillis() - this.shownAt > 50L * (4 + this.stay() + 10) + 200L) {
            this.finish();
         }
      }
   }

   private int stay() {
      return (int)Math.round(this.time.getValue() * 20.0);
   }

   public void announce(String text3) {
      long now = System.currentTimeMillis();
      if (now - this.shownAt > 1500L) {
         this.names.clear();
      }

      this.names.remove(text3);
      this.names.add(text3);

      while (this.names.size() > 3) {
         this.names.remove(0);
      }

      this.shownAt = now;
      String text4 = String.join("、", this.names);
      String text2 = this.message.getValue();
      if (this.look.is(KillTitle.Look.ActionBar)) {
         mc.gui.setOverlayMessage(this.line(text2, text4), false);
      } else {
         Object titleComponent = Component.empty();
         Component component2 = this.line(text2, text4);
         if (this.look.is(KillTitle.Look.Title)) {
            Component component = fits(component2, 4) ? component2 : this.line(text2, text3);
            if (fits(component, 4)) {
               titleComponent = component;
               component2 = this.quote();
            } else {
               titleComponent = this.line(text2.replaceAll("\\s*\\{player}\\s*", ""), "");
               component2 = this.line("{player}", text3);
            }
         }

         mc.gui.setTimes(4, this.stay(), 10);
         mc.gui.setSubtitle(component2);
         mc.gui.setTitle((Component)titleComponent);
         this.ours = true;
         this.serverSubtitle = false;
      }
   }

   private static boolean fits(Component component, int scale) {
      return mc.font == null || mc.font.width(component) * scale <= mc.getWindow().getGuiScaledWidth() - 8;
   }

   private Component quote() {
      String[] array = switch ((KillTitle.Quotes)this.quotes.getValue()) {
         case Japanese -> JAPANESE;
         case Chinese -> CHINESE;
         case Custom -> this.custom.getValue().split("[|｜]");
         case Off -> new String[0];
      };
      ArrayList list = new ArrayList();

      for (String text2 : array) {
         if (!text2.isBlank() && fits(this.quoteLine(text2.trim()), 2)) {
            list.add(text2.trim());
         }
      }

      if (list.size() > 1) {
         list.remove(this.lastQuote);
      }

      if (list.isEmpty()) {
         return Component.empty();
      }

      this.lastQuote = (String)list.get(ThreadLocalRandom.current().nextInt(list.size()));
      return this.quoteLine(this.lastQuote);
   }

   private Component quoteLine(String text2) {
      return Component.literal("「" + text2 + "」").setStyle(this.style(this.quoteColor));
   }

   private void finish() {
      if (this.ours) {
         this.ours = false;
         mc.gui.setTimes(this.serverIn, this.serverStay, this.serverOut);
      }
   }

   private Component line(String text3, String text2) {
      MutableComponent mutableComponent = Component.empty();
      Style style2 = this.style(this.text);
      int playerIndex = text3.indexOf("{player}");
      if (playerIndex < 0) {
         return mutableComponent.append(Component.literal(text3).setStyle(style2));
      }

      mutableComponent.append(Component.literal(text3.substring(0, playerIndex)).setStyle(style2));
      mutableComponent.append(Component.literal(text2).setStyle(this.style(this.nameColor)));
      return mutableComponent.append(Component.literal(text3.substring(playerIndex + 8)).setStyle(style2));
   }

   private Style style(ColorSetting colorSetting) {
      return Style.EMPTY.withColor(colorSetting.getValue().getRGB() & 16777215).withBold(this.bold.getValue());
   }

   @Override
   public String flowerConfigClassId() {
      return "KillTitle";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return null;
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      return null;
   }

   static final class Credit {
      static final long FIGHT = 8000L;
      static final long GUESS = 1000L;
      private final Map<Integer, Long> mine = new ConcurrentHashMap<>();
      private final Map<Integer, Long> others = new ConcurrentHashMap<>();
      private final Map<Integer, Long> struck = new ConcurrentHashMap<>();

      void clear() {
         this.mine.clear();
         this.others.clear();
         this.struck.clear();
      }

      void damagedByMe(int entityId, long timestamp) {
         this.mine.put(entityId, timestamp);
      }

      void damagedByOther(int entityId, long timestamp) {
         this.others.put(entityId, timestamp);
      }

      void struck(int entityId, long timestamp) {
         this.struck.put(entityId, timestamp);
      }

      boolean died(int entityId, long timestamp) {
         Long long3 = this.mine.remove(entityId);
         Long long4 = this.others.remove(entityId);
         Long long2 = this.struck.remove(entityId);
         return long3 != null && timestamp - long3 <= 8000L ? long4 == null || long4 <= long3 : long4 == null && long2 != null && timestamp - long2 <= 1000L;
      }
   }

   public enum Look {
      Title,
      Line,
      ActionBar;
   }

   public enum Quotes {
      Japanese,
      Chinese,
      Custom,
      Off;
   }
}

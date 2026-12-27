package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.DeathEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.misc.laugh.LaughPlace;
import Evelyn.client.mod.modules.impl.misc.laugh.LaughShow;
import Evelyn.client.mod.modules.impl.render.knife.KnifeDuel;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;

public class KillLaugh extends Module {
   public static KillLaugh INSTANCE;
   public final EnumSetting<KillLaugh.Mode> mode = this.add(new EnumSetting<>("Mode", KillLaugh.Mode.奶龙));
   public final BooleanSetting picture = this.add(new BooleanSetting("Picture", true));
   public final EnumSetting<LaughPlace> place = this.add(new EnumSetting<>("Place", LaughPlace.Full, () -> this.picture.getValue()));
   public final SliderSetting size = this.add(new SliderSetting("Size", 0.5, 0.1, 1.0, 0.05, () -> this.picture.getValue() && !this.place.is(LaughPlace.Full)));
   public final SliderSetting time = this.add(new SliderSetting("Time", 0.5, 0.2, 3.0, 0.1, () -> this.picture.getValue()).setSuffix("s"));
   public final SliderSetting opacity = this.add(new SliderSetting("Opacity", 1.0, 0.1, 1.0, 0.05, () -> this.picture.getValue()));
   public final BooleanSetting laugh = this.add(new BooleanSetting("Laugh", true));
   public final SliderSetting volume = this.add(new SliderSetting("Volume", 1.0, 0.05, 1.0, 0.05, () -> this.laugh.getValue()));
   private final KnifeDuel credit = new KnifeDuel();
   private final LaughShow show = new LaughShow();
   private Object level;
   private KillLaugh.Mode opened;

   public KillLaugh() {
      super("KillLaugh", Module.Category.Misc);
      this.setChinese("击杀嘲笑");
      INSTANCE = this;
   }

   @Override
   public boolean isPlatformActivationAllowed() {
      return true;
   }

   @Override
   public void onEnable() {
      this.credit.clear();
      this.open();
   }

   private void open() {
      this.opened = this.mode.getValue();
      this.show.open(FabricLoader.getInstance().getConfigDir().resolve("killlaugh").resolve(this.opened.folder));
      if (!Module.nullCheck()) {
         this.play();
      }
   }

   @Override
   public void onDisable() {
      this.show.close();
   }

   private static double now() {
      return System.nanoTime() / 1.0E9;
   }

   private void play() {
      this.show.play(this.picture.getValue(), this.laugh.getValue() ? this.volume.getValueFloat() : 0.0F, now());
   }

   private static boolean isFriend(Player targetPlayer) {
      return FlowerClient.FRIEND != null && FlowerClient.FRIEND.isFriend(targetPlayer);
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost() && !Module.nullCheck()) {
         if (this.level != mc.level) {
            this.level = mc.level;
            this.credit.clear();
         }

         if (this.opened != this.mode.getValue()) {
            this.open();
         }

         String text = this.show.takeProblem();
         if (text != null) {
            CommandManager.sendMessage("§c[击杀嘲笑] §f" + text);
         }
      }
   }

   @EventListener
   public void onSend(PacketEvent.Send send) {
      if (!Module.nullCheck() && send.getPacket() instanceof ServerboundAttackPacket serverboundAttackPacket) {
         Entity entity = mc.level.getEntity(serverboundAttackPacket.entityId());
         if (entity instanceof EndCrystal) {
            for (Player targetPlayer : mc.level.players()) {
               if (targetPlayer != mc.player && targetPlayer.distanceToSqr(entity) <= 64.0) {
                  this.credit.struck(targetPlayer.getId(), now());
               }
            }
         } else if (entity instanceof Player) {
            this.credit.struck(entity.getId(), now());
         }
      }
   }

   @EventListener
   public void onPacket(PacketEvent.MainReceive mainReceive) {
      if (mainReceive.getPacket() instanceof ClientboundDamageEventPacket clientboundDamageEventPacket && !Module.nullCheck() && clientboundDamageEventPacket.entityId() != mc.player.getId()) {
         int sourceCauseId2 = clientboundDamageEventPacket.sourceCauseId();
         if (sourceCauseId2 == mc.player.getId()) {
            this.credit.damaged(clientboundDamageEventPacket.entityId(), true, now());
         } else if (sourceCauseId2 != clientboundDamageEventPacket.entityId() && mc.level.getEntity(sourceCauseId2) instanceof Player) {
            this.credit.damaged(clientboundDamageEventPacket.entityId(), false, now());
         }
      }
   }

   @EventListener
   public void onDeath(DeathEvent event) {
      Player targetPlayer = event.getPlayer();
      if (!Module.nullCheck() && targetPlayer != null && targetPlayer != mc.player && !isFriend(targetPlayer) && this.credit.died(targetPlayer.getId(), now())) {
         this.play();
      }
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor graphics, float tickDelta) {
      if (this.picture.getValue()) {
         this.show.draw(graphics, this.place.getValue(), this.size.getValueFloat(), this.time.getValue(), this.opacity.getValueFloat(), now());
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "KillLaugh";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return null;
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      return null;
   }

   public enum Mode {
      奶龙(""),
      豪情在天("豪情在天");

      final String folder;

      Mode(String folder) {
         this.folder = folder;
      }
   }
}

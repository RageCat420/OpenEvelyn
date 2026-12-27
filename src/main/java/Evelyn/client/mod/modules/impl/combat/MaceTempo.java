package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundCooldownPacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class MaceTempo {
   private static final Minecraft mc = Minecraft.getInstance();
   static final MaceClock CLOCK = new MaceClock();
   public static BooleanSetting auto;
   public static BooleanSetting crystals;
   public static SliderSetting crystalPause;
   public static BooleanSetting eat;
   public static BooleanSetting eatWithMace;
   private static MaceGodPlus owner;
   private static String server;
   private static boolean attackedBefore;
   private static boolean batch;
   private static double batchY;
   private static float healthAtSwing;
   private static volatile long targetSeenAt;
   private static volatile long swingAt;
   private static volatile long sentAt;

   private MaceTempo() {
   }

   public static void install(MaceGodPlus maceGodPlus) {
      owner = maceGodPlus;
      auto = maceGodPlus.add(new BooleanSetting("AutoInterval", true));
      crystals = maceGodPlus.add(new BooleanSetting("CrystalBetween", true));
      crystalPause = maceGodPlus.add(new SliderSetting("CrystalPause", 100.0, 0.0, 500.0, 10.0, crystals::getValue).setSuffix("ms"));
      eat = maceGodPlus.add(new BooleanSetting("EatTogether", true));
      FlowerClient.EVENT_BUS.subscribe(new MaceTempo());
      MaceExecute.install(maceGodPlus);
   }

   public static void installEat(Evelyn.client.mod.modules.impl.player.InteractTweaks interactTweaks) {
      eatWithMace = interactTweaks.add(new BooleanSetting("Mace", true, interactTweaks.pickaxeSwitch::isOpen));
   }

   public static boolean gate(boolean var0) {
      attackedBefore = var0;
      return true;
   }

   public static boolean ready(Timer timer, double var1, boolean var3) {
      long var4 = System.currentTimeMillis();
      targetSeenAt = var4;
      sync(var1);
      boolean var6 = auto.getValue() ? CLOCK.ready(var4) : !attackedBefore || timer.passedMs(var1);
      swingAt = auto.getValue() ? CLOCK.nextAt() : (attackedBefore ? var4 - timer.getMs() + (long)var1 : var4);
      return MaceExecute.gate(var6 && (var3 || !eat.getValue() || !eating()), swingAt, var4);
   }

   private static void sync(double var0) {
      ServerData serverData = mc.getCurrentServer();
      String text = serverData == null ? "" : serverData.ip;
      if (var0 != CLOCK.base() || !text.equals(server)) {
         if (!text.equals(server)) {
            MaceExecute.reset();
         }

         server = text;
         CLOCK.reset(var0);
      }

      PlayerInfo info2 = mc.getConnection() != null && mc.player != null ? mc.getConnection().getPlayerInfo(mc.player.getUUID()) : null;
      if (info2 != null) {
         CLOCK.latency(info2.getLatency());
      }
   }

   public static void batch(double var0) {
      batch = true;
      batchY = var0;
      MaceExecute.drop(var0);
   }

   public static void sent(Entity entity) {
      long var1 = System.currentTimeMillis();
      boolean var3 = batch;
      batch = false;
      MaceClock.Attempt attempt = CLOCK.pending();
      CLOCK.sent(entity.getId(), var3, var1);
      if (CLOCK.pending() != attempt) {
         healthAtSwing = health(entity);
      }

      sentAt = var1;
      MaceExecute.sent(entity, var1);
   }

   public static String info(String text2) {
      if (auto != null && auto.getValue() && CLOCK.measured()) {
         String text = String.format(Locale.ROOT, "%.2fs", CLOCK.interval() / 1000.0);
         return text2 == null ? text : text2 + " " + text;
      } else {
         return text2;
      }
   }

   public static boolean disableCrystal(boolean var0) {
      return var0 && !crystals.getValue() && !MaceExecute.silent();
   }

   public static boolean disableInteract(boolean var0) {
      return var0 && !eat.getValue();
   }

   public static boolean holdCrystal() {
      if (owner != null && (owner.isOn() || MaceExecute.silent())) {
         long var0 = System.currentTimeMillis();
         if (MaceExecute.holding(var0)) {
            return true;
         } else if (!owner.isOn()) {
            return false;
         } else if (crystals != null && crystals.getValue()) {
            long var2 = (long)crystalPause.getValue();
            return CLOCK.probing() || var2 > 0L && (var0 - sentAt < var2 || var0 - targetSeenAt < 150L && Math.abs(var0 - swingAt) < var2);
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean canSwitch(boolean var0, Item item) {
      return var0 || item == Items.MACE && eatWithMace != null && eatWithMace.getValue();
   }

   private static boolean eating() {
      return mc.player.isUsingItem() && mc.player.getUsedItemHand() == InteractionHand.MAIN_HAND
         || Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE != null && Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.shouldPauseCombat();
   }

   public static int slot(int var0) {
      return var0 >= 0 && var0 < 9 && eat.getValue() && eating() && mc.player.containerMenu == mc.player.inventoryMenu ? 36 + var0 : var0;
   }

   @EventListener
   public void onReceive(PacketEvent.MainReceive mainReceive) {
      if (CLOCK.lastSent() != 0L && mc.player != null && mc.level != null) {
         Packet packet = mainReceive.getPacket();
         long var3 = System.currentTimeMillis();
         if (packet instanceof ClientboundDamageEventPacket clientboundDamageEventPacket) {
            int var9 = mc.player.getId();
            if (clientboundDamageEventPacket.sourceCauseId() != var9 && clientboundDamageEventPacket.sourceDirectId() != var9) {
               return;
            }

            boolean var10 = clientboundDamageEventPacket.sourceType().is(DamageTypes.MACE_SMASH);
            if (var10 || clientboundDamageEventPacket.sourceType().is(DamageTypes.PLAYER_ATTACK)) {
               CLOCK.damaged(clientboundDamageEventPacket.entityId(), var10, var3);
            }
         } else if (packet instanceof ClientboundEntityEventPacket clientboundEntityEventPacket) {
            if (clientboundEntityEventPacket.getEventId() == 35 || clientboundEntityEventPacket.getEventId() == 3) {
               Entity entity = clientboundEntityEventPacket.getEntity(mc.level);
               if (entity != null) {
                  CLOCK.hurt(entity.getId(), var3);
               }
            }
         } else if (packet instanceof ClientboundSoundPacket clientboundSoundPacket) {
            sound(clientboundSoundPacket, var3);
         } else if (packet instanceof ClientboundPlayerPositionPacket) {
            CLOCK.corrected();
         } else if (packet instanceof ClientboundCooldownPacket clientboundCooldownPacket && clientboundCooldownPacket.cooldownGroup().toString().equals("minecraft:mace")) {
            CLOCK.announced(clientboundCooldownPacket.duration() * 50.0, var3);
         }
      }
   }

   private static void sound(ClientboundSoundPacket clientboundSoundPacket, long var1) {
      MaceClock.Attempt attempt = CLOCK.pending();
      if (attempt != null
         && !(Math.abs(clientboundSoundPacket.getX() - mc.player.getX()) > 2.5)
         && !(Math.abs(clientboundSoundPacket.getZ() - mc.player.getZ()) > 2.5)
         && (!(Math.abs(clientboundSoundPacket.getY() - mc.player.getY()) > 2.0) || !(Math.abs(clientboundSoundPacket.getY() - batchY) > 2.0))) {
         SoundEvent soundEvent = (SoundEvent)clientboundSoundPacket.getSound().value();
         if (soundEvent == SoundEvents.MACE_SMASH_AIR || soundEvent == SoundEvents.MACE_SMASH_GROUND || soundEvent == SoundEvents.MACE_SMASH_GROUND_HEAVY) {
            CLOCK.damaged(attempt.target, true, var1);
         } else if (soundEvent == SoundEvents.PLAYER_ATTACK_NODAMAGE) {
            CLOCK.refused(var1);
         }
      }
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost() && CLOCK.lastSent() != 0L && mc.player != null && mc.level != null) {
         long var2 = System.currentTimeMillis();
         MaceClock.Attempt attempt = CLOCK.awaitingProof();
         boolean var5 = true;
         if (attempt != null) {
            Entity entity = mc.level.getEntity(attempt.target);
            var5 = entity != null && entity.isAlive() && !(entity instanceof LivingEntity target2 && target2.isBlocking());
            if (entity instanceof LivingEntity && (!entity.isAlive() || healthAtSwing - health(entity) >= 4.0F)) {
               CLOCK.hurt(attempt.target, var2);
            }
         }

         CLOCK.poll(var2, var5);
      }
   }

   private static float health(Entity entity) {
      return entity instanceof LivingEntity target ? target.getHealth() + target.getAbsorptionAmount() : 0.0F;
   }
}

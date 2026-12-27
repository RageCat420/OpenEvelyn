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

   public static boolean gate(boolean attacked) {
      attackedBefore = attacked;
      return true;
   }

   public static boolean ready(Timer timer, double cooldownMs, boolean inventorySwap) {
      long now = System.currentTimeMillis();
      targetSeenAt = now;
      sync(cooldownMs);
      boolean auto2 = auto.getValue() ? CLOCK.ready(now) : !attackedBefore || timer.passedMs(cooldownMs);
      swingAt = auto.getValue() ? CLOCK.nextAt() : (attackedBefore ? now - timer.getMs() + (long)cooldownMs : now);
      return MaceExecute.gate(auto2 && (inventorySwap || !eat.getValue() || !eating()), swingAt, now);
   }

   private static void sync(double cooldownMs) {
      ServerData serverData = mc.getCurrentServer();
      String text = serverData == null ? "" : serverData.ip;
      if (cooldownMs != CLOCK.base() || !text.equals(server)) {
         if (!text.equals(server)) {
            MaceExecute.reset();
         }

         server = text;
         CLOCK.reset(cooldownMs);
      }

      PlayerInfo info2 = mc.getConnection() != null && mc.player != null ? mc.getConnection().getPlayerInfo(mc.player.getUUID()) : null;
      if (info2 != null) {
         CLOCK.latency(info2.getLatency());
      }
   }

   public static void batch(double dropY) {
      batch = true;
      batchY = dropY;
      MaceExecute.drop(dropY);
   }

   public static void sent(Entity entity) {
      long now = System.currentTimeMillis();
      boolean batched = batch;
      batch = false;
      MaceClock.Attempt attempt = CLOCK.pending();
      CLOCK.sent(entity.getId(), batched, now);
      if (CLOCK.pending() != attempt) {
         healthAtSwing = health(entity);
      }

      sentAt = now;
      MaceExecute.sent(entity, now);
   }

   public static String info(String text2) {
      if (auto != null && auto.getValue() && CLOCK.measured()) {
         String text = String.format(Locale.ROOT, "%.2fs", CLOCK.interval() / 1000.0);
         return text2 == null ? text : text2 + " " + text;
      } else {
         return text2;
      }
   }

   public static boolean disableCrystal(boolean disableCrystalEnabled) {
      return disableCrystalEnabled && !crystals.getValue() && !MaceExecute.silent();
   }

   public static boolean disableInteract(boolean disableInteractEnabled) {
      return disableInteractEnabled && !eat.getValue();
   }

   public static boolean holdCrystal() {
      if (owner != null && (owner.isOn() || MaceExecute.silent())) {
         long now = System.currentTimeMillis();
         if (MaceExecute.holding(now)) {
            return true;
         } else if (!owner.isOn()) {
            return false;
         } else if (crystals != null && crystals.getValue()) {
            long crystalPause2 = (long)crystalPause.getValue();
            return CLOCK.probing() || crystalPause2 > 0L && (now - sentAt < crystalPause2 || now - targetSeenAt < 150L && Math.abs(now - swingAt) < crystalPause2);
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean canSwitch(boolean itemAllowed, Item item) {
      return itemAllowed || item == Items.MACE && eatWithMace != null && eatWithMace.getValue();
   }

   private static boolean eating() {
      return mc.player.isUsingItem() && mc.player.getUsedItemHand() == InteractionHand.MAIN_HAND
         || Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE != null && Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.shouldPauseCombat();
   }

   public static int slot(int hotbarSlot) {
      return hotbarSlot >= 0 && hotbarSlot < 9 && eat.getValue() && eating() && mc.player.containerMenu == mc.player.inventoryMenu ? 36 + hotbarSlot : hotbarSlot;
   }

   @EventListener
   public void onReceive(PacketEvent.MainReceive mainReceive) {
      if (CLOCK.lastSent() != 0L && mc.player != null && mc.level != null) {
         Packet packet = mainReceive.getPacket();
         long now = System.currentTimeMillis();
         if (packet instanceof ClientboundDamageEventPacket clientboundDamageEventPacket) {
            int id = mc.player.getId();
            if (clientboundDamageEventPacket.sourceCauseId() != id && clientboundDamageEventPacket.sourceDirectId() != id) {
               return;
            }

            boolean maceSmash = clientboundDamageEventPacket.sourceType().is(DamageTypes.MACE_SMASH);
            if (maceSmash || clientboundDamageEventPacket.sourceType().is(DamageTypes.PLAYER_ATTACK)) {
               CLOCK.damaged(clientboundDamageEventPacket.entityId(), maceSmash, now);
            }
         } else if (packet instanceof ClientboundEntityEventPacket clientboundEntityEventPacket) {
            if (clientboundEntityEventPacket.getEventId() == 35 || clientboundEntityEventPacket.getEventId() == 3) {
               Entity entity = clientboundEntityEventPacket.getEntity(mc.level);
               if (entity != null) {
                  CLOCK.hurt(entity.getId(), now);
               }
            }
         } else if (packet instanceof ClientboundSoundPacket clientboundSoundPacket) {
            sound(clientboundSoundPacket, now);
         } else if (packet instanceof ClientboundPlayerPositionPacket) {
            CLOCK.corrected();
         } else if (packet instanceof ClientboundCooldownPacket clientboundCooldownPacket && clientboundCooldownPacket.cooldownGroup().toString().equals("minecraft:mace")) {
            CLOCK.announced(clientboundCooldownPacket.duration() * 50.0, now);
         }
      }
   }

   private static void sound(ClientboundSoundPacket clientboundSoundPacket, long now) {
      MaceClock.Attempt attempt = CLOCK.pending();
      if (attempt != null
         && !(Math.abs(clientboundSoundPacket.getX() - mc.player.getX()) > 2.5)
         && !(Math.abs(clientboundSoundPacket.getZ() - mc.player.getZ()) > 2.5)
         && (!(Math.abs(clientboundSoundPacket.getY() - mc.player.getY()) > 2.0) || !(Math.abs(clientboundSoundPacket.getY() - batchY) > 2.0))) {
         SoundEvent soundEvent = (SoundEvent)clientboundSoundPacket.getSound().value();
         if (soundEvent == SoundEvents.MACE_SMASH_AIR || soundEvent == SoundEvents.MACE_SMASH_GROUND || soundEvent == SoundEvents.MACE_SMASH_GROUND_HEAVY) {
            CLOCK.damaged(attempt.target, true, now);
         } else if (soundEvent == SoundEvents.PLAYER_ATTACK_NODAMAGE) {
            CLOCK.refused(now);
         }
      }
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost() && CLOCK.lastSent() != 0L && mc.player != null && mc.level != null) {
         long now = System.currentTimeMillis();
         MaceClock.Attempt attempt = CLOCK.awaitingProof();
         boolean targetValid = true;
         if (attempt != null) {
            Entity entity = mc.level.getEntity(attempt.target);
            targetValid = entity != null && entity.isAlive() && !(entity instanceof LivingEntity target2 && target2.isBlocking());
            if (entity instanceof LivingEntity && (!entity.isAlive() || healthAtSwing - health(entity) >= 4.0F)) {
               CLOCK.hurt(attempt.target, now);
            }
         }

         CLOCK.poll(now, targetValid);
      }
   }

   private static float health(Entity entity) {
      return entity instanceof LivingEntity target ? target.getHealth() + target.getAbsorptionAmount() : 0.0F;
   }
}

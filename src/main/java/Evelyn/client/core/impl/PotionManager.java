package Evelyn.client.core.impl;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.RemoveEntityEvent;
import Evelyn.client.api.events.impl.TotemEvent;
import Evelyn.client.api.utils.Wrapper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class PotionManager implements Wrapper {
   private static final List<MobEffectInstance> TOTEM_EFFECTS = List.of(
      new MobEffectInstance(MobEffects.REGENERATION, 900, 1),
      new MobEffectInstance(MobEffects.ABSORPTION, 100, 1),
      new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0)
   );
   private static final int SPLASH_RADIUS = 4;
   private static final int CLOUD_SEARCH_TICKS = 20;
   private static final int CLOUD_APPLY_INTERVAL = 5;
   private final Map<UUID, Map<Holder<MobEffect>, PotionManager.EffectInfo>> statuses = new HashMap<>();
   private final Map<UUID, PotionManager.UsingPotion> lastUsing = new HashMap<>();
   private final List<PotionManager.PendingCloudSearch> pendingCloudSearches = new ArrayList<>();
   private final Map<Integer, PotionContents> trackedClouds = new HashMap<>();
   private ClientLevel trackedWorld;
   private int tickCounter;

   public PotionManager() {
      FlowerClient.EVENT_BUS.subscribe(this);
   }

   public PotionManager.EffectInfo getEffect(Player player, Holder<MobEffect> effect) {
      if (player != null && player.level() == mc.level) {
         MobEffectInstance active = player.getEffect(effect);
         if (active != null) {
            return new PotionManager.EffectInfo(
               active.isInfiniteDuration() ? Integer.MAX_VALUE : active.getDuration(), active.getAmplifier(), PotionManager.Source.VANILLA
            );
         }

         Map<Holder<MobEffect>, PotionManager.EffectInfo> effects = this.statuses.get(player.getUUID());
         return effects == null ? null : effects.get(effect);
      } else {
         return null;
      }
   }

   public boolean hasEffect(Player player, Holder<MobEffect> effect) {
      return this.getEffect(player, effect) != null;
   }

   public Map<Holder<MobEffect>, PotionManager.EffectInfo> getEffects(Player player) {
      if (player != null && player.level() == mc.level) {
         Map<Holder<MobEffect>, PotionManager.EffectInfo> effects = this.statuses.get(player.getUUID());
         return effects == null ? Map.of() : Map.copyOf(effects);
      } else {
         return Map.of();
      }
   }

   public boolean isTurtle(Player player) {
      PotionManager.EffectInfo resistance = this.getEffect(player, MobEffects.RESISTANCE);
      PotionManager.EffectInfo slowness = this.getEffect(player, MobEffects.SLOWNESS);
      return resistance != null && slowness != null && resistance.amplifier >= 2 && slowness.amplifier >= 3;
   }

   public int getRemainingTicks(Player player, Holder<MobEffect> effect) {
      PotionManager.EffectInfo info = this.getEffect(player, effect);
      return info != null && info.remaining >= 0 ? info.remaining : -1;
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost()) {
         if (mc.level != this.trackedWorld) {
            this.clear();
            this.trackedWorld = mc.level;
         }

         if (mc.player != null && mc.level != null) {
            this.tickCounter++;
            this.updateCloudTracking();
            boolean applyClouds = this.tickCounter % 5 == 0;
            Set<UUID> seenPlayers = new HashSet<>();

            for (Player player : mc.level.players()) {
               UUID id = player.getUUID();
               seenPlayers.add(id);
               Map<Holder<MobEffect>, PotionManager.EffectInfo> previous = this.statuses.get(id);
               Map<Holder<MobEffect>, PotionManager.EffectInfo> next = new HashMap<>();

               for (Entry<Holder<MobEffect>, MobEffectInstance> entry : player.getActiveEffectsMap().entrySet()) {
                  MobEffectInstance instance = entry.getValue();
                  next.put(
                     entry.getKey(),
                     new PotionManager.EffectInfo(
                        instance.isInfiniteDuration() ? Integer.MAX_VALUE : instance.getDuration(), instance.getAmplifier(), PotionManager.Source.VANILLA
                     )
                  );
               }

               if (previous != null) {
                  for (Entry<Holder<MobEffect>, PotionManager.EffectInfo> entry : previous.entrySet()) {
                     PotionManager.EffectInfo old = entry.getValue();
                     if ((old.source == PotionManager.Source.INFERRED || old.source == PotionManager.Source.PACKET)
                        && !next.containsKey(entry.getKey())
                        && old.remaining > 1) {
                        next.put(entry.getKey(), new PotionManager.EffectInfo(old.remaining - 1, old.amplifier, old.source));
                     }
                  }
               }

               if (applyClouds) {
                  this.applyTrackedClouds(player, next);
               }

               this.statuses.put(id, next);
               if (player != mc.player) {
                  this.trackConsumable(player);
               }
            }

            this.statuses.keySet().removeIf(idx -> !seenPlayers.contains(idx));
            this.lastUsing.keySet().removeIf(idx -> !seenPlayers.contains(idx));
         }
      }
   }

   @EventListener
   public void onEffectPacket(PacketEvent.Receive event) {
      Object packet = event.getPacket();
      if (packet instanceof ClientboundUpdateMobEffectPacket || packet instanceof ClientboundRemoveMobEffectPacket) {
         ClientLevel world = mc.level;
         if (world != null) {
            Runnable update = () -> {
               if (mc.level == world) {
                  if (this.trackedWorld != world) {
                     this.clear();
                     this.trackedWorld = world;
                  }

                  int entityId = packet instanceof ClientboundUpdateMobEffectPacket added
                     ? added.getEntityId()
                     : ((ClientboundRemoveMobEffectPacket)packet).entityId();
                  if (world.getEntity(entityId) instanceof Player player) {
                     if (packet instanceof ClientboundUpdateMobEffectPacket added) {
                        this.addPacketEffect(player, added.getEffect(), added.getEffectDurationTicks(), added.getEffectAmplifier());
                     } else if (packet instanceof ClientboundRemoveMobEffectPacket removed) {
                        Map<Holder<MobEffect>, PotionManager.EffectInfo> effects = this.statuses.get(player.getUUID());
                        if (effects != null) {
                           effects.remove(removed.effect());
                        }
                     }
                  }
               }
            };
            if (mc.isSameThread()) {
               update.run();
            } else {
               mc.execute(update);
            }
         }
      }
   }

   private void addPacketEffect(Player player, Holder<MobEffect> effect, int duration, int amplifier) {
      this.statuses
         .computeIfAbsent(player.getUUID(), id -> new HashMap<>())
         .put(effect, new PotionManager.EffectInfo(duration, amplifier, PotionManager.Source.PACKET));
   }

   private void trackConsumable(Player player) {
      UUID id = player.getUUID();
      if (player.isUsingItem()) {
         ItemStack stack = player.getUseItem();
         if (stack.is(Items.POTION)) {
            PotionManager.UsingPotion use = this.lastUsing.get(id);
            if (use != null && Objects.equals(use.stack.get(DataComponents.POTION_CONTENTS), stack.get(DataComponents.POTION_CONTENTS))) {
               use.useTicks = Math.max(use.useTicks, player.getTicksUsingItem());
            } else {
               this.lastUsing.put(id, new PotionManager.UsingPotion(stack.copy(), player.getTicksUsingItem()));
            }
         } else {
            this.lastUsing.remove(id);
         }
      } else {
         PotionManager.UsingPotion use = this.lastUsing.remove(id);
         if (use != null && use.useTicks >= 30) {
            this.inferPotionContents(player, use.stack, 1.0F);
         }
      }
   }

   private void inferPotionContents(Player player, ItemStack stack, float durationScale) {
      PotionContents contents = (PotionContents)stack.get(DataComponents.POTION_CONTENTS);
      if (contents != null && !contents.equals(PotionContents.EMPTY)) {
         for (MobEffectInstance instance : contents.getAllEffects()) {
            if (!((MobEffect)instance.getEffect().value()).isInstantenous()) {
               int duration = Math.max(1, Mth.floor(instance.getDuration() * durationScale));
               this.addInferred(player, instance.getEffect(), duration, instance.getAmplifier());
            }
         }
      }
   }

   private void updateCloudTracking() {
      Iterator<PotionManager.PendingCloudSearch> pending = this.pendingCloudSearches.iterator();

      while (pending.hasNext()) {
         PotionManager.PendingCloudSearch search = pending.next();
         AABB searchBox = new AABB(
            search.pos
               .add(
                  -0.5,
                  -0.5,
                  -0.5
               ),
            search.pos
               .add(0.5, 0.5, 0.5)
         );
         boolean found = false;

         for (AreaEffectCloud cloud : mc.level.getEntitiesOfClass(AreaEffectCloud.class, searchBox)) {
            this.trackedClouds.put(cloud.getId(), search.contents);
            found = true;
         }

         if (found || --search.ticksLeft <= 0) {
            pending.remove();
         }
      }

      this.trackedClouds.keySet().removeIf(id -> !(mc.level.getEntity(id) instanceof AreaEffectCloud));
   }

   private void applyTrackedClouds(Player player, Map<Holder<MobEffect>, PotionManager.EffectInfo> next) {
      if (!player.isDeadOrDying()) {
         for (Entry<Integer, PotionContents> entry : this.trackedClouds.entrySet()) {
            if (mc.level.getEntity(entry.getKey()) instanceof AreaEffectCloud cloud && cloud.getBoundingBox().intersects(player.getBoundingBox())) {
               double dx = player.getX() - cloud.getX();
               double dz = player.getZ() - cloud.getZ();
               if (!(dx * dx + dz * dz > cloud.getRadius() * cloud.getRadius())) {
                  for (MobEffectInstance instance : entry.getValue().getAllEffects()) {
                     if (!((MobEffect)instance.getEffect().value()).isInstantenous()) {
                        PotionManager.EffectInfo existing = next.get(instance.getEffect());
                        if (existing == null || existing.source != PotionManager.Source.VANILLA) {
                           next.put(
                              instance.getEffect(),
                              new PotionManager.EffectInfo(
                                 Math.max(1, Mth.floor(instance.getDuration() * 0.25F)),
                                 instance.getAmplifier(),
                                 PotionManager.Source.INFERRED
                              )
                           );
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @EventListener
   public void onTotemPop(TotemEvent event) {
      Player player = event.getPlayer();
      if (player != null && mc.level != null && player.level() == mc.level) {
         for (MobEffectInstance effect : TOTEM_EFFECTS) {
            this.addInferred(player, effect.getEffect(), effect.getDuration(), effect.getAmplifier());
         }
      }
   }

   @EventListener
   public void onPotionBreak(RemoveEntityEvent event) {
      if (mc.level != null
         && event.getEntity() instanceof AbstractThrownPotion potion
         && event.getRemovalReason() != null
         && event.getRemovalReason().shouldDestroy()) {
         ItemStack stack = potion.getItem();
         if (stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)) {
            PotionContents contents = (PotionContents)stack.get(DataComponents.POTION_CONTENTS);
            if (contents != null && !contents.equals(PotionContents.EMPTY)) {
               if (stack.is(Items.LINGERING_POTION)) {
                  this.pendingCloudSearches.add(new PotionManager.PendingCloudSearch(potion.position(), contents));
               } else {
                  for (Player player : mc.level
                     .getEntitiesOfClass(
                        Player.class,
                        potion.getBoundingBox()
                           .inflate(
                              4.0,
                              2.0,
                              4.0
                           )
                     )) {
                     if (!player.isDeadOrDying()) {
                        double distance = Math.sqrt(potion.distanceToSqr(player));
                        double attenuation = 1.0 - distance / 4.0;
                        if (!(attenuation <= 0.0)) {
                           for (MobEffectInstance effect : contents.getAllEffects()) {
                              if (!((MobEffect)effect.getEffect().value()).isInstantenous()) {
                                 int duration = Mth.floor(effect.getDuration() * attenuation + 0.5);
                                 if (duration >= 20) {
                                    this.addInferred(player, effect.getEffect(), duration, effect.getAmplifier());
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void addInferred(Player player, Holder<MobEffect> effect, int duration, int amplifier) {
      Map<Holder<MobEffect>, PotionManager.EffectInfo> effects = this.statuses.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
      PotionManager.EffectInfo old = effects.get(effect);
      if (old == null || old.source == PotionManager.Source.INFERRED && (amplifier > old.amplifier || amplifier == old.amplifier && duration > old.remaining)) {
         effects.put(effect, new PotionManager.EffectInfo(duration, amplifier, PotionManager.Source.INFERRED));
      }
   }

   private void clear() {
      this.statuses.clear();
      this.lastUsing.clear();
      this.pendingCloudSearches.clear();
      this.trackedClouds.clear();
      this.tickCounter = 0;
   }

   public static final class EffectInfo {
      public final int remaining;
      public final int amplifier;
      public final PotionManager.Source source;

      private EffectInfo(int remaining, int amplifier, PotionManager.Source source) {
         this.remaining = remaining;
         this.amplifier = amplifier;
         this.source = source;
      }
   }

   private static final class PendingCloudSearch {
      private final Vec3 pos;
      private final PotionContents contents;
      private int ticksLeft = 20;

      private PendingCloudSearch(Vec3 pos, PotionContents contents) {
         this.pos = pos;
         this.contents = contents;
      }
   }

   public enum Source {
      VANILLA,
      PACKET,
      INFERRED;
   }

   private static final class UsingPotion {
      private final ItemStack stack;
      private int useTicks;

      private UsingPotion(ItemStack stack, int useTicks) {
         this.stack = stack;
         this.useTicks = useTicks;
      }
   }
}

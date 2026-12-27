package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.DeathEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class TotemMiss extends Module {
   public static TotemMiss INSTANCE;
   public final StringSetting message = this.add(new StringSetting("Message", "{player} 图腾miss！还有 {totems} 个图腾没用上（之前爆了 {pops} 个）"));
   public final BooleanSetting friends = this.add(new BooleanSetting("Friends", false));
   private final TotemMiss.Ledger ledger = new TotemMiss.Ledger();
   private final Map<Integer, Long> unavoidable = new HashMap<>();
   private Object level;

   public TotemMiss() {
      super("TotemMiss", Module.Category.Misc);
      this.setChinese("图腾Miss检测");
      INSTANCE = this;
   }

   static String format(String text, String text2, int totemCount, int popCount) {
      return text.replace("{player}", text2).replace("{totems}", Integer.toString(totemCount)).replace("{pops}", Integer.toString(popCount));
   }

   private static long now() {
      return System.nanoTime() / 1000000L;
   }

   @Override
   public void onDisable() {
      this.ledger.clear();
      this.unavoidable.clear();
   }

   @EventListener
   public void onDeath(DeathEvent event) {
      Player targetPlayer = event.getPlayer();
      if (!Module.nullCheck() && targetPlayer != null && targetPlayer != mc.player && !targetPlayer.getUUID().equals(mc.player.getUUID())) {
         if (this.friends.getValue() || FlowerClient.FRIEND == null || !FlowerClient.FRIEND.isFriend(targetPlayer)) {
            Long long2 = this.unavoidable.get(targetPlayer.getId());
            if (long2 == null || now() - long2 >= 1500L) {
               String text = targetPlayer.getGameProfile().name();
               this.ledger.died(text, FlowerClient.POP == null ? 0 : FlowerClient.POP.getPop(targetPlayer), targetPlayer.getX(), targetPlayer.getEyeY() - 0.3, targetPlayer.getZ(), now());
            }
         }
      }
   }

   @EventListener
   public void onPacket(PacketEvent.MainReceive mainReceive) {
      Packet packet = mainReceive.getPacket();
      if (packet instanceof ClientboundAddEntityPacket clientboundAddEntityPacket) {
         if (clientboundAddEntityPacket.getType() == EntityType.ITEM) {
            this.ledger.itemSpawned(clientboundAddEntityPacket.getId(), clientboundAddEntityPacket.getX(), clientboundAddEntityPacket.getY(), clientboundAddEntityPacket.getZ(), now());
         }
      } else if (packet instanceof ClientboundSetEntityDataPacket clientboundSetEntityDataPacket) {
         for (DataValue dataValue : clientboundSetEntityDataPacket.packedItems()) {
            if (dataValue.value() instanceof ItemStack stack) {
               this.ledger.itemContents(clientboundSetEntityDataPacket.id(), stack.is(Items.TOTEM_OF_UNDYING), stack.getCount());
            }
         }
      } else if (packet instanceof ClientboundDamageEventPacket clientboundDamageEventPacket && clientboundDamageEventPacket.sourceType().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
         this.unavoidable.put(clientboundDamageEventPacket.entityId(), now());
      }
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost()) {
         if (!Module.nullCheck() && this.level == mc.level) {
            long now2 = now();
            this.unavoidable.values().removeIf(damageTime -> now2 - damageTime > 3000L);

            for (TotemMiss.Ledger.Death death : this.ledger.poll(now2)) {
               this.sendMessage("§c" + format(this.message.getValue(), "§f" + death.name + "§c", death.totems, death.pops));
            }
         } else {
            this.onDisable();
            this.level = mc.level;
         }
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "TotemMiss";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return null;
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      return null;
   }

   static final class Ledger {
      static final long BEFORE = 400L;
      static final long AFTER = 1500L;
      static final long COLLECT = 350L;
      private final Map<Integer, TotemMiss.Ledger.Drop> drops = new HashMap<>();
      private final List<TotemMiss.Ledger.Totem> totems = new ArrayList<>();
      private final List<TotemMiss.Ledger.Death> deaths = new ArrayList<>();

      void clear() {
         this.drops.clear();
         this.totems.clear();
         this.deaths.clear();
      }

      void itemSpawned(int entityId, double x, double y, double z, long at) {
         this.drops.put(entityId, new TotemMiss.Ledger.Drop(x, y, z, at));
      }

      void itemContents(int entityId, boolean isTotem, int count) {
         TotemMiss.Ledger.Drop drop = this.drops.remove(entityId);
         if (drop != null && isTotem) {
            this.totems.add(new TotemMiss.Ledger.Totem(drop, count));
         }
      }

      void died(String text, int pops, double x, double y, double z, long at) {
         this.deaths.add(new TotemMiss.Ledger.Death(text, pops, x, y, z, at));
      }

      List<TotemMiss.Ledger.Death> poll(long nowMs) {
         this.drops.values().removeIf(drop2 -> nowMs - drop2.at() > 2000L);
         Iterator iterator2 = this.totems.iterator();

         while (iterator2.hasNext()) {
            TotemMiss.Ledger.Totem totem = (TotemMiss.Ledger.Totem)iterator2.next();
            TotemMiss.Ledger.Death death = null;
            double bestDistanceSq = Double.MAX_VALUE;

            for (TotemMiss.Ledger.Death death2 : this.deaths) {
               double dx = totem.drop().x() - death2.x;
               double dy = totem.drop().y() - death2.y;
               double dz = totem.drop().z() - death2.z;
               long deltaTime = totem.drop().at() - death2.at;
               double distanceSq = dx * dx + dz * dz;
               if (deltaTime >= -400L && deltaTime <= 1500L && distanceSq <= 6.25 && Math.abs(dy) <= 3.5 && distanceSq < bestDistanceSq) {
                  death = death2;
                  bestDistanceSq = distanceSq;
               }
            }

            if (death != null) {
               death.totems = death.totems + totem.count();
               if (death.firstTotem == 0L) {
                  death.firstTotem = nowMs;
               }

               iterator2.remove();
            } else if (nowMs - totem.drop().at() > 600L) {
               iterator2.remove();
            }
         }

         ArrayList list = new ArrayList();
         this.deaths.removeIf(candidateDeath -> {
            if (candidateDeath.totems > 0 && nowMs - candidateDeath.firstTotem >= 350L) {
               list.add(candidateDeath);
               return true;
            } else {
               return candidateDeath.totems == 0 && nowMs - candidateDeath.at > 1700L;
            }
         });
         return list;
      }

      static final class Death {
         final String name;
         final int pops;
         final double x;
         final double y;
         final double z;
         final long at;
         int totems;
         long firstTotem;

         Death(String text, int popCount, double min, double max, double posZ, long timestamp) {
            this.name = text;
            this.pops = popCount;
            this.x = min;
            this.y = max;
            this.z = posZ;
            this.at = timestamp;
         }
      }

      record Drop(double x, double y, double z, long at) {
      }

      record Totem(TotemMiss.Ledger.Drop drop, int count) {
      }
   }
}

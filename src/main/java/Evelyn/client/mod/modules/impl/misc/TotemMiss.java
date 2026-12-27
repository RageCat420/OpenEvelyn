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

   static String format(String text, String text2, int var2, int var3) {
      return text.replace("{player}", text2).replace("{totems}", Integer.toString(var2)).replace("{pops}", Integer.toString(var3));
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
            long var2 = now();
            this.unavoidable.values().removeIf(var2x -> var2 - var2x > 3000L);

            for (TotemMiss.Ledger.Death death : this.ledger.poll(var2)) {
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

      void itemSpawned(int var1, double var2, double var4, double var6, long var8) {
         this.drops.put(var1, new TotemMiss.Ledger.Drop(var2, var4, var6, var8));
      }

      void itemContents(int var1, boolean var2, int var3) {
         TotemMiss.Ledger.Drop drop = this.drops.remove(var1);
         if (drop != null && var2) {
            this.totems.add(new TotemMiss.Ledger.Totem(drop, var3));
         }
      }

      void died(String text, int var2, double var3, double var5, double var7, long var9) {
         this.deaths.add(new TotemMiss.Ledger.Death(text, var2, var3, var5, var7, var9));
      }

      List<TotemMiss.Ledger.Death> poll(long var1) {
         this.drops.values().removeIf(drop2 -> var1 - drop2.at() > 2000L);
         Iterator iterator2 = this.totems.iterator();

         while (iterator2.hasNext()) {
            TotemMiss.Ledger.Totem totem = (TotemMiss.Ledger.Totem)iterator2.next();
            TotemMiss.Ledger.Death death = null;
            double var6 = Double.MAX_VALUE;

            for (TotemMiss.Ledger.Death death2 : this.deaths) {
               double var10 = totem.drop().x() - death2.x;
               double var12 = totem.drop().y() - death2.y;
               double var14 = totem.drop().z() - death2.z;
               long var16 = totem.drop().at() - death2.at;
               double var18 = var10 * var10 + var14 * var14;
               if (var16 >= -400L && var16 <= 1500L && var18 <= 6.25 && Math.abs(var12) <= 3.5 && var18 < var6) {
                  death = death2;
                  var6 = var18;
               }
            }

            if (death != null) {
               death.totems = death.totems + totem.count();
               if (death.firstTotem == 0L) {
                  death.firstTotem = var1;
               }

               iterator2.remove();
            } else if (var1 - totem.drop().at() > 600L) {
               iterator2.remove();
            }
         }

         ArrayList list = new ArrayList();
         this.deaths.removeIf(var3x -> {
            if (var3x.totems > 0 && var1 - var3x.firstTotem >= 350L) {
               list.add(var3x);
               return true;
            } else {
               return var3x.totems == 0 && var1 - var3x.at > 1700L;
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

         Death(String text, int var2, double var3, double var5, double var7, long var9) {
            this.name = text;
            this.pops = var2;
            this.x = var3;
            this.y = var5;
            this.z = var7;
            this.at = var9;
         }
      }

      record Drop(double x, double y, double z, long at) {
      }

      record Totem(TotemMiss.Ledger.Drop drop, int count) {
      }
   }
}

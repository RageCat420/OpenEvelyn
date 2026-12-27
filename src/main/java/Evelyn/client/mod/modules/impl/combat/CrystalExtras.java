package Evelyn.client.mod.modules.impl.combat;

import Evelyn.client.mod.modules.impl.combat.crystal.AutoCrystalDamage;
import Evelyn.client.mod.modules.impl.player.SpeedMine;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CrystalExtras {
   public static BooleanSetting mineAware;
   public static SliderSetting mineProgress;
   public static BooleanSetting terrain;
   public static BooleanSetting inhibit;
   public static SliderSetting minAge;
   private static final Map<Integer, Long> attacked = new ConcurrentHashMap<>();

   private CrystalExtras() {
   }

   public static void install(CrystalBot crystalBot) {
      mineAware = crystalBot.add(new BooleanSetting("MineAware", true, new CrystalExtras.Visible(crystalBot.page, CrystalBot.Page.MAIN, null)));
      mineProgress = crystalBot.add(new SliderSetting("MineProgress", 0.9, 0.5, 1.0, 0.01, new CrystalExtras.Visible(crystalBot.page, CrystalBot.Page.MAIN, mineAware)));
      terrain = crystalBot.add(new BooleanSetting("Terrain", false, new CrystalExtras.Visible(crystalBot.page, CrystalBot.Page.MAIN, null)));
      inhibit = crystalBot.add(new BooleanSetting("Inhibit", true, new CrystalExtras.Visible(crystalBot.page, CrystalBot.Page.BREAK, null)));
      minAge = crystalBot.add(new SliderSetting("MinAge", 0, 0, 10, new CrystalExtras.Visible(crystalBot.page, CrystalBot.Page.BREAK, null)));
   }

   private static boolean on(BooleanSetting booleanSetting) {
      return booleanSetting != null && booleanSetting.getValue();
   }

   public static BlockPos minedBlock() {
      if (on(mineAware) && SpeedMine.INSTANCE != null && !SpeedMine.INSTANCE.isOff()) {
         BlockPos pos = SpeedMine.getBreakPos();
         Minecraft client = Minecraft.getInstance();
         if (pos != null && client.level != null && !client.level.getBlockState(pos).isAir() && !SpeedMine.unbreakable(pos)) {
            return SpeedMine.progress >= mineProgress.getValue() ? pos : null;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static float breakDamage(Level level, LivingEntity target, AABB box, Vec3 vec, BlockPos pos, boolean ignoreTerrain) {
      return !on(terrain)
         ? AutoCrystalDamage.calculate(level, target, box, vec, pos, ignoreTerrain)
         : AutoCrystalDamage.calculate(level, target, box, vec, pos, ignoreTerrain, true, Set.of(), true);
   }

   public static float placeDamage(Level level, LivingEntity target, AABB box, Vec3 vec, BlockPos pos, boolean ignoreTerrain) {
      BlockPos pos2 = minedBlock();
      boolean useTerrain = on(terrain);
      return pos2 == null && !useTerrain
         ? AutoCrystalDamage.calculate(level, target, box, vec, pos, ignoreTerrain)
         : AutoCrystalDamage.calculate(level, target, box, vec, pos, ignoreTerrain, true, pos2 == null ? Set.of() : Set.of(pos2), useTerrain);
   }

   private static long window() {
      Minecraft client = Minecraft.getInstance();
      int latency = 0;
      if (client.getConnection() != null && client.player != null) {
         PlayerInfo info = client.getConnection().getPlayerInfo(client.player.getUUID());
         if (info != null) {
            latency = info.getLatency();
         }
      }

      return Math.max(60L, Math.min(400L, latency + 50L));
   }

   public static boolean holdAttack(int entityId, Vec3 vec) {
      Minecraft client = Minecraft.getInstance();
      if (client.level != null && client.player != null) {
         long now = System.currentTimeMillis();
         int minAge2 = minAge == null ? 0 : minAge.getValueInt();
         if (minAge2 > 0) {
            Entity entity = client.level.getEntity(entityId);
            if (entity == null || entity.tickCount < minAge2) {
               return true;
            }
         }

         if (on(inhibit)) {
            Long long2 = attacked.get(entityId);
            if (long2 != null && now - long2 < window()) {
               return true;
            }
         }

         if (vec != null && waitsForMine(vec)) {
            return true;
         }

         if (attacked.size() > 256) {
            Iterator iterator2 = attacked.values().iterator();

            while (iterator2.hasNext()) {
               if (now - (Long)iterator2.next() > 2000L) {
                  iterator2.remove();
               }
            }
         }

         attacked.put(entityId, now);
         return false;
      } else {
         return false;
      }
   }

   private static boolean waitsForMine(Vec3 vec) {
      BlockPos pos = minedBlock();
      CrystalBot crystalBot = CrystalBot.INSTANCE;
      Minecraft client = Minecraft.getInstance();
      if (pos != null && crystalBot != null && client.level != null) {
         BlockPos pos2 = BlockPos.containing(vec);
         if (Math.abs(pos2.getX() - pos.getX()) + Math.abs(pos2.getY() - pos.getY()) + Math.abs(pos2.getZ() - pos.getZ()) > 1) {
            return false;
         }

         Player targetPlayer = crystalBot.target;
         if (targetPlayer != null && targetPlayer.isAlive()) {
            double minDamage2 = crystalBot.minDamage.getValue();
            float breakDamage2 = breakDamage(client.level, targetPlayer, targetPlayer.getBoundingBox(), vec, null, false);
            if (breakDamage2 >= minDamage2) {
               return false;
            }

            float damage = AutoCrystalDamage.calculate(client.level, targetPlayer, targetPlayer.getBoundingBox(), vec, null, false, true, Set.of(pos), on(terrain));
            return damage >= minDamage2;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static final class Visible implements BooleanSupplier {
      private final EnumSetting<?> page;
      private final Enum<?> value;
      private final BooleanSetting parent;

      public Visible(EnumSetting<?> enumSetting, Enum<?> enum2, BooleanSetting booleanSetting) {
         this.page = enumSetting;
         this.value = enum2;
         this.parent = booleanSetting;
      }

      @Override
      public boolean getAsBoolean() {
         return this.page.getValue() == this.value && (this.parent == null || this.parent.getValue());
      }
   }
}

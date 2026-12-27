package Evelyn.client.mod.modules.impl.combat;

import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.combat.CombatUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.combat.crystal.AutoCrystalDamage;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class GuardReact implements Runnable {
   public static final float SAFETY = 1.0F;
   private final Module owner;

   public GuardReact(Module module) {
      this.owner = module;
   }

   @Override
   public void run() {
      if (this.owner instanceof Surround surround) {
         surround.instantReact();
      } else if (this.owner instanceof SelfTrap selfTrap) {
         selfTrap.instantReact();
      }
   }

   public static boolean touches(Packet<?> packet, Player targetPlayer) {
      if (targetPlayer == null) {
         return false;
      } else {
         BlockPos pos = BlockPos.containing(targetPlayer.getX(), targetPlayer.getY(), targetPlayer.getZ());
         if (packet instanceof ClientboundBlockUpdatePacket clientboundBlockUpdatePacket) {
            return clientboundBlockUpdatePacket.getBlockState().canBeReplaced() && near(pos, clientboundBlockUpdatePacket.getPos());
         } else if (packet instanceof ClientboundSectionBlocksUpdatePacket clientboundSectionBlocksUpdatePacket) {
            GuardReact.Scan scan = new GuardReact.Scan(pos);
            clientboundSectionBlocksUpdatePacket.runUpdates(scan);
            return scan.hit;
         } else {
            return !(packet instanceof ClientboundAddEntityPacket clientboundAddEntityPacket)
               ? false
               : clientboundAddEntityPacket.getType() == EntityType.END_CRYSTAL && near(pos, BlockPos.containing(clientboundAddEntityPacket.getX(), clientboundAddEntityPacket.getY(), clientboundAddEntityPacket.getZ()));
         }
      }
   }

   static boolean near(BlockPos pos, BlockPos pos2) {
      int y = pos2.getY() - pos.getY();
      return Math.abs(pos2.getX() - pos.getX()) <= 3 && Math.abs(pos2.getZ() - pos.getZ()) <= 3 && y >= -1 && y <= 3;
   }

   public static boolean unsafeCrystal(BlockPos pos) {
      Minecraft client = Wrapper.mc;
      if (client.player != null && client.level != null && !client.player.getAbilities().invulnerable) {
         float absorptionAmount = client.player.getHealth() + client.player.getAbsorptionAmount();

         for (EndCrystal crystal : client.level.getEntitiesOfClass(EndCrystal.class, new AABB(pos))) {
            if (crystal.isAlive()) {
               float damage = AutoCrystalDamage.calculate(client.level, client.player, client.player.getBoundingBox(), crystal.position(), null, false);
               if (damage + 1.0F >= absorptionAmount) {
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static void breakCrystals(BlockPos pos, boolean rotate, boolean usingPause) {
      Minecraft client = Wrapper.mc;
      if (client.player != null && client.level != null) {
         for (EndCrystal crystal : client.level.getEntitiesOfClass(EndCrystal.class, new AABB(pos))) {
            if (crystal.isAlive()) {
               CombatUtil.attackWithDelay(crystal, rotate, usingPause);
            }
         }
      }
   }

   static final class Scan implements BiConsumer<BlockPos, BlockState> {
      private final BlockPos feet;
      boolean hit;

      Scan(BlockPos pos) {
         this.feet = pos;
      }

      public void accept(BlockPos pos, BlockState state2) {
         if (!this.hit && state2.canBeReplaced() && GuardReact.near(this.feet, pos)) {
            this.hit = true;
         }
      }
   }

   public static final class Visible implements BooleanSupplier {
      private final EnumSetting<?> page;
      private final Enum<?> value;

      public Visible(EnumSetting<?> enumSetting, Enum<?> enum2) {
         this.page = enumSetting;
         this.value = enum2;
      }

      @Override
      public boolean getAsBoolean() {
         return this.page.getValue() == this.value;
      }
   }
}

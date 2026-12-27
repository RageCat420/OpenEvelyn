package Evelyn.client.mod.modules.impl.combat.crystal;

import Evelyn.client.mod.modules.impl.combat.CrystalBot;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class CrystalCalcManager {
   private final CrystalBot module;
   private final List<CrystalData<?>> results = new CopyOnWriteArrayList<>();
   private boolean isCalculating = false;

   public CrystalCalcManager(CrystalBot crystalBot) {
      this.module = crystalBot;
   }

   public void runCalc() {
      if (!this.isCalculating) {
         this.isCalculating = true;
         ArrayList<Player> list = new ArrayList<>();
         Minecraft client = Minecraft.getInstance();
         if (client.level != null && client.player != null) {
            for (Player targetPlayer : client.level.players()) {
               if (targetPlayer != client.player
                  && targetPlayer.isAlive()
                  && client.player.distanceToSqr(targetPlayer) <= this.module.targetRange.getValue() * this.module.targetRange.getValue()) {
                  list.add(targetPlayer);
               }
            }

            if (list.isEmpty()) {
               this.results.clear();
               this.isCalculating = false;
            } else {
               CompletableFuture.runAsync(
                  () -> {
                     ArrayList list2 = new ArrayList();

                     for (Entity entity : client.level
                        .getEntitiesOfClass(EndCrystal.class, client.player.getBoundingBox().inflate(this.module.breakRange.getValue()), Entity::isAlive)) {
                        if (!this.module.optimizer.isDead(entity.getId())) {
                           float var6 = AutoCrystalDamage.calculate(client.level, client.player, client.player.getBoundingBox(), entity.position(), null, false);
                           if (!(var6 > this.module.maxSelfDamage.getValue())) {
                              for (Player targetPlayer2 : list) {
                                 float var9 = AutoCrystalDamage.calculate(client.level, targetPlayer2, targetPlayer2.getBoundingBox(), entity.position(), null, false);
                                 if (var9 >= this.module.minDamage.getValue()) {
                                    list2.add(new CrystalData<>(entity, entity.position(), targetPlayer2, var9, var6));
                                 }
                              }
                           }
                        }
                     }

                     BlockPos pos2 = client.player.blockPosition();
                     int var16 = (int)Math.ceil(this.module.placeRange.getValue());

                     for (int index2 = -var16; index2 <= var16; index2++) {
                        for (int index = -var16; index <= var16; index++) {
                           for (int index3 = -var16; index3 <= var16; index3++) {
                              BlockPos pos = pos2.offset(index2, index, index3);
                              if (!(
                                    client.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos))
                                       > this.module.placeRange.getValue() * this.module.placeRange.getValue()
                                 )
                                 && this.module.canUseOnBlock(pos)) {
                                 Vec3 vec = new Vec3(
                                    pos.getX() + 0.5,
                                    pos.getY() + 1.0,
                                    pos.getZ() + 0.5
                                 );
                                 float var11 = AutoCrystalDamage.calculate(client.level, client.player, client.player.getBoundingBox(), vec, null, false);
                                 if (!(var11 > this.module.maxSelfDamage.getValue())) {
                                    for (Player targetPlayer3 : list) {
                                       float var14 = AutoCrystalDamage.calculate(client.level, targetPlayer3, targetPlayer3.getBoundingBox(), vec, null, false);
                                       if (var14 >= this.module.minDamage.getValue()) {
                                          list2.add(new CrystalData<>(pos, vec, targetPlayer3, var14, var11));
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }

                     this.results.clear();
                     this.results.addAll(list2);
                     this.isCalculating = false;
                  }
               );
            }
         } else {
            this.isCalculating = false;
         }
      }
   }

   public List<CrystalData<Entity>> getEntityResults() {
      ArrayList<CrystalData<Entity>> list = new ArrayList<>();

      for (CrystalData crystalData : this.results) {
         if (crystalData.getValue() instanceof Entity) {
            list.add(crystalData);
         }
      }

      return list;
   }

   public List<CrystalData<BlockPos>> getBaseResults() {
      ArrayList<CrystalData<BlockPos>> list = new ArrayList<>();

      for (CrystalData crystalData : this.results) {
         if (crystalData.getValue() instanceof BlockPos) {
            list.add(crystalData);
         }
      }

      return list;
   }

   public List<CrystalData<BlockPos>> getBasePlacements() {
      ArrayList<CrystalData<BlockPos>> list = new ArrayList<>();

      for (CrystalData crystalData : this.getBaseResults()) {
         if (this.module.canUseOnBlock((BlockPos)crystalData.getValue())) {
            list.add(crystalData);
         }
      }

      return list;
   }
}

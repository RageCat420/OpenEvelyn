package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.events.impl.UpdateRotateEvent;
import Evelyn.client.api.utils.combat.CombatUtil;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.core.impl.RotationManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class PearlBlocker extends Module {
   public static PearlBlocker INSTANCE;
   private final SliderSetting range = this.add(
      new SliderSetting(
         "Range",
         5.0,
         1.0,
         6.0,
         0.1
      )
   );
   private final SliderSetting enemyRange = this.add(
      new SliderSetting(
         "EnemyRange",
         30.0,
         0.0,
         60.0,
         1.0
      )
   );
   private final BooleanSetting predict = this.add(new BooleanSetting("Predict", true));
   private final SliderSetting predictTick = this.add(
      new SliderSetting(
         "PredictTick",
         5.0,
         0.0,
         20.0,
         1.0,
         () -> this.predict.getValue()
      )
   );
   private final SliderSetting maxBlocks = this.add(new SliderSetting("MaxBlocks", 2, 1, 4));
   private final double pingScale = 1.0;
   private final float maxRotationStep = 180.0F;
   private final int defaultIdealTick = 0;
   private final Timer timer = new Timer();
   private boolean blockingActive = false;
   private Vec3 vec = null;
   private float yaw = 0.0F;
   private float pitch = 0.0F;

   public PearlBlocker() {
      super("PearlBlocker", Module.Category.Combat);
      this.setChinese("珍珠拦截");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      this.timer.reset();
      this.blockingActive = false;
      if (mc.player != null) {
         this.yaw = mc.player.getYRot();
         this.pitch = mc.player.getXRot();
      }
   }

   @Override
   public void onDisable() {
      this.blockingActive = false;
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (mc.level != null && mc.player != null) {
         if (mc.player.isUsingItem()) {
            this.blockingActive = false;
         } else if (this.timer.passedMs(0.0)) {
            if (!this.isEnemyInRange()) {
               this.blockingActive = false;
            } else {
               int obsidianSlot = InventoryUtil.findBlockInventorySlot(Blocks.OBSIDIAN);
               if (obsidianSlot == -1) {
                  this.blockingActive = false;
               } else {
                  ThrownEnderpearl targetPearl = this.findNearestPearl();
                  if (targetPearl == null) {
                     this.blockingActive = false;
                  } else {
                     List<Vec3> points = this.predictPearlPath(targetPearl);
                     if (!points.isEmpty()) {
                        double maxDistSq = Math.pow(this.range.getValue(), 2.0);
                        int idealTick = 0;
                        if (this.predict.getValue()) {
                           int ping = 0;
                           if (mc.getConnection() != null && mc.player != null) {
                              PlayerInfo entry = mc.getConnection().getPlayerInfo(mc.player.getUUID());
                              if (entry != null) {
                                 ping = Math.max(0, entry.getLatency());
                              }
                           }

                           int pingTicks = (int)Math.round(ping * 1.0 / 50.0);
                           idealTick = pingTicks + this.predictTick.getValueInt();
                        }

                        int bestIndex = -1;

                        for (int i = 0; i < points.size(); i++) {
                           BlockPos p = BlockPos.containing((Position)points.get(i));
                           if (mc.player.getEyePosition().distanceToSqr(p.getCenter()) <= maxDistSq
                              && mc.level.getBlockState(p).canBeReplaced()
                              && (
                                 BlockUtil.getPlaceSide(p) != null
                                    || mc.level.getBlockState(p.below()).canBeReplaced() && BlockUtil.getPlaceSide(p.below()) != null
                              )) {
                              bestIndex = i;
                              if (i >= idealTick) {
                                 break;
                              }
                           }
                        }

                        if (bestIndex == -1) {
                           this.blockingActive = false;
                        } else {
                           List<BlockPos> placements = new ArrayList<>();
                           BlockPos targetPos = BlockPos.containing((Position)points.get(bestIndex));
                           if (BlockUtil.getPlaceSide(targetPos) != null) {
                              placements.add(targetPos);
                              if (placements.size() < this.maxBlocks.getValueInt() && mc.level.getBlockState(targetPos.above()).canBeReplaced()) {
                                 placements.add(targetPos.above());
                              }
                           } else {
                              BlockPos downPos = targetPos.below();
                              placements.add(downPos);
                              if (placements.size() < this.maxBlocks.getValueInt()) {
                                 placements.add(targetPos);
                              }
                           }

                           if (!placements.isEmpty()) {
                              for (BlockPos placePos : placements) {
                                 for (EndCrystal c : BlockUtil.getEndCrystals(new AABB(placePos))) {
                                    if (c != null && c.isAlive() && pathIntersectsCrystal(points, c)) {
                                       CombatUtil.attackCrystal(c, true, false);
                                       this.timer.reset();
                                       return;
                                    }
                                 }
                              }

                              this.vec = placements.get(0).getCenter();
                              this.blockingActive = true;
                              int oldSlot = mc.player.getInventory().getSelectedSlot();
                              boolean swapped = false;

                              for (BlockPos placePos : placements) {
                                 if (!swapped) {
                                    InventoryUtil.inventorySwap(obsidianSlot, oldSlot);
                                    swapped = true;
                                 }

                                 BlockUtil.placeBlock(placePos, false);
                              }

                              if (swapped) {
                                 InventoryUtil.inventorySwap(obsidianSlot, oldSlot);
                                 EntityUtil.syncInventory();
                                 this.timer.reset();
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

   @EventListener
   public void onRotate(UpdateRotateEvent event) {
      if (mc.player != null) {
         if (this.blockingActive && this.vec != null) {
            float[] targetRots = RotationManager.getRotation(this.vec);
            float yawDiff = Mth.wrapDegrees(targetRots[0] - this.yaw);
            this.yaw = this.yaw + Mth.clamp(yawDiff, -180.0F, 180.0F);
            float pitchDiff = targetRots[1] - this.pitch;
            this.pitch = this.pitch + Mth.clamp(pitchDiff, -180.0F, 180.0F);
            this.pitch = Mth.clamp(this.pitch, -90.0F, 90.0F);
            event.setYaw(this.yaw);
            event.setPitch(this.pitch);
         } else {
            this.yaw = mc.player.getYRot();
            this.pitch = mc.player.getXRot();
         }
      }
   }

   private boolean isEnemyInRange() {
      if (this.enemyRange.getValue() <= 0.0) {
         return true;
      }

      Iterator iterator2 = mc.level.players().iterator();

      while (true) {
         Player player;
         while (true) {
            if (!iterator2.hasNext()) {
               return false;
            }

            player = (Player)iterator2.next();
            if (player != mc.player && player.isAlive()) {
               try {
                  if (FlowerClient.FRIEND.isFriend(player)) {
                     continue;
                  }
               } catch (Exception error) {
               }
               break;
            }
         }

         if (mc.player.distanceTo(player) <= this.enemyRange.getValue()) {
            return true;
         }
      }
   }

   private ThrownEnderpearl findNearestPearl() {
      ThrownEnderpearl best = null;
      double bestDist = 1.7976931348623157e+308;

      for (Entity e : FlowerClient.THREAD.getEntities()) {
         if (e instanceof ThrownEnderpearl pearl) {
            Entity owner = pearl.getOwner();
            if (owner != mc.player && !(owner instanceof Player playerOwner && FlowerClient.FRIEND.isFriend(playerOwner))) {
               double d = mc.player.position().distanceTo(pearl.position());
               if (!(d > 30.0) && d < bestDist) {
                  bestDist = d;
                  best = pearl;
               }
            }
         }
      }

      return best;
   }

   private List<Vec3> predictPearlPath(ThrownEnderpearl entity) {
      List<Vec3> points = new ArrayList<>();
      double x = entity.getX();
      double y = entity.getY();
      double z = entity.getZ();
      double motionX = entity.getDeltaMovement().x;
      double motionY = entity.getDeltaMovement().y;
      double motionZ = entity.getDeltaMovement().z;
      points.add(new Vec3(x, y, z));

      for (int i = 0; i < 200; i++) {
         Vec3 lastPos = new Vec3(x, y, z);
         x += motionX;
         y += motionY;
         z += motionZ;
         if (mc.level.getBlockState(BlockPos.containing(x, y, z)).getBlock() == Blocks.WATER) {
            motionX *= 0.8;
            motionY *= 0.8;
            motionZ *= 0.8;
         } else {
            motionX *= 0.99;
            motionY *= 0.99;
            motionZ *= 0.99;
         }

         motionY -= 0.03;
         Vec3 pos = new Vec3(x, y, z);
         BlockHitResult bhr = mc.level.clip(new ClipContext(lastPos, pos, Block.OUTLINE, Fluid.NONE, entity));
         if (bhr != null && bhr.getType() == Type.BLOCK) {
            points.add(bhr.getLocation());
            return points;
         }

         if (y <= -65.0) {
            break;
         }

         points.add(pos);
      }

      return points;
   }

   private static boolean pathIntersectsCrystal(List<Vec3> points, EndCrystal crystal) {
      if (points.size() < 2) {
         return false;
      }

      AABB box = crystal.getBoundingBox().inflate(0.1);

      for (int i = 1; i < points.size(); i++) {
         Vec3 a = points.get(i - 1);
         Vec3 b = points.get(i);
         if (segmentIntersectsBox(a, b, box)) {
            return true;
         }
      }

      return false;
   }

   private static boolean segmentIntersectsBox(Vec3 start, Vec3 end, AABB box) {
      double[] t = new double[]{0.0, 1.0};
      if (!clipSlab(start.x, end.x - start.x, box.minX, box.maxX, t)) {
         return false;
      } else {
         return !clipSlab(start.y, end.y - start.y, box.minY, box.maxY, t) ? false : clipSlab(start.z, end.z - start.z, box.minZ, box.maxZ, t);
      }
   }

   private static boolean clipSlab(double s, double d, double min, double max, double[] t) {
      if (!(Math.abs(d) < 1e-09)) {
         double ood = 1.0 / d;
         double t1 = (min - s) * ood;
         double t2 = (max - s) * ood;
         if (t1 > t2) {
            double tmp = t1;
            t1 = t2;
            t2 = tmp;
         }

         t[0] = Math.max(t[0], t1);
         t[1] = Math.min(t[1], t2);
         return t[0] <= t[1];
      } else {
         return s >= min && s <= max;
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "PearlBlocker";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.range == setting) {
         return "range";
      } else if (this.enemyRange == setting) {
         return "enemyRange";
      } else if (this.predict == setting) {
         return "predict";
      } else if (this.predictTick == setting) {
         return "predictTick";
      } else {
         return this.maxBlocks == setting ? "maxBlocks" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.combat.CombatUtil;
import Evelyn.client.api.utils.math.DamageUtils;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.combat.piston.PistonLook;
import Evelyn.client.mod.modules.impl.combat.piston.PistonMotion;
import Evelyn.client.mod.modules.impl.combat.piston.PistonRush;
import Evelyn.client.mod.modules.impl.combat.piston.PistonSiteView;
import Evelyn.client.mod.modules.impl.combat.piston.PistonSites;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.visual.module.FlowerPortRuntime;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.PoweredBlock;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class PistonCrystalPlus extends Module implements PistonRush.Host {
   public static PistonCrystalPlus INSTANCE;
   public final SliderSetting targetRange = this.add(
      new SliderSetting(
            "TargetRange", 6.0, 0.0, 20.0
         )
         .setSuffix("m")
   );
   public final SliderSetting range = this.add(
      new SliderSetting("Range", 5.2, 0.0, 6.0)
         .setSuffix("m")
   );
   public final SliderSetting delay = this.add(
      new SliderSetting("Delay", 90.0, 0.0, 1000.0)
         .setSuffix("ms")
   );
   public final SliderSetting breakDelay = this.add(
      new SliderSetting("BreakDelay", 106.0, 0.0, 1000.0)
         .setSuffix("ms")
   );
   public final SliderSetting minDamage = this.add(
      new SliderSetting("MinDamage", 4.0, 0.0, 36.0)
         .setSuffix("dmg")
   );
   public final SliderSetting maxSelfDmg = this.add(
      new SliderSetting("MaxSelfDmg", 12.0, 0.0, 36.0)
         .setSuffix("dmg")
   );
   public final BooleanSetting usingPause = this.add(new BooleanSetting("UsingPause", true).setParent());
   public final BooleanSetting onlyMain = this.add(new BooleanSetting("OnlyMain", true, this.usingPause::isOpen));
   public final BooleanSetting noSuicide = this.add(new BooleanSetting("NoSuicide", true));
   public final BooleanSetting rotate = this.add(new BooleanSetting("Rotate", true));
   public final BooleanSetting inventory = this.add(new BooleanSetting("InventorySwap", true));
   public final BooleanSetting mine = this.add(new BooleanSetting("Mine", true));
   public final BooleanSetting yawDeceive = this.add(new BooleanSetting("YawDeceive", true));
   public final EnumSetting<PistonCrystalPlus.RedstoneMode> redStoneMode = this.add(new EnumSetting<>("RedstoneMode", PistonCrystalPlus.RedstoneMode.Block));
   public final BooleanSetting render = this.add(new BooleanSetting("Render", true));
   public final ColorSetting crystalColor = this.add(new ColorSetting("CrystalColor", new Color(255, 0, 0, 50), this.render::getValue).injectBoolean(true));
   public final ColorSetting pistonColor = this.add(new ColorSetting("PistonColor", new Color(255, 255, 255, 50), this.render::getValue).injectBoolean(true));
   public final ColorSetting redstoneColor = this.add(new ColorSetting("RedstoneColor", new Color(255, 100, 0, 50), this.render::getValue).injectBoolean(true));
   private long lastActionAt = 0L;
   private BlockPos pos2 = null;
   private BlockPos pos3 = null;
   private BlockPos pos4 = null;
   private BlockPos pos5 = null;
   private BlockPos pos6 = null;
   private BlockPos pos7 = null;
   private Direction direction4 = null;
   private final Timer timer = new Timer();
   private final Map<String, Timer> map = new HashMap<>();
   private Player target = null;
   private PistonSites.Layout site;
   private UUID owner;
   private BlockPos anchor;
   private Object levelOwner;
   private PistonSites.Step awaiting;
   private long since;
   private long lastSend;
   private long nextSearch;
   private int attempts;
   private Map<PistonSites.Layout, Long> rejected;
   private boolean mining;
   private Direction cleanupFace;
   private PistonMotion.Track tracked;
   private long armedAt;
   private boolean serverConfirmed;
   private boolean attacked;
   private PistonSites.Diagnosis diagnosis;
   private long noPlanSince;
   private long reportedAt;
   private long crystalSentAt;

   public PistonCrystalPlus() {
      super("PistonCrystalPlus", Module.Category.Combat);
      this.setChinese("活塞水晶+");
      INSTANCE = this;
      PistonRush.install(this);
   }

   @Override
   public void onEnable() {
      this.timer.setMs(99999999L);
      this.pos2 = null;
      this.pos3 = null;
      this.pos4 = null;
      this.pos5 = null;
      this.pos6 = null;
      this.pos7 = null;
      this.target = null;
      this.map.clear();
      this.resetSites();
   }

   @Override
   public void onDisable() {
      this.pos2 = null;
      this.pos3 = null;
      this.pos4 = null;
      this.pos5 = null;
      this.pos6 = null;
      this.pos7 = null;
      this.target = null;
      this.resetSites();
   }

   @Override
   public String getInfo() {
      if (this.target == null) {
         return null;
      }

      String text = this.target.getName().getString();
      return this.site == null && this.diagnosis != null ? this.diagnosis.info(text) : text;
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (nullCheck()) {
         if (this.levelOwner != null) {
            this.resetSites();
         }

         this.target = null;
      } else {
         if (PistonLook.expired(mc.player)) {
            this.releaseFacing();
         }

         if (this.shouldPause()) {
            this.releaseFacing();
         } else {
            long now = System.nanoTime() / 1000000L;
            int delayValue = Math.max(0, this.delay.getValueInt());
            if (this.site != null || now >= this.lastActionAt + delayValue && now >= this.nextSearch) {
               Player targetPlayer = CombatUtil.getClosestEnemy(this.targetRange.getValueFloat());
               if (targetPlayer == null) {
                  if (this.levelOwner != null) {
                     this.resetSites();
                  }

                  this.target = null;
               } else {
                  if (this.levelOwner != mc.level || !targetPlayer.getUUID().equals(this.owner)) {
                     this.resetSites();
                     this.owner = targetPlayer.getUUID();
                     this.levelOwner = mc.level;
                  }

                  this.anchor = targetPlayer.blockPosition();
                  this.target = targetPlayer;
                  PistonSiteView pistonSiteView = new PistonSiteView(this, targetPlayer);
                  if (this.diagnosis == null) {
                     this.diagnosis = new PistonSites.Diagnosis();
                  }

                  int latency2 = pistonSiteView.latency();
                  long latencyWindow = Math.max(180L, 2L * latency2 + 60L);
                  if (this.site != null && this.tracked != null) {
                     if ((this.tracked.bound() ? mc.level.getEntity(this.tracked.id()) : pistonSiteView.bindCrystal(this.tracked, this.site)) instanceof EndCrystal crystal2
                        && crystal2.isAlive()) {
                        boolean readyToAttack = PistonRush.sample(
                           this.tracked,
                           this.site,
                           crystal2.getUUID(),
                           crystal2.position(),
                           mc.level.getGameTime(),
                           pistonSiteView.finished(this.site),
                           pistonSiteView.pistonHere(this.site.piston(), this.site.push()) && pistonSiteView.extended(this.site.piston())
                        );
                        if (readyToAttack
                           && PistonRush.safeAt(pistonSiteView, crystal2.position())
                           && this.timer.passedMs(this.breakDelay.getValueInt())
                           && (!this.attacked || now - this.lastActionAt >= Math.max(1, this.breakDelay.getValueInt()))) {
                           PistonRush.attack(crystal2, false, false);
                           this.timer.reset();
                           this.lastActionAt = now;
                           this.attacked = true;
                           if (PistonRush.fired()) {
                              this.clearCompletedSite();
                              return;
                           }
                        }

                        if (pistonSiteView.pistonHere(this.site.piston(), this.site.push()) && pistonSiteView.powerHere(this.site.power(), this.site.piston())) {
                           this.serverConfirmed = true;
                        }

                        long armedElapsed = now - this.armedAt;
                        long armTimeout = Math.max(Math.max(1800L, 6L * delayValue), 4L * latency2 + 800L);
                        if (!this.serverConfirmed && !pistonSiteView.extended(this.site.piston())) {
                           if (armedElapsed < Math.max(Math.max(400L, 2L * delayValue), 2L * latency2 + 150L)) {
                              return;
                           }

                           if (armedElapsed < armTimeout) {
                              this.tracked = null;
                           }
                        } else if (armedElapsed < armTimeout) {
                           return;
                        }
                     } else {
                        if (!this.attacked && now - this.armedAt < Math.max(300L, 2L * latency2 + 100L)) {
                           return;
                        }

                        if (this.attacked) {
                           this.clearCompletedSite();
                        }
                     }

                     if (this.tracked != null) {
                        this.rejectSite(now);
                        return;
                     }
                  }

                  if (this.site != null || now >= this.lastActionAt + delayValue && now >= this.nextSearch) {
                     if (this.pos5 != null
                        && this.mine.getValue()
                        && this.cleanupFace != null
                        && pistonSiteView.pistonHere(this.pos5, this.cleanupFace.getOpposite())
                        && pistonSiteView.extended(this.pos5)
                        && pistonSiteView.inRange(this.pos5)
                        && pistonSiteView.ownHead(this.pos5.relative(this.cleanupFace.getOpposite()), this.cleanupFace.getOpposite())
                        && this.pos7 != null
                        && !pistonSiteView.crystalHere(this.pos7)
                        && !this.mining) {
                        Direction direction = BlockUtil.getClickSide(this.pos5);
                        if (direction != null) {
                           mc.gameMode.startDestroyBlock(this.pos5, direction);
                           this.mining = true;
                           this.lastActionAt = now;
                        }
                     }

                     if (this.pos5 != null
                        && this.mining
                        && this.cleanupFace != null
                        && (!pistonSiteView.pistonHere(this.pos5, this.cleanupFace.getOpposite()) || !pistonSiteView.extended(this.pos5))) {
                        this.pos5 = null;
                        this.pos7 = null;
                        this.mining = false;
                     }

                     int redstoneSlot = this.findRedstoneSlot();
                     int inventoryValue2 = this.inventory.getValue() ? InventoryUtil.findItemInventorySlot(Items.END_CRYSTAL) : InventoryUtil.findItem(Items.END_CRYSTAL);
                     int inventoryValue = this.inventory.getValue()
                        ? InventoryUtil.findClassInventorySlot(PistonBaseBlock.class)
                        : InventoryUtil.findClass(PistonBaseBlock.class);
                     PistonSites.Stock stock = new PistonSites.Stock(inventoryValue >= 0, inventoryValue2 >= 0, redstoneSlot >= 0);
                     if (this.rejected == null) {
                        this.rejected = new HashMap<>();
                     }

                     if (!this.rejected.isEmpty()) {
                        Iterator iterator2 = this.rejected.values().iterator();

                        while (iterator2.hasNext()) {
                           if ((Long)iterator2.next() <= now) {
                              iterator2.remove();
                           }
                        }
                     }

                     boolean lowDelay = delayValue < 50;
                     boolean crystalPending = this.pos2 != null && this.crystalSentAt != 0L && now - this.crystalSentAt < latencyWindow && !pistonSiteView.crystalHere(this.pos2);
                     PistonSites.View view = lowDelay && crystalPending ? PistonSites.assumeCrystal(pistonSiteView, this.pos2) : pistonSiteView;
                     PistonSites.Step step = this.site == null ? PistonSites.Step.INVALID : PistonSites.next(this.site, view, stock);
                     if (step == PistonSites.Step.INVALID && this.site != null) {
                        if (this.awaiting != null && now - this.lastSend < latencyWindow) {
                           return;
                        }

                        this.rejectSite(now);
                        step = PistonSites.Step.INVALID;
                     }

                     if (this.site == null) {
                        if (!stock.piston() && !stock.crystal() && !stock.power()) {
                           this.nextSearch = now + 100L;
                           return;
                        }

                        this.diagnosis.reset();
                        PistonSites.Layout layout = PistonSites.choose(pistonSiteView.anchors(), pistonSiteView, stock, this.rejected.keySet(), this.diagnosis);
                        if (layout == null) {
                           this.nextSearch = now + Math.max(80, delayValue);
                           if (this.noPlanSince == 0L) {
                              this.noPlanSince = now;
                           }

                           if (now - this.noPlanSince >= 1500L && now - this.reportedAt >= 20000L) {
                              this.sendMessage(this.diagnosis.report());
                              this.reportedAt = now;
                           }

                           return;
                        }

                        this.noPlanSince = 0L;
                        this.site = layout;
                        this.pos2 = layout.crystal();
                        this.pos3 = layout.piston();
                        this.pos4 = layout.power();
                        this.direction4 = layout.outward();
                        step = PistonSites.next(this.site, pistonSiteView, stock);
                     }

                     if (step == PistonSites.Step.ARRIVED) {
                        this.rejectSite(now);
                     } else if (step != PistonSites.Step.INVALID) {
                        if (step != PistonSites.Step.CRYSTAL || !crystalPending) {
                           if (step == PistonSites.Step.PISTON
                              && this.rotate.getValue()
                              && inventoryValue2 >= 0
                              && !crystalPending
                              && !PistonLook.ready(mc.player, this.direction4)
                              && PistonSites.canStart(this.site, view, stock, PistonSites.Step.CRYSTAL)) {
                              PistonLook.begin(mc.player, this.direction4);
                              step = PistonSites.Step.CRYSTAL;
                           }

                           if (step == PistonSites.Step.WAIT || this.lastActionAt == 0L || delayValue <= 100 && this.awaiting != step || now - this.lastActionAt >= delayValue) {
                              if (this.awaiting != step) {
                                 this.awaiting = step;
                                 this.since = now;
                                 this.lastSend = 0L;
                                 this.attempts = 0;
                              }

                              long stepTimeout = Math.max(Math.max(1000L, 4L * delayValue), 3L * latency2 + 400L);
                              long resendInterval = Math.max(latencyWindow, delayValue);
                              if ((now - this.since <= stepTimeout || step != PistonSites.Step.WAIT && this.attempts < 2 && this.attempts != 0)
                                 && (this.attempts < 3 || now - this.lastSend < resendInterval)) {
                                 if (step != PistonSites.Step.WAIT && (this.attempts <= 0 || now - this.lastSend >= resendInterval)) {
                                    boolean crystalAssumed = crystalPending;
                                    int retryCount = 0;

                                    while (true) {
                                       boolean stepConfirmed = step == PistonSites.Step.POWER && pistonSiteView.pistonHere(this.pos3, this.site.push())
                                          || step == PistonSites.Step.PISTON && (pistonSiteView.powerHere(this.pos4, this.pos3) || pistonSiteView.otherSignal(this.pos3));
                                       EndCrystal crystal3 = stepConfirmed ? pistonSiteView.centerCrystal(this.pos2) : null;
                                       if (!stepConfirmed || crystal3 != null || lowDelay && crystalAssumed) {
                                          if (step == PistonSites.Step.PISTON) {
                                             if (inventoryValue < 0) {
                                                return;
                                             }

                                             if (!this.placeFacingPiston(inventoryValue, this.pos3, this.direction4)) {
                                                return;
                                             }

                                             this.pos5 = this.pos3;
                                             this.pos7 = this.pos2;
                                             this.cleanupFace = this.direction4;
                                             this.mining = false;
                                          } else if (step == PistonSites.Step.CRYSTAL) {
                                             if (inventoryValue2 < 0) {
                                                return;
                                             }

                                             Direction direction3 = BlockUtil.getClickSide(this.pos2.below());
                                             if (direction3 == null || !this.useFace(inventoryValue2, this.pos2.below(), direction3)) {
                                                return;
                                             }

                                             crystalAssumed = true;
                                             this.crystalSentAt = now;
                                             PistonRush.crystalSent(this.site, this.target);
                                          } else {
                                             if (step != PistonSites.Step.POWER) {
                                                return;
                                             }

                                             if (redstoneSlot < 0) {
                                                return;
                                             }

                                             Direction direction2 = this.redStoneMode.getValue() == PistonCrystalPlus.RedstoneMode.Torch
                                                ? pistonSiteView.torchSupport(this.pos4, this.pos3)
                                                : BlockUtil.getPlaceSide(this.pos4);
                                             if (direction2 == null || !this.useFace(redstoneSlot, this.pos4.relative(direction2), direction2.getOpposite())) {
                                                return;
                                             }
                                          }

                                          if (stepConfirmed) {
                                             Vec3 vec2 = pistonSiteView.landingPoint(this.site);
                                             PistonMotion.Track track;
                                             if (crystal3 != null) {
                                                UUID uUID = crystal3.getUUID();
                                                Vec3 vec = crystal3.position();
                                                PistonRush.armed(vec2, this.site, this.target);
                                                track = new PistonMotion.Track(uUID, vec, vec2);
                                             } else {
                                                Vec3 vec3 = Vec3.atBottomCenterOf(this.pos2);
                                                PistonRush.armed(vec2, this.site, this.target);
                                                track = new PistonMotion.Track(null, vec3, vec2);
                                             }

                                             this.tracked = track;
                                             this.armedAt = now;
                                             this.serverConfirmed = false;
                                             this.attacked = false;
                                          }

                                          if (this.awaiting != step) {
                                             this.awaiting = step;
                                             this.since = now;
                                             this.attempts = 0;
                                          }

                                          this.lastActionAt = now;
                                          this.lastSend = now;
                                          this.attempts++;
                                          if (lowDelay && !stepConfirmed && retryCount < 2) {
                                             pistonSiteView = new PistonSiteView(this, targetPlayer);
                                             view = crystalAssumed ? PistonSites.assumeCrystal(pistonSiteView, this.pos2) : pistonSiteView;
                                             step = PistonSites.next(this.site, view, stock);
                                             if (step != PistonSites.Step.PISTON && step != PistonSites.Step.CRYSTAL && step != PistonSites.Step.POWER) {
                                                return;
                                             }

                                             if (step == PistonSites.Step.CRYSTAL && crystalAssumed) {
                                                return;
                                             }

                                             retryCount++;
                                             continue;
                                          }

                                          return;
                                       }

                                       this.rejectSite(now);
                                       return;
                                    }
                                 }
                              } else {
                                 if (this.attempts > 0) {
                                    this.diagnosis.unconfirmed();
                                 }

                                 this.rejectSite(now);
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

   private int findRedstoneSlot() {
      if (this.redStoneMode.getValue() == PistonCrystalPlus.RedstoneMode.Torch) {
         return this.inventory.getValue() ? InventoryUtil.findItemInventorySlot(Items.REDSTONE_TORCH) : InventoryUtil.findItem(Items.REDSTONE_TORCH);
      } else {
         return this.inventory.getValue() ? InventoryUtil.findItemInventorySlot(Items.REDSTONE_BLOCK) : InventoryUtil.findItem(Items.REDSTONE_BLOCK);
      }
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      if (this.render.getValue()) {
         if (this.pos2 != null) {
            Render3DUtil.drawBox(matrixStack, new AABB(this.pos2), this.crystalColor.getValue());
         }

         if (this.pos3 != null) {
            Render3DUtil.drawBox(matrixStack, new AABB(this.pos3), this.pistonColor.getValue());
         }

         if (this.pos4 != null) {
            Render3DUtil.drawBox(matrixStack, new AABB(this.pos4), this.redstoneColor.getValue());
         }
      }
   }

   private void searchLayoutForTarget(Player target) {
      BlockPos base = target.blockPosition();
      BlockPos tempCrystalPos = null;
      BlockPos tempPistonPos = null;
      BlockPos tempRedstonePos = null;
      Vec3 vec = new Vec3(
         base.above().getX() + 0.5,
         base.above().getY(),
         base.above().getZ() + 0.5
      );
      float damage1 = DamageUtils.calculateDamage(vec, target);
      float selfDmg1 = DamageUtils.calculateDamage(vec, mc.player);
      if (damage1 > this.minDamage.getValueFloat() && selfDmg1 <= this.maxSelfDmg.getValueFloat()) {
         for (Direction dir : Plane.HORIZONTAL) {
            BlockPos temp1;
            if ((this.yawDeceive.getValue() || dir == mc.player.getDirection())
               && BlockUtil.canPlaceCrystal(temp1 = base.relative(dir).above())
               && !(mc.player.getEyePosition().distanceTo(temp1.getCenter()) > this.range.getValueFloat())) {
               pistonSearch:
               for (Direction dir2 : Plane.HORIZONTAL) {
                  BlockPos temp2;
                  if (dir2 != dir.getOpposite()
                     && (
                        mc.level.isEmptyBlock((temp2 = temp1.relative(dir).relative(dir2)).relative(dir.getOpposite()))
                           || mc.level.getBlockState(temp2.relative(dir.getOpposite())).canBeReplaced()
                     )) {
                     if (!BlockUtil.canPlace(temp2) && !(BlockUtil.getBlock(temp2) instanceof PistonBaseBlock)) {
                        for (Direction help : Direction.values()) {
                           if (help != dir.getOpposite()
                              && BlockUtil.isStrictDirection(temp2.relative(help), help.getOpposite())
                              && BlockUtil.canPlace(temp2.relative(help))
                              && !(mc.player.getEyePosition().distanceTo(temp2.relative(help).getCenter()) > this.range.getValueFloat())) {
                              BlockPos helpPos = temp2.relative(help);
                              int old = mc.player.getInventory().getSelectedSlot();
                              this.switchToSlot(this.findRedstoneSlot());
                              BlockUtil.placeBlock(helpPos, this.rotate.getValue());
                              if (this.inventory.getValue()) {
                                 this.switchToSlot(this.findRedstoneSlot());
                              } else {
                                 this.switchToSlot(old);
                              }

                              return;
                           }
                        }
                     } else if (!(mc.player.getEyePosition().distanceTo(temp2.getCenter()) > this.range.getValueFloat())) {
                        tempPistonPos = temp1.relative(dir).relative(dir2);

                        for (Direction dir3 : Direction.values()) {
                           if (dir3 != dir.getOpposite()) {
                              BlockPos temp3 = temp2.relative(dir3);
                              if (BlockUtil.getBlock(temp3) instanceof PoweredBlock && this.redStoneMode.getValue() == PistonCrystalPlus.RedstoneMode.Block
                                 || BlockUtil.getBlock(temp3) instanceof RedstoneTorchBlock
                                    && this.redStoneMode.getValue() == PistonCrystalPlus.RedstoneMode.Torch) {
                                 tempRedstonePos = tempPistonPos.relative(dir3);
                                 break pistonSearch;
                              }

                              if (BlockUtil.canPlace(temp3) && !(mc.player.getEyePosition().distanceTo(temp3.getCenter()) > this.range.getValueFloat())) {
                                 tempRedstonePos = tempPistonPos.relative(dir3);
                                 break pistonSearch;
                              }
                           }
                        }
                        break;
                     }
                  }
               }

               if (tempPistonPos == null) {
                  tempCrystalPos = null;
                  tempRedstonePos = null;
               } else if (tempRedstonePos == null) {
                  tempCrystalPos = null;
                  tempPistonPos = null;
               } else {
                  if (temp1 != null) {
                     if (selfDmg1 > EntityUtil.getHealth(mc.player) && this.noSuicide.getValue()) {
                        return;
                     }

                     this.direction4 = dir;
                     this.pos2 = temp1;
                     this.pos3 = tempPistonPos;
                     this.pos4 = tempRedstonePos;
                     return;
                  }

                  tempPistonPos = null;
                  tempRedstonePos = null;
               }
            }
         }
      }

      Vec3 vec2 = new Vec3(
         base.above(2).getX() + 0.5,
         base.above(2).getY(),
         base.above(2).getZ() + 0.5
      );
      float damage2 = DamageUtils.calculateDamage(vec2, target);
      float selfDmg2 = DamageUtils.calculateDamage(vec2, mc.player);
      if ((!(selfDmg2 > EntityUtil.getHealth(mc.player)) || !this.noSuicide.getValue())
         && damage2 > this.minDamage.getValueFloat()
         && selfDmg2 <= this.maxSelfDmg.getValueFloat()
         && this.pos2 == null
         && this.pos3 == null
         && this.pos4 == null) {
         for (Direction dirx : Plane.HORIZONTAL) {
            BlockPos temp1;
            if ((this.yawDeceive.getValue() || dirx == mc.player.getDirection())
               && BlockUtil.canPlaceCrystal(temp1 = base.relative(dirx).above(2))
               && !(mc.player.getEyePosition().distanceTo(temp1.getCenter()) > this.range.getValueFloat())) {
               pistonTopSearch:
               for (Direction dir2x : Plane.HORIZONTAL) {
                  BlockPos temp2;
                  if (dir2x != dirx.getOpposite()
                     && (
                        mc.level.isEmptyBlock((temp2 = temp1.relative(dirx).relative(dir2x)).relative(dirx.getOpposite()))
                           || mc.level.getBlockState(temp2.relative(dirx.getOpposite())).canBeReplaced()
                     )) {
                     if (!BlockUtil.canPlace(temp2) && !(BlockUtil.getBlock(temp2) instanceof PistonBaseBlock)) {
                        for (Direction helpx : Direction.values()) {
                           if (helpx != dirx.getOpposite()
                              && BlockUtil.isStrictDirection(temp2.relative(helpx), helpx.getOpposite())
                              && BlockUtil.canPlace(temp2.relative(helpx))
                              && !(mc.player.getEyePosition().distanceTo(temp2.relative(helpx).getCenter()) > this.range.getValueFloat())) {
                              BlockPos helpPos = temp2.relative(helpx);
                              int old = mc.player.getInventory().getSelectedSlot();
                              this.switchToSlot(this.findRedstoneSlot());
                              BlockUtil.placeBlock(helpPos, this.rotate.getValue());
                              if (this.inventory.getValue()) {
                                 this.switchToSlot(this.findRedstoneSlot());
                              } else {
                                 this.switchToSlot(old);
                              }

                              return;
                           }
                        }
                     } else if (!(mc.player.getEyePosition().distanceTo(temp2.getCenter()) > this.range.getValueFloat())) {
                        tempPistonPos = temp1.relative(dirx).relative(dir2x);

                        for (Direction dir3x : Direction.values()) {
                           if (dir3x != dirx.getOpposite()) {
                              BlockPos temp3x = temp2.relative(dir3x);
                              if (BlockUtil.getBlock(temp3x) instanceof PoweredBlock && this.redStoneMode.getValue() == PistonCrystalPlus.RedstoneMode.Block
                                 || BlockUtil.getBlock(temp3x) instanceof RedstoneTorchBlock
                                    && this.redStoneMode.getValue() == PistonCrystalPlus.RedstoneMode.Torch) {
                                 tempRedstonePos = tempPistonPos.relative(dir3x);
                                 break pistonTopSearch;
                              }

                              if (BlockUtil.canPlace(temp3x) && !(mc.player.getEyePosition().distanceTo(temp3x.getCenter()) > this.range.getValueFloat())) {
                                 tempRedstonePos = tempPistonPos.relative(dir3x);
                                 break pistonTopSearch;
                              }
                           }
                        }
                        break;
                     }
                  }
               }

               if (tempPistonPos == null) {
                  tempCrystalPos = null;
                  tempRedstonePos = null;
               } else if (tempRedstonePos == null) {
                  tempCrystalPos = null;
                  tempPistonPos = null;
               } else {
                  if (temp1 != null) {
                     if (selfDmg2 > EntityUtil.getHealth(mc.player) && this.noSuicide.getValue()) {
                        return;
                     }

                     this.direction4 = dirx;
                     this.pos2 = temp1;
                     this.pos3 = tempPistonPos;
                     this.pos4 = tempRedstonePos;
                     return;
                  }

                  tempPistonPos = null;
                  tempRedstonePos = null;
               }
            }
         }
      }
   }

   private void placeItemWithFacing(Item item, int slot, BlockPos pos, Direction dir) {
      Direction side = BlockUtil.getPlaceSide(pos);
      if (side != null && slot != -1) {
         int old = mc.player.getInventory().getSelectedSlot();
         this.switchToSlot(slot);
         if (this.rotate.getValue()) {
            FlowerClient.ROTATION
               .snapAt(
                  pos.getCenter()
                     .add(
                        new Vec3(
                           side.getStepX() * 0.5,
                           side.getStepY() * 0.5,
                           side.getStepZ() * 0.5
                        )
                     )
               );
         }

         if (item == Items.PISTON && this.yawDeceive.getValue() && this.rotate.getValue()) {
            this.pistonFacing(dir);
         }

         BlockUtil.placeBlock(pos, false);
         if (this.rotate.getValue()) {
            FlowerClient.ROTATION.snapBack();
         }

         if (this.inventory.getValue()) {
            this.switchToSlot(slot);
         } else {
            this.switchToSlot(old);
         }
      }
   }

   private boolean shouldPause() {
      return this.usingPause.getValue() && this.checkPause(this.onlyMain.getValue());
   }

   public boolean checkPause(boolean onlyMain) {
      return (mc.options.keyUse.isDown() || mc.player.isUsingItem()) && (!onlyMain || mc.player.getUsedItemHand() == InteractionHand.MAIN_HAND);
   }

   public void pistonFacing(Direction dir) {
      if (dir == Direction.EAST) {
         FlowerClient.ROTATION.snapAt(-90.0F, 5.0F);
      } else if (dir == Direction.WEST) {
         FlowerClient.ROTATION.snapAt(90.0F, 5.0F);
      } else if (dir == Direction.NORTH) {
         FlowerClient.ROTATION.snapAt(180.0F, 5.0F);
      } else if (dir == Direction.SOUTH) {
         FlowerClient.ROTATION.snapAt(0.0F, 5.0F);
      }
   }

   private void placeCrystalAt(BlockPos pos, int slot) {
      BlockPos base = pos.below();
      Direction side = BlockUtil.getClickSide(base);
      if (side != null && slot != -1) {
         int old = mc.player.getInventory().getSelectedSlot();
         this.switchToSlot(slot);
         BlockUtil.clickBlock(base, side, this.rotate.getValue());
         if (this.inventory.getValue()) {
            this.switchToSlot(slot);
         } else {
            this.switchToSlot(old);
         }
      }
   }

   private void placeTorchAt(BlockPos pos, int slot) {
      if (slot >= 0 && this.target != null) {
         Direction direction = new PistonSiteView(this, this.target).torchSupport(pos, this.pos3);
         if (direction != null) {
            int selectedSlot = mc.player.getInventory().getSelectedSlot();
            this.switchToSlot(slot);

            try {
               BlockUtil.placedPos.add(pos);
               BlockUtil.clickBlock(pos.relative(direction), direction.getOpposite(), this.rotate.getValue());
            } finally {
               this.switchToSlot(this.inventory.getValue() ? slot : selectedSlot);
            }
         }
      }
   }

   private void switchToSlot(int slot) {
      if (!this.inventory.getValue()) {
         InventoryUtil.switchToSlot(slot);
      } else {
         InventoryUtil.inventorySwap(slot, mc.player.getInventory().getSelectedSlot());
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "PistonCrystalPlus";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.targetRange == setting) {
         return "targetRange";
      } else if (this.range == setting) {
         return "range";
      } else if (this.delay == setting) {
         return "delay";
      } else if (this.breakDelay == setting) {
         return "breakDelay";
      } else if (this.minDamage == setting) {
         return "minDamage";
      } else if (this.maxSelfDmg == setting) {
         return "maxSelfDmg";
      } else if (this.usingPause == setting) {
         return "usingPause";
      } else if (this.onlyMain == setting) {
         return "onlyMain";
      } else if (this.noSuicide == setting) {
         return "noSuicide";
      } else if (this.rotate == setting) {
         return "rotate";
      } else if (this.inventory == setting) {
         return "inventory";
      } else if (this.mine == setting) {
         return "mine";
      } else if (this.yawDeceive == setting) {
         return "yawDeceive";
      } else if (this.redStoneMode == setting) {
         return "redStoneMode";
      } else if (this.render == setting) {
         return "render";
      } else if (this.crystalColor == setting) {
         return "crystalColor";
      } else if (this.pistonColor == setting) {
         return "pistonColor";
      } else {
         return this.redstoneColor == setting ? "redstoneColor" : super.flowerConfigSettingFieldId(setting);
      }
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      LivingEntity target2 = FlowerPortRuntime.validTarget(this.target);
      return target2 != null ? target2 : super.evelyn$runtimeTarget();
   }

   private void rejectSite(long now) {
      if (this.site != null) {
         this.rejected.put(this.site, now + Math.max(500L, 2L * this.delay.getValueInt()));
      }

      this.clearCompletedSite();
   }

   private void clearCompletedSite() {
      this.releaseFacing();
      this.tracked = null;
      this.armedAt = 0L;
      this.serverConfirmed = false;
      this.attacked = false;
      this.site = null;
      this.pos2 = this.pos3 = this.pos4 = null;
      this.awaiting = null;
      this.attempts = 0;
      this.crystalSentAt = 0L;
   }

   private void resetSites() {
      this.releaseFacing();
      this.tracked = null;
      this.armedAt = 0L;
      this.serverConfirmed = false;
      this.attacked = false;
      this.site = null;
      this.owner = null;
      this.anchor = null;
      this.levelOwner = null;
      this.awaiting = null;
      this.attempts = 0;
      this.mining = false;
      this.noPlanSince = 0L;
      this.crystalSentAt = 0L;
      this.direction4 = this.cleanupFace = null;
      this.pos2 = this.pos3 = this.pos4 = this.pos5 = this.pos6 = this.pos7 = null;
      this.since = this.lastSend = this.nextSearch = this.lastActionAt = 0L;
      if (this.rejected != null) {
         this.rejected.clear();
      }
   }

   private boolean placeFacingPiston(int slot, BlockPos pos, Direction direction) {
      Direction direction2 = BlockUtil.getPlaceSide(pos);
      if (direction2 != null && mc.gameMode != null) {
         if (this.rotate.getValue()) {
            PistonLook.begin(mc.player, direction);
            if (!PistonLook.ready(mc.player, direction)) {
               return false;
            }
         } else {
            this.releaseFacing();
            if (Direction.orderedByNearest(mc.player)[0] != direction) {
               return false;
            }
         }

         PistonLook.placing(mc.player);

         try {
            return this.useFace(slot, pos.relative(direction2), direction2.getOpposite());
         } finally {
            this.releaseFacing();
         }
      } else {
         this.releaseFacing();
         return false;
      }
   }

   private boolean useFace(int slot, BlockPos pos, Direction direction) {
      if (mc.gameMode != null && slot >= 0) {
         Vec3 vec = pos.getCenter().add(0.5 * direction.getStepX(), 0.5 * direction.getStepY(), 0.5 * direction.getStepZ());
         int selectedSlot = mc.player.getInventory().getSelectedSlot();
         this.switchToSlot(slot);

         try {
            InteractionResult interactionResult = mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(vec, direction, pos, false));
            if (!interactionResult.consumesAction()) {
               return false;
            }

            mc.player.swing(InteractionHand.MAIN_HAND);
            return true;
         } finally {
            this.switchToSlot(this.inventory.getValue() ? slot : selectedSlot);
         }
      } else {
         return false;
      }
   }

   private void releaseFacing() {
      PistonLook.release();
   }

   @Override
   public PistonSites.Layout rushSite() {
      return this.site;
   }

   @Override
   public void rushReject(long now) {
      this.rejectSite(now);
   }

   public enum RedstoneMode {
      Torch,
      Block;
   }
}

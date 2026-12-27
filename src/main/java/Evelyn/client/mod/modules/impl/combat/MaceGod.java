package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.utils.combat.TargetPriority;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityPackets;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.exploit.MaceSpoof;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.world.entity.player.Player;

public class MaceGod extends Module {
   public static MaceGod INSTANCE;
   private final SliderSetting attackRange = this.add(
      new SliderSetting(
         "AttackRange",
         4.0,
         1.0,
         20.0,
         0.1
      )
   );
   private final SliderSetting apt = this.add(
      new SliderSetting(
         "APT",
         1.0,
         1.0,
         20.0,
         1.0
      )
   );
   private final SliderSetting smartX = this.add(
      new SliderSetting(
         "SmartXZ",
         3.0,
         0.0,
         15.0,
         0.1
      )
   );
   private final SliderSetting smartUp = this.add(
      new SliderSetting(
         "SmartUp",
         3.0,
         0.0,
         15.0,
         0.1
      )
   );
   private final SliderSetting smartDown = this.add(
      new SliderSetting(
         "SmartDown",
         3.0,
         0.0,
         15.0,
         0.1
      )
   );
   private final SliderSetting smartDistance = this.add(
      new SliderSetting(
         "SmartDistance",
         2.0,
         0.0,
         15.0,
         0.1
      )
   );
   private final BooleanSetting normalLag = this.add(new BooleanSetting("NormalLag", true));
   private final SliderSetting normalDistance = this.add(
      new SliderSetting(
         "NormalDistance",
         15.0,
         5.0,
         50.0,
         0.5,
         () -> this.normalLag.getValue()
      )
   );
   private final SliderSetting normalDelay = this.add(
      new SliderSetting(
         "NormalDelay",
         1000.0,
         0.0,
         5000.0,
         10.0,
         () -> this.normalLag.getValue()
      )
   );
   private final BooleanSetting disableInteract = this.add(new BooleanSetting("DisableInteract", true));
   private final BooleanSetting smartCobweb = this.add(new BooleanSetting("SmartCobweb", false));
   private final BooleanSetting webSpoof = this.add(new BooleanSetting("WebSpoof", true, () -> this.smartCobweb.getValue()).setParent());
   private final SliderSetting webAttackRange = this.add(
      new SliderSetting(
         "W.AttackRange",
         4.0,
         1.0,
         20.0,
         0.1,
         () -> this.smartCobweb.getValue() && this.webSpoof.isOpen()
      )
   );
   private final SliderSetting webApt = this.add(
      new SliderSetting(
         "W.APT",
         1.0,
         1.0,
         20.0,
         1.0,
         () -> this.smartCobweb.getValue() && this.webSpoof.isOpen()
      )
   );
   private final SliderSetting webSmartX = this.add(
      new SliderSetting(
         "W.SmartXZ",
         3.0,
         0.0,
         15.0,
         0.1,
         () -> this.smartCobweb.getValue() && this.webSpoof.isOpen()
      )
   );
   private final SliderSetting webSmartUp = this.add(
      new SliderSetting(
         "W.SmartUp",
         3.0,
         0.0,
         15.0,
         0.1,
         () -> this.smartCobweb.getValue() && this.webSpoof.isOpen()
      )
   );
   private final SliderSetting webSmartDown = this.add(
      new SliderSetting(
         "W.SmartDown",
         3.0,
         0.0,
         15.0,
         0.1,
         () -> this.smartCobweb.getValue() && this.webSpoof.isOpen()
      )
   );
   private final SliderSetting webSmartDistance = this.add(
      new SliderSetting(
         "W.SmartDistance",
         2.0,
         0.0,
         15.0,
         0.1,
         () -> this.smartCobweb.getValue() && this.webSpoof.isOpen()
      )
   );
   private final BooleanSetting webNormalLag = this.add(new BooleanSetting("W.NormalLag", true, () -> this.smartCobweb.getValue() && this.webSpoof.isOpen()));
   private final SliderSetting webNormalDistance = this.add(
      new SliderSetting(
         "W.NormalDistance",
         15.0,
         5.0,
         50.0,
         0.5,
         () -> this.smartCobweb.getValue() && this.webSpoof.isOpen() && this.webNormalLag.getValue()
      )
   );
   private final SliderSetting webNormalDelay = this.add(
      new SliderSetting(
         "W.NormalDelay",
         1000.0,
         0.0,
         5000.0,
         10.0,
         () -> this.smartCobweb.getValue() && this.webSpoof.isOpen() && this.webNormalLag.getValue()
      )
   );
   private boolean interactTweaksDisabled = false;
   private boolean spoofEnabled = false;
   private final Timer timer = new Timer();
   private final Timer timer2 = new Timer();

   public MaceGod() {
      super("MaceGod", "Executes Action (SmartLag + C02) at APT frequency with periodic NormalLag.", Module.Category.Mace);
      this.setChinese("重锤神");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      if (!nullCheck()) {
         this.timer.reset();
      }

      if (this.disableInteract.getValue() && Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE != null && Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.isOn()) {
         Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.disable();
         this.interactTweaksDisabled = true;
      }

      this.spoofEnabled = false;
      this.timer2.reset();
   }

   @Override
   public void onDisable() {
      if (this.interactTweaksDisabled && Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE != null && !Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.isOn()) {
         Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.enable();
      }

      this.interactTweaksDisabled = false;
      if (this.spoofEnabled && MaceSpoof.INSTANCE != null && MaceSpoof.INSTANCE.isOn()) {
         MaceSpoof.INSTANCE.disable();
      }

      this.spoofEnabled = false;
      if (this.smartCobweb.getValue()) {
         this.webSpoof.setValue(true);
      }
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost() && !nullCheck() && mc.player.connection != null && mc.getConnection() != null) {
         if (this.smartCobweb.getValue()) {
            if (FlowerClient.PLAYER.isInWeb(mc.player)) {
               this.timer2.reset();
               if (!this.webSpoof.getValue()) {
                  this.webSpoof.setValue(true);
               }

               if (this.webSpoof.getValue() && MaceSpoof.INSTANCE != null && !MaceSpoof.INSTANCE.isOn()) {
                  MaceSpoof.INSTANCE.enable();
                  this.spoofEnabled = true;
               }
            } else if (this.webSpoof.getValue() && this.timer2.passedMs(500.0)) {
               this.webSpoof.setValue(false);
               if (this.spoofEnabled && MaceSpoof.INSTANCE != null && MaceSpoof.INSTANCE.isOn()) {
                  MaceSpoof.INSTANCE.disable();
                  this.spoofEnabled = false;
               }
            }
         }

         Player targetPlayer = this.findTarget();
         if (targetPlayer != null) {
            int actionCount = (int)this.getApt();

            for (int index = 0; index < actionCount; index++) {
               this.performAction(targetPlayer);
            }

            if (this.isNormalLagEnabled() && this.timer.passedMs(this.getNormalDelay())) {
               this.timer.reset();
               this.sendNormalLagTeleport();
            }
         }
      }
   }

   private double getAttackRange() {
      return this.webSpoof.getValue() ? this.webAttackRange.getValue() : this.attackRange.getValue();
   }

   private double getApt() {
      return this.webSpoof.getValue() ? this.webApt.getValue() : this.apt.getValue();
   }

   private double getSmartXZ() {
      return this.webSpoof.getValue() ? this.webSmartX.getValue() : this.smartX.getValue();
   }

   private double getSmartUp() {
      return this.webSpoof.getValue() ? this.webSmartUp.getValue() : this.smartUp.getValue();
   }

   private double getSmartDown() {
      return this.webSpoof.getValue() ? this.webSmartDown.getValue() : this.smartDown.getValue();
   }

   private double getSmartDistance() {
      return this.webSpoof.getValue() ? this.webSmartDistance.getValue() : this.smartDistance.getValue();
   }

   private boolean isNormalLagEnabled() {
      return this.webSpoof.getValue() ? this.webNormalLag.getValue() : this.normalLag.getValue();
   }

   private double getNormalDistance() {
      return this.webSpoof.getValue() ? this.webNormalDistance.getValue() : this.normalDistance.getValue();
   }

   private double getNormalDelay() {
      return this.webSpoof.getValue() ? this.webNormalDelay.getValue() : this.normalDelay.getValue();
   }

   private void performAction(Player targetPlayer) {
      this.teleportToSmartPos();
      this.attackTarget(targetPlayer);
   }

   private void teleportToSmartPos() {
      BlockPos pos = null;
      double bestDistance = 1.7976931348623157e+308;
      double x = mc.player.getX();
      double y = mc.player.getY();
      double z = mc.player.getZ();
      double rangeXZ = this.getSmartXZ();
      double rangeUp = this.getSmartUp();
      double rangeDown = this.getSmartDown();
      double minDistance = this.getSmartDistance();

      for (double progress = x - rangeXZ; progress <= x + rangeXZ; progress += 1.0) {
         for (double progress2 = z - rangeXZ; progress2 <= z + rangeXZ; progress2 += 1.0) {
            for (double progress3 = y - rangeDown; progress3 <= y + rangeUp; progress3 += 1.0) {
               BlockPos pos2 = BlockPos.containing(progress, progress3, progress2);
               double centerDistanceSqr = mc.player.distanceToSqr(pos2.getCenter());
               double feetDistanceSqr = mc.player
                  .distanceToSqr(
                     pos2.getCenter().add(0.0, -0.5, 0.0)
                  );
               if (this.isValidStandPos(pos2) && feetDistanceSqr >= minDistance * minDistance && centerDistanceSqr < bestDistance) {
                  pos = pos2;
                  bestDistance = centerDistanceSqr;
               }
            }
         }
      }

      if (pos != null) {
         this.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
      } else {
         this.teleportTo(x, y, z);
      }
   }

   private void sendNormalLagTeleport() {
      double x = mc.player.getX() + this.getNormalDistance();
      double z = mc.player.getZ() + this.getNormalDistance();
      mc.getConnection().send(new Pos(x, mc.player.getY(), z, false, MovementPackets.horizontalCollision()));
      mc.player.setPos(mc.player.getX(), mc.player.getY(), mc.player.getZ());
   }

   private boolean isValidStandPos(BlockPos pos) {
      return mc.level.isEmptyBlock(pos) && mc.level.isEmptyBlock(pos.above());
   }

   private void teleportTo(double x, double y, double z) {
      mc.getConnection().send(new Pos(x, y, z, false, MovementPackets.horizontalCollision()));
      mc.player.setPos(x, y, z);
   }

   private void attackTarget(Player targetPlayer) {
      if (targetPlayer != null) {
         mc.getConnection().send(EntityPackets.attack(targetPlayer, mc.player.isShiftKeyDown()));
      }
   }

   private Player findTarget() {
      Player targetPlayer = null;
      double attackRange = this.getAttackRange();
      double bestDistanceSqr = attackRange * attackRange;

      for (Player targetPlayer2 : mc.level.players()) {
         if (targetPlayer2 != mc.player && targetPlayer2.isAlive() && !targetPlayer2.isDeadOrDying() && !FlowerClient.FRIEND.isFriend(targetPlayer2)) {
            double distanceSqr = mc.player.distanceToSqr(targetPlayer2);
            if (distanceSqr <= attackRange * attackRange && (TargetPriority.compare(targetPlayer2, targetPlayer) < 0 || TargetPriority.compare(targetPlayer2, targetPlayer) == 0 && distanceSqr <= bestDistanceSqr)) {
               targetPlayer = targetPlayer2;
               bestDistanceSqr = distanceSqr;
            }
         }
      }

      return targetPlayer;
   }

   @Override
   public String flowerConfigClassId() {
      return "MaceGodModule";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.attackRange == setting) {
         return "attackRange";
      } else if (this.apt == setting) {
         return "apt";
      } else if (this.smartX == setting) {
         return "smartX";
      } else if (this.smartUp == setting) {
         return "smartUp";
      } else if (this.smartDown == setting) {
         return "smartDown";
      } else if (this.smartDistance == setting) {
         return "smartDistance";
      } else if (this.normalLag == setting) {
         return "normalLag";
      } else if (this.normalDistance == setting) {
         return "normalDistance";
      } else if (this.normalDelay == setting) {
         return "normalDelay";
      } else if (this.disableInteract == setting) {
         return "disableInteract";
      } else if (this.smartCobweb == setting) {
         return "smartCobweb";
      } else if (this.webSpoof == setting) {
         return "webSpoof";
      } else if (this.webAttackRange == setting) {
         return "webAttackRange";
      } else if (this.webApt == setting) {
         return "webApt";
      } else if (this.webSmartX == setting) {
         return "webSmartX";
      } else if (this.webSmartUp == setting) {
         return "webSmartUp";
      } else if (this.webSmartDown == setting) {
         return "webSmartDown";
      } else if (this.webSmartDistance == setting) {
         return "webSmartDistance";
      } else if (this.webNormalLag == setting) {
         return "webNormalLag";
      } else if (this.webNormalDistance == setting) {
         return "webNormalDistance";
      } else {
         return this.webNormalDelay == setting ? "webNormalDelay" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

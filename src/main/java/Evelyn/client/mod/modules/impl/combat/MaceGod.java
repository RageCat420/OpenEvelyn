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
   private boolean v = false;
   private boolean w = false;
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
         this.v = true;
      }

      this.w = false;
      this.timer2.reset();
   }

   @Override
   public void onDisable() {
      if (this.v && Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE != null && !Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.isOn()) {
         Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.enable();
      }

      this.v = false;
      if (this.w && MaceSpoof.INSTANCE != null && MaceSpoof.INSTANCE.isOn()) {
         MaceSpoof.INSTANCE.disable();
      }

      this.w = false;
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
                  this.w = true;
               }
            } else if (this.webSpoof.getValue() && this.timer2.passedMs(500.0)) {
               this.webSpoof.setValue(false);
               if (this.w && MaceSpoof.INSTANCE != null && MaceSpoof.INSTANCE.isOn()) {
                  MaceSpoof.INSTANCE.disable();
                  this.w = false;
               }
            }
         }

         Player targetPlayer = this.l();
         if (targetPlayer != null) {
            int var3 = (int)this.b();

            for (int index = 0; index < var3; index++) {
               this.a(targetPlayer);
            }

            if (this.g() && this.timer.passedMs(this.i())) {
               this.timer.reset();
               this.k();
            }
         }
      }
   }

   private double a() {
      return this.webSpoof.getValue() ? this.webAttackRange.getValue() : this.attackRange.getValue();
   }

   private double b() {
      return this.webSpoof.getValue() ? this.webApt.getValue() : this.apt.getValue();
   }

   private double c() {
      return this.webSpoof.getValue() ? this.webSmartX.getValue() : this.smartX.getValue();
   }

   private double d() {
      return this.webSpoof.getValue() ? this.webSmartUp.getValue() : this.smartUp.getValue();
   }

   private double e() {
      return this.webSpoof.getValue() ? this.webSmartDown.getValue() : this.smartDown.getValue();
   }

   private double f() {
      return this.webSpoof.getValue() ? this.webSmartDistance.getValue() : this.smartDistance.getValue();
   }

   private boolean g() {
      return this.webSpoof.getValue() ? this.webNormalLag.getValue() : this.normalLag.getValue();
   }

   private double h() {
      return this.webSpoof.getValue() ? this.webNormalDistance.getValue() : this.normalDistance.getValue();
   }

   private double i() {
      return this.webSpoof.getValue() ? this.webNormalDelay.getValue() : this.normalDelay.getValue();
   }

   private void a(Player targetPlayer) {
      this.j();
      this.b(targetPlayer);
   }

   private void j() {
      BlockPos pos = null;
      double var2 = 1.7976931348623157e+308;
      double var4 = mc.player.getX();
      double var6 = mc.player.getY();
      double var8 = mc.player.getZ();
      double var10 = this.c();
      double var12 = this.d();
      double var14 = this.e();
      double var16 = this.f();

      for (double var18 = var4 - var10; var18 <= var4 + var10; var18 += 1.0) {
         for (double var20 = var8 - var10; var20 <= var8 + var10; var20 += 1.0) {
            for (double var22 = var6 - var14; var22 <= var6 + var12; var22 += 1.0) {
               BlockPos pos2 = BlockPos.containing(var18, var22, var20);
               double var25 = mc.player.distanceToSqr(pos2.getCenter());
               double var27 = mc.player
                  .distanceToSqr(
                     pos2.getCenter().add(0.0, -0.5, 0.0)
                  );
               if (this.a(pos2) && var27 >= var16 * var16 && var25 < var2) {
                  pos = pos2;
                  var2 = var25;
               }
            }
         }
      }

      if (pos != null) {
         this.a(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
      } else {
         this.a(var4, var6, var8);
      }
   }

   private void k() {
      double var1 = mc.player.getX() + this.h();
      double var3 = mc.player.getZ() + this.h();
      mc.getConnection().send(new Pos(var1, mc.player.getY(), var3, false, MovementPackets.horizontalCollision()));
      mc.player.setPos(mc.player.getX(), mc.player.getY(), mc.player.getZ());
   }

   private boolean a(BlockPos pos) {
      return mc.level.isEmptyBlock(pos) && mc.level.isEmptyBlock(pos.above());
   }

   private void a(double var1, double var3, double var5) {
      mc.getConnection().send(new Pos(var1, var3, var5, false, MovementPackets.horizontalCollision()));
      mc.player.setPos(var1, var3, var5);
   }

   private void b(Player targetPlayer) {
      if (targetPlayer != null) {
         mc.getConnection().send(EntityPackets.attack(targetPlayer, mc.player.isShiftKeyDown()));
      }
   }

   private Player l() {
      Player targetPlayer = null;
      double var2 = this.a();
      double var4 = var2 * var2;

      for (Player targetPlayer2 : mc.level.players()) {
         if (targetPlayer2 != mc.player && targetPlayer2.isAlive() && !targetPlayer2.isDeadOrDying() && !FlowerClient.FRIEND.isFriend(targetPlayer2)) {
            double var8 = mc.player.distanceToSqr(targetPlayer2);
            if (var8 <= var2 * var2 && (TargetPriority.compare(targetPlayer2, targetPlayer) < 0 || TargetPriority.compare(targetPlayer2, targetPlayer) == 0 && var8 <= var4)) {
               targetPlayer = targetPlayer2;
               var4 = var8;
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

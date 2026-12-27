package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.MoveEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.navigation.FlightHooks;
import java.util.Locale;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec2;

public final class AccelerationModule extends Module {
   private static final double a = 144.0;
   private static final double b = 1.0E-6;
   private static final double c = 1.0E-6;
   private static final long d = 350000000L;
   private static AccelerationModule INSTANCE;
   public final BooleanSetting stop = this.add(new BooleanSetting("Stop", true));
   public final BooleanSetting move = this.add(new BooleanSetting("Move", false));
   public final BooleanSetting air = this.add(new BooleanSetting("Air", true));
   public final BooleanSetting damageBoost = this.add(new BooleanSetting("DamageBoost", false).setParent());
   public final SliderSetting boostSpeed = this.add(
      new SliderSetting(
         "BoostSpeed",
         0.6,
         0.0,
         2.0,
         0.01,
         () -> this.damageBoost.getValue() && this.damageBoost.isOpen()
      )
   );
   public final SliderSetting boostFactor = this.add(
      new SliderSetting(
         "BoostFactor",
         0.1,
         0.01,
         1.0,
         0.01,
         () -> this.damageBoost.getValue() && this.damageBoost.isOpen()
      )
   );
   public final BooleanSetting lagCoolDown = this.add(
      new BooleanSetting("LagCoolDown", false, () -> this.damageBoost.getValue() && this.damageBoost.isOpen()).setParent()
   );
   public final SliderSetting coolDownTime = this.add(
      new SliderSetting(
            "CoolDownTime",
            500.0,
            0.0,
            3000.0,
            50.0,
            () -> this.damageBoost.getValue() && this.damageBoost.isOpen() && this.lagCoolDown.getValue() && this.lagCoolDown.isOpen()
         )
         .setSuffix("ms")
   );
   public final BooleanSetting debug = this.add(new BooleanSetting("Debug", false));
   private AccelerationModule.BoostPhase boostPhase = AccelerationModule.BoostPhase.IDLE;
   private double f;
   private ClientboundExplodePacket clientboundExplodePacket2;
   private ClientboundDamageEventPacket clientboundDamageEventPacket2;
   private ClientboundExplodePacket clientboundExplodePacket3;
   private long j;
   private long k;
   private long l;
   private long m;
   private long n;
   private int o;
   private long p;
   private volatile long q;
   private ClientLevel clientLevel;
   private LocalPlayer player3;

   private void a() {
      if (this.clientLevel != mc.level || this.player3 != mc.player) {
         this.q++;
         this.g();
         this.d();
         this.p = this.l = 0L;
         this.o = mc.player == null ? 0 : mc.player.hurtTime;
         this.clientLevel = mc.level;
         this.player3 = mc.player;
      }
   }

   private boolean b() {
      return FlightHooks.suppressAcceleration() || mc.player != null && mc.player.isFallFlying();
   }

   public AccelerationModule() {
      super("Acceleration", "Strafe movement with ramping explosion damage boost", Module.Category.Movement);
      this.setChinese("灵活加速+");
      INSTANCE = this;
   }

   public static AccelerationModule getInstance() {
      return INSTANCE;
   }

   @Override
   public void onEnable() {
      this.q++;
      this.g();
      this.d();
      this.p = this.l = this.m = this.n = 0L;
      this.o = mc.player == null ? 0 : mc.player.hurtTime;
   }

   @Override
   public void onDisable() {
      this.q++;
      this.g();
      this.d();
      this.clientLevel = null;
      this.player3 = null;
   }

   @EventListener
   public void onPreTick(ClientTickEvent event) {
      this.a();
      if (!event.isPost()) {
         if (!nullCheck() && !this.b() && this.damageBoost.getValue() && !this.c()) {
            if (this.clientboundExplodePacket3 != null) {
               if (System.nanoTime() - this.j > 350000000L) {
                  this.clientboundExplodePacket3 = null;
               } else if (mc.player.hurtTime > this.o && this.a("爆炸 + 本人受伤状态")) {
                  this.clientboundExplodePacket3 = null;
               }
            }

            this.o = mc.player.hurtTime;
            if (this.boostPhase != AccelerationModule.BoostPhase.IDLE) {
               double var2 = this.c(mc.player);
               switch (this.boostPhase) {
                  case IDLE:
                  default:
                     break;
                  case RAMPING:
                     this.f = this.f + this.boostFactor.getValue();
                     if (this.f >= this.boostSpeed.getValue()) {
                        this.f = this.boostSpeed.getValue();
                        this.boostPhase = AccelerationModule.BoostPhase.DECAYING;
                     }
                     break;
                  case DECAYING:
                     this.f = this.f - this.boostFactor.getValue();
                     if (this.f <= var2 + 1e-06) {
                        this.g();
                     }
               }
            }
         } else {
            this.g();
            this.d();
            this.o = mc.player == null ? 0 : mc.player.hurtTime;
         }
      }
   }

   @EventListener(priority = 100)
   public void onPacketReceive(PacketEvent.MainReceive mainReceive) {
      this.a();
      if (this.b()) {
         this.g();
         this.d();
      } else {
         if (!nullCheck()) {
            if (mainReceive.getPacket() instanceof ClientboundPlayerPositionPacket) {
               this.p = System.nanoTime();
               if (this.damageBoost.getValue() && this.lagCoolDown.getValue()) {
                  this.g();
                  this.d();
                  this.b("位置修正：受击加速进入冷却");
               }
            } else if (mainReceive.getPacket() instanceof ClientboundExplodePacket clientboundExplodePacket) {
               this.b(clientboundExplodePacket);
            } else if (mainReceive.getPacket() instanceof ClientboundDamageEventPacket clientboundDamageEventPacket) {
               this.a(clientboundDamageEventPacket);
            }
         }
      }
   }

   public double getCurrentSpeed() {
      return !this.b() && this.isEnabled() && this.f() && this.damageBoost.getValue() && !this.c() ? this.f : this.c(mc.player);
   }

   public static void on1206TranslatedExplosion(ClientboundExplodePacket clientboundExplodePacket) {
      AccelerationModule accelerationModule = INSTANCE;
      if (accelerationModule != null && accelerationModule.isEnabled()) {
         accelerationModule.a(clientboundExplodePacket);
      }
   }

   @EventListener(priority = -1000)
   public void onMove(MoveEvent event) {
      this.a();
      if (!this.b()) {
         if (!nullCheck() && !event.isCancelled()) {
            LocalPlayer player2 = mc.player;
            if (!player2.isShiftKeyDown() && !player2.getAbilities().flying && (this.air.getValue() || player2.onGround())) {
               Vec2 vec2 = player2.input.getMoveVector();
               boolean var4 = Math.abs(vec2.x) > 1e-05F || Math.abs(vec2.y) > 1e-05F;
               boolean damageBoost2 = this.damageBoost.getValue() && this.f() && !this.c();
               boolean var6 = event.isHorizontalModified();
               if (damageBoost2 && !var4) {
                  this.b("已触发，等待移动输入");
               }

               if (damageBoost2 && var4 && this.b(player2)) {
                  this.b("已触发，当前处于飞行、攀爬、液体或长距离下落，跳过本次加速");
               }

               if (!var6 || damageBoost2 && var4 && !this.b(player2)) {
                  if ((this.move.getValue() || damageBoost2) && var4 && !this.b(player2)) {
                     double var7 = Math.hypot(event.getX(), event.getZ());
                     double var9 = this.c(player2);
                     double var11 = damageBoost2 ? Math.max(0.0, this.f - var9) : 0.0;
                     if (var6 && (var7 <= 1e-06 || var11 <= 1e-06)) {
                        if (var7 <= 1e-06) {
                           this.b("已触发，其他移动模块将水平速度设为零");
                        }

                        return;
                     }

                     double var13 = var6 ? var7 + var11 : Math.max(var7, var9 + var11);
                     if (var13 <= var7 + 1e-06) {
                        return;
                     }

                     double var15;
                     double var17;
                     if (var7 > 1e-06) {
                        var15 = event.getX() / var7;
                        var17 = event.getZ() / var7;
                     } else {
                        double var19 = Math.toRadians(player2.getYRot());
                        double var21 = Math.hypot(vec2.x, vec2.y);
                        var15 = (vec2.y * -Math.sin(var19) + vec2.x * Math.cos(var19)) / var21;
                        var17 = (vec2.y * Math.cos(var19) + vec2.x * Math.sin(var19)) / var21;
                     }

                     player2.setDeltaMovement(var15 * var13, player2.getDeltaMovement().y, var17 * var13);
                     event.setX(var15 * var13);
                     event.setZ(var17 * var13);
                     if (this.debug.getValue()) {
                        long var23 = System.nanoTime();
                        if (var23 - this.n >= 500000000L) {
                           this.n = var23;
                           this.sendMessage(String.format(Locale.ROOT, "§7[Acceleration] 生效：原速度=%.3f，增量=%.3f，结果=%.3f", var7, var11, var13));
                        }
                     }
                  }

                  if (!var6 && !this.a(player2) && this.stop.getValue()) {
                     player2.setDeltaMovement(0.0, player2.getDeltaMovement().y, 0.0);
                     event.setX(0.0);
                     event.setZ(0.0);
                  }
               }
            }
         }
      }
   }

   private boolean c() {
      if (this.damageBoost.getValue() && this.lagCoolDown.getValue()) {
         long var1 = System.nanoTime();
         return this.p != 0L && var1 - this.p < this.coolDownTime.getValue() * 1000000.0;
      } else {
         return false;
      }
   }

   private void a(ClientboundExplodePacket clientboundExplodePacket) {
      if (this.isEnabled() && this.damageBoost.getValue()) {
         long var2 = this.q;
         ClientPacketListener clientPacketListener = mc.getConnection();
         ClientLevel level2 = mc.level;
         LocalPlayer player2 = mc.player;
         if (clientPacketListener != null && level2 != null && player2 != null) {
            mc.execute(
               () -> {
                  if (var2 == this.q
                     && clientPacketListener == mc.getConnection()
                     && level2 == mc.level
                     && player2 == mc.player
                     && this.isEnabled()
                     && this.damageBoost.getValue()
                     && !nullCheck()) {
                     this.b(clientboundExplodePacket);
                  }
               }
            );
         }
      }
   }

   private void b(ClientboundExplodePacket clientboundExplodePacket) {
      if (!this.b()) {
         if (this.damageBoost.getValue() && this.clientboundExplodePacket2 != clientboundExplodePacket) {
            this.clientboundExplodePacket2 = clientboundExplodePacket;
            if (!(mc.player.position().distanceToSqr(clientboundExplodePacket.center()) > 144.0)) {
               if (clientboundExplodePacket.playerKnockback().filter(vec -> vec.lengthSqr() > 1e-06).isPresent()) {
                  this.clientboundExplodePacket3 = null;
                  this.a("爆炸击退包");
               } else {
                  long var2 = System.nanoTime();
                  this.clientboundExplodePacket3 = clientboundExplodePacket;
                  this.j = var2;
                  if (this.k != 0L && var2 - this.k <= 350000000L && this.a("无击退爆炸 + 本人受伤包")) {
                     this.clientboundExplodePacket3 = null;
                  } else {
                     this.b("收到附近无击退爆炸，等待本人受伤确认");
                  }
               }
            }
         }
      }
   }

   private void a(ClientboundDamageEventPacket clientboundDamageEventPacket) {
      if (this.damageBoost.getValue() && clientboundDamageEventPacket.entityId() == mc.player.getId() && this.clientboundDamageEventPacket2 != clientboundDamageEventPacket) {
         this.clientboundDamageEventPacket2 = clientboundDamageEventPacket;
         this.k = System.nanoTime();
         boolean var2 = clientboundDamageEventPacket.sourceType().is(DamageTypeTags.IS_EXPLOSION)
            || clientboundDamageEventPacket.sourceType().is(DamageTypes.EXPLOSION)
            || clientboundDamageEventPacket.sourceType().is(DamageTypes.PLAYER_EXPLOSION);
         if ((var2 || this.clientboundExplodePacket3 != null && this.k - this.j <= 350000000L) && this.a(var2 ? "本人爆炸伤害包" : "附近爆炸 + 本人受伤包")) {
            this.clientboundExplodePacket3 = null;
         }
      }
   }

   private boolean a(String text) {
      if (this.b()) {
         return false;
      }

      if (!this.damageBoost.getValue()) {
         return false;
      }

      if (this.c()) {
         this.b("收到受击，但位置修正冷却尚未结束");
         return false;
      }

      if (this.boostSpeed.getValue() <= this.c(mc.player) + 1e-06) {
         this.b("BoostSpeed 不高于当前药水基础速度，无法增加速度");
         return false;
      }

      long var2 = System.nanoTime();
      if (this.f() && var2 - this.l < 75000000L) {
         return true;
      }

      this.e();
      this.l = var2;
      this.b("触发：" + text);
      return true;
   }

   private void d() {
      this.clientboundExplodePacket2 = null;
      this.clientboundDamageEventPacket2 = null;
      this.clientboundExplodePacket3 = null;
      this.j = this.k = 0L;
   }

   private void b(String text) {
      if (this.debug.getValue() && !nullCheck()) {
         long var2 = System.nanoTime();
         if (var2 - this.m >= 500000000L) {
            this.m = var2;
            this.sendMessage("§7[Acceleration] " + text);
         }
      }
   }

   private void e() {
      double var1 = this.c(mc.player);
      if (!(this.boostSpeed.getValue() <= var1 + 1e-06)) {
         this.f = this.f() ? Math.max(var1, this.f) : var1;
         this.boostPhase = AccelerationModule.BoostPhase.RAMPING;
      }
   }

   private boolean f() {
      return this.boostPhase != AccelerationModule.BoostPhase.IDLE;
   }

   private void g() {
      this.boostPhase = AccelerationModule.BoostPhase.IDLE;
      this.f = 0.0;
   }

   private boolean a(LocalPlayer player) {
      return player.input.keyPresses.forward() || player.input.keyPresses.backward() || player.input.keyPresses.left() || player.input.keyPresses.right();
   }

   private boolean b(LocalPlayer player) {
      return player.fallDistance > 5.0
         || player.isUnderWater()
         || player.isInLava()
         || player.onClimbable()
         || player.isFallFlying()
         || player.isInPowderSnow;
   }

   private double c(LocalPlayer player) {
      if (player == null) {
         return 0.287;
      }

      double var2 = 0.287;
      MobEffectInstance effect = player.getEffect(MobEffects.SPEED);
      if (effect != null) {
         var2 *= 1.0
            + 0.2 * (effect.getAmplifier() + 1.0);
      }

      MobEffectInstance effect2 = player.getEffect(MobEffects.SLOWNESS);
      if (effect2 != null) {
         var2 /= 1.0
            + 0.2 * (effect2.getAmplifier() + 1.0);
      }

      return var2;
   }

   @Override
   public String flowerConfigClassId() {
      return "AccelerationModule";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.stop == setting) {
         return "stop";
      } else if (this.move == setting) {
         return "move";
      } else if (this.air == setting) {
         return "air";
      } else if (this.damageBoost == setting) {
         return "damageBoost";
      } else if (this.boostSpeed == setting) {
         return "boostSpeed";
      } else if (this.boostFactor == setting) {
         return "boostFactor";
      } else if (this.lagCoolDown == setting) {
         return "lagCoolDown";
      } else if (this.coolDownTime == setting) {
         return "coolDownTime";
      } else {
         return this.debug == setting ? "debug" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private enum BoostPhase {
      IDLE,
      RAMPING,
      DECAYING;
   }
}

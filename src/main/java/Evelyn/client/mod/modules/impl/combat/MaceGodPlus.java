package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.utils.combat.LegacyMaceHealthBands;
import Evelyn.client.api.utils.combat.MaceHealthBands;
import Evelyn.client.api.utils.combat.MaceTargetOrder;
import Evelyn.client.api.utils.combat.TargetPriority;
import Evelyn.client.api.utils.combat.VoidMaceHeight;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityPackets;
import Evelyn.client.api.utils.player.MainHandPacketGuard;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.core.impl.PotionManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

public class MaceGodPlus extends Module {
   public static MaceGodPlus INSTANCE;
   private final SliderSetting attackRange = this.add(
      new SliderSetting(
         "AttackRange",
         6.0,
         1.0,
         20.0,
         0.1
      )
   );
   private final EnumSetting<MaceGodPlus.Mode> mode = this.add(new EnumSetting<>("Mode", MaceGodPlus.Mode.Absolute));
   private final SliderSetting voidY = this.add(
      new SliderSetting(
         "VoidY",
         -70.0,
         -500.0,
         320.0,
         1.0,
         () -> this.mode.is(MaceGodPlus.Mode.Absolute)
      )
   );
   private final SliderSetting distance = this.add(
      new SliderSetting(
            "Distance",
            60.0,
            1.0,
            500.0,
            1.0,
            () -> this.mode.is(MaceGodPlus.Mode.Distance)
         )
         .setSuffix("m")
   );
   private final BooleanSetting twoStageDrop = this.add(new BooleanSetting("TwoStageDrop", true, this::a));
   private final SliderSetting firstDrop = this.add(
      new SliderSetting(
            "FirstDrop",
            13.0,
            1.0,
            500.0,
            1.0,
            () -> this.twoStageDrop.getValue() && this.a()
         )
         .setSuffix("m")
   );
   private final SliderSetting nextDrop = this.add(
      new SliderSetting(
            "NextDrop",
            95.0,
            1.0,
            500.0,
            1.0,
            () -> this.twoStageDrop.getValue() && this.a()
         )
         .setSuffix("m")
   );
   private final SliderSetting absorptionDrop = this.add(
      new SliderSetting(
            "AbsorptionDrop",
            131.0,
            1.0,
            500.0,
            1.0,
            () -> this.mode.is(MaceGodPlus.Mode.Absorption)
         )
         .setSuffix("m")
   );
   private final SliderSetting noAbsorptionDrop = this.add(
      new SliderSetting(
            "NoAbsorptionDrop",
            57.0,
            1.0,
            500.0,
            1.0,
            () -> this.mode.is(MaceGodPlus.Mode.Absorption)
         )
         .setSuffix("m")
   );
   private final EnumSetting<MaceGodPlus.HeightTable> heightTable = this.add(
      new EnumSetting<>("HeightTable", MaceGodPlus.HeightTable.NoTurtle, () -> this.mode.is(MaceGodPlus.Mode.HealthBands))
   );
   private final SliderSetting[] array2 = this.a(MaceGodPlus.HeightTable.NoTurtle);
   private final SliderSetting[] array3 = this.a(MaceGodPlus.HeightTable.Turtle);
   private final BooleanSetting turtleAbsorptionOverride = this.add(
      new BooleanSetting("TurtleAbsorptionOverride", false, () -> this.mode.is(MaceGodPlus.Mode.HealthBands) && this.heightTable.is(MaceGodPlus.HeightTable.Turtle))
   );
   private final SliderSetting turtleAbsorptionThreshold = this.add(
      new SliderSetting(
            "TurtleAbsorptionThreshold",
            8.0,
            0.0,
            100.0,
            0.5,
            () -> this.mode.is(MaceGodPlus.Mode.HealthBands) && this.heightTable.is(MaceGodPlus.HeightTable.Turtle) && this.turtleAbsorptionOverride.getValue()
         )
         .setSuffix("HP")
   );
   private final SliderSetting turtleAbsorptionHeight = this.add(
      new SliderSetting(
            "TurtleAbsorptionHeight",
            131.0,
            1.0,
            500.0,
            1.0,
            () -> this.mode.is(MaceGodPlus.Mode.HealthBands) && this.heightTable.is(MaceGodPlus.HeightTable.Turtle) && this.turtleAbsorptionOverride.getValue()
         )
         .setSuffix("m")
   );
   private final BooleanSetting autoPage = this.add(new BooleanSetting("AutoPage", true, () -> this.mode.is(MaceGodPlus.Mode.Auto)));
   private final EnumSetting<MaceGodPlus.AutoArmorPage> autoArmorPage = this.add(
      new EnumSetting<>("AutoArmorPage", MaceGodPlus.AutoArmorPage.Armor0, () -> this.mode.is(MaceGodPlus.Mode.Auto))
   );
   private final SliderSetting finisherHP = this.add(
      new SliderSetting(
            "FinisherHP",
            8.0,
            0.0,
            100.0,
            0.5,
            () -> this.mode.is(MaceGodPlus.Mode.Auto)
         )
         .setSuffix("HP")
   );
   private final SliderSetting minServerFall = this.add(
      new SliderSetting(
            "MinServerFall",
            8.0,
            1.0,
            100.0,
            0.5,
            () -> this.mode.is(MaceGodPlus.Mode.Auto)
         )
         .setSuffix("m")
   );
   private final SliderSetting keepHP = this.add(
      new SliderSetting(
            "KeepHP",
            5.5,
            0.0,
            30.0,
            0.01,
            () -> this.mode.is(MaceGodPlus.Mode.Auto)
         )
         .setSuffix("HP")
   );
   private final SliderSetting autoDamageBase = this.add(
      new SliderSetting(
         "AutoDamageBase",
         3.0,
         0.0,
         20.0,
         0.1,
         () -> this.mode.is(MaceGodPlus.Mode.Auto)
      )
   );
   private final SliderSetting autoDamagePerBlock = this.add(
      new SliderSetting(
         "AutoDamagePerBlock",
         0.2,
         0.01,
         5.0,
         0.01,
         () -> this.mode.is(MaceGodPlus.Mode.Auto)
      )
   );
   private final SliderSetting protectionPerLevel = this.add(
      new SliderSetting(
         "ProtectionPerLevel",
         0.04,
         0.0,
         0.05,
         0.001,
         () -> this.mode.is(MaceGodPlus.Mode.Auto)
      )
   );
   private final SliderSetting deepKillMinHP = this.add(
      new SliderSetting(
            "DeepKillMinHP",
            20.0,
            0.0,
            100.0,
            0.5,
            () -> this.mode.is(MaceGodPlus.Mode.Auto)
         )
         .setSuffix("HP")
   );
   private final SliderSetting deepKillMaxHP = this.add(
      new SliderSetting(
            "DeepKillMaxHP",
            28.0,
            0.0,
            100.0,
            0.5,
            () -> this.mode.is(MaceGodPlus.Mode.Auto)
         )
         .setSuffix("HP")
   );
   private final MaceGodPlus.AutoPageSettings[] array4 = this.b();
   private VoidMaceHeight.Decision decision;
   private int z;
   private int A;
   private int B;
   private final SliderSetting apt = this.add(
      new SliderSetting(
         "APT",
         1.0,
         1.0,
         20.0,
         1.0,
         () -> !this.mode.is(MaceGodPlus.Mode.Auto)
      )
   );
   private final SliderSetting cooldown = this.add(
      new SliderSetting(
            "Cooldown",
            1.0,
            0.1,
            30.0,
            0.1
         )
         .setSuffix("s")
   );
   private final BooleanSetting autoMace;
   private final BooleanSetting inventorySwap;
   private final BooleanSetting mobs;
   private final BooleanSetting lowestHealth;
   private final BooleanSetting booleanSetting;
   private final BooleanSetting booleanSetting2;
   private final BooleanSetting booleanSetting3;
   private final BooleanSetting debug;
   private int M;
   private boolean N;
   private boolean O;
   private boolean P;
   private boolean Q;
   private final Timer timer;
   private boolean S;
   private long T;
   private int U;
   private static final long V = 1200L;
   private volatile MaceGodPlus.DebugAttempt debugAttempt2;
   private UUID uUID2;
   private boolean Y;
   private boolean Z;
   private Entity aa;
   private final EnumSetting<MaceGodPlus.BandLayout> bandLayout;
   private final SliderSetting[] ac;
   private final SliderSetting[] ad;

   public Entity getRenderTarget() {
      return this.isOn() ? this.aa : null;
   }

   public MaceGodPlus() {
      super("MaceGodPlus", "1-tick void teleport, attack, restore for massive Mace fall damage.", Module.Category.Mace);
      MaceTempo.install(this);
      this.autoMace = this.add(new BooleanSetting("AutoMace", true));
      this.inventorySwap = this.add(new BooleanSetting("InventorySwap", false));
      this.mobs = this.add(new BooleanSetting("Mobs", false));
      this.lowestHealth = this.add(new BooleanSetting("LowestHealth", false));
      this.booleanSetting = this.add(new BooleanSetting("DisableInteract", true));
      this.booleanSetting2 = this.add(new BooleanSetting("DisableCrystal", false));
      this.booleanSetting3 = this.add(new BooleanSetting("DisableWeb", false));
      this.debug = this.add(new BooleanSetting("Debug", false));
      this.M = -1;
      this.N = false;
      this.O = false;
      this.P = false;
      this.Q = false;
      this.timer = new Timer();
      this.S = false;
      this.bandLayout = this.add(new EnumSetting<>("BandLayout", MaceGodPlus.BandLayout.Flower8, () -> this.mode.is(MaceGodPlus.Mode.HealthBands)));
      this.ac = this.b(MaceGodPlus.HeightTable.NoTurtle);
      this.ad = this.b(MaceGodPlus.HeightTable.Turtle);
      this.setChinese("重锤神+");
      INSTANCE = this;
   }

   private boolean a() {
      return !this.mode.is(MaceGodPlus.Mode.Absorption) && !this.mode.is(MaceGodPlus.Mode.HealthBands) && !this.mode.is(MaceGodPlus.Mode.Auto);
   }

   private MaceGodPlus.AutoPageSettings[] b() {
      MaceGodPlus.AutoPageSettings[] array = new MaceGodPlus.AutoPageSettings[5];

      for (int index = 0; index < array.length; index++) {
         array[index] = new MaceGodPlus.AutoPageSettings(index);
      }

      return array;
   }

   private VoidMaceHeight.Decision a(Entity entity) {
      int var2 = 0;
      int var3 = 0;
      if (entity instanceof LivingEntity target2) {
         for (EquipmentSlot equipmentSlot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            int var9 = 0;

            for (Entry entry : target2.getItemBySlot(equipmentSlot).getEnchantments().entrySet()) {
               if (((Holder)entry.getKey()).is(Enchantments.PROTECTION)) {
                  var9 = Math.max(var9, entry.getIntValue());
               }
            }

            if (var9 > 0) {
               var2++;
               var3 += var9;
            }
         }
      }

      this.A = var2;
      this.B = var3;
      this.z = this.autoPage.getValue() ? var2 : this.autoArmorPage.getValue().ordinal();
      double var12 = entity instanceof LivingEntity target ? target.getHealth() + target.getAbsorptionAmount() : 0.0;
      VoidMaceHeight.Server server = new VoidMaceHeight.Server(
         this.minServerFall.getValue(), this.keepHP.getValue(), this.autoDamageBase.getValue(), this.autoDamagePerBlock.getValue(), this.protectionPerLevel.getValue(), this.finisherHP.getValue(), this.deepKillMinHP.getValue(), this.deepKillMaxHP.getValue()
      );
      return VoidMaceHeight.pick(var12, var3, server, this.array4[this.z].snapshot());
   }

   private SliderSetting[] a(MaceGodPlus.HeightTable heightTable2) {
      SliderSetting[] array = new SliderSetting[8];

      for (int index = 0; index < array.length; index++) {
         array[index] = this.add(
            new SliderSetting(
                  heightTable2.name() + "HP" + MaceHealthBands.key(index),
                  index == 0 ? 131.0 : 57.0,
                  1.0,
                  500.0,
                  1.0,
                  () -> this.mode.is(MaceGodPlus.Mode.HealthBands) && this.bandLayout.is(MaceGodPlus.BandLayout.Flower8) && this.heightTable.is(heightTable2)
               )
               .setSuffix("m")
         );
      }

      return array;
   }

   @Override
   public void onEnable() {
      this.aa = null;
      this.decision = null;
      this.N = false;
      this.M = -1;
      this.S = false;
      this.T = 0L;
      this.debugAttempt2 = null;
      this.e();
      this.P = false;
      this.Q = false;
      this.d();
      if (MaceTempo.disableInteract(this.booleanSetting.getValue())
         && Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE != null
         && Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.isOn()) {
         Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.disable();
         this.O = true;
      }

      if (this.inventorySwap.getValue()) {
         MainHandPacketGuard.run(this::c);
      }
   }

   @Override
   public void onDisable() {
      this.aa = null;
      this.decision = null;
      this.f();
      this.e();
      if (this.O && Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE != null && !Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.isOn()) {
         Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.enable();
      }

      this.O = false;
      boolean P2 = this.P;
      boolean Q2 = this.Q;
      this.P = false;
      this.Q = false;
      MainHandPacketGuard.run(() -> {
         this.h();
         if (P2 && CrystalBot.INSTANCE != null && !CrystalBot.INSTANCE.isOn()) {
            CrystalBot.INSTANCE.enable();
         }

         if (Q2 && AutoWeb.INSTANCE != null && !AutoWeb.INSTANCE.isOn()) {
            AutoWeb.INSTANCE.enable();
         }
      });
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (event.isPost()) {
         if (!this.debug.getValue()) {
            this.debugAttempt2 = null;
         } else {
            MaceGodPlus.DebugAttempt debugAttempt = this.debugAttempt2;
            if (debugAttempt != null && System.currentTimeMillis() - debugAttempt.sentAt >= 1200L) {
               this.f();
            }
         }
      } else {
         MainHandPacketGuard.run(this::c);
      }
   }

   @EventListener
   public void onReceive(PacketEvent.Receive receive) {
      if (this.debug.getValue()) {
         MaceGodPlus.DebugAttempt debugAttempt = this.debugAttempt2;
         long var3 = System.currentTimeMillis();
         long var5 = debugAttempt == null ? -1L : var3 - debugAttempt.sentAt;
         boolean var7 = debugAttempt != null && var5 >= 0L && var5 <= 1200L;
         if (receive.getPacket() instanceof ClientboundDamageEventPacket clientboundDamageEventPacket) {
            int var18 = debugAttempt != null ? debugAttempt.attackerId : (mc.player == null ? -1 : mc.player.getId());
            if (var18 < 0 || clientboundDamageEventPacket.sourceCauseId() != var18 && clientboundDamageEventPacket.sourceDirectId() != var18) {
               return;
            }

            String text = clientboundDamageEventPacket.sourceType().is(DamageTypes.MACE_SMASH) ? "Smash" : (clientboundDamageEventPacket.sourceType().is(DamageTypes.PLAYER_ATTACK) ? "普通" : "其他");
            boolean var11 = false;
            boolean var12 = false;
            if (debugAttempt != null) {
               synchronized (debugAttempt) {
                  var11 = this.debugAttempt2 == debugAttempt;
                  var12 = var11 && var7 && clientboundDamageEventPacket.entityId() == debugAttempt.targetId;
                  if (var12) {
                     debugAttempt.damagePackets.incrementAndGet();
                     debugAttempt.firstDamageMs.compareAndSet(-1L, var5);
                     if (clientboundDamageEventPacket.sourceType().is(DamageTypes.MACE_SMASH)) {
                        debugAttempt.smashPackets.incrementAndGet();
                        debugAttempt.firstSmashMs.compareAndSet(-1L, var5);
                     } else if (clientboundDamageEventPacket.sourceType().is(DamageTypes.PLAYER_ATTACK)) {
                        debugAttempt.normalPackets.incrementAndGet();
                        debugAttempt.firstNormalMs.compareAndSet(-1L, var5);
                     } else {
                        debugAttempt.otherDamagePackets.incrementAndGet();
                        debugAttempt.firstOtherDamageMs.compareAndSet(-1L, var5);
                     }
                  }
               }
            }

            String text2 = var12 ? "记录时当前窗候选（可能迟到或重叠）" : (debugAttempt == null ? "无活动窗，未归因" : (!var11 ? "观察窗已关闭或替换，未归因" : (!var7 ? "窗口外或时钟回拨，未归因" : "目标不匹配，未归因")));
            this.sendMessage(
               "§7[MG+ #"
                  + (debugAttempt == null ? "-" : debugAttempt.sequence)
                  + "] §f伤害原始 sourceType="
                  + clientboundDamageEventPacket.sourceType().getRegisteredName()
                  + " 分类="
                  + text
                  + " entity="
                  + clientboundDamageEventPacket.entityId()
                  + " cause="
                  + clientboundDamageEventPacket.sourceCauseId()
                  + " direct="
                  + clientboundDamageEventPacket.sourceDirectId()
                  + " recvAt="
                  + var3
                  + " elapsed="
                  + (debugAttempt == null ? "无" : var5 + "ms")
                  + " 归因="
                  + text2
            );
         } else if (var7 && receive.getPacket() instanceof ClientboundPlayerPositionPacket) {
            synchronized (debugAttempt) {
               if (this.debugAttempt2 == debugAttempt) {
                  debugAttempt.corrections.incrementAndGet();
                  debugAttempt.firstCorrectionMs.compareAndSet(-1L, var5);
               }
            }
         }
      }
   }

   private void c() {
      if (MaceExecute.active(this.isOn())) {
         this.d();
         if (!nullCheck() && mc.getConnection() != null) {
            if (this.inventorySwap.getValue()) {
               this.h();
            }

            Entity entity = MaceExecute.target(this.j());
            this.aa = entity;
            if (entity == null) {
               this.decision = null;
               this.h();
            } else {
               this.decision = this.mode.is(MaceGodPlus.Mode.Auto) ? this.a(entity) : null;
               boolean var2 = !this.mode.is(MaceGodPlus.Mode.Absorption)
                  && !this.mode.is(MaceGodPlus.Mode.Auto)
                  && entity instanceof Player targetPlayer
                  && FlowerClient.POTION != null
                  && FlowerClient.POTION.isTurtle(targetPlayer);
               this.a(entity, var2);
               if ((!MaceTempo.gate(this.S) || MaceTempo.ready(this.timer, this.cooldown.getValue() * 1000.0, this.inventorySwap.getValue()))
                  && (!this.mode.is(MaceGodPlus.Mode.Auto) || this.decision != null && this.decision.allowed())) {
                  double var5 = this.b(entity, var2);
                  if (this.mode.is(MaceGodPlus.Mode.Auto) && this.decision.branch() == VoidMaceHeight.Branch.FINISH) {
                     if (!mc.player.getMainHandItem().is(Items.MACE)
                        || mc.player.getAttackStrengthScale(0.0F) <= 0.9F) {
                        return;
                     }

                     this.a(entity, mc.player.getInventory().getSelectedSlot(), "收尾/不换手", var5, false);
                     this.b(entity);
                  } else if (this.inventorySwap.getValue()) {
                     if (!this.a(entity, var5, var2)) {
                        return;
                     }
                  } else {
                     if (this.autoMace.getValue()) {
                        this.g();
                     }

                     if (this.mode.is(MaceGodPlus.Mode.Auto) && !mc.player.getMainHandItem().is(Items.MACE)) {
                        return;
                     }

                     this.a(entity, mc.player.getInventory().getSelectedSlot(), "热栏", var5, var2);
                     this.a(entity, var5);
                  }

                  if (this.mode.is(MaceGodPlus.Mode.Auto)) {
                     mc.player.resetAttackStrengthTicker();
                  }

                  this.T = System.currentTimeMillis();
                  this.timer.reset();
                  this.S = true;
                  this.Y = true;
               }
            }
         } else {
            this.aa = null;
         }
      }

      MaceExecute.after();
   }

   private void d() {
      if (MaceTempo.disableCrystal(this.booleanSetting2.getValue()) && CrystalBot.INSTANCE != null && CrystalBot.INSTANCE.isOn()) {
         this.P = true;
         CrystalBot.INSTANCE.disable();
      }

      if (MaceExecute.disableWeb(this.booleanSetting3.getValue()) && AutoWeb.INSTANCE != null && AutoWeb.INSTANCE.isOn()) {
         this.Q = true;
         AutoWeb.INSTANCE.disable();
      }
   }

   private void e() {
      this.uUID2 = null;
      this.Y = false;
      this.Z = false;
   }

   private void a(Entity entity, boolean var2) {
      UUID uUID = entity.getUUID();
      if (!uUID.equals(this.uUID2) || var2 != this.Z) {
         this.uUID2 = uUID;
         this.Y = false;
         this.Z = var2;
      }
   }

   private double b(Entity entity, boolean var2) {
      double var3 = mc.player.getY();
      if (this.mode.is(MaceGodPlus.Mode.Auto)) {
         return var3 - (this.decision == null ? 0.0 : this.decision.height());
      }

      if (this.mode.is(MaceGodPlus.Mode.HealthBands)) {
         if (this.c(entity, var2)) {
            return var3 - this.turtleAbsorptionHeight.getValue();
         } else {
            double var8 = entity instanceof LivingEntity target2 ? target2.getHealth() + target2.getAbsorptionAmount() : 0.0;
            SliderSetting[] array = var2 ? this.array3 : this.array2;
            if (this.bandLayout.is(MaceGodPlus.BandLayout.Legacy7)) {
               array = var2 ? this.ad : this.ac;
               return var3 - array[LegacyMaceHealthBands.index(var8)].getValue();
            } else {
               return var3 - array[MaceHealthBands.index(var8)].getValue();
            }
         }
      } else if (this.mode.is(MaceGodPlus.Mode.Absorption)) {
         float var5 = entity instanceof LivingEntity target ? target.getHealth() + target.getAbsorptionAmount() : 0.0F;
         return var3 - (var5 > 30.0F ? this.absorptionDrop.getValue() : this.noAbsorptionDrop.getValue());
      } else if (!this.twoStageDrop.getValue()) {
         return this.mode.is(MaceGodPlus.Mode.Distance) ? var3 - this.distance.getValue() : this.voidY.getValue();
      } else {
         return var3 - (var2 && this.Y ? this.nextDrop.getValue() : this.firstDrop.getValue());
      }
   }

   private boolean c(Entity entity, boolean var2) {
      return this.mode.is(MaceGodPlus.Mode.HealthBands)
         && var2
         && this.turtleAbsorptionOverride.getValue()
         && entity instanceof LivingEntity target
         && Float.isFinite(target.getAbsorptionAmount())
         && target.getAbsorptionAmount() > this.turtleAbsorptionThreshold.getValue();
   }

   private boolean a(Entity entity, double var2, boolean var4) {
      int var5 = mc.player.getInventory().getSelectedSlot();
      int var6 = MaceExecute.pick(mc.player.getMainHandItem().is(Items.MACE) ? var5 : MaceTempo.slot(this.i()));
      if (var6 == -1) {
         if (mc.player.containerMenu != mc.player.inventoryMenu) {
            return false;
         }

         for (int index = 9; index < 36; index++) {
            if (mc.player.getInventory().getItem(index).is(Items.MACE)) {
               var6 = index;
               break;
            }
         }
      }

      if (var6 == -1) {
         return false;
      }

      boolean var34 = var6 >= 9;
      int var8 = var6;
      int var9 = mc.player.inventoryMenu.containerId;
      boolean var10 = false;

      try {
         if (var34) {
            mc.gameMode.handleContainerInput(var9, var8, var5, ContainerInput.SWAP, mc.player);
            var10 = true;
            mc.player.getInventory().tick();
            if (!mc.player.getMainHandItem().is(Items.MACE)) {
               return false;
            }
         }

         mc.getConnection().send(new ServerboundSetCarriedItemPacket(var34 ? var5 : var8));
         this.a(entity, var8, var34 ? "背包" : "热栏", var2, var4);
         this.a(entity, var2);
         return true;
      } finally {
         try {
            if (var10) {
               mc.gameMode.handleContainerInput(var9, var8, var5, ContainerInput.SWAP, mc.player);
               mc.player.getInventory().tick();
            }
         } finally {
            mc.getConnection().send(new ServerboundSetCarriedItemPacket(var5));
         }
      }
   }

   private void a(Entity entity, double var2) {
      MaceTempo.batch(var2);
      double var4 = mc.player.getX();
      double var6 = mc.player.getY();
      double var8 = mc.player.getZ();
      double var10 = var2;
      int aptValue = this.mode.is(MaceGodPlus.Mode.Auto) ? 1 : (int)this.apt.getValue();

      try {
         for (int index = 0; index < aptValue; index++) {
            this.a(var4, var10, var8);
            this.b(entity);
         }
      } finally {
         this.a(var4, var6, var8);
      }
   }

   private void b(Entity entity) {
      MaceTempo.sent(entity);
      mc.getConnection().send(EntityPackets.attack(entity, mc.player.isShiftKeyDown()));
      MaceGodPlus.DebugAttempt debugAttempt = this.debugAttempt2;
      if (debugAttempt != null && debugAttempt.targetId == entity.getId()) {
         debugAttempt.attackPackets++;
      }

      mc.getConnection().send(new ServerboundSwingPacket(InteractionHand.MAIN_HAND));
   }

   private void a(Entity entity, int var2, String text, double var4, boolean var6) {
      if (!this.debug.getValue()) {
         this.debugAttempt2 = null;
      } else {
         this.f();
         long var7 = System.currentTimeMillis();
         float var9 = entity instanceof LivingEntity target5 ? target5.getHealth() + target5.getAbsorptionAmount() : Float.NaN;
         MaceGodPlus.DebugAttempt debugAttempt = new MaceGodPlus.DebugAttempt(++this.U, entity.getId(), mc.player.getId(), var7, var9);
         this.debugAttempt2 = debugAttempt;
         double var11 = mc.player.getY();
         double var13 = var4;
         int var15 = entity instanceof LivingEntity target2 ? target2.hurtTime : -1;
         int var22 = entity instanceof LivingEntity target3 ? target3.getArmorValue() : -1;
         float var23 = entity instanceof LivingEntity target4 ? target4.getAbsorptionAmount() : 0.0F;
         boolean var24 = entity instanceof LivingEntity target && target.isBlocking();
         String text2 = this.T == 0L ? "首次" : var7 - this.T + "ms";
         this.sendMessage(
            String.format(
               Locale.ROOT,
               "§7[MG+ #%d] §f%s §7距离=%.1f 槽=%d/%s 持锤=%s 本地蓄力(仅参考)=%.2f 间隔=%s",
               debugAttempt.sequence,
               entity.getName().getString(),
               mc.player.distanceTo(entity),
               var2,
               text,
               mc.player.getMainHandItem().is(Items.MACE),
               mc.player.getAttackStrengthScale(0.0F),
               text2
            )
         );
         this.sendMessage(
            String.format(
               Locale.ROOT,
               "§7[MG+ #%d] §fY=%.1f→%.1f 落差=%.1f APT=%d 本地落距=%.1f 目标hurt=%d 护甲=%d 吸收=%.1f 举盾=%s",
               debugAttempt.sequence,
               var11,
               var13,
               var11 - var13,
               this.mode.is(MaceGodPlus.Mode.Auto) ? 1 : this.apt.getValueInt(),
               mc.player.fallDistance,
               var15,
               var22,
               var23,
               var24
            )
         );
         if (this.mode.is(MaceGodPlus.Mode.Auto) && this.decision != null) {
            this.sendMessage(
               String.format(
                  Locale.ROOT,
                  "§7[MG+ #%d] §fAuto Armor%d Protection件数=%d 等级=%d 分支=%s 落差=%.2f 预测伤害=%.2f（本地估算）",
                  debugAttempt.sequence,
                  this.z,
                  this.A,
                  this.B,
                  this.decision.branch(),
                  this.decision.height(),
                  this.decision.predictedDamage()
               )
            );
         } else if (this.mode.is(MaceGodPlus.Mode.HealthBands)) {
            this.sendMessage(
               String.format(
                  Locale.ROOT,
                  "§7[MG+ #%d] §f血量分档 总血量=%.2f（含黄心） 档位=%s 高度表=%s 本次下沉=%.1f",
                  debugAttempt.sequence,
                  var9,
                  this.a(var9),
                  this.c(entity, var6) ? "神龟黄心覆盖" : (var6 ? "有神龟" : "无神龟"),
                  var11 - var13
               )
            );
            if (var6 && this.turtleAbsorptionOverride.getValue()) {
               this.sendMessage(
                  String.format(Locale.ROOT, "§7[MG+ #%d] §f黄心=%.2f 阈值=%.2f 条件=严格大于 覆盖=%s", debugAttempt.sequence, var23, this.turtleAbsorptionThreshold.getValue(), this.c(entity, true))
               );
            }
         } else if (this.mode.is(MaceGodPlus.Mode.Absorption)) {
            this.sendMessage(
               String.format(
                  Locale.ROOT,
                  "§7[MG+ #%d] §f血量模式 总血量=%.1f（含黄心） 分支=%s 本次下沉=%.1f",
                  debugAttempt.sequence,
                  var9,
                  var9 > 30.0F ? ">30" : "<=30",
                  var11 - var13
               )
            );
         } else if (this.twoStageDrop.getValue()) {
            this.sendMessage("§7[MG+ #" + debugAttempt.sequence + "] §f阶段=" + (var6 ? (this.Y ? "神龟后续" : "神龟首次") : "无神龟") + " 本次下沉=" + (var11 - var13));
         }

         if (!this.mode.is(MaceGodPlus.Mode.Absorption) && entity instanceof Player targetPlayer && FlowerClient.POTION != null) {
            this.sendMessage(
               "§7[MG+ #"
                  + debugAttempt.sequence
                  + "] §f神龟检测="
                  + (FlowerClient.POTION.isTurtle(targetPlayer) ? "已检出" : "未检出")
                  + " 抗性="
                  + a(FlowerClient.POTION.getEffect(targetPlayer, MobEffects.RESISTANCE))
                  + " 缓慢="
                  + a(FlowerClient.POTION.getEffect(targetPlayer, MobEffects.SLOWNESS))
            );
         }
      }
   }

   private static String a(PotionManager.EffectInfo effectInfo) {
      return effectInfo == null
         ? "无"
         : (effectInfo.amplifier < 0 ? "等级未知" : effectInfo.amplifier + 1 + "级") + "/" + (effectInfo.remaining < 0 ? "时长未知" : effectInfo.remaining + "tick") + "/" + effectInfo.source;
   }

   private void f() {
      MaceGodPlus.DebugAttempt debugAttempt = this.debugAttempt2;
      if (debugAttempt != null) {
         String text3;
         String text;
         synchronized (debugAttempt) {
            if (this.debugAttempt2 != debugAttempt) {
               return;
            }

            this.debugAttempt2 = null;
            if (!this.debug.getValue()) {
               return;
            }

            text3 = "§7[MG+ #"
               + debugAttempt.sequence
               + "] §f攻击包="
               + debugAttempt.attackPackets
               + " 伤害确认="
               + debugAttempt.damagePackets.get()
               + "@"
               + a(debugAttempt.firstDamageMs.get())
               + " 位置修正="
               + debugAttempt.corrections.get()
               + "@"
               + a(debugAttempt.firstCorrectionMs.get());
            text = "§7[MG+ #"
               + debugAttempt.sequence
               + "] §f伤害类型 Smash="
               + debugAttempt.smashPackets.get()
               + "@"
               + a(debugAttempt.firstSmashMs.get())
               + " 普通="
               + debugAttempt.normalPackets.get()
               + "@"
               + a(debugAttempt.firstNormalMs.get())
               + " 其他="
               + debugAttempt.otherDamagePackets.get()
               + "@"
               + a(debugAttempt.firstOtherDamageMs.get())
               + " §8(仅观察窗匹配，不保证唯一归属；Smash 不能证明数值满伤)";
         }

         String text2 = "未同步";
         if (mc.level != null && Float.isFinite(debugAttempt.targetHealthBefore) && mc.level.getEntity(debugAttempt.targetId) instanceof LivingEntity target) {
            float var8 = target.getHealth() + target.getAbsorptionAmount();
            text2 = String.format(Locale.ROOT, "%.1f", debugAttempt.targetHealthBefore - var8);
         }

         this.sendMessage(text3);
         this.sendMessage(text);
         this.sendMessage("§7[MG+ #" + debugAttempt.sequence + "] §f可见血量下降=" + text2 + " §8(可能含其他伤害；服务端下落距离/冷却无法由客户端直读)");
      }
   }

   private static String a(long var0) {
      return var0 < 0L ? "无" : var0 + "ms";
   }

   private void a(double var1, double var3, double var5) {
      mc.getConnection().send(new Pos(var1, var3, var5, false, MovementPackets.horizontalCollision()));
   }

   private void g() {
      int var1 = this.i();
      if (var1 != -1) {
         if (!this.N) {
            this.M = mc.player.getInventory().getSelectedSlot();
            this.N = true;
         }

         if (mc.player.getInventory().getSelectedSlot() != var1) {
            mc.player.getInventory().setSelectedSlot(var1);
            mc.getConnection().send(new ServerboundSetCarriedItemPacket(var1));
         }
      }
   }

   private void h() {
      if (this.N && this.M != -1 && mc.player != null && mc.getConnection() != null && mc.player.getInventory().getSelectedSlot() != this.M) {
         mc.player.getInventory().setSelectedSlot(this.M);
         mc.getConnection().send(new ServerboundSetCarriedItemPacket(this.M));
      }

      this.N = false;
      this.M = -1;
   }

   private int i() {
      for (int index = 0; index < 9; index++) {
         if (mc.player.getInventory().getItem(index).getItem() == Items.MACE) {
            return index;
         }
      }

      return -1;
   }

   private Entity j() {
      double attackRangeValue = this.attackRange.getValue();
      double var3 = attackRangeValue * attackRangeValue;
      Player targetPlayer2 = null;

      for (Player targetPlayer : mc.level.players()) {
         if (targetPlayer != mc.player && targetPlayer.isAlive() && !targetPlayer.isDeadOrDying() && !FlowerClient.FRIEND.isFriend(targetPlayer)) {
            double var8 = mc.player.distanceToSqr(targetPlayer);
            if (var8 <= var3 && this.a(targetPlayer, targetPlayer2)) {
               targetPlayer2 = targetPlayer;
            }
         }
      }

      if (targetPlayer2 != null) {
         return targetPlayer2;
      }

      if (!this.mobs.getValue()) {
         return null;
      }

      Entity entity2 = null;

      for (Entity entity : mc.level.entitiesForRendering()) {
         if (entity instanceof Mob mob && !(entity instanceof Animal) && mob.isAlive() && !mob.isDeadOrDying()) {
            double var10 = mc.player.distanceToSqr(entity);
            if (var10 <= var3 && this.a(entity, entity2)) {
               entity2 = entity;
            }
         }
      }

      return entity2;
   }

   private boolean a(Entity entity, Entity entity2) {
      if (entity2 == null) {
         return true;
      }

      float var3 = entity instanceof LivingEntity target ? target.getHealth() + target.getAbsorptionAmount() : 3.4028235e+38F;
      float var6 = entity2 instanceof LivingEntity target2 ? target2.getHealth() + target2.getAbsorptionAmount() : 3.4028235e+38F;
      return MaceTargetOrder.prefer(
         this.lowestHealth.getValue(), var3, var6, TargetPriority.compare(entity, entity2), mc.player.distanceToSqr(entity), mc.player.distanceToSqr(entity2)
      );
   }

   @Override
   public String getInfo() {
      return !this.mode.is(MaceGodPlus.Mode.Auto)
         ? MaceTempo.info(null)
         : MaceTempo.info(
            this.decision == null ? this.autoArmorPage.getValue().name() : "Armor" + this.z + " (" + this.A + "/4) " + (this.decision.allowed() ? this.decision.branch() : "INVALID")
         );
   }

   @Override
   public void onLogout() {
      this.aa = null;
      this.decision = null;
      this.e();
   }

   private SliderSetting[] b(MaceGodPlus.HeightTable heightTable2) {
      SliderSetting[] array = new SliderSetting[7];

      for (int index = 0; index < array.length; index++) {
         array[index] = this.add(
            new SliderSetting(
                  heightTable2.name() + "HP" + LegacyMaceHealthBands.key(index),
                  index == 0 ? 131.0 : 57.0,
                  1.0,
                  500.0,
                  1.0,
                  () -> this.mode.is(MaceGodPlus.Mode.HealthBands) && this.bandLayout.is(MaceGodPlus.BandLayout.Legacy7) && this.heightTable.is(heightTable2)
               )
               .setSuffix("m")
         );
      }

      return array;
   }

   private String a(double var1) {
      return this.bandLayout.is(MaceGodPlus.BandLayout.Legacy7)
         ? LegacyMaceHealthBands.label(LegacyMaceHealthBands.index(var1))
         : MaceHealthBands.label(MaceHealthBands.index(var1));
   }

   @Override
   public String flowerConfigClassId() {
      return "MaceGodPlus";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.attackRange == setting) {
         return "attackRange";
      } else if (this.mode == setting) {
         return "mode";
      } else if (this.voidY == setting) {
         return "voidY";
      } else if (this.distance == setting) {
         return "distance";
      } else if (this.twoStageDrop == setting) {
         return "twoStageDrop";
      } else if (this.firstDrop == setting) {
         return "firstDrop";
      } else if (this.nextDrop == setting) {
         return "nextDrop";
      } else if (this.absorptionDrop == setting) {
         return "absorptionDrop";
      } else if (this.noAbsorptionDrop == setting) {
         return "noAbsorptionDrop";
      } else if (this.heightTable == setting) {
         return "heightTable";
      } else if (this.turtleAbsorptionOverride == setting) {
         return "turtleAbsorptionOverride";
      } else if (this.turtleAbsorptionThreshold == setting) {
         return "turtleAbsorptionThreshold";
      } else if (this.turtleAbsorptionHeight == setting) {
         return "turtleAbsorptionHeight";
      } else if (this.autoPage == setting) {
         return "autoPage";
      } else if (this.autoArmorPage == setting) {
         return "autoArmorPage";
      } else if (this.finisherHP == setting) {
         return "finisherHP";
      } else if (this.minServerFall == setting) {
         return "minServerFall";
      } else if (this.keepHP == setting) {
         return "keepHP";
      } else if (this.autoDamageBase == setting) {
         return "autoDamageBase";
      } else if (this.autoDamagePerBlock == setting) {
         return "autoDamagePerBlock";
      } else if (this.protectionPerLevel == setting) {
         return "protectionPerLevel";
      } else if (this.deepKillMinHP == setting) {
         return "deepKillMinHP";
      } else if (this.deepKillMaxHP == setting) {
         return "deepKillMaxHP";
      } else if (this.apt == setting) {
         return "apt";
      } else if (this.cooldown == setting) {
         return "cooldown";
      } else if (this.autoMace == setting) {
         return "autoMace";
      } else if (this.inventorySwap == setting) {
         return "inventorySwap";
      } else if (this.mobs == setting) {
         return "mobs";
      } else if (this.lowestHealth == setting) {
         return "lowestHealth";
      } else if (this.booleanSetting == setting) {
         return "disableInteract";
      } else if (this.booleanSetting2 == setting) {
         return "disableCrystal";
      } else if (this.booleanSetting3 == setting) {
         return "disableWeb";
      } else if (this.debug == setting) {
         return "debug";
      } else {
         return this.bandLayout == setting ? "bandLayout" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum AutoArmorPage {
      Armor0,
      Armor1,
      Armor2,
      Armor3,
      Armor4;
   }

   private final class AutoPageSettings {
      final BooleanSetting deepKill;
      final BooleanSetting autoHeight;
      final SliderSetting deepFall;
      final SliderSetting lowHP;
      final SliderSetting lowHPFall;
      final SliderSetting maxFall;

      AutoPageSettings(int pageIndex) {
         BooleanSupplier booleanSupplier = () -> MaceGodPlus.this.mode.is(MaceGodPlus.Mode.Auto) && MaceGodPlus.this.autoArmorPage.getValue().ordinal() == pageIndex;
         this.deepKill = MaceGodPlus.this.add(new BooleanSetting("DeepKill" + pageIndex, false, booleanSupplier));
         this.deepFall = MaceGodPlus.this.add(
            new SliderSetting(
                  "DeepFall" + pageIndex,
                  60.0,
                  1.0,
                  500.0,
                  0.5,
                  booleanSupplier
               )
               .setSuffix("m")
         );
         this.autoHeight = MaceGodPlus.this.add(new BooleanSetting("AutoHeight" + pageIndex, true, booleanSupplier));
         this.lowHP = MaceGodPlus.this.add(
            new SliderSetting(
                  "LowHP" + pageIndex,
                  0.0,
                  0.0,
                  100.0,
                  0.5,
                  booleanSupplier
               )
               .setSuffix("HP")
         );
         this.lowHPFall = MaceGodPlus.this.add(
            new SliderSetting(
                  "LowHPFall" + pageIndex,
                  13.0,
                  1.0,
                  500.0,
                  0.5,
                  booleanSupplier
               )
               .setSuffix("m")
         );
         this.maxFall = MaceGodPlus.this.add(
            new SliderSetting(
                  "MaxFall" + pageIndex,
                  500.0,
                  1.0,
                  500.0,
                  0.5,
                  booleanSupplier
               )
               .setSuffix("m")
         );
      }

      VoidMaceHeight.Page snapshot() {
         return new VoidMaceHeight.Page(
            this.deepKill.getValue(),
            this.deepFall.getValue(),
            this.autoHeight.getValue(),
            this.lowHP.getValue(),
            this.lowHPFall.getValue(),
            this.maxFall.getValue()
         );
      }
   }

   public enum BandLayout {
      Legacy7,
      Flower8;
   }

   private static final class DebugAttempt {
      final int sequence;
      final int targetId;
      final int attackerId;
      final long sentAt;
      final float targetHealthBefore;
      final AtomicInteger damagePackets = new AtomicInteger();
      final AtomicInteger smashPackets = new AtomicInteger();
      final AtomicInteger normalPackets = new AtomicInteger();
      final AtomicInteger otherDamagePackets = new AtomicInteger();
      final AtomicInteger corrections = new AtomicInteger();
      final AtomicLong firstDamageMs = new AtomicLong(-1L);
      final AtomicLong firstSmashMs = new AtomicLong(-1L);
      final AtomicLong firstNormalMs = new AtomicLong(-1L);
      final AtomicLong firstOtherDamageMs = new AtomicLong(-1L);
      final AtomicLong firstCorrectionMs = new AtomicLong(-1L);
      int attackPackets;

      DebugAttempt(int var1, int var2, int var3, long var4, float var6) {
         this.sequence = var1;
         this.targetId = var2;
         this.attackerId = var3;
         this.sentAt = var4;
         this.targetHealthBefore = var6;
      }
   }

   public enum HeightTable {
      NoTurtle,
      Turtle;
   }

   public enum Mode {
      Absolute,
      Distance,
      Absorption,
      HealthBands,
      Auto;
   }
}

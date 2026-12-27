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
   private final BooleanSetting twoStageDrop = this.add(new BooleanSetting("TwoStageDrop", true, this::supportsTwoStageDrop));
   private final SliderSetting firstDrop = this.add(
      new SliderSetting(
            "FirstDrop",
            13.0,
            1.0,
            500.0,
            1.0,
            () -> this.twoStageDrop.getValue() && this.supportsTwoStageDrop()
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
            () -> this.twoStageDrop.getValue() && this.supportsTwoStageDrop()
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
   private final SliderSetting[] array2 = this.createFlowerBandSettings(MaceGodPlus.HeightTable.NoTurtle);
   private final SliderSetting[] array3 = this.createFlowerBandSettings(MaceGodPlus.HeightTable.Turtle);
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
   private final MaceGodPlus.AutoPageSettings[] array4 = this.createAutoPageSettings();
   private VoidMaceHeight.Decision decision;
   private int armorPageIndex;
   private int protectionPieceCount;
   private int protectionLevelSum;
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
   private int previousHotbarSlot;
   private boolean hotbarSlotSaved;
   private boolean interactTweaksDisabled;
   private boolean crystalBotDisabled;
   private boolean autoWebDisabled;
   private final Timer timer;
   private boolean attackedBefore;
   private long lastAttackTime;
   private int debugSequence;
   private static final long DEBUG_WINDOW_MS = 1200L;
   private volatile MaceGodPlus.DebugAttempt debugAttempt2;
   private UUID uUID2;
   private boolean targetAttackedOnce;
   private boolean targetHasTurtle;
   private Entity renderTarget;
   private final EnumSetting<MaceGodPlus.BandLayout> bandLayout;
   private final SliderSetting[] legacyBandSettingsNoTurtle;
   private final SliderSetting[] legacyBandSettingsTurtle;

   public Entity getRenderTarget() {
      return this.isOn() ? this.renderTarget : null;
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
      this.previousHotbarSlot = -1;
      this.hotbarSlotSaved = false;
      this.interactTweaksDisabled = false;
      this.crystalBotDisabled = false;
      this.autoWebDisabled = false;
      this.timer = new Timer();
      this.attackedBefore = false;
      this.bandLayout = this.add(new EnumSetting<>("BandLayout", MaceGodPlus.BandLayout.Flower8, () -> this.mode.is(MaceGodPlus.Mode.HealthBands)));
      this.legacyBandSettingsNoTurtle = this.createLegacyBandSettings(MaceGodPlus.HeightTable.NoTurtle);
      this.legacyBandSettingsTurtle = this.createLegacyBandSettings(MaceGodPlus.HeightTable.Turtle);
      this.setChinese("重锤神+");
      INSTANCE = this;
   }

   private boolean supportsTwoStageDrop() {
      return !this.mode.is(MaceGodPlus.Mode.Absorption) && !this.mode.is(MaceGodPlus.Mode.HealthBands) && !this.mode.is(MaceGodPlus.Mode.Auto);
   }

   private MaceGodPlus.AutoPageSettings[] createAutoPageSettings() {
      MaceGodPlus.AutoPageSettings[] array = new MaceGodPlus.AutoPageSettings[5];

      for (int index = 0; index < array.length; index++) {
         array[index] = new MaceGodPlus.AutoPageSettings(index);
      }

      return array;
   }

   private VoidMaceHeight.Decision evaluateAutoDecision(Entity entity) {
      int protectionPieces = 0;
      int protectionLevels = 0;
      if (entity instanceof LivingEntity target2) {
         for (EquipmentSlot equipmentSlot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            int slotProtectionLevel = 0;

            for (Entry entry : target2.getItemBySlot(equipmentSlot).getEnchantments().entrySet()) {
               if (((Holder)entry.getKey()).is(Enchantments.PROTECTION)) {
                  slotProtectionLevel = Math.max(slotProtectionLevel, entry.getIntValue());
               }
            }

            if (slotProtectionLevel > 0) {
               protectionPieces++;
               protectionLevels += slotProtectionLevel;
            }
         }
      }

      this.protectionPieceCount = protectionPieces;
      this.protectionLevelSum = protectionLevels;
      this.armorPageIndex = this.autoPage.getValue() ? protectionPieces : this.autoArmorPage.getValue().ordinal();
      double targetHealth = entity instanceof LivingEntity target ? target.getHealth() + target.getAbsorptionAmount() : 0.0;
      VoidMaceHeight.Server server = new VoidMaceHeight.Server(
         this.minServerFall.getValue(), this.keepHP.getValue(), this.autoDamageBase.getValue(), this.autoDamagePerBlock.getValue(), this.protectionPerLevel.getValue(), this.finisherHP.getValue(), this.deepKillMinHP.getValue(), this.deepKillMaxHP.getValue()
      );
      return VoidMaceHeight.pick(targetHealth, protectionLevels, server, this.array4[this.armorPageIndex].snapshot());
   }

   private SliderSetting[] createFlowerBandSettings(MaceGodPlus.HeightTable heightTable2) {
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
      this.renderTarget = null;
      this.decision = null;
      this.hotbarSlotSaved = false;
      this.previousHotbarSlot = -1;
      this.attackedBefore = false;
      this.lastAttackTime = 0L;
      this.debugAttempt2 = null;
      this.resetTargetCache();
      this.crystalBotDisabled = false;
      this.autoWebDisabled = false;
      this.disableConflictingModules();
      if (MaceTempo.disableInteract(this.booleanSetting.getValue())
         && Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE != null
         && Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.isOn()) {
         Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.disable();
         this.interactTweaksDisabled = true;
      }

      if (this.inventorySwap.getValue()) {
         MainHandPacketGuard.run(this::performAttack);
      }
   }

   @Override
   public void onDisable() {
      this.renderTarget = null;
      this.decision = null;
      this.flushDebugReport();
      this.resetTargetCache();
      if (this.interactTweaksDisabled && Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE != null && !Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.isOn()) {
         Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.enable();
      }

      this.interactTweaksDisabled = false;
      boolean P2 = this.crystalBotDisabled;
      boolean Q2 = this.autoWebDisabled;
      this.crystalBotDisabled = false;
      this.autoWebDisabled = false;
      MainHandPacketGuard.run(() -> {
         this.restoreHotbarSlot();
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
               this.flushDebugReport();
            }
         }
      } else {
         MainHandPacketGuard.run(this::performAttack);
      }
   }

   @EventListener
   public void onReceive(PacketEvent.Receive receive) {
      if (this.debug.getValue()) {
         MaceGodPlus.DebugAttempt debugAttempt = this.debugAttempt2;
         long now = System.currentTimeMillis();
         long elapsedMs = debugAttempt == null ? -1L : now - debugAttempt.sentAt;
         boolean withinWindow = debugAttempt != null && elapsedMs >= 0L && elapsedMs <= 1200L;
         if (receive.getPacket() instanceof ClientboundDamageEventPacket clientboundDamageEventPacket) {
            int attackerEntityId = debugAttempt != null ? debugAttempt.attackerId : (mc.player == null ? -1 : mc.player.getId());
            if (attackerEntityId < 0 || clientboundDamageEventPacket.sourceCauseId() != attackerEntityId && clientboundDamageEventPacket.sourceDirectId() != attackerEntityId) {
               return;
            }

            String text = clientboundDamageEventPacket.sourceType().is(DamageTypes.MACE_SMASH) ? "Smash" : (clientboundDamageEventPacket.sourceType().is(DamageTypes.PLAYER_ATTACK) ? "普通" : "其他");
            boolean isCurrentAttempt = false;
            boolean attributed = false;
            if (debugAttempt != null) {
               synchronized (debugAttempt) {
                  isCurrentAttempt = this.debugAttempt2 == debugAttempt;
                  attributed = isCurrentAttempt && withinWindow && clientboundDamageEventPacket.entityId() == debugAttempt.targetId;
                  if (attributed) {
                     debugAttempt.damagePackets.incrementAndGet();
                     debugAttempt.firstDamageMs.compareAndSet(-1L, elapsedMs);
                     if (clientboundDamageEventPacket.sourceType().is(DamageTypes.MACE_SMASH)) {
                        debugAttempt.smashPackets.incrementAndGet();
                        debugAttempt.firstSmashMs.compareAndSet(-1L, elapsedMs);
                     } else if (clientboundDamageEventPacket.sourceType().is(DamageTypes.PLAYER_ATTACK)) {
                        debugAttempt.normalPackets.incrementAndGet();
                        debugAttempt.firstNormalMs.compareAndSet(-1L, elapsedMs);
                     } else {
                        debugAttempt.otherDamagePackets.incrementAndGet();
                        debugAttempt.firstOtherDamageMs.compareAndSet(-1L, elapsedMs);
                     }
                  }
               }
            }

            String text2 = attributed ? "记录时当前窗候选（可能迟到或重叠）" : (debugAttempt == null ? "无活动窗，未归因" : (!isCurrentAttempt ? "观察窗已关闭或替换，未归因" : (!withinWindow ? "窗口外或时钟回拨，未归因" : "目标不匹配，未归因")));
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
                  + now
                  + " elapsed="
                  + (debugAttempt == null ? "无" : elapsedMs + "ms")
                  + " 归因="
                  + text2
            );
         } else if (withinWindow && receive.getPacket() instanceof ClientboundPlayerPositionPacket) {
            synchronized (debugAttempt) {
               if (this.debugAttempt2 == debugAttempt) {
                  debugAttempt.corrections.incrementAndGet();
                  debugAttempt.firstCorrectionMs.compareAndSet(-1L, elapsedMs);
               }
            }
         }
      }
   }

   private void performAttack() {
      if (MaceExecute.active(this.isOn())) {
         this.disableConflictingModules();
         if (!nullCheck() && mc.getConnection() != null) {
            if (this.inventorySwap.getValue()) {
               this.restoreHotbarSlot();
            }

            Entity entity = MaceExecute.target(this.findTarget());
            this.renderTarget = entity;
            if (entity == null) {
               this.decision = null;
               this.restoreHotbarSlot();
            } else {
               this.decision = this.mode.is(MaceGodPlus.Mode.Auto) ? this.evaluateAutoDecision(entity) : null;
               boolean instance = !this.mode.is(MaceGodPlus.Mode.Absorption)
                  && !this.mode.is(MaceGodPlus.Mode.Auto)
                  && entity instanceof Player targetPlayer
                  && FlowerClient.POTION != null
                  && FlowerClient.POTION.isTurtle(targetPlayer);
               this.updateTargetCache(entity, instance);
               if ((!MaceTempo.gate(this.attackedBefore) || MaceTempo.ready(this.timer, this.cooldown.getValue() * 1000.0, this.inventorySwap.getValue()))
                  && (!this.mode.is(MaceGodPlus.Mode.Auto) || this.decision != null && this.decision.allowed())) {
                  double dropY = this.computeDropY(entity, instance);
                  if (this.mode.is(MaceGodPlus.Mode.Auto) && this.decision.branch() == VoidMaceHeight.Branch.FINISH) {
                     if (!mc.player.getMainHandItem().is(Items.MACE)
                        || mc.player.getAttackStrengthScale(0.0F) <= 0.9F) {
                        return;
                     }

                     this.logAttackDebug(entity, mc.player.getInventory().getSelectedSlot(), "收尾/不换手", dropY, false);
                     this.sendAttackPacket(entity);
                  } else if (this.inventorySwap.getValue()) {
                     if (!this.attackWithInventorySwap(entity, dropY, instance)) {
                        return;
                     }
                  } else {
                     if (this.autoMace.getValue()) {
                        this.switchToMaceSlot();
                     }

                     if (this.mode.is(MaceGodPlus.Mode.Auto) && !mc.player.getMainHandItem().is(Items.MACE)) {
                        return;
                     }

                     this.logAttackDebug(entity, mc.player.getInventory().getSelectedSlot(), "热栏", dropY, instance);
                     this.performDropAttacks(entity, dropY);
                  }

                  if (this.mode.is(MaceGodPlus.Mode.Auto)) {
                     mc.player.resetAttackStrengthTicker();
                  }

                  this.lastAttackTime = System.currentTimeMillis();
                  this.timer.reset();
                  this.attackedBefore = true;
                  this.targetAttackedOnce = true;
               }
            }
         } else {
            this.renderTarget = null;
         }
      }

      MaceExecute.after();
   }

   private void disableConflictingModules() {
      if (MaceTempo.disableCrystal(this.booleanSetting2.getValue()) && CrystalBot.INSTANCE != null && CrystalBot.INSTANCE.isOn()) {
         this.crystalBotDisabled = true;
         CrystalBot.INSTANCE.disable();
      }

      if (MaceExecute.disableWeb(this.booleanSetting3.getValue()) && AutoWeb.INSTANCE != null && AutoWeb.INSTANCE.isOn()) {
         this.autoWebDisabled = true;
         AutoWeb.INSTANCE.disable();
      }
   }

   private void resetTargetCache() {
      this.uUID2 = null;
      this.targetAttackedOnce = false;
      this.targetHasTurtle = false;
   }

   private void updateTargetCache(Entity entity, boolean hasTurtle) {
      UUID uUID = entity.getUUID();
      if (!uUID.equals(this.uUID2) || hasTurtle != this.targetHasTurtle) {
         this.uUID2 = uUID;
         this.targetAttackedOnce = false;
         this.targetHasTurtle = hasTurtle;
      }
   }

   private double computeDropY(Entity entity, boolean hasTurtle) {
      double y = mc.player.getY();
      if (this.mode.is(MaceGodPlus.Mode.Auto)) {
         return y - (this.decision == null ? 0.0 : this.decision.height());
      }

      if (this.mode.is(MaceGodPlus.Mode.HealthBands)) {
         if (this.shouldUseTurtleAbsorption(entity, hasTurtle)) {
            return y - this.turtleAbsorptionHeight.getValue();
         } else {
            double targetHealth = entity instanceof LivingEntity target2 ? target2.getHealth() + target2.getAbsorptionAmount() : 0.0;
            SliderSetting[] array = hasTurtle ? this.array3 : this.array2;
            if (this.bandLayout.is(MaceGodPlus.BandLayout.Legacy7)) {
               array = hasTurtle ? this.legacyBandSettingsTurtle : this.legacyBandSettingsNoTurtle;
               return y - array[LegacyMaceHealthBands.index(targetHealth)].getValue();
            } else {
               return y - array[MaceHealthBands.index(targetHealth)].getValue();
            }
         }
      } else if (this.mode.is(MaceGodPlus.Mode.Absorption)) {
         float totalHealth = entity instanceof LivingEntity target ? target.getHealth() + target.getAbsorptionAmount() : 0.0F;
         return y - (totalHealth > 30.0F ? this.absorptionDrop.getValue() : this.noAbsorptionDrop.getValue());
      } else if (!this.twoStageDrop.getValue()) {
         return this.mode.is(MaceGodPlus.Mode.Distance) ? y - this.distance.getValue() : this.voidY.getValue();
      } else {
         return y - (hasTurtle && this.targetAttackedOnce ? this.nextDrop.getValue() : this.firstDrop.getValue());
      }
   }

   private boolean shouldUseTurtleAbsorption(Entity entity, boolean hasTurtle) {
      return this.mode.is(MaceGodPlus.Mode.HealthBands)
         && hasTurtle
         && this.turtleAbsorptionOverride.getValue()
         && entity instanceof LivingEntity target
         && Float.isFinite(target.getAbsorptionAmount())
         && target.getAbsorptionAmount() > this.turtleAbsorptionThreshold.getValue();
   }

   private boolean attackWithInventorySwap(Entity entity, double dropY, boolean hasTurtle) {
      int selectedSlot = mc.player.getInventory().getSelectedSlot();
      int maceSlot = MaceExecute.pick(mc.player.getMainHandItem().is(Items.MACE) ? selectedSlot : MaceTempo.slot(this.findMaceHotbarSlot()));
      if (maceSlot == -1) {
         if (mc.player.containerMenu != mc.player.inventoryMenu) {
            return false;
         }

         for (int index = 9; index < 36; index++) {
            if (mc.player.getInventory().getItem(index).is(Items.MACE)) {
               maceSlot = index;
               break;
            }
         }
      }

      if (maceSlot == -1) {
         return false;
      }

      boolean inInventory = maceSlot >= 9;
      int swapSlot = maceSlot;
      int inventoryContainerId = mc.player.inventoryMenu.containerId;
      boolean swapped = false;

      try {
         if (inInventory) {
            mc.gameMode.handleContainerInput(inventoryContainerId, swapSlot, selectedSlot, ContainerInput.SWAP, mc.player);
            swapped = true;
            mc.player.getInventory().tick();
            if (!mc.player.getMainHandItem().is(Items.MACE)) {
               return false;
            }
         }

         mc.getConnection().send(new ServerboundSetCarriedItemPacket(inInventory ? selectedSlot : swapSlot));
         this.logAttackDebug(entity, swapSlot, inInventory ? "背包" : "热栏", dropY, hasTurtle);
         this.performDropAttacks(entity, dropY);
         return true;
      } finally {
         try {
            if (swapped) {
               mc.gameMode.handleContainerInput(inventoryContainerId, swapSlot, selectedSlot, ContainerInput.SWAP, mc.player);
               mc.player.getInventory().tick();
            }
         } finally {
            mc.getConnection().send(new ServerboundSetCarriedItemPacket(selectedSlot));
         }
      }
   }

   private void performDropAttacks(Entity entity, double dropY) {
      MaceTempo.batch(dropY);
      double x = mc.player.getX();
      double y = mc.player.getY();
      double z2 = mc.player.getZ();
      double attackY = dropY;
      int aptValue = this.mode.is(MaceGodPlus.Mode.Auto) ? 1 : (int)this.apt.getValue();

      try {
         for (int index = 0; index < aptValue; index++) {
            this.sendPositionPacket(x, attackY, z2);
            this.sendAttackPacket(entity);
         }
      } finally {
         this.sendPositionPacket(x, y, z2);
      }
   }

   private void sendAttackPacket(Entity entity) {
      MaceTempo.sent(entity);
      mc.getConnection().send(EntityPackets.attack(entity, mc.player.isShiftKeyDown()));
      MaceGodPlus.DebugAttempt debugAttempt = this.debugAttempt2;
      if (debugAttempt != null && debugAttempt.targetId == entity.getId()) {
         debugAttempt.attackPackets++;
      }

      mc.getConnection().send(new ServerboundSwingPacket(InteractionHand.MAIN_HAND));
   }

   private void logAttackDebug(Entity entity, int slot, String text, double dropY, boolean hasTurtle) {
      if (!this.debug.getValue()) {
         this.debugAttempt2 = null;
      } else {
         this.flushDebugReport();
         long now = System.currentTimeMillis();
         float totalHealth = entity instanceof LivingEntity target5 ? target5.getHealth() + target5.getAbsorptionAmount() : Float.NaN;
         MaceGodPlus.DebugAttempt debugAttempt = new MaceGodPlus.DebugAttempt(++this.debugSequence, entity.getId(), mc.player.getId(), now, totalHealth);
         this.debugAttempt2 = debugAttempt;
         double y = mc.player.getY();
         double dropTargetY = dropY;
         int targetHurtTime = entity instanceof LivingEntity target2 ? target2.hurtTime : -1;
         int targetArmorValue = entity instanceof LivingEntity target3 ? target3.getArmorValue() : -1;
         float targetAbsorption = entity instanceof LivingEntity target4 ? target4.getAbsorptionAmount() : 0.0F;
         boolean instance = entity instanceof LivingEntity target && target.isBlocking();
         String text2 = this.lastAttackTime == 0L ? "首次" : now - this.lastAttackTime + "ms";
         this.sendMessage(
            String.format(
               Locale.ROOT,
               "§7[MG+ #%d] §f%s §7距离=%.1f 槽=%d/%s 持锤=%s 本地蓄力(仅参考)=%.2f 间隔=%s",
               debugAttempt.sequence,
               entity.getName().getString(),
               mc.player.distanceTo(entity),
               slot,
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
               y,
               dropTargetY,
               y - dropTargetY,
               this.mode.is(MaceGodPlus.Mode.Auto) ? 1 : this.apt.getValueInt(),
               mc.player.fallDistance,
               targetHurtTime,
               targetArmorValue,
               targetAbsorption,
               instance
            )
         );
         if (this.mode.is(MaceGodPlus.Mode.Auto) && this.decision != null) {
            this.sendMessage(
               String.format(
                  Locale.ROOT,
                  "§7[MG+ #%d] §fAuto Armor%d Protection件数=%d 等级=%d 分支=%s 落差=%.2f 预测伤害=%.2f（本地估算）",
                  debugAttempt.sequence,
                  this.armorPageIndex,
                  this.protectionPieceCount,
                  this.protectionLevelSum,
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
                  totalHealth,
                  this.getHealthBandLabel(totalHealth),
                  this.shouldUseTurtleAbsorption(entity, hasTurtle) ? "神龟黄心覆盖" : (hasTurtle ? "有神龟" : "无神龟"),
                  y - dropTargetY
               )
            );
            if (hasTurtle && this.turtleAbsorptionOverride.getValue()) {
               this.sendMessage(
                  String.format(Locale.ROOT, "§7[MG+ #%d] §f黄心=%.2f 阈值=%.2f 条件=严格大于 覆盖=%s", debugAttempt.sequence, targetAbsorption, this.turtleAbsorptionThreshold.getValue(), this.shouldUseTurtleAbsorption(entity, true))
               );
            }
         } else if (this.mode.is(MaceGodPlus.Mode.Absorption)) {
            this.sendMessage(
               String.format(
                  Locale.ROOT,
                  "§7[MG+ #%d] §f血量模式 总血量=%.1f（含黄心） 分支=%s 本次下沉=%.1f",
                  debugAttempt.sequence,
                  totalHealth,
                  totalHealth > 30.0F ? ">30" : "<=30",
                  y - dropTargetY
               )
            );
         } else if (this.twoStageDrop.getValue()) {
            this.sendMessage("§7[MG+ #" + debugAttempt.sequence + "] §f阶段=" + (hasTurtle ? (this.targetAttackedOnce ? "神龟后续" : "神龟首次") : "无神龟") + " 本次下沉=" + (y - dropTargetY));
         }

         if (!this.mode.is(MaceGodPlus.Mode.Absorption) && entity instanceof Player targetPlayer && FlowerClient.POTION != null) {
            this.sendMessage(
               "§7[MG+ #"
                  + debugAttempt.sequence
                  + "] §f神龟检测="
                  + (FlowerClient.POTION.isTurtle(targetPlayer) ? "已检出" : "未检出")
                  + " 抗性="
                  + formatEffectInfo(FlowerClient.POTION.getEffect(targetPlayer, MobEffects.RESISTANCE))
                  + " 缓慢="
                  + formatEffectInfo(FlowerClient.POTION.getEffect(targetPlayer, MobEffects.SLOWNESS))
            );
         }
      }
   }

   private static String formatEffectInfo(PotionManager.EffectInfo effectInfo) {
      return effectInfo == null
         ? "无"
         : (effectInfo.amplifier < 0 ? "等级未知" : effectInfo.amplifier + 1 + "级") + "/" + (effectInfo.remaining < 0 ? "时长未知" : effectInfo.remaining + "tick") + "/" + effectInfo.source;
   }

   private void flushDebugReport() {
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
               + formatElapsedMs(debugAttempt.firstDamageMs.get())
               + " 位置修正="
               + debugAttempt.corrections.get()
               + "@"
               + formatElapsedMs(debugAttempt.firstCorrectionMs.get());
            text = "§7[MG+ #"
               + debugAttempt.sequence
               + "] §f伤害类型 Smash="
               + debugAttempt.smashPackets.get()
               + "@"
               + formatElapsedMs(debugAttempt.firstSmashMs.get())
               + " 普通="
               + debugAttempt.normalPackets.get()
               + "@"
               + formatElapsedMs(debugAttempt.firstNormalMs.get())
               + " 其他="
               + debugAttempt.otherDamagePackets.get()
               + "@"
               + formatElapsedMs(debugAttempt.firstOtherDamageMs.get())
               + " §8(仅观察窗匹配，不保证唯一归属；Smash 不能证明数值满伤)";
         }

         String text2 = "未同步";
         if (mc.level != null && Float.isFinite(debugAttempt.targetHealthBefore) && mc.level.getEntity(debugAttempt.targetId) instanceof LivingEntity target) {
            float absorptionAmount = target.getHealth() + target.getAbsorptionAmount();
            text2 = String.format(Locale.ROOT, "%.1f", debugAttempt.targetHealthBefore - absorptionAmount);
         }

         this.sendMessage(text3);
         this.sendMessage(text);
         this.sendMessage("§7[MG+ #" + debugAttempt.sequence + "] §f可见血量下降=" + text2 + " §8(可能含其他伤害；服务端下落距离/冷却无法由客户端直读)");
      }
   }

   private static String formatElapsedMs(long elapsedMs) {
      return elapsedMs < 0L ? "无" : elapsedMs + "ms";
   }

   private void sendPositionPacket(double x, double y, double z) {
      mc.getConnection().send(new Pos(x, y, z, false, MovementPackets.horizontalCollision()));
   }

   private void switchToMaceSlot() {
      int maceSlot = this.findMaceHotbarSlot();
      if (maceSlot != -1) {
         if (!this.hotbarSlotSaved) {
            this.previousHotbarSlot = mc.player.getInventory().getSelectedSlot();
            this.hotbarSlotSaved = true;
         }

         if (mc.player.getInventory().getSelectedSlot() != maceSlot) {
            mc.player.getInventory().setSelectedSlot(maceSlot);
            mc.getConnection().send(new ServerboundSetCarriedItemPacket(maceSlot));
         }
      }
   }

   private void restoreHotbarSlot() {
      if (this.hotbarSlotSaved && this.previousHotbarSlot != -1 && mc.player != null && mc.getConnection() != null && mc.player.getInventory().getSelectedSlot() != this.previousHotbarSlot) {
         mc.player.getInventory().setSelectedSlot(this.previousHotbarSlot);
         mc.getConnection().send(new ServerboundSetCarriedItemPacket(this.previousHotbarSlot));
      }

      this.hotbarSlotSaved = false;
      this.previousHotbarSlot = -1;
   }

   private int findMaceHotbarSlot() {
      for (int index = 0; index < 9; index++) {
         if (mc.player.getInventory().getItem(index).getItem() == Items.MACE) {
            return index;
         }
      }

      return -1;
   }

   private Entity findTarget() {
      double attackRangeValue = this.attackRange.getValue();
      double rangeSqr = attackRangeValue * attackRangeValue;
      Player targetPlayer2 = null;

      for (Player targetPlayer : mc.level.players()) {
         if (targetPlayer != mc.player && targetPlayer.isAlive() && !targetPlayer.isDeadOrDying() && !FlowerClient.FRIEND.isFriend(targetPlayer)) {
            double distanceSqr = mc.player.distanceToSqr(targetPlayer);
            if (distanceSqr <= rangeSqr && this.isBetterTarget(targetPlayer, targetPlayer2)) {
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
            double mobDistanceSqr = mc.player.distanceToSqr(entity);
            if (mobDistanceSqr <= rangeSqr && this.isBetterTarget(entity, entity2)) {
               entity2 = entity;
            }
         }
      }

      return entity2;
   }

   private boolean isBetterTarget(Entity entity, Entity entity2) {
      if (entity2 == null) {
         return true;
      }

      float entityHealth = entity instanceof LivingEntity target ? target.getHealth() + target.getAbsorptionAmount() : 3.4028235e+38F;
      float entity2Health = entity2 instanceof LivingEntity target2 ? target2.getHealth() + target2.getAbsorptionAmount() : 3.4028235e+38F;
      return MaceTargetOrder.prefer(
         this.lowestHealth.getValue(), entityHealth, entity2Health, TargetPriority.compare(entity, entity2), mc.player.distanceToSqr(entity), mc.player.distanceToSqr(entity2)
      );
   }

   @Override
   public String getInfo() {
      return !this.mode.is(MaceGodPlus.Mode.Auto)
         ? MaceTempo.info(null)
         : MaceTempo.info(
            this.decision == null ? this.autoArmorPage.getValue().name() : "Armor" + this.armorPageIndex + " (" + this.protectionPieceCount + "/4) " + (this.decision.allowed() ? this.decision.branch() : "INVALID")
         );
   }

   @Override
   public void onLogout() {
      this.renderTarget = null;
      this.decision = null;
      this.resetTargetCache();
   }

   private SliderSetting[] createLegacyBandSettings(MaceGodPlus.HeightTable heightTable2) {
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

   private String getHealthBandLabel(double angleIn) {
      return this.bandLayout.is(MaceGodPlus.BandLayout.Legacy7)
         ? LegacyMaceHealthBands.label(LegacyMaceHealthBands.index(angleIn))
         : MaceHealthBands.label(MaceHealthBands.index(angleIn));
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

      DebugAttempt(int sequenceNumber, int targetEntityId, int x, long sentTime, float healthBefore) {
         this.sequence = sequenceNumber;
         this.targetId = targetEntityId;
         this.attackerId = x;
         this.sentAt = sentTime;
         this.targetHealthBefore = healthBefore;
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

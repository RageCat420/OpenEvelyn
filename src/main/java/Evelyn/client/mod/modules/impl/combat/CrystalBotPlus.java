package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.EntitySpawnedEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.TotemEvent;
import Evelyn.client.api.utils.combat.TargetPriority;
import Evelyn.client.api.utils.math.DamageUtils;
import Evelyn.client.api.utils.player.EntityPackets;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.InventoryView;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.core.impl.RotationManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.player.SpeedMine;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class CrystalBotPlus extends Module {
   public static CrystalBotPlus INSTANCE;
   private final EnumSetting<CrystalBotPlus.Page> page = this.add(new EnumSetting<>("Page", CrystalBotPlus.Page.General));
   private final BooleanSetting whileMining = this.add(new BooleanSetting("WhileMining", false, () -> this.page.is(CrystalBotPlus.Page.General)));
   private final BooleanSetting multitask = this.add(new BooleanSetting("Multitask", false, () -> this.page.is(CrystalBotPlus.Page.General)));
   private final BooleanSetting instant = this.add(new BooleanSetting("Instant", false, () -> this.page.is(CrystalBotPlus.Page.General)));
   private final EnumSetting<CrystalBotPlus.Sequential> sequential = this.add(
      new EnumSetting<>("Sequential", CrystalBotPlus.Sequential.NONE, () -> this.page.is(CrystalBotPlus.Page.General))
   );
   private final BooleanSetting idPredict = this.add(new BooleanSetting("BreakPredict", false, () -> this.page.is(CrystalBotPlus.Page.General)));
   private final BooleanSetting raytrace = this.add(new BooleanSetting("Raytrace", true, () -> this.page.is(CrystalBotPlus.Page.General)));
   private final BooleanSetting booleanSetting = this.add(new BooleanSetting("Swing", true, () -> this.page.is(CrystalBotPlus.Page.General)));
   private final BooleanSetting disableDeath = this.add(new BooleanSetting("DisableOnDeath", false, () -> this.page.is(CrystalBotPlus.Page.General)));
   private final BooleanSetting debug = this.add(new BooleanSetting("Debug", false, () -> this.page.is(CrystalBotPlus.Page.General)));
   private final SliderSetting targetRange = this.add(
      new SliderSetting(
         "EnemyRange",
         10.0,
         1.0,
         13.0,
         0.1,
         () -> this.page.is(CrystalBotPlus.Page.Target)
      )
   );
   private final BooleanSetting players = this.add(new BooleanSetting("Players", true, () -> this.page.is(CrystalBotPlus.Page.Target)));
   private final BooleanSetting monsters = this.add(new BooleanSetting("Monsters", false, () -> this.page.is(CrystalBotPlus.Page.Target)));
   private final BooleanSetting neutrals = this.add(new BooleanSetting("Neutrals", false, () -> this.page.is(CrystalBotPlus.Page.Target)));
   private final BooleanSetting animals = this.add(new BooleanSetting("Animals", false, () -> this.page.is(CrystalBotPlus.Page.Target)));
   private final BooleanSetting shulkers = this.add(new BooleanSetting("Shulkers", false, () -> this.page.is(CrystalBotPlus.Page.Target)));
   private final SliderSetting breakSpeed = this.add(
      new SliderSetting(
         "BreakSpeed",
         18.0,
         0.1,
         20.0,
         0.1,
         () -> this.page.is(CrystalBotPlus.Page.Break)
      )
   );
   private final SliderSetting attackDelay = this.add(
      new SliderSetting(
         "AttackDelay",
         0.0,
         0.0,
         5.0,
         0.1,
         () -> this.page.is(CrystalBotPlus.Page.Break)
      )
   );
   private final SliderSetting attackFactor = this.add(
      new SliderSetting(
         "AttackFactor",
         1.0,
         1.0,
         3.0,
         1.0,
         () -> this.page.is(CrystalBotPlus.Page.Break) && this.attackDelay.getValue() > 0.0
      )
   );
   private final SliderSetting attackLimit = this.add(
      new SliderSetting(
         "AttackLimit",
         1.5,
         0.5,
         20.0,
         0.5,
         () -> this.page.is(CrystalBotPlus.Page.Break)
      )
   );
   private final BooleanSetting latencyBreakDelay = this.add(new BooleanSetting("BreakDelay", false, () -> this.page.is(CrystalBotPlus.Page.Break)));
   private final SliderSetting breakTimeout = this.add(
      new SliderSetting(
         "BreakTimeout",
         3.0,
         0.0,
         10.0,
         0.1,
         () -> this.page.is(CrystalBotPlus.Page.Break) && this.latencyBreakDelay.getValue()
      )
   );
   private final SliderSetting minTimeout = this.add(
      new SliderSetting(
         "MinTimeout",
         5.0,
         0.0,
         20.0,
         0.1,
         () -> this.page.is(CrystalBotPlus.Page.Break) && this.latencyBreakDelay.getValue()
      )
   );
   private final SliderSetting ticksExisted = this.add(
      new SliderSetting(
         "TicksExisted",
         0.0,
         0.0,
         10.0,
         1.0,
         () -> this.page.is(CrystalBotPlus.Page.Break)
      )
   );
   private final SliderSetting breakRange = this.add(
      new SliderSetting(
         "BreakRange",
         4.0,
         0.1,
         6.0,
         0.1,
         () -> this.page.is(CrystalBotPlus.Page.Break)
      )
   );
   private final SliderSetting maxYOffset = this.add(
      new SliderSetting(
         "MaxYOffset",
         5.0,
         1.0,
         10.0,
         0.1,
         () -> this.page.is(CrystalBotPlus.Page.Break)
      )
   );
   private final SliderSetting breakWallRange = this.add(
      new SliderSetting(
         "BreakWallRange",
         4.0,
         0.1,
         6.0,
         0.1,
         () -> this.page.is(CrystalBotPlus.Page.Break)
      )
   );
   private final EnumSetting<CrystalBotPlus.Swap> antiWeakness = this.add(
      new EnumSetting<>("AntiWeakness", CrystalBotPlus.Swap.OFF, () -> this.page.is(CrystalBotPlus.Page.Break))
   );
   private final SliderSetting swapPenalty = this.add(
      new SliderSetting(
         "SwapPenalty",
         0.0,
         0.0,
         10.0,
         0.1,
         () -> this.page.is(CrystalBotPlus.Page.Break)
      )
   );
   private final BooleanSetting inhibit = this.add(new BooleanSetting("Inhibit", true, () -> this.page.is(CrystalBotPlus.Page.Break)));
   private final BooleanSetting place = this.add(new BooleanSetting("Place", true, () -> this.page.is(CrystalBotPlus.Page.Place)));
   private final SliderSetting placeSpeed = this.add(
      new SliderSetting(
         "PlaceSpeed",
         18.0,
         0.1,
         20.0,
         0.1,
         () -> this.page.is(CrystalBotPlus.Page.Place)
      )
   );
   private final SliderSetting placeRange = this.add(
      new SliderSetting(
         "PlaceRange",
         4.0,
         0.1,
         6.0,
         0.1,
         () -> this.page.is(CrystalBotPlus.Page.Place)
      )
   );
   private final SliderSetting placeWallRange = this.add(
      new SliderSetting(
         "PlaceWallRange",
         4.0,
         0.1,
         6.0,
         0.1,
         () -> this.page.is(CrystalBotPlus.Page.Place)
      )
   );
   private final BooleanSetting placeRangeEye = this.add(new BooleanSetting("PlaceRangeEye", false, () -> this.page.is(CrystalBotPlus.Page.Place)));
   private final BooleanSetting placeRangeCenter = this.add(new BooleanSetting("PlaceRangeCenter", true, () -> this.page.is(CrystalBotPlus.Page.Place)));
   private final EnumSetting<CrystalBotPlus.Swap> autoSwap = this.add(new EnumSetting<>("Swap", CrystalBotPlus.Swap.OFF, () -> this.page.is(CrystalBotPlus.Page.Place)));
   private final BooleanSetting booleanSetting2 = this.add(new BooleanSetting("AntiSurround", false, () -> this.page.is(CrystalBotPlus.Page.Place)));
   private final EnumSetting<CrystalBotPlus.ForcePlace> preventReplace = this.add(
      new EnumSetting<>("PreventReplace", CrystalBotPlus.ForcePlace.NONE, () -> this.page.is(CrystalBotPlus.Page.Place))
   );
   private final BooleanSetting strict = this.add(new BooleanSetting("Strict", false, () -> this.page.is(CrystalBotPlus.Page.Place)));
   private final BooleanSetting strictDirection = this.add(new BooleanSetting("StrictDirection", false, () -> this.page.is(CrystalBotPlus.Page.Place)));
   private final EnumSetting<CrystalBotPlus.Placements> placements = this.add(
      new EnumSetting<>("Placements", CrystalBotPlus.Placements.NATIVE, () -> this.page.is(CrystalBotPlus.Page.Place))
   );
   private final SliderSetting minDamage = this.add(
      new SliderSetting(
         "MinDamage",
         4.0,
         1.0,
         10.0,
         0.1,
         () -> this.page.is(CrystalBotPlus.Page.Damage)
      )
   );
   private final SliderSetting maxLocalDamage = this.add(
      new SliderSetting(
         "MaxLocalDamage",
         12.0,
         4.0,
         20.0,
         0.1,
         () -> this.page.is(CrystalBotPlus.Page.Damage)
      )
   );
   private final BooleanSetting assumeArmor = this.add(new BooleanSetting("AssumeBestArmor", false, () -> this.page.is(CrystalBotPlus.Page.Damage)));
   private final BooleanSetting armorBreaker = this.add(new BooleanSetting("ArmorBreaker", true, () -> this.page.is(CrystalBotPlus.Page.Damage)));
   private final SliderSetting armorScale = this.add(
      new SliderSetting(
         "ArmorScale",
         5.0,
         1.0,
         20.0,
         0.1,
         () -> this.page.is(CrystalBotPlus.Page.Damage) && this.armorBreaker.getValue()
      )
   );
   private final SliderSetting lethalMultiplier = this.add(
      new SliderSetting(
         "LethalMultiplier",
         1.5,
         0.0,
         4.0,
         0.1,
         () -> this.page.is(CrystalBotPlus.Page.Damage)
      )
   );
   private final BooleanSetting antiTotem = this.add(new BooleanSetting("Lethal-Totem", false, () -> this.page.is(CrystalBotPlus.Page.Damage)));
   private final BooleanSetting lethalDamageTick = this.add(new BooleanSetting("Lethal-DamageTick", false, () -> this.page.is(CrystalBotPlus.Page.Damage)));
   private final BooleanSetting safety = this.add(new BooleanSetting("Safety", true, () -> this.page.is(CrystalBotPlus.Page.Damage)));
   private final BooleanSetting safetyOverride = this.add(new BooleanSetting("SafetyOverride", false, () -> this.page.is(CrystalBotPlus.Page.Damage)));
   private final BooleanSetting blockDestruction = this.add(new BooleanSetting("BlockDestruction", false, () -> this.page.is(CrystalBotPlus.Page.Damage)));
   private final BooleanSetting selfExtrapolate = this.add(new BooleanSetting("SelfExtrapolate", false, () -> this.page.is(CrystalBotPlus.Page.Damage)));
   private final SliderSetting extrapolateTicks = this.add(
      new SliderSetting(
         "ExtrapolationTicks",
         0.0,
         0.0,
         10.0,
         1.0,
         () -> this.page.is(CrystalBotPlus.Page.Damage)
      )
   );
   private final BooleanSetting rotate = this.add(new BooleanSetting("Rotate", false, () -> this.page.is(CrystalBotPlus.Page.Rotation)));
   private final EnumSetting<CrystalBotPlus.Rotate> yawStep = this.add(
      new EnumSetting<>("YawStep", CrystalBotPlus.Rotate.OFF, () -> this.page.is(CrystalBotPlus.Page.Rotation) && this.rotate.getValue())
   );
   private final SliderSetting yawLimit = this.add(
      new SliderSetting(
         "YawStep-Limit",
         180.0,
         1.0,
         180.0,
         1.0,
         () -> this.page.is(CrystalBotPlus.Page.Rotation) && this.rotate.getValue() && !this.yawStep.is(CrystalBotPlus.Rotate.OFF)
      )
   );
   private final BooleanSetting render = this.add(new BooleanSetting("Render", true, () -> this.page.is(CrystalBotPlus.Page.Render)));
   private final BooleanSetting renderDamage = this.add(new BooleanSetting("Debug-Damage", false, () -> this.page.is(CrystalBotPlus.Page.Render)));
   private final Map<Integer, Long> attackSentTimes = new HashMap<>();
   private final Map<Integer, Integer> attackCounts = new HashMap<>();
   private final Map<BlockPos, Long> placeTimestamps = new HashMap<>();
   private final Map<UUID, Long> totemTimes = new HashMap<>();
   private final Deque<Long> latencySamples = new ArrayDeque<>();
   private final ConcurrentLinkedQueue<CrystalBotPlus.Ack> pendingAcks = new ConcurrentLinkedQueue<>();
   private long lastAttackTime;
   private long lastPlaceTime;
   private long lastSlotSwapTime;
   private long lastNormalSwapTime;
   private long lastLatencySampleTime;
   private int maxCrystalEntityId;
   private Vec3 at;
   private CrystalBotPlus.DamageData<EndCrystal> bestBreak;
   private CrystalBotPlus.DamageData<BlockPos> bestPlace;
   private BlockPos renderPlacePos;
   private float currentPlaceDamage;

   public CrystalBotPlus() {
      super("CrystalBot+", Module.Category.Combat);
      this.setChinese("水晶光环+");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      this.resetState();
   }

   @Override
   public void onDisable() {
      this.resetState();
   }

   private void resetState() {
      this.attackSentTimes.clear();
      this.attackCounts.clear();
      this.placeTimestamps.clear();
      this.latencySamples.clear();
      this.pendingAcks.clear();
      this.totemTimes.clear();
      this.bestBreak = null;
      this.bestPlace = null;
      this.renderPlacePos = null;
      this.at = null;
      this.maxCrystalEntityId = 0;
      this.lastAttackTime = this.lastPlaceTime = this.lastSlotSwapTime = this.lastNormalSwapTime = this.lastLatencySampleTime = 0L;
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost() && !nullCheck() && mc.getConnection() != null) {
         if (this.disableDeath.getValue() && !mc.player.isAlive()) {
            this.disable();
         } else {
            this.processAcks();
            this.cleanupExpiredEntries();
            if (!mc.player.isSpectator() && (this.multitask.getValue() || !mc.player.isUsingItem()) && (this.whileMining.getValue() || !mc.gameMode.isDestroying()) && !this.isSilentMiningActive()) {
               ArrayList<Entity> entities = new ArrayList<>();
               mc.level.entitiesForRendering().forEach(entities::add);
               List<BlockPos> blocks = this.place.getValue() ? this.collectPlacePositions() : List.of();
               this.bestPlace = this.place.getValue() ? this.findBestPlace(blocks, entities) : null;
               this.bestBreak = this.findBestBreak(entities);
               if (this.bestBreak == null && this.bestPlace != null) {
                  EndCrystal blocking = this.getCrystalAt(this.bestPlace.base());
                  if (blocking != null) {
                     float self = this.calcExplosionDamage(mc.player, blocking.position(), this.selfExtrapolate.getValue());
                     if (!this.isSelfDamageDangerous(self)) {
                        this.bestBreak = new CrystalBotPlus.DamageData<>(blocking, this.bestPlace.target(), this.bestPlace.damage(), self, blocking.blockPosition().below(), false);
                     }
                  }
               }

               this.at = this.bestBreak != null
                  ? this.bestBreak.value().position()
                  : (
                     this.bestPlace != null
                        ? Vec3.atCenterOf(this.bestPlace.base())
                           .add(0.0, 0.5, 0.0)
                        : null
                  );
               if (!this.rotate.getValue() || this.at == null || this.rotateTo(this.at)) {
                  long now = System.currentTimeMillis();
                  InteractionHand hand = this.findCrystalHand();
                  long effectiveBreakDelay = this.attackDelay.getValue() > 0.0
                     ? (long)(
                        this.attackDelay.getValue()
                           * 50.0
                           / Math.max(1.0, this.attackFactor.getValue())
                     )
                     : this.getBreakDelay();
                  if (this.bestBreak != null && now - this.lastAttackTime >= effectiveBreakDelay) {
                     this.attackCrystal(this.bestBreak.value(), hand);
                  }

                  if (this.bestPlace != null && now - this.lastPlaceTime >= this.speedToDelay(this.placeSpeed.getValue())) {
                     this.placeCrystal(this.bestPlace.base(), hand);
                  }

                  this.renderPlacePos = this.bestPlace == null ? null : this.bestPlace.base();
                  this.currentPlaceDamage = this.bestPlace == null ? 0.0F : this.bestPlace.damage();
               }
            }
         }
      }
   }

   @EventListener
   public void onEntitySpawn(EntitySpawnedEvent event) {
      if (!nullCheck() && event.getEntity() instanceof EndCrystal crystal) {
         this.maxCrystalEntityId = Math.max(this.maxCrystalEntityId, crystal.getId());
         BlockPos pos = crystal.blockPosition().below();
         Long submitted = this.placeTimestamps.remove(pos);
         if (this.instant.getValue() && submitted != null && crystal.isAlive()) {
            if (System.currentTimeMillis() - submitted <= 2000L && !this.isOutOfBreakRange(crystal.position())) {
               this.sendAttackPacket(crystal.getId(), this.findCrystalHand());
               this.lastAttackTime = System.currentTimeMillis();
               if (this.sequential.is(CrystalBotPlus.Sequential.NORMAL)) {
                  this.placeBestCrystal();
               }
            }
         }
      }
   }

   @EventListener
   public void onReceive(PacketEvent.Receive event) {
      if (event.getPacket() instanceof ClientboundRemoveEntitiesPacket destroy) {
         this.pendingAcks.add(new CrystalBotPlus.Ack(destroy.getEntityIds().toIntArray(), null));
      } else if (event.getPacket() instanceof ClientboundExplodePacket explosion) {
         this.pendingAcks.add(new CrystalBotPlus.Ack(null, new Vec3(explosion.center().x, explosion.center().y, explosion.center().z)));
      }
   }

   @EventListener
   public void onSend(PacketEvent.Send event) {
      if (event.getPacket() instanceof ServerboundSetCarriedItemPacket) {
         this.lastSlotSwapTime = System.currentTimeMillis();
      }
   }

   @EventListener
   public void onTotem(TotemEvent event) {
      if (event.getPlayer() != null) {
         this.totemTimes.put(event.getPlayer().getUUID(), System.currentTimeMillis());
      }
   }

   @Override
   public void onRender3D(PoseStack matrices) {
      if (this.render.getValue() && this.renderPlacePos != null) {
         Render3DUtil.drawBox(matrices, new AABB(this.renderPlacePos), new Color(180, 100, 255, 220));
         Render3DUtil.drawFill(matrices, new AABB(this.renderPlacePos), new Color(180, 100, 255, 65));
      }
   }

   @Override
   public String getInfo() {
      return !this.debug.getValue() ? null : String.format("P %.1f B %.1f L %d", this.currentPlaceDamage, this.bestBreak == null ? 0.0F : this.bestBreak.damage(), this.getAverageLatency());
   }

   private List<BlockPos> collectPlacePositions() {
      Vec3 center = this.placeRangeEye.getValue() ? mc.player.getEyePosition() : mc.player.position();
      int radius = (int)Math.ceil(this.placeRange.getValue() + 1.0);
      BlockPos origin = BlockPos.containing(center);
      List<BlockPos> result = new ArrayList<>();

      for (int x = -radius; x <= radius; x++) {
         for (int y = -radius; y <= radius; y++) {
            for (int z = -radius; z <= radius; z++) {
               BlockPos pos = origin.offset(x, y, z);
               if (center.distanceToSqr(Vec3.atCenterOf(pos))
                  <= (radius + 0.5) * (radius + 0.5)) {
                  result.add(pos);
               }
            }
         }
      }

      return result;
   }

   private CrystalBotPlus.DamageData<EndCrystal> findBestBreak(List<Entity> entities) {
      CrystalBotPlus.DamageData<EndCrystal> best = null;
      CrystalBotPlus.DamageData<EndCrystal> antiSurroundBest = null;

      for (Entity entity : entities) {
         if (entity instanceof EndCrystal crystal
            && crystal.isAlive()
            && crystal.tickCount >= this.ticksExisted.getValueInt()
            && !this.isOutOfBreakRange(crystal.position())
            && (!this.inhibit.getValue() || !this.isInhibited(crystal.getId()))
            && !(this.attackCounts.getOrDefault(crystal.getId(), 0).intValue() > this.attackLimit.getValue() * 10.0)) {
            float self = this.calcExplosionDamage(mc.player, crystal.position(), this.selfExtrapolate.getValue());
            boolean dangerous = this.isSelfDamageDangerous(self);
            if (!dangerous || this.safetyOverride.getValue()) {
               for (Entity candidate : entities) {
                  if (candidate instanceof LivingEntity target
                     && this.isValidTarget(target)
                     && !(candidate.distanceToSqr(crystal) > 144.0)
                     && !(mc.player.distanceToSqr(candidate) > this.targetRange.getValue() * this.targetRange.getValue())) {
                     float dealt = this.calcExplosionDamage(target, crystal.position(), true);
                     if (!dangerous || !(dealt < this.getTotalHealth(target) + 0.5)) {
                        boolean mined = this.booleanSetting2.getValue() && this.isTargetMiningBase(target, crystal.blockPosition().below());
                        CrystalBotPlus.DamageData<EndCrystal> data = new CrystalBotPlus.DamageData<>(
                           crystal, target, dealt, self, crystal.blockPosition().below(), mined
                        );
                        if (dealt >= this.getDamageThreshold(target, dealt)
                           && (
                              best == null
                                 || TargetPriority.compare(target, best.target()) < 0
                                 || TargetPriority.compare(target, best.target()) == 0 && dealt > best.damage()
                           )) {
                           best = data;
                        }

                        if (mined
                           && (
                              antiSurroundBest == null
                                 || TargetPriority.compare(target, antiSurroundBest.target()) < 0
                                 || TargetPriority.compare(target, antiSurroundBest.target()) == 0
                                    && mc.player.distanceToSqr(crystal) < mc.player.distanceToSqr((Entity)antiSurroundBest.value())
                           )) {
                           antiSurroundBest = data;
                        }
                     }
                  }
               }
            }
         }
      }

      return best != null && best.damage() >= this.getDamageThreshold(best.target(), best.damage()) ? best : antiSurroundBest;
   }

   private CrystalBotPlus.DamageData<BlockPos> findBestPlace(List<BlockPos> blocks, List<Entity> entities) {
      CrystalBotPlus.DamageData<BlockPos> best = null;
      CrystalBotPlus.DamageData<BlockPos> antiSurroundBest = null;

      for (BlockPos base : blocks) {
         if (this.canPlaceCrystal(base) && !this.isOutOfPlaceRange(base)) {
            Vec3 explosion = new Vec3(
               base.getX() + 0.5,
               base.getY() + 1.0,
               base.getZ() + 0.5
            );
            float self = this.calcExplosionDamage(mc.player, explosion, this.selfExtrapolate.getValue());
            boolean dangerous = this.isSelfDamageDangerous(self);
            if (!dangerous || this.safetyOverride.getValue()) {
               for (Entity candidate : entities) {
                  if (candidate instanceof LivingEntity target
                     && this.isValidTarget(target)
                     && !(candidate.distanceToSqr(Vec3.atCenterOf(base)) > 144.0)
                     && !(mc.player.distanceToSqr(candidate) > this.targetRange.getValue() * this.targetRange.getValue())) {
                     float dealt = this.calcExplosionDamage(target, explosion, true);
                     if (!dangerous || !(dealt < this.getTotalHealth(target) + 0.5)) {
                        boolean mined = this.booleanSetting2.getValue() && this.isTargetMiningBase(target, base);
                        CrystalBotPlus.DamageData<BlockPos> data = new CrystalBotPlus.DamageData<>(base, target, dealt, self, base, mined);
                        if (dealt >= this.getDamageThreshold(target, dealt)
                           && (
                              best == null
                                 || TargetPriority.compare(target, best.target()) < 0
                                 || TargetPriority.compare(target, best.target()) == 0 && dealt > best.damage()
                           )) {
                           best = data;
                        }

                        if (mined
                           && (
                              antiSurroundBest == null
                                 || TargetPriority.compare(target, antiSurroundBest.target()) < 0
                                 || TargetPriority.compare(target, antiSurroundBest.target()) == 0
                                    && mc.player.distanceToSqr(Vec3.atCenterOf(base)) < mc.player.distanceToSqr(Vec3.atCenterOf(antiSurroundBest.base()))
                           )) {
                           antiSurroundBest = data;
                        }
                     }
                  }
               }
            }
         }
      }

      return best != null && best.damage() >= this.getDamageThreshold(best.target(), best.damage()) ? best : antiSurroundBest;
   }

   private boolean isValidTarget(LivingEntity entity) {
      if (entity == mc.player || !entity.isAlive()) {
         return false;
      } else if (entity instanceof Player player) {
         return this.players.getValue() && !FlowerClient.FRIEND.isFriend(player);
      } else if (entity instanceof Monster) {
         return this.monsters.getValue();
      } else {
         return entity instanceof AgeableMob ? this.animals.getValue() : this.neutrals.getValue();
      }
   }

   private float calcExplosionDamage(LivingEntity target, Vec3 explosion, boolean predict) {
      int ticks = predict ? this.extrapolateTicks.getValueInt() : 0;
      Vec3 predicted = target.position().add(target.getDeltaMovement().scale(ticks));
      AABB box = target.getBoundingBox().move(predicted.subtract(target.position()));
      DamageUtils.RaycastFactory raycastFactory = this.blockDestruction.getValue()
         ? DamageUtils.HIT_FACTORY
         : (context, blockPos) -> mc.level.getBlockState(blockPos).getCollisionShape(mc.level, blockPos).clip(context.start(), context.end(), blockPos);
      float result = DamageUtils.explosionDamage(target, predicted, box, explosion, 12.0F, raycastFactory);
      if (this.assumeArmor.getValue() && target instanceof Player) {
         int protection = Math.min(20, DamageUtils.getProtectionAmount(InventoryView.armor(target)));
         if (protection < 20) {
            result *= 0.2F / (1.0F - protection / 25.0F);
         }
      }

      return result;
   }

   private float getTotalHealth(LivingEntity entity) {
      return entity.getHealth() + entity.getAbsorptionAmount();
   }

   private boolean isSelfDamageDangerous(float selfDamage) {
      return mc.player.isCreative()
         ? false
         : selfDamage > this.maxLocalDamage.getValue() || this.safety.getValue() && selfDamage >= this.getTotalHealth(mc.player) + 0.5F;
   }

   private float getDamageThreshold(LivingEntity target, float dealt) {
      if (target == null) {
         return this.minDamage.getValueFloat();
      } else {
         return this.isLethal(target, dealt) ? 2.0F : this.minDamage.getValueFloat();
      }
   }

   private boolean isLethal(LivingEntity target, float dealt) {
      if (this.lethalDamageTick.getValue() && System.currentTimeMillis() - this.lastAttackTime >= 500L) {
         return true;
      } else if (this.antiTotem.getValue()
         && target instanceof Player player
         && this.getTotalHealth(player) <= 2.0F
         && this.getTotalHealth(player) - dealt < 0.5F
         && System.currentTimeMillis() - this.totemTimes.getOrDefault(player.getUUID(), 0L) <= 500L) {
         return true;
      } else {
         if (dealt * (1.0 + this.lethalMultiplier.getValue()) >= this.getTotalHealth(target) + 0.5F) {
            return true;
         }

         if (this.armorBreaker.getValue()) {
            for (ItemStack stack : InventoryView.armor(target)) {
               if (!stack.isEmpty()
                  && stack.getMaxDamage() > 0
                  && (stack.getMaxDamage() - stack.getDamageValue()) * 100.0F / stack.getMaxDamage() < this.armorScale.getValue()) {
                  return true;
               }
            }
         }

         if (this.shulkers.getValue() && target instanceof Player) {
            BlockPos feet = target.blockPosition();

            for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-3, -3, -3), feet.offset(3, 3, 3))) {
               if (mc.level.getBlockState(pos).getBlock() instanceof ShulkerBoxBlock) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   private boolean isTargetMiningBase(LivingEntity target, BlockPos base) {
      if (!(target instanceof Player)) {
         return false;
      }

      BlockPos feet = target.blockPosition();

      for (Direction side : Plane.HORIZONTAL) {
         BlockPos mined = feet.relative(side);
         if (FlowerClient.BREAK.isMining(mined)) {
            for (Direction around : Direction.values()) {
               if (mined.relative(around).below().equals(base)) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   private boolean isOutOfBreakRange(Vec3 pos) {
      Vec3 eye = mc.player.getEyePosition();
      double distanceSq = eye.distanceToSqr(pos);
      return !(distanceSq > this.breakRange.getValue() * this.breakRange.getValue()) && !(Math.abs(pos.y - mc.player.getY()) > this.maxYOffset.getValue())
         ? !this.hasClearLineOfSight(pos) && distanceSq > this.breakWallRange.getValue() * this.breakWallRange.getValue()
         : true;
   }

   private boolean isOutOfPlaceRange(BlockPos base) {
      Vec3 origin = this.placeRangeEye.getValue() ? mc.player.getEyePosition() : mc.player.position();
      Vec3 destination = this.placeRangeCenter.getValue() ? Vec3.atCenterOf(base) : Vec3.atLowerCornerOf(base);
      double distanceSq = origin.distanceToSqr(destination);
      if (distanceSq > this.placeRange.getValue() * this.placeRange.getValue()) {
         return true;
      }

      boolean blocked = !this.hasClearLineOfSight(Vec3.atCenterOf(base.above()));
      return !blocked || this.raytrace.getValue() && !(distanceSq > this.placeWallRange.getValue() * this.placeWallRange.getValue())
         ? this.strict.getValue() && distanceSq > (blocked ? this.breakWallRange.getValue() * this.breakWallRange.getValue() : this.breakRange.getValue() * this.breakRange.getValue())
         : true;
   }

   private boolean hasClearLineOfSight(Vec3 pos) {
      BlockHitResult hit = mc.level.clip(new ClipContext(mc.player.getEyePosition(), pos, Block.COLLIDER, Fluid.NONE, mc.player));
      return hit.getType() == Type.MISS;
   }

   public boolean canPlaceCrystal(BlockPos base) {
      if (mc.level != null && base != null) {
         if (!mc.level.getBlockState(base).is(Blocks.OBSIDIAN) && !mc.level.getBlockState(base).is(Blocks.BEDROCK)) {
            return false;
         }

         BlockPos air = base.above();
         if (!mc.level.isEmptyBlock(air) && !mc.level.getBlockState(air).is(Blocks.FIRE)) {
            return false;
         }

         if (this.placements.is(CrystalBotPlus.Placements.PROTOCOL) && !mc.level.isEmptyBlock(air.above())) {
            return false;
         }

         AABB box = new AABB(air.getX(), air.getY(), air.getZ(), air.getX() + 1, air.getY() + 2, air.getZ() + 1);

         for (Entity entity : mc.level.getEntities((Entity)null, box)) {
            if (entity.isAlive() && !(entity instanceof ExperienceOrb)) {
               if (entity instanceof EndCrystal crystal) {
                  if (this.isOutOfBreakRange(crystal.position())
                     || this.attackCounts.getOrDefault(crystal.getId(), 0).intValue() > this.attackLimit.getValue() * 10.0) {
                     return false;
                  }
               } else if (!(entity instanceof ItemEntity) || this.preventReplace.is(CrystalBotPlus.ForcePlace.NONE) || entity.tickCount > 10) {
                  return false;
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private EndCrystal getCrystalAt(BlockPos base) {
      for (Entity entity : mc.level.getEntities((Entity)null, new AABB(base.above()))) {
         if (entity instanceof EndCrystal crystal && crystal.isAlive()) {
            return crystal;
         }
      }

      return null;
   }

   private boolean rotateTo(Vec3 target) {
      if (FlowerClient.ROTATION == null) {
         return true;
      }

      if (!this.yawStep.is(CrystalBotPlus.Rotate.OFF) && (!this.yawStep.is(CrystalBotPlus.Rotate.SEMI) || this.bestBreak != null)) {
         float[] desired = RotationManager.getRotation(target);
         float serverYaw = FlowerClient.ROTATION.lastYaw;
         float diff = Mth.wrapDegrees(desired[0] - serverYaw);
         float limit = this.yawLimit.getValueFloat();
         if (Math.abs(diff) > limit) {
            FlowerClient.ROTATION.snapAt(serverYaw + Math.copySign(limit, diff), desired[1]);
            return false;
         } else {
            FlowerClient.ROTATION.snapAt(desired[0], desired[1]);
            return true;
         }
      } else {
         FlowerClient.ROTATION.lookAt(target);
         return true;
      }
   }

   private boolean attackCrystal(EndCrystal crystal, InteractionHand hand) {
      if (crystal != null && crystal.isAlive() && !this.isOutOfBreakRange(crystal.position())) {
         long now = System.currentTimeMillis();
         if (now - this.lastSlotSwapTime < this.swapPenalty.getValue() * 25.0) {
            return false;
         }

         if (!this.whileMining.getValue() && mc.gameMode.isDestroying()) {
            return false;
         }

         if (!this.multitask.getValue() && mc.player.isUsingItem()) {
            return false;
         }

         boolean weak = mc.player.hasEffect(MobEffects.WEAKNESS)
            && (
               !mc.player.hasEffect(MobEffects.STRENGTH)
                  || mc.player.getEffect(MobEffects.WEAKNESS).getAmplifier() > mc.player.getEffect(MobEffects.STRENGTH).getAmplifier()
            );
         int weapon = weak && !this.antiWeakness.is(CrystalBotPlus.Swap.OFF) ? this.findWeaponSlot() : -1;
         int oldSlot = mc.player.getInventory().getSelectedSlot();
         boolean swapped = weapon >= 0 && weapon != oldSlot && (this.antiWeakness.getValue() != CrystalBotPlus.Swap.NORMAL || now - this.lastNormalSwapTime >= 500L);
         if (swapped) {
            this.swapToSlot(weapon, this.antiWeakness.getValue(), oldSlot);
         }

         this.sendAttackPacket(crystal.getId(), weak && weapon >= 0 ? InteractionHand.MAIN_HAND : hand);
         if (swapped) {
            this.restoreSlot(weapon, this.antiWeakness.getValue(), oldSlot);
         }

         this.lastAttackTime = now;
         if (this.sequential.is(CrystalBotPlus.Sequential.STRICT)) {
            this.placeBestCrystal();
         }

         return true;
      } else {
         return false;
      }
   }

   private void sendAttackPacket(int id, InteractionHand hand) {
      EndCrystal dummy = new EndCrystal(mc.level, 0.0, 0.0, 0.0);
      dummy.setId(id);
      mc.getConnection().send(EntityPackets.attack(dummy, mc.player.isShiftKeyDown()));
      this.swingHand(hand == null ? InteractionHand.MAIN_HAND : hand);
      this.attackSentTimes.put(id, System.currentTimeMillis());
      this.attackCounts.merge(id, 1, Integer::sum);
   }

   private void placeBestCrystal() {
      if (this.bestPlace != null && this.place.getValue()) {
         this.placeCrystal(this.bestPlace.base(), this.findCrystalHand());
      }
   }

   private boolean placeCrystal(BlockPos base, InteractionHand hand) {
      if (base != null
         && this.canPlaceCrystal(base)
         && !this.isOutOfPlaceRange(base)
         && (this.whileMining.getValue() || !mc.gameMode.isDestroying())
         && (this.multitask.getValue() || !mc.player.isUsingItem())) {
         Direction side = this.getPlaceDirection(base);
         Vec3 hit = Vec3.atCenterOf(base).add(0.0, 0.5, 0.0);
         BlockHitResult result = new BlockHitResult(hit, side, base, false);
         int oldSlot = mc.player.getInventory().getSelectedSlot();
         int crystalSlot = -1;
         boolean swapped = false;
         InteractionHand useHand = hand;
         if (useHand == null) {
            if (this.autoSwap.is(CrystalBotPlus.Swap.OFF)) {
               return false;
            }

            crystalSlot = this.findCrystalSlot();
            if (crystalSlot < 0 || this.autoSwap.is(CrystalBotPlus.Swap.NORMAL) && System.currentTimeMillis() - this.lastNormalSwapTime < 500L) {
               return false;
            }

            swapped = crystalSlot != oldSlot;
            if (swapped) {
               this.swapToSlot(crystalSlot, this.autoSwap.getValue(), oldSlot);
            }

            useHand = InteractionHand.MAIN_HAND;
         }

         InteractionHand packetHand = useHand;
         Module.sendSequencedPacket(id -> new ServerboundUseItemOnPacket(packetHand, result, id));
         this.swingHand(packetHand);
         long now = System.currentTimeMillis();
         this.placeTimestamps.put(base.immutable(), now);
         this.lastPlaceTime = now;
         if (swapped) {
            this.restoreSlot(crystalSlot, this.autoSwap.getValue(), oldSlot);
         }

         if (this.idPredict.getValue()) {
            this.predictAttack();
         }

         return true;
      } else {
         return false;
      }
   }

   private Direction getPlaceDirection(BlockPos base) {
      if (this.strictDirection.getValue() && !(mc.player.getY() >= base.getY())) {
         BlockHitResult result = mc.level.clip(new ClipContext(mc.player.getEyePosition(), Vec3.atCenterOf(base), Block.OUTLINE, Fluid.NONE, mc.player));
         return result.getType() == Type.BLOCK && result.getBlockPos().equals(base) ? result.getDirection() : Direction.UP;
      } else {
         return Direction.UP;
      }
   }

   private void predictAttack() {
      if (this.maxCrystalEntityId > 0) {
         int id = this.maxCrystalEntityId + 1;
         if (!this.attackSentTimes.containsKey(id) && mc.level.getEntity(id) == null) {
            this.sendAttackPacket(id, InteractionHand.MAIN_HAND);
         }
      }
   }

   private void swingHand(InteractionHand hand) {
      if (this.booleanSetting.getValue()) {
         mc.player.swing(hand);
      } else {
         mc.getConnection().send(new ServerboundSwingPacket(hand));
      }
   }

   private InteractionHand findCrystalHand() {
      if (mc.player.getOffhandItem().is(Items.END_CRYSTAL)) {
         return InteractionHand.OFF_HAND;
      } else {
         return mc.player.getMainHandItem().is(Items.END_CRYSTAL) ? InteractionHand.MAIN_HAND : null;
      }
   }

   private int findCrystalSlot() {
      for (int i = 0; i < 9; i++) {
         if (mc.player.getInventory().getItem(i).is(Items.END_CRYSTAL)) {
            return i;
         }
      }

      return -1;
   }

   private int findWeaponSlot() {
      for (int i = 0; i < 9; i++) {
         ItemStack stack = mc.player.getInventory().getItem(i);
         if (stack.getItem().builtInRegistryHolder().is(ItemTags.SWORDS)
            || stack.getItem() instanceof AxeItem
            || stack.getItem().builtInRegistryHolder().is(ItemTags.PICKAXES)) {
            return i;
         }
      }

      return -1;
   }

   private void swapToSlot(int slot, CrystalBotPlus.Swap mode, int oldSlot) {
      if (mode == CrystalBotPlus.Swap.SILENT_ALT) {
         mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, slot + 36, oldSlot, ContainerInput.SWAP, mc.player);
      } else if (mode == CrystalBotPlus.Swap.SILENT) {
         mc.getConnection().send(new ServerboundSetCarriedItemPacket(slot));
      } else if (mode == CrystalBotPlus.Swap.NORMAL) {
         InventoryUtil.switchToSlot(slot);
         this.lastNormalSwapTime = System.currentTimeMillis();
      }
   }

   private void restoreSlot(int slot, CrystalBotPlus.Swap mode, int oldSlot) {
      if (mode == CrystalBotPlus.Swap.SILENT_ALT) {
         mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, slot + 36, oldSlot, ContainerInput.SWAP, mc.player);
      } else if (mode == CrystalBotPlus.Swap.SILENT) {
         mc.getConnection().send(new ServerboundSetCarriedItemPacket(oldSlot));
      }
   }

   private void processAcks() {
      CrystalBotPlus.Ack ack;
      while ((ack = this.pendingAcks.poll()) != null) {
         if (ack.ids() != null) {
            for (int id : ack.ids()) {
               this.recordCrystalRemoved(id);
            }
         }

         if (ack.explosion() != null) {
            Vec3 center = ack.explosion();

            for (Entity entity : mc.level.entitiesForRendering()) {
               if (entity instanceof EndCrystal && entity.distanceToSqr(center) < 144.0) {
                  this.recordCrystalRemoved(entity.getId());
               }
            }
         }
      }
   }

   private void recordCrystalRemoved(int id) {
      Long sent = this.attackSentTimes.remove(id);
      this.attackCounts.remove(id);
      if (sent != null) {
         long duration = Math.max(0L, System.currentTimeMillis() - sent);
         this.latencySamples.addLast(duration);

         while (this.latencySamples.size() > 20) {
            this.latencySamples.removeFirst();
         }

         this.lastLatencySampleTime = System.currentTimeMillis();
      }
   }

   private boolean isInhibited(int id) {
      Long sent = this.attackSentTimes.get(id);
      return sent != null && System.currentTimeMillis() - sent < Math.max(100L, this.getBreakDelay() + 100L);
   }

   private void cleanupExpiredEntries() {
      long now = System.currentTimeMillis();
      this.attackSentTimes.entrySet().removeIf(entry -> now - entry.getValue() > 3000L);
      this.placeTimestamps.entrySet().removeIf(entry -> now - entry.getValue() > 3000L);
      this.totemTimes.entrySet().removeIf(entry -> now - entry.getValue() > 1000L);
      if (this.attackCounts.size() > 512) {
         this.attackCounts.clear();
      }
   }

   private int getAverageLatency() {
      if (this.latencySamples.isEmpty()) {
         return 0;
      }

      long sum = 0L;

      for (long latency : this.latencySamples) {
         sum += latency;
      }

      return (int)(sum / this.latencySamples.size());
   }

   private long getBreakDelay() {
      return !this.latencyBreakDelay.getValue()
         ? this.speedToDelay(this.breakSpeed.getValue())
         : Math.max(
            (long)(this.minTimeout.getValue() * 50.0),
            (long)(this.getAverageLatency() + this.breakTimeout.getValue() * 50.0)
         );
   }

   private long speedToDelay(double speed) {
      return Math.max(0L, (long)(1000.0 - speed * 50.0));
   }

   private boolean isSilentMiningActive() {
      return (this.autoSwap.is(CrystalBotPlus.Swap.SILENT) || this.autoSwap.is(CrystalBotPlus.Swap.SILENT_ALT))
         && SpeedMine.INSTANCE != null
         && SpeedMine.INSTANCE.isOn()
         && SpeedMine.isPacketMiningActive();
   }

   public BlockPos getPlacePos() {
      return this.bestPlace == null ? null : this.bestPlace.base().above();
   }

   public float getCurrentDamage() {
      return this.currentPlaceDamage;
   }

   public void resetBreakTimer() {
      this.lastAttackTime = System.currentTimeMillis();
   }

   public void setTick() {
      this.lastAttackTime = 0L;
   }

   public boolean shouldPreForcePlace() {
      return this.preventReplace.is(CrystalBotPlus.ForcePlace.PRE);
   }

   public ItemStack getSpoofItem() {
      return null;
   }

   @Override
   public String flowerConfigClassId() {
      return "CrystalBotPlus";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.page == setting) {
         return "page";
      } else if (this.whileMining == setting) {
         return "whileMining";
      } else if (this.multitask == setting) {
         return "multitask";
      } else if (this.instant == setting) {
         return "instant";
      } else if (this.sequential == setting) {
         return "sequential";
      } else if (this.idPredict == setting) {
         return "idPredict";
      } else if (this.raytrace == setting) {
         return "raytrace";
      } else if (this.booleanSetting == setting) {
         return "swing";
      } else if (this.disableDeath == setting) {
         return "disableDeath";
      } else if (this.debug == setting) {
         return "debug";
      } else if (this.targetRange == setting) {
         return "targetRange";
      } else if (this.players == setting) {
         return "players";
      } else if (this.monsters == setting) {
         return "monsters";
      } else if (this.neutrals == setting) {
         return "neutrals";
      } else if (this.animals == setting) {
         return "animals";
      } else if (this.shulkers == setting) {
         return "shulkers";
      } else if (this.breakSpeed == setting) {
         return "breakSpeed";
      } else if (this.attackDelay == setting) {
         return "attackDelay";
      } else if (this.attackFactor == setting) {
         return "attackFactor";
      } else if (this.attackLimit == setting) {
         return "attackLimit";
      } else if (this.latencyBreakDelay == setting) {
         return "latencyBreakDelay";
      } else if (this.breakTimeout == setting) {
         return "breakTimeout";
      } else if (this.minTimeout == setting) {
         return "minTimeout";
      } else if (this.ticksExisted == setting) {
         return "ticksExisted";
      } else if (this.breakRange == setting) {
         return "breakRange";
      } else if (this.maxYOffset == setting) {
         return "maxYOffset";
      } else if (this.breakWallRange == setting) {
         return "breakWallRange";
      } else if (this.antiWeakness == setting) {
         return "antiWeakness";
      } else if (this.swapPenalty == setting) {
         return "swapPenalty";
      } else if (this.inhibit == setting) {
         return "inhibit";
      } else if (this.place == setting) {
         return "place";
      } else if (this.placeSpeed == setting) {
         return "placeSpeed";
      } else if (this.placeRange == setting) {
         return "placeRange";
      } else if (this.placeWallRange == setting) {
         return "placeWallRange";
      } else if (this.placeRangeEye == setting) {
         return "placeRangeEye";
      } else if (this.placeRangeCenter == setting) {
         return "placeRangeCenter";
      } else if (this.autoSwap == setting) {
         return "autoSwap";
      } else if (this.booleanSetting2 == setting) {
         return "antiSurround";
      } else if (this.preventReplace == setting) {
         return "preventReplace";
      } else if (this.strict == setting) {
         return "strict";
      } else if (this.strictDirection == setting) {
         return "strictDirection";
      } else if (this.placements == setting) {
         return "placements";
      } else if (this.minDamage == setting) {
         return "minDamage";
      } else if (this.maxLocalDamage == setting) {
         return "maxLocalDamage";
      } else if (this.assumeArmor == setting) {
         return "assumeArmor";
      } else if (this.armorBreaker == setting) {
         return "armorBreaker";
      } else if (this.armorScale == setting) {
         return "armorScale";
      } else if (this.lethalMultiplier == setting) {
         return "lethalMultiplier";
      } else if (this.antiTotem == setting) {
         return "antiTotem";
      } else if (this.lethalDamageTick == setting) {
         return "lethalDamageTick";
      } else if (this.safety == setting) {
         return "safety";
      } else if (this.safetyOverride == setting) {
         return "safetyOverride";
      } else if (this.blockDestruction == setting) {
         return "blockDestruction";
      } else if (this.selfExtrapolate == setting) {
         return "selfExtrapolate";
      } else if (this.extrapolateTicks == setting) {
         return "extrapolateTicks";
      } else if (this.rotate == setting) {
         return "rotate";
      } else if (this.yawStep == setting) {
         return "yawStep";
      } else if (this.yawLimit == setting) {
         return "yawLimit";
      } else if (this.render == setting) {
         return "render";
      } else {
         return this.renderDamage == setting ? "renderDamage" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private record Ack(int[] ids, Vec3 explosion) {
   }

   private record DamageData<T>(T value, LivingEntity target, float damage, float selfDamage, BlockPos base, boolean antiSurround) {
   }

   private enum ForcePlace {
      PRE,
      POST,
      NONE;
   }

   private enum Page {
      General,
      Target,
      Break,
      Place,
      Damage,
      Rotation,
      Render;
   }

   private enum Placements {
      NATIVE,
      PROTOCOL;
   }

   private enum Rotate {
      FULL,
      SEMI,
      OFF;
   }

   private enum Sequential {
      NORMAL,
      STRICT,
      NONE;
   }

   private enum Swap {
      NORMAL,
      SILENT,
      SILENT_ALT,
      OFF;
   }
}

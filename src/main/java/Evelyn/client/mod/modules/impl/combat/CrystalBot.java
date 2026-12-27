package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.EntitySpawnedEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.Render3DEvent;
import Evelyn.client.api.events.impl.TotemEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityPackets;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.api.utils.render.WorldTextRenderer;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.core.impl.RotationManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.AntiCheat;
import Evelyn.client.mod.modules.impl.combat.crystal.AutoCrystalDamage;
import Evelyn.client.mod.modules.impl.combat.crystal.CrystalCalcManager;
import Evelyn.client.mod.modules.impl.combat.crystal.CrystalOptimizer;
import Evelyn.client.mod.modules.impl.combat.crystal.CrystalPrediction;
import Evelyn.client.mod.modules.impl.combat.crystal.prediction.RemotePredictionTracker;
import Evelyn.client.mod.modules.impl.misc.IRC;
import Evelyn.client.mod.modules.impl.player.SpeedMine;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.enums.SwingSide;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.visual.module.FlowerPortRuntime;
import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.ints.IntListIterator;
import java.awt.Color;
import java.text.DecimalFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class CrystalBot extends Module {
   public static CrystalBot INSTANCE;
   public final EnumSetting<CrystalBot.Page> page = this.add(new EnumSetting<>("Page", CrystalBot.Page.MAIN));
   public final SliderSetting targetRange = this.add(
      new SliderSetting(
         "TargetRange",
         10.0,
         1.0,
         15.0,
         0.5,
         () -> this.page.is(CrystalBot.Page.MAIN)
      )
   );
   public final BooleanSetting prediction = this.add(new BooleanSetting("Prediction", false, () -> this.page.is(CrystalBot.Page.MAIN)));
   public final SliderSetting placeTicks = this.add(
      new SliderSetting(
         "PredictionPlace",
         2.0,
         0.0,
         7.0,
         1.0,
         () -> this.page.is(CrystalBot.Page.MAIN) && this.prediction.getValue()
      )
   );
   public final SliderSetting breakTicks = this.add(
      new SliderSetting(
         "PredictionBreak",
         0.0,
         0.0,
         7.0,
         1.0,
         () -> this.page.is(CrystalBot.Page.MAIN) && this.prediction.getValue()
      )
   );
   public final BooleanSetting self = this.add(
      new BooleanSetting("PredictionSelf", false, () -> this.page.is(CrystalBot.Page.MAIN) && this.prediction.getValue())
   );
   public final BooleanSetting targetPlayers = this.add(new BooleanSetting("TargetPlayers", true, () -> this.page.is(CrystalBot.Page.MAIN)));
   public final BooleanSetting multitaskConfig = this.add(new BooleanSetting("Multitask", true, () -> this.page.is(CrystalBot.Page.MAIN)));
   public final SliderSetting minDamage = this.add(
      new SliderSetting(
         "MinDamage",
         4.0,
         1.0,
         36.0,
         0.5,
         () -> this.page.is(CrystalBot.Page.MAIN)
      )
   );
   public final SliderSetting maxSelfDamage = this.add(
      new SliderSetting(
         "MaxSelfDamage",
         12.0,
         2.0,
         36.0,
         0.5,
         () -> this.page.is(CrystalBot.Page.MAIN)
      )
   );
   public final BooleanSetting popPriority = this.add(new BooleanSetting("PopPriority", true, () -> this.page.is(CrystalBot.Page.MAIN)));
   public final SliderSetting popLockTime = this.add(
      new SliderSetting(
         "PopLockTime",
         3.0,
         0.1,
         10.0,
         0.1,
         () -> this.page.is(CrystalBot.Page.MAIN) && this.popPriority.getValue()
      )
   );
   public final BooleanSetting dogPriority = this.add(new BooleanSetting("DogPriority", true, () -> this.page.is(CrystalBot.Page.MAIN)));
   private UUID uUID;
   private long popLockUntil;
   public final EnumSetting<CrystalBot.RotateMode> rotateMode = this.add(
      new EnumSetting<>("RotateMode", CrystalBot.RotateMode.ONTICK, () -> this.page.is(CrystalBot.Page.ROTATION))
   );
   public final BooleanSetting relaxedRotation = this.add(
      new BooleanSetting("RelaxedRotation", false, () -> this.page.is(CrystalBot.Page.ROTATION) && this.rotateMode.getValue() != CrystalBot.RotateMode.NONE)
   );
   public final EnumSetting<CrystalBot.ExplodeMode> explodeMode = this.add(
      new EnumSetting<>("ExplodeMode", CrystalBot.ExplodeMode.PACKET, () -> this.page.is(CrystalBot.Page.BREAK))
   );
   public final SliderSetting breakRange = this.add(
      new SliderSetting(
         "BreakRange",
         4.5,
         1.0,
         6.0,
         0.1,
         () -> this.page.is(CrystalBot.Page.BREAK)
      )
   );
   public final SliderSetting breakDelay = this.add(
      new SliderSetting(
         "BreakDelay",
         0.0,
         0.0,
         1000.0,
         5.0,
         () -> this.page.is(CrystalBot.Page.BREAK)
      )
   );
   public final SliderSetting attackAttempts = this.add(
      new SliderSetting(
         "AttackPackets",
         1.0,
         1.0,
         3.0,
         1.0,
         () -> this.page.is(CrystalBot.Page.BREAK)
      )
   );
   public final BooleanSetting setDead = this.add(new BooleanSetting("SetDead", true, () -> this.page.is(CrystalBot.Page.BREAK)));
   public final SliderSetting setDeadTime = this.add(
      new SliderSetting(
         "SetDeadDelay",
         0.0,
         0.0,
         500.0,
         5.0,
         () -> this.page.is(CrystalBot.Page.BREAK) && this.setDead.getValue()
      )
   );
   public final EnumSetting<CrystalBot.SetDeadMode> setDeadType = this.add(
      new EnumSetting<>("SetDeadType", CrystalBot.SetDeadMode.KILL, () -> this.page.is(CrystalBot.Page.BREAK) && this.setDead.getValue())
   );
   public final BooleanSetting tpsSync = this.add(new BooleanSetting("TpsSync", true, () -> this.page.is(CrystalBot.Page.BREAK)));
   public final EnumSetting<CrystalBot.SequentialMode> sequentialMode = this.add(
      new EnumSetting<>("Sequential", CrystalBot.SequentialMode.STRONG, () -> this.page.is(CrystalBot.Page.PLACE))
   );
   public final EnumSetting<CrystalBot.PosMode> posMode = this.add(
      new EnumSetting<>("PosMode", CrystalBot.PosMode.SMART, () -> this.page.is(CrystalBot.Page.PLACE))
   );
   public final SliderSetting smartMinCps = this.add(
      new SliderSetting(
         "SmartMinCPS",
         15.0,
         1.0,
         40.0,
         1.0,
         () -> this.page.is(CrystalBot.Page.PLACE) && this.posMode.getValue() == CrystalBot.PosMode.SMART
      )
   );
   public final SliderSetting smartMaxCps = this.add(
      new SliderSetting(
         "SmartMaxCPS",
         25.0,
         5.0,
         60.0,
         1.0,
         () -> this.page.is(CrystalBot.Page.PLACE) && this.posMode.getValue() == CrystalBot.PosMode.SMART
      )
   );
   public final SliderSetting smartDelay = this.add(
      new SliderSetting(
         "SmartDelay",
         50.0,
         0.0,
         2000.0,
         10.0,
         () -> this.page.is(CrystalBot.Page.PLACE) && this.posMode.getValue() == CrystalBot.PosMode.SMART
      )
   );
   public final SliderSetting placeRange = this.add(
      new SliderSetting(
         "PlaceRange",
         4.5,
         1.0,
         6.0,
         0.1,
         () -> this.page.is(CrystalBot.Page.PLACE)
      )
   );
   public final SliderSetting placeLimit = this.add(
      new SliderSetting(
         "PlaceLimit",
         2.0,
         1.0,
         10.0,
         1.0,
         () -> this.page.is(CrystalBot.Page.PLACE)
      )
   );
   public final BooleanSetting protocolPlace = this.add(new BooleanSetting("Protocol", false, () -> this.page.is(CrystalBot.Page.PLACE)));
   public final BooleanSetting basePlace = this.add(
      new BooleanSetting("SupportPlace", false, () -> this.page.is(CrystalBot.Page.PLACE) || this.page.is(CrystalBot.Page.BASE))
   );
   public final BooleanSetting idPredict = this.add(new BooleanSetting("IDPredict", true, () -> this.page.is(CrystalBot.Page.PLACE)));
   public final SliderSetting predictPackets = this.add(
      new SliderSetting(
         "PredictPackets",
         3.0,
         1.0,
         10.0,
         1.0,
         () -> this.page.is(CrystalBot.Page.PLACE) && this.idPredict.getValue()
      )
   );
   public final SliderSetting predictOffset = this.add(
      new SliderSetting(
         "PredictOffset",
         0.0,
         0.0,
         10.0,
         1.0,
         () -> this.page.is(CrystalBot.Page.PLACE) && this.idPredict.getValue()
      )
   );
   public final BooleanSetting breakBlockingCrystal = this.add(new BooleanSetting("BreakBlockingCrystal", true, () -> this.page.is(CrystalBot.Page.PLACE)));
   public final BooleanSetting itemBlocking = this.add(new BooleanSetting("ItemBlocking", true, () -> this.page.is(CrystalBot.Page.PLACE)));
   public final EnumSetting<CrystalBot.CalcMode> calcMode = this.add(
      new EnumSetting<>("CalcMode", CrystalBot.CalcMode.FRAME, () -> this.page.is(CrystalBot.Page.PLACE))
   );
   public final BooleanSetting facePlace = this.add(new BooleanSetting("FacePlace", true, () -> this.page.is(CrystalBot.Page.FACEPLACE)));
   public final SliderSetting minFaceDamage = this.add(
      new SliderSetting(
         "MinFaceDamage",
         1.5,
         0.5,
         10.0,
         0.1,
         () -> this.page.is(CrystalBot.Page.FACEPLACE) && this.facePlace.getValue()
      )
   );
   public final SliderSetting faceHealth = this.add(
      new SliderSetting(
         "Health",
         10.0,
         1.0,
         36.0,
         0.5,
         () -> this.page.is(CrystalBot.Page.FACEPLACE) && this.facePlace.getValue()
      )
   );
   public final SliderSetting normalFaceDelay = this.add(
      new SliderSetting(
         "NormalFaceDelay",
         150.0,
         0.0,
         1000.0,
         10.0,
         () -> this.page.is(CrystalBot.Page.FACEPLACE) && this.facePlace.getValue()
      )
   );
   public final SliderSetting lowHealthDelay = this.add(
      new SliderSetting(
         "LowHealthDelay",
         50.0,
         0.0,
         1000.0,
         10.0,
         () -> this.page.is(CrystalBot.Page.FACEPLACE) && this.facePlace.getValue()
      )
   );
   public final BooleanSetting faceDebug = this.add(new BooleanSetting("FaceDebug", false, () -> this.page.is(CrystalBot.Page.FACEPLACE)));
   public final EnumSetting<CrystalBot.ItemSpoof> itemSpoof = this.add(
      new EnumSetting<>("ItemSpoof", CrystalBot.ItemSpoof.OFF, () -> this.page.is(CrystalBot.Page.PAUSE))
   );
   public final BooleanSetting spoofOnlyWorking = this.add(
      new BooleanSetting("SpoofOnlyWorking", true, () -> this.page.is(CrystalBot.Page.PAUSE) && this.itemSpoof.getValue() != CrystalBot.ItemSpoof.OFF)
   );
   public final BooleanSetting inventorySwap = this.add(new BooleanSetting("InventorySwap", true, () -> this.page.is(CrystalBot.Page.PAUSE)));
   public final EnumSetting<CrystalBot.SwingMode> swingMode = this.add(
      new EnumSetting<>("SwingMode", CrystalBot.SwingMode.AUTO, () -> this.page.is(CrystalBot.Page.PAUSE))
   );
   public final BooleanSetting antiWeakness = this.add(new BooleanSetting("AntiWeakness", false, () -> this.page.is(CrystalBot.Page.PAUSE)));
   public final BooleanSetting eatingPause = this.add(new BooleanSetting("EatingPause", true, () -> this.page.is(CrystalBot.Page.PAUSE)));
   public final BooleanSetting popDisableInteract = this.add(new BooleanSetting("PopDisableInteract", false, () -> this.page.is(CrystalBot.Page.PAUSE)));
   public final SliderSetting popInteractTime = this.add(
      new SliderSetting(
            "PopInteractTime",
            3.0,
            0.1,
            30.0,
            0.1,
            () -> this.page.is(CrystalBot.Page.PAUSE) && this.popDisableInteract.getValue()
         )
         .setSuffix("s")
   );
   private Evelyn.client.mod.modules.impl.player.InteractTweaks interactTweaks2;
   private long interactDisableUntil;
   private ClientLevel clientLevel;
   public final BooleanSetting macePause = this.add(new BooleanSetting("MacePause", false, () -> this.page.is(CrystalBot.Page.PAUSE)));
   public final BooleanSetting pushPause = this.add(new BooleanSetting("PushPause", true, () -> this.page.is(CrystalBot.Page.PAUSE)));
   public final SliderSetting pushPauseHealth = this.add(
      new SliderSetting(
         "PushPauseHealth",
         -1.0,
         -1.0,
         36.0,
         0.5,
         () -> this.page.is(CrystalBot.Page.PAUSE) && this.pushPause.getValue()
      )
   );
   public final BooleanSetting regearPause = this.add(new BooleanSetting("RegearPause", true, () -> this.page.is(CrystalBot.Page.PAUSE)));
   public final SliderSetting basePlaceRange = this.add(
      new SliderSetting(
         "BasePlaceRange",
         5.0,
         0.0,
         6.0,
         0.01,
         this::isBasePage
      )
   );
   public final SliderSetting baseDelay = this.add(
      new SliderSetting(
            "BaseDelay",
            3000.0,
            0.0,
            10000.0,
            10.0,
            this::isBasePage
         )
         .setSuffix("ms")
   );
   public final SliderSetting baseMin = this.add(
      new SliderSetting(
         "BaseMin",
         6.0,
         0.0,
         36.0,
         0.1,
         this::isBasePage
      )
   );
   public final SliderSetting baseMax = this.add(
      new SliderSetting(
         "BaseMax",
         12.0,
         0.0,
         36.0,
         0.1,
         this::isBasePage
      )
   );
   public final SliderSetting overrideMax = this.add(
      new SliderSetting(
         "OverrideMax",
         8.0,
         0.0,
         36.0,
         0.1,
         this::isBasePage
      )
   );
   public final BooleanSetting baseBalance = this.add(new BooleanSetting("BaseBalance", true, this::isBasePage));
   public final BooleanSetting onlyBelow = this.add(new BooleanSetting("OnlyBelow", true, this::isBasePage));
   public final BooleanSetting baseInventorySwap = this.add(new BooleanSetting("BaseInventorySwap", true, this::isBasePage));
   public final BooleanSetting detectMining = this.add(new BooleanSetting("DetectMining", true, this::isBasePage));
   private final Timer timer = new Timer();
   private boolean basePlaceReady = true;
   private BlockPos pos7;
   private Player targetPlayer4;
   private double basePlaceDamage;
   public final BooleanSetting render = this.add(new BooleanSetting("Render", true, () -> this.page.is(CrystalBot.Page.RENDER)));
   public final ColorSetting fill = this.add(
      new ColorSetting("Fill", new Color(255, 255, 255, 100), () -> this.page.is(CrystalBot.Page.RENDER) && this.render.getValue())
   );
   public final ColorSetting box = this.add(
      new ColorSetting("Box", new Color(255, 255, 255, 255), () -> this.page.is(CrystalBot.Page.RENDER) && this.render.getValue())
   );
   public final SliderSetting fadeTime = this.add(
      new SliderSetting(
         "FadeTime",
         500.0,
         0.0,
         2000.0,
         50.0,
         () -> this.page.is(CrystalBot.Page.RENDER) && this.render.getValue()
      )
   );
   public final BooleanSetting text = this.add(new BooleanSetting("DamageText", true, () -> this.page.is(CrystalBot.Page.RENDER) && this.render.getValue()));
   public final ColorSetting textColor = this.add(
      new ColorSetting("TextColor", new Color(255, 255, 255, 255), () -> this.page.is(CrystalBot.Page.RENDER) && this.render.getValue() && this.text.getValue())
   );
   public final SliderSetting textScale = this.add(
      new SliderSetting(
         "TextScale",
         1.0,
         0.1,
         5.0,
         0.1,
         () -> this.page.is(CrystalBot.Page.RENDER) && this.render.getValue() && this.text.getValue()
      )
   );
   public final CrystalOptimizer optimizer = new CrystalOptimizer();
   public final CrystalCalcManager crystalCalc = new CrystalCalcManager(this);
   private final Timer timer2 = new Timer();
   private final Timer timer3 = new Timer();
   private volatile boolean facePlacePending = false;
   private volatile boolean targetLowHealth = false;
   private volatile EndCrystal endCrystal;
   private volatile BlockPos pos8;
   private volatile double currentPlaceDamage;
   private volatile BlockPos pos9;
   private volatile double secondPlaceDamage;
   private int placedThisTick = 0;
   private boolean smartDoublePlacing = false;
   private final Timer timer4 = new Timer();
   private final Timer timer5 = new Timer();
   private final Map<Integer, Long> map = new ConcurrentHashMap<>();
   private final Map<Integer, Long> map2 = new ConcurrentHashMap<>();
   public final Set<Integer> hiddenCrystals = ConcurrentHashMap.newKeySet();
   private final Map<BlockPos, CrystalBot.FadeAnimation> map3 = new ConcurrentHashMap<>();
   private final CrystalBot.QueueAverage queueAverage = new CrystalBot.QueueAverage(20);
   private final CrystalBot.PerSecond perSecond = new CrystalBot.PerSecond();
   private static final DecimalFormat DAMAGE_FORMAT = new DecimalFormat("0.00");
   private int maxEntityId = 0;
   private final Set<Integer> set = ConcurrentHashMap.newKeySet();
   private long lastCalcTime = 0L;
   private static final long FRAME_CALC_INTERVAL_MS = 5L;
   public volatile BlockPos crystalPos;
   public volatile Player target;
   private long lastDebugTime = 0L;
   private static final long FACE_DEBUG_INTERVAL_MS = 500L;
   private int placeScanCount;
   private int placeNoBaseCount;
   private int placeEntityBlockedCount;
   private int placeSelfSkipCount;
   private int minDamageCandidateCount;
   private int faceDamageCandidateCount;
   private int weakDamageCandidateCount;
   private int zeroDamageCandidateCount;
   private int breakCandidateCount;
   private int breakSelfSkipCount;
   private int attackCount;
   private double maxSeenPlaceDamage;
   private double maxMinDamage;
   private double maxFaceDamage;
   private double maxBreakDamage;
   private BlockPos pos10;
   private Vec3 vec5;
   private BlockPos firstPlaceCandidatePos;
   private Vec3 firstPlaceCandidateVec;
   private int placeCrystalCallCount;
   private int placeBlockedByCrystalCount;
   private int placeNoSideCount;
   private int placeSwapFailCount;
   private int placeSentCount;
   private static final CrystalPrediction.Settings PREDICTION_SETTINGS = new CrystalPrediction.Settings(
      true, 1.0, 1.0, 1.0
   );

   private boolean isBasePage() {
      return this.page.is(CrystalBot.Page.BASE);
   }

   public CrystalBot() {
      super("CrystalAura", "Adaptive Crystal Aura with Burst ID Prediction.", Module.Category.Combat);
      INSTANCE = this;
      this.setChinese("水晶光环");
      CrystalExtras.install(this);
      CrystalVisuals.install(this);
      CrystalTuning.install(this);
   }

   public BlockPos getPlacePos() {
      return this.pos8;
   }

   public float getCurrentDamage() {
      return (float)this.currentPlaceDamage;
   }

   public boolean isHiddenCrystal(int entityId) {
      return this.isOn() && this.hiddenCrystals.contains(entityId);
   }

   public ItemStack getSpoofItem() {
      return getSpoofItemStack();
   }

   public boolean canPlaceCrystal(BlockPos pos) {
      return this.canUseOnBlock(pos);
   }

   public static ItemStack getSpoofItemStack() {
      if (INSTANCE != null && INSTANCE.isEnabled()) {
         CrystalBot.ItemSpoof itemSpoof2 = INSTANCE.itemSpoof.getValue();
         if (itemSpoof2 == CrystalBot.ItemSpoof.OFF) {
            return null;
         }

         if (mc.player != null && mc.player.isUsingItem()) {
            return null;
         }

         if (INSTANCE.spoofOnlyWorking.getValue() && INSTANCE.pos8 == null && INSTANCE.pos9 == null) {
            return null;
         }

         return switch (itemSpoof2) {
            case OFF -> null;
            case EMPTY -> ItemStack.EMPTY;
            case CRYSTAL -> new ItemStack(Items.END_CRYSTAL);
            case TOTEM -> new ItemStack(Items.TOTEM_OF_UNDYING);
         };
      } else {
         return null;
      }
   }

   @EventListener
   public void onTotem(TotemEvent event) {
      Player targetPlayer = event.getPlayer();
      if (!nullCheck()
         && targetPlayer != null
         && targetPlayer != mc.player
         && targetPlayer.isAlive()
         && (FlowerClient.FRIEND == null || !FlowerClient.FRIEND.isFriend(targetPlayer))
         && !(mc.player.distanceToSqr(targetPlayer) > this.targetRange.getValue() * this.targetRange.getValue())) {
         this.uUID = targetPlayer.getUUID();
         this.popLockUntil = System.currentTimeMillis() + (long)(this.popLockTime.getValue() * 1000.0);
         if (this.popDisableInteract.getValue() && this.target != null && this.target.getUUID().equals(targetPlayer.getUUID())) {
            ClientLevel level2 = mc.level;
            mc.execute(() -> {
               if (this.isOn() && this.popDisableInteract.getValue() && mc.level == level2 && !nullCheck()) {
                  this.disableInteractTweaks();
               }
            });
         }
      }
   }

   private void disableInteractTweaks() {
      Evelyn.client.mod.modules.impl.player.InteractTweaks interactTweaks = Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE;
      if (interactTweaks != null) {
         if (this.interactTweaks2 != null && (this.interactTweaks2 != interactTweaks || this.interactTweaks2.isOn())) {
            this.restoreInteractTweaks();
         }

         if (this.interactTweaks2 == null) {
            if (interactTweaks.isOff()) {
               return;
            }

            this.interactTweaks2 = interactTweaks;
            this.clientLevel = mc.level;
            interactTweaks.disable();
         }

         this.interactDisableUntil = System.nanoTime() + (long)(this.popInteractTime.getValue() * 1e+09);
      }
   }

   private void updateInteractTweaks() {
      if (this.interactTweaks2 != null && (!this.popDisableInteract.getValue() || nullCheck() || mc.level != this.clientLevel || this.interactTweaks2.isOn() || System.nanoTime() >= this.interactDisableUntil)) {
         this.restoreInteractTweaks();
      }
   }

   private void restoreInteractTweaks() {
      Evelyn.client.mod.modules.impl.player.InteractTweaks interactTweaks = this.interactTweaks2;
      this.interactTweaks2 = null;
      this.clientLevel = null;
      this.interactDisableUntil = 0L;
      if (interactTweaks != null && interactTweaks.isOff()) {
         interactTweaks.enable();
      }
   }

   private boolean shouldPause() {
      if (MaceTempo.holdCrystal()) {
         return true;
      }

      if (!nullCheck() && mc.getConnection() != null) {
         if (this.eatingPause.getValue() && mc.player.isUsingItem() && mc.player.getUseItem().has(DataComponents.FOOD)) {
            return true;
         }

         if (!this.multitaskConfig.getValue() && mc.player.isUsingItem()) {
            return true;
         }

         if (this.macePause.getValue() && Evelyn.client.mod.modules.impl.combat.MaceGod.INSTANCE != null && Evelyn.client.mod.modules.impl.combat.MaceGod.INSTANCE.isOn()) {
            return true;
         }

         if (this.pushPause.getValue() && HoleKick.INSTANCE != null && HoleKick.INSTANCE.isActive()) {
            double pushPauseHealthValue = this.pushPauseHealth.getValue();
            if (pushPauseHealthValue <= -1.0) {
               return true;
            }

            List list = this.getTargets();
            if (!list.isEmpty() && this.getEffectiveHealth((LivingEntity)list.get(0)) >= pushPauseHealthValue) {
               return true;
            }
         }

         return this.regearPause.getValue() && AutoRegear.INSTANCE != null && AutoRegear.INSTANCE.isOn() ? true : mc.screen instanceof AbstractContainerScreen;
      } else {
         return true;
      }
   }

   private boolean canActAt(Vec3 vec) {
      return this.isEnabled() && !nullCheck() && mc.player.isAlive() && !mc.player.isSpectator() && !this.shouldPause() && !isNearProtectedPlayer(vec);
   }

   private static List<? extends Player> getProtectedPlayers() {
      return mc.level == null
         ? List.of()
         : mc.level
            .players()
            .stream()
            .filter(player2 -> player2 != mc.player && player2.isAlive() && Evelyn.client.mod.modules.impl.misc.IRC.shouldProtectIrcUser(player2.getGameProfile().name()))
            .toList();
   }

   private static boolean isNearProtectedPlayer(Vec3 vec) {
      return vec != null && isAnyPlayerNear(getProtectedPlayers(), vec);
   }

   private long applyTpsSync(long delayMs) {
      if (!this.tpsSync.getValue()) {
         return delayMs;
      }

      float tps = Math.max(1.0F, Math.min(20.0F, FlowerClient.SERVER.getTPS()));
      return (long)((float)delayMs * (20.0F / tps));
   }

   @Override
   public void onEnable() {
      this.restoreInteractTweaks();
      this.uUID = null;
      this.popLockUntil = 0L;
      this.pos7 = null;
      this.targetPlayer4 = null;
      this.basePlaceDamage = 0.0;
      this.basePlaceReady = true;
      this.timer.reset();
      this.endCrystal = null;
      this.pos8 = null;
      this.pos9 = null;
      this.crystalPos = null;
      this.target = null;
      this.currentPlaceDamage = 0.0;
      this.secondPlaceDamage = 0.0;
      this.facePlacePending = false;
      this.smartDoublePlacing = false;
      this.timer4.reset();
      this.timer5.reset();
      this.map.clear();
      this.optimizer.clear();
      this.map2.clear();
      this.hiddenCrystals.clear();
      this.map3.clear();
      this.set.clear();
      this.timer2.reset();
      this.timer3.reset();
      this.queueAverage.clear();
      this.maxEntityId = 0;
      this.lastCalcTime = 0L;
      this.initMaxEntityId();
   }

   @Override
   public void onDisable() {
      this.onEnable();
   }

   @Override
   public String getInfo() {
      return !this.isEnabled() ? null : DAMAGE_FORMAT.format(this.queueAverage.average()) + "ms, " + this.perSecond.getPerSecond() + "cps";
   }

   private void initMaxEntityId() {
      if (mc.level != null) {
         for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity.getId() > this.maxEntityId) {
               this.maxEntityId = entity.getId();
            }
         }
      }
   }

   private boolean shouldDoublePlace() {
      CrystalBot.PosMode posMode2 = this.posMode.getValue();
      if (posMode2 == CrystalBot.PosMode.DOUBLE) {
         return true;
      } else {
         return posMode2 == CrystalBot.PosMode.SINGLE ? false : this.smartDoublePlacing;
      }
   }

   private void updateSmartCps() {
      if (this.posMode.getValue() == CrystalBot.PosMode.SMART) {
         int perSecond2 = this.perSecond.getPerSecond();
         long smartDelayValue = Math.max(0L, this.smartDelay.getValueInt());
         if (!this.smartDoublePlacing) {
            if (this.endCrystal == null && this.pos8 == null) {
               this.timer4.reset();
            } else if (perSecond2 < this.smartMinCps.getValueInt()) {
               if (smartDelayValue == 0L || this.timer4.passedMs(smartDelayValue)) {
                  this.smartDoublePlacing = true;
                  this.timer5.reset();
               }
            } else {
               this.timer4.reset();
            }
         } else if (perSecond2 >= this.smartMaxCps.getValueInt()) {
            if (smartDelayValue == 0L || this.timer5.passedMs(smartDelayValue)) {
               this.smartDoublePlacing = false;
               this.timer4.reset();
            }
         } else {
            this.timer5.reset();
         }
      }
   }

   @EventListener
   public void onPreTick(ClientTickEvent event) {
      if (!event.isPost()) {
         this.updateInteractTweaks();
      }

      if (!event.isPost() && !nullCheck() && !mc.player.isSpectator() && !this.shouldPause()) {
         if (this.setDead.getValue()) {
            this.processSetDead();
         }

         this.placedThisTick = 0;
         this.updateSmartCps();
         if (this.calcMode.getValue() == CrystalBot.CalcMode.TICK) {
            this.calculateBestActions();
         }

         if (this.pos7 != null) {
            this.placeBaseBlock(this.pos7);
         }

         long breakDelayValue = this.applyTpsSync((long)this.breakDelay.getValueInt());
         if (this.endCrystal != null && (breakDelayValue == 0L || this.timer2.passedMs(breakDelayValue))) {
            EndCrystal crystal = this.endCrystal;
            this.attackCrystalEntity(crystal.getId(), this.getCrystalAttackVec(crystal), () -> {
               this.timer2.reset();
               if (this.sequentialMode.getValue() == CrystalBot.SequentialMode.STRONG) {
                  this.placeCrystals();
               }
            });
         }

         this.placeCrystals();
      } else {
         this.pos7 = null;
         this.targetPlayer4 = null;
         this.endCrystal = null;
         this.pos8 = null;
         this.pos9 = null;
      }
   }

   private void placeCrystals() {
      if (this.canActAt((Vec3)null)) {
         if (this.pos8 != null && this.placedThisTick < this.placeLimit.getValueInt()) {
            if (this.facePlacePending) {
               long lowHealthDelayValue = CrystalTuning.fastFace(this.targetLowHealth) ? this.lowHealthDelay.getValueInt() : this.normalFaceDelay.getValueInt();
               if (this.timer3.passedMs(lowHealthDelayValue)) {
                  this.placeCrystal(this.pos8);
                  if (this.shouldDoublePlace() && this.pos9 != null && this.placedThisTick < this.placeLimit.getValueInt()) {
                     this.placeCrystal(this.pos9);
                  }

                  this.timer3.reset();
               }
            } else {
               this.placeCrystal(this.pos8);
               if (this.shouldDoublePlace() && this.pos9 != null && this.placedThisTick < this.placeLimit.getValueInt()) {
                  this.placeCrystal(this.pos9);
               }
            }
         }
      }
   }

   @EventListener
   public void onPacketReceive(PacketEvent.MainReceive mainReceive) {
      if (!nullCheck()) {
         Packet packet = mainReceive.getPacket();
         if (packet instanceof ClientboundSoundPacket clientboundSoundPacket && clientboundSoundPacket.getSound().value() == SoundEvents.GENERIC_EXPLODE.value()) {
            BlockPos pos2 = this.pos8;
            BlockPos pos = this.shouldDoublePlace() ? this.pos9 : null;
            boolean nearPlacement = false;
            if (pos2 != null) {
               double deltaX = (pos2.getX() + 0.5 - clientboundSoundPacket.getX())
                     * (pos2.getX() + 0.5 - clientboundSoundPacket.getX())
                  + (pos2.getY() + 1.0 - clientboundSoundPacket.getY())
                     * (pos2.getY() + 1.0 - clientboundSoundPacket.getY())
                  + (pos2.getZ() + 0.5 - clientboundSoundPacket.getZ())
                     * (pos2.getZ() + 0.5 - clientboundSoundPacket.getZ());
               if (deltaX <= 144.0) {
                  nearPlacement = true;
               }
            }

            if (!nearPlacement && pos != null) {
               double deltaX2 = (pos.getX() + 0.5 - clientboundSoundPacket.getX())
                     * (pos.getX() + 0.5 - clientboundSoundPacket.getX())
                  + (pos.getY() + 1.0 - clientboundSoundPacket.getY())
                     * (pos.getY() + 1.0 - clientboundSoundPacket.getY())
                  + (pos.getZ() + 0.5 - clientboundSoundPacket.getZ())
                     * (pos.getZ() + 0.5 - clientboundSoundPacket.getZ());
               if (deltaX2 <= 144.0) {
                  nearPlacement = true;
               }
            }

            if (nearPlacement && mc.player != null) {
               mc.execute(() -> {
                  if (this.isEnabled() && this.placedThisTick < this.placeLimit.getValueInt()) {
                     this.placeCrystals();
                  }
               });
               this.map.clear();
            }
         }

         if (packet instanceof ClientboundAddEntityPacket clientboundAddEntityPacket) {
            int id = clientboundAddEntityPacket.getId();
            if (id > this.maxEntityId) {
               this.maxEntityId = id;
            }

            if (this.explodeMode.getValue() == CrystalBot.ExplodeMode.PACKET && clientboundAddEntityPacket.getType() == EntityType.END_CRYSTAL) {
               Vec3 vec4 = new Vec3(clientboundAddEntityPacket.getX(), clientboundAddEntityPacket.getY(), clientboundAddEntityPacket.getZ());
               if (mc.player != null && mc.player.distanceToSqr(vec4) <= this.breakRange.getValue() * this.breakRange.getValue()) {
                  boolean matchesPlacement = false;
                  if (this.pos8 != null) {
                     Vec3 vec = new Vec3(
                        this.pos8.getX() + 0.5,
                        this.pos8.getY() + 1.0,
                        this.pos8.getZ() + 0.5
                     );
                     if (vec4.distanceToSqr(vec) <= 1.44) {
                        matchesPlacement = true;
                     }
                  }

                  if (!matchesPlacement && this.shouldDoublePlace() && this.pos9 != null) {
                     Vec3 vec3 = new Vec3(
                        this.pos9.getX() + 0.5,
                        this.pos9.getY() + 1.0,
                        this.pos9.getZ() + 0.5
                     );
                     if (vec4.distanceToSqr(vec3) <= 1.44) {
                        matchesPlacement = true;
                     }
                  }

                  if (this.pos8 != null && !matchesPlacement) {
                     return;
                  }

                  Vec3 vec2 = this.relaxedRotation.getValue()
                     ? new Vec3(
                        Math.floor(clientboundAddEntityPacket.getX()) + 0.5,
                        Math.floor(clientboundAddEntityPacket.getY()),
                        Math.floor(clientboundAddEntityPacket.getZ()) + 0.5
                     )
                     : vec4;
                  this.executeCrystalAttack(id, vec2, vec4, () -> {
                     if (this.sequentialMode.getValue() == CrystalBot.SequentialMode.STRONG) {
                        mc.execute(() -> {
                           if (this.isEnabled() && this.placedThisTick < this.placeLimit.getValueInt()) {
                              this.placeCrystals();
                           }
                        });
                     }
                  });
               }
            }
         }

         if (packet instanceof ClientboundRemoveEntitiesPacket clientboundRemoveEntitiesPacket) {
            IntListIterator intListIterator = clientboundRemoveEntitiesPacket.getEntityIds().iterator();

            while (intListIterator.hasNext()) {
               int entityId = (Integer)intListIterator.next();
               Long long2 = this.map.remove(entityId);
               if (long2 != null) {
                  this.perSecond.count();
                  this.queueAverage.add(System.currentTimeMillis() - long2);
               }

               this.set.remove(entityId);
               this.hiddenCrystals.remove(entityId);
               this.map2.remove(entityId);
            }
         }
      }
   }

   @EventListener
   public void onEntitySpawn(EntitySpawnedEvent event) {
      if (!nullCheck() && event.getEntity() instanceof EndCrystal crystal) {
         if (this.canActAt(crystal.position())) {
            boolean matches = this.pos8 != null && (crystal.blockPosition().below().equals(this.pos8) || crystal.getBoundingBox().intersects(new AABB(this.pos8.above())));
            boolean matches2 = this.shouldDoublePlace()
               && this.pos9 != null
               && (crystal.blockPosition().below().equals(this.pos9) || crystal.getBoundingBox().intersects(new AABB(this.pos9.above())));
            if (matches || matches2) {
               this.attackCrystalEntity(crystal.getId(), this.getCrystalAttackVec(crystal), () -> {
                  this.timer2.reset();
                  if (this.sequentialMode.getValue() == CrystalBot.SequentialMode.STRONG && this.placedThisTick < this.placeLimit.getValueInt()) {
                     this.placeCrystals();
                  }
               });
            }
         }
      }
   }

   private void processSetDead() {
      if (!this.map2.isEmpty() && mc.level != null) {
         long now = System.currentTimeMillis();
         ArrayList list = new ArrayList();

         for (Entry entry : this.map2.entrySet()) {
            if (now >= (Long)entry.getValue()) {
               int key = (Integer)entry.getKey();
               list.add(key);
               Entity entity = mc.level.getEntity(key);
               if (entity != null) {
                  if (this.setDeadType.getValue() == CrystalBot.SetDeadMode.KILL || this.setDeadType.getValue() == CrystalBot.SetDeadMode.BOTH) {
                     mc.level.removeEntity(key, RemovalReason.KILLED);
                  }

                  if (this.setDeadType.getValue() == CrystalBot.SetDeadMode.VISIBILITY || this.setDeadType.getValue() == CrystalBot.SetDeadMode.BOTH) {
                     this.hiddenCrystals.add(key);
                  }
               }
            }
         }

         list.forEach(this.map2::remove);
      }
   }

   private synchronized void calculateBestActions() {
      if (mc.level != null && mc.player != null) {
         List<Player> list2 = this.getTargets();
         List list = getProtectedPlayers();
         if (list2.isEmpty()) {
            this.pos7 = null;
            this.targetPlayer4 = null;
            this.endCrystal = null;
            this.pos8 = null;
            this.pos9 = null;
            this.currentPlaceDamage = 0.0;
            this.secondPlaceDamage = 0.0;
            this.facePlacePending = false;
            this.target = null;
         } else {
            Player targetPlayer = (Player)list2.get(0);
            this.target = targetPlayer;
            float targetHealth = this.getEffectiveHealth((LivingEntity)targetPlayer);
            boolean faceHealth2 = targetHealth <= this.faceHealth.getValue();
            this.targetLowHealth = faceHealth2;
            boolean faceDebug2 = this.faceDebug.getValue();
            if (faceDebug2) {
               this.placeScanCount = 0;
               this.placeNoBaseCount = 0;
               this.placeEntityBlockedCount = 0;
               this.placeSelfSkipCount = 0;
               this.minDamageCandidateCount = 0;
               this.faceDamageCandidateCount = 0;
               this.weakDamageCandidateCount = 0;
               this.zeroDamageCandidateCount = 0;
               this.breakCandidateCount = 0;
               this.breakSelfSkipCount = 0;
               this.attackCount = 0;
               this.maxSeenPlaceDamage = 0.0;
               this.maxMinDamage = 0.0;
               this.maxFaceDamage = 0.0;
               this.maxBreakDamage = 0.0;
               this.pos10 = null;
               this.vec5 = null;
               this.firstPlaceCandidatePos = null;
               this.firstPlaceCandidateVec = null;
            }

            EndCrystal crystal = null;
            double bestBreakDamage = 0.0;

            try {
               for (Entity entity : mc.level
                  .getEntitiesOfClass(EndCrystal.class, mc.player.getBoundingBox().inflate(this.breakRange.getValue()), Entity::isAlive)) {
                  if (!this.set.contains(entity.getId())
                     && !this.hiddenCrystals.contains(entity.getId())
                     && !(mc.player.distanceToSqr(entity) > this.breakRange.getValue() * this.breakRange.getValue())
                     && !isAnyPlayerNear(list, entity.position())) {
                     AABB box2 = this.getPredictedBox(mc.player, this.getSelfPredictionTicks(this.breakTicks.getValueInt()));
                     float selfBreakDamage = CrystalTuning.breakSelf(mc.level, mc.player, box2, entity.position(), null, false);
                     if (selfBreakDamage > this.maxSelfDamage.getValue()) {
                        if (faceDebug2) {
                           this.breakSelfSkipCount++;
                        }
                     } else {
                        if (faceDebug2) {
                           this.breakCandidateCount++;
                        }

                        for (Player targetPlayer3 : list2) {
                           AABB box3 = this.getPredictedBox(targetPlayer3, this.breakTicks.getValueInt());
                           float targetBreakDamage = CrystalExtras.breakDamage(mc.level, targetPlayer3, box3, entity.position(), null, false);
                           if (faceDebug2 && targetBreakDamage > this.maxBreakDamage) {
                              this.maxBreakDamage = targetBreakDamage;
                           }

                           double facePlaceValue = this.facePlace.getValue() ? this.minFaceDamage.getValue() : this.minDamage.getValue();
                           if (targetBreakDamage >= facePlaceValue && targetBreakDamage > bestBreakDamage) {
                              bestBreakDamage = targetBreakDamage;
                              crystal = (EndCrystal)entity;
                           }
                        }
                     }
                  }
               }
            } catch (Exception error2) {
            }

            BlockPos pos6 = null;
            double bestScore = -9999.0;
            double bestDamage = 0.0;
            BlockPos pos5 = null;
            double secondScore = -9999.0;
            double secondDamage = 0.0;
            BlockPos pos2 = null;
            double bestFaceDamage = 0.0;
            BlockPos pos = null;
            double secondFaceDamage = 0.0;

            try {
               BlockPos pos3 = mc.player.blockPosition();
               int placeRangeValue = (int)Math.ceil(this.placeRange.getValue());

               for (int index = -placeRangeValue; index <= placeRangeValue; index++) {
                  for (int index3 = -placeRangeValue; index3 <= placeRangeValue; index3++) {
                     for (int index2 = -placeRangeValue; index2 <= placeRangeValue; index2++) {
                        BlockPos pos4 = pos3.offset(index, index3, index2);
                        if (!(mc.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos4)) > this.placeRange.getValue() * this.placeRange.getValue())) {
                           if (faceDebug2) {
                              this.placeScanCount++;
                           }

                           if (!this.canUseOnBlock(pos4)) {
                              if (faceDebug2) {
                                 BlockState state2 = mc.level.getBlockState(pos4);
                                 if (!state2.is(Blocks.OBSIDIAN) && !state2.is(Blocks.BEDROCK)) {
                                    this.placeNoBaseCount++;
                                 } else {
                                    this.placeEntityBlockedCount++;
                                 }
                              }
                           } else {
                              Vec3 vec = new Vec3(
                                 pos4.getX() + 0.5,
                                 pos4.getY() + 1.0,
                                 pos4.getZ() + 0.5
                              );
                              if (!isAnyPlayerNear(list, vec)) {
                                 AABB box5 = this.getPredictedBox(mc.player, this.getSelfPredictionTicks(this.placeTicks.getValueInt()));
                                 float selfPlaceDamage = CrystalTuning.placeSelf(mc.level, mc.player, box5, vec, null, false);
                                 if (selfPlaceDamage > this.maxSelfDamage.getValue()) {
                                    if (faceDebug2) {
                                       this.placeSelfSkipCount++;
                                    }
                                 } else {
                                    for (Player targetPlayer2 : list2) {
                                       AABB box4 = this.getPredictedBox(targetPlayer2, this.placeTicks.getValueInt());
                                       float targetPlaceDamage = CrystalExtras.placeDamage(mc.level, targetPlayer2, box4, vec, null, false);
                                       if (faceDebug2) {
                                          if (this.firstPlaceCandidatePos == null) {
                                             this.firstPlaceCandidatePos = pos4;
                                             this.firstPlaceCandidateVec = vec;
                                          }

                                          if (targetPlaceDamage > this.maxSeenPlaceDamage) {
                                             this.maxSeenPlaceDamage = targetPlaceDamage;
                                             this.pos10 = pos4;
                                             this.vec5 = vec;
                                          }

                                          if (targetPlaceDamage >= this.minDamage.getValue()) {
                                             this.minDamageCandidateCount++;
                                             if (targetPlaceDamage > this.maxMinDamage) {
                                                this.maxMinDamage = targetPlaceDamage;
                                             }
                                          } else if (this.facePlace.getValue() && targetPlaceDamage >= this.minFaceDamage.getValue()) {
                                             this.faceDamageCandidateCount++;
                                             if (targetPlaceDamage > this.maxFaceDamage) {
                                                this.maxFaceDamage = targetPlaceDamage;
                                             }
                                          } else if (targetPlaceDamage > 0.0F) {
                                             this.weakDamageCandidateCount++;
                                          } else {
                                             this.zeroDamageCandidateCount++;
                                          }
                                       }

                                       if (targetPlaceDamage >= this.minDamage.getValue()) {
                                          double placementScore = targetPlaceDamage;
                                          placementScore = CrystalTuning.score(placementScore, pos4, targetPlayer2);
                                          if (placementScore > bestScore) {
                                             if (pos6 != null && this.arePositionsSeparated(pos4, pos6)) {
                                                secondScore = bestScore;
                                                pos5 = pos6;
                                                secondDamage = bestDamage;
                                             }

                                             bestScore = placementScore;
                                             pos6 = pos4;
                                             bestDamage = targetPlaceDamage;
                                          } else if (placementScore > secondScore && (pos6 == null || this.arePositionsSeparated(pos6, pos4))) {
                                             secondScore = placementScore;
                                             pos5 = pos4;
                                             secondDamage = targetPlaceDamage;
                                          }
                                       }

                                       if (this.facePlace.getValue() && targetPlaceDamage >= this.minFaceDamage.getValue() && targetPlaceDamage < this.minDamage.getValue()) {
                                          if (targetPlaceDamage > bestFaceDamage) {
                                             if (pos2 != null && this.arePositionsSeparated(pos4, pos2)) {
                                                secondFaceDamage = bestFaceDamage;
                                                pos = pos2;
                                             }

                                             bestFaceDamage = targetPlaceDamage;
                                             pos2 = pos4;
                                          } else if (targetPlaceDamage > secondFaceDamage && (pos2 == null || this.arePositionsSeparated(pos2, pos4))) {
                                             secondFaceDamage = targetPlaceDamage;
                                             pos = pos4;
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
            } catch (Exception error) {
            }

            boolean doublePlace = this.shouldDoublePlace();
            if (pos6 != null) {
               this.pos8 = pos6;
               this.currentPlaceDamage = bestDamage;
               if (doublePlace && pos5 != null) {
                  this.pos9 = pos5;
                  this.secondPlaceDamage = secondDamage;
               } else {
                  this.pos9 = null;
                  this.secondPlaceDamage = 0.0;
               }

               this.facePlacePending = false;
            } else if (this.facePlace.getValue() && pos2 != null) {
               this.pos8 = pos2;
               this.currentPlaceDamage = bestFaceDamage;
               if (doublePlace && pos != null) {
                  this.pos9 = pos;
                  this.secondPlaceDamage = secondFaceDamage;
               } else {
                  this.pos9 = null;
                  this.secondPlaceDamage = 0.0;
               }

               this.facePlacePending = true;
            } else {
               this.pos8 = null;
               this.currentPlaceDamage = 0.0;
               this.pos9 = null;
               this.secondPlaceDamage = 0.0;
               this.facePlacePending = false;
            }

            this.endCrystal = crystal;
            this.searchBasePlace(list2, Math.max(bestBreakDamage, this.currentPlaceDamage));
            if (faceDebug2) {
               this.sendFaceDebug(targetPlayer, pos6, bestDamage, pos2, bestFaceDamage);
            }
         }
      }
   }

   private float calcPlaceDamage(BlockPos pos, Player targetPlayer) {
      int placeTicksValue = targetPlayer == mc.player ? this.getSelfPredictionTicks(this.placeTicks.getValueInt()) : this.placeTicks.getValueInt();
      return AutoCrystalDamage.calculate(mc.level, targetPlayer, this.getPredictedBox(targetPlayer, placeTicksValue), this.getCrystalCenter(pos), pos, false);
   }

   private boolean isValidTarget(Player targetPlayer) {
      return targetPlayer != null
         && targetPlayer != mc.player
         && targetPlayer.isAlive()
         && !targetPlayer.isSpectator()
         && !targetPlayer.isCreative()
         && mc.player.distanceToSqr(targetPlayer) <= this.targetRange.getValue() * this.targetRange.getValue()
         && (FlowerClient.FRIEND == null || !FlowerClient.FRIEND.isFriend(targetPlayer));
   }

   private boolean hasObsidian() {
      if (mc.player.getOffhandItem().is(Items.OBSIDIAN)) {
         return true;
      }

      int baseInventorySwapValue = this.baseInventorySwap.getValue() ? 36 : 9;

      for (int index = 0; index < baseInventorySwapValue; index++) {
         if (mc.player.getInventory().getItem(index).is(Items.OBSIDIAN)) {
            return true;
         }
      }

      return false;
   }

   private boolean isBeingMined(BlockPos pos) {
      return this.detectMining.getValue()
         && (FlowerClient.BREAK != null && FlowerClient.BREAK.isMining(pos) || SpeedMine.INSTANCE != null && pos.equals(SpeedMine.getBreakPos()));
   }

   private Direction findBasePlaceSide(BlockPos pos) {
      if (nullCheck()
         || !mc.level.hasChunkAt(pos)
         || !mc.level.getBlockState(pos).canBeReplaced()
         || this.isBeingMined(pos)
         || mc.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos)) > this.basePlaceRange.getValue() * this.basePlaceRange.getValue()
         || !this.canPlaceCrystal(pos, this.protocolPlace.getValue(), true)) {
         return null;
      } else {
         return !mc.level.getEntitiesOfClass(Entity.class, new AABB(pos), Entity::isAlive).isEmpty()
            ? null
            : BlockUtil.getPlaceSide(pos, this.basePlaceRange.getValue());
      }
   }

   private boolean isValidBasePlace(BlockPos pos, Player targetPlayer) {
      if (this.isValidTarget(targetPlayer) && (!this.onlyBelow.getValue() || !(pos.getY() + 0.5 > targetPlayer.getY()))) {
         if (isNearProtectedPlayer(this.getCrystalCenter(pos))) {
            return false;
         }

         float selfDamage = this.calcPlaceDamage(pos, mc.player);
         float targetDamage = this.calcPlaceDamage(pos, targetPlayer);
         if (!(selfDamage > this.baseMax.getValue())
            && (!(targetDamage < this.getEffectiveHealth((LivingEntity)targetPlayer)) || !(targetDamage < this.baseMin.getValue()) && (!this.baseBalance.getValue() || !(targetDamage < selfDamage)))) {
            if (FlowerClient.FRIEND != null) {
               for (Player targetPlayer2 : mc.level.players()) {
                  if (targetPlayer2.isAlive()
                     && FlowerClient.FRIEND.isFriend(targetPlayer2)
                     && targetPlayer2.distanceToSqr(this.getCrystalCenter(pos)) <= 144.0
                     && this.calcPlaceDamage(pos, targetPlayer2) >= this.getEffectiveHealth((LivingEntity)targetPlayer2)) {
                     return false;
                  }
               }
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private void searchBasePlace(List<Player> list, double baselineDamage) {
      this.pos7 = null;
      this.targetPlayer4 = null;
      this.basePlaceDamage = 0.0;
      if (this.basePlace.getValue() && this.hasObsidian() && !(baselineDamage > this.overrideMax.getValue()) && (this.basePlaceReady || this.timer.passedMs(this.baseDelay.getValue()))) {
         int placeRangeValue = (int)Math.ceil(Math.min(this.placeRange.getValue(), this.basePlaceRange.getValue()) + 1.5);
         BlockPos pos2 = mc.player.blockPosition();
         double bestDamage = baselineDamage;

         for (int index = -placeRangeValue; index <= placeRangeValue; index++) {
            for (int index2 = -placeRangeValue; index2 <= placeRangeValue; index2++) {
               for (int index3 = -placeRangeValue; index3 <= placeRangeValue; index3++) {
                  BlockPos pos = pos2.offset(index, index2, index3);
                  if (this.findBasePlaceSide(pos) != null) {
                     float selfDamage = this.calcPlaceDamage(pos, mc.player);
                     if (!(selfDamage > this.baseMax.getValue())) {
                        for (Player targetPlayer : list) {
                           if (!this.onlyBelow.getValue() || !(pos.getY() + 0.5 > targetPlayer.getY())) {
                              float targetDamage = this.calcPlaceDamage(pos, targetPlayer);
                              boolean lethal = targetDamage >= this.getEffectiveHealth((LivingEntity)targetPlayer);
                              if (!(targetDamage <= bestDamage)
                                 && (lethal || !(targetDamage < this.baseMin.getValue()) && (!this.baseBalance.getValue() || !(targetDamage < selfDamage)))
                                 && this.isValidBasePlace(pos, targetPlayer)) {
                                 bestDamage = targetDamage;
                                 this.pos7 = pos;
                                 this.targetPlayer4 = targetPlayer;
                                 this.basePlaceDamage = targetDamage;
                              }
                           }
                        }
                     }
                  }
               }
            }
         }

         if (this.pos7 != null) {
            this.pos8 = null;
            this.pos9 = null;
            this.currentPlaceDamage = 0.0;
            this.secondPlaceDamage = 0.0;
            this.target = this.targetPlayer4;
         }
      }
   }

   private void placeBaseBlock(BlockPos pos) {
      if (pos != null && this.basePlace.getValue() && this.canActAt(this.getCrystalCenter(pos)) && (this.basePlaceReady || this.timer.passedMs(this.baseDelay.getValue()))) {
         Player targetPlayer = this.targetPlayer4;
         Direction direction = this.findBasePlaceSide(pos);
         if (direction != null && this.isValidBasePlace(pos, targetPlayer) && this.getTargets().contains(targetPlayer)) {
            this.runWithRotation(
               Vec3.atCenterOf(pos),
               () -> {
                  if (this.canActAt(this.getCrystalCenter(pos)) && this.findBasePlaceSide(pos) != null && this.isValidBasePlace(pos, targetPlayer)) {
                     boolean hasOffhandObsidian = mc.player.getOffhandItem().is(Items.OBSIDIAN);
                     int baseInventorySwapValue = hasOffhandObsidian
                        ? -1
                        : (this.baseInventorySwap.getValue() ? InventoryUtil.findBlockInventorySlot(Blocks.OBSIDIAN) : InventoryUtil.findBlock(Blocks.OBSIDIAN));
                     if (hasOffhandObsidian || baseInventorySwapValue >= 0) {
                        int selectedSlot = mc.player.getInventory().getSelectedSlot();

                        try {
                           if (!hasOffhandObsidian) {
                              if (this.baseInventorySwap.getValue()) {
                                 InventoryUtil.inventorySwap(baseInventorySwapValue, selectedSlot);
                              } else {
                                 InventoryUtil.switchToSlot(baseInventorySwapValue);
                              }
                           }

                           if (this.canActAt(this.getCrystalCenter(pos))) {
                              BlockUtil.clickBlock(
                                 pos.relative(direction), direction.getOpposite(), false, hasOffhandObsidian ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, true
                              );
                              BlockUtil.placedPos.add(pos);
                              this.basePlaceReady = false;
                              this.timer.reset();
                              this.map3.put(pos, new CrystalBot.FadeAnimation(System.currentTimeMillis(), this.basePlaceDamage));
                              return;
                           }
                        } finally {
                           if (!hasOffhandObsidian) {
                              if (this.baseInventorySwap.getValue()) {
                                 InventoryUtil.inventorySwap(baseInventorySwapValue, selectedSlot);
                                 EntityUtil.syncInventory();
                              } else {
                                 InventoryUtil.switchToSlot(selectedSlot);
                              }
                           }
                        }
                     }
                  }
               }
            );
         }
      }
   }

   private void sendFaceDebug(Player targetPlayer, BlockPos pos3, double z, BlockPos pos2, double faceDamage) {
      long now = System.currentTimeMillis();
      if (now - this.lastDebugTime >= 500L) {
         this.lastDebugTime = now;
         String text10;
         String text3;
         if (pos3 != null) {
            text10 = "NORMAL";
            text3 = pos3.toShortString() + " dmg=" + DAMAGE_FORMAT.format(z);
         } else if (pos2 != null) {
            text10 = "FACEPLACE";
            text3 = pos2.toShortString() + " dmg=" + DAMAGE_FORMAT.format(faceDamage);
         } else {
            text10 = "NONE";
            String text8;
            if (this.placeScanCount == 0) {
               text8 = "no pos in range";
            } else if (this.placeNoBaseCount + this.placeEntityBlockedCount >= this.placeScanCount) {
               text8 = "all pos unusable (noBase/entBlk)";
            } else if (this.placeSelfSkipCount > 0 && this.placeNoBaseCount + this.placeEntityBlockedCount + this.placeSelfSkipCount >= this.placeScanCount) {
               text8 = "usable pos all self-blocked";
            } else if (this.maxSeenPlaceDamage <= 0.0) {
               text8 = "all dmg=0 (exposure/wrong box)";
            } else if (!this.facePlace.getValue()) {
               text8 = "facePlace off";
            } else if (this.maxSeenPlaceDamage < this.minFaceDamage.getValue()) {
               text8 = "max dmg < minFace (" + DAMAGE_FORMAT.format(this.maxSeenPlaceDamage) + ")";
            } else {
               text8 = "no pos passed gates";
            }

            text3 = "(" + text8 + ")";
         }

         String text9 = this.prediction.getValue()
            ? "on(p"
               + this.placeTicks.getValueInt()
               + "/b"
               + this.breakTicks.getValueInt()
               + ",snap="
               + (CrystalPrediction.hasTrackedSnapshot(targetPlayer, this.placeTicks.getValueInt()) ? "Y" : "N")
               + ")"
            : "off";
         String text6 = "";
         if (this.prediction.getValue()) {
            AABB box2 = RemotePredictionTracker.box(targetPlayer, this.placeTicks.getValueInt());
            if (box2 == null) {
               text6 = " snapBox=none";
            } else {
               double centerX = (box2.minX + box2.maxX) * 0.5;
               double centerZ = (box2.minZ + box2.maxZ) * 0.5;
               double x = centerX - targetPlayer.getX();
               double y = box2.minY - targetPlayer.getY();
               double z2 = centerZ - targetPlayer.getZ();
               boolean insideBlock = mc.level != null
                  && mc.level.getBlockState(BlockPos.containing(centerX, box2.minY + 0.1, centerZ)).blocksMotion();
               text6 = " snapBox off=(" + DAMAGE_FORMAT.format(x) + "," + DAMAGE_FORMAT.format(y) + "," + DAMAGE_FORMAT.format(z2) + ") inBlock=" + (insideBlock ? 1 : 0);
            }
         }

         String text5 = "";
         BlockPos pos4 = this.pos10 != null ? this.pos10 : this.firstPlaceCandidatePos;
         Vec3 vec = this.vec5 != null ? this.vec5 : this.firstPlaceCandidateVec;
         if (pos4 != null && vec != null) {
            AABB box3 = this.prediction.getValue() ? RemotePredictionTracker.box(targetPlayer, this.placeTicks.getValueInt()) : null;
            float realDamage = AutoCrystalDamage.calculate(mc.level, targetPlayer, targetPlayer.getBoundingBox(), vec, null, false);
            text5 = " | cmp pos="
               + pos4.toShortString()
               + " snapDmg="
               + DAMAGE_FORMAT.format(this.maxSeenPlaceDamage)
               + " realDmg="
               + DAMAGE_FORMAT.format(realDamage)
               + (box3 != null ? " snapBB=" + formatBox(box3) : "")
               + " realBB="
               + formatBox(targetPlayer.getBoundingBox());
         }

         String text2 = "";
         if (mc.level != null) {
            text2 = " feet=" + getBlockKey(mc.level.getBlockState(targetPlayer.blockPosition())) + " floor=" + getBlockKey(mc.level.getBlockState(targetPlayer.blockPosition().below()));
         }

         MobEffectInstance effect = targetPlayer.getEffect(MobEffects.RESISTANCE);
         String text4 = " diff=" + (mc.level == null ? "?" : mc.level.getDifficulty().name()) + " res=" + (effect == null ? -1 : effect.getAmplifier());
         long lowHealthDelayValue = this.targetLowHealth ? this.lowHealthDelay.getValueInt() : this.normalFaceDelay.getValueInt();
         long remainingDelay = Math.max(0L, lowHealthDelayValue - this.timer3.getMs());
         String text7 = "[CA-face] tgt="
            + targetPlayer.getName().getString()
            + " hp="
            + DAMAGE_FORMAT.format(this.isValidTarget(targetPlayer))
            + "/"
            + DAMAGE_FORMAT.format(this.faceHealth.getValue())
            + " lowHp="
            + (this.targetLowHealth ? 1 : 0)
            + " | face="
            + (this.facePlace.getValue() ? 1 : 0)
            + " minD="
            + this.minDamage.getValue()
            + " minF="
            + this.minFaceDamage.getValue()
            + " | pred="
            + text9
            + text6
            + text2
            + text4
            + text5
            + " | brk cand="
            + this.breakCandidateCount
            + " selfSkip="
            + this.breakSelfSkipCount
            + " best="
            + DAMAGE_FORMAT.format(this.maxBreakDamage)
            + " need="
            + (this.facePlace.getValue() ? this.minFaceDamage.getValue() : this.minDamage.getValue())
            + " atk="
            + this.attackCount
            + " | place scan="
            + this.placeScanCount
            + " noBase="
            + this.placeNoBaseCount
            + " entBlk="
            + this.placeEntityBlockedCount
            + " selfSkip="
            + this.placeSelfSkipCount
            + " A="
            + this.minDamageCandidateCount
            + "("
            + DAMAGE_FORMAT.format(this.maxMinDamage)
            + ") B="
            + this.faceDamageCandidateCount
            + "("
            + DAMAGE_FORMAT.format(this.maxFaceDamage)
            + ") weak="
            + this.weakDamageCandidateCount
            + " zero="
            + this.zeroDamageCandidateCount
            + " maxSeen="
            + DAMAGE_FORMAT.format(this.maxSeenPlaceDamage)
            + " | exe calls="
            + this.placeCrystalCallCount
            + " blk="
            + this.placeBlockedByCrystalCount
            + " noSide="
            + this.placeNoSideCount
            + " swFail="
            + this.placeSwapFailCount
            + " sent="
            + this.placeSentCount
            + " faceIn="
            + remainingDelay
            + "/"
            + lowHealthDelayValue
            + "ms => "
            + text10
            + " "
            + text3;
         this.sendMessage(text7);
         this.placeCrystalCallCount = 0;
         this.placeBlockedByCrystalCount = 0;
         this.placeNoSideCount = 0;
         this.placeSwapFailCount = 0;
         this.placeSentCount = 0;
      }
   }

   private static String formatBox(AABB box2) {
      return DAMAGE_FORMAT.format(box2.minX)
         + "/"
         + DAMAGE_FORMAT.format(box2.minY)
         + "/"
         + DAMAGE_FORMAT.format(box2.minZ)
         + ">"
         + DAMAGE_FORMAT.format(box2.maxX)
         + "/"
         + DAMAGE_FORMAT.format(box2.maxY)
         + "/"
         + DAMAGE_FORMAT.format(box2.maxZ);
   }

   private static String getBlockKey(BlockState state2) {
      return BuiltInRegistries.BLOCK.getKey(state2.getBlock()).toString();
   }

   private boolean arePositionsSeparated(BlockPos pos, BlockPos pos2) {
      if (pos != null && pos2 != null && !pos.equals(pos2)) {
         int deltaX = Math.abs(pos.getX() - pos2.getX());
         int deltaZ = Math.abs(pos.getZ() - pos2.getZ());
         int deltaY = Math.abs(pos.getY() - pos2.getY());
         return deltaX == 0 && deltaZ == 0 && deltaY < 3 ? false : Math.max(deltaX, deltaZ) >= 2;
      } else {
         return false;
      }
   }

   private void attackCrystal(int entityId, Vec3 vec) {
      this.attackCrystalEntity(entityId, vec, null);
   }

   private void attackCrystalEntity(int craftSlot, Vec3 vec, Runnable action) {
      Entity entity = mc.level == null ? null : mc.level.getEntity(craftSlot);
      Vec3 vec2 = entity instanceof EndCrystal ? entity.position() : vec;
      this.executeCrystalAttack(craftSlot, vec, vec2, action);
   }

   private void executeCrystalAttack(int syncId, Vec3 vec, Vec3 vec2, Runnable action2) {
      if (this.canActAt(vec2)) {
         Runnable action = () -> {
            if (this.canActAt(vec2)) {
               boolean hasWeakness = this.antiWeakness.getValue() && mc.player.hasEffect(MobEffects.WEAKNESS);
               boolean attackSent;
               if (hasWeakness) {
                  int swordSlot = InventoryUtil.findTag(ItemTags.SWORDS);
                  if (swordSlot >= 0) {
                     int selectedSlot = mc.player.getInventory().getSelectedSlot();
                     this.selectSlot(swordSlot);

                     try {
                        attackSent = this.sendAttackPackets(syncId, vec2);
                     } finally {
                        if (this.inventorySwap.getValue()) {
                           this.selectSlot(swordSlot);
                           EntityUtil.syncInventory();
                        } else {
                           this.selectSlot(selectedSlot);
                        }
                     }
                  } else {
                     attackSent = this.sendAttackPackets(syncId, vec2);
                  }
               } else {
                  attackSent = this.sendAttackPackets(syncId, vec2);
               }

               if (attackSent) {
                  if (this.faceDebug.getValue()) {
                     this.attackCount++;
                  }

                  if (action2 != null) {
                     action2.run();
                  }
               }
            }
         };
         this.runWithRotation(vec, action);
      }
   }

   private boolean sendAttackPackets(int entityId, Vec3 vec) {
      if (CrystalTuning.holdAttack(entityId, vec)) {
         return false;
      }

      boolean sent = false;

      for (int index = 0; index < this.attackAttempts.getValueInt() && this.canActAt(vec); index++) {
         mc.player.connection.send(EntityPackets.attack(entityId));
         sent = true;
         this.performSwing(InteractionHand.MAIN_HAND);
      }

      if (!sent) {
         return false;
      }

      this.set.add(entityId);
      this.map.put(entityId, System.currentTimeMillis());
      if (this.setDead.getValue()) {
         this.map2.put(entityId, System.currentTimeMillis() + Math.max(0L, this.setDeadTime.getValueInt()));
      }

      return true;
   }

   private void placeCrystal(BlockPos pos) {
      if (pos != null && this.placedThisTick < this.placeLimit.getValueInt() && this.canActAt(this.getCrystalCenter(pos))) {
         boolean faceDebug2 = this.faceDebug.getValue();
         if (faceDebug2) {
            this.placeCrystalCallCount++;
         }

         List list = mc.level.getEntitiesOfClass(EndCrystal.class, new AABB(pos.above()), Entity::isAlive);
         if (!list.isEmpty()) {
            if (faceDebug2) {
               this.placeBlockedByCrystalCount++;
            }

            if (this.breakBlockingCrystal.getValue()) {
               EndCrystal crystal = (EndCrystal)list.get(0);
               if (!this.hiddenCrystals.contains(crystal.getId()) && !this.set.contains(crystal.getId())) {
                  this.attackCrystalEntity(crystal.getId(), this.getCrystalAttackVec(crystal), () -> {
                     this.timer2.reset();
                     this.hiddenCrystals.add(crystal.getId());
                  });
               }
            }
         } else {
            BlockState state2 = mc.level.getBlockState(pos);
            boolean solidBase = state2.is(Blocks.OBSIDIAN) || state2.is(Blocks.BEDROCK);
            if (solidBase) {
               Direction direction = BlockUtil.getPlaceSide(pos, this.placeRange.getValue());
               if (direction == null && !solidBase) {
                  if (faceDebug2) {
                     this.placeNoSideCount++;
                  }
               } else if (this.canActAt(this.getCrystalCenter(pos))) {
                  Runnable action = () -> {
                     if (this.canActAt(this.getCrystalCenter(pos))) {
                        int previousSlot = mc.player.getInventory().getSelectedSlot();
                        boolean offhandHasCrystal = mc.player.getOffhandItem().is(Items.END_CRYSTAL);
                        InteractionHand useHand = offhandHasCrystal ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
                        byte crystalSlot = -1;
                        if (!offhandHasCrystal) {
                           crystalSlot = (byte)(this.inventorySwap.getValue()
                              ? InventoryUtil.findItemInventorySlot(Items.END_CRYSTAL)
                              : InventoryUtil.findItem(Items.END_CRYSTAL));
                           if (crystalSlot < 0) {
                              if (faceDebug2) {
                                 this.placeSwapFailCount++;
                              }

                              return;
                           }

                           this.selectSlot(crystalSlot);
                        }

                        try {
                           if (!this.canActAt(this.getCrystalCenter(pos)) || this.placedThisTick >= this.placeLimit.getValueInt()) {
                              return;
                           }

                           Vec3 centerVec = new Vec3(
                              pos.getX() + 0.5,
                              pos.getY() + 1.0,
                              pos.getZ() + 0.5
                           );
                           BlockHitResult hitResult = new BlockHitResult(centerVec, Direction.UP, pos, false);
                           sendSequencedPacket(sequenceId -> new ServerboundUseItemOnPacket(useHand, hitResult, sequenceId));
                           this.placedThisTick++;
                           if (faceDebug2) {
                              this.placeSentCount++;
                           }

                           this.performSwing(useHand);
                        } finally {
                           if (!offhandHasCrystal) {
                              if (this.inventorySwap.getValue()) {
                                 this.selectSlot(crystalSlot);
                                 EntityUtil.syncInventory();
                              } else {
                                 this.selectSlot(previousSlot);
                              }
                           }
                        }

                        double placeDamage = pos.equals(this.pos8) ? this.currentPlaceDamage : this.secondPlaceDamage;
                        this.map3.put(pos, new CrystalBot.FadeAnimation(System.currentTimeMillis(), placeDamage));
                        this.sendIdPredictions(this.getCrystalCenter(pos));
                     }
                  };
                  Vec3 vec = new Vec3(
                     pos.getX() + 0.5,
                     pos.getY() + 1.0,
                     pos.getZ() + 0.5
                  );
                  this.runWithRotation(vec, action);
               }
            }
         }
      }
   }

   private void selectSlot(int slot) {
      if (this.inventorySwap.getValue()) {
         InventoryUtil.inventorySwap(slot, mc.player.getInventory().getSelectedSlot());
      } else {
         InventoryUtil.switchToSlot(slot);
      }
   }

   private void sendIdPredictions(Vec3 vec2) {
      if (this.idPredict.getValue() && this.maxEntityId > 0 && this.canActAt(vec2)) {
         int predictPacketsValue = this.predictPackets.getValueInt();
         int predictOffsetValue = this.predictOffset.getValueInt();

         for (int index = 0; index < predictPacketsValue; index++) {
            int predictedId = this.maxEntityId + predictOffsetValue + index + 1;
            Entity entity = mc.level != null ? mc.level.getEntity(predictedId) : null;
            if (entity == null || entity instanceof EndCrystal) {
               Vec3 vec = entity == null ? vec2 : entity.position();
               if (!this.canActAt(vec)) {
                  break;
               }

               mc.player.connection.send(EntityPackets.attack(predictedId));
               this.performSwing(InteractionHand.MAIN_HAND);
               this.set.add(predictedId);
               this.map.put(predictedId, System.currentTimeMillis());
            }
         }
      }
   }

   private void runWithRotation(Vec3 vec, Runnable action) {
      if (action != null) {
         CrystalBot.RotateMode rotateMode2 = this.rotateMode.getValue();
         if (vec != null && rotateMode2 != CrystalBot.RotateMode.NONE && rotateMode2 != CrystalBot.RotateMode.DEFAULT) {
            float[] array = RotationManager.getRotation(vec);
            this.sendRotation(array[0], array[1]);

            try {
               action.run();
            } finally {
               this.restoreRotation();
            }
         } else {
            action.run();
         }
      }
   }

   private void sendRotation(float yaw, float pitch) {
      if (mc.getConnection() != null && mc.player != null) {
         mc.getConnection()
            .send(new PosRot(mc.player.getX(), mc.player.getY(), mc.player.getZ(), yaw, pitch, mc.player.onGround(), MovementPackets.horizontalCollision()));
      }
   }

   private void restoreRotation() {
      if (mc.getConnection() != null && mc.player != null) {
         mc.getConnection()
            .send(
               new PosRot(
                  mc.player.getX(),
                  mc.player.getY(),
                  mc.player.getZ(),
                  mc.player.getYRot(),
                  mc.player.getXRot(),
                  mc.player.onGround(),
                  MovementPackets.horizontalCollision()
               )
            );
      }
   }

   private Vec3 getCrystalAttackVec(EndCrystal crystal) {
      if (crystal == null) {
         return null;
      }

      if (!this.relaxedRotation.getValue()) {
         return crystal.getBoundingBox().getCenter();
      }

      BlockPos pos = crystal.blockPosition().below();
      return new Vec3(
         pos.getX() + 0.5,
         pos.getY() + 1.0,
         pos.getZ() + 0.5
      );
   }

   public boolean canUseOnBlock(BlockPos pos) {
      return this.canPlaceCrystal(pos, this.protocolPlace.getValue(), false);
   }

   public boolean canPlaceCrystal(BlockPos pos2, boolean protocolCheck, boolean skipBaseCheck) {
      if (!skipBaseCheck) {
         BlockState state3 = mc.level.getBlockState(pos2);
         if (!state3.is(Blocks.OBSIDIAN) && !state3.is(Blocks.BEDROCK)) {
            return false;
         }
      }

      BlockPos pos = pos2.above();
      BlockState state2 = mc.level.getBlockState(pos);
      if (!state2.isAir() && !state2.is(Blocks.FIRE)) {
         return false;
      }

      if (protocolCheck && !mc.level.getBlockState(pos2.above(2)).isAir()) {
         return false;
      }

      double x = pos2.getX();
      double y = pos2.getY() + 1.0;
      double z = pos2.getZ();
      double x2 = pos2.getX() + 1.0;
      double y2 = pos2.getY() + (protocolCheck ? 3.0 : 2.0);
      double z2 = pos2.getZ() + 1.0;
      AABB box2 = new AABB(x, y, z, x2, y2, z2);

      for (Entity entity : mc.level.getEntitiesOfClass(Entity.class, box2, Entity::isAlive)) {
         if (!this.hiddenCrystals.contains(entity.getId()) && !(entity instanceof ExperienceOrb)) {
            if (entity instanceof EndCrystal) {
               if (!this.breakBlockingCrystal.getValue()) {
                  return false;
               }
            } else if (entity instanceof ItemEntity) {
               if (this.itemBlocking.getValue()) {
                  return false;
               }
            } else if (entity.getBoundingBox().intersects(box2)) {
               return false;
            }
         }
      }

      return true;
   }

   private AABB getPredictedBox(Player targetPlayer, int ticks) {
      if (targetPlayer != null && this.prediction.getValue() && ticks > 0) {
         AABB box2 = CrystalPrediction.predict(mc.level, targetPlayer, Math.max(0, ticks), PREDICTION_SETTINGS);
         return box2 == null ? targetPlayer.getBoundingBox() : box2;
      } else {
         return targetPlayer == null ? null : targetPlayer.getBoundingBox();
      }
   }

   private int getSelfPredictionTicks(int ticks) {
      return this.self.getValue() ? ticks : 0;
   }

   private float getEffectiveHealth(LivingEntity target2) {
      return target2.getHealth() + target2.getAbsorptionAmount();
   }

   private Vec3 getCrystalCenter(BlockPos pos) {
      return new Vec3(
         pos.getX() + 0.5,
         pos.getY() + 1.0,
         pos.getZ() + 0.5
      );
   }

   private static boolean isAnyPlayerNear(List<? extends Player> list, Vec3 vec) {
      for (Player targetPlayer : list) {
         if (targetPlayer.distanceToSqr(vec) <= 144.0) {
            return true;
         }
      }

      return false;
   }

   private void performSwing(InteractionHand interactionHand) {
      switch ((CrystalBot.SwingMode)this.swingMode.getValue()) {
         case AUTO:
            EntityUtil.swingHand(interactionHand, AntiCheat.INSTANCE.interactSwing.getValue());
            break;
         case MAIN:
            mc.player.swing(InteractionHand.MAIN_HAND);
            break;
         case OFF:
            mc.player.swing(InteractionHand.OFF_HAND);
            break;
         case PACKET:
            EntityUtil.swingHand(interactionHand, SwingSide.Server);
         case NONE:
      }
   }

   private List<Player> getTargets() {
      ArrayList<Player> list = new ArrayList<>();
      if (this.targetPlayers.getValue() && mc.level != null) {
         double targetRangeValue = this.targetRange.getValue() * this.targetRange.getValue();

         for (Player targetPlayer2 : mc.level.players()) {
            if (targetPlayer2 != mc.player
               && targetPlayer2.isAlive()
               && !targetPlayer2.isSpectator()
               && !targetPlayer2.isCreative()
               && (FlowerClient.FRIEND == null || !FlowerClient.FRIEND.isFriend(targetPlayer2))
               && mc.player.distanceToSqr(targetPlayer2) <= targetRangeValue) {
               list.add(targetPlayer2);
            }
         }

         if (this.popPriority.getValue() && this.uUID != null && System.currentTimeMillis() < this.popLockUntil) {
            for (Player targetPlayer : list) {
               if (targetPlayer.getUUID().equals(this.uUID)) {
                  return List.of(targetPlayer);
               }
            }
         } else {
            this.uUID = null;
         }

         if (this.dogPriority.getValue()) {
            ArrayList list2 = new ArrayList();

            for (Player targetPlayer3 : list) {
               if (FlowerClient.DOG != null && FlowerClient.DOG.contains(targetPlayer3.getGameProfile().name())) {
                  list2.add(targetPlayer3);
               }
            }

            if (!list2.isEmpty()) {
               return list2;
            }
         }

         return list;
      } else {
         return list;
      }
   }

   @EventListener
   public void onRender3D(Render3DEvent event) {
      if (this.calcMode.getValue() == CrystalBot.CalcMode.FRAME && !this.shouldPause()) {
         long now = System.currentTimeMillis();
         if (now - this.lastCalcTime >= 5L) {
            this.lastCalcTime = now;
            this.updateSmartCps();
            this.calculateBestActions();
         }
      }

      this.crystalPos = this.pos8;
      if (this.render.getValue() && mc.level != null) {
         long now2 = System.currentTimeMillis();
         long fadeTimeValue = this.fadeTime.getValueInt();
         if (fadeTimeValue <= 0L) {
            if (this.pos8 != null) {
               CrystalVisuals.drawPlace(this, event, this.pos8, this.currentPlaceDamage, 1.0F);
            }

            if (this.shouldDoublePlace() && this.pos9 != null) {
               CrystalVisuals.drawPlace(this, event, this.pos9, this.secondPlaceDamage, 1.0F);
            }
         } else {
            if (this.pos8 != null) {
               this.map3.put(this.pos8, new CrystalBot.FadeAnimation(now2, this.currentPlaceDamage));
            }

            if (this.shouldDoublePlace() && this.pos9 != null) {
               this.map3.put(this.pos9, new CrystalBot.FadeAnimation(now2, this.secondPlaceDamage));
            }

            this.map3.entrySet().removeIf(fadeEntry -> {
               BlockPos pos = fadeEntry.getKey();
               CrystalBot.FadeAnimation fadeAnimation = fadeEntry.getValue();
               long elapsed = now2 - fadeAnimation.startTime;
               if (elapsed >= fadeTimeValue) {
                  return true;
               }

               float progress = 1.0F - (float)elapsed / (float)fadeTimeValue;
               float alpha = (float)Math.sin(progress * 3.141592653589793 / 2.0);
               CrystalVisuals.drawPlace(this, event, pos, fadeAnimation.damage, alpha);
               return false;
            });
         }
      }
   }

   private void renderPlacement(Render3DEvent event, BlockPos pos, double z, float alpha) {
      Render3DUtil.drawFill(event.matrixStack, new AABB(pos), applyAlpha(this.fill.getValue(), alpha));
      Render3DUtil.drawBox(event.matrixStack, new AABB(pos), applyAlpha(this.box.getValue(), alpha), 1.0F);
      if (this.text.getValue() && z > 0.0) {
         Color color = this.textColor.getValue();
         int textAlpha = Math.max(0, Math.min(255, Math.round(color.getAlpha() * alpha)));
         this.renderWorldText(
            new Vec3(
               pos.getX() + 0.5,
               pos.getY() + 0.5,
               pos.getZ() + 0.5
            ),
            DAMAGE_FORMAT.format(z),
            textAlpha << 24 | color.getRGB() & 16777215,
            this.textScale.getValueFloat()
         );
      }
   }

   private static Color applyAlpha(Color color, float pitch) {
      return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.max(0, Math.min(255, Math.round(color.getAlpha() * pitch))));
   }

   private void renderWorldText(Vec3 vec, String text2, int x2, float textScale) {
      PoseStack poseStack = new PoseStack();
      Vec3 vec2 = mc.gameRenderer.getMainCamera().position();
      poseStack.translate(vec.x - vec2.x, vec.y - vec2.y, vec.z - vec2.z);
      poseStack.mulPose(mc.gameRenderer.getMainCamera().rotation());
      poseStack.scale(-0.025F * textScale, -0.025F * textScale, 0.025F * textScale);
      WorldTextRenderer.draw(poseStack, text2, -mc.font.width(text2) / 2.0F, 0.0F, x2);
   }

   public static void prepareMiningHand(BlockPos pos) {
      int toolSlot = SpeedMine.getPendingMiningToolSlot(pos);
      if (mc.player != null && toolSlot >= 0 && toolSlot < 9 && toolSlot != mc.player.getInventory().getSelectedSlot()) {
         InventoryUtil.switchToSlot(toolSlot);
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "CrystalBot";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.page == setting) {
         return "page";
      } else if (this.targetRange == setting) {
         return "targetRange";
      } else if (this.prediction == setting) {
         return "prediction";
      } else if (this.placeTicks == setting) {
         return "placeTicks";
      } else if (this.breakTicks == setting) {
         return "breakTicks";
      } else if (this.self == setting) {
         return "self";
      } else if (this.targetPlayers == setting) {
         return "targetPlayers";
      } else if (this.multitaskConfig == setting) {
         return "multitaskConfig";
      } else if (this.minDamage == setting) {
         return "minDamage";
      } else if (this.maxSelfDamage == setting) {
         return "maxSelfDamage";
      } else if (this.popPriority == setting) {
         return "popPriority";
      } else if (this.popLockTime == setting) {
         return "popLockTime";
      } else if (this.dogPriority == setting) {
         return "dogPriority";
      } else if (this.rotateMode == setting) {
         return "rotateMode";
      } else if (this.relaxedRotation == setting) {
         return "relaxedRotation";
      } else if (this.explodeMode == setting) {
         return "explodeMode";
      } else if (this.breakRange == setting) {
         return "breakRange";
      } else if (this.breakDelay == setting) {
         return "breakDelay";
      } else if (this.attackAttempts == setting) {
         return "attackAttempts";
      } else if (this.setDead == setting) {
         return "setDead";
      } else if (this.setDeadTime == setting) {
         return "setDeadTime";
      } else if (this.setDeadType == setting) {
         return "setDeadType";
      } else if (this.tpsSync == setting) {
         return "tpsSync";
      } else if (this.sequentialMode == setting) {
         return "sequentialMode";
      } else if (this.posMode == setting) {
         return "posMode";
      } else if (this.smartMinCps == setting) {
         return "smartMinCps";
      } else if (this.smartMaxCps == setting) {
         return "smartMaxCps";
      } else if (this.smartDelay == setting) {
         return "smartDelay";
      } else if (this.placeRange == setting) {
         return "placeRange";
      } else if (this.placeLimit == setting) {
         return "placeLimit";
      } else if (this.protocolPlace == setting) {
         return "protocolPlace";
      } else if (this.basePlace == setting) {
         return "basePlace";
      } else if (this.idPredict == setting) {
         return "idPredict";
      } else if (this.predictPackets == setting) {
         return "predictPackets";
      } else if (this.predictOffset == setting) {
         return "predictOffset";
      } else if (this.breakBlockingCrystal == setting) {
         return "breakBlockingCrystal";
      } else if (this.itemBlocking == setting) {
         return "itemBlocking";
      } else if (this.calcMode == setting) {
         return "calcMode";
      } else if (this.facePlace == setting) {
         return "facePlace";
      } else if (this.minFaceDamage == setting) {
         return "minFaceDamage";
      } else if (this.faceHealth == setting) {
         return "faceHealth";
      } else if (this.normalFaceDelay == setting) {
         return "normalFaceDelay";
      } else if (this.lowHealthDelay == setting) {
         return "lowHealthDelay";
      } else if (this.faceDebug == setting) {
         return "faceDebug";
      } else if (this.itemSpoof == setting) {
         return "itemSpoof";
      } else if (this.spoofOnlyWorking == setting) {
         return "spoofOnlyWorking";
      } else if (this.inventorySwap == setting) {
         return "inventorySwap";
      } else if (this.swingMode == setting) {
         return "swingMode";
      } else if (this.antiWeakness == setting) {
         return "antiWeakness";
      } else if (this.eatingPause == setting) {
         return "eatingPause";
      } else if (this.popDisableInteract == setting) {
         return "popDisableInteract";
      } else if (this.popInteractTime == setting) {
         return "popInteractTime";
      } else if (this.macePause == setting) {
         return "macePause";
      } else if (this.pushPause == setting) {
         return "pushPause";
      } else if (this.pushPauseHealth == setting) {
         return "pushPauseHealth";
      } else if (this.regearPause == setting) {
         return "regearPause";
      } else if (this.basePlaceRange == setting) {
         return "basePlaceRange";
      } else if (this.baseDelay == setting) {
         return "baseDelay";
      } else if (this.baseMin == setting) {
         return "baseMin";
      } else if (this.baseMax == setting) {
         return "baseMax";
      } else if (this.overrideMax == setting) {
         return "overrideMax";
      } else if (this.baseBalance == setting) {
         return "baseBalance";
      } else if (this.onlyBelow == setting) {
         return "onlyBelow";
      } else if (this.baseInventorySwap == setting) {
         return "baseInventorySwap";
      } else if (this.detectMining == setting) {
         return "detectMining";
      } else if (this.render == setting) {
         return "render";
      } else if (this.fill == setting) {
         return "fill";
      } else if (this.box == setting) {
         return "box";
      } else if (this.fadeTime == setting) {
         return "fadeTime";
      } else if (this.text == setting) {
         return "text";
      } else if (this.textColor == setting) {
         return "textColor";
      } else {
         return this.textScale == setting ? "textScale" : super.flowerConfigSettingFieldId(setting);
      }
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      LivingEntity target2 = FlowerPortRuntime.validTarget(this.target);
      return target2 != null ? target2 : super.evelyn$runtimeTarget();
   }

   public enum CalcMode {
      TICK,
      FRAME;
   }

   public enum ExplodeMode {
      NORMAL,
      PACKET;
   }

   private static class FadeAnimation {
      final long startTime;
      final double damage;

      FadeAnimation(long startTimeMs, double damageAmount) {
         this.startTime = startTimeMs;
         this.damage = damageAmount;
      }
   }

   public enum ItemSpoof {
      OFF,
      EMPTY,
      CRYSTAL,
      TOTEM;
   }

   public enum Page {
      MAIN,
      ROTATION,
      BREAK,
      PLACE,
      FACEPLACE,
      PAUSE,
      RENDER,
      BASE;
   }

   private static final class PerSecond {
      private final ArrayDeque<Long> samples = new ArrayDeque<>();

      void count() {
         this.samples.addLast(System.currentTimeMillis());
      }

      int getPerSecond() {
         long now = System.currentTimeMillis() - 1000L;

         while (!this.samples.isEmpty() && this.samples.peekFirst() < now) {
            this.samples.removeFirst();
         }

         return this.samples.size();
      }
   }

   public enum PosMode {
      SINGLE,
      DOUBLE,
      SMART;
   }

   private static final class QueueAverage {
      private final int limit;
      private final ArrayDeque<Double> samples = new ArrayDeque<>();

      QueueAverage(int slotId) {
         this.limit = slotId;
      }

      void add(double sample) {
         if (this.samples.size() == this.limit) {
            this.samples.removeFirst();
         }

         this.samples.addLast(sample);
      }

      double average() {
         return this.samples.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
      }

      void clear() {
         this.samples.clear();
      }
   }

   public enum RotateMode {
      DEFAULT,
      NONE,
      SMOOTH,
      ONTICK,
      C06;
   }

   public enum SequentialMode {
      STRICT,
      STRONG;
   }

   public enum SetDeadMode {
      KILL,
      VISIBILITY,
      BOTH;
   }

   public enum SwingMode {
      AUTO,
      MAIN,
      OFF,
      PACKET,
      NONE;
   }
}

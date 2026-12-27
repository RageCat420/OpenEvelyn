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
   private long b;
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
   private long d;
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
         this::a
      )
   );
   public final SliderSetting baseDelay = this.add(
      new SliderSetting(
            "BaseDelay",
            3000.0,
            0.0,
            10000.0,
            10.0,
            this::a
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
         this::a
      )
   );
   public final SliderSetting baseMax = this.add(
      new SliderSetting(
         "BaseMax",
         12.0,
         0.0,
         36.0,
         0.1,
         this::a
      )
   );
   public final SliderSetting overrideMax = this.add(
      new SliderSetting(
         "OverrideMax",
         8.0,
         0.0,
         36.0,
         0.1,
         this::a
      )
   );
   public final BooleanSetting baseBalance = this.add(new BooleanSetting("BaseBalance", true, this::a));
   public final BooleanSetting onlyBelow = this.add(new BooleanSetting("OnlyBelow", true, this::a));
   public final BooleanSetting baseInventorySwap = this.add(new BooleanSetting("BaseInventorySwap", true, this::a));
   public final BooleanSetting detectMining = this.add(new BooleanSetting("DetectMining", true, this::a));
   private final Timer timer = new Timer();
   private boolean g = true;
   private BlockPos pos7;
   private Player targetPlayer4;
   private double j;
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
   private volatile boolean m = false;
   private volatile boolean n = false;
   private volatile EndCrystal endCrystal;
   private volatile BlockPos pos8;
   private volatile double q;
   private volatile BlockPos pos9;
   private volatile double s;
   private int t = 0;
   private boolean u = false;
   private final Timer timer4 = new Timer();
   private final Timer timer5 = new Timer();
   private final Map<Integer, Long> map = new ConcurrentHashMap<>();
   private final Map<Integer, Long> map2 = new ConcurrentHashMap<>();
   public final Set<Integer> hiddenCrystals = ConcurrentHashMap.newKeySet();
   private final Map<BlockPos, CrystalBot.FadeAnimation> map3 = new ConcurrentHashMap<>();
   private final CrystalBot.QueueAverage queueAverage = new CrystalBot.QueueAverage(20);
   private final CrystalBot.PerSecond perSecond = new CrystalBot.PerSecond();
   private static final DecimalFormat C = new DecimalFormat("0.00");
   private int D = 0;
   private final Set<Integer> set = ConcurrentHashMap.newKeySet();
   private long F = 0L;
   private static final long G = 5L;
   public volatile BlockPos crystalPos;
   public volatile Player target;
   private long H = 0L;
   private static final long I = 500L;
   private int J;
   private int K;
   private int L;
   private int M;
   private int N;
   private int O;
   private int P;
   private int Q;
   private int R;
   private int S;
   private int T;
   private double U;
   private double V;
   private double W;
   private double X;
   private BlockPos pos10;
   private Vec3 vec5;
   private BlockPos aa;
   private Vec3 ab;
   private int ac;
   private int ad;
   private int ae;
   private int af;
   private int ag;
   private static final CrystalPrediction.Settings ah = new CrystalPrediction.Settings(
      true, 1.0, 1.0, 1.0
   );

   private boolean a() {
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
      return (float)this.q;
   }

   public boolean isHiddenCrystal(int var1) {
      return this.isOn() && this.hiddenCrystals.contains(var1);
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
         this.b = System.currentTimeMillis() + (long)(this.popLockTime.getValue() * 1000.0);
         if (this.popDisableInteract.getValue() && this.target != null && this.target.getUUID().equals(targetPlayer.getUUID())) {
            ClientLevel level2 = mc.level;
            mc.execute(() -> {
               if (this.isOn() && this.popDisableInteract.getValue() && mc.level == level2 && !nullCheck()) {
                  this.b();
               }
            });
         }
      }
   }

   private void b() {
      Evelyn.client.mod.modules.impl.player.InteractTweaks interactTweaks = Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE;
      if (interactTweaks != null) {
         if (this.interactTweaks2 != null && (this.interactTweaks2 != interactTweaks || this.interactTweaks2.isOn())) {
            this.d();
         }

         if (this.interactTweaks2 == null) {
            if (interactTweaks.isOff()) {
               return;
            }

            this.interactTweaks2 = interactTweaks;
            this.clientLevel = mc.level;
            interactTweaks.disable();
         }

         this.d = System.nanoTime() + (long)(this.popInteractTime.getValue() * 1e+09);
      }
   }

   private void c() {
      if (this.interactTweaks2 != null && (!this.popDisableInteract.getValue() || nullCheck() || mc.level != this.clientLevel || this.interactTweaks2.isOn() || System.nanoTime() >= this.d)) {
         this.d();
      }
   }

   private void d() {
      Evelyn.client.mod.modules.impl.player.InteractTweaks interactTweaks = this.interactTweaks2;
      this.interactTweaks2 = null;
      this.clientLevel = null;
      this.d = 0L;
      if (interactTweaks != null && interactTweaks.isOff()) {
         interactTweaks.enable();
      }
   }

   private boolean e() {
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

            List list = this.o();
            if (!list.isEmpty() && this.a((LivingEntity)list.get(0)) >= pushPauseHealthValue) {
               return true;
            }
         }

         return this.regearPause.getValue() && AutoRegear.INSTANCE != null && AutoRegear.INSTANCE.isOn() ? true : mc.screen instanceof AbstractContainerScreen;
      } else {
         return true;
      }
   }

   private boolean a(Vec3 vec) {
      return this.isEnabled() && !nullCheck() && mc.player.isAlive() && !mc.player.isSpectator() && !this.e() && !b(vec);
   }

   private static List<? extends Player> f() {
      return mc.level == null
         ? List.of()
         : mc.level
            .players()
            .stream()
            .filter(player2 -> player2 != mc.player && player2.isAlive() && Evelyn.client.mod.modules.impl.misc.IRC.shouldProtectIrcUser(player2.getGameProfile().name()))
            .toList();
   }

   private static boolean b(Vec3 vec) {
      return vec != null && a(f(), vec);
   }

   private long a(long var1) {
      if (!this.tpsSync.getValue()) {
         return var1;
      }

      float var3 = Math.max(1.0F, Math.min(20.0F, FlowerClient.SERVER.getTPS()));
      return (long)((float)var1 * (20.0F / var3));
   }

   @Override
   public void onEnable() {
      this.d();
      this.uUID = null;
      this.b = 0L;
      this.pos7 = null;
      this.targetPlayer4 = null;
      this.j = 0.0;
      this.g = true;
      this.timer.reset();
      this.endCrystal = null;
      this.pos8 = null;
      this.pos9 = null;
      this.crystalPos = null;
      this.target = null;
      this.q = 0.0;
      this.s = 0.0;
      this.m = false;
      this.u = false;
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
      this.D = 0;
      this.F = 0L;
      this.g();
   }

   @Override
   public void onDisable() {
      this.onEnable();
   }

   @Override
   public String getInfo() {
      return !this.isEnabled() ? null : C.format(this.queueAverage.average()) + "ms, " + this.perSecond.getPerSecond() + "cps";
   }

   private void g() {
      if (mc.level != null) {
         for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity.getId() > this.D) {
               this.D = entity.getId();
            }
         }
      }
   }

   private boolean h() {
      CrystalBot.PosMode posMode2 = this.posMode.getValue();
      if (posMode2 == CrystalBot.PosMode.DOUBLE) {
         return true;
      } else {
         return posMode2 == CrystalBot.PosMode.SINGLE ? false : this.u;
      }
   }

   private void i() {
      if (this.posMode.getValue() == CrystalBot.PosMode.SMART) {
         int var1 = this.perSecond.getPerSecond();
         long smartDelayValue = Math.max(0L, this.smartDelay.getValueInt());
         if (!this.u) {
            if (this.endCrystal == null && this.pos8 == null) {
               this.timer4.reset();
            } else if (var1 < this.smartMinCps.getValueInt()) {
               if (smartDelayValue == 0L || this.timer4.passedMs(smartDelayValue)) {
                  this.u = true;
                  this.timer5.reset();
               }
            } else {
               this.timer4.reset();
            }
         } else if (var1 >= this.smartMaxCps.getValueInt()) {
            if (smartDelayValue == 0L || this.timer5.passedMs(smartDelayValue)) {
               this.u = false;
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
         this.c();
      }

      if (!event.isPost() && !nullCheck() && !mc.player.isSpectator() && !this.e()) {
         if (this.setDead.getValue()) {
            this.k();
         }

         this.t = 0;
         this.i();
         if (this.calcMode.getValue() == CrystalBot.CalcMode.TICK) {
            this.l();
         }

         if (this.pos7 != null) {
            this.c(this.pos7);
         }

         long breakDelayValue = this.a((long)this.breakDelay.getValueInt());
         if (this.endCrystal != null && (breakDelayValue == 0L || this.timer2.passedMs(breakDelayValue))) {
            EndCrystal crystal = this.endCrystal;
            this.a(crystal.getId(), this.a(crystal), () -> {
               this.timer2.reset();
               if (this.sequentialMode.getValue() == CrystalBot.SequentialMode.STRONG) {
                  this.j();
               }
            });
         }

         this.j();
      } else {
         this.pos7 = null;
         this.targetPlayer4 = null;
         this.endCrystal = null;
         this.pos8 = null;
         this.pos9 = null;
      }
   }

   private void j() {
      if (this.a((Vec3)null)) {
         if (this.pos8 != null && this.t < this.placeLimit.getValueInt()) {
            if (this.m) {
               long lowHealthDelayValue = CrystalTuning.fastFace(this.n) ? this.lowHealthDelay.getValueInt() : this.normalFaceDelay.getValueInt();
               if (this.timer3.passedMs(lowHealthDelayValue)) {
                  this.d(this.pos8);
                  if (this.h() && this.pos9 != null && this.t < this.placeLimit.getValueInt()) {
                     this.d(this.pos9);
                  }

                  this.timer3.reset();
               }
            } else {
               this.d(this.pos8);
               if (this.h() && this.pos9 != null && this.t < this.placeLimit.getValueInt()) {
                  this.d(this.pos9);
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
            BlockPos pos = this.h() ? this.pos9 : null;
            boolean var6 = false;
            if (pos2 != null) {
               double var7 = (pos2.getX() + 0.5 - clientboundSoundPacket.getX())
                     * (pos2.getX() + 0.5 - clientboundSoundPacket.getX())
                  + (pos2.getY() + 1.0 - clientboundSoundPacket.getY())
                     * (pos2.getY() + 1.0 - clientboundSoundPacket.getY())
                  + (pos2.getZ() + 0.5 - clientboundSoundPacket.getZ())
                     * (pos2.getZ() + 0.5 - clientboundSoundPacket.getZ());
               if (var7 <= 144.0) {
                  var6 = true;
               }
            }

            if (!var6 && pos != null) {
               double var17 = (pos.getX() + 0.5 - clientboundSoundPacket.getX())
                     * (pos.getX() + 0.5 - clientboundSoundPacket.getX())
                  + (pos.getY() + 1.0 - clientboundSoundPacket.getY())
                     * (pos.getY() + 1.0 - clientboundSoundPacket.getY())
                  + (pos.getZ() + 0.5 - clientboundSoundPacket.getZ())
                     * (pos.getZ() + 0.5 - clientboundSoundPacket.getZ());
               if (var17 <= 144.0) {
                  var6 = true;
               }
            }

            if (var6 && mc.player != null) {
               mc.execute(() -> {
                  if (this.isEnabled() && this.t < this.placeLimit.getValueInt()) {
                     this.j();
                  }
               });
               this.map.clear();
            }
         }

         if (packet instanceof ClientboundAddEntityPacket clientboundAddEntityPacket) {
            int var11 = clientboundAddEntityPacket.getId();
            if (var11 > this.D) {
               this.D = var11;
            }

            if (this.explodeMode.getValue() == CrystalBot.ExplodeMode.PACKET && clientboundAddEntityPacket.getType() == EntityType.END_CRYSTAL) {
               Vec3 vec4 = new Vec3(clientboundAddEntityPacket.getX(), clientboundAddEntityPacket.getY(), clientboundAddEntityPacket.getZ());
               if (mc.player != null && mc.player.distanceToSqr(vec4) <= this.breakRange.getValue() * this.breakRange.getValue()) {
                  boolean var15 = false;
                  if (this.pos8 != null) {
                     Vec3 vec = new Vec3(
                        this.pos8.getX() + 0.5,
                        this.pos8.getY() + 1.0,
                        this.pos8.getZ() + 0.5
                     );
                     if (vec4.distanceToSqr(vec) <= 1.44) {
                        var15 = true;
                     }
                  }

                  if (!var15 && this.h() && this.pos9 != null) {
                     Vec3 vec3 = new Vec3(
                        this.pos9.getX() + 0.5,
                        this.pos9.getY() + 1.0,
                        this.pos9.getZ() + 0.5
                     );
                     if (vec4.distanceToSqr(vec3) <= 1.44) {
                        var15 = true;
                     }
                  }

                  if (this.pos8 != null && !var15) {
                     return;
                  }

                  Vec3 vec2 = this.relaxedRotation.getValue()
                     ? new Vec3(
                        Math.floor(clientboundAddEntityPacket.getX()) + 0.5,
                        Math.floor(clientboundAddEntityPacket.getY()),
                        Math.floor(clientboundAddEntityPacket.getZ()) + 0.5
                     )
                     : vec4;
                  this.a(var11, vec2, vec4, () -> {
                     if (this.sequentialMode.getValue() == CrystalBot.SequentialMode.STRONG) {
                        mc.execute(() -> {
                           if (this.isEnabled() && this.t < this.placeLimit.getValueInt()) {
                              this.j();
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
               int var14 = (Integer)intListIterator.next();
               Long long2 = this.map.remove(var14);
               if (long2 != null) {
                  this.perSecond.count();
                  this.queueAverage.add(System.currentTimeMillis() - long2);
               }

               this.set.remove(var14);
               this.hiddenCrystals.remove(var14);
               this.map2.remove(var14);
            }
         }
      }
   }

   @EventListener
   public void onEntitySpawn(EntitySpawnedEvent event) {
      if (!nullCheck() && event.getEntity() instanceof EndCrystal crystal) {
         if (this.a(crystal.position())) {
            boolean var5 = this.pos8 != null && (crystal.blockPosition().below().equals(this.pos8) || crystal.getBoundingBox().intersects(new AABB(this.pos8.above())));
            boolean var4 = this.h()
               && this.pos9 != null
               && (crystal.blockPosition().below().equals(this.pos9) || crystal.getBoundingBox().intersects(new AABB(this.pos9.above())));
            if (var5 || var4) {
               this.a(crystal.getId(), this.a(crystal), () -> {
                  this.timer2.reset();
                  if (this.sequentialMode.getValue() == CrystalBot.SequentialMode.STRONG && this.t < this.placeLimit.getValueInt()) {
                     this.j();
                  }
               });
            }
         }
      }
   }

   private void k() {
      if (!this.map2.isEmpty() && mc.level != null) {
         long var1 = System.currentTimeMillis();
         ArrayList list = new ArrayList();

         for (Entry entry : this.map2.entrySet()) {
            if (var1 >= (Long)entry.getValue()) {
               int var6 = (Integer)entry.getKey();
               list.add(var6);
               Entity entity = mc.level.getEntity(var6);
               if (entity != null) {
                  if (this.setDeadType.getValue() == CrystalBot.SetDeadMode.KILL || this.setDeadType.getValue() == CrystalBot.SetDeadMode.BOTH) {
                     mc.level.removeEntity(var6, RemovalReason.KILLED);
                  }

                  if (this.setDeadType.getValue() == CrystalBot.SetDeadMode.VISIBILITY || this.setDeadType.getValue() == CrystalBot.SetDeadMode.BOTH) {
                     this.hiddenCrystals.add(var6);
                  }
               }
            }
         }

         list.forEach(this.map2::remove);
      }
   }

   private synchronized void l() {
      if (mc.level != null && mc.player != null) {
         List<Player> list2 = this.o();
         List list = f();
         if (list2.isEmpty()) {
            this.pos7 = null;
            this.targetPlayer4 = null;
            this.endCrystal = null;
            this.pos8 = null;
            this.pos9 = null;
            this.q = 0.0;
            this.s = 0.0;
            this.m = false;
            this.target = null;
         } else {
            Player targetPlayer = (Player)list2.get(0);
            this.target = targetPlayer;
            float var4 = this.a((LivingEntity)targetPlayer);
            boolean faceHealth2 = var4 <= this.faceHealth.getValue();
            this.n = faceHealth2;
            boolean faceDebug2 = this.faceDebug.getValue();
            if (faceDebug2) {
               this.J = 0;
               this.K = 0;
               this.L = 0;
               this.M = 0;
               this.N = 0;
               this.O = 0;
               this.P = 0;
               this.Q = 0;
               this.R = 0;
               this.S = 0;
               this.T = 0;
               this.U = 0.0;
               this.V = 0.0;
               this.W = 0.0;
               this.X = 0.0;
               this.pos10 = null;
               this.vec5 = null;
               this.aa = null;
               this.ab = null;
            }

            EndCrystal crystal = null;
            double var8 = 0.0;

            try {
               for (Entity entity : mc.level
                  .getEntitiesOfClass(EndCrystal.class, mc.player.getBoundingBox().inflate(this.breakRange.getValue()), Entity::isAlive)) {
                  if (!this.set.contains(entity.getId())
                     && !this.hiddenCrystals.contains(entity.getId())
                     && !(mc.player.distanceToSqr(entity) > this.breakRange.getValue() * this.breakRange.getValue())
                     && !a(list, entity.position())) {
                     AABB box2 = this.a(mc.player, this.b(this.breakTicks.getValueInt()));
                     float var13 = CrystalTuning.breakSelf(mc.level, mc.player, box2, entity.position(), null, false);
                     if (var13 > this.maxSelfDamage.getValue()) {
                        if (faceDebug2) {
                           this.S++;
                        }
                     } else {
                        if (faceDebug2) {
                           this.R++;
                        }

                        for (Player targetPlayer3 : list2) {
                           AABB box3 = this.a(targetPlayer3, this.breakTicks.getValueInt());
                           float var17 = CrystalExtras.breakDamage(mc.level, targetPlayer3, box3, entity.position(), null, false);
                           if (faceDebug2 && var17 > this.X) {
                              this.X = var17;
                           }

                           double facePlaceValue = this.facePlace.getValue() ? this.minFaceDamage.getValue() : this.minDamage.getValue();
                           if (var17 >= facePlaceValue && var17 > var8) {
                              var8 = var17;
                              crystal = (EndCrystal)entity;
                           }
                        }
                     }
                  }
               }
            } catch (Exception error2) {
            }

            BlockPos pos6 = null;
            double var44 = -9999.0;
            double var45 = 0.0;
            BlockPos pos5 = null;
            double var47 = -9999.0;
            double var48 = 0.0;
            BlockPos pos2 = null;
            double var21 = 0.0;
            BlockPos pos = null;
            double var24 = 0.0;

            try {
               BlockPos pos3 = mc.player.blockPosition();
               int placeRangeValue = (int)Math.ceil(this.placeRange.getValue());

               for (int index = -placeRangeValue; index <= placeRangeValue; index++) {
                  for (int index3 = -placeRangeValue; index3 <= placeRangeValue; index3++) {
                     for (int index2 = -placeRangeValue; index2 <= placeRangeValue; index2++) {
                        BlockPos pos4 = pos3.offset(index, index3, index2);
                        if (!(mc.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos4)) > this.placeRange.getValue() * this.placeRange.getValue())) {
                           if (faceDebug2) {
                              this.J++;
                           }

                           if (!this.canUseOnBlock(pos4)) {
                              if (faceDebug2) {
                                 BlockState state2 = mc.level.getBlockState(pos4);
                                 if (!state2.is(Blocks.OBSIDIAN) && !state2.is(Blocks.BEDROCK)) {
                                    this.K++;
                                 } else {
                                    this.L++;
                                 }
                              }
                           } else {
                              Vec3 vec = new Vec3(
                                 pos4.getX() + 0.5,
                                 pos4.getY() + 1.0,
                                 pos4.getZ() + 0.5
                              );
                              if (!a(list, vec)) {
                                 AABB box5 = this.a(mc.player, this.b(this.placeTicks.getValueInt()));
                                 float var34 = CrystalTuning.placeSelf(mc.level, mc.player, box5, vec, null, false);
                                 if (var34 > this.maxSelfDamage.getValue()) {
                                    if (faceDebug2) {
                                       this.M++;
                                    }
                                 } else {
                                    for (Player targetPlayer2 : list2) {
                                       AABB box4 = this.a(targetPlayer2, this.placeTicks.getValueInt());
                                       float var38 = CrystalExtras.placeDamage(mc.level, targetPlayer2, box4, vec, null, false);
                                       if (faceDebug2) {
                                          if (this.aa == null) {
                                             this.aa = pos4;
                                             this.ab = vec;
                                          }

                                          if (var38 > this.U) {
                                             this.U = var38;
                                             this.pos10 = pos4;
                                             this.vec5 = vec;
                                          }

                                          if (var38 >= this.minDamage.getValue()) {
                                             this.N++;
                                             if (var38 > this.V) {
                                                this.V = var38;
                                             }
                                          } else if (this.facePlace.getValue() && var38 >= this.minFaceDamage.getValue()) {
                                             this.O++;
                                             if (var38 > this.W) {
                                                this.W = var38;
                                             }
                                          } else if (var38 > 0.0F) {
                                             this.P++;
                                          } else {
                                             this.Q++;
                                          }
                                       }

                                       if (var38 >= this.minDamage.getValue()) {
                                          double var39 = var38;
                                          var39 = CrystalTuning.score(var39, pos4, targetPlayer2);
                                          if (var39 > var44) {
                                             if (pos6 != null && this.a(pos4, pos6)) {
                                                var47 = var44;
                                                pos5 = pos6;
                                                var48 = var45;
                                             }

                                             var44 = var39;
                                             pos6 = pos4;
                                             var45 = var38;
                                          } else if (var39 > var47 && (pos6 == null || this.a(pos6, pos4))) {
                                             var47 = var39;
                                             pos5 = pos4;
                                             var48 = var38;
                                          }
                                       }

                                       if (this.facePlace.getValue() && var38 >= this.minFaceDamage.getValue() && var38 < this.minDamage.getValue()) {
                                          if (var38 > var21) {
                                             if (pos2 != null && this.a(pos4, pos2)) {
                                                var24 = var21;
                                                pos = pos2;
                                             }

                                             var21 = var38;
                                             pos2 = pos4;
                                          } else if (var38 > var24 && (pos2 == null || this.a(pos2, pos4))) {
                                             var24 = var38;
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

            boolean var49 = this.h();
            if (pos6 != null) {
               this.pos8 = pos6;
               this.q = var45;
               if (var49 && pos5 != null) {
                  this.pos9 = pos5;
                  this.s = var48;
               } else {
                  this.pos9 = null;
                  this.s = 0.0;
               }

               this.m = false;
            } else if (this.facePlace.getValue() && pos2 != null) {
               this.pos8 = pos2;
               this.q = var21;
               if (var49 && pos != null) {
                  this.pos9 = pos;
                  this.s = var24;
               } else {
                  this.pos9 = null;
                  this.s = 0.0;
               }

               this.m = true;
            } else {
               this.pos8 = null;
               this.q = 0.0;
               this.pos9 = null;
               this.s = 0.0;
               this.m = false;
            }

            this.endCrystal = crystal;
            this.a(list2, Math.max(var8, this.q));
            if (faceDebug2) {
               this.a(targetPlayer, pos6, var45, pos2, var21);
            }
         }
      }
   }

   private float a(BlockPos pos, Player targetPlayer) {
      int placeTicksValue = targetPlayer == mc.player ? this.b(this.placeTicks.getValueInt()) : this.placeTicks.getValueInt();
      return AutoCrystalDamage.calculate(mc.level, targetPlayer, this.a(targetPlayer, placeTicksValue), this.e(pos), pos, false);
   }

   private boolean a(Player targetPlayer) {
      return targetPlayer != null
         && targetPlayer != mc.player
         && targetPlayer.isAlive()
         && !targetPlayer.isSpectator()
         && !targetPlayer.isCreative()
         && mc.player.distanceToSqr(targetPlayer) <= this.targetRange.getValue() * this.targetRange.getValue()
         && (FlowerClient.FRIEND == null || !FlowerClient.FRIEND.isFriend(targetPlayer));
   }

   private boolean m() {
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

   private boolean a(BlockPos pos) {
      return this.detectMining.getValue()
         && (FlowerClient.BREAK != null && FlowerClient.BREAK.isMining(pos) || SpeedMine.INSTANCE != null && pos.equals(SpeedMine.getBreakPos()));
   }

   private Direction b(BlockPos pos) {
      if (nullCheck()
         || !mc.level.hasChunkAt(pos)
         || !mc.level.getBlockState(pos).canBeReplaced()
         || this.a(pos)
         || mc.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos)) > this.basePlaceRange.getValue() * this.basePlaceRange.getValue()
         || !this.canPlaceCrystal(pos, this.protocolPlace.getValue(), true)) {
         return null;
      } else {
         return !mc.level.getEntitiesOfClass(Entity.class, new AABB(pos), Entity::isAlive).isEmpty()
            ? null
            : BlockUtil.getPlaceSide(pos, this.basePlaceRange.getValue());
      }
   }

   private boolean b(BlockPos pos, Player targetPlayer) {
      if (this.a(targetPlayer) && (!this.onlyBelow.getValue() || !(pos.getY() + 0.5 > targetPlayer.getY()))) {
         if (b(this.e(pos))) {
            return false;
         }

         float var3 = this.a(pos, mc.player);
         float var4 = this.a(pos, targetPlayer);
         if (!(var3 > this.baseMax.getValue())
            && (!(var4 < this.a((LivingEntity)targetPlayer)) || !(var4 < this.baseMin.getValue()) && (!this.baseBalance.getValue() || !(var4 < var3)))) {
            if (FlowerClient.FRIEND != null) {
               for (Player targetPlayer2 : mc.level.players()) {
                  if (targetPlayer2.isAlive()
                     && FlowerClient.FRIEND.isFriend(targetPlayer2)
                     && targetPlayer2.distanceToSqr(this.e(pos)) <= 144.0
                     && this.a(pos, targetPlayer2) >= this.a((LivingEntity)targetPlayer2)) {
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

   private void a(List<Player> list, double var2) {
      this.pos7 = null;
      this.targetPlayer4 = null;
      this.j = 0.0;
      if (this.basePlace.getValue() && this.m() && !(var2 > this.overrideMax.getValue()) && (this.g || this.timer.passedMs(this.baseDelay.getValue()))) {
         int placeRangeValue = (int)Math.ceil(Math.min(this.placeRange.getValue(), this.basePlaceRange.getValue()) + 1.5);
         BlockPos pos2 = mc.player.blockPosition();
         double var6 = var2;

         for (int index = -placeRangeValue; index <= placeRangeValue; index++) {
            for (int index2 = -placeRangeValue; index2 <= placeRangeValue; index2++) {
               for (int index3 = -placeRangeValue; index3 <= placeRangeValue; index3++) {
                  BlockPos pos = pos2.offset(index, index2, index3);
                  if (this.b(pos) != null) {
                     float var12 = this.a(pos, mc.player);
                     if (!(var12 > this.baseMax.getValue())) {
                        for (Player targetPlayer : list) {
                           if (!this.onlyBelow.getValue() || !(pos.getY() + 0.5 > targetPlayer.getY())) {
                              float var15 = this.a(pos, targetPlayer);
                              boolean var16 = var15 >= this.a((LivingEntity)targetPlayer);
                              if (!(var15 <= var6)
                                 && (var16 || !(var15 < this.baseMin.getValue()) && (!this.baseBalance.getValue() || !(var15 < var12)))
                                 && this.b(pos, targetPlayer)) {
                                 var6 = var15;
                                 this.pos7 = pos;
                                 this.targetPlayer4 = targetPlayer;
                                 this.j = var15;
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
            this.q = 0.0;
            this.s = 0.0;
            this.target = this.targetPlayer4;
         }
      }
   }

   private void c(BlockPos pos) {
      if (pos != null && this.basePlace.getValue() && this.a(this.e(pos)) && (this.g || this.timer.passedMs(this.baseDelay.getValue()))) {
         Player targetPlayer = this.targetPlayer4;
         Direction direction = this.b(pos);
         if (direction != null && this.b(pos, targetPlayer) && this.o().contains(targetPlayer)) {
            this.a(
               Vec3.atCenterOf(pos),
               () -> {
                  if (this.a(this.e(pos)) && this.b(pos) != null && this.b(pos, targetPlayer)) {
                     boolean var4 = mc.player.getOffhandItem().is(Items.OBSIDIAN);
                     int baseInventorySwapValue = var4
                        ? -1
                        : (this.baseInventorySwap.getValue() ? InventoryUtil.findBlockInventorySlot(Blocks.OBSIDIAN) : InventoryUtil.findBlock(Blocks.OBSIDIAN));
                     if (var4 || baseInventorySwapValue >= 0) {
                        int var6 = mc.player.getInventory().getSelectedSlot();

                        try {
                           if (!var4) {
                              if (this.baseInventorySwap.getValue()) {
                                 InventoryUtil.inventorySwap(baseInventorySwapValue, var6);
                              } else {
                                 InventoryUtil.switchToSlot(baseInventorySwapValue);
                              }
                           }

                           if (this.a(this.e(pos))) {
                              BlockUtil.clickBlock(
                                 pos.relative(direction), direction.getOpposite(), false, var4 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, true
                              );
                              BlockUtil.placedPos.add(pos);
                              this.g = false;
                              this.timer.reset();
                              this.map3.put(pos, new CrystalBot.FadeAnimation(System.currentTimeMillis(), this.j));
                              return;
                           }
                        } finally {
                           if (!var4) {
                              if (this.baseInventorySwap.getValue()) {
                                 InventoryUtil.inventorySwap(baseInventorySwapValue, var6);
                                 EntityUtil.syncInventory();
                              } else {
                                 InventoryUtil.switchToSlot(var6);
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

   private void a(Player targetPlayer, BlockPos pos3, double var3, BlockPos pos2, double var6) {
      long var8 = System.currentTimeMillis();
      if (var8 - this.H >= 500L) {
         this.H = var8;
         String text10;
         String text3;
         if (pos3 != null) {
            text10 = "NORMAL";
            text3 = pos3.toShortString() + " dmg=" + C.format(var3);
         } else if (pos2 != null) {
            text10 = "FACEPLACE";
            text3 = pos2.toShortString() + " dmg=" + C.format(var6);
         } else {
            text10 = "NONE";
            String text8;
            if (this.J == 0) {
               text8 = "no pos in range";
            } else if (this.K + this.L >= this.J) {
               text8 = "all pos unusable (noBase/entBlk)";
            } else if (this.M > 0 && this.K + this.L + this.M >= this.J) {
               text8 = "usable pos all self-blocked";
            } else if (this.U <= 0.0) {
               text8 = "all dmg=0 (exposure/wrong box)";
            } else if (!this.facePlace.getValue()) {
               text8 = "facePlace off";
            } else if (this.U < this.minFaceDamage.getValue()) {
               text8 = "max dmg < minFace (" + C.format(this.U) + ")";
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
               double var15 = (box2.minX + box2.maxX) * 0.5;
               double var17 = (box2.minZ + box2.maxZ) * 0.5;
               double var19 = var15 - targetPlayer.getX();
               double var21 = box2.minY - targetPlayer.getY();
               double var23 = var17 - targetPlayer.getZ();
               boolean var25 = mc.level != null
                  && mc.level.getBlockState(BlockPos.containing(var15, box2.minY + 0.1, var17)).blocksMotion();
               text6 = " snapBox off=(" + C.format(var19) + "," + C.format(var21) + "," + C.format(var23) + ") inBlock=" + (var25 ? 1 : 0);
            }
         }

         String text5 = "";
         BlockPos pos4 = this.pos10 != null ? this.pos10 : this.aa;
         Vec3 vec = this.vec5 != null ? this.vec5 : this.ab;
         if (pos4 != null && vec != null) {
            AABB box3 = this.prediction.getValue() ? RemotePredictionTracker.box(targetPlayer, this.placeTicks.getValueInt()) : null;
            float var18 = AutoCrystalDamage.calculate(mc.level, targetPlayer, targetPlayer.getBoundingBox(), vec, null, false);
            text5 = " | cmp pos="
               + pos4.toShortString()
               + " snapDmg="
               + C.format(this.U)
               + " realDmg="
               + C.format(var18)
               + (box3 != null ? " snapBB=" + a(box3) : "")
               + " realBB="
               + a(targetPlayer.getBoundingBox());
         }

         String text2 = "";
         if (mc.level != null) {
            text2 = " feet=" + a(mc.level.getBlockState(targetPlayer.blockPosition())) + " floor=" + a(mc.level.getBlockState(targetPlayer.blockPosition().below()));
         }

         MobEffectInstance effect = targetPlayer.getEffect(MobEffects.RESISTANCE);
         String text4 = " diff=" + (mc.level == null ? "?" : mc.level.getDifficulty().name()) + " res=" + (effect == null ? -1 : effect.getAmplifier());
         long lowHealthDelayValue = this.n ? this.lowHealthDelay.getValueInt() : this.normalFaceDelay.getValueInt();
         long var22 = Math.max(0L, lowHealthDelayValue - this.timer3.getMs());
         String text7 = "[CA-face] tgt="
            + targetPlayer.getName().getString()
            + " hp="
            + C.format(this.a(targetPlayer))
            + "/"
            + C.format(this.faceHealth.getValue())
            + " lowHp="
            + (this.n ? 1 : 0)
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
            + this.R
            + " selfSkip="
            + this.S
            + " best="
            + C.format(this.X)
            + " need="
            + (this.facePlace.getValue() ? this.minFaceDamage.getValue() : this.minDamage.getValue())
            + " atk="
            + this.T
            + " | place scan="
            + this.J
            + " noBase="
            + this.K
            + " entBlk="
            + this.L
            + " selfSkip="
            + this.M
            + " A="
            + this.N
            + "("
            + C.format(this.V)
            + ") B="
            + this.O
            + "("
            + C.format(this.W)
            + ") weak="
            + this.P
            + " zero="
            + this.Q
            + " maxSeen="
            + C.format(this.U)
            + " | exe calls="
            + this.ac
            + " blk="
            + this.ad
            + " noSide="
            + this.ae
            + " swFail="
            + this.af
            + " sent="
            + this.ag
            + " faceIn="
            + var22
            + "/"
            + lowHealthDelayValue
            + "ms => "
            + text10
            + " "
            + text3;
         this.sendMessage(text7);
         this.ac = 0;
         this.ad = 0;
         this.ae = 0;
         this.af = 0;
         this.ag = 0;
      }
   }

   private static String a(AABB box2) {
      return C.format(box2.minX)
         + "/"
         + C.format(box2.minY)
         + "/"
         + C.format(box2.minZ)
         + ">"
         + C.format(box2.maxX)
         + "/"
         + C.format(box2.maxY)
         + "/"
         + C.format(box2.maxZ);
   }

   private static String a(BlockState state2) {
      return BuiltInRegistries.BLOCK.getKey(state2.getBlock()).toString();
   }

   private boolean a(BlockPos pos, BlockPos pos2) {
      if (pos != null && pos2 != null && !pos.equals(pos2)) {
         int var3 = Math.abs(pos.getX() - pos2.getX());
         int var4 = Math.abs(pos.getZ() - pos2.getZ());
         int var5 = Math.abs(pos.getY() - pos2.getY());
         return var3 == 0 && var4 == 0 && var5 < 3 ? false : Math.max(var3, var4) >= 2;
      } else {
         return false;
      }
   }

   private void a(int var1, Vec3 vec) {
      this.a(var1, vec, null);
   }

   private void a(int var1, Vec3 vec, Runnable action) {
      Entity entity = mc.level == null ? null : mc.level.getEntity(var1);
      Vec3 vec2 = entity instanceof EndCrystal ? entity.position() : vec;
      this.a(var1, vec, vec2, action);
   }

   private void a(int var1, Vec3 vec, Vec3 vec2, Runnable action2) {
      if (this.a(vec2)) {
         Runnable action = () -> {
            if (this.a(vec2)) {
               boolean var5x = this.antiWeakness.getValue() && mc.player.hasEffect(MobEffects.WEAKNESS);
               boolean var4x;
               if (var5x) {
                  int var6 = InventoryUtil.findTag(ItemTags.SWORDS);
                  if (var6 >= 0) {
                     int var7 = mc.player.getInventory().getSelectedSlot();
                     this.a(var6);

                     try {
                        var4x = this.b(var1, vec2);
                     } finally {
                        if (this.inventorySwap.getValue()) {
                           this.a(var6);
                           EntityUtil.syncInventory();
                        } else {
                           this.a(var7);
                        }
                     }
                  } else {
                     var4x = this.b(var1, vec2);
                  }
               } else {
                  var4x = this.b(var1, vec2);
               }

               if (var4x) {
                  if (this.faceDebug.getValue()) {
                     this.T++;
                  }

                  if (action2 != null) {
                     action2.run();
                  }
               }
            }
         };
         this.a(vec, action);
      }
   }

   private boolean b(int var1, Vec3 vec) {
      if (CrystalTuning.holdAttack(var1, vec)) {
         return false;
      }

      boolean var3 = false;

      for (int index = 0; index < this.attackAttempts.getValueInt() && this.a(vec); index++) {
         mc.player.connection.send(EntityPackets.attack(var1));
         var3 = true;
         this.a(InteractionHand.MAIN_HAND);
      }

      if (!var3) {
         return false;
      }

      this.set.add(var1);
      this.map.put(var1, System.currentTimeMillis());
      if (this.setDead.getValue()) {
         this.map2.put(var1, System.currentTimeMillis() + Math.max(0L, this.setDeadTime.getValueInt()));
      }

      return true;
   }

   private void d(BlockPos pos) {
      if (pos != null && this.t < this.placeLimit.getValueInt() && this.a(this.e(pos))) {
         boolean faceDebug2 = this.faceDebug.getValue();
         if (faceDebug2) {
            this.ac++;
         }

         List list = mc.level.getEntitiesOfClass(EndCrystal.class, new AABB(pos.above()), Entity::isAlive);
         if (!list.isEmpty()) {
            if (faceDebug2) {
               this.ad++;
            }

            if (this.breakBlockingCrystal.getValue()) {
               EndCrystal crystal = (EndCrystal)list.get(0);
               if (!this.hiddenCrystals.contains(crystal.getId()) && !this.set.contains(crystal.getId())) {
                  this.a(crystal.getId(), this.a(crystal), () -> {
                     this.timer2.reset();
                     this.hiddenCrystals.add(crystal.getId());
                  });
               }
            }
         } else {
            BlockState state2 = mc.level.getBlockState(pos);
            boolean var5 = state2.is(Blocks.OBSIDIAN) || state2.is(Blocks.BEDROCK);
            if (var5) {
               Direction direction = BlockUtil.getPlaceSide(pos, this.placeRange.getValue());
               if (direction == null && !var5) {
                  if (faceDebug2) {
                     this.ae++;
                  }
               } else if (this.a(this.e(pos))) {
                  Runnable action = () -> {
                     if (this.a(this.e(pos))) {
                        int var3x = mc.player.getInventory().getSelectedSlot();
                        boolean var4x = mc.player.getOffhandItem().is(Items.END_CRYSTAL);
                        InteractionHand var5x = var4x ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
                        byte var6x = -1;
                        if (!var4x) {
                           var6x = (byte)(this.inventorySwap.getValue()
                              ? InventoryUtil.findItemInventorySlot(Items.END_CRYSTAL)
                              : InventoryUtil.findItem(Items.END_CRYSTAL));
                           if (var6x < 0) {
                              if (faceDebug2) {
                                 this.af++;
                              }

                              return;
                           }

                           this.a(var6x);
                        }

                        try {
                           if (!this.a(this.e(pos)) || this.t >= this.placeLimit.getValueInt()) {
                              return;
                           }

                           Vec3 var7x = new Vec3(
                              pos.getX() + 0.5,
                              pos.getY() + 1.0,
                              pos.getZ() + 0.5
                           );
                           BlockHitResult var8x = new BlockHitResult(var7x, Direction.UP, pos, false);
                           sendSequencedPacket(var2xx -> new ServerboundUseItemOnPacket(var5x, var8x, var2xx));
                           this.t++;
                           if (faceDebug2) {
                              this.ag++;
                           }

                           this.a(var5x);
                        } finally {
                           if (!var4x) {
                              if (this.inventorySwap.getValue()) {
                                 this.a(var6x);
                                 EntityUtil.syncInventory();
                              } else {
                                 this.a(var3x);
                              }
                           }
                        }

                        double var12 = pos.equals(this.pos8) ? this.q : this.s;
                        this.map3.put(pos, new CrystalBot.FadeAnimation(System.currentTimeMillis(), var12));
                        this.c(this.e(pos));
                     }
                  };
                  Vec3 vec = new Vec3(
                     pos.getX() + 0.5,
                     pos.getY() + 1.0,
                     pos.getZ() + 0.5
                  );
                  this.a(vec, action);
               }
            }
         }
      }
   }

   private void a(int var1) {
      if (this.inventorySwap.getValue()) {
         InventoryUtil.inventorySwap(var1, mc.player.getInventory().getSelectedSlot());
      } else {
         InventoryUtil.switchToSlot(var1);
      }
   }

   private void c(Vec3 vec2) {
      if (this.idPredict.getValue() && this.D > 0 && this.a(vec2)) {
         int predictPacketsValue = this.predictPackets.getValueInt();
         int predictOffsetValue = this.predictOffset.getValueInt();

         for (int index = 0; index < predictPacketsValue; index++) {
            int var5 = this.D + predictOffsetValue + index + 1;
            Entity entity = mc.level != null ? mc.level.getEntity(var5) : null;
            if (entity == null || entity instanceof EndCrystal) {
               Vec3 vec = entity == null ? vec2 : entity.position();
               if (!this.a(vec)) {
                  break;
               }

               mc.player.connection.send(EntityPackets.attack(var5));
               this.a(InteractionHand.MAIN_HAND);
               this.set.add(var5);
               this.map.put(var5, System.currentTimeMillis());
            }
         }
      }
   }

   private void a(Vec3 vec, Runnable action) {
      if (action != null) {
         CrystalBot.RotateMode rotateMode2 = this.rotateMode.getValue();
         if (vec != null && rotateMode2 != CrystalBot.RotateMode.NONE && rotateMode2 != CrystalBot.RotateMode.DEFAULT) {
            float[] array = RotationManager.getRotation(vec);
            this.a(array[0], array[1]);

            try {
               action.run();
            } finally {
               this.n();
            }
         } else {
            action.run();
         }
      }
   }

   private void a(float var1, float var2) {
      if (mc.getConnection() != null && mc.player != null) {
         mc.getConnection()
            .send(new PosRot(mc.player.getX(), mc.player.getY(), mc.player.getZ(), var1, var2, mc.player.onGround(), MovementPackets.horizontalCollision()));
      }
   }

   private void n() {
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

   private Vec3 a(EndCrystal crystal) {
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

   public boolean canPlaceCrystal(BlockPos pos2, boolean var2, boolean var3) {
      if (!var3) {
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

      if (var2 && !mc.level.getBlockState(pos2.above(2)).isAir()) {
         return false;
      }

      double var6 = pos2.getX();
      double var8 = pos2.getY() + 1.0;
      double var10 = pos2.getZ();
      double var12 = pos2.getX() + 1.0;
      double var14 = pos2.getY() + (var2 ? 3.0 : 2.0);
      double var16 = pos2.getZ() + 1.0;
      AABB box2 = new AABB(var6, var8, var10, var12, var14, var16);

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

   private AABB a(Player targetPlayer, int var2) {
      if (targetPlayer != null && this.prediction.getValue() && var2 > 0) {
         AABB box2 = CrystalPrediction.predict(mc.level, targetPlayer, Math.max(0, var2), ah);
         return box2 == null ? targetPlayer.getBoundingBox() : box2;
      } else {
         return targetPlayer == null ? null : targetPlayer.getBoundingBox();
      }
   }

   private int b(int var1) {
      return this.self.getValue() ? var1 : 0;
   }

   private float a(LivingEntity target2) {
      return target2.getHealth() + target2.getAbsorptionAmount();
   }

   private Vec3 e(BlockPos pos) {
      return new Vec3(
         pos.getX() + 0.5,
         pos.getY() + 1.0,
         pos.getZ() + 0.5
      );
   }

   private static boolean a(List<? extends Player> list, Vec3 vec) {
      for (Player targetPlayer : list) {
         if (targetPlayer.distanceToSqr(vec) <= 144.0) {
            return true;
         }
      }

      return false;
   }

   private void a(InteractionHand interactionHand) {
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

   private List<Player> o() {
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

         if (this.popPriority.getValue() && this.uUID != null && System.currentTimeMillis() < this.b) {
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
      if (this.calcMode.getValue() == CrystalBot.CalcMode.FRAME && !this.e()) {
         long var2 = System.currentTimeMillis();
         if (var2 - this.F >= 5L) {
            this.F = var2;
            this.i();
            this.l();
         }
      }

      this.crystalPos = this.pos8;
      if (this.render.getValue() && mc.level != null) {
         long var6 = System.currentTimeMillis();
         long fadeTimeValue = this.fadeTime.getValueInt();
         if (fadeTimeValue <= 0L) {
            if (this.pos8 != null) {
               CrystalVisuals.drawPlace(this, event, this.pos8, this.q, 1.0F);
            }

            if (this.h() && this.pos9 != null) {
               CrystalVisuals.drawPlace(this, event, this.pos9, this.s, 1.0F);
            }
         } else {
            if (this.pos8 != null) {
               this.map3.put(this.pos8, new CrystalBot.FadeAnimation(var6, this.q));
            }

            if (this.h() && this.pos9 != null) {
               this.map3.put(this.pos9, new CrystalBot.FadeAnimation(var6, this.s));
            }

            this.map3.entrySet().removeIf(var6x -> {
               BlockPos pos = var6x.getKey();
               CrystalBot.FadeAnimation fadeAnimation = var6x.getValue();
               long var9 = var6 - fadeAnimation.startTime;
               if (var9 >= fadeTimeValue) {
                  return true;
               }

               float var11 = 1.0F - (float)var9 / (float)fadeTimeValue;
               float var12 = (float)Math.sin(var11 * 3.141592653589793 / 2.0);
               CrystalVisuals.drawPlace(this, event, pos, fadeAnimation.damage, var12);
               return false;
            });
         }
      }
   }

   private void a(Render3DEvent event, BlockPos pos, double var3, float var5) {
      Render3DUtil.drawFill(event.matrixStack, new AABB(pos), a(this.fill.getValue(), var5));
      Render3DUtil.drawBox(event.matrixStack, new AABB(pos), a(this.box.getValue(), var5), 1.0F);
      if (this.text.getValue() && var3 > 0.0) {
         Color color = this.textColor.getValue();
         int var7 = Math.max(0, Math.min(255, Math.round(color.getAlpha() * var5)));
         this.a(
            new Vec3(
               pos.getX() + 0.5,
               pos.getY() + 0.5,
               pos.getZ() + 0.5
            ),
            C.format(var3),
            var7 << 24 | color.getRGB() & 16777215,
            this.textScale.getValueFloat()
         );
      }
   }

   private static Color a(Color color, float var1) {
      return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.max(0, Math.min(255, Math.round(color.getAlpha() * var1))));
   }

   private void a(Vec3 vec, String text2, int var3, float var4) {
      PoseStack poseStack = new PoseStack();
      Vec3 vec2 = mc.gameRenderer.getMainCamera().position();
      poseStack.translate(vec.x - vec2.x, vec.y - vec2.y, vec.z - vec2.z);
      poseStack.mulPose(mc.gameRenderer.getMainCamera().rotation());
      poseStack.scale(-0.025F * var4, -0.025F * var4, 0.025F * var4);
      WorldTextRenderer.draw(poseStack, text2, -mc.font.width(text2) / 2.0F, 0.0F, var3);
   }

   public static void prepareMiningHand(BlockPos pos) {
      int var1 = SpeedMine.getPendingMiningToolSlot(pos);
      if (mc.player != null && var1 >= 0 && var1 < 9 && var1 != mc.player.getInventory().getSelectedSlot()) {
         InventoryUtil.switchToSlot(var1);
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

      FadeAnimation(long var1, double var3) {
         this.startTime = var1;
         this.damage = var3;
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
         long var1 = System.currentTimeMillis() - 1000L;

         while (!this.samples.isEmpty() && this.samples.peekFirst() < var1) {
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

      QueueAverage(int var1) {
         this.limit = var1;
      }

      void add(double var1) {
         if (this.samples.size() == this.limit) {
            this.samples.removeFirst();
         }

         this.samples.addLast(var1);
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

package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.DeathEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.TotemEvent;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.entity.CopyPlayerEntity;
import Evelyn.client.api.utils.math.MathUtil;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.InventoryView;
import Evelyn.client.api.utils.render.DeathMarkerRenderer;
import Evelyn.client.api.utils.render.DeathMarkerStore;
import Evelyn.client.api.utils.render.EntityDrawing;
import Evelyn.client.api.utils.render.ModelPlayer;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.api.utils.render.WorldDrawing;
import Evelyn.client.api.utils.skija.SkijaGlowRenderer;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.combat.Criticals;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.awt.Color;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.FireworkExplosion.Shape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;

public class KillEffect extends Module {
   public static KillEffect INSTANCE;
   private static final SoundEvent[] MACE_MOAN_SOUNDS = new SoundEvent[]{
      SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("flower", "mace.moan1")),
      SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("flower", "mace.moan2")),
      SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("flower", "mace.moan3")),
      SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("flower", "mace.moan4"))
   };
   private static final SoundEvent TOTEM_SLASH_SOUND = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("flower", "effect.totem_slash"));
   private static final SoundEvent HEXAGRAM_STRIKE_SOUND = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("flower", "effect.hexagram_strike"));
   private static final SoundEvent EXECUTE_CHARGE_SOUND = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("flower", "effect.execute_charge"));
   private static final SoundEvent EXECUTE_FINAL_STRIKE_SOUND = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("flower", "effect.execute_final_strike"));
   private static final SoundEvent KILL_EFFECT_SOUND = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("flower", "effect.kill"));
   private static final Identifier DIMENSIONAL_RIFT_TEXTURE = Identifier.fromNamespaceAndPath("flower", "textures/killeffect/dimensional_rift.png");
   private final BooleanSetting removeCorpse = this.add(new BooleanSetting("RemoveCorpse", false));
   private final BooleanSetting deathMarker = this.add(new BooleanSetting("DeathMarker", false).setParent());
   private final EnumSetting<DeathMarkerRenderer.Style> markerStyle = this.add(new EnumSetting<>("MarkerStyle", DeathMarkerRenderer.Style.Circle, this.deathMarker::isOpen));
   private final SliderSetting markerDuration = this.add(
      new SliderSetting(
            "MarkerDuration",
            3.0,
            0.1,
            30.0,
            0.1,
            this.deathMarker::isOpen
         )
         .setSuffix("s")
   );
   private final SliderSetting markerScale = this.add(
      new SliderSetting(
         "MarkerScale",
         1.0,
         0.1,
         10.0,
         0.1,
         this.deathMarker::isOpen
      )
   );
   private final BooleanSetting markerFlash = this.add(new BooleanSetting("MarkerFlash", true, this.deathMarker::isOpen));
   private final BooleanSetting markerArrow = this.add(new BooleanSetting("MarkerArrow", true, this.deathMarker::isOpen));
   private final SliderSetting markerMergeRadius = this.add(
      new SliderSetting(
            "MarkerMergeRadius",
            0.5,
            0.0,
            5.0,
            0.1,
            this.deathMarker::isOpen
         )
         .setSuffix("m")
   );
   private final DeathMarkerStore deathMarkerStore = new DeathMarkerStore();
   private ClientLevel clientLevel;
   private final SliderSetting effectRange = this.add(
      new SliderSetting(
            "EffectRange",
            32.0,
            1.0,
            128.0,
            1.0
         )
         .setSuffix("m")
   );
   private final BooleanSetting armorOnly = this.add(new BooleanSetting("ArmorOnly", false));
   private final BooleanSetting lightning = this.add(new BooleanSetting("Lightning", true));
   private final BooleanSetting firework = this.add(new BooleanSetting("FireWork", false).setParent());
   private final SliderSetting fireworkHeight = this.add(
      new SliderSetting(
         "FireworkHeight",
         4.0,
         1.0,
         12.0,
         0.1,
         this.firework::isOpen
      )
   );
   private final ColorSetting fireworkColor = this.add(new ColorSetting("FireworkColor", new Color(255, 64, 96), this.firework::isOpen));
   private final ColorSetting fireworkFadeColor = this.add(new ColorSetting("FireworkFadeColor", new Color(255, 210, 64), this.firework::isOpen));
   private final BooleanSetting fireworkTrail = this.add(new BooleanSetting("FireworkTrail", true, this.firework::isOpen));
   private final BooleanSetting fireworkTwinkle = this.add(new BooleanSetting("FireworkTwinkle", true, this.firework::isOpen));
   private final BooleanSetting levelUp = this.add(new BooleanSetting("LevelUp", true).setParent());
   private final SliderSetting lMaxPitch = this.add(
      new SliderSetting(
         "LMaxPitch",
         1.0,
         0.0,
         2.0,
         0.1,
         this.levelUp::isOpen
      )
   );
   private final SliderSetting lMinPitch = this.add(
      new SliderSetting(
         "LMinPitch",
         1.0,
         0.0,
         2.0,
         0.1,
         this.levelUp::isOpen
      )
   );
   private final BooleanSetting trident = this.add(new BooleanSetting("Trident", false).setParent());
   private final SliderSetting tMaxPitch = this.add(
      new SliderSetting(
         "TMaxPitch",
         1.0,
         0.0,
         2.0,
         0.1,
         this.trident::isOpen
      )
   );
   private final SliderSetting tMinPitch = this.add(
      new SliderSetting(
         "TMinPitch",
         1.0,
         0.0,
         2.0,
         0.1,
         this.trident::isOpen
      )
   );
   private final BooleanSetting witherSpawn = this.add(new BooleanSetting("WitherSpawn", false));
   private final BooleanSetting maceSound = this.add(new BooleanSetting("macesound", true));
   private final BooleanSetting killSound = this.add(new BooleanSetting("KillSound", true));
   private final BooleanSetting crystalExecute = this.add(new BooleanSetting("CrystalExecute", true).setParent());
   private final EnumSetting<KillEffect.ExecutionStyle> executeStyle = this.add(new EnumSetting<>("ExecuteStyle", KillEffect.ExecutionStyle.SkyBeam, this.crystalExecute::isOpen));
   private final EnumSetting<KillEffect.MagicStyle> magicStyle = this.add(new EnumSetting<>("MagicStyle", KillEffect.MagicStyle.Arcane, this::isSkyBeamStyle));
   private final BooleanSetting executeAnyKill = this.add(new BooleanSetting("AnyKill", true, this.crystalExecute::isOpen));
   private final SliderSetting executeDetectWindow = this.add(
      new SliderSetting(
            "ExecuteWindow",
            1500.0,
            300.0,
            3000.0,
            50.0,
            this.crystalExecute::isOpen
         )
         .setSuffix("ms")
   );
   private final ColorSetting executeColor = this.add(new ColorSetting("ExecuteColor", new Color(139, 54, 255, 235), this.crystalExecute::isOpen));
   private final ColorSetting executeOrbColor = this.add(new ColorSetting("OrbColor", new Color(255, 93, 58, 240), this.crystalExecute::isOpen));
   private final ColorSetting executeModelFill = this.add(new ColorSetting("ExecuteModelFill", new Color(255, 70, 220, 65), this.crystalExecute::isOpen).injectBoolean(true));
   private final ColorSetting executeModelLine = this.add(new ColorSetting("ExecuteModelLine", new Color(255, 220, 255, 210), this.crystalExecute::isOpen).injectBoolean(true));
   private final SliderSetting executeLineWidth = this.add(
      new SliderSetting(
            "BladeWidth",
            0.11,
            0.02,
            0.5,
            0.01,
            this.crystalExecute::isOpen
         )
         .setSuffix("m")
   );
   private final SliderSetting executeHexagramSize = this.add(
      new SliderSetting(
            "HexagramSize",
            2.35,
            0.5,
            5.0,
            0.05,
            this.crystalExecute::isOpen
         )
         .setSuffix("m")
   );
   private final SliderSetting executeGatherSize = this.add(
      new SliderSetting(
            "GatherSize",
            0.72,
            0.1,
            2.5,
            0.05,
            this.crystalExecute::isOpen
         )
         .setSuffix("m")
   );
   private final SliderSetting executeSlashLength = this.add(
      new SliderSetting(
            "SlashLength",
            6.5,
            0.5,
            12.0,
            0.1,
            this.crystalExecute::isOpen
         )
         .setSuffix("m")
   );
   private final SliderSetting executeRiftWidth = this.add(
      new SliderSetting(
            "RiftWidth",
            1.0,
            0.25,
            3.0,
            0.05,
            this.crystalExecute::isOpen
         )
         .setSuffix("x")
   );
   private final SliderSetting executeSlashDuration = this.add(
      new SliderSetting(
            "SlashDuration",
            600.0,
            100.0,
            2500.0,
            50.0,
            this.crystalExecute::isOpen
         )
         .setSuffix("ms")
   );
   private final SliderSetting executeScatterDuration = this.add(
      new SliderSetting(
            "ScatterDuration",
            1.4,
            0.4,
            5.0,
            0.1,
            this.crystalExecute::isOpen
         )
         .setSuffix("s")
   );
   private final SliderSetting executeSplitAngle = this.add(
      new SliderSetting(
            "SplitAngle",
            36.5,
            0.0,
            360.0,
            1.0,
            this.crystalExecute::isOpen
         )
         .setSuffix("°")
   );
   private final SliderSetting executeSplitLength = this.add(
      new SliderSetting(
            "SplitLength",
            0.55,
            0.05,
            2.5,
            0.05,
            this.crystalExecute::isOpen
         )
         .setSuffix("m")
   );
   private final SliderSetting skyArrayHeight = this.add(
      new SliderSetting(
            "SkyHeight",
            6.0,
            1.5,
            20.0,
            0.1,
            this::isSkyBeamStyle
         )
         .setSuffix("m")
   );
   private final SliderSetting skyArrayRadius = this.add(
      new SliderSetting(
            "MagicRadius",
            7.0,
            1.0,
            16.0,
            0.1,
            this::isSkyBeamStyle
         )
         .setSuffix("m")
   );
   private final SliderSetting skyArrayLineWidth = this.add(
      new SliderSetting(
            "MagicLineWidth",
            0.12,
            0.02,
            0.6,
            0.01,
            this::isSkyBeamStyle
         )
         .setSuffix("m")
   );
   private final SliderSetting executeLayerSpacing = this.add(
      new SliderSetting(
            "ExecuteLayerSpacing",
            0.13,
            0.0,
            2.0,
            0.01,
            this::isSkyBeamStyle
         )
         .setSuffix("m")
   );
   private final SliderSetting skyChargeDuration = this.add(
      new SliderSetting(
            "ChargeTime",
            900.0,
            250.0,
            3000.0,
            50.0,
            this::isSkyBeamStyle
         )
         .setSuffix("ms")
   );
   private final SliderSetting skyBeamDuration = this.add(
      new SliderSetting(
            "BeamDuration",
            720.0,
            200.0,
            2000.0,
            20.0,
            this::isSkyBeamStyle
         )
         .setSuffix("ms")
   );
   private final SliderSetting skyBeamWidth = this.add(
      new SliderSetting(
            "BeamWidth",
            0.42,
            0.08,
            1.5,
            0.02,
            this::isSkyBeamStyle
         )
         .setSuffix("m")
   );
   private final SliderSetting skyParticleCount = this.add(
      new SliderSetting(
         "ArrayParticles",
         96.0,
         24.0,
         240.0,
         2.0,
         this::isSkyBeamStyle
      )
   );
   private final ColorSetting skyBeamColor = this.add(new ColorSetting("BeamColor", new Color(168, 104, 255, 235), this::isSkyBeamStyle));
   private final ColorSetting magicOuterColor = this.add(new ColorSetting("MagicOuterColor", new Color(156, 92, 255, 235), this::isSkyBeamStyle));
   private final ColorSetting magicMiddleColor = this.add(new ColorSetting("MagicMiddleColor", new Color(72, 218, 255, 235), this::isSkyBeamStyle));
   private final ColorSetting magicInnerColor = this.add(new ColorSetting("MagicInnerColor", new Color(255, 86, 188, 235), this::isSkyBeamStyle));
   private final ColorSetting magicRuneColor = this.add(new ColorSetting("MagicRuneColor", new Color(255, 220, 112, 240), this::isSkyBeamStyle));
   private final BooleanSetting executeSakura = this.add(new BooleanSetting("RiftParticles", true, this.crystalExecute::isOpen).setParent());
   private final SliderSetting executeSakuraCount = this.add(
      new SliderSetting(
         "SakuraCount",
         45.0,
         5.0,
         120.0,
         1.0,
         this.executeSakura::isOpen
      )
   );
   private final BooleanSetting executeSound = this.add(new BooleanSetting("ExecuteSound", true, this.crystalExecute::isOpen));
   private final BooleanSetting totemSlash = this.add(new BooleanSetting("TotemSlash", true).setParent());
   private final SliderSetting totemSlashDuration = this.add(
      new SliderSetting(
            "TotemSlashDuration",
            320.0,
            100.0,
            1000.0,
            10.0,
            this.totemSlash::isOpen
         )
         .setSuffix("ms")
   );
   private final SliderSetting totemSlashLength = this.add(
      new SliderSetting(
            "TotemSlashLength",
            2.4,
            0.5,
            5.0,
            0.1,
            this.totemSlash::isOpen
         )
         .setSuffix("m")
   );
   private final SliderSetting totemSlashWidth = this.add(
      new SliderSetting(
            "TotemSlashWidth",
            0.08,
            0.02,
            0.3,
            0.01,
            this.totemSlash::isOpen
         )
         .setSuffix("m")
   );
   private final ColorSetting totemSlashColor = this.add(new ColorSetting("TotemSlashColor", new Color(255, 95, 225, 235), this.totemSlash::isOpen));
   private final SliderSetting totemSlashParticleCount = this.add(
      new SliderSetting(
         "TotemSlashParticles",
         28.0,
         0.0,
         80.0,
         1.0,
         this.totemSlash::isOpen
      )
   );
   private final BooleanSetting totemSlashSound = this.add(new BooleanSetting("TotemSlashSound", true, this.totemSlash::isOpen));
   private final SliderSetting factor = this.add(
      new SliderSetting(
         "Factor",
         1.0,
         1.0,
         10.0,
         1.0
      )
   );
   private final BooleanSetting popLightning = this.add(new BooleanSetting("PopLightning", true).setParent());
   private final SliderSetting popDuration = this.add(
      new SliderSetting(
         "PopDuration",
         1000.0,
         100.0,
         5000.0,
         1.0,
         this.popLightning::isOpen
      )
   );
   private final BooleanSetting popMarker = this.add(new BooleanSetting("PopMarker", true).setParent());
   private final SliderSetting popMarkerDuration = this.add(
      new SliderSetting(
            "PopMarkerDuration",
            1.25,
            0.2,
            5.0,
            0.05,
            this.popMarker::isOpen
         )
         .setSuffix("s")
   );
   private final SliderSetting popMarkerScale = this.add(
      new SliderSetting(
         "PopMarkerScale",
         1.15,
         0.5,
         3.0,
         0.05,
         this.popMarker::isOpen
      )
   );
   private final SliderSetting popLayerSpacing = this.add(
      new SliderSetting(
            "PopLayerSpacing",
            0.025,
            0.0,
            0.5,
            0.005,
            this.popMarker::isOpen
         )
         .setSuffix("m")
   );
   private final SliderSetting popStartHeight = this.add(
      new SliderSetting(
            "PopStartHeight",
            2.6,
            0.5,
            20.0,
            0.1,
            this.popMarker::isOpen
         )
         .setSuffix("m")
   );
   private final SliderSetting popRisePerPop = this.add(
      new SliderSetting(
            "PopRisePerPop",
            0.75,
            0.1,
            5.0,
            0.05,
            this.popMarker::isOpen
         )
         .setSuffix("m")
   );
   private final SliderSetting popRiseSpeed = this.add(
      new SliderSetting(
            "PopRiseSpeed",
            2.5,
            0.1,
            12.0,
            0.1,
            this.popMarker::isOpen
         )
         .setSuffix("m/s")
   );
   private final ColorSetting popMarkerGlow = this.add(new ColorSetting("PopMarkerGlow", new Color(176, 92, 255, 220), this.popMarker::isOpen));
   private final CopyOnWriteArrayList<KillEffect.PopLightning> aJ = new CopyOnWriteArrayList<>();
   private final CopyOnWriteArrayList<KillEffect.PopMarker> aK = new CopyOnWriteArrayList<>();
   private final CopyOnWriteArrayList<KillEffect.RecentCrystalAttack> aL = new CopyOnWriteArrayList<>();
   private final CopyOnWriteArrayList<KillEffect.CrystalExecution> aM = new CopyOnWriteArrayList<>();
   private final CopyOnWriteArrayList<KillEffect.SkyExecution> aN = new CopyOnWriteArrayList<>();
   private final CopyOnWriteArrayList<KillEffect.TotemSlash> aO = new CopyOnWriteArrayList<>();
   private final ConcurrentLinkedQueue<KillEffect.PendingFirework> aP = new ConcurrentLinkedQueue<>();

   public KillEffect() {
      super("KillEffect", Module.Category.Misc);
      INSTANCE = this;
      this.setChinese("击杀效果");
   }

   @Override
   public void onEnable() {
      this.deathMarkerStore.clear();
      this.aK.clear();
      this.aM.clear();
      this.aN.clear();
      this.clientLevel = mc.level;
   }

   @Override
   public void onDisable() {
      this.deathMarkerStore.clear();
      this.aK.clear();
      this.aM.clear();
      this.aN.clear();
      this.clientLevel = null;
   }

   private boolean isSkyBeamStyle() {
      return this.crystalExecute.isOpen() && this.executeStyle.is(KillEffect.ExecutionStyle.SkyBeam);
   }

   private long getDeathMarkerDurationMs() {
      return (long)(this.markerDuration.getValue() * 1000.0);
   }

   private void syncDeathMarkerStore() {
      if (this.clientLevel != mc.level) {
         this.deathMarkerStore.clear();
         this.clientLevel = mc.level;
      }

      if (!this.deathMarker.getValue()) {
         this.deathMarkerStore.clear();
      }
   }

   @EventListener
   public void onPlayerDeath(DeathEvent event) {
      if (!nullCheck()) {
         Player player = event.getPlayer();
         if (player != null) {
            if (!this.isWithinEffectRange(player.position())) {
               return;
            }

            if (this.armorOnly.getValue() && !this.hasArmor(player)) {
               return;
            }

            if (this.killSound.getValue() && player != mc.player) {
               mc.getSoundManager().play(SimpleSoundInstance.forUI(KILL_EFFECT_SOUND, 1.0F, 1.0F));
            }

            this.syncDeathMarkerStore();
            if (this.deathMarker.getValue() && player != mc.player) {
               this.deathMarkerStore.add(player.getX(), player.getY() + 1.0, player.getZ(), this.markerMergeRadius.getValue(), this.getDeathMarkerDurationMs());
            }

            KillEffect.PopMarker popTransition = this.takePopMarker(player.getUUID());
            if (!this.crystalExecute.getValue() || !this.executeAnyKill.getValue() && !this.wasKilledByCrystal(player)) {
               this.queueFirework(player.getX(), player.getY(), player.getZ());

               for (int i = 0; i < this.factor.getValue(); i++) {
                  this.playKillEffects(player);
               }

               return;
            }

            if (this.executeStyle.is(KillEffect.ExecutionStyle.SkyBeam)) {
               this.startSkyExecution(player, popTransition);
            } else {
               this.startCrystalExecution(player);
            }

            return;
         }
      }
   }

   public boolean shouldHideDeathRender(LivingEntity entity) {
      return this.isOn()
         && entity instanceof Player
         && entity != mc.player
         && entity.isDeadOrDying()
         && (this.removeCorpse.getValue() || this.hasCrystalExecution(entity.getUUID()) || this.hasSkyExecution(entity.getUUID()));
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      this.syncDeathMarkerStore();
      this.deathMarkerStore.prune(this.getDeathMarkerDurationMs());
      if (event.isPost() && !nullCheck()) {
         KillEffect.PendingFirework pending;
         while ((pending = this.aP.poll()) != null) {
            this.spawnFirework(pending);
         }

         long cutoff = System.currentTimeMillis() - Math.max(3000L, this.executeDetectWindow.getValueInt());
         this.aL.removeIf(attack -> attack.time < cutoff);
      }
   }

   @EventListener
   public void onPacketSend(PacketEvent.Send event) {
      if (!event.isCancelled() && !nullCheck()) {
         if (event.getPacket() instanceof ServerboundAttackPacket packet) {
            if (Criticals.getEntity(packet) instanceof EndCrystal crystal) {
               this.recordCrystalAttack(crystal.position());
            }

            if (this.maceSound.getValue() && mc.player.getMainHandItem().getItem() == Items.MACE) {
               this.playMaceSound();
            }
         }
      }
   }

   @EventListener
   public void onTotem(TotemEvent event) {
      if (!nullCheck() && event.getPlayer() != null && event.getPlayer() != mc.player) {
         Player player = event.getPlayer();
         if (this.isWithinEffectRange(player.position())) {
            if (this.popMarker.getValue()) {
               int totalPops = Math.max(1, FlowerClient.POP.getPop(player));
               KillEffect.PopMarker existing = null;

               for (KillEffect.PopMarker marker : this.aK) {
                  if (marker.playerId.equals(player.getUUID())) {
                     existing = marker;
                     break;
                  }
               }

               if (existing == null) {
                  this.aK.add(new KillEffect.PopMarker(player, totalPops));
               } else {
                  existing.registerPop(totalPops, player);
               }
            }

            if (this.totemSlash.getValue()) {
               Vec3 center = player.position()
                  .add(0.0, player.getBbHeight() * 0.5, 0.0);
               double angle = mc.level.getRandom().nextDouble() * 360.0;
               this.aO.add(new KillEffect.TotemSlash(center, angle));
               this.spawnTotemSlashParticles(center, angle);
               if (this.totemSlashSound.getValue()) {
                  mc.level
                     .playSound(
                        mc.player, center.x, center.y, center.z, TOTEM_SLASH_SOUND, SoundSource.PLAYERS, 1.8F, 1.0F
                     );
               }
            }

            if (this.popLightning.getValue()) {
               LightningBolt lightning = new LightningBolt(EntityType.LIGHTNING_BOLT, mc.level);
               lightning.snapTo(player.getX(), player.getY(), player.getZ());
               lightning.setVisualOnly(true);
               this.aJ.add(new KillEffect.PopLightning(lightning));
            }
         }
      }
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      if (!nullCheck()) {
         this.syncDeathMarkerStore();
         if (this.deathMarker.getValue()) {
            DeathMarkerRenderer.render(matrixStack, this.deathMarkerStore.snapshot(this.getDeathMarkerDurationMs()), this.markerStyle.getValue(), this.markerScale.getValue(), this.markerFlash.getValue(), this.markerArrow.getValue());
         }

         this.aO.removeIf(slash -> slash.render(matrixStack));
         this.aK.removeIf(marker -> marker.render(matrixStack));
         this.aM.removeIf(execution -> execution.render(matrixStack));
         this.aN.removeIf(execution -> execution.render(matrixStack));
         this.aJ.removeIf(KillEffect.PopLightning::isExpired);

         for (KillEffect.PopLightning lightning : this.aJ) {
            lightning.entity.tickCount = 1;
            lightning.entity.setVisualOnly(true);
            BufferSource immediate = mc.renderBuffers().bufferSource();
            EntityDrawing.draw(lightning.entity, matrixStack, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
            immediate.endBatch();
         }
      }
   }

   private void recordCrystalAttack(Vec3 crystalPos) {
      long now = System.currentTimeMillis();
      this.aL.add(new KillEffect.RecentCrystalAttack(crystalPos, now));
      long cutoff = now - Math.max(3000L, this.executeDetectWindow.getValueInt());
      this.aL.removeIf(attack -> attack.time < cutoff);

      while (this.aL.size() > 64) {
         this.aL.remove(0);
      }
   }

   private boolean isWithinEffectRange(Vec3 position) {
      if (nullCheck()) {
         return false;
      }

      double range = this.effectRange.getValue();
      return mc.player.position().distanceToSqr(position) <= range * range;
   }

   private void drawBillboardTexture(PoseStack matrices, Identifier texture, Vec3 position, double height, float alpha) {
      int[] textureSize = SkijaGlowRenderer.getTextureSize(texture);
      if (textureSize != null && textureSize[0] > 0 && textureSize[1] > 0) {
         Camera camera = mc.gameRenderer.getMainCamera();
         double width = height * textureSize[0] / textureSize[1];
         matrices.pushPose();
         matrices.translate(position.x - camera.position().x, position.y - camera.position().y, position.z - camera.position().z);
         matrices.mulPose(camera.rotation());
         Matrix4f matrix = matrices.last().pose();
         BufferBuilder buffer = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
         float halfWidth = (float)(width * 0.5);
         float halfHeight = (float)(height * 0.5);
         buffer.addVertex(matrix, -halfWidth, halfHeight, 0.0F)
            .setUv(0.0F, 0.0F)
            .setColor(1.0F, 1.0F, 1.0F, alpha);
         buffer.addVertex(matrix, halfWidth, halfHeight, 0.0F)
            .setUv(1.0F, 0.0F)
            .setColor(1.0F, 1.0F, 1.0F, alpha);
         buffer.addVertex(matrix, halfWidth, -halfHeight, 0.0F)
            .setUv(1.0F, 1.0F)
            .setColor(1.0F, 1.0F, 1.0F, alpha);
         buffer.addVertex(matrix, -halfWidth, -halfHeight, 0.0F)
            .setUv(0.0F, 1.0F)
            .setColor(1.0F, 1.0F, 1.0F, alpha);
         WorldDrawing.drawTexture(buffer.build(), texture, false);
         matrices.popPose();
      }
   }

   private void renderDimensionalRift(PoseStack matrices, Vec3 center, double reveal, double alpha, double progress) {
      reveal = Mth.clamp(reveal, 0.0, 1.0);
      alpha = Mth.clamp(alpha, 0.0, 1.0);
      if (!(reveal <= 0.002) && !(alpha <= 0.002)) {
         double fullWidth = this.executeSlashLength.getValue();
         double width = fullWidth * reveal;
         double openPulse = Math.sin(
            3.141592653589793
               * Mth.clamp(progress / 0.34, 0.0, 1.0)
         );
         double height = (
               0.74
                  + reveal * 0.4
                  + openPulse * 0.13
            )
            * Mth.clamp(
               0.6 + reveal * 0.55,
               0.0,
               1.0
            )
            * this.executeRiftWidth.getValue();
         double flicker = 0.94
            + Math.sin(progress * 3.141592653589793 * 31.0)
               * 0.035;
         double localCenterX = -fullWidth * 0.5 + width * 0.5;
         double uMin = 0.0;
         double uMax = reveal;
         this.drawRiftQuad(
            matrices,
            center.add(0.0, 0.012, 0.0),
            localCenterX,
            width * 1.025,
            height * 1.1,
            uMin,
            uMax,
            alpha * 0.26
         );
         this.drawRiftQuad(matrices, center, localCenterX, width * flicker, height, uMin, uMax, alpha);
      }
   }

   private void drawRiftQuad(PoseStack matrices, Vec3 center, double localCenterX, double width, double height, double uMin, double uMax, double alpha) {
      Camera camera = mc.gameRenderer.getMainCamera();
      matrices.pushPose();
      matrices.translate(center.x - camera.position().x, center.y - camera.position().y, center.z - camera.position().z);
      matrices.mulPose(camera.rotation());
      Matrix4f matrix = matrices.last().pose();
      BufferBuilder buffer = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      float halfWidth = (float)(width * 0.5);
      float halfHeight = (float)(height * 0.5);
      float centerX = (float)localCenterX;
      buffer.addVertex(matrix, centerX - halfWidth, halfHeight, 0.0F)
         .setUv((float)uMin, 0.0F)
         .setColor(1.0F, 1.0F, 1.0F, (float)alpha);
      buffer.addVertex(matrix, centerX + halfWidth, halfHeight, 0.0F)
         .setUv((float)uMax, 0.0F)
         .setColor(1.0F, 1.0F, 1.0F, (float)alpha);
      buffer.addVertex(matrix, centerX + halfWidth, -halfHeight, 0.0F)
         .setUv((float)uMax, 1.0F)
         .setColor(1.0F, 1.0F, 1.0F, (float)alpha);
      buffer.addVertex(matrix, centerX - halfWidth, -halfHeight, 0.0F)
         .setUv((float)uMin, 1.0F)
         .setColor(1.0F, 1.0F, 1.0F, (float)alpha);
      WorldDrawing.drawTexture(buffer.build(), DIMENSIONAL_RIFT_TEXTURE, false);
      matrices.popPose();
   }

   private boolean wasKilledByCrystal(Player player) {
      long cutoff = System.currentTimeMillis() - this.executeDetectWindow.getValueInt();
      Vec3 deathPos = player.position();

      for (KillEffect.RecentCrystalAttack attack : this.aL) {
         if (attack.time >= cutoff && attack.pos.distanceToSqr(deathPos) <= 144.0) {
            return true;
         }
      }

      return false;
   }

   private void startCrystalExecution(Player player) {
      this.aM.removeIf(execution -> execution.playerId.equals(player.getUUID()));
      CopyPlayerEntity snapshot = new CopyPlayerEntity(player);
      snapshot.setPose(Pose.STANDING);
      snapshot.setShiftKeyDown(false);
      snapshot.setDeltaMovement(Vec3.ZERO);
      snapshot.setXRot(0.0F);
      snapshot.xRotO = 0.0F;
      snapshot.yHeadRot = snapshot.yBodyRot;
      snapshot.yHeadRotO = snapshot.yBodyRot;
      this.aM.add(new KillEffect.CrystalExecution(player.getUUID(), snapshot));
   }

   private void startSkyExecution(Player player, KillEffect.PopMarker popTransition) {
      this.aN.removeIf(execution -> execution.playerId.equals(player.getUUID()));
      CopyPlayerEntity snapshot = new CopyPlayerEntity(player);
      snapshot.setPose(Pose.STANDING);
      snapshot.setShiftKeyDown(false);
      snapshot.setDeltaMovement(Vec3.ZERO);
      snapshot.setXRot(0.0F);
      snapshot.xRotO = 0.0F;
      snapshot.yHeadRot = snapshot.yBodyRot;
      snapshot.yHeadRotO = snapshot.yBodyRot;
      this.aN.add(new KillEffect.SkyExecution(player.getUUID(), snapshot, popTransition));
   }

   private KillEffect.PopMarker takePopMarker(UUID playerId) {
      for (KillEffect.PopMarker marker : this.aK) {
         if (marker.playerId.equals(playerId)) {
            this.aK.remove(marker);
            return marker;
         }
      }

      return null;
   }

   private boolean hasCrystalExecution(UUID playerId) {
      for (KillEffect.CrystalExecution execution : this.aM) {
         if (execution.playerId.equals(playerId)) {
            return true;
         }
      }

      return false;
   }

   private boolean hasSkyExecution(UUID playerId) {
      for (KillEffect.SkyExecution execution : this.aN) {
         if (execution.playerId.equals(playerId)) {
            return true;
         }
      }

      return false;
   }

   private double computeGroundDrop(Vec3 position) {
      BlockPos start = BlockPos.containing(position);

      for (int i = 0; i <= 256; i++) {
         BlockPos checkPos = start.below(i);
         if (checkPos.getY() < mc.level.getMinY()) {
            break;
         }

         BlockState state = mc.level.getBlockState(checkPos);
         VoxelShape shape = state.getCollisionShape(mc.level, checkPos);
         if (!shape.isEmpty()) {
            double surfaceY = checkPos.getY() + shape.max(Axis.Y);
            if (surfaceY <= position.y + 0.05) {
               return Math.max(0.0, position.y - surfaceY);
            }
         }
      }

      return 0.0;
   }

   private void renderHexagramStroke(PoseStack matrixStack, Vec3 center, double radius, float rotation, double alpha, double strokeProgress, double[][] strokeOffsets) {
      if (!(strokeProgress <= 0.0)) {
         Camera camera = mc.gameRenderer.getMainCamera();
         Vec3 cameraPos = camera.position();
         matrixStack.pushPose();
         matrixStack.translate(center.x - cameraPos.x, center.y - cameraPos.y, center.z - cameraPos.z);
         matrixStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-camera.yRot()));
         matrixStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(camera.xRot()));
         matrixStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(rotation));
         Color color = this.executeColor.getValue();
         double width = this.executeLineWidth.getValue();
         this.drawHexagramLines(
            matrixStack,
            radius,
            width * 4.0,
            color,
            alpha * 0.22,
            strokeProgress,
            strokeOffsets
         );
         this.drawHexagramLines(matrixStack, radius, width, new Color(255, 255, 255, color.getAlpha()), alpha, strokeProgress, strokeOffsets);
         this.renderHexagramFlash(matrixStack, radius, width, alpha, strokeProgress, strokeOffsets);
         matrixStack.popPose();
      }
   }

   private void drawHexagramLines(PoseStack matrixStack, double radius, double width, Color color, double alphaScale, double strokeProgress, double[][] strokeOffsets) {
      double[][] points = new double[6][2];

      for (int i = 0; i < 6; i++) {
         double angle = -1.5707963267948966
            + 6.283185307179586 * i / 6.0;
         points[i][0] = Math.cos(angle) * radius;
         points[i][1] = Math.sin(angle) * radius;
      }

      int[][] strokes = new int[][]{{0, 2}, {2, 4}, {4, 0}, {1, 3}, {3, 5}, {5, 1}};

      for (int i = 0; i < strokes.length; i++) {
         double localProgress = Mth.clamp(strokeProgress - i, 0.0, 1.0);
         if (!(localProgress <= 0.0)) {
            double reveal = Mth.clamp(
               localProgress / 0.62, 0.0, 1.0
            );
            reveal = 1.0
               - Math.pow(1.0 - reveal, 4.0);
            double fromX = points[strokes[i][0]][0] + strokeOffsets[i][0];
            double fromY = points[strokes[i][0]][1] + strokeOffsets[i][1];
            double targetX = points[strokes[i][1]][0] + strokeOffsets[i][2];
            double targetY = points[strokes[i][1]][1] + strokeOffsets[i][3];
            double toX = fromX + (targetX - fromX) * reveal;
            double toY = fromY + (targetY - fromY) * reveal;
            double widthScale = Mth.clamp(
               reveal * 3.0, 0.0, 1.0
            );
            this.drawTaperedBlade(matrixStack, fromX, fromY, toX, toY, width * widthScale, color, alphaScale);
         }
      }
   }

   private void renderHexagramFlash(PoseStack matrixStack, double radius, double width, double alphaScale, double strokeProgress, double[][] strokeOffsets) {
      if (!(strokeProgress <= 0.0) && !(strokeProgress >= 6.0)) {
         int[][] strokes = new int[][]{{0, 2}, {2, 4}, {4, 0}, {1, 3}, {3, 5}, {5, 1}};
         int index = Math.min(5, (int)Math.floor(strokeProgress));
         double localProgress = strokeProgress - index;
         double reveal = Mth.clamp(
            localProgress / 0.62, 0.0, 1.0
         );
         reveal = 1.0
            - Math.pow(1.0 - reveal, 4.0);
         double flashAlpha = Math.sin(
            3.141592653589793
               * Mth.clamp(localProgress, 0.0, 1.0)
         );
         if (!(reveal <= 0.0) && !(flashAlpha <= 0.001)) {
            double[][] points = new double[6][2];

            for (int i = 0; i < 6; i++) {
               double angle = -1.5707963267948966
                  + 6.283185307179586 * i / 6.0;
               points[i][0] = Math.cos(angle) * radius;
               points[i][1] = Math.sin(angle) * radius;
            }

            double fromX = points[strokes[index][0]][0] + strokeOffsets[index][0];
            double fromY = points[strokes[index][0]][1] + strokeOffsets[index][1];
            double targetX = points[strokes[index][1]][0] + strokeOffsets[index][2];
            double targetY = points[strokes[index][1]][1] + strokeOffsets[index][3];
            double toX = fromX + (targetX - fromX) * reveal;
            double toY = fromY + (targetY - fromY) * reveal;
            this.drawTaperedBlade(
               matrixStack,
               fromX,
               fromY,
               toX,
               toY,
               width
                  * 2.2
                  * Mth.clamp(
                     reveal * 3.0, 0.0, 1.0
                  ),
               new Color(255, 255, 255, 245),
               alphaScale * flashAlpha * 0.55
            );
         }
      }
   }

   private void playExecuteSound(SoundEvent sound, Vec3 center, float volume) {
      if (this.executeSound.getValue() && !nullCheck()) {
         mc.level.playSound(mc.player, center.x, center.y, center.z, sound, SoundSource.PLAYERS, volume, 1.0F);
      }
   }

   private void renderExecuteSlash(PoseStack matrixStack, Vec3 center, double reveal, double alpha, double progress) {
      if (!(reveal <= 0.0) && !(alpha <= 0.001)) {
         Camera camera = mc.gameRenderer.getMainCamera();
         Vec3 cameraPos = camera.position();
         matrixStack.pushPose();
         matrixStack.translate(center.x - cameraPos.x, center.y - cameraPos.y, center.z - cameraPos.z);
         matrixStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-camera.yRot()));
         matrixStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(camera.xRot()));
         Color purple = this.executeColor.getValue();
         double fullLength = this.executeSlashLength.getValue();
         double halfLength = fullLength * reveal * 0.5;
         double lineWidth = this.executeLineWidth.getValue();
         double impactFlash = Math.exp(-progress * 10.5);
         this.drawTaperedBlade(
            matrixStack,
            -halfLength * 1.13,
            0.0,
            halfLength * 1.13,
            0.0,
            lineWidth * 15.0,
            new Color(255, 255, 255, 210),
            alpha * impactFlash * 0.92
         );
         this.drawTaperedBlade(
            matrixStack,
            -halfLength * 1.08,
            0.0,
            halfLength * 1.08,
            0.0,
            lineWidth * 9.0,
            new Color(purple.getRed(), purple.getGreen(), purple.getBlue(), 150),
            alpha * 0.58
         );
         this.drawTaperedBlade(
            matrixStack,
            -halfLength,
            0.0,
            halfLength,
            0.0,
            lineWidth * 4.2,
            new Color(22, 3, 42, 245),
            alpha * 0.96
         );
         double[] noise = new double[]{
            0.0,
            0.31,
            -0.18,
            0.42,
            -0.27,
            0.12,
            -0.38,
            0.29,
            -0.11,
            0.36,
            0.0
         };
         Matrix4f matrix = matrixStack.last().pose();
         BufferBuilder lightning = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
         int segments = noise.length - 1;

         for (int i = 0; i < segments; i++) {
            double t1 = (double)i / segments;
            double t2 = (double)(i + 1) / segments;
            double x1 = -halfLength + halfLength * 2.0 * t1;
            double x2 = -halfLength + halfLength * 2.0 * t2;
            double envelope1 = Math.sin(3.141592653589793 * t1);
            double envelope2 = Math.sin(3.141592653589793 * t2);
            double top1 = lineWidth * (2.05 + noise[i]) * envelope1;
            double top2 = lineWidth * (2.05 + noise[i + 1]) * envelope2;
            double bottom1 = -lineWidth * (1.8 - noise[(i + 3) % noise.length]) * envelope1;
            double bottom2 = -lineWidth * (1.8 - noise[(i + 4) % noise.length]) * envelope2;
            this.addPlaneLine(lightning, matrix, x1, top1, x2, top2, lineWidth * 0.32, new Color(235, 205, 255, 245), alpha);
            this.addPlaneLine(
               lightning,
               matrix,
               x1,
               bottom1,
               x2,
               bottom2,
               lineWidth * 0.25,
               new Color(170, 92, 255, 230),
               alpha * 0.92
            );
         }

         WorldDrawing.draw(lightning.build(), false);
         this.drawTaperedBlade(
            matrixStack,
            -halfLength * 1.08,
            0.0,
            halfLength * 1.08,
            0.0,
            lineWidth * 0.22,
            new Color(255, 255, 255, 255),
            alpha
         );
         double rayAlpha = alpha
            * Math.max(0.0, 1.0 - progress * 1.7);
         this.drawTaperedBlade(
            matrixStack,
            0.0,
            -1.65,
            0.0,
            1.65,
            lineWidth * 0.45,
            new Color(255, 255, 255, 230),
            rayAlpha
         );
         this.drawTaperedBlade(
            matrixStack,
            -1.15,
            -0.72,
            1.15,
            0.72,
            lineWidth * 0.22,
            new Color(226, 190, 255, 210),
            rayAlpha * 0.7
         );

         for (int i = 0; i < 9; i++) {
            double side = (i & 1) == 0 ? 1.0 : -1.0;
            double drift = progress * (0.48 + i * 0.055);
            double shardX = (i / 2.0 - 2.0)
                  * 0.58
               + side * drift;
            double shardY = side * (0.34 + i % 3 * 0.24)
               + Math.sin(i * 2.17) * 0.12;
            double shardSize = lineWidth * (1.05 + i % 3 * 0.28);
            this.drawTaperedBlade(
               matrixStack,
               shardX - shardSize,
               shardY - shardSize * 0.45,
               shardX + shardSize,
               shardY + shardSize * 0.45,
               shardSize * 0.65,
               new Color(189, 102, 255, 220),
               alpha * (1.0 - progress * 0.55)
            );
         }

         matrixStack.popPose();
      }
   }

   private void renderChargeOrb(PoseStack matrixStack, Vec3 center, double progress, double alpha) {
      if (!(progress <= 0.0) && !(alpha <= 0.001)) {
         Camera camera = mc.gameRenderer.getMainCamera();
         Vec3 cameraPos = camera.position();
         matrixStack.pushPose();
         matrixStack.translate(center.x - cameraPos.x, center.y - cameraPos.y, center.z - cameraPos.z);
         matrixStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-camera.yRot()));
         matrixStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(camera.xRot()));
         double eased = 1.0
            - Math.pow(
               1.0 - Mth.clamp(progress, 0.0, 1.0),
               3.0
            );
         double startRadius = this.executeHexagramSize.getValue() * 1.25;
         double endRadius = Math.max(0.16, this.executeGatherSize.getValue() * 0.22);
         double radius = startRadius + (endRadius - startRadius) * eased;
         double size = this.executeLineWidth.getValue() * (1.9 + eased * 1.6);
         Color color = this.executeOrbColor.getValue();
         Matrix4f matrix = matrixStack.last().pose();
         BufferBuilder rings = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

         for (int i = 0; i < 6; i++) {
            double angle = 6.283185307179586 * i / 6.0
               + progress * 3.141592653589793 * 2.35;
            double x = Math.cos(angle) * radius;
            double y = Math.sin(angle) * radius * 0.58;
            double trailAngle = angle - 0.3;
            double trailRadius = radius
               + 0.22
               + (1.0 - eased) * 0.18;
            double trailX = Math.cos(trailAngle) * trailRadius;
            double trailY = Math.sin(trailAngle) * trailRadius * 0.58;
            this.drawTaperedBlade(
               matrixStack,
               trailX,
               trailY,
               x,
               y,
               size * 1.9,
               color,
               alpha * 0.24
            );
            this.drawTaperedBlade(
               matrixStack,
               x - size * 1.8,
               y,
               x + size * 1.8,
               y,
               size * 1.35,
               color,
               alpha * 0.72
            );
            this.drawTaperedBlade(
               matrixStack,
               x,
               y - size * 1.8,
               x,
               y + size * 1.8,
               size * 0.72,
               new Color(255, 255, 255, 245),
               alpha
            );

            for (int ring = 1; ring <= 3; ring++) {
               double ringAngle = angle - 0.18 * ring;
               double ringRadius = radius + ring * 0.18;
               double ringX = Math.cos(ringAngle) * ringRadius;
               double ringY = Math.sin(ringAngle) * ringRadius * 0.58;
               this.addRingOutline(
                  rings,
                  matrix,
                  ringX,
                  ringY,
                  size * (1.55 - ring * 0.18),
                  size * 0.16,
                  color,
                  alpha * (0.42 - ring * 0.08)
               );
            }
         }

         WorldDrawing.draw(rings.build(), false);
         matrixStack.popPose();
      }
   }

   private void renderGoldenSlashArc(PoseStack matrixStack, Vec3 center, double progress, double alpha) {
      double fade = Math.max(0.0, 1.0 - progress);
      if (!(fade <= 0.001)) {
         this.drawSlashBlade(
            matrixStack,
            center.add(0.0, 0.85, 0.0),
            Mth.clamp(progress * 3.2, 0.0, 1.0),
            alpha * fade * 0.62,
            4.8,
            90.0,
            this.executeLineWidth.getValue() * 1.35,
            new Color(255, 242, 188, 185)
         );
      }
   }

   private void drawSlashBlade(PoseStack matrixStack, Vec3 center, double reveal, double alpha, double slashLength, double angleDegrees, double lineWidth, Color color) {
      Camera camera = mc.gameRenderer.getMainCamera();
      Vec3 cameraPos = camera.position();
      matrixStack.pushPose();
      matrixStack.translate(center.x - cameraPos.x, center.y - cameraPos.y, center.z - cameraPos.z);
      matrixStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-camera.yRot()));
      matrixStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(camera.xRot()));
      double slashAngle = Math.toRadians(angleDegrees);
      double slashX = Math.cos(slashAngle) * slashLength;
      double slashY = Math.sin(slashAngle) * slashLength;
      double startX = -slashX * 0.5;
      double startY = slashY * 0.5;
      double endX = startX + slashX * reveal;
      double endY = startY - slashY * reveal;
      double width = lineWidth
         * Mth.clamp(reveal * 3.0, 0.0, 1.0);
      this.drawTaperedBlade(
         matrixStack,
         startX,
         startY,
         endX,
         endY,
         width * 4.0,
         color,
         alpha * 0.22
      );
      this.drawTaperedBlade(matrixStack, startX, startY, endX, endY, width, new Color(255, 255, 255, color.getAlpha()), alpha);
      matrixStack.popPose();
   }

   private void spawnTotemSlashParticles(Vec3 center, double angleDegrees) {
      if (!nullCheck()) {
         int count = this.totemSlashParticleCount.getValueInt();
         double angle = Math.toRadians(angleDegrees);
         double directionX = Math.cos(angle);
         double directionY = -Math.sin(angle);
         double length = this.totemSlashLength.getValue();
         mc.level
            .addParticle(
               ParticleTypes.SWEEP_ATTACK, center.x, center.y, center.z, 0.0, 0.0, 0.0
            );

         for (int i = 0; i < count; i++) {
            double along = (mc.level.getRandom().nextDouble() - 0.5) * length;
            double spread = (mc.level.getRandom().nextDouble() - 0.5) * 0.45;
            double x = center.x
               + directionX * along
               + (mc.level.getRandom().nextDouble() - 0.5) * 0.3;
            double y = center.y + directionY * along + spread;
            double z = center.z
               + (mc.level.getRandom().nextDouble() - 0.5) * 0.7;
            double velocityX = directionX
               * (0.015 + mc.level.getRandom().nextDouble() * 0.035);
            double velocityY = directionY
               * (0.015 + mc.level.getRandom().nextDouble() * 0.035);
            double velocityZ = (mc.level.getRandom().nextDouble() - 0.5)
               * 0.045;
            mc.level.addParticle(ParticleTypes.CRIT, x, y, z, velocityX, velocityY, velocityZ);
            if (i % 4 == 0) {
               mc.level
                  .addParticle(
                     ParticleTypes.CHERRY_LEAVES,
                     x,
                     y + 0.2,
                     z,
                     velocityX * 0.35,
                     -0.015 - mc.level.getRandom().nextDouble() * 0.02,
                     velocityZ * 0.35
                  );
            }
         }
      }
   }

   private void spawnRiftParticles(Vec3 center) {
      if (this.executeSakura.getValue() && !nullCheck()) {
         int count = Math.min(48, this.executeSakuraCount.getValueInt());
         double radius = Math.max(0.7, this.executeSlashLength.getValue() * 0.34);

         for (int i = 0; i < count; i++) {
            double angle = mc.level.getRandom().nextDouble() * 3.141592653589793 * 2.0;
            double distance = Math.sqrt(mc.level.getRandom().nextDouble()) * radius;
            double x = center.x + Math.cos(angle) * distance;
            double y = center.y
               + (mc.level.getRandom().nextDouble() - 0.5) * 1.1;
            double z = center.z + Math.sin(angle) * distance;
            double velocityX = (mc.level.getRandom().nextDouble() - 0.5)
               * 0.055;
            double velocityY = 0.012
               + mc.level.getRandom().nextDouble() * 0.045;
            double velocityZ = (mc.level.getRandom().nextDouble() - 0.5)
               * 0.055;
            mc.level.addParticle(i % 4 == 0 ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK, x, y, z, velocityX, velocityY, velocityZ);
         }
      }
   }

   private void spawnRiftBurstParticles(Vec3 center) {
      if (!nullCheck()) {
         mc.level
            .addAlwaysVisibleParticle(
               ColorParticleOption.create(ParticleTypes.FLASH, -1),
               true,
               center.x,
               center.y,
               center.z,
               0.0,
               0.0,
               0.0
            );
         mc.level
            .addParticle(
               ParticleTypes.SWEEP_ATTACK, center.x, center.y, center.z, 0.0, 0.0, 0.0
            );

         for (int i = 0; i < 42; i++) {
            double angle = mc.level.getRandom().nextDouble() * 3.141592653589793 * 2.0;
            double speed = 0.035 + mc.level.getRandom().nextDouble() * 0.13;
            double velocityX = Math.cos(angle) * speed;
            double velocityY = (mc.level.getRandom().nextDouble() - 0.18)
               * 0.15;
            double velocityZ = Math.sin(angle) * speed;
            double x = center.x
               + (mc.level.getRandom().nextDouble() - 0.5) * 0.5;
            double y = center.y
               + (mc.level.getRandom().nextDouble() - 0.5) * 0.55;
            double z = center.z
               + (mc.level.getRandom().nextDouble() - 0.5) * 0.5;
            mc.level.addParticle(i % 3 == 0 ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK, x, y, z, velocityX, velocityY, velocityZ);
         }
      }
   }

   private void spawnMagicArrayParticles(Vec3 center, double rotation, double formation, double alpha) {
      if (!nullCheck() && !(alpha <= 0.01)) {
         formation = Mth.clamp(formation, 0.0, 1.0);
         formation = 1.0
            - Math.pow(1.0 - formation, 3.0);
         int count = Math.max(24, this.skyParticleCount.getValueInt());
         int samplesPerEdge = Mth.clamp((int)Math.round(count / 25.0), 2, 7);
         double breathe = 0.975
            + Math.sin(rotation * 2.4) * 0.025;
         double radius = this.skyArrayRadius.getValue() * formation * breathe;
         if (!(radius < 0.05)) {
            double upperRotation = rotation * 0.38;
            double middleRotation = -rotation * 0.76;
            double lowerRotation = rotation * 1.24;
            double layerSpacing = this.executeLayerSpacing.getValue();
            int[] points = this.getMagicLayerPointCounts();
            int[] steps = this.getMagicLayerSteps();
            this.spawnMagicPolygonParticles(
               center,
               points[0],
               steps[0],
               radius * 0.86,
               samplesPerEdge,
               upperRotation - 1.5707963267948966,
               layerSpacing,
               61
            );
            this.spawnMagicPolygonParticles(
               center,
               points[1],
               steps[1],
               radius * 0.64,
               samplesPerEdge,
               middleRotation - 1.5707963267948966,
               0.0,
               127
            );
            this.spawnMagicPolygonParticles(
               center,
               points[2],
               steps[2],
               radius * 0.38,
               samplesPerEdge,
               lowerRotation - 1.5707963267948966,
               -layerSpacing,
               181
            );

            for (int i = 0; i < 8; i++) {
               double angle = rotation * 2.1
                  + 6.283185307179586 * i / 8.0;
               this.spawnMagicPointParticle(
                  center,
                  Math.cos(angle) * radius * 0.17,
                  Math.sin(angle) * radius * 0.17,
                  -layerSpacing * 1.23,
                  i + 271
               );
            }

            for (int i = 0; i < 4; i++) {
               double angle = -rotation + 1.5707963267948966 * i;
               this.spawnMagicPointParticle(
                  center,
                  Math.cos(angle) * radius * 0.92,
                  Math.sin(angle) * radius * 0.92,
                  layerSpacing * 1.54,
                  i + 301
               );
            }
         }
      }
   }

   private void spawnMagicRingParticles(Vec3 center, double radius, int count, double rotation, double yOffset, int indexOffset) {
      for (int i = 0; i < count; i++) {
         double angle = rotation + 6.283185307179586 * i / count;
         this.spawnMagicPointParticle(center, Math.cos(angle) * radius, Math.sin(angle) * radius, yOffset, i + indexOffset);
      }
   }

   private int[] getMagicLayerPointCounts() {
      return switch ((KillEffect.MagicStyle)this.magicStyle.getValue()) {
         case HexSeal -> new int[]{6, 6, 6};
         case Astral -> new int[]{8, 7, 6};
         case RuneWheel -> new int[]{9, 8, 5};
         default -> new int[]{7, 6, 5};
      };
   }

   private int[] getMagicLayerSteps() {
      return switch ((KillEffect.MagicStyle)this.magicStyle.getValue()) {
         case HexSeal -> new int[]{2, 2, 2};
         case Astral -> new int[]{3, 3, 2};
         case RuneWheel -> new int[]{4, 3, 2};
         default -> new int[]{3, 2, 2};
      };
   }

   private void spawnMagicPolygonParticles(Vec3 center, int pointCount, int step, double radius, int samplesPerEdge, double rotation, double yOffset, int indexOffset) {
      double[][] points = new double[pointCount][2];

      for (int i = 0; i < pointCount; i++) {
         double angle = rotation + 6.283185307179586 * i / pointCount;
         points[i][0] = Math.cos(angle) * radius;
         points[i][1] = Math.sin(angle) * radius;
      }

      int index = indexOffset;

      for (int from = 0; from < pointCount; from++) {
         int to = (from + step) % pointCount;

         for (int sample = 0; sample < samplesPerEdge; sample++) {
            double t = samplesPerEdge <= 1 ? 0.5 : (double)sample / (samplesPerEdge - 1);
            double x = Mth.lerp(t, points[from][0], points[to][0]);
            double z = Mth.lerp(t, points[from][1], points[to][1]);
            this.spawnMagicPointParticle(center, x, z, yOffset, index++);
         }
      }
   }

   private void spawnMagicPointParticle(Vec3 center, double x, double z, double yOffset, int index) {
      mc.level
         .addParticle(
            index % 6 == 0 ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK,
            center.x + x,
            center.y + yOffset + Math.sin(index * 1.73) * 0.012,
            center.z + z,
            0.0,
            -0.003,
            0.0
         );
   }

   private void renderMagicArray(PoseStack matrixStack, Vec3 center, double rotation, double formation, double alpha) {
      formation = Mth.clamp(formation, 0.0, 1.0);
      alpha = Mth.clamp(alpha, 0.0, 1.0);
      if (!(formation <= 0.001) && !(alpha <= 0.001)) {
         formation = 1.0
            - Math.pow(1.0 - formation, 3.0);
         double breathe = 0.982
            + Math.sin(rotation * 2.4) * 0.018;
         double radius = this.skyArrayRadius.getValue() * formation * breathe;
         double lineWidth = this.skyArrayLineWidth.getValue()
            * Mth.clamp(
               formation * 2.5,
               0.15,
               1.0
            );
         Color outer = this.magicOuterColor.getValue();
         Color middle = this.magicMiddleColor.getValue();
         Color inner = this.magicInnerColor.getValue();
         Color rune = this.magicRuneColor.getValue();
         Camera camera = mc.gameRenderer.getMainCamera();
         matrixStack.pushPose();
         matrixStack.translate(center.x - camera.position().x, center.y - camera.position().y, center.z - camera.position().z);
         Matrix4f matrix = matrixStack.last().pose();
         BufferBuilder body = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
         this.buildMagicArrayGeometry(body, matrix, radius, rotation, lineWidth, outer, middle, inner, rune, alpha * 0.78);
         WorldDrawing.draw(body.build(), false);
         BufferBuilder razor = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
         this.buildMagicArrayGeometry(
            razor,
            matrix,
            radius,
            rotation,
            lineWidth * 0.52,
            this.brightenColor(outer),
            this.brightenColor(middle),
            this.brightenColor(inner),
            this.brightenColor(rune),
            alpha * 0.96
         );
         WorldDrawing.draw(razor.build(), false);
         matrixStack.popPose();
      }
   }

   private void buildMagicArrayGeometry(
      BufferBuilder buffer,
      Matrix4f matrix,
      double radius,
      double rotation,
      double width,
      Color outerColor,
      Color middleColor,
      Color innerColor,
      Color runeColor,
      double alpha
   ) {
      double upperRotation = rotation * 0.38;
      double middleRotation = -rotation * 0.76;
      double lowerRotation = rotation * 1.24;
      double layerSpacing = this.executeLayerSpacing.getValue();
      int[] points = this.getMagicLayerPointCounts();
      int[] steps = this.getMagicLayerSteps();
      this.addFlatRing(buffer, matrix, radius, width * 0.82, layerSpacing, outerColor, alpha, 160);
      this.addPolygonEdges(
         buffer,
         matrix,
         points[0],
         steps[0],
         radius * 0.86,
         upperRotation - 1.5707963267948966,
         width,
         layerSpacing,
         outerColor,
         alpha
      );
      this.addFlatRing(
         buffer,
         matrix,
         radius * 0.7,
         width * 0.64,
         0.0,
         middleColor,
         alpha,
         128
      );
      this.addPolygonEdges(
         buffer,
         matrix,
         points[1],
         steps[1],
         radius * 0.64,
         middleRotation - 1.5707963267948966,
         width,
         0.0,
         middleColor,
         alpha
      );
      this.addFlatRing(
         buffer,
         matrix,
         radius * 0.43,
         width * 0.58,
         -layerSpacing,
         innerColor,
         alpha,
         96
      );
      this.addPolygonEdges(
         buffer,
         matrix,
         points[2],
         steps[2],
         radius * 0.38,
         lowerRotation - 1.5707963267948966,
         width,
         -layerSpacing,
         innerColor,
         alpha
      );

      for (int i = 0; i < 4; i++) {
         double angle = -rotation + 1.5707963267948966 * i;
         double cos = Math.cos(angle);
         double sin = Math.sin(angle);
         this.addFlatLine(
            buffer,
            matrix,
            cos * radius * 0.73,
            sin * radius * 0.73,
            cos * radius * 0.88,
            sin * radius * 0.88,
            width * 1.15,
            layerSpacing * 1.54,
            runeColor,
            alpha
         );
      }
   }

   private Color brightenColor(Color color) {
      return new Color(Math.min(255, 178 + color.getRed() / 3), Math.min(255, 178 + color.getGreen() / 3), Math.min(255, 178 + color.getBlue() / 3), 250);
   }

   private void addFlatRing(BufferBuilder buffer, Matrix4f matrix, double radius, double width, double y, Color color, double alpha, int segments) {
      if (!(radius <= 1e-06) && !(width <= 1e-06) && segments >= 3) {
         double outerRadius = radius + width * 0.5;
         double innerRadius = Math.max(0.0, radius - width * 0.5);
         int packedAlpha = Mth.clamp((int)(color.getAlpha() * alpha), 0, 255);

         for (int i = 0; i < segments; i++) {
            double angle1 = 6.283185307179586 * i / segments;
            double angle2 = 6.283185307179586 * (i + 1) / segments;
            double cos1 = Math.cos(angle1);
            double sin1 = Math.sin(angle1);
            double cos2 = Math.cos(angle2);
            double sin2 = Math.sin(angle2);
            buffer.addVertex(matrix, (float)(cos1 * outerRadius), (float)y, (float)(sin1 * outerRadius))
               .setColor(color.getRed(), color.getGreen(), color.getBlue(), packedAlpha);
            buffer.addVertex(matrix, (float)(cos2 * outerRadius), (float)y, (float)(sin2 * outerRadius))
               .setColor(color.getRed(), color.getGreen(), color.getBlue(), packedAlpha);
            buffer.addVertex(matrix, (float)(cos2 * innerRadius), (float)y, (float)(sin2 * innerRadius))
               .setColor(color.getRed(), color.getGreen(), color.getBlue(), packedAlpha);
            buffer.addVertex(matrix, (float)(cos1 * innerRadius), (float)y, (float)(sin1 * innerRadius))
               .setColor(color.getRed(), color.getGreen(), color.getBlue(), packedAlpha);
         }
      }
   }

   private void addPolygonEdges(
      BufferBuilder buffer, Matrix4f matrix, int pointCount, int step, double radius, double rotation, double width, double y, Color color, double alpha
   ) {
      for (int from = 0; from < pointCount; from++) {
         int to = (from + step) % pointCount;
         double angle1 = rotation + 6.283185307179586 * from / pointCount;
         double angle2 = rotation + 6.283185307179586 * to / pointCount;
         this.addFlatLine(
            buffer, matrix, Math.cos(angle1) * radius, Math.sin(angle1) * radius, Math.cos(angle2) * radius, Math.sin(angle2) * radius, width, y, color, alpha
         );
      }
   }

   private void addFlatLine(BufferBuilder buffer, Matrix4f matrix, double x1, double z1, double x2, double z2, double width, double y, Color color, double alphaScale) {
      double dx = x2 - x1;
      double dz = z2 - z1;
      double length = Math.sqrt(dx * dx + dz * dz);
      if (!(length <= 1e-06) && !(width <= 1e-06)) {
         double offsetX = -dz / length * width * 0.5;
         double offsetZ = dx / length * width * 0.5;
         int alpha = Mth.clamp((int)(color.getAlpha() * alphaScale), 0, 255);
         buffer.addVertex(matrix, (float)(x1 + offsetX), (float)y, (float)(z1 + offsetZ)).setColor(color.getRed(), color.getGreen(), color.getBlue(), alpha);
         buffer.addVertex(matrix, (float)(x2 + offsetX), (float)y, (float)(z2 + offsetZ)).setColor(color.getRed(), color.getGreen(), color.getBlue(), alpha);
         buffer.addVertex(matrix, (float)(x2 - offsetX), (float)y, (float)(z2 - offsetZ)).setColor(color.getRed(), color.getGreen(), color.getBlue(), alpha);
         buffer.addVertex(matrix, (float)(x1 - offsetX), (float)y, (float)(z1 - offsetZ)).setColor(color.getRed(), color.getGreen(), color.getBlue(), alpha);
      }
   }

   private void renderPopMarkerRune(PoseStack matrixStack, Vec3 center, double rotation, double remaining, double appear, double alpha, double scale, Color color) {
      remaining = Mth.clamp(remaining, 0.0, 1.0);
      appear = Mth.clamp(appear, 0.0, 1.0);
      alpha = Mth.clamp(alpha, 0.0, 1.0);
      if (!(appear <= 0.001) && !(alpha <= 0.001)) {
         double easedAppear = 1.0
            - Math.pow(1.0 - appear, 3.0);
         double radius = 0.65
            * scale
            * (0.68 + easedAppear * 0.32);
         double width = Mth.clamp(
            0.045 * scale, 0.035, 0.18
         );
         Color outer = this.magicOuterColor.getValue();
         Color middle = this.magicMiddleColor.getValue();
         Color inner = this.magicInnerColor.getValue();
         Color rune = this.magicRuneColor.getValue();
         Color core = this.brightenColor(color);
         double layerSpacing = this.popLayerSpacing.getValue();
         Camera camera = mc.gameRenderer.getMainCamera();
         matrixStack.pushPose();
         matrixStack.translate(center.x - camera.position().x, center.y - camera.position().y, center.z - camera.position().z);
         Matrix4f matrix = matrixStack.last().pose();
         BufferBuilder body = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
         this.buildPopMarkerGeometry(body, matrix, radius, rotation, width, outer, middle, inner, rune, alpha * 0.78);
         this.addArcStrip(
            body,
            matrix,
            radius * 1.08,
            rotation,
            remaining,
            width,
            layerSpacing * 1.4,
            color,
            alpha * 0.92,
            96
         );
         WorldDrawing.draw(body.build(), false);
         BufferBuilder razor = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
         this.buildPopMarkerGeometry(
            razor,
            matrix,
            radius,
            rotation,
            width * 0.48,
            this.brightenColor(outer),
            this.brightenColor(middle),
            this.brightenColor(inner),
            this.brightenColor(rune),
            alpha * 0.96
         );
         this.addArcStrip(
            razor,
            matrix,
            radius * 1.08,
            rotation,
            remaining,
            width * 0.66,
            layerSpacing * 1.4,
            core,
            alpha,
            96
         );
         double headAngle = rotation + 6.283185307179586 * remaining;
         double headX = Math.cos(headAngle) * radius * 1.08;
         double headZ = Math.sin(headAngle) * radius * 1.08;
         this.addFlatLine(
            razor,
            matrix,
            headX - width * 2.4,
            headZ,
            headX + width * 2.4,
            headZ,
            width * 1.35,
            layerSpacing * 1.6,
            core,
            alpha
         );
         this.addFlatLine(
            razor,
            matrix,
            headX,
            headZ - width * 2.4,
            headX,
            headZ + width * 2.4,
            width * 1.35,
            layerSpacing * 1.6,
            core,
            alpha
         );
         WorldDrawing.draw(razor.build(), false);
         matrixStack.popPose();
      }
   }

   private void buildPopMarkerGeometry(
      BufferBuilder buffer,
      Matrix4f matrix,
      double radius,
      double rotation,
      double width,
      Color outerColor,
      Color middleColor,
      Color innerColor,
      Color runeColor,
      double alpha
   ) {
      int[] points = this.getMagicLayerPointCounts();
      int[] steps = this.getMagicLayerSteps();
      double layerSpacing = this.popLayerSpacing.getValue();
      this.addFlatRing(buffer, matrix, radius, width * 0.82, layerSpacing, outerColor, alpha, 128);
      this.addFlatRing(
         buffer,
         matrix,
         radius * 0.72,
         width * 0.64,
         0.0,
         middleColor,
         alpha,
         112
      );
      this.addPolygonEdges(
         buffer,
         matrix,
         points[0],
         steps[0],
         radius * 0.86,
         rotation * 0.58 - 1.5707963267948966,
         width * 0.82,
         layerSpacing,
         outerColor,
         alpha
      );
      this.addPolygonEdges(
         buffer,
         matrix,
         points[1],
         steps[1],
         radius * 0.62,
         -rotation * 1.35 - 1.5707963267948966,
         width * 0.9,
         0.0,
         middleColor,
         alpha
      );
      this.addPolygonEdges(
         buffer,
         matrix,
         points[2],
         steps[2],
         radius * 0.35,
         rotation * 1.9 - 1.5707963267948966,
         width * 0.72,
         -layerSpacing,
         innerColor,
         alpha
      );

      for (int i = 0; i < 8; i++) {
         double angle = rotation + 6.283185307179586 * i / 8.0;
         double cos = Math.cos(angle);
         double sin = Math.sin(angle);
         this.addFlatLine(
            buffer,
            matrix,
            cos * radius * 0.78,
            sin * radius * 0.78,
            cos * radius * 0.91,
            sin * radius * 0.91,
            width * 0.78,
            layerSpacing,
            runeColor,
            alpha
         );
      }
   }

   private void addArcStrip(
      BufferBuilder buffer, Matrix4f matrix, double radius, double startAngle, double fraction, double width, double y, Color color, double alpha, int segments
   ) {
      if (!(radius <= 1e-06) && !(width <= 1e-06) && segments >= 1) {
         int visibleSegments = Mth.clamp((int)Math.ceil(segments * fraction), 0, segments);
         double outerRadius = radius + width * 0.5;
         double innerRadius = Math.max(0.0, radius - width * 0.5);
         int packedAlpha = Mth.clamp((int)(color.getAlpha() * alpha), 0, 255);

         for (int i = 0; i < visibleSegments; i++) {
            double t1 = (double)i / segments;
            double t2 = Math.min(fraction, (double)(i + 1) / segments);
            double angle1 = startAngle + 6.283185307179586 * t1;
            double angle2 = startAngle + 6.283185307179586 * t2;
            double cos1 = Math.cos(angle1);
            double sin1 = Math.sin(angle1);
            double cos2 = Math.cos(angle2);
            double sin2 = Math.sin(angle2);
            buffer.addVertex(matrix, (float)(cos1 * outerRadius), (float)y, (float)(sin1 * outerRadius))
               .setColor(color.getRed(), color.getGreen(), color.getBlue(), packedAlpha);
            buffer.addVertex(matrix, (float)(cos2 * outerRadius), (float)y, (float)(sin2 * outerRadius))
               .setColor(color.getRed(), color.getGreen(), color.getBlue(), packedAlpha);
            buffer.addVertex(matrix, (float)(cos2 * innerRadius), (float)y, (float)(sin2 * innerRadius))
               .setColor(color.getRed(), color.getGreen(), color.getBlue(), packedAlpha);
            buffer.addVertex(matrix, (float)(cos1 * innerRadius), (float)y, (float)(sin1 * innerRadius))
               .setColor(color.getRed(), color.getGreen(), color.getBlue(), packedAlpha);
         }
      }
   }

   private void spawnBeamImpactParticles(Vec3 center, Vec3 arrayCenter) {
      if (!nullCheck()) {
         mc.level
            .addAlwaysVisibleParticle(
               ColorParticleOption.create(ParticleTypes.FLASH, -1),
               true,
               center.x,
               center.y,
               center.z,
               0.0,
               0.0,
               0.0
            );
         mc.level
            .addParticle(
               ParticleTypes.SWEEP_ATTACK, center.x, center.y, center.z, 0.0, 0.0, 0.0
            );

         for (int i = 0; i < 56; i++) {
            double angle = mc.level.getRandom().nextDouble() * 3.141592653589793 * 2.0;
            double speed = 0.025 + mc.level.getRandom().nextDouble() * 0.11;
            double distance = mc.level.getRandom().nextDouble() * this.skyBeamWidth.getValue() * 1.7;
            double x = center.x + Math.cos(angle) * distance;
            double y = center.y
               + (mc.level.getRandom().nextDouble() - 0.25) * 0.7;
            double z = center.z + Math.sin(angle) * distance;
            mc.level
               .addParticle(
                  i % 4 == 0 ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK,
                  x,
                  y,
                  z,
                  Math.cos(angle) * speed,
                  0.015 + mc.level.getRandom().nextDouble() * 0.1,
                  Math.sin(angle) * speed
               );
         }

         for (int i = 0; i < 18; i++) {
            double y = Mth.lerp(i / 17.0, center.y, arrayCenter.y);
            mc.level
               .addParticle(
                  ParticleTypes.END_ROD,
                  center.x
                     + (mc.level.getRandom().nextDouble() - 0.5) * 0.18,
                  y,
                  center.z
                     + (mc.level.getRandom().nextDouble() - 0.5) * 0.18,
                  0.0,
                  -0.045,
                  0.0
               );
         }
      }
   }

   private void renderSkyBeam(PoseStack matrixStack, Vec3 center, double topY, double progress, double alpha) {
      progress = Mth.clamp(progress, 0.0, 1.0);
      alpha = Mth.clamp(alpha, 0.0, 1.0);
      if (!(progress <= 0.001) && !(alpha <= 0.001)) {
         double fallT = Mth.clamp(
            progress / 0.28, 0.0, 1.0
         );
         fallT = 1.0
            - Math.pow(1.0 - fallT, 4.0);
         double topLocal = topY - center.y;
         double bottomLocal = topLocal * (1.0 - fallT);
         double pulse = 0.94
            + Math.sin(progress * 3.141592653589793 * 18.0)
               * 0.06;
         double width = this.skyBeamWidth.getValue() * pulse;
         Color color = this.skyBeamColor.getValue();
         Camera camera = mc.gameRenderer.getMainCamera();
         matrixStack.pushPose();
         matrixStack.translate(center.x - camera.position().x, center.y - camera.position().y, center.z - camera.position().z);
         this.drawBeamCylinder(
            matrixStack,
            width * 2.25,
            bottomLocal,
            topLocal,
            color,
            alpha * 0.14
         );
         this.drawBeamCylinder(matrixStack, width, bottomLocal, topLocal, color, alpha * 0.52);
         this.drawBeamCylinder(
            matrixStack,
            width * 0.34,
            bottomLocal,
            topLocal,
            new Color(255, 255, 255, 250),
            alpha * 0.92
         );
         matrixStack.popPose();
      }
   }

   private void drawBeamCylinder(PoseStack matrixStack, double radius, double bottomY, double topY, Color color, double alphaScale) {
      int alpha = Mth.clamp((int)(color.getAlpha() * alphaScale), 0, 255);
      if (alpha > 0 && !(topY <= bottomY)) {
         Matrix4f matrix = matrixStack.last().pose();
         BufferBuilder buffer = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
         int segments = 24;

         for (int i = 0; i < segments; i++) {
            double angle1 = 6.283185307179586 * i / segments;
            double angle2 = 6.283185307179586 * (i + 1) / segments;
            float x1 = (float)(Math.cos(angle1) * radius);
            float z1 = (float)(Math.sin(angle1) * radius);
            float x2 = (float)(Math.cos(angle2) * radius);
            float z2 = (float)(Math.sin(angle2) * radius);
            buffer.addVertex(matrix, x1, (float)bottomY, z1).setColor(color.getRed(), color.getGreen(), color.getBlue(), alpha);
            buffer.addVertex(matrix, x2, (float)bottomY, z2).setColor(color.getRed(), color.getGreen(), color.getBlue(), alpha);
            buffer.addVertex(matrix, x2, (float)topY, z2).setColor(color.getRed(), color.getGreen(), color.getBlue(), alpha);
            buffer.addVertex(matrix, x1, (float)topY, z1).setColor(color.getRed(), color.getGreen(), color.getBlue(), alpha);
         }

         WorldDrawing.draw(buffer.build(), false);
      }
   }

   private void drawTaperedBlade(PoseStack matrixStack, double x1, double y1, double x2, double y2, double width, Color color, double alphaScale) {
      double dx = x2 - x1;
      double dy = y2 - y1;
      double length = Math.sqrt(dx * dx + dy * dy);
      if (!(length <= 1e-06) && !(width <= 1e-06)) {
         double normalX = -dy / length;
         double normalY = dx / length;
         double halfWidth = width * 0.5;
         double shoulder1X = x1 + dx * 0.28;
         double shoulder1Y = y1 + dy * 0.28;
         double shoulder2X = x1 + dx * 0.68;
         double shoulder2Y = y1 + dy * 0.68;
         double centerX = x1 + dx * 0.5;
         double centerY = y1 + dy * 0.5;
         int alpha = Mth.clamp((int)(color.getAlpha() * alphaScale), 0, 255);
         int tipAlpha = Mth.clamp((int)(alpha * 0.12), 0, 255);
         BufferBuilder buffer = Tesselator.getInstance().begin(Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
         Matrix4f matrix = matrixStack.last().pose();
         buffer.addVertex(matrix, (float)centerX, (float)centerY, 0.0F).setColor(color.getRed(), color.getGreen(), color.getBlue(), alpha);
         buffer.addVertex(matrix, (float)x1, (float)y1, 0.0F).setColor(color.getRed(), color.getGreen(), color.getBlue(), tipAlpha);
         buffer.addVertex(
               matrix,
               (float)(shoulder1X + normalX * halfWidth * 0.55),
               (float)(shoulder1Y + normalY * halfWidth * 0.55),
               0.0F
            )
            .setColor(color.getRed(), color.getGreen(), color.getBlue(), alpha);
         buffer.addVertex(matrix, (float)(shoulder2X + normalX * halfWidth), (float)(shoulder2Y + normalY * halfWidth), 0.0F)
            .setColor(color.getRed(), color.getGreen(), color.getBlue(), alpha);
         buffer.addVertex(matrix, (float)x2, (float)y2, 0.0F).setColor(color.getRed(), color.getGreen(), color.getBlue(), tipAlpha);
         buffer.addVertex(matrix, (float)(shoulder2X - normalX * halfWidth), (float)(shoulder2Y - normalY * halfWidth), 0.0F)
            .setColor(color.getRed(), color.getGreen(), color.getBlue(), alpha);
         buffer.addVertex(
               matrix,
               (float)(shoulder1X - normalX * halfWidth * 0.55),
               (float)(shoulder1Y - normalY * halfWidth * 0.55),
               0.0F
            )
            .setColor(color.getRed(), color.getGreen(), color.getBlue(), alpha);
         buffer.addVertex(matrix, (float)x1, (float)y1, 0.0F).setColor(color.getRed(), color.getGreen(), color.getBlue(), tipAlpha);
         WorldDrawing.draw(buffer.build(), false);
      }
   }

   private void addPlaneLine(BufferBuilder buffer, Matrix4f matrix, double x1, double y1, double x2, double y2, double width, Color color, double alphaScale) {
      double dx = x2 - x1;
      double dy = y2 - y1;
      double length = Math.sqrt(dx * dx + dy * dy);
      if (!(length <= 1e-06)) {
         double offsetX = -dy / length * width * 0.5;
         double offsetY = dx / length * width * 0.5;
         int alpha = Mth.clamp((int)(color.getAlpha() * alphaScale), 0, 255);
         buffer.addVertex(matrix, (float)(x1 + offsetX), (float)(y1 + offsetY), 0.0F)
            .setColor(color.getRed(), color.getGreen(), color.getBlue(), alpha);
         buffer.addVertex(matrix, (float)(x2 + offsetX), (float)(y2 + offsetY), 0.0F)
            .setColor(color.getRed(), color.getGreen(), color.getBlue(), alpha);
         buffer.addVertex(matrix, (float)(x2 - offsetX), (float)(y2 - offsetY), 0.0F)
            .setColor(color.getRed(), color.getGreen(), color.getBlue(), alpha);
         buffer.addVertex(matrix, (float)(x1 - offsetX), (float)(y1 - offsetY), 0.0F)
            .setColor(color.getRed(), color.getGreen(), color.getBlue(), alpha);
      }
   }

   private void addRingOutline(BufferBuilder buffer, Matrix4f matrix, double centerX, double centerY, double radius, double width, Color color, double alphaScale) {
      int segments = 18;

      for (int i = 0; i < segments; i++) {
         double angle1 = 6.283185307179586 * i / segments;
         double angle2 = 6.283185307179586 * (i + 1) / segments;
         this.addPlaneLine(
            buffer,
            matrix,
            centerX + Math.cos(angle1) * radius,
            centerY + Math.sin(angle1) * radius,
            centerX + Math.cos(angle2) * radius,
            centerY + Math.sin(angle2) * radius,
            width,
            color,
            alphaScale
         );
      }
   }

   private void playMaceSound() {
      try {
         SoundEvent sound = MACE_MOAN_SOUNDS[mc.level.getRandom().nextInt(MACE_MOAN_SOUNDS.length)];
         mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0F, 1.0F));
      } catch (Exception error) {
      }
   }

   private void playKillEffects(Player player) {
      double x = player.getX();
      double y = player.getY();
      double z = player.getZ();
      if (this.lightning.getValue()) {
         LightningBolt lightningEntity = new LightningBolt(EntityType.LIGHTNING_BOLT, mc.level);
         lightningEntity.snapTo(x, y, z);
         lightningEntity.setVisualOnly(true);
         this.aJ.add(new KillEffect.PopLightning(lightningEntity));
      }

      if (this.levelUp.getValue()) {
         mc.level
            .playSound(
               mc.player,
               x,
               y,
               z,
               SoundEvents.PLAYER_LEVELUP,
               SoundSource.PLAYERS,
               100.0F,
               MathUtil.random(this.lMinPitch.getValueFloat(), this.lMaxPitch.getValueFloat())
            );
      }

      if (this.trident.getValue()) {
         mc.level
            .playSound(
               mc.player,
               x,
               y,
               z,
               SoundEvents.TRIDENT_THUNDER,
               SoundSource.MASTER,
               999.0F,
               MathUtil.random(this.tMinPitch.getValueFloat(), this.tMaxPitch.getValueFloat())
            );
      }

      if (this.witherSpawn.getValue()) {
         mc.level
            .playSound(mc.player, x, y, z, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 10.0F, 1.0F);
      }
   }

   private boolean hasArmor(Player player) {
      for (ItemStack stack : InventoryView.armor(player.getInventory())) {
         if (!stack.isEmpty() && InventoryView.isArmor(stack)) {
            return true;
         }
      }

      return false;
   }

   private void queueFirework(double x, double y, double z) {
      if (this.firework.getValue()) {
         for (int i = 0; i < this.factor.getValueInt(); i++) {
            int primary = this.fireworkColor.getValue().getRGB() & 16777215;
            int fade = this.fireworkFadeColor.getValue().getRGB() & 16777215;
            FireworkExplosion explosion = new FireworkExplosion(
               Shape.LARGE_BALL, new IntArrayList(new int[]{primary}), new IntArrayList(new int[]{fade}), this.fireworkTrail.getValue(), this.fireworkTwinkle.getValue()
            );
            this.aP.add(new KillEffect.PendingFirework(x, y + this.fireworkHeight.getValue(), z, explosion));
         }
      }
   }

   private void spawnFirework(KillEffect.PendingFirework pending) {
      double x = pending.x;
      double y = pending.y;
      double z = pending.z;
      FireworkExplosion explosion = pending.explosion;
      mc.level
         .playSound(
            mc.player, x, y, z, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.0F, 1.0F
         );
      mc.level
         .createFireworks(x, y, z, 0.0, 0.08, 0.0, List.of(explosion));
      mc.level
         .addAlwaysVisibleParticle(
            ColorParticleOption.create(ParticleTypes.FLASH, -1),
            true,
            x,
            y,
            z,
            0.0,
            0.0,
            0.0
         );
      mc.level
         .playSound(
            mc.player, x, y, z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 2.0F, 1.0F
         );
      if (explosion.hasTwinkle()) {
         mc.level
            .playSound(
               mc.player, x, y, z, SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 1.5F, 1.0F
            );
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "KillEffect";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.removeCorpse == setting) {
         return "removeCorpse";
      } else if (this.deathMarker == setting) {
         return "deathMarker";
      } else if (this.markerStyle == setting) {
         return "markerStyle";
      } else if (this.markerDuration == setting) {
         return "markerDuration";
      } else if (this.markerScale == setting) {
         return "markerScale";
      } else if (this.markerFlash == setting) {
         return "markerFlash";
      } else if (this.markerArrow == setting) {
         return "markerArrow";
      } else if (this.markerMergeRadius == setting) {
         return "markerMergeRadius";
      } else if (this.effectRange == setting) {
         return "effectRange";
      } else if (this.armorOnly == setting) {
         return "armorOnly";
      } else if (this.lightning == setting) {
         return "lightning";
      } else if (this.firework == setting) {
         return "firework";
      } else if (this.fireworkHeight == setting) {
         return "fireworkHeight";
      } else if (this.fireworkColor == setting) {
         return "fireworkColor";
      } else if (this.fireworkFadeColor == setting) {
         return "fireworkFadeColor";
      } else if (this.fireworkTrail == setting) {
         return "fireworkTrail";
      } else if (this.fireworkTwinkle == setting) {
         return "fireworkTwinkle";
      } else if (this.levelUp == setting) {
         return "levelUp";
      } else if (this.lMaxPitch == setting) {
         return "lMaxPitch";
      } else if (this.lMinPitch == setting) {
         return "lMinPitch";
      } else if (this.trident == setting) {
         return "trident";
      } else if (this.tMaxPitch == setting) {
         return "tMaxPitch";
      } else if (this.tMinPitch == setting) {
         return "tMinPitch";
      } else if (this.witherSpawn == setting) {
         return "witherSpawn";
      } else if (this.maceSound == setting) {
         return "maceSound";
      } else if (this.killSound == setting) {
         return "killSound";
      } else if (this.crystalExecute == setting) {
         return "crystalExecute";
      } else if (this.executeStyle == setting) {
         return "executeStyle";
      } else if (this.magicStyle == setting) {
         return "magicStyle";
      } else if (this.executeAnyKill == setting) {
         return "executeAnyKill";
      } else if (this.executeDetectWindow == setting) {
         return "executeDetectWindow";
      } else if (this.executeColor == setting) {
         return "executeColor";
      } else if (this.executeOrbColor == setting) {
         return "executeOrbColor";
      } else if (this.executeModelFill == setting) {
         return "executeModelFill";
      } else if (this.executeModelLine == setting) {
         return "executeModelLine";
      } else if (this.executeLineWidth == setting) {
         return "executeLineWidth";
      } else if (this.executeHexagramSize == setting) {
         return "executeHexagramSize";
      } else if (this.executeGatherSize == setting) {
         return "executeGatherSize";
      } else if (this.executeSlashLength == setting) {
         return "executeSlashLength";
      } else if (this.executeRiftWidth == setting) {
         return "executeRiftWidth";
      } else if (this.executeSlashDuration == setting) {
         return "executeSlashDuration";
      } else if (this.executeScatterDuration == setting) {
         return "executeScatterDuration";
      } else if (this.executeSplitAngle == setting) {
         return "executeSplitAngle";
      } else if (this.executeSplitLength == setting) {
         return "executeSplitLength";
      } else if (this.skyArrayHeight == setting) {
         return "skyArrayHeight";
      } else if (this.skyArrayRadius == setting) {
         return "skyArrayRadius";
      } else if (this.skyArrayLineWidth == setting) {
         return "skyArrayLineWidth";
      } else if (this.executeLayerSpacing == setting) {
         return "executeLayerSpacing";
      } else if (this.skyChargeDuration == setting) {
         return "skyChargeDuration";
      } else if (this.skyBeamDuration == setting) {
         return "skyBeamDuration";
      } else if (this.skyBeamWidth == setting) {
         return "skyBeamWidth";
      } else if (this.skyParticleCount == setting) {
         return "skyParticleCount";
      } else if (this.skyBeamColor == setting) {
         return "skyBeamColor";
      } else if (this.magicOuterColor == setting) {
         return "magicOuterColor";
      } else if (this.magicMiddleColor == setting) {
         return "magicMiddleColor";
      } else if (this.magicInnerColor == setting) {
         return "magicInnerColor";
      } else if (this.magicRuneColor == setting) {
         return "magicRuneColor";
      } else if (this.executeSakura == setting) {
         return "executeSakura";
      } else if (this.executeSakuraCount == setting) {
         return "executeSakuraCount";
      } else if (this.executeSound == setting) {
         return "executeSound";
      } else if (this.totemSlash == setting) {
         return "totemSlash";
      } else if (this.totemSlashDuration == setting) {
         return "totemSlashDuration";
      } else if (this.totemSlashLength == setting) {
         return "totemSlashLength";
      } else if (this.totemSlashWidth == setting) {
         return "totemSlashWidth";
      } else if (this.totemSlashColor == setting) {
         return "totemSlashColor";
      } else if (this.totemSlashParticleCount == setting) {
         return "totemSlashParticleCount";
      } else if (this.totemSlashSound == setting) {
         return "totemSlashSound";
      } else if (this.factor == setting) {
         return "factor";
      } else if (this.popLightning == setting) {
         return "popLightning";
      } else if (this.popDuration == setting) {
         return "popDuration";
      } else if (this.popMarker == setting) {
         return "popMarker";
      } else if (this.popMarkerDuration == setting) {
         return "popMarkerDuration";
      } else if (this.popMarkerScale == setting) {
         return "popMarkerScale";
      } else if (this.popLayerSpacing == setting) {
         return "popLayerSpacing";
      } else if (this.popStartHeight == setting) {
         return "popStartHeight";
      } else if (this.popRisePerPop == setting) {
         return "popRisePerPop";
      } else if (this.popRiseSpeed == setting) {
         return "popRiseSpeed";
      } else {
         return this.popMarkerGlow == setting ? "popMarkerGlow" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private class CrystalExecution {
      private final UUID playerId;
      private final CopyPlayerEntity snapshot;
      private final ModelPlayer modelPlayer;
      private final Vec3 center;
      private final double groundDrop;
      private final long startedAt = System.currentTimeMillis();
      private boolean slashStarted;
      private boolean chargeStarted;
      private boolean effectsCompleted;
      private boolean fireworkCompleted;

      private CrystalExecution(UUID playerId, CopyPlayerEntity snapshot) {
         this.playerId = playerId;
         this.snapshot = snapshot;
         this.modelPlayer = new ModelPlayer(snapshot);
         this.center = snapshot.position()
            .add(0.0, snapshot.getBbHeight() * 0.5, 0.0);
         this.groundDrop = KillEffect.this.computeGroundDrop(snapshot.position());
      }

      private boolean render(PoseStack matrixStack) {
         if (KillEffect.nullCheck()) {
            return true;
         }

         double elapsed = System.currentTimeMillis() - this.startedAt;
         double preludeDuration = 520.0;
         double riftDuration = Mth.clamp(
            KillEffect.this.executeSlashDuration.getValue(), 420.0, 900.0
         );
         double scatterDuration = KillEffect.this.executeScatterDuration.getValue() * 1000.0;
         double totalDuration = preludeDuration + Math.max(riftDuration, scatterDuration);
         if (!this.chargeStarted) {
            this.chargeStarted = true;
            KillEffect.this.playExecuteSound(KillEffect.EXECUTE_CHARGE_SOUND, this.center, 1.0F);
         }

         if (elapsed < preludeDuration) {
            double chargeProgress = Mth.clamp(elapsed / preludeDuration, 0.0, 1.0);
            double chargeAlpha = Mth.clamp(
               chargeProgress / 0.12, 0.0, 1.0
            );
            KillEffect.this.renderChargeOrb(matrixStack, this.center, chargeProgress, chargeAlpha);
            this.modelPlayer
               .render(
                  matrixStack,
                  KillEffect.this.executeModelFill,
                  KillEffect.this.executeModelLine,
                  1.0,
                  0.0,
                  1.0,
                  0.0,
                  true,
                  false
               );
         }

         double riftElapsed = elapsed - preludeDuration;
         if (riftElapsed >= 0.0 && !this.slashStarted) {
            this.slashStarted = true;
            KillEffect.this.playExecuteSound(KillEffect.EXECUTE_FINAL_STRIKE_SOUND, this.center, 1.2F);
            KillEffect.this.spawnRiftParticles(this.center);
            KillEffect.this.spawnRiftBurstParticles(this.center);

            for (int i = 0; i < KillEffect.this.factor.getValueInt(); i++) {
               KillEffect.this.playKillEffects(this.snapshot);
            }
         }

         if (riftElapsed >= 0.0 && riftElapsed < riftDuration) {
            double progress = Mth.clamp(riftElapsed / riftDuration, 0.0, 1.0);
            double openT = Mth.clamp(
               progress / 0.34, 0.0, 1.0
            );
            double open = openT * openT * (3.0 - 2.0 * openT);
            double fadeT = Mth.clamp(
               (progress - 0.72) / 0.28,
               0.0,
               1.0
            );
            double fade = fadeT * fadeT * (3.0 - 2.0 * fadeT);
            double reveal = open;
            double alpha = 1.0 - fade;
            KillEffect.this.renderDimensionalRift(matrixStack, this.center, reveal, alpha, progress);
         }

         if (riftElapsed >= 0.0 && riftElapsed < scatterDuration) {
            double scatterProgress = Mth.clamp(riftElapsed / scatterDuration, 0.0, 1.0);
            double burstT = Mth.clamp(
               riftElapsed / 240.0, 0.0, 1.0
            );
            double separation = 1.0
               - Math.pow(1.0 - burstT, 3.0);
            double pieceAlpha = scatterProgress <= 0.78
               ? 1.0
               : Math.max(
                  0.0,
                  (1.0 - scatterProgress) / 0.22
               );
            this.renderSplitModel(matrixStack, separation, pieceAlpha, riftElapsed / 1000.0);
         }

         if (elapsed >= totalDuration) {
            this.finishEffects();
            this.finishFirework();
            return true;
         } else {
            return false;
         }
      }

      private void renderSplitModel(PoseStack matrixStack, double separation, double alpha, double splitElapsedSeconds) {
         this.modelPlayer
            .renderPieces(
               matrixStack,
               KillEffect.this.executeModelFill,
               KillEffect.this.executeModelLine,
               Mth.clamp(alpha, 0.0, 1.0),
               0.0,
               1.0,
               0.0,
               separation,
               KillEffect.this.executeSplitAngle.getValue(),
               KillEffect.this.executeSplitLength.getValue(),
               splitElapsedSeconds,
               this.groundDrop
            );
      }

      private void finishEffects() {
         if (!this.effectsCompleted && !KillEffect.nullCheck()) {
            this.effectsCompleted = true;
            if (KillEffect.this.executeSound.getValue()) {
               Wrapper.mc
                  .level
                  .playSound(
                     Wrapper.mc.player,
                     this.center.x,
                     this.center.y,
                     this.center.z,
                     SoundEvents.PLAYER_ATTACK_SWEEP,
                     SoundSource.PLAYERS,
                     2.0F,
                     0.75F
                  );
            }
         }
      }

      private void finishFirework() {
         if (!this.fireworkCompleted && !KillEffect.nullCheck()) {
            this.fireworkCompleted = true;
            KillEffect.this.queueFirework(this.snapshot.getX(), this.snapshot.getY(), this.snapshot.getZ());
         }
      }
   }

   private enum ExecutionStyle {
      Rift,
      SkyBeam;
   }

   private enum MagicStyle {
      Arcane,
      HexSeal,
      Astral,
      RuneWheel;
   }

   private static class PendingFirework {
      private final double x;
      private final double y;
      private final double z;
      private final FireworkExplosion explosion;

      private PendingFirework(double x, double y, double z, FireworkExplosion explosion) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.explosion = explosion;
      }
   }

   private class PopLightning {
      private final LightningBolt entity;
      private final Timer timer = new Timer();

      private PopLightning(LightningBolt entity) {
         this.entity = entity;
         this.timer.reset();
      }

      private boolean isExpired() {
         return this.timer.passedMs((long)KillEffect.this.popDuration.getValue());
      }
   }

   private class PopMarker {
      private final UUID playerId;
      private int popCount = 1;
      private int chainPops = 1;
      private long cycleStartedAt = System.currentTimeMillis();
      private long lastPopAt = this.cycleStartedAt;
      private long pulseStartedAt = this.cycleStartedAt;
      private double rotationSeed;
      private double currentHeight;
      private double targetHeight;
      private Vec3 lastPosition;
      private long lastParticleAt;
      private long lastRenderAt;

      private PopMarker(Player player, int totalPops) {
         this.playerId = player.getUUID();
         this.rotationSeed = totalPops * 0.31;
         this.currentHeight = this.initialHeight();
         this.targetHeight = this.currentHeight;
         this.lastPosition = player.position().add(0.0, this.currentHeight, 0.0);
      }

      private void registerPop(int totalPops, Player player) {
         long now = System.currentTimeMillis();
         double window = Math.max(1.0, KillEffect.this.popMarkerDuration.getValue() * 1000.0);
         if (now - this.lastPopAt >= window) {
            this.cycleStartedAt = now;
            this.chainPops = 1;
            this.popCount = 1;
            this.rotationSeed = totalPops * 0.31;
            this.currentHeight = this.initialHeight();
         } else {
            this.chainPops++;
            this.popCount = this.chainPops;
         }

         this.lastPopAt = now;
         this.pulseStartedAt = now;
         this.targetHeight = this.calculateTargetHeight();
         this.currentHeight = Math.min(this.currentHeight, Math.max(0.1, KillEffect.this.skyArrayHeight.getValue()));
         this.lastPosition = new Vec3(player.getX(), player.getY() + this.currentHeight, player.getZ());
      }

      private double initialHeight() {
         return Math.min(KillEffect.this.popStartHeight.getValue(), Math.max(0.1, KillEffect.this.skyArrayHeight.getValue()));
      }

      private double calculateTargetHeight() {
         double finalHeight = Math.max(0.1, KillEffect.this.skyArrayHeight.getValue());
         return Math.min(finalHeight, this.initialHeight() + Math.max(0, this.chainPops - 1) * KillEffect.this.popRisePerPop.getValue());
      }

      private boolean render(PoseStack matrixStack) {
         if (!KillEffect.nullCheck() && KillEffect.this.popMarker.getValue()) {
            long now = System.currentTimeMillis();
            double duration = Math.max(
               1.0, KillEffect.this.popMarkerDuration.getValue() * 1000.0
            );
            double idleProgress = Mth.clamp((now - this.lastPopAt) / duration, 0.0, 1.0);
            if (idleProgress >= 1.0) {
               return true;
            }

            double lifeProgress = Mth.clamp((now - this.cycleStartedAt) / duration, 0.0, 1.0);
            double deltaSeconds = this.lastRenderAt == 0L
               ? 0.0
               : Math.min(0.1, (now - this.lastRenderAt) / 1000.0);
            this.lastRenderAt = now;
            this.targetHeight = this.calculateTargetHeight();
            double maxMove = KillEffect.this.popRiseSpeed.getValue() * deltaSeconds;
            if (this.currentHeight < this.targetHeight) {
               this.currentHeight = Math.min(this.targetHeight, this.currentHeight + maxMove);
            } else if (this.currentHeight > this.targetHeight) {
               this.currentHeight = Math.max(this.targetHeight, this.currentHeight - maxMove);
            }

            for (Player player : Wrapper.mc.level.players()) {
               if (player.getUUID().equals(this.playerId)) {
                  this.lastPosition = player.position().add(0.0, this.currentHeight, 0.0);
                  break;
               }
            }

            double appear = Mth.clamp(
               lifeProgress / 0.14, 0.0, 1.0
            );
            double fade = idleProgress <= 0.88
               ? 1.0
               : (1.0 - idleProgress) / 0.12;
            double bob = Math.sin((now - this.cycleStartedAt) * 0.004) * 0.055;
            double pulse = 1.0
               + Math.max(
                     0.0,
                     1.0 - (now - this.pulseStartedAt) / 260.0
                  )
                  * 0.12;
            double scale = KillEffect.this.popMarkerScale.getValue()
               * (
                  0.62
                     + 0.38
                        * (
                           1.0
                              - Math.pow(1.0 - appear, 3.0)
                        )
               )
               * pulse;
            int alpha = Mth.clamp((int)(255.0 * fade), 0, 255);
            Color configured = KillEffect.this.popMarkerGlow.getValue();
            Color glow = new Color(configured.getRed(), configured.getGreen(), configured.getBlue(), configured.getAlpha());
            Vec3 renderPos = this.lastPosition.add(0.0, bob, 0.0);
            double rotation = this.rotationAt(now);
            double remaining = 1.0 - idleProgress;
            KillEffect.this.renderPopMarkerRune(matrixStack, renderPos, rotation, remaining, appear, fade, scale, glow);
            if (now - this.lastParticleAt >= 80L) {
               this.lastParticleAt = now;
               double radius = 0.65 * scale;
               double headAngle = rotation + 6.283185307179586 * remaining;
               Wrapper.mc
                  .level
                  .addParticle(
                     ParticleTypes.END_ROD,
                     renderPos.x + Math.cos(headAngle) * radius * 1.08,
                     renderPos.y + 0.05,
                     renderPos.z + Math.sin(headAngle) * radius * 1.08,
                     0.0,
                     0.006,
                     0.0
                  );

               for (int i = 0; i < 3; i++) {
                  double angle = rotation + 6.283185307179586 * (i / 3.0);
                  Wrapper.mc
                     .level
                     .addParticle(
                        ParticleTypes.ELECTRIC_SPARK,
                        renderPos.x + Math.cos(angle) * radius * 0.72,
                        renderPos.y,
                        renderPos.z + Math.sin(angle) * radius * 0.72,
                        0.0,
                        0.002,
                        0.0
                     );
               }
            }

            String label = "POP ×" + this.popCount;
            if (SkijaGlowRenderer.isAvailable()) {
               Identifier texture = SkijaGlowRenderer.createCriticalDamageTexture(label, glow);
               if (SkijaGlowRenderer.isTextureReady(texture)) {
                  KillEffect.this.drawBillboardTexture(
                     matrixStack,
                     texture,
                     renderPos.add(0.0, 0.22 * scale, 0.0),
                     0.3 * scale,
                     alpha / 255.0F
                  );
                  return false;
               }
            }

            Render3DUtil.drawText3D(
               "♛ " + label,
               renderPos.add(0.0, 0.22 * scale, 0.0),
               new Color(255, 255, 255, alpha).getRGB()
            );
            return false;
         } else {
            return true;
         }
      }

      private double rotationAt(long now) {
         return (now - this.cycleStartedAt) * 0.0022 + this.rotationSeed;
      }
   }

   private static class RecentCrystalAttack {
      private final Vec3 pos;
      private final long time;

      private RecentCrystalAttack(Vec3 pos, long time) {
         this.pos = pos;
         this.time = time;
      }
   }

   private class SkyExecution {
      private final UUID playerId;
      private final CopyPlayerEntity snapshot;
      private final ModelPlayer modelPlayer;
      private final Vec3 center;
      private final Vec3 arrayCenter;
      private final Vec3 transitionStart;
      private final double rotationOffset;
      private final double startFormation;
      private final double groundDrop;
      private final long startedAt = System.currentTimeMillis();
      private long lastParticleAt;
      private boolean chargeStarted;
      private boolean beamStarted;
      private boolean impactStarted;
      private boolean effectsCompleted;
      private boolean fireworkCompleted;

      private SkyExecution(UUID playerId, CopyPlayerEntity snapshot, KillEffect.PopMarker popTransition) {
         this.playerId = playerId;
         this.snapshot = snapshot;
         this.modelPlayer = new ModelPlayer(snapshot);
         this.center = snapshot.position()
            .add(0.0, snapshot.getBbHeight() * 0.5, 0.0);
         this.arrayCenter = new Vec3(snapshot.getX(), snapshot.getY() + KillEffect.this.skyArrayHeight.getValue(), snapshot.getZ());
         this.transitionStart = popTransition == null ? null : popTransition.lastPosition;
         this.rotationOffset = popTransition == null ? 0.0 : popTransition.rotationAt(this.startedAt);
         this.startFormation = popTransition == null
            ? 0.0
            : Mth.clamp(
               0.65
                  * KillEffect.this.popMarkerScale.getValue()
                  / Math.max(0.1, KillEffect.this.skyArrayRadius.getValue()),
               0.06,
               0.38
            );
         this.groundDrop = KillEffect.this.computeGroundDrop(snapshot.position());
      }

      private boolean render(PoseStack matrixStack) {
         if (KillEffect.nullCheck()) {
            return true;
         }

         long now = System.currentTimeMillis();
         double elapsed = now - this.startedAt;
         double chargeDuration = Math.max(1.0, KillEffect.this.skyChargeDuration.getValue());
         double beamDuration = Math.max(1.0, KillEffect.this.skyBeamDuration.getValue());
         double fallDuration = Math.min(240.0, beamDuration * 0.32);
         double scatterDuration = KillEffect.this.executeScatterDuration.getValue() * 1000.0;
         double beamElapsed = elapsed - chargeDuration;
         double scatterElapsed = beamElapsed - fallDuration;
         double totalDuration = chargeDuration + Math.max(beamDuration, fallDuration + scatterDuration);
         if (!this.chargeStarted) {
            this.chargeStarted = true;
            KillEffect.this.playExecuteSound(KillEffect.EXECUTE_CHARGE_SOUND, this.transitionStart == null ? this.arrayCenter : this.transitionStart, 0.85F);
         }

         double arrayFade = beamElapsed <= 0.0
            ? 1.0
            : Math.max(0.0, 1.0 - beamElapsed / beamDuration);
         double growth = Mth.clamp(
            elapsed / Math.max(1.0, chargeDuration * 0.58),
            0.0,
            1.0
         );
         double formation = this.startFormation + (1.0 - this.startFormation) * growth;
         double lift = Mth.clamp(
            elapsed / Math.max(1.0, chargeDuration * 0.46),
            0.0,
            1.0
         );
         lift = lift * lift * (3.0 - 2.0 * lift);
         Vec3 currentArrayCenter = this.transitionStart == null ? this.arrayCenter : this.transitionStart.lerp(this.arrayCenter, lift);
         double arrayRotation = this.rotationOffset + elapsed * 0.0018;
         if (elapsed < chargeDuration + beamDuration) {
            KillEffect.this.renderMagicArray(matrixStack, currentArrayCenter, arrayRotation, formation, arrayFade);
         }

         if (elapsed < chargeDuration + beamDuration && now - this.lastParticleAt >= 80L) {
            this.lastParticleAt = now;
            KillEffect.this.spawnMagicArrayParticles(currentArrayCenter, arrayRotation, formation, arrayFade);
         }

         if (beamElapsed < fallDuration) {
            this.modelPlayer
               .render(
                  matrixStack,
                  KillEffect.this.executeModelFill,
                  KillEffect.this.executeModelLine,
                  1.0,
                  0.0,
                  1.0,
                  0.0,
                  true,
                  false
               );
         }

         if (beamElapsed >= 0.0) {
            if (!this.beamStarted) {
               this.beamStarted = true;
               if (KillEffect.this.executeSound.getValue()) {
                  Wrapper.mc
                     .level
                     .playSound(
                        Wrapper.mc.player,
                        this.arrayCenter.x,
                        this.arrayCenter.y,
                        this.arrayCenter.z,
                        SoundEvents.BEACON_POWER_SELECT,
                        SoundSource.PLAYERS,
                        1.7F,
                        1.35F
                     );
               }
            }

            double beamProgress = Mth.clamp(beamElapsed / beamDuration, 0.0, 1.0);
            double fadeT = Mth.clamp(
               (beamProgress - 0.72) / 0.28,
               0.0,
               1.0
            );
            double beamAlpha = 1.0
               - fadeT * fadeT * (3.0 - 2.0 * fadeT);
            KillEffect.this.renderSkyBeam(matrixStack, this.center, this.arrayCenter.y, beamProgress, beamAlpha);
         }

         if (scatterElapsed >= 0.0 && !this.impactStarted) {
            this.impactStarted = true;
            KillEffect.this.playExecuteSound(KillEffect.EXECUTE_FINAL_STRIKE_SOUND, this.center, 1.15F);
            KillEffect.this.spawnBeamImpactParticles(this.center, this.arrayCenter);

            for (int i = 0; i < KillEffect.this.factor.getValueInt(); i++) {
               KillEffect.this.playKillEffects(this.snapshot);
            }
         }

         if (scatterElapsed >= 0.0 && scatterElapsed < scatterDuration) {
            double scatterProgress = Mth.clamp(scatterElapsed / scatterDuration, 0.0, 1.0);
            double burstT = Mth.clamp(
               scatterElapsed / 240.0, 0.0, 1.0
            );
            double separation = 1.0
               - Math.pow(1.0 - burstT, 3.0);
            double pieceAlpha = scatterProgress <= 0.78
               ? 1.0
               : Math.max(
                  0.0,
                  (1.0 - scatterProgress) / 0.22
               );
            this.modelPlayer
               .renderPieces(
                  matrixStack,
                  KillEffect.this.executeModelFill,
                  KillEffect.this.executeModelLine,
                  Mth.clamp(pieceAlpha, 0.0, 1.0),
                  0.0,
                  1.0,
                  0.0,
                  separation,
                  KillEffect.this.executeSplitAngle.getValue(),
                  KillEffect.this.executeSplitLength.getValue(),
                  scatterElapsed / 1000.0,
                  this.groundDrop
               );
         }

         if (elapsed >= totalDuration) {
            this.finishEffects();
            this.finishFirework();
            return true;
         } else {
            return false;
         }
      }

      private void finishEffects() {
         if (!this.effectsCompleted && !KillEffect.nullCheck()) {
            this.effectsCompleted = true;
            if (KillEffect.this.executeSound.getValue()) {
               Wrapper.mc
                  .level
                  .playSound(
                     Wrapper.mc.player,
                     this.center.x,
                     this.center.y,
                     this.center.z,
                     SoundEvents.BEACON_DEACTIVATE,
                     SoundSource.PLAYERS,
                     0.9F,
                     1.55F
                  );
            }
         }
      }

      private void finishFirework() {
         if (!this.fireworkCompleted && !KillEffect.nullCheck()) {
            this.fireworkCompleted = true;
            KillEffect.this.queueFirework(this.snapshot.getX(), this.snapshot.getY(), this.snapshot.getZ());
         }
      }
   }

   private class TotemSlash {
      private final Vec3 center;
      private final double angleDegrees;
      private final long startedAt = System.currentTimeMillis();

      private TotemSlash(Vec3 center, double angleDegrees) {
         this.center = center;
         this.angleDegrees = angleDegrees;
      }

      private boolean render(PoseStack matrixStack) {
         if (KillEffect.nullCheck()) {
            return true;
         }

         double duration = Math.max(1.0, KillEffect.this.totemSlashDuration.getValue());
         double progress = Mth.clamp(
            (System.currentTimeMillis() - this.startedAt) / duration, 0.0, 1.0
         );
         if (progress >= 1.0) {
            return true;
         }

         double revealProgress = Mth.clamp(
            progress / 0.32, 0.0, 1.0
         );
         double reveal = 1.0
            - Math.pow(1.0 - revealProgress, 4.0);
         double alpha = progress <= 0.58
            ? 1.0
            : Math.max(0.0, (1.0 - progress) / 0.42);
         KillEffect.this.drawSlashBlade(
            matrixStack,
            this.center,
            reveal,
            alpha,
            KillEffect.this.totemSlashLength.getValue(),
            this.angleDegrees,
            KillEffect.this.totemSlashWidth.getValue(),
            KillEffect.this.totemSlashColor.getValue()
         );
         return false;
      }
   }
}

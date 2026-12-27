package Evelyn.visual.module;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.Render2DEvent;
import Evelyn.client.api.events.impl.Render3DEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.hud.ArrayListHud;
import Evelyn.client.mod.modules.impl.hud.CircularStatusHud;
import Evelyn.client.mod.modules.impl.hud.CoordsHud;
import Evelyn.client.mod.modules.impl.hud.DFTitle;
import Evelyn.client.mod.modules.impl.hud.FPSHud;
import Evelyn.client.mod.modules.impl.hud.MiniMap;
import Evelyn.client.mod.modules.impl.hud.NotificationHud;
import Evelyn.client.mod.modules.impl.hud.PlayerInfo;
import Evelyn.client.mod.modules.impl.hud.PotionHud;
import Evelyn.client.mod.modules.impl.hud.ServerInfoHud;
import Evelyn.client.mod.modules.impl.hud.WaterMarkHud;
import Evelyn.client.mod.modules.impl.misc.ShulkerViewer;
import Evelyn.client.mod.modules.impl.render.Ambience;
import Evelyn.client.mod.modules.impl.render.AmbientParticles;
import Evelyn.client.mod.modules.impl.render.BlockHit;
import Evelyn.client.mod.modules.impl.render.CrystalChams;
import Evelyn.client.mod.modules.impl.render.DeadESP;
import Evelyn.client.mod.modules.impl.render.ESP2D;
import Evelyn.client.mod.modules.impl.render.Halo;
import Evelyn.client.mod.modules.impl.render.JumpCircles;
import Evelyn.client.mod.modules.impl.render.ModelModify;
import Evelyn.client.mod.modules.impl.render.PlayerTrail;
import Evelyn.client.mod.modules.impl.render.Predictions;
import Evelyn.client.mod.modules.impl.render.Zoom;
import Evelyn.visual.Setsuna;
import Evelyn.visual.ui.hud.LegacyHudModule;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import Evelyn.client.mod.modules.impl.client.AntiCheat;
import Evelyn.client.mod.modules.impl.client.Fonts;
import Evelyn.client.mod.modules.impl.client.MusicPlayer;
import Evelyn.client.mod.modules.impl.client.Skin;
import Evelyn.client.mod.modules.impl.combat.AimPearl;
import Evelyn.client.mod.modules.impl.combat.AntiAntiBurrow;
import Evelyn.client.mod.modules.impl.combat.AntiRegear;
import Evelyn.client.mod.modules.impl.combat.Aura;
import Evelyn.client.mod.modules.impl.combat.AuraPlus;
import Evelyn.client.mod.modules.impl.combat.AutoAnchor;
import Evelyn.client.mod.modules.impl.combat.AutoArrow;
import Evelyn.client.mod.modules.impl.combat.AutoCev;
import Evelyn.client.mod.modules.impl.combat.AutoPush;
import Evelyn.client.mod.modules.impl.combat.AutoRegear;
import Evelyn.client.mod.modules.impl.combat.AutoTrap;
import Evelyn.client.mod.modules.impl.combat.AutoWeb;
import Evelyn.client.mod.modules.impl.combat.Burrow;
import Evelyn.client.mod.modules.impl.combat.Criticals;
import Evelyn.client.mod.modules.impl.combat.CrossbowAim;
import Evelyn.client.mod.modules.impl.combat.CrystalBot;
import Evelyn.client.mod.modules.impl.combat.CrystalBotPlus;
import Evelyn.client.mod.modules.impl.combat.Follower;
import Evelyn.client.mod.modules.impl.combat.HoleKick;
import Evelyn.client.mod.modules.impl.combat.MaceGodPlus;
import Evelyn.client.mod.modules.impl.combat.Offhand;
import Evelyn.client.mod.modules.impl.combat.PistonCrystal;
import Evelyn.client.mod.modules.impl.combat.PistonCrystalPlus;
import Evelyn.client.mod.modules.impl.combat.SelfTrap;
import Evelyn.client.mod.modules.impl.combat.SpearAura;
import Evelyn.client.mod.modules.impl.combat.Surround;
import Evelyn.client.mod.modules.impl.combat.TimerMace;
import Evelyn.client.mod.modules.impl.combat.TimerSpear;
import Evelyn.client.mod.modules.impl.exploit.Blink;
import Evelyn.client.mod.modules.impl.exploit.BowBomb;
import Evelyn.client.mod.modules.impl.exploit.ChunkESP;
import Evelyn.client.mod.modules.impl.exploit.Clip;
import Evelyn.client.mod.modules.impl.exploit.MaceAura;
import Evelyn.client.mod.modules.impl.exploit.MaceSpoof;
import Evelyn.client.mod.modules.impl.exploit.MaceSpoofPlus;
import Evelyn.client.mod.modules.impl.exploit.PacketShield;
import Evelyn.client.mod.modules.impl.exploit.Phase;
import Evelyn.client.mod.modules.impl.exploit.PingSpoof;
import Evelyn.client.mod.modules.impl.exploit.SkinFlicker;
import Evelyn.client.mod.modules.impl.exploit.TeleportLogger;
import Evelyn.client.mod.modules.impl.exploit.ThirtyTwoKMace;
import Evelyn.client.mod.modules.impl.exploit.XCarry;
import Evelyn.client.mod.modules.impl.misc.AutoEZ;
import Evelyn.client.mod.modules.impl.misc.AutoExplain;
import Evelyn.client.mod.modules.impl.misc.AutoReconnect;
import Evelyn.client.mod.modules.impl.misc.AutoSignIn;
import Evelyn.client.mod.modules.impl.misc.BetterHurt;
import Evelyn.client.mod.modules.impl.misc.Bot;
import Evelyn.client.mod.modules.impl.misc.FakePlayer;
import Evelyn.client.mod.modules.impl.misc.JoinKill;
import Evelyn.client.mod.modules.impl.misc.KillEffect;
import Evelyn.client.mod.modules.impl.misc.KillLaugh;
import Evelyn.client.mod.modules.impl.misc.Notebot;
import Evelyn.client.mod.modules.impl.misc.PearlRun;
import Evelyn.client.mod.modules.impl.misc.Punctuation;
import Evelyn.client.mod.modules.impl.misc.Spammer;
import Evelyn.client.mod.modules.impl.movement.AccelerationModule;
import Evelyn.client.mod.modules.impl.movement.BlockStrafe;
import Evelyn.client.mod.modules.impl.movement.ElytraFlight;
import Evelyn.client.mod.modules.impl.movement.ElytraFlightPlus;
import Evelyn.client.mod.modules.impl.movement.FastFall;
import Evelyn.client.mod.modules.impl.movement.FastMoveatAi;
import Evelyn.client.mod.modules.impl.movement.FastWeb;
import Evelyn.client.mod.modules.impl.movement.Fly;
import Evelyn.client.mod.modules.impl.movement.HoleSnap;
import Evelyn.client.mod.modules.impl.movement.NetherAutoFlight;
import Evelyn.client.mod.modules.impl.movement.NoSlow;
import Evelyn.client.mod.modules.impl.movement.Scaffold;
import Evelyn.client.mod.modules.impl.movement.Speed;
import Evelyn.client.mod.modules.impl.movement.Sprint;
import Evelyn.client.mod.modules.impl.movement.Step;
import Evelyn.client.mod.modules.impl.movement.VClip;
import Evelyn.client.mod.modules.impl.movement.Velocity;
import Evelyn.client.mod.modules.impl.movement.WindLongJump;
import Evelyn.client.mod.modules.impl.player.AutoArmor;
import Evelyn.client.mod.modules.impl.player.AutoBuilder;
import Evelyn.client.mod.modules.impl.player.AutoKouZi;
import Evelyn.client.mod.modules.impl.player.AutoPot;
import Evelyn.client.mod.modules.impl.player.BuildClear;
import Evelyn.client.mod.modules.impl.player.ContainerDump;
import Evelyn.client.mod.modules.impl.player.DimensionalSupply;
import Evelyn.client.mod.modules.impl.player.LitematicaPrinter;
import Evelyn.client.mod.modules.impl.player.NoFall;
import Evelyn.client.mod.modules.impl.player.SpeedMine;
import Evelyn.client.mod.modules.impl.render.KnifeSkin;
import Evelyn.client.mod.modules.impl.render.MapDrawerModule;
import static Evelyn.client.mod.modules.Module.Category.HUD;

/** Explicit offline registry: no legacy core, background scanner, or remote services. */
public final class LocalVisualModules {
   private static List<Evelyn.visual.module.Module> adapters;
   private static List<Module> installed = List.of();

   private LocalVisualModules() {
   }

   static synchronized List<Evelyn.visual.module.Module> install() {
      if (adapters != null) {
         return adapters;
      }

      OfflineModuleServices.initialize();
      List<Module> modules = new ArrayList<>();
      List<Evelyn.visual.module.Module> ui = new ArrayList<>();
      Registrar register = (name, factory) -> {
         try {
            Module module = factory.get();
            if (!name.equals(module.getName())) {
               throw new IllegalStateException("Expected " + name + ", got " + module.getName());
            }
            Evelyn.visual.module.Module adapter = module.getCategory() == HUD && module instanceof HudElement element
               ? new LegacyHudModule(module, element, true)
               : new FlowerModuleAdapter(module);
            modules.add(module);
            ui.add(adapter);
         } catch (RuntimeException | LinkageError ex) {
            Setsuna.LOGGER.error("Could not load offline module {}", name, ex);
         }
      };

      // Client settings and local interface behavior.
      register.add("Colors", Evelyn.client.mod.modules.impl.client.Colors::new);
      register.add("ClientSetting", Evelyn.client.mod.modules.impl.client.ClientSetting::new);
      register.add("CNInputFix", Evelyn.client.mod.modules.impl.client.CNInputFix::new);
      register.add("ChatAppend", Evelyn.client.mod.modules.impl.misc.ChatAppend::new);
      register.add("ChatInfo", Evelyn.client.mod.modules.impl.misc.ChatInfo::new);
      register.add("ChatPrefix", Evelyn.client.mod.modules.impl.misc.ChatPrefix::new);
      register.add("ExtraTab", Evelyn.client.mod.modules.impl.misc.ExtraTab::new);
      register.add("NoSound", Evelyn.client.mod.modules.impl.misc.NoSound::new);
      register.add("ShulkerViewer", ShulkerViewer::new);
      register.add("FreeLook", Evelyn.client.mod.modules.impl.player.FreeLook::new);
      register.add("Yaw", Evelyn.client.mod.modules.impl.player.Yaw::new);

      register.add("Items", Evelyn.client.mod.modules.impl.client.ItemsModule::new);
      register.add("StreamerMode", Evelyn.client.mod.modules.impl.client.StreamerMode::new);
      register.add("Friend", Evelyn.client.mod.modules.impl.misc.Friend::new);
      register.add("Dog", Evelyn.client.mod.modules.impl.misc.Dog::new);
      register.add("PlayerNotify", Evelyn.client.mod.modules.impl.misc.PlayerNotify::new);
      register.add("Tips", Evelyn.client.mod.modules.impl.misc.Tips::new);
      register.add("KillTitle", Evelyn.client.mod.modules.impl.misc.KillTitle::new);
      register.add("TotemMiss", Evelyn.client.mod.modules.impl.misc.TotemMiss::new);
      register.add("AntiEffects", Evelyn.client.mod.modules.impl.player.AntiEffects::new);
      register.add("Freecam", Evelyn.client.mod.modules.impl.player.Freecam::new);
      register.add("Replenish", Evelyn.client.mod.modules.impl.player.Replenish::new);
      register.add("Sorter", Evelyn.client.mod.modules.impl.player.Sorter::new);
      register.add("AutoWalk", Evelyn.client.mod.modules.impl.movement.AutoWalk::new);
      register.add("NoJumpDelay", Evelyn.client.mod.modules.impl.movement.NoJumpDelay::new);

      // World visuals and first-person presentation.
      register.add("Ambience", Ambience::new);
      register.add("AmbientParticles", AmbientParticles::new);
      register.add("BlockHit", BlockHit::new);
      register.add("Camera", Evelyn.client.mod.modules.impl.render.CameraModule::new);
      register.add("Crosshair", Evelyn.client.mod.modules.impl.render.Crosshair::new);
      register.add("CrystalChams", CrystalChams::new);
      register.add("CrystalModel", Evelyn.client.mod.modules.impl.render.CrystalModel::new);
      register.add("DeadESP", DeadESP::new);
      register.add("ESP2D", ESP2D::new);
      register.add("Halo", Halo::new);
      register.add("HighLight", Evelyn.client.mod.modules.impl.render.HighLight::new);
      register.add("JumpCircles", JumpCircles::new);
      register.add("ModelModify", ModelModify::new);
      register.add("NoRender", Evelyn.client.mod.modules.impl.render.NoRender::new);
      register.add("PlayerTrail", PlayerTrail::new);
      register.add("Predictions", Predictions::new);
      register.add("Skybox", Evelyn.client.mod.modules.impl.render.skybox.Skybox::new);
      register.add("TotemParticle", Evelyn.client.mod.modules.impl.render.TotemParticle::new);
      register.add("Tracers", Evelyn.client.mod.modules.impl.render.Tracers::new);
      register.add("Trajectories", Evelyn.client.mod.modules.impl.render.Trajectories::new);
      register.add("ViewModel", Evelyn.client.mod.modules.impl.render.ViewModel::new);
      register.add("Xray", Evelyn.client.mod.modules.impl.render.Xray::new);
      register.add("Zoom", Zoom::new);

      register.add("ArrowRender", Evelyn.client.mod.modules.impl.render.ArrowRender::new);
      register.add("BreakESP", Evelyn.client.mod.modules.impl.render.BreakESP::new);
      register.add("Chams", Evelyn.client.mod.modules.impl.render.Chams::new);
      register.add("DamageNumbers", Evelyn.client.mod.modules.impl.render.DamageNumbers::new);
      register.add("ESP", Evelyn.client.mod.modules.impl.render.ESP::new);
      register.add("FrameInterp", Evelyn.client.mod.modules.impl.render.FrameInterp::new);
      register.add("HoleESP", Evelyn.client.mod.modules.impl.render.HoleESP::new);
      register.add("LogoutSpots", Evelyn.client.mod.modules.impl.render.LogoutSpots::new);
      register.add("NameTags", Evelyn.client.mod.modules.impl.render.NameTags::new);
      register.add("PhaseESP", Evelyn.client.mod.modules.impl.render.PhaseESP::new);
      register.add("PlaceRender", () -> new Evelyn.client.mod.modules.impl.render.PlaceRender(false));
      register.add("PopChams", Evelyn.client.mod.modules.impl.render.PopChams::new);
      register.add("PopHologram", Evelyn.client.mod.modules.impl.render.PopHologram::new);
      register.add("RiftEffect", Evelyn.client.mod.modules.impl.render.RiftEffect::new);
      register.add("Shader", Evelyn.client.mod.modules.impl.render.ShaderModule::new);

      // Legacy HUDs with real draw/drag implementations.
      register.add("Armor", Evelyn.client.mod.modules.impl.hud.Armor::new);
      register.add("BackpackContents", Evelyn.client.mod.modules.impl.hud.BackpackContents::new);
      register.add("ChatPosition", Evelyn.client.mod.modules.impl.hud.ChatPosition::new);
      register.add("CircularStatus", CircularStatusHud::new);
      register.add("Coords", CoordsHud::new);
      register.add("DFHealth", Evelyn.client.mod.modules.impl.hud.DFHealth::new);
      register.add("DFHungerBar", Evelyn.client.mod.modules.impl.hud.DFHungerBar::new);
      register.add("DFTitle", DFTitle::new);
      register.add("DFWeapon", Evelyn.client.mod.modules.impl.hud.DFWeapon::new);
      register.add("Direction", Evelyn.client.mod.modules.impl.hud.Direction::new);
      register.add("FPS", FPSHud::new);
      register.add("Map", MiniMap::new);
      register.add("Notification", NotificationHud::new);
      register.add("Ping", Evelyn.client.mod.modules.impl.hud.Ping::new);
      register.add("PlayerInfo", PlayerInfo::new);
      register.add("PlayerModel", Evelyn.client.mod.modules.impl.hud.PlayerModel::new);
      register.add("Potions", PotionHud::new);
      register.add("ServerInfo", ServerInfoHud::new);
      register.add("SpeedHud", Evelyn.client.mod.modules.impl.hud.SpeedHud::new);
      register.add("Time", Evelyn.client.mod.modules.impl.hud.Time::new);
      register.add("Totem", Evelyn.client.mod.modules.impl.hud.Totem::new);
      register.add("WaterMark", WaterMarkHud::new);
      register.add("Welcomer", Evelyn.client.mod.modules.impl.hud.Welcomer::new);

      register.add("AnimatedGif", Evelyn.client.mod.modules.impl.hud.GifHud::new);
      register.add("ArrayList", () -> new ArrayListHud(false));
      register.add("NoirLive2D", Evelyn.client.mod.modules.impl.hud.NoirLive2D::new);
      register.add("Packets", Evelyn.client.mod.modules.impl.hud.Packets::new);
      register.add("TextRadar", Evelyn.client.mod.modules.impl.hud.TextRadar::new);
      register.add("TPS", Evelyn.client.mod.modules.impl.hud.TPS::new);

      // Client modules restored from the legacy registry.
      register.add("AntiCheat", AntiCheat::new);
      register.add("Fonts", Fonts::new);
      register.add("HudEditor", Evelyn.client.mod.modules.impl.client.HudEditor::new);
      register.add("MusicPlayer", MusicPlayer::new);
      register.add("Skin", Skin::new);

      // Combat modules.
      register.add("AimPearl", AimPearl::new);
      register.add("AntiAntiBurrow", AntiAntiBurrow::new);
      register.add("AntiHCQ", Evelyn.client.mod.modules.impl.combat.AntiHCQ::new);
      register.add("AntiRegear", AntiRegear::new);
      register.add("Aura", Aura::new);
      register.add("Aura+", AuraPlus::new);
      register.add("AutoAnchor", AutoAnchor::new);
      register.add("AutoArrow", AutoArrow::new);
      register.add("AutoCev", AutoCev::new);
      register.add("AutoMend", Evelyn.client.mod.modules.impl.combat.AutoMend::new);
      register.add("AutoMine", Evelyn.client.mod.modules.impl.combat.AutoMine::new);
      register.add("AutoPush", AutoPush::new);
      register.add("AutoRegear", AutoRegear::new);
      register.add("AutoTrap", AutoTrap::new);
      register.add("AutoWeb", AutoWeb::new);
      register.add("Burrow", Burrow::new);
      register.add("Criticals", Criticals::new);
      register.add("CrossbowAim", CrossbowAim::new);
      register.add("CrystalAura", CrystalBot::new);
      register.add("CrystalBot+", CrystalBotPlus::new);
      register.add("Follower", Follower::new);
      register.add("HitBoost", Evelyn.client.mod.modules.impl.combat.HitBoost::new);
      register.add("HoleFiller", Evelyn.client.mod.modules.impl.combat.HoleFiller::new);
      register.add("HoleKick", HoleKick::new);
      register.add("Offhand", Offhand::new);
      register.add("PearlBlocker", Evelyn.client.mod.modules.impl.combat.PearlBlocker::new);
      register.add("PistonCrystal", PistonCrystal::new);
      register.add("PistonCrystalPlus", PistonCrystalPlus::new);
      register.add("Quiver", Evelyn.client.mod.modules.impl.combat.Quiver::new);
      register.add("SelfTrap", SelfTrap::new);
      register.add("Surround", Surround::new);

      // Miscellaneous and exploit modules.
      register.add("32KMace", ThirtyTwoKMace::new);
      register.add("AntiHunger", Evelyn.client.mod.modules.impl.exploit.AntiHunger::new);
      register.add("AntiMonkey", Evelyn.client.mod.modules.impl.misc.AntiMonkey::new);
      register.add("AntiPacket", Evelyn.client.mod.modules.impl.exploit.AntiPacket::new);
      register.add("AutoExplain", AutoExplain::new);
      register.add("AutoEZ", AutoEZ::new);
      register.add("AutoLog", Evelyn.client.mod.modules.impl.misc.AutoLog::new);
      register.add("AutoReconnect", AutoReconnect::new);
      register.add("AutoSignIn", AutoSignIn::new);
      register.add("BetterHurt", BetterHurt::new);
      register.add("Blink", Blink::new);
      register.add("Bot", Bot::new);
      register.add("BowBomb", BowBomb::new);
      register.add("BowSpam", Evelyn.client.mod.modules.impl.exploit.BowSpam::new);
      register.add("ChunkESP", ChunkESP::new);
      register.add("Clip", Clip::new);
      register.add("FakePlayer", FakePlayer::new);
      register.add("FlatMace", Evelyn.client.mod.modules.impl.movement.FlatMace::new);
      register.add("InfiniteTrident", Evelyn.client.mod.modules.impl.exploit.InfiniteTrident::new);
      register.add("InPlaceRespawn", Evelyn.client.mod.modules.impl.exploit.InPlaceRespawn::new);
      register.add("IRC", Evelyn.client.mod.modules.impl.misc.IRC::new);
      register.add("JoinKill", JoinKill::new);
      register.add("KillEffect", KillEffect::new);
      register.add("KillLaugh", KillLaugh::new);
      register.add("MaceAura", MaceAura::new);
      register.add("MaceGod", Evelyn.client.mod.modules.impl.combat.MaceGod::new);
      register.add("MaceGodPlus", MaceGodPlus::new);
      register.add("MaceSpoof", MaceSpoof::new);
      register.add("MaceSpoof+", MaceSpoofPlus::new);
      register.add("MissAlert", Evelyn.client.mod.modules.impl.misc.MissAlert::new);
      register.add("Notebot", Notebot::new);
      register.add("Nuker", Evelyn.client.mod.modules.impl.misc.Nuker::new);
      register.add("PacketLogger", Evelyn.client.mod.modules.impl.misc.PacketLogger::new);
      register.add("PacketShield", PacketShield::new);
      register.add("PearlRun", PearlRun::new);
      register.add("Phase", Phase::new);
      register.add("PingSpoof", PingSpoof::new);
      register.add("Punctuation", Punctuation::new);
      register.add("SkinFlicker", SkinFlicker::new);
      register.add("Spammer", Spammer::new);
      register.add("SpearAura", SpearAura::new);
      register.add("SpearLongJump", Evelyn.client.mod.modules.impl.movement.SpearLongJump::new);
      register.add("TeleportLogger", TeleportLogger::new);
      register.add("TimerMace", TimerMace::new);
      register.add("TimerSpear", TimerSpear::new);
      register.add("XCarry", XCarry::new);

      // Movement modules.
      register.add("Acceleration", AccelerationModule::new);
      register.add("AntiCobweb", Evelyn.client.mod.modules.impl.movement.AntiCobweb::new);
      register.add("AntiVoid", Evelyn.client.mod.modules.impl.movement.AntiVoid::new);
      register.add("BlockStrafe", BlockStrafe::new);
      register.add("BoatFly", Evelyn.client.mod.modules.impl.movement.BoatFly::new);
      register.add("BurstStrafe", Evelyn.client.mod.modules.impl.movement.BurstStrafe::new);
      register.add("CrawlHelper", Evelyn.client.mod.modules.impl.movement.CrawlHelper::new);
      register.add("ElytraFlight", ElytraFlight::new);
      register.add("ElytraFlight+", ElytraFlightPlus::new);
      register.add("FastFall", FastFall::new);
      register.add("FastMoveatAi", FastMoveatAi::new);
      register.add("FastWeb", FastWeb::new);
      register.add("Flatten", Evelyn.client.mod.modules.impl.movement.Flatten::new);
      register.add("Fly", Fly::new);
      register.add("HighJump", WindLongJump::new);
      register.add("HoleSnap", HoleSnap::new);
      register.add("MovementSync", Evelyn.client.mod.modules.impl.movement.MovementSync::new);
      register.add("NetherAutoFlight", NetherAutoFlight::new);
      register.add("NoSlow", NoSlow::new);
      register.add("Scaffold", Scaffold::new);
      register.add("Speed", Speed::new);
      register.add("Sprint", Sprint::new);
      register.add("Step", Step::new);
      register.add("Strafe", Evelyn.client.mod.modules.impl.movement.Strafe::new);
      register.add("StrafeSpeed", Evelyn.client.mod.modules.impl.movement.StrafeSpeed::new);
      register.add("SuperLongJump", Evelyn.client.mod.modules.impl.movement.SuperLongJump::new);
      register.add("VClip", VClip::new);
      register.add("Velocity", Velocity::new);
      register.add("WindTP", Evelyn.client.mod.modules.impl.movement.WindTP::new);

      // Player modules.
      register.add("AntiBaseKill", Evelyn.client.mod.modules.impl.player.AntiBaseKill::new);
      register.add("AutoArmor", AutoArmor::new);
      register.add("AutoBuilder", AutoBuilder::new);
      register.add("AutoEsu", AutoKouZi::new);
      register.add("AutoPearl", Evelyn.client.mod.modules.impl.player.AutoPearl::new);
      register.add("AutoPot", AutoPot::new);
      register.add("BuildClear", BuildClear::new);
      register.add("ContainerDump", ContainerDump::new);
      register.add("DimensionalSupply", DimensionalSupply::new);
      register.add("Driller", Evelyn.client.mod.modules.impl.player.Driller::new);
      register.add("InteractTweaks", Evelyn.client.mod.modules.impl.player.InteractTweaks::new);
      register.add("ItemAlert", Evelyn.client.mod.modules.impl.player.ItemAlert::new);
      register.add("LitematicaPrinter", LitematicaPrinter::new);
      register.add("NoFall", NoFall::new);
      register.add("PacketEat", Evelyn.client.mod.modules.impl.player.PacketEat::new);
      register.add("SpeedMine", SpeedMine::new);
      register.add("Timer", Evelyn.client.mod.modules.impl.player.TimerModule::new);

      // Remaining render modules.
      register.add("IrcChatHUD", Evelyn.client.mod.modules.impl.hud.IrcChatHUD::new);
      register.add("KnifeSkin", KnifeSkin::new);
      register.add("MapDrawer", MapDrawerModule::new);
      register.add("TargetESP", Evelyn.client.mod.modules.impl.render.TargetESP::new);

      installed = List.copyOf(modules);
      if (ArrayListHud.INSTANCE != null) {
         ArrayListHud.INSTANCE.trackModules(installed);
      }
      adapters = List.copyOf(ui);
      Setsuna.LOGGER.info("Loaded {} offline modules", installed.size());
      return adapters;
   }

   public static List<Module> modules() {
      return installed;
   }

   public static Module find(String name) {
      for (Module module : installed) {
         if (module.getName().equalsIgnoreCase(name)) {
            return module;
         }
      }

      return null;
   }

   public static void tick(Minecraft client) {
      if (FlowerClient.MODULE != null || adapters == null) {
         return;
      }
      OfflineModuleServices.tick(client);
      if (client.level != null && client.player != null && !client.isPaused()) {
         FlowerClient.EVENT_BUS.post(UpdateEvent.INSTANCE);
      }
   }

   static void connectionChanged(boolean joined) {
      for (Module module : installed) {
         if (module.isOn()) {
            try {
               if (joined) {
                  module.onLogin();
               } else {
                  module.onLogout();
               }
            } catch (RuntimeException ex) {
               Setsuna.LOGGER.warn("Offline module {} failed while {} world", module.getName(), joined ? "joining" : "leaving", ex);
            }
         }
      }
   }

   public static void render3D(PoseStack matrices, float tickDelta) {
      for (Module module : installed) {
         if (module.isOn()) {
            matrices.pushPose();
            try {
               module.onRender3D(matrices);
            } catch (RuntimeException ex) {
               Setsuna.LOGGER.warn("Local module {} failed to render", module.getName(), ex);
            } finally {
               matrices.popPose();
            }
         }
      }
      // Zoom's animation listener is already subscribed by its constructor.
      FlowerClient.EVENT_BUS.post(Render3DEvent.get(matrices, tickDelta));
   }

   public static void render2D(GuiGraphicsExtractor context, float tickDelta) {
      for (Module module : installed) {
         if (module.isOn()) {
            try {
               FlowerPortRuntime.renderModule(module, context, tickDelta);
            } catch (RuntimeException ex) {
               Setsuna.LOGGER.warn("Local module {} failed to render its HUD", module.getName(), ex);
            }
         }
      }
      FlowerClient.EVENT_BUS.post(Render2DEvent.get(context, tickDelta));
   }

   @FunctionalInterface
   private interface Registrar {
      void add(String name, Supplier<? extends Module> factory);
   }
}

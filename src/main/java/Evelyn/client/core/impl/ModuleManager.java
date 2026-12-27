package Evelyn.client.core.impl;

import Evelyn.api.core.impl.FontManager;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.Render2DEvent;
import Evelyn.client.api.events.impl.Render3DEvent;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.math.Easing;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.api.utils.render.TextUtil;
import Evelyn.client.features.SixModuleRegistry;
import Evelyn.client.features.construction.ConstructionRegistry;
import Evelyn.client.mod.Mod;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.AntiCheat;
import Evelyn.client.mod.modules.impl.client.ClickGui;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.client.mod.modules.impl.client.Fonts;
import Evelyn.client.mod.modules.impl.client.MusicPlayer;
import Evelyn.client.mod.modules.impl.client.Skin;
import Evelyn.client.mod.modules.impl.client.StreamerMode;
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
import Evelyn.client.mod.modules.impl.combat.AntiHCQ;
import Evelyn.client.mod.modules.impl.combat.HitBoost;
import Evelyn.client.mod.modules.impl.exploit.Blink;
import Evelyn.client.mod.modules.impl.exploit.BowBomb;
import Evelyn.client.mod.modules.impl.exploit.ChunkESP;
import Evelyn.client.mod.modules.impl.exploit.Clip;
import Evelyn.client.mod.modules.impl.exploit.MaceAura;
import Evelyn.client.mod.modules.impl.exploit.MaceSpoof;
import Evelyn.client.mod.modules.impl.exploit.MaceSpoofPlus;
import Evelyn.client.mod.modules.impl.exploit.Phase;
import Evelyn.client.mod.modules.impl.exploit.PingSpoof;
import Evelyn.client.mod.modules.impl.exploit.SkinFlicker;
import Evelyn.client.mod.modules.impl.exploit.TeleportLogger;
import Evelyn.client.mod.modules.impl.exploit.ThirtyTwoKMace;
import Evelyn.client.mod.modules.impl.exploit.XCarry;
import Evelyn.client.mod.modules.impl.hud.ArrayListHud;
import Evelyn.client.mod.modules.impl.hud.CircularStatusHud;
import Evelyn.client.mod.modules.impl.hud.CoordsHud;
import Evelyn.client.mod.modules.impl.hud.DFTitle;
import Evelyn.client.mod.modules.impl.hud.FPSHud;
import Evelyn.client.mod.modules.impl.hud.GifHud;
import Evelyn.client.mod.modules.impl.hud.MiniMap;
import Evelyn.client.mod.modules.impl.hud.NoirLive2D;
import Evelyn.client.mod.modules.impl.hud.NotificationHud;
import Evelyn.client.mod.modules.impl.hud.PlayerInfo;
import Evelyn.client.mod.modules.impl.hud.PotionHud;
import Evelyn.client.mod.modules.impl.hud.ServerInfoHud;
import Evelyn.client.mod.modules.impl.hud.WaterMarkHud;
import Evelyn.client.mod.modules.impl.hud.ChatPosition;
import Evelyn.client.mod.modules.impl.hud.PlayerModel;
import Evelyn.client.mod.modules.impl.hud.SpeedHud;
import Evelyn.client.mod.modules.impl.hud.TPS;
import Evelyn.client.mod.modules.impl.hud.Totem;
import Evelyn.client.mod.modules.impl.hud.Welcomer;
import Evelyn.client.mod.modules.impl.misc.AutoEZ;
import Evelyn.client.mod.modules.impl.misc.AutoExplain;
import Evelyn.client.mod.modules.impl.misc.AutoReconnect;
import Evelyn.client.mod.modules.impl.misc.BetterHurt;
import Evelyn.client.mod.modules.impl.misc.Bot;
import Evelyn.client.mod.modules.impl.misc.FakePlayer;
import Evelyn.client.mod.modules.impl.misc.KillEffect;
import Evelyn.client.mod.modules.impl.misc.KillLaugh;
import Evelyn.client.mod.modules.impl.misc.KillTitle;
import Evelyn.client.mod.modules.impl.misc.Notebot;
import Evelyn.client.mod.modules.impl.misc.PearlRun;
import Evelyn.client.mod.modules.impl.misc.Punctuation;
import Evelyn.client.mod.modules.impl.misc.ShulkerViewer;
import Evelyn.client.mod.modules.impl.misc.Spammer;
import Evelyn.client.mod.modules.impl.misc.TotemMiss;
import Evelyn.client.mod.modules.impl.misc.Dog;
import Evelyn.client.mod.modules.impl.misc.ExtraTab;
import Evelyn.client.mod.modules.impl.misc.Friend;
import Evelyn.client.mod.modules.impl.misc.IRC;
import Evelyn.client.mod.modules.impl.misc.PlayerNotify;
import Evelyn.client.mod.modules.impl.movement.AccelerationModule;
import Evelyn.client.mod.modules.impl.movement.AutoWalk;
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
import Evelyn.client.mod.modules.impl.player.AutoKouZi;
import Evelyn.client.mod.modules.impl.player.AutoPot;
import Evelyn.client.mod.modules.impl.player.ContainerDump;
import Evelyn.client.mod.modules.impl.player.LitematicaPrinter;
import Evelyn.client.mod.modules.impl.player.NoFall;
import Evelyn.client.mod.modules.impl.player.Replenish;
import Evelyn.client.mod.modules.impl.player.Sorter;
import Evelyn.client.mod.modules.impl.player.SpeedMine;
import Evelyn.client.mod.modules.impl.render.Ambience;
import Evelyn.client.mod.modules.impl.render.AmbientParticles;
import Evelyn.client.mod.modules.impl.render.ArrowRender;
import Evelyn.client.mod.modules.impl.render.BlockHit;
import Evelyn.client.mod.modules.impl.render.Chams;
import Evelyn.client.mod.modules.impl.render.DamageNumbers;
import Evelyn.client.mod.modules.impl.render.DeadESP;
import Evelyn.client.mod.modules.impl.render.ESP2D;
import Evelyn.client.mod.modules.impl.render.Halo;
import Evelyn.client.mod.modules.impl.render.HoleESP;
import Evelyn.client.mod.modules.impl.render.JumpCircles;
import Evelyn.client.mod.modules.impl.render.KnifeSkin;
import Evelyn.client.mod.modules.impl.render.MapDrawerModule;
import Evelyn.client.mod.modules.impl.render.ModelModify;
import Evelyn.client.mod.modules.impl.render.NameTags;
import Evelyn.client.mod.modules.impl.render.PhaseESP;
import Evelyn.client.mod.modules.impl.render.PlaceRender;
import Evelyn.client.mod.modules.impl.render.PlayerTrail;
import Evelyn.client.mod.modules.impl.render.PopChams;
import Evelyn.client.mod.modules.impl.render.PopHologram;
import Evelyn.client.mod.modules.impl.render.Predictions;
import Evelyn.client.mod.modules.impl.render.ShaderModule;
import Evelyn.client.mod.modules.impl.render.Zoom;
import Evelyn.client.mod.modules.impl.render.CameraModule;
import Evelyn.client.mod.modules.impl.render.TargetESP;
import Evelyn.client.mod.modules.impl.render.Xray;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.visual.module.FlowerPortRuntime;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

public class ModuleManager implements Wrapper {
   private final ArrayList<Module> modules = new ArrayList<>();
   private final ArrayList<ModuleManager.ToggleBanner> toggleBanners = new ArrayList<>();
   private boolean notificationMouseWasDown = false;
   private boolean interactiveToggleInBanner = false;

   public ArrayList<Module> getModules() {
      return this.modules;
   }

   public ModuleManager() {
      this.init();
      this.addModule(new TargetESP());
      this.addModule(new AccelerationModule());
      this.addModule(new ContainerDump());
   }

   public void init() {
      this.addModule(new NetherAutoFlight());
      this.addModule(new Fonts());
      this.addModule(new Ambience());
      this.addModule(new CrystalBot());
      this.addModule(new CrystalBotPlus());
      this.addModule(new AutoCev());
      this.addModule(new TotemMiss());
      this.addModule(new KillTitle());
      this.addModule(new KillLaugh());
      this.addModule(new KnifeSkin());
      this.addModule(new Halo());
      this.addModule(new ESP2D());
      this.addModule(new Predictions());
      this.addModule(new DeadESP());
      this.addModule(new PopHologram());
      this.addModule(new AmbientParticles());
      this.addModule(new HitBoost());
      this.addModule(new AutoWalk());
      this.addModule(new ChatPosition());
      this.addModule(new ExtraTab());
      this.addModule(new Friend());
      this.addModule(new Dog());
      this.addModule(new Evelyn.client.mod.modules.impl.misc.ChatInfo());
      this.addModule(new PlayerNotify());
      this.addModule(new AntiHCQ());
      this.addModule(new ElytraFlight());
      this.addModule(new ElytraFlightPlus());
      this.addModule(new Aura());
      this.addModule(new AuraPlus());
      this.addModule(new Evelyn.client.mod.modules.impl.render.skybox.Skybox());
      this.addModule(new ArrowRender());
      this.addModule(new SelfTrap());
      this.addModule(new NotificationHud());
      this.addModule(new Evelyn.client.mod.modules.impl.hud.IrcChatHUD());
      this.addModule(new Blink());
      this.addModule(new Evelyn.client.mod.modules.impl.exploit.InPlaceRespawn());
      this.addModule(new Punctuation());
      this.addModule(new CameraModule());
      this.addModule(new IRC());
      this.addModule(new ClickGui());
      this.addModule(new Evelyn.client.mod.modules.impl.client.HudEditor());
      this.addModule(new Evelyn.client.mod.modules.impl.exploit.BowSpam());
      this.addModule(new Evelyn.client.mod.modules.impl.client.Colors());
      this.addModule(new StreamerMode());
      this.addModule(new AutoRegear());
      this.addModule(new AntiCheat());
      this.addModule(new AimPearl());
      this.addModule(new AutoAnchor());
      this.addModule(new AutoWeb());
      this.addModule(new Evelyn.client.mod.modules.impl.combat.AutoMine());
      this.addModule(new Criticals());
      this.addModule(new Evelyn.client.mod.modules.impl.render.Crosshair());
      this.addModule(new Chams());
      this.addModule(new Evelyn.client.mod.modules.impl.exploit.AntiPacket());
      this.addModule(new BowBomb());
      this.addModule(new AutoReconnect());
      this.addModule(new HoleESP());
      this.addModule(new Evelyn.client.mod.modules.impl.movement.MovementSync());
      this.addModule(new NameTags());
      this.addModule(new ShulkerViewer());
      this.addModule(new FakePlayer());
      this.addModule(new Evelyn.client.mod.modules.impl.render.HighLight());
      this.addModule(new FastMoveatAi());
      this.addModule(new FastWeb());
      this.addModule(new Evelyn.client.mod.modules.impl.player.Freecam());
      this.addModule(new Evelyn.client.mod.modules.impl.player.FreeLook());
      this.addModule(new Evelyn.client.mod.modules.impl.player.TimerModule());
      this.addModule(new ClientSetting());
      this.addModule(new Skin());
      this.addModule(new KillEffect());
      this.addModule(new ModelModify());
      this.addModule(new Evelyn.client.mod.modules.impl.player.AntiEffects());
      this.addModule(new Evelyn.client.mod.modules.impl.render.NoRender());
      this.addModule(new NoSlow());
      this.addModule(new Xray());
      this.addModule(new MapDrawerModule());
      if (FabricLoader.getInstance().isModLoaded("litematica")) {
         this.addModule(new LitematicaPrinter());
      }

      this.addModule(new SpeedMine());
      this.addModule(new Phase());
      this.addModule(new PlaceRender());
      this.addModule(new Evelyn.client.mod.modules.impl.player.AutoPearl());
      this.addModule(new Evelyn.client.mod.modules.impl.player.InteractTweaks());
      this.addModule(new ShaderModule());
      this.addModule(new Evelyn.client.mod.modules.impl.render.FrameInterp());
      this.addModule(new Speed());
      this.addModule(new Sprint());
      this.addModule(new Velocity());
      this.addModule(new Evelyn.client.mod.modules.impl.render.ViewModel());
      this.addModule(new BlockHit());
      this.addModule(new JumpCircles());
      this.addModule(new Zoom());
      this.addModule(new CircularStatusHud());
      this.addModule(new MiniMap());
      this.addModule(new Evelyn.client.mod.modules.impl.hud.TextRadar());
      this.addModule(new Evelyn.client.mod.modules.impl.misc.AutoLog());
      this.addModule(new PearlRun());
      this.addModule(new Evelyn.client.mod.modules.impl.misc.AntiMonkey());
      this.addModule(new HoleSnap());
      this.addModule(new AutoArmor());
      this.addModule(new Sorter());
      this.addModule(new Evelyn.client.mod.modules.impl.render.BreakESP());
      this.addModule(new Evelyn.client.mod.modules.impl.render.CrystalModel());
      this.addModule(new DamageNumbers());
      this.addModule(new Evelyn.client.mod.modules.impl.client.CNInputFix());
      this.addModule(new Evelyn.client.mod.modules.impl.client.ItemsModule());
      this.addModule(new MusicPlayer());
      this.addModule(new AntiRegear());
      this.addModule(new AutoArrow());
      this.addModule(new Evelyn.client.mod.modules.impl.combat.AutoMend());
      this.addModule(new AutoPush());
      this.addModule(new HoleKick());
      this.addModule(new AntiAntiBurrow());
      this.addModule(new Follower());
      this.addModule(new CrossbowAim());
      this.addModule(new Burrow());
      this.addModule(new Evelyn.client.mod.modules.impl.combat.HoleFiller());
      this.addModule(new Offhand());
      this.addModule(new Evelyn.client.mod.modules.impl.combat.PearlBlocker());
      this.addModule(new PistonCrystal());
      this.addModule(new Evelyn.client.mod.modules.impl.combat.Quiver());
      this.addModule(new Surround());
      this.addModule(new Evelyn.client.mod.modules.impl.exploit.AntiHunger());
      this.addModule(new ChunkESP());
      this.addModule(new AutoTrap());
      this.addModule(new Clip());
      this.addModule(new Evelyn.client.mod.modules.impl.exploit.InfiniteTrident());
      this.addModule(new MaceSpoof());
      this.addModule(new MaceSpoofPlus());
      this.addModule(new MaceAura());
      this.addModule(new PingSpoof());
      this.addModule(new SkinFlicker());
      this.addModule(new TeleportLogger());
      this.addModule(new ThirtyTwoKMace());
      this.addModule(new XCarry());
      this.addModule(new Evelyn.client.mod.modules.impl.hud.Armor());
      this.addModule(new ArrayListHud());
      this.addModule(new Evelyn.client.mod.modules.impl.hud.BackpackContents());
      this.addModule(new CoordsHud());
      this.addModule(new Evelyn.client.mod.modules.impl.hud.DFHealth());
      this.addModule(new Evelyn.client.mod.modules.impl.hud.DFHungerBar());
      this.addModule(new DFTitle());
      this.addModule(new Evelyn.client.mod.modules.impl.hud.DFWeapon());
      this.addModule(new Evelyn.client.mod.modules.impl.hud.Direction());
      this.addModule(new FPSHud());
      this.addModule(new GifHud());
      this.addModule(new NoirLive2D());
      this.addModule(new Evelyn.client.mod.modules.impl.hud.Packets());
      this.addModule(new Evelyn.client.mod.modules.impl.hud.Ping());
      this.addModule(new PlayerModel());
      this.addModule(new PlayerInfo());
      this.addModule(new PotionHud());
      this.addModule(new ServerInfoHud());
      this.addModule(new SpeedHud());
      this.addModule(new TPS());
      this.addModule(new Evelyn.client.mod.modules.impl.hud.Time());
      this.addModule(new Totem());
      this.addModule(new WaterMarkHud());
      this.addModule(new Welcomer());
      this.addModule(new AutoEZ());
      this.addModule(new AutoExplain());
      this.addModule(new BetterHurt());
      this.addModule(new Bot());
      this.addModule(new Evelyn.client.mod.modules.impl.misc.ChatAppend());
      this.addModule(new Evelyn.client.mod.modules.impl.misc.ChatPrefix());
      this.addModule(new Evelyn.client.mod.modules.impl.misc.NoSound());
      this.addModule(new Evelyn.client.mod.modules.impl.misc.Nuker());
      this.addModule(new Evelyn.client.mod.modules.impl.misc.PacketLogger());
      this.addModule(new Spammer());
      this.addModule(new Evelyn.client.mod.modules.impl.misc.Tips());
      this.addModule(new Evelyn.client.mod.modules.impl.movement.AntiVoid());
      this.addModule(new BlockStrafe());
      this.addModule(new Evelyn.client.mod.modules.impl.movement.BoatFly());
      this.addModule(new FastFall());
      this.addModule(new Evelyn.client.mod.modules.impl.movement.Flatten());
      this.addModule(new Fly());
      this.addModule(new Evelyn.client.mod.modules.impl.movement.WindTP());
      this.addModule(new Evelyn.client.mod.modules.impl.movement.CrawlHelper());
      this.addModule(new Evelyn.client.mod.modules.impl.movement.NoJumpDelay());
      this.addModule(new Scaffold());
      this.addModule(new Step());
      this.addModule(new Evelyn.client.mod.modules.impl.movement.Strafe());
      this.addModule(new VClip());
      this.addModule(new Evelyn.client.mod.modules.impl.player.AntiBaseKill());
      this.addModule(new AutoKouZi());
      this.addModule(new AutoPot());
      this.addModule(new Evelyn.client.mod.modules.impl.player.Driller());
      this.addModule(new NoFall());
      this.addModule(new Evelyn.client.mod.modules.impl.player.PacketEat());
      this.addModule(new Replenish());
      this.addModule(new Evelyn.client.mod.modules.impl.player.Yaw());
      this.addModule(new Evelyn.client.mod.modules.impl.render.ESP());
      this.addModule(new Evelyn.client.mod.modules.impl.render.LogoutSpots());
      this.addModule(new PhaseESP());
      this.addModule(new PlayerTrail());
      this.addModule(new PopChams());
      this.addModule(new Evelyn.client.mod.modules.impl.render.TotemParticle());
      this.addModule(new Evelyn.client.mod.modules.impl.render.Tracers());
      this.addModule(new Evelyn.client.mod.modules.impl.render.Trajectories());
      this.addModule(new SpearAura());
      this.addModule(new PistonCrystalPlus());
      this.addModule(new Evelyn.client.mod.modules.impl.combat.MaceGod());
      this.addModule(new MaceGodPlus());
      this.addModule(new TimerMace());
      this.addModule(new TimerSpear());
      this.addModule(new Evelyn.client.mod.modules.impl.movement.BurstStrafe());
      this.addModule(new Evelyn.client.mod.modules.impl.movement.SuperLongJump());
      this.addModule(new Evelyn.client.mod.modules.impl.movement.SpearLongJump());
      this.addModule(new Evelyn.client.mod.modules.impl.movement.StrafeSpeed());
      this.addModule(new WindLongJump());
      this.addModule(new Evelyn.client.mod.modules.impl.movement.FlatMace());
      this.addModule(new Evelyn.client.mod.modules.impl.movement.AntiCobweb());
      this.addModule(new Evelyn.client.mod.modules.impl.misc.MissAlert());
      this.addModule(new Evelyn.client.mod.modules.impl.player.ItemAlert());
      this.addModule(new Notebot());
      SixModuleRegistry.install(this);
      ConstructionRegistry.install(this);
      this.modules.sort(Comparator.comparing(Mod::getName));
      FlowerPortRuntime.install(this);
   }

   public void onKeyReleased(int eventKey) {
      if (!FlowerPortRuntime.ownsInput()) {
         if (eventKey != -1 && eventKey != 0) {
            this.handleKeyEvent(eventKey, false);
         }
      }
   }

   public void onKeyPressed(int eventKey) {
      if (!FlowerPortRuntime.ownsInput()) {
         if (eventKey != -1 && eventKey != 0) {
            this.handleKeyEvent(eventKey, true);
         }
      }
   }

   private void handleKeyEvent(int key, boolean isPressed) {
      for (Module module : this.modules) {
         BindSetting bindSetting = module.getBindSetting();
         if (bindSetting.getValue() == key) {
            if (isPressed && mc.screen == null) {
               module.toggle();
               bindSetting.holding = true;
            } else if (!isPressed && bindSetting.isHoldEnable() && bindSetting.holding) {
               module.toggle();
               bindSetting.holding = false;
            }
         }

         for (Setting setting : module.getSettings()) {
            if (setting instanceof BindSetting bind && bind.getValue() == key) {
               bind.setPressed(isPressed);
            }
         }
      }
   }

   public void onLogin() {
      for (Module module : this.modules) {
         if (module.isOn()) {
            try {
               module.onLogin();
            } catch (Throwable t) {
               this.logModuleError(module, "onLogin", t);
            }
         }
      }
   }

   public void onLogout() {
      for (Module module : this.modules) {
         if (module.isOn()) {
            try {
               module.onLogout();
            } catch (Throwable t) {
               this.logModuleError(module, "onLogout", t);
            }
         }
      }
   }

   public void onRender2D(GuiGraphicsExtractor drawContext) {
      FlowerPortRuntime.beginFrame(drawContext);

      for (Module module : this.modules) {
         if (module.isOn()) {
            try {
               FlowerPortRuntime.renderModule(module, drawContext, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
            } catch (Throwable error2) {
               error2.printStackTrace();
               if (ClientSetting.INSTANCE != null && ClientSetting.INSTANCE.debug.getValue()) {
                  CommandManager.sendMessage("§4An error has occurred (" + module.getName() + " [onRender2D]) Message: [" + error2.getMessage() + "]");
               }
            }
         }
      }

      try {
         FlowerClient.EVENT_BUS.post(Render2DEvent.get(drawContext, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)));
      } catch (Throwable error3) {
         error3.printStackTrace();
         if (ClientSetting.INSTANCE != null && ClientSetting.INSTANCE.debug.getValue()) {
            CommandManager.sendMessage("§4An error has occurred (Render3DEvent) Message: [" + error3.getMessage() + "]");
         }
      }

      this.renderToggleBanners(drawContext);
   }

   public void render3D(PoseStack matrices) {
      GL11.glEnable(2848);

      for (Module module : this.modules) {
         if (module.isOn()) {
            try {
               FlowerPortRuntime.renderModule3D(module, matrices);
            } catch (Throwable error3) {
               error3.printStackTrace();
               if (ClientSetting.INSTANCE != null && ClientSetting.INSTANCE.debug.getValue()) {
                  CommandManager.sendMessage("§4An error has occurred (" + module.getName() + " [onRender3D]) Message: [" + error3.getMessage() + "]");
               }
            }
         }
      }

      try {
         FlowerClient.EVENT_BUS.post(Render3DEvent.get(matrices, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)));
      } catch (Throwable error2) {
         error2.printStackTrace();
         if (ClientSetting.INSTANCE != null && ClientSetting.INSTANCE.debug.getValue()) {
            CommandManager.sendMessage("§4An error has occurred (Render3DEvent) Message: [" + error2.getMessage() + "]");
         }
      }

      GL11.glDisable(2848);
   }

   private void logModuleError(Module module, String stage, Throwable throwable) {
      throwable.printStackTrace();
      if (ClientSetting.INSTANCE != null && ClientSetting.INSTANCE.debug.getValue()) {
         CommandManager.sendMessage("搂4An error has occurred (" + module.getName() + " [" + stage + "]) Message: [" + throwable.getMessage() + "]");
      }
   }

   private void renderToggleBanners(GuiGraphicsExtractor ctx) {
      if (!this.toggleBanners.isEmpty() && mc != null && ClientSetting.INSTANCE != null && ClientSetting.INSTANCE.banner.getValue()) {
         long now = System.currentTimeMillis();
         int sw = mc.getWindow().getGuiScaledWidth();
         int sh = mc.getWindow().getGuiScaledHeight();
         int rawW = mc.getWindow().getScreenWidth();
         int rawH = mc.getWindow().getScreenHeight();
         int mx = (int)(mc.mouseHandler.xpos() * sw / Math.max(1, rawW));
         int my = (int)(mc.mouseHandler.ypos() * sh / Math.max(1, rawH));
         boolean mouseDown = GLFW.glfwGetMouseButton(mc.getWindow().handle(), 0) == 1;
         ArrayList<ModuleManager.ToggleBanner> removeList = new ArrayList<>();
         long fi = (long)ClientSetting.INSTANCE.bannerFade.getValue();
         long hold = (long)ClientSetting.INSTANCE.bannerHold.getValue();
         if (ClientSetting.INSTANCE.onlyOne.getValue() && ClientSetting.INSTANCE.bannerStyle.getValue() == ClientSetting.BannerStyle.iOS) {
            long start = this.toggleBanners.get(0).start;
            long elapsed = now - start;
            long total = fi + hold + fi;
            if (elapsed > total) {
               removeList.add(this.toggleBanners.get(0));
            }

            double alpha;
            double slide;
            if (elapsed < fi) {
               double p = Math.max(0.0, Math.min(1.0, (double)elapsed / fi));
               double e = Easing.SineOut.ease(p);
               alpha = e;
               slide = 10.0 * e;
            } else if (elapsed < fi + hold) {
               alpha = 1.0;
               slide = 10.0;
            } else {
               double p = Math.max(0.0, Math.min(1.0, (double)(elapsed - fi - hold) / fi));
               double e = Easing.SineInOut.ease(p);
               alpha = 1.0 - e;
               slide = 10.0 - 10.0 * e;
            }

            int a = (int)Math.max(0L, Math.min(255L, Math.round(alpha * 255.0)));
            int maxRows = Math.min(3, this.toggleBanners.size());
            int rowH = 14;
            int pad = 10;
            int height = rowH * maxRows + pad * 2;
            int width = Math.max(180, (int)(sw * 0.36));
            int x = 14;
            int y = (int)slide;
            Color bg = new Color(255, 255, 255, (int)Math.round(a * 0.85));
            float radius = height / 2.0F;
            FlowerClient.BLUR.applyBlur(30.0F, x, y, width, height);
            Render2DUtil.drawPill(ctx.pose(), x, y, width, height, bg);
            Render2DUtil.drawRoundedStroke(ctx.pose(), x, y, width, height, radius, new Color(220, 224, 230, Math.min(180, a)), 48);
            Render2DUtil.drawGlow(
               ctx.pose(),
               x - 3.0F,
               y - 3.0F,
               width + 6.0F,
               height + 6.0F,
               new Color(255, 255, 255, Math.min(54, a)).getRGB()
            );
            Render2DUtil.drawLine(
               ctx.pose(),
               x + radius,
               y + 2.0F,
               x + width - radius,
               y + 2.0F,
               new Color(255, 255, 255, Math.min(90, a)).getRGB()
            );
            Render2DUtil.drawLine(
               ctx.pose(),
               x + radius,
               y + height - 2.2F,
               x + width - radius,
               y + height - 2.2F,
               new Color(120, 130, 140, Math.min(70, a)).getRGB()
            );
            int gx = x + pad;
            int gy = y + pad;

            for (int i = 0; i < maxRows; i++) {
               ModuleManager.ToggleBanner b = this.toggleBanners.get(this.toggleBanners.size() - 1 - i);
               Module modCur = this.getModuleByDisplayName(b.name);
               boolean curEnabled = modCur != null && modCur.isOn();
               String text = (curEnabled ? "已开启 " : "已关闭 ") + b.name;
               Color textColor = new Color(30, 30, 30, a);
               int tw = ClickGui.getInstance().repositoryStyle.font.getValue() ? (int)FontManager.ui.getWidth(text) : (int)TextUtil.getWidth(text);
               int tx = x + (width - tw) / 2;
               double ty = gy + i * rowH;
               TextUtil.drawString(ctx, text, tx, ty, textColor.getRGB(), ClickGui.getInstance().repositoryStyle.font.getValue());
               int toggleW = 28;
               int toggleH = 14;
               float swx = x + width - pad - toggleW;
               float swy = y + pad + i * rowH + (rowH - toggleH) / 2.0F;
               Color on = new Color(0, 120, 212, a);
               Color track = curEnabled ? new Color(on.getRed(), on.getGreen(), on.getBlue(), Math.min(180, a)) : new Color(238, 238, 238, Math.min(200, a));
               Render2DUtil.drawRoundedRect(ctx.pose(), swx, swy, toggleW, toggleH, 6.0F, track);
               float dotR = toggleH / 2.0F - 2.0F;
               float dotCx = curEnabled ? swx + toggleW - toggleH / 2.0F : swx + toggleH / 2.0F;
               float dotCy = swy + toggleH / 2.0F;
               Render2DUtil.drawCircle(ctx.pose(), dotCx, dotCy, dotR, new Color(255, 255, 255, Math.min(230, a)), 80);
               if (mx >= swx && mx <= swx + toggleW && my >= swy && my <= swy + toggleH && mouseDown && !this.notificationMouseWasDown && modCur != null) {
                  this.interactiveToggleInBanner = true;
                  modCur.toggle();
               }
            }

            this.notificationMouseWasDown = mouseDown;
         } else {
            int baseY = 8;
            int height = 16;
            int gap = 4;
            int index = 0;

            for (ModuleManager.ToggleBanner b : this.toggleBanners) {
               long elapsedx = now - b.start;
               long totalx = fi + hold + fi;
               if (elapsedx > totalx) {
                  removeList.add(b);
               } else {
                  double alpha;
                  double slide;
                  if (elapsedx < fi) {
                     double p = Math.max(0.0, Math.min(1.0, (double)elapsedx / fi));
                     double e = Easing.SineOut.ease(p);
                     alpha = e;
                     slide = -height - 8 + 8.0 * e;
                  } else if (elapsedx < fi + hold) {
                     alpha = 1.0;
                     slide = 8.0;
                  } else {
                     double p = Math.max(
                        0.0, Math.min(1.0, (double)(elapsedx - fi - hold) / fi)
                     );
                     double e = Easing.SineInOut.ease(p);
                     alpha = 1.0 - e;
                     slide = 8.0 + (-height - 8) * e;
                  }

                  int pad = 10;
                  Module modCur = this.getModuleByDisplayName(b.name);
                  boolean curEnabled = modCur != null && modCur.isOn();
                  String text = (curEnabled ? "已开启 " : "已关闭 ") + b.name;
                  int tw = ClickGui.getInstance().repositoryStyle.font.getValue() ? (int)FontManager.ui.getWidth(text) : (int)TextUtil.getWidth(text);
                  int width = Math.max(tw + pad * 2 + 8 + 30, 160);
                  int margin = 14;
                  int ay = (int)(
                     margin
                        + (
                           ClientSetting.INSTANCE.bannerStack.getValue() == ClientSetting.StackDir.Down
                              ? slide + index * (height + gap)
                              : slide - index * (height + gap)
                        )
                  );
                  int a = (int)Math.max(0L, Math.min(255L, Math.round(alpha * 255.0)));
                  int bgAlpha = (int)Math.round(a * 0.32);
                  Color bg = new Color(255, 255, 255, Math.min(220, a));
                  Color on = new Color(0, 120, 212, a);
                  new Color(204, 204, 204, a);
                  float radius = 3.5F;
                  FlowerClient.BLUR.applyBlur(30.0F, margin, ay, width, height);
                  Render2DUtil.drawRoundedRect(ctx.pose(), margin, ay, width, height, radius, bg);
                  Render2DUtil.drawRoundedStroke(ctx.pose(), margin, ay, width, height, radius, new Color(220, 224, 230, Math.min(180, a)), 48);
                  Render2DUtil.drawGlow(
                     ctx.pose(),
                     margin - 3.0F,
                     ay - 3.0F,
                     width + 6.0F,
                     height + 6.0F,
                     new Color(255, 255, 255, Math.min(54, a)).getRGB()
                  );
                  Render2DUtil.drawLine(
                     ctx.pose(),
                     margin + 2.0F,
                     ay + 2.0F,
                     margin + width - 2.0F,
                     ay + 2.0F,
                     new Color(255, 255, 255, Math.min(90, a)).getRGB()
                  );
                  Render2DUtil.drawLine(
                     ctx.pose(),
                     margin + 2.0F,
                     ay + height - 2.2F,
                     margin + width - 2.0F,
                     ay + height - 2.2F,
                     new Color(120, 130, 140, Math.min(70, a)).getRGB()
                  );
                  int toggleW = 28;
                  int toggleH = 14;
                  float tx = margin + width - pad - toggleW;
                  float ty = ay + (height - toggleH) / 2.0F;
                  Color track = curEnabled ? new Color(on.getRed(), on.getGreen(), on.getBlue(), Math.min(180, a)) : new Color(238, 238, 238, Math.min(200, a));
                  Render2DUtil.drawRoundedRect(ctx.pose(), tx, ty, toggleW, toggleH, 6.0F, track);
                  float dotR = toggleH / 2.0F - 2.0F;
                  float dotCx = curEnabled ? tx + toggleW - toggleH / 2.0F : tx + toggleH / 2.0F;
                  float dotCy = ty + toggleH / 2.0F;
                  Render2DUtil.drawCircle(ctx.pose(), dotCx, dotCy, dotR, new Color(255, 255, 255, Math.min(230, a)), 80);
                  double textY = ay
                     + (height - (ClickGui.getInstance().repositoryStyle.font.getValue() ? FontManager.ui.getFontHeight() : TextUtil.getHeight()))
                        / 2.0;
                  int textAreaW = width - pad * 2 - toggleW;
                  int textX = margin + pad + (textAreaW - tw) / 2;
                  Color textColor = new Color(30, 30, 30, a);
                  TextUtil.drawString(ctx, text, textX, textY, textColor.getRGB(), ClickGui.getInstance().repositoryStyle.font.getValue());
                  if (mx >= tx && mx <= tx + toggleW && my >= ty && my <= ty + toggleH && mouseDown && !this.notificationMouseWasDown && modCur != null) {
                     this.interactiveToggleInBanner = true;
                     modCur.toggle();
                  }

                  index++;
               }
            }
         }

         if (!removeList.isEmpty()) {
            this.toggleBanners.removeAll(removeList);
         }

         this.notificationMouseWasDown = mouseDown;
      }
   }

   private void renderPotionListLegacy(GuiGraphicsExtractor ctx) {
      if (mc.player != null) {
         int margin = 14;
         int startX = margin + 2;
         int startY = margin + 92;
         int pillH = 14;
         int pillPad = 6;
         int idx = 0;

         for (MobEffectInstance se : mc.player.getActiveEffects()) {
            String name = ((MobEffect)se.getEffect().value()).getDisplayName().getString();
            int ticks = se.getDuration();
            int totalSec = Math.max(0, ticks / 20);
            int mm = totalSec / 60;
            int ss = totalSec % 60;
            String time = String.format("%d:%02d", mm, ss);
            String text = name + " " + time;
            int tw = ClickGui.getInstance().repositoryStyle.font.getValue() ? (int)FontManager.ui.getWidth(text) : (int)TextUtil.getWidth(text);
            int pillW = tw + pillPad * 2;
            int y = startY + idx * (pillH + 4);
            int a = 180;
            Render2DUtil.drawRoundedRect(ctx.pose(), startX, y, pillW, pillH, 4.0F, new Color(255, 255, 255, a));
            Render2DUtil.drawRoundedStroke(ctx.pose(), startX, y, pillW, pillH, 4.0F, new Color(220, 224, 230, 160), 48);
            int tx = startX + pillPad;
            double ty = y
               + (pillH - (ClickGui.getInstance().repositoryStyle.font.getValue() ? FontManager.ui.getFontHeight() : TextUtil.getHeight()))
                  / 2.0;
            TextUtil.drawString(ctx, text, tx, ty, new Color(30, 30, 30).getRGB(), ClickGui.getInstance().repositoryStyle.font.getValue());
            if (++idx >= 5) {
               break;
            }
         }
      }
   }

   private void renderPotionBanners(GuiGraphicsExtractor ctx) {
   }

   private String formatDuration(int ticks) {
      int totalSec = Math.max(0, ticks / 20);
      int mm = totalSec / 60;
      int ss = totalSec % 60;
      return String.format("%d:%02d", mm, ss);
   }

   private Module getModuleByDisplayName(String name) {
      for (Module m : this.modules) {
         if (m.getDisplayName().equalsIgnoreCase(name) || m.getName().equalsIgnoreCase(name)) {
            return m;
         }
      }

      return null;
   }

   public void addModule(Module module) {
      this.modules.add(module);
   }

   public Module getModuleByName(String string) {
      for (Module module : this.modules) {
         if (module.getName().equalsIgnoreCase(string)) {
            return module;
         }
      }

      return null;
   }

   private static class ToggleBanner {
      public final String name;
      public final boolean enabled;
      public final long start;

      public ToggleBanner(String name, boolean enabled, long start) {
         this.name = name;
         this.enabled = enabled;
         this.start = start;
      }
   }
}

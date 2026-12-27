package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.core.impl.ShaderManager;
import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.Render3DEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.render.ColorUtil;
import Evelyn.client.api.utils.render.CrystalRenderer;
import Evelyn.client.api.utils.render.ScreenEffectBounds;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.combat.CrystalBot;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public class Chams extends Module {
   public static Chams INSTANCE;
   public final BooleanSetting crystal = this.add(new BooleanSetting("Crystal", true).setParent());
   public final BooleanSetting cancelVanilla = this.add(new BooleanSetting("CancelVanilla", true, this.crystal::isOpen));
   public final BooleanSetting customRender = this.add(new BooleanSetting("CustomRender", true, this.crystal::isOpen).setParent());
   public final EnumSetting<Chams.CrystalMode> crystalMode = this.add(
      new EnumSetting<>("CrystalMode", Chams.CrystalMode.Both, () -> this.crystal.isOpen() && this.customRender.isOpen())
   );
   public final BooleanSetting shader = this.add(new BooleanSetting("Shader", false, () -> this.crystal.isOpen() && this.customRender.isOpen()).setParent());
   public final EnumSetting<ShaderManager.Shader> shaderMode = this.add(
      new EnumSetting<>("ShaderMode", ShaderManager.Shader.Flow, () -> this.crystal.isOpen() && this.customRender.isOpen() && this.shader.isOpen())
   );
   public final ColorSetting crystalOutline = this.add(
      new ColorSetting("Outline", new Color(255, 255, 255, 255), () -> this.crystal.isOpen() && this.customRender.isOpen())
   );
   public final ColorSetting crystalFill = this.add(
      new ColorSetting("Fill", new Color(255, 255, 255, 40), () -> this.crystal.isOpen() && this.customRender.isOpen())
   );
   public final BooleanSetting waveGlass = this.add(
      new BooleanSetting("WaveGlass", false, () -> this.crystal.isOpen() && this.customRender.isOpen()).setParent()
   );
   public final BooleanSetting waveFace = this.add(
      new BooleanSetting("Face", true, () -> this.crystal.isOpen() && this.customRender.isOpen() && this.waveGlass.isOpen()).setParent()
   );
   public final ColorSetting waveColor = this.add(
      new ColorSetting(
         "FaceColor",
         new Color(205, 170, 255, 38),
         () -> this.crystal.isOpen() && this.customRender.isOpen() && this.waveGlass.isOpen() && this.waveFace.isOpen()
      )
   );
   public final SliderSetting waveSpeed = this.add(
      new SliderSetting(
         "WaveSpeed",
         1.0,
         0.0,
         4.0,
         0.05,
         () -> this.crystal.isOpen() && this.customRender.isOpen() && this.waveGlass.isOpen() && this.waveFace.isOpen()
      )
   );
   public final SliderSetting waveScale = this.add(
      new SliderSetting(
         "WaveScale",
         5.0,
         1.0,
         12.0,
         0.1,
         () -> this.crystal.isOpen() && this.customRender.isOpen() && this.waveGlass.isOpen() && this.waveFace.isOpen()
      )
   );
   public final SliderSetting waveStrength = this.add(
      new SliderSetting(
         "WaveStrength",
         0.7,
         0.0,
         1.0,
         0.05,
         () -> this.crystal.isOpen() && this.customRender.isOpen() && this.waveGlass.isOpen() && this.waveFace.isOpen()
      )
   );
   public final BooleanSetting waveOutline = this.add(
      new BooleanSetting("WaveOutline", true, () -> this.crystal.isOpen() && this.customRender.isOpen() && this.waveGlass.isOpen()).setParent()
   );
   public final ColorSetting waveCoreColor = this.add(
      new ColorSetting(
         "OutlineColor",
         new Color(255, 190, 255, 245),
         () -> this.crystal.isOpen() && this.customRender.isOpen() && this.waveGlass.isOpen() && this.waveOutline.isOpen()
      )
   );
   public final SliderSetting waveCoreWidth = this.add(
      new SliderSetting(
         "OutlineWidth",
         1.2,
         0.5,
         3.0,
         0.1,
         () -> this.crystal.isOpen() && this.customRender.isOpen() && this.waveGlass.isOpen() && this.waveOutline.isOpen()
      )
   );
   public final BooleanSetting waveGlow = this.add(
      new BooleanSetting("Glow", true, () -> this.crystal.isOpen() && this.customRender.isOpen() && this.waveGlass.isOpen()).setParent()
   );
   public final ColorSetting waveGlowColor = this.add(
      new ColorSetting(
         "GlowColor",
         new Color(205, 115, 255, 190),
         () -> this.crystal.isOpen() && this.customRender.isOpen() && this.waveGlass.isOpen() && this.waveGlow.isOpen()
      )
   );
   public final SliderSetting glowRadius = this.add(
      new SliderSetting(
         "GlowRadius",
         7.0,
         1.0,
         16.0,
         1.0,
         () -> this.crystal.isOpen() && this.customRender.isOpen() && this.waveGlass.isOpen() && this.waveGlow.isOpen()
      )
   );
   public final SliderSetting glowStrength = this.add(
      new SliderSetting(
         "GlowStrength",
         1.55,
         0.1,
         3.0,
         0.05,
         () -> this.crystal.isOpen() && this.customRender.isOpen() && this.waveGlass.isOpen() && this.waveGlow.isOpen()
      )
   );
   public final SliderSetting crystalScale = this.add(
      new SliderSetting(
         "Scale",
         1.0,
         0.1,
         3.0,
         0.01,
         () -> this.crystal.isOpen() && this.customRender.isOpen()
      )
   );
   public final SliderSetting lineWidth = this.add(
      new SliderSetting(
         "LineWidth",
         1.5,
         0.5,
         5.0,
         0.1,
         () -> this.crystal.isOpen() && this.customRender.isOpen()
      )
   );
   public final SliderSetting range = this.add(
      new SliderSetting(
         "Range",
         12.0,
         0.0,
         30.0,
         1.0,
         () -> this.crystal.isOpen() && this.customRender.isOpen()
      )
   );
   public final BooleanSetting throughWall = this.add(new BooleanSetting("ThroughWall", false).setParent());
   private final BooleanSetting Crystals = this.add(new BooleanSetting("Crystals", true, this.throughWall::isOpen));
   private final BooleanSetting Players = this.add(new BooleanSetting("Players", true, this.throughWall::isOpen));
   private final BooleanSetting Mobs = this.add(new BooleanSetting("Mobs", true, this.throughWall::isOpen));
   private final BooleanSetting Animals = this.add(new BooleanSetting("Animals", true, this.throughWall::isOpen));
   private final BooleanSetting Villagers = this.add(new BooleanSetting("Villagers", true, this.throughWall::isOpen));
   private final BooleanSetting Slimes = this.add(new BooleanSetting("Slimes", true, this.throughWall::isOpen));
   public final ColorSetting hand = this.add(new ColorSetting("Hand", -1).injectBoolean(true));
   private final List<EndCrystal> list = new ArrayList<>();
   public int age;

   public Chams() {
      super("Chams", Module.Category.Render);
      this.setChinese("模型上色");
      INSTANCE = this;
   }

   public boolean shouldRenderCustomCrystal() {
      return this.isOn() && this.crystal.getValue() && this.customRender.getValue() && this.crystalMode.getValue().drawsCustomModel();
   }

   public boolean shouldCancelVanillaCrystal() {
      return this.shouldRenderCustomCrystal() && this.cancelVanilla.getValue();
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      this.age++;
   }

   @EventListener
   public void onRender3D(Render3DEvent event) {
      if (this.shouldRenderCustomCrystal()) {
         List<EndCrystal> crystals = this.collectVisibleCrystals();
         if (!crystals.isEmpty()) {
            try (ScreenEffectBounds bounds = ScreenEffectBounds.entities(crystals, 128)) {
               if (this.waveGlass.getValue() && FlowerClient.SHADER != null && !FlowerClient.SHADER.fullNullCheck()) {
                  if (this.crystalMode.getValue().drawsFill() && this.waveFace.getValue()) {
                     this.renderWaveFace(event, crystals);
                  }

                  if (this.crystalMode.getValue().drawsLine()
                     && this.waveGlow.getValue()
                     && this.waveGlowColor.getValue().getAlpha() > 0
                     && this.glowStrength.getValue() > 0.0) {
                     this.renderWaveGlow(event, crystals);
                  }

                  if (this.crystalMode.getValue().drawsLine() && this.waveOutline.getValue()) {
                     this.renderWaveCore(event, crystals);
                  }
               } else if (this.shader.getValue() && FlowerClient.SHADER != null && !FlowerClient.SHADER.fullNullCheck()) {
                  FlowerClient.SHADER.applyShader(() -> this.renderShaderCrystals(event, crystals, this.lineWidth.getValueFloat()), this.shaderMode.getValue());
               } else {
                  this.renderDefaultCrystals(event, crystals);
               }
            }
         }
      }
   }

   private float computeGlowRadius(double distance) {
      float baseRadius = this.glowRadius.getValueFloat();
      float farDistance = Math.max(this.range.getValueFloat(), 4.0F);
      float distanceProgress = (float)(
         (distance - 3.0)
            / Math.max(farDistance - 3.0F, 1.0F)
      );
      distanceProgress = Math.max(0.0F, Math.min(distanceProgress, 1.0F));
      float attenuated = baseRadius * (1.0F - 0.65F * distanceProgress);
      float farPixelCap = 3.0F
         + Math.max(baseRadius - 3.0F, 0.0F) * (1.0F - distanceProgress);
      return Math.max(1.0F, Math.min(attenuated, farPixelCap));
   }

   private List<EndCrystal> collectVisibleCrystals() {
      this.list.clear();
      if (mc.level != null && mc.player != null) {
         double renderRange = this.range.getValue();
         double rangeSq = renderRange * renderRange;
         AABB searchBox = mc.player.getBoundingBox().inflate(renderRange);

         for (EndCrystal crystal : mc.level.getEntitiesOfClass(EndCrystal.class, searchBox, Entity::isAlive)) {
            if ((CrystalBot.INSTANCE == null || !CrystalBot.INSTANCE.isHiddenCrystal(crystal.getId()))
               && !(mc.player.distanceToSqr(crystal.position()) > rangeSq)
               && ScreenEffectBounds.visible(crystal, 128)) {
               this.list.add(crystal);
            }
         }

         return this.list;
      } else {
         return this.list;
      }
   }

   private void renderDefaultCrystals(Render3DEvent event, List<EndCrystal> crystals) {
      CrystalRenderer.renderCrystals(
         event,
         crystals,
         this,
         this.crystalFill.getValue(),
         this.crystalOutline.getValue(),
         this.crystalMode.getValue().drawsFill(),
         this.crystalMode.getValue().drawsLine(),
         this.lineWidth.getValueFloat()
      );
   }

   private void renderWaveFace(Render3DEvent event, List<EndCrystal> crystals) {
      CrystalRenderer.renderCrystals(
         event,
         crystals,
         this,
         this.waveColor.getValue(),
         ColorUtil.injectAlpha(this.crystalOutline.getValue(), 0),
         true,
         false,
         this.lineWidth.getValueFloat()
      );
   }

   private void renderWaveGlow(Render3DEvent event, List<EndCrystal> crystals) {
      if (mc.player != null && FlowerClient.SHADER != null && !crystals.isEmpty()) {
         float radius = 1.0F;

         for (EndCrystal crystal : crystals) {
            double distSq = mc.player.distanceToSqr(crystal.position());
            radius = Math.max(radius, this.computeGlowRadius(Math.sqrt(distSq)));
         }

         float batchedRadius = Math.min(16.0F, radius * 1.2F);
         Color glow = this.waveGlowColor.getValue();
         FlowerClient.SHADER
            .applyCrystalGlow(
               () -> CrystalRenderer.renderCrystals(event, crystals, this, ColorUtil.injectAlpha(glow, 0), glow, false, true, 1.0F),
               batchedRadius,
               this.glowStrength.getValueFloat()
            );
      }
   }

   private void renderWaveCore(Render3DEvent event, List<EndCrystal> crystals) {
      CrystalRenderer.renderCrystals(
         event,
         crystals,
         this,
         ColorUtil.injectAlpha(this.waveColor.getValue(), 0),
         this.waveCoreColor.getValue(),
         false,
         true,
         this.waveCoreWidth.getValueFloat()
      );
   }

   private void renderShaderCrystals(Render3DEvent event, List<EndCrystal> crystals, float lineWidth) {
      CrystalRenderer.renderCrystals(
         event,
         crystals,
         this,
         ColorUtil.injectAlpha(this.crystalFill.getValue(), 0),
         ColorUtil.injectAlpha(this.crystalOutline.getValue(), 255),
         false,
         true,
         lineWidth
      );
   }

   public boolean chams(Entity entity) {
      if (!(entity instanceof EndCrystal)) {
         if (entity instanceof Slime) {
            return this.Slimes.getValue();
         } else if (entity instanceof Player) {
            return this.Players.getValue();
         } else if (entity instanceof Villager || entity instanceof WanderingTrader) {
            return this.Villagers.getValue();
         } else if (entity instanceof Animal) {
            return this.Animals.getValue();
         } else {
            return entity instanceof Mob ? this.Mobs.getValue() : false;
         }
      } else {
         return !this.shouldRenderCustomCrystal() && this.Crystals.getValue() && this.crystalMode.getValue() != Chams.CrystalMode.Off;
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "Chams";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.crystal == setting) {
         return "crystal";
      } else if (this.cancelVanilla == setting) {
         return "cancelVanilla";
      } else if (this.customRender == setting) {
         return "customRender";
      } else if (this.crystalMode == setting) {
         return "crystalMode";
      } else if (this.shader == setting) {
         return "shader";
      } else if (this.shaderMode == setting) {
         return "shaderMode";
      } else if (this.crystalOutline == setting) {
         return "crystalOutline";
      } else if (this.crystalFill == setting) {
         return "crystalFill";
      } else if (this.waveGlass == setting) {
         return "waveGlass";
      } else if (this.waveFace == setting) {
         return "waveFace";
      } else if (this.waveColor == setting) {
         return "waveColor";
      } else if (this.waveSpeed == setting) {
         return "waveSpeed";
      } else if (this.waveScale == setting) {
         return "waveScale";
      } else if (this.waveStrength == setting) {
         return "waveStrength";
      } else if (this.waveOutline == setting) {
         return "waveOutline";
      } else if (this.waveCoreColor == setting) {
         return "waveCoreColor";
      } else if (this.waveCoreWidth == setting) {
         return "waveCoreWidth";
      } else if (this.waveGlow == setting) {
         return "waveGlow";
      } else if (this.waveGlowColor == setting) {
         return "waveGlowColor";
      } else if (this.glowRadius == setting) {
         return "glowRadius";
      } else if (this.glowStrength == setting) {
         return "glowStrength";
      } else if (this.crystalScale == setting) {
         return "crystalScale";
      } else if (this.lineWidth == setting) {
         return "lineWidth";
      } else if (this.range == setting) {
         return "range";
      } else if (this.throughWall == setting) {
         return "throughWall";
      } else if (this.Crystals == setting) {
         return "Crystals";
      } else if (this.Players == setting) {
         return "Players";
      } else if (this.Mobs == setting) {
         return "Mobs";
      } else if (this.Animals == setting) {
         return "Animals";
      } else if (this.Villagers == setting) {
         return "Villagers";
      } else if (this.Slimes == setting) {
         return "Slimes";
      } else {
         return this.hand == setting ? "hand" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum CrystalMode {
      Both(true, true),
      Fill(true, false),
      Line(false, true),
      Plain(false, false),
      Off(false, false);

      private final boolean fill;
      private final boolean line;

      CrystalMode(boolean fill, boolean line) {
         this.fill = fill;
         this.line = line;
      }

      public boolean drawsFill() {
         return this.fill;
      }

      public boolean drawsLine() {
         return this.line;
      }

      public boolean drawsCustomModel() {
         return this.fill || this.line;
      }
   }
}

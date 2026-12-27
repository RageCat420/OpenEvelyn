package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.core.impl.ShaderManager;
import Evelyn.asm.accessors.IGameRenderer;
import Evelyn.client.api.utils.render.EntityDrawing;
import Evelyn.client.api.utils.render.NativeCompositor;
import Evelyn.client.api.utils.render.NativePostEffect;
import Evelyn.client.api.utils.render.RenderTargetScope;
import Evelyn.client.api.utils.render.ScreenEffectBounds;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownExperienceBottle;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.phys.Vec3;

public class ShaderModule extends Module {
   public static ShaderModule INSTANCE;
   private final EnumSetting<ShaderModule.Page> page = this.add(new EnumSetting<>("Page", ShaderModule.Page.Shader));
   private final EnumSetting<ShaderModule.Mode> mode = this.add(new EnumSetting<>("Mode", ShaderModule.Mode.Solid, () -> this.page.is(ShaderModule.Page.Shader)));
   private final SliderSetting range = this.add(
      new SliderSetting(
         "Range",
         60.0,
         1.0,
         300.0,
         1.0,
         () -> this.page.is(ShaderModule.Page.Shader)
      )
   );
   private final SliderSetting lineWidth = this.add(
      new SliderSetting(
         "LineWidth",
         1.0,
         0.0,
         10.0,
         1.0,
         () -> this.page.is(ShaderModule.Page.Shader)
      )
   );
   private final BooleanSetting fastLines = this.add(new BooleanSetting("FastLines", false, () -> this.page.is(ShaderModule.Page.Shader) && this.lineWidth.getValueInt() > 2));
   private final SliderSetting glow = this.add(
      new SliderSetting(
         "Glow",
         1.0,
         0.0,
         5.0,
         0.05,
         () -> this.page.is(ShaderModule.Page.Shader)
      )
   );
   private final SliderSetting quality = this.add(
      new SliderSetting(
         "Quality",
         1.0,
         1.0,
         6.0,
         1.0,
         () -> this.page.is(ShaderModule.Page.Shader) && this.mode.is(ShaderModule.Mode.Bloom)
      )
   );
   private final BooleanSetting image = this.add(new BooleanSetting("Image", false, () -> this.page.is(ShaderModule.Page.Shader)));
   private final SliderSetting overlayAlpha = this.add(
      new SliderSetting(
         "OverlayAlpha",
         1.0,
         0.0,
         1.0,
         0.01,
         () -> this.page.is(ShaderModule.Page.Shader) && this.image.getValue()
      )
   );
   private final EnumSetting<ShaderModule.Decorator> decorator = this.add(
      new EnumSetting<>("Decorator", ShaderModule.Decorator.None, () -> this.page.is(ShaderModule.Page.Shader))
   );
   private final SliderSetting decoratorRadius = this.add(
      new SliderSetting(
         "DecoratorRadius",
         5.0,
         1.0,
         20.0,
         1.0,
         () -> this.page.is(ShaderModule.Page.Shader) && !this.decorator.is(ShaderModule.Decorator.None)
      )
   );
   private final SliderSetting decoratorAlpha = this.add(
      new SliderSetting(
         "DecoratorAlpha",
         1.0,
         0.0,
         1.0,
         0.01,
         () -> this.page.is(ShaderModule.Page.Shader) && !this.decorator.is(ShaderModule.Decorator.None)
      )
   );
   private final ColorSetting fill = this.add(new ColorSetting("Fill", new Color(189, 153, 255, 120), () -> this.page.is(ShaderModule.Page.Color)));
   private final ColorSetting fillSecond = this.add(
      new ColorSetting("FillSecond", new Color(111, 89, 154, 115), () -> this.page.is(ShaderModule.Page.Color) && this.mode.is(ShaderModule.Mode.Gradient))
   );
   private final ColorSetting outline = this.add(new ColorSetting("Outline", new Color(189, 153, 255, 255), () -> this.page.is(ShaderModule.Page.Color)));
   private final ColorSetting outlineSecond = this.add(
      new ColorSetting("OutlineSecond", new Color(124, 94, 238, 255), () -> this.page.is(ShaderModule.Page.Color) && this.mode.is(ShaderModule.Mode.Gradient))
   );
   private final SliderSetting step = this.add(
      new SliderSetting(
         "Step",
         0.5,
         0.1,
         2.0,
         0.05,
         () -> this.page.is(ShaderModule.Page.Color) && this.mode.is(ShaderModule.Mode.Gradient)
      )
   );
   private final SliderSetting speed = this.add(
      new SliderSetting(
         "Speed",
         1.0,
         0.1,
         5.0,
         0.05,
         () -> this.page.is(ShaderModule.Page.Color) && this.mode.is(ShaderModule.Mode.Gradient)
      )
   );
   private final SliderSetting fillSpeed = this.add(
      new SliderSetting(
         "FillSpeed",
         1.0,
         0.0,
         5.0,
         0.05,
         () -> this.page.is(ShaderModule.Page.Color) && this.mode.is(ShaderModule.Mode.Rainbow)
      )
   );
   private final SliderSetting outlineSpeed = this.add(
      new SliderSetting(
         "OutlineSpeed",
         1.0,
         0.0,
         5.0,
         0.05,
         () -> this.page.is(ShaderModule.Page.Color) && this.mode.is(ShaderModule.Mode.Rainbow)
      )
   );
   private final SliderSetting fillStrength = this.add(
      new SliderSetting(
         "FillStrength",
         1.0,
         0.0,
         5.0,
         0.05,
         () -> this.page.is(ShaderModule.Page.Color) && this.mode.is(ShaderModule.Mode.Rainbow)
      )
   );
   private final SliderSetting outlineStrength = this.add(
      new SliderSetting(
         "OutlineStrength",
         1.0,
         0.0,
         5.0,
         0.05,
         () -> this.page.is(ShaderModule.Page.Color) && this.mode.is(ShaderModule.Mode.Rainbow)
      )
   );
   private final BooleanSetting hands = this.target("Hands", true);
   private final BooleanSetting handsFill = this.target("HandsFill", true);
   private final BooleanSetting handsOutline = this.target("HandsOutline", true);
   private final BooleanSetting crystals = this.target("Crystals", false);
   private final SliderSetting crystalRange = this.add(
      new SliderSetting(
         "CrystalRange",
         60.0,
         1.0,
         300.0,
         1.0,
         () -> this.page.is(ShaderModule.Page.Target) && this.crystals.getValue()
      )
   );
   private final BooleanSetting items = this.target("Items", false);
   private final SliderSetting itemRange = this.add(
      new SliderSetting(
         "ItemRange",
         60.0,
         1.0,
         300.0,
         1.0,
         () -> this.page.is(ShaderModule.Page.Target) && this.items.getValue()
      )
   );
   private final BooleanSetting animals = this.target("Animals", false);
   private final BooleanSetting hostiles = this.target("Hostiles", false);
   private final BooleanSetting players = this.target("Players", false);
   private final BooleanSetting self = this.target("Self", false);
   private final BooleanSetting exp = this.target("Exp", false);
   private final BooleanSetting pearls = this.target("Pearls", false);
   private final BooleanSetting minecarts = this.target("Minecarts", false);
   private final BooleanSetting dead = this.target("Dead", false);
   private final EnumMap<ShaderModule.Mode, NativePostEffect> enumMap = new EnumMap<>(ShaderModule.Mode.class);
   private final List<Entity> targets = new ArrayList<>();
   private final long startTimeNanos = System.nanoTime();
   private RenderTarget renderTarget;
   private PoseStack poseStack;
   private boolean capturing;

   public ShaderModule() {
      super("Shader", Module.Category.Render);
      this.setChinese("着色器");
      INSTANCE = this;
      RenderPorts.installShader(this);
   }

   private BooleanSetting target(String name, boolean defaultValue) {
      return this.add(new BooleanSetting(name, defaultValue, () -> this.page.is(ShaderModule.Page.Target)));
   }

   @Override
   public String getInfo() {
      return this.mode.getValue().name();
   }

   public boolean isCapturing() {
      return this.capturing;
   }

   public boolean shouldRender(Entity entity) {
      if (mc.player == null || entity == null) {
         return false;
      }

      if (!entity.isAlive() && !this.dead.getValue()) {
         return false;
      }

      double targetRange = entity instanceof EndCrystal ? this.crystalRange.getValue() : (entity instanceof ItemEntity ? this.itemRange.getValue() : this.range.getValue());
      if (mc.player.distanceToSqr(entity) > targetRange * targetRange) {
         return false;
      }

      if (entity instanceof EndCrystal) {
         return this.crystals.getValue();
      }

      if (entity instanceof Player) {
         return entity != mc.player ? this.players.getValue() : this.self.getValue() && !mc.options.getCameraType().isFirstPerson();
      }

      if (entity instanceof ItemEntity) {
         return this.items.getValue();
      }

      if (entity instanceof ThrownExperienceBottle) {
         return this.exp.getValue();
      }

      if (entity instanceof ThrownEnderpearl) {
         return this.pearls.getValue();
      }

      if (entity instanceof AbstractMinecart) {
         return this.minecarts.getValue();
      }

      return switch (entity.getType().getCategory()) {
         case MONSTER -> this.hostiles.getValue();
         case CREATURE, WATER_CREATURE, WATER_AMBIENT, AMBIENT -> this.animals.getValue();
         default -> false;
      };
   }

   @Override
   public void onRender3D(PoseStack matrices) {
      if (!nullCheck()) {
         this.poseStack = !this.hands.getValue() || !this.handsFill.getValue() && !this.handsOutline.getValue() ? null : matrices;
         this.targets.clear();

         for (Entity entity : mc.level.entitiesForRendering()) {
            if (this.shouldRender(entity) && ScreenEffectBounds.visible(entity, this.computePixelPadding())) {
               this.targets.add(entity);
            }
         }

         if (!this.targets.isEmpty()) {
            Vec3 cameraPos = mc.gameRenderer.getMainCamera().position();
            this.targets.sort(Comparator.comparingDouble(entityx -> cameraPos.distanceToSqr(entityx.position())));
            this.renderWithEffect(() -> this.renderTargets(matrices, cameraPos), false);
         }
      }
   }

   private void renderTargets(PoseStack matrices, Vec3 cameraPos) {
      float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);

      for (Entity entity : this.targets) {
         EntityDrawing.submit(entity, matrices, partial);
      }

      mc.gameRenderer.getFeatureRenderDispatcher().renderAllFeatures();
      mc.renderBuffers().bufferSource().endBatch();
   }

   public void renderHands() {
      PoseStack matrices = this.poseStack;
      this.poseStack = null;
      if (this.isOn() && this.hands.getValue() && (this.handsFill.getValue() || this.handsOutline.getValue()) && matrices != null && !nullCheck()) {
         this.renderWithEffect(
            () -> ((IGameRenderer)mc.gameRenderer)
               .IRenderHand(
                  mc.gameRenderer.getGameRenderState().levelRenderState.cameraRenderState,
                  mc.getDeltaTracker().getGameTimeDeltaPartialTick(true),
                  matrices.last().pose()
               ),
            true
         );
      }
   }

   private void renderWithEffect(Runnable renderer, boolean handPass) {
      NativePostEffect effect = this.enumMap
         .computeIfAbsent(this.mode.getValue(), selected -> NativePostEffect.of("mio_" + selected.name().toLowerCase(Locale.ROOT)));
      RenderTarget main = mc.getMainRenderTarget();
      if (this.renderTarget == null) {
         this.renderTarget = new ShaderManager.MyFramebuffer(main.width, main.height);
      } else if (this.renderTarget.width != main.width || this.renderTarget.height != main.height) {
         this.renderTarget.resize(main.width, main.height);
      }

      mc.renderBuffers().bufferSource().endBatch();
      this.applyUniforms(effect, handPass);
      RenderSystem.getDevice()
         .createCommandEncoder()
         .clearColorAndDepthTextures(this.renderTarget.getColorTexture(), 0, this.renderTarget.getDepthTexture(), 1.0);
      this.capturing = true;

      try {
         try (RenderTargetScope capture = new RenderTargetScope(this.renderTarget)) {
            renderer.run();
            mc.gameRenderer.getFeatureRenderDispatcher().renderAllFeatures();
            mc.renderBuffers().bufferSource().endBatch();
         }

         int pixelPadding = this.computePixelPadding();

         try (ScreenEffectBounds bounds = handPass ? ScreenEffectBounds.full() : ScreenEffectBounds.entities(this.targets, pixelPadding)) {
            RenderTarget output = effect.process(this.renderTarget);
            NativeCompositor.overlay(output, RenderTargetScope.color(), false);
         }
      } finally {
         this.capturing = false;
      }
   }

   private int computePixelPadding() {
      return (int)Math.max(
         128.0,
         Math.ceil(
            Math.abs(this.lineWidth.getValue())
                  * Math.max(1.0, this.quality.getValue())
                  * 4.0
               + 16.0
         )
      );
   }

   private void applyUniforms(NativePostEffect shader, boolean handPass) {
      boolean drawFill = !handPass || this.handsFill.getValue();
      boolean drawOutline = !handPass || this.handsOutline.getValue();
      int width = drawOutline ? this.lineWidth.getValueInt() : 0;
      float time = (float)(System.nanoTime() - this.startTimeNanos) / 1e+09F;
      shader.setUniformValue("u_Image", this.image.getValue() ? 1.0F : 0.0F);
      shader.setUniformValue("u_OverlayAlpha", this.overlayAlpha.getValueFloat());
      shader.setUniformValue("u_Width", width);
      shader.setUniformValue("u_Radius", width);
      shader.setUniformValue("u_FastLines", this.fastLines.getValue() ? 1.0F : 0.0F);
      shader.setUniformValue("u_ShapeMode", drawFill ? (drawOutline ? 2 : 1) : 0.0F);
      shader.setUniformValue("u_GlowMultiplier", this.glow.getValueFloat());
      shader.setUniformValue("u_GlowQuality", this.quality.getValueInt());
      shader.setUniformValue("u_Dots", this.decorator.getValue().ordinal());
      shader.setUniformValue("u_DotsRadius", this.decoratorRadius.getValueInt());
      shader.setUniformValue("u_DotsAlpha", this.decoratorAlpha.getValueFloat());
      setColorUniform(shader, "u_FillColor", this.fill.getValue(), drawFill);
      setColorUniform(shader, "u_FillColor2", this.fillSecond.getValue(), drawFill);
      setColorUniform(shader, "u_OutlineColor", this.outline.getValue(), drawOutline);
      setColorUniform(shader, "u_OutlineColor2", this.outlineSecond.getValue(), drawOutline);
      setColorUniform(shader, "u_Fill", this.fill.getValue(), drawFill);
      setColorUniform(shader, "u_Outline", this.outline.getValue(), drawOutline);
      shader.setUniformValue("u_Time", time * this.speed.getValueFloat());
      shader.setUniformValue("u_Step", this.step.getValueFloat());
      shader.setUniformValue("u_Fill_Offset", time * 0.1F * this.fillSpeed.getValueFloat());
      shader.setUniformValue("u_Outline_Offset", time * 0.1F * this.outlineSpeed.getValueFloat());
      shader.setUniformValue("u_Fill_Strength", this.fillStrength.getValueFloat());
      shader.setUniformValue("u_Outline_Strength", this.outlineStrength.getValueFloat());
      RenderPorts.shaderUniforms(shader);
   }

   private static void setColorUniform(NativePostEffect shader, String uniform, Color color, boolean enabled) {
      shader.setUniformValue(
         uniform,
         color.getRed() / 255.0F,
         color.getGreen() / 255.0F,
         color.getBlue() / 255.0F,
         enabled ? color.getAlpha() / 255.0F : 0.0F
      );
   }

   @Override
   public void onDisable() {
      this.poseStack = null;
      this.targets.clear();
      if (this.renderTarget != null) {
         this.renderTarget.destroyBuffers();
         this.renderTarget = null;
      }
   }

   @Override
   public void onLogout() {
      this.onDisable();
   }

   @Override
   public String flowerConfigClassId() {
      return "ShaderModule";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.page == setting) {
         return "page";
      } else if (this.mode == setting) {
         return "mode";
      } else if (this.range == setting) {
         return "range";
      } else if (this.lineWidth == setting) {
         return "lineWidth";
      } else if (this.fastLines == setting) {
         return "fastLines";
      } else if (this.glow == setting) {
         return "glow";
      } else if (this.quality == setting) {
         return "quality";
      } else if (this.image == setting) {
         return "image";
      } else if (this.overlayAlpha == setting) {
         return "overlayAlpha";
      } else if (this.decorator == setting) {
         return "decorator";
      } else if (this.decoratorRadius == setting) {
         return "decoratorRadius";
      } else if (this.decoratorAlpha == setting) {
         return "decoratorAlpha";
      } else if (this.fill == setting) {
         return "fill";
      } else if (this.fillSecond == setting) {
         return "fillSecond";
      } else if (this.outline == setting) {
         return "outline";
      } else if (this.outlineSecond == setting) {
         return "outlineSecond";
      } else if (this.step == setting) {
         return "step";
      } else if (this.speed == setting) {
         return "speed";
      } else if (this.fillSpeed == setting) {
         return "fillSpeed";
      } else if (this.outlineSpeed == setting) {
         return "outlineSpeed";
      } else if (this.fillStrength == setting) {
         return "fillStrength";
      } else if (this.outlineStrength == setting) {
         return "outlineStrength";
      } else if (this.hands == setting) {
         return "hands";
      } else if (this.handsFill == setting) {
         return "handsFill";
      } else if (this.handsOutline == setting) {
         return "handsOutline";
      } else if (this.crystals == setting) {
         return "crystals";
      } else if (this.crystalRange == setting) {
         return "crystalRange";
      } else if (this.items == setting) {
         return "items";
      } else if (this.itemRange == setting) {
         return "itemRange";
      } else if (this.animals == setting) {
         return "animals";
      } else if (this.hostiles == setting) {
         return "hostiles";
      } else if (this.players == setting) {
         return "players";
      } else if (this.self == setting) {
         return "self";
      } else if (this.exp == setting) {
         return "exp";
      } else if (this.pearls == setting) {
         return "pearls";
      } else if (this.minecarts == setting) {
         return "minecarts";
      } else {
         return this.dead == setting ? "dead" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum Decorator {
      None,
      Dots,
      Grid;
   }

   public enum Mode {
      Solid,
      Rainbow,
      Gradient,
      Bloom,
      Truchet,
      Lines,
      Flowers,
      Soup,
      Fluid,
      Circle,
      Smooth;
   }

   public enum Page {
      Shader,
      Color,
      Target;
   }
}

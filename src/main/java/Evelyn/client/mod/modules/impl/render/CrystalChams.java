package Evelyn.client.mod.modules.impl.render;

import Evelyn.client.api.utils.render.EntityRenderMetadata;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.combat.CrystalBot;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;

public final class CrystalChams extends Module {
   public static CrystalChams INSTANCE;
   public final EnumSetting<CrystalChams.Page> page = this.add(new EnumSetting<>("Page", CrystalChams.Page.COLOR));
   public final SliderSetting scale = this.add(
      new SliderSetting(
         "Scale",
         1.0,
         0.1,
         4.0,
         0.1,
         this::colorPage
      )
   );
   public final SliderSetting modelAlpha = this.add(
      new SliderSetting(
         "ModelAlpha",
         255.0,
         0.0,
         255.0,
         1.0,
         this::colorPage
      )
   );
   public final BooleanSetting renderCore = this.add(new BooleanSetting("VanillaCore", true, this::colorPage));
   public final SliderSetting coreScale = this.add(
      new SliderSetting(
         "CoreScale",
         1.0,
         0.0,
         3.0,
         0.05,
         this::colorPage
      )
   );
   public final BooleanSetting renderInner = this.add(new BooleanSetting("VanillaInner", true, this::colorPage));
   public final SliderSetting innerScale = this.add(
      new SliderSetting(
         "InnerScale",
         1.0,
         0.0,
         3.0,
         0.05,
         this::colorPage
      )
   );
   public final BooleanSetting renderOuter = this.add(new BooleanSetting("VanillaOuter", true, this::colorPage));
   public final SliderSetting outerScale = this.add(
      new SliderSetting(
         "OuterScale",
         1.0,
         0.0,
         3.0,
         0.05,
         this::colorPage
      )
   );
   public final BooleanSetting renderBase = this.add(new BooleanSetting("VanillaBase", true, this::colorPage));
   public final SliderSetting baseScale = this.add(
      new SliderSetting(
         "BaseScale",
         1.0,
         0.0,
         3.0,
         0.05,
         this::colorPage
      )
   );
   public final BooleanSetting filled = this.add(new BooleanSetting("Filled", true, this::colorPage));
   public final BooleanSetting fillCore = this.add(new BooleanSetting("FillCore", true, this::colorPage));
   public final BooleanSetting fillInner = this.add(new BooleanSetting("FillInner", true, this::colorPage));
   public final BooleanSetting fillOuter = this.add(new BooleanSetting("FillOuter", true, this::colorPage));
   public final BooleanSetting fillBase = this.add(new BooleanSetting("FillBase", true, this::colorPage));
   public final BooleanSetting filledDepth = this.add(new BooleanSetting("FilledDepth", true, this::colorPage));
   public final ColorSetting filledColor = this.add(new ColorSetting("FilledColor", new Color(133, 255, 200, 63), this::colorPage));
   public final BooleanSetting outline = this.add(new BooleanSetting("Outline", true, this::colorPage));
   public final BooleanSetting outlineCore = this.add(new BooleanSetting("OutlineCore", true, this::colorPage));
   public final BooleanSetting outlineInner = this.add(new BooleanSetting("OutlineInner", true, this::colorPage));
   public final BooleanSetting outlineOuter = this.add(new BooleanSetting("OutlineOuter", true, this::colorPage));
   public final BooleanSetting outlineBase = this.add(new BooleanSetting("OutlineBase", true, this::colorPage));
   public final BooleanSetting outlineDepth = this.add(new BooleanSetting("OutlineDepth", false, this::colorPage));
   public final ColorSetting outlineColor = this.add(new ColorSetting("OutlineColor", new Color(133, 255, 200, 200), this::colorPage));
   public final SliderSetting lineWidth = this.add(
      new SliderSetting(
         "LineWidth",
         2.0,
         0.25,
         8.0,
         0.25,
         this::colorPage
      )
   );
   public final BooleanSetting throughWall = this.add(new BooleanSetting("ThroughWall", true, this::colorPage));
   public final SliderSetting range = this.add(
      new SliderSetting(
         "Range",
         16.0,
         0.0,
         64.0,
         0.5,
         this::colorPage
      )
   );
   public final BooleanSetting spin = this.add(new BooleanSetting("Spin", false, this::animationPage));
   public final SliderSetting spinSpeed = this.add(
      new SliderSetting(
         "SpinSpeed",
         1.0,
         0.0,
         5.0,
         0.1,
         () -> this.animationPage() && this.spin.getValue()
      )
   );
   public final BooleanSetting bob = this.add(new BooleanSetting("Bob", false, this::animationPage));
   public final SliderSetting bobHeight = this.add(
      new SliderSetting(
         "BobHeight",
         1.0,
         0.0,
         3.0,
         0.05,
         () -> this.animationPage() && this.bob.getValue()
      )
   );
   public final BooleanSetting baseHeight = this.add(new BooleanSetting("BaseHeight", false, this::animationPage));
   public final SliderSetting baseHeightOffset = this.add(
      new SliderSetting(
         "BaseHeightOffset",
         0.0,
         -1.0,
         2.0,
         0.05,
         () -> this.animationPage() && this.baseHeight.getValue()
      )
   );

   public CrystalChams() {
      super("CrystalChams", "独立水晶上色：原版分层、填充、描边和动画。", Module.Category.Render);
      this.setChinese("水晶上色");
      INSTANCE = this;
   }

   private boolean colorPage() {
      return this.page.is(CrystalChams.Page.COLOR);
   }

   private boolean animationPage() {
      return this.page.is(CrystalChams.Page.ANIMATION);
   }

   public boolean shouldRender(EndCrystal crystal) {
      if (this.isOn() && mc.player != null && mc.level != null && crystal != null && crystal.isAlive()) {
         if (crystal.level() != mc.level) {
            return false;
         }

         CrystalBot crystalBot = CrystalBot.INSTANCE;
         return crystalBot != null && crystalBot.isHiddenCrystal(crystal.getId()) ? false : mc.player.distanceToSqr(crystal) <= this.range.getValue() * this.range.getValue();
      } else {
         return false;
      }
   }

   public boolean applies(Object state) {
      return state instanceof EndCrystalRenderState
         && state instanceof EntityRenderMetadata entityRenderMetadata
         && entityRenderMetadata.flowerEntity() instanceof EndCrystal crystal
         && this.shouldRender(crystal)
         && (ShaderModule.INSTANCE == null || !ShaderModule.INSTANCE.isCapturing());
   }

   public boolean fillDepth() {
      return this.filledDepth.getValue() && !this.throughWall.getValue();
   }

   public boolean lineDepth() {
      return this.outlineDepth.getValue() && !this.throughWall.getValue();
   }

   public float bobY(float time) {
      float vanillaY = EndCrystalRenderer.getY(time);
      return this.bob.getValue() ? (vanillaY + 1.0F) * this.bobHeight.getValueFloat() - 1.0F : vanillaY;
   }

   public float layerScale(int layer) {
      double outerScaleValue = switch (layer) {
         case 0 -> this.outerScale.getValue();
         case 1 -> this.innerScale.getValue();
         case 2 -> this.coreScale.getValue();
         default -> this.baseScale.getValue();
      };
      return Double.isFinite(outerScaleValue)
         ? (float)Math.clamp(outerScaleValue, 0.0, 3.0)
         : 1.0F;
   }

   public float transformScale(int layer) {
      float resolvedScale = this.layerScale(layer);
      return resolvedScale > 0.0F ? resolvedScale : 1.0F;
   }

   public boolean vanilla(int layer) {
      if (this.layerScale(layer) > 0.0F) {
         switch (layer) {
            case 0:
               if (this.renderOuter.getValue()) {
                  return true;
               }
               break;
            case 1:
               if (this.renderInner.getValue()) {
                  return true;
               }
               break;
            case 2:
               if (this.renderCore.getValue()) {
                  return true;
               }
               break;
            default:
               if (this.renderBase.getValue()) {
                  return true;
               }
         }
      }

      return false;
   }

   public boolean fill(int layer) {
      if (this.filled.getValue() && this.layerScale(layer) > 0.0F) {
         switch (layer) {
            case 0:
               if (this.fillOuter.getValue()) {
                  return true;
               }
               break;
            case 1:
               if (this.fillInner.getValue()) {
                  return true;
               }
               break;
            case 2:
               if (this.fillCore.getValue()) {
                  return true;
               }
               break;
            default:
               if (this.fillBase.getValue()) {
                  return true;
               }
         }
      }

      return false;
   }

   public boolean line(int layer) {
      if (this.outline.getValue() && this.layerScale(layer) > 0.0F) {
         switch (layer) {
            case 0:
               if (this.outlineOuter.getValue()) {
                  return true;
               }
               break;
            case 1:
               if (this.outlineInner.getValue()) {
                  return true;
               }
               break;
            case 2:
               if (this.outlineCore.getValue()) {
                  return true;
               }
               break;
            default:
               if (this.outlineBase.getValue()) {
                  return true;
               }
         }
      }

      return false;
   }

   @Override
   public String flowerConfigClassId() {
      return "CrystalChams";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (setting == this.page) {
         return "page";
      } else if (setting == this.scale) {
         return "scale";
      } else if (setting == this.modelAlpha) {
         return "modelAlpha";
      } else if (setting == this.renderCore) {
         return "renderCore";
      } else if (setting == this.coreScale) {
         return "coreScale";
      } else if (setting == this.renderInner) {
         return "renderInner";
      } else if (setting == this.innerScale) {
         return "innerScale";
      } else if (setting == this.renderOuter) {
         return "renderOuter";
      } else if (setting == this.outerScale) {
         return "outerScale";
      } else if (setting == this.renderBase) {
         return "renderBase";
      } else if (setting == this.baseScale) {
         return "baseScale";
      } else if (setting == this.filled) {
         return "filled";
      } else if (setting == this.fillCore) {
         return "fillCore";
      } else if (setting == this.fillInner) {
         return "fillInner";
      } else if (setting == this.fillOuter) {
         return "fillOuter";
      } else if (setting == this.fillBase) {
         return "fillBase";
      } else if (setting == this.filledDepth) {
         return "filledDepth";
      } else if (setting == this.filledColor) {
         return "filledColor";
      } else if (setting == this.outline) {
         return "outline";
      } else if (setting == this.outlineCore) {
         return "outlineCore";
      } else if (setting == this.outlineInner) {
         return "outlineInner";
      } else if (setting == this.outlineOuter) {
         return "outlineOuter";
      } else if (setting == this.outlineBase) {
         return "outlineBase";
      } else if (setting == this.outlineDepth) {
         return "outlineDepth";
      } else if (setting == this.outlineColor) {
         return "outlineColor";
      } else if (setting == this.lineWidth) {
         return "lineWidth";
      } else if (setting == this.throughWall) {
         return "throughWall";
      } else if (setting == this.range) {
         return "range";
      } else if (setting == this.spin) {
         return "spin";
      } else if (setting == this.spinSpeed) {
         return "spinSpeed";
      } else if (setting == this.bob) {
         return "bob";
      } else if (setting == this.bobHeight) {
         return "bobHeight";
      } else if (setting == this.baseHeight) {
         return "baseHeight";
      } else if (setting == this.baseHeightOffset) {
         return "baseHeightOffset";
      } else if (setting == this.drawn) {
         return "drawn";
      } else {
         return setting == this.getBindSetting() ? "bindSetting" : null;
      }
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      return null;
   }

   public enum Page {
      COLOR,
      ANIMATION;
   }
}

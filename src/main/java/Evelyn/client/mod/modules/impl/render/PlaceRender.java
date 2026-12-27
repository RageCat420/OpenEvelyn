package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.PlaceBlockEvent;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.math.Easing;
import Evelyn.client.api.utils.math.FadeUtils;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.render.ColorUtil;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.HashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

public class PlaceRender extends Module {
   public static final HashMap<BlockPos, PlaceRender.PlacePos> renderMap = new HashMap<>();
   public static PlaceRender INSTANCE;
   public final SliderSetting fadeTime = this.add(new SliderSetting("FadeTime", 500, 0, 3000));
   public final SliderSetting timeout = this.add(new SliderSetting("TimeOut", 500, 0, 3000));
   private final ColorSetting box = this.add(new ColorSetting("Box", new Color(255, 255, 255, 255)).injectBoolean(true));
   private final ColorSetting fill = this.add(new ColorSetting("Fill", new Color(255, 255, 255, 100)).injectBoolean(true));
   private final ColorSetting tryPlaceBox = this.add(new ColorSetting("TryPlaceBox", new Color(178, 178, 178, 255)).injectBoolean(true));
   private final ColorSetting tryPlaceFill = this.add(new ColorSetting("TryPlaceFill", new Color(255, 119, 119, 157)).injectBoolean(true));
   private final BooleanSetting noFail = this.add(new BooleanSetting("NoFail", false));
   private final EnumSetting<Easing> enumSetting = this.add(new EnumSetting<>("Ease", Easing.CubicInOut));
   private final EnumSetting<PlaceRender.Mode> mode = this.add(new EnumSetting<>("Mode", PlaceRender.Mode.All));

   public PlaceRender() {
      this(true);
   }

   public PlaceRender(boolean defaultEnabled) {
      super("PlaceRender", Module.Category.Render);
      this.setChinese("放置显示");
      INSTANCE = this;
      if (defaultEnabled) {
         this.enable();
      }
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      renderMap.values().removeIf(v -> v.draw(matrixStack));
   }

   @Override
   public void onDisable() {
      renderMap.clear();
   }

   @Override
   public void onLogout() {
      renderMap.clear();
   }

   @EventListener
   public void onPlace(PlaceBlockEvent event) {
      if (FlowerClient.MODULE == null) {
         this.create(event.blockPos.immutable());
      }
   }

   public void create(BlockPos pos) {
      renderMap.put(pos, new PlaceRender.PlacePos(pos));
   }

   @Override
   public String flowerConfigClassId() {
      return "PlaceRender";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.fadeTime == setting) {
         return "fadeTime";
      } else if (this.timeout == setting) {
         return "timeout";
      } else if (this.box == setting) {
         return "box";
      } else if (this.fill == setting) {
         return "fill";
      } else if (this.tryPlaceBox == setting) {
         return "tryPlaceBox";
      } else if (this.tryPlaceFill == setting) {
         return "tryPlaceFill";
      } else if (this.noFail == setting) {
         return "noFail";
      } else if (this.enumSetting == setting) {
         return "ease";
      } else {
         return this.mode == setting ? "mode" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private enum Mode {
      Fade,
      Shrink,
      All;
   }

   public class PlacePos {
      public final FadeUtils fade = new FadeUtils((long)PlaceRender.this.fadeTime.getValue());
      public final BlockPos pos;
      public final Timer timer;
      public boolean isAir;

      public PlacePos(BlockPos placePos) {
         this.pos = placePos;
         this.timer = new Timer();
         this.isAir = true;
      }

      public boolean draw(PoseStack matrixStack) {
         if (this.isAir) {
            if (!PlaceRender.this.noFail.getValue() && Wrapper.mc.level.isEmptyBlock(this.pos)) {
               if (!this.timer.passedMs(PlaceRender.this.timeout.getValue())) {
                  this.fade.reset();
                  AABB aBox = new AABB(this.pos);
                  if (PlaceRender.this.tryPlaceFill.booleanValue) {
                     Render3DUtil.drawFill(matrixStack, aBox, PlaceRender.this.tryPlaceFill.getValue());
                  }

                  if (PlaceRender.this.tryPlaceBox.booleanValue) {
                     Render3DUtil.drawBox(matrixStack, aBox, PlaceRender.this.tryPlaceBox.getValue());
                  }
               }

               return false;
            }

            this.isAir = false;
         }

         double quads = this.fade.ease(PlaceRender.this.enumSetting.getValue());
         if (quads == 1.0) {
            return true;
         }

         double alpha = PlaceRender.this.mode.getValue() != PlaceRender.Mode.Fade && PlaceRender.this.mode.getValue() != PlaceRender.Mode.All
            ? 1.0
            : 1.0 - quads;
         double size = PlaceRender.this.mode.getValue() != PlaceRender.Mode.Shrink && PlaceRender.this.mode.getValue() != PlaceRender.Mode.All
            ? 0.0
            : quads;
         AABB aBoxx = new AABB(this.pos)
            .inflate(
               -size * 0.5,
               -size * 0.5,
               -size * 0.5
            );
         if (PlaceRender.this.fill.booleanValue) {
            Render3DUtil.drawFill(
               matrixStack, aBoxx, ColorUtil.injectAlpha(PlaceRender.this.fill.getValue(), (int)(PlaceRender.this.fill.getValue().getAlpha() * alpha))
            );
         }

         if (PlaceRender.this.box.booleanValue) {
            Render3DUtil.drawBox(
               matrixStack, aBoxx, ColorUtil.injectAlpha(PlaceRender.this.box.getValue(), (int)(PlaceRender.this.box.getValue().getAlpha() * alpha))
            );
         }

         return false;
      }
   }
}

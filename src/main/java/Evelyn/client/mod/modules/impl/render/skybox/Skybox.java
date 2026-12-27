package Evelyn.client.mod.modules.impl.render.skybox;

import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import java.awt.Color;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import org.joml.Matrix4f;

public class Skybox extends Module {
   public static Skybox INSTANCE;
   public final ColorSetting horizonColor = this.add(new ColorSetting("Horizon", new Color(196, 79, 186)));
   public final ColorSetting nebula1Color = this.add(new ColorSetting("Nebula1", new Color(196, 79, 186)));
   public final ColorSetting nebula2Color = this.add(new ColorSetting("Nebula2", new Color(196, 79, 186)));
   public final ColorSetting uvStars1Color = this.add(new ColorSetting("UVStars1", new Color(196, 79, 186)));
   public final ColorSetting uvStars2Color = this.add(new ColorSetting("UVStars2", new Color(255, 255, 255)));
   public final ColorSetting stars1Color = this.add(new ColorSetting("Stars1", new Color(255, 255, 255)));
   public final ColorSetting stars2Color = this.add(new ColorSetting("Stars2", new Color(242, 163, 237)));
   public final BooleanSetting stars = this.add(new BooleanSetting("Stars", true));
   private static final CustomSkyRenderer SKY_RENDERER = new CustomSkyRenderer();

   public Skybox() {
      super("Skybox", "Custom skybox", Module.Category.Render);
      INSTANCE = this;
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)client -> SKY_RENDERER.close());
   }

   public void renderSky(Matrix4f positionMatrix, Matrix4f projectionMatrix, float tickDelta) {
      if (mc.level != null) {
         SKY_RENDERER.render(mc.level, tickDelta, positionMatrix, projectionMatrix);
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "Skybox";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.horizonColor == setting) {
         return "horizonColor";
      } else if (this.nebula1Color == setting) {
         return "nebula1Color";
      } else if (this.nebula2Color == setting) {
         return "nebula2Color";
      } else if (this.uvStars1Color == setting) {
         return "uvStars1Color";
      } else if (this.uvStars2Color == setting) {
         return "uvStars2Color";
      } else if (this.stars1Color == setting) {
         return "stars1Color";
      } else if (this.stars2Color == setting) {
         return "stars2Color";
      } else {
         return this.stars == setting ? "stars" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

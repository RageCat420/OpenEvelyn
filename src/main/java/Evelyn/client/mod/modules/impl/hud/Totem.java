package Evelyn.client.mod.modules.impl.hud;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;

public class Totem extends Module {
   public static Totem INSTANCE;
   public final BooleanSetting lockOnHotbar = this.add(new BooleanSetting("LockOnHotbar", true));
   public final SliderSetting posX = this.add(
      new SliderSetting(
         "PosX",
         0.0,
         0.0,
         1920.0,
         1.0
      )
   );
   public final SliderSetting posY = this.add(
      new SliderSetting(
         "PosY",
         150.0,
         0.0,
         1080.0,
         1.0
      )
   );
   private final int width = 16;
   private final int height = 16;

   public Totem() {
      super("Totem", Module.Category.HUD);
      this.setChinese("图腾");
      INSTANCE = this;
      var config = FlowerClient.CONFIG;
      if (config != null) {
         this.posX.setValue(config.getInt("totem_x", 0));
         this.posY.setValue(config.getInt("totem_y", 150));
         this.posX.injectTask(() -> config.set("totem_x", (int)this.posX.getValue()));
         this.posY.injectTask(() -> config.set("totem_y", (int)this.posY.getValue()));
      }
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
      if (mc.player != null) {
         Matrix3x2fStack matrixStack = drawContext.pose();
         int renderX;
         int renderY;
         if (this.lockOnHotbar.getValue()) {
            renderX = mc.getWindow().getScreenWidth() / 4 - 8;
            renderY = mc.getWindow().getGuiScaledHeight() - 16;
            renderY = mc.player.isCreative() ? renderY - 28 : renderY - 38;
         } else {
            renderX = (int)this.posX.getValue();
            renderY = (int)this.posY.getValue();
         }

         matrixStack.pushMatrix();
         int count = InventoryUtil.getItemCount(Items.TOTEM_OF_UNDYING);
         drawContext.item(Items.TOTEM_OF_UNDYING.getDefaultInstance(), renderX + 16 - 16, renderY + 16 - 16);
         String countText = String.valueOf(count);
         int textX = renderX + 16 - 16 + 16 - mc.font.width(countText) + 2;
         int textY = renderY + 16 - 16 + 16 - 9 + 2 + 2;
         drawContext.text(mc.font, countText, textX, textY, new Color(255, 255, 255, 255).getRGB(), true);
         matrixStack.popMatrix();
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "Totem";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.lockOnHotbar == setting) {
         return "lockOnHotbar";
      } else if (this.posX == setting) {
         return "posX";
      } else {
         return this.posY == setting ? "posY" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

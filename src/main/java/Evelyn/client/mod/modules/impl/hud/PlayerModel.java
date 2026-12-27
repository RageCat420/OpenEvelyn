package Evelyn.client.mod.modules.impl.hud;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.Render2DEvent;
import Evelyn.client.api.utils.math.SmoothAnimationUtil;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.visual.module.FlowerPortRuntime;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

public class PlayerModel extends Module implements HudElement {
   public static PlayerModel INSTANCE;
   private int elementX = 560;
   private int elementY = 240;
   private final SliderSetting modelSize = this.add(
      new SliderSetting(
         "ModelSize",
         36.0,
         5.0,
         200.0,
         1.0
      )
   );
   private final SmoothAnimationUtil smoothAnimationUtil = new SmoothAnimationUtil(
      0.0, 0.18, 0.05
   );
   private final SmoothAnimationUtil smoothAnimationUtil2 = new SmoothAnimationUtil(
      0.0, 0.18, 0.05
   );

   public PlayerModel() {
      super("PlayerModel", Module.Category.HUD);
      this.setChinese("玩家模型");
      INSTANCE = this;
   }

   @Override
   public String getElementName() {
      return this.getChinese() != null ? this.getChinese() : this.getName();
   }

   @Override
   public int getElementX() {
      return this.elementX;
   }

   @Override
   public void setElementX(int x) {
      this.elementX = x;
   }

   @Override
   public int getElementY() {
      return this.elementY;
   }

   @Override
   public void setElementY(int y) {
      this.elementY = y;
   }

   @Override
   public int getElementWidth() {
      int size = (int)this.modelSize.getValueFloat();
      return size * 2;
   }

   @Override
   public int getElementHeight() {
      int size = (int)this.modelSize.getValueFloat();
      return size * 2;
   }

   @Override
   public boolean isElementVisible() {
      return this.isOn();
   }

   @Override
   public void renderElement(GuiGraphicsExtractor context, float tickDelta) {
      if (this.isOn() && mc.player != null && !mc.options.hideGui) {
         this.renderPlayerModel(context);
      }
   }

   @EventListener
   public void onRender2D(Render2DEvent event) {
      if (FlowerPortRuntime.shouldRenderLegacyHud(this)) {
         if (this.isOn() && mc.player != null && !mc.options.hideGui) {
            this.renderPlayerModel(event.drawContext);
         }
      }
   }

   private void renderPlayerModel(GuiGraphicsExtractor context) {
      int size = (int)this.modelSize.getValueFloat();
      int left = this.elementX;
      int top = this.elementY;
      int right = left + this.getElementWidth();
      int bottom = top + this.getElementHeight();
      float centerX = (left + right) / 2.0F;
      float centerY = (top + bottom) / 2.0F;
      double windowWidth = mc.getWindow().getGuiScaledWidth();
      double windowHeight = mc.getWindow().getGuiScaledHeight();
      float rawLookX = (float)(centerX - mc.mouseHandler.xpos() * windowWidth / mc.getWindow().getScreenWidth());
      float rawLookY = (float)(centerY - mc.mouseHandler.ypos() * windowHeight / mc.getWindow().getScreenHeight());
      this.smoothAnimationUtil.setTarget(rawLookX);
      this.smoothAnimationUtil2.setTarget(rawLookY);
      float lookX = (float)this.smoothAnimationUtil.update();
      float lookY = (float)this.smoothAnimationUtil2.update();
      context.pose().pushMatrix();
      InventoryScreen.extractEntityInInventoryFollowsMouse(context, left, top, right, bottom, size, 0.0625F, lookX, lookY, mc.player);
      context.pose().popMatrix();
   }

   @Override
   public String flowerConfigClassId() {
      return "PlayerModel";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return this.modelSize == setting ? "modelSize" : super.flowerConfigSettingFieldId(setting);
   }
}

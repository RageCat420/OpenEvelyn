package Evelyn.visual.ui.hud;

import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.visual.module.Category;
import Evelyn.visual.setting.settings.EnumSetting;
import com.google.gson.JsonObject;

public final class LegacyHudModule extends EpsilonHudModule {
   private final HudElement element;
   private final int initialX;
   private final int initialY;
   private final boolean savePosition;

   public LegacyHudModule(Module module, HudElement hudElement) {
      this(module, hudElement, false);
   }

   public LegacyHudModule(Module module, final HudElement hudElement, boolean savePosition) {
      super(module.getName(), Category.RENDER, 0, 0, 40.0F, 12.0F);
      this.element = hudElement;
      this.savePosition = savePosition;
      this.initialX = hudElement == null ? 0 : hudElement.getElementX();
      this.initialY = hudElement == null ? 0 : hudElement.getElementY();
      this.attachFlower(module);
      if (hudElement != null) {
         this.addFlowerSetting(new EnumSetting<HudElement.AlignMode>("HUD Align", hudElement.getAlignMode()) {
            public HudElement.AlignMode get() {
               return hudElement.getAlignMode();
            }

            public void set(HudElement.AlignMode alignMode) {
               if (alignMode != null) {
                  hudElement.setAlignMode(alignMode);
               }
            }
         });
      }
   }

   public HudElement element() {
      return this.element;
   }

   @Override
   public String name() {
      return super.originalName();
   }

   @Override
   public String displayName() {
      return super.originalDisplayName();
   }

   @Override
   public float hudX(float defaultX) {
      return this.element == null ? defaultX - 6.0F : this.element.getElementX();
   }

   @Override
   public float hudY(float defaultY) {
      return this.element == null ? 32.0F : this.element.getElementY();
   }

   @Override
   public float hudWidth(float defaultWidth) {
      return this.element == null ? 4.0F : Math.max(4, this.element.getElementWidth());
   }

   @Override
   public float hudHeight(float defaultHeight) {
      return this.element == null ? 4.0F : Math.max(4, this.element.getDragBoundsHeight());
   }

   @Override
   public boolean canDrag() {
      return this.element != null && this.element.isDraggable();
   }

   @Override
   public void moveTo(float x, float y, float areaWidth, float areaHeight) {
      if (this.canDrag()) {
         this.element.setElementX(Math.round(Math.max(0.0F, Math.min(x, areaWidth - this.hudWidth(areaWidth)))));
         this.element.setElementY(Math.round(Math.max(0.0F, Math.min(y, areaHeight - this.hudHeight(areaHeight)))));
      }
   }

   @Override
   public void resetPosition() {
      if (this.element != null) {
         this.element.setElementX(this.initialX);
         this.element.setElementY(this.initialY);
      }
   }

   @Override
   public JsonObject toJson() {
      JsonObject json = super.toJson();
      if (this.savePosition && this.canDrag()) {
         boolean right = this.element.getAlignMode() == HudElement.AlignMode.RIGHT;
         json.addProperty("hudX", right ? this.element.getRightAnchorX() : this.element.getElementX());
         json.addProperty("hudY", this.element.getElementY());
      }
      return json;
   }

   @Override
   public void resetConfig(boolean restoreFlowerSettings) {
      super.resetConfig(restoreFlowerSettings);
      if (this.savePosition && this.canDrag()) {
         this.resetPosition();
      }
   }

   @Override
   public void fromJson(JsonObject json, boolean restoreFlowerSettings) {
      super.fromJson(json, restoreFlowerSettings);
      if (this.savePosition && this.canDrag()) {
         if (json.has("hudX") && json.get("hudX").isJsonPrimitive()) {
            int x = json.get("hudX").getAsInt();
            if (this.element.getAlignMode() == HudElement.AlignMode.RIGHT) {
               this.element.setRightAnchorX(x);
            } else {
               this.element.setElementX(x);
            }
         }
         if (json.has("hudY") && json.get("hudY").isJsonPrimitive()) {
            this.element.setElementY(json.get("hudY").getAsInt());
         }
      }
   }

   @Override
   public String editorLabel() {
      return this.displayName();
   }

   @Override
   protected boolean usesSharedOpacityLayer() {
      return false;
   }
}

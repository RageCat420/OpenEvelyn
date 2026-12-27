package Evelyn.visual.ui.clickgui;

record ClickGuiLayout(float x, float y, float width, float height, float railWidth, float moduleWidth) {
   static final float OUTER_MARGIN = 8.0F;

   static ClickGuiLayout of(int viewportWidth, int viewportHeight, float guiScale) {
      float outerMargin = Math.min(
         8.0F, Math.max(4.0F, Math.min(viewportWidth, viewportHeight) * 0.025F)
      );
      float innerWidth = Math.max(1.0F, viewportWidth - outerMargin * 2.0F);
      float innerHeight = Math.max(1.0F, viewportHeight - outerMargin * 2.0F);
      float clamped = clamp(guiScale, 0.65F, 1.25F);
      float clamped2 = clamp(
         viewportWidth * 0.56F * clamped,
         Math.min(viewportWidth * 0.36F, innerWidth),
         Math.min(viewportWidth * 0.78F, innerWidth)
      );
      float clamped3 = clamp(
         viewportHeight * 0.62F * clamped,
         Math.min(viewportHeight * 0.4F, innerHeight),
         Math.min(viewportHeight * 0.84F, innerHeight)
      );
      float minRailWidth = Math.min(46.0F, clamped2 * 0.14F);
      float maxRailWidth = Math.min(56.0F, clamped2);
      float minModuleWidth = Math.min(112.0F, clamped2 * 0.31F);
      float minDetailWidth = Math.min(150.0F, clamped2 * 0.49F);
      float clamped4 = clamp(clamped2 * 0.09F, minRailWidth, maxRailWidth);
      float clamped5 = clamp(clamped2 * 0.28F, minModuleWidth, Math.min(210.0F, clamped2 - clamped4));
      if (clamped2 - clamped4 - clamped5 < minDetailWidth) {
         clamped5 = Math.max(1.0F, clamped2 - clamped4 - minDetailWidth);
      }

      return new ClickGuiLayout((viewportWidth - clamped2) * 0.5F, (viewportHeight - clamped3) * 0.5F, clamped2, clamped3, clamped4, clamped5);
   }

   float moduleX() {
      return this.x + this.railWidth;
   }

   float headerHeight() {
      return Math.min(this.height, clamp(this.height * 0.085F, 34.0F, 44.0F));
   }

   float bodyY() {
      return this.y + this.headerHeight();
   }

   float bodyHeight() {
      return Math.max(0.0F, this.height - this.headerHeight());
   }

   float detailX() {
      return this.moduleX() + this.moduleWidth;
   }

   float detailWidth() {
      return this.width - this.railWidth - this.moduleWidth;
   }

   float moduleListY() {
      return this.y + this.moduleListOffset();
   }

   float moduleListHeight() {
      return Math.max(0.0F, this.height - this.moduleListOffset());
   }

   float settingsY() {
      return this.y + this.detailHeaderHeight();
   }

   float settingsHeight() {
      return Math.max(0.0F, this.height - this.detailHeaderHeight());
   }

   float categoryTop() {
      return Math.min(
         this.height,
         this.headerHeight()
            + Math.min(16.0F, Math.max(7.0F, this.bodyHeight() * 0.06F))
      );
   }

   float moduleListOffset() {
      float offset = this.bodyHeight() >= 54.0F ? 29.0F : 5.0F;
      return Math.min(this.height, this.headerHeight() + offset);
   }

   float detailHeaderHeight() {
      return Math.min(this.height, this.headerHeight() + this.inspectorHeaderHeight());
   }

   float inspectorHeaderHeight() {
      return Math.min(
         this.bodyHeight(), clamp(this.bodyHeight() * 0.31F, 68.0F, 88.0F)
      );
   }

   boolean contains(double mouseX, double mouseY) {
      return contains(mouseX, mouseY, this.x, this.y, this.width, this.height);
   }

   static boolean contains(double pointX, double pointY, float rectX, float rectY, float rectWidth, float rectHeight) {
      return pointX >= rectX && pointX < rectX + rectWidth && pointY >= rectY && pointY < rectY + rectHeight;
   }

   static float clamp(float num, float min2, float max2) {
      return Math.max(min2, Math.min(max2, num));
   }
}

package Evelyn.visual.ui.clickgui;

record ClickGuiLayout(float x, float y, float width, float height, float railWidth, float moduleWidth) {
   static final float OUTER_MARGIN = 8.0F;

   static ClickGuiLayout of(int var0, int var1, float var2) {
      float var3 = Math.min(
         8.0F, Math.max(4.0F, Math.min(var0, var1) * 0.025F)
      );
      float var4 = Math.max(1.0F, var0 - var3 * 2.0F);
      float var5 = Math.max(1.0F, var1 - var3 * 2.0F);
      float var6 = clamp(var2, 0.65F, 1.25F);
      float var7 = clamp(
         var0 * 0.56F * var6,
         Math.min(var0 * 0.36F, var4),
         Math.min(var0 * 0.78F, var4)
      );
      float var8 = clamp(
         var1 * 0.62F * var6,
         Math.min(var1 * 0.4F, var5),
         Math.min(var1 * 0.84F, var5)
      );
      float var9 = Math.min(46.0F, var7 * 0.14F);
      float var10 = Math.min(56.0F, var7);
      float var11 = Math.min(112.0F, var7 * 0.31F);
      float var12 = Math.min(150.0F, var7 * 0.49F);
      float var13 = clamp(var7 * 0.09F, var9, var10);
      float var14 = clamp(var7 * 0.28F, var11, Math.min(210.0F, var7 - var13));
      if (var7 - var13 - var14 < var12) {
         var14 = Math.max(1.0F, var7 - var13 - var12);
      }

      return new ClickGuiLayout((var0 - var7) * 0.5F, (var1 - var8) * 0.5F, var7, var8, var13, var14);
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
      float var1 = this.bodyHeight() >= 54.0F ? 29.0F : 5.0F;
      return Math.min(this.height, this.headerHeight() + var1);
   }

   float detailHeaderHeight() {
      return Math.min(this.height, this.headerHeight() + this.inspectorHeaderHeight());
   }

   float inspectorHeaderHeight() {
      return Math.min(
         this.bodyHeight(), clamp(this.bodyHeight() * 0.31F, 68.0F, 88.0F)
      );
   }

   boolean contains(double var1, double var3) {
      return contains(var1, var3, this.x, this.y, this.width, this.height);
   }

   static boolean contains(double var0, double var2, float var4, float var5, float var6, float var7) {
      return var0 >= var4 && var0 < var4 + var6 && var2 >= var5 && var2 < var5 + var7;
   }

   static float clamp(float var0, float var1, float var2) {
      return Math.max(var1, Math.min(var2, var0));
   }
}

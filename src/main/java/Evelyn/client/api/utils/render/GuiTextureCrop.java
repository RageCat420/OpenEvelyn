package Evelyn.client.api.utils.render;

public record GuiTextureCrop(int sourceX, int sourceY, int destinationX, int destinationY, int width, int height) {
   public static GuiTextureCrop of(int x0, int y0, int x1, int y1, int scale, int framebufferWidth, int framebufferHeight) {
      int left = x0 * scale;
      int bottom = framebufferHeight - y1 * scale;
      int sourceX = Math.max(0, left);
      int sourceY = Math.max(0, bottom);
      int width = Math.max(0, Math.min(framebufferWidth, x1 * scale) - sourceX);
      int height = Math.max(0, Math.min(framebufferHeight, framebufferHeight - y0 * scale) - sourceY);
      return new GuiTextureCrop(sourceX, sourceY, sourceX - left, sourceY - bottom, width, height);
   }
}

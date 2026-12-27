package Evelyn.client.mod.gui.windows;

import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.mod.gui.repository.RepositoryGuiScreen;
import Evelyn.client.mod.modules.Module;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class WindowsScreen extends Screen {
   public static WindowBase lastClickedWindow;
   public static WindowBase draggingWindow;
   private List<WindowBase> windows = new ArrayList<>();

   public WindowsScreen(WindowBase... windows) {
      super(Component.nullToEmpty("CustomWindows"));
      this.windows.clear();
      lastClickedWindow = null;
      this.windows = Arrays.stream(windows).toList();
   }

   public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
      if (Module.nullCheck()) {
      }

      this.windows.stream().filter(WindowBase::isVisible).forEach(w -> {
         if (w != lastClickedWindow) {
            w.render(context, mouseX, mouseY);
         }
      });
      if (lastClickedWindow != null && lastClickedWindow.isVisible()) {
         lastClickedWindow.render(context, mouseX, mouseY);
      }
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      double mouseX = event.x();
      double mouseY = event.y();
      int button = event.button();
      this.windows.forEach(w -> w.mouseReleased(mouseX, mouseY, button));
      return super.mouseReleased(event);
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      double mouseX = event.x();
      double mouseY = event.y();
      int button = event.button();
      this.windows.stream().filter(WindowBase::isVisible).forEach(wx -> wx.mouseClicked(mouseX, mouseY, button));
      int i = Wrapper.mc.getWindow().getGuiScaledWidth() / 2;
      float offset = this.windows.size() * 20.0F / -2.0F - 23.0F;
      if (Render2DUtil.isHovered(
         mouseX,
         mouseY,
         i + offset + 1.0F,
         Wrapper.mc.getWindow().getGuiScaledHeight() - 23,
         15.0,
         15.0
      )) {
         this.returnToMenu();
      }

      offset += 23.0F;

      for (WindowBase w : this.windows) {
         if (Render2DUtil.isHovered(
            mouseX,
            mouseY,
            i + offset,
            Wrapper.mc.getWindow().getGuiScaledHeight() - 24,
            17.0,
            17.0
         )) {
            w.setVisible(!w.isVisible());
         }

         offset += 20.0F;
      }

      return super.mouseClicked(event, doubleClick);
   }

   protected void returnToMenu() {
      Wrapper.mc.setScreen(RepositoryGuiScreen.getInstance());
   }

   public boolean keyPressed(KeyEvent event) {
      int keyCode = event.key();
      int scanCode = event.scancode();
      int modifiers = event.modifiers();
      this.windows.stream().filter(WindowBase::isVisible).forEach(w -> w.keyPressed(keyCode, scanCode, modifiers));
      return super.keyPressed(event);
   }

   public boolean charTyped(CharacterEvent event) {
      char key = (char)event.codepoint();
      int keyCode = 0;
      this.windows.stream().filter(WindowBase::isVisible).forEach(w -> w.charTyped(key, keyCode));
      return super.charTyped(event);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      this.windows.stream().filter(WindowBase::isVisible).forEach(w -> w.mouseScrolled((int)(verticalAmount * 5.0)));
      return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
   }
}

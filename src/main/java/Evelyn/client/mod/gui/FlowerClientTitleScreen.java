package Evelyn.client.mod.gui;

import Evelyn.client.api.utils.render.GuiDrawing;
import Evelyn.client.api.utils.render.GuiOpacity;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.mod.gui.accounts.MinecraftTokenAccountsScreen;
import Evelyn.client.mod.gui.background.ImageBackground;
import Evelyn.client.mod.gui.background.PhobosBackground;
import Evelyn.client.mod.gui.background.ShaderBackground;
import Evelyn.client.mod.gui.music.MusicPlayerScreen;
import Evelyn.client.mod.gui.repository.RepositoryGuiScreen;
import Evelyn.client.mod.gui.repository.RepositoryGuiStyle;
import Evelyn.client.mod.modules.impl.client.ClickGui;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.client.mod.modules.impl.client.MusicPlayer;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class FlowerClientTitleScreen extends TitleScreen {
   private static final Identifier LABELS = Identifier.fromNamespaceAndPath("flower", "textures/gui/title/labels.png");
   private final List<FlowerClientTitleScreen.MenuButton> menuButtons = new ArrayList<>();
   private final FlowerTitleAnimation opening = new FlowerTitleAnimation();
   private float unit;
   private float offsetY;
   private boolean chinese;

   public FlowerClientTitleScreen() {
      super(false, null);
   }

   public Component getNarrationMessage() {
      return Component.literal("Evelyn");
   }

   protected void init() {
      this.clearWidgets();
      this.menuButtons.clear();
      this.chinese = ClientSetting.INSTANCE != null && ClientSetting.INSTANCE.chinese.getValue();
      this.unit = Math.max(
         0.1F, Math.min(this.width / 960.0F, this.height / 540.0F)
      );
      this.offsetY = (this.height - 540.0F * this.unit) / 2.0F;
      float left = this.width / 2.0F - 330.0F * this.unit;
      this.addMenu(
         left,
         290.0F,
         316.0F,
         48.0F,
         FlowerClientTitleScreen.Label.SINGLE,
         0,
         b -> this.minecraft.setScreen(new SelectWorldScreen(this))
      );
      this.addMenu(
         left + 344.0F * this.unit,
         290.0F,
         316.0F,
         48.0F,
         FlowerClientTitleScreen.Label.MULTI,
         0,
         b -> this.minecraft.setScreen(new JoinMultiplayerScreen(this))
      );
      this.addMenu(
         left,
         357.0F,
         660.0F,
         46.0F,
         FlowerClientTitleScreen.Label.ACCOUNTS,
         1,
         b -> this.minecraft.setScreen(new MinecraftTokenAccountsScreen(this))
      );
      this.addMenu(
         left,
         423.0F,
         316.0F,
         42.0F,
         FlowerClientTitleScreen.Label.MODULES,
         2,
         b -> this.openModules()
      );
      this.addMenu(
         left + 344.0F * this.unit,
         423.0F,
         316.0F,
         42.0F,
         FlowerClientTitleScreen.Label.MUSIC,
         2,
         b -> this.minecraft.setScreen(new MusicPlayerScreen(MusicPlayer.SERVICE, MusicPlayer.CFG, this))
      );
      this.addMenu(
         this.width / 2.0F - 200.0F * this.unit,
         485.0F,
         400.0F,
         39.0F,
         FlowerClientTitleScreen.Label.OPTIONS,
         3,
         b -> this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options, false))
      );
      FlowerClientTitleScreen.MenuButton quit = this.addMenu(
         this.width - 163.0F * this.unit,
         498.0F,
         145.0F,
         32.0F,
         FlowerClientTitleScreen.Label.QUIT,
         3,
         b -> this.minecraft.stop()
      );
      quit.setY(Math.max(0, this.height - Math.round(42.0F * this.unit)));
      this.updateInteraction();
   }

   private FlowerClientTitleScreen.MenuButton addMenu(float x, float y, float w, float h, FlowerClientTitleScreen.Label label, int row, OnPress press) {
      FlowerClientTitleScreen.MenuButton button = new FlowerClientTitleScreen.MenuButton(
         Math.round(x),
         Math.round(this.offsetY + y * this.unit),
         Math.max(1, Math.round(w * this.unit)),
         Math.max(1, Math.round(h * this.unit)),
         label,
         row,
         press
      );
      this.menuButtons.add(button);
      this.addRenderableWidget(button);
      return button;
   }

   private void openModules() {
      ClickGui clickGui = ClickGui.getInstance();
      if (clickGui != null) {
         clickGui.prepareRepositoryScreen();
         RepositoryGuiStyle.getInstance().alphaValue = 1.0;
         this.minecraft.setScreen(RepositoryGuiScreen.getInstance());
      }
   }

   public void extractBackground(GuiGraphicsExtractor g, int x, int y, float delta) {
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      GuiDrawing.bind(g);
      float time = this.opening.seconds();
      ClientSetting.MainMenuBg mode = ClientSetting.INSTANCE == null ? ClientSetting.DEFAULT_MAIN_MENU_BG : ClientSetting.INSTANCE.mainMenuBg.getValue();
      switch (mode) {
         case IMAGE:
            ImageBackground.getInstance().render(g, this.width, this.height);
            break;
         case PHOBOS:
            PhobosBackground.getInstance().renderMenu(g);
            break;
         case SHADER:
            ShaderBackground.getInstance().render(g);
      }

      float reveal = FlowerTitleAnimation.smooth(FlowerTitleAnimation.fraction(time, 3.65F, 4.6F));
      if (time < 3.65F) {
         g.blurBeforeThisStratum();
      }

      g.fill(0, 0, this.width, this.height, FlowerTitleAnimation.alpha(-15920860, 0.64F - 0.35F * reveal));
      g.fillGradient(0, 0, this.width, this.height, 335874841, 1107692060);
      g.nextStratum();
      this.updateInteraction();

      for (FlowerClientTitleScreen.MenuButton button : this.menuButtons) {
         float visible = FlowerTitleAnimation.smooth(
            FlowerTitleAnimation.fraction(
               time,
               4.03F + button.row * 0.1F,
               4.55F + button.row * 0.1F
            )
         );
         if (!(visible <= 0.0F)) {
            g.pose().pushMatrix();

            try (GuiOpacity.Scope ignored = GuiOpacity.push(visible)) {
               g.pose().translate(0.0F, (1.0F - visible) * 12.0F * this.unit);
               button.extractRenderState(g, mouseX, mouseY, delta);
            } finally {
               g.pose().popMatrix();
            }
         }
      }

      g.nextStratum();
      this.opening.draw(g, time, this.width, this.height, this.unit, this.offsetY);
      if (this.width >= 420 && this.height >= 260 && this.opening.isFinished()) {
         g.text(this.font, "Evelyn  /  26.1", 12, this.height - 14, -1663509008, false);
      }
   }

   private void updateInteraction() {
      for (FlowerClientTitleScreen.MenuButton button : this.menuButtons) {
         button.active = this.opening.isFinished();
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (!this.opening.isFinished()) {
         this.opening.skip();
         this.updateInteraction();
         return true;
      } else {
         return super.mouseClicked(event, doubleClick);
      }
   }

   public boolean keyPressed(KeyEvent event) {
      if (this.opening.isFinished()) {
         return super.keyPressed(event);
      }

      if (event.key() == 256 || event.key() == 257 || event.key() == 32 || event.key() == 258) {
         this.opening.skip();
         this.updateInteraction();
      }

      return true;
   }

   private enum Label {
      SINGLE("Singleplayer", "单人游戏"),
      MULTI("Multiplayer", "多人游戏"),
      ACCOUNTS("Account manager", "账号管理"),
      MODULES("Modules", "模组设置"),
      MUSIC("Music player", "音乐播放器"),
      OPTIONS("Options...", "选项…"),
      QUIT("Quit game", "退出游戏");

      final String english;
      final String chinese;

      Label(String english, String chinese) {
         this.english = english;
         this.chinese = chinese;
      }
   }

   private final class MenuButton extends Button {
      private final FlowerClientTitleScreen.Label label;
      private final int row;
      private float hover;
      private long lastFrame;

      MenuButton(int x, int y, int w, int h, FlowerClientTitleScreen.Label label, int row, OnPress press) {
         super(x, y, w, h, Component.literal(FlowerClientTitleScreen.this.chinese ? label.chinese : label.english), press, DEFAULT_NARRATION);
         this.label = label;
         this.row = row;
      }

      protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
         GuiDrawing.bind(g);
         long now = System.nanoTime();
         float dt = this.lastFrame == 0L
            ? 0.0F
            : Math.min(0.05F, (float)(now - this.lastFrame) / 1e+09F);
         this.lastFrame = now;
         boolean highlighted = this.active && this.isHoveredOrFocused();
         this.hover = this.hover
            + ((highlighted ? 1 : 0) - this.hover) * (1.0F - (float)Math.exp(-15.0F * dt));
         float x = this.getX();
         float y = this.getY();
         float w = this.getWidth();
         float h = this.getHeight();
         int opacity = Math.round(171.0F + this.hover * 30.0F);
         Render2DUtil.drawRect(g.pose(), x, y, w, h, opacity << 24 | 1185316);
         Render2DUtil.verticalGradient(
            g.pose(),
            x,
            y,
            x + w,
            y + h,
            FlowerTitleAnimation.alpha(-7501093, 0.035F + this.hover * 0.075F),
            1185316
         );
         float line = Math.max(1.0F, (3.0F + this.hover) * FlowerClientTitleScreen.this.unit);
         Render2DUtil.horizontalGradient(g.pose(), x, y + h - line, x + w, y + h, -6666758, -11314177);
         if (highlighted) {
            Render2DUtil.drawRect(g.pose(), x, y, w, Math.max(0.5F, FlowerClientTitleScreen.this.unit), 1721608689);
            if (this.isHovered()) {
               g.requestCursor(CursorTypes.POINTING_HAND);
            }
         }

         if (this.isFocused()) {
            g.outline(this.getX() - 2, this.getY() - 2, this.getWidth() + 4, this.getHeight() + 4, GuiOpacity.apply(-860244481));
         }

         int spriteRow = this.label.ordinal() * 2 + (FlowerClientTitleScreen.this.chinese ? 1 : 0);
         float labelScale = (this.label == FlowerClientTitleScreen.Label.QUIT ? 0.43F : 0.51F)
            * FlowerClientTitleScreen.this.unit;
         float labelWidth = 640.0F * labelScale;
         float labelHeight = 80.0F * labelScale;
         FlowerTitleAnimation.texture(
            g,
            FlowerClientTitleScreen.LABELS,
            x + (w - labelWidth) / 2.0F,
            y + (h - labelHeight) / 2.0F - FlowerClientTitleScreen.this.unit,
            labelWidth,
            labelHeight,
            0.0F,
            spriteRow / 14.0F,
            1.0F,
            (spriteRow + 1) / 14.0F,
            FlowerTitleAnimation.alpha(-921093, 0.83F + this.hover * 0.17F)
         );
      }
   }
}

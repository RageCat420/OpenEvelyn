package Evelyn.client.mod.gui.repository;

import Evelyn.api.core.impl.ShaderManager;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.math.SmoothAnimationUtil;
import Evelyn.client.api.utils.render.GuiOpacity;
import Evelyn.client.core.impl.ShaderParams;
import Evelyn.client.mod.gui.repository.items.Component;
import Evelyn.client.mod.gui.repository.items.Item;
import Evelyn.client.mod.gui.repository.items.buttons.BindButton;
import Evelyn.client.mod.gui.repository.items.buttons.Button;
import Evelyn.client.mod.gui.repository.items.buttons.ModuleButton;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.HudEditor;
import Evelyn.client.mod.modules.impl.hud.IrcChatHUD;
import Evelyn.visual.module.ModuleSearch;
import Evelyn.visual.ui.clickgui.ModuleSearchBox;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public class RepositoryGuiScreen extends Screen {
   private final FallingDecorations decorations = new FallingDecorations();
   private static RepositoryGuiScreen INSTANCE = new RepositoryGuiScreen();
   private static final Comparator<Item> MODULE_ORDER = Comparator.comparing(Item::getName, String.CASE_INSENSITIVE_ORDER);
   private final ArrayList<Component> components = new ArrayList<>();
   private ModuleSearchBox searchBox;
   private Component searchResults;
   private final ArrayList<HudElement> hudElements = new ArrayList<>();
   private final Map<HudElement, SmoothAnimationUtil> hudAnimX = new HashMap<>();
   private final Map<HudElement, SmoothAnimationUtil> hudAnimY = new HashMap<>();
   private HudElement draggingHud = null;
   private int dragOffsetX = 0;
   private int dragOffsetY = 0;
   private boolean showHudGuides = true;
   private static final int HUD_SNAP = 2;

   public RepositoryGuiScreen() {
      super(net.minecraft.network.chat.Component.literal("FlowerClient"));
      this.setInstance();
      this.load();
   }

   public static RepositoryGuiScreen getInstance() {
      if (INSTANCE == null) {
         INSTANCE = new RepositoryGuiScreen();
      }

      return INSTANCE;
   }

   private void setInstance() {
      INSTANCE = this;
   }

   private void load() {
      this.components.clear();
      this.hudElements.clear();
      this.hudAnimX.clear();
      this.hudAnimY.clear();
      int x = -84;

      for (final Module.Category category : Module.Category.values()) {
         String categoryName = category.toString();
         if (category != Module.Category.HUD) {
            x += 94;
         }

         int columnX = category == Module.Category.HUD ? 10 : x;
         this.components
            .add(
               new Component(categoryName, category, columnX, 4, true) {
                  @Override
                  public void setupItems() {
                     for (Module module : FlowerClient.MODULE.getModules()) {
                        if (module.getCategory().equals(category)) {
                           this.addButton(new ModuleButton(module));
                        }

                        if (module instanceof HudElement hudElement
                           && category == Module.Category.HUD
                           && !RepositoryGuiScreen.this.hudElements.contains(hudElement)) {
                           RepositoryGuiScreen.this.hudElements.add(hudElement);
                           RepositoryGuiScreen.this.hudAnimX
                              .put(
                                 hudElement,
                                 new SmoothAnimationUtil(
                                    hudElement.getElementX(), 0.28, 0.2
                                 )
                              );
                           RepositoryGuiScreen.this.hudAnimY
                              .put(
                                 hudElement,
                                 new SmoothAnimationUtil(
                                    hudElement.getElementY(), 0.28, 0.2
                                 )
                              );
                        }
                     }
                  }
               }
            );
      }

      this.components.forEach(component -> component.getItems().sort(MODULE_ORDER));
   }

   @Override
   protected void init() {
      if (!this.isHudEditorMode()) {
         String query = this.searchBox == null ? "" : this.searchBox.getValue();
         this.searchResults = null;
         this.searchBox = this.addWidget(new ModuleSearchBox(this.font, false, this::updateSearch));
         this.searchBox.place(this.width);
         this.searchBox.setValue(query);
      } else {
         this.searchBox = null;
         this.searchResults = null;
      }
   }

   @Override
   public void removed() {
      if (this.searchBox != null) {
         this.searchBox.setValue("");
         this.setFocused(null);
      }
      super.removed();
   }

   private List<Component> visibleComponents() {
      return this.searchResults == null || this.isHudEditorMode() ? this.components : List.of(this.searchResults);
   }

   private void updateSearch(String query) {
      this.searchResults = query.isEmpty() ? null : new Component("Search results", Module.Category.Client,
         this.searchBox.getX(), this.searchBox.getY() + this.searchBox.getHeight() + 6, true);
      if (this.searchResults == null) {
         return;
      }
      this.searchResults.setWidth(this.searchBox.getWidth());
      for (Component component : this.components) {
         for (Item item : component.getItems()) {
            if (item instanceof ModuleButton button) {
               Module module = button.getModule();
               if (module.getCategory() != Module.Category.HUD && !button.isHidden()
                  && ModuleSearch.matches(query, module.getName(), module.getDisplayName())) {
                  this.searchResults.addButton(button);
               }
            }
         }
      }
      this.searchResults.getItems().sort(MODULE_ORDER);
   }

   private boolean isHudEditorMode() {
      return HudEditor.INSTANCE != null && HudEditor.INSTANCE.isOn();
   }

   private SmoothAnimationUtil getAnimX(HudElement e) {
      return this.hudAnimX
         .computeIfAbsent(
            e, k -> new SmoothAnimationUtil(e.getElementX(), 0.28, 0.2)
         );
   }

   private SmoothAnimationUtil getAnimY(HudElement e) {
      return this.hudAnimY
         .computeIfAbsent(
            e, k -> new SmoothAnimationUtil(e.getElementY(), 0.28, 0.2)
         );
   }

   private float getRenderHudX(HudElement e) {
      SmoothAnimationUtil anim = this.getAnimX(e);
      anim.setTarget(e.getElementX());
      return (float)anim.update();
   }

   private float getRenderHudY(HudElement e) {
      SmoothAnimationUtil anim = this.getAnimY(e);
      anim.setTarget(e.getElementY());
      return (float)anim.update();
   }

   public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
      RepositoryGuiStyle style = RepositoryGuiStyle.getInstance();
      Button.hoverBGColor = style.hoverBGColor.getValue().getRGB();
      Button.defaultBGColor = style.defaultBGColor.getValue().getRGB();
      Button.defaultTextColor = style.defaultTextColor.getValue().getRGB();
      Button.enableTextColor = style.enableTextColor.getValue().getRGB();
      float a = (float)RepositoryGuiStyle.getInstance().alphaValue;
      float scale = 0.92F + 0.08F * a;
      float slideY = (1.0F - a) * 20.0F;
      Item.context = context;
      if (this.isHudEditorMode()) {
         this.renderHudOverlay(context, mouseX, mouseY, delta);
      }

      context.pose().pushMatrix();
      context.pose().translate(0.0F, slideY);
      context.pose().scale(scale, scale);
      RepositoryGuiStyle gui = RepositoryGuiStyle.getInstance();
      boolean isFullyOpen = gui.alphaValue > 0.95;
      if (gui.toggleShader.getValue() && FlowerClient.SHADER != null && !FlowerClient.SHADER.fullNullCheck() && isFullyOpen) {
         List<float[]> rects = new ArrayList<>();

         for (Component comp : this.visibleComponents()) {
            rects.addAll(comp.getClippedShaderRects());
         }

         if (!rects.isEmpty()) {
            ShaderManager.Shader sMode = gui.shaderMode.getValue();
            ShaderParams guiParams = gui.buildGuiShaderParams();
            FlowerClient.SHADER.applyShaderRects(rects, sMode, context.pose(), guiParams);
         }
      }

      try (GuiOpacity.Scope opacity = GuiOpacity.push(a)) {
         this.visibleComponents().forEach(component -> component.drawScreen(context, mouseX, mouseY, delta));
         if (this.searchResults != null && this.searchResults.getItems().isEmpty()) {
            context.text(this.font, "No modules found", this.searchResults.getX() + 5,
               this.searchResults.getY() + this.searchResults.getHeight() + 5, 0xFFA6A6B6, false);
         }
      }

      context.pose().popMatrix();
      context.nextStratum();
      this.decorations.render(context, this.width, this.height, a);
      if (gui.image.getValue()) {
         this.renderCornerImage(context, a);
      }
      if (this.minecraft != null && this.minecraft.screen == this && !this.isHudEditorMode() && this.searchBox != null) {
         context.nextStratum();
         this.searchBox.extractRenderState(context, mouseX, mouseY, delta);
      }
   }

   private void renderCornerImage(GuiGraphicsExtractor context, float alpha) {
      RepositoryGuiStyle gui = RepositoryGuiStyle.getInstance();
      Identifier id = Identifier.parse(gui.imageMode.getValue().getPath());
      int size = gui.imageScale.getValueInt();
      int x = Math.max(0, this.width - size - gui.imageOffsetX.getValueInt());
      int y = Math.max(0, this.height - size - gui.imageOffsetY.getValueInt());
      context.blit(
         RenderPipelines.GUI_TEXTURED,
         id,
         x,
         y,
         0.0F,
         0.0F,
         size,
         size,
         size,
         size,
         Math.round(Math.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24 | 16777215
      );
   }

   private void renderHudOverlay(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
      if (this.showHudGuides && this.draggingHud != null) {
         context.fill(this.width / 2, 0, this.width / 2 + 1, this.height, 369098751);
         context.fill(0, this.height / 2, this.width, this.height / 2 + 1, 369098751);
      }

      for (HudElement elem : this.hudElements) {
         this.renderHudElement(context, elem, mouseX, mouseY, delta);
      }

      if (this.showHudGuides && this.draggingHud != null) {
         this.renderHudAlignGuides(context);
      }

      context.fill(0, this.height - 13, this.width, this.height, -1879048192);
      String alignInfo = this.draggingHud != null ? (this.draggingHud.getAlignMode() == HudElement.AlignMode.RIGHT ? " [右对齐]" : " [左对齐]") : "";
      String info = this.draggingHud != null
         ? String.format("§e拖拽HUD §7(%d, %d)%s", this.draggingHud.getElementX(), this.draggingHud.getElementY(), alignInfo)
         : "§7HudEditor | 左键拖拽 | 右键切换 | G辅助线 | R居中";
      context.centeredText(this.font, info, this.width / 2, this.height - 10, 16777215);
   }

   private void renderHudElement(GuiGraphicsExtractor context, HudElement elem, int mouseX, int mouseY, float delta) {
      int actualX = elem.getElementX();
      int actualY = elem.getElementY();
      int w = elem.getElementWidth();
      int h = elem.getElementHeight();
      if (w > 0 && h > 0) {
         float renderX = this.getRenderHudX(elem);
         float renderY = this.getRenderHudY(elem);
         boolean vis = elem.isElementVisible();
         if (vis) {
            try {
               context.pose().pushMatrix();
               context.pose().translate(renderX - actualX, renderY - actualY);
               elem.renderElement(context, delta);
               context.pose().popMatrix();
            } catch (Exception error) {
            }
         }

         if (this.draggingHud == elem) {
            int rx = Math.round(renderX);
            int ry = Math.round(renderY);
            this.drawDashedRect(context, rx, ry, w, h, -1);
            String label = elem.getElementName();
            int lw = this.font.width(label);
            int lx = rx + w + 4;
            int ly = ry - 2;
            if (lx + lw + 6 > this.width) {
               lx = rx - lw - 6;
            }

            if (ly < 2) {
               ly = ry + h + 2;
            }

            context.fill(lx - 2, ly - 1, lx + lw + 2, ly + 9, -1342177280);
            context.text(this.font, label, lx, ly, -1);
         }
      }
   }

   private void drawDashedRect(GuiGraphicsExtractor context, int x, int y, int w, int h, int color) {
      int dash = 4;
      int gap = 2;

      for (int i = 0; i < w; i += dash + gap) {
         int end = Math.min(i + dash, w);
         context.fill(x + i, y, x + end, y + 1, color);
         context.fill(x + i, y + h - 1, x + end, y + h, color);
      }

      for (int i = 0; i < h; i += dash + gap) {
         int end = Math.min(i + dash, h);
         context.fill(x, y + i, x + 1, y + end, color);
         context.fill(x + w - 1, y + i, x + w, y + end, color);
      }
   }

   private void renderHudAlignGuides(GuiGraphicsExtractor context) {
      int dx = this.draggingHud.getElementX();
      int dy = this.draggingHud.getElementY();
      int dw = this.draggingHud.getElementWidth();
      int dh = this.draggingHud.getElementHeight();
      if (Math.abs(dx + dw / 2 - this.width / 2) <= 2) {
         context.fill(this.width / 2, 0, this.width / 2 + 1, this.height, -2147418113);
      }

      if (Math.abs(dy + dh / 2 - this.height / 2) <= 2) {
         context.fill(0, this.height / 2, this.width, this.height / 2 + 1, -2147418113);
      }

      for (HudElement o : this.hudElements) {
         if (o != this.draggingHud && o.getElementWidth() > 0) {
            int ox = o.getElementX();
            int oy = o.getElementY();
            int ow = o.getElementWidth();
            int oh = o.getElementHeight();
            int minY = Math.min(dy, oy);
            int maxY = Math.max(dy + dh, oy + oh);
            int minX = Math.min(dx, ox);
            int maxX = Math.max(dx + dw, ox + ow);
            if (Math.abs(dx - ox) <= 2) {
               context.fill(ox, minY, ox + 1, maxY, -2147418113);
            }

            if (Math.abs(dx + dw - ox - ow) <= 2) {
               context.fill(ox + ow - 1, minY, ox + ow, maxY, -2130737152);
            }

            if (Math.abs(dy - oy) <= 2) {
               context.fill(minX, oy, maxX, oy + 1, -2147418113);
            }

            if (Math.abs(dy + dh - oy - oh) <= 2) {
               context.fill(minX, oy + oh - 1, maxX, oy + oh, -2147418113);
            }

            if (Math.abs(dx - ox - ow) <= 2) {
               context.fill(ox + ow, minY, ox + ow + 1, maxY, -2147418368);
            }

            if (Math.abs(dx + dw - ox) <= 2) {
               context.fill(ox - 1, minY, ox, maxY, -2147418368);
            }

            if (Math.abs(dy - oy - oh) <= 2) {
               context.fill(minX, oy + oh, maxX, oy + oh + 1, -2147418368);
            }

            if (Math.abs(dy + dh - oy) <= 2) {
               context.fill(minX, oy - 1, maxX, oy, -2147418368);
            }
         }
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      double mouseX = event.x();
      double mouseY = event.y();
      int clickedButton = event.button();
      int mx = (int)mouseX;
      int my = (int)mouseY;
      if (this.isHudEditorMode()) {
         HudElement clicked = this.getHoveredHud(mx, my);
         if (clickedButton == 0 && clicked != null && clicked.isDraggable()) {
            this.draggingHud = clicked;
            this.dragOffsetX = mx - clicked.getElementX();
            this.dragOffsetY = my - clicked.getElementY();
            return true;
         }

         if (clickedButton == 1 && clicked instanceof Module module) {
            module.toggle();
            return true;
         }
      }

      if (!this.isHudEditorMode() && this.searchBox != null && this.searchBox.handleClick(this, event, doubleClick)) {
         BindButton listening = this.findListeningBind();
         if (listening != null) {
            listening.isListening = false;
         }
         return true;
      }
      if (this.searchResults != null && mx >= this.searchResults.getX() && mx < this.searchResults.getX() + this.searchResults.getWidth()
         && my >= this.searchResults.getY() && my < this.searchResults.getY() + this.searchResults.getHeight()) {
         return true;
      }
      this.visibleComponents().forEach(component -> component.mouseClicked(mx, my, clickedButton));
      return super.mouseClicked(event, doubleClick);
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      double mouseX = event.x();
      double mouseY = event.y();
      int releaseButton = event.button();
      if (this.isHudEditorMode() && releaseButton == 0 && this.draggingHud != null) {
         this.clampHud(this.draggingHud);
         this.updateAlignMode(this.draggingHud);
         this.draggingHud = null;
         FlowerClient.CONFIG.save();
         return true;
      } else {
         this.visibleComponents().forEach(component -> component.mouseReleased((int)mouseX, (int)mouseY, releaseButton));
         return super.mouseReleased(event);
      }
   }

   private void updateAlignMode(HudElement hud) {
      int hx = hud.getElementX();
      int hw = hud.getElementWidth();
      int rightEdge = hx + hw;
      boolean hasRightAlignPartner = false;

      for (HudElement o : this.hudElements) {
         if (o != hud && o.getElementWidth() > 0 && Math.abs(rightEdge - (o.getElementX() + o.getElementWidth())) <= 1) {
            hasRightAlignPartner = true;
            break;
         }
      }

      if (!hasRightAlignPartner && hx + hw / 2 <= this.width / 2) {
         if (hud.getAlignMode() != HudElement.AlignMode.LEFT) {
            hud.setAlignMode(HudElement.AlignMode.LEFT);
         }
      } else if (hud.getAlignMode() != HudElement.AlignMode.RIGHT) {
         hud.setAlignMode(HudElement.AlignMode.RIGHT);
      }
   }

   public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
      double mouseX = event.x();
      double mouseY = event.y();
      int button = event.button();
      if (this.isHudEditorMode() && button == 0 && this.draggingHud != null) {
         int nx = (int)mouseX - this.dragOffsetX;
         int ny = (int)mouseY - this.dragOffsetY;
         int dw = this.draggingHud.getElementWidth();
         int dh = this.draggingHud.getElementHeight();
         int dragDh = this.draggingHud.getDragBoundsHeight();
         if (Math.abs(nx) < 2) {
            nx = 0;
         }

         if (Math.abs(ny) < 2) {
            ny = 0;
         }

         if (Math.abs(nx + dw - this.width) < 2) {
            nx = this.width - dw;
         }

         if (Math.abs(ny + dragDh - this.height) < 2) {
            ny = this.height - dragDh;
         }

         int cx = (this.width - dw) / 2;
         int cy = (this.height - dh) / 2;
         if (Math.abs(nx - cx) < 2) {
            nx = cx;
         }

         if (Math.abs(ny - cy) < 2) {
            ny = cy;
         }

         boolean snappedX = false;
         boolean snappedY = false;

         for (HudElement o : this.hudElements) {
            if (o != this.draggingHud && o.getElementWidth() > 0) {
               int ox = o.getElementX();
               int oy = o.getElementY();
               int ow = o.getElementWidth();
               int oh = o.getElementHeight();
               boolean vertAdj = Math.abs(ny - oy - oh) < 2 || Math.abs(ny + dh - oy) < 2;
               if (vertAdj && !snappedX) {
                  int rsr = 6;
                  if (Math.abs(nx + dw - (ox + ow)) < rsr) {
                     nx = ox + ow - dw;
                     snappedX = true;
                  }

                  if (!snappedX && Math.abs(nx - ox) < rsr) {
                     nx = ox;
                     snappedX = true;
                  }
               }

               if (!snappedY) {
                  if (Math.abs(ny - oy - oh) < 2) {
                     ny = oy + oh;
                     snappedY = true;
                  }

                  if (!snappedY && Math.abs(ny + dh - oy) < 2) {
                     ny = oy - dh;
                     snappedY = true;
                  }
               }
            }
         }

         for (HudElement o : this.hudElements) {
            if (o != this.draggingHud && o.getElementWidth() > 0) {
               int ox = o.getElementX();
               int oy = o.getElementY();
               int ow = o.getElementWidth();
               int oh = o.getElementHeight();
               if (!snappedX) {
                  if (Math.abs(nx - ox) < 2) {
                     nx = ox;
                     snappedX = true;
                  }

                  if (!snappedX && Math.abs(nx + dw - ox - ow) < 2) {
                     nx = ox + ow - dw;
                     snappedX = true;
                  }

                  if (!snappedX && Math.abs(nx - ox - ow) < 2) {
                     nx = ox + ow;
                     snappedX = true;
                  }

                  if (!snappedX && Math.abs(nx + dw - ox) < 2) {
                     nx = ox - dw;
                     snappedX = true;
                  }
               }

               if (!snappedY) {
                  if (Math.abs(ny - oy) < 2) {
                     ny = oy;
                     snappedY = true;
                  }

                  if (!snappedY && Math.abs(ny + dh - oy - oh) < 2) {
                     ny = oy + oh - dh;
                     snappedY = true;
                  }

                  if (!snappedY && Math.abs(ny - oy - oh) < 2) {
                     ny = oy + oh;
                     snappedY = true;
                  }

                  if (!snappedY && Math.abs(ny + dh - oy) < 2) {
                     ny = oy - dh;
                     snappedY = true;
                  }
               }
            }
         }

         if (this.draggingHud.getAlignMode() == HudElement.AlignMode.RIGHT) {
            this.forceSetLeftAlignX(this.draggingHud, nx);
         } else {
            this.draggingHud.setElementX(nx);
         }

         this.draggingHud.setElementY(ny);
         return true;
      } else {
         return super.mouseDragged(event, deltaX, deltaY);
      }
   }

   private void forceSetLeftAlignX(HudElement hud, int leftX) {
      try {
         if (hud.getAlignMode() == HudElement.AlignMode.RIGHT) {
            hud.setRightAnchorX(leftX + hud.getElementWidth());
         } else {
            hud.setElementX(leftX);
         }
      } catch (Exception e) {
         hud.setElementX(leftX);
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      if (this.isHudEditorMode() && this.getHoveredHud((int)mouseX, (int)mouseY) instanceof IrcChatHUD ircHud) {
         ircHud.scrollBy(verticalAmount);
         return true;
      }

      if (this.searchBox != null && this.searchBox.isMouseOver(mouseX, mouseY)) {
         return true;
      }
      boolean hoveringAnyPanel = false;

      for (Component component : this.visibleComponents()) {
         if (component.isOpen() && component.isMouseOver(mouseX, mouseY)) {
            component.onMouseScroll(mouseX, mouseY, verticalAmount);
            hoveringAnyPanel = true;
         }
      }

      if (!hoveringAnyPanel && this.searchResults == null) {
         if (InputConstants.isKeyDown(Wrapper.mc.getWindow(), 340)) {
            if (verticalAmount < 0.0) {
               this.components.forEach(c -> c.setX(c.getX() - 15));
            } else if (verticalAmount > 0.0) {
               this.components.forEach(c -> c.setX(c.getX() + 15));
            }
         } else if (verticalAmount < 0.0) {
            this.components.forEach(c -> c.setY(c.getY() - 15));
         } else if (verticalAmount > 0.0) {
            this.components.forEach(c -> c.setY(c.getY() + 15));
         }
      }

      return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
   }

   public boolean keyPressed(KeyEvent event) {
      if (this.searchBox != null && this.searchBox.handleKey(this, event)) {
         return true;
      }
      int keyCode = event.key();
      int scanCode = event.scancode();
      int modifiers = event.modifiers();
      BindButton listeningButton = this.findListeningBind();
      if (listeningButton != null) {
         if (keyCode == 256) {
            listeningButton.setting.setValue(-1);
            listeningButton.isListening = false;
         } else {
            listeningButton.onKeyPressed(keyCode);
         }

         return true;
      } else {
         if (keyCode == 256 && this.searchResults != null) {
            this.searchBox.setValue("");
            return true;
         }
         for (Component c : this.visibleComponents()) {
            c.onKeyPressed(keyCode);
         }

         if (this.isHudEditorMode() && this.draggingHud != null && this.draggingHud.isDraggable()) {
            int step = Minecraft.getInstance().hasShiftDown() ? 10 : 1;
            switch (keyCode) {
               case 71:
                  this.showHudGuides = !this.showHudGuides;
                  return true;
               case 82:
                  this.forceSetLeftAlignX(this.draggingHud, (this.width - this.draggingHud.getElementWidth()) / 2);
                  this.draggingHud.setElementY((this.height - this.draggingHud.getElementHeight()) / 2);
                  this.clampHud(this.draggingHud);
                  return true;
               case 262:
                  this.moveHudLeft(this.draggingHud, -step);
                  this.clampHud(this.draggingHud);
                  return true;
               case 263:
                  this.moveHudLeft(this.draggingHud, step);
                  this.clampHud(this.draggingHud);
                  return true;
               case 264:
                  this.draggingHud.setElementY(this.draggingHud.getElementY() + step);
                  this.clampHud(this.draggingHud);
                  return true;
               case 265:
                  this.draggingHud.setElementY(this.draggingHud.getElementY() - step);
                  this.clampHud(this.draggingHud);
                  return true;
            }
         }

         return keyCode == 259 ? true : super.keyPressed(event);
      }
   }

   private void moveHudLeft(HudElement hud, int delta) {
      try {
         if (hud.getAlignMode() == HudElement.AlignMode.RIGHT) {
            hud.setRightAnchorX(hud.getRightAnchorX() - delta);
         } else {
            hud.setElementX(hud.getElementX() - delta);
         }
      } catch (Exception e) {
         hud.setElementX(hud.getElementX() - delta);
      }
   }

   private BindButton findListeningBind() {
      for (Component c : this.visibleComponents()) {
         for (Item i : c.getItems()) {
            if (i instanceof BindButton b && b.isListening) {
               return b;
            }

            if (i instanceof ModuleButton mb) {
               for (Item sub : mb.getItems()) {
                  if (sub instanceof BindButton b && b.isListening) {
                     return b;
                  }
               }
            }
         }
      }

      return null;
   }

   public boolean charTyped(CharacterEvent event) {
      if (this.searchBox == null || this.getFocused() != this.searchBox) {
         this.visibleComponents().forEach(c -> c.onKeyTyped((char)event.codepoint(), 0));
      }
      return super.charTyped(event);
   }

   private HudElement getHoveredHud(int mx, int my) {
      HudElement r = null;
      int min = Integer.MAX_VALUE;

      for (HudElement e : this.hudElements) {
         if (this.isOverHud(e, mx, my)) {
            int a = e.getElementWidth() * e.getElementHeight();
            if (a > 0 && a < min) {
               min = a;
               r = e;
            }
         }
      }

      return r;
   }

   private boolean isOverHud(HudElement e, int mx, int my) {
      int m = 4;
      int x = e.getElementX();
      int y = e.getElementY();
      int w = e.getElementWidth();
      int h = e.getElementHeight();
      return w > 0 && h > 0 && mx >= x - m && mx <= x + w + m && my >= y - m && my <= y + h + m;
   }

   private void clampHud(HudElement e) {
      int clampedX = Math.max(0, Math.min(e.getElementX(), this.width - e.getElementWidth()));
      int clampedY = Math.max(0, Math.min(e.getElementY(), this.height - e.getDragBoundsHeight()));
      this.forceSetLeftAlignX(e, clampedX);
      e.setElementY(clampedY);
   }

   public boolean isPauseScreen() {
      return false;
   }

   public final ArrayList<Component> getComponents() {
      return this.components;
   }

   public int getTextOffset() {
      return -RepositoryGuiStyle.getInstance().textOffset.getValueInt() - 6;
   }
}

package Evelyn.visual.ui.hud;

import Evelyn.visual.event.Listen;
import Evelyn.visual.event.events.Render2DEvent;
import Evelyn.visual.module.Module;
import Evelyn.visual.module.ModuleManager;
import Evelyn.visual.render.SkijaRenderer;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.ui.UiTheme;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Path;
import io.github.humbleui.skija.PathBuilder;
import io.github.humbleui.skija.PathDirection;
import io.github.humbleui.types.RRect;
import io.github.humbleui.types.Rect;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

public final class HudFusionManager {
   public static final HudFusionManager INSTANCE = new HudFusionManager();
   private static final float TOUCH_TOLERANCE = 4.0F;
   private final Set<EpsilonHudModule> fusedThisFrame = Collections.newSetFromMap(new IdentityHashMap<>());
   private final IdentityHashMap<EpsilonHudModule, HudFusionManager.FusionSelection> selectionsThisFrame = new IdentityHashMap<>();
   private Render2DEvent preparedEvent;

   private HudFusionManager() {
   }

   @Listen(priority = 200)
   private void renderFusedGroups(Render2DEvent event) {
      this.preparedEvent = event;
      this.fusedThisFrame.clear();
      this.selectionsThisFrame.clear();

      for (HudFusionManager.Group group : this.groups(event.width(), event.height())) {
         this.fusedThisFrame.addAll(group.members());
         HudFusionManager.FusionSelection fusionSelection = layout(group, event.width(), event.height());

         for (EpsilonHudModule epsilonHudModule : group.members()) {
            this.selectionsThisFrame.put(epsilonHudModule, fusionSelection);
         }

         drawGroup(event.canvas(), group, fusionSelection);
      }
   }

   static boolean isFused(EpsilonHudModule epsilonHudModule, Render2DEvent event) {
      return INSTANCE.preparedEvent == event && INSTANCE.fusedThisFrame.contains(epsilonHudModule);
   }

   static HudFusionManager.FusionSelection selection(EpsilonHudModule epsilonHudModule, float screenWidth, float screenHeight) {
      for (HudFusionManager.Group group : INSTANCE.groups(screenWidth, screenHeight)) {
         if (group.members().contains(epsilonHudModule)) {
            return layout(group, screenWidth, screenHeight);
         }
      }

      Rect rect = Rect.makeXYWH(epsilonHudModule.hudX(screenWidth), epsilonHudModule.hudY(screenHeight), epsilonHudModule.hudWidth(screenWidth), epsilonHudModule.hudHeight(screenHeight));
      return new HudFusionManager.FusionSelection(epsilonHudModule, List.of(epsilonHudModule), List.of(new HudFusionManager.FusionCell(epsilonHudModule, rect)), rect, false);
   }

   static Rect contentBounds(EpsilonHudModule epsilonHudModule, Render2DEvent event) {
      HudFusionManager.FusionSelection fusionSelection = INSTANCE.preparedEvent == event ? INSTANCE.selectionsThisFrame.get(epsilonHudModule) : null;
      if (fusionSelection == null) {
         fusionSelection = selection(epsilonHudModule, event.width(), event.height());
      }

      return fusionSelection.cellBounds(epsilonHudModule);
   }

   static HudFusionManager.Edges edges(EpsilonHudModule epsilonHudModule, float screenWidth, float screenHeight) {
      for (HudFusionManager.Group group : INSTANCE.groups(screenWidth, screenHeight)) {
         if (group.members().contains(epsilonHudModule)) {
            return attachedEdges(epsilonHudModule, group.members(), screenWidth, screenHeight);
         }
      }

      return HudFusionManager.Edges.NONE;
   }

   private static void drawGroup(Canvas canvas, HudFusionManager.Group group, HudFusionManager.FusionSelection fusionSelection) {
      EpsilonHudModule epsilonHudModule = group.owner();
      HudFusionManager.FusionStyle fusionStyle = epsilonHudModule.hudFusionStyle();
      if (fusionStyle == null) {
         return;
      }

      Rect rect = fusionSelection.bounds();
      try (Path path = groupPath(rect, fusionStyle.radius())) {
         if (path == null) {
            return;
         }

         int saveCount = epsilonHudModule.opacityAlpha() >= 255 ? canvas.save() : canvas.saveLayerAlpha(rect, epsilonHudModule.opacityAlpha());

         try {
            if (fusionStyle.blur()) {
               SkijaRenderer.drawBlurredBackdrop(canvas, path, rect.getLeft(), rect.getTop(), rect.getWidth(), rect.getHeight(), fusionStyle.blurStrength());
            }

            if (fusionStyle.shadow()) {
               SkijaUi.dropShadowPath(canvas, path, fusionStyle.shadowStrength(), -1677721600);
            }

            if (fusionStyle.background()) {
               HudRenderUtil.coloredPath(canvas, path, fusionStyle.backgroundColor());
            }

            if (fusionSelection.compactStrip()) {
               drawSeparators(canvas, fusionSelection);
            }

            if (fusionStyle.border()) {
               HudRenderUtil.borderPath(
                  canvas, path, rect, fusionStyle.borderWidth(), fusionStyle.borderMode(), fusionStyle.borderColor(), fusionStyle.borderStart(), fusionStyle.borderEnd(), 255
               );
            }
         } finally {
            canvas.restoreToCount(saveCount);
         }
      }
   }

   private static void drawSeparators(Canvas canvas, HudFusionManager.FusionSelection fusionSelection) {
      float top = fusionSelection.bounds().getTop();
      float height = fusionSelection.bounds().getHeight();
      float verticalInset = Math.max(3.0F, Math.min(7.0F, height * 0.24F));
      float separatorHeight = Math.max(1.0F, height - verticalInset * 2.0F);
      int separatorColor = UiTheme.withAlpha(UiTheme.TEXT_FAINT, 104);

      for (int index = 1; index < fusionSelection.cells().size(); index++) {
         float left = fusionSelection.cells().get(index).bounds().getLeft();
         HudRenderUtil.hairline(canvas, left - 0.5F, top + verticalInset, 1.0F, separatorHeight, separatorColor);
      }
   }

   private List<HudFusionManager.Group> groups(float screenWidth, float screenHeight) {
      List<EpsilonHudModule> list3 = candidates();
      Set<EpsilonHudModule> set = Collections.newSetFromMap(new IdentityHashMap<>());
      ArrayList list2 = new ArrayList();

      for (EpsilonHudModule epsilonHudModule : list3) {
         if (set.add(epsilonHudModule)) {
            ArrayList list = new ArrayList();
            ArrayDeque arrayDeque = new ArrayDeque();
            arrayDeque.add(epsilonHudModule);

            while (!arrayDeque.isEmpty()) {
               EpsilonHudModule epsilonHudModule3 = (EpsilonHudModule)arrayDeque.removeFirst();
               list.add(epsilonHudModule3);

               for (EpsilonHudModule epsilonHudModule2 : list3) {
                  if (!set.contains(epsilonHudModule2) && touches(epsilonHudModule3, epsilonHudModule2, screenWidth, screenHeight)) {
                     set.add(epsilonHudModule2);
                     arrayDeque.addLast(epsilonHudModule2);
                  }
               }
            }

            if (list.size() > 1) {
               list2.add(new HudFusionManager.Group(List.copyOf(list), largest(list, screenWidth, screenHeight)));
            }
         }
      }

      return list2;
   }

   private static List<EpsilonHudModule> candidates() {
      ArrayList list = new ArrayList();

      for (Module module : ModuleManager.INSTANCE.modules()) {
         if (module instanceof EpsilonHudModule epsilonHudModule && epsilonHudModule.isEnabled() && epsilonHudModule.supportsHudFusion() && epsilonHudModule.hudFusionStyle() != null) {
            list.add(epsilonHudModule);
         }
      }

      return list;
   }

   private static EpsilonHudModule largest(List<EpsilonHudModule> list, float screenWidth, float screenHeight) {
      EpsilonHudModule epsilonHudModule2 = (EpsilonHudModule)list.getFirst();
      float area2 = area(epsilonHudModule2, screenWidth, screenHeight);

      for (int index = 1; index < list.size(); index++) {
         EpsilonHudModule epsilonHudModule = (EpsilonHudModule)list.get(index);
         float area3 = area(epsilonHudModule, screenWidth, screenHeight);
         if (area3 > area2) {
            epsilonHudModule2 = epsilonHudModule;
            area2 = area3;
         }
      }

      return epsilonHudModule2;
   }

   private static float area(EpsilonHudModule epsilonHudModule, float screenWidth, float screenHeight) {
      return epsilonHudModule.hudWidth(screenWidth) * epsilonHudModule.hudHeight(screenHeight);
   }

   private static Path groupPath(Rect rect, float radius) {
      float clampedRadius = Math.max(0.0F, Math.min(radius, Math.min(rect.getWidth(), rect.getHeight()) * 0.5F));
      PathBuilder pathBuilder = new PathBuilder();

      Path path;
      try {
         pathBuilder.addRRect(RRect.makeXYWH(rect.getLeft(), rect.getTop(), rect.getWidth(), rect.getHeight(), clampedRadius), PathDirection.CLOCKWISE, 0);
         path = pathBuilder.detach();
      } catch (Throwable error2) {
         try {
            pathBuilder.close();
         } catch (Throwable error) {
            error2.addSuppressed(error);
         }

         throw error2;
      }

      pathBuilder.close();
      return path;
   }

   private static HudFusionManager.FusionSelection layout(HudFusionManager.Group group, float screenWidth, float screenHeight) {
      boolean allCompact = group.members().stream().allMatch(HudFusionManager::compactReadout);
      if (!allCompact) {
         ArrayList list2 = new ArrayList();

         for (EpsilonHudModule epsilonHudModule2 : group.members()) {
            list2.add(new HudFusionManager.FusionCell(epsilonHudModule2, joinedBounds(epsilonHudModule2, group.members(), screenWidth, screenHeight)));
         }

         return new HudFusionManager.FusionSelection(group.owner(), group.members(), List.copyOf(list2), groupBounds(group.members(), screenWidth, screenHeight), false);
      } else {
         ArrayList<EpsilonHudModule> list3 = new ArrayList<>(group.members());
         float minX = Float.POSITIVE_INFINITY;
         float maxX = Float.NEGATIVE_INFINITY;
         float minY = Float.POSITIVE_INFINITY;
         float maxY = Float.NEGATIVE_INFINITY;

         for (EpsilonHudModule epsilonHudModule : list3) {
            float moduleX = epsilonHudModule.hudX(screenWidth);
            float moduleY = epsilonHudModule.hudY(screenHeight);
            minX = Math.min(minX, moduleX);
            maxX = Math.max(maxX, moduleX);
            minY = Math.min(minY, moduleY);
            maxY = Math.max(maxY, moduleY);
         }

         Comparator<EpsilonHudModule> comparator = maxX - minX >= maxY - minY
            ? Comparator.comparingDouble(xModule -> xModule.hudX(screenWidth))
            : Comparator.comparingDouble(yModule -> yModule.hudY(screenHeight));
         list3.sort(comparator.thenComparing(Module::name));
         float rowHeight = 0.0F;

         for (EpsilonHudModule epsilonHudModule3 : list3) {
            rowHeight = Math.max(rowHeight, epsilonHudModule3.hudFusionContentHeight(screenHeight));
         }

         ArrayList list = new ArrayList();
         float cursorX = minX;

         for (EpsilonHudModule epsilonHudModule4 : list3) {
            float cellWidth = epsilonHudModule4.hudFusionContentWidth(screenWidth);
            Rect rect = Rect.makeXYWH(cursorX, minY, cellWidth, rowHeight);
            list.add(new HudFusionManager.FusionCell(epsilonHudModule4, rect));
            cursorX += cellWidth;
         }

         Rect rect2 = Rect.makeXYWH(minX, minY, Math.max(1.0F, cursorX - minX), rowHeight);
         return new HudFusionManager.FusionSelection(group.owner(), List.copyOf(list3), List.copyOf(list), rect2, true);
      }
   }

   private static Rect joinedBounds(EpsilonHudModule epsilonHudModule, List<EpsilonHudModule> list, float screenWidth, float screenHeight) {
      float left = epsilonHudModule.hudX(screenWidth);
      float top = epsilonHudModule.hudY(screenHeight);
      float right = left + epsilonHudModule.hudWidth(screenWidth);
      float bottom = top + epsilonHudModule.hudHeight(screenHeight);

      for (EpsilonHudModule epsilonHudModule2 : list) {
         if (epsilonHudModule2 != epsilonHudModule) {
            float otherLeft = epsilonHudModule2.hudX(screenWidth);
            float otherTop = epsilonHudModule2.hudY(screenHeight);
            float otherRight = otherLeft + epsilonHudModule2.hudWidth(screenWidth);
            float otherBottom = otherTop + epsilonHudModule2.hudHeight(screenHeight);
            if (sameSpan(top, bottom, otherTop, otherBottom)) {
               if (close(right, otherLeft)) {
                  right = Math.max(right, otherLeft);
               }

               if (close(left, otherRight)) {
                  left = Math.min(left, otherRight);
               }
            }

            if (sameSpan(left, right, otherLeft, otherRight)) {
               if (close(bottom, otherTop)) {
                  bottom = Math.max(bottom, otherTop);
               }

               if (close(top, otherBottom)) {
                  top = Math.min(top, otherBottom);
               }
            }
         }
      }

      return Rect.makeLTRB(left, top, right, bottom);
   }

   private static Rect groupBounds(List<EpsilonHudModule> list, float screenWidth, float screenHeight) {
      float minLeft = Float.POSITIVE_INFINITY;
      float minTop = Float.POSITIVE_INFINITY;
      float maxRight = Float.NEGATIVE_INFINITY;
      float maxBottom = Float.NEGATIVE_INFINITY;

      for (EpsilonHudModule epsilonHudModule : list) {
         Rect rect = joinedBounds(epsilonHudModule, list, screenWidth, screenHeight);
         minLeft = Math.min(minLeft, rect.getLeft());
         minTop = Math.min(minTop, rect.getTop());
         maxRight = Math.max(maxRight, rect.getRight());
         maxBottom = Math.max(maxBottom, rect.getBottom());
      }

      return Rect.makeLTRB(minLeft, minTop, maxRight, maxBottom);
   }

   private static HudFusionManager.Edges attachedEdges(EpsilonHudModule epsilonHudModule, List<EpsilonHudModule> list, float screenWidth, float screenHeight) {
      float left = epsilonHudModule.hudX(screenWidth);
      float top = epsilonHudModule.hudY(screenHeight);
      float width = epsilonHudModule.hudWidth(screenWidth);
      float height = epsilonHudModule.hudHeight(screenHeight);
      boolean attachedLeft = false;
      boolean attachedRight = false;
      boolean attachedTop = false;
      boolean attachedBottom = false;

      for (EpsilonHudModule epsilonHudModule2 : list) {
         if (epsilonHudModule2 != epsilonHudModule) {
            float otherLeft = epsilonHudModule2.hudX(screenWidth);
            float otherTop = epsilonHudModule2.hudY(screenHeight);
            float otherWidth = epsilonHudModule2.hudWidth(screenWidth);
            float otherHeight = epsilonHudModule2.hudHeight(screenHeight);
            if (close(top, otherTop) && close(height, otherHeight)) {
               attachedLeft |= close(left, otherLeft + otherWidth);
               attachedRight |= close(left + width, otherLeft);
            }

            if (close(left, otherLeft) && close(width, otherWidth)) {
               attachedTop |= close(top, otherTop + otherHeight);
               attachedBottom |= close(top + height, otherTop);
            }
         }
      }

      return new HudFusionManager.Edges(attachedLeft, attachedRight, attachedTop, attachedBottom);
   }

   private static boolean touches(EpsilonHudModule epsilonHudModule, EpsilonHudModule epsilonHudModule2, float screenWidth, float screenHeight) {
      float firstLeft = epsilonHudModule.hudX(screenWidth);
      float firstTop = epsilonHudModule.hudY(screenHeight);
      float firstWidth = epsilonHudModule.hudWidth(screenWidth);
      float firstHeight = epsilonHudModule.hudHeight(screenHeight);
      float secondLeft = epsilonHudModule2.hudX(screenWidth);
      float secondTop = epsilonHudModule2.hudY(screenHeight);
      float secondWidth = epsilonHudModule2.hudWidth(screenWidth);
      float secondHeight = epsilonHudModule2.hudHeight(screenHeight);
      boolean bothCompact = compactReadout(epsilonHudModule) && compactReadout(epsilonHudModule2);
      boolean sideBySide = close(firstTop, secondTop) && (close(firstHeight, secondHeight) || bothCompact) && (close(firstLeft, secondLeft + secondWidth) || close(firstLeft + firstWidth, secondLeft));
      boolean stacked = close(firstLeft, secondLeft) && (close(firstWidth, secondWidth) || bothCompact) && (close(firstTop, secondTop + secondHeight) || close(firstTop + firstHeight, secondTop));
      return sideBySide || stacked;
   }

   static boolean compactReadout(EpsilonHudModule epsilonHudModule) {
      return epsilonHudModule instanceof FPSHUD || epsilonHudModule instanceof BPSHUD || epsilonHudModule instanceof CoordinatesHUD;
   }

   private static boolean sameSpan(float startA, float endA, float startB, float endB) {
      return close(startA, startB) && close(endA - startA, endB - startB);
   }

   private static boolean close(float a, float b) {
      return Math.abs(a - b) <= 4.0F;
   }

   record Edges(boolean left, boolean right, boolean top, boolean bottom) {
      static final HudFusionManager.Edges NONE = new HudFusionManager.Edges(false, false, false, false);

      boolean any() {
         return this.left || this.right || this.top || this.bottom;
      }
   }

   private record FusionCell(EpsilonHudModule module, Rect bounds) {
   }

   record FusionSelection(EpsilonHudModule owner, List<EpsilonHudModule> members, List<HudFusionManager.FusionCell> cells, Rect bounds, boolean compactStrip) {
      boolean fused() {
         return this.members.size() > 1;
      }

      Rect cellBounds(EpsilonHudModule epsilonHudModule) {
         for (HudFusionManager.FusionCell fusionCell : this.cells) {
            if (fusionCell.module() == epsilonHudModule) {
               return fusionCell.bounds();
            }
         }

         return this.bounds;
      }
   }

   public record FusionStyle(
      boolean background,
      int backgroundColor,
      boolean blur,
      float blurStrength,
      boolean shadow,
      float shadowStrength,
      boolean border,
      float radius,
      float borderWidth,
      HudRenderUtil.BorderMode borderMode,
      int borderColor,
      int borderStart,
      int borderEnd
   ) {
   }

   private record Group(List<EpsilonHudModule> members, EpsilonHudModule owner) {
   }
}

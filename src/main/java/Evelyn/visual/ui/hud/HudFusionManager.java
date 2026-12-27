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

   static HudFusionManager.FusionSelection selection(EpsilonHudModule epsilonHudModule, float var1, float var2) {
      for (HudFusionManager.Group group : INSTANCE.groups(var1, var2)) {
         if (group.members().contains(epsilonHudModule)) {
            return layout(group, var1, var2);
         }
      }

      Rect rect = Rect.makeXYWH(epsilonHudModule.hudX(var1), epsilonHudModule.hudY(var2), epsilonHudModule.hudWidth(var1), epsilonHudModule.hudHeight(var2));
      return new HudFusionManager.FusionSelection(epsilonHudModule, List.of(epsilonHudModule), List.of(new HudFusionManager.FusionCell(epsilonHudModule, rect)), rect, false);
   }

   static Rect contentBounds(EpsilonHudModule epsilonHudModule, Render2DEvent event) {
      HudFusionManager.FusionSelection fusionSelection = INSTANCE.preparedEvent == event ? INSTANCE.selectionsThisFrame.get(epsilonHudModule) : null;
      if (fusionSelection == null) {
         fusionSelection = selection(epsilonHudModule, event.width(), event.height());
      }

      return fusionSelection.cellBounds(epsilonHudModule);
   }

   static HudFusionManager.Edges edges(EpsilonHudModule epsilonHudModule, float var1, float var2) {
      for (HudFusionManager.Group group : INSTANCE.groups(var1, var2)) {
         if (group.members().contains(epsilonHudModule)) {
            return attachedEdges(epsilonHudModule, group.members(), var1, var2);
         }
      }

      return HudFusionManager.Edges.NONE;
   }

   private static void drawGroup(Canvas canvas, HudFusionManager.Group group, HudFusionManager.FusionSelection fusionSelection) {
      EpsilonHudModule epsilonHudModule = group.owner();
      HudFusionManager.FusionStyle fusionStyle = epsilonHudModule.hudFusionStyle();
      if (fusionStyle != null) {
         Rect rect = fusionSelection.bounds();
         Path path = groupPath(rect, fusionStyle.radius());

         label118: {
            try {
               if (path == null) {
                  break label118;
               }

               int var7 = epsilonHudModule.opacityAlpha() >= 255 ? canvas.save() : canvas.saveLayerAlpha(rect, epsilonHudModule.opacityAlpha());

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
                  canvas.restoreToCount(var7);
               }
            } catch (Throwable error2) {
               if (path != null) {
                  try {
                     path.close();
                  } catch (Throwable error) {
                     error2.addSuppressed(error);
                  }
               }

               throw error2;
            }

            if (path != null) {
               path.close();
            }

            return;
         }

         if (path != null) {
            path.close();
         }
      }
   }

   private static void drawSeparators(Canvas canvas, HudFusionManager.FusionSelection fusionSelection) {
      float var2 = fusionSelection.bounds().getTop();
      float var3 = fusionSelection.bounds().getHeight();
      float var4 = Math.max(3.0F, Math.min(7.0F, var3 * 0.24F));
      float var5 = Math.max(1.0F, var3 - var4 * 2.0F);
      int var6 = UiTheme.withAlpha(UiTheme.TEXT_FAINT, 104);

      for (int index = 1; index < fusionSelection.cells().size(); index++) {
         float var8 = fusionSelection.cells().get(index).bounds().getLeft();
         HudRenderUtil.hairline(canvas, var8 - 0.5F, var2 + var4, 1.0F, var5, var6);
      }
   }

   private List<HudFusionManager.Group> groups(float var1, float var2) {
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
                  if (!set.contains(epsilonHudModule2) && touches(epsilonHudModule3, epsilonHudModule2, var1, var2)) {
                     set.add(epsilonHudModule2);
                     arrayDeque.addLast(epsilonHudModule2);
                  }
               }
            }

            if (list.size() > 1) {
               list2.add(new HudFusionManager.Group(List.copyOf(list), largest(list, var1, var2)));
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

   private static EpsilonHudModule largest(List<EpsilonHudModule> list, float var1, float var2) {
      EpsilonHudModule epsilonHudModule2 = (EpsilonHudModule)list.getFirst();
      float var4 = area(epsilonHudModule2, var1, var2);

      for (int index = 1; index < list.size(); index++) {
         EpsilonHudModule epsilonHudModule = (EpsilonHudModule)list.get(index);
         float var7 = area(epsilonHudModule, var1, var2);
         if (var7 > var4) {
            epsilonHudModule2 = epsilonHudModule;
            var4 = var7;
         }
      }

      return epsilonHudModule2;
   }

   private static float area(EpsilonHudModule epsilonHudModule, float var1, float var2) {
      return epsilonHudModule.hudWidth(var1) * epsilonHudModule.hudHeight(var2);
   }

   private static Path groupPath(Rect rect, float var1) {
      float var2 = Math.max(0.0F, Math.min(var1, Math.min(rect.getWidth(), rect.getHeight()) * 0.5F));
      PathBuilder pathBuilder = new PathBuilder();

      Path path;
      try {
         pathBuilder.addRRect(RRect.makeXYWH(rect.getLeft(), rect.getTop(), rect.getWidth(), rect.getHeight(), var2), PathDirection.CLOCKWISE, 0);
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

   private static HudFusionManager.FusionSelection layout(HudFusionManager.Group group, float var1, float var2) {
      boolean var3 = group.members().stream().allMatch(HudFusionManager::compactReadout);
      if (!var3) {
         ArrayList list2 = new ArrayList();

         for (EpsilonHudModule epsilonHudModule2 : group.members()) {
            list2.add(new HudFusionManager.FusionCell(epsilonHudModule2, joinedBounds(epsilonHudModule2, group.members(), var1, var2)));
         }

         return new HudFusionManager.FusionSelection(group.owner(), group.members(), List.copyOf(list2), groupBounds(group.members(), var1, var2), false);
      } else {
         ArrayList<EpsilonHudModule> list3 = new ArrayList<>(group.members());
         float var5 = Float.POSITIVE_INFINITY;
         float var6 = Float.NEGATIVE_INFINITY;
         float var7 = Float.POSITIVE_INFINITY;
         float var8 = Float.NEGATIVE_INFINITY;

         for (EpsilonHudModule epsilonHudModule : list3) {
            float var11 = epsilonHudModule.hudX(var1);
            float var12 = epsilonHudModule.hudY(var2);
            var5 = Math.min(var5, var11);
            var6 = Math.max(var6, var11);
            var7 = Math.min(var7, var12);
            var8 = Math.max(var8, var12);
         }

         Comparator<EpsilonHudModule> comparator = var6 - var5 >= var8 - var7
            ? Comparator.comparingDouble(var1x -> var1x.hudX(var1))
            : Comparator.comparingDouble(var1x -> var1x.hudY(var2));
         list3.sort(comparator.thenComparing(Module::name));
         float var21 = 0.0F;

         for (EpsilonHudModule epsilonHudModule3 : list3) {
            var21 = Math.max(var21, epsilonHudModule3.hudFusionContentHeight(var2));
         }

         ArrayList list = new ArrayList();
         float var25 = var5;

         for (EpsilonHudModule epsilonHudModule4 : list3) {
            float var15 = epsilonHudModule4.hudFusionContentWidth(var1);
            Rect rect = Rect.makeXYWH(var25, var7, var15, var21);
            list.add(new HudFusionManager.FusionCell(epsilonHudModule4, rect));
            var25 += var15;
         }

         Rect rect2 = Rect.makeXYWH(var5, var7, Math.max(1.0F, var25 - var5), var21);
         return new HudFusionManager.FusionSelection(group.owner(), List.copyOf(list3), List.copyOf(list), rect2, true);
      }
   }

   private static Rect joinedBounds(EpsilonHudModule epsilonHudModule, List<EpsilonHudModule> list, float var2, float var3) {
      float var4 = epsilonHudModule.hudX(var2);
      float var5 = epsilonHudModule.hudY(var3);
      float var6 = var4 + epsilonHudModule.hudWidth(var2);
      float var7 = var5 + epsilonHudModule.hudHeight(var3);

      for (EpsilonHudModule epsilonHudModule2 : list) {
         if (epsilonHudModule2 != epsilonHudModule) {
            float var10 = epsilonHudModule2.hudX(var2);
            float var11 = epsilonHudModule2.hudY(var3);
            float var12 = var10 + epsilonHudModule2.hudWidth(var2);
            float var13 = var11 + epsilonHudModule2.hudHeight(var3);
            if (sameSpan(var5, var7, var11, var13)) {
               if (close(var6, var10)) {
                  var6 = Math.max(var6, var10);
               }

               if (close(var4, var12)) {
                  var4 = Math.min(var4, var12);
               }
            }

            if (sameSpan(var4, var6, var10, var12)) {
               if (close(var7, var11)) {
                  var7 = Math.max(var7, var11);
               }

               if (close(var5, var13)) {
                  var5 = Math.min(var5, var13);
               }
            }
         }
      }

      return Rect.makeLTRB(var4, var5, var6, var7);
   }

   private static Rect groupBounds(List<EpsilonHudModule> list, float var1, float var2) {
      float var3 = Float.POSITIVE_INFINITY;
      float var4 = Float.POSITIVE_INFINITY;
      float var5 = Float.NEGATIVE_INFINITY;
      float var6 = Float.NEGATIVE_INFINITY;

      for (EpsilonHudModule epsilonHudModule : list) {
         Rect rect = joinedBounds(epsilonHudModule, list, var1, var2);
         var3 = Math.min(var3, rect.getLeft());
         var4 = Math.min(var4, rect.getTop());
         var5 = Math.max(var5, rect.getRight());
         var6 = Math.max(var6, rect.getBottom());
      }

      return Rect.makeLTRB(var3, var4, var5, var6);
   }

   private static HudFusionManager.Edges attachedEdges(EpsilonHudModule epsilonHudModule, List<EpsilonHudModule> list, float var2, float var3) {
      float var4 = epsilonHudModule.hudX(var2);
      float var5 = epsilonHudModule.hudY(var3);
      float var6 = epsilonHudModule.hudWidth(var2);
      float var7 = epsilonHudModule.hudHeight(var3);
      boolean var8 = false;
      boolean var9 = false;
      boolean var10 = false;
      boolean var11 = false;

      for (EpsilonHudModule epsilonHudModule2 : list) {
         if (epsilonHudModule2 != epsilonHudModule) {
            float var14 = epsilonHudModule2.hudX(var2);
            float var15 = epsilonHudModule2.hudY(var3);
            float var16 = epsilonHudModule2.hudWidth(var2);
            float var17 = epsilonHudModule2.hudHeight(var3);
            if (close(var5, var15) && close(var7, var17)) {
               var8 |= close(var4, var14 + var16);
               var9 |= close(var4 + var6, var14);
            }

            if (close(var4, var14) && close(var6, var16)) {
               var10 |= close(var5, var15 + var17);
               var11 |= close(var5 + var7, var15);
            }
         }
      }

      return new HudFusionManager.Edges(var8, var9, var10, var11);
   }

   private static boolean touches(EpsilonHudModule epsilonHudModule, EpsilonHudModule epsilonHudModule2, float var2, float var3) {
      float var4 = epsilonHudModule.hudX(var2);
      float var5 = epsilonHudModule.hudY(var3);
      float var6 = epsilonHudModule.hudWidth(var2);
      float var7 = epsilonHudModule.hudHeight(var3);
      float var8 = epsilonHudModule2.hudX(var2);
      float var9 = epsilonHudModule2.hudY(var3);
      float var10 = epsilonHudModule2.hudWidth(var2);
      float var11 = epsilonHudModule2.hudHeight(var3);
      boolean var12 = compactReadout(epsilonHudModule) && compactReadout(epsilonHudModule2);
      boolean var13 = close(var5, var9) && (close(var7, var11) || var12) && (close(var4, var8 + var10) || close(var4 + var6, var8));
      boolean var14 = close(var4, var8) && (close(var6, var10) || var12) && (close(var5, var9 + var11) || close(var5 + var7, var9));
      return var13 || var14;
   }

   static boolean compactReadout(EpsilonHudModule epsilonHudModule) {
      return epsilonHudModule instanceof FPSHUD || epsilonHudModule instanceof BPSHUD || epsilonHudModule instanceof CoordinatesHUD;
   }

   private static boolean sameSpan(float var0, float var1, float var2, float var3) {
      return close(var0, var2) && close(var1 - var0, var3 - var2);
   }

   private static boolean close(float var0, float var1) {
      return Math.abs(var0 - var1) <= 4.0F;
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

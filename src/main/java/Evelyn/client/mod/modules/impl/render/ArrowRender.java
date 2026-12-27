package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.Render3DEvent;
import Evelyn.client.api.utils.render.WorldDrawing;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.awt.Color;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class ArrowRender extends Module {
   public static ArrowRender INSTANCE;
   public final EnumSetting<ArrowRender.Style> style = this.add(new EnumSetting<>("Style", ArrowRender.Style.Magic));
   public final SliderSetting range = this.add(
      new SliderSetting(
         "Range",
         64.0,
         8.0,
         192.0,
         1.0
      )
   );
   public final SliderSetting lifetime = this.add(
      new SliderSetting(
            "TrailTime",
            0.65,
            0.1,
            3.0,
            0.05
         )
         .setSuffix("s")
   );
   public final SliderSetting width = this.add(
      new SliderSetting(
         "Width",
         0.045,
         0.005,
         0.3,
         0.005
      )
   );
   public final ColorSetting color = this.add(new ColorSetting("Color", new Color(255, 140, 240, 210)));
   public final ColorSetting core = this.add(new ColorSetting("CoreColor", new Color(255, 245, 255, 255)));
   public final BooleanSetting glow = this.add(new BooleanSetting("Glow", true));
   public final SliderSetting glowRadius = this.add(
      new SliderSetting(
         "GlowRadius",
         4.0,
         1.0,
         12.0,
         1.0,
         this.glow::getValue
      )
   );
   public final BooleanSetting throughWall = this.add(new BooleanSetting("ThroughWall", false));
   public final BooleanSetting tridents = this.add(new BooleanSetting("Tridents", false));
   private final Map<Integer, ArrowRender.Trail> map = new HashMap<>();
   private ClientLevel world;

   public ArrowRender() {
      super("ArrowRender", Module.Category.Render);
      this.setChinese("箭矢渲染");
      INSTANCE = this;
   }

   @EventListener
   public void tick(ClientTickEvent event) {
      if (!event.isPost()) {
         if (mc.level != this.world) {
            this.map.clear();
            this.world = mc.level;
         }

         if (nullCheck()) {
            this.map.clear();
         } else {
            long now = System.currentTimeMillis();
            long cutoff = now - (long)(this.lifetime.getValue() * 1000.0);
            Set<Integer> alive = new HashSet<>();

            for (Entity entity : mc.level.entitiesForRendering()) {
               if (entity instanceof AbstractArrow
                  && (!(entity instanceof ThrownTrident) || this.tridents.getValue())
                  && entity.isAlive()
                  && !(mc.player.distanceToSqr(entity) > this.range.getValue() * this.range.getValue())) {
                  alive.add(entity.getId());
                  ArrowRender.Trail trail = this.map.computeIfAbsent(entity.getId(), id -> new ArrowRender.Trail());
                  Vec3 pos = entity.position();
                  if (trail.current == null || trail.current.distanceToSqr(pos) > 1e-06) {
                     if (trail.current != null && trail.current.distanceToSqr(pos) > 256.0) {
                        trail.points.clear();
                     }

                     trail.points.addLast(new ArrowRender.Point(pos, now));

                     while (trail.points.size() > 64) {
                        trail.points.removeFirst();
                     }
                  }

                  trail.current = pos;
               }
            }

            this.map.entrySet().removeIf(entry -> {
               ArrayDeque<ArrowRender.Point> points = entry.getValue().points;

               while (!points.isEmpty() && points.peekFirst().time < cutoff) {
                  points.removeFirst();
               }

               return points.isEmpty() || !alive.contains(entry.getKey()) && points.size() < 2;
            });
         }
      }
   }

   @EventListener
   public void render(Render3DEvent event) {
      if (!nullCheck() && !this.map.isEmpty()) {
         this.renderTrails(event, false);
         if (this.glow.getValue() && FlowerClient.SHADER != null) {
            FlowerClient.SHADER
               .applyCrystalGlow(() -> this.renderTrails(event, true), this.glowRadius.getValueFloat(), 1.0F, !this.throughWall.getValue());
         }
      }
   }

   private void renderTrails(Render3DEvent event, boolean mask) {
      BufferBuilder vertices = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
      Vec3 camera = mc.gameRenderer.getMainCamera().position();
      Matrix4f matrix = event.matrixStack.last().pose();
      long now = System.currentTimeMillis();
      double duration = this.lifetime.getValue() * 1000.0;
      int tint = mask ? this.color.getValue().getRGB() : this.core.getValue().getRGB();
      double thickness = this.width.getValue() * (mask ? 2 : 1);

      for (Entry<Integer, ArrowRender.Trail> entry : this.map.entrySet()) {
         List<ArrowRender.Point> points = new ArrayList<>(entry.getValue().points);
         Entity entity = mc.level.getEntity(entry.getKey());
         if (entity != null && points.size() > 1 && entity.getDeltaMovement().lengthSqr() > 1e-06) {
            points.set(points.size() - 1, new ArrowRender.Point(entity.getPosition(event.tickDelta), now));
         }

         for (int i = 1; i < points.size(); i++) {
            ArrowRender.Point a = points.get(i - 1);
            ArrowRender.Point b = points.get(i);
            double opacity = Math.max(0.0, 1.0 - (now - a.time) / duration);
            if (!(opacity <= 0.0)) {
               Vec3 delta = b.position.subtract(a.position);
               if (!(delta.lengthSqr() < 1e-10)) {
                  Vec3 tangent = delta.normalize();
                  Vec3 side = tangent.cross(camera.subtract(a.position)).normalize();
                  if (side.lengthSqr() < 1e-10) {
                     side = new Vec3(1.0, 0.0, 0.0);
                  }

                  int argb = tint & 16777215 | (int)((tint >>> 24) * opacity) << 24;
                  double taper = this.style.is(ArrowRender.Style.Comet)
                     ? 0.2 + 0.8 * i / points.size()
                     : 1.0;
                  emitQuad(vertices, matrix, a.position.subtract(camera), b.position.subtract(camera), side.scale(thickness * taper), argb);
                  if (this.style.is(ArrowRender.Style.Magic) || this.style.is(ArrowRender.Style.Spiral)) {
                     Vec3 up = tangent.cross(side).normalize();
                     double radius = this.width.getValue() * 3.0;
                     double phase = i * 0.95 + now * 0.004;
                     Vec3 oa = side.scale(Math.cos(phase) * radius).add(up.scale(Math.sin(phase) * radius));
                     Vec3 ob = side.scale(Math.cos(phase + 0.95) * radius)
                        .add(up.scale(Math.sin(phase + 0.95) * radius));
                     emitQuad(
                        vertices,
                        matrix,
                        a.position.add(oa).subtract(camera),
                        b.position.add(ob).subtract(camera),
                        side.scale(thickness * 0.55),
                        argb
                     );
                     if (this.style.is(ArrowRender.Style.Magic)) {
                        emitQuad(
                           vertices,
                           matrix,
                           a.position.subtract(oa).subtract(camera),
                           b.position.subtract(ob).subtract(camera),
                           side.scale(thickness * 0.55),
                           argb
                        );
                     }
                  }
               }
            }
         }
      }

      WorldDrawing.draw(vertices.build(), !this.throughWall.getValue());
   }

   private static void emitQuad(BufferBuilder out, Matrix4f matrix, Vec3 a, Vec3 b, Vec3 offset, int argb) {
      for (Vec3 p : new Vec3[]{a.add(offset), a.subtract(offset), b.subtract(offset), b.add(offset)}) {
         out.addVertex(matrix, (float)p.x, (float)p.y, (float)p.z).setColor(argb);
      }
   }

   @Override
   public void onDisable() {
      this.map.clear();
      this.world = null;
   }

   @Override
   public void onLogout() {
      this.onDisable();
   }

   @Override
   public String flowerConfigClassId() {
      return "ArrowRender";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.style == setting) {
         return "style";
      } else if (this.range == setting) {
         return "range";
      } else if (this.lifetime == setting) {
         return "lifetime";
      } else if (this.width == setting) {
         return "width";
      } else if (this.color == setting) {
         return "color";
      } else if (this.core == setting) {
         return "core";
      } else if (this.glow == setting) {
         return "glow";
      } else if (this.glowRadius == setting) {
         return "glowRadius";
      } else if (this.throughWall == setting) {
         return "throughWall";
      } else {
         return this.tridents == setting ? "tridents" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private record Point(Vec3 position, long time) {
   }

   public enum Style {
      Magic,
      Spiral,
      Comet,
      Line;
   }

   private static final class Trail {
      final ArrayDeque<ArrowRender.Point> points = new ArrayDeque<>();
      Vec3 current;
   }
}

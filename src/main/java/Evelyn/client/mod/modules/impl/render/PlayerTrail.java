package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.render.WorldDrawing;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class PlayerTrail extends Module {
   private final ColorSetting trailColor = this.add(new ColorSetting("Color", new Color(255, 100, 200, 180)));
   private final SliderSetting trailLength = this.add(new SliderSetting("Length", 30, 5, 100));
   private final SliderSetting lineWidth = this.add(
      new SliderSetting(
         "LineWidth",
         0.3499999940395355,
         0.05000000074505806,
         2.0
      )
   );
   private final SliderSetting lineHeight = this.add(
      new SliderSetting(
         "LineHeight",
         0.8999999761581421,
         0.05000000074505806,
         2.0
      )
   );
   private final SliderSetting yOffset = this.add(
      new SliderSetting(
         "YOffset",
         0.6000000238418579,
         0.0,
         2.0,
         0.10000000149011612
      )
   );
   private final BooleanSetting onlySelf = this.add(new BooleanSetting("OnlySelf", true));
   private final SliderSetting updateInterval = this.add(new SliderSetting("UpdateInterval", 1, 1, 10));
   private final SliderSetting minStep = this.add(
      new SliderSetting(
         "MinStep", 0.07999999821186066, 0.009999999776482582, 0.5
      )
   );
   private final BooleanSetting cuteMode = this.add(new BooleanSetting("CuteMode", false));
   private final SliderSetting cuteStep = this.add(
      new SliderSetting(
         "CuteStep",
         0.3499999940395355,
         0.10000000149011612,
         1.5,
         0.05000000074505806
      )
   );
   private final SliderSetting rainbowSpeed = this.add(
      new SliderSetting(
         "RainbowSpeed",
         1.0,
         0.10000000149011612,
         5.0,
         0.10000000149011612
      )
   );
   private final List<PlayerTrail.PlayerTrailData> list = new CopyOnWriteArrayList<>();
   private int updateTickCounter = 0;
   private float rainbowHue = 0.0F;

   public PlayerTrail() {
      super("PlayerTrail", "Displays continuous trail line behind players", Module.Category.Render);
      this.setChinese("玩家轨迹线");
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.list.clear();
      this.updateTickCounter = 0;
      this.rainbowHue = 0.0F;
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.list.clear();
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.isOn()) {
         if (Wrapper.mc.level != null && Wrapper.mc.player != null) {
            if (this.cuteMode.getValue()) {
               this.rainbowHue = this.rainbowHue + this.rainbowSpeed.getValueFloat() * 0.5F;
               if (this.rainbowHue > 360.0F) {
                  this.rainbowHue = this.rainbowHue - 360.0F;
               }
            }

            this.updateTickCounter++;
            if (!(this.updateTickCounter < this.updateInterval.getValue())) {
               this.updateTickCounter = 0;

               for (Player player : Wrapper.mc.level.players()) {
                  if ((!this.onlySelf.getValue() || player == Wrapper.mc.player) && !player.isSpectator()) {
                     PlayerTrail.PlayerTrailData trailData = this.getOrCreateTrailData(player);
                     float heightOffset = this.yOffset.getValueFloat();
                     Vec3 currentPos = new Vec3(player.getX(), player.getY() + player.getEyeHeight(player.getPose()) * heightOffset, player.getZ());
                     if (trailData.points.isEmpty()
                        || trailData.points.get(trailData.points.size() - 1).position.distanceTo(currentPos) >= this.minStep.getValueFloat()) {
                        Color pointColor = this.getCurrentTrailColor();
                        trailData.points.add(new PlayerTrail.TrailPoint(currentPos, pointColor, (int)this.trailLength.getValue()));

                        while (trailData.points.size() > this.trailLength.getValue()) {
                           trailData.points.remove(0);
                        }
                     }
                  }
               }

               this.list.forEach(data -> data.points.removeIf(PlayerTrail.TrailPoint::shouldRemove));
            }
         }
      }
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      if (this.isOn()) {
         if (Wrapper.mc.level != null && Wrapper.mc.player != null) {
            if (!this.list.isEmpty()) {
               Camera camera = Wrapper.mc.gameRenderer.getMainCamera();
               Vec3 camPos = camera.position();
               if (this.cuteMode.getValue()) {
                  this.renderCuteTrails(matrixStack, camPos);
               } else {
                  this.renderTrails(matrixStack, camPos);
               }
            }
         }
      }
   }

   private Color getCurrentTrailColor() {
      if (this.cuteMode.getValue()) {
         float hue = this.rainbowHue / 360.0F;
         return Color.getHSBColor(hue, 0.8F, 1.0F);
      } else {
         return this.trailColor.getValue();
      }
   }

   private Color withAlpha(Color c, float alpha) {
      int a = Mth.clamp((int)(c.getAlpha() * alpha), 0, 255);
      return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
   }

   private void renderTrails(PoseStack matrixStack, Vec3 camPos) {
      BufferBuilder buffer = Tesselator.getInstance().begin(Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
      Matrix4f matrix = matrixStack.last().pose();
      float width = this.lineWidth.getValueFloat();
      float height = this.lineHeight.getValueFloat();

      for (PlayerTrail.PlayerTrailData trailData : this.list) {
         if ((!this.onlySelf.getValue() || trailData.player == Wrapper.mc.player) && trailData.points.size() >= 2) {
            for (PlayerTrail.TrailPoint point : trailData.points) {
               Vec3 relativePos = point.position.subtract(camPos);
               float alpha = point.getAlpha();
               Color c = this.withAlpha(point.color, alpha);
               buffer.addVertex(matrix, (float)relativePos.x, (float)relativePos.y, (float)relativePos.z)
                  .setColor(
                     c.getRed() / 255.0F,
                     c.getGreen() / 255.0F,
                     c.getBlue() / 255.0F,
                     c.getAlpha() / 255.0F
                  );
               buffer.addVertex(matrix, (float)relativePos.x, (float)(relativePos.y + height), (float)relativePos.z)
                  .setColor(
                     c.getRed() / 255.0F,
                     c.getGreen() / 255.0F,
                     c.getBlue() / 255.0F,
                     c.getAlpha() / 255.0F
                  );
            }
         }
      }

      WorldDrawing.draw(buffer.build(), false);
   }

   private void renderCuteTrails(PoseStack matrixStack, Vec3 camPos) {
      Color[] colors = new Color[]{
         new Color(69, 221, 255, 180),
         new Color(248, 139, 160, 180),
         new Color(255, 255, 255, 180),
         new Color(248, 139, 160, 180),
         new Color(69, 221, 255, 180)
      };
      float step = this.cuteStep.getValueFloat();

      for (int layer = 0; layer < 5; layer++) {
         this.renderTrailLayer(matrixStack, camPos, colors[layer], layer * step, step);
      }
   }

   private void renderTrailLayer(PoseStack matrixStack, Vec3 camPos, Color color, float layerYOffset, float layerHeight) {
      boolean hasData = false;

      for (PlayerTrail.PlayerTrailData trailData : this.list) {
         if ((!this.onlySelf.getValue() || trailData.player == Wrapper.mc.player) && trailData.points.size() >= 2) {
            hasData = true;
            break;
         }
      }

      if (hasData) {
         BufferBuilder buffer = Tesselator.getInstance().begin(Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
         Matrix4f matrix = matrixStack.last().pose();
         int vertexCountBefore = 0;

         for (PlayerTrail.PlayerTrailData trailData : this.list) {
            if ((!this.onlySelf.getValue() || trailData.player == Wrapper.mc.player) && trailData.points.size() >= 2) {
               for (int i = 0; i < trailData.points.size(); i++) {
                  PlayerTrail.TrailPoint point = trailData.points.get(i);
                  Vec3 relativePos = point.position.subtract(camPos);
                  float alpha = point.getAlpha();
                  Color c = this.withAlpha(color, alpha * 0.8F);
                  buffer.addVertex(matrix, (float)relativePos.x, (float)(relativePos.y + layerYOffset), (float)relativePos.z)
                     .setColor(
                        c.getRed() / 255.0F,
                        c.getGreen() / 255.0F,
                        c.getBlue() / 255.0F,
                        c.getAlpha() / 255.0F
                     );
                  buffer.addVertex(matrix, (float)relativePos.x, (float)(relativePos.y + layerYOffset + layerHeight), (float)relativePos.z)
                     .setColor(
                        c.getRed() / 255.0F,
                        c.getGreen() / 255.0F,
                        c.getBlue() / 255.0F,
                        c.getAlpha() / 255.0F
                     );
               }
            }
         }

         try {
            WorldDrawing.draw(buffer.build(), false);
         } catch (IllegalStateException e) {
            if (e.getMessage() == null || !e.getMessage().contains("BufferBuilder was empty")) {
               throw e;
            }
         }
      }
   }

   private PlayerTrail.PlayerTrailData getOrCreateTrailData(Player player) {
      for (PlayerTrail.PlayerTrailData data : this.list) {
         if (data.player == player) {
            return data;
         }
      }

      PlayerTrail.PlayerTrailData newData = new PlayerTrail.PlayerTrailData(player);
      this.list.add(newData);
      return newData;
   }

   @Override
   public String flowerConfigClassId() {
      return "PlayerTrail";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.trailColor == setting) {
         return "trailColor";
      } else if (this.trailLength == setting) {
         return "trailLength";
      } else if (this.lineWidth == setting) {
         return "lineWidth";
      } else if (this.lineHeight == setting) {
         return "lineHeight";
      } else if (this.yOffset == setting) {
         return "yOffset";
      } else if (this.onlySelf == setting) {
         return "onlySelf";
      } else if (this.updateInterval == setting) {
         return "updateInterval";
      } else if (this.minStep == setting) {
         return "minStep";
      } else if (this.cuteMode == setting) {
         return "cuteMode";
      } else if (this.cuteStep == setting) {
         return "cuteStep";
      } else {
         return this.rainbowSpeed == setting ? "rainbowSpeed" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private static class PlayerTrailData {
      public final Player player;
      public final List<PlayerTrail.TrailPoint> points;

      public PlayerTrailData(Player player) {
         this.player = player;
         this.points = new ArrayList<>();
      }
   }

   private static class TrailPoint {
      public final Vec3 position;
      public final Color color;
      public int life;
      public int prevLife;
      public final int maxLife;

      public TrailPoint(Vec3 position, Color color, int maxLife) {
         this.position = position;
         this.color = color;
         this.life = maxLife;
         this.prevLife = maxLife;
         this.maxLife = maxLife;
      }

      public boolean shouldRemove() {
         this.prevLife = this.life;
         return --this.life <= 0;
      }

      public float getAlpha() {
         float factor = (float)this.life / this.maxLife;
         return factor * factor;
      }
   }
}

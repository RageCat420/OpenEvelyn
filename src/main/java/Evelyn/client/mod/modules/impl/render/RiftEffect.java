package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.utils.player.PacketMotion;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.api.utils.render.RiftDrawing;
import Evelyn.client.api.utils.render.RiftShape;
import Evelyn.client.api.utils.render.RiftTimeline;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.awt.Color;
import net.minecraft.client.Camera;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class RiftEffect extends Module {
   private static final long CLOCK_START = System.nanoTime();
   private final BooleanSetting teleport = this.add(new BooleanSetting("Teleport", true));
   private final BooleanSetting dimensionChange = this.add(new BooleanSetting("DimensionChange", true));
   private final BooleanSetting lagback = this.add(new BooleanSetting("Lagback", true));
   private final SliderSetting minCorrection = this.add(
      new SliderSetting(
         "MinCorrection",
         0.75,
         0.05,
         5.0,
         0.05
      )
   );
   private final SliderSetting teleportDistance = this.add(
      new SliderSetting(
         "TeleportDistance",
         16.0,
         5.0,
         128.0,
         1.0
      )
   );
   private final SliderSetting duration = this.add(
      new SliderSetting(
            "Duration",
            4.0,
            1.0,
            8.0,
            0.1
         )
         .setSuffix("s")
   );
   private final SliderSetting cooldown = this.add(
      new SliderSetting(
            "Cooldown",
            0.6,
            0.1,
            5.0,
            0.1
         )
         .setSuffix("s")
   );
   private final SliderSetting size = this.add(
      new SliderSetting(
         "Size",
         4.3,
         1.0,
         10.0,
         0.1
      )
   );
   private final SliderSetting aspectRatio = this.add(
      new SliderSetting(
         "AspectRatio",
         1.82,
         1.0,
         4.0,
         0.01
      )
   );
   private final SliderSetting thickness = this.add(
      new SliderSetting(
         "Thickness",
         0.65,
         0.1,
         2.5,
         0.05
      )
   );
   private final SliderSetting tilt = this.add(
      new SliderSetting(
         "Tilt",
         -15.0,
         -90.0,
         90.0,
         1.0
      )
   );
   private final SliderSetting distance = this.add(
      new SliderSetting(
         "ViewDistance",
         3.0,
         1.0,
         8.0,
         0.1
      )
   );
   private final ColorSetting tint = this.add(new ColorSetting("Tint", new Color(255, 255, 255, 230)));
   private final SliderSetting particles = this.add(
      new SliderSetting(
         "Particles",
         160.0,
         32.0,
         384.0,
         1.0
      )
   );
   private final BooleanSetting stars = this.add(new BooleanSetting("StarBackground", true));
   private final SliderSetting starBrightness = this.add(
      new SliderSetting(
         "StarBrightness",
         1.5,
         0.1,
         5.0,
         0.1,
         this.stars::getValue
      )
   );
   private final BooleanSetting throughWalls = this.add(new BooleanSetting("ThroughWalls", false));
   private final BindSetting preview = this.add(new BindSetting("PreviewKey", -1));
   private final RiftTimeline timeline = new RiftTimeline();
   private Object world;
   private Object dimension;
   private boolean waitingDimension;
   private boolean previewDown;
   private int settleTicks;
   private long readyAt;

   public RiftEffect() {
      super("RiftEffect", "Particle rifts with a star-field interior on teleport, dimension changes and corrections.", Module.Category.Render);
      this.setChinese("传送裂隙");
   }

   @EventListener
   public void onPacket(PacketEvent.MainReceive mainReceive) {
      if (!nullCheck()) {
         long var2 = System.nanoTime();
         if (mainReceive.getPacket() instanceof ClientboundRespawnPacket clientboundRespawnPacket) {
            if (!clientboundRespawnPacket.commonPlayerSpawnInfo().dimension().equals(mc.level.dimension())) {
               this.timeline.clear();
               this.waitingDimension = true;
               this.settleTicks = 2;
            }
         } else if (mainReceive.getPacket() instanceof ClientboundPlayerPositionPacket clientboundPlayerPositionPacket
            && !this.waitingDimension
            && this.world == mc.level
            && var2 >= this.readyAt
            && mc.player.tickCount >= 20) {
            Vec3 vec = PacketMotion.correctionOffset(mc.player.position(), clientboundPlayerPositionPacket);
            RiftTimeline.Trigger trigger = RiftTimeline.correction(vec, this.minCorrection.getValue(), this.teleportDistance.getValue());
            if (trigger == RiftTimeline.Trigger.Teleport && this.teleport.getValue() || trigger == RiftTimeline.Trigger.Lagback && this.lagback.getValue()) {
               this.spawn(mc.player.position().add(vec), var2);
            }
         }
      }
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost()) {
         if (nullCheck()) {
            this.timeline.clear();
            this.previewDown = false;
         } else {
            long var2 = System.nanoTime();
            if (this.world != mc.level) {
               boolean var4 = this.dimension != null && !this.dimension.equals(mc.level.dimension());
               this.timeline.clear();
               this.world = mc.level;
               this.dimension = mc.level.dimension();
               this.waitingDimension = var4;
               this.settleTicks = 2;
               this.readyAt = var2 + 1000000000L;
            }

            if (this.waitingDimension && mc.screen == null && mc.level.hasChunkAt(mc.player.blockPosition()) && --this.settleTicks <= 0) {
               if (this.dimensionChange.getValue() && mc.player.isAlive()) {
                  this.spawn(mc.player.position(), var2);
               }

               this.waitingDimension = false;
               this.readyAt = var2 + 500000000L;
            }

            boolean var5 = this.preview.isPressed();
            if (var5 && !this.previewDown && mc.screen == null) {
               this.spawn(mc.player.position(), var2);
            }

            this.previewDown = var5;
            this.timeline.expire(var2);
         }
      }
   }

   private void spawn(Vec3 vec2, long var2) {
      Vec3 vec = Vec3.directionFromRotation(0.0F, mc.player.getYRot());
      this.timeline
         .spawn(
            vec2.add(vec.scale(this.distance.getValue()))
               .add(0.0, 1.2, 0.0),
            var2,
            this.duration.getValue(),
            this.cooldown.getValue(),
            mc.player.getYRot(),
            this.tilt.getValueFloat()
         );
   }

   @Override
   public void onRender3D(PoseStack poseStack) {
      if (!nullCheck() && !this.waitingDimension && this.world == mc.level) {
         long var2 = System.nanoTime();
         this.timeline.expire(var2);
         if (!this.timeline.active().isEmpty()) {
            Color color = this.tint.getValue();
            if (color.getAlpha() != 0) {
               BufferBuilder bufferBuilder = null;
               Camera camera = mc.gameRenderer.getMainCamera();
               float sizeValue = this.size.getValueFloat() * 0.5F;
               if (this.stars.getValue()) {
                  for (RiftTimeline.Rift rift : this.timeline.active()) {
                     double var10 = rift.progress(var2);
                     if (this.visible(rift, camera.position(), var10)) {
                        if (bufferBuilder == null) {
                           bufferBuilder = begin();
                        }

                        Matrix4f matrix4f2 = this.matrix(rift);
                        float var13 = sizeValue * RiftShape.width(var10);
                        float aspectRatioValue = sizeValue / this.aspectRatio.getValueFloat() * RiftShape.height(var10);
                        float var15 = this.halfDepth(var10);
                        float var16 = RiftShape.opacity(var10);

                        for (int index3 = 0; index3 < 96; index3++) {
                           RiftDrawing.cap(
                              bufferBuilder,
                              matrix4f2,
                              index3,
                              var13 * 0.82F,
                              aspectRatioValue * 0.82F,
                              0.0F,
                              colored(color, var16, 16777215)
                           );
                           RiftDrawing.wall(
                              bufferBuilder,
                              matrix4f2,
                              index3,
                              var13,
                              aspectRatioValue,
                              var15,
                              1.0F,
                              0.0F,
                              0.82F,
                              colored(color, var16, 10926847)
                           );
                           RiftDrawing.wall(
                              bufferBuilder,
                              matrix4f2,
                              index3,
                              var13,
                              aspectRatioValue,
                              0.0F,
                              0.82F,
                              -var15,
                              1.0F,
                              colored(color, var16, 10926847)
                           );
                        }
                     }
                  }

                  if (bufferBuilder != null) {
                     RiftDrawing.background(
                        bufferBuilder.build(),
                        !this.throughWalls.getValue(),
                        (float)(var2 - CLOCK_START) / 1e+09F,
                        this.starBrightness.getValueFloat()
                     );
                  }
               }

               bufferBuilder = null;

               for (RiftTimeline.Rift rift2 : this.timeline.active()) {
                  double var34 = rift2.progress(var2);
                  if (this.visible(rift2, camera.position(), var34)) {
                     if (bufferBuilder == null) {
                        bufferBuilder = begin();
                     }

                     Matrix4f matrix4f = this.matrix(rift2);
                     float var36 = sizeValue * RiftShape.width(var34);
                     float aspectRatioValue2 = sizeValue / this.aspectRatio.getValueFloat() * RiftShape.height(var34);
                     float var38 = this.halfDepth(var34);
                     float var39 = RiftShape.opacity(var34);
                     float var40 = (float)(var2 - rift2.start()) / 1e+09F;

                     for (byte var18 = -1; var18 <= 1; var18 += 2) {
                        float var19 = var18 * var38;

                        for (int index2 = 0; index2 < 96; index2++) {
                           float var21 = RiftShape.x(index2) * var36;
                           float var22 = RiftShape.y(index2) * aspectRatioValue2;
                           float var23 = RiftShape.x(index2 + 1) * var36;
                           float var24 = RiftShape.y(index2 + 1) * aspectRatioValue2;
                           RiftDrawing.tube(
                              bufferBuilder, matrix4f, var21, var22, var19, var23, var24, var19, sizeValue * 0.0025F, colored(color, var39, 12701951)
                           );
                           float var25 = ripple(index2, var40);
                           float var26 = ripple(index2 + 1, var40);
                           RiftDrawing.ribbon(
                              bufferBuilder,
                              matrix4f,
                              var21 * var25,
                              var22 * var25,
                              var23 * var26,
                              var24 * var26,
                              var19,
                              sizeValue * 0.026F,
                              colored(color, var39 * 0.8F, 7831039)
                           );
                        }
                     }

                     for (byte var41 = 0; var41 < 96; var41 += 24) {
                        float var43 = RiftShape.x(var41) * var36;
                        float var45 = RiftShape.y(var41) * aspectRatioValue2;
                        RiftDrawing.tube(
                           bufferBuilder,
                           matrix4f,
                           var43,
                           var45,
                           -var38,
                           var43,
                           var45,
                           var38,
                           sizeValue * 0.0018F,
                           colored(color, var39 * 0.45F, 7441151)
                        );
                     }

                     int particlesValue = this.particles.getValueInt();

                     for (int index = 0; index < particlesValue; index++) {
                        long var46 = rift2.start();
                        int var47 = Math.min(95, (int)(RiftShape.random(var46, index, 0) * 96.0F));
                        float var48 = 0.45F + RiftShape.random(var46, index, 1) * 0.9F;
                        float var49 = (var40 / var48 + RiftShape.random(var46, index, 2)) % 1.0F;
                        float var50 = var49 * (0.15F + RiftShape.random(var46, index, 3) * 0.75F);
                        float var51 = RiftShape.x(var47) * (var36 + sizeValue * var50);
                        float aspectRatioValue3 = RiftShape.y(var47) * (aspectRatioValue2 + sizeValue / this.aspectRatio.getValueFloat() * var50)
                           - sizeValue * 0.09F * var49 * var49;
                        float var28 = (RiftShape.random(var46, index, 4) - 0.5F)
                           * (var38 * 2.0F + sizeValue * var49 * 1.3F);
                        float var29 = var39 * (float)Math.sin(var49 * 3.141592653589793);
                        float var30 = sizeValue * (0.006F + RiftShape.random(var46, index, 5) * 0.014F);
                        RiftDrawing.shard(bufferBuilder, matrix4f, var51, aspectRatioValue3, var28, var30, colored(color, var29, index % 4 == 0 ? 11698687 : 5602815));
                     }
                  }
               }

               if (bufferBuilder != null) {
                  RiftDrawing.particles(bufferBuilder.build(), !this.throughWalls.getValue());
               }
            }
         }
      }
   }

   private static BufferBuilder begin() {
      return Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
   }

   private boolean visible(RiftTimeline.Rift rift, Vec3 vec, double var3) {
      return var3 > 0.0
         && var3 < 1.0
         && rift.center().distanceToSqr(vec) <= 16384.0;
   }

   private Matrix4f matrix(RiftTimeline.Rift rift) {
      PoseStack poseStack = Render3DUtil.matrixFrom(rift.center().x, rift.center().y, rift.center().z);
      poseStack.mulPose(RiftShape.orientation(rift.yaw(), rift.tilt()));
      return poseStack.last().pose();
   }

   private float halfDepth(double var1) {
      return this.thickness.getValueFloat() * 0.5F * Math.min(RiftShape.width(var1), RiftShape.height(var1));
   }

   private static float ripple(int var0, float var1) {
      double var2 = var0 % 96
         * 3.141592653589793
         * 2.0
         / 96.0;
      return 1.0F
         + 0.007F
            * (float)(
               Math.sin(var2 * 11.0 + var1 * 17.0F)
                  + Math.sin(var2 * 19.0 - var1 * 23.0F)
            );
   }

   private static int colored(Color color, float var1, int var2) {
      int var3 = (var2 >> 16 & 0xFF) * color.getRed() / 255;
      int var4 = (var2 >> 8 & 0xFF) * color.getGreen() / 255;
      int var5 = (var2 & 0xFF) * color.getBlue() / 255;
      return Math.round(color.getAlpha() * var1) << 24 | var3 << 16 | var4 << 8 | var5;
   }

   private void reset() {
      this.timeline.clear();
      this.world = null;
      this.dimension = null;
      this.waitingDimension = this.previewDown = false;
      this.settleTicks = 0;
      this.readyAt = System.nanoTime() + 1000000000L;
   }

   @Override
   public void onEnable() {
      this.reset();
   }

   @Override
   public void onDisable() {
      this.reset();
   }

   @Override
   public void onLogin() {
      this.reset();
   }

   @Override
   public void onLogout() {
      this.reset();
   }

   @Override
   public String flowerConfigClassId() {
      return "RiftEffect";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (setting == this.teleport) {
         return "teleport";
      } else if (setting == this.dimensionChange) {
         return "dimensionChange";
      } else if (setting == this.lagback) {
         return "lagback";
      } else if (setting == this.minCorrection) {
         return "minCorrection";
      } else if (setting == this.teleportDistance) {
         return "teleportDistance";
      } else if (setting == this.duration) {
         return "duration";
      } else if (setting == this.cooldown) {
         return "cooldown";
      } else if (setting == this.size) {
         return "size";
      } else if (setting == this.aspectRatio) {
         return "aspectRatio";
      } else if (setting == this.thickness) {
         return "thickness";
      } else if (setting == this.tilt) {
         return "tilt";
      } else if (setting == this.distance) {
         return "distance";
      } else if (setting == this.tint) {
         return "tint";
      } else if (setting == this.particles) {
         return "particles";
      } else if (setting == this.stars) {
         return "stars";
      } else if (setting == this.starBrightness) {
         return "starBrightness";
      } else if (setting == this.throughWalls) {
         return "throughWalls";
      } else if (setting == this.preview) {
         return "preview";
      } else if (setting == this.drawn) {
         return "drawn";
      } else {
         return setting == this.getBindSetting() ? "bindSetting" : null;
      }
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      return null;
   }
}

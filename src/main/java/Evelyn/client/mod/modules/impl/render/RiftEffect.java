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
         long now = System.nanoTime();
         if (mainReceive.getPacket() instanceof ClientboundRespawnPacket clientboundRespawnPacket) {
            if (!clientboundRespawnPacket.commonPlayerSpawnInfo().dimension().equals(mc.level.dimension())) {
               this.timeline.clear();
               this.waitingDimension = true;
               this.settleTicks = 2;
            }
         } else if (mainReceive.getPacket() instanceof ClientboundPlayerPositionPacket clientboundPlayerPositionPacket
            && !this.waitingDimension
            && this.world == mc.level
            && now >= this.readyAt
            && mc.player.tickCount >= 20) {
            Vec3 vec = PacketMotion.correctionOffset(mc.player.position(), clientboundPlayerPositionPacket);
            RiftTimeline.Trigger trigger = RiftTimeline.correction(vec, this.minCorrection.getValue(), this.teleportDistance.getValue());
            if (trigger == RiftTimeline.Trigger.Teleport && this.teleport.getValue() || trigger == RiftTimeline.Trigger.Lagback && this.lagback.getValue()) {
               this.spawn(mc.player.position().add(vec), now);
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
            long now = System.nanoTime();
            if (this.world != mc.level) {
               boolean matches = this.dimension != null && !this.dimension.equals(mc.level.dimension());
               this.timeline.clear();
               this.world = mc.level;
               this.dimension = mc.level.dimension();
               this.waitingDimension = matches;
               this.settleTicks = 2;
               this.readyAt = now + 1000000000L;
            }

            if (this.waitingDimension && mc.screen == null && mc.level.hasChunkAt(mc.player.blockPosition()) && --this.settleTicks <= 0) {
               if (this.dimensionChange.getValue() && mc.player.isAlive()) {
                  this.spawn(mc.player.position(), now);
               }

               this.waitingDimension = false;
               this.readyAt = now + 500000000L;
            }

            boolean previewPressed = this.preview.isPressed();
            if (previewPressed && !this.previewDown && mc.screen == null) {
               this.spawn(mc.player.position(), now);
            }

            this.previewDown = previewPressed;
            this.timeline.expire(now);
         }
      }
   }

   private void spawn(Vec3 vec2, long now) {
      Vec3 vec = Vec3.directionFromRotation(0.0F, mc.player.getYRot());
      this.timeline
         .spawn(
            vec2.add(vec.scale(this.distance.getValue()))
               .add(0.0, 1.2, 0.0),
            now,
            this.duration.getValue(),
            this.cooldown.getValue(),
            mc.player.getYRot(),
            this.tilt.getValueFloat()
         );
   }

   @Override
   public void onRender3D(PoseStack poseStack) {
      if (!nullCheck() && !this.waitingDimension && this.world == mc.level) {
         long now = System.nanoTime();
         this.timeline.expire(now);
         if (!this.timeline.active().isEmpty()) {
            Color color = this.tint.getValue();
            if (color.getAlpha() != 0) {
               BufferBuilder bufferBuilder = null;
               Camera camera = mc.gameRenderer.getMainCamera();
               float sizeValue = this.size.getValueFloat() * 0.5F;
               if (this.stars.getValue()) {
                  for (RiftTimeline.Rift rift : this.timeline.active()) {
                     double starProgress = rift.progress(now);
                     if (this.visible(rift, camera.position(), starProgress)) {
                        if (bufferBuilder == null) {
                           bufferBuilder = begin();
                        }

                        Matrix4f matrix4f2 = this.matrix(rift);
                        float starWidth = sizeValue * RiftShape.width(starProgress);
                        float aspectRatioValue = sizeValue / this.aspectRatio.getValueFloat() * RiftShape.height(starProgress);
                        float starHalfDepth = this.halfDepth(starProgress);
                        float starOpacity = RiftShape.opacity(starProgress);

                        for (int index3 = 0; index3 < 96; index3++) {
                           RiftDrawing.cap(
                              bufferBuilder,
                              matrix4f2,
                              index3,
                              starWidth * 0.82F,
                              aspectRatioValue * 0.82F,
                              0.0F,
                              colored(color, starOpacity, 16777215)
                           );
                           RiftDrawing.wall(
                              bufferBuilder,
                              matrix4f2,
                              index3,
                              starWidth,
                              aspectRatioValue,
                              starHalfDepth,
                              1.0F,
                              0.0F,
                              0.82F,
                              colored(color, starOpacity, 10926847)
                           );
                           RiftDrawing.wall(
                              bufferBuilder,
                              matrix4f2,
                              index3,
                              starWidth,
                              aspectRatioValue,
                              0.0F,
                              0.82F,
                              -starHalfDepth,
                              1.0F,
                              colored(color, starOpacity, 10926847)
                           );
                        }
                     }
                  }

                  if (bufferBuilder != null) {
                     RiftDrawing.background(
                        bufferBuilder.build(),
                        !this.throughWalls.getValue(),
                        (float)(now - CLOCK_START) / 1e+09F,
                        this.starBrightness.getValueFloat()
                     );
                  }
               }

               bufferBuilder = null;

               for (RiftTimeline.Rift rift2 : this.timeline.active()) {
                  double riftProgress = rift2.progress(now);
                  if (this.visible(rift2, camera.position(), riftProgress)) {
                     if (bufferBuilder == null) {
                        bufferBuilder = begin();
                     }

                     Matrix4f matrix4f = this.matrix(rift2);
                     float riftWidth = sizeValue * RiftShape.width(riftProgress);
                     float aspectRatioValue2 = sizeValue / this.aspectRatio.getValueFloat() * RiftShape.height(riftProgress);
                     float riftHalfDepth = this.halfDepth(riftProgress);
                     float riftOpacity = RiftShape.opacity(riftProgress);
                     float age = (float)(now - rift2.start()) / 1e+09F;

                     for (byte index4 = -1; index4 <= 1; index4 += 2) {
                        float sideOffset = index4 * riftHalfDepth;

                        for (int index2 = 0; index2 < 96; index2++) {
                           float pointX = RiftShape.getX(index2) * riftWidth;
                           float pointY = RiftShape.getY(index2) * aspectRatioValue2;
                           float nextX = RiftShape.getX(index2 + 1) * riftWidth;
                           float nextY = RiftShape.getY(index2 + 1) * aspectRatioValue2;
                           RiftDrawing.tube(
                              bufferBuilder, matrix4f, pointX, pointY, sideOffset, nextX, nextY, sideOffset, sizeValue * 0.0025F, colored(color, riftOpacity, 12701951)
                           );
                           float ripple2 = ripple(index2, age);
                           float ripple3 = ripple(index2 + 1, age);
                           RiftDrawing.ribbon(
                              bufferBuilder,
                              matrix4f,
                              pointX * ripple2,
                              pointY * ripple2,
                              nextX * ripple3,
                              nextY * ripple3,
                              sideOffset,
                              sizeValue * 0.026F,
                              colored(color, riftOpacity * 0.8F, 7831039)
                           );
                        }
                     }

                     for (byte index5 = 0; index5 < 96; index5 += 24) {
                        float spineX = RiftShape.getX(index5) * riftWidth;
                        float spineY = RiftShape.getY(index5) * aspectRatioValue2;
                        RiftDrawing.tube(
                           bufferBuilder,
                           matrix4f,
                           spineX,
                           spineY,
                           -riftHalfDepth,
                           spineX,
                           spineY,
                           riftHalfDepth,
                           sizeValue * 0.0018F,
                           colored(color, riftOpacity * 0.45F, 7441151)
                        );
                     }

                     int particlesValue = this.particles.getValueInt();

                     for (int index = 0; index < particlesValue; index++) {
                        long start2 = rift2.start();
                        int outlineIndex = Math.min(95, (int)(RiftShape.random(start2, index, 0) * 96.0F));
                        float lifetime = 0.45F + RiftShape.random(start2, index, 1) * 0.9F;
                        float phase = (age / lifetime + RiftShape.random(start2, index, 2)) % 1.0F;
                        float radialOffset = phase * (0.15F + RiftShape.random(start2, index, 3) * 0.75F);
                        float shardX = RiftShape.getX(outlineIndex) * (riftWidth + sizeValue * radialOffset);
                        float aspectRatioValue3 = RiftShape.getY(outlineIndex) * (aspectRatioValue2 + sizeValue / this.aspectRatio.getValueFloat() * radialOffset)
                           - sizeValue * 0.09F * phase * phase;
                        float shardZ = (RiftShape.random(start2, index, 4) - 0.5F)
                           * (riftHalfDepth * 2.0F + sizeValue * phase * 1.3F);
                        float shardAlpha = riftOpacity * (float)Math.sin(phase * 3.141592653589793);
                        float shardSize = sizeValue * (0.006F + RiftShape.random(start2, index, 5) * 0.014F);
                        RiftDrawing.shard(bufferBuilder, matrix4f, shardX, aspectRatioValue3, shardZ, shardSize, colored(color, shardAlpha, index % 4 == 0 ? 11698687 : 5602815));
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

   private boolean visible(RiftTimeline.Rift rift, Vec3 vec, double progress) {
      return progress > 0.0
         && progress < 1.0
         && rift.center().distanceToSqr(vec) <= 16384.0;
   }

   private Matrix4f matrix(RiftTimeline.Rift rift) {
      PoseStack poseStack = Render3DUtil.matrixFrom(rift.center().x, rift.center().y, rift.center().z);
      poseStack.mulPose(RiftShape.orientation(rift.yaw(), rift.tilt()));
      return poseStack.last().pose();
   }

   private float halfDepth(double progress) {
      return this.thickness.getValueFloat() * 0.5F * Math.min(RiftShape.width(progress), RiftShape.height(progress));
   }

   private static float ripple(int index, float time) {
      double angle = index % 96
         * 3.141592653589793
         * 2.0
         / 96.0;
      return 1.0F
         + 0.007F
            * (float)(
               Math.sin(angle * 11.0 + time * 17.0F)
                  + Math.sin(angle * 19.0 - time * 23.0F)
            );
   }

   private static int colored(Color color, float alphaScale, int rgb) {
      int red = (rgb >> 16 & 0xFF) * color.getRed() / 255;
      int green = (rgb >> 8 & 0xFF) * color.getGreen() / 255;
      int blue = (rgb & 0xFF) * color.getBlue() / 255;
      return Math.round(color.getAlpha() * alphaScale) << 24 | red << 16 | green << 8 | blue;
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

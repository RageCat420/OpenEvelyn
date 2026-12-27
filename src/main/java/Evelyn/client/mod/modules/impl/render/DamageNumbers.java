package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.DeathEvent;
import Evelyn.client.api.events.impl.TotemEvent;
import Evelyn.client.api.utils.render.WorldDrawing;
import Evelyn.client.api.utils.render.WorldTextRenderer;
import Evelyn.client.api.utils.skija.SkijaGlowRenderer;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class DamageNumbers extends Module {
   public static DamageNumbers INSTANCE;
   private final SliderSetting range = this.add(
      new SliderSetting(
            "Range",
            16.0,
            1.0,
            64.0,
            0.5
         )
         .setSuffix("m")
   );
   private final SliderSetting criticalDamage = this.add(
      new SliderSetting(
            "CriticalDamage",
            8.0,
            0.5,
            40.0,
            0.5
         )
         .setSuffix("hp")
   );
   private final SliderSetting lifeTime = this.add(
      new SliderSetting(
            "LifeTime",
            1.2,
            0.3,
            3.0,
            0.05
         )
         .setSuffix("s")
   );
   private final SliderSetting riseSpeed = this.add(
      new SliderSetting(
            "RiseSpeed",
            1.0,
            0.1,
            3.0,
            0.05
         )
         .setSuffix("x")
   );
   private final SliderSetting normalScale = this.add(
      new SliderSetting(
            "NormalScale",
            1.0,
            0.25,
            3.0,
            0.05
         )
         .setSuffix("x")
   );
   private final SliderSetting criticalScale = this.add(
      new SliderSetting(
            "CriticalScale",
            1.65,
            0.25,
            4.0,
            0.05
         )
         .setSuffix("x")
   );
   private final SliderSetting killLifeTime = this.add(
      new SliderSetting(
            "KillLifeTime",
            1.5,
            0.5,
            3.0,
            0.05
         )
         .setSuffix("s")
   );
   private final BooleanSetting absorption = this.add(new BooleanSetting("Absorption", true));
   private final BooleanSetting criticalLabel = this.add(new BooleanSetting("CriticalLabel", true));
   private final ColorSetting normalColor = this.add(new ColorSetting("NormalColor", new Color(255, 82, 82, 255)));
   private final ColorSetting criticalColor = this.add(new ColorSetting("CriticalColor", new Color(255, 196, 32, 255)));
   private final ColorSetting criticalTextColor = this.add(new ColorSetting("CriticalTextColor", new Color(240, 231, 255, 255)));
   private final ColorSetting criticalGlowColor = this.add(new ColorSetting("CriticalGlow", new Color(135, 86, 200, 180)));
   private final ColorSetting killColor = this.add(new ColorSetting("KillColor", new Color(255, 38, 50, 255)));
   private final Map<UUID, Float> map = new HashMap<>();
   private final Map<UUID, Long> map2 = new HashMap<>();
   private final Map<UUID, Long> map3 = new HashMap<>();
   private final List<DamageNumbers.DamagePopup> list = new ArrayList<>();
   private final Random random = new Random();
   private boolean absorptionWasEnabled;

   public DamageNumbers() {
      super("DamageNumbers", "Shows floating damage numbers above nearby enemies", Module.Category.Render);
      this.setChinese("伤害数字");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      this.clearState();
      this.absorptionWasEnabled = this.absorption.getValue();
      this.snapshotHealth();
   }

   @Override
   public void onDisable() {
      this.clearState();
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost()) {
         if (nullCheck()) {
            this.clearState();
         } else if (this.absorptionWasEnabled != this.absorption.getValue()) {
            this.clearState();
            this.absorptionWasEnabled = this.absorption.getValue();
            this.snapshotHealth();
         } else {
            Set<UUID> present = new HashSet<>();
            long now = System.currentTimeMillis();
            double rangeSq = this.range.getValue() * this.range.getValue();

            for (Player player : mc.level.players()) {
               UUID uuid = player.getUUID();
               present.add(uuid);
               float current = this.getEffectiveHealth(player);
               Float previous = this.map.put(uuid, current);
               if (previous != null && player != mc.player) {
                  Long suppressedUntil = this.map2.get(uuid);
                  if (suppressedUntil != null) {
                     if (now <= suppressedUntil) {
                        continue;
                     }

                     this.map2.remove(uuid);
                  }

                  float damage = previous - current;
                  if (!(damage <= 0.049F) && !(mc.player.distanceToSqr(player) > rangeSq) && !FlowerClient.FRIEND.isFriend(player)) {
                     boolean critical = damage > this.criticalDamage.getValueFloat();
                     this.spawnPopup(player, this.formatDamage(damage), now, critical ? DamageNumbers.PopupType.CRITICAL : DamageNumbers.PopupType.DAMAGE);
                  }
               }
            }

            this.map.keySet().removeIf(uuidx -> !present.contains(uuidx));
            this.map2.keySet().removeIf(uuidx -> !present.contains(uuidx));
            this.map3.entrySet().removeIf(entry -> now > entry.getValue());
            this.list.removeIf(popup -> (float)(now - popup.createdAt) > this.getPopupDuration(popup));
         }
      }
   }

   @EventListener
   public void onTotemPop(TotemEvent event) {
      if (!nullCheck() && event.getPlayer() != null && event.getPlayer() != mc.player) {
         Player player = event.getPlayer();
         if (!FlowerClient.FRIEND.isFriend(player) && !(mc.player.distanceToSqr(player) > this.range.getValue() * this.range.getValue())) {
            int popCount = FlowerClient.POP.getPop(player);
            mc.execute(() -> {
               if (!nullCheck()) {
                  long now = System.currentTimeMillis();
                  UUID uuid = player.getUUID();
                  if (this.map3.getOrDefault(uuid, 0L) < now) {
                     this.map2.put(uuid, now + 160L);
                     this.map.put(uuid, this.getEffectiveHealth(player));
                     this.spawnPopup(player, "POP ×" + popCount, now, DamageNumbers.PopupType.POP);
                  }
               }
            });
         }
      }
   }

   @EventListener
   public void onDeath(DeathEvent event) {
      if (!nullCheck() && event.getPlayer() != null && event.getPlayer() != mc.player) {
         Player player = event.getPlayer();
         if (!FlowerClient.FRIEND.isFriend(player) && !(mc.player.distanceToSqr(player) > this.range.getValue() * this.range.getValue())) {
            long now = System.currentTimeMillis();
            UUID uuid = player.getUUID();
            this.map3.put(uuid, now + 1000L);
            this.map2.put(uuid, now + 500L);
            this.map.put(uuid, this.getEffectiveHealth(player));
            this.list.removeIf(popup -> popup.playerId.equals(uuid) && now - popup.createdAt <= 600L);
            this.spawnPopup(player, "KILL!", now, DamageNumbers.PopupType.KILL);
         }
      }
   }

   @Override
   public void onRender3D(PoseStack ignored) {
      if (!nullCheck() && !this.list.isEmpty()) {
         CameraRenderState camera = mc.gameRenderer.getGameRenderState().levelRenderState.cameraRenderState;
         if (camera.initialized) {
            long now = System.currentTimeMillis();
            Iterator<DamageNumbers.DamagePopup> iterator = this.list.iterator();

            while (iterator.hasNext()) {
               DamageNumbers.DamagePopup popup = iterator.next();
               float duration = Math.max(1.0F, this.getPopupDuration(popup));
               float progress = Mth.clamp((float)(now - popup.createdAt) / duration, 0.0F, 1.0F);
               if (progress >= 1.0F) {
                  iterator.remove();
               } else {
                  double rise = easeOutCubic(progress) * 1.25 * this.riseSpeed.getValue();
                  Vec3 anchor = popup.origin.add(0.0, rise, 0.0);
                  float alpha = 1.0F
                     - Mth.clamp(
                        (progress - 0.62F) / 0.38F,
                        0.0F,
                        1.0F
                     );
                  boolean emphasized = popup.type != DamageNumbers.PopupType.DAMAGE;
                  float scale = emphasized
                     ? this.computeEmphasisScale(progress) * this.criticalScale.getValueFloat()
                     : (0.9F + 0.1F * (1.0F - progress))
                        * this.normalScale.getValueFloat();
                  if (popup.type == DamageNumbers.PopupType.KILL) {
                     scale *= 1.2F;
                  }

                  float driftX = popup.drift * progress;
                  if (popup.type == DamageNumbers.PopupType.KILL) {
                     driftX += (float)Math.sin(progress * 62.0F)
                        * (1.0F - progress)
                        * 4.0F;
                  }

                  float bounceY = emphasized
                     ? (float)(
                           -Math.sin(
                              Math.min(progress / 0.28F, 1.0F)
                                 * 3.141592653589793
                           )
                        )
                        * 8.0F
                     : 0.0F;
                  String text;
                  if (popup.type != DamageNumbers.PopupType.POP && popup.type != DamageNumbers.PopupType.KILL) {
                     text = popup.type == DamageNumbers.PopupType.CRITICAL ? popup.label : "-" + popup.label;
                  } else {
                     text = popup.label;
                  }
                  Color base = switch (popup.type) {
                     case DAMAGE -> this.normalColor.getValue();
                     case CRITICAL, POP -> this.getCriticalColor(progress);
                     case KILL -> this.getKillColor(progress);
                  };
                  int color = applyAlpha(base, alpha);
                  PoseStack matrices = createPopupMatrix(camera, anchor, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), scale, driftX, bounceY);
                  if (matrices != null) {
                     if (popup.type == DamageNumbers.PopupType.CRITICAL) {
                        this.drawCriticalLabel(matrices, text, alpha);
                     } else {
                        int width = mc.font.width(text);
                        WorldTextRenderer.draw(matrices, text, -width / 2.0F, -9 / 2.0F, color);
                     }
                  }
               }
            }
         }
      }
   }

   private static PoseStack createPopupMatrix(CameraRenderState camera, Vec3 anchor, int guiWidth, int guiHeight, float scale, float driftX, float bounceY) {
      Vec3 relative = anchor.subtract(camera.pos);
      Vector3f view = camera.viewRotationMatrix.transformPosition((float)relative.x, (float)relative.y, (float)relative.z, new Vector3f());
      float depth = -view.z;
      float horizontal = camera.projectionMatrix.m00();
      float vertical = camera.projectionMatrix.m11();
      if (Float.isFinite(view.x)
         && Float.isFinite(view.y)
         && Float.isFinite(depth)
         && !(depth <= 0.05F)
         && Float.isFinite(horizontal)
         && !(horizontal <= 0.0F)
         && Float.isFinite(vertical)
         && !(vertical <= 0.0F)
         && guiWidth > 0
         && guiHeight > 0) {
         float pixelX = 2.0F * depth / (horizontal * guiWidth);
         float pixelY = 2.0F * depth / (vertical * guiHeight);
         PoseStack matrices = new PoseStack();
         matrices.mulPose(camera.viewRotationMatrix);
         matrices.translate(relative.x, relative.y, relative.z);
         matrices.mulPose(camera.orientation);
         matrices.scale(pixelX, -pixelY, pixelY);
         matrices.translate(driftX, bounceY, 0.0F);
         matrices.scale(scale, scale, 1.0F);
         return matrices;
      } else {
         return null;
      }
   }

   private void drawCriticalLabel(PoseStack matrices, String text, float alpha) {
      Color glowColor = this.criticalGlowColor.getValue();
      if (this.criticalLabel.getValue() && SkijaGlowRenderer.isAvailable()) {
         Identifier texture = SkijaGlowRenderer.createCriticalDamageTexture(text, this.criticalTextColor.getValue(), glowColor);
         if (SkijaGlowRenderer.isTextureReady(texture)) {
            int[] physicalSize = SkijaGlowRenderer.getTextureSize(texture);
            if (physicalSize != null) {
               double guiScale = mc.getWindow().getGuiScale();
               int width = Math.max(1, (int)Math.ceil(physicalSize[0] / guiScale));
               int height = Math.max(1, (int)Math.ceil(physicalSize[1] / guiScale));
               BufferBuilder vertices = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
               Matrix4f pose = matrices.last().pose();
               float left = -width * 0.5F;
               float top = -height * 0.5F;
               int tint = Math.clamp(Math.round(alpha * 255.0F), 0, 255) << 24 | 16777215;
               vertices.addVertex(pose, left, top, 0.0F).setUv(0.0F, 0.0F).setColor(tint);
               vertices.addVertex(pose, left, top + height, 0.0F)
                  .setUv(0.0F, 1.0F)
                  .setColor(tint);
               vertices.addVertex(pose, left + width, top + height, 0.0F)
                  .setUv(1.0F, 1.0F)
                  .setColor(tint);
               vertices.addVertex(pose, left + width, top, 0.0F)
                  .setUv(1.0F, 0.0F)
                  .setColor(tint);
               WorldDrawing.drawTexture(vertices.buildOrThrow(), texture, false);
               return;
            }
         }
      }

      String fallbackText = this.criticalLabel.getValue() ? "♛ " + text : text;
      float fontScale = 2.5F;
      float x = -mc.font.width(fallbackText) / 2.0F;
      float y = -9 / 2.0F;
      int glow = applyAlpha(glowColor, alpha * 0.82F);
      float[][] offsets = new float[][]{
         {-1.2F, 0.0F},
         {1.2F, 0.0F},
         {0.0F, -1.2F},
         {0.0F, 1.2F},
         {-0.85F, -0.85F},
         {0.85F, -0.85F},
         {-0.85F, 0.85F},
         {0.85F, 0.85F}
      };
      matrices.pushPose();

      try (WorldTextRenderer.Batch batch = WorldTextRenderer.batch()) {
         matrices.scale(fontScale, fontScale, 1.0F);

         for (float[] offset : offsets) {
            WorldTextRenderer.draw(matrices, fallbackText, x + offset[0] / fontScale, y + offset[1] / fontScale, glow);
         }

         WorldTextRenderer.draw(matrices, fallbackText, x, y, applyAlpha(this.criticalTextColor.getValue(), alpha));
      } finally {
         matrices.popPose();
      }
   }

   private void snapshotHealth() {
      if (mc.level != null) {
         for (Player player : mc.level.players()) {
            this.map.put(player.getUUID(), this.getEffectiveHealth(player));
         }
      }
   }

   private void spawnPopup(Player player, String label, long now, DamageNumbers.PopupType type) {
      boolean emphasized = type != DamageNumbers.PopupType.DAMAGE;
      double spread = emphasized ? 0.36 : 0.22;
      Vec3 origin = player.position()
         .add(
            (this.random.nextDouble() - 0.5) * spread,
            player.getBbHeight() * 0.72
               + 0.25
               + this.random.nextDouble() * 0.18,
            (this.random.nextDouble() - 0.5) * spread
         );
      float drift = (this.random.nextFloat() - 0.5F)
         * (emphasized ? 18.0F : 8.0F);
      this.list.add(new DamageNumbers.DamagePopup(player.getUUID(), label, origin, now, type, drift));
   }

   private float getPopupDuration(DamageNumbers.DamagePopup popup) {
      double seconds = popup.type == DamageNumbers.PopupType.KILL ? this.killLifeTime.getValue() : this.lifeTime.getValue();
      return (float)(seconds * 1000.0);
   }

   private float getEffectiveHealth(Player player) {
      return player.getHealth() + (this.absorption.getValue() ? player.getAbsorptionAmount() : 0.0F);
   }

   private String formatDamage(float damage) {
      float rounded = Math.round(damage * 10.0F) / 10.0F;
      return Math.abs(rounded - Math.round(rounded)) < 0.001F
         ? Integer.toString(Math.round(rounded))
         : String.format(Locale.ROOT, "%.1f", rounded);
   }

   private float computeEmphasisScale(float progress) {
      if (progress < 0.12F) {
         return 0.55F + 0.65F * (progress / 0.12F);
      } else {
         return progress < 0.3F
            ? 1.2F
               - 0.2F * ((progress - 0.12F) / 0.18F)
            : 1.0F
               - 0.12F * ((progress - 0.3F) / 0.7F);
      }
   }

   private Color getCriticalColor(float progress) {
      Color configured = this.criticalColor.getValue();
      Color hot = new Color(255, 72, 24, configured.getAlpha());
      float pulse = (float)Math.sin(
         Math.min(progress / 0.42F, 1.0F) * 3.141592653589793
      );
      return blend(configured, hot, pulse * 0.72F);
   }

   private Color getKillColor(float progress) {
      Color configured = this.killColor.getValue();
      Color white = new Color(255, 255, 255, configured.getAlpha());
      float flash = (float)Math.sin(
         Math.min(progress / 0.34F, 1.0F) * 3.141592653589793
      );
      return blend(configured, white, flash * 0.92F);
   }

   private static Color blend(Color first, Color second, float amount) {
      float t = Mth.clamp(amount, 0.0F, 1.0F);
      int red = Math.round(first.getRed() + (second.getRed() - first.getRed()) * t);
      int green = Math.round(first.getGreen() + (second.getGreen() - first.getGreen()) * t);
      int blue = Math.round(first.getBlue() + (second.getBlue() - first.getBlue()) * t);
      int alpha = Math.round(first.getAlpha() + (second.getAlpha() - first.getAlpha()) * t);
      return new Color(red, green, blue, alpha);
   }

   private static int applyAlpha(Color color, float alphaMultiplier) {
      int alpha = Mth.clamp(Math.round(color.getAlpha() * alphaMultiplier), 0, 255);
      return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha).getRGB();
   }

   private static double easeOutCubic(float progress) {
      double inverse = 1.0 - progress;
      return 1.0 - inverse * inverse * inverse;
   }

   private void clearState() {
      this.map.clear();
      this.map2.clear();
      this.map3.clear();
      this.list.clear();
   }

   @Override
   public String flowerConfigClassId() {
      return "DamageNumbers";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.range == setting) {
         return "range";
      } else if (this.criticalDamage == setting) {
         return "criticalDamage";
      } else if (this.lifeTime == setting) {
         return "lifeTime";
      } else if (this.riseSpeed == setting) {
         return "riseSpeed";
      } else if (this.normalScale == setting) {
         return "normalScale";
      } else if (this.criticalScale == setting) {
         return "criticalScale";
      } else if (this.killLifeTime == setting) {
         return "killLifeTime";
      } else if (this.absorption == setting) {
         return "absorption";
      } else if (this.criticalLabel == setting) {
         return "criticalLabel";
      } else if (this.normalColor == setting) {
         return "normalColor";
      } else if (this.criticalColor == setting) {
         return "criticalColor";
      } else if (this.criticalTextColor == setting) {
         return "criticalTextColor";
      } else if (this.criticalGlowColor == setting) {
         return "criticalGlowColor";
      } else {
         return this.killColor == setting ? "killColor" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private record DamagePopup(UUID playerId, String label, Vec3 origin, long createdAt, DamageNumbers.PopupType type, float drift) {
   }

   private enum PopupType {
      DAMAGE,
      CRITICAL,
      POP,
      KILL;
   }
}

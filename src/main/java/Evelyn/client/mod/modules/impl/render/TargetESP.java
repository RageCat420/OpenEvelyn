package Evelyn.client.mod.modules.impl.render;

import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.api.utils.render.WorldDrawing;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.combat.CrystalBot;
import Evelyn.client.mod.modules.impl.combat.Follower;
import Evelyn.client.mod.modules.impl.combat.MaceGodPlus;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import java.awt.Color;
import java.util.Arrays;
import net.minecraft.client.Camera;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;

public final class TargetESP extends Module {
   public static TargetESP INSTANCE;
   private static final Identifier CAPTURE_TEXTURE = Identifier.fromNamespaceAndPath("flower", "textures/target/capture.png");
   private static final long START_TIME_NANOS = System.nanoTime();
   private final BooleanSetting crystalAura = this.add(new BooleanSetting("CrystalAura", true));
   private final BooleanSetting follower = this.add(new BooleanSetting("Follower", true));
   private final BooleanSetting maceGodPlus = this.add(new BooleanSetting("MaceGodPlus", true));
   private final ColorSetting color = this.add(new ColorSetting("Color", new Color(189, 153, 255, 220)));
   private final BooleanSetting rainbow = this.add(new BooleanSetting("Rainbow", false));
   private final SliderSetting size = this.add(
      new SliderSetting(
         "Size",
         1.6,
         0.3,
         4.0,
         0.1
      )
   );
   private final SliderSetting height = this.add(
      new SliderSetting(
         "Height",
         0.55,
         0.0,
         1.5,
         0.05
      )
   );
   private final SliderSetting rotationSpeed = this.add(
      new SliderSetting(
         "RotationSpeed",
         45.0,
         -180.0,
         180.0,
         1.0
      )
   );
   private final BooleanSetting pulse = this.add(new BooleanSetting("Pulse", true));
   private final BooleanSetting throughWalls = this.add(new BooleanSetting("ThroughWalls", true));
   private final Entity[] targets = new Entity[3];

   public TargetESP() {
      super("TargetESP", "Capture marker on CrystalAura, Follower and MaceGodPlus targets.", Module.Category.Render);
      this.setChinese("目标锁定渲染");
      INSTANCE = this;
   }

   @Override
   public void onRender3D(PoseStack poseStack) {
      if (!nullCheck()) {
         this.targets[0] = this.crystalAura.getValue() && CrystalBot.INSTANCE != null && CrystalBot.INSTANCE.isOn() ? CrystalBot.INSTANCE.target : null;
         this.targets[1] = this.follower.getValue() && Follower.INSTANCE != null ? Follower.INSTANCE.getRenderTarget() : null;
         this.targets[2] = this.maceGodPlus.getValue() && MaceGodPlus.INSTANCE != null ? MaceGodPlus.INSTANCE.getRenderTarget() : null;
         BufferBuilder bufferBuilder = null;
         Camera camera = mc.gameRenderer.getMainCamera();
         float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
         double now = (System.nanoTime() - START_TIME_NANOS) / 1e+09;
         Color color2 = this.color.getValue();
         int rainbowValue = this.rainbow.getValue()
            ? Color.HSBtoRGB(
               (float)(now / 6.0 % 1.0),
               0.55F,
               1.0F
            )
            : color2.getRGB();
         int packedColor = color2.getAlpha() << 24 | rainbowValue & 16777215;
         if (color2.getAlpha() != 0) {
            float sizeValue = this.size.getValueFloat()
               * 0.5F
               * (
                  this.pulse.getValue()
                     ? (float)(
                        1.0
                           + 0.05 * Math.sin(now * 2.0)
                     )
                     : 1.0F
               );

            for (int index = 0; index < this.targets.length; index++) {
               Entity entity = this.targets[index];
               if (entity != null
                  && entity != mc.player
                  && entity.level() == mc.level
                  && !entity.isRemoved()
                  && entity.isAlive()
                  && !(entity instanceof LivingEntity target2 && target2.isDeadOrDying())) {
                  boolean duplicateTarget = false;

                  for (int index2 = 0; index2 < index; index2++) {
                     if (this.targets[index2] == entity) {
                        duplicateTarget = true;
                        break;
                     }
                  }

                  if (!duplicateTarget) {
                     if (bufferBuilder == null) {
                        bufferBuilder = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                     }

                     PoseStack poseStack2 = Render3DUtil.matrixFrom(
                        Mth.lerp(partialTick, entity.xo, entity.getX()),
                        Mth.lerp(partialTick, entity.yo, entity.getY()) + entity.getBbHeight() * this.height.getValue(),
                        Mth.lerp(partialTick, entity.zo, entity.getZ())
                     );
                     poseStack2.mulPose(Axis.YP.rotationDegrees(-camera.yRot()));
                     poseStack2.mulPose(Axis.XP.rotationDegrees(camera.xRot()));
                     poseStack2.mulPose(Axis.ZP.rotationDegrees((float)(now * this.rotationSpeed.getValue() % 360.0)));
                     Matrix4f matrix4f = poseStack2.last().pose();
                     bufferBuilder.addVertex(matrix4f, -sizeValue, sizeValue, 0.0F).setUv(0.0F, 0.0F).setColor(packedColor);
                     bufferBuilder.addVertex(matrix4f, -sizeValue, -sizeValue, 0.0F)
                        .setUv(0.0F, 1.0F)
                        .setColor(packedColor);
                     bufferBuilder.addVertex(matrix4f, sizeValue, -sizeValue, 0.0F)
                        .setUv(1.0F, 1.0F)
                        .setColor(packedColor);
                     bufferBuilder.addVertex(matrix4f, sizeValue, sizeValue, 0.0F)
                        .setUv(1.0F, 0.0F)
                        .setColor(packedColor);
                  }
               }
            }

            if (bufferBuilder != null) {
               WorldDrawing.drawTexture(bufferBuilder.buildOrThrow(), CAPTURE_TEXTURE, !this.throughWalls.getValue(), true);
            }

            Arrays.fill(this.targets, null);
         }
      }
   }

   @Override
   public void onDisable() {
      Arrays.fill(this.targets, null);
   }

   @Override
   public void onLogout() {
      Arrays.fill(this.targets, null);
   }

   @Override
   public String flowerConfigClassId() {
      return "TargetESP";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.crystalAura == setting) {
         return "crystalAura";
      } else if (this.follower == setting) {
         return "follower";
      } else if (this.maceGodPlus == setting) {
         return "maceGodPlus";
      } else if (this.color == setting) {
         return "color";
      } else if (this.rainbow == setting) {
         return "rainbow";
      } else if (this.size == setting) {
         return "size";
      } else if (this.height == setting) {
         return "height";
      } else if (this.rotationSpeed == setting) {
         return "rotationSpeed";
      } else if (this.pulse == setting) {
         return "pulse";
      } else {
         return this.throughWalls == setting ? "throughWalls" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

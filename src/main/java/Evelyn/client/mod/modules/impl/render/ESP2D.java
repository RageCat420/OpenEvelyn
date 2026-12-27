package Evelyn.client.mod.modules.impl.render;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.chat.EnemyLabels;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.awt.Color;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public class ESP2D extends PortModule {
   private static final EquipmentSlot[] ARMOR = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   private static final int SHADE = -2013265920;
   private static final int FRIEND = -16718337;
   public static ESP2D INSTANCE;
   public final EnumSetting<ESP2D.BoxMode> boxMode = this.add(new EnumSetting<>("BoxMode", ESP2D.BoxMode.Corners));
   public final EnumSetting<ESP2D.ColorMode> colorMode = this.add(new EnumSetting<>("ColorMode", ESP2D.ColorMode.Custom));
   public final ColorSetting boxColor = this.add(
      new ColorSetting("BoxColor", new Color(255, 255, 255, 255), () -> this.colorMode.getValue() == ESP2D.ColorMode.Custom)
   );
   public final SliderSetting widthScale = this.add(new SliderSetting("WidthScale", 1.6, 0.8, 2.0, 0.05));
   public final BooleanSetting healthBar = this.add(new BooleanSetting("HealthBar", true));
   public final EnumSetting<ESP2D.BarMode> barMode = this.add(new EnumSetting<>("BarMode", ESP2D.BarMode.Line, () -> this.healthBar.getValue()));
   public final BooleanSetting healthNumber = this.add(new BooleanSetting("HealthNumber", true, () -> this.healthBar.getValue()));
   public final EnumSetting<ESP2D.HealthText> healthText = this.add(
      new EnumSetting<>("HealthText", ESP2D.HealthText.Health, () -> this.healthBar.getValue() && this.healthNumber.getValue())
   );
   public final BooleanSetting names = this.add(new BooleanSetting("Names", false));
   public final BooleanSetting nameBackground = this.add(new BooleanSetting("NameBackground", true, () -> this.names.getValue()));
   public final BooleanSetting armor = this.add(new BooleanSetting("Armor", true));
   public final BooleanSetting durability = this.add(new BooleanSetting("Durability", true, () -> this.armor.getValue()));
   public final BooleanSetting heldItems = this.add(new BooleanSetting("HeldItems", false));
   public final BooleanSetting players = this.add(new BooleanSetting("Players", true));
   public final BooleanSetting self = this.add(new BooleanSetting("Self", false));
   public final BooleanSetting monsters = this.add(new BooleanSetting("Monsters", false));
   public final BooleanSetting animals = this.add(new BooleanSetting("Animals", false));
   public final BooleanSetting items = this.add(new BooleanSetting("Items", false));
   private final Vector4f projected = new Vector4f();
   private final float[] rect = new float[4];

   public ESP2D() {
      super("ESP2D", "2D透视");
      INSTANCE = this;
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor graphics, float tickDelta) {
      if (!Module.nullCheck() && graphics != null) {
         boolean monsters2 = !this.monsters.getValue() && !this.animals.getValue() && !this.items.getValue();
         if (!monsters2 || this.players.getValue() || this.self.getValue()) {
            CameraRenderState cameraRenderState2 = mc.gameRenderer.getGameRenderState().levelRenderState.cameraRenderState;
            Matrix4f matrix4f = projection(cameraRenderState2);
            float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            float guiScaledWidth = mc.getWindow().getGuiScaledWidth();
            float guiScaledHeight = mc.getWindow().getGuiScaledHeight();
            int colorModeValue = this.colorMode.getValue() == ESP2D.ColorMode.Rainbow
               ? Color.HSBtoRGB((float)(System.currentTimeMillis() % 4000L) / 4000.0F, 0.8F, 1.0F)
               : this.boxColor.getValue().getRGB();

            for (Entity entity : monsters2 ? mc.level.players() : mc.level.entitiesForRendering()) {
               if (this.wanted(entity) && this.project(matrix4f, entity.getPosition(partialTick).subtract(cameraRenderState2.pos), entity.getBbWidth(), entity.getBbHeight(), guiScaledWidth, guiScaledHeight)) {
                  float rect2 = this.rect[0];
                  float rect3 = this.rect[1];
                  float rect4 = this.rect[2];
                  float rect5 = this.rect[3];
                  if (!(rect5 - rect3 < 6.0F) && !(rect4 < -64.0F) && !(rect2 > guiScaledWidth + 64.0F) && !(rect5 < -64.0F) && !(rect3 > guiScaledHeight + 64.0F)) {
                     this.drawBox(graphics, rect2, rect3, rect4, rect5, color(entity, colorModeValue));
                     if (entity instanceof LivingEntity target) {
                        if (this.healthBar.getValue()) {
                           this.drawHealth(graphics, target, rect2, rect3, rect5);
                        }

                        if (this.names.getValue()) {
                           this.drawName(graphics, target.getName().getString(), color(entity, -1), rect2, rect3, rect4);
                        }

                        if (this.armor.getValue() && target instanceof Player) {
                           this.drawArmor(graphics, target, rect4, rect3, rect5);
                        }

                        if (this.heldItems.getValue()) {
                           drawHeld(graphics, target, rect2, rect5, rect4);
                        }
                     } else if (entity instanceof ItemEntity itemEntity && this.names.getValue()) {
                        this.drawName(graphics, itemEntity.getItem().getHoverName().getString() + " x" + itemEntity.getItem().getCount(), -1, rect2, rect3, rect4);
                     }
                  }
               }
            }
         }
      }
   }

   private static Matrix4f projection(CameraRenderState cameraRenderState) {
      Matrix4f matrix4f = new Matrix4f(cameraRenderState.projectionMatrix);
      if ((Boolean)mc.options.bobView().get() && cameraRenderState.entityRenderState.isPlayer) {
         float walkPhase = cameraRenderState.entityRenderState.backwardsInterpolatedWalkDistance * (float) Math.PI;
         float bobAmount = cameraRenderState.entityRenderState.bob;
         PoseStack poseStack = new PoseStack();
         poseStack.translate(Mth.sin(walkPhase) * bobAmount * 0.5F, -Math.abs(Mth.cos(walkPhase) * bobAmount), 0.0F);
         poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(walkPhase) * bobAmount * 3.0F));
         poseStack.mulPose(Axis.XP.rotationDegrees(Math.abs(Mth.cos(walkPhase - 0.2F) * bobAmount) * 5.0F));
         matrix4f.mul(poseStack.last().pose());
      }

      return matrix4f.mul(cameraRenderState.viewRotationMatrix);
   }

   private boolean wanted(Entity entity) {
      if (entity == null || !entity.isAlive()) {
         return false;
      }

      if (entity == mc.player) {
         return this.self.getValue() && !mc.options.getCameraType().isFirstPerson();
      }

      if (entity instanceof Player) {
         return this.players.getValue();
      }

      if (entity instanceof ItemEntity) {
         return this.items.getValue();
      }

      if (!(entity instanceof LivingEntity)) {
         return false;
      }

      MobCategory mobCategory = entity.getType().getCategory();
      return mobCategory == MobCategory.MONSTER ? this.monsters.getValue() : mobCategory != MobCategory.MISC && this.animals.getValue();
   }

   private static int color(Entity entity, int defaultColor) {
      if (entity instanceof Player targetPlayer && targetPlayer != mc.player) {
         if (FlowerClient.FRIEND != null && FlowerClient.FRIEND.isFriend(targetPlayer)) {
            return -16718337;
         }

         if (EnemyLabels.isEnemy(targetPlayer.getGameProfile().name())) {
            return 0xFF000000 | EnemyLabels.rgb();
         }
      }

      return defaultColor;
   }

   private boolean point(Matrix4f matrix4f, double worldX, double worldY, double worldZ, float viewportWidth, float viewportHeight) {
      matrix4f.transform(this.projected.set((float)worldX, (float)worldY, (float)worldZ, 1.0F));
      if (this.projected.w <= 0.05F) {
         return false;
      }

      float screenX = (this.projected.x / this.projected.w + 1.0F) * 0.5F * viewportWidth;
      float screenY = (1.0F - this.projected.y / this.projected.w) * 0.5F * viewportHeight;
      this.rect[0] = Math.min(this.rect[0], screenX);
      this.rect[1] = Math.min(this.rect[1], screenY);
      this.rect[2] = Math.max(this.rect[2], screenX);
      this.rect[3] = Math.max(this.rect[3], screenY);
      return true;
   }

   private boolean project(Matrix4f matrix4f, Vec3 vec, float entityWidth, float entityHeight, float viewportWidth, float viewportHeight) {
      if (vec.lengthSqr() < 0.05) {
         return false;
      }

      double distance = Math.sqrt(vec.x * vec.x + vec.z * vec.z);
      double widthScaleValue = entityWidth * 0.5 * this.widthScale.getValue();
      double sideOffsetX = distance > 0.001 ? -vec.z / distance * widthScaleValue : widthScaleValue;
      double sideOffsetZ = distance > 0.001 ? vec.x / distance * widthScaleValue : 0.0;
      this.rect[0] = this.rect[1] = Float.MAX_VALUE;
      this.rect[2] = this.rect[3] = -Float.MAX_VALUE;
      double topY = vec.y + entityHeight;
      return this.point(matrix4f, vec.x - sideOffsetX, vec.y, vec.z - sideOffsetZ, viewportWidth, viewportHeight)
         && this.point(matrix4f, vec.x + sideOffsetX, vec.y, vec.z + sideOffsetZ, viewportWidth, viewportHeight)
         && this.point(matrix4f, vec.x - sideOffsetX, topY, vec.z - sideOffsetZ, viewportWidth, viewportHeight)
         && this.point(matrix4f, vec.x + sideOffsetX, topY, vec.z + sideOffsetZ, viewportWidth, viewportHeight);
   }

   private static void fill(GuiGraphicsExtractor graphics, float left, float top, float right, float bottom, int color) {
      Render2DUtil.rectFilled(graphics.pose(), left, top, right, bottom, color);
   }

   private void drawBox(GuiGraphicsExtractor graphics, float left, float top, float right, float bottom, int color) {
      boolean boxMode2 = this.boxMode.getValue() == ESP2D.BoxMode.Box;
      float cornerWidth = boxMode2 ? (right - left) / 2.0F : Math.max(3.0F, (right - left) / 4.0F);
      float cornerHeight = boxMode2 ? (bottom - top) / 2.0F : Math.max(3.0F, (bottom - top) / 4.0F);
      if (bottom - top > 40.0F) {
         corners(graphics, left - 0.5F, top - 0.5F, right + 0.5F, bottom + 0.5F, cornerWidth + 0.5F, cornerHeight + 0.5F, 2.0F, -2013265920);
      }

      corners(graphics, left, top, right, bottom, cornerWidth, cornerHeight, 1.0F, color);
   }

   private static void corners(GuiGraphicsExtractor graphics, float left, float top, float right, float bottom, float cornerWidth, float cornerHeight, float thickness, int color) {
      fill(graphics, left, top, left + cornerWidth, top + thickness, color);
      fill(graphics, right - cornerWidth, top, right, top + thickness, color);
      fill(graphics, left, bottom - thickness, left + cornerWidth, bottom, color);
      fill(graphics, right - cornerWidth, bottom - thickness, right, bottom, color);
      fill(graphics, left, top + thickness, left + thickness, top + cornerHeight, color);
      fill(graphics, left, bottom - cornerHeight, left + thickness, bottom - thickness, color);
      fill(graphics, right - thickness, top + thickness, right, top + cornerHeight, color);
      fill(graphics, right - thickness, bottom - cornerHeight, right, bottom - thickness, color);
   }

   private static int heat(float fraction) {
      return Color.HSBtoRGB(Mth.clamp(fraction, 0.0F, 1.0F) * 0.33F, 0.9F, 1.0F);
   }

   private void drawHealth(GuiGraphicsExtractor graphics, LivingEntity target, float left, float top, float bottom) {
      float boxHeight = bottom - top;
      float healthFraction = Mth.clamp(target.getHealth() / Math.max(1.0F, target.getMaxHealth()), 0.0F, 1.0F);
      int heat2 = heat(healthFraction);
      float barRight = left - 2.0F;
      float barLeft = barRight - (boxHeight < 50.0F ? 1.0F : 1.5F);
      fill(graphics, barLeft - 0.5F, top - 0.5F, barRight + 0.5F, bottom + 0.5F, -2013265920);
      if (this.barMode.getValue() == ESP2D.BarMode.Line) {
         fill(graphics, barLeft, bottom - boxHeight * healthFraction, barRight, bottom, heat2);
      } else {
         float segmentHeight = boxHeight / 10.0F;

         for (int index = 0; index < 10 && healthFraction * 10.0F > index + 0.001F; index++) {
            fill(graphics, barLeft, bottom - segmentHeight * (index + 1) + 0.5F, barRight, bottom - segmentHeight * index, heat2);
         }
      }

      if (this.healthNumber.getValue() && boxHeight > 25.0F) {
         String text2 = this.healthText.getValue() == ESP2D.HealthText.Health
            ? String.format(Locale.ROOT, "%.1f", target.getHealth() + target.getAbsorptionAmount())
            : Math.round(healthFraction * 100.0F) + "%";
         graphics.text(mc.font, text2, (int)(barLeft - 2.0F - mc.font.width(text2)), (int)(bottom - boxHeight * healthFraction - 4.0F), -1, true);
      }
   }

   private void drawName(GuiGraphicsExtractor graphics, String text2, int color, float left, float top, float right) {
      int textWidth = mc.font.width(text2);
      int textX = Math.round((left + right) / 2.0F - textWidth / 2.0F);
      int textY = Math.round(top - 11.0F);
      if (this.nameBackground.getValue()) {
         fill(graphics, textX - 2, textY - 2, textX + textWidth + 2, textY + 9, -2013265920);
      }

      graphics.text(mc.font, text2, textX, textY, color, true);
   }

   private void drawArmor(GuiGraphicsExtractor graphics, LivingEntity target, float right, float top, float bottom) {
      float boxHeight = bottom - top;
      float slotScale = Mth.clamp(boxHeight / 90.0F, 0.35F, 0.75F);
      float slotY = top;

      for (EquipmentSlot equipmentSlot : ARMOR) {
         ItemStack stack = target.getItemBySlot(equipmentSlot);
         if (!stack.isEmpty()) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(right + 2.0F, slotY);
            graphics.pose().scale(slotScale, slotScale);
            graphics.item(stack, 0, 0);
            graphics.pose().popMatrix();
            if (this.durability.getValue() && stack.isDamageableItem() && boxHeight > 40.0F) {
               float maxDamage = (float)(stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage();
               graphics.text(mc.font, Math.round(maxDamage * 100.0F) + "%", (int)(right + 4.0F + 16.0F * slotScale), (int)(slotY + 4.0F * slotScale), heat(maxDamage), true);
            }

            slotY += 16.0F * slotScale + 1.0F;
         }
      }
   }

   private static void drawHeld(GuiGraphicsExtractor graphics, LivingEntity target, float left, float bottom, float right) {
      int textY = Math.round(bottom + 2.0F);

      for (ItemStack stack : new ItemStack[]{target.getMainHandItem(), target.getOffhandItem()}) {
         if (!stack.isEmpty()) {
            String text2 = stack.getHoverName().getString();
            graphics.text(mc.font, text2, Math.round((left + right) / 2.0F - mc.font.width(text2) / 2.0F), textY, -1, true);
            textY += 9;
         }
      }
   }

   public enum BarMode {
      Line,
      Segments;
   }

   public enum BoxMode {
      Corners,
      Box;
   }

   public enum ColorMode {
      Custom,
      Rainbow;
   }

   public enum HealthText {
      Health,
      Percent;
   }
}

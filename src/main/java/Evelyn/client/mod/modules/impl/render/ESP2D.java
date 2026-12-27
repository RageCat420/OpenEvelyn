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
   public void onRender2D(GuiGraphicsExtractor graphics, float var2) {
      if (!Module.nullCheck() && graphics != null) {
         boolean monsters2 = !this.monsters.getValue() && !this.animals.getValue() && !this.items.getValue();
         if (!monsters2 || this.players.getValue() || this.self.getValue()) {
            CameraRenderState cameraRenderState2 = mc.gameRenderer.getGameRenderState().levelRenderState.cameraRenderState;
            Matrix4f matrix4f = projection(cameraRenderState2);
            float var6 = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            float var7 = mc.getWindow().getGuiScaledWidth();
            float var8 = mc.getWindow().getGuiScaledHeight();
            int colorModeValue = this.colorMode.getValue() == ESP2D.ColorMode.Rainbow
               ? Color.HSBtoRGB((float)(System.currentTimeMillis() % 4000L) / 4000.0F, 0.8F, 1.0F)
               : this.boxColor.getValue().getRGB();

            for (Entity entity : monsters2 ? mc.level.players() : mc.level.entitiesForRendering()) {
               if (this.wanted(entity) && this.project(matrix4f, entity.getPosition(var6).subtract(cameraRenderState2.pos), entity.getBbWidth(), entity.getBbHeight(), var7, var8)) {
                  float var13 = this.rect[0];
                  float var14 = this.rect[1];
                  float var15 = this.rect[2];
                  float var16 = this.rect[3];
                  if (!(var16 - var14 < 6.0F) && !(var15 < -64.0F) && !(var13 > var7 + 64.0F) && !(var16 < -64.0F) && !(var14 > var8 + 64.0F)) {
                     this.drawBox(graphics, var13, var14, var15, var16, color(entity, colorModeValue));
                     if (entity instanceof LivingEntity target) {
                        if (this.healthBar.getValue()) {
                           this.drawHealth(graphics, target, var13, var14, var16);
                        }

                        if (this.names.getValue()) {
                           this.drawName(graphics, target.getName().getString(), color(entity, -1), var13, var14, var15);
                        }

                        if (this.armor.getValue() && target instanceof Player) {
                           this.drawArmor(graphics, target, var15, var14, var16);
                        }

                        if (this.heldItems.getValue()) {
                           drawHeld(graphics, target, var13, var16, var15);
                        }
                     } else if (entity instanceof ItemEntity itemEntity && this.names.getValue()) {
                        this.drawName(graphics, itemEntity.getItem().getHoverName().getString() + " x" + itemEntity.getItem().getCount(), -1, var13, var14, var15);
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
         float var2 = cameraRenderState.entityRenderState.backwardsInterpolatedWalkDistance * (float) Math.PI;
         float var3 = cameraRenderState.entityRenderState.bob;
         PoseStack poseStack = new PoseStack();
         poseStack.translate(Mth.sin(var2) * var3 * 0.5F, -Math.abs(Mth.cos(var2) * var3), 0.0F);
         poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(var2) * var3 * 3.0F));
         poseStack.mulPose(Axis.XP.rotationDegrees(Math.abs(Mth.cos(var2 - 0.2F) * var3) * 5.0F));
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

   private static int color(Entity entity, int var1) {
      if (entity instanceof Player targetPlayer && targetPlayer != mc.player) {
         if (FlowerClient.FRIEND != null && FlowerClient.FRIEND.isFriend(targetPlayer)) {
            return -16718337;
         }

         if (EnemyLabels.isEnemy(targetPlayer.getGameProfile().name())) {
            return 0xFF000000 | EnemyLabels.rgb();
         }
      }

      return var1;
   }

   private boolean point(Matrix4f matrix4f, double var2, double var4, double var6, float var8, float var9) {
      matrix4f.transform(this.projected.set((float)var2, (float)var4, (float)var6, 1.0F));
      if (this.projected.w <= 0.05F) {
         return false;
      }

      float var10 = (this.projected.x / this.projected.w + 1.0F) * 0.5F * var8;
      float var11 = (1.0F - this.projected.y / this.projected.w) * 0.5F * var9;
      this.rect[0] = Math.min(this.rect[0], var10);
      this.rect[1] = Math.min(this.rect[1], var11);
      this.rect[2] = Math.max(this.rect[2], var10);
      this.rect[3] = Math.max(this.rect[3], var11);
      return true;
   }

   private boolean project(Matrix4f matrix4f, Vec3 vec, float var3, float var4, float var5, float var6) {
      if (vec.lengthSqr() < 0.05) {
         return false;
      }

      double var7 = Math.sqrt(vec.x * vec.x + vec.z * vec.z);
      double widthScaleValue = var3 * 0.5 * this.widthScale.getValue();
      double var11 = var7 > 0.001 ? -vec.z / var7 * widthScaleValue : widthScaleValue;
      double var13 = var7 > 0.001 ? vec.x / var7 * widthScaleValue : 0.0;
      this.rect[0] = this.rect[1] = Float.MAX_VALUE;
      this.rect[2] = this.rect[3] = -Float.MAX_VALUE;
      double var15 = vec.y + var4;
      return this.point(matrix4f, vec.x - var11, vec.y, vec.z - var13, var5, var6)
         && this.point(matrix4f, vec.x + var11, vec.y, vec.z + var13, var5, var6)
         && this.point(matrix4f, vec.x - var11, var15, vec.z - var13, var5, var6)
         && this.point(matrix4f, vec.x + var11, var15, vec.z + var13, var5, var6);
   }

   private static void fill(GuiGraphicsExtractor graphics, float var1, float var2, float var3, float var4, int var5) {
      Render2DUtil.rectFilled(graphics.pose(), var1, var2, var3, var4, var5);
   }

   private void drawBox(GuiGraphicsExtractor graphics, float var2, float var3, float var4, float var5, int var6) {
      boolean boxMode2 = this.boxMode.getValue() == ESP2D.BoxMode.Box;
      float var8 = boxMode2 ? (var4 - var2) / 2.0F : Math.max(3.0F, (var4 - var2) / 4.0F);
      float var9 = boxMode2 ? (var5 - var3) / 2.0F : Math.max(3.0F, (var5 - var3) / 4.0F);
      if (var5 - var3 > 40.0F) {
         corners(graphics, var2 - 0.5F, var3 - 0.5F, var4 + 0.5F, var5 + 0.5F, var8 + 0.5F, var9 + 0.5F, 2.0F, -2013265920);
      }

      corners(graphics, var2, var3, var4, var5, var8, var9, 1.0F, var6);
   }

   private static void corners(GuiGraphicsExtractor graphics, float var1, float var2, float var3, float var4, float var5, float var6, float var7, int var8) {
      fill(graphics, var1, var2, var1 + var5, var2 + var7, var8);
      fill(graphics, var3 - var5, var2, var3, var2 + var7, var8);
      fill(graphics, var1, var4 - var7, var1 + var5, var4, var8);
      fill(graphics, var3 - var5, var4 - var7, var3, var4, var8);
      fill(graphics, var1, var2 + var7, var1 + var7, var2 + var6, var8);
      fill(graphics, var1, var4 - var6, var1 + var7, var4 - var7, var8);
      fill(graphics, var3 - var7, var2 + var7, var3, var2 + var6, var8);
      fill(graphics, var3 - var7, var4 - var6, var3, var4 - var7, var8);
   }

   private static int heat(float var0) {
      return Color.HSBtoRGB(Mth.clamp(var0, 0.0F, 1.0F) * 0.33F, 0.9F, 1.0F);
   }

   private void drawHealth(GuiGraphicsExtractor graphics, LivingEntity target, float var3, float var4, float var5) {
      float var6 = var5 - var4;
      float var7 = Mth.clamp(target.getHealth() / Math.max(1.0F, target.getMaxHealth()), 0.0F, 1.0F);
      int var8 = heat(var7);
      float var9 = var3 - 2.0F;
      float var10 = var9 - (var6 < 50.0F ? 1.0F : 1.5F);
      fill(graphics, var10 - 0.5F, var4 - 0.5F, var9 + 0.5F, var5 + 0.5F, -2013265920);
      if (this.barMode.getValue() == ESP2D.BarMode.Line) {
         fill(graphics, var10, var5 - var6 * var7, var9, var5, var8);
      } else {
         float var11 = var6 / 10.0F;

         for (int index = 0; index < 10 && var7 * 10.0F > index + 0.001F; index++) {
            fill(graphics, var10, var5 - var11 * (index + 1) + 0.5F, var9, var5 - var11 * index, var8);
         }
      }

      if (this.healthNumber.getValue() && var6 > 25.0F) {
         String text2 = this.healthText.getValue() == ESP2D.HealthText.Health
            ? String.format(Locale.ROOT, "%.1f", target.getHealth() + target.getAbsorptionAmount())
            : Math.round(var7 * 100.0F) + "%";
         graphics.text(mc.font, text2, (int)(var10 - 2.0F - mc.font.width(text2)), (int)(var5 - var6 * var7 - 4.0F), -1, true);
      }
   }

   private void drawName(GuiGraphicsExtractor graphics, String text2, int var3, float var4, float var5, float var6) {
      int var7 = mc.font.width(text2);
      int var8 = Math.round((var4 + var6) / 2.0F - var7 / 2.0F);
      int var9 = Math.round(var5 - 11.0F);
      if (this.nameBackground.getValue()) {
         fill(graphics, var8 - 2, var9 - 2, var8 + var7 + 2, var9 + 9, -2013265920);
      }

      graphics.text(mc.font, text2, var8, var9, var3, true);
   }

   private void drawArmor(GuiGraphicsExtractor graphics, LivingEntity target, float var3, float var4, float var5) {
      float var6 = var5 - var4;
      float var7 = Mth.clamp(var6 / 90.0F, 0.35F, 0.75F);
      float var8 = var4;

      for (EquipmentSlot equipmentSlot : ARMOR) {
         ItemStack stack = target.getItemBySlot(equipmentSlot);
         if (!stack.isEmpty()) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(var3 + 2.0F, var8);
            graphics.pose().scale(var7, var7);
            graphics.item(stack, 0, 0);
            graphics.pose().popMatrix();
            if (this.durability.getValue() && stack.isDamageableItem() && var6 > 40.0F) {
               float var14 = (float)(stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage();
               graphics.text(mc.font, Math.round(var14 * 100.0F) + "%", (int)(var3 + 4.0F + 16.0F * var7), (int)(var8 + 4.0F * var7), heat(var14), true);
            }

            var8 += 16.0F * var7 + 1.0F;
         }
      }
   }

   private static void drawHeld(GuiGraphicsExtractor graphics, LivingEntity target, float var2, float var3, float var4) {
      int var5 = Math.round(var3 + 2.0F);

      for (ItemStack stack : new ItemStack[]{target.getMainHandItem(), target.getOffhandItem()}) {
         if (!stack.isEmpty()) {
            String text2 = stack.getHoverName().getString();
            graphics.text(mc.font, text2, Math.round((var2 + var4) / 2.0F - mc.font.width(text2) / 2.0F), var5, -1, true);
            var5 += 9;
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

package Evelyn.client.mod.modules.impl.render;

import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

public final class BlockHit extends Module {
   public static BlockHit INSTANCE;
   private final EnumSetting<BlockHit.Trigger> trigger = this.add(new EnumSetting<>("Trigger", BlockHit.Trigger.Swing));
   private final SliderSetting strength = this.add(
      new SliderSetting(
         "Strength",
         1.0,
         0.2,
         1.5,
         0.05
      )
   );
   private final SliderSetting curve = this.add(
      new SliderSetting(
         "SwingCurve",
         0.65,
         0.35,
         1.5,
         0.05
      )
   );

   public BlockHit() {
      super("BlockHit", "持剑时的横剑防砍动画，仅改变第一人称显示。", Module.Category.Render);
      this.setChinese("防砍动画");
      INSTANCE = this;
   }

   public boolean applies(AbstractClientPlayer player, InteractionHand hand, ItemStack stack) {
      return this.isOn()
         && player == mc.player
         && hand == InteractionHand.MAIN_HAND
         && stack.is(ItemTags.SWORDS)
         && (!player.isUsingItem() || player.getUsedItemHand() != hand);
   }

   public boolean transform(PoseStack pose, HumanoidArm arm, float swing) {
      boolean held = this.trigger.is(BlockHit.Trigger.Always) || this.trigger.is(BlockHit.Trigger.Use) && mc.options.keyUse.isDown() && mc.screen == null;
      if (held || this.trigger.is(BlockHit.Trigger.Swing) && !(swing <= 0.0001F)) {
         float progress = Mth.clamp(swing, 0.0F, 1.0F);
         float arc = (float)Math.sin(Math.pow(progress, this.curve.getValue()) * 3.141592653589793);
         float block = held ? 1.0F : arc;
         float amount = this.strength.getValueFloat();
         int side = arm == HumanoidArm.RIGHT ? 1 : -1;
         pose.translate(
            side * (-0.38F * block - 0.08F * arc * amount),
            0.18F * block - 0.04F * arc,
            0.02F * block
         );
         pose.mulPose(Axis.YP.rotationDegrees(side * 30.0F * block));
         pose.mulPose(Axis.XP.rotationDegrees(-75.0F * block - 15.0F * arc * amount));
         pose.mulPose(Axis.YP.rotationDegrees(side * (60.0F * block - 20.0F * arc * amount)));
         return true;
      } else {
         return false;
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "BlockHit";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.trigger == setting) {
         return "trigger";
      } else if (this.strength == setting) {
         return "strength";
      } else {
         return this.curve == setting ? "curve" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum Trigger {
      Swing,
      Use,
      Always;
   }
}

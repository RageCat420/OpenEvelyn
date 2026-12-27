package Evelyn.client.mod.modules.impl.render.knife;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.HumanoidArm;

public final class KnifeHooks {
   private static volatile KnifeHooks.Source source;

   private KnifeHooks() {
   }

   public static void use(KnifeHooks.Source source2) {
      source = source2;
   }

   public static void extract(Object value, AvatarRenderState avatarRenderState, float var2) {
      KnifeHooks.Source source2 = source;
      ((KnifeHooks.Holder)avatarRenderState).evelyn$stance(source2 != null && value instanceof AbstractClientPlayer player ? source2.stance(player, avatarRenderState, var2) : null);
   }

   public static void pose(HumanoidModel<?> humanoidModel, HumanoidRenderState humanoidRenderState) {
      KnifeStance knifeStance = humanoidRenderState instanceof KnifeHooks.Holder holder ? holder.evelyn$stance() : null;
      if (knifeStance != null) {
         knifeStance.apply(humanoidModel);
      } else {
         KnifeLimb.straighten(humanoidModel.rightArm);
         KnifeLimb.straighten(humanoidModel.leftArm);
         KnifeLimb.straighten(humanoidModel.rightLeg);
         KnifeLimb.straighten(humanoidModel.leftLeg);
      }
   }

   public static void toHand(HumanoidModel<?> humanoidModel, Object value, HumanoidArm humanoidArm, PoseStack poseStack) {
      if (value instanceof KnifeHooks.Holder holder && holder.evelyn$stance() != null) {
         holder.evelyn$stance().toHand(humanoidModel, humanoidArm, poseStack);
      }
   }

   public static boolean item(AvatarRenderState avatarRenderState, HumanoidArm humanoidArm, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int var4) {
      KnifeStance knifeStance = ((KnifeHooks.Holder)avatarRenderState).evelyn$stance();
      KnifeHooks.Source source2 = source;
      if (source2 != null && knifeStance != null && knifeStance.knife != null && knifeStance.knifeArm == humanoidArm) {
         source2.knife(knifeStance, poseStack, submitNodeCollector, var4);
         return true;
      } else {
         return false;
      }
   }

   public interface Holder {
      KnifeStance evelyn$stance();

      void evelyn$stance(KnifeStance knifeStance);
   }

   public interface Source {
      KnifeStance stance(AbstractClientPlayer player, AvatarRenderState avatarRenderState, float var3);

      void knife(KnifeStance knifeStance, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int var4);
   }
}

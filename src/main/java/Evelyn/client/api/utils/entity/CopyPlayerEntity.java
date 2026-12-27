package Evelyn.client.api.utils.entity;

import Evelyn.asm.accessors.ILivingEntity;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.math.PredictUtil;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

public class CopyPlayerEntity extends Player {
   private final boolean onGround;

   public CopyPlayerEntity(Player player) {
      this(player, false, 0.0, 0, 0, false, false, false, false);
   }

   public CopyPlayerEntity(Player player, boolean effect) {
      super(Wrapper.mc.level, new GameProfile(player.getGameProfile().id(), player.getGameProfile().name()));
      this.copyPosition(player);
      this.xo = player.xo;
      this.zo = player.zo;
      this.yo = player.yo;
      this.yBodyRot = player.yBodyRot;
      this.yHeadRot = player.yHeadRot;
      this.attackAnim = player.attackAnim;
      this.swingTime = player.swingTime;
      this.walkAnimation.setSpeed(player.walkAnimation.speed());
      this.walkAnimation.position = player.walkAnimation.position();
      ((ILivingEntity)this).setLeaningPitch(((ILivingEntity)player).getLeaningPitch());
      ((ILivingEntity)this).setLastLeaningPitch(((ILivingEntity)player).getLeaningPitch());
      this.wasTouchingWater = player.isInWater();
      this.setShiftKeyDown(player.isShiftKeyDown());
      this.setPose(player.getPose());
      this.setSharedFlag(7, player.isFallFlying());
      this.onGround = player.onGround();
      this.setOnGround(this.onGround);
      this.setDeltaMovement(player.getDeltaMovement());
      this.getInventory().replaceWith(player.getInventory());
      if (effect) {
         for (MobEffectInstance se : new ArrayList<>(player.getActiveEffects())) {
            this.addEffect(se);
         }
      }

      this.internalSetAbsorptionAmount(player.getAbsorptionAmount());
      this.setHealth(player.getHealth());
      this.setBoundingBox(player.getBoundingBox());
   }

   public CopyPlayerEntity(
      Player player, boolean effect, double maxMotionY, int ticks, int simulation, boolean step, boolean doubleStep, boolean jump, boolean inBlockPause
   ) {
      this(player, effect);
      if (ticks > 0) {
         this.setPos(PredictUtil.getPos(player, maxMotionY, ticks, simulation, step, doubleStep, jump, inBlockPause));
      }
   }

   public boolean onGround() {
      return this.onGround;
   }

   public boolean isSpectator() {
      return false;
   }

   public boolean isCreative() {
      return false;
   }

   public GameType gameMode() {
      return GameType.SURVIVAL;
   }
}

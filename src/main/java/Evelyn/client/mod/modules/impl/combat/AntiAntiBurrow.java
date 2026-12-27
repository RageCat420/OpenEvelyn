package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.utils.math.InteractionPauseWindow;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.phys.Vec3;

public class AntiAntiBurrow extends Module {
   public static AntiAntiBurrow INSTANCE;
   public final EnumSetting<AntiAntiBurrow.LagMode> lagMode = this.add(new EnumSetting<>("LagMode", AntiAntiBurrow.LagMode.S08));
   public final SliderSetting ncpRange = this.add(
      new SliderSetting(
         "NCPRange",
         12.06,
         0.001,
         50.0,
         0.001,
         () -> this.lagMode.is(AntiAntiBurrow.LagMode.NCP)
      )
   );
   public final BooleanSetting checkPiston = this.add(new BooleanSetting("CheckPiston", false));
   public final BooleanSetting checkRedstone = this.add(new BooleanSetting("CheckRedstone", false));
   public final BooleanSetting onlyBurrow = this.add(new BooleanSetting("OnlyBurrow", true));
   public final BooleanSetting movePause = this.add(new BooleanSetting("MovePause", true));
   public final BooleanSetting pushPause = this.add(new BooleanSetting("PushPause", true));
   public final BooleanSetting interactPause = this.add(new BooleanSetting("InteractPause", true));
   public final SliderSetting interactQuiet = this.add(
      new SliderSetting(
            "InteractQuiet",
            100.0,
            0.0,
            1000.0,
            10.0,
            this.interactPause::getValue
         )
         .setSuffix("ms")
   );
   public final SliderSetting checkRange = this.add(
      new SliderSetting(
         "CheckRange",
         5.0,
         0.1,
         6.0,
         0.1
      )
   );
   public final BooleanSetting selfPause = this.add(new BooleanSetting("SelfPause", true));
   public final SliderSetting selfQuiet = this.add(
      new SliderSetting(
            "SelfQuiet",
            1500.0,
            0.0,
            5000.0,
            50.0,
            () -> this.selfPause.getValue()
         )
         .setSuffix("ms")
   );
   private boolean pushPreventActive;
   private final InteractionPauseWindow interactionPauseWindow = new InteractionPauseWindow();
   private final Timer timer = new Timer();
   private boolean selfPauseActive = false;

   public AntiAntiBurrow() {
      super("AntiAntiBurrow", "Prevents enemy piston pushes by spoofing movement packets.", Module.Category.Combat);
      this.setChinese("反反埋");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      this.pushPreventActive = false;
      this.selfPauseActive = false;
      this.interactionPauseWindow.reset();
   }

   @Override
   public void onDisable() {
      if (this.interactPause.getValue() && this.interactionPauseWindow.needsRestore()) {
         this.restoreMovement();
      }

      this.onEnable();
   }

   @Override
   public void onLogin() {
      this.onEnable();
   }

   @Override
   public void onLogout() {
      this.onEnable();
   }

   @EventListener(priority = -1000)
   public void onPacketSend(PacketEvent.Send event) {
      if (this.isOn() && this.interactPause.getValue() && !event.isCancelled() && !nullCheck()) {
         if (event.getPacket() instanceof ServerboundUseItemOnPacket || event.getPacket() instanceof ServerboundUseItemPacket) {
            this.pushPreventActive = false;
            if (this.interactionPauseWindow.onInteraction()) {
               this.restoreMovement();
            }
         }
      }
   }

   private void restoreMovement() {
      if (mc.player != null && mc.getConnection() != null) {
         mc.getConnection().send(new Pos(mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.onGround(), MovementPackets.horizontalCollision()));
         this.interactionPauseWindow.markRestored();
      }
   }

   private boolean isInteractionPaused() {
      return this.interactPause.getValue() && this.interactionPauseWindow.isPaused(this.interactQuiet.getValue());
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost()) {
         if (nullCheck()) {
            this.pushPreventActive = false;
            this.interactionPauseWindow.reset();
         } else if (this.isInteractionPaused()) {
            this.pushPreventActive = false;
         } else if (this.pushPause.getValue() && this.isPushModuleActive()) {
            this.pushPreventActive = false;
         } else if (this.shouldSelfPause()) {
            this.pushPreventActive = false;
         } else if (this.movePause.getValue() && this.isPlayerMoving()) {
            this.pushPreventActive = false;
         } else if (this.onlyBurrow.getValue() && !EntityUtil.isInsideBlock()) {
            this.pushPreventActive = false;
         } else {
            boolean piston = this.checkPiston.getValue();
            boolean redstone = this.checkRedstone.getValue();
            if (piston && redstone) {
               this.pushPreventActive = this.hasNearbyPiston() || this.hasNearbyRedstone();
            } else if (piston) {
               this.pushPreventActive = this.hasNearbyPiston();
            } else if (redstone) {
               this.pushPreventActive = this.hasNearbyRedstone();
            } else {
               this.pushPreventActive = true;
            }

            if (this.pushPreventActive) {
               this.sendSpoofedPosition();
            }
         }
      }
   }

   private void sendSpoofedPosition() {
      if (mc.player != null && mc.getConnection() != null) {
         if (this.isInteractionPaused()) {
            this.pushPreventActive = false;
         } else {
            double spoofX = mc.player.getX();
            double spoofY = mc.player.getY();
            double spoofZ = mc.player.getZ();
            if (this.lagMode.is(AntiAntiBurrow.LagMode.S08)) {
               spoofX += 1337.0;
               spoofZ += 1337.0;
            } else {
               spoofY -= this.ncpRange.getValue();
            }

            mc.getConnection().send(new Pos(spoofX, spoofY, spoofZ, mc.player.onGround(), MovementPackets.horizontalCollision()));
            this.interactionPauseWindow.markSpoofed();
         }
      }
   }

   private boolean isPushModuleActive() {
      return HoleKick.INSTANCE != null && HoleKick.INSTANCE.isActive() ? true : AutoPush.INSTANCE != null && AutoPush.INSTANCE.isActive();
   }

   private boolean shouldSelfPause() {
      if (!this.selfPause.getValue()) {
         return false;
      }

      boolean now = HoleKick.INSTANCE != null && HoleKick.INSTANCE.isActive()
         || AutoPush.INSTANCE != null && AutoPush.INSTANCE.isActive()
         || Burrow.INSTANCE != null && Burrow.INSTANCE.isOn()
         || Surround.INSTANCE != null && Surround.INSTANCE.isOn();
      if (now) {
         this.timer.reset();
         this.selfPauseActive = true;
         return true;
      }

      if (this.selfPauseActive) {
         if (!this.timer.passedMs(this.selfQuiet.getValueInt())) {
            return true;
         }

         this.selfPauseActive = false;
      }

      return false;
   }

   private boolean isPlayerMoving() {
      if (mc.player == null) {
         return false;
      }

      boolean keyMoving = mc.options != null
         && (mc.options.keyUp.isDown() || mc.options.keyDown.isDown() || mc.options.keyLeft.isDown() || mc.options.keyRight.isDown());
      return keyMoving || MovementUtil.isMoving();
   }

   private boolean hasNearbyPiston() {
      return this.hasNearbyBlock(block -> block instanceof PistonBaseBlock || block instanceof MovingPistonBlock);
   }

   private boolean hasNearbyRedstone() {
      return this.hasNearbyBlock(block -> block == Blocks.REDSTONE_BLOCK || block == Blocks.REDSTONE_TORCH || block == Blocks.REDSTONE_WALL_TORCH);
   }

   private boolean hasNearbyBlock(Predicate<Block> condition) {
      if (mc.level != null && mc.player != null) {
         Vec3 eye = mc.player.getEyePosition();
         double range = this.checkRange.getValue();
         double rangeSq = range * range;
         int limit = (int)Math.ceil(range);
         BlockPos playerPos = mc.player.blockPosition();

         for (int x = -limit; x <= limit; x++) {
            for (int y = -limit; y <= limit; y++) {
               for (int z = -limit; z <= limit; z++) {
                  BlockPos targetPos = playerPos.offset(x, y, z);
                  if (targetPos.getCenter().distanceToSqr(eye) <= rangeSq && condition.test(mc.level.getBlockState(targetPos).getBlock())) {
                     return true;
                  }
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   @Override
   public String getInfo() {
      return this.pushPreventActive ? this.lagMode.getValue().name() : null;
   }

   public boolean isPushPreventActive() {
      return this.isOn() && this.pushPreventActive;
   }

   @Override
   public String flowerConfigClassId() {
      return "AntiAntiBurrow";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.lagMode == setting) {
         return "lagMode";
      } else if (this.ncpRange == setting) {
         return "ncpRange";
      } else if (this.checkPiston == setting) {
         return "checkPiston";
      } else if (this.checkRedstone == setting) {
         return "checkRedstone";
      } else if (this.onlyBurrow == setting) {
         return "onlyBurrow";
      } else if (this.movePause == setting) {
         return "movePause";
      } else if (this.pushPause == setting) {
         return "pushPause";
      } else if (this.interactPause == setting) {
         return "interactPause";
      } else if (this.interactQuiet == setting) {
         return "interactQuiet";
      } else if (this.checkRange == setting) {
         return "checkRange";
      } else if (this.selfPause == setting) {
         return "selfPause";
      } else {
         return this.selfQuiet == setting ? "selfQuiet" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum LagMode {
      S08,
      NCP;
   }
}

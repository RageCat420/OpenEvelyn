package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.asm.accessors.IPlayerMoveC2SPacket;
import Evelyn.client.api.events.impl.KeyboardInputEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.player.InputCompatibility;
import Evelyn.client.api.utils.player.InventoryView;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.exploit.BowBomb;
import Evelyn.client.mod.modules.impl.exploit.MaceSpoof;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class NoFall extends Module {
   private final EnumSetting<NoFall.NoFallMode> mode = this.add(new EnumSetting<>("Mode", NoFall.NoFallMode.Packet));
   private final SliderSetting distance = this.add(
      new SliderSetting(
         "Distance",
         3.0,
         0.0,
         8.0,
         0.1
      )
   );
   private boolean spoofApplied;
   private int fallTicks;

   public NoFall() {
      super("NoFall", "Prevents fall damage.", Module.Category.Player);
      this.setChinese("没有摔落伤害");
   }

   private boolean isMaceSpoofActive() {
      return mc.player == null ? false : MaceSpoof.INSTANCE != null && MaceSpoof.INSTANCE.isOn() && mc.player.getMainHandItem().getItem() == Items.MACE;
   }

   @Override
   public void onDisable() {
      this.spoofApplied = false;
      this.fallTicks = 0;
      super.onDisable();
   }

   @Override
   public String getInfo() {
      return this.mode.getValue().name();
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!nullCheck()) {
         if (!this.isMaceSpoofActive()) {
            if (this.mode.is(NoFall.NoFallMode.Grim) && this.isFallingTooFar()) {
               mc.getConnection()
                  .send(
                     new PosRot(
                        mc.player.getX(),
                        mc.player.getY() + 1e-09,
                        mc.player.getZ(),
                        mc.player.getYRot(),
                        mc.player.getXRot(),
                        false,
                        MovementPackets.horizontalCollision()
                     )
                  );
               mc.player.resetFallDistance();
            }

            if (this.mode.is(NoFall.NoFallMode.Exploit) && !mc.player.onGround()) {
               this.fallTicks = mc.player.fallDistance > (float)this.distance.getValue() ? ++this.fallTicks : 0;
            }
         }
      }
   }

   @EventListener
   public void onKeyboardInput(KeyboardInputEvent event) {
      if (!nullCheck()) {
         if (!this.isMaceSpoofActive()) {
            if (this.mode.is(NoFall.NoFallMode.Exploit) && this.spoofApplied) {
               InputCompatibility.setJumping(mc.player.input, true);
               this.spoofApplied = false;
            }
         }
      }
   }

   @EventListener
   public void onPacketSend(PacketEvent.Send event) {
      if (!nullCheck()) {
         if (!this.isMaceSpoofActive()) {
            for (ItemStack is : InventoryView.armor(mc.player)) {
               if (is.getItem() == Items.ELYTRA) {
                  return;
               }
            }

            if (this.mode.is(NoFall.NoFallMode.Packet)
               && event.getPacket() instanceof ServerboundMovePlayerPacket packet
               && mc.player.fallDistance >= (float)this.distance.getValue()
               && !BowBomb.send) {
               ((IPlayerMoveC2SPacket)packet).setOnGround(true);
            }

            if (this.mode.is(NoFall.NoFallMode.Exploit) && event.getPacket() instanceof ServerboundMovePlayerPacket packet) {
               if (this.spoofApplied && this.fallTicks == 0) {
                  event.setCancelled(true);
                  return;
               }

               if (mc.player.onGround() && this.fallTicks > 0 && !this.spoofApplied) {
                  ((IPlayerMoveC2SPacket)packet).setY(mc.player.getY() + 10.0);
                  this.spoofApplied = true;
               }
            }
         }
      }
   }

   private boolean isFallingTooFar() {
      return mc.player.fallDistance > mc.player.getMaxFallDistance() && !mc.player.onGround() && !mc.player.isFallFlying();
   }

   @Override
   public String flowerConfigClassId() {
      return "NoFall";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else {
         return this.distance == setting ? "distance" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum NoFallMode {
      Packet,
      Grim,
      Exploit;
   }
}

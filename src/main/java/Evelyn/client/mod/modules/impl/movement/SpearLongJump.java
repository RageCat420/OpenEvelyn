package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import Evelyn.client.mod.spearfix.SpearFix;
import java.util.Locale;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.PiercingWeapon;

public class SpearLongJump extends Module {
   public static SpearLongJump INSTANCE;
   public final SliderSetting delay = this.add(
      new SliderSetting(
            "Delay",
            1.0,
            0.1,
            10.0,
            0.1
         )
         .setSuffix("s")
   );
   public final SliderSetting thrustCount = this.add(
      new SliderSetting(
            "ThrustCount",
            1.0,
            1.0,
            20.0,
            1.0
         )
         .setSuffix("x")
   );
   public final StringSetting spearName = this.add(new StringSetting("SpearName", "1.21.11 Netherite Spear"));
   public final StringSetting hotbarSlot = this.add(new StringSetting("HotbarSlot", "Auto"));
   public final BooleanSetting jumpOnSend = this.add(new BooleanSetting("JumpOnSend", false));
   private final Timer timer = new Timer();
   private int spearSlot = -1;
   private int previousSlot = -1;

   public SpearLongJump() {
      super("SpearLongJump", "Periodically sends native spear thrusts", Module.Category.Spear);
      this.setChinese("长矛远跳");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      this.timer.reset();
      this.spearSlot = -1;
      this.previousSlot = mc.player == null ? -1 : mc.player.getInventory().getSelectedSlot();
      this.selectSpearSlot();
   }

   @Override
   public void onDisable() {
      if (mc.player != null && this.previousSlot >= 0 && this.previousSlot < 9 && mc.player.getInventory().getSelectedSlot() != this.previousSlot) {
         InventoryUtil.switchToSlot(this.previousSlot);
      }

      this.spearSlot = -1;
      this.previousSlot = -1;
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!nullCheck() && !event.isPost()) {
         this.selectSpearSlot();
         if (this.spearSlot != -1) {
            if (mc.player.getInventory().getSelectedSlot() != this.spearSlot) {
               InventoryUtil.switchToSlot(this.spearSlot);
            }

            if (mc.screen == null) {
               if (this.timer.passedMs(this.delay.getValue() * 1000.0)) {
                  this.performThrust();
               }
            }
         }
      }
   }

   private void selectSpearSlot() {
      if (this.spearSlot == -1 && mc.player != null) {
         int configuredSlot = this.parseConfiguredSlot();
         this.spearSlot = configuredSlot != -1 ? configuredSlot : (this.isSpearStack(mc.player.getMainHandItem()) ? mc.player.getInventory().getSelectedSlot() : this.findSpearSlot());
         if (this.spearSlot != -1 && mc.player.getInventory().getSelectedSlot() != this.spearSlot) {
            InventoryUtil.switchToSlot(this.spearSlot);
         }
      }
   }

   private void performThrust() {
      PiercingWeapon weapon = (PiercingWeapon)mc.player.getMainHandItem().get(DataComponents.PIERCING_WEAPON);
      if (weapon != null && mc.gameMode != null) {
         if (this.jumpOnSend.getValue()) {
            mc.player.jumpFromGround();
         }

         for (int i = 0; i < this.thrustCount.getValueInt(); i++) {
            mc.gameMode.piercingAttack(weapon);
         }

         this.timer.reset();
      }
   }

   private int findSpearSlot() {
      for (int slot = 0; slot < 9; slot++) {
         if (this.isSpearStack(mc.player.getInventory().getItem(slot))) {
            return slot;
         }
      }

      return -1;
   }

   private int parseConfiguredSlot() {
      String configured = this.hotbarSlot.getValue();
      if (configured != null && !configured.isBlank() && !configured.trim().equalsIgnoreCase("Auto")) {
         try {
            int slot = Integer.parseInt(configured.trim());
            return slot >= 1 && slot <= 9 ? slot - 1 : -1;
         } catch (NumberFormatException ignored) {
            return -1;
         }
      } else {
         return -1;
      }
   }

   private boolean isSpearStack(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      }

      if (stack.has(DataComponents.PIERCING_WEAPON)) {
         return true;
      }

      if (SpearFix.isSpear(stack)) {
         return true;
      }

      String expected = normalizeName(this.spearName.getValue());
      if (expected.isEmpty()) {
         return false;
      }

      String displayed = normalizeName(stack.getHoverName().getString());
      return displayed.equals(expected) || displayed.contains(expected);
   }

   private static String normalizeName(String name) {
      return name == null ? "" : name.replaceAll("(?i)§[0-9A-FK-OR]", "").trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
   }

   @Override
   public String getInfo() {
      return String.format("%.1fs", this.delay.getValue());
   }

   @Override
   public String flowerConfigClassId() {
      return "SpearLongJump";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.delay == setting) {
         return "delay";
      } else if (this.thrustCount == setting) {
         return "thrustCount";
      } else if (this.spearName == setting) {
         return "spearName";
      } else if (this.hotbarSlot == setting) {
         return "hotbarSlot";
      } else {
         return this.jumpOnSend == setting ? "jumpOnSend" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

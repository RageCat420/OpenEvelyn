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
   private int b = -1;
   private int c = -1;

   public SpearLongJump() {
      super("SpearLongJump", "Periodically sends native spear thrusts", Module.Category.Spear);
      this.setChinese("长矛远跳");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      this.timer.reset();
      this.b = -1;
      this.c = mc.player == null ? -1 : mc.player.getInventory().getSelectedSlot();
      this.a();
   }

   @Override
   public void onDisable() {
      if (mc.player != null && this.c >= 0 && this.c < 9 && mc.player.getInventory().getSelectedSlot() != this.c) {
         InventoryUtil.switchToSlot(this.c);
      }

      this.b = -1;
      this.c = -1;
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!nullCheck() && !event.isPost()) {
         this.a();
         if (this.b != -1) {
            if (mc.player.getInventory().getSelectedSlot() != this.b) {
               InventoryUtil.switchToSlot(this.b);
            }

            if (mc.screen == null) {
               if (this.timer.passedMs(this.delay.getValue() * 1000.0)) {
                  this.b();
               }
            }
         }
      }
   }

   private void a() {
      if (this.b == -1 && mc.player != null) {
         int configuredSlot = this.d();
         this.b = configuredSlot != -1 ? configuredSlot : (this.a(mc.player.getMainHandItem()) ? mc.player.getInventory().getSelectedSlot() : this.c());
         if (this.b != -1 && mc.player.getInventory().getSelectedSlot() != this.b) {
            InventoryUtil.switchToSlot(this.b);
         }
      }
   }

   private void b() {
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

   private int c() {
      for (int slot = 0; slot < 9; slot++) {
         if (this.a(mc.player.getInventory().getItem(slot))) {
            return slot;
         }
      }

      return -1;
   }

   private int d() {
      String value = this.hotbarSlot.getValue();
      if (value != null && !value.isBlank() && !value.trim().equalsIgnoreCase("Auto")) {
         try {
            int slot = Integer.parseInt(value.trim());
            return slot >= 1 && slot <= 9 ? slot - 1 : -1;
         } catch (NumberFormatException ignored) {
            return -1;
         }
      } else {
         return -1;
      }
   }

   private boolean a(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      }

      if (stack.has(DataComponents.PIERCING_WEAPON)) {
         return true;
      }

      if (SpearFix.isSpear(stack)) {
         return true;
      }

      String expected = a(this.spearName.getValue());
      if (expected.isEmpty()) {
         return false;
      }

      String displayed = a(stack.getHoverName().getString());
      return displayed.equals(expected) || displayed.contains(expected);
   }

   private static String a(String name) {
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

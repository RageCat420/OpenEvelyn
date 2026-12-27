package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import java.util.Random;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.world.item.Items;

public class MissAlert extends Module {
   public static MissAlert INSTANCE;
   private final Random random = new Random();
   private static final String a = "0123456789ABCDEF";
   private int b = 0;
   private boolean c = false;
   private String text = null;
   private boolean e = false;

   public MissAlert() {
      super("MissAlert", "Totem miss alert on death", Module.Category.Misc);
      this.setChinese("图腾警报");
      INSTANCE = this;
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (mc.player != null && mc.level != null) {
         boolean isDead = mc.player.isDeadOrDying();
         boolean isDeathScreen = mc.screen instanceof DeathScreen;
         if (this.c && !isDead && this.b > 0) {
            String msg = "我当前还有【" + this.b + "】图腾 因为延迟过高导致图腾miss 请狗儿子不要洋洋得意 【" + this.a(4) + "】";
            this.text = msg;
            this.e = true;
         }

         this.c = isDead;
         if (!isDead) {
            this.b = InventoryUtil.getItemCount(Items.TOTEM_OF_UNDYING);
         }

         if (this.e && this.text != null && !isDeathScreen) {
            String msg = this.text;
            this.text = null;
            this.e = false;

            try {
               mc.getConnection().sendChat(msg);
            } catch (Exception error) {
            }
         }
      }
   }

   private String a(int length) {
      StringBuilder sb = new StringBuilder(length);

      for (int i = 0; i < length; i++) {
         sb.append("0123456789ABCDEF".charAt(this.random.nextInt("0123456789ABCDEF".length())));
      }

      return sb.toString();
   }

   @Override
   public String flowerConfigClassId() {
      return "MissAlert";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return super.flowerConfigSettingFieldId(setting);
   }
}

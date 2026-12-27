package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import java.awt.Color;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

public final class Dog extends Module {
   public static Dog INSTANCE;
   private final BindSetting addDog = this.add(new BindSetting("AddDog", -1));
   public final BooleanSetting priority = this.add(new BooleanSetting("Priority", true));
   private final BooleanSetting sound = this.add(new BooleanSetting("Sound", true));
   private boolean wasAddKeyPressed;
   public final StringSetting prefix = this.add(new StringSetting("Prefix", "[野狗]"));
   public final ColorSetting color = this.add(new ColorSetting("Color", new Color(255, 85, 85)));
   public final BooleanSetting tab = this.add(new BooleanSetting("Tab", true));
   public final BooleanSetting nameTags = this.add(new BooleanSetting("NameTags", true));
   public final BooleanSetting tabTop = this.add(new BooleanSetting("TabTop", true));

   public Dog() {
      super("Dog", Module.Category.Misc);
      this.setChinese("仇人");
      INSTANCE = this;
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!nullCheck()) {
         boolean down = mc.screen == null && this.addDog.isPressed();
         if (down && !this.wasAddKeyPressed && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Player player && player != mc.player) {
            String name = player.getGameProfile().name();
            boolean remove = FlowerClient.DOG.contains(name);
            if (remove) {
               FlowerClient.DOG.remove(name);
            } else {
               FlowerClient.DOG.add(name);
            }

            boolean cn = ClientSetting.INSTANCE.chinese.getValue();
            this.sendMessage("§c" + name + " §7" + (cn ? (remove ? "已移出仇人名单" : "已加入仇人名单") : (remove ? "removed from enemies" : "added to enemies")));
            if (this.sound.getValue()) {
               mc.getSoundManager()
                  .play(SimpleSoundInstance.forUI(SoundEvents.ANVIL_LAND, remove ? 1.2F : 0.8F));
            }
         }

         this.wasAddKeyPressed = down;
      }
   }

   @Override
   public void onDisable() {
      this.wasAddKeyPressed = false;
   }

   @Override
   public String flowerConfigClassId() {
      return "Dog";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.addDog == setting) {
         return "addDog";
      } else if (this.priority == setting) {
         return "priority";
      } else if (this.sound == setting) {
         return "sound";
      } else if (this.prefix == setting) {
         return "prefix";
      } else if (this.color == setting) {
         return "color";
      } else if (this.tab == setting) {
         return "tab";
      } else if (this.nameTags == setting) {
         return "nameTags";
      } else {
         return this.tabTop == setting ? "tabTop" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

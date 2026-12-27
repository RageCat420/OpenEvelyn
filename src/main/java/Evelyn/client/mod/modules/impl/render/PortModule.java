package Evelyn.client.mod.modules.impl.render;

import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import net.minecraft.world.entity.LivingEntity;

public abstract class PortModule extends Module {
   private final String id;

   protected PortModule(String text, String text2) {
      super(text, Module.Category.Render);
      this.setChinese(text2);
      this.id = text;
   }

   @Override
   public String flowerConfigClassId() {
      return this.id;
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return null;
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      return null;
   }
}

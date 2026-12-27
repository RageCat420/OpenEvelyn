package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.Event;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.ParticleEvent;
import Evelyn.client.api.events.impl.RenderEntityEvent;
import Evelyn.client.api.events.impl.TickEntityEvent;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import net.minecraft.client.particle.CampfireSmokeParticle;
import net.minecraft.client.particle.ElderGuardianParticle;
import net.minecraft.client.particle.HugeExplosionParticle;
import net.minecraft.client.particle.SpellParticle;
import net.minecraft.client.particle.FireworkParticles.OverlayParticle;
import net.minecraft.client.particle.FireworkParticles.Starter;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownExperienceBottle;

public class NoRender extends Module {
   public static NoRender INSTANCE;
   public final BooleanSetting witherHearts = this.add(new BooleanSetting("WitherHearts", true));
   public final BooleanSetting fastItem = this.add(new BooleanSetting("2DItem", false).setParent());
   public final BooleanSetting castShadow = this.add(new BooleanSetting("CastShadow", true, this.fastItem::isOpen));
   public final BooleanSetting renderSidesOfItems = this.add(new BooleanSetting("RenderSidesOfItems", false, this.fastItem::isOpen));
   public final BooleanSetting potionsIcon = this.add(new BooleanSetting("PotionsIcon", false));
   public final BooleanSetting weather = this.add(new BooleanSetting("Weather", true));
   public final BooleanSetting invisible = this.add(new BooleanSetting("Invisible", false));
   public final BooleanSetting lightsUpdate = this.add(new BooleanSetting("LightsUpdate", false));
   public final BooleanSetting potions = this.add(new BooleanSetting("Potions", true));
   public final BooleanSetting xp = this.add(new BooleanSetting("XP", true));
   public final BooleanSetting arrows = this.add(new BooleanSetting("Arrows", false));
   public final BooleanSetting eggs = this.add(new BooleanSetting("Eggs", false));
   public final BooleanSetting item = this.add(new BooleanSetting("Items", false));
   public final BooleanSetting armorParts = this.add(new BooleanSetting("ArmorParts", false));
   public final BooleanSetting armorTrim = this.add(new BooleanSetting("ArmorTrim", false));
   public final BooleanSetting armorGlint = this.add(new BooleanSetting("ArmorGlint", false));
   public final BooleanSetting hurtCam = this.add(new BooleanSetting("HurtCam", true));
   public final BooleanSetting fireOverlay = this.add(new BooleanSetting("FireOverlay", true));
   public final BooleanSetting waterOverlay = this.add(new BooleanSetting("WaterOverlay", true));
   public final BooleanSetting blockOverlay = this.add(new BooleanSetting("BlockOverlay", true));
   public final BooleanSetting portal = this.add(new BooleanSetting("Portal", true));
   public final BooleanSetting totem = this.add(new BooleanSetting("Totem", true));
   public final BooleanSetting nausea = this.add(new BooleanSetting("Nausea", true));
   public final BooleanSetting blindness = this.add(new BooleanSetting("Blindness", true));
   public final BooleanSetting fog = this.add(new BooleanSetting("Fog", false));
   public final BooleanSetting darkness = this.add(new BooleanSetting("Darkness", true));
   public final BooleanSetting fireEntity = this.add(new BooleanSetting("EntityFire", true));
   public final BooleanSetting antiTitle = this.add(new BooleanSetting("Title", false));
   public final BooleanSetting antiPlayerCollision = this.add(new BooleanSetting("PlayerCollision", true));
   public final BooleanSetting effect = this.add(new BooleanSetting("Effect", true));
   public final BooleanSetting elderGuardian = this.add(new BooleanSetting("Guardian", false));
   public final BooleanSetting explosions = this.add(new BooleanSetting("Explosions", true));
   public final BooleanSetting campFire = this.add(new BooleanSetting("CampFire", false));
   public final BooleanSetting fireworks = this.add(new BooleanSetting("Fireworks", false));
   public final BooleanSetting guiToast = this.add(new BooleanSetting("GuiToast", false));

   public NoRender() {
      super("NoRender", "Disables all overlays and potion effects.", Module.Category.Render);
      this.setChinese("禁用渲染");
      INSTANCE = this;
   }

   @EventListener
   public void onPacketReceive(PacketEvent.Receive event) {
      if (event.getPacket() instanceof ClientboundSetTitleTextPacket && this.antiTitle.getValue()) {
         event.setCancelled(true);
      }
   }

   @EventListener
   public void onRender(TickEntityEvent event) {
      this.hideEntity(event.getEntity(), event);
   }

   @EventListener
   public void onRender(RenderEntityEvent event) {
      this.hideEntity(event.getEntity(), event);
   }

   private void hideEntity(Entity entity, Event event) {
      if (entity instanceof AbstractThrownPotion && this.potions.getValue()) {
         event.cancel();
      } else if (entity instanceof ThrownExperienceBottle && this.xp.getValue()) {
         event.cancel();
      } else if (entity instanceof Arrow && this.arrows.getValue()) {
         event.cancel();
      } else if (entity instanceof ThrownEgg && this.eggs.getValue()) {
         event.cancel();
      } else if (entity instanceof ItemEntity && this.item.getValue()) {
         event.cancel();
      }
   }

   @EventListener
   public void onParticle(ParticleEvent event) {
      if (this.elderGuardian.getValue() && event.particle instanceof ElderGuardianParticle) {
         event.cancel();
      } else if (this.explosions.getValue() && event.particle instanceof HugeExplosionParticle) {
         event.cancel();
      } else if (this.campFire.getValue() && event.particle instanceof CampfireSmokeParticle) {
         event.cancel();
      } else if (!this.fireworks.getValue() || !(event.particle instanceof Starter) && !(event.particle instanceof OverlayParticle)) {
         if (this.effect.getValue() && event.particle instanceof SpellParticle) {
            event.cancel();
         }
      } else {
         event.cancel();
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "NoRender";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.witherHearts == setting) {
         return "witherHearts";
      } else if (this.fastItem == setting) {
         return "fastItem";
      } else if (this.castShadow == setting) {
         return "castShadow";
      } else if (this.renderSidesOfItems == setting) {
         return "renderSidesOfItems";
      } else if (this.potionsIcon == setting) {
         return "potionsIcon";
      } else if (this.weather == setting) {
         return "weather";
      } else if (this.invisible == setting) {
         return "invisible";
      } else if (this.lightsUpdate == setting) {
         return "lightsUpdate";
      } else if (this.potions == setting) {
         return "potions";
      } else if (this.xp == setting) {
         return "xp";
      } else if (this.arrows == setting) {
         return "arrows";
      } else if (this.eggs == setting) {
         return "eggs";
      } else if (this.item == setting) {
         return "item";
      } else if (this.armorParts == setting) {
         return "armorParts";
      } else if (this.armorTrim == setting) {
         return "armorTrim";
      } else if (this.armorGlint == setting) {
         return "armorGlint";
      } else if (this.hurtCam == setting) {
         return "hurtCam";
      } else if (this.fireOverlay == setting) {
         return "fireOverlay";
      } else if (this.waterOverlay == setting) {
         return "waterOverlay";
      } else if (this.blockOverlay == setting) {
         return "blockOverlay";
      } else if (this.portal == setting) {
         return "portal";
      } else if (this.totem == setting) {
         return "totem";
      } else if (this.nausea == setting) {
         return "nausea";
      } else if (this.blindness == setting) {
         return "blindness";
      } else if (this.fog == setting) {
         return "fog";
      } else if (this.darkness == setting) {
         return "darkness";
      } else if (this.fireEntity == setting) {
         return "fireEntity";
      } else if (this.antiTitle == setting) {
         return "antiTitle";
      } else if (this.antiPlayerCollision == setting) {
         return "antiPlayerCollision";
      } else if (this.effect == setting) {
         return "effect";
      } else if (this.elderGuardian == setting) {
         return "elderGuardian";
      } else if (this.explosions == setting) {
         return "explosions";
      } else if (this.campFire == setting) {
         return "campFire";
      } else if (this.fireworks == setting) {
         return "fireworks";
      } else {
         return this.guiToast == setting ? "guiToast" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

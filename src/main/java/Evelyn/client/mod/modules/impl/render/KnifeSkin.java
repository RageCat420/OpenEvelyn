package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.DeathEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.TotemEvent;
import Evelyn.client.api.utils.platform.PlatformCompat;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.render.knife.KnifeHooks;
import Evelyn.client.mod.modules.impl.render.knife.KnifeStance;
import Evelyn.client.mod.modules.impl.render.knife.KnifeTrail;
import Evelyn.client.mod.modules.impl.render.knife.KnifeView;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.ints.IntListIterator;
import java.awt.Color;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class KnifeSkin extends Module implements KnifeHooks.Source {
   public static KnifeSkin INSTANCE;
   public final EnumSetting<KnifeSkin.Knife> knife = this.add(new EnumSetting<>("Knife", KnifeSkin.Knife.龙牙));
   public final BooleanSetting sheathed = this.add(new BooleanSetting("Sheathed", true, () -> this.knife.is(KnifeSkin.Knife.黑伤)));
   public final BooleanSetting always = this.add(new BooleanSetting("Always", true));
   public final BooleanSetting swords = this.add(new BooleanSetting("Swords", true, () -> !this.always.getValue()));
   public final BooleanSetting axes = this.add(new BooleanSetting("Axes", true, () -> !this.always.getValue()));
   public final BooleanSetting mace = this.add(new BooleanSetting("Mace", false, () -> !this.always.getValue()));
   public final BooleanSetting crystal = this.add(new BooleanSetting("Crystal", false, () -> !this.always.getValue()));
   public final BooleanSetting firstPerson = this.add(new BooleanSetting("FirstPerson", true));
   public final BooleanSetting thirdPerson = this.add(new BooleanSetting("ThirdPerson", true));
   public final BooleanSetting movement = this.add(new BooleanSetting("Movement", true));
   public final BooleanSetting others = this.add(new BooleanSetting("OtherPlayers", false, () -> this.movement.getValue()));
   public final BindSetting inspect = this.add(new BindSetting("Inspect", 89));
   public final SliderSetting autoInspect = this.add(new SliderSetting("AutoInspect", 0.0, 0.0, 60.0, 1.0).setSuffix("s"));
   public final BooleanSetting eatInspect = this.add(new BooleanSetting("EatInspect", true));
   public final BooleanSetting mineInspect = this.add(new BooleanSetting("MineInspect", true, () -> this.always.getValue()));
   public final SliderSetting speed = this.add(new SliderSetting("Speed", 1.0, 0.5, 2.0, 0.05).setSuffix("x"));
   public final SliderSetting gap = this.add(new SliderSetting("SlashGap", 0.05, 0.05, 1.5, 0.05).setSuffix("s"));
   public final EnumSetting<KnifeView.CrystalSwing> crystalSwing = this.add(new EnumSetting<>("CrystalSwing", KnifeView.CrystalSwing.Nudge));
   public final BooleanSetting blastSlash = this.add(new BooleanSetting("BlastSlash", true));
   public final BooleanSetting popSlash = this.add(new BooleanSetting("PopSlash", true));
   public final BooleanSetting killSlash = this.add(new BooleanSetting("KillSlash", true));
   public final BooleanSetting killInspect = this.add(new BooleanSetting("KillInspect", true, () -> this.killSlash.getValue()));
   public final BooleanSetting trail = this.add(new BooleanSetting("Trail", true));
   public final EnumSetting<KnifeSkin.TrailColor> trailColor = this.add(
      new EnumSetting<>("TrailColor", KnifeSkin.TrailColor.Knife, () -> this.trail.getValue())
   );
   public final ColorSetting trailHead = this.add(
      new ColorSetting("TrailHead", new Color(92, 230, 255), () -> this.trail.getValue() && this.trailColor.is(KnifeSkin.TrailColor.Custom))
   );
   public final ColorSetting trailTail = this.add(
      new ColorSetting("TrailTail", new Color(138, 60, 255), () -> this.trail.getValue() && this.trailColor.is(KnifeSkin.TrailColor.Custom))
   );
   public final SliderSetting trailStrength = this.add(new SliderSetting("TrailStrength", 1.0, 0.2, 1.5, 0.05, () -> this.trail.getValue()));
   public final SliderSetting trailLength = this.add(new SliderSetting("TrailLength", 1.0, 0.5, 2.0, 0.05, () -> this.trail.getValue()).setSuffix("x"));
   public final SliderSetting trailWidth = this.add(new SliderSetting("TrailWidth", 0.3, 0.1, 1.0, 0.05, () -> this.trail.getValue()));
   public final BooleanSetting sparks = this.add(new BooleanSetting("Sparks", true, () -> this.trail.getValue()));
   public final SliderSetting scale = this.add(new SliderSetting("Scale", 1.0, 0.5, 2.0, 0.05).setSuffix("x"));
   public final SliderSetting armScale = this.add(new SliderSetting("ArmScale", 1.0, 0.5, 1.5, 0.05).setSuffix("x"));
   public final SliderSetting x = this.add(new SliderSetting("X", 0.0, -0.5, 0.5, 0.01));
   public final SliderSetting y = this.add(new SliderSetting("Y", 0.0, -0.5, 0.5, 0.01));
   public final SliderSetting z = this.add(new SliderSetting("Z", 0.0, -0.5, 0.5, 0.01));
   public final EnumSetting<KnifeView.LeftArm> leftArm = this.add(new EnumSetting<>("LeftArm", KnifeView.LeftArm.Auto));
   public final SliderSetting shine = this.add(new SliderSetting("Shine", 1.0, 0.0, 2.0, 0.05));
   public final BooleanSetting shader = this.add(new BooleanSetting("Shader", true));
   public final BooleanSetting glint = this.add(new BooleanSetting("Glint", true));
   public final SliderSetting glintStrength = this.add(new SliderSetting("GlintStrength", 0.85, 0.1, 1.5, 0.05, () -> this.glint.getValue()));
   public final EnumSetting<KnifeSkin.Texture> texture = this.add(
      new EnumSetting<>("Texture", PlatformCompat.isFcl() ? KnifeSkin.Texture.Medium : KnifeSkin.Texture.High)
   );
   public final BooleanSetting sounds = this.add(new BooleanSetting("Sounds", true));
   public final SliderSetting volume = this.add(new SliderSetting("Volume", 0.85, 0.05, 1.0, 0.05, () -> this.sounds.getValue()));
   private final KnifeView view = new KnifeView();
   private boolean broken;
   private Object level;
   private boolean weaponFoil;
   private int pickaxe;
   private double celebrate = Double.NEGATIVE_INFINITY;

   public KnifeSkin() {
      super("KnifeSkin", Module.Category.Render);
      this.setChinese("刀皮肤");
      INSTANCE = this;
   }

   @Override
   public boolean isPlatformActivationAllowed() {
      return true;
   }

   @Override
   public void onEnable() {
      this.broken = false;
      this.inspect.setPressed(false);
      this.view.reset();
      KnifeHooks.use(this);
   }

   @Override
   public void onDisable() {
      KnifeHooks.use(null);
      this.view.reset();
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost() && !Module.nullCheck()) {
         double now2 = now();
         if (this.level != mc.level) {
            this.level = mc.level;
            this.view.duel.clear();
            this.celebrate = Double.NEGATIVE_INFINITY;
         }

         this.pickaxe = mc.player.getMainHandItem().is(ItemTags.PICKAXES) ? this.pickaxe + 1 : 0;
         if (this.pickaxe == 0) {
            this.view.duel.stopDigging();
         } else if (mc.gameMode.isDestroying()) {
            this.dig(now2);
         }

         if (this.eatInspect.getValue()
            && mc.player.isUsingItem()
            && (mc.player.getUseItem().is(Items.GOLDEN_APPLE) || mc.player.getUseItem().is(Items.ENCHANTED_GOLDEN_APPLE))) {
            this.view.duel.ate(now2);
         }

         if (mc.player.hurtTime > 0 && mc.player.hurtTime >= mc.player.hurtDuration - 1) {
            this.view.interrupt(now2);
         }

         if (now2 < this.celebrate && this.view.resting(now2) && this.alone()) {
            this.celebrate = Double.NEGATIVE_INFINITY;
            this.view.inspect();
         }

         if (this.inspect.isPressed()) {
            this.inspect.setPressed(false);
            if (mc.screen == null) {
               this.view.inspect();
            }
         }

         String text = this.view.takeProblem();
         if (text != null) {
            CommandManager.sendMessage("§c[刀皮肤] §f" + text);
         }
      }
   }

   private void dig(double now) {
      if (this.mineInspect.getValue() && this.always.getValue()) {
         if (this.pickaxe >= 2) {
            this.view.duel.dug(now);
         } else if (mc.options.keyAttack.isDown() && mc.player.getMainHandItem().is(ItemTags.PICKAXES)) {
            this.view.duel.digs(now);
         }
      }
   }

   private static boolean isFriend(Player targetPlayer) {
      return FlowerClient.FRIEND != null && FlowerClient.FRIEND.isFriend(targetPlayer);
   }

   private boolean alone() {
      for (Player targetPlayer : mc.level.players()) {
         if (targetPlayer != mc.player && targetPlayer.isAlive() && !isFriend(targetPlayer) && targetPlayer.distanceToSqr(mc.player) < 256.0) {
            return false;
         }
      }

      return true;
   }

   @EventListener
   public void onSend(PacketEvent.Send send) {
      if (!Module.nullCheck()) {
         if (send.getPacket() instanceof ServerboundUseItemOnPacket) {
            this.view.duel.placed(now());
         } else if (send.getPacket() instanceof ServerboundPlayerActionPacket serverboundPlayerActionPacket) {
            if (serverboundPlayerActionPacket.getAction() == Action.START_DESTROY_BLOCK || serverboundPlayerActionPacket.getAction() == Action.STOP_DESTROY_BLOCK) {
               this.dig(now());
            }
         } else if (send.getPacket() instanceof ServerboundAttackPacket serverboundAttackPacket) {
            Entity entity = mc.level.getEntity(serverboundAttackPacket.entityId());
            if (entity == null || entity instanceof EndCrystal) {
               this.view.duel.broke(serverboundAttackPacket.entityId(), now());
            }

            if (entity instanceof EndCrystal) {
               this.view.duel.placed(now());

               for (Player targetPlayer : mc.level.players()) {
                  if (targetPlayer != mc.player && targetPlayer.distanceToSqr(entity) <= 64.0) {
                     this.view.duel.struck(targetPlayer.getId(), now());
                  }
               }
            } else if (entity != null) {
               this.view.duel.hit(now());
               this.view.duel.struck(entity.getId(), now());
            }
         }
      }
   }

   @EventListener
   public void onPacket(PacketEvent.MainReceive mainReceive) {
      if (mainReceive.getPacket() instanceof ClientboundDamageEventPacket clientboundDamageEventPacket && !Module.nullCheck() && clientboundDamageEventPacket.entityId() != mc.player.getId()) {
         int sourceCauseId2 = clientboundDamageEventPacket.sourceCauseId();
         if (sourceCauseId2 == mc.player.getId()) {
            this.view.duel.damaged(clientboundDamageEventPacket.entityId(), true, now());
         } else if (sourceCauseId2 != clientboundDamageEventPacket.entityId() && mc.level.getEntity(sourceCauseId2) instanceof Player) {
            this.view.duel.damaged(clientboundDamageEventPacket.entityId(), false, now());
         }
      } else if (mainReceive.getPacket() instanceof ClientboundRemoveEntitiesPacket clientboundRemoveEntitiesPacket) {
         IntListIterator intListIterator = clientboundRemoveEntitiesPacket.getEntityIds().iterator();

         while (intListIterator.hasNext()) {
            int removedEntityId = (Integer)intListIterator.next();
            this.view.duel.gone(removedEntityId, now());
         }
      }
   }

   @EventListener
   public void onTotem(TotemEvent event) {
      Player targetPlayer = event.getPlayer();
      if (this.popSlash.getValue() && !Module.nullCheck() && targetPlayer != null && targetPlayer != mc.player && !isFriend(targetPlayer)) {
         this.view.duel.popped(targetPlayer.getId(), now());
      }
   }

   @EventListener
   public void onDeath(DeathEvent event) {
      Player targetPlayer = event.getPlayer();
      if (this.killSlash.getValue() && !Module.nullCheck() && targetPlayer != null && targetPlayer != mc.player && !isFriend(targetPlayer)) {
         if (this.view.duel.died(targetPlayer.getId(), now()) && this.killInspect.getValue()) {
            this.celebrate = now() + 5.0;
         }
      }
   }

   private boolean replaces(ItemStack stack) {
      return this.always.getValue()
         ? !stack.has(DataComponents.MAP_ID)
         : this.crystal.getValue() && stack.is(Items.END_CRYSTAL)
            || this.swords.getValue() && stack.is(ItemTags.SWORDS)
            || this.axes.getValue() && stack.is(ItemTags.AXES)
            || this.mace.getValue() && stack.is(Items.MACE);
   }

   private boolean foil(ItemStack stack) {
      if (stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(Items.MACE)) {
         this.weaponFoil = stack.hasFoil();
      }

      return this.weaponFoil;
   }

   private KnifeTrail.Look trailLook() {
      return new KnifeTrail.Look(
         this.trail.getValue(),
         this.trailColor.is(KnifeSkin.TrailColor.Custom),
         this.trailHead.getValue().getRGB() & 16777215,
         this.trailTail.getValue().getRGB() & 16777215,
         this.trailStrength.getValueFloat(),
         this.trailLength.getValueFloat(),
         this.trailWidth.getValueFloat(),
         this.sparks.getValue()
      );
   }

   public KnifeView.Options options() {
      return new KnifeView.Options(
         this.knife.getValue().folder(),
         this.texture.getValue().size,
         this.sheathed.getValue(),
         this.speed.getValue(),
         this.gap.getValue(),
         this.scale.getValueFloat(),
         this.armScale.getValueFloat(),
         this.x.getValueFloat(),
         this.y.getValueFloat(),
         this.z.getValueFloat(),
         this.shine.getValueFloat(),
         this.glint.getValue() ? this.glintStrength.getValueFloat() : 0.0F,
         this.leftArm.getValue(),
         this.sounds.getValue() ? this.volume.getValueFloat() : 0.0F,
         this.autoInspect.getValue(),
         this.shader.getValue(),
         this.firstPerson.getValue(),
         this.thirdPerson.getValue(),
         this.movement.getValue(),
         this.others.getValue(),
         this.crystalSwing.getValue(),
         this.blastSlash.getValue(),
         this.trailLook()
      );
   }

   public static boolean draw(
      AbstractClientPlayer player, float partialTick, InteractionHand interactionHand, float swing, ItemStack stack, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int light
   ) {
      KnifeSkin knifeSkin = INSTANCE;
      if (knifeSkin != null && knifeSkin.isOn() && !knifeSkin.broken && (interactionHand != InteractionHand.MAIN_HAND || knifeSkin.replaces(stack))) {
         try {
            return knifeSkin.view.draw(knifeSkin.options(), player, partialTick, interactionHand, swing, interactionHand == InteractionHand.MAIN_HAND && knifeSkin.foil(stack), poseStack, submitNodeCollector, light, now());
         } catch (RuntimeException error) {
            knifeSkin.fail(error);
            return false;
         }
      } else {
         return false;
      }
   }

   private static double now() {
      return System.nanoTime() / 1.0E9;
   }

   private void fail(RuntimeException error) {
      this.broken = true;
      CommandManager.sendMessage("§c[刀皮肤] §f绘制出错，已恢复原来的剑：" + error);
   }

   @Override
   public KnifeStance stance(AbstractClientPlayer player2, AvatarRenderState avatarRenderState, float partialTick) {
      if (this.isOn() && !this.broken) {
         try {
            boolean isLocalPlayer = player2 == mc.player;
            return this.view
               .stance(
                  this.options(),
                  player2,
                  avatarRenderState,
                  isLocalPlayer,
                  isLocalPlayer && this.replaces(player2.getMainHandItem()),
                  mc.options.getCameraType().isFirstPerson() ? -1.0F : player2.getAttackAnim(partialTick),
                  now()
               );
         } catch (RuntimeException error) {
            this.fail(error);
            return null;
         }
      } else {
         return null;
      }
   }

   @Override
   public void knife(KnifeStance knifeStance, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int light) {
      try {
         this.view.drawWorld(this.options(), knifeStance, mc.player != null && this.foil(mc.player.getMainHandItem()), poseStack, submitNodeCollector, light, now());
      } catch (RuntimeException error) {
         this.fail(error);
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "KnifeSkin";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return null;
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      return null;
   }

   public enum Knife {
      重塑,
      信条,
      北极星,
      坠星者,
      暗星,
      黑伤,
      龙牙,
      怜悯,
      黑海,
      赤枭,
      影锋,
      黑鹰,
      战术匕首,
      挽歌,
      电锯惊魂,
      处刑者1,
      处刑者2,
      处刑者3,
      处刑者4;

      public String folder() {
         return (this.ordinal() < 9 ? "w0" : "w") + (this.ordinal() + 1);
      }
   }

   public enum Texture {
      High(2048),
      Medium(1024),
      Low(512);

      final int size;

      Texture(int size) {
         this.size = size;
      }
   }

   public enum TrailColor {
      Knife,
      Custom;
   }
}

package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.asm.accessors.IEntity;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.RotationEvent;
import Evelyn.client.api.utils.combat.CombatUtil;
import Evelyn.client.api.utils.combat.TargetPriority;
import Evelyn.client.api.utils.math.Animation;
import Evelyn.client.api.utils.math.Easing;
import Evelyn.client.api.utils.math.MathUtil;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityPackets;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.render.ColorUtil;
import Evelyn.client.api.utils.render.JelloUtil;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.exploit.Blink;
import Evelyn.client.mod.modules.impl.misc.FakePlayer;
import Evelyn.client.mod.modules.impl.misc.IRC;
import Evelyn.client.mod.modules.impl.movement.ElytraFlight;
import Evelyn.client.mod.modules.impl.movement.Velocity;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.enums.SwingSide;
import Evelyn.client.mod.modules.settings.enums.Timing;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.visual.module.FlowerPortRuntime;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemAttributeModifiers.Entry;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.phys.Vec3;

public class AuraPlus extends Module {
   public static AuraPlus INSTANCE;
   public static Entity target;
   public final EnumSetting<AuraPlus.Page> page = this.add(new EnumSetting<>("Page", AuraPlus.Page.General));
   public final SliderSetting range = this.add(
      new SliderSetting(
         "Range",
         6.0,
         0.10000000149011612,
         7.0,
         () -> this.page.getValue() == AuraPlus.Page.General
      )
   );
   private final SliderSetting targetRange = this.add(
      new SliderSetting(
         "TargetRange",
         8.0,
         0.10000000149011612,
         14.0,
         () -> this.page.getValue() == AuraPlus.Page.General
      )
   );
   private final EnumSetting<AuraPlus.Cooldown> cooldownMode = this.add(
      new EnumSetting<>("CooldownMode", AuraPlus.Cooldown.Delay, () -> this.page.getValue() == AuraPlus.Page.General)
   );
   private final BooleanSetting reset = this.add(
      new BooleanSetting("Reset", true, () -> this.page.getValue() == AuraPlus.Page.General && this.cooldownMode.is(AuraPlus.Cooldown.Delay))
   );
   private final EnumSetting<SwingSide> swingMode = this.add(new EnumSetting<>("Swing", SwingSide.All, () -> this.page.getValue() == AuraPlus.Page.General));
   private final SliderSetting hurtTime = this.add(
      new SliderSetting(
         "HurtTime",
         10.0,
         0.0,
         10.0,
         1.0,
         () -> this.page.getValue() == AuraPlus.Page.General
      )
   );
   private final SliderSetting cooldown = this.add(
      new SliderSetting(
         "Cooldown",
         1.100000023841858,
         0.0,
         1.2000000476837158,
         0.01,
         () -> this.page.getValue() == AuraPlus.Page.General
      )
   );
   private final SliderSetting maxCPS = this.add(
      new SliderSetting(
         "MaxCPS",
         0.0,
         0.0,
         20.0,
         1.0,
         () -> this.page.getValue() == AuraPlus.Page.General
      )
   );
   private final SliderSetting wallRange = this.add(
      new SliderSetting(
         "WallRange",
         6.0,
         0.10000000149011612,
         7.0,
         () -> this.page.getValue() == AuraPlus.Page.General
      )
   );
   private final BooleanSetting whileEating = this.add(new BooleanSetting("WhileUsing", true, () -> this.page.getValue() == AuraPlus.Page.General));
   public final EnumSetting<AuraPlus.SwitchMode> switchMode = this.add(
      new EnumSetting<>("SwitchMode", AuraPlus.SwitchMode.None, () -> this.page.getValue() == AuraPlus.Page.General)
   );
   private final BooleanSetting weaponOnly = this.add(
      new BooleanSetting("WeaponOnly", true, () -> this.page.getValue() == AuraPlus.Page.General && this.switchMode.getValue() != AuraPlus.SwitchMode.Silent)
   );
   private final EnumSetting<AuraPlus.SilentWeapon> silentWeapon = this.add(
      new EnumSetting<>(
         "SilentWeapon",
         AuraPlus.SilentWeapon.Sword,
         () -> this.page.getValue() == AuraPlus.Page.General && this.switchMode.getValue() == AuraPlus.SwitchMode.Silent
      )
   );
   private final BooleanSetting silentEatPause = this.add(
      new BooleanSetting(
         "SilentEatPause", true, () -> this.page.getValue() == AuraPlus.Page.General && this.switchMode.getValue() == AuraPlus.SwitchMode.Silent
      )
   );
   private final BooleanSetting maceAura = this.add(new BooleanSetting("MaceAura", false, () -> this.page.getValue() == AuraPlus.Page.General));
   private final SliderSetting minBonusDamage = this.add(
      new SliderSetting(
         "MinDamage",
         4.0,
         1.0,
         36.0,
         0.1,
         () -> this.page.getValue() == AuraPlus.Page.General && this.maceAura.getValue()
      )
   );
   private final BooleanSetting maceBreach = this.add(new BooleanSetting("BreachSwap", false, () -> this.page.getValue() == AuraPlus.Page.General && this.maceAura.getValue()));
   private final EnumSetting<Timing> timing = this.add(new EnumSetting<>("Timing", Timing.All, () -> this.page.getValue() == AuraPlus.Page.General));
   private final BooleanSetting Players = this.add(new BooleanSetting("Players", true, () -> this.page.getValue() == AuraPlus.Page.Target).setParent());
   private final BooleanSetting armorLow = this.add(new BooleanSetting("ArmorLow", true, () -> this.page.getValue() == AuraPlus.Page.Target && this.Players.isOpen()));
   private final BooleanSetting Mobs = this.add(new BooleanSetting("Mobs", true, () -> this.page.getValue() == AuraPlus.Page.Target));
   private final BooleanSetting Animals = this.add(new BooleanSetting("Animals", true, () -> this.page.getValue() == AuraPlus.Page.Target));
   private final BooleanSetting Villagers = this.add(new BooleanSetting("Villagers", true, () -> this.page.getValue() == AuraPlus.Page.Target));
   private final BooleanSetting Slimes = this.add(new BooleanSetting("Slimes", true, () -> this.page.getValue() == AuraPlus.Page.Target));
   private final EnumSetting<AuraPlus.TargetMode> targetMode = this.add(
      new EnumSetting<>("Filter", AuraPlus.TargetMode.DISTANCE, () -> this.page.getValue() == AuraPlus.Page.Target)
   );
   private final EnumSetting<AuraPlus.TargetESP> mode = this.add(
      new EnumSetting<>("TargetESP", AuraPlus.TargetESP.Fill, () -> this.page.getValue() == AuraPlus.Page.Render)
   );
   private final SliderSetting animationTime = this.add(
      new SliderSetting(
         "AnimationTime",
         200.0,
         0.0,
         2000.0,
         1.0,
         () -> this.page.getValue() == AuraPlus.Page.Render
      )
   );
   private final EnumSetting<Easing> ease = this.add(new EnumSetting<>("Ease", Easing.CubicInOut, () -> this.page.getValue() == AuraPlus.Page.Render));
   private final ColorSetting color = this.add(new ColorSetting("Color", new Color(255, 255, 255, 50), () -> this.page.getValue() == AuraPlus.Page.Render));
   private final ColorSetting outlineColor = this.add(new ColorSetting("OutlineColor", new Color(255, 255, 255, 50), () -> this.page.getValue() == AuraPlus.Page.Render));
   private final ColorSetting hitColor = this.add(new ColorSetting("HitColor", new Color(255, 255, 255, 150), () -> this.page.getValue() == AuraPlus.Page.Render));
   private final ColorSetting hitOutlineColor = this.add(
      new ColorSetting("HitOutlineColor", new Color(255, 255, 255, 150), () -> this.page.getValue() == AuraPlus.Page.Render)
   );
   public final BooleanSetting fakeBlock = this.add(new BooleanSetting("FakeBlock", false, () -> this.page.getValue() == AuraPlus.Page.Render));
   public final EnumSetting<AuraPlus.FakeBlockMode> fakeBlockMode = this.add(
      new EnumSetting<>("FakeBlockMode", AuraPlus.FakeBlockMode.Style_1_7, () -> this.page.getValue() == AuraPlus.Page.Render && this.fakeBlock.getValue())
   );
   public final SliderSetting fakeBlockSpeed = this.add(
      new SliderSetting(
         "FakeBlockSpeed",
         6.0,
         1.0,
         50.0,
         1.0,
         () -> this.page.getValue() == AuraPlus.Page.Render && this.fakeBlock.getValue()
      )
   );
   private final Animation animation = new Animation();
   private final BooleanSetting rotate = this.add(new BooleanSetting("Rotate", true, () -> this.page.getValue() == AuraPlus.Page.Rotate));
   private final EnumSetting<AuraPlus.RotateMode> rotateMode = this.add(
      new EnumSetting<>("RotateMode", AuraPlus.RotateMode.Normal, () -> this.rotate.getValue() && this.page.getValue() == AuraPlus.Page.Rotate)
   );
   private final BooleanSetting yawStep = this.add(
      new BooleanSetting(
            "YawStep", false, () -> this.rotate.getValue() && this.rotateMode.getValue() == AuraPlus.RotateMode.Normal && this.page.getValue() == AuraPlus.Page.Rotate
         )
         .setParent()
   );
   private final BooleanSetting whenElytra = this.add(
      new BooleanSetting(
         "FallFlying",
         true,
         () -> this.rotate.getValue() && this.rotateMode.getValue() == AuraPlus.RotateMode.Normal && this.yawStep.isOpen() && this.page.getValue() == AuraPlus.Page.Rotate
      )
   );
   private final SliderSetting steps = this.add(
      new SliderSetting(
         "Steps",
         0.05,
         0.0,
         1.0,
         0.01,
         () -> this.page.getValue() == AuraPlus.Page.Rotate && this.rotateMode.getValue() == AuraPlus.RotateMode.Normal && this.yawStep.isOpen()
      )
   );
   private final BooleanSetting checkFov = this.add(
      new BooleanSetting(
         "OnlyLooking", true, () -> this.page.getValue() == AuraPlus.Page.Rotate && this.rotateMode.getValue() == AuraPlus.RotateMode.Normal && this.yawStep.isOpen()
      )
   );
   private final SliderSetting fov = this.add(
      new SliderSetting(
         "Fov",
         20.0,
         0.0,
         360.0,
         0.1,
         () -> this.checkFov.getValue() && this.page.getValue() == AuraPlus.Page.Rotate && this.rotateMode.getValue() == AuraPlus.RotateMode.Normal && this.yawStep.isOpen()
      )
   );
   private final SliderSetting priority = this.add(
      new SliderSetting(
         "Priority", 10, 0, 100, () -> this.page.getValue() == AuraPlus.Page.Rotate && this.rotateMode.getValue() == AuraPlus.RotateMode.Normal && this.yawStep.isOpen()
      )
   );
   private final Timer tick = new Timer();
   public Vec3 directionVec = null;
   private int silentWeaponSlot = -1;

   public AuraPlus() {
      super("Aura+", Module.Category.Combat);
      this.setChinese("杀戮光环+");
      INSTANCE = this;
   }

   public boolean shouldFakeBlock() {
      return this.isOn() && this.fakeBlock.getValue() && target != null;
   }

   public AuraPlus.FakeBlockMode getFakeBlockMode() {
      return this.fakeBlockMode.getValue();
   }

   public int getFakeBlockSpeed() {
      return this.fakeBlockSpeed.getValueInt();
   }

   private int findSilentWeaponSlot(Entity currentTarget) {
      int maceSlot = this.findMaceSlot(currentTarget);
      if (maceSlot != -1) {
         return maceSlot;
      }

      for (int i = 0; i < 9; i++) {
         Item item = mc.player.getInventory().getItem(i).getItem();
         switch ((AuraPlus.SilentWeapon)this.silentWeapon.getValue()) {
            case Sword:
               if (item.builtInRegistryHolder().is(ItemTags.SWORDS)) {
                  return i;
               }
               break;
            case Axe:
               if (item instanceof AxeItem) {
                  return i;
               }
               break;
            case Mace:
               if (item instanceof MaceItem) {
                  return i;
               }
               break;
            case Any:
               if (item.builtInRegistryHolder().is(ItemTags.SWORDS) || item instanceof AxeItem || item instanceof MaceItem) {
                  return i;
               }
         }
      }

      return -1;
   }

   private int findMaceSlot(Entity currentTarget) {
      if (!this.maceAura.getValue()) {
         return -1;
      }

      double fallDist = mc.player.fallDistance;
      if (fallDist > 1.5) {
         int maceSlot = this.findHotbarSlotByClass(MaceItem.class);
         if (maceSlot != -1) {
            double damage = this.computeMaceDamage(fallDist, mc.player.getInventory().getItem(maceSlot));
            if (damage >= this.minBonusDamage.getValueFloat()) {
               return maceSlot;
            }
         }
      }

      if (this.maceBreach.getValue() && currentTarget instanceof LivingEntity && ((LivingEntity)currentTarget).getArmorValue() > 0) {
         int maceSlot = this.findHotbarSlotByClass(MaceItem.class);
         if (maceSlot != -1 && this.getEnchantmentLevel(mc.player.getInventory().getItem(maceSlot), "breach") > 0) {
            return maceSlot;
         }
      }

      return -1;
   }

   private int findHotbarSlotByClass(Class<? extends Item> itemClass) {
      for (int i = 0; i < 9; i++) {
         if (itemClass.isInstance(mc.player.getInventory().getItem(i).getItem())) {
            return i;
         }
      }

      return -1;
   }

   private int getEnchantmentLevel(ItemStack stack, String enchantName) {
      ItemEnchantments enchants = (ItemEnchantments)stack.get(DataComponents.ENCHANTMENTS);
      if (enchants != null) {
         for (Holder<Enchantment> entry : enchants.keySet()) {
            if (entry.unwrapKey().isPresent() && ((ResourceKey)entry.unwrapKey().get()).identifier().getPath().contains(enchantName)) {
               return enchants.getLevel(entry);
            }
         }
      }

      return 0;
   }

   private float computeMaceDamage(double fallDistance, ItemStack itemStack) {
      int densityLevel = this.getEnchantmentLevel(itemStack, "density");
      int h = (int)Math.floor(Math.max(0.0, fallDistance));
      float i = h <= 3.0F
         ? 4.0F * h
         : (
            h <= 8.0F
               ? 12.0F + 2.0F * (h - 3.0F)
               : 22.0F + h - 8.0F
         );
      float damage = 6.0F + i;
      if (densityLevel > 0) {
         damage += 0.5F * densityLevel * h;
      }

      return damage;
   }

   private float getSlotAttackSpeed(int slot) {
      ItemStack stack = mc.player.getInventory().getItem(slot);
      double baseSpeed = 4.0;
      if (stack.isEmpty()) {
         return (float)baseSpeed;
      }

      ItemAttributeModifiers modifiers = (ItemAttributeModifiers)stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
      if (modifiers != null) {
         for (Entry entry : modifiers.modifiers()) {
            if (entry.attribute().value() == Attributes.ATTACK_SPEED.value()) {
               switch (entry.modifier().operation()) {
                  case ADD_VALUE:
                     baseSpeed += entry.modifier().amount();
                     break;
                  case ADD_MULTIPLIED_BASE:
                     baseSpeed += baseSpeed * entry.modifier().amount();
                     break;
                  case ADD_MULTIPLIED_TOTAL:
                     baseSpeed *= 1.0 + entry.modifier().amount();
               }
            }
         }
      }

      return (float)baseSpeed;
   }

   private float toCooldownTicks(float attackSpeed) {
      return (float)(1.0 / attackSpeed * 20.0);
   }

   private float getEffectiveCooldownPerTick() {
      if (this.switchMode.getValue() == AuraPlus.SwitchMode.Silent && this.silentWeaponSlot != -1) {
         float weaponSpeed = this.getSlotAttackSpeed(this.silentWeaponSlot);
         return this.toCooldownTicks(weaponSpeed);
      } else {
         return getAttackCooldownProgressPerTick();
      }
   }

   private void silentAttack(Entity attackTarget) {
      int originalSlot = mc.player.getInventory().getSelectedSlot();
      int weaponSlot = this.silentWeaponSlot;
      if (weaponSlot != -1) {
         if (weaponSlot == originalSlot) {
            this.performAttack(attackTarget);
         } else {
            mc.getConnection().send(new ServerboundSetCarriedItemPacket(weaponSlot));
            this.performAttack(attackTarget);
            mc.getConnection().send(new ServerboundSetCarriedItemPacket(originalSlot));
         }
      }
   }

   private void performAttack(Entity attackTarget) {
      mc.getConnection().send(EntityPackets.attack(attackTarget, mc.player.isShiftKeyDown()));
      mc.player.resetAttackStrengthTicker();
      EntityUtil.swingHand(InteractionHand.MAIN_HAND, this.swingMode.getValue());
   }

   public static void doRender(PoseStack stack, float partialTicks, Entity entity, Color color, Color outlineColor, AuraPlus.TargetESP mode) {
      switch (mode) {
         case Fill:
            Render3DUtil.draw3DBox(
               stack,
               ((IEntity)entity)
                  .getDimensions()
                  .makeBoundingBox(
                     new Vec3(
                        MathUtil.interpolate(entity.xOld, entity.getX(), partialTicks),
                        MathUtil.interpolate(entity.yOld, entity.getY(), partialTicks),
                        MathUtil.interpolate(entity.zOld, entity.getZ(), partialTicks)
                     )
                  )
                  .inflate(0.0, 0.1, 0.0),
               color,
               outlineColor,
               false,
               true
            );
            break;
         case Box:
            Render3DUtil.draw3DBox(
               stack,
               ((IEntity)entity)
                  .getDimensions()
                  .makeBoundingBox(
                     new Vec3(
                        MathUtil.interpolate(entity.xOld, entity.getX(), partialTicks),
                        MathUtil.interpolate(entity.yOld, entity.getY(), partialTicks),
                        MathUtil.interpolate(entity.zOld, entity.getZ(), partialTicks)
                     )
                  )
                  .inflate(0.0, 0.1, 0.0),
               color,
               outlineColor,
               true,
               true
            );
            break;
         case Jello:
            JelloUtil.drawJello(stack, entity, color);
            break;
         case ThunderHack:
            Render3DUtil.drawTargetEsp(stack, target, color);
      }
   }

   private static float[] computeRotations(Vec3 fromEye, Vec3 to) {
      double dx = to.x - fromEye.x;
      double dy = to.y - fromEye.y;
      double dz = to.z - fromEye.z;
      float yaw = (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
      return new float[]{yaw, Math.max(-90.0F, Math.min(90.0F, pitch))};
   }

   public static float getAttackCooldownProgressPerTick() {
      return (float)(
         1.0 / mc.player.getAttributeValue(Attributes.ATTACK_SPEED) * 20.0
      );
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      if (target != null) {
         this.doRender(matrixStack, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true), target, this.mode.getValue());
      }
   }

   public void doRender(PoseStack stack, float partialTicks, Entity entity, AuraPlus.TargetESP mode) {
      switch (mode) {
         case Fill:
            Render3DUtil.draw3DBox(
               stack,
               ((IEntity)entity)
                  .getDimensions()
                  .makeBoundingBox(
                     new Vec3(
                        MathUtil.interpolate(entity.xOld, entity.getX(), partialTicks),
                        MathUtil.interpolate(entity.yOld, entity.getY(), partialTicks),
                        MathUtil.interpolate(entity.zOld, entity.getZ(), partialTicks)
                     )
                  )
                  .inflate(0.0, 0.1, 0.0),
               ColorUtil.fadeColor(this.color.getValue(), this.hitColor.getValue(), this.animation.get(0.0, this.animationTime.getValueInt(), this.ease.getValue())),
               ColorUtil.fadeColor(this.outlineColor.getValue(), this.hitOutlineColor.getValue(), this.animation.get(0.0, this.animationTime.getValueInt(), this.ease.getValue())),
               false,
               true
            );
            break;
         case Box:
            Render3DUtil.draw3DBox(
               stack,
               ((IEntity)entity)
                  .getDimensions()
                  .makeBoundingBox(
                     new Vec3(
                        MathUtil.interpolate(entity.xOld, entity.getX(), partialTicks),
                        MathUtil.interpolate(entity.yOld, entity.getY(), partialTicks),
                        MathUtil.interpolate(entity.zOld, entity.getZ(), partialTicks)
                     )
                  )
                  .inflate(0.0, 0.1, 0.0),
               ColorUtil.fadeColor(this.color.getValue(), this.hitColor.getValue(), this.animation.get(0.0, this.animationTime.getValueInt(), this.ease.getValue())),
               ColorUtil.fadeColor(this.outlineColor.getValue(), this.hitOutlineColor.getValue(), this.animation.get(0.0, this.animationTime.getValueInt(), this.ease.getValue())),
               true,
               true
            );
            break;
         case Jello:
            JelloUtil.drawJello(stack, entity, this.color.getValue());
            break;
         case ThunderHack:
            Render3DUtil.drawTargetEsp(stack, target, this.color.getValue());
      }
   }

   @Override
   public String getInfo() {
      return target == null ? null : target.getName().getString();
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!nullCheck() && (!this.timing.is(Timing.Pre) || !event.isPost()) && (!this.timing.is(Timing.Post) || !event.isPre())) {
         boolean isSilent = this.switchMode.getValue() == AuraPlus.SwitchMode.Silent;
         if (!isSilent && this.weaponOnly.getValue() && !EntityUtil.isHoldingWeapon(mc.player) && this.findMaceSlot(null) == -1) {
            target = null;
            return;
         }

         if (isSilent && this.silentEatPause.getValue() && mc.player.isUsingItem()) {
            target = null;
            return;
         }

         target = this.getTarget(this.range.getValueFloat());
         boolean inRange = true;
         if (target == null) {
            target = this.getTarget(this.targetRange.getValueFloat());
            inRange = false;
         }

         if (target != null) {
            if (isSilent) {
               this.silentWeaponSlot = this.findSilentWeaponSlot(target);
               if (this.silentWeaponSlot == -1) {
                  target = null;
                  return;
               }
            }

            if (inRange) {
               this.tryAttack();
            }
         }
      }
   }

   @EventListener
   public void onRotate(RotationEvent event) {
      if (target != null && this.rotate.getValue() && this.rotateMode.getValue() == AuraPlus.RotateMode.Normal && this.isYawStepAllowed()) {
         this.directionVec = this.getHitPoint(target);
         event.setTarget(this.directionVec, this.steps.getValueFloat(), this.priority.getValueFloat());
      }
   }

   @EventListener
   public void onPacket(PacketEvent.Send event) {
      if (this.reset.getValue()) {
         Packet<?> packet = event.getPacket();
         if (packet instanceof ServerboundSwingPacket || packet instanceof ServerboundAttackPacket) {
            this.tick.reset();
         }
      }
   }

   private boolean canAttack() {
      if (Blink.INSTANCE.isOn() && Blink.INSTANCE.pauseModule.getValue()) {
         return false;
      } else {
         int at = (int)(this.tick.getMs() / 50L);
         at = (int)(at * FlowerClient.SERVER.getTPSFactor());
         float cooldownPerTick = this.getEffectiveCooldownPerTick();
         if (!(Math.max(at / cooldownPerTick, 0.0F) >= this.cooldown.getValue())) {
            return false;
         } else if (this.maxCPS.getValue() > 0.0
            && this.tick.getMs() < (long)(1000.0 / this.maxCPS.getValue())) {
            return false;
         } else {
            return target instanceof LivingEntity entity && entity.hurtTime > this.hurtTime.getValue()
               ? false
               : this.switchMode.getValue() == AuraPlus.SwitchMode.Silent || this.whileEating.getValue() || !mc.player.isUsingItem();
         }
      }
   }

   private void tryAttack() {
      if (this.canAttack()) {
         Vec3 hitVec = this.getHitPoint(target);
         if (this.rotate.getValue() && this.rotateMode.getValue() == AuraPlus.RotateMode.Normal && !this.faceVector(hitVec)) {
            return;
         }

         this.animation.to = 1.0;
         this.animation.from = 1.0;
         boolean isSilent = this.switchMode.getValue() == AuraPlus.SwitchMode.Silent;
         if (!isSilent) {
            int maceSlot = this.findMaceSlot(target);
            if (maceSlot != -1 && mc.player.getInventory().getSelectedSlot() != maceSlot) {
               mc.player.getInventory().setSelectedSlot(maceSlot);
            }
         }

         if (this.rotate.getValue() && this.rotateMode.getValue() == AuraPlus.RotateMode.C06) {
            float[] rp = computeRotations(mc.player.getEyePosition(), hitVec);
            mc.getConnection()
               .send(new PosRot(mc.player.getX(), mc.player.getY(), mc.player.getZ(), rp[0], rp[1], mc.player.onGround(), mc.player.horizontalCollision));
            if (isSilent) {
               this.silentAttack(target);
            } else {
               this.performAttack(target);
            }

            mc.getConnection()
               .send(
                  new PosRot(
                     mc.player.getX(),
                     mc.player.getY(),
                     mc.player.getZ(),
                     mc.player.getYRot(),
                     mc.player.getXRot(),
                     mc.player.onGround(),
                     mc.player.horizontalCollision
                  )
               );
         } else if (isSilent) {
            this.silentAttack(target);
         } else {
            this.performAttack(target);
         }

         this.tick.reset();
         if (this.rotate.getValue() && this.rotateMode.getValue() == AuraPlus.RotateMode.Normal && !this.isYawStepAllowed()) {
            FlowerClient.ROTATION.snapBack();
         }
      }
   }

   private Vec3 getHitPoint(Entity entity) {
      return MathUtil.getClosestPointToBox(mc.player.getEyePosition(), entity.getBoundingBox());
   }

   private boolean isYawStepAllowed() {
      return this.whenElytra.getValue() || !mc.player.isFallFlying() && (!ElytraFlight.INSTANCE.isOn() || !ElytraFlight.INSTANCE.isFallFlying())
         ? this.yawStep.getValue() && !Velocity.INSTANCE.noRotation()
         : false;
   }

   public boolean faceVector(Vec3 directionVec) {
      if (!this.isYawStepAllowed()) {
         FlowerClient.ROTATION.lookAt(directionVec);
         return true;
      } else {
         this.directionVec = directionVec;
         return FlowerClient.ROTATION.inFov(directionVec, this.fov.getValueFloat()) || !this.checkFov.getValue();
      }
   }

   public Entity getTarget(double range) {
      Entity target = null;
      double distance = range;
      double maxHealth = 36.0;

      for (Entity entity : TargetPriority.ordered(FlowerClient.THREAD.getEntities())) {
         if (this.shouldTarget(entity)) {
            Vec3 hitVec = this.getHitPoint(entity);
            if (!(mc.player.getEyePosition().distanceTo(hitVec) > range)
               && (mc.player.hasLineOfSight(entity) || !(mc.player.getEyePosition().distanceTo(hitVec) > this.wallRange.getValue()))
               && CombatUtil.isValid(entity)
               && TargetPriority.compare(entity, target) <= 0) {
               if (target == null) {
                  target = entity;
                  distance = mc.player.getEyePosition().distanceTo(hitVec);
                  maxHealth = EntityUtil.getHealth(entity);
               } else {
                  if (this.armorLow.getValue() && entity instanceof Player && EntityUtil.isArmorLow((Player)entity, 10)) {
                     target = entity;
                     break;
                  }

                  if (this.targetMode.getValue() == AuraPlus.TargetMode.HEALTH && EntityUtil.getHealth(entity) < maxHealth) {
                     target = entity;
                     maxHealth = EntityUtil.getHealth(entity);
                  } else if (this.targetMode.getValue() == AuraPlus.TargetMode.DISTANCE && mc.player.getEyePosition().distanceTo(hitVec) < distance) {
                     target = entity;
                     distance = mc.player.getEyePosition().distanceTo(hitVec);
                  }
               }
            }
         }
      }

      return target;
   }

   private boolean shouldTarget(Entity entity) {
      if (FakePlayer.isFakePlayer(entity)) {
         return false;
      } else if (entity instanceof Slime) {
         return this.Slimes.getValue();
      } else if (entity instanceof Player player) {
         return !this.Players.getValue() ? false : !Evelyn.client.mod.modules.impl.misc.IRC.shouldProtectIrcUser(player.getGameProfile().name());
      } else if (entity instanceof Villager || entity instanceof WanderingTrader) {
         return this.Villagers.getValue();
      } else if (entity instanceof Animal) {
         return this.Animals.getValue();
      } else {
         return entity instanceof Mob ? this.Mobs.getValue() : false;
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "AuraPlus";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.page == setting) {
         return "page";
      } else if (this.range == setting) {
         return "range";
      } else if (this.targetRange == setting) {
         return "targetRange";
      } else if (this.cooldownMode == setting) {
         return "cooldownMode";
      } else if (this.reset == setting) {
         return "reset";
      } else if (this.swingMode == setting) {
         return "swingMode";
      } else if (this.hurtTime == setting) {
         return "hurtTime";
      } else if (this.cooldown == setting) {
         return "cooldown";
      } else if (this.maxCPS == setting) {
         return "maxCPS";
      } else if (this.wallRange == setting) {
         return "wallRange";
      } else if (this.whileEating == setting) {
         return "whileEating";
      } else if (this.switchMode == setting) {
         return "switchMode";
      } else if (this.weaponOnly == setting) {
         return "weaponOnly";
      } else if (this.silentWeapon == setting) {
         return "silentWeapon";
      } else if (this.silentEatPause == setting) {
         return "silentEatPause";
      } else if (this.maceAura == setting) {
         return "maceAura";
      } else if (this.minBonusDamage == setting) {
         return "minBonusDamage";
      } else if (this.maceBreach == setting) {
         return "maceBreach";
      } else if (this.timing == setting) {
         return "timing";
      } else if (this.Players == setting) {
         return "Players";
      } else if (this.armorLow == setting) {
         return "armorLow";
      } else if (this.Mobs == setting) {
         return "Mobs";
      } else if (this.Animals == setting) {
         return "Animals";
      } else if (this.Villagers == setting) {
         return "Villagers";
      } else if (this.Slimes == setting) {
         return "Slimes";
      } else if (this.targetMode == setting) {
         return "targetMode";
      } else if (this.mode == setting) {
         return "mode";
      } else if (this.animationTime == setting) {
         return "animationTime";
      } else if (this.ease == setting) {
         return "ease";
      } else if (this.color == setting) {
         return "color";
      } else if (this.outlineColor == setting) {
         return "outlineColor";
      } else if (this.hitColor == setting) {
         return "hitColor";
      } else if (this.hitOutlineColor == setting) {
         return "hitOutlineColor";
      } else if (this.fakeBlock == setting) {
         return "fakeBlock";
      } else if (this.fakeBlockMode == setting) {
         return "fakeBlockMode";
      } else if (this.fakeBlockSpeed == setting) {
         return "fakeBlockSpeed";
      } else if (this.rotate == setting) {
         return "rotate";
      } else if (this.rotateMode == setting) {
         return "rotateMode";
      } else if (this.yawStep == setting) {
         return "yawStep";
      } else if (this.whenElytra == setting) {
         return "whenElytra";
      } else if (this.steps == setting) {
         return "steps";
      } else if (this.checkFov == setting) {
         return "checkFov";
      } else if (this.fov == setting) {
         return "fov";
      } else {
         return this.priority == setting ? "priority" : super.flowerConfigSettingFieldId(setting);
      }
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      LivingEntity target2 = FlowerPortRuntime.validTarget(target);
      return target2 != null ? target2 : super.evelyn$runtimeTarget();
   }

   public enum Cooldown {
      Vanilla,
      Delay;
   }

   public enum FakeBlockMode {
      Style_1_7,
      SideDown,
      WindMill,
      Smooth,
      Naven,
      Push;
   }

   public enum Mode {
      Mace,
      Axe,
      Sword;
   }

   public enum Page {
      General,
      Rotate,
      Target,
      Render;
   }

   private enum RotateMode {
      Normal,
      C06;
   }

   public enum SilentWeapon {
      Sword,
      Axe,
      Mace,
      Any;
   }

   public enum SwitchMode {
      None,
      Silent;
   }

   public enum TargetESP {
      Fill,
      Box,
      Jello,
      ThunderHack,
      None;
   }

   private enum TargetMode {
      DISTANCE,
      HEALTH;
   }
}

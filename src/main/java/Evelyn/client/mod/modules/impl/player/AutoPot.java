package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.RotationEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.AutoPotRefreshTiming;
import Evelyn.client.api.utils.player.ClientMessage;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.InventoryView;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.api.utils.player.PacketInput;
import Evelyn.client.api.utils.world.BlockPosX;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.phys.Vec3;

public class AutoPot extends Module {
   public static AutoPot INSTANCE;
   private final BooleanSetting debug = this.add(new BooleanSetting("Debug", false));
   private String text3 = "";
   private final SliderSetting delay = this.add(
      new SliderSetting(
            "Delay",
            5.0,
            0.0,
            10.0,
            0.1
         )
         .setSuffix("s")
   );
   private final BooleanSetting speed = this.add(new BooleanSetting("Speed", false));
   private final BooleanSetting resistance = this.add(new BooleanSetting("Resistance", false));
   private final BooleanSetting strength = this.add(new BooleanSetting("Strength", false));
   private final BooleanSetting slowFalling = this.add(new BooleanSetting("SlowFalling", false));
   private final SliderSetting frontTick;
   private final BooleanSetting usingPause;
   private final BooleanSetting onlyGround;
   private final BooleanSetting inventory;
   private final BooleanSetting checkPlayer;
   private final SliderSetting playerRange;
   private final BooleanSetting emergencyPot;
   private final SliderSetting emergencyHealth;
   public final BooleanSetting rotateDown;
   private final SliderSetting steps;
   private final SliderSetting priority;
   private final BooleanSetting packetSneak;
   private final SliderSetting preSneakTicks;
   private final SliderSetting postSneakTicks;
   private final BindSetting speedKey;
   private final BindSetting strengthKey;
   private final BindSetting resistanceKey;
   private final Timer timer;
   private boolean y;
   private boolean z;
   private boolean A;
   private boolean B;
   public Vec3 directionVec;
   private MobEffect effect3;
   private int D;
   private int E;
   private boolean F;
   private final Timer timer2;
   private final Timer timer3;
   private final Timer timer4;
   private final Timer timer5;
   private static final long K = 18000L;
   private static final long L = 85000L;
   private static final long M = 55000L;
   private static final long N = 85000L;
   private float O;
   private final Timer timer6;
   private final AutoPotRefreshTiming autoPotRefreshTiming = new AutoPotRefreshTiming(this);

   private boolean a() {
      return FlowerClient.TIMER.get() > 1.05F;
   }

   public AutoPot() {
      super("AutoPot", Module.Category.Player);
      this.frontTick = this.add(
         new SliderSetting(
               "FrontTick",
               20.0,
               1.0,
               100.0,
               1.0
            )
            .setSuffix("ticks")
      );
      this.usingPause = this.add(new BooleanSetting("UsingPause", true));
      this.onlyGround = this.add(new BooleanSetting("OnlyGround", false));
      this.inventory = this.add(new BooleanSetting("InventorySwap", true));
      this.checkPlayer = this.add(new BooleanSetting("CheckPlayer", false));
      this.playerRange = this.add(
         new SliderSetting(
               "Range",
               10.0,
               1.0,
               50.0,
               1.0
            )
            .setSuffix("m")
      );
      this.emergencyPot = this.add(new BooleanSetting("EmergencyPot", true).setParent());
      this.emergencyHealth = this.add(
         new SliderSetting(
               "EmergencyHP",
               6.0,
               1.0,
               19.0,
               0.5,
               () -> this.emergencyPot.isOpen()
            )
            .setSuffix("HP")
      );
      this.rotateDown = this.add(new BooleanSetting("RotateDown", true)).setParent();
      this.steps = this.add(
         new SliderSetting(
            "Steps",
            0.61,
            0.0,
            1.0,
            0.01,
            () -> this.rotateDown.isOpen()
         )
      );
      this.priority = this.add(new SliderSetting("Priority", 100, 0, 100, () -> this.rotateDown.isOpen()));
      this.packetSneak = this.add(new BooleanSetting("PacketSneak", true).setParent());
      this.preSneakTicks = this.add(
         new SliderSetting(
               "PreSneakTicks",
               2.0,
               1.0,
               10.0,
               1.0,
               () -> this.packetSneak.isOpen()
            )
            .setSuffix("ticks")
      );
      this.postSneakTicks = this.add(
         new SliderSetting(
               "PostSneakTicks",
               5.0,
               1.0,
               20.0,
               1.0,
               () -> this.packetSneak.isOpen()
            )
            .setSuffix("ticks")
      );
      this.speedKey = this.add(new BindSetting("SpeedKey", -1));
      this.strengthKey = this.add(new BindSetting("StrengthKey", -1));
      this.resistanceKey = this.add(new BindSetting("ResistanceKey", -1));
      this.timer = new Timer();
      this.y = false;
      this.directionVec = null;
      this.effect3 = null;
      this.D = 0;
      this.E = 0;
      this.F = false;
      this.timer2 = new Timer();
      this.timer3 = new Timer();
      this.timer4 = new Timer();
      this.timer5 = new Timer();
      this.O = 20.0F;
      this.timer6 = new Timer();
      this.setChinese("自动药水");
      INSTANCE = this;
      FlowerClient.EVENT_BUS.subscribe(new AutoPot.AutoPotTick());
   }

   private void a(String text) {
      if (this.debug.getValue() && mc.player != null) {
         ClientMessage.display(Component.literal("§8[§bAutoPot-Action§8] §f" + text), false);
      }
   }

   private void a(String text, String text2) {
      if (this.debug.getValue() && mc.player != null && !text.equals(this.text3)) {
         ClientMessage.display(Component.literal("§8[§6AutoPot-Check§8] §7" + text2), false);
         this.text3 = text;
      }
   }

   private float a(float var1) {
      return var1 * FlowerClient.TIMER.get();
   }

   public boolean isPausing() {
      if (this.isOff() || mc.player == null) {
         return false;
      }

      if (!this.y && !this.z && !this.A && !this.B && this.effect3 == null) {
         if (!this.timer.passedMs(this.delay.getValue() * 1000.0 - 100.0)) {
            return false;
         }

         if (this.inventory.getValue() && !EntityUtil.inInventory()) {
            return false;
         }

         if (this.onlyGround.getValue()
            && !mc.player.onGround()
            && !FlowerClient.PLAYER.isInWeb(mc.player)
            && mc.level
               .isEmptyBlock(
                  new BlockPosX(
                     mc.player.position().add(0.0, -1.0, 0.0)
                  )
               )) {
            return false;
         }

         if (this.checkPlayer.getValue() && !this.b()) {
            return false;
         }

         if (this.resistance.getValue()
            && (
               !AutoPotRefreshTiming.hasEffectForRefresh(mc.player, MobEffects.RESISTANCE, this.autoPotRefreshTiming)
                  || mc.player.getEffect(MobEffects.RESISTANCE).getAmplifier() < 2
                  || !this.a() && mc.player.getEffect(MobEffects.RESISTANCE).getDuration() <= 2.0F
            )
            && this.checkThrow((MobEffect)MobEffects.RESISTANCE.value())) {
            return true;
         }

         if (this.speed.getValue()
            && (
               !AutoPotRefreshTiming.hasEffectForRefresh(mc.player, MobEffects.SPEED, this.autoPotRefreshTiming)
                  || !this.a() && mc.player.getEffect(MobEffects.SPEED).getDuration() <= 2.0F
            )
            && this.checkThrow((MobEffect)MobEffects.SPEED.value())) {
            return true;
         }

         if (this.strength.getValue()
            && (
               !AutoPotRefreshTiming.hasEffectForRefresh(mc.player, MobEffects.STRENGTH, this.autoPotRefreshTiming)
                  || !this.a() && mc.player.getEffect(MobEffects.STRENGTH).getDuration() <= 2.0F
            )
            && this.checkThrow((MobEffect)MobEffects.STRENGTH.value())) {
            return true;
         }

         if (this.slowFalling.getValue()
            && (
               !AutoPotRefreshTiming.hasEffectForRefresh(mc.player, MobEffects.SLOW_FALLING, this.autoPotRefreshTiming)
                  || !this.a() && mc.player.getEffect(MobEffects.SLOW_FALLING).getDuration() <= 2.0F
            )
            && this.checkThrow((MobEffect)MobEffects.SLOW_FALLING.value())) {
            return true;
         }

         MobEffectInstance effect2 = mc.player.getEffect(MobEffects.RESISTANCE);
         MobEffectInstance effect = mc.player.getEffect(MobEffects.SLOWNESS);
         int var3 = effect2 != null ? effect2.getDuration() : 0;
         int var4 = effect != null ? effect.getDuration() : 0;
         return effect2 != null && effect != null
            ? !this.a()
               && var3 > 0
               && var4 > 0
               && (var3 <= (float)this.frontTick.getValue() + 2.0F || var4 <= (float)this.frontTick.getValue() + 2.0F)
               && this.checkThrow((MobEffect)MobEffects.RESISTANCE.value())
            : effect2 == null && effect == null && this.checkThrow((MobEffect)MobEffects.RESISTANCE.value());
      } else {
         return true;
      }
   }

   public boolean isActivelyThrowing() {
      return this.y || this.z || this.A || this.B || this.effect3 != null;
   }

   public static int findPotionInventorySlot(MobEffect effect2) {
      for (int index = 35; index >= 0; index--) {
         ItemStack stack = mc.player.getInventory().getItem(index);
         if (Item.getId(stack.getItem()) == Item.getId(Items.SPLASH_POTION)) {
            PotionContents potionContents = (PotionContents)stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);

            for (MobEffectInstance effect : potionContents.getAllEffects()) {
               if (effect.getEffect().value() == effect2) {
                  return index < 9 ? index + 36 : index;
               }
            }
         }
      }

      return -1;
   }

   @EventListener
   public void RotateEvent(RotationEvent event) {
      if (this.rotateDown.getValue() && this.directionVec != null) {
         event.setTarget(this.directionVec, this.steps.getValueFloat(), this.priority.getValueFloat());
      }
   }

   public static int findPotion(MobEffect effect) {
      for (int index = 0; index < 9; index++) {
         ItemStack stack = mc.player.getInventory().getItem(index);
         if (Item.getId(stack.getItem()) == Item.getId(Items.SPLASH_POTION)) {
            PotionContents potionContents = (PotionContents)stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);

            for (MobEffectInstance effect2 : potionContents.getAllEffects()) {
               if (effect2.getEffect().value() == effect) {
                  return index;
               }
            }
         }
      }

      return -1;
   }

   @Override
   public void onDisable() {
      if (this.F && mc.player != null) {
         mc.getConnection().send(new ServerboundPlayerInputPacket(PacketInput.withSneak(mc.player.input.keyPresses, false)));
         this.a("模块关闭，释放下蹲状态");
         this.F = false;
      }

      this.effect3 = null;
      this.D = 0;
      this.E = 0;
      this.y = false;
      this.text3 = "";
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      this.y = false;
      if (this.emergencyPot.getValue() && this.emergencyPot.isOpen() && mc.player != null) {
         float var3 = mc.player.getHealth();
         float var4 = this.O - var3;
         if (var4 >= this.emergencyHealth.getValue() && this.timer6.passedMs(100.0)) {
            boolean var5 = false;

            for (ItemStack stack : InventoryView.armor(mc.player)) {
               if (stack != null && !stack.isEmpty()) {
                  var5 = true;
                  break;
               }
            }

            if (var5) {
               this.a("§c急救触发: 掉血 " + String.format("%.1f", var4) + " HP, 立即喷药!");
               this.timer6.reset();
               if (this.checkThrow((MobEffect)MobEffects.RESISTANCE.value())) {
                  this.throwPotion((MobEffect)MobEffects.RESISTANCE.value());
                  this.timer2.reset();
               }
            }
         }

         this.O = var3;
      }

      if (this.E > 0) {
         this.E--;
         this.y = true;
         if (this.E <= 0 && this.F) {
            if (!mc.options.keyShift.isDown()) {
               mc.getConnection().send(new ServerboundPlayerInputPacket(PacketInput.withSneak(mc.player.input.keyPresses, false)));
               this.a("后摇结束，发送取消下蹲包");
            }

            this.F = false;
         }
      }

      if (this.effect3 != null) {
         this.y = true;
         if (this.D > 0) {
            this.D--;
         }

         if (this.D <= 0) {
            this.a("前摇结束，开始执行投掷");
            this.a(this.effect3);
            this.effect3 = null;
            if (this.packetSneak.getValue()) {
               this.E = this.postSneakTicks.getValueInt();
            }
         }
      } else {
         boolean resistance2 = this.resistance.getValue()
            && (
               !AutoPotRefreshTiming.hasEffectForRefresh(mc.player, MobEffects.RESISTANCE, this.autoPotRefreshTiming)
                  || mc.player.getEffect(MobEffects.RESISTANCE).getAmplifier() < 2
            );
         boolean speed2 = this.speed.getValue() && !AutoPotRefreshTiming.hasEffectForRefresh(mc.player, MobEffects.SPEED, this.autoPotRefreshTiming);
         boolean strength2 = this.strength.getValue() && !AutoPotRefreshTiming.hasEffectForRefresh(mc.player, MobEffects.STRENGTH, this.autoPotRefreshTiming);
         boolean slowFalling2 = this.slowFalling.getValue() && !AutoPotRefreshTiming.hasEffectForRefresh(mc.player, MobEffects.SLOW_FALLING, this.autoPotRefreshTiming);
         boolean var15 = false;
         MobEffectInstance effect2 = mc.player.getEffect(MobEffects.RESISTANCE);
         MobEffectInstance effect = mc.player.getEffect(MobEffects.SLOWNESS);
         if (effect2 != null && effect != null) {
            int var10 = effect2.getDuration();
            int var11 = effect.getDuration();
            if (!this.a() && var10 > 0 && var11 > 0 && (var10 <= this.frontTick.getValueFloat() || var11 <= this.frontTick.getValueFloat())) {
               var15 = true;
            }
         } else if (effect2 == null && effect == null) {
            var15 = true;
         }

         if (!resistance2 && !speed2 && !strength2 && !slowFalling2 && !var15) {
            this.a("Standby", "待机状态: 状态良好，无需补药");
         } else if (this.inventory.getValue() && !EntityUtil.inInventory()) {
            this.a("Global_InvCheck", "全局拦截: 必须处于背包界面外 (inInventory=false)");
         } else if (!this.timer.passedMs(this.delay.getValue() * 1000.0)) {
            this.a("Global_Delay", String.format("全局拦截: 扔药CD冷却中 (设置: %.1fs)", this.delay.getValue()));
         } else if (this.onlyGround.getValue()
            && !mc.player.onGround()
            && !FlowerClient.PLAYER.isInWeb(mc.player)
            && mc.level
               .isEmptyBlock(
                  new BlockPosX(
                     mc.player.position().add(0.0, -1.0, 0.0)
                  )
               )) {
            this.a("Global_Ground", "全局拦截: OnlyGround已开启，但你目前在空中");
         } else if ((!resistance2 || !this.a((MobEffect)MobEffects.RESISTANCE.value(), "抗性"))
            && (!speed2 || !this.a((MobEffect)MobEffects.SPEED.value(), "速度"))
            && (!strength2 || !this.a((MobEffect)MobEffects.STRENGTH.value(), "力量"))
            && (!slowFalling2 || !this.a((MobEffect)MobEffects.SLOW_FALLING.value(), "缓降"))
            && var15
            && !this.a((MobEffect)MobEffects.RESISTANCE.value(), "抗性(连招补药)")) {
         }
      }
   }

   private boolean a(MobEffect effect, String text) {
      if (this.checkThrow(effect)) {
         if (this.checkPlayer.getValue() && !this.b()) {
            this.a("Pause_NoPlayer_" + text, "内部拦截 [" + text + "]: CheckPlayer开启，但周围范围(" + this.playerRange.getValue() + "m)内无敌人");
            return false;
         } else {
            this.a("Action_Prepare_" + text, "条件全满足，准备投掷: [" + text + "]");
            this.prepareThrow(effect);
            return true;
         }
      } else {
         if (this.usingPause.getValue() && mc.player.isUsingItem()) {
            this.a("Pause_Eating_" + text, "内部拦截 [" + text + "]: UsingPause开启，且玩家正在使用物品(如吃苹果)");
         } else {
            this.a("Pause_NotFound_" + text, "内部拦截 [" + text + "]: 背包或快捷栏内【未找到】该药水");
         }

         return false;
      }
   }

   public void prepareThrow(MobEffect effect) {
      if (this.packetSneak.getValue()) {
         if (!this.F && !mc.player.isShiftKeyDown()) {
            mc.getConnection().send(new ServerboundPlayerInputPacket(PacketInput.withSneak(mc.player.input.keyPresses, true)));
            this.a("发送下蹲包，开始进入前摇 (" + this.preSneakTicks.getValueInt() + " ticks)...");
            this.F = true;
         }

         this.effect3 = effect;
         this.D = this.preSneakTicks.getValueInt();
         this.y = true;
      } else {
         this.a("未开启PacketSneak，无前摇直接投掷！");
         this.a(effect);
      }
   }

   public void throwPotion(MobEffect effect) {
      this.prepareThrow(effect);
   }

   private void a(MobEffect effect) {
      int var3 = mc.player.getInventory().getSelectedSlot();
      int var2;
      if (this.inventory.getValue() && (var2 = findPotionInventorySlot(effect)) != -1) {
         this.a("找到背包槽位 [" + var2 + "]，发送背包发包连招");
         mc.getConnection()
            .send(
               new PosRot(
                  mc.player.getX(),
                  mc.player.getY(),
                  mc.player.getZ(),
                  mc.player.getYRot(),
                  90.0F,
                  mc.player.onGround(),
                  MovementPackets.horizontalCollision()
               )
            );
         InventoryUtil.inventorySwap(var2, mc.player.getInventory().getSelectedSlot());
         sendSequencedPacket(var0 -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, var0, mc.player.getYRot(), 90.0F));
         InventoryUtil.inventorySwap(var2, mc.player.getInventory().getSelectedSlot());
         EntityUtil.syncInventory();
         mc.getConnection()
            .send(
               new PosRot(
                  mc.player.getX(),
                  mc.player.getY(),
                  mc.player.getZ(),
                  mc.player.getYRot(),
                  mc.player.getXRot(),
                  mc.player.onGround(),
                  MovementPackets.horizontalCollision()
               )
            );
      } else {
         var2 = findPotion(effect);
         if (var2 != -1) {
            this.a("找到快捷栏槽位 [" + var2 + "]，发送快捷栏发包连招");
            mc.getConnection()
               .send(
                  new PosRot(
                     mc.player.getX(),
                     mc.player.getY(),
                     mc.player.getZ(),
                     mc.player.getYRot(),
                     90.0F,
                     mc.player.onGround(),
                     MovementPackets.horizontalCollision()
                  )
               );
            InventoryUtil.switchToSlot(var2);
            sendSequencedPacket(var0 -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, var0, mc.player.getYRot(), 90.0F));
            InventoryUtil.switchToSlot(var3);
            mc.getConnection()
               .send(
                  new PosRot(
                     mc.player.getX(),
                     mc.player.getY(),
                     mc.player.getZ(),
                     mc.player.getYRot(),
                     mc.player.getXRot(),
                     mc.player.onGround(),
                     MovementPackets.horizontalCollision()
                  )
               );
         } else {
            this.a("§c致命异常：执行投掷时药水槽位消失！");
         }
      }

      this.timer.reset();
      this.b(effect);
   }

   private void b(MobEffect effect) {
      if (effect == MobEffects.RESISTANCE.value()) {
         this.timer2.reset();
      } else if (effect == MobEffects.SPEED.value()) {
         this.timer3.reset();
      } else if (effect == MobEffects.STRENGTH.value()) {
         this.timer4.reset();
      } else if (effect == MobEffects.SLOW_FALLING.value()) {
         this.timer5.reset();
      }
   }

   public boolean isThrow() {
      return this.y || this.effect3 != null;
   }

   public boolean checkThrow(MobEffect effect) {
      if (!EntityUtil.inInventory()) {
         return false;
      } else {
         return this.usingPause.getValue() && mc.player.isUsingItem() ? false : findPotion(effect) != -1 || this.inventory.getValue() && findPotionInventorySlot(effect) != -1;
      }
   }

   private boolean b() {
      for (Player targetPlayer : mc.level.players()) {
         if (targetPlayer != mc.player && mc.player.distanceTo(targetPlayer) <= this.playerRange.getValue() && targetPlayer.getDisplayName() != null && !FlowerClient.FRIEND.isFriend(targetPlayer)) {
            return true;
         }
      }

      return false;
   }

   @Override
   public String flowerConfigClassId() {
      return "AutoPot";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.debug == setting) {
         return "debug";
      } else if (this.delay == setting) {
         return "delay";
      } else if (this.speed == setting) {
         return "speed";
      } else if (this.resistance == setting) {
         return "resistance";
      } else if (this.strength == setting) {
         return "strength";
      } else if (this.slowFalling == setting) {
         return "slowFalling";
      } else if (this.frontTick == setting) {
         return "frontTick";
      } else if (this.usingPause == setting) {
         return "usingPause";
      } else if (this.onlyGround == setting) {
         return "onlyGround";
      } else if (this.inventory == setting) {
         return "inventory";
      } else if (this.checkPlayer == setting) {
         return "checkPlayer";
      } else if (this.playerRange == setting) {
         return "playerRange";
      } else if (this.emergencyPot == setting) {
         return "emergencyPot";
      } else if (this.emergencyHealth == setting) {
         return "emergencyHealth";
      } else if (this.rotateDown == setting) {
         return "rotateDown";
      } else if (this.steps == setting) {
         return "steps";
      } else if (this.priority == setting) {
         return "priority";
      } else if (this.packetSneak == setting) {
         return "packetSneak";
      } else if (this.preSneakTicks == setting) {
         return "preSneakTicks";
      } else if (this.postSneakTicks == setting) {
         return "postSneakTicks";
      } else if (this.speedKey == setting) {
         return "speedKey";
      } else if (this.strengthKey == setting) {
         return "strengthKey";
      } else {
         return this.resistanceKey == setting ? "resistanceKey" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public class AutoPotTick {
      @EventListener
      public void onTick(ClientTickEvent event) {
         if (!Module.nullCheck() && !event.isPost() && (!AutoPot.this.inventory.getValue() || EntityUtil.inInventory())) {
            if (AutoPot.mc.screen == null) {
               if (AutoPot.this.resistanceKey.isPressed()) {
                  if (!AutoPot.this.z) {
                     if (AutoPot.this.checkThrow((MobEffect)MobEffects.RESISTANCE.value())) {
                        AutoPot.this.prepareThrow((MobEffect)MobEffects.RESISTANCE.value());
                     }

                     AutoPot.this.z = true;
                  }
               } else {
                  AutoPot.this.z = false;
               }

               if (AutoPot.this.strengthKey.isPressed()) {
                  if (!AutoPot.this.B) {
                     if (AutoPot.this.checkThrow((MobEffect)MobEffects.STRENGTH.value())) {
                        AutoPot.this.prepareThrow((MobEffect)MobEffects.STRENGTH.value());
                     }

                     AutoPot.this.B = true;
                  }
               } else {
                  AutoPot.this.B = false;
               }

               if (AutoPot.this.speedKey.isPressed()) {
                  if (!AutoPot.this.A) {
                     if (AutoPot.this.checkThrow((MobEffect)MobEffects.SPEED.value())) {
                        AutoPot.this.prepareThrow((MobEffect)MobEffects.SPEED.value());
                     }

                     AutoPot.this.A = true;
                  }
               } else {
                  AutoPot.this.A = false;
               }
            } else {
               AutoPot.this.A = false;
               AutoPot.this.z = false;
               AutoPot.this.B = false;
            }
         }
      }
   }
}

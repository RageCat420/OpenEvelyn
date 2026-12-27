package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.asm.accessors.IPlayerMoveC2SPacket;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.player.EntityPackets;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.exploit.Blink;
import Evelyn.client.mod.modules.impl.exploit.BowBomb;
import Evelyn.client.mod.modules.impl.exploit.Phase;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

public class Criticals extends Module {
   public static Criticals INSTANCE;
   public final EnumSetting<Criticals.Mode> mode = this.add(new EnumSetting<>("Mode", Criticals.Mode.OldNCP));
   public final BooleanSetting onlyGround = this.add(new BooleanSetting("OnlyGround", true, () -> !this.mode.is(Criticals.Mode.Ground)));
   public final BooleanSetting onlyAuraActive = this.add(new BooleanSetting("OnlyAuraActive", false));
   public final BooleanSetting movePause = this.add(new BooleanSetting("MovePause", false).setParent());
   public final BooleanSetting onlyOutBlock = this.add(new BooleanSetting("OnlyOutBlock", false, () -> this.movePause.isOpen()));
   private final BooleanSetting booleanSetting = this.add(new BooleanSetting("SetNoGround", false, () -> this.mode.is(Criticals.Mode.Ground)));
   private final BooleanSetting blockCheck = this.add(new BooleanSetting("BlockCheck", true, () -> this.mode.is(Criticals.Mode.Ground)));
   private final BooleanSetting autoJump = this.add(new BooleanSetting("AutoJump", true, () -> this.mode.is(Criticals.Mode.Ground)).setParent());
   private final BooleanSetting mini = this.add(new BooleanSetting("Mini", true, () -> this.mode.is(Criticals.Mode.Ground) && this.autoJump.isOpen()));
   private final SliderSetting sliderSetting = this.add(
      new SliderSetting(
         "MotionY",
         0.05,
         0.0,
         1.0,
         1e-10,
         () -> this.mode.is(Criticals.Mode.Ground) && this.autoJump.isOpen()
      )
   );
   private final BooleanSetting airStuck = this.add(new BooleanSetting("AirStuck", false, () -> this.mode.is(Criticals.Mode.Ground)).setParent());
   private final SliderSetting stuckTicks = this.add(
      new SliderSetting(
         "StuckTicks",
         10.0,
         1.0,
         20.0,
         1.0,
         () -> this.mode.is(Criticals.Mode.Ground) && this.airStuck.isOpen()
      )
   );
   private boolean airStuckActive = false;
   private int stuckTickCount = 0;
   private final BooleanSetting autoDisable = this.add(new BooleanSetting("AutoDisable", true, () -> this.mode.is(Criticals.Mode.Ground)));
   private final BooleanSetting crawlingDisable = this.add(new BooleanSetting("CrawlingDisable", true, () -> this.mode.is(Criticals.Mode.Ground)));
   private final BooleanSetting flight = this.add(new BooleanSetting("Flight", false, () -> this.mode.is(Criticals.Mode.Ground)));
   public final BooleanSetting autoMode = this.add(new BooleanSetting("AutoMode", false).setParent());
   boolean requireJump = false;
   private boolean wasWeaponActive = false;

   public Criticals() {
      super("Criticals", Module.Category.Combat);
      this.setChinese("刀刀暴击");
      INSTANCE = this;
   }

   private boolean hasValidWeapon() {
      if (mc.player == null) {
         return false;
      } else {
         return Aura.INSTANCE != null && Aura.INSTANCE.isOn() && Aura.target != null && Aura.INSTANCE.switchMode.getValue() == Aura.SwitchMode.Silent
            ? true
            : mc.player.getMainHandItem().getItem().builtInRegistryHolder().is(ItemTags.SWORDS)
               || mc.player.getMainHandItem().getItem() instanceof AxeItem
               || mc.player.getMainHandItem().getItem() == Items.MACE;
      }
   }

   private boolean shouldPause() {
      if (mc.player == null) {
         return false;
      } else {
         Module maceSpoof = FlowerClient.MODULE != null ? FlowerClient.MODULE.getModuleByName("MaceSpoof") : Evelyn.visual.module.LocalVisualModules.find("MaceSpoof");
         if (maceSpoof != null && maceSpoof.isOn() && mc.player.getMainHandItem().getItem() == Items.MACE) {
            return true;
         } else {
            return this.onlyAuraActive.getValue() && Aura.target == null
               ? true
               : this.movePause.getValue() && MovementUtil.isMoving() && (!this.onlyOutBlock.getValue() || !EntityUtil.isInsideBlock());
         }
      }
   }

   @Override
   public String getInfo() {
      String modeName = this.mode.getValue().name();
      return this.autoMode.getValue() ? modeName + (this.hasValidWeapon() ? " [Active]" : " [Idle]") : modeName;
   }

   @EventListener
   public void onPacketReceive(PacketEvent.Receive event) {
      if (mc.player != null) {
         if (event.getPacket() instanceof ClientboundPlayerPositionPacket) {
            this.airStuckActive = false;
            this.stuckTickCount = 0;
         }

         if (this.mode.is(Criticals.Mode.Ground) && this.airStuck.getValue() && this.airStuckActive) {
            if (event.getPacket() instanceof ClientboundSetEntityMotionPacket velocityPacket) {
               if (velocityPacket.id() == mc.player.getId()) {
                  event.cancel();
               }
            } else if (event.getPacket() instanceof ClientboundExplodePacket) {
               event.cancel();
            }
         }
      }
   }

   @EventListener
   public void onPacketSend(PacketEvent.Send event) {
      if (mc.player != null) {
         if (!this.autoMode.getValue() || this.hasValidWeapon()) {
            if (!this.shouldPause()) {
               if (!event.isCancelled() && (Blink.INSTANCE == null || !Blink.INSTANCE.isOn() || !Blink.INSTANCE.pauseModule.getValue())) {
                  if (this.mode.is(Criticals.Mode.Ground)) {
                     if (!BowBomb.send
                        && !Evelyn.client.mod.modules.impl.player.AutoPearl.throwing
                        && (Phase.INSTANCE == null || !Phase.INSTANCE.isOn())
                        && this.booleanSetting.getValue()
                        && event.getPacket() instanceof ServerboundMovePlayerPacket) {
                        ((IPlayerMoveC2SPacket)event.getPacket()).setOnGround(false);
                     }
                  } else {
                     Entity entity;
                     if (event.getPacket() instanceof ServerboundAttackPacket packet
                        && !((entity = getEntity(packet)) instanceof EndCrystal)
                        && (!this.onlyGround.getValue() || mc.player.onGround() || mc.player.getAbilities().flying)
                        && !mc.player.isInLava()
                        && !mc.player.isInWater()
                        && entity != null) {
                        this.doCrit(entity);
                     }
                  }
               }
            }
         }
      }
   }

   @Override
   public void onLogout() {
      if (this.mode.is(Criticals.Mode.Ground) && this.autoDisable.getValue()) {
         this.disable();
      }
   }

   @Override
   public void onEnable() {
      this.airStuckActive = false;
      this.stuckTickCount = 0;
      this.wasWeaponActive = this.hasValidWeapon();
      if (this.autoMode.getValue() && !this.wasWeaponActive) {
         this.requireJump = true;
      } else if (!this.shouldPause()) {
         if (Blink.INSTANCE == null || !Blink.INSTANCE.isOn() || !Blink.INSTANCE.pauseModule.getValue()) {
            this.requireJump = true;
            if (this.mode.is(Criticals.Mode.Ground)) {
               if (nullCheck()) {
                  if (this.autoDisable.getValue()) {
                     this.disable();
                  }
               } else if (MovementUtil.isMoving() && this.autoDisable.getValue()) {
                  this.disable();
               } else if (this.crawlingDisable.getValue() && mc.player.isVisuallyCrawling()) {
                  this.disable();
               } else if (mc.player.onGround()
                  && this.autoJump.getValue()
                  && (!this.blockCheck.getValue() || BlockUtil.canCollide(mc.player, new AABB(EntityUtil.getPlayerPos(true).above(2))))) {
                  this.jump();
               }
            }
         }
      }
   }

   public void jump() {
      if (this.mini.getValue()) {
         MovementUtil.setMotionY(this.sliderSetting.getValue());
      } else {
         mc.player.jumpFromGround();
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.autoMode.getValue()) {
         boolean holding = this.hasValidWeapon();
         if (!holding) {
            this.wasWeaponActive = false;
            return;
         }

         if (!this.wasWeaponActive) {
            this.requireJump = true;
            this.wasWeaponActive = true;
         }
      }

      if (!this.shouldPause()) {
         if ((Blink.INSTANCE == null || !Blink.INSTANCE.isOn() || !Blink.INSTANCE.pauseModule.getValue()) && this.mode.is(Criticals.Mode.Ground)) {
            if (mc.player.onGround()) {
               this.airStuckActive = false;
               this.stuckTickCount = 0;
            }

            if (this.airStuckActive && this.airStuck.getValue()) {
               this.stuckTickCount++;
               if (this.stuckTickCount > this.stuckTicks.getValueInt()) {
                  this.airStuckActive = false;
               } else {
                  MovementUtil.setMotionY(0.0);
                  MovementUtil.setMotionX(0.0);
                  MovementUtil.setMotionZ(0.0);
               }
            }

            if (this.crawlingDisable.getValue() && mc.player.isVisuallyCrawling()) {
               this.disable();
            } else if (MovementUtil.isMoving() && this.autoDisable.getValue()) {
               this.disable();
            } else if (this.flight.getValue() && mc.player.fallDistance > 0.0) {
               MovementUtil.setMotionY(0.0);
               MovementUtil.setMotionX(0.0);
               MovementUtil.setMotionZ(0.0);
               this.requireJump = false;
            } else if (this.blockCheck.getValue() && !BlockUtil.canCollide(mc.player, new AABB(EntityUtil.getPlayerPos(true).above(2)))) {
               this.requireJump = true;
            } else if (mc.player.onGround() && this.autoJump.getValue() && (this.flight.getValue() || this.requireJump)) {
               this.jump();
               this.requireJump = false;
               if (this.airStuck.getValue()) {
                  this.airStuckActive = true;
                  this.stuckTickCount = 0;
               }
            }
         }
      }
   }

   public void doCrit(Entity entity) {
      switch ((Criticals.Mode)this.mode.getValue()) {
         case UpdatedNCP:
            mc.player.crit(entity);
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 2.71875e-07,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
            mc.getConnection().send(new Pos(mc.player.getX(), mc.player.getY(), mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            break;
         case Strict:
            mc.player.crit(entity);
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 0.062600301692775,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 0.07260029960661,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
            mc.getConnection().send(new Pos(mc.player.getX(), mc.player.getY(), mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            mc.getConnection().send(new Pos(mc.player.getX(), mc.player.getY(), mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            break;
         case NCP:
            mc.player.crit(entity);
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 0.0625,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
            mc.getConnection().send(new Pos(mc.player.getX(), mc.player.getY(), mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            break;
         case OldNCP:
            mc.player.crit(entity);
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 1.058293536e-05,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 9.16580235e-06,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 1.0371854e-07,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
            break;
         case Hypixel2K22:
            mc.player.crit(entity);
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 0.0045,
                     mc.player.getZ(),
                     true,
                     MovementPackets.horizontalCollision()
                  )
               );
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 0.000152121,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 0.3,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 0.025,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
            break;
         case Packet:
            mc.player.crit(entity);
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 0.0005,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 0.0001,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
         case Ground:
         default:
            break;
         case BBTT:
            if (MovementUtil.isMoving() || !MovementUtil.isStatic()) {
               return;
            }

            mc.getConnection().send(new Pos(mc.player.getX(), mc.player.getY(), mc.player.getZ(), true, MovementPackets.horizontalCollision()));
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 0.0625,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
            mc.getConnection()
               .send(
                  new Pos(
                     mc.player.getX(),
                     mc.player.getY() + 0.045,
                     mc.player.getZ(),
                     false,
                     MovementPackets.horizontalCollision()
                  )
               );
      }
   }

   public static Entity getEntity(Packet<?> packet) {
      return EntityPackets.target(packet);
   }

   @Override
   public String flowerConfigClassId() {
      return "Criticals";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.onlyGround == setting) {
         return "onlyGround";
      } else if (this.onlyAuraActive == setting) {
         return "onlyAuraActive";
      } else if (this.movePause == setting) {
         return "movePause";
      } else if (this.onlyOutBlock == setting) {
         return "onlyOutBlock";
      } else if (this.booleanSetting == setting) {
         return "setOnGround";
      } else if (this.blockCheck == setting) {
         return "blockCheck";
      } else if (this.autoJump == setting) {
         return "autoJump";
      } else if (this.mini == setting) {
         return "mini";
      } else if (this.sliderSetting == setting) {
         return "y";
      } else if (this.airStuck == setting) {
         return "airStuck";
      } else if (this.stuckTicks == setting) {
         return "stuckTicks";
      } else if (this.autoDisable == setting) {
         return "autoDisable";
      } else if (this.crawlingDisable == setting) {
         return "crawlingDisable";
      } else if (this.flight == setting) {
         return "flight";
      } else {
         return this.autoMode == setting ? "autoMode" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum Mode {
      UpdatedNCP,
      Strict,
      NCP,
      OldNCP,
      Hypixel2K22,
      Packet,
      Ground,
      BBTT;
   }
}

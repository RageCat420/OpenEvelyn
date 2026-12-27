package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.combat.CombatUtil;
import Evelyn.client.api.utils.math.PredictUtil;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.exploit.Blink;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

public class HoleFiller extends Module {
   public static HoleFiller INSTANCE;
   public final SliderSetting placeDelay = this.add(new SliderSetting("PlaceDelay", 50, 0, 500).setSuffix("ms"));
   public final BooleanSetting inAirPause = this.add(new BooleanSetting("InAirPause", true));
   private final Timer timer = new Timer();
   private final SliderSetting blocksPer = this.add(new SliderSetting("BlocksPer", 1, 1, 8));
   private final SliderSetting placeRange = this.add(
      new SliderSetting("PlaceRange", 5.0, 0.0, 8.0)
         .setSuffix("m")
   );
   private final SliderSetting enemyRange = this.add(
      new SliderSetting("EnemyRange", 6.0, 0.0, 8.0)
         .setSuffix("m")
   );
   private final SliderSetting holeRange = this.add(
      new SliderSetting("HoleRange", 2.0, 0.0, 8.0)
         .setSuffix("m")
   );
   private final SliderSetting selfRange = this.add(
      new SliderSetting("SelfRange", 2.0, 0.0, 8.0)
         .setSuffix("m")
   );
   private final SliderSetting predictTicks = this.add(new SliderSetting("Predict", 1, 1, 8).setSuffix("tick"));
   private final BooleanSetting detectMining = this.add(new BooleanSetting("DetectMining", false));
   private final BooleanSetting rotate = this.add(new BooleanSetting("Rotate", true));
   private final BooleanSetting packetPlace = this.add(new BooleanSetting("PacketPlace", true));
   private final BooleanSetting breakCrystal = this.add(new BooleanSetting("Break", true).setParent());
   private final BooleanSetting eatPause = this.add(new BooleanSetting("EatingPause", true, this.breakCrystal::isOpen));
   private final BooleanSetting usingPause = this.add(new BooleanSetting("UsingPause", true));
   private final BooleanSetting inventory = this.add(new BooleanSetting("InventorySwap", true));
   private final BooleanSetting web = this.add(new BooleanSetting("Web", true));
   int progress = 0;

   public HoleFiller() {
      super("HoleFiller", Module.Category.Combat);
      this.setChinese("自动填坑");
      INSTANCE = this;
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.timer.passed((long)this.placeDelay.getValue()) && (!this.inventory.getValue() || EntityUtil.inInventory())) {
         this.progress = 0;
         if (this.findFillBlockSlot() != -1
            && (!Blink.INSTANCE.isOn() || !Blink.INSTANCE.pauseModule.getValue())
            && (!this.usingPause.getValue() || !mc.player.isUsingItem())
            && (!this.inAirPause.getValue() || mc.player.onGround())) {
            CombatUtil.getEnemies(this.enemyRange.getValue())
               .stream()
               .flatMap(enemy -> BlockUtil.getSphere(this.holeRange.getValueFloat(), PredictUtil.getPos(enemy, this.predictTicks.getValueInt())).stream())
               .filter(
                  pos -> pos.getCenter().distanceTo(mc.player.position()) > this.selfRange.getValue()
                     && (FlowerClient.HOLE.isHole(pos, true, true, false) || FlowerClient.HOLE.isDoubleHole(pos))
               )
               .distinct()
               .forEach(this::fillHole);
         }
      }
   }

   private void fillHole(BlockPos pos) {
      if (pos != null && (!this.detectMining.getValue() || !FlowerClient.BREAK.isMining(pos)) && this.progress < this.blocksPer.getValue()) {
         int block = this.findFillBlockSlot();
         if (block != -1 && BlockUtil.canPlace(pos, this.placeRange.getValue(), true)) {
            if (this.breakCrystal.getValue()) {
               CombatUtil.attackCrystal(pos, this.rotate.getValue(), this.eatPause.getValue());
            } else if (BlockUtil.hasEntity(pos, false)) {
               return;
            }

            int old = mc.player.getInventory().getSelectedSlot();
            this.selectSlot(block);
            BlockUtil.placeBlock(pos, this.rotate.getValue(), this.packetPlace.getValue());
            if (this.inventory.getValue()) {
               this.selectSlot(block);
               EntityUtil.syncInventory();
            } else {
               this.selectSlot(old);
            }

            this.progress++;
            this.timer.reset();
         }
      }
   }

   private void selectSlot(int slot) {
      if (this.inventory.getValue()) {
         InventoryUtil.inventorySwap(slot, mc.player.getInventory().getSelectedSlot());
      } else {
         InventoryUtil.switchToSlot(slot);
      }
   }

   private int findFillBlockSlot() {
      if (this.inventory.getValue()) {
         return this.web.getValue() && InventoryUtil.findBlockInventorySlot(Blocks.COBWEB) != -1
            ? InventoryUtil.findBlockInventorySlot(Blocks.COBWEB)
            : InventoryUtil.findBlockInventorySlot(Blocks.OBSIDIAN);
      } else {
         return this.web.getValue() && InventoryUtil.findBlock(Blocks.COBWEB) != -1
            ? InventoryUtil.findBlock(Blocks.COBWEB)
            : InventoryUtil.findBlock(Blocks.OBSIDIAN);
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "HoleFiller";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.placeDelay == setting) {
         return "placeDelay";
      } else if (this.inAirPause == setting) {
         return "inAirPause";
      } else if (this.blocksPer == setting) {
         return "blocksPer";
      } else if (this.placeRange == setting) {
         return "placeRange";
      } else if (this.enemyRange == setting) {
         return "enemyRange";
      } else if (this.holeRange == setting) {
         return "holeRange";
      } else if (this.selfRange == setting) {
         return "selfRange";
      } else if (this.predictTicks == setting) {
         return "predictTicks";
      } else if (this.detectMining == setting) {
         return "detectMining";
      } else if (this.rotate == setting) {
         return "rotate";
      } else if (this.packetPlace == setting) {
         return "packetPlace";
      } else if (this.breakCrystal == setting) {
         return "breakCrystal";
      } else if (this.eatPause == setting) {
         return "eatPause";
      } else if (this.usingPause == setting) {
         return "usingPause";
      } else if (this.inventory == setting) {
         return "inventory";
      } else {
         return this.web == setting ? "web" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

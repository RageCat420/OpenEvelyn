package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.combat.HoleKick;
import Evelyn.client.mod.modules.impl.combat.MaceGodPlus;
import Evelyn.client.mod.modules.impl.combat.MaceTempo;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class MineHold {
   private static final Minecraft mc = Minecraft.getInstance();
   private static final long PATIENCE = 3000L;
   private static final long FORGET = 6000L;
   public static BooleanSetting hold;
   public static SliderSetting holdTime;
   public static BooleanSetting macePause;
   public static BooleanSetting release;
   public static BooleanSetting layers;
   private static BooleanSetting endRotate;
   private static BooleanSetting yawStep;
   private static BooleanSetting usingPause;
   private static BooleanSetting allowOffhand;
   private static SliderSetting start;
   private static BooleanSetting instant;
   private static BooleanSetting burrow;
   private static int before = -1;
   private static int held = -1;
   private static long heldSince;
   private static BlockPos main;
   private static boolean mainRuns;
   private static long mainStart;
   private static long mainSolid;
   private static BlockPos second;
   private static boolean secondRuns;
   private static long secondStart;
   private static boolean secondGone;
   private static long lingerUntil;
   private static long putBackAt;
   private static long airSince;
   private static final Map<BlockPos, MineHold.Fails> FAILS = new ConcurrentHashMap<>();

   private MineHold() {
   }

   static void install(SpeedMine speedMine) {
      hold = speedMine.add(new BooleanSetting("PickHold", true, speedMine.doubleBreak::isVisible));
      holdTime = speedMine.add(new SliderSetting("HoldTime", 300.0, 100.0, 1000.0, 10.0, () -> speedMine.doubleBreak.isVisible() && hold.getValue()).setSuffix("ms"));
      macePause = speedMine.add(new BooleanSetting("MacePause", true, () -> speedMine.doubleBreak.isVisible() && hold.getValue()));
      release = speedMine.add(new BooleanSetting("AutoRelease", true, speedMine.doubleBreak::isVisible));
      endRotate = (BooleanSetting)find(speedMine, "EndRotate");
      yawStep = (BooleanSetting)find(speedMine, "YawStep");
      usingPause = (BooleanSetting)find(speedMine, "UsingPause");
      allowOffhand = (BooleanSetting)find(speedMine, "AllowOffhand");
      start = (SliderSetting)find(speedMine, "Start");
      instant = (BooleanSetting)find(speedMine, "Instant");
      FlowerClient.EVENT_BUS.subscribe(new MineHold());
   }

   public static void installMine(Module module) {
      burrow = (BooleanSetting)find(module, "Burrow");
      layers = module.add(new BooleanSetting("AutoLayer", true));
   }

   private static Setting find(Module module, String text) {
      for (Setting setting : module.getSettings()) {
         if (setting.getName().equals(text)) {
            return setting;
         }
      }

      throw new IllegalStateException(text);
   }

   static void reset(SpeedMine speedMine) {
      if (mc.player != null) {
         putBack();
      }

      held = -1;
      before = -1;
      second = null;
      main = null;
      secondGone = false;
      secondRuns = false;
      mainRuns = false;
      airSince = 0L;
      putBackAt = 0L;
      lingerUntil = 0L;
      FAILS.clear();
      SpeedMine.secondPos = null;
      speedMine.secondSwitchBack = null;
      speedMine.swapped = false;
   }

   @EventListener
   public void onPacket(PacketEvent.MainReceive mainReceive) {
      Packet packet = mainReceive.getPacket();
      if (packet instanceof ClientboundBlockUpdatePacket clientboundBlockUpdatePacket) {
         if (clientboundBlockUpdatePacket.getBlockState().isAir()) {
            gone(clientboundBlockUpdatePacket.getPos(), false);
         }
      } else if (packet instanceof ClientboundSectionBlocksUpdatePacket clientboundSectionBlocksUpdatePacket) {
         clientboundSectionBlocksUpdatePacket.runUpdates((pos2, var1x) -> {
            if (var1x.isAir()) {
               gone(pos2, false);
            }
         });
      } else if (packet instanceof ClientboundSoundPacket clientboundSoundPacket
         && clientboundSoundPacket.getSource() == SoundSource.BLOCKS
         && ((SoundEvent)clientboundSoundPacket.getSound().value()).location().getPath().endsWith(".place")) {
         for (BlockPos pos : new BlockPos[]{main, second}) {
            if (pos != null && at(clientboundSoundPacket.getX(), pos.getX()) && at(clientboundSoundPacket.getY(), pos.getY()) && at(clientboundSoundPacket.getZ(), pos.getZ())) {
               gone(pos, true);
            }
         }
      }
   }

   private static boolean at(double var0, int var2) {
      return Math.abs(var0 - var2 - 0.5) <= Math.max(0.1, Math.ulp((float)var0));
   }

   private static void gone(BlockPos pos, boolean var1) {
      if (mainRuns && pos.equals(main)) {
         long var2 = System.currentTimeMillis();
         mainSolid = var2;
         lingerUntil = var2 + 700L;
         if (var1) {
            putBackAt = var2;
         }

         SpeedMine.complete = true;
         SpeedMine.INSTANCE.breakNumber = 0;
      }

      if (secondRuns && pos.equals(second)) {
         secondGone = true;
      }
   }

   static void tick(SpeedMine speedMine) {
      if (mc.player != null && mc.level != null) {
         long var1 = System.currentTimeMillis();
         follow(speedMine, var1);
         if (!mc.player.isCreative() && !mc.player.isDeadOrDying()) {
            boolean var3 = takesOver(speedMine);
            boolean var4 = free(speedMine);
            if (release.getValue()) {
               checkSecond(speedMine, var1, var3, var4);
               checkMain(speedMine, var1, var3, var4);
            }

            int var5 = -1;
            if (var3 && var4) {
               if (mainDue(speedMine, var1)) {
                  var5 = pickaxe(speedMine.breakPos);
               } else if (secondDue(speedMine, var1)) {
                  var5 = pickaxe(SpeedMine.secondPos);
               }
            }

            if (var5 >= 0 || !var3 || !var4 || held < 0 || var1 >= lingerUntil || !mainRuns || mc.player.getInventory().getSelectedSlot() != held) {
               if (var5 < 0) {
                  putBack();
               } else {
                  take(var5, var1);
               }
            }
         } else {
            putBack();
         }
      }
   }

   private static void follow(SpeedMine speedMine, long var1) {
      BlockPos pos = speedMine.breakPos;
      if (pos == null || !pos.equals(main) || speedMine.startPacket != mainRuns) {
         main = pos;
         mainRuns = pos != null && speedMine.startPacket;
         mainSolid = var1;
         mainStart = var1;
         airSince = 0L;
      } else if (speedMine.isAir(pos)) {
         mainSolid = var1;
         if (airSince == 0L) {
            airSince = var1;
         }
      } else if (airSince != 0L) {
         airSince = 0L;
         putBackAt = var1;
         lingerUntil = var1 + 700L;
      }

      BlockPos pos2 = SpeedMine.secondPos;
      if (pos2 == null || !pos2.equals(second) || speedMine.secondStartSent != secondRuns) {
         second = pos2;
         secondRuns = pos2 != null && speedMine.secondStartSent;
         secondStart = var1;
         secondGone = false;
      }
   }

   private static boolean mainDue(SpeedMine speedMine, long var1) {
      return mainRuns
         && main != null
         && !speedMine.isAir(main)
         && !SpeedMine.unbreakable(main)
         && near(speedMine, main)
         && HoleKick.canFinishMining(main)
         && var1 - mainStart >= speedMine.breakFinalTime - 50.0;
   }

   private static boolean secondDue(SpeedMine speedMine, long var1) {
      return secondRuns
         && second != null
         && !second.equals(main)
         && !speedMine.isAir(second)
         && !SpeedMine.unbreakable(second)
         && near(speedMine, second)
         && HoleKick.canFinishMining(second)
         && var1 - secondStart >= full(speedMine, second) * Math.min(1.0, start.getValue()) - 50.0;
   }

   private static void checkSecond(SpeedMine speedMine, long var1, boolean var3, boolean var4) {
      if (second != null && !second.equals(main) && !speedMine.isAir(second)) {
         if (!near(speedMine, second)) {
            drop(speedMine);
         } else if (secondRuns && !SpeedMine.unbreakable(second)) {
            if (secondGone) {
               drop(speedMine);
            } else {
               double var5 = secondStart + full(speedMine, second) * slow();
               if (over(var1, var5, var3, var4)) {
                  fail(second, var1);
                  drop(speedMine);
               }
            }
         }
      }
   }

   private static void drop(SpeedMine speedMine) {
      SpeedMine.setSecondPos(null);
      speedMine.pendingDoubleRotateAfterMain = false;
      second = null;
      secondRuns = false;
   }

   private static void checkMain(SpeedMine speedMine, long var1, boolean var3, boolean var4) {
      if (mainRuns && main != null && !speedMine.isAir(main) && !SpeedMine.unbreakable(main) && near(speedMine, main) && HoleKick.canFinishMining(main)) {
         double var5 = Math.max(mainSolid, mainStart + Math.max(speedMine.breakFinalTime, full(speedMine, main) * 0.7 * slow()));
         if (over(var1, var5, var3, var4)) {
            fail(main, var1);
            boolean var7 = speedMine.shouldPauseForManualTarget();
            speedMine.startPacket = false;
            speedMine.breakNumber = 0;
            SpeedMine.ghost = false;
            SpeedMine.complete = false;
            mainRuns = false;
            if (!var7 && autoMine()) {
               if (main.equals(SpeedMine.secondPos)) {
                  drop(speedMine);
               }

               speedMine.breakPos = null;
               speedMine.breakSide = null;
               main = null;
            }
         }
      }
   }

   private static boolean over(long var0, double var2, boolean var4, boolean var5) {
      double var6 = holdTime.getValue() + ping();
      if (!var4) {
         return var0 > var2 + var6;
      } else {
         return var0 > var2 + var6 + 3000.0 ? true : var5 && held >= 0 && var0 > Math.max(var2, heldSince) + var6;
      }
   }

   private static boolean autoMine() {
      return Evelyn.client.mod.modules.impl.combat.AutoMine.INSTANCE != null && Evelyn.client.mod.modules.impl.combat.AutoMine.INSTANCE.isOn();
   }

   private static void fail(BlockPos pos, long var1) {
      FAILS.values().removeIf(fails3 -> var1 - fails3.at > 6000L);
      FAILS.merge(pos.immutable(), new MineHold.Fails(1, var1), (fails2, fails4) -> new MineHold.Fails(fails2.count + 1, var1));
   }

   static int fails(BlockPos pos, long var1) {
      MineHold.Fails fails2 = FAILS.get(pos);
      return fails2 != null && var1 - fails2.at <= 6000L ? fails2.count : 0;
   }

   private static boolean takesOver(SpeedMine speedMine) {
      if (!hold.getValue()) {
         return false;
      }

      if (!yawStep.getValue() || !endRotate.getValue() && !speedMine.doubleEndRotate.getValue()) {
         if (macePause.getValue() && MaceGodPlus.INSTANCE != null && MaceGodPlus.INSTANCE.isOn()) {
            return false;
         }

         BlockPos pos = speedMine.breakPos != null && !speedMine.isAir(speedMine.breakPos) ? speedMine.breakPos : SpeedMine.secondPos;
         return pos == null || speedMine.isAir(pos) || pickaxe(pos) >= 0;
      } else {
         return false;
      }
   }

   private static boolean free(SpeedMine speedMine) {
      return !mc.player.isUsingItem() || mc.player.getUsedItemHand() != InteractionHand.MAIN_HAND && (!usingPause.getValue() || allowOffhand.getValue())
         ? !mc.options.keyAttack.isDown() && !MaceTempo.holdCrystal()
         : false;
   }

   private static int pickaxe(BlockPos pos) {
      return pos == null ? -1 : SpeedMine.getPendingMiningToolSlot(pos);
   }

   private static void take(int var0, long var1) {
      int var3 = mc.player.getInventory().getSelectedSlot();
      if (var3 != var0) {
         if (before < 0) {
            before = var3;
         }

         InventoryUtil.switchToSlot(var0);
         heldSince = var1;
      } else if (held != var0) {
         heldSince = var1;
      }

      held = var0;
   }

   private static void putBack() {
      if (before >= 0 && held >= 0 && mc.player.getInventory().getSelectedSlot() == held) {
         InventoryUtil.switchToSlot(before);
      }

      held = -1;
      before = -1;
   }

   static boolean second(SpeedMine speedMine) {
      if (mc.player != null && speedMine.autoSwitch.getValue() && speedMine.doubleBreak.getValue() && takesOver(speedMine)) {
         if (speedMine.swapped) {
            InventoryUtil.switchToSlot(mc.player.getInventory().getSelectedSlot());
            speedMine.swapped = false;
            speedMine.secondSwitchBack = null;
         }

         long var1 = System.currentTimeMillis();
         if (!speedMine.secondSent && held >= 0 && var1 - heldSince >= 45L && secondDue(speedMine, var1)) {
            double var3 = full(speedMine, second);
            long var5 = var1 - secondStart;
            if (!(var5 < var3 * start.getValue()) && (!(var1 - speedMine.lastEndBreakTime < speedMine.doubleBreakDelay.getValue()) || !(var5 < var3 + 150.0))) {
               BlockPos pos = second;
               Direction direction = speedMine.secondSide != null ? speedMine.secondSide : BlockUtil.getClickSide(pos);
               Module.sendSequencedPacket(var2 -> new ServerboundPlayerActionPacket(Action.STOP_DESTROY_BLOCK, pos, direction, var2));
               speedMine.lastEndBreakTime = var1;
               speedMine.secondSent = true;
               return true;
            } else {
               return true;
            }
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean wait(Player targetPlayer) {
      long var1 = System.currentTimeMillis();
      return layers != null
         && layers.getValue()
         && mainRuns
         && main != null
         && SpeedMine.INSTANCE.isAir(main)
         && (airSince == 0L || var1 - airSince < 500L)
         && var1 - putBackAt < 2000L
         && instant.getValue()
         && main.equals(SpeedMine.getBreakPos())
         && targetPlayer.getBoundingBox().intersects(new AABB(main));
   }

   public static List<Float> layers(List<Float> list, Player targetPlayer) {
      if (layers != null && layers.getValue() && burrow.getValue() && !(targetPlayer.getBbHeight() < 1.2F)) {
         boolean var2 = hard(targetPlayer, 1.1);
         if (var2 && !list.contains(1.1F)) {
            list.add(1.1F);
         }

         if (!list.contains(1.1F)) {
            return list;
         }

         long var3 = System.currentTimeMillis();
         int var5 = fails(targetPlayer, 0.3, var3);
         int var6 = fails(targetPlayer, 1.1, var3);
         if (var5 >= 2 && var5 > var6) {
            list.remove(0.3F);
            list.add(0.3F);
         }

         return list;
      } else {
         return list;
      }
   }

   private static boolean hard(Player targetPlayer, double var1) {
      for (int index = 0; index < 4; index++) {
         if (Evelyn.client.mod.modules.impl.combat.AutoMine.hard.contains(BlockUtil.getBlock(corner(targetPlayer, var1, index)))) {
            return true;
         }
      }

      return false;
   }

   private static int fails(Player targetPlayer, double var1, long var3) {
      int var5 = 0;

      for (int index = 0; index < 4; index++) {
         var5 = Math.max(var5, fails(corner(targetPlayer, var1, index), var3));
      }

      return var5;
   }

   private static BlockPos corner(Player targetPlayer, double var1, int var3) {
      Vec3 vec = targetPlayer.position();
      return BlockPos.containing(vec.x + (var3 < 2 ? 0.3 : -0.3), vec.y + var1, vec.z + (var3 % 2 == 0 ? 0.3 : -0.3));
   }

   private static double full(SpeedMine speedMine, BlockPos pos) {
      int var2 = pickaxe(pos);
      return speedMine.getBreakTime(pos, var2 < 0 ? mc.player.getInventory().getSelectedSlot() : var2, 1.0);
   }

   private static boolean near(SpeedMine speedMine, BlockPos pos) {
      return mc.player.getEyePosition().distanceTo(pos.getCenter()) <= speedMine.range.getValue();
   }

   private static double ping() {
      PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
      return info == null ? 0.0 : Math.max(0, Math.min(400, info.getLatency()));
   }

   private static double slow() {
      double var0 = FlowerClient.SERVER == null ? 20.0 : FlowerClient.SERVER.getTPS();
      return 20.0 / Math.max(10.0, Math.min(20.0, var0 <= 0.0 ? 20.0 : var0));
   }

   private record Fails(int count, long at) {
   }
}

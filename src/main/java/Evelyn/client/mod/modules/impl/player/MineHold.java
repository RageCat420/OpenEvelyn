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
         clientboundSectionBlocksUpdatePacket.runUpdates((pos2, blockState) -> {
            if (blockState.isAir()) {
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

   private static boolean at(double soundCoord, int blockCoord) {
      return Math.abs(soundCoord - blockCoord - 0.5) <= Math.max(0.1, Math.ulp((float)soundCoord));
   }

   private static void gone(BlockPos pos, boolean placed) {
      if (mainRuns && pos.equals(main)) {
         long now = System.currentTimeMillis();
         mainSolid = now;
         lingerUntil = now + 700L;
         if (placed) {
            putBackAt = now;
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
         long now = System.currentTimeMillis();
         follow(speedMine, now);
         if (!mc.player.isCreative() && !mc.player.isDeadOrDying()) {
            boolean canTakeOver = takesOver(speedMine);
            boolean handFree = free(speedMine);
            if (release.getValue()) {
               checkSecond(speedMine, now, canTakeOver, handFree);
               checkMain(speedMine, now, canTakeOver, handFree);
            }

            int slot = -1;
            if (canTakeOver && handFree) {
               if (mainDue(speedMine, now)) {
                  slot = pickaxe(speedMine.breakPos);
               } else if (secondDue(speedMine, now)) {
                  slot = pickaxe(SpeedMine.secondPos);
               }
            }

            if (slot >= 0 || !canTakeOver || !handFree || held < 0 || now >= lingerUntil || !mainRuns || mc.player.getInventory().getSelectedSlot() != held) {
               if (slot < 0) {
                  putBack();
               } else {
                  take(slot, now);
               }
            }
         } else {
            putBack();
         }
      }
   }

   private static void follow(SpeedMine speedMine, long now) {
      BlockPos pos = speedMine.breakPos;
      if (pos == null || !pos.equals(main) || speedMine.startPacket != mainRuns) {
         main = pos;
         mainRuns = pos != null && speedMine.startPacket;
         mainSolid = now;
         mainStart = now;
         airSince = 0L;
      } else if (speedMine.isAir(pos)) {
         mainSolid = now;
         if (airSince == 0L) {
            airSince = now;
         }
      } else if (airSince != 0L) {
         airSince = 0L;
         putBackAt = now;
         lingerUntil = now + 700L;
      }

      BlockPos pos2 = SpeedMine.secondPos;
      if (pos2 == null || !pos2.equals(second) || speedMine.secondStartSent != secondRuns) {
         second = pos2;
         secondRuns = pos2 != null && speedMine.secondStartSent;
         secondStart = now;
         secondGone = false;
      }
   }

   private static boolean mainDue(SpeedMine speedMine, long now) {
      return mainRuns
         && main != null
         && !speedMine.isAir(main)
         && !SpeedMine.unbreakable(main)
         && near(speedMine, main)
         && HoleKick.canFinishMining(main)
         && now - mainStart >= speedMine.breakFinalTime - 50.0;
   }

   private static boolean secondDue(SpeedMine speedMine, long now) {
      return secondRuns
         && second != null
         && !second.equals(main)
         && !speedMine.isAir(second)
         && !SpeedMine.unbreakable(second)
         && near(speedMine, second)
         && HoleKick.canFinishMining(second)
         && now - secondStart >= full(speedMine, second) * Math.min(1.0, start.getValue()) - 50.0;
   }

   private static void checkSecond(SpeedMine speedMine, long now, boolean canTakeOver, boolean handFree) {
      if (second != null && !second.equals(main) && !speedMine.isAir(second)) {
         if (!near(speedMine, second)) {
            drop(speedMine);
         } else if (secondRuns && !SpeedMine.unbreakable(second)) {
            if (secondGone) {
               drop(speedMine);
            } else {
               double deadline = secondStart + full(speedMine, second) * slow();
               if (over(now, deadline, canTakeOver, handFree)) {
                  fail(second, now);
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

   private static void checkMain(SpeedMine speedMine, long now, boolean canTakeOver, boolean handFree) {
      if (mainRuns && main != null && !speedMine.isAir(main) && !SpeedMine.unbreakable(main) && near(speedMine, main) && HoleKick.canFinishMining(main)) {
         double deadline = Math.max(mainSolid, mainStart + Math.max(speedMine.breakFinalTime, full(speedMine, main) * 0.7 * slow()));
         if (over(now, deadline, canTakeOver, handFree)) {
            fail(main, now);
            boolean pauseForManual = speedMine.shouldPauseForManualTarget();
            speedMine.startPacket = false;
            speedMine.breakNumber = 0;
            SpeedMine.ghost = false;
            SpeedMine.complete = false;
            mainRuns = false;
            if (!pauseForManual && autoMine()) {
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

   private static boolean over(long now, double deadline, boolean canTakeOver, boolean handFree) {
      double holdTime2 = holdTime.getValue() + ping();
      if (!canTakeOver) {
         return now > deadline + holdTime2;
      } else {
         return now > deadline + holdTime2 + 3000.0 ? true : handFree && held >= 0 && now > Math.max(deadline, heldSince) + holdTime2;
      }
   }

   private static boolean autoMine() {
      return Evelyn.client.mod.modules.impl.combat.AutoMine.INSTANCE != null && Evelyn.client.mod.modules.impl.combat.AutoMine.INSTANCE.isOn();
   }

   private static void fail(BlockPos pos, long now) {
      FAILS.values().removeIf(fails3 -> now - fails3.at > 6000L);
      FAILS.merge(pos.immutable(), new MineHold.Fails(1, now), (fails2, fails4) -> new MineHold.Fails(fails2.count + 1, now));
   }

   static int fails(BlockPos pos, long now) {
      MineHold.Fails fails2 = FAILS.get(pos);
      return fails2 != null && now - fails2.at <= 6000L ? fails2.count : 0;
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

   private static void take(int slot, long now) {
      int selectedSlot = mc.player.getInventory().getSelectedSlot();
      if (selectedSlot != slot) {
         if (before < 0) {
            before = selectedSlot;
         }

         InventoryUtil.switchToSlot(slot);
         heldSince = now;
      } else if (held != slot) {
         heldSince = now;
      }

      held = slot;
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

         long now = System.currentTimeMillis();
         if (!speedMine.secondSent && held >= 0 && now - heldSince >= 45L && secondDue(speedMine, now)) {
            double full2 = full(speedMine, second);
            long elapsed = now - secondStart;
            if (!(elapsed < full2 * start.getValue()) && (!(now - speedMine.lastEndBreakTime < speedMine.doubleBreakDelay.getValue()) || !(elapsed < full2 + 150.0))) {
               BlockPos pos = second;
               Direction direction = speedMine.secondSide != null ? speedMine.secondSide : BlockUtil.getClickSide(pos);
               Module.sendSequencedPacket(sequenceId -> new ServerboundPlayerActionPacket(Action.STOP_DESTROY_BLOCK, pos, direction, sequenceId));
               speedMine.lastEndBreakTime = now;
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
      long now = System.currentTimeMillis();
      return layers != null
         && layers.getValue()
         && mainRuns
         && main != null
         && SpeedMine.INSTANCE.isAir(main)
         && (airSince == 0L || now - airSince < 500L)
         && now - putBackAt < 2000L
         && instant.getValue()
         && main.equals(SpeedMine.getBreakPos())
         && targetPlayer.getBoundingBox().intersects(new AABB(main));
   }

   public static List<Float> layers(List<Float> list, Player targetPlayer) {
      if (layers != null && layers.getValue() && burrow.getValue() && !(targetPlayer.getBbHeight() < 1.2F)) {
         boolean isHard = hard(targetPlayer, 1.1);
         if (isHard && !list.contains(1.1F)) {
            list.add(1.1F);
         }

         if (!list.contains(1.1F)) {
            return list;
         }

         long now = System.currentTimeMillis();
         int fails2 = fails(targetPlayer, 0.3, now);
         int fails3 = fails(targetPlayer, 1.1, now);
         if (fails2 >= 2 && fails2 > fails3) {
            list.remove(0.3F);
            list.add(0.3F);
         }

         return list;
      } else {
         return list;
      }
   }

   private static boolean hard(Player targetPlayer, double yOffset) {
      for (int index = 0; index < 4; index++) {
         if (Evelyn.client.mod.modules.impl.combat.AutoMine.hard.contains(BlockUtil.getBlock(corner(targetPlayer, yOffset, index)))) {
            return true;
         }
      }

      return false;
   }

   private static int fails(Player targetPlayer, double yOffset, long now) {
      int maxFails = 0;

      for (int index = 0; index < 4; index++) {
         maxFails = Math.max(maxFails, fails(corner(targetPlayer, yOffset, index), now));
      }

      return maxFails;
   }

   private static BlockPos corner(Player targetPlayer, double yOffset, int cornerIndex) {
      Vec3 vec = targetPlayer.position();
      return BlockPos.containing(vec.x + (cornerIndex < 2 ? 0.3 : -0.3), vec.y + yOffset, vec.z + (cornerIndex % 2 == 0 ? 0.3 : -0.3));
   }

   private static double full(SpeedMine speedMine, BlockPos pos) {
      int pickaxe2 = pickaxe(pos);
      return speedMine.getBreakTime(pos, pickaxe2 < 0 ? mc.player.getInventory().getSelectedSlot() : pickaxe2, 1.0);
   }

   private static boolean near(SpeedMine speedMine, BlockPos pos) {
      return mc.player.getEyePosition().distanceTo(pos.getCenter()) <= speedMine.range.getValue();
   }

   private static double ping() {
      PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
      return info == null ? 0.0 : Math.max(0, Math.min(400, info.getLatency()));
   }

   private static double slow() {
      double tPS = FlowerClient.SERVER == null ? 20.0 : FlowerClient.SERVER.getTPS();
      return 20.0 / Math.max(10.0, Math.min(20.0, tPS <= 0.0 ? 20.0 : tPS));
   }

   private record Fails(int count, long at) {
   }
}

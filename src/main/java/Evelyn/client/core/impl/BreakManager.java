package Evelyn.client.core.impl;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.BlockBreakingProgressEvent;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.ServerConnectBeginEvent;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.math.Easing;
import Evelyn.client.api.utils.math.FadeUtils;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.AntiCheat;
import Evelyn.client.mod.modules.impl.player.SpeedMine;
import Evelyn.client.mod.modules.impl.render.BreakESP;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class BreakManager implements Wrapper {
   public final ConcurrentHashMap<Integer, BreakManager.BreakData> breakMap = new ConcurrentHashMap<>();
   public final ConcurrentHashMap<Integer, BreakManager.BreakData> doubleMap = new ConcurrentHashMap<>();

   public BreakManager() {
      this(true);
   }

   public BreakManager(boolean listenToLegacyPackets) {
      if (listenToLegacyPackets) {
         FlowerClient.EVENT_BUS.subscribe(this);
      }
   }

   public void clear() {
      this.breakMap.clear();
      this.doubleMap.clear();
   }

   public void observeBreakProgress(ClientboundBlockDestructionPacket packet) {
      if (!(mc.level.getEntity(packet.getId()) instanceof Player) || packet.getProgress() < 0 || packet.getProgress() > 9) {
         this.breakMap.remove(packet.getId());
         return;
      }
      var data = this.breakMap.compute(packet.getId(), (id, current) ->
         current != null && current.pos.equals(packet.getPos()) ? current : new BreakData(packet.getPos().immutable(), id, 1.0));
      data.observedProgress = (packet.getProgress() + 1) / 10.0;
      data.timer.reset();
   }

   public void pruneObservedBreaks() {
      this.breakMap.values().removeIf(data -> data.getEntity() == null || mc.level.isEmptyBlock(data.pos) || data.timer.passedMs(3000.0));
   }

   @EventListener
   public void onServerConnectBegin(ServerConnectBeginEvent event) {
      this.breakMap.clear();
      this.doubleMap.clear();
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!Module.nullCheck()) {
         if (AntiCheat.INSTANCE.detectDouble.getValue()) {
            for (int i : this.doubleMap.keySet()) {
               BreakManager.BreakData breakData = this.doubleMap.get(i);
               if (breakData == null
                  || breakData.getEntity() == null
                  || mc.level.isEmptyBlock(breakData.pos)
                  || breakData.timer
                     .passedMs(
                        Math.max(
                           AntiCheat.INSTANCE.minTimeout.getValue() * 1000.0,
                           breakData.breakTime * AntiCheat.INSTANCE.doubleMineTimeout.getValue()
                        )
                     )) {
                  this.doubleMap.remove(i);
               }
            }
         }

         for (BreakManager.BreakData breakData : this.breakMap.values()) {
            breakData.breakTime = Math.max(BreakESP.getBreakTime(breakData.pos, false), 50.0);
            if (SpeedMine.unbreakable(breakData.pos)) {
               breakData.fade.setLength(0L);
               breakData.complete = false;
               breakData.failed = true;
            } else if (mc.level.isEmptyBlock(breakData.pos)) {
               breakData.fade.setLength(0L);
               breakData.complete = true;
               breakData.failed = false;
            } else if (!breakData.complete && breakData.timer.passedMs(breakData.breakTime * AntiCheat.INSTANCE.breakTimeout.getValue())) {
               breakData.fade.setLength(0L);
               breakData.failed = true;
            } else {
               breakData.fade.setLength((long)breakData.breakTime);
            }
         }
      }
   }

   @EventListener
   public void onPacket(PacketEvent.Receive event) {
      if (!Module.nullCheck() && event.getPacket() instanceof ClientboundBlockDestructionPacket packet) {
         if (packet.getPos() == null) {
            return;
         }

         BreakManager.BreakData breakData = new BreakManager.BreakData(packet.getPos(), packet.getId(), false);
         if (breakData.getEntity() == null) {
            return;
         }

         if (Mth.sqrt((float)breakData.getEntity().getEyePosition().distanceToSqr(packet.getPos().getCenter())) > 8.0F) {
            return;
         }

         if (AntiCheat.INSTANCE.detectDouble.getValue() && packet.getProgress() != 255) {
            if (packet.getProgress() != 0) {
               BreakManager.BreakData doublePos = this.doubleMap.get(packet.getId());
               if (doublePos != null) {
                  doublePos.pos = packet.getPos();
                  doublePos.timer.reset();
               } else if (!SpeedMine.unbreakable(packet.getPos())) {
                  this.doubleMap.put(packet.getId(), new BreakManager.BreakData(packet.getPos(), packet.getId(), true));
               }

               return;
            }

            BreakManager.BreakData doublePos = this.doubleMap.get(packet.getId());
            if (doublePos != null && doublePos.pos.equals(packet.getPos()) && !doublePos.timer.passedS(150.0)) {
               return;
            }
         }

         BreakManager.BreakData current = this.breakMap.get(packet.getId());
         if (current != null && !current.failed && current.pos.equals(packet.getPos())) {
            return;
         }

         this.breakMap.put(packet.getId(), breakData);
         FlowerClient.EVENT_BUS.post(BlockBreakingProgressEvent.get(packet.getPos(), packet.getId(), packet.getProgress()));
         if (AntiCheat.INSTANCE.detectDouble.getValue() && !this.doubleMap.containsKey(packet.getId()) && !SpeedMine.unbreakable(packet.getPos())) {
            this.doubleMap.put(packet.getId(), new BreakManager.BreakData(packet.getPos(), packet.getId(), true));
         }
      }
   }

   public boolean isMining(BlockPos pos) {
      return this.isMining(pos, true);
   }

   public boolean isMining(BlockPos pos, boolean self) {
      if (self && SpeedMine.getBreakPos() != null && SpeedMine.getBreakPos().equals(pos)) {
         return true;
      }

      for (BreakManager.BreakData breakData : this.breakMap.values()) {
         if (breakData.getEntity() != null
            && !(breakData.getEntity().getEyePosition().distanceTo(pos.getCenter()) > 7.0)
            && !breakData.failed
            && breakData.pos.equals(pos)) {
            return true;
         }
      }

      return false;
   }

   public static class BreakData {
      public BlockPos pos;
      private final int entityId;
      public final FadeUtils fade;
      public final Timer timer;
      public double breakTime;
      public boolean failed = false;
      public boolean complete = false;
      private double observedProgress = -1.0;

      public BreakData(BlockPos pos, int entityId, boolean extraBreak) {
         this(pos, entityId, Math.max(BreakESP.getBreakTime(pos, extraBreak), 50.0));
      }

      private BreakData(BlockPos pos, int entityId, double breakTime) {
         this.pos = pos;
         this.entityId = entityId;
         this.breakTime = breakTime;
         this.fade = new FadeUtils((long)this.breakTime);
         this.timer = new Timer();
      }

      public double progress() {
         return this.observedProgress >= 0.0 ? this.observedProgress : Math.min(1.0, this.timer.getMs() / this.breakTime);
      }

      public double boxProgress(Easing easing) {
         return this.observedProgress >= 0.0 ? easing.ease(this.observedProgress) : this.fade.ease(easing);
      }

      public Entity getEntity() {
         if (Wrapper.mc.level == null) {
            return null;
         }

         Entity entity = Wrapper.mc.level.getEntity(this.entityId);
         return entity instanceof Player ? entity : null;
      }
   }
}

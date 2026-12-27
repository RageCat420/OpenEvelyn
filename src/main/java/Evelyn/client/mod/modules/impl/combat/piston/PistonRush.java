package Evelyn.client.mod.modules.impl.combat.piston;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.Render3DEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.math.DamageUtils;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.impl.combat.CrystalHit;
import Evelyn.client.mod.modules.impl.combat.PistonCrystalPlus;
import Evelyn.client.mod.modules.impl.combat.crystal.AutoCrystalDamage;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import it.unimi.dsi.fastutil.ints.IntListIterator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class PistonRush {
   private static final int SET_FLAGS = 50;
   public static BooleanSetting predict;
   public static SliderSetting predictTicks;
   public static BooleanSetting hitCooldown;
   public static BooleanSetting chain;
   public static BooleanSetting packetReact;
   public static BooleanSetting strongShot;
   public static BooleanSetting fastRetry;
   private static boolean listening;
   private static boolean running;
   private static boolean scheduled;
   private static long lastRun;
   private static boolean armed;
   private static long armedAt;
   private static Vec3 landing;
   private static PistonSites.Layout layout;
   private static Player target;
   private static boolean predicted;
   private static boolean pistonMoved;
   private static int shotId = -1;
   private static long shotAt;
   private static boolean sent;
   private static double shotRaw;
   private static boolean shotOpen;
   private static long shotGoneAt;
   private static long shotImmuneUntil;
   private static long hurtImmuneUntil;
   private static double lastRaw;
   private static boolean damageEventsSeen;
   private static final double UNKNOWN = Double.MAX_VALUE;
   private static double response;
   private static BlockPos crystalCell;
   private static long crystalSentAt;
   private static PistonSites.Layout verifySite;
   private static boolean verifyArmed;
   private static long verifyAt;
   private static boolean verifyDue;
   private static BlockPos unproven;
   private static long unprovenUntil;
   private static int missed;
   private static long predictOffUntil;
   private static ClientLevel world;
   private static final Map<BlockPos, PistonRush.GoneBlock> goneBlocks = new HashMap<>();
   private static final Map<Integer, PistonRush.GoneCrystal> goneCrystals = new HashMap<>();

   private PistonRush() {
   }

   public static void install(PistonCrystalPlus pistonCrystalPlus) {
      predict = pistonCrystalPlus.add(new BooleanSetting("Predict", true));
      predictTicks = pistonCrystalPlus.add(new SliderSetting("PredictTicks", 2.5, 2.0, 6.0, 0.1, () -> predict.getValue()));
      hitCooldown = pistonCrystalPlus.add(new BooleanSetting("HitCooldown", true));
      chain = pistonCrystalPlus.add(new BooleanSetting("Chain", true));
      packetReact = pistonCrystalPlus.add(new BooleanSetting("PacketReact", true));
      strongShot = pistonCrystalPlus.add(new BooleanSetting("StrongShot", true, () -> hitCooldown.getValue()));
      fastRetry = pistonCrystalPlus.add(new BooleanSetting("FastRetry", true));
   }

   private static long now() {
      return System.nanoTime() / 1000000L;
   }

   private static int ping() {
      Minecraft client = Minecraft.getInstance();
      if (client.getConnection() != null && client.player != null) {
         PlayerInfo info = client.getConnection().getPlayerInfo(client.player.getUUID());
         return info == null ? 0 : Math.max(0, Math.min(1000, info.getLatency()));
      } else {
         return 0;
      }
   }

   private static double tickMillis() {
      float tPS = FlowerClient.SERVER == null ? 20.0F : FlowerClient.SERVER.getTPS();
      return tickMillis(tPS);
   }

   static double tickMillis(float tps) {
      return Float.isFinite(tps) && tps > 0.0F ? 1000.0 / Math.max(5.0, Math.min(20.0, tps)) : 50.0;
   }

   static boolean due(long now, long since, double ticks, double msPerTick) {
      return now - since >= ticks * msPerTick;
   }

   static long immunity(double tickMs) {
      return Math.round(10.0 * tickMs + 15.0);
   }

   private static double response() {
      return response > 0.0 ? response : ping() + 50.0;
   }

   static double smooth(double average, double sample) {
      return average <= 0.0 ? sample : average + (sample - average) * 0.3;
   }

   static long patience(double response) {
      return Math.round(response * 1.3 + 80.0);
   }

   private static boolean cooling() {
      return hitCooldown != null && hitCooldown.getValue() && now() < Math.max(shotImmuneUntil, hurtImmuneUntil);
   }

   static double raw(double distance, double exposure) {
      if (!(exposure <= 0.0) && !(distance >= 12.0)) {
         double scaledExposure = (1.0 - distance / 12.0) * exposure;
         return (scaledExposure * scaledExposure + scaledExposure) / 2.0 * 7.0 * 12.0 + 1.0;
      } else {
         return 0.0;
      }
   }

   private static double raw(Vec3 vec) {
      ClientLevel level2 = Minecraft.getInstance().level;
      return level2 != null && target != null ? raw(vec.distanceTo(target.position()), AutoCrystalDamage.getExposure(level2, vec, target.getBoundingBox())) : 0.0;
   }

   static double difference(double newRaw, double previousRaw, double damage) {
      return !(newRaw <= previousRaw) && !(newRaw <= 0.0) ? damage * (newRaw - previousRaw) / newRaw : 0.0;
   }

   static boolean worthFiring(double gain, double targetHealth, long windowMs, double minWindowMs) {
      return gain > 0.5 && (gain >= targetHealth || gain >= 3.0 && windowMs >= minWindowMs);
   }

   private static boolean mayFire(Vec3 vec) {
      if (!cooling()) {
         return true;
      }

      if (strongShot != null && strongShot.getValue() && target != null && !(lastRaw <= 0.0) && lastRaw != Double.MAX_VALUE) {
         double raw2 = raw(vec);
         if (raw2 <= lastRaw) {
            return false;
         }

         double difference2 = difference(raw2, lastRaw, DamageUtils.calculateDamage(vec, target));
         return worthFiring(difference2, EntityUtil.getHealth(target), Math.max(shotImmuneUntil, hurtImmuneUntil) - now(), Math.max(180.0, response() + 60.0));
      } else {
         return false;
      }
   }

   private static boolean mayPredict() {
      return predict != null
         && predict.getValue()
         && armed
         && layout != null
         && landing != null
         && now() >= predictOffUntil
         && due(now(), armedAt, predictTicks.getValue(), tickMillis());
   }

   public static void armed(Vec3 vec, PistonSites.Layout layout2, Player targetPlayer) {
      listen();
      armed = true;
      armedAt = now();
      landing = vec;
      layout = layout2;
      predicted = false;
      pistonMoved = false;
      aim(targetPlayer);
      expect(layout2, true);
   }

   public static void crystalSent(PistonSites.Layout layout2, Player targetPlayer) {
      listen();
      aim(targetPlayer);
      if (layout2 != null) {
         crystalCell = layout2.crystal();
         crystalSentAt = now();
         expect(layout2, false);
      }
   }

   private static void aim(Player targetPlayer) {
      if (targetPlayer != target) {
         if (targetPlayer == null || target == null || !targetPlayer.getUUID().equals(target.getUUID())) {
            shotImmuneUntil = 0L;
            hurtImmuneUntil = 0L;
            lastRaw = 0.0;
            shotOpen = false;
         }

         target = targetPlayer;
      }
   }

   private static void expect(PistonSites.Layout layout2, boolean armed) {
      verifySite = layout2;
      verifyArmed = armed;
      verifyAt = now() + patience(response());
   }

   private static boolean incomplete(PistonSites.Layout layout2, boolean armed) {
      ClientLevel level2 = Minecraft.getInstance().level;
      if (level2 == null) {
         return false;
      } else {
         return BlockUtil.getEndCrystals(path(layout2)).isEmpty() ? true : armed && (!pistonStanding(layout2) || level2.getBlockState(layout2.power()).canBeReplaced());
      }
   }

   private static AABB path(PistonSites.Layout layout2) {
      return new AABB(layout2.crystal()).minmax(new AABB(layout2.goal())).inflate(0.5);
   }

   public static boolean sample(PistonMotion.Track track, PistonSites.Layout layout2, UUID uUID, Vec3 vec, long gameTime, boolean finished, boolean extended) {
      boolean settled = track.sample(layout2, uUID, vec, gameTime, finished, extended);
      if (finished || extended) {
         pistonMoved = true;
      }

      predicted = !settled && layout2.equals(layout) && mayPredict() && pistonStanding(layout2);
      return (settled || predicted) && mayFire(predicted ? landing : vec);
   }

   private static boolean pistonStanding(PistonSites.Layout layout2) {
      ClientLevel level2 = Minecraft.getInstance().level;
      if (level2 == null) {
         return false;
      }

      BlockState state2 = level2.getBlockState(layout2.piston());
      return state2.getBlock() instanceof PistonBaseBlock && state2.getValue(PistonBaseBlock.FACING) == layout2.push() || state2.getBlock() instanceof MovingPistonBlock;
   }

   public static boolean safeAt(PistonSiteView pistonSiteView, Vec3 vec) {
      if (!predicted) {
         return pistonSiteView.safeAt(vec);
      }

      Minecraft client = Minecraft.getInstance();
      return pistonSiteView.safeAt(landing) && DamageUtils.calculateDamage(vec, client.player) < EntityUtil.getHealth(client.player);
   }

   public static void attack(Entity entity, boolean rotate, boolean force) {
      long now2 = now();
      sent = false;
      if (entity.getId() != shotId || now2 - shotAt >= Math.max(60, ping() + 50)) {
         if (CrystalHit.send(entity, rotate)) {
            sent = true;
            boolean onCooldown = cooling();
            shotRaw = raw(predicted ? landing : entity.position());
            lastRaw = onCooldown ? Math.max(lastRaw, shotRaw) : shotRaw;
            if (!onCooldown) {
               shotImmuneUntil = now2 + immunity(tickMillis());
            }

            shotOpen = !onCooldown;
            shotGoneAt = 0L;
            shotId = entity.getId();
            shotAt = now2;
            armed = false;
            verifySite = null;
            if (predicted && !pistonMoved && layout != null) {
               unproven = layout.piston();
               unprovenUntil = now2 + 2L * ping() + 400L;
            }

            if (chain != null && chain.getValue() && ping() >= 100 && layout != null) {
               explodeLocally(entity, now2);
            } else {
               sent = false;
            }
         }
      }
   }

   public static boolean fired() {
      if (!sent) {
         return false;
      }

      sent = false;
      runSoon();
      return true;
   }

   private static void explodeLocally(Entity entity, long time) {
      Minecraft client = Minecraft.getInstance();
      if (client.level != null) {
         if (world != client.level) {
            forget();
            world = client.level;
         }

         long deadline = time + 2L * ping() + 500L;
         goneCrystals.put(
            entity.getId(),
            new PistonRush.GoneCrystal(entity.getId(), entity.getUUID(), entity.position(), entity instanceof EndCrystal crystal && crystal.showsBottom(), deadline)
         );
         client.level.removeEntity(entity.getId(), RemovalReason.DISCARDED);
         vanish(client.level, layout.piston().relative(layout.push()), deadline);
         vanish(client.level, layout.piston(), deadline);
         if (!layout.power().equals(layout.piston().relative(layout.outward()))) {
            vanish(client.level, layout.power(), deadline);
         }
      }
   }

   private static void vanish(ClientLevel level, BlockPos pos, long deadline) {
      BlockState state2 = level.getBlockState(pos);
      Block block = state2.getBlock();
      if (block instanceof PistonBaseBlock
         || block instanceof PistonHeadBlock
         || block instanceof MovingPistonBlock
         || state2.is(Blocks.REDSTONE_BLOCK)
         || block instanceof RedstoneTorchBlock) {
         goneBlocks.put(pos.immutable(), new PistonRush.GoneBlock(state2, deadline));
         level.setBlock(pos, Blocks.AIR.defaultBlockState(), 50);
      }
   }

   private static void forget() {
      goneBlocks.clear();
      goneCrystals.clear();
      armed = false;
      unproven = null;
      shotOpen = false;
      verifySite = null;
      crystalCell = null;
      damageEventsSeen = false;
   }

   private static void restore(long time) {
      Minecraft client = Minecraft.getInstance();
      if (client.level != world) {
         forget();
         world = client.level;
      } else {
         Iterator iterator2 = goneBlocks.entrySet().iterator();

         while (iterator2.hasNext()) {
            Entry entry = (Entry)iterator2.next();
            if (time >= ((PistonRush.GoneBlock)entry.getValue()).deadline()) {
               iterator2.remove();
               if (client.level.getBlockState((BlockPos)entry.getKey()).isAir()) {
                  client.level.setBlock((BlockPos)entry.getKey(), ((PistonRush.GoneBlock)entry.getValue()).before(), 50);
               }
            }
         }

         iterator2 = goneCrystals.values().iterator();

         while (iterator2.hasNext()) {
            PistonRush.GoneCrystal goneCrystal = (PistonRush.GoneCrystal)iterator2.next();
            if (time >= goneCrystal.deadline()) {
               iterator2.remove();
               if (client.level.getEntity(goneCrystal.id()) == null) {
                  EndCrystal crystal = new EndCrystal(client.level, goneCrystal.pos().x, goneCrystal.pos().y, goneCrystal.pos().z);
                  crystal.setId(goneCrystal.id());
                  crystal.setUUID(goneCrystal.uuid());
                  crystal.setShowBottom(goneCrystal.bottom());
                  client.level.addEntity(crystal);
               }

               missedShot();
            }
         }
      }
   }

   private static void listen() {
      if (!listening) {
         listening = true;
         FlowerClient.EVENT_BUS.subscribe(new PistonRush.Events());
      }
   }

   private static PistonCrystalPlus module() {
      PistonCrystalPlus pistonCrystalPlus = PistonCrystalPlus.INSTANCE;
      Minecraft client = Minecraft.getInstance();
      return pistonCrystalPlus != null && pistonCrystalPlus.isOn() && client.player != null && client.level != null ? pistonCrystalPlus : null;
   }

   static void run() {
      scheduled = false;
      PistonCrystalPlus pistonCrystalPlus = module();
      if (pistonCrystalPlus != null && !running) {
         running = true;
         lastRun = now();

         try {
            if (verifyDue) {
               verifyDue = false;
               PistonSites.Layout layout2 = verifySite;
               verifySite = null;
               PistonRush.Host host = pistonCrystalPlus;
               if (layout2 != null && layout2.equals(host.rushSite()) && incomplete(layout2, verifyArmed)) {
                  armed = false;
                  host.rushReject(lastRun);
               }
            }

            pistonCrystalPlus.onUpdate(UpdateEvent.INSTANCE);
         } finally {
            running = false;
         }
      }
   }

   private static void missedShot() {
      shotOpen = false;
      shotImmuneUntil = 0L;
      if (now() >= hurtImmuneUntil) {
         lastRaw = 0.0;
      }
   }

   static boolean shotFailed(long now, long shotAt, long goneAt, long timeout) {
      return goneAt > 0L ? now - goneAt >= 60L : now - shotAt >= timeout + 60L;
   }

   private static void runSoon() {
      if (!scheduled) {
         scheduled = true;
         Minecraft.getInstance().schedule(PistonRush::run);
      }
   }

   public static final class Events {
      @EventListener
      public void onFrame(Render3DEvent event) {
         long now2 = PistonRush.now();
         if (!PistonRush.goneBlocks.isEmpty() || !PistonRush.goneCrystals.isEmpty()) {
            PistonRush.restore(now2);
         }

         if (PistonRush.unproven != null && now2 >= PistonRush.unprovenUntil) {
            PistonRush.unproven = null;
            if (++PistonRush.missed >= 2) {
               PistonRush.missed = 0;
               PistonRush.predictOffUntil = now2 + 5000L;
            }
         }

         if (PistonRush.shotOpen
            && PistonRush.damageEventsSeen
            && PistonRush.shotFailed(now2, PistonRush.shotAt, PistonRush.shotGoneAt, PistonRush.patience(PistonRush.response()))) {
            PistonRush.missedShot();
            if (PistonRush.packetReact.getValue() && PistonRush.module() != null) {
               PistonRush.runSoon();
            }
         }

         if (PistonRush.verifySite != null && now2 >= PistonRush.verifyAt) {
            if (PistonRush.fastRetry.getValue() && PistonRush.module() != null) {
               PistonRush.verifyDue = true;
               PistonRush.runSoon();
            } else {
               PistonRush.verifySite = null;
            }
         }

         if (PistonRush.armed) {
            if (PistonRush.module() != null && now2 - PistonRush.armedAt <= 3000L) {
               if (PistonRush.packetReact.getValue()
                  && now2 - PistonRush.lastRun >= 8L
                  && PistonRush.mayPredict()
                  && PistonRush.mayFire(PistonRush.landing)
                  && !BlockUtil.getEndCrystals(PistonRush.path(PistonRush.layout)).isEmpty()) {
                  PistonRush.runSoon();
               }
            } else {
               PistonRush.armed = false;
            }
         }
      }

      @EventListener
      public void onPacket(PacketEvent.MainReceive mainReceive) {
         Packet packet = mainReceive.getPacket();
         if (packet instanceof ClientboundBlockEventPacket clientboundBlockEventPacket) {
            if (clientboundBlockEventPacket.getPos().equals(PistonRush.unproven)) {
               PistonRush.unproven = null;
               PistonRush.missed = 0;
            }

            if (PistonRush.armed && PistonRush.layout != null && clientboundBlockEventPacket.getPos().equals(PistonRush.layout.piston())) {
               PistonRush.pistonMoved = true;
            }
         } else if (packet instanceof ClientboundBlockUpdatePacket clientboundBlockUpdatePacket) {
            PistonRush.goneBlocks.remove(clientboundBlockUpdatePacket.getPos());
         } else if (packet instanceof ClientboundSectionBlocksUpdatePacket clientboundSectionBlocksUpdatePacket) {
            if (!PistonRush.goneBlocks.isEmpty()) {
               clientboundSectionBlocksUpdatePacket.runUpdates((pos, blockState) -> PistonRush.goneBlocks.remove(pos));
            }
         } else if (packet instanceof ClientboundRemoveEntitiesPacket clientboundRemoveEntitiesPacket) {
            boolean shotRemoved = false;
            IntListIterator intListIterator = clientboundRemoveEntitiesPacket.getEntityIds().iterator();

            while (intListIterator.hasNext()) {
               int removedId = (Integer)intListIterator.next();
               PistonRush.goneCrystals.remove(removedId);
               shotRemoved |= removedId == PistonRush.shotId;
            }

            if (shotRemoved && PistonRush.shotGoneAt == 0L) {
               PistonRush.shotGoneAt = PistonRush.now();
            }

            if (shotRemoved && PistonRush.packetReact.getValue() && PistonRush.module() != null) {
               PistonRush.runSoon();
            }
         } else if (packet instanceof ClientboundDamageEventPacket clientboundDamageEventPacket) {
            PistonRush.damageEventsSeen = true;
            if (PistonRush.target != null && clientboundDamageEventPacket.entityId() == PistonRush.target.getId()) {
               long immunityMs = PistonRush.immunity(PistonRush.tickMillis());
               if (clientboundDamageEventPacket.sourceDirectId() == PistonRush.shotId && PistonRush.shotId != -1) {
                  PistonRush.shotOpen = false;
                  PistonRush.hurtImmuneUntil = PistonRush.shotAt + immunityMs;
                  PistonRush.lastRaw = PistonRush.shotRaw;
               } else {
                  PistonRush.hurtImmuneUntil = PistonRush.now() - Math.round(Math.max(0.0, PistonRush.response() - 25.0)) + immunityMs;
                  PistonRush.lastRaw = Double.MAX_VALUE;
               }
            }
         } else if (packet instanceof ClientboundAddEntityPacket clientboundAddEntityPacket && clientboundAddEntityPacket.getType() == EntityType.END_CRYSTAL) {
            Minecraft client = Minecraft.getInstance();
            if (PistonRush.crystalCell != null && PistonRush.crystalCell.equals(BlockPos.containing(clientboundAddEntityPacket.getX(), clientboundAddEntityPacket.getY() + 0.1, clientboundAddEntityPacket.getZ()))) {
               long responseMs = PistonRush.now() - PistonRush.crystalSentAt;
               PistonRush.crystalCell = null;
               if (responseMs < 2000L) {
                  PistonRush.response = PistonRush.smooth(PistonRush.response, responseMs);
               }
            }

            if (PistonRush.packetReact.getValue()
               && PistonRush.module() != null
               && client.player.distanceToSqr(clientboundAddEntityPacket.getX(), clientboundAddEntityPacket.getY(), clientboundAddEntityPacket.getZ()) < 49.0
               && PistonRush.now() - PistonRush.lastRun >= 5L) {
               PistonRush.runSoon();
            }
         }
      }
   }

   private record GoneBlock(BlockState before, long deadline) {
   }

   private record GoneCrystal(int id, UUID uuid, Vec3 pos, boolean bottom, long deadline) {
   }

   public interface Host {
      PistonSites.Layout rushSite();

      void rushReject(long now);
   }
}

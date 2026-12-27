package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.core.impl.PotionManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.combat.crystal.AutoCrystalDamage;
import Evelyn.client.mod.modules.impl.misc.IRC;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class MaceExecute {
   private static final Minecraft mc = Minecraft.getInstance();
   private static final String LABEL = " §c§l可斩杀§r";
   private static final double BREAK_REACH = 5.9;
   private static final EquipmentSlot[] ARMOR = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   public static BooleanSetting execute;
   public static BooleanSetting autoExecute;
   public static SliderSetting margin;
   public static SliderSetting hold;
   public static SliderSetting cap;
   public static BooleanSetting bestMace;
   public static BooleanSetting tag;
   public static BooleanSetting report;
   private static MaceGodPlus owner;
   private static final ExecuteMath.Window WINDOW = new ExecuteMath.Window();
   private static final Map<Integer, Long> HURT = new ConcurrentHashMap<>();
   private static final Map<Integer, long[]> LABELS = new HashMap<>();
   private static final Map<BlockPos, Long> AVOID = new HashMap<>();
   private static final List<Float> MEASURED = new ArrayList<>();
   private static final Map<UUID, List<float[]>> TAKEN = new HashMap<>();
   private static volatile long heldAt;
   private static volatile boolean silent;
   private static Entity current;
   private static BooleanSetting inventorySwap;
   private static BlockPos placedBase;
   private static long placedAt;
   private static double lastDrop = 100.0;
   private static ItemStack picked = ItemStack.EMPTY;
   private static ItemStack used = ItemStack.EMPTY;
   private static MaceExecute.Shot armed;
   private static volatile MaceExecute.Shot shot;
   private static volatile MaceExecute.Sample sample;

   private MaceExecute() {
   }

   static void install(MaceGodPlus maceGodPlus) {
      owner = maceGodPlus;
      execute = maceGodPlus.add(new BooleanSetting("Execute", true));
      autoExecute = maceGodPlus.add(new BooleanSetting("AutoExecute", false, execute::getValue));
      margin = maceGodPlus.add(new SliderSetting("ExecuteMargin", 1.0, 0.0, 6.0, 0.5, execute::getValue).setSuffix("HP"));
      hold = maceGodPlus.add(new SliderSetting("ExecuteHold", 600.0, 200.0, 1500.0, 50.0, execute::getValue).setSuffix("ms"));
      cap = maceGodPlus.add(new SliderSetting("DamageCap", 30.0, 0.0, 200.0, 0.5, execute::getValue));
      tag = maceGodPlus.add(new BooleanSetting("ExecuteTag", true, execute::getValue));
      report = maceGodPlus.add(new BooleanSetting("ExecuteReport", true, execute::getValue));
      bestMace = maceGodPlus.add(new BooleanSetting("BestMace", true));
      FlowerClient.EVENT_BUS.subscribe(new MaceExecute());
   }

   static void reset() {
      MEASURED.clear();
      TAKEN.clear();
      HURT.clear();
      AVOID.clear();
      WINDOW.reset();
      placedBase = null;
      armed = null;
      sample = null;
      heldAt = 0L;
   }

   static boolean silent() {
      return silent;
   }

   public static boolean active(boolean var0) {
      return var0 || silent;
   }

   public static Entity target(Entity entity) {
      current = entity;
      return entity;
   }

   public static boolean disableWeb(boolean var0) {
      return var0 && !silent;
   }

   private static void background(ClientTickEvent event) {
      boolean var1 = silent;
      silent = owner != null
         && !owner.isOn()
         && autoExecute.getValue()
         && execute.getValue()
         && mc.player != null
         && mc.level != null
         && CrystalBot.INSTANCE != null
         && CrystalBot.INSTANCE.isOn()
         && swapsFromInventory();
      if (silent) {
         owner.onTick(event);
      } else if (var1) {
         WINDOW.reset();
         armed = null;
         heldAt = 0L;
         current = null;
         if (!owner.isOn()) {
            owner.onLogout();
         }
      }
   }

   private static boolean swapsFromInventory() {
      if (inventorySwap == null) {
         for (Setting setting : owner.getSettings()) {
            if (setting instanceof BooleanSetting booleanSetting && setting.getName().equals("InventorySwap")) {
               inventorySwap = booleanSetting;
            }
         }
      }

      return inventorySwap != null && inventorySwap.getValue();
   }

   static boolean gate(boolean var0, long var1, long var3) {
      armed = null;
      if (execute != null && execute.getValue() && current instanceof Player targetPlayer) {
         long var13 = freeAt(targetPlayer.getId());
         long var8 = (long)hold.getValue();
         MaceExecute.Plan plan2 = Math.max(var1, var13) - var3 > var8
            ? null
            : plan(targetPlayer, holding(var3) ? Math.min(0.25F, margin.getValueFloat()) : margin.getValueFloat());
         boolean var11 = plan2 != null && (plan2.alone() || plan2.crystal != null);
         int var12 = WINDOW.decide(var3, var0, var1, var13, plan2 != null, var11, var8);
         if (var12 != 0) {
            heldAt = var3;
            if (var12 == 1) {
               if (!var11) {
                  place(plan2.base, var3);
               }

               return false;
            } else {
               armed = new MaceExecute.Shot(targetPlayer, plan2);
               return true;
            }
         } else {
            return var0 && !silent;
         }
      } else {
         WINDOW.reset();
         return var0 && !silent;
      }
   }

   static boolean holding(long var0) {
      return var0 - heldAt < 120L;
   }

   static void drop(double var0) {
      if (mc.player != null && mc.player.getY() - var0 > 1.0) {
         lastDrop = mc.player.getY() - var0;
      }
   }

   static void sent(Entity entity, long var1) {
      used = (mc.player.getMainHandItem().is(Items.MACE) ? mc.player.getMainHandItem() : picked).copy();
      if (armed != null && armed.target == entity) {
         armed.sentAt = var1;
      }
   }

   public static void after() {
      MaceExecute.Shot shot2 = armed;
      armed = null;
      if (shot2 != null && shot2.sentAt != 0L) {
         EndCrystal crystal2 = shot2.plan.crystal;
         shot2.crystalSent = crystal2 != null && crystal2.isAlive() && CrystalHit.send(crystal2, false);
         shot = shot2;
         WINDOW.fired(shot2.sentAt);
         heldAt = 0L;
         placedBase = null;
      }
   }

   private static long freeAt(int var0) {
      Long long2 = HURT.get(var0);
      if (long2 == null) {
         return 0L;
      }

      double var2 = FlowerClient.SERVER == null ? 20.0 : FlowerClient.SERVER.getTPS();
      double var4 = 20.0 / Math.max(10.0, Math.min(20.0, var2 <= 0.0 ? 20.0 : var2));
      return long2 + (long)(500.0 * var4) - roundTrip() + 60L;
   }

   private static long roundTrip() {
      PlayerInfo info = mc.getConnection() != null && mc.player != null ? mc.getConnection().getPlayerInfo(mc.player.getUUID()) : null;
      double var1 = Math.max(0.0, MaceTempo.CLOCK.delay() - 25.0);
      return (long)Math.min(400.0, info == null ? 0.0 : Math.min(info.getLatency(), var1));
   }

   static MaceExecute.Plan plan(Player targetPlayer) {
      return plan(targetPlayer, margin.getValueFloat());
   }

   private static MaceExecute.Plan plan(Player targetPlayer, float var1) {
      if (mc.player != null
         && mc.level != null
         && targetPlayer != mc.player
         && targetPlayer.isAlive()
         && !targetPlayer.isCreative()
         && !targetPlayer.isSpectator()
         && !targetPlayer.isBlocking()
         && !FlowerClient.FRIEND.isFriend(targetPlayer)) {
         int var2 = bestMaceSlot(targetPlayer);
         if (var2 < 0) {
            return null;
         }

         ItemStack stack = mc.player.getInventory().getItem(var2);
         ExecuteMath.Gear gear2 = gear(targetPlayer);
         float var5 = raw(stack);
         float var6 = ExecuteMath.mace(var5, level(stack, Enchantments.BREACH), gear2);
         if (hidden(targetPlayer)) {
            var6 = Math.max(var6, seen(targetPlayer, level(stack, Enchantments.BREACH)));
         }

         float var7 = health(targetPlayer);
         int var8 = (targetPlayer.getMainHandItem().is(Items.TOTEM_OF_UNDYING) ? 1 : 0) + (targetPlayer.getOffhandItem().is(Items.TOTEM_OF_UNDYING) ? 1 : 0);
         MaceExecute.Plan plan2 = new MaceExecute.Plan(var7, var8 > 0, var6);
         float var10 = ExecuteMath.needed(var7, var6, var8, var1);
         if (var10 <= 0.0F) {
            return plan2;
         }

         float var11 = scale();
         boolean var12 = var8 == 1;
         if (!(ExecuteMath.follow(ExecuteMath.crystal(0.0, 1.0F, var11), var5, gear2, var12) < var10)
            && (!mc.player.hasEffect(MobEffects.WEAKNESS) || mc.player.hasEffect(MobEffects.STRENGTH))) {
            for (EndCrystal crystal2 : mc.level.getEntitiesOfClass(EndCrystal.class, targetPlayer.getBoundingBox().inflate(5.0), Entity::isAlive)) {
               if ((CrystalBot.INSTANCE == null || !CrystalBot.INSTANCE.hiddenCrystals.contains(crystal2.getId()))
                  && !(mc.player.getEyePosition().distanceTo(closest(crystal2.getBoundingBox())) > 5.9)) {
                  float var15 = follow(targetPlayer, crystal2.position(), var5, gear2, var12, var11);
                  if (var15 >= var10 && var15 > plan2.follow && bearable(targetPlayer, crystal2.position())) {
                     plan2.crystal = crystal2;
                     plan2.follow = var15;
                  }
               }
            }

            return plan2.crystal == null && !base(targetPlayer, plan2, var5, gear2, var12, var11, var10) ? null : plan2;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static Vec3 closest(AABB box) {
      Vec3 vec = mc.player.getEyePosition();
      return new Vec3(
         Math.max(box.minX, Math.min(vec.x, box.maxX)), Math.max(box.minY, Math.min(vec.y, box.maxY)), Math.max(box.minZ, Math.min(vec.z, box.maxZ))
      );
   }

   private static float follow(Player targetPlayer, Vec3 vec, float var2, ExecuteMath.Gear gear2, boolean var4, float var5) {
      double var6 = vec.distanceTo(targetPlayer.position());
      if (ExecuteMath.follow(ExecuteMath.crystal(var6, 1.0F, var5), var2, gear2, var4) <= 0.0F) {
         return 0.0F;
      }

      float var8 = AutoCrystalDamage.getExposure(mc.level, vec, targetPlayer.getBoundingBox());
      return ExecuteMath.follow(ExecuteMath.crystal(var6, var8, var5), var2, gear2, var4);
   }

   private static boolean base(Player targetPlayer, MaceExecute.Plan plan2, float var2, ExecuteMath.Gear gear2, boolean var4, float var5, float var6) {
      CrystalBot crystalBot = CrystalBot.INSTANCE;
      if (crystalBot != null && (crystalSlot() >= 0 || mc.player.getOffhandItem().is(Items.END_CRYSTAL))) {
         long var8 = System.currentTimeMillis();
         AVOID.values().removeIf(var2x -> var2x < var8);
         double var10 = Math.min(6.0, crystalBot.placeRange.getValue());
         Vec3 vec2 = mc.player.getEyePosition();
         Vec3 vec = targetPlayer.position();
         BlockPos pos = BlockPos.containing(vec);
         ArrayList<BlockPos> list = new ArrayList<>();

         for (int index3 = -3; index3 <= 3; index3++) {
            for (int index4 = -3; index4 <= 1; index4++) {
               for (int index = -3; index <= 3; index++) {
                  BlockPos pos2 = pos.offset(index3, index4, index);
                  BlockState state2 = mc.level.getBlockState(pos2);
                  if ((state2.is(Blocks.OBSIDIAN) || state2.is(Blocks.BEDROCK))
                     && !AVOID.containsKey(pos2)
                     && vec2.distanceTo(top(pos2)) <= var10
                     && ExecuteMath.follow(ExecuteMath.crystal(top(pos2).distanceTo(vec), 1.0F, var5), var2, gear2, var4) >= var6
                     && crystalBot.canPlaceCrystal(pos2)) {
                     list.add(pos2);
                  }
               }
            }
         }

         list.sort(Comparator.comparingDouble(var1x -> top(var1x).distanceToSqr(vec)));

         for (int index2 = 0; index2 < list.size() && index2 < 12; index2++) {
            Vec3 vec3 = top((BlockPos)list.get(index2));
            float var23 = follow(targetPlayer, vec3, var2, gear2, var4, var5);
            if (var23 >= var6 && var23 > plan2.follow && bearable(targetPlayer, vec3)) {
               plan2.base = (BlockPos)list.get(index2);
               plan2.follow = var23;
            }
         }

         return plan2.base != null;
      } else {
         return false;
      }
   }

   private static Vec3 top(BlockPos pos) {
      return new Vec3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
   }

   private static boolean bearable(Player targetPlayer, Vec3 vec) {
      for (Player targetPlayer2 : mc.level.players()) {
         if (targetPlayer2 != mc.player
            && targetPlayer2 != targetPlayer
            && targetPlayer2.isAlive()
            && targetPlayer2.position().distanceTo(vec) < 12.0
            && IRC.shouldProtectIrcUser(targetPlayer2.getGameProfile().name())) {
            return false;
         }
      }

      float var4 = AutoCrystalDamage.calculate(mc.level, mc.player, mc.player.getBoundingBox(), vec, null, false);
      boolean var5 = mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING) || mc.player.getMainHandItem().is(Items.TOTEM_OF_UNDYING);
      return (CrystalBot.INSTANCE == null || var4 <= CrystalBot.INSTANCE.maxSelfDamage.getValue()) && (var5 || var4 + 1.0F < health(mc.player));
   }

   private static float scale() {
      Difficulty difficulty = mc.level.getDifficulty();
      return difficulty == Difficulty.HARD ? 1.5F : (difficulty == Difficulty.NORMAL ? 1.0F : (difficulty == Difficulty.EASY ? 0.5F : 0.0F));
   }

   static ExecuteMath.Gear gear(LivingEntity target2) {
      int var1 = 0;
      int var2 = 0;
      int var3 = 0;

      for (EquipmentSlot equipmentSlot : ARMOR) {
         ItemStack stack = target2.getItemBySlot(equipmentSlot);
         if (!stack.isEmpty()) {
            var3++;
            int var9 = level(stack, Enchantments.PROTECTION);
            var1 += var9;
            var2 += var9 + 2 * level(stack, Enchantments.BLAST_PROTECTION);
         }
      }

      if (var1 == 0 && var2 == 0 && var3 > 0) {
         var1 = 4 * var3;
         var2 = var1 + 8;
      }

      byte var10 = 0;
      if (target2 instanceof Player targetPlayer && FlowerClient.POTION != null) {
         PotionManager.EffectInfo effectInfo = FlowerClient.POTION.getEffect(targetPlayer, MobEffects.RESISTANCE);
         var10 = (byte)(effectInfo == null ? 0 : (effectInfo.amplifier < 0 ? 3 : effectInfo.amplifier + 1));
      }

      return new ExecuteMath.Gear(target2.getArmorValue(), (float)target2.getAttributeValue(Attributes.ARMOR_TOUGHNESS), var1, var2, var10);
   }

   private static boolean hidden(LivingEntity target2) {
      boolean var1 = false;

      for (EquipmentSlot equipmentSlot : ARMOR) {
         ItemStack stack = target2.getItemBySlot(equipmentSlot);
         var1 |= !stack.isEmpty();
         if (level(stack, Enchantments.PROTECTION) > 0 || level(stack, Enchantments.BLAST_PROTECTION) > 0) {
            return false;
         }
      }

      return var1;
   }

   private static float seen(Player targetPlayer, int var1) {
      List<float[]> list = TAKEN.get(targetPlayer.getUUID());
      float var3 = Float.MAX_VALUE;
      int var4 = 0;
      if (list != null) {
         for (float[] array : list) {
            if ((int)array[0] == var1) {
               var3 = Math.min(var3, array[1]);
               var4++;
            }
         }
      }

      return var4 < 2 ? 0.0F : var3;
   }

   private static int level(ItemStack stack, ResourceKey<Enchantment> resourceKey) {
      for (Entry entry : stack.getEnchantments().entrySet()) {
         if (((Holder)entry.getKey()).is(resourceKey)) {
            return entry.getIntValue();
         }
      }

      return 0;
   }

   private static float health(LivingEntity target2) {
      return target2.getHealth() + target2.getAbsorptionAmount();
   }

   private static float raw(ItemStack stack) {
      Float float2 = measured();
      if (float2 != null) {
         return float2;
      }

      float var2 = ExecuteMath.drop(lastDrop, level(stack, Enchantments.DENSITY));
      return cap.getValue() <= 0.0 ? var2 : Math.min(var2, cap.getValueFloat());
   }

   private static Float measured() {
      if (MEASURED.size() < 3) {
         return null;
      }

      Float[] array = MEASURED.toArray(new Float[0]);
      Arrays.sort(array);
      return array[array.length / 2];
   }

   private static int bestMaceSlot(Player targetPlayer) {
      int var1 = mc.player.getInventory().getSelectedSlot();
      int var2 = mc.player.containerMenu == mc.player.inventoryMenu ? 36 : 9;
      ExecuteMath.Gear gear2 = targetPlayer == null ? new ExecuteMath.Gear(20.0F, 12.0F, 16, 16, 0) : gear(targetPlayer);
      int var4 = -1;
      float var5 = 0.0F;

      for (int index = -1; index < var2; index++) {
         int var7 = index < 0 ? var1 : index;
         ItemStack stack = mc.player.getInventory().getItem(var7);
         if (stack.is(Items.MACE)) {
            float var9 = ExecuteMath.mace(raw(stack), level(stack, Enchantments.BREACH), gear2);
            if (var4 < 0 || var9 > var5 + 0.05F) {
               var4 = var7;
               var5 = var9;
            }
         }
      }

      return var4;
   }

   public static int pick(int var0) {
      if (mc.player == null) {
         return var0;
      }

      int var1 = bestMace != null && bestMace.getValue() ? bestMaceSlot(current instanceof Player targetPlayer ? targetPlayer : null) : -1;
      int var4 = var1 < 0 ? var0 : (var1 != mc.player.getInventory().getSelectedSlot() && var1 < 9 ? MaceTempo.slot(var1) : var1);
      if (var4 >= 0) {
         picked = mc.player.getInventory().getItem(var4 >= 36 ? var4 - 36 : var4);
      }

      return var4;
   }

   private static int crystalSlot() {
      return CrystalBot.INSTANCE != null && CrystalBot.INSTANCE.inventorySwap.getValue()
         ? InventoryUtil.findItemInventorySlot(Items.END_CRYSTAL)
         : InventoryUtil.findItem(Items.END_CRYSTAL);
   }

   private static void place(BlockPos pos, long var1) {
      if (placedBase != null) {
         if (var1 - placedAt < Math.max(200L, roundTrip() + 130L)) {
            return;
         }

         AVOID.put(placedBase, var1 + 1000L);
         boolean var3 = placedBase.equals(pos);
         placedBase = null;
         if (var3) {
            return;
         }
      }

      boolean var12 = mc.player.getOffhandItem().is(Items.END_CRYSTAL);
      boolean var4 = CrystalBot.INSTANCE.inventorySwap.getValue();
      int var5 = mc.player.getInventory().getSelectedSlot();
      int var6 = var12 ? -1 : crystalSlot();
      if ((var12 || var6 >= 0) && EntityUtil.inInventory()) {
         if (!var12) {
            swap(var6, var4);
         }

         try {
            InteractionHand interactionHand = var12 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            BlockHitResult blockHitResult = new BlockHitResult(top(pos), Direction.UP, pos, false);
            Module.sendSequencedPacket(var2 -> new ServerboundUseItemOnPacket(interactionHand, blockHitResult, var2));
            mc.getConnection().send(new ServerboundSwingPacket(interactionHand));
            placedBase = pos;
            placedAt = var1;
         } finally {
            if (!var12) {
               swap(var4 ? var6 : var5, var4);
               if (var4) {
                  EntityUtil.syncInventory();
               }
            }
         }
      }
   }

   private static void swap(int var0, boolean var1) {
      if (var1) {
         InventoryUtil.inventorySwap(var0, mc.player.getInventory().getSelectedSlot());
      } else {
         InventoryUtil.switchToSlot(var0);
      }
   }

   public static String suffix(String text, Player targetPlayer) {
      try {
         return execute != null && execute.getValue() && tag.getValue() && killable(targetPlayer) ? text + " §c§l可斩杀§r" : text;
      } catch (RuntimeException error) {
         return text;
      }
   }

   private static boolean killable(Player targetPlayer) {
      if (mc.player != null && mc.level != null && targetPlayer != mc.player && !(mc.player.distanceToSqr(targetPlayer) > 64.0)) {
         long var1 = System.currentTimeMillis();
         long[] array = LABELS.get(targetPlayer.getId());
         if (array == null || var1 - array[0] > 100L) {
            if (LABELS.size() > 200) {
               LABELS.clear();
            }

            array = new long[]{var1, plan(targetPlayer) != null ? 1L : 0L};
            LABELS.put(targetPlayer.getId(), array);
         }

         return array[1] == 1L;
      } else {
         return false;
      }
   }

   @EventListener
   public void onReceive(PacketEvent.MainReceive mainReceive) {
      if (mc.player != null && mc.level != null) {
         Packet packet = mainReceive.getPacket();
         long var3 = System.currentTimeMillis();
         MaceExecute.Shot shot2 = shot;
         if (packet instanceof ClientboundDamageEventPacket clientboundDamageEventPacket) {
            if (HURT.size() > 200) {
               HURT.clear();
            }

            HURT.put(clientboundDamageEventPacket.entityId(), var3);
            boolean var8 = clientboundDamageEventPacket.sourceCauseId() == mc.player.getId() && clientboundDamageEventPacket.sourceType().is(DamageTypes.MACE_SMASH);
            boolean var9 = shot2 != null && var3 - shot2.sentAt < 1200L && shot2.target.getId() == clientboundDamageEventPacket.entityId();
            if (var9 && var8) {
               shot2.hit = true;
               shot2.hitAt = shot2.hitAt == 0L ? var3 : shot2.hitAt;
            }

            if (var8 && (!var9 || !shot2.crystalSent) && mc.level.getEntity(clientboundDamageEventPacket.entityId()) instanceof Player targetPlayer) {
               sample = new MaceExecute.Sample(targetPlayer, health(targetPlayer), var3, level(used, Enchantments.BREACH));
            } else if (sample != null && sample.target.getId() == clientboundDamageEventPacket.entityId()) {
               sample = null;
            }
         } else if (packet instanceof ClientboundEntityEventPacket clientboundEntityEventPacket) {
            byte var12 = clientboundEntityEventPacket.getEventId();
            Entity entity = var12 != 35 && var12 != 3 ? null : clientboundEntityEventPacket.getEntity(mc.level);
            if (entity == null) {
               return;
            }

            if (sample != null && sample.target == entity) {
               sample = null;
            }

            if (shot2 != null && shot2.target.getId() == entity.getId()) {
               if (var12 == 3) {
                  shot2.dead = true;
                  shot2.deadAt = shot2.deadAt == 0L ? var3 : shot2.deadAt;
               } else {
                  shot2.pops++;
                  shot2.popAt = shot2.popAt == 0L ? var3 : shot2.popAt;
               }
            }
         } else if (packet instanceof ClientboundPlayerPositionPacket && shot2 != null && var3 - shot2.sentAt < 800L) {
            shot2.corrected = true;
         }
      }
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      background(event);
      if (!event.isPost() && mc.player != null && mc.level != null) {
         long var2 = System.currentTimeMillis();
         MaceExecute.Sample sample2 = sample;
         if (sample2 != null) {
            float var5 = sample2.before - health(sample2.target);
            if (var5 > 0.5F || var2 - sample2.at > 250L) {
               sample = null;
               if (var5 > 0.5F && sample2.target.isAlive()) {
                  if (hidden(sample2.target)) {
                     List list = TAKEN.computeIfAbsent(sample2.target.getUUID(), uUID -> new ArrayList<>());
                     list.add(new float[]{sample2.breach, var5});
                     if (list.size() > 3) {
                        list.remove(0);
                     }
                  } else {
                     measure(ExecuteMath.rawFrom(var5, sample2.breach, gear(sample2.target)));
                  }
               }
            }
         }

         MaceExecute.Shot shot2 = shot;
         if (shot2 != null) {
            shot2.dead = shot2.dead | shot2.target.isDeadOrDying();
            shot2.deadAt = shot2.dead && shot2.deadAt == 0L ? var2 : shot2.deadAt;
            long var9 = shot2.popAt != 0L ? shot2.popAt : shot2.hitAt;
            if (shot2.left < 0.0F && var9 != 0L && var2 - var9 >= 100L) {
               shot2.left = health(shot2.target);
            }

            if (shot2.dead || var2 - shot2.sentAt > 1200L) {
               shot = null;
               if (report.getValue() && owner != null) {
                  owner.sendMessage(describe(shot2));
               }
            }
         }
      }
   }

   private static void measure(float var0) {
      boolean var1 = measured() == null;
      MEASURED.add(var0);
      if (MEASURED.size() > 7) {
         MEASURED.remove(0);
      }

      if (var1 && measured() != null && report.getValue() && owner != null) {
         owner.sendMessage(String.format(Locale.ROOT, "§7[斩杀] §f实测锤子减伤前伤害 %.1f，之后按这个算", measured()));
      }
   }

   private static String describe(MaceExecute.Shot shot2) {
      MaceExecute.Plan plan2 = shot2.plan;
      long var2 = shot2.hitAt != 0L ? shot2.hitAt : shot2.sentAt + roundTrip();
      long var4 = shot2.hitAt != 0L ? 100L : 250L;
      boolean var6 = shot2.popAt != 0L && shot2.popAt - var2 <= var4;
      boolean var7 = shot2.deadAt != 0L && shot2.deadAt - (var6 ? shot2.popAt : var2) <= var4;
      String text;
      if (var7) {
         text = var6 ? "§a连招击杀：爆图腾的同时炸死" : "§a连招击杀";
      } else if (var6) {
         text = !shot2.crystalSent
            ? "§e只爆图腾，水晶没发出"
            : (
               shot2.left < 0.0F
                  ? "§e只爆图腾"
                  : (
                     shot2.left >= 8.5F
                        ? String.format(Locale.ROOT, "§c只爆图腾，爆后剩 %.1f，第二下没算", shot2.left)
                        : String.format(Locale.ROOT, "§e只爆图腾，爆后剩 %.1f，第二下算了但不够", shot2.left)
                  )
            );
      } else if (shot2.hit) {
         text = String.format(Locale.ROOT, "§e打中，没爆图腾，剩 %.1f", shot2.left < 0.0F ? health(shot2.target) : shot2.left);
      } else if (shot2.corrected) {
         text = "§c被拉回";
      } else {
         text = "§c锤子没生效";
      }

      if (!var7 && shot2.deadAt != 0L) {
         text = text + String.format(Locale.ROOT, " §7（%d 毫秒后被别的攻击打死，不算连招）", shot2.deadAt - shot2.sentAt);
      }

      return String.format(
         Locale.ROOT,
         "§7[斩杀] §f%s §7血%.1f %s 锤%.1f 晶%.1f 破甲%d%s → %s",
         shot2.target.getGameProfile().name(),
         plan2.health,
         plan2.totem ? "有图腾" : "无图腾",
         plan2.mace,
         plan2.follow,
         level(used, Enchantments.BREACH),
         hidden(shot2.target) ? " 护甲附魔被隐藏" : "",
         text
      );
   }

   static final class Plan {
      final float health;
      final boolean totem;
      final float mace;
      float follow;
      EndCrystal crystal;
      BlockPos base;

      Plan(float var1, boolean var2, float var3) {
         this.health = var1;
         this.totem = var2;
         this.mace = var3;
      }

      boolean alone() {
         return this.crystal == null && this.base == null;
      }
   }

   private static final class Sample {
      final Player target;
      final float before;
      final long at;
      final int breach;

      Sample(Player targetPlayer, float var2, long var3, int var5) {
         this.target = targetPlayer;
         this.before = var2;
         this.at = var3;
         this.breach = var5;
      }
   }

   private static final class Shot {
      final Player target;
      final MaceExecute.Plan plan;
      long sentAt;
      boolean crystalSent;
      volatile boolean hit;
      volatile boolean corrected;
      volatile boolean dead;
      volatile int pops;
      volatile long hitAt;
      volatile long popAt;
      volatile long deadAt;
      float left = -1.0F;

      Shot(Player targetPlayer, MaceExecute.Plan plan2) {
         this.target = targetPlayer;
         this.plan = plan2;
      }
   }
}

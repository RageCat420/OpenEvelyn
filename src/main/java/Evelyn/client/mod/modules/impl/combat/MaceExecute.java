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

   public static boolean active(boolean moduleEnabled) {
      return moduleEnabled || silent;
   }

   public static Entity target(Entity entity) {
      current = entity;
      return entity;
   }

   public static boolean disableWeb(boolean shouldDisableWeb) {
      return shouldDisableWeb && !silent;
   }

   private static void background(ClientTickEvent event) {
      boolean wasSilent = silent;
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
      } else if (wasSilent) {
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

   static boolean gate(boolean attackAllowed, long swingAt, long now) {
      armed = null;
      if (execute != null && execute.getValue() && current instanceof Player targetPlayer) {
         long freeAt2 = freeAt(targetPlayer.getId());
         long hold2 = (long)hold.getValue();
         MaceExecute.Plan plan2 = Math.max(swingAt, freeAt2) - now > hold2
            ? null
            : plan(targetPlayer, holding(now) ? Math.min(0.25F, margin.getValueFloat()) : margin.getValueFloat());
         boolean crystalReady = plan2 != null && (plan2.alone() || plan2.crystal != null);
         int decision = WINDOW.decide(now, attackAllowed, swingAt, freeAt2, plan2 != null, crystalReady, hold2);
         if (decision != 0) {
            heldAt = now;
            if (decision == 1) {
               if (!crystalReady) {
                  place(plan2.base, now);
               }

               return false;
            } else {
               armed = new MaceExecute.Shot(targetPlayer, plan2);
               return true;
            }
         } else {
            return attackAllowed && !silent;
         }
      } else {
         WINDOW.reset();
         return attackAllowed && !silent;
      }
   }

   static boolean holding(long now) {
      return now - heldAt < 120L;
   }

   static void drop(double targetY) {
      if (mc.player != null && mc.player.getY() - targetY > 1.0) {
         lastDrop = mc.player.getY() - targetY;
      }
   }

   static void sent(Entity entity, long now) {
      used = (mc.player.getMainHandItem().is(Items.MACE) ? mc.player.getMainHandItem() : picked).copy();
      if (armed != null && armed.target == entity) {
         armed.sentAt = now;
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

   private static long freeAt(int entityId) {
      Long long2 = HURT.get(entityId);
      if (long2 == null) {
         return 0L;
      }

      double tPS = FlowerClient.SERVER == null ? 20.0 : FlowerClient.SERVER.getTPS();
      double tpsFactor = 20.0 / Math.max(10.0, Math.min(20.0, tPS <= 0.0 ? 20.0 : tPS));
      return long2 + (long)(500.0 * tpsFactor) - roundTrip() + 60L;
   }

   private static long roundTrip() {
      PlayerInfo info = mc.getConnection() != null && mc.player != null ? mc.getConnection().getPlayerInfo(mc.player.getUUID()) : null;
      double latencyCap = Math.max(0.0, MaceTempo.CLOCK.delay() - 25.0);
      return (long)Math.min(400.0, info == null ? 0.0 : Math.min(info.getLatency(), latencyCap));
   }

   static MaceExecute.Plan plan(Player targetPlayer) {
      return plan(targetPlayer, margin.getValueFloat());
   }

   private static MaceExecute.Plan plan(Player targetPlayer, float marginValue) {
      if (mc.player != null
         && mc.level != null
         && targetPlayer != mc.player
         && targetPlayer.isAlive()
         && !targetPlayer.isCreative()
         && !targetPlayer.isSpectator()
         && !targetPlayer.isBlocking()
         && !FlowerClient.FRIEND.isFriend(targetPlayer)) {
         int bestMaceSlot2 = bestMaceSlot(targetPlayer);
         if (bestMaceSlot2 < 0) {
            return null;
         }

         ItemStack stack = mc.player.getInventory().getItem(bestMaceSlot2);
         ExecuteMath.Gear gear2 = gear(targetPlayer);
         float raw2 = raw(stack);
         float maceDamage = ExecuteMath.mace(raw2, level(stack, Enchantments.BREACH), gear2);
         if (hidden(targetPlayer)) {
            maceDamage = Math.max(maceDamage, seen(targetPlayer, level(stack, Enchantments.BREACH)));
         }

         float health2 = health(targetPlayer);
         int totemCount = (targetPlayer.getMainHandItem().is(Items.TOTEM_OF_UNDYING) ? 1 : 0) + (targetPlayer.getOffhandItem().is(Items.TOTEM_OF_UNDYING) ? 1 : 0);
         MaceExecute.Plan plan2 = new MaceExecute.Plan(health2, totemCount > 0, maceDamage);
         float neededDamage = ExecuteMath.needed(health2, maceDamage, totemCount, marginValue);
         if (neededDamage <= 0.0F) {
            return plan2;
         }

         float scale2 = scale();
         boolean singleTotem = totemCount == 1;
         if (!(ExecuteMath.follow(ExecuteMath.crystal(0.0, 1.0F, scale2), raw2, gear2, singleTotem) < neededDamage)
            && (!mc.player.hasEffect(MobEffects.WEAKNESS) || mc.player.hasEffect(MobEffects.STRENGTH))) {
            for (EndCrystal crystal2 : mc.level.getEntitiesOfClass(EndCrystal.class, targetPlayer.getBoundingBox().inflate(5.0), Entity::isAlive)) {
               if ((CrystalBot.INSTANCE == null || !CrystalBot.INSTANCE.hiddenCrystals.contains(crystal2.getId()))
                  && !(mc.player.getEyePosition().distanceTo(closest(crystal2.getBoundingBox())) > 5.9)) {
                  float follow2 = follow(targetPlayer, crystal2.position(), raw2, gear2, singleTotem, scale2);
                  if (follow2 >= neededDamage && follow2 > plan2.follow && bearable(targetPlayer, crystal2.position())) {
                     plan2.crystal = crystal2;
                     plan2.follow = follow2;
                  }
               }
            }

            return plan2.crystal == null && !base(targetPlayer, plan2, raw2, gear2, singleTotem, scale2, neededDamage) ? null : plan2;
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

   private static float follow(Player targetPlayer, Vec3 vec, float rawDamage, ExecuteMath.Gear gear2, boolean singleTotem, float damageScale) {
      double distance = vec.distanceTo(targetPlayer.position());
      if (ExecuteMath.follow(ExecuteMath.crystal(distance, 1.0F, damageScale), rawDamage, gear2, singleTotem) <= 0.0F) {
         return 0.0F;
      }

      float exposure = AutoCrystalDamage.getExposure(mc.level, vec, targetPlayer.getBoundingBox());
      return ExecuteMath.follow(ExecuteMath.crystal(distance, exposure, damageScale), rawDamage, gear2, singleTotem);
   }

   private static boolean base(Player targetPlayer, MaceExecute.Plan plan2, float rawDamage, ExecuteMath.Gear gear2, boolean singleTotem, float damageScale, float neededDamage) {
      CrystalBot crystalBot = CrystalBot.INSTANCE;
      if (crystalBot != null && (crystalSlot() >= 0 || mc.player.getOffhandItem().is(Items.END_CRYSTAL))) {
         long now = System.currentTimeMillis();
         AVOID.values().removeIf(expireTime -> expireTime < now);
         double placeRange2 = Math.min(6.0, crystalBot.placeRange.getValue());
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
                     && vec2.distanceTo(top(pos2)) <= placeRange2
                     && ExecuteMath.follow(ExecuteMath.crystal(top(pos2).distanceTo(vec), 1.0F, damageScale), rawDamage, gear2, singleTotem) >= neededDamage
                     && crystalBot.canPlaceCrystal(pos2)) {
                     list.add(pos2);
                  }
               }
            }
         }

         list.sort(Comparator.comparingDouble(candidatePos -> top(candidatePos).distanceToSqr(vec)));

         for (int index2 = 0; index2 < list.size() && index2 < 12; index2++) {
            Vec3 vec3 = top((BlockPos)list.get(index2));
            float follow2 = follow(targetPlayer, vec3, rawDamage, gear2, singleTotem, damageScale);
            if (follow2 >= neededDamage && follow2 > plan2.follow && bearable(targetPlayer, vec3)) {
               plan2.base = (BlockPos)list.get(index2);
               plan2.follow = follow2;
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

      float selfDamage = AutoCrystalDamage.calculate(mc.level, mc.player, mc.player.getBoundingBox(), vec, null, false);
      boolean hasTotem = mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING) || mc.player.getMainHandItem().is(Items.TOTEM_OF_UNDYING);
      return (CrystalBot.INSTANCE == null || selfDamage <= CrystalBot.INSTANCE.maxSelfDamage.getValue()) && (hasTotem || selfDamage + 1.0F < health(mc.player));
   }

   private static float scale() {
      Difficulty difficulty = mc.level.getDifficulty();
      return difficulty == Difficulty.HARD ? 1.5F : (difficulty == Difficulty.NORMAL ? 1.0F : (difficulty == Difficulty.EASY ? 0.5F : 0.0F));
   }

   static ExecuteMath.Gear gear(LivingEntity target2) {
      int protectionLevel = 0;
      int blastProtectionLevel = 0;
      int armorPieceCount = 0;

      for (EquipmentSlot equipmentSlot : ARMOR) {
         ItemStack stack = target2.getItemBySlot(equipmentSlot);
         if (!stack.isEmpty()) {
            armorPieceCount++;
            int level2 = level(stack, Enchantments.PROTECTION);
            protectionLevel += level2;
            blastProtectionLevel += level2 + 2 * level(stack, Enchantments.BLAST_PROTECTION);
         }
      }

      if (protectionLevel == 0 && blastProtectionLevel == 0 && armorPieceCount > 0) {
         protectionLevel = 4 * armorPieceCount;
         blastProtectionLevel = protectionLevel + 8;
      }

      byte resistanceLevel = 0;
      if (target2 instanceof Player targetPlayer && FlowerClient.POTION != null) {
         PotionManager.EffectInfo effectInfo = FlowerClient.POTION.getEffect(targetPlayer, MobEffects.RESISTANCE);
         resistanceLevel = (byte)(effectInfo == null ? 0 : (effectInfo.amplifier < 0 ? 3 : effectInfo.amplifier + 1));
      }

      return new ExecuteMath.Gear(target2.getArmorValue(), (float)target2.getAttributeValue(Attributes.ARMOR_TOUGHNESS), protectionLevel, blastProtectionLevel, resistanceLevel);
   }

   private static boolean hidden(LivingEntity target2) {
      boolean hasArmor = false;

      for (EquipmentSlot equipmentSlot : ARMOR) {
         ItemStack stack = target2.getItemBySlot(equipmentSlot);
         hasArmor |= !stack.isEmpty();
         if (level(stack, Enchantments.PROTECTION) > 0 || level(stack, Enchantments.BLAST_PROTECTION) > 0) {
            return false;
         }
      }

      return hasArmor;
   }

   private static float seen(Player targetPlayer, int breachLevel) {
      List<float[]> list = TAKEN.get(targetPlayer.getUUID());
      float minDamage = Float.MAX_VALUE;
      int sampleCount = 0;
      if (list != null) {
         for (float[] array : list) {
            if ((int)array[0] == breachLevel) {
               minDamage = Math.min(minDamage, array[1]);
               sampleCount++;
            }
         }
      }

      return sampleCount < 2 ? 0.0F : minDamage;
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

      float rawDamage = ExecuteMath.drop(lastDrop, level(stack, Enchantments.DENSITY));
      return cap.getValue() <= 0.0 ? rawDamage : Math.min(rawDamage, cap.getValueFloat());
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
      int selectedSlot = mc.player.getInventory().getSelectedSlot();
      int slotLimit = mc.player.containerMenu == mc.player.inventoryMenu ? 36 : 9;
      ExecuteMath.Gear gear2 = targetPlayer == null ? new ExecuteMath.Gear(20.0F, 12.0F, 16, 16, 0) : gear(targetPlayer);
      int bestSlot = -1;
      float bestDamage = 0.0F;

      for (int index = -1; index < slotLimit; index++) {
         int candidateSlot = index < 0 ? selectedSlot : index;
         ItemStack stack = mc.player.getInventory().getItem(candidateSlot);
         if (stack.is(Items.MACE)) {
            float candidateDamage = ExecuteMath.mace(raw(stack), level(stack, Enchantments.BREACH), gear2);
            if (bestSlot < 0 || candidateDamage > bestDamage + 0.05F) {
               bestSlot = candidateSlot;
               bestDamage = candidateDamage;
            }
         }
      }

      return bestSlot;
   }

   public static int pick(int defaultSlot) {
      if (mc.player == null) {
         return defaultSlot;
      }

      int bestMace2 = bestMace != null && bestMace.getValue() ? bestMaceSlot(current instanceof Player targetPlayer ? targetPlayer : null) : -1;
      int chosenSlot = bestMace2 < 0 ? defaultSlot : (bestMace2 != mc.player.getInventory().getSelectedSlot() && bestMace2 < 9 ? MaceTempo.slot(bestMace2) : bestMace2);
      if (chosenSlot >= 0) {
         picked = mc.player.getInventory().getItem(chosenSlot >= 36 ? chosenSlot - 36 : chosenSlot);
      }

      return chosenSlot;
   }

   private static int crystalSlot() {
      return CrystalBot.INSTANCE != null && CrystalBot.INSTANCE.inventorySwap.getValue()
         ? InventoryUtil.findItemInventorySlot(Items.END_CRYSTAL)
         : InventoryUtil.findItem(Items.END_CRYSTAL);
   }

   private static void place(BlockPos pos, long now) {
      if (placedBase != null) {
         if (now - placedAt < Math.max(200L, roundTrip() + 130L)) {
            return;
         }

         AVOID.put(placedBase, now + 1000L);
         boolean matches = placedBase.equals(pos);
         placedBase = null;
         if (matches) {
            return;
         }
      }

      boolean offhandCrystal = mc.player.getOffhandItem().is(Items.END_CRYSTAL);
      boolean inventorySwap2 = CrystalBot.INSTANCE.inventorySwap.getValue();
      int selectedSlot = mc.player.getInventory().getSelectedSlot();
      int crystalSlotIndex = offhandCrystal ? -1 : crystalSlot();
      if ((offhandCrystal || crystalSlotIndex >= 0) && EntityUtil.inInventory()) {
         if (!offhandCrystal) {
            swap(crystalSlotIndex, inventorySwap2);
         }

         try {
            InteractionHand interactionHand = offhandCrystal ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            BlockHitResult blockHitResult = new BlockHitResult(top(pos), Direction.UP, pos, false);
            Module.sendSequencedPacket(sequence -> new ServerboundUseItemOnPacket(interactionHand, blockHitResult, sequence));
            mc.getConnection().send(new ServerboundSwingPacket(interactionHand));
            placedBase = pos;
            placedAt = now;
         } finally {
            if (!offhandCrystal) {
               swap(inventorySwap2 ? crystalSlotIndex : selectedSlot, inventorySwap2);
               if (inventorySwap2) {
                  EntityUtil.syncInventory();
               }
            }
         }
      }
   }

   private static void swap(int slot, boolean useInventorySwap) {
      if (useInventorySwap) {
         InventoryUtil.inventorySwap(slot, mc.player.getInventory().getSelectedSlot());
      } else {
         InventoryUtil.switchToSlot(slot);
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
         long now = System.currentTimeMillis();
         long[] array = LABELS.get(targetPlayer.getId());
         if (array == null || now - array[0] > 100L) {
            if (LABELS.size() > 200) {
               LABELS.clear();
            }

            array = new long[]{now, plan(targetPlayer) != null ? 1L : 0L};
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
         long now = System.currentTimeMillis();
         MaceExecute.Shot shot2 = shot;
         if (packet instanceof ClientboundDamageEventPacket clientboundDamageEventPacket) {
            if (HURT.size() > 200) {
               HURT.clear();
            }

            HURT.put(clientboundDamageEventPacket.entityId(), now);
            boolean fromPlayerMace = clientboundDamageEventPacket.sourceCauseId() == mc.player.getId() && clientboundDamageEventPacket.sourceType().is(DamageTypes.MACE_SMASH);
            boolean matchesShot = shot2 != null && now - shot2.sentAt < 1200L && shot2.target.getId() == clientboundDamageEventPacket.entityId();
            if (matchesShot && fromPlayerMace) {
               shot2.hit = true;
               shot2.hitAt = shot2.hitAt == 0L ? now : shot2.hitAt;
            }

            if (fromPlayerMace && (!matchesShot || !shot2.crystalSent) && mc.level.getEntity(clientboundDamageEventPacket.entityId()) instanceof Player targetPlayer) {
               sample = new MaceExecute.Sample(targetPlayer, health(targetPlayer), now, level(used, Enchantments.BREACH));
            } else if (sample != null && sample.target.getId() == clientboundDamageEventPacket.entityId()) {
               sample = null;
            }
         } else if (packet instanceof ClientboundEntityEventPacket clientboundEntityEventPacket) {
            byte eventId = clientboundEntityEventPacket.getEventId();
            Entity entity = eventId != 35 && eventId != 3 ? null : clientboundEntityEventPacket.getEntity(mc.level);
            if (entity == null) {
               return;
            }

            if (sample != null && sample.target == entity) {
               sample = null;
            }

            if (shot2 != null && shot2.target.getId() == entity.getId()) {
               if (eventId == 3) {
                  shot2.dead = true;
                  shot2.deadAt = shot2.deadAt == 0L ? now : shot2.deadAt;
               } else {
                  shot2.pops++;
                  shot2.popAt = shot2.popAt == 0L ? now : shot2.popAt;
               }
            }
         } else if (packet instanceof ClientboundPlayerPositionPacket && shot2 != null && now - shot2.sentAt < 800L) {
            shot2.corrected = true;
         }
      }
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      background(event);
      if (!event.isPost() && mc.player != null && mc.level != null) {
         long now = System.currentTimeMillis();
         MaceExecute.Sample sample2 = sample;
         if (sample2 != null) {
            float damageDealt = sample2.before - health(sample2.target);
            if (damageDealt > 0.5F || now - sample2.at > 250L) {
               sample = null;
               if (damageDealt > 0.5F && sample2.target.isAlive()) {
                  if (hidden(sample2.target)) {
                     List list = TAKEN.computeIfAbsent(sample2.target.getUUID(), uUID -> new ArrayList<>());
                     list.add(new float[]{sample2.breach, damageDealt});
                     if (list.size() > 3) {
                        list.remove(0);
                     }
                  } else {
                     measure(ExecuteMath.rawFrom(damageDealt, sample2.breach, gear(sample2.target)));
                  }
               }
            }
         }

         MaceExecute.Shot shot2 = shot;
         if (shot2 != null) {
            shot2.dead = shot2.dead | shot2.target.isDeadOrDying();
            shot2.deadAt = shot2.dead && shot2.deadAt == 0L ? now : shot2.deadAt;
            long popOrHitTime = shot2.popAt != 0L ? shot2.popAt : shot2.hitAt;
            if (shot2.left < 0.0F && popOrHitTime != 0L && now - popOrHitTime >= 100L) {
               shot2.left = health(shot2.target);
            }

            if (shot2.dead || now - shot2.sentAt > 1200L) {
               shot = null;
               if (report.getValue() && owner != null) {
                  owner.sendMessage(describe(shot2));
               }
            }
         }
      }
   }

   private static void measure(float rawDamage) {
      boolean firstSample = measured() == null;
      MEASURED.add(rawDamage);
      if (MEASURED.size() > 7) {
         MEASURED.remove(0);
      }

      if (firstSample && measured() != null && report.getValue() && owner != null) {
         owner.sendMessage(String.format(Locale.ROOT, "§7[斩杀] §f实测锤子减伤前伤害 %.1f，之后按这个算", measured()));
      }
   }

   private static String describe(MaceExecute.Shot shot2) {
      MaceExecute.Plan plan2 = shot2.plan;
      long impactTime = shot2.hitAt != 0L ? shot2.hitAt : shot2.sentAt + roundTrip();
      long comboWindow = shot2.hitAt != 0L ? 100L : 250L;
      boolean poppedInWindow = shot2.popAt != 0L && shot2.popAt - impactTime <= comboWindow;
      boolean diedInWindow = shot2.deadAt != 0L && shot2.deadAt - (poppedInWindow ? shot2.popAt : impactTime) <= comboWindow;
      String text;
      if (diedInWindow) {
         text = poppedInWindow ? "§a连招击杀：爆图腾的同时炸死" : "§a连招击杀";
      } else if (poppedInWindow) {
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

      if (!diedInWindow && shot2.deadAt != 0L) {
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

      Plan(float targetHealth, boolean hasTotem, float maceDamage) {
         this.health = targetHealth;
         this.totem = hasTotem;
         this.mace = maceDamage;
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

      Sample(Player targetPlayer, float y, long sampleTime, int breachLevel) {
         this.target = targetPlayer;
         this.before = y;
         this.at = sampleTime;
         this.breach = breachLevel;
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

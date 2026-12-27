package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.DeathEvent;
import Evelyn.client.api.events.impl.GameLeftEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.Render3DEvent;
import Evelyn.client.api.utils.math.MathUtil;
import Evelyn.client.api.utils.render.ColorUtil;
import Evelyn.client.api.utils.render.ScreenEffectBounds;
import Evelyn.client.api.utils.render.WorldBillboard;
import Evelyn.client.api.utils.render.WorldTextRenderer;
import Evelyn.client.chat.ChatClient;
import Evelyn.client.chat.EnemyLabels;
import Evelyn.client.chat.PlayerNameLabels;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.combat.MaceExecute;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.awt.Color;
import java.text.DecimalFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.locale.Language;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class NameTags extends Module {
   public static NameTags INSTANCE;
   private static final Identifier HEART_CONTAINER = Identifier.withDefaultNamespace("hud/heart/container");
   private static final Identifier HEART_FULL = Identifier.withDefaultNamespace("hud/heart/full");
   private static final Identifier HEART_HALF = Identifier.withDefaultNamespace("hud/heart/half");
   private static final Identifier HEART_POISONED_FULL = Identifier.withDefaultNamespace("hud/heart/poisoned_full");
   private static final Identifier HEART_POISONED_HALF = Identifier.withDefaultNamespace("hud/heart/poisoned_half");
   private static final Identifier HEART_ABSORBING_FULL = Identifier.withDefaultNamespace("hud/heart/absorbing_full");
   private static final Identifier HEART_ABSORBING_HALF = Identifier.withDefaultNamespace("hud/heart/absorbing_half");
   private static final Identifier ARMOR_EMPTY = Identifier.withDefaultNamespace("hud/armor_empty");
   private static final Identifier ARMOR_HALF = Identifier.withDefaultNamespace("hud/armor_half");
   private static final Identifier ARMOR_FULL = Identifier.withDefaultNamespace("hud/armor_full");
   private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   private static final int CACHE_LIMIT = 512;
   private final Map<Object, Int2ObjectOpenHashMap<NameTags.EquipmentText>> map = new HashMap<>();
   private final Long2ObjectOpenHashMap<NameTags.DurabilityText> long2ObjectOpenHashMap = new Long2ObjectOpenHashMap();
   private int enchantCacheSize;
   private Language language2;
   private Font font2;
   private boolean unicodeGlyphs;
   private boolean japaneseGlyphs;
   final EnumSetting<NameTags.Mode> modeConfig = this.add(new EnumSetting<>("Mode", NameTags.Mode.Alien));
   final ColorSetting colorConfig = this.add(new ColorSetting("Color", new Color(255, 255, 255)));
   final ColorSetting friendConfig = this.add(new ColorSetting("Friend", new Color(155, 155, 255)).injectBoolean(true));
   final ColorSetting ircConfig = this.add(new ColorSetting("IRC", new Color(255, 85, 255)).injectBoolean(true));
   final ColorSetting invisibleConfig = this.add(new ColorSetting("Invisible", new Color(200, 200, 200)).injectBoolean(true));
   final ColorSetting died = this.add(new ColorSetting("Died", new Color(180, 0, 0)).injectBoolean(true));
   final ColorSetting sneakingConfig = this.add(new ColorSetting("Sneaking", new Color(200, 200, 0)).injectBoolean(true));
   final ColorSetting rectConfig = this.add(new ColorSetting("Rectangle", new Color(0, 0, 0, 100)).injectBoolean(true));
   final ColorSetting trollHackBoxColor = this.add(
      new ColorSetting("TrollBoxColor", new Color(0, 0, 0, 130), () -> this.modeConfig.is(NameTags.Mode.TrollHack))
   );
   final EnumSetting<NameTags.MainHandSide> mainHandSideConfig = this.add(
      new EnumSetting<>("MainHand", NameTags.MainHandSide.Right, () -> this.modeConfig.is(NameTags.Mode.TrollHack))
   );
   final BooleanSetting armorConfig = this.add(new BooleanSetting("Armor", true).setParent());
   final BooleanSetting drawItemConfig = this.add(new BooleanSetting("DrawItem", true, this.armorConfig::isOpen));
   final BooleanSetting itemCountConfig = this.add(new BooleanSetting("ItemCount", true, this.armorConfig::isOpen));
   final SliderSetting armorXConfig = this.add(
      new SliderSetting(
         "ArmorX",
         0.0,
         -100.0,
         100.0,
         0.5,
         this.armorConfig::isOpen
      )
   );
   final SliderSetting armorYConfig = this.add(
      new SliderSetting(
         "ArmorY",
         -20.0,
         -100.0,
         100.0,
         0.5,
         this.armorConfig::isOpen
      )
   );
   final SliderSetting armorScaleConfig = this.add(
      new SliderSetting(
         "ArmorScale",
         1.0,
         0.25,
         3.0,
         0.05,
         this.armorConfig::isOpen
      )
   );
   final SliderSetting armorSpacingConfig = this.add(
      new SliderSetting(
         "ArmorSpacing",
         16.0,
         8.0,
         32.0,
         0.5,
         this.armorConfig::isOpen
      )
   );
   final BooleanSetting enchantmentsConfig = this.add(new BooleanSetting("Enchantments", true));
   final BooleanSetting durabilityConfig = this.add(new BooleanSetting("Durability", true).setParent());
   final BooleanSetting forceBarConfig = this.add(new BooleanSetting("ForceBar", true, this.durabilityConfig::isOpen));
   final BooleanSetting itemNameConfig = this.add(new BooleanSetting("ItemName", false));
   final BooleanSetting entityIdConfig = this.add(new BooleanSetting("EntityId", false));
   final BooleanSetting gamemodeConfig = this.add(new BooleanSetting("Gamemode", false));
   final BooleanSetting pingConfig = this.add(new BooleanSetting("Ping", true));
   final BooleanSetting healthConfig = this.add(new BooleanSetting("Health", true));
   final EnumSetting<NameTags.HealthMode> healthModeConfig = this.add(new EnumSetting<>("HealthMode", NameTags.HealthMode.Text, this.healthConfig::getValue));
   final SliderSetting vanillaHealthXConfig = this.add(
      new SliderSetting(
         "HealthX",
         0.0,
         -100.0,
         100.0,
         0.5,
         () -> this.healthConfig.getValue() && this.healthModeConfig.is(NameTags.HealthMode.Vanilla)
      )
   );
   final SliderSetting vanillaHealthYConfig = this.add(
      new SliderSetting(
         "HealthY",
         22.0,
         -100.0,
         100.0,
         0.5,
         () -> this.healthConfig.getValue() && this.healthModeConfig.is(NameTags.HealthMode.Vanilla)
      )
   );
   final SliderSetting vanillaHealthScaleConfig = this.add(
      new SliderSetting(
         "HealthScale",
         1.0,
         0.25,
         3.0,
         0.05,
         () -> this.healthConfig.getValue() && this.healthModeConfig.is(NameTags.HealthMode.Vanilla)
      )
   );
   final SliderSetting vanillaArmorXConfig = this.add(
      new SliderSetting(
         "ArmorBarX",
         0.0,
         -100.0,
         100.0,
         0.5,
         () -> this.healthConfig.getValue() && this.healthModeConfig.is(NameTags.HealthMode.Vanilla)
      )
   );
   final SliderSetting vanillaArmorYConfig = this.add(
      new SliderSetting(
         "ArmorBarY",
         0.0,
         -100.0,
         100.0,
         0.5,
         () -> this.healthConfig.getValue() && this.healthModeConfig.is(NameTags.HealthMode.Vanilla)
      )
   );
   final SliderSetting vanillaArmorScaleConfig = this.add(
      new SliderSetting(
         "ArmorBarScale",
         1.0,
         0.25,
         3.0,
         0.05,
         () -> this.healthConfig.getValue() && this.healthModeConfig.is(NameTags.HealthMode.Vanilla)
      )
   );
   final BooleanSetting autoFillArmorConfig = this.add(
      new BooleanSetting("AutoFillArmor", true, () -> this.healthConfig.getValue() && this.healthModeConfig.is(NameTags.HealthMode.Vanilla))
   );
   final BooleanSetting totemsConfig = this.add(new BooleanSetting("Totems", false));
   final BooleanSetting shulkerPlacedConfig = this.add(new BooleanSetting("ShulkerPlaced", false));
   final SliderSetting scaleConfig = this.add(
      new SliderSetting(
         "Scale",
         1.0,
         0.0,
         3.0,
         0.1
      )
   );
   final SliderSetting nameXConfig = this.add(
      new SliderSetting(
         "NameX",
         0.0,
         -100.0,
         100.0,
         0.5
      )
   );
   final SliderSetting nameYConfig = this.add(
      new SliderSetting(
         "NameY",
         0.0,
         -100.0,
         100.0,
         0.5
      )
   );
   final BooleanSetting fixedScaleConfig = this.add(new BooleanSetting("FixedScale", false));
   final BooleanSetting factorConfig = this.add(new BooleanSetting("Factor", true).setParent());
   final SliderSetting scalingConfig = this.add(
      new SliderSetting(
         "Scaling",
         1.0,
         0.0,
         3.0,
         0.1,
         this.factorConfig::isOpen
      )
   );
   final SliderSetting distanceConfig = this.add(
      new SliderSetting(
         "Distance",
         6.0,
         0.0,
         20.0,
         0.1,
         this.factorConfig::isOpen
      )
   );
   final SliderSetting heightConfig = this.add(
      new SliderSetting(
         "Height",
         0.0,
         -3.0,
         3.0,
         0.01
      )
   );
   final DecimalFormat df = new DecimalFormat("0.0");
   private static int renderCounter = 0;
   private static final long PLACEMENT_WINDOW_MS = 1250L;
   private static final double PLACEMENT_SEARCH_RADIUS = 6.5;
   private final Map<UUID, Integer> map2 = new ConcurrentHashMap<>();
   private final Set<BlockPos> set = ConcurrentHashMap.newKeySet();
   private final Map<UUID, NameTags.PlacementSwing> map3 = new ConcurrentHashMap<>();
   private final Map<UUID, Long> map4 = new ConcurrentHashMap<>();

   public NameTags() {
      super("NameTags", "Renders info on player NameTags", Module.Category.Render);
      this.setChinese("名字标签");
      INSTANCE = this;
      ChatClient.ensureUsersPolling();
   }

   @EventListener
   public void onPacketReceive(PacketEvent.MainReceive event) {
      if (mc.level != null && mc.player != null) {
         if (event.getPacket() instanceof ClientboundAnimatePacket packet) {
            this.handleAnimatePacket(packet);
         } else if (event.getPacket() instanceof ClientboundSetEquipmentPacket packet) {
            this.handleEquipmentPacket(packet);
         } else if (event.getPacket() instanceof ClientboundBlockUpdatePacket packet) {
            this.handleBlockUpdate(packet.getPos(), packet.getBlockState());
         } else if (event.getPacket() instanceof ClientboundSectionBlocksUpdatePacket packet) {
            packet.runUpdates(this::handleBlockUpdate);
         }
      }
   }

   private void handleAnimatePacket(ClientboundAnimatePacket packet) {
      int animation = packet.getAction();
      if (animation == 0 || animation == 3) {
         if (mc.level.getEntity(packet.getId()) instanceof Player player && player != mc.player && player.isAlive()) {
            InteractionHand hand = animation == 3 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            boolean shulkerHeld = isShulkerBox(player.getItemInHand(hand));
            this.map3.put(player.getUUID(), new NameTags.PlacementSwing(System.currentTimeMillis(), player.position(), shulkerHeld));
            this.pruneExpiredEntries();
         }
      }
   }

   private void handleEquipmentPacket(ClientboundSetEquipmentPacket packet) {
      boolean equippedShulker = packet.getSlots()
         .stream()
         .anyMatch(pair -> (pair.getFirst() == EquipmentSlot.MAINHAND || pair.getFirst() == EquipmentSlot.OFFHAND) && isShulkerBox((ItemStack)pair.getSecond()));
      if (equippedShulker) {
         if (mc.level.getEntity(packet.getEntity()) instanceof Player player && player != mc.player) {
            this.map4.put(player.getUUID(), System.currentTimeMillis());
         }
      }
   }

   private void handleBlockUpdate(BlockPos packetPos, BlockState newState) {
      boolean newShulker = newState.getBlock() instanceof ShulkerBoxBlock;
      if (!newShulker) {
         this.set.remove(packetPos);
      } else {
         BlockPos pos = packetPos.immutable();
         boolean oldShulker = mc.level.getBlockState(pos).getBlock() instanceof ShulkerBoxBlock;
         if (oldShulker) {
            this.set.add(pos);
         } else if (this.set.add(pos)) {
            Player placer = this.findPlacer(pos);
            if (placer != null) {
               this.map2.merge(placer.getUUID(), 1, Integer::sum);
            }

            if (this.set.size() > 8192) {
               this.set.clear();
            }
         }
      }
   }

   private Player findPlacer(BlockPos pos) {
      long now = System.currentTimeMillis();
      Vec3 center = pos.getCenter();
      double maxDistanceSq = 42.25;
      Player bestPlayer = null;
      double bestScore = 1.7976931348623157e+308;

      for (Player player : mc.level.players()) {
         if (player != mc.player && player.isAlive()) {
            UUID uuid = player.getUUID();
            NameTags.PlacementSwing swing = this.map3.get(uuid);
            boolean recentSwing = swing != null && now - swing.time() <= 1250L;
            boolean recentEquip = now - this.map4.getOrDefault(uuid, 0L) <= 1250L;
            boolean holdingShulker = isShulkerBox(player.getMainHandItem()) || isShulkerBox(player.getOffhandItem());
            double liveDistanceSq = player.distanceToSqr(center);
            double swingDistanceSq = recentSwing ? swing.playerPos().distanceToSqr(center) : 1.7976931348623157e+308;
            double distanceSq = Math.min(liveDistanceSq, swingDistanceSq);
            if (!(distanceSq > maxDistanceSq)) {
               double score = distanceSq;
               if (recentSwing) {
                  score -= swing.shulkerHeld() ? 100.0 : 30.0;
               }

               if (recentEquip) {
                  score -= 70.0;
               }

               if (holdingShulker) {
                  score -= 55.0;
               }

               BlockPos feet = player.blockPosition();
               if (feet.getX() == pos.getX() && feet.getZ() == pos.getZ() && Math.abs(feet.getY() - pos.getY()) <= 2) {
                  score -= 20.0;
               }

               if (score < bestScore) {
                  bestScore = score;
                  bestPlayer = player;
               }
            }
         }
      }

      return bestPlayer;
   }

   private static boolean isShulkerBox(ItemStack stack) {
      return !stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof ShulkerBoxBlock;
   }

   private void pruneExpiredEntries() {
      if (this.map3.size() >= 256 || this.map4.size() >= 256) {
         long cutoff = System.currentTimeMillis() - 2500L;
         this.map3.entrySet().removeIf(entry -> entry.getValue().time() < cutoff);
         this.map4.entrySet().removeIf(entry -> entry.getValue() < cutoff);
      }
   }

   @EventListener
   public void onDeath(DeathEvent event) {
      Player player = event.getPlayer();
      if (player != null) {
         UUID uuid = player.getUUID();
         this.map2.remove(uuid);
         this.map3.remove(uuid);
         this.map4.remove(uuid);
      }
   }

   @EventListener
   public void onGameLeft(GameLeftEvent event) {
      this.set.clear();
      this.map3.clear();
      this.map4.clear();
      this.clearCaches();
   }

   @Override
   public void onEnable() {
      this.clearCaches();
   }

   @Override
   public void onDisable() {
      this.clearCaches();
   }

   private void clearCaches() {
      this.map.clear();
      this.enchantCacheSize = 0;
      this.long2ObjectOpenHashMap.clear();
      this.language2 = null;
      this.font2 = null;
   }

   private void refreshCacheKey() {
      Language language = Language.getInstance();
      boolean unicode = (Boolean)mc.options.forceUnicodeFont().get();
      boolean japanese = (Boolean)mc.options.japaneseGlyphVariants().get();
      if (language != this.language2 || mc.font != this.font2 || unicode != this.unicodeGlyphs || japanese != this.japaneseGlyphs) {
         this.clearCaches();
         this.language2 = language;
         this.font2 = mc.font;
         this.unicodeGlyphs = unicode;
         this.japaneseGlyphs = japanese;
      }
   }

   private NameTags.EquipmentText getEnchantmentText(Holder<Enchantment> enchantment, int level) {
      ResourceKey<Enchantment> registryKey = (ResourceKey<Enchantment>)enchantment.unwrapKey().orElse(null);
      String directName = registryKey == null ? ((Enchantment)enchantment.value()).description().getString() : null;
      Object cacheKey = registryKey == null ? directName : registryKey;
      Int2ObjectOpenHashMap<NameTags.EquipmentText> levels = this.map.get(cacheKey);
      NameTags.EquipmentText cached = levels == null ? null : (NameTags.EquipmentText)levels.get(level);
      if (cached != null) {
         return cached;
      }

      String name = directName == null ? ((Enchantment)enchantment.value()).description().getString() : directName;
      String text;
      if (enchantment.is(Enchantments.VANISHING_CURSE) || name.contains("Vanish")) {
         text = "§cVan";
      } else if (!enchantment.is(Enchantments.BINDING_CURSE) && !name.contains("Bind")) {
         int maxLength = level > 1 ? 2 : 3;
         int length = name.codePointCount(0, name.length());
         text = name.substring(0, name.offsetByCodePoints(0, Math.min(maxLength, length))) + level;
      } else {
         text = "§cBind";
      }

      cached = new NameTags.EquipmentText(text, mc.font.width(text));
      if (this.enchantCacheSize >= 512) {
         this.map.clear();
         this.enchantCacheSize = 0;
         levels = null;
      }

      if (levels == null) {
         levels = new Int2ObjectOpenHashMap();
         this.map.put(cacheKey, levels);
      }

      levels.put(level, cached);
      this.enchantCacheSize++;
      return cached;
   }

   private NameTags.DurabilityText getDurabilityText(ItemStack stack) {
      int max = stack.getMaxDamage();
      int damage = stack.getDamageValue();
      long key = (long)max << 32 | damage & 4294967295L;
      NameTags.DurabilityText cached = (NameTags.DurabilityText)this.long2ObjectOpenHashMap.get(key);
      if (cached == null) {
         float remaining = (float)(max - damage) / max;
         String percent = Integer.toString((int)(remaining * 100.0F));
         cached = new NameTags.DurabilityText(
            percent,
            percent + "%",
            mc.font.width(percent),
            ColorUtil.hslToColor(
                  remaining * 120.0F,
                  100.0F,
                  50.0F,
                  1.0F
               )
               .getRGB()
         );
         if (this.long2ObjectOpenHashMap.size() >= 512) {
            this.long2ObjectOpenHashMap.clear();
         }

         this.long2ObjectOpenHashMap.put(key, cached);
      }

      return cached;
   }

   private static ItemStack getEquipmentStack(Player player, int index, boolean mainHandLeft) {
      if (index == 0) {
         return mainHandLeft ? player.getMainHandItem() : player.getOffhandItem();
      } else if (index == 5) {
         return mainHandLeft ? player.getOffhandItem() : player.getMainHandItem();
      } else {
         return player.getItemBySlot(ARMOR_SLOTS[index - 1]);
      }
   }

   @EventListener
   public void onRender3D(Render3DEvent event) {
      if (NameTags.renderCounter < 400) {
         NameTags.renderCounter++;
         if (NameTags.renderCounter == 320) {
            boolean missing = false;

            try {
            } catch (Throwable t) {
               missing = true;
            }
         }
      }

      this.refreshCacheKey();

      try (
         WorldTextRenderer.Batch textBatch = WorldTextRenderer.batch();
         WorldBillboard.SpriteBatch statusBatch = WorldBillboard.sprites();
         WorldBillboard.EquipmentBatch equipmentBatch = WorldBillboard.equipment();
      ) {
         if (mc.gameRenderer != null && mc.getCameraEntity() != null) {
            if (this.modeConfig.is(NameTags.Mode.Alien)) {
               this.renderAlien(event);
            } else if (this.modeConfig.is(NameTags.Mode.TrollHack)) {
               this.renderTrollHack(event);
            }
         }
      } finally {
         WorldBillboard.endItemFrame();
      }
   }

   private void renderTrollHack(Render3DEvent event) {
      Camera camera = mc.gameRenderer.getMainCamera();
      PoseStack matrixStack = new PoseStack();

      for (Player player : (FlowerClient.THREAD != null ? FlowerClient.THREAD.getPlayers() : mc.level.players())) {
         if (ScreenEffectBounds.visible(player, 512)
            && (this.died.booleanValue || player.isAlive())
            && (player != mc.player || !mc.options.getCameraType().isFirstPerson())
            && (this.invisibleConfig.booleanValue || !player.isInvisible())) {
            Vec3 renderPosition = MathUtil.getRenderPosition(player, event.tickDelta);
            double x = renderPosition.x();
            double y = renderPosition.y();
            double z = renderPosition.z();
            this.renderTrollHackTag(player, x, y, z, camera, matrixStack);
         }
      }
   }

   private void renderTrollHackTag(Player entity, double x, double y, double z, Camera camera, PoseStack matrices) {
      Vec3 pos = camera.position();
      double eyeY = y
         + entity.getBbHeight()
         + (entity.isShiftKeyDown() ? 0.4F : 0.43F)
         + this.heightConfig.getValueFloat();
      float scale = (float)(
         -0.025F * this.scaleConfig.getValueFloat()
            + (
               this.factorConfig.getValue()
                     && !this.fixedScaleConfig.getValue()
                     && pos.distanceToSqr(x, eyeY, z) > this.distanceConfig.getValueFloat() * this.distanceConfig.getValueFloat()
                  ? (Math.sqrt(pos.distanceToSqr(x, eyeY, z)) - this.distanceConfig.getValueFloat())
                     * -0.0024999999441206455
                     * this.scalingConfig.getValueFloat()
                  : 0.0
            )
      );
      matrices.pushPose();
      matrices.mulPose(Axis.XP.rotationDegrees(camera.xRot()));
      matrices.mulPose(Axis.YP.rotationDegrees(camera.yRot() + 180.0F));
      matrices.translate(
         x - pos.x(),
         eyeY
            - pos.y()
            + (scale / -0.025F - 1.0F) / 4.0F
            + this.computeTagYOffset(entity, scale),
         z - pos.z()
      );
      matrices.mulPose(Axis.YP.rotationDegrees(-camera.yRot()));
      matrices.mulPose(Axis.XP.rotationDegrees(camera.xRot()));
      matrices.scale(scale, scale, -1.0F);
      this.renderTrollHackEquipment(matrices, entity);
      this.renderTrollHackName(matrices, entity);
      if (this.healthConfig.getValue() && this.healthModeConfig.is(NameTags.HealthMode.Vanilla)) {
         this.renderVanillaHealth(matrices, entity);
      }

      matrices.popPose();
   }

   private void renderTrollHackEquipment(PoseStack matrices, Player player) {
      if (this.armorConfig.getValue()) {
         matrices.pushPose();
         matrices.translate(this.armorXConfig.getValueFloat(), this.armorYConfig.getValueFloat(), 0.0F);
         float armorScale = this.armorScaleConfig.getValueFloat();
         matrices.scale(armorScale, armorScale, 1.0F);
         boolean mainHandLeft = this.mainHandSideConfig.is(NameTags.MainHandSide.Left);
         float spacing = this.armorSpacingConfig.getValueFloat();
         float startX = -spacing * 2.5F - 8.0F;
         float itemY = 0.0F;
         int maxEnchantCount = 0;

         for (int i = 0; i < 6; i++) {
            ItemStack stack = getEquipmentStack(player, i, mainHandLeft);
            if (!stack.isEmpty()) {
               float currentX = startX + spacing * i;
               if (this.drawItemConfig.getValue()) {
                  this.drawItem(matrices, stack, currentX, itemY);
               }

               this.drawItemOverlay(matrices, stack, currentX, itemY + 1.5F);
               if (stack.isDamageableItem() && this.durabilityConfig.getValue()) {
                  NameTags.DurabilityText durability = this.getDurabilityText(stack);
                  matrices.pushPose();
                  matrices.translate(currentX + 8.0F, itemY + 18.0F, 0.0F);
                  matrices.scale(0.6F, 0.6F, 1.0F);
                  this.drawText(matrices, durability.percent(), -durability.width() / 2.0F, 0.0F, durability.color());
                  matrices.popPose();
               }

               if (this.enchantmentsConfig.getValue()) {
                  int enchSize = stack.getEnchantments().size();
                  if (enchSize > maxEnchantCount) {
                     maxEnchantCount = enchSize;
                  }

                  matrices.pushPose();
                  matrices.translate(currentX + 8.0F, itemY, 0.0F);
                  matrices.scale(0.5F, 0.5F, 1.0F);
                  this.renderTrollHackEnchantments(matrices, stack);
                  matrices.popPose();
               }
            }
         }

         ItemStack heldItem = player.getMainHandItem();
         if (!heldItem.isEmpty() && this.itemNameConfig.getValue()) {
            matrices.pushPose();
            matrices.translate(
               0.0F, itemY - 6.0F - maxEnchantCount * 4.5F, 0.0F
            );
            matrices.scale(0.5F, 0.5F, 1.0F);
            String itemName = heldItem.getHoverName().getString();
            float nameWidth = mc.font.width(itemName);
            this.drawText(matrices, itemName, -nameWidth / 2.0F, 0.0F, -1);
            matrices.popPose();
         }

         matrices.popPose();
      }
   }

   private void renderTrollHackEnchantments(PoseStack matrixStack, ItemStack itemStack) {
      if (itemStack.getItem() == Items.ENCHANTED_GOLDEN_APPLE) {
         float strWidth = mc.font.width("God");
         this.drawText(matrixStack, "God", -strWidth / 2.0F, -9.0F, -3977663);
      } else if (itemStack.isEnchanted()) {
         ItemEnchantments enchants = EnchantmentHelper.getEnchantmentsForCrafting(itemStack);
         float yOffset = -9.0F;

         for (Holder<Enchantment> enchantment : enchants.keySet()) {
            NameTags.EquipmentText text = this.getEnchantmentText(enchantment, enchants.getLevel(enchantment));
            this.drawText(matrixStack, text.text(), -text.width() / 2.0F, yOffset, -1);
            yOffset -= 9.0F;
         }
      }
   }

   private void renderTrollHackName(PoseStack matrices, Player player) {
      matrices.pushPose();
      matrices.translate(this.nameXConfig.getValueFloat(), this.nameYConfig.getValueFloat(), 0.0F);
      String mcName = player.getGameProfile().name();
      String ircPrefix = PlayerNameLabels.prefix(mcName);
      String name = MaceExecute.suffix(ircPrefix.concat(mcName), player);
      String ping = this.pingConfig.getValue() ? this.getPingString(player) + "ms" : "";
      boolean drawHp = this.healthConfig.getValue() && this.healthModeConfig.is(NameTags.HealthMode.Text);
      double health = player.getHealth() + player.getAbsorptionAmount();
      String hpStr = drawHp ? this.df.format(health) : "";
      int shulkerPlaced = this.shulkerPlacedConfig.getValue() ? this.getPlacedShulkerCount(player) : 0;
      String shulkerStr = shulkerPlaced > 0 ? String.valueOf(shulkerPlaced) : "";
      float nameWidth = mc.font.width(name);
      float pingWidth = ping.isEmpty() ? 0.0F : mc.font.width(ping);
      float hpWidth = hpStr.isEmpty() ? 0.0F : mc.font.width(hpStr);
      float shulkerWidth = shulkerStr.isEmpty() ? 0.0F : mc.font.width(shulkerStr);
      float spaceWidth = mc.font.width(" ");
      float totalWidth = nameWidth;
      if (!ping.isEmpty()) {
         totalWidth += spaceWidth + pingWidth;
      }

      if (!hpStr.isEmpty()) {
         totalWidth += spaceWidth + hpWidth;
      }

      if (!shulkerStr.isEmpty()) {
         totalWidth += spaceWidth + shulkerWidth;
      }

      float startX = -totalWidth / 2.0F;
      if (this.rectConfig.booleanValue) {
         WorldBillboard.rectangle(
            matrices,
            startX - 2.0F,
            -1.0F,
            totalWidth + 4.0F,
            10.0F,
            this.trollHackBoxColor.getValue().getRGB()
         );
      }

      float currentX = startX;
      int nameColor = this.getNameColor(player);
      this.drawText(matrices, name, currentX, 0.0F, nameColor);
      currentX += nameWidth + (ping.isEmpty() && hpStr.isEmpty() && shulkerStr.isEmpty() ? 0.0F : spaceWidth);
      if (!ping.isEmpty()) {
         this.drawText(matrices, ping, currentX, 0.0F, ChatFormatting.DARK_GRAY.getColor());
         currentX += pingWidth + (hpStr.isEmpty() && shulkerStr.isEmpty() ? 0.0F : spaceWidth);
      }

      if (drawHp) {
         int hpColor = this.getHealthColor(health).getColor();
         this.drawText(matrices, hpStr, currentX, 0.0F, hpColor);
         currentX += hpWidth + (shulkerStr.isEmpty() ? 0.0F : spaceWidth);
         float maxBase = 20.0F;
         float maxAbs = 18.0F;
         float baseHp = Math.min(player.getHealth(), maxBase);
         float absHp = Math.min(player.getAbsorptionAmount(), maxAbs);
         float boxWidth = totalWidth + 4.0F;
         float greenWidth = baseHp / maxBase * boxWidth;
         float yellowWidth = absHp / maxAbs * boxWidth;
         WorldBillboard.rectangle(
            matrices,
            startX - 2.0F,
            9.5F,
            greenWidth,
            1.5F,
            new Color(50, 255, 50).getRGB()
         );
         if (absHp > 0.0F) {
            WorldBillboard.rectangle(
               matrices,
               startX - 2.0F,
               8.0F,
               yellowWidth,
               1.5F,
               new Color(255, 200, 0).getRGB()
            );
         }
      }

      if (!shulkerStr.isEmpty()) {
         this.drawText(matrices, shulkerStr, currentX, 0.0F, ChatFormatting.AQUA.getColor());
      }

      matrices.popPose();
   }

   private String getPingString(Player entity) {
      if (mc.getConnection() == null) {
         return "-1";
      }

      PlayerInfo entry = mc.getConnection().getPlayerInfo(entity.getUUID());
      return entry == null ? "-1" : String.valueOf(entry.getLatency());
   }

   private int getPlacedShulkerCount(Player player) {
      Integer count = this.map2.get(player.getUUID());
      return count == null ? 0 : count;
   }

   private ChatFormatting getHealthColor(double health) {
      if (health > 18.0) {
         return ChatFormatting.GREEN;
      } else if (health > 16.0) {
         return ChatFormatting.DARK_GREEN;
      } else if (health > 12.0) {
         return ChatFormatting.YELLOW;
      } else if (health > 8.0) {
         return ChatFormatting.GOLD;
      } else {
         return health > 4.0 ? ChatFormatting.RED : ChatFormatting.DARK_RED;
      }
   }

   private double computeTagYOffset(Player player, float nameTagScale) {
      float bottomPixels = this.nameYConfig.getValueFloat() + 10.0F;
      if (this.armorConfig.getValue()) {
         bottomPixels = Math.max(bottomPixels, this.armorYConfig.getValueFloat() + 22.0F * this.armorScaleConfig.getValueFloat());
      }

      if (this.healthConfig.getValue() && this.healthModeConfig.is(NameTags.HealthMode.Vanilla)) {
         float healthScale = this.vanillaHealthScaleConfig.getValueFloat();
         bottomPixels = Math.max(bottomPixels, this.vanillaHealthYConfig.getValueFloat() + 9.0F * healthScale);
         int baseContainers = Math.max(10, Mth.ceil(Math.max(1.0F, player.getMaxHealth()) / 2.0F));
         int absorptionIcons = Mth.ceil(Math.max(0.0F, player.getAbsorptionAmount()) / 2.0F);
         int heartRows = Math.max(1, (baseContainers + absorptionIcons + 9) / 10);
         boolean showArmorBar = player.getArmorValue() > 0
            || this.autoFillArmorConfig.getValue() && player != mc.player && !FlowerClient.FRIEND.isFriend(player);
         if (showArmorBar) {
            float armorBarY = this.vanillaHealthYConfig.getValueFloat()
               - heartRows * 10.0F * healthScale
               + this.vanillaArmorYConfig.getValueFloat();
            bottomPixels = Math.max(bottomPixels, armorBarY + 9.0F * this.vanillaArmorScaleConfig.getValueFloat());
         }
      }

      double downwardWorldSize = Math.max(0.0F, bottomPixels) * Math.abs(nameTagScale);
      return Math.max(0.0, downwardWorldSize - 0.38);
   }

   private void renderAlien(Render3DEvent event) {
      Camera camera = mc.gameRenderer.getMainCamera();
      PoseStack matrixStack = new PoseStack();

      for (Player player : (FlowerClient.THREAD != null ? FlowerClient.THREAD.getPlayers() : mc.level.players())) {
         if (ScreenEffectBounds.visible(player, 512)
            && (this.died.booleanValue || player.isAlive())
            && (player != mc.player || !mc.options.getCameraType().isFirstPerson())
            && (this.invisibleConfig.booleanValue || !player.isInvisible())) {
            String info = this.buildInfoString(player);
            Vec3 renderPosition = MathUtil.getRenderPosition(player, event.tickDelta);
            double x = renderPosition.x();
            double y = renderPosition.y();
            double z = renderPosition.z();
            int width = mc.font.width(info);
            float hwidth = width / 2.0F;
            this.renderAlienTag(info, hwidth, player, x, y, z, camera, matrixStack);
         }
      }
   }

   private void renderAlienTag(String info, float width, Player entity, double x, double y, double z, Camera camera, PoseStack matrices) {
      Vec3 pos = camera.position();
      double eyeY = y
         + entity.getBbHeight()
         + (entity.isShiftKeyDown() ? 0.4F : 0.43F)
         + this.heightConfig.getValueFloat();
      float scale = (float)(
         -0.025F * this.scaleConfig.getValueFloat()
            + (
               this.factorConfig.getValue()
                     && !this.fixedScaleConfig.getValue()
                     && pos.distanceToSqr(x, eyeY, z) > this.distanceConfig.getValueFloat() * this.distanceConfig.getValueFloat()
                  ? (Math.sqrt(pos.distanceToSqr(x, eyeY, z)) - this.distanceConfig.getValueFloat())
                     * -0.0024999999441206455
                     * this.scalingConfig.getValueFloat()
                  : 0.0
            )
      );
      matrices.pushPose();
      matrices.mulPose(Axis.XP.rotationDegrees(camera.xRot()));
      matrices.mulPose(Axis.YP.rotationDegrees(camera.yRot() + 180.0F));
      matrices.translate(
         x - pos.x(),
         eyeY
            - pos.y()
            + (scale / -0.025F - 1.0F) / 4.0F
            + this.computeTagYOffset(entity, scale),
         z - pos.z()
      );
      matrices.mulPose(Axis.YP.rotationDegrees(-camera.yRot()));
      matrices.mulPose(Axis.XP.rotationDegrees(camera.xRot()));
      matrices.scale(scale, scale, -1.0F);
      matrices.pushPose();
      matrices.translate(this.nameXConfig.getValueFloat(), this.nameYConfig.getValueFloat(), 0.0F);
      if (this.rectConfig.booleanValue) {
         WorldBillboard.rectangle(
            matrices,
            -width - 2.0F,
            -1.0F,
            width * 2.0F + 3.0F,
            10.0F,
            this.rectConfig.getValue().getRGB()
         );
      }

      this.drawText(matrices, info, -width, 0.0F, this.getNameColor(entity));
      matrices.popPose();
      if (this.armorConfig.getValue()) {
         this.renderAlienEquipment(matrices, entity);
      }

      if (this.healthConfig.getValue() && this.healthModeConfig.is(NameTags.HealthMode.Vanilla)) {
         this.renderVanillaHealth(matrices, entity);
      }

      matrices.popPose();
   }

   private void drawText(PoseStack matrices, String info, float x, float y, int color) {
      WorldTextRenderer.draw(matrices, info, x, y, color);
   }

   private void renderVanillaHealth(PoseStack matrices, Player player) {
      try (WorldBillboard.SpriteBatch sprites = WorldBillboard.sprites()) {
         float health = Math.max(0.0F, player.getHealth());
         float absorption = Math.max(0.0F, player.getAbsorptionAmount());
         int baseContainers = Math.max(10, Mth.ceil(Math.max(1.0F, player.getMaxHealth()) / 2.0F));
         int absorptionIcons = Mth.ceil(absorption / 2.0F);
         int totalHeartIcons = baseContainers + absorptionIcons;
         int heartRows = Math.max(1, (totalHeartIcons + 9) / 10);
         matrices.pushPose();
         matrices.translate(this.vanillaHealthXConfig.getValueFloat(), this.vanillaHealthYConfig.getValueFloat(), 0.0F);
         float iconScale = this.vanillaHealthScaleConfig.getValueFloat();
         matrices.scale(iconScale, iconScale, 1.0F);
         int heartColumns = Math.min(10, totalHeartIcons);
         int heartRowWidth = (heartColumns - 1) * 8 + 9;
         int heartStartX = -heartRowWidth / 2;
         boolean friend = FlowerClient.FRIEND.isFriend(player);

         for (int i = 0; i < totalHeartIcons; i++) {
            int row = i / 10;
            int column = i % 10;
            int iconX = heartStartX + column * 8;
            int iconY = -row * 10;
            WorldBillboard.sprite(matrices, HEART_CONTAINER, iconX, iconY, 9, 9);
            if (i < baseContainers) {
               float remaining = health - i * 2.0F;
               if (remaining >= 2.0F) {
                  WorldBillboard.sprite(matrices, friend ? HEART_POISONED_FULL : HEART_FULL, iconX, iconY, 9, 9);
               } else if (remaining > 0.0F) {
                  WorldBillboard.sprite(matrices, friend ? HEART_POISONED_HALF : HEART_HALF, iconX, iconY, 9, 9);
               }
            } else {
               int absorptionIndex = i - baseContainers;
               float remaining = absorption - absorptionIndex * 2.0F;
               if (remaining >= 2.0F) {
                  WorldBillboard.sprite(matrices, HEART_ABSORBING_FULL, iconX, iconY, 9, 9);
               } else if (remaining > 0.0F) {
                  WorldBillboard.sprite(matrices, HEART_ABSORBING_HALF, iconX, iconY, 9, 9);
               }
            }
         }

         matrices.popPose();
         int armor = Mth.clamp(player.getArmorValue(), 0, 20);
         boolean showArmorBar = armor > 0 || this.autoFillArmorConfig.getValue() && player != mc.player && !friend;
         if (showArmorBar) {
            float armorAnchorX = this.vanillaHealthXConfig.getValueFloat()
               + heartStartX * this.vanillaHealthScaleConfig.getValueFloat()
               + this.vanillaArmorXConfig.getValueFloat();
            float armorAnchorY = this.vanillaHealthYConfig.getValueFloat()
               - heartRows * 10.0F * this.vanillaHealthScaleConfig.getValueFloat()
               + this.vanillaArmorYConfig.getValueFloat();
            matrices.pushPose();
            matrices.translate(armorAnchorX, armorAnchorY, 0.0F);
            float armorBarScale = this.vanillaArmorScaleConfig.getValueFloat();
            matrices.scale(armorBarScale, armorBarScale, 1.0F);

            for (int i = 0; i < 10; i++) {
               int iconX = i * 8;
               int points = armor - i * 2;
               Identifier texture = points >= 2 ? ARMOR_FULL : (points == 1 ? NameTags.ARMOR_HALF : ARMOR_EMPTY);
               WorldBillboard.sprite(matrices, texture, iconX, 0, 9, 9);
            }

            matrices.popPose();
         }
      }
   }

   private void renderAlienEquipment(PoseStack matrixStack, Player player) {
      int displayCount = 0;
      int n11 = 0;

      for (int i = 0; i < 6; i++) {
         ItemStack stack = getEquipmentStack(player, i, true);
         if (!stack.isEmpty()) {
            displayCount++;
            n11 = Math.max(n11, stack.getEnchantments().size());
         }
      }

      float spacing = this.armorSpacingConfig.getValueFloat();
      float x = -(displayCount - 1) * spacing * 0.5F - 8.0F;
      matrixStack.pushPose();
      matrixStack.translate(this.armorXConfig.getValueFloat(), this.armorYConfig.getValueFloat(), 0.0F);
      float armorScale = this.armorScaleConfig.getValueFloat();
      matrixStack.scale(armorScale, armorScale, 1.0F);
      float y = 0.0F;

      for (int i = 0; i < 6; i++) {
         ItemStack stackx = getEquipmentStack(player, i, true);
         if (!stackx.isEmpty()) {
            if (this.drawItemConfig.getValue()) {
               this.drawItem(matrixStack, stackx, x, y + 1.0F);
            }

            this.drawItemOverlay(matrixStack, stackx, x, y + 2.5F);
            matrixStack.scale(0.5F, 0.5F, 0.5F);
            if (this.durabilityConfig.getValue()) {
               this.drawDurabilityText(matrixStack, stackx, x + 2.0F, y + 11.5F);
            }

            if (this.enchantmentsConfig.getValue()) {
               this.drawAlienEnchantments(matrixStack, stackx, x + 2.0F, y + 7.0F);
            }

            matrixStack.scale(2.0F, 2.0F, 2.0F);
            x += spacing;
         }
      }

      ItemStack heldItem = player.getMainHandItem();
      if (!heldItem.isEmpty()) {
         matrixStack.scale(0.5F, 0.5F, 0.5F);
         if (this.itemNameConfig.getValue()) {
            this.drawItemName(matrixStack, heldItem, y - 4.5F + this.getItemNameYOffset(n11));
         }

         matrixStack.scale(2.0F, 2.0F, 2.0F);
      }

      matrixStack.popPose();
   }

   private void drawItem(PoseStack matrixStack, ItemStack stack, float x, float y) {
      WorldBillboard.item(matrixStack, stack, x, y);
   }

   private void drawItemOverlay(PoseStack matrixStack, ItemStack stack, float x, float y) {
      matrixStack.pushPose();
      if (this.itemCountConfig.getValue() && stack.getCount() != 1) {
         String string = String.valueOf(stack.getCount());
         this.drawText(matrixStack, string, x + 17.0F - mc.font.width(string), y + 9.0F, -1);
      }

      if (stack.isBarVisible() || stack.isDamageableItem() && this.forceBarConfig.getValue()) {
         int i = stack.getBarWidth();
         int j = stack.getBarColor();
         float k = x + 2.0F;
         float l = y + 13.0F;
         WorldBillboard.overlayRectangle(matrixStack, k, l, 13.0F, 2.0F, -16777216);
         WorldBillboard.overlayRectangle(matrixStack, k, l, i, 1.0F, j | 0xFF000000);
      }

      matrixStack.popPose();
   }

   private void drawDurabilityText(PoseStack matrixStack, ItemStack itemStack, float x, float y) {
      if (itemStack.isDamageableItem()) {
         NameTags.DurabilityText durability = this.getDurabilityText(itemStack);
         this.drawText(matrixStack, durability.withPercent(), x * 2.0F, y * 2.0F, durability.color());
      }
   }

   private void drawAlienEnchantments(PoseStack matrixStack, ItemStack itemStack, float x, float y) {
      if (itemStack.getItem() == Items.ENCHANTED_GOLDEN_APPLE) {
         this.drawText(matrixStack, "God", x * 2.0F, y * 2.0F, -3977663);
      } else if (itemStack.isEnchanted()) {
         ItemEnchantments enchants = EnchantmentHelper.getEnchantmentsForCrafting(itemStack);
         float n2 = 0.0F;

         for (Holder<Enchantment> enchantment : enchants.keySet()) {
            NameTags.EquipmentText text = this.getEnchantmentText(enchantment, enchants.getLevel(enchantment));
            this.drawText(matrixStack, text.text(), x * 2.0F, (y + n2) * 2.0F, -1);
            n2 -= 4.5F;
         }
      }
   }

   private float getItemNameYOffset(int n) {
      if (this.enchantmentsConfig.getValue() && n > 2) {
         float baseOffset = -2.0F;
         return baseOffset - (n - 3) * 4.5F;
      } else {
         return 0.0F;
      }
   }

   private void drawItemName(PoseStack matrixStack, ItemStack itemStack, float y) {
      String itemName = itemStack.getHoverName().getString();
      float width = mc.font.width(itemName) / 4.0F;
      this.drawText(matrixStack, itemName, (0.0F - width) * 2.0F, y * 2.0F, -1);
   }

   private String buildInfoString(Player player) {
      StringBuilder info = new StringBuilder();
      if (this.gamemodeConfig.getValue()) {
         if (player.isCreative()) {
            info.append(ChatFormatting.GOLD);
            info.append("[C] ");
         } else if (player.isSpectator()) {
            info.append(ChatFormatting.GRAY);
            info.append("[I] ");
         } else {
            info.append(ChatFormatting.BOLD);
            info.append("[S] ");
         }
      }

      if (this.pingConfig.getValue()) {
         info.append(this.getColoredPing(player));
         info.append("ms ");
         info.append(ChatFormatting.RESET);
      }

      String mcName = player.getGameProfile().name();
      info.append(PlayerNameLabels.prefix(mcName));
      info.append(MaceExecute.suffix(mcName, player));
      info.append(" ");
      if (this.entityIdConfig.getValue()) {
         info.append("ID: ");
         info.append(player.getId());
         info.append(" ");
      }

      if (this.healthConfig.getValue() && this.healthModeConfig.is(NameTags.HealthMode.Text)) {
         double health = player.getHealth() + player.getAbsorptionAmount();
         ChatFormatting hcolor;
         if (health > 18.0) {
            hcolor = ChatFormatting.GREEN;
         } else if (health > 16.0) {
            hcolor = ChatFormatting.DARK_GREEN;
         } else if (health > 12.0) {
            hcolor = ChatFormatting.YELLOW;
         } else if (health > 8.0) {
            hcolor = ChatFormatting.GOLD;
         } else if (health > 4.0) {
            hcolor = ChatFormatting.RED;
         } else {
            hcolor = ChatFormatting.DARK_RED;
         }

         String phealth = this.df.format(health);
         info.append(hcolor);
         info.append(phealth);
         info.append(" ");
      }

      if (this.totemsConfig.getValue()) {
         int totems = FlowerClient.POP.getPop(player);
         if (totems > 0) {
            ChatFormatting c = Evelyn.client.mod.modules.impl.hud.TextRadar.getPopColor(totems);
            info.append(c);
            info.append(-totems);
            info.append(" ");
         }
      }

      if (this.shulkerPlacedConfig.getValue()) {
         int placed = this.getPlacedShulkerCount(player);
         if (placed > 0) {
            info.append(ChatFormatting.AQUA);
            info.append(placed);
            info.append(" ");
         }
      }

      return info.toString().trim();
   }

   private String getColoredPing(Player entity) {
      if (mc.getConnection() == null) {
         return "§7-1";
      }

      PlayerInfo playerListEntry = mc.getConnection().getPlayerInfo(entity.getUUID());
      if (playerListEntry == null) {
         return "§7-1";
      }

      int ping = playerListEntry.getLatency();
      ChatFormatting color;
      if (ping >= 200) {
         color = ChatFormatting.RED;
      } else if (ping >= 100) {
         color = ChatFormatting.YELLOW;
      } else {
         color = ChatFormatting.GREEN;
      }

      return color.toString() + ping;
   }

   private int getNameColor(Player player) {
      if (EnemyLabels.hasNameTagColor(player)) {
         return EnemyLabels.nameTagColor(player);
      } else {
         String mcName = player.getGameProfile().name();
         if (this.ircConfig.booleanValue && ChatClient.isIrcUser(mcName)) {
            return ChatClient.getIrcDisplayColor(mcName, this.ircConfig.getValue().getRGB());
         } else if (this.friendConfig.booleanValue && player.getDisplayName() != null && FlowerClient.FRIEND.isFriend(player)) {
            return this.friendConfig.getValue().getRGB();
         } else if (this.invisibleConfig.booleanValue && player.isInvisible()) {
            return this.invisibleConfig.getValue().getRGB();
         } else if (this.sneakingConfig.booleanValue && player.isShiftKeyDown()) {
            return this.sneakingConfig.getValue().getRGB();
         } else {
            return !player.isAlive() ? this.died.getValue().getRGB() : this.colorConfig.getValue().getRGB();
         }
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "NameTags";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.modeConfig == setting) {
         return "modeConfig";
      } else if (this.colorConfig == setting) {
         return "colorConfig";
      } else if (this.friendConfig == setting) {
         return "friendConfig";
      } else if (this.ircConfig == setting) {
         return "ircConfig";
      } else if (this.invisibleConfig == setting) {
         return "invisibleConfig";
      } else if (this.died == setting) {
         return "died";
      } else if (this.sneakingConfig == setting) {
         return "sneakingConfig";
      } else if (this.rectConfig == setting) {
         return "rectConfig";
      } else if (this.trollHackBoxColor == setting) {
         return "trollHackBoxColor";
      } else if (this.mainHandSideConfig == setting) {
         return "mainHandSideConfig";
      } else if (this.armorConfig == setting) {
         return "armorConfig";
      } else if (this.drawItemConfig == setting) {
         return "drawItemConfig";
      } else if (this.itemCountConfig == setting) {
         return "itemCountConfig";
      } else if (this.armorXConfig == setting) {
         return "armorXConfig";
      } else if (this.armorYConfig == setting) {
         return "armorYConfig";
      } else if (this.armorScaleConfig == setting) {
         return "armorScaleConfig";
      } else if (this.armorSpacingConfig == setting) {
         return "armorSpacingConfig";
      } else if (this.enchantmentsConfig == setting) {
         return "enchantmentsConfig";
      } else if (this.durabilityConfig == setting) {
         return "durabilityConfig";
      } else if (this.forceBarConfig == setting) {
         return "forceBarConfig";
      } else if (this.itemNameConfig == setting) {
         return "itemNameConfig";
      } else if (this.entityIdConfig == setting) {
         return "entityIdConfig";
      } else if (this.gamemodeConfig == setting) {
         return "gamemodeConfig";
      } else if (this.pingConfig == setting) {
         return "pingConfig";
      } else if (this.healthConfig == setting) {
         return "healthConfig";
      } else if (this.healthModeConfig == setting) {
         return "healthModeConfig";
      } else if (this.vanillaHealthXConfig == setting) {
         return "vanillaHealthXConfig";
      } else if (this.vanillaHealthYConfig == setting) {
         return "vanillaHealthYConfig";
      } else if (this.vanillaHealthScaleConfig == setting) {
         return "vanillaHealthScaleConfig";
      } else if (this.vanillaArmorXConfig == setting) {
         return "vanillaArmorXConfig";
      } else if (this.vanillaArmorYConfig == setting) {
         return "vanillaArmorYConfig";
      } else if (this.vanillaArmorScaleConfig == setting) {
         return "vanillaArmorScaleConfig";
      } else if (this.autoFillArmorConfig == setting) {
         return "autoFillArmorConfig";
      } else if (this.totemsConfig == setting) {
         return "totemsConfig";
      } else if (this.shulkerPlacedConfig == setting) {
         return "shulkerPlacedConfig";
      } else if (this.scaleConfig == setting) {
         return "scaleConfig";
      } else if (this.nameXConfig == setting) {
         return "nameXConfig";
      } else if (this.nameYConfig == setting) {
         return "nameYConfig";
      } else if (this.fixedScaleConfig == setting) {
         return "fixedScaleConfig";
      } else if (this.factorConfig == setting) {
         return "factorConfig";
      } else if (this.scalingConfig == setting) {
         return "scalingConfig";
      } else if (this.distanceConfig == setting) {
         return "distanceConfig";
      } else {
         return this.heightConfig == setting ? "heightConfig" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private record DurabilityText(String percent, String withPercent, int width, int color) {
   }

   private record EquipmentText(String text, int width) {
   }

   public enum HealthMode {
      Text,
      Vanilla;
   }

   public enum MainHandSide {
      Left,
      Right;
   }

   public enum Mode {
      Alien,
      TrollHack;
   }

   private record PlacementSwing(long time, Vec3 playerPos, boolean shulkerHeld) {
   }
}

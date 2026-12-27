package Evelyn.visual.module.modules.render;

import Evelyn.visual.event.Listen;
import Evelyn.visual.event.events.PacketEvent;
import Evelyn.visual.event.events.Render2DEvent;
import Evelyn.visual.event.events.Render3DEvent;
import Evelyn.visual.event.events.VanillaHudRenderEvent;
import Evelyn.visual.manager.FriendManager;
import Evelyn.visual.module.Category;
import Evelyn.visual.module.Module;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.setting.settings.ButtonSetting;
import Evelyn.visual.setting.settings.ColorSetting;
import Evelyn.visual.setting.settings.DoubleSetting;
import Evelyn.visual.setting.settings.EnumSetting;
import Evelyn.visual.util.player.HealthDetectionUtils;
import Evelyn.visual.util.render.Render3DUtils;
import Evelyn.visual.util.render.WorldToScreen;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.humbleui.skija.Canvas;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;
import org.joml.Vector4d;

public final class ESP extends Module {
   private static final long RESCAN_INTERVAL_MS = 400L;
   private static final long OPEN_CONFIRM_TIMEOUT_MS = 3000L;
   private static final int ITEM_SIZE = 16;
   private static final int ITEM_GAP = 2;
   private static final int ITEM_ROW_GAP = 3;
   private static final float TAG_HEIGHT = 11.0F;
   private static final float TAG_OFFSET = 4.0F;
   private static final float EFFECT_HEIGHT = 9.0F;
   private static final float EFFECT_GAP = 1.0F;
   private static final float EFFECT_TOP_GAP = 2.0F;
   private static final int DARK_BORDER = -1778384896;
   private static final int BAR_BACKGROUND = 1677721600;
   private static final int ARMOR_COLOR = -11612443;
   public static final ESP INSTANCE = new ESP();
   public final BooleanSetting players = this.add(new BooleanSetting("Player", true));
   public final EnumSetting<ESP.PlayerMode> playerMode = this.add(new EnumSetting<>("Mode", ESP.PlayerMode.CSGO).visibleWhen(this.players::get));
   public final BooleanSetting playerBox = this.add(
      new BooleanSetting("Player Box", true).visibleWhen(() -> this.players.get() && this.playerMode.is(ESP.PlayerMode.CSGO))
   );
   public final ColorSetting playerColor = this.add(new ColorSetting("Player Color", new Color(128, 128, 128, 255)).visibleWhen(this.players::get));
   public final ColorSetting friendColor = this.add(new ColorSetting("Friend Color", new Color(80, 255, 80, 255)).visibleWhen(this.players::get));
   public final BooleanSetting healthBar = this.add(
      new BooleanSetting("Health Bar", true).visibleWhen(() -> this.players.get() && this.playerMode.is(ESP.PlayerMode.CSGO))
   );
   public final BooleanSetting armorBar = this.add(
      new BooleanSetting("Armor Bar", true).visibleWhen(() -> this.players.get() && this.playerMode.is(ESP.PlayerMode.CSGO))
   );
   public final BooleanSetting showEquipment = this.add(new BooleanSetting("Show Equipment", true).visibleWhen(this.players::get));
   public final BooleanSetting showHands = this.add(new BooleanSetting("Show Hands", true).visibleWhen(() -> this.players.get() && this.showEquipment.get()));
   public final BooleanSetting showEffects = this.add(new BooleanSetting("Show Effects", true).visibleWhen(this.players::get));
   public final DoubleSetting infoScale = this.add(
      new DoubleSetting(
            "Info Scale",
            1.0,
            0.3,
            3.0,
            0.1
         )
         .visibleWhen(this.players::get)
   );
   public final ColorSetting infoBackgroundColor = this.add(
      new ColorSetting("Info Background", new Color(0, 0, 0, 130)).visibleWhen(() -> this.players.get() && this.showEffects.get())
   );
   public final DoubleSetting playerOffsetX = this.add(
      new DoubleSetting(
            "Player Offset X",
            0.0,
            -160.0,
            160.0,
            0.5
         )
         .visibleWhen(() -> false)
   );
   public final DoubleSetting playerOffsetY = this.add(
      new DoubleSetting(
            "Player Offset Y",
            0.0,
            -160.0,
            160.0,
            0.5
         )
         .visibleWhen(() -> false)
   );
   public final DoubleSetting healthOffsetX = this.add(
      new DoubleSetting(
            "Health Offset X",
            0.0,
            -160.0,
            160.0,
            0.5
         )
         .visibleWhen(() -> false)
   );
   public final DoubleSetting healthOffsetY = this.add(
      new DoubleSetting(
            "Health Offset Y",
            0.0,
            -160.0,
            160.0,
            0.5
         )
         .visibleWhen(() -> false)
   );
   public final DoubleSetting armorOffsetX = this.add(
      new DoubleSetting(
            "Armor Offset X",
            0.0,
            -160.0,
            160.0,
            0.5
         )
         .visibleWhen(() -> false)
   );
   public final DoubleSetting armorOffsetY = this.add(
      new DoubleSetting(
            "Armor Offset Y",
            0.0,
            -160.0,
            160.0,
            0.5
         )
         .visibleWhen(() -> false)
   );
   public final DoubleSetting equipmentOffsetX = this.add(
      new DoubleSetting(
            "Equipment Offset X",
            0.0,
            -160.0,
            160.0,
            0.5
         )
         .visibleWhen(() -> false)
   );
   public final DoubleSetting equipmentOffsetY = this.add(
      new DoubleSetting(
            "Equipment Offset Y",
            0.0,
            -160.0,
            160.0,
            0.5
         )
         .visibleWhen(() -> false)
   );
   public final DoubleSetting effectsOffsetX = this.add(
      new DoubleSetting(
            "Effects Offset X",
            0.0,
            -160.0,
            160.0,
            0.5
         )
         .visibleWhen(() -> false)
   );
   public final DoubleSetting effectsOffsetY = this.add(
      new DoubleSetting(
            "Effects Offset Y",
            0.0,
            -160.0,
            160.0,
            0.5
         )
         .visibleWhen(() -> false)
   );
   public final ButtonSetting resetPosition = this.add(new ButtonSetting("Reset Position", this::resetPositions));
   public final BooleanSetting invisiblePlayers = this.add(new BooleanSetting("Invisible Players", false).visibleWhen(this.players::get));
   public final BooleanSetting showSelf = this.add(new BooleanSetting("Show Self", false).visibleWhen(this.players::get));
   public final BooleanSetting chests = this.add(new BooleanSetting("Chests", true));
   public final BooleanSetting minecartChests = this.add(new BooleanSetting("Minecart Chests", true).visibleWhen(this.chests::get));
   public final DoubleSetting range = this.add(
      new DoubleSetting(
         "Range",
         64.0,
         1.0,
         256.0,
         1.0
      )
   );
   public final ColorSetting color = this.add(new ColorSetting("Color", new Color(160, 210, 255, 30)).visibleWhen(this.chests::get));
   public final BooleanSetting outline = this.add(new BooleanSetting("Outline", true).visibleWhen(this.chests::get));
   public final ColorSetting outlineColor = this.add(
      new ColorSetting("Outline Color", new Color(160, 210, 255, 200)).visibleWhen(() -> this.chests.get() && this.outline.get())
   );
   public final DoubleSetting outlineThickness = this.add(
      new DoubleSetting(
            "Outline Thickness",
            1.5,
            0.5,
            5.0,
            0.5
         )
         .visibleWhen(() -> this.chests.get() && this.outline.get())
   );
   private final List<AABB> cachedChests = new ArrayList<>();
   private final List<ESP.PlayerDrawData> playerDrawList = new ArrayList<>();
   private final Set<BlockPos> openedChests = new HashSet<>();
   private final Set<UUID> openedMinecartChests = new HashSet<>();
   private long lastScanTime;
   private int lastChunkX = Integer.MIN_VALUE;
   private int lastChunkZ = Integer.MIN_VALUE;
   private ClientLevel trackedLevel;
   private BlockPos pendingChest;
   private UUID pendingMinecartChest;
   private long pendingOpenTime;

   private ESP() {
      super("ESP", Category.RENDER);
   }

   public void resetPositions() {
      this.playerOffsetX.reset();
      this.playerOffsetY.reset();
      this.healthOffsetX.reset();
      this.healthOffsetY.reset();
      this.armorOffsetX.reset();
      this.armorOffsetY.reset();
      this.equipmentOffsetX.reset();
      this.equipmentOffsetY.reset();
      this.effectsOffsetX.reset();
      this.effectsOffsetY.reset();
   }

   @Override
   protected void onEnable() {
      this.ensureContainerWorld();
      this.lastScanTime = 0L;
      this.lastChunkX = Integer.MIN_VALUE;
      this.lastChunkZ = Integer.MIN_VALUE;
      this.cachedChests.clear();
      this.playerDrawList.clear();
   }

   @Override
   protected void onDisable() {
      this.cachedChests.clear();
      this.playerDrawList.clear();
      this.clearPendingContainer();
   }

   @Listen
   private void onRender3D(Render3DEvent event) {
      this.playerDrawList.clear();
      if (!this.noPlayer()) {
         this.ensureContainerWorld();
         double maxRange = this.range.get();
         double maxRangeSq = maxRange * maxRange;
         if (this.players.get()) {
            this.rebuildPlayerDrawList(maxRangeSq, event.getPoseStack());
         }

         if (this.chests.get()) {
            long now = System.currentTimeMillis();
            ChunkPos pc = this.mc.player.chunkPosition();
            if (pc.x() != this.lastChunkX || pc.z() != this.lastChunkZ || now - this.lastScanTime >= 400L) {
               this.rebuildChestCache(maxRange, maxRangeSq);
               this.lastScanTime = now;
               this.lastChunkX = pc.x();
               this.lastChunkZ = pc.z();
            }

            Color fillColor = this.color.get();
            Color lineColor = this.outlineColor.get();
            boolean drawOutline = this.outline.get();
            float thickness = this.outlineThickness.get().floatValue();

            for (AABB chest : this.cachedChests) {
               Render3DUtils.drawFilledBox(chest, fillColor);
               if (drawOutline) {
                  Render3DUtils.drawOutlineBox(event.getPoseStack(), chest, lineColor, thickness);
               }
            }

            if (this.minecartChests.get()) {
               for (Entity entity : this.mc.level.entitiesForRendering()) {
                  if (entity instanceof MinecartChest minecart
                     && !this.openedMinecartChests.contains(minecart.getUUID())
                     && !(entity.distanceToSqr(this.mc.player) > maxRangeSq)) {
                     AABB box = minecart.getBoundingBox();
                     Render3DUtils.drawFilledBox(box, fillColor);
                     if (drawOutline) {
                        Render3DUtils.drawOutlineBox(event.getPoseStack(), box, lineColor, thickness);
                     }
                  }
               }
            }
         }
      }
   }

   @Listen(priority = -200)
   private void onPacketSend(PacketEvent.Send event) {
      if (this.noPlayer()) {
         this.clearPendingContainer();
      } else {
         this.ensureContainerWorld();
         if (event.getPacket() instanceof ServerboundUseItemOnPacket packet) {
            BlockPos pos = packet.getHitResult().getBlockPos();
            if (this.mc.level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity) {
               this.pendingChest = pos.immutable();
               this.pendingMinecartChest = null;
               this.pendingOpenTime = System.currentTimeMillis();
            } else {
               this.clearPendingContainer();
            }
         } else {
            if (event.getPacket() instanceof ServerboundInteractPacket packet) {
               if (this.mc.level.getEntity(packet.entityId()) instanceof MinecartChest minecart) {
                  this.pendingChest = null;
                  this.pendingMinecartChest = minecart.getUUID();
                  this.pendingOpenTime = System.currentTimeMillis();
               } else {
                  this.clearPendingContainer();
               }
            }
         }
      }
   }

   public void confirmContainerOpened(ClientboundOpenScreenPacket packet) {
      if (this.isEnabled() && !this.noPlayer() && isContainerMenu(packet.getType())) {
         this.ensureContainerWorld();
         if (this.pendingOpenTime != 0L && System.currentTimeMillis() - this.pendingOpenTime <= 3000L) {
            if (this.pendingChest != null) {
               this.markContainerOpened(this.pendingChest);
            } else if (this.pendingMinecartChest != null) {
               this.openedMinecartChests.add(this.pendingMinecartChest);
            }

            this.clearPendingContainer();
            this.lastScanTime = 0L;
            this.lastChunkX = Integer.MIN_VALUE;
            this.lastChunkZ = Integer.MIN_VALUE;
         } else {
            this.clearPendingContainer();
         }
      } else {
         this.clearPendingContainer();
      }
   }

   public void handleContainerBlockEvent(ClientboundBlockEventPacket packet) {
      if (!this.noPlayer() && packet.getB0() == 1 && packet.getB1() > 0) {
         this.ensureContainerWorld();
         if (this.mc.level.getBlockEntity(packet.getPos()) instanceof RandomizableContainerBlockEntity) {
            this.markContainerOpened(packet.getPos());
            this.lastScanTime = 0L;
            this.lastChunkX = Integer.MIN_VALUE;
            this.lastChunkZ = Integer.MIN_VALUE;
         }
      }
   }

   @Listen
   private void onRender2D(Render2DEvent event) {
      if (!this.playerDrawList.isEmpty()) {
         Canvas canvas = event.canvas();

         for (ESP.PlayerDrawData data : this.playerDrawList) {
            if (this.playerMode.is(ESP.PlayerMode.CSGO)) {
               this.drawPlayerBox(canvas, data);
            } else if (this.playerMode.is(ESP.PlayerMode.Box2D)) {
               this.draw2DBox(canvas, data);
            }

            this.drawEffects(canvas, data);
         }
      }
   }

   @Listen
   private void onVanillaHud(VanillaHudRenderEvent event) {
      if (this.showEquipment.get() && !this.playerDrawList.isEmpty()) {
         GuiGraphicsExtractor graphics = event.graphics();

         for (ESP.PlayerDrawData data : this.playerDrawList) {
            if (!data.equipment().isEmpty()) {
               int rowWidth = data.equipment().size() * 16 + Math.max(0, data.equipment().size() - 1) * 2;
               int itemX = -rowWidth / 2 + Math.round(this.equipmentOffsetX.get().floatValue());
               int itemY = Math.round(-34.0F + this.equipmentOffsetY.get().floatValue());
               graphics.pose().pushMatrix();
               graphics.pose().translate(data.centerX(), data.anchorY());
               graphics.pose().scale(data.infoScale(), data.infoScale());

               for (ItemStack stack : data.equipment()) {
                  graphics.item(stack, itemX, itemY);
                  graphics.itemDecorations(this.mc.font, stack, itemX, itemY);
                  itemX += 18;
               }

               graphics.pose().popMatrix();
            }
         }
      }
   }

   private void rebuildPlayerDrawList(double maxRangeSq, PoseStack poseStack) {
      float partialTick = this.mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
      double guiScale = this.mc.getWindow().getGuiScale();
      float baseInfoScale = this.infoScale.get().floatValue();

      for (Player target : this.mc.level.players()) {
         if (this.isValidPlayer(target, maxRangeSq)) {
            Vec3 current = WorldToScreen.interpolate(target, partialTick);
            boolean friend = FriendManager.INSTANCE.isFriend(target);
            int boxColor = (friend ? this.friendColor : this.playerColor).argb();
            this.renderWorldPlayerMode(poseStack, target, current, boxColor);
            Vector4d projected = WorldToScreen.getEntityPositionsOn2D(target, partialTick);
            if (projected != null
               && !(projected.z - projected.x < 2.0)
               && !(projected.w - projected.y < 4.0)) {
               Vector3f head = WorldToScreen.getWorldPositionToScreen(
                  current.add(0.0, target.getEyeHeight() + 0.15, 0.0)
               );
               if (!(head.z < 0.0F) && !(head.z > 1.0F)) {
                  float detectedHealth = HealthDetectionUtils.getHealth(target);
                  float maximumHealth = Math.max(
                     1.0F,
                     Math.max(target.getMaxHealth() + Math.max(0.0F, target.getAbsorptionAmount()), detectedHealth)
                  );
                  float healthRatio = Mth.clamp(detectedHealth / maximumHealth, 0.0F, 1.0F);
                  float projectedHeight = (float)(projected.w - projected.y);
                  float renderInfoScale = baseInfoScale
                     * Mth.clamp(projectedHeight / 36.0F, 0.55F, 2.2F);
                  this.playerDrawList
                     .add(
                        new ESP.PlayerDrawData(
                           (float)projected.x,
                           (float)projected.y,
                           (float)projected.z,
                           (float)projected.w,
                           boxColor,
                           healthRatio,
                           this.buildArmor(target),
                           this.buildEquipment(target),
                           this.buildEffects(target),
                           (float)(head.x / guiScale),
                           (float)(head.y / guiScale),
                           renderInfoScale
                        )
                     );
               }
            }
         }
      }
   }

   private void renderWorldPlayerMode(PoseStack poseStack, Player target, Vec3 current, int boxColor) {
      double height = target.getBbHeight();
      switch ((ESP.PlayerMode)this.playerMode.get()) {
         case Box3D:
            AABB box = new AABB(
               current.x - 0.4,
               current.y,
               current.z - 0.4,
               current.x + 0.4,
               current.y + height,
               current.z + 0.4
            );
            Render3DUtils.drawOutlineBox(poseStack, box, boxColor, 3.0F);
            break;
         case Cylinder:
            Render3DUtils.drawCylinder(
               poseStack,
               current,
               0.5,
               height + 0.1,
               boxColor,
               1.0F,
               18
            );
      }
   }

   private void draw2DBox(Canvas canvas, ESP.PlayerDrawData data) {
      float width = data.right() - data.left();
      float height = data.bottom() - data.top();
      float left = data.left() + this.playerOffsetX.get().floatValue();
      float top = data.top() + this.playerOffsetY.get().floatValue();
      drawOutline(
         canvas,
         left - 1.0F,
         top - 1.0F,
         width + 2.0F,
         height + 2.0F,
         -1778384896
      );
      drawOutline(canvas, left, top, width, height, data.color());
      if (width > 2.0F && height > 2.0F) {
         drawOutline(
            canvas,
            left + 1.0F,
            top + 1.0F,
            width - 2.0F,
            height - 2.0F,
            -1778384896
         );
      }
   }

   private void drawPlayerBox(Canvas canvas, ESP.PlayerDrawData data) {
      float left = data.left();
      float top = data.top();
      float width = data.right() - left;
      float height = data.bottom() - top;
      if (this.playerBox.get()) {
         float boxLeft = left + this.playerOffsetX.get().floatValue();
         float boxTop = top + this.playerOffsetY.get().floatValue();
         drawOutline(
            canvas,
            boxLeft - 1.0F,
            boxTop - 1.0F,
            width + 2.0F,
            height + 2.0F,
            -1778384896
         );
         drawOutline(canvas, boxLeft, boxTop, width, height, data.color());
         if (width > 2.0F && height > 2.0F) {
            drawOutline(
               canvas,
               boxLeft + 1.0F,
               boxTop + 1.0F,
               width - 2.0F,
               height - 2.0F,
               -1778384896
            );
         }
      }

      if (this.healthBar.get()) {
         float barX = left - 6.0F + this.healthOffsetX.get().floatValue();
         float barY = top + this.healthOffsetY.get().floatValue();
         drawBarFrame(canvas, barX, barY, 3.0F, height);
         float fillHeight = Math.max(0.0F, (height - 2.0F) * data.healthRatio());
         SkijaUi.fill(
            canvas,
            barX + 1.0F,
            barY + height - 1.0F - fillHeight,
            1.0F,
            fillHeight,
            healthColor(data.healthRatio())
         );
         if (height > 50.0F) {
            for (int i = 1; i < 10; i++) {
               float markerY = barY + height * i / 10.0F;
               SkijaUi.fill(canvas, barX, markerY, 3.0F, 1.0F, -1778384896);
            }
         }
      }

      if (this.armorBar.get()) {
         float segmentHeight = height / 4.0F;

         for (int i = 0; i < data.armor().size(); i++) {
            ItemStack stack = data.armor().get(i);
            if (!stack.isEmpty()) {
               float segmentTop = top + segmentHeight * i + this.armorOffsetY.get().floatValue();
               float segmentBottom = top + segmentHeight * (i + 1) + this.armorOffsetY.get().floatValue();
               float barHeight = Math.max(2.0F, segmentBottom - segmentTop);
               float barX = data.right() + 3.0F + this.armorOffsetX.get().floatValue();
               drawBarFrame(canvas, barX, segmentTop, 4.0F, barHeight);
               float durability = durability(stack);
               float fillHeight = Math.max(0.0F, (barHeight - 2.0F) * durability);
               SkijaUi.fill(
                  canvas,
                  barX + 1.0F,
                  segmentBottom - 1.0F - fillHeight,
                  2.0F,
                  fillHeight,
                  -11612443
               );
            }
         }
      }
   }

   private void drawEffects(Canvas canvas, ESP.PlayerDrawData data) {
      if (this.showEffects.get() && !data.effects().isEmpty()) {
         canvas.save();
         canvas.translate(data.centerX(), data.anchorY());
         canvas.scale(data.infoScale(), data.infoScale());
         float effectY = -2.0F + this.effectsOffsetY.get().floatValue();
         float pad = 3.0F;

         for (ESP.EffectRow effect : data.effects()) {
            float width = SkijaUi.textWidth(effect.text()) + pad * 2.0F;
            float left = -width / 2.0F + this.effectsOffsetX.get().floatValue();
            SkijaUi.fill(canvas, left, effectY, width, 9.0F, this.infoBackgroundColor.argb());
            SkijaUi.text(canvas, effect.text(), left + pad, effectY, 9.0F, effect.color());
            effectY += 10.0F;
         }

         canvas.restore();
      }
   }

   private static void drawOutline(Canvas canvas, float x, float y, float width, float height, int color) {
      SkijaUi.fill(canvas, x, y, width, 1.0F, color);
      SkijaUi.fill(canvas, x, y + height - 1.0F, width, 1.0F, color);
      if (height > 2.0F) {
         SkijaUi.fill(canvas, x, y + 1.0F, 1.0F, height - 2.0F, color);
         SkijaUi.fill(
            canvas,
            x + width - 1.0F,
            y + 1.0F,
            1.0F,
            height - 2.0F,
            color
         );
      }
   }

   private static void drawBarFrame(Canvas canvas, float x, float y, float width, float height) {
      SkijaUi.fill(canvas, x, y, width, height, -1778384896);
      if (width > 2.0F && height > 2.0F) {
         SkijaUi.fill(
            canvas,
            x + 1.0F,
            y + 1.0F,
            width - 2.0F,
            height - 2.0F,
            1677721600
         );
      }
   }

   private List<ItemStack> buildArmor(Player player) {
      return List.of(
         player.getItemBySlot(EquipmentSlot.HEAD).copy(),
         player.getItemBySlot(EquipmentSlot.CHEST).copy(),
         player.getItemBySlot(EquipmentSlot.LEGS).copy(),
         player.getItemBySlot(EquipmentSlot.FEET).copy()
      );
   }

   private List<ItemStack> buildEquipment(Player player) {
      if (!this.showEquipment.get()) {
         return List.of();
      }

      List<ItemStack> items = new ArrayList<>();
      if (this.showHands.get()) {
         appendItem(items, player.getOffhandItem());
      }

      appendItem(items, player.getItemBySlot(EquipmentSlot.HEAD));
      appendItem(items, player.getItemBySlot(EquipmentSlot.CHEST));
      appendItem(items, player.getItemBySlot(EquipmentSlot.LEGS));
      appendItem(items, player.getItemBySlot(EquipmentSlot.FEET));
      if (this.showHands.get()) {
         appendItem(items, player.getMainHandItem());
      }

      return List.copyOf(items);
   }

   private List<ESP.EffectRow> buildEffects(Player player) {
      if (!this.showEffects.get()) {
         return List.of();
      }

      List<ESP.EffectRow> effects = new ArrayList<>();

      for (MobEffectInstance instance : player.getActiveEffects()) {
         Holder<MobEffect> holder = instance.getEffect();
         String name = ((MobEffect)holder.value()).getDisplayName().getString() + roman(instance.getAmplifier() + 1);
         String duration = instance.isInfiniteDuration() ? "Infinite" : formatDuration(instance.getDuration());
         int effectColor = 0xFF000000 | ((MobEffect)holder.value()).getColor() & 16777215;
         effects.add(new ESP.EffectRow(name + " " + duration, effectColor));
      }

      effects.sort(Comparator.comparing(ESP.EffectRow::text, String.CASE_INSENSITIVE_ORDER));
      return List.copyOf(effects);
   }

   private void rebuildChestCache(double maxRange, double maxRangeSq) {
      this.cachedChests.clear();
      int chunkRadius = (int)Math.ceil(maxRange / 16.0) + 1;
      BlockPos playerPos = this.mc.player.blockPosition();
      ChunkPos playerChunk = this.mc.player.chunkPosition();

      for (int x = -chunkRadius; x <= chunkRadius; x++) {
         for (int z = -chunkRadius; z <= chunkRadius; z++) {
            LevelChunk chunk = this.mc.level.getChunk(playerChunk.x() + x, playerChunk.z() + z);

            for (BlockEntity entity : chunk.getBlockEntities().values()) {
               if (entity instanceof RandomizableContainerBlockEntity && !this.openedChests.contains(entity.getBlockPos())) {
                  BlockPos blockPos = entity.getBlockPos();
                  if (blockPos.distSqr(playerPos) <= maxRangeSq) {
                     this.cachedChests.add(this.getBlockAABB(blockPos));
                  }
               }
            }
         }
      }
   }

   private void markContainerOpened(BlockPos pos) {
      this.openedChests.add(pos.immutable());
      BlockState state = this.mc.level.getBlockState(pos);
      if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
         this.openedChests.add(ChestBlock.getConnectedBlockPos(pos, state).immutable());
      }
   }

   private void ensureContainerWorld() {
      if (this.trackedLevel != this.mc.level) {
         this.trackedLevel = this.mc.level;
         this.openedChests.clear();
         this.openedMinecartChests.clear();
         this.clearPendingContainer();
         this.cachedChests.clear();
      }
   }

   private void clearPendingContainer() {
      this.pendingChest = null;
      this.pendingMinecartChest = null;
      this.pendingOpenTime = 0L;
   }

   private static boolean isContainerMenu(MenuType<?> type) {
      return type == MenuType.GENERIC_9x1
         || type == MenuType.GENERIC_9x2
         || type == MenuType.GENERIC_9x3
         || type == MenuType.GENERIC_9x4
         || type == MenuType.GENERIC_9x5
         || type == MenuType.GENERIC_9x6
         || type == MenuType.GENERIC_3x3
         || type == MenuType.HOPPER
         || type == MenuType.SHULKER_BOX;
   }

   private AABB getBlockAABB(BlockPos blockPos) {
      BlockState state = this.mc.level.getBlockState(blockPos);
      VoxelShape shape = state.getShape(this.mc.level, blockPos);
      return shape.isEmpty() ? new AABB(blockPos) : shape.bounds().move(blockPos);
   }

   public boolean shouldRenderOutline(Entity entity) {
      return this.isEnabled()
         && this.players.get()
         && this.playerMode.is(ESP.PlayerMode.Outline)
         && entity instanceof Player player
         && !this.noPlayer()
         && this.isValidPlayer(player, this.range.get() * this.range.get());
   }

   public int getPlayerColor(Player player) {
      return (FriendManager.INSTANCE.isFriend(player) ? this.friendColor : this.playerColor).argb();
   }

   private boolean isValidPlayer(Player target, double maxRangeSq) {
      if (!target.isAlive() || target.isSpectator()) {
         return false;
      } else if (target.isInvisible() && !this.invisiblePlayers.get()) {
         return false;
      } else {
         return target != this.mc.player
            ? this.mc.player.distanceToSqr(target) <= maxRangeSq
            : this.showSelf.get() && !this.mc.options.getCameraType().isFirstPerson();
      }
   }

   private static void appendItem(List<ItemStack> items, ItemStack stack) {
      if (!stack.isEmpty()) {
         items.add(stack.copy());
      }
   }

   private static float durability(ItemStack stack) {
      return stack.isDamageableItem() && stack.getMaxDamage() > 0
         ? Mth.clamp(
            1.0F - (float)stack.getDamageValue() / stack.getMaxDamage(), 0.0F, 1.0F
         )
         : 1.0F;
   }

   private static int healthColor(float health) {
      float red = health < 0.5F
         ? 1.0F
         : (1.0F - health) * 2.0F;
      float green = health > 0.5F ? 1.0F : health * 2.0F;
      return new Color(red, green, 0.0F, 1.0F).getRGB();
   }

   private static String formatDuration(int ticks) {
      int seconds = Math.max(0, ticks / 20);
      return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
   }

   private static String roman(int level) {
      if (level <= 1) {
         return "";
      }

      return " " + switch (level) {
         case 2 -> "II";
         case 3 -> "III";
         case 4 -> "IV";
         case 5 -> "V";
         case 6 -> "VI";
         case 7 -> "VII";
         case 8 -> "VIII";
         case 9 -> "IX";
         case 10 -> "X";
         default -> Integer.toString(level);
      };
   }

   private record EffectRow(String text, int color) {
   }

   private record PlayerDrawData(
      float left,
      float top,
      float right,
      float bottom,
      int color,
      float healthRatio,
      List<ItemStack> armor,
      List<ItemStack> equipment,
      List<ESP.EffectRow> effects,
      float centerX,
      float anchorY,
      float infoScale
   ) {
   }

   public enum PlayerMode {
      CSGO,
      Outline,
      Box2D,
      Box3D,
      Cylinder;
   }
}

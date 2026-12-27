package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.asm.accessors.IEntity;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.EntitySpawnedEvent;
import Evelyn.client.api.utils.math.MathUtil;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.visual.module.RuntimeVisualAccess;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.TheEndPortalBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class ESP extends Module implements RuntimeVisualAccess {
   public static ESP INSTANCE;
   public final BooleanSetting box = this.add(new BooleanSetting("BoxESP", true).setParent());
   private final ColorSetting endPortalFill = this.add(new ColorSetting("EndPortalFill", new Color(255, 243, 129, 100), this.box::isOpen).injectBoolean(false));
   private final ColorSetting endPortalOutline = this.add(new ColorSetting("EndPortalOutline", new Color(255, 243, 129, 100), this.box::isOpen).injectBoolean(false));
   private final ColorSetting netherPortalFill = this.add(new ColorSetting("NetherPortalFill", new Color(150, 50, 250, 100), this.box::isOpen).injectBoolean(false));
   private final ColorSetting netherPortalOutline = this.add(new ColorSetting("NetherPortalOutline", new Color(150, 50, 250, 100), this.box::isOpen).injectBoolean(false));
   private final SliderSetting portalRange = this.add(
      new SliderSetting(
         "PortalRange",
         32.0,
         8.0,
         64.0,
         1.0,
         this.box::isOpen
      )
   );
   private final ColorSetting itemFill = this.add(new ColorSetting("ItemFill", new Color(255, 255, 255, 100), this.box::isOpen).injectBoolean(true));
   private final ColorSetting itemOutline = this.add(new ColorSetting("ItemOutline", new Color(255, 255, 255, 100), this.box::isOpen).injectBoolean(true));
   private final ColorSetting playerFill = this.add(new ColorSetting("PlayerFill", new Color(255, 255, 255, 100), this.box::isOpen).injectBoolean(true));
   private final ColorSetting playerOutline = this.add(new ColorSetting("PlayerOutline", new Color(255, 255, 255, 100), this.box::isOpen).injectBoolean(true));
   private final ColorSetting chestFill = this.add(new ColorSetting("ChestFill", new Color(255, 198, 123, 100), this.box::isOpen).injectBoolean(false));
   private final ColorSetting chestOutline = this.add(new ColorSetting("ChestOutline", new Color(255, 198, 123, 100), this.box::isOpen).injectBoolean(false));
   private final ColorSetting enderChestFill = this.add(new ColorSetting("EnderChestFill", new Color(255, 100, 255, 100), this.box::isOpen).injectBoolean(false));
   private final ColorSetting enderChestOutline = this.add(new ColorSetting("EnderChestOutline", new Color(255, 100, 255, 100), this.box::isOpen).injectBoolean(false));
   private final ColorSetting shulkerBoxFill = this.add(new ColorSetting("ShulkerBoxFill", new Color(15, 255, 255, 100), this.box::isOpen).injectBoolean(false));
   private final ColorSetting shulkerBoxOutline = this.add(
      new ColorSetting("ShulkerBoxOutline", new Color(15, 255, 255, 100), this.box::isOpen).injectBoolean(false)
   );
   public final BooleanSetting item = this.add(new BooleanSetting("ItemName", false).setParent());
   public final BooleanSetting customName = this.add(new BooleanSetting("CustomName", false, this.item::isOpen));
   public final BooleanSetting count = this.add(new BooleanSetting("Count", true, this.item::isOpen));
   private final ColorSetting text = this.add(new ColorSetting("Text", new Color(255, 255, 255, 255), this.item::isOpen));
   public final BooleanSetting pearl = this.add(new BooleanSetting("PearlOwner", true));
   private final Timer timer = new Timer();
   private final List<BlockPos> list = new ArrayList<>();
   private Object value;
   private BlockPos pos2;
   private int scanIndex;
   private int scanRadius;
   private final List<BlockPos> list2 = new ArrayList<>();

   public ESP() {
      super("ESP", Module.Category.Render);
      this.setChinese("透视");
      INSTANCE = this;
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      try (Render3DUtil.BoxBatch boxes = Render3DUtil.boxBatch()) {
         if (this.item.getValue()) {
            for (Entity entity : (FlowerClient.THREAD != null ? FlowerClient.THREAD.getEntities() : mc.level.entitiesForRendering())) {
               if (entity instanceof ItemEntity itemEntity) {
                  int itemCount = itemEntity.getItem().getCount();
                  String s = this.count.getValue() && itemCount > 1 ? " x" + itemCount : "";
                  String name = (this.customName.getValue()
                        ? itemEntity.getItem().getHoverName()
                        : itemEntity.getItem().getItem().getName(itemEntity.getItem()))
                     .getString();
                  Render3DUtil.drawText3D(
                     name + s,
                     ((IEntity)itemEntity)
                        .getDimensions()
                        .makeBoundingBox(
                           new Vec3(
                              MathUtil.interpolate(itemEntity.xOld, itemEntity.getX(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)),
                              MathUtil.interpolate(itemEntity.yOld, itemEntity.getY(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)),
                              MathUtil.interpolate(itemEntity.zOld, itemEntity.getZ(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(true))
                           )
                        )
                        .inflate(0.0, 0.1, 0.0)
                        .getCenter()
                        .add(0.0, 0.5, 0.0),
                     this.text.getValue()
                  );
               }
            }
         }

         if (this.box.getValue()) {
            if (this.itemFill.booleanValue || this.playerFill.booleanValue) {
               for (Entity entityx : (FlowerClient.THREAD != null ? FlowerClient.THREAD.getEntities() : mc.level.entitiesForRendering())) {
                  if (!(entityx instanceof ItemEntity) || !this.itemFill.booleanValue && !this.itemOutline.booleanValue) {
                     if (entityx instanceof Player && (this.playerFill.booleanValue || this.playerOutline.booleanValue)) {
                        Color color = this.playerFill.getValue();
                        Render3DUtil.draw3DBox(
                           matrixStack,
                           ((IEntity)entityx)
                              .getDimensions()
                              .makeBoundingBox(
                                 new Vec3(
                                    MathUtil.interpolate(entityx.xOld, entityx.getX(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)),
                                    MathUtil.interpolate(entityx.yOld, entityx.getY(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)),
                                    MathUtil.interpolate(entityx.zOld, entityx.getZ(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(true))
                                 )
                              )
                              .inflate(0.0, 0.1, 0.0),
                           color,
                           this.playerOutline.getValue(),
                           this.playerOutline.booleanValue,
                           this.playerFill.booleanValue
                        );
                     }
                  } else {
                     Color color = this.itemFill.getValue();
                     Render3DUtil.draw3DBox(
                        matrixStack,
                        ((IEntity)entityx)
                           .getDimensions()
                           .makeBoundingBox(
                              new Vec3(
                                 MathUtil.interpolate(entityx.xOld, entityx.getX(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)),
                                 MathUtil.interpolate(entityx.yOld, entityx.getY(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)),
                                 MathUtil.interpolate(entityx.zOld, entityx.getZ(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(true))
                              )
                           ),
                        color,
                        this.itemOutline.getValue(),
                        this.itemOutline.booleanValue,
                        this.itemFill.booleanValue
                     );
                  }
               }
            }

            for (BlockEntity blockEntity : BlockUtil.getTileEntities()) {
               if (!(blockEntity instanceof ChestBlockEntity) || !this.chestFill.booleanValue && !this.chestOutline.booleanValue) {
                  if (!(blockEntity instanceof EnderChestBlockEntity) || !this.enderChestFill.booleanValue && !this.enderChestOutline.booleanValue) {
                     if (!(blockEntity instanceof ShulkerBoxBlockEntity) || !this.shulkerBoxFill.booleanValue && !this.shulkerBoxOutline.booleanValue) {
                        if (blockEntity instanceof TheEndPortalBlockEntity && (this.endPortalFill.booleanValue || this.endPortalOutline.booleanValue)) {
                           AABB box = new AABB(blockEntity.getBlockPos());
                           Render3DUtil.draw3DBox(matrixStack, box, this.endPortalFill.getValue(), this.endPortalOutline.getValue(), this.endPortalOutline.booleanValue, this.endPortalFill.booleanValue);
                        }
                     } else {
                        AABB box = new AABB(blockEntity.getBlockPos());
                        Render3DUtil.draw3DBox(
                           matrixStack,
                           box,
                           this.shulkerBoxFill.getValue(),
                           this.shulkerBoxOutline.getValue(),
                           this.shulkerBoxOutline.booleanValue,
                           this.shulkerBoxFill.booleanValue
                        );
                     }
                  } else {
                     AABB box = new AABB(blockEntity.getBlockPos());
                     Render3DUtil.draw3DBox(matrixStack, box, this.enderChestFill.getValue(), this.enderChestOutline.getValue(), this.enderChestOutline.booleanValue, this.enderChestFill.booleanValue);
                  }
               } else {
                  AABB box = new AABB(blockEntity.getBlockPos());
                  Render3DUtil.draw3DBox(
                     matrixStack, box, this.chestFill.getValue(), this.chestOutline.getValue(), this.chestOutline.booleanValue, this.chestFill.booleanValue
                  );
               }
            }

            if (this.netherPortalFill.booleanValue || this.netherPortalOutline.booleanValue) {
               this.updatePortalPositions();

               for (BlockPos pos : this.list) {
                  Render3DUtil.draw3DBox(matrixStack, new AABB(pos), this.netherPortalFill.getValue(), this.netherPortalOutline.getValue(), this.netherPortalOutline.booleanValue, this.netherPortalFill.booleanValue);
               }
            }
         }
      }
   }

   private void updatePortalPositions() {
      if (this.value != mc.level) {
         this.value = mc.level;
         this.pos2 = null;
         this.list.clear();
         this.list2.clear();
      }

      int radius = this.portalRange.getValueInt();
      if (this.pos2 != null && this.scanRadius != radius) {
         this.pos2 = null;
         this.list2.clear();
      }

      if (this.pos2 == null) {
         if (!this.timer.passedMs(1000.0)) {
            return;
         }

         this.pos2 = mc.player.blockPosition();
         this.scanRadius = radius;
         this.scanIndex = 0;
         this.list2.clear();
      }

      int width = this.scanRadius * 2 + 1;
      int total = width * width * width;
      MutableBlockPos pos = new MutableBlockPos();

      for (int limit = Math.min(total, this.scanIndex + 8192); this.scanIndex < limit; this.scanIndex++) {
         int x = this.scanIndex / (width * width) - this.scanRadius;
         int y = this.scanIndex / width % width - this.scanRadius;
         int z = this.scanIndex % width - this.scanRadius;
         pos.set(this.pos2.getX() + x, this.pos2.getY() + y, this.pos2.getZ() + z);
         if (mc.level.hasChunkAt(pos) && mc.level.getBlockState(pos).is(Blocks.NETHER_PORTAL)) {
            this.list2.add(pos.immutable());
         }
      }

      if (this.scanIndex == total) {
         this.list.clear();
         this.list.addAll(this.list2);
         this.list2.clear();
         this.pos2 = null;
         this.timer.reset();
      }
   }

   @EventListener
   public void onReceivePacket(EntitySpawnedEvent event) {
      if (!nullCheck() && this.pearl.getValue() && event.getEntity() instanceof ThrownEnderpearl pearlEntity) {
         if (pearlEntity.getOwner() != null) {
            pearlEntity.setCustomName(pearlEntity.getOwner().getName());
            pearlEntity.setCustomNameVisible(true);
         } else {
            mc.level
               .players()
               .stream()
               .min(Comparator.comparingDouble(p -> p.position().distanceTo(new Vec3(pearlEntity.getX(), pearlEntity.getY(), pearlEntity.getZ()))))
               .ifPresent(player -> {
                  pearlEntity.setCustomName(player.getName());
                  pearlEntity.setCustomNameVisible(true);
               });
         }
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "ESP";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.box == setting) {
         return "box";
      } else if (this.endPortalFill == setting) {
         return "endPortalFill";
      } else if (this.endPortalOutline == setting) {
         return "endPortalOutline";
      } else if (this.netherPortalFill == setting) {
         return "netherPortalFill";
      } else if (this.netherPortalOutline == setting) {
         return "netherPortalOutline";
      } else if (this.portalRange == setting) {
         return "portalRange";
      } else if (this.itemFill == setting) {
         return "itemFill";
      } else if (this.itemOutline == setting) {
         return "itemOutline";
      } else if (this.playerFill == setting) {
         return "playerFill";
      } else if (this.playerOutline == setting) {
         return "playerOutline";
      } else if (this.chestFill == setting) {
         return "chestFill";
      } else if (this.chestOutline == setting) {
         return "chestOutline";
      } else if (this.enderChestFill == setting) {
         return "enderChestFill";
      } else if (this.enderChestOutline == setting) {
         return "enderChestOutline";
      } else if (this.shulkerBoxFill == setting) {
         return "shulkerBoxFill";
      } else if (this.shulkerBoxOutline == setting) {
         return "shulkerBoxOutline";
      } else if (this.item == setting) {
         return "item";
      } else if (this.customName == setting) {
         return "customName";
      } else if (this.count == setting) {
         return "count";
      } else if (this.text == setting) {
         return "text";
      } else {
         return this.pearl == setting ? "pearl" : super.flowerConfigSettingFieldId(setting);
      }
   }

   @Override
   public ColorSetting[] evelyn$runtimeColors() {
      return new ColorSetting[]{this.playerFill, this.playerOutline, this.chestFill, this.chestOutline, this.shulkerBoxFill, this.shulkerBoxOutline};
   }
}

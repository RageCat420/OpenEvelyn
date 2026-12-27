package Evelyn.client.mod.modules.impl.render;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.equine.Donkey;
import net.minecraft.world.entity.animal.equine.Mule;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.phys.Vec3;

public class Tracers extends Module {
   private final ColorSetting item = this.add(new ColorSetting("Item", new Color(255, 255, 255, 100)).injectBoolean(true));
   private final ColorSetting player = this.add(new ColorSetting("Player", new Color(255, 255, 255, 100)).injectBoolean(true));
   private final ColorSetting chest = this.add(new ColorSetting("Chest", new Color(255, 255, 255, 100)).injectBoolean(false));
   private final ColorSetting enderChest = this.add(new ColorSetting("EnderChest", new Color(255, 100, 255, 100)).injectBoolean(false));
   private final ColorSetting shulkerBox = this.add(new ColorSetting("ShulkerBox", new Color(15, 255, 255, 100)).injectBoolean(false));
   private final ColorSetting donkey = this.add(new ColorSetting("Donkey", new Color(139, 90, 43, 100)).injectBoolean(false));
   private final ColorSetting netherPortal = this.add(new ColorSetting("NetherPortal", new Color(150, 50, 250, 100)).injectBoolean(false));
   private final Set<BlockPos> set2 = new HashSet<>();
   private int lastPortalScanTick = -1;

   public Tracers() {
      super("Tracers", Module.Category.Render);
      this.setChinese("追踪者");
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      mc.options.bobView().set(false);
      if (this.item.booleanValue || this.player.booleanValue || this.donkey.booleanValue) {
         for (Entity entity : (FlowerClient.THREAD != null ? FlowerClient.THREAD.getEntities() : mc.level.entitiesForRendering())) {
            if (entity instanceof ItemEntity && this.item.booleanValue) {
               this.drawTracer(entity.position(), this.item.getValue());
            } else if (entity instanceof Player && this.player.booleanValue && entity != mc.player) {
               this.drawTracer(entity.position(), this.player.getValue());
            } else if ((entity instanceof Donkey || entity instanceof Mule) && this.donkey.booleanValue) {
               this.drawTracer(entity.position(), this.donkey.getValue());
            }
         }
      }

      for (BlockEntity blockEntity : BlockUtil.getTileEntities()) {
         if (blockEntity instanceof ChestBlockEntity && this.chest.booleanValue) {
            this.drawTracer(blockEntity.getBlockPos().getCenter(), this.chest.getValue());
         } else if (blockEntity instanceof EnderChestBlockEntity && this.enderChest.booleanValue) {
            this.drawTracer(blockEntity.getBlockPos().getCenter(), this.enderChest.getValue());
         } else if (blockEntity instanceof ShulkerBoxBlockEntity && this.shulkerBox.booleanValue) {
            this.drawTracer(blockEntity.getBlockPos().getCenter(), this.shulkerBox.getValue());
         }
      }

      if (this.netherPortal.booleanValue) {
         if (mc.player.tickCount % 40 == 0 && mc.player.tickCount != this.lastPortalScanTick) {
            this.lastPortalScanTick = mc.player.tickCount;
            this.set2.clear();
            BlockPos playerPos = mc.player.blockPosition();
            int r = 32;

            for (int x = -r; x <= r; x++) {
               for (int y = -r; y <= r; y++) {
                  for (int z = -r; z <= r; z++) {
                     BlockPos pos = playerPos.offset(x, y, z);
                     if (mc.level.getBlockState(pos).is(Blocks.NETHER_PORTAL)) {
                        this.set2.add(pos);
                     }
                  }
               }
            }
         }

         for (BlockPos pos : this.set2) {
            this.drawTracer(pos.getCenter(), this.netherPortal.getValue());
         }
      }
   }

   private void drawTracer(Vec3 pos, Color color) {
      Render3DUtil.drawLine(
         pos,
         mc.gameRenderer
            .getMainCamera()
            .position()
            .add(
               Vec3.directionFromRotation(
                     mc.player.getViewXRot(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)),
                     mc.player.getViewYRot(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true))
                  )
                  .scale(0.2)
            ),
         color
      );
   }

   @Override
   public String flowerConfigClassId() {
      return "Tracers";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.item == setting) {
         return "item";
      } else if (this.player == setting) {
         return "player";
      } else if (this.chest == setting) {
         return "chest";
      } else if (this.enderChest == setting) {
         return "enderChest";
      } else if (this.shulkerBox == setting) {
         return "shulkerBox";
      } else if (this.donkey == setting) {
         return "donkey";
      } else {
         return this.netherPortal == setting ? "netherPortal" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

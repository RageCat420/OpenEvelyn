package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.core.impl.XrayManager;
import Evelyn.client.api.events.impl.AmbientOcclusionEvent;
import Evelyn.client.api.events.impl.ChunkOcclusionEvent;
import Evelyn.client.api.events.impl.RenderBlockEntityEvent;
import Evelyn.client.mod.gui.windows.WindowsScreen;
import Evelyn.client.mod.gui.windows.impl.ItemSelectWindow;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;

public class Xray extends Module {
   public static Xray INSTANCE;
   private volatile XrayManager offlineWhitelist;
   public final BooleanSetting edit = this.add(new BooleanSetting("Edit", false).injectTask(this::openWhitelistEditor));
   private static final ThreadLocal<MutableBlockPos> THREAD_LOCAL_POS = ThreadLocal.withInitial(MutableBlockPos::new);

   public Xray() {
      super("Xray", Module.Category.Render);
      this.setChinese("矿物透视");
      INSTANCE = this;
   }

   private void openWhitelistEditor() {
      if (!this.edit.getValue()) {
         return;
      }
      this.edit.setValueWithoutTask(false);
      if (!nullCheck()) {
         XrayManager whitelist = this.getOrCreateWhitelist();
         Screen parent = mc.screen;
         mc.setScreen(new WindowsScreen(new ItemSelectWindow(whitelist)) {
            @Override
            protected void returnToMenu() {
               this.onClose();
            }

            @Override
            public void onClose() {
               mc.setScreen(parent);
            }

            @Override
            public void removed() {
               whitelist.save();
               super.removed();
            }
         });
      }
   }

   private synchronized XrayManager getOrCreateWhitelist() {
      if (FlowerClient.XRAY != null) {
         return FlowerClient.XRAY;
      }
      if (this.offlineWhitelist == null) {
         this.offlineWhitelist = new XrayManager();
      }
      return this.offlineWhitelist;
   }

   @Override
   public void onEnable() {
      this.getOrCreateWhitelist();
      if (!nullCheck()) {
         mc.levelRenderer.allChanged();
      }
   }

   @Override
   public void onDisable() {
      if (!nullCheck()) {
         mc.levelRenderer.allChanged();
      }
   }

   public boolean isBlocked(Block block) {
      XrayManager whitelist = FlowerClient.XRAY != null ? FlowerClient.XRAY : this.offlineWhitelist;
      return whitelist != null && !whitelist.inWhitelist(block.getDescriptionId());
   }

   @EventListener
   private void onRenderBlockEntity(RenderBlockEntityEvent event) {
      if (this.isBlocked(event.blockEntity.getBlockState().getBlock())) {
         event.cancel();
      }
   }

   @EventListener
   private void onChunkOcclusion(ChunkOcclusionEvent event) {
      event.cancel();
   }

   @EventListener
   private void onAmbientOcclusion(AmbientOcclusionEvent event) {
      event.lightLevel = 1.0F;
   }

   public static boolean shouldBlock(BlockState state) {
      Xray xray = INSTANCE;
      return xray != null && xray.isOn() && xray.isBlocked(state.getBlock());
   }

   public boolean modifyDrawSide(BlockState state, BlockGetter view, BlockPos pos, Direction facing, boolean returns) {
      if (!returns && !this.isBlocked(state.getBlock())) {
         BlockPos adjPos = pos.relative(facing);
         BlockState adjState = view.getBlockState(adjPos);
         return adjState.getFaceOcclusionShape(facing.getOpposite()) != Shapes.block() || adjState.getBlock() != state.getBlock() || isExposed(adjPos);
      } else {
         return returns;
      }
   }

   public static boolean isExposed(BlockPos blockPos) {
      for (Direction direction : Direction.values()) {
         if (!mc.level.getBlockState(THREAD_LOCAL_POS.get().setWithOffset(blockPos, direction)).canOcclude()) {
            return true;
         }
      }

      return false;
   }

   @Override
   public String flowerConfigClassId() {
      return "Xray";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return this.edit == setting ? "edit" : super.flowerConfigSettingFieldId(setting);
   }
}

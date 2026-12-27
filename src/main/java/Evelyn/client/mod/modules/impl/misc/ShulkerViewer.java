package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.ContainerContents;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.core.impl.PlayerManager;
import Evelyn.client.mod.gui.PeekScreen;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import java.util.Arrays;
import java.util.HashMap;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.spongepowered.asm.mixin.Unique;

public class ShulkerViewer extends Module {
   private static final ItemStack[] TOOLTIP_ITEMS = new ItemStack[27];
   public static ShulkerViewer INSTANCE;
   private static int offset;
   public final BooleanSetting toolTips = this.add(new BooleanSetting("ToolTips", true));
   public final BooleanSetting icon = this.add(new BooleanSetting("Icon", true));
   private final HashMap<UUID, ShulkerViewer.Shulker> map = new HashMap<>();
   private final BooleanSetting peek = this.add(new BooleanSetting("Peek", false).setParent());
   private final SliderSetting renderTime = this.add(
      new SliderSetting(
            "RenderTime",
            10.0,
            0.0,
            100.0,
            0.1,
            this.peek::isOpen
         )
         .setSuffix("s")
   );
   private final SliderSetting xOffset = this.add(new SliderSetting("X", 0, 0, 1500, this.peek::isOpen));
   private final SliderSetting yOffset = this.add(new SliderSetting("Y", 120, 0, 1000, this.peek::isOpen));
   private final SliderSetting space = this.add(
      new SliderSetting(
         "Space",
         78.0,
         0.0,
         200.0,
         1.0,
         this.peek::isOpen
      )
   );

   public ShulkerViewer() {
      super("ShulkerViewer", Module.Category.Misc);
      this.setChinese("潜影盒查看");
      INSTANCE = this;
   }

   public static void renderShulkerToolTip(GuiGraphicsExtractor context, int mouseX, int mouseY, ItemStack stack) {
      getItemsInContainerItem(stack, TOOLTIP_ITEMS);
      draw(context, mouseX, mouseY);
   }

   @Unique
   private static void draw(GuiGraphicsExtractor context, int mouseX, int mouseY) {
      mouseX += 8;
      mouseY -= 82;
      Render2DUtil.drawRect(context.pose(), mouseX, mouseY, 176.0F, 67.0F, new Color(0, 0, 0, 120));
      int row = 0;
      int i = 0;

      for (ItemStack itemStack : TOOLTIP_ITEMS) {
         context.item(itemStack, mouseX + 8 + i * 18, mouseY + 7 + row * 18);
         context.itemDecorations(mc.font, itemStack, mouseX + 8 + i * 18, mouseY + 7 + row * 18);
         if (++i >= 9) {
            i = 0;
            row++;
         }
      }
   }

   public static boolean hasItems(ItemStack itemStack) {
      return ContainerContents.hasItems(itemStack);
   }

   public static void getItemsInContainerItem(ItemStack itemStack, ItemStack[] items) {
      Arrays.fill(items, ItemStack.EMPTY);
      if (itemStack.getItem() == Items.ENDER_CHEST) {
         PlayerManager playerManager = FlowerClient.PLAYER;
         if (playerManager != null) {
            for (int i = 0; i < Math.min(items.length, playerManager.ENDERCHEST_ITEM.size()); i++) {
               items[i] = playerManager.ENDERCHEST_ITEM.get(i);
            }
         }
      } else if (mc.player != null) {
         ItemStack[] copies = ContainerContents.read(itemStack, items.length, mc.player.registryAccess());
         System.arraycopy(copies, 0, items, 0, items.length);
      }
   }

   public static boolean openContainer(ItemStack itemStack, ItemStack[] contents, boolean pause) {
      var playerManager = FlowerClient.PLAYER;
      if (itemStack.getItem() == Items.ENDER_CHEST ? playerManager == null || !playerManager.known : !hasItems(itemStack)) {
         return false;
      }

      getItemsInContainerItem(itemStack, contents);
      if (pause) {
         PlayerManager.screenToOpen = new PeekScreen(itemStack, contents);
      } else {
         mc.setScreen(new PeekScreen(itemStack, contents));
      }

      return true;
   }

   @Override
   public void onDisable() {
      this.map.clear();
   }

   @EventListener
   private void onClientTick(ClientTickEvent event) {
      if (!event.isPre() && FlowerClient.THREAD == null) {
         this.refreshPeeks();
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      this.refreshPeeks();
   }

   private void refreshPeeks() {
      if (nullCheck() || !this.peek.getValue()) {
         this.map.clear();
         return;
      }
      var threadManager = FlowerClient.THREAD;
      var players = threadManager != null ? threadManager.getPlayers() : mc.level.players();
      for (AbstractClientPlayer player : players) {
         ItemStack stack = player.getMainHandItem();
         if (!(stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof ShulkerBoxBlock)) {
            stack = player.getOffhandItem();
         }

         if (stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof ShulkerBoxBlock) {
            this.map.put(player.getGameProfile().id(), new ShulkerViewer.Shulker(stack, player.getGameProfile().name()));
         }
      }
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
      if (this.peek.getValue()) {
         offset = 0;
         this.map.values().removeIf(shulker -> shulker.draw(drawContext));
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "ShulkerViewer";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.toolTips == setting) {
         return "toolTips";
      } else if (this.icon == setting) {
         return "icon";
      } else if (this.peek == setting) {
         return "peek";
      } else if (this.renderTime == setting) {
         return "renderTime";
      } else if (this.xOffset == setting) {
         return "xOffset";
      } else if (this.yOffset == setting) {
         return "yOffset";
      } else {
         return this.space == setting ? "space" : super.flowerConfigSettingFieldId(setting);
      }
   }

   class Shulker {
      final ItemStack itemStack;
      final String name;
      private final Timer timer;

      public Shulker(ItemStack itemStack, String name) {
         this.itemStack = itemStack;
         this.timer = new Timer();
         this.name = name;
      }

      public boolean draw(GuiGraphicsExtractor context) {
         if (this.timer.passedS(ShulkerViewer.this.renderTime.getValue())) {
            return true;
         }

         ShulkerViewer.renderShulkerToolTip(
            context, ShulkerViewer.this.xOffset.getValueInt() - 8, ShulkerViewer.this.yOffset.getValueInt() + ShulkerViewer.offset, this.itemStack
         );
         context.text(
            Wrapper.mc.font, this.name, ShulkerViewer.this.xOffset.getValueInt(), ShulkerViewer.this.yOffset.getValueInt() + ShulkerViewer.offset - 9 - 82, -1, true
         );
         ShulkerViewer.offset = ShulkerViewer.offset + ShulkerViewer.this.space.getValueInt();
         return false;
      }
   }
}

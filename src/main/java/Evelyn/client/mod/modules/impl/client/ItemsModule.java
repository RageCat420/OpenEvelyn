package Evelyn.client.mod.modules.impl.client;

import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.render.DisplayItem;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.piston.PistonBaseBlock;

public class ItemsModule extends Module {
   public static ItemsModule INSTANCE;
   private final BooleanSetting hideEmpty = this.add(new BooleanSetting("HideEmpty", true));
   private final BooleanSetting crystal = this.add(new BooleanSetting("Crystal", true));
   private final BooleanSetting xp = this.add(new BooleanSetting("XP", true));
   private final BooleanSetting pearl = this.add(new BooleanSetting("Pearl", true));
   private final BooleanSetting obsidian = this.add(new BooleanSetting("Obsidian", true));
   private final BooleanSetting egApple = this.add(new BooleanSetting("E-GApple", true));
   private final BooleanSetting gApple = this.add(new BooleanSetting("GApple", true));
   private final BooleanSetting totem = this.add(new BooleanSetting("Totem", true));
   private final BooleanSetting web = this.add(new BooleanSetting("Web", true));
   private final BooleanSetting anchor = this.add(new BooleanSetting("Anchor", true));
   private final BooleanSetting glowstone = this.add(new BooleanSetting("Glowstone", true));
   private final BooleanSetting piston = this.add(new BooleanSetting("Piston", true));
   private final BooleanSetting redstone = this.add(new BooleanSetting("RedStone", true));
   private final BooleanSetting enderChest = this.add(new BooleanSetting("EnderChest", true));
   private final BooleanSetting firework = this.add(new BooleanSetting("Firework", true));
   private final SliderSetting xOffset = this.add(new SliderSetting("X", 100, 0, 1500));
   private final SliderSetting yOffset = this.add(new SliderSetting("Y", 100, 0, 1000));
   private final SliderSetting offset = this.add(new SliderSetting("Offset", 18, 0, 30));
   private final DisplayItem displayItem = new DisplayItem(Items.END_CRYSTAL);
   private final DisplayItem displayItem2 = new DisplayItem(Items.EXPERIENCE_BOTTLE);
   private final DisplayItem displayItem3 = new DisplayItem(Items.ENDER_PEARL);
   private final DisplayItem displayItem4 = new DisplayItem(Items.OBSIDIAN);
   private final DisplayItem displayItem5 = new DisplayItem(Items.ENCHANTED_GOLDEN_APPLE);
   private final DisplayItem displayItem6 = new DisplayItem(Items.GOLDEN_APPLE);
   private final DisplayItem displayItem7 = new DisplayItem(Items.TOTEM_OF_UNDYING);
   private final DisplayItem displayItem8 = new DisplayItem(Items.COBWEB);
   private final DisplayItem displayItem9 = new DisplayItem(Items.RESPAWN_ANCHOR);
   private final DisplayItem displayItem10 = new DisplayItem(Items.GLOWSTONE);
   private final DisplayItem displayItem11 = new DisplayItem(Items.PISTON);
   private final DisplayItem displayItem12 = new DisplayItem(Items.REDSTONE_BLOCK);
   private final DisplayItem displayItem13 = new DisplayItem(Items.ENDER_CHEST);
   private final DisplayItem displayItem14 = new DisplayItem(Items.FIREWORK_ROCKET);
   int x;
   int y;
   GuiGraphicsExtractor drawContext;

   public ItemsModule() {
      super("Items", Module.Category.Client);
      this.setChinese("物品数量");
      INSTANCE = this;
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
      if (!nullCheck()) {
         this.drawContext = drawContext;
         this.x = this.xOffset.getValueInt() - this.offset.getValueInt();
         this.y = this.yOffset.getValueInt();
         if (this.crystal.getValue()) {
            this.displayItem.setCount(this.getItemCount(Items.END_CRYSTAL));
            this.drawItem(this.displayItem.get());
         }

         if (this.xp.getValue()) {
            this.displayItem2.setCount(this.getItemCount(Items.EXPERIENCE_BOTTLE));
            this.drawItem(this.displayItem2.get());
         }

         if (this.pearl.getValue()) {
            this.displayItem3.setCount(this.getItemCount(Items.ENDER_PEARL));
            this.drawItem(this.displayItem3.get());
         }

         if (this.obsidian.getValue()) {
            this.displayItem4.setCount(this.getItemCount(Items.OBSIDIAN));
            this.drawItem(this.displayItem4.get());
         }

         if (this.egApple.getValue()) {
            this.displayItem5.setCount(this.getItemCount(Items.ENCHANTED_GOLDEN_APPLE));
            this.drawItem(this.displayItem5.get());
         }

         if (this.gApple.getValue()) {
            this.displayItem6.setCount(this.getItemCount(Items.GOLDEN_APPLE));
            this.drawItem(this.displayItem6.get());
         }

         if (this.totem.getValue()) {
            this.displayItem7.setCount(this.getItemCount(Items.TOTEM_OF_UNDYING));
            this.drawItem(this.displayItem7.get());
         }

         if (this.web.getValue()) {
            this.displayItem8.setCount(this.getItemCount(Items.COBWEB));
            this.drawItem(this.displayItem8.get());
         }

         if (this.anchor.getValue()) {
            this.displayItem9.setCount(this.getItemCount(Items.RESPAWN_ANCHOR));
            this.drawItem(this.displayItem9.get());
         }

         if (this.glowstone.getValue()) {
            this.displayItem10.setCount(this.getItemCount(Items.GLOWSTONE));
            this.drawItem(this.displayItem10.get());
         }

         if (this.piston.getValue()) {
            int pistonCount = InventoryUtil.getItemCount(PistonBaseBlock.class);
            if (pistonCount > 0 || !this.hideEmpty.getValue()) {
               this.x = this.x + this.offset.getValueInt();
               this.displayItem11.setCount(Math.max(1, pistonCount));
               this.drawItem(this.displayItem11.get());
            }
         }

         if (this.redstone.getValue()) {
            this.displayItem12.setCount(this.getItemCount(Items.REDSTONE_BLOCK));
            this.drawItem(this.displayItem12.get());
         }

         if (this.enderChest.getValue()) {
            this.displayItem13.setCount(this.getItemCount(Items.ENDER_CHEST));
            this.drawItem(this.displayItem13.get());
         }

         if (this.firework.getValue()) {
            this.displayItem14.setCount(this.getItemCount(Items.FIREWORK_ROCKET));
            this.drawItem(this.displayItem14.get());
         }
      }
   }

   private int getItemCount(Item item) {
      int i = InventoryUtil.getItemCount(item);
      if (this.hideEmpty.getValue() && i == 0) {
         return 0;
      }

      this.x = this.x + this.offset.getValueInt();
      return Math.max(i, 1);
   }

   private void drawItem(ItemStack itemStack) {
      this.drawContext.item(itemStack, this.x, this.y);
      this.drawContext.itemDecorations(mc.font, itemStack, this.x, this.y);
   }

   @Override
   public String flowerConfigClassId() {
      return "ItemsCounter";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.hideEmpty == setting) {
         return "hideEmpty";
      } else if (this.crystal == setting) {
         return "crystal";
      } else if (this.xp == setting) {
         return "xp";
      } else if (this.pearl == setting) {
         return "pearl";
      } else if (this.obsidian == setting) {
         return "obsidian";
      } else if (this.egApple == setting) {
         return "egApple";
      } else if (this.gApple == setting) {
         return "gApple";
      } else if (this.totem == setting) {
         return "totem";
      } else if (this.web == setting) {
         return "web";
      } else if (this.anchor == setting) {
         return "anchor";
      } else if (this.glowstone == setting) {
         return "glowstone";
      } else if (this.piston == setting) {
         return "piston";
      } else if (this.redstone == setting) {
         return "redstone";
      } else if (this.enderChest == setting) {
         return "enderChest";
      } else if (this.firework == setting) {
         return "firework";
      } else if (this.xOffset == setting) {
         return "xOffset";
      } else if (this.yOffset == setting) {
         return "yOffset";
      } else {
         return this.offset == setting ? "offset" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

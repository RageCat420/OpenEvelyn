package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.GameLeftEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.Locale;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;

public final class AutoSignIn extends Module {
   private final SliderSetting hotbarSlot = this.add(
      new SliderSetting(
         "HotbarSlot",
         7.0,
         1.0,
         9.0,
         1.0
      )
   );
   private final SliderSetting joinDelay = this.add(
      new SliderSetting(
            "JoinDelay",
            3.0,
            0.0,
            30.0,
            0.5
         )
         .setSuffix("s")
   );
   private final SliderSetting menuDelay = this.add(
      new SliderSetting(
            "MenuDelay",
            350.0,
            100.0,
            2000.0,
            50.0
         )
         .setSuffix("ms")
   );
   private final SliderSetting timeout = this.add(
      new SliderSetting(
            "Timeout",
            60.0,
            10.0,
            120.0,
            1.0
         )
         .setSuffix("s")
   );
   private final BooleanSetting closeMenu = this.add(new BooleanSetting("CloseMenu", true));
   private AutoSignIn.Phase phase = AutoSignIn.Phase.WAIT_ITEM;
   private ClientPacketListener connection;
   private LocalPlayer owner;
   private AbstractContainerMenu ownedMenu;
   private long phaseTick;
   private int openedId = -1;
   private int loadedId = -1;
   private boolean ownUse;
   private boolean ownClick;
   private volatile boolean interrupted;
   private String result;

   public AutoSignIn() {
      super("AutoSignIn", "Uses the lobby emerald and claims the top-right flower check-in.", Module.Category.Misc);
      this.setChinese("自动签到");
   }

   @Override
   public void onEnable() {
      this.reset();
   }

   @Override
   public void onDisable() {
      this.reset();
   }

   @EventListener
   public void onLeave(GameLeftEvent event) {
      this.reset();
   }

   @Override
   public String getInfo() {
      return this.phase == AutoSignIn.Phase.DONE ? "Done" : "Waiting";
   }

   private void reset() {
      this.connection = null;
      this.owner = null;
      this.ownedMenu = null;
      this.phase = AutoSignIn.Phase.WAIT_ITEM;
      this.phaseTick = 0L;
      this.openedId = this.loadedId = -1;
      this.result = null;
      this.ownUse = this.ownClick = this.interrupted = false;
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost()) {
         ClientPacketListener clientPacketListener = mc.getConnection();
         if (clientPacketListener == null) {
            this.reset();
         } else {
            if (clientPacketListener != this.connection) {
               this.reset();
               this.connection = clientPacketListener;
               this.phaseTick = this.now();
            }

            if (!nullCheck() && mc.gameMode != null && this.phase != AutoSignIn.Phase.DONE) {
               if (this.phase == AutoSignIn.Phase.WAIT_ITEM || this.owner == mc.player && mc.player.isAlive()) {
                  if (this.interrupted) {
                     this.finish("签到已停止：检测到手动菜单操作。", "Check-in stopped: another menu interaction.");
                  } else {
                     long now2 = this.now();
                     switch (this.phase) {
                        case WAIT_ITEM:
                           if (now2 - this.phaseTick >= this.timeout.getValue() * 20.0) {
                              this.finish("自动签到超时：未找到可用的绿宝石菜单。", "Check-in timed out: no emerald menu available.");
                              return;
                           }

                           if (now2 - this.phaseTick < this.joinDelay.getValue() * 20.0
                              || mc.screen != null
                              || mc.player.containerMenu != mc.player.inventoryMenu
                              || !mc.player.inventoryMenu.getCarried().isEmpty()
                              || !mc.player.isAlive()
                              || mc.player.isUsingItem()
                              || mc.player.isShiftKeyDown()) {
                              return;
                           }

                           int hotbarSlotValue = this.hotbarSlot.getValueInt() - 1;
                           if (!mc.player.getInventory().getItem(hotbarSlotValue).is(Items.EMERALD)) {
                              return;
                           }

                           this.openMenu(hotbarSlotValue, now2);
                           break;
                        case WAIT_MENU:
                           if (now2 - this.phaseTick >= 200L) {
                              this.finish("自动签到超时：未收到匹配的签到菜单。", "Check-in timed out: matching menu not received.");
                              return;
                           }

                           AbstractContainerMenu abstractContainerMenu = mc.player.containerMenu;
                           if (abstractContainerMenu == mc.player.inventoryMenu) {
                              if (this.openedId >= 0 || mc.screen != null) {
                                 this.finish("签到已停止：菜单已关闭或界面改变。", "Check-in stopped: menu closed or screen changed.");
                              }

                              return;
                           }

                           if (this.openedId != abstractContainerMenu.containerId || !(mc.screen instanceof AbstractContainerScreen abstractContainerScreen) || abstractContainerScreen.getMenu() != abstractContainerMenu) {
                              this.finish("签到已停止：出现了其他菜单。", "Check-in stopped: an unrelated menu opened.");
                              return;
                           }

                           if (this.loadedId != abstractContainerMenu.containerId || !this.matchesMenu(abstractContainerMenu)) {
                              return;
                           }

                           this.ownedMenu = abstractContainerMenu;
                           this.phase = AutoSignIn.Phase.WAIT_CLICK;
                           this.phaseTick = now2;
                           break;
                        case WAIT_CLICK:
                           if (!this.isOwnedScreen() || !this.matchesMenu(this.ownedMenu) || !this.ownedMenu.getCarried().isEmpty()) {
                              this.finish("签到已停止：菜单或物品改变。", "Check-in stopped: menu or items changed.");
                              return;
                           }

                           if (now2 - this.phaseTick < Math.ceil(this.menuDelay.getValue() / 50.0)) {
                              return;
                           }

                           this.phase = AutoSignIn.Phase.WAIT_RESULT;
                           this.phaseTick = now2;
                           this.ownClick = true;

                           try {
                              mc.gameMode.handleContainerInput(this.ownedMenu.containerId, 8, 0, ContainerInput.PICKUP, mc.player);
                              break;
                           } finally {
                              this.ownClick = false;
                           }
                        case WAIT_RESULT:
                           if (this.result != null) {
                              this.finish("签到结果：" + this.result, "Check-in result: " + this.result);
                           } else if (now2 - this.phaseTick >= 60L) {
                              this.finish("已点击签到；服务器是否成功请以聊天提示为准。", "Check-in clicked; check the server chat for confirmation.");
                           }
                        case DONE:
                     }
                  }
               } else {
                  this.finish("签到已停止：玩家状态改变。", "Check-in stopped: player state changed.");
               }
            }
         }
      }
   }

   private void openMenu(int slot, long nowTick) {
      this.owner = mc.player;
      int selectedSlot = this.owner.getInventory().getSelectedSlot();
      this.phase = AutoSignIn.Phase.WAIT_MENU;
      this.phaseTick = nowTick;
      this.openedId = this.loadedId = -1;
      this.ownUse = true;

      try {
         if (selectedSlot != slot) {
            InventoryUtil.switchToSlot(slot);
         }

         mc.gameMode.useItem(this.owner, InteractionHand.MAIN_HAND);
      } finally {
         if (mc.player == this.owner && mc.getConnection() == this.connection && selectedSlot != slot && this.owner.getInventory().getSelectedSlot() == slot) {
            InventoryUtil.switchToSlot(selectedSlot);
         }

         this.ownUse = false;
      }
   }

   private boolean matchesMenu(AbstractContainerMenu abstractContainerMenu) {
      return abstractContainerMenu instanceof ChestMenu chestMenu
         && chestMenu.getRowCount() == 3
         && abstractContainerMenu.slots.size() >= 27
         && abstractContainerMenu.getSlot(2).getItem().is(Items.ELYTRA)
         && abstractContainerMenu.getSlot(4).getItem().is(Items.CHEST)
         && abstractContainerMenu.getSlot(8).getItem().is(Items.POPPY)
         && abstractContainerMenu.getSlot(26).getItem().is(Items.EMERALD);
   }

   private boolean isOwnedScreen() {
      return this.ownedMenu != null
         && mc.player == this.owner
         && mc.getConnection() == this.connection
         && mc.player.containerMenu == this.ownedMenu
         && mc.screen instanceof AbstractContainerScreen abstractContainerScreen
         && abstractContainerScreen.getMenu() == this.ownedMenu;
   }

   @EventListener
   public void onPacket(PacketEvent.MainReceive mainReceive) {
      if (mc.getConnection() == this.connection && this.phase != AutoSignIn.Phase.DONE && this.phase != AutoSignIn.Phase.WAIT_ITEM) {
         if (mainReceive.getPacket() instanceof ClientboundOpenScreenPacket clientboundOpenScreenPacket) {
            if (this.phase == AutoSignIn.Phase.WAIT_MENU && this.openedId < 0) {
               this.openedId = clientboundOpenScreenPacket.getContainerId();
            } else if (this.phase != AutoSignIn.Phase.WAIT_RESULT) {
               this.interrupted = true;
            }
         } else if (mainReceive.getPacket() instanceof ClientboundContainerSetContentPacket clientboundContainerSetContentPacket) {
            if (this.phase == AutoSignIn.Phase.WAIT_MENU && clientboundContainerSetContentPacket.containerId() == this.openedId) {
               this.loadedId = clientboundContainerSetContentPacket.containerId();
            }
         } else if (this.phase == AutoSignIn.Phase.WAIT_RESULT && mainReceive.getPacket() instanceof ClientboundSystemChatPacket clientboundSystemChatPacket) {
            String text = clientboundSystemChatPacket.content().getString();
            if (this.isSignInResult(text)) {
               this.result = text;
            }
         }
      }
   }

   private boolean isSignInResult(String text) {
      String text2 = text.toLowerCase(Locale.ROOT);
      return text.contains("签到成功")
         || text.contains("已签到")
         || text.contains("已经签到")
         || text.contains("已经签过")
         || text.contains("今日签到") && (text.contains("领取") || text.contains("成功"))
         || text2.contains("check-in successful")
         || text2.contains("already checked in")
         || text2.contains("daily reward claimed");
   }

   @EventListener
   public void onSend(PacketEvent.Send send) {
      if (mc.getConnection() == this.connection
         && this.phase != AutoSignIn.Phase.WAIT_ITEM
         && this.phase != AutoSignIn.Phase.DONE
         && (
            !this.ownClick && send.getPacket() instanceof ServerboundContainerClickPacket
               || !this.ownUse
                  && this.phase != AutoSignIn.Phase.WAIT_RESULT
                  && (send.getPacket() instanceof ServerboundUseItemPacket || send.getPacket() instanceof ServerboundUseItemOnPacket)
         )) {
         this.interrupted = true;
      }
   }

   private long now() {
      return mc.gui.getGuiTicks();
   }

   private void finish(String text2, String text) {
      boolean empty = this.ownedMenu != null && this.ownedMenu.getCarried().isEmpty() && this.isOwnedScreen();
      this.phase = AutoSignIn.Phase.DONE;
      if (empty && this.closeMenu.getValue() && !this.interrupted) {
         mc.player.closeContainer();
      }

      this.sendMessage(ClientSetting.INSTANCE.chinese.getValue() ? text2 : text);
      this.ownedMenu = null;
      this.owner = null;
   }

   @Override
   public String flowerConfigClassId() {
      return "AutoSignIn";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (setting == this.hotbarSlot) {
         return "hotbarSlot";
      } else if (setting == this.joinDelay) {
         return "joinDelay";
      } else if (setting == this.menuDelay) {
         return "menuDelay";
      } else if (setting == this.timeout) {
         return "timeout";
      } else if (setting == this.closeMenu) {
         return "closeMenu";
      } else if (setting == this.drawn) {
         return "drawn";
      } else {
         return setting == this.getBindSetting() ? "bindSetting" : null;
      }
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      return null;
   }

   private enum Phase {
      WAIT_ITEM,
      WAIT_MENU,
      WAIT_CLICK,
      WAIT_RESULT,
      DONE;
   }
}

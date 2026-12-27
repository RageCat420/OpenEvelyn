package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.ServerConnectBeginEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.ContainerPackets;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import it.unimi.dsi.fastutil.Pair;
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.objects.ObjectObjectImmutablePair;
import java.util.HashMap;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class AutoReconnect extends Module {
   public static AutoReconnect INSTANCE;
   public final BooleanSetting rejoin = this.add(new BooleanSetting("Rejoin", true));
   public final SliderSetting delay = this.add(
      new SliderSetting(
            "Delay",
            5.0,
            0.0,
            20.0,
            0.1
         )
         .setSuffix("s")
   );
   public final BooleanSetting autoLogin = this.add(new BooleanSetting("AutoAuth", true));
   public final SliderSetting afterLoginTime = this.add(
      new SliderSetting(
            "AfterLoginTime",
            3.0,
            0.0,
            10.0,
            0.1
         )
         .setSuffix("s")
   );
   public final BooleanSetting autoQueue = this.add(new BooleanSetting("AutoQueue", true));
   public final SliderSetting joinQueueDelay = this.add(
      new SliderSetting(
            "JoinQueueDelay",
            3.0,
            0.0,
            10.0,
            0.1
         )
         .setSuffix("s")
   );
   final StringSetting password = this.add(new StringSetting("password", "123456"));
   public final BooleanSetting autoAnswer = this.add(new BooleanSetting("AutoAnswer", true));
   public static boolean inQueueServer = false;
   private AutoReconnect.QueueState queueState = AutoReconnect.QueueState.IDLE;
   private final Timer timer = new Timer();
   private final Timer timer2 = new Timer();
   private final Timer timer3 = new Timer();
   public Pair<ServerAddress, ServerData> lastServerConnection;
   private boolean login = false;
   final String[] abc = new String[]{"A", "B", "C"};
   public static final HashMap<String, String> asks = new HashMap<String, String>() {
      {
         this.put("红石火把", "15");
         this.put("猪被闪电", "僵尸猪人");
         this.put("小箱子能", "27");
         this.put("开服年份", "2020");
         this.put("定位末地遗迹", "0");
         this.put("爬行者被闪电", "高压爬行者");
         this.put("大箱子能", "54");
         this.put("羊驼会主动", "不会");
         this.put("无限水", "3");
         this.put("挖掘速度最快", "金镐");
         this.put("凋灵死后", "下界之星");
         this.put("苦力怕的官方", "爬行者");
         this.put("南瓜的生长", "不需要");
         this.put("定位末地", "0");
      }
   };

   public AutoReconnect() {
      super("AutoReconnect", Module.Category.Misc);
      this.setChinese("自动重连");
      INSTANCE = this;
      FlowerClient.EVENT_BUS.subscribe(new AutoReconnect.StaticListener());
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.login && this.timer2.passedS(this.afterLoginTime.getValue())) {
         mc.getConnection().sendCommand("login " + this.password.getValue());
         this.login = false;
      }

      if (nullCheck()) {
         inQueueServer = false;
         this.queueState = AutoReconnect.QueueState.IDLE;
      } else {
         inQueueServer = InventoryUtil.findItem(Items.COMPASS) != -1;
         if (this.autoQueue.getValue() && inQueueServer) {
            this.processQueue();
         }
      }
   }

   private void processQueue() {
      switch (this.queueState) {
         case IDLE:
            if (this.timer.passedS(this.joinQueueDelay.getValue())) {
               this.queueState = AutoReconnect.QueueState.SWITCH;
               this.timer3.reset();
            }
            break;
         case SWITCH:
            int slot = InventoryUtil.findItem(Items.COMPASS);
            if (slot == -1) {
               this.queueState = AutoReconnect.QueueState.IDLE;
               this.timer.reset();
               return;
            }

            InventoryUtil.switchToSlot(slot);
            this.queueState = AutoReconnect.QueueState.RIGHT_CLICK;
            this.timer3.reset();
            break;
         case RIGHT_CLICK:
            if (this.timer3.passedMs(250.0)) {
               sendSequencedPacket(
                  id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, FlowerClient.ROTATION.getLastYaw(), FlowerClient.ROTATION.getLastPitch())
               );
               this.queueState = AutoReconnect.QueueState.WAIT_GUI;
               this.timer3.reset();
            }
            break;
         case WAIT_GUI:
            if (mc.screen instanceof ContainerScreen screen) {
               this.queueState = AutoReconnect.QueueState.CLICK_COMPASS;
               this.timer3.reset();
            } else if (this.timer3.passedS(3.0)) {
               this.queueState = AutoReconnect.QueueState.IDLE;
               this.timer.reset();
            }
            break;
         case CLICK_COMPASS:
            if (!this.timer3.passedMs(250.0)) {
               return;
            }

            if (!(mc.screen instanceof ContainerScreen screen)) {
               this.queueState = AutoReconnect.QueueState.IDLE;
               this.timer.reset();
               return;
            }

            int compassSlot = -1;

            for (int changedSlots = 0; changedSlots < ((ChestMenu)screen.getMenu()).slots.size(); changedSlots++) {
               if (((Slot)((ChestMenu)screen.getMenu()).slots.get(changedSlots)).getItem().getItem() == Items.COMPASS) {
                  compassSlot = changedSlots;
                  break;
               }
            }

            if (compassSlot == -1) {
               if (this.timer3.passedS(2.0)) {
                  this.queueState = AutoReconnect.QueueState.IDLE;
                  this.timer.reset();
               }

               return;
            }

            Int2ObjectMap<ItemStack> changedSlots = new Int2ObjectArrayMap();
            int syncId = ((ChestMenu)screen.getMenu()).containerId;
            mc.getConnection()
               .send(
                  ContainerPackets.click(
                     syncId,
                     ((ChestMenu)screen.getMenu()).getStateId(),
                     compassSlot,
                     0,
                     ContainerInput.PICKUP,
                     ((Slot)((ChestMenu)screen.getMenu()).slots.get(compassSlot)).getItem().copy(),
                     changedSlots,
                     mc.getConnection().decoratedHashOpsGenenerator()
                  )
               );
            mc.player.closeContainer();
            this.queueState = AutoReconnect.QueueState.IDLE;
            this.timer.reset();
      }
   }

   @Override
   public void onLogin() {
      Evelyn.client.mod.modules.impl.misc.AutoLog.loggedOut = false;
      if (this.autoLogin.getValue()) {
         this.login = true;
         this.timer2.reset();
      }
   }

   public boolean rejoin() {
      return this.isOn() && this.rejoin.getValue() && !Evelyn.client.mod.modules.impl.misc.AutoLog.loggedOut;
   }

   @Override
   public void onLogout() {
      inQueueServer = false;
      this.queueState = AutoReconnect.QueueState.IDLE;
   }

   @Override
   public void onDisable() {
      inQueueServer = false;
      this.queueState = AutoReconnect.QueueState.IDLE;
   }

   @EventListener
   public void onPacketReceive(PacketEvent.Receive e) {
      if (!nullCheck()) {
         if (this.autoAnswer.getValue()) {
            if (inQueueServer) {
               if (e.getPacket() instanceof ClientboundSystemChatPacket packet) {
                  String msg = packet.content().getString();

                  for (String key : asks.keySet()) {
                     if (msg.contains(key)) {
                        for (String s : this.abc) {
                           if (msg.contains(s + "." + asks.get(key))) {
                              mc.getConnection().sendChat(s.toLowerCase());
                              return;
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "AutoReconnect";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.rejoin == setting) {
         return "rejoin";
      } else if (this.delay == setting) {
         return "delay";
      } else if (this.autoLogin == setting) {
         return "autoLogin";
      } else if (this.afterLoginTime == setting) {
         return "afterLoginTime";
      } else if (this.autoQueue == setting) {
         return "autoQueue";
      } else if (this.joinQueueDelay == setting) {
         return "joinQueueDelay";
      } else if (this.password == setting) {
         return "password";
      } else {
         return this.autoAnswer == setting ? "autoAnswer" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private enum QueueState {
      IDLE,
      SWITCH,
      RIGHT_CLICK,
      WAIT_GUI,
      CLICK_COMPASS;
   }

   private class StaticListener {
      @EventListener
      private void onGameJoined(ServerConnectBeginEvent event) {
         AutoReconnect.this.lastServerConnection = new ObjectObjectImmutablePair(event.address, event.info);
      }
   }
}

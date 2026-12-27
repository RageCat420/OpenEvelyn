package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import com.mojang.authlib.GameProfile;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Entry;
import net.minecraft.sounds.SoundEvents;

public final class PlayerNotify extends Module {
   private final BooleanSetting join = this.add(new BooleanSetting("Join", true));
   private final BooleanSetting leave = this.add(new BooleanSetting("Leave", true));
   private final BooleanSetting friendSound = this.add(new BooleanSetting("FriendSound", true));
   private final BooleanSetting dogSound = this.add(new BooleanSetting("DogSound", true));
   private final Map<UUID, String> map = new HashMap<>();
   private ClientPacketListener clientPacketListener;
   private volatile long generation;

   public PlayerNotify() {
      super("PlayerNotify", Module.Category.Misc);
      this.setChinese("玩家进出提示");
   }

   @Override
   public void onEnable() {
      this.reset();
      this.loadOnlinePlayers();
   }

   @Override
   public void onDisable() {
      this.reset();
   }

   private void reset() {
      this.generation++;
      this.map.clear();
      this.clientPacketListener = null;
   }

   private void loadOnlinePlayers() {
      if (mc.level != null && mc.getConnection() != null) {
         this.clientPacketListener = mc.getConnection();

         for (PlayerInfo info : this.clientPacketListener.getOnlinePlayers()) {
            GameProfile profile = info.getProfile();
            this.map.put(profile.id(), profile.name());
         }
      }
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost()) {
         if (mc.level == null || mc.getConnection() != this.clientPacketListener) {
            this.reset();
            this.loadOnlinePlayers();
         }
      }
   }

   @EventListener
   public void onPacket(PacketEvent.Receive event) {
      this.observeRoster(event);
   }

   @EventListener
   public void onMainReceive(PacketEvent.MainReceive event) {
      if (FlowerClient.MODULE == null) {
         this.observeRoster(event);
      }
   }

   private void observeRoster(PacketEvent event) {
      ClientPacketListener receivedOn = mc.getConnection();
      long receivedGeneration = this.generation;
      if (receivedOn != null && mc.level != null) {
         if (event.getPacket() instanceof ClientboundPlayerInfoUpdatePacket packet && packet.actions().contains(Action.ADD_PLAYER)) {
            Map<UUID, String> added = new LinkedHashMap<>();

            for (Entry entry : packet.newEntries()) {
               if (entry.profile() != null) {
                  added.put(entry.profile().id(), entry.profile().name());
               }
            }

            mc.execute(() -> {
               if (this.accept(receivedOn, receivedGeneration)) {
                  added.forEach((id, name) -> {
                     if (this.map.put(id, name) == null && !id.equals(mc.player.getUUID())) {
                        this.handlePlayerChange(name, true);
                     }
                  });
               }
            });
         } else if (event.getPacket() instanceof ClientboundPlayerInfoRemovePacket packet) {
            List<UUID> removed = List.copyOf(packet.profileIds());
            mc.execute(() -> {
               if (this.accept(receivedOn, receivedGeneration)) {
                  for (UUID id : removed) {
                     String name = this.map.remove(id);
                     if (name != null && !id.equals(mc.player.getUUID())) {
                        this.handlePlayerChange(name, false);
                     }
                  }
               }
            });
         }
      }
   }

   private boolean accept(ClientPacketListener receivedOn, long receivedGeneration) {
      return this.isOn() && mc.player != null && mc.level != null && mc.getConnection() == receivedOn && this.clientPacketListener == receivedOn && this.generation == receivedGeneration;
   }

   private void handlePlayerChange(String name, boolean entering) {
      boolean cn = ClientSetting.INSTANCE.chinese.getValue();
      boolean friend = FlowerClient.FRIEND.contains(name) || FlowerClient.FRIEND.isFriend(name);
      boolean dog = FlowerClient.DOG.contains(name);
      boolean selectedPlayer = friend ? this.friendSound.getValue() : dog && this.dogSound.getValue();
      if ((entering ? this.join.getValue() : this.leave.getValue()) || selectedPlayer) {
         this.sendMessage(
            (friend ? "§a" : (dog ? "§c" : "§7")) + name + " §7" + (cn ? (entering ? "进入游戏" : "离开游戏") : (entering ? "joined the game" : "left the game"))
         );
      }

      if (entering && selectedPlayer) {
         mc.getSoundManager()
            .play(
               SimpleSoundInstance.forUI(
                  friend ? SoundEvents.EXPERIENCE_ORB_PICKUP : SoundEvents.ANVIL_LAND,
                  friend ? 1.2F : 0.8F
               )
            );
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "PlayerNotify";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.join == setting) {
         return "join";
      } else if (this.leave == setting) {
         return "leave";
      } else if (this.friendSound == setting) {
         return "friendSound";
      } else {
         return this.dogSound == setting ? "dogSound" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

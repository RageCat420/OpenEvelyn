package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.equine.Donkey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

public class AntiBaseKill extends Module {
   public static AntiBaseKill INSTANCE;
   private final SliderSetting checkRange = this.add(
      new SliderSetting(
         "CheckRange",
         30.0,
         10.0,
         100.0,
         1.0
      )
   );
   private final BooleanSetting chest = this.add(new BooleanSetting("Chest", true).setParent());
   private final SliderSetting chestCount = this.add(
      new SliderSetting(
         "ChestCount",
         50.0,
         1.0,
         500.0,
         1.0,
         () -> this.chest.isOpen()
      )
   );
   private final BooleanSetting sign = this.add(new BooleanSetting("Sign", true).setParent());
   private final SliderSetting signCount = this.add(
      new SliderSetting(
         "SignCount",
         10.0,
         1.0,
         100.0,
         1.0,
         () -> this.sign.isOpen()
      )
   );
   private final BooleanSetting donkey = this.add(new BooleanSetting("Donkey", true).setParent());
   private final SliderSetting donkeyCount = this.add(
      new SliderSetting(
         "DonkeyCount",
         5.0,
         1.0,
         50.0,
         1.0,
         () -> this.donkey.isOpen()
      )
   );
   private final BooleanSetting c03Check = this.add(new BooleanSetting("C03Check", true).setParent());
   private final SliderSetting c03Range = this.add(
      new SliderSetting(
         "C03Range",
         1000.0,
         1000.0,
         5000.0,
         100.0,
         () -> this.c03Check.isOpen()
      )
   );
   private final Set<String> set = new HashSet<>();
   private boolean protectionActive = false;
   private int lockTicks = 0;

   public AntiBaseKill() {
      super("AntiBaseKill", "Auto friend players when in base", Module.Category.Player);
      this.setChinese("防拆家");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      this.protectionActive = false;
      this.set.clear();
      this.lockTicks = 0;
      this.ensureFriendEnabled();
   }

   @Override
   public void onDisable() {
      this.removeTempFriends();
      this.protectionActive = false;
      this.lockTicks = 0;
   }

   private void ensureFriendEnabled() {
      if (Evelyn.client.mod.modules.impl.misc.Friend.INSTANCE != null && !Evelyn.client.mod.modules.impl.misc.Friend.INSTANCE.isOn()) {
         Evelyn.client.mod.modules.impl.misc.Friend.INSTANCE.toggle();
         CommandManager.sendMessage("§7[AntiSB] §e自动开启好友模块。");
      }
   }

   @EventListener
   public void onPacketReceive(PacketEvent.Receive event) {
      if (!nullCheck() && mc.player != null) {
         if (this.c03Check.getValue() && event.getPacket() instanceof ClientboundPlayerPositionPacket packet) {
            double packetX = packet.change().position().x;
            double packetZ = packet.change().position().z;
            double deltaX = packetX - mc.player.getX();
            double deltaZ = packetZ - mc.player.getZ();
            double distXZ = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
            if (distXZ >= this.c03Range.getValue()) {
               this.lockTicks = 30;
               CommandManager.sendMessage("§7[AntiSB] §6检测到超穿 (" + (int)distXZ + "m)，进入免战锁。");
            }
         }
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!nullCheck()) {
         if (mc.player.tickCount % 20 == 0) {
            this.ensureFriendEnabled();
         }

         boolean isBase = false;
         if (this.lockTicks > 0) {
            this.lockTicks--;
            isBase = true;
         } else {
            if (!this.chest.getValue() && !this.sign.getValue() && !this.donkey.getValue()) {
               this.updateProtection(false);
               return;
            }

            int currentChests = 0;
            int currentSigns = 0;
            int currentDonkeys = 0;
            double range = this.checkRange.getValue();
            double rangeSq = range * range;
            if (this.donkey.getValue()) {
               for (Entity entity : mc.level.entitiesForRendering()) {
                  if (entity instanceof Donkey && mc.player.distanceToSqr(entity) <= rangeSq) {
                     currentDonkeys++;
                  }
               }
            }

            if (this.chest.getValue() || this.sign.getValue()) {
               BlockPos playerPos = mc.player.blockPosition();
               int r = (int)range;
               ChunkPos minChunk = ChunkPos.containing(playerPos.offset(-r, 0, -r));
               ChunkPos maxChunk = ChunkPos.containing(playerPos.offset(r, 0, r));

               for (int cx = minChunk.x(); cx <= maxChunk.x(); cx++) {
                  for (int cz = minChunk.z(); cz <= maxChunk.z(); cz++) {
                     if (mc.level.getChunkSource().hasChunk(cx, cz)) {
                        LevelChunk chunk = mc.level.getChunk(cx, cz);

                        for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                           if (blockEntity.getBlockPos().distSqr(playerPos) <= rangeSq) {
                              if (this.chest.getValue() && blockEntity instanceof ChestBlockEntity) {
                                 currentChests++;
                              } else if (this.sign.getValue() && blockEntity instanceof SignBlockEntity) {
                                 currentSigns++;
                              }
                           }
                        }
                     }
                  }
               }
            }

            isBase = true;
            if (this.chest.getValue() && currentChests < this.chestCount.getValueInt()) {
               isBase = false;
            }

            if (this.sign.getValue() && currentSigns < this.signCount.getValueInt()) {
               isBase = false;
            }

            if (this.donkey.getValue() && currentDonkeys < this.donkeyCount.getValueInt()) {
               isBase = false;
            }
         }

         this.updateProtection(isBase);
      }
   }

   private void updateProtection(boolean isBase) {
      if (isBase) {
         if (!this.protectionActive) {
            CommandManager.sendMessage("§7[AntiSB] §a免战保护已开启。");
            this.protectionActive = true;
         }

         this.addNearbyFriends();
      } else if (this.protectionActive) {
         CommandManager.sendMessage("§7[AntiSB] §c免战保护已关闭。");
         this.protectionActive = false;
         this.removeTempFriends();
      }
   }

   private void addNearbyFriends() {
      double rangeSq = this.checkRange.getValue() * this.checkRange.getValue();

      for (Player player : mc.level.players()) {
         if (player != mc.player && mc.player.distanceToSqr(player) <= rangeSq) {
            String playerName = player.getGameProfile().name();
            if (!FlowerClient.FRIEND.isFriend(playerName) && !this.set.contains(playerName)) {
               FlowerClient.FRIEND.add(playerName);
               this.set.add(playerName);
               CommandManager.sendMessage("§7[AntiSB] §a添加临时好友: §f" + playerName);
            }
         }
      }
   }

   private void removeTempFriends() {
      if (!this.set.isEmpty()) {
         for (String playerName : this.set) {
            FlowerClient.FRIEND.remove(playerName);
            CommandManager.sendMessage("§7[AntiSB] §c移除临时好友: §f" + playerName);
         }

         this.set.clear();
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "AntiBaseKill";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.checkRange == setting) {
         return "checkRange";
      } else if (this.chest == setting) {
         return "chest";
      } else if (this.chestCount == setting) {
         return "chestCount";
      } else if (this.sign == setting) {
         return "sign";
      } else if (this.signCount == setting) {
         return "signCount";
      } else if (this.donkey == setting) {
         return "donkey";
      } else if (this.donkeyCount == setting) {
         return "donkeyCount";
      } else if (this.c03Check == setting) {
         return "c03Check";
      } else {
         return this.c03Range == setting ? "c03Range" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

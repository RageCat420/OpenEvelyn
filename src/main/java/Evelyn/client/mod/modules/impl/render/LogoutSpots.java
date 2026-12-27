package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.asm.accessors.IEntity;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.render.ModelPlayer;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.api.utils.render.ScreenEffectBounds;
import Evelyn.client.api.utils.render.WorldTextRenderer;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.google.common.collect.Maps;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Entry;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class LogoutSpots extends Module {
   public static LogoutSpots INSTANCE;
   private final ColorSetting box = this.add(new ColorSetting("Box", new Color(255, 255, 255, 100)).injectBoolean(true));
   private final ColorSetting fill = this.add(new ColorSetting("Fill", new Color(255, 255, 255, 100)).injectBoolean(true));
   private final ColorSetting text = this.add(new ColorSetting("Text", new Color(255, 255, 255, 255)).injectBoolean(true));
   private final ColorSetting chamsFill = this.add(new ColorSetting("ChamsFill", new Color(255, 255, 255, 100)).injectBoolean(true));
   private final ColorSetting chamsLine = this.add(new ColorSetting("ChamsLine", new Color(255, 255, 255, 100)).injectBoolean(true));
   final Map<UUID, Player> playerCache = Maps.newConcurrentMap();
   final Map<UUID, ModelPlayer> logoutCache = Maps.newConcurrentMap();
   private final BooleanSetting health = this.add(new BooleanSetting("Health", true));
   private final BooleanSetting totem = this.add(new BooleanSetting("Totem", true));
   private final BooleanSetting armorOnly = this.add(new BooleanSetting("ArmorOnly", false));
   private final BooleanSetting message = this.add(new BooleanSetting("Message", true));
   private ClientLevel clientLevel;
   private final SliderSetting maxRecords = this.add(
      new SliderSetting(
         "MaxRecords",
         256.0,
         16.0,
         2048.0,
         1.0
      )
   );
   private final LinkedHashMap<UUID, Boolean> linkedHashMap = new LinkedHashMap<>();

   public LogoutSpots() {
      super("LogoutSpots", Module.Category.Render);
      INSTANCE = this;
      this.setChinese("退出记录");
   }

   public Collection<ModelPlayer> getLogoutSpots() {
      return this.logoutCache.values();
   }

   private void resetOnLevelChange() {
      if (this.clientLevel != mc.level) {
         this.playerCache.clear();
         this.logoutCache.clear();
         this.linkedHashMap.clear();
         this.clientLevel = mc.level;
      }
   }

   @EventListener
   public void onPacketReceive(PacketEvent.MainReceive event) {
      this.resetOnLevelChange();
      if (!nullCheck()) {
         if (event.getPacket() instanceof ClientboundPlayerInfoUpdatePacket packet && packet.actions().contains(Action.ADD_PLAYER)) {
            for (Entry entry : packet.newEntries()) {
               if (entry.gameMode() != GameType.SPECTATOR) {
                  UUID id = entry.profile().id();
                  ModelPlayer record = this.logoutCache.remove(id);
                  this.linkedHashMap.remove(id);
                  if (record != null && (!this.armorOnly.getValue() || hasArmor(record.player)) && this.message.getValue()) {
                     this.sendLogMessage(record.player, "Logged back");
                  }
               }
            }
         } else if (event.getPacket() instanceof ClientboundPlayerInfoRemovePacket packet) {
            for (UUID id : packet.profileIds()) {
               Player player = this.playerCache.remove(id);
               if (player != null && !this.logoutCache.containsKey(id) && (!this.armorOnly.getValue() || hasArmor(player))) {
                  this.logoutCache.put(id, new ModelPlayer(player));
                  this.linkedHashMap.put(id, Boolean.TRUE);
                  if (this.message.getValue()) {
                     this.sendLogMessage(player, "Logged out");
                  }
               }
            }
         }

         while (this.linkedHashMap.size() > this.maxRecords.getValueInt()) {
            UUID oldest = this.linkedHashMap.keySet().iterator().next();
            this.linkedHashMap.remove(oldest);
            this.logoutCache.remove(oldest);
         }
      }
   }

   private static boolean hasArmor(Player player) {
      return !player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
         || !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
         || !player.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
         || !player.getItemBySlot(EquipmentSlot.FEET).isEmpty();
   }

   private void sendLogMessage(Player player, String action) {
      this.sendMessage(
         "§f" + player.getName().getString() + " §r" + action + " at §f" + player.getBlockX() + ", " + player.getBlockY() + ", " + player.getBlockZ()
      );
   }

   @Override
   public void onDisable() {
      this.playerCache.clear();
      this.logoutCache.clear();
      this.linkedHashMap.clear();
      this.clientLevel = null;
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      this.resetOnLevelChange();
      if (!nullCheck()) {
         this.playerCache.clear();

         for (AbstractClientPlayer player : (FlowerClient.THREAD != null ? FlowerClient.THREAD.getPlayers() : mc.level.players())) {
            if (player != null && !player.equals(mc.player)) {
               this.playerCache.put(player.getGameProfile().id(), player);
            }
         }
      }
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      this.resetOnLevelChange();
      if (!nullCheck()) {
         try (
            WorldTextRenderer.Batch textBatch = WorldTextRenderer.batch();
            Render3DUtil.BoxBatch boxes = Render3DUtil.boxBatch();
         ) {
            for (ModelPlayer data : this.logoutCache.values()) {
               Player player = data.player;
               if ((!this.armorOnly.getValue() || hasArmor(player)) && ScreenEffectBounds.visible(player, 256)) {
                  AABB box = ((IEntity)player).getDimensions().makeBoundingBox(player.position());
                  if (this.box.booleanValue) {
                     Render3DUtil.drawBox(matrixStack, box, this.box.getValue());
                  }

                  if (this.fill.booleanValue) {
                     Render3DUtil.drawFill(matrixStack, box, this.fill.getValue());
                  }

                  if (this.chamsFill.booleanValue || this.chamsLine.booleanValue) {
                     data.render(matrixStack, this.chamsFill, this.chamsLine);
                  }

                  if (this.text.booleanValue) {
                     Render3DUtil.drawText3D(
                        player.getName().getString()
                           + (
                              this.health.getValue()
                                 ? Evelyn.client.mod.modules.impl.hud.TextRadar.getHealthColor(player)
                                    + " "
                                    + round2(player.getHealth() + player.getAbsorptionAmount())
                                 : ""
                           )
                           + (
                              this.totem.getValue() && FlowerClient.POP.getPop(player) > 0
                                 ? Evelyn.client.mod.modules.impl.hud.TextRadar.getPopColor(FlowerClient.POP.getPop(player)) + " -" + FlowerClient.POP.getPop(player)
                                 : ""
                           ),
                        new Vec3(
                           player.getX(),
                           ((IEntity)player).getDimensions().makeBoundingBox(player.position()).maxY + 0.5,
                           player.getZ()
                        ),
                        this.text.getValue()
                     );
                  }
               }
            }
         }
      }
   }

   public static float round2(double rawValue) {
      BigDecimal bd = new BigDecimal(rawValue);
      bd = bd.setScale(1, RoundingMode.HALF_UP);
      return bd.floatValue();
   }

   @Override
   public String flowerConfigClassId() {
      return "LogoutSpots";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.box == setting) {
         return "box";
      } else if (this.fill == setting) {
         return "fill";
      } else if (this.text == setting) {
         return "text";
      } else if (this.chamsFill == setting) {
         return "chamsFill";
      } else if (this.chamsLine == setting) {
         return "chamsLine";
      } else if (this.health == setting) {
         return "health";
      } else if (this.totem == setting) {
         return "totem";
      } else if (this.armorOnly == setting) {
         return "armorOnly";
      } else if (this.message == setting) {
         return "message";
      } else {
         return this.maxRecords == setting ? "maxRecords" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

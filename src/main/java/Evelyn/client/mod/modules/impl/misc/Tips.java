package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.DeathEvent;
import Evelyn.client.api.events.impl.EntitySpawnEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.RemoveEntityEvent;
import Evelyn.client.api.events.impl.TotemEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import java.text.DecimalFormat;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

public class Tips extends Module {
   public static Tips INSTANCE;
   public final BooleanSetting visualRange = this.add(new BooleanSetting("VisualRange", false).setParent());
   public final BooleanSetting friends = this.add(new BooleanSetting("Friends", false, this.visualRange::isOpen));
   public final BooleanSetting popCounter = this.add(new BooleanSetting("PopCounter", true));
   public final BooleanSetting deathCoords = this.add(new BooleanSetting("DeathCoords", true));
   public final BooleanSetting serverLag = this.add(new BooleanSetting("ServerLag", true));
   public final BooleanSetting lagBack = this.add(new BooleanSetting("LagBack", true));
   public final BooleanSetting potion = this.add(new BooleanSetting("Potion", true).setParent());
   public final BooleanSetting resistanceLevelCheck = this.add(new BooleanSetting("ResistanceLevelCheck", true, this.potion::isOpen));
   private final SliderSetting yOffset = this.add(new SliderSetting("YOffset", 0, -200, 200, this.potion::isOpen));
   public final BooleanSetting healthWarn = this.add(new BooleanSetting("HealthWarn", true).setParent());
   public final SliderSetting minHealth = this.add(
      new SliderSetting(
         "MinHealth",
         6.0,
         0.0,
         20.0,
         1.0,
         this.healthWarn::isOpen
      )
   );
   public final SliderSetting xPos = this.add(
      new SliderSetting(
         "XPos",
         469.0,
         0.0,
         1000.0,
         1.0,
         this.healthWarn::isOpen
      )
   );
   public final SliderSetting yPos = this.add(
      new SliderSetting(
         "YPos",
         378.0,
         0.0,
         1000.0,
         1.0,
         this.healthWarn::isOpen
      )
   );
   public final BooleanSetting hwPlaySound = this.add(new BooleanSetting("HWPlaySound", false, this.healthWarn::isOpen));
   public final BooleanSetting blinkEffect = this.add(new BooleanSetting("BlinkEffect", true, this.healthWarn::isOpen));
   public final BooleanSetting showHealthText = this.add(new BooleanSetting("ShowHealthText", true, this.healthWarn::isOpen));
   public final BooleanSetting shadowText = this.add(new BooleanSetting("ShadowText", true, this.healthWarn::isOpen));
   public final SliderSetting iconSize = this.add(
      new SliderSetting(
         "IconSize",
         32.0,
         16.0,
         64.0,
         1.0,
         this.healthWarn::isOpen
      )
   );
   private static final Identifier HEALTH_WARNING_TEXTURE = Identifier.fromNamespaceAndPath("alienclient", "textures/healthwarn/warning.png");
   private static final int TEXTURE_WIDTH = 32;
   private static final int TEXTURE_HEIGHT = 32;
   private static final long SOUND_COOLDOWN_MS = 1000L;
   final DecimalFormat df = new DecimalFormat("0.0");
   final int color = new Color(190, 0, 0).getRGB();
   private final Timer serverLagTimer = new Timer();
   private final Timer timer = new Timer();
   int turtles = 0;
   private long lastWarnSoundTime = 0L;

   public Tips() {
      super("Tips", Module.Category.Misc);
      this.setChinese("提示");
      INSTANCE = this;
   }

   @EventListener
   public void onAddEntity(EntitySpawnEvent event) {
      if (this.visualRange.getValue() && event.getEntity() instanceof Player && event.getEntity().getDisplayName() != null) {
         String playerName = event.getEntity().getDisplayName().getString();
         boolean isFriend = FlowerClient.FRIEND.isFriend(playerName);
         if ((!isFriend || this.friends.getValue()) && event.getEntity() != mc.player) {
            CommandManager.sendMessageId(
               (isFriend ? ChatFormatting.AQUA + playerName : ChatFormatting.WHITE + playerName) + "§f entered your visual range.",
               event.getEntity().getId() + 777
            );
            mc.level
               .playSound(
                  mc.player,
                  mc.player.blockPosition(),
                  SoundEvents.EXPERIENCE_ORB_PICKUP,
                  SoundSource.PLAYERS,
                  100.0F,
                  1.9F
               );
         }
      }
   }

   @EventListener
   public void onRemoveEntity(RemoveEntityEvent event) {
      if (this.visualRange.getValue() && event.getEntity() instanceof Player && event.getEntity().getDisplayName() != null) {
         String playerName = event.getEntity().getDisplayName().getString();
         boolean isFriend = FlowerClient.FRIEND.isFriend(playerName);
         if ((!isFriend || this.friends.getValue()) && event.getEntity() != mc.player) {
            CommandManager.sendMessageId(
               (isFriend ? ChatFormatting.AQUA + playerName : ChatFormatting.WHITE + playerName) + "§f left your visual range.",
               event.getEntity().getId() + 777
            );
            mc.level
               .playSound(
                  mc.player,
                  mc.player.blockPosition(),
                  SoundEvents.EXPERIENCE_ORB_PICKUP,
                  SoundSource.PLAYERS,
                  100.0F,
                  1.9F
               );
         }
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.potion.getValue()) {
         this.turtles = InventoryUtil.getPotionCount((MobEffect)MobEffects.RESISTANCE.value());
      }

      if (this.healthWarn.getValue() && !nullCheck()) {
         Player player = mc.player;
         if (player != null) {
            float currentHealth = player.getHealth() + player.getAbsorptionAmount();
            float minHealthValue = (float)this.minHealth.getValue();
            if (currentHealth <= minHealthValue && this.hwPlaySound.getValue()) {
               long currentTime = System.currentTimeMillis();
               if (currentTime - this.lastWarnSoundTime > 1000L) {
                  mc.level
                     .playSound(
                        player,
                        player.blockPosition(),
                        SoundEvents.PLAYER_HURT,
                        SoundSource.PLAYERS,
                        1.0F,
                        1.0F
                     );
                  this.lastWarnSoundTime = currentTime;
               }
            }
         }
      }
   }

   @EventListener
   public void onPacketEvent(PacketEvent.Receive event) {
      this.observePacket(event);
   }

   @EventListener
   public void onMainReceive(PacketEvent.MainReceive event) {
      if (FlowerClient.MODULE == null) {
         this.observePacket(event);
      }
   }

   private void observePacket(PacketEvent event) {
      this.serverLagTimer.reset();
      if (event.getPacket() instanceof ClientboundPlayerPositionPacket) {
         this.timer.reset();
      }
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
      if (this.serverLag.getValue() && this.serverLagTimer.passedS(1.4)) {
         String text = "Server not responding (" + this.df.format(this.serverLagTimer.getMs() / 1000.0) + "s)";
         drawContext.text(mc.font, text, mc.getWindow().getGuiScaledWidth() / 2 - mc.font.width(text) / 2, 19, this.color, true);
      }

      if (this.lagBack.getValue() && !this.timer.passedS(1.5)) {
         String text = "Lagback (" + this.df.format((1500L - this.timer.getMs()) / 1000.0) + "s)";
         drawContext.text(mc.font, text, mc.getWindow().getGuiScaledWidth() / 2 - mc.font.width(text) / 2, 28, this.color, true);
      }

      if (this.potion.getValue()) {
         StringBuilder stringBuilder = new StringBuilder();
         if (this.turtles > 0) {
            stringBuilder.append("§e").append(this.turtles);
         }

         if (mc.player.hasEffect(MobEffects.RESISTANCE)
            && (!this.resistanceLevelCheck.getValue() || mc.player.getEffect(MobEffects.RESISTANCE).getAmplifier() > 0)) {
            if (!stringBuilder.isEmpty()) {
               stringBuilder.append(" ");
            }

            stringBuilder.append("§9").append(mc.player.getEffect(MobEffects.RESISTANCE).getDuration() / 20 + 1);
         }

         if (mc.player.hasEffect(MobEffects.STRENGTH)) {
            if (!stringBuilder.isEmpty()) {
               stringBuilder.append(" ");
            }

            stringBuilder.append("§4").append(mc.player.getEffect(MobEffects.STRENGTH).getDuration() / 20 + 1);
         }

         if (mc.player.hasEffect(MobEffects.SPEED)) {
            if (!stringBuilder.isEmpty()) {
               stringBuilder.append(" ");
            }

            stringBuilder.append("§b").append(mc.player.getEffect(MobEffects.SPEED).getDuration() / 20 + 1);
         }

         drawContext.text(
            mc.font,
            stringBuilder.toString(),
            mc.getWindow().getGuiScaledWidth() / 2 - mc.font.width(stringBuilder.toString()) / 2,
            mc.getWindow().getGuiScaledHeight() / 2 + 9 - this.yOffset.getValueInt(),
            -1,
            true
         );
      }

      if (this.healthWarn.getValue() && !nullCheck() && mc.player != null) {
         float currentHealth = mc.player.getHealth() + mc.player.getAbsorptionAmount();
         float minHealthValue = (float)this.minHealth.getValue();
         if (currentHealth <= minHealthValue) {
            int x = (int)this.xPos.getValue();
            int y = (int)this.yPos.getValue();
            this.renderHealthWarning(drawContext, x, y, currentHealth);
         }
      }
   }

   private void renderHealthWarning(GuiGraphicsExtractor context, int x, int y, float currentHealth) {
      int size = (int)this.iconSize.getValue();

      try {
         context.blit(RenderPipelines.GUI_TEXTURED, HEALTH_WARNING_TEXTURE, x, y, 0.0F, 0.0F, size, size, 32, 32, 32, 32);
         if (this.blinkEffect.getValue() && System.currentTimeMillis() % 1000L < 500L) {
            context.outline(x, y, size, size, 1090453504);
         }

         if (this.showHealthText.getValue()) {
            String healthText = String.format("%.1f", currentHealth);
            Font textRenderer = mc.font;
            int textWidth = textRenderer.width(healthText);
            int textX = x + size / 2 - textWidth / 2;
            int textY = y + size + 3;
            int textColor = this.getHealthColor(currentHealth, (float)this.minHealth.getValue());
            context.text(textRenderer, healthText, textX, textY, textColor, this.shadowText.getValue());
         }
      } catch (Exception e) {
         context.fill(x, y, x + size, y + size, -2130771968);
         context.outline(x, y, size, size, -65536);
         context.text(mc.font, "!", x + size / 2 - 3, y + size / 2 - 4, -65536, true);
      }
   }

   private int getHealthColor(float currentHealth, float minHealthThreshold) {
      if (minHealthThreshold <= 0.0F) {
         return -65536;
      } else {
         float percentage = currentHealth / minHealthThreshold;
         if (percentage <= 0.5F) {
            return -65536;
         } else if (percentage <= 0.75F) {
            return -23296;
         } else {
            return percentage <= 1.0F ? -256 : -16711936;
         }
      }
   }

   @EventListener
   public void onPlayerDeath(DeathEvent event) {
      Player player = event.getPlayer();
      if (this.popCounter.getValue()) {
         if (FlowerClient.POP.popContainer.containsKey(player.getName().getString())) {
            int l_Count = FlowerClient.POP.popContainer.get(player.getName().getString());
            if (l_Count == 1) {
               if (player.equals(mc.player)) {
                  this.sendMessage("§fYou§r died after popping §f" + l_Count + "§r totem.", player.getId());
               } else {
                  this.sendMessage("§f" + player.getName().getString() + "§r died after popping §f" + l_Count + "§r totem.", player.getId());
               }
            } else if (player.equals(mc.player)) {
               this.sendMessage("§fYou§r died after popping §f" + l_Count + "§r totems.", player.getId());
            } else {
               this.sendMessage("§f" + player.getName().getString() + "§r died after popping §f" + l_Count + "§r totems.", player.getId());
            }
         } else if (player.equals(mc.player)) {
            this.sendMessage("§fYou§r died.", player.getId());
         } else {
            this.sendMessage("§f" + player.getName().getString() + "§r died.", player.getId());
         }
      }

      if (this.deathCoords.getValue() && player == mc.player && !Evelyn.client.mod.modules.impl.client.StreamerMode.isActive()) {
         this.sendMessage("§4You died at " + player.getBlockX() + ", " + player.getBlockY() + ", " + player.getBlockZ());
      }
   }

   @EventListener
   public void onTotem(TotemEvent event) {
      if (this.popCounter.getValue()) {
         Player player = event.getPlayer();
         int l_Count = 1;
         if (FlowerClient.POP.popContainer.containsKey(player.getName().getString())) {
            l_Count = FlowerClient.POP.popContainer.get(player.getName().getString());
         }

         if (l_Count == 1) {
            if (player.equals(mc.player)) {
               this.sendMessage("§fYou§r popped §f" + l_Count + "§r totem.", player.getId());
            } else {
               this.sendMessage("§f" + player.getName().getString() + " §rpopped §f" + l_Count + "§r totems.", player.getId());
            }
         } else if (player.equals(mc.player)) {
            this.sendMessage("§fYou§r popped §f" + l_Count + "§r totem.", player.getId());
         } else {
            this.sendMessage("§f" + player.getName().getString() + " §rhas popped §f" + l_Count + "§r totems.", player.getId());
         }
      }
   }

   public void sendMessage(String message, int id) {
      if (!nullCheck()) {
         if (ClientSetting.INSTANCE.messageStyle.getValue() == ClientSetting.Style.Moon) {
            CommandManager.sendMessageId("§f[§3" + this.getName() + "§f] " + message, id);
            return;
         }

         CommandManager.sendMessageId(message, id);
      }
   }

   @Override
   public void sendMessage(String message) {
      this.sendMessage(message, (int)(Math.random() * 2147483647.0));
   }

   @Override
   public String flowerConfigClassId() {
      return "Tips";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.visualRange == setting) {
         return "visualRange";
      } else if (this.friends == setting) {
         return "friends";
      } else if (this.popCounter == setting) {
         return "popCounter";
      } else if (this.deathCoords == setting) {
         return "deathCoords";
      } else if (this.serverLag == setting) {
         return "serverLag";
      } else if (this.lagBack == setting) {
         return "lagBack";
      } else if (this.potion == setting) {
         return "potion";
      } else if (this.resistanceLevelCheck == setting) {
         return "resistanceLevelCheck";
      } else if (this.yOffset == setting) {
         return "yOffset";
      } else if (this.healthWarn == setting) {
         return "healthWarn";
      } else if (this.minHealth == setting) {
         return "minHealth";
      } else if (this.xPos == setting) {
         return "xPos";
      } else if (this.yPos == setting) {
         return "yPos";
      } else if (this.hwPlaySound == setting) {
         return "hwPlaySound";
      } else if (this.blinkEffect == setting) {
         return "blinkEffect";
      } else if (this.showHealthText == setting) {
         return "showHealthText";
      } else if (this.shadowText == setting) {
         return "shadowText";
      } else {
         return this.iconSize == setting ? "iconSize" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

package Evelyn.client.mod.modules.impl.hud;

import Evelyn.api.core.impl.FontManager;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.player.InventoryView;
import Evelyn.client.chat.ChatClient;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class TextRadar extends Module {
   public static TextRadar INSTANCE;
   private final DecimalFormat format2 = new DecimalFormat("0.0");
   private final BooleanSetting font = this.add(new BooleanSetting("Font", true));
   private final BooleanSetting shadow = this.add(new BooleanSetting("Shadow", true));
   private final SliderSetting sliderSetting = this.add(new SliderSetting("X", 0, 0, 1500));
   private final SliderSetting sliderSetting2 = this.add(new SliderSetting("Y", 100, 0, 1000));
   private final ColorSetting color = this.add(new ColorSetting("Color", new Color(255, 255, 255)));
   private final ColorSetting friend = this.add(new ColorSetting("Friend").injectBoolean(true));
   private final BooleanSetting doubleBlank = this.add(new BooleanSetting("Double", false));
   private final BooleanSetting booleanSetting = this.add(new BooleanSetting("Health", true));
   private final BooleanSetting pops = this.add(new BooleanSetting("Pops", true));
   public final BooleanSetting red = this.add(new BooleanSetting("Red", false));
   private final BooleanSetting distance = this.add(new BooleanSetting("Distance", true));
   private final BooleanSetting effects = this.add(new BooleanSetting("Effects", true));
   private final BooleanSetting armorOnly = this.add(new BooleanSetting("ArmorOnly", false));
   private final BooleanSetting ircCoords = this.add(new BooleanSetting("IRCCoords", false, () -> ChatClient.isAdmin()));

   public TextRadar() {
      super("TextRadar", Module.Category.HUD);
      this.setChinese("文字雷达");
      INSTANCE = this;
      this.ircCoords.injectTask(() -> {
         if (this.ircCoords.getValue() && !ChatClient.isAdmin()) {
            this.ircCoords.setValueWithoutTask(false);
            CommandManager.sendMessage("§c[TextRadar] 只有 Admin 才能开启 IRCCoords");
         }
      });
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
      int currentY = this.sliderSetting2.getValueInt();
      List<AbstractClientPlayer> players = new ArrayList<>(mc.level.players());
      players.sort(Comparator.comparingDouble(playerx -> mc.player.distanceTo(playerx)));

      for (Player player : players) {
         if (player != mc.player && (!this.armorOnly.getValue() || hasArmor(player))) {
            StringBuilder stringBuilder = new StringBuilder();
            String blank = this.doubleBlank.getValue() ? "  " : " ";
            if (this.booleanSetting.getValue()) {
               stringBuilder.append(getHealthColor(player));
               stringBuilder.append(this.format2.format(player.getHealth() + player.getAbsorptionAmount()));
               stringBuilder.append(blank);
            }

            stringBuilder.append(ChatFormatting.RESET);
            stringBuilder.append(player.getName().getString());
            if (this.distance.getValue()) {
               stringBuilder.append(blank);
               stringBuilder.append(ChatFormatting.WHITE);
               stringBuilder.append(this.format2.format(mc.player.distanceTo(player)));
               stringBuilder.append("m");
            }

            if (this.effects.getValue()) {
               if (player.hasEffect(MobEffects.SLOWNESS)) {
                  stringBuilder.append(blank);
                  stringBuilder.append(ChatFormatting.GRAY);
                  stringBuilder.append("Lv.");
                  stringBuilder.append(player.getEffect(MobEffects.SLOWNESS).getAmplifier() + 1);
                  stringBuilder.append(blank);
                  stringBuilder.append(player.getEffect(MobEffects.SLOWNESS).getDuration() / 20 + 1);
                  stringBuilder.append("s");
               }

               if (player.hasEffect(MobEffects.SPEED)) {
                  stringBuilder.append(blank);
                  stringBuilder.append(ChatFormatting.AQUA);
                  stringBuilder.append("Lv.");
                  stringBuilder.append(player.getEffect(MobEffects.SPEED).getAmplifier() + 1);
                  stringBuilder.append(blank);
                  stringBuilder.append(player.getEffect(MobEffects.SPEED).getDuration() / 20 + 1);
                  stringBuilder.append("s");
               }

               if (player.hasEffect(MobEffects.STRENGTH)) {
                  stringBuilder.append(blank);
                  stringBuilder.append(ChatFormatting.DARK_RED);
                  stringBuilder.append("Lv.");
                  stringBuilder.append(player.getEffect(MobEffects.STRENGTH).getAmplifier() + 1);
                  stringBuilder.append(blank);
                  stringBuilder.append(player.getEffect(MobEffects.STRENGTH).getDuration() / 20 + 1);
                  stringBuilder.append("s");
               }

               if (player.hasEffect(MobEffects.RESISTANCE)) {
                  stringBuilder.append(blank);
                  stringBuilder.append(ChatFormatting.BLUE);
                  stringBuilder.append("Lv.");
                  stringBuilder.append(player.getEffect(MobEffects.RESISTANCE).getAmplifier() + 1);
                  stringBuilder.append(blank);
                  stringBuilder.append(player.getEffect(MobEffects.RESISTANCE).getDuration() / 20 + 1);
                  stringBuilder.append("s");
               }
            }

            if (this.pops.getValue()) {
               int totemPopped = FlowerClient.POP.getPop(player);
               if (totemPopped > 0) {
                  stringBuilder.append(blank);
                  stringBuilder.append(getPopColor(totemPopped));
                  stringBuilder.append("-");
                  stringBuilder.append(totemPopped);
               }
            }

            boolean isFriend = FlowerClient.FRIEND.isFriend(player);
            if (!isFriend || this.friend.booleanValue) {
               int color = isFriend ? this.friend.getValue().getRGB() : this.color.getValue().getRGB();
               if (this.font.getValue()) {
                  FontManager.ui.drawString(drawContext.pose(), stringBuilder.toString(), this.sliderSetting.getValueInt(), currentY, color, this.shadow.getValue());
               } else {
                  drawContext.text(mc.font, stringBuilder.toString(), this.sliderSetting.getValueInt(), currentY, color, this.shadow.getValue());
               }

               currentY += this.font.getValue() ? (int)FontManager.ui.getFontHeight() : 9;
            }
         }
      }

      if (this.ircCoords.getValue() && ChatClient.isAdmin()) {
         currentY += this.font.getValue() ? (int)FontManager.ui.getFontHeight() : 9;
         String header = "§d--- IRC Users §7[§b" + this.getDimensionName() + "§7]§d ---";
         if (this.font.getValue()) {
            FontManager.ui.drawString(drawContext.pose(), header, this.sliderSetting.getValueInt(), currentY, -43521, this.shadow.getValue());
         } else {
            drawContext.text(mc.font, header, this.sliderSetting.getValueInt(), currentY, -43521, this.shadow.getValue());
         }

         currentY += this.font.getValue() ? (int)FontManager.ui.getFontHeight() : 9;
         Map<String, ChatClient.IrcUserInfo> allIrc = ChatClient.getIrcUserInfo();
         Set<String> rendered = new HashSet<>();

         for (Player player : players) {
            if (player != mc.player) {
               String mcName = player.getGameProfile().name();
               if (allIrc.containsKey(mcName)) {
                  rendered.add(mcName);
                  ChatClient.IrcUserInfo info = allIrc.get(mcName);
                  String label = info.ircName().isEmpty() ? mcName : info.ircName();
                  String clientLabel = info.client().isEmpty() ? "" : "§d[" + info.client() + "] ";
                  String hiddenTag = info.isHidden() ? "§8[隐]§r" : "";
                  String ircColor = ChatClient.isIrcAdmin(mcName) ? "§c" : "§a";
                  String line = hiddenTag
                     + clientLabel
                     + ircColor
                     + label
                     + " §7XYZ §f"
                     + (int)player.getX()
                     + " "
                     + (int)player.getY()
                     + " "
                     + (int)player.getZ()
                     + " §7[§b"
                     + this.getDimensionName()
                     + "§7] §7(§f"
                     + this.format2.format(mc.player.distanceTo(player))
                     + "m§7)";
                  if (this.font.getValue()) {
                     FontManager.ui.drawString(drawContext.pose(), line, this.sliderSetting.getValueInt(), currentY, -43521, this.shadow.getValue());
                  } else {
                     drawContext.text(mc.font, line, this.sliderSetting.getValueInt(), currentY, -43521, this.shadow.getValue());
                  }

                  currentY += this.font.getValue() ? (int)FontManager.ui.getFontHeight() : 9;
               }
            }
         }

         for (Entry<String, ChatClient.IrcUserInfo> entry : allIrc.entrySet()) {
            if (!rendered.contains(entry.getKey())) {
               ChatClient.IrcUserInfo info = entry.getValue();
               String label = info.ircName().isEmpty() ? entry.getKey() : info.ircName();
               String clientLabel = info.client().isEmpty() ? "" : "§d[" + info.client() + "] ";
               String hiddenTag = info.isHidden() ? "§8[隐]§r" : "";
               String dimTag = info.dim().isEmpty() ? "" : " §7[§b" + localizeDimensionName(info.dim()) + "§7]";
               String ircColor = ChatClient.isIrcAdmin(entry.getKey()) ? "§c" : "§d";
               String line = hiddenTag + clientLabel + ircColor + label + " §7XYZ §f" + info.x() + " " + info.y() + " " + info.z() + dimTag + " §7(§c远程§7)";
               if (this.font.getValue()) {
                  FontManager.ui.drawString(drawContext.pose(), line, this.sliderSetting.getValueInt(), currentY, -43521, this.shadow.getValue());
               } else {
                  drawContext.text(mc.font, line, this.sliderSetting.getValueInt(), currentY, -43521, this.shadow.getValue());
               }

               currentY += this.font.getValue() ? (int)FontManager.ui.getFontHeight() : 9;
            }
         }
      }
   }

   private String getDimensionName() {
      return mc.level == null ? "未知" : localizeDimensionName(mc.level.dimension().identifier().getPath());
   }

   private static String localizeDimensionName(String path) {
      if (path != null && !path.isEmpty()) {
         return switch (path) {
            case "overworld" -> "主世界";
            case "the_nether" -> "下界";
            case "the_end" -> "末地";
            default -> path;
         };
      } else {
         return "未知";
      }
   }

   private static boolean hasArmor(Player p) {
      for (ItemStack stack : InventoryView.armor(p.getInventory())) {
         if (!stack.isEmpty()) {
            return true;
         }
      }

      return false;
   }

   public static ChatFormatting getHealthColor(Player player) {
      double health = player.getHealth() + player.getAbsorptionAmount();
      if (health > 18.0) {
         return ChatFormatting.GREEN;
      } else if (health > 16.0) {
         return ChatFormatting.DARK_GREEN;
      } else if (health > 12.0) {
         return ChatFormatting.YELLOW;
      } else if (health > 8.0) {
         return ChatFormatting.GOLD;
      } else {
         return health > 4.0 ? ChatFormatting.RED : ChatFormatting.DARK_RED;
      }
   }

   public static ChatFormatting getPopColor(int totems) {
      if (INSTANCE.red.getValue()) {
         return ChatFormatting.RED;
      } else if (totems > 10) {
         return ChatFormatting.DARK_RED;
      } else if (totems > 8) {
         return ChatFormatting.RED;
      } else if (totems > 6) {
         return ChatFormatting.GOLD;
      } else if (totems > 4) {
         return ChatFormatting.YELLOW;
      } else {
         return totems > 2 ? ChatFormatting.DARK_GREEN : ChatFormatting.GREEN;
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "TextRadar";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.font == setting) {
         return "font";
      } else if (this.shadow == setting) {
         return "shadow";
      } else if (this.sliderSetting == setting) {
         return "x";
      } else if (this.sliderSetting2 == setting) {
         return "y";
      } else if (this.color == setting) {
         return "color";
      } else if (this.friend == setting) {
         return "friend";
      } else if (this.doubleBlank == setting) {
         return "doubleBlank";
      } else if (this.booleanSetting == setting) {
         return "health";
      } else if (this.pops == setting) {
         return "pops";
      } else if (this.red == setting) {
         return "red";
      } else if (this.distance == setting) {
         return "distance";
      } else if (this.effects == setting) {
         return "effects";
      } else if (this.armorOnly == setting) {
         return "armorOnly";
      } else {
         return this.ircCoords == setting ? "ircCoords" : super.flowerConfigSettingFieldId(setting);
      }
   }
}

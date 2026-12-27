package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.math.MathUtil;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.api.utils.render.TextUtil;
import Evelyn.client.api.utils.world.BlockPosX;
import Evelyn.client.chat.ChatClient;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.spec.SecretKeySpec;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class Punctuation extends Module {
   public static Punctuation INSTANCE;
   private static final int SALT_LENGTH = 8;
   private static final byte PAYLOAD_VERSION = 1;
   private final BooleanSetting sound = this.add(new BooleanSetting("Sound", true));
   private final SliderSetting clearTime = this.add(
      new SliderSetting(
            "ClearTime",
            10.0,
            0.0,
            100.0,
            0.1
         )
         .setSuffix("s")
   );
   private final ColorSetting color = this.add(new ColorSetting("Color", new Color(255, 255, 255, 100)));
   private final BindSetting enemySpot = this.add(new BindSetting("EnemySpot", -1));
   private final StringSetting key = this.add(new StringSetting("EncryptKey", "IDKWTFTHIS"));
   private final EnumSetting<Punctuation.SendMode> sendMode = this.add(new EnumSetting<>("SendMode", Punctuation.SendMode.Public));
   private final StringSetting singleName = this.add(new StringSetting("SingleName", "TargetPlayer", () -> this.sendMode.getValue() == Punctuation.SendMode.Single));
   private final SliderSetting friendDelay = this.add(
      new SliderSetting(
            "FriendDelay",
            1.0,
            0.1,
            10.0,
            0.1,
            () -> this.sendMode.getValue() == Punctuation.SendMode.Friend
         )
         .setSuffix("s")
   );
   private final BooleanSetting sendIRC = this.add(new BooleanSetting("SendIRC", false));
   public final ConcurrentHashMap<String, Punctuation.Spot> waypoint = new ConcurrentHashMap<>();
   private final Queue<String> queue = new ConcurrentLinkedQueue<>();
   private String text2 = "";
   private final Timer timer2 = new Timer();
   private boolean enemySpotKeyHeld = false;

   public Punctuation() {
      super("Punctuation", Module.Category.Misc);
      this.setChinese("标点");
      INSTANCE = this;
   }

   public static SecretKeySpec getKey(String myKey) {
      try {
         byte[] key = myKey.getBytes(StandardCharsets.UTF_8);
         MessageDigest sha = MessageDigest.getInstance("SHA-256");
         key = sha.digest(key);
         key = Arrays.copyOf(key, 16);
         return new SecretKeySpec(key, "AES");
      } catch (Exception error) {
         return null;
      }
   }

   @Override
   public void onDisable() {
      this.waypoint.clear();
      this.queue.clear();
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      this.waypoint.values().removeIf(t -> t.timer.passedS(this.clearTime.getValue()));
      if (this.enemySpot.isPressed() && mc.screen == null) {
         if (!this.enemySpotKeyHeld) {
            Entity cam = mc.getCameraEntity();
            if (cam != null && cam.pick(256.0, 0.0F, false) instanceof BlockHitResult blockHitResult
               )
             {
               BlockPos pos = blockHitResult.getBlockPos();
               String payload = this.Encrypt("EnemyHere{" + pos.getX() + "," + pos.getY() + "," + pos.getZ() + "," + this.color.getValue().getRGB() + "}");
               if (payload == null) {
                  CommandManager.sendMessage("§cPunctuation: 加密失败，请检查设置");
               } else {
                  String self = mc.player.getName().getString();
                  this.waypoint.put(self, new Punctuation.Spot(self, pos, this.color.getValue(), new Timer()));
                  if (this.sound.getValue()) {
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

                  CommandManager.sendMessage(self + " marked at §r(" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ")");
                  switch ((Punctuation.SendMode)this.sendMode.getValue()) {
                     case Public:
                        mc.player.connection.sendChat(payload);
                        break;
                     case Single:
                        String target = this.singleName.getValue();
                        if (target != null && !target.isEmpty()) {
                           mc.player.connection.sendCommand("tell " + target.trim() + " " + payload);
                        }
                        break;
                     case Friend:
                        if (mc.getConnection() != null) {
                           this.queue.clear();
                           this.text2 = payload;

                           for (PlayerInfo entry : mc.getConnection().getOnlinePlayers()) {
                              String playerName = entry.getProfile().name();
                              if (!playerName.equals(self) && this.isFriend(playerName)) {
                                 this.queue.add(playerName);
                              }
                           }

                           this.timer2.reset();
                        }
                  }

                  if (this.sendIRC.getValue()) {
                     ChatClient.send(payload);
                  }
               }
            }
         }

         this.enemySpotKeyHeld = true;
      } else {
         this.enemySpotKeyHeld = false;
      }

      if (!this.queue.isEmpty() && this.sendMode.getValue() == Punctuation.SendMode.Friend && this.timer2.passedS(this.friendDelay.getValue())) {
         String targetFriend = this.queue.poll();
         if (targetFriend != null) {
            mc.player.connection.sendCommand("tell " + targetFriend + " " + this.text2);
            CommandManager.sendMessage("Mark sent to friend: " + targetFriend);
         }

         this.timer2.reset();
      }
   }

   private boolean isFriend(String name) {
      try {
         return FlowerClient.FRIEND.isFriend(name);
      } catch (Exception error) {
         return false;
      }
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor context, float tickDelta) {
      for (Punctuation.Spot spot : this.waypoint.values()) {
         Vec3 vector = TextUtil.worldSpaceToScreenSpace(
            spot.pos().getCenter().add(0.0, 1.0, 0.0)
         );
         String text = "§a" + spot.name() + " §f(" + spot.pos().getX() + ", " + spot.pos().getY() + ", " + spot.pos().getZ() + ")";
         if (vector.z > 0.0 && vector.z < 1.0) {
            double posX = vector.x;
            double posY = vector.y;
            double endPosX = Math.max(vector.x, vector.z);
            float diff = (float)(endPosX - posX) / 2.0F;
            float textWidth = mc.font.width(text);
            float tagX = (float)((posX + diff - textWidth / 4.0F) * 1.0);
            context.pose().pushMatrix();
            context.pose().scale(0.5F, 0.5F);
            context.text(
               mc.font,
               text,
               (int)tagX * 2,
               (int)(posY - 11.0 + 10.799999999999999) * 2,
               -1,
               true
            );
            context.pose().popMatrix();
         }
      }
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      for (Punctuation.Spot spot : this.waypoint.values()) {
         Render3DUtil.drawFill(
            matrixStack,
            new AABB(
               spot.pos().getX() + 0.25,
               -60.0,
               spot.pos().getZ() + 0.25,
               spot.pos().getX() + 0.75,
               320.0,
               spot.pos().getZ() + 0.75
            ),
            spot.color()
         );
      }
   }

   @EventListener
   private void PacketReceive(PacketEvent.Receive event) {
      if (!nullCheck()) {
         if (event.getPacket() instanceof ClientboundSystemChatPacket packet && packet.content() != null) {
            mc.execute(() -> this.receive(packet.content().getString()));
         }

         if (event.getPacket() instanceof ClientboundPlayerChatPacket packet) {
            if (packet.unsignedContent() != null) {
               mc.execute(() -> this.receive(packet.unsignedContent().getString()));
            } else {
               mc.execute(() -> this.receive(packet.body().content()));
            }
         }
      }
   }

   public boolean receive(String s) {
      try {
         if (s == null) {
            return false;
         }

         String cleanStr = s.replaceAll("§[a-zA-Z0-9]", "");
         String[] words = cleanStr.split(" ");
         String decrypt = null;

         for (String word : words) {
            word = word.replaceAll("$^", "");
            if (word.length() >= 10) {
               String tempDecrypt = this.Decrypt(word);
               if (tempDecrypt != null && tempDecrypt.contains("EnemyHere")) {
                  decrypt = tempDecrypt;
                  break;
               }
            }
         }

         if (decrypt == null) {
            return false;
         }

         Pattern pattern = Pattern.compile("\\{(.*?)}");
         Matcher matcher = pattern.matcher(decrypt);
         if (matcher.find()) {
            String pos = matcher.group(1);
            String[] posSplit = pos.split(",");
            if (posSplit.length == 3 || posSplit.length == 4) {
               if (this.sound.getValue()) {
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

               double x = Double.parseDouble(posSplit[0]);
               double y = Double.parseDouble(posSplit[1]);
               double z = Double.parseDouble(posSplit[2]);
               Color c = posSplit.length == 4 ? new Color((int)Double.parseDouble(posSplit[3]), true) : this.color.getValue();
               pattern = Pattern.compile("<(.*?)>");
               matcher = pattern.matcher(s);
               String sender = matcher.find() ? matcher.group(1) : cleanStr.split(" ")[0].replaceAll("[^a-zA-Z0-9_]", "");
               String keyName = sender.isEmpty() ? MathUtil.random(0.0F, 1e+09F) + "" : sender;
               this.waypoint.put(keyName, new Punctuation.Spot(sender, new BlockPosX(x, y, z), c, new Timer()));
               CommandManager.sendMessage(sender + " marked at §r(" + posSplit[0] + ", " + posSplit[1] + ", " + posSplit[2] + ")");
               return true;
            }
         }
      } catch (Exception error) {
         error.printStackTrace();
      }

      return false;
   }

   private static byte[] xorWithKeystream(byte[] data, String userKey, String salt) {
      try {
         MessageDigest md = MessageDigest.getInstance("SHA-256");
         md.update(userKey.getBytes(StandardCharsets.UTF_8));
         md.update(salt.getBytes(StandardCharsets.UTF_8));
         byte[] block = md.digest();
         byte[] out = new byte[data.length];

         for (int i = 0; i < data.length; i++) {
            if (i > 0 && i % 32 == 0) {
               md.reset();
               md.update(block);
               md.update((byte)(i / 32));
               block = md.digest();
            }

            out[i] = (byte)(data[i] ^ block[i % 32]);
         }

         return out;
      } catch (Exception error) {
         return (byte[])data.clone();
      }
   }

   public String Encrypt(String strToEncrypt) {
      return CryptUtil.encrypt(strToEncrypt, this.key.getValue());
   }

   public String Decrypt(String strToDecrypt) {
      return CryptUtil.decrypt(strToDecrypt, this.key.getValue());
   }

   private static void writeIntBigEndian(byte[] b, int off, int v) {
      b[off] = (byte)(v >> 24);
      b[off + 1] = (byte)(v >> 16);
      b[off + 2] = (byte)(v >> 8);
      b[off + 3] = (byte)v;
   }

   private static void writeShortBigEndian(byte[] b, int off, short v) {
      b[off] = (byte)(v >> 8);
      b[off + 1] = (byte)v;
   }

   private static int readIntBigEndian(byte[] b, int off) {
      return (b[off] & 0xFF) << 24 | (b[off + 1] & 0xFF) << 16 | (b[off + 2] & 0xFF) << 8 | b[off + 3] & 0xFF;
   }

   private static short readShortBigEndian(byte[] b, int off) {
      return (short)((b[off] & 255) << 8 | b[off + 1] & 0xFF);
   }

   private static String toHexString(byte[] b) {
      StringBuilder sb = new StringBuilder(b.length * 2);

      for (byte v : b) {
         sb.append(String.format("%02x", v));
      }

      return sb.toString();
   }

   @Override
   public String flowerConfigClassId() {
      return "Punctuation";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.sound == setting) {
         return "sound";
      } else if (this.clearTime == setting) {
         return "clearTime";
      } else if (this.color == setting) {
         return "color";
      } else if (this.enemySpot == setting) {
         return "enemySpot";
      } else if (this.key == setting) {
         return "key";
      } else if (this.sendMode == setting) {
         return "sendMode";
      } else if (this.singleName == setting) {
         return "singleName";
      } else if (this.friendDelay == setting) {
         return "friendDelay";
      } else {
         return this.sendIRC == setting ? "sendIRC" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum SendMode {
      Public,
      Single,
      Friend;
   }

   public record Spot(String name, BlockPos pos, Color color, Timer timer) {
   }
}

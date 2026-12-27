package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.MoveEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.InventoryView;
import Evelyn.client.core.Manager;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.io.IOUtils;

public class PearlRun extends Module {
   public static PearlRun INSTANCE;
   public final EnumSetting<PearlRun.Mode> mode = this.add(new EnumSetting<>("Mode", PearlRun.Mode.Send));
   public final EnumSetting<PearlRun.ChatMode> chatMode = this.add(
      new EnumSetting<>("ChatMode", PearlRun.ChatMode.Public, () -> this.mode.is(PearlRun.Mode.Send))
   );
   private final StringSetting targetPlayer = this.add(
      new StringSetting("TargetPlayer", "AltAccountName", () -> this.mode.is(PearlRun.Mode.Send) && this.chatMode.is(PearlRun.ChatMode.Private))
   );
   private final StringSetting stringSetting = this.add(new StringSetting("SendMessage", "Need Pearl Run!", () -> this.mode.is(PearlRun.Mode.Send)));
   private final SliderSetting messageDelay = this.add(
      new SliderSetting(
         "MessageDelay",
         5.0,
         1.0,
         60.0,
         0.5,
         () -> this.mode.is(PearlRun.Mode.Send)
      )
   );
   private final BooleanSetting auto = this.add(new BooleanSetting("Auto", true, () -> this.mode.is(PearlRun.Mode.Send)).setParent());
   private final BooleanSetting armorDetection = this.add(new BooleanSetting("ArmorDetection", true, () -> this.mode.is(PearlRun.Mode.Send) && this.auto.isOpen()));
   private final SliderSetting totemLimit = this.add(
      new SliderSetting(
         "Totem",
         2.0,
         0.0,
         10.0,
         1.0,
         () -> this.mode.is(PearlRun.Mode.Send) && this.auto.isOpen()
      )
   );
   private final SliderSetting hpLimit = this.add(
      new SliderSetting(
         "HP",
         10.0,
         1.0,
         36.0,
         1.0,
         () -> this.mode.is(PearlRun.Mode.Send) && this.auto.isOpen()
      )
   );
   private final SliderSetting enemyRange = this.add(
      new SliderSetting(
            "EnemyRange",
            50.0,
            0.0,
            300.0,
            1.0,
            () -> this.mode.is(PearlRun.Mode.Send) && this.auto.isOpen()
         )
         .setSuffix("m")
   );
   private final BooleanSetting messageMode = this.add(new BooleanSetting("Message Mode", true, () -> this.mode.is(PearlRun.Mode.Receive)));
   private final BooleanSetting smart = this.add(new BooleanSetting("Smart", true, () -> this.mode.is(PearlRun.Mode.Receive)).setParent());
   private final BooleanSetting autoReset = this.add(new BooleanSetting("AutoReset", true, () -> this.mode.is(PearlRun.Mode.Receive) && this.smart.isOpen()));
   private final SliderSetting resetDelay = this.add(
      new SliderSetting(
         "ResetDelay",
         5.0,
         1.0,
         60.0,
         0.5,
         () -> this.mode.is(PearlRun.Mode.Receive) && this.smart.isOpen() && this.autoReset.getValue()
      )
   );
   private final BooleanSetting autoWalk = this.add(new BooleanSetting("AutoWalk", true, () -> this.mode.is(PearlRun.Mode.Receive) && this.smart.isOpen()));
   private final SliderSetting walkRadius = this.add(
      new SliderSetting(
         "WalkRadius",
         30.0,
         5.0,
         100.0,
         1.0,
         () -> this.mode.is(PearlRun.Mode.Receive) && this.smart.isOpen() && this.autoWalk.getValue()
      )
   );
   private final SliderSetting playerContent = this.add(
      new SliderSetting(
         "PlayerContent",
         1.0,
         1.0,
         6.0,
         1.0,
         () -> this.mode.is(PearlRun.Mode.Receive)
      )
   );
   private final StringSetting[] array = new StringSetting[6];
   private final StringSetting[] array2 = new StringSetting[6];
   private long lastMessageTime = 0L;
   private long lastSignTriggerTime = 0L;
   private final Map<String, Long> map = new ConcurrentHashMap<>();
   private final List<PearlRun.ResetTask> list2 = new ArrayList<>();
   private BlockPos pos2 = null;
   private boolean autoWalking = false;
   private long autoWalkStartTime = 0L;
   private final Random random = new Random();
   private static final String ALPHANUMERIC_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
   public final List<String> whitelist = new ArrayList<>();
   public static File whitelistFile;
   private static final Pattern WHISPER_PATTERN = Pattern.compile("来自\\s+([^:]+):\\s*(.*)$");

   public PearlRun() {
      super("PearlRun", "Auto Pearl Request / Trigger", Module.Category.Misc);
      this.setChinese("珍珠交互");
      INSTANCE = this;

      for (int i = 0; i < 6; i++) {
         int index = i + 1;
         this.array[i] = this.add(
            new StringSetting("ReceiveMessage" + index, "Need Pearl Run!", () -> this.mode.is(PearlRun.Mode.Receive) && this.playerContent.getValueInt() >= index)
         );
         this.array2[i] = this.add(new StringSetting("SignContent" + index, "Pearl", () -> this.mode.is(PearlRun.Mode.Receive) && this.playerContent.getValueInt() >= index));
      }

      whitelistFile = Manager.getFile("PearlWhiteList.txt");
      this.loadWhitelist();
   }

   @Override
   public void onEnable() {
      this.map.clear();
      this.list2.clear();
      this.stopAutoWalk();
      this.lastMessageTime = System.currentTimeMillis();
   }

   @Override
   public void onDisable() {
      this.list2.clear();
      this.stopAutoWalk();
   }

   private void loadWhitelist() {
      this.whitelist.clear();

      try {
         if (!whitelistFile.exists()) {
            whitelistFile.createNewFile();
            this.createDefaultWhitelist();
         }

         for (String line : IOUtils.readLines(new FileInputStream(whitelistFile), StandardCharsets.UTF_8)) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
               this.whitelist.add(trimmed);
            }
         }

         if (this.whitelist.isEmpty()) {
            this.createDefaultWhitelist();
         }
      } catch (Exception e) {
         e.printStackTrace();
         this.createDefaultWhitelist();
      }
   }

   private void createDefaultWhitelist() {
      this.whitelist.clear();
      this.whitelist.add("kiss_O_o");
      this.whitelist.add("Neko_4live");
      this.whitelist.add("HoPRCandCHI");
      this.whitelist.add("咱喵");
      this.saveWhitelist();
   }

   public void saveWhitelist() {
      try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(new FileOutputStream(whitelistFile), StandardCharsets.UTF_8))) {
         writer.println("# PearlRun Whitelist");
         writer.println("# Player in this list who are allowed to trigger pearl....");

         for (String name : this.whitelist) {
            writer.println(name);
         }
      } catch (Exception e) {
         e.printStackTrace();
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!nullCheck()) {
         if (this.mode.is(PearlRun.Mode.Send)) {
            this.tickSendMode();
         } else if (this.mode.is(PearlRun.Mode.Receive)) {
            this.tickAutoWalk();
            this.processLeverResets();
         }
      }
   }

   private void tickSendMode() {
      if (this.auto.getValue()) {
         long delayMs = (long)(this.messageDelay.getValueFloat() * 1000.0F);
         if (System.currentTimeMillis() - this.lastMessageTime >= delayMs) {
            int totems = InventoryUtil.getItemCount(Items.TOTEM_OF_UNDYING);
            int totemThreshold = this.totemLimit.getValueInt();
            boolean shouldSend = false;
            if (totems < totemThreshold) {
               shouldSend = true;
            } else if (totems == totemThreshold) {
               float hp = mc.player.getHealth() + mc.player.getAbsorptionAmount();
               if (hp <= this.hpLimit.getValueFloat()) {
                  shouldSend = true;
               }
            }

            if (shouldSend) {
               if (!this.armorDetection.getValue() || this.hasArmorEquipped()) {
                  if (!(this.enemyRange.getValue() > 0.0) || this.hasEnemyInRange()) {
                     this.lastMessageTime = System.currentTimeMillis();
                     String suffix = this.generateRandomToken(5);
                     String msgContent = this.stringSetting.getValue() + " [" + suffix + "]";

                     try {
                        if (this.chatMode.is(PearlRun.ChatMode.Private)) {
                           String target = this.targetPlayer.getValue();
                           if (target != null && !target.trim().isEmpty()) {
                              mc.getConnection().sendCommand("tell " + target.trim() + " " + msgContent);
                           }
                        } else {
                           mc.getConnection().sendChat(msgContent);
                        }
                     } catch (Exception error) {
                     }
                  }
               }
            }
         }
      }
   }

   private boolean hasEnemyInRange() {
      if (mc.level != null && mc.player != null) {
         double range = this.enemyRange.getValue();

         for (Player player : mc.level.players()) {
            if (player != mc.player
               && mc.player.distanceTo(player) <= range
               && player.isAlive()
               && player.getDisplayName() != null
               && !FlowerClient.FRIEND.isFriend(player)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private void tickAutoWalk() {
      if (this.autoWalking && this.pos2 != null && mc.player != null) {
         if (System.currentTimeMillis() - this.autoWalkStartTime > 15000L) {
            this.stopAutoWalk();
            CommandManager.sendMessage("[PearlRun] AutoWalk timed out.");
         } else {
            Vec3 targetVec = Vec3.atCenterOf(this.pos2);
            double dist = mc.player.getEyePosition().distanceTo(targetVec);
            if (dist <= 4.5) {
               this.stopAutoWalk();
               this.pullLever(this.pos2);
               this.pos2 = null;
            } else if (mc.player.horizontalCollision && mc.player.onGround()) {
               mc.player.jumpFromGround();
            }
         }
      }
   }

   @EventListener
   public void onMove(MoveEvent event) {
      if (this.mode.is(PearlRun.Mode.Receive) && this.autoWalking && this.pos2 != null && mc.player != null) {
         Vec3 playerPos = mc.player.position();
         Vec3 targetVec = Vec3.atCenterOf(this.pos2);
         double dist = playerPos.distanceTo(targetVec);
         Vec3 diff = targetVec.subtract(playerPos);
         Vec3 dir = new Vec3(diff.x, 0.0, diff.z).normalize();
         BlockPos frontPos = BlockPos.containing(
            mc.player.getX() + dir.x * 0.8,
            mc.player.getY(),
            mc.player.getZ() + dir.z * 0.8
         );
         BlockPos frontDownPos = frontPos.below();
         if (this.isFluidAt(frontPos) || this.isFluidAt(frontDownPos)) {
            this.stopAutoWalk();
            CommandManager.sendMessage("§c[PearlRun] Danger! Fluid detected ahead, stopping AutoWalk.");
            return;
         }

         float rotation = getRotationTo(playerPos, targetVec).x;
         float yawRad = rotation / 180.0F * 3.1415927F;
         double cappedSpeed = Math.min(0.2873, dist);
         double x = -((float)Math.sin(yawRad)) * cappedSpeed;
         double z = (float)Math.cos(yawRad) * cappedSpeed;
         event.setX(x);
         event.setZ(z);
      }
   }

   private boolean isFluidAt(BlockPos pos) {
      if (mc.level == null) {
         return false;
      }

      BlockState state = mc.level.getBlockState(pos);
      return !state.getFluidState().isEmpty();
   }

   private void stopAutoWalk() {
      if (this.autoWalking) {
         if (mc.player != null) {
            mc.player.setDeltaMovement(0.0, mc.player.getDeltaMovement().y, 0.0);
         }

         this.autoWalking = false;
      }
   }

   private void processLeverResets() {
      if (this.smart.getValue() && this.autoReset.getValue() && !this.list2.isEmpty()) {
         long currentTime = System.currentTimeMillis();
         this.list2.removeIf(task -> {
            if (currentTime >= task.executeTime) {
               BlockState state = mc.level.getBlockState(task.pos);
               if (state.getBlock() instanceof LeverBlock && (Boolean)state.getValue(BlockStateProperties.POWERED)) {
                  Direction leverFacing = this.getLeverFacing(state, task.pos);
                  Vec3 hitVec = Vec3.atCenterOf(task.pos);
                  FlowerClient.ROTATION.lookAt(hitVec);
                  BlockHitResult hit = new BlockHitResult(hitVec, leverFacing, task.pos, false);
                  mc.getConnection().send(new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, hit, 0));
                  FlowerClient.ROTATION.snapBack();
                  mc.player.swing(InteractionHand.MAIN_HAND);
               }

               return true;
            } else {
               return false;
            }
         });
      }
   }

   private boolean hasArmorEquipped() {
      if (mc.player == null) {
         return false;
      }

      for (ItemStack armorItem : InventoryView.armor(mc.player)) {
         if (armorItem != null && !armorItem.isEmpty()) {
            return true;
         }
      }

      return false;
   }

   @EventListener
   private void onPacketReceive(PacketEvent.Receive event) {
      if (!nullCheck()) {
         if (this.mode.is(PearlRun.Mode.Receive)) {
            if (event.getPacket() instanceof ClientboundSystemChatPacket packet && packet.content() != null) {
               mc.execute(() -> this.handleChatMessage(packet.content().getString()));
            }

            if (event.getPacket() instanceof ClientboundPlayerChatPacket packet) {
               if (packet.unsignedContent() != null) {
                  mc.execute(() -> this.handleChatMessage(packet.unsignedContent().getString()));
               } else {
                  mc.execute(() -> this.handleChatMessage(packet.body().content()));
               }
            }
         }
      }
   }

   private void handleChatMessage(String s) {
      if (s != null) {
         String clean = s.replaceAll("(?i)§[0-9A-FK-OR]", "");
         long currentTime = System.currentTimeMillis();
         if (this.messageMode.getValue()) {
            Matcher matcher = WHISPER_PATTERN.matcher(clean);
            if (matcher.find()) {
               String senderName = matcher.group(1).trim();
               String secretKey = matcher.group(2).trim();
               if (this.whitelist.contains(senderName)) {
                  String matchedSignContent = null;
                  int activeCount = this.playerContent.getValueInt();

                  for (int i = 0; i < activeCount; i++) {
                     String targetKey = this.array[i].getValue();
                     if (!targetKey.trim().isEmpty() && secretKey.contains(targetKey)) {
                        matchedSignContent = this.array2[i].getValue();
                        break;
                     }
                  }

                  if (matchedSignContent != null) {
                     String dedupeKey = "WHISPER::" + senderName + "::" + secretKey;
                     if (currentTime - this.map.getOrDefault(dedupeKey, 0L) < 1000L) {
                        return;
                     }

                     this.map.put(dedupeKey, currentTime);
                     this.triggerMatchingSign(matchedSignContent);
                     return;
                  }
               }
            }
         }

         String matchedReceiveMsg = null;
         String matchedSignContent = null;
         int activeCount = this.playerContent.getValueInt();

         for (int i = 0; i < activeCount; i++) {
            String targetMsg = this.array[i].getValue();
            if (!targetMsg.trim().isEmpty() && clean.contains(targetMsg)) {
               matchedReceiveMsg = targetMsg;
               matchedSignContent = this.array2[i].getValue();
               break;
            }
         }

         if (matchedReceiveMsg != null) {
            boolean whitelisted = false;
            String whitelistedName = "";

            for (String name : this.whitelist) {
               if (clean.contains(name)) {
                  whitelisted = true;
                  whitelistedName = name;
                  break;
               }
            }

            if (whitelisted) {
               String suffix = this.extractBracketedText(clean);
               String dedupeKey = suffix != null ? suffix : whitelistedName + "::" + matchedReceiveMsg;
               if (currentTime - this.map.getOrDefault(dedupeKey, 0L) >= 1000L) {
                  this.map.put(dedupeKey, currentTime);
                  this.triggerMatchingSign(matchedSignContent);
               }
            }
         }
      }
   }

   private void triggerMatchingSign(String targetSignContent) {
      if (System.currentTimeMillis() - this.lastSignTriggerTime >= 1000L) {
         Vec3 playerVec = mc.player.position();
         int radius = this.smart.getValue() && this.autoWalk.getValue() ? this.walkRadius.getValueInt() : 5;
         List<BlockPos> matchedSigns = new ArrayList<>();

         for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
               for (int z = -radius; z <= radius; z++) {
                  BlockPos pos = mc.player.blockPosition().offset(x, y, z);
                  if (mc.level.getBlockEntity(pos) instanceof SignBlockEntity sign && this.signContainsText(sign, targetSignContent)) {
                     matchedSigns.add(pos);
                  }
               }
            }
         }

         if (!matchedSigns.isEmpty()) {
            matchedSigns.sort(
               Comparator.comparingDouble(
                  posx -> playerVec.distanceToSqr(
                     posx.getX() + 0.5,
                     posx.getY() + 0.5,
                     posx.getZ() + 0.5
                  )
               )
            );

            for (BlockPos signPos : matchedSigns) {
               if (this.pullAdjacentLever(signPos)) {
                  this.lastSignTriggerTime = System.currentTimeMillis();
                  return;
               }
            }
         }
      }
   }

   private boolean pullAdjacentLever(BlockPos signPos) {
      Direction[] dirs = new Direction[]{Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
      List<BlockPos> availableLevers = new ArrayList<>();

      for (Direction dir : dirs) {
         BlockPos adj = signPos.relative(dir);
         BlockState state = mc.level.getBlockState(adj);
         if (state.getBlock() instanceof LeverBlock && !(Boolean)state.getValue(BlockStateProperties.POWERED)) {
            availableLevers.add(adj);
         }
      }

      if (availableLevers.isEmpty()) {
         return false;
      } else {
         Vec3 playerVec = mc.player.position();
         availableLevers.sort(
            Comparator.comparingDouble(
               pos -> playerVec.distanceToSqr(
                  pos.getX() + 0.5,
                  pos.getY() + 0.5,
                  pos.getZ() + 0.5
               )
            )
         );
         BlockPos targetLever = availableLevers.get(0);
         Vec3 targetVec = Vec3.atCenterOf(targetLever);
         double dist = mc.player.getEyePosition().distanceTo(targetVec);
         if (dist <= 4.5) {
            this.pullLever(targetLever);
            return true;
         } else if (this.smart.getValue() && this.autoWalk.getValue()) {
            this.pos2 = targetLever;
            this.autoWalking = true;
            this.autoWalkStartTime = System.currentTimeMillis();
            return true;
         } else {
            return false;
         }
      }
   }

   private void pullLever(BlockPos targetLever) {
      BlockState leverState = mc.level.getBlockState(targetLever);
      if (leverState.getBlock() instanceof LeverBlock && !(Boolean)leverState.getValue(BlockStateProperties.POWERED)) {
         Direction leverFacing = this.getLeverFacing(leverState, targetLever);
         Vec3 hitVec = Vec3.atCenterOf(targetLever);
         FlowerClient.ROTATION.lookAt(hitVec);
         BlockHitResult hit = new BlockHitResult(hitVec, leverFacing, targetLever, false);
         mc.getConnection().send(new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, hit, 0));
         FlowerClient.ROTATION.snapBack();
         mc.player.swing(InteractionHand.MAIN_HAND);
         if (this.smart.getValue() && this.autoReset.getValue()) {
            long delayMs = (long)(this.resetDelay.getValueFloat() * 1000.0F);
            this.list2.add(new PearlRun.ResetTask(targetLever, System.currentTimeMillis() + delayMs));
         }
      }
   }

   private Direction getLeverFacing(BlockState state, BlockPos pos) {
      AttachFace face = (AttachFace)state.getValue(BlockStateProperties.ATTACH_FACE);
      switch (face) {
         case FLOOR:
            return Direction.UP;
         case CEILING:
            return Direction.DOWN;
         case WALL:
            Direction facing = (Direction)state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            return facing.getOpposite();
         default:
            return Direction.UP;
      }
   }

   private boolean signContainsText(SignBlockEntity sign, String target) {
      if (target != null && !target.trim().isEmpty()) {
         for (Component t : sign.getFrontText().getMessages(false)) {
            if (t.getString().contains(target)) {
               return true;
            }
         }

         for (Component t : sign.getBackText().getMessages(false)) {
            if (t.getString().contains(target)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private String generateRandomToken(int len) {
      StringBuilder sb = new StringBuilder();

      for (int i = 0; i < len; i++) {
         sb.append(
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
               .charAt(this.random.nextInt("ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789".length()))
         );
      }

      return sb.toString();
   }

   private String extractBracketedText(String msg) {
      int s = msg.lastIndexOf("[");
      int e = msg.lastIndexOf("]");
      return s != -1 && e != -1 && s < e ? msg.substring(s + 1, e) : null;
   }

   public static Vec2 getRotationTo(Vec3 posFrom, Vec3 posTo) {
      Vec3 vec3d = posTo.subtract(posFrom);
      return directionToRotation(vec3d);
   }

   private static Vec2 directionToRotation(Vec3 vec) {
      double d = vec.x;
      double d2 = vec.z;
      double xz = Math.hypot(d, d2);
      d2 = vec.z;
      double d3 = vec.x;
      double yaw = wrapAngle(Math.toDegrees(Math.atan2(d2, d3)) - 90.0);
      double pitch = wrapAngle(Math.toDegrees(-Math.atan2(vec.y, xz)));
      return new Vec2((float)yaw, (float)pitch);
   }

   private static double wrapAngle(double angleIn) {
      double angle;
      if ((angle = angleIn % 360.0) >= 180.0) {
         angle -= 360.0;
      }

      if (angle < -180.0) {
         angle += 360.0;
      }

      return angle;
   }

   @Override
   public String flowerConfigClassId() {
      return "PearlRun";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.chatMode == setting) {
         return "chatMode";
      } else if (this.targetPlayer == setting) {
         return "targetPlayer";
      } else if (this.stringSetting == setting) {
         return "sendMessage";
      } else if (this.messageDelay == setting) {
         return "messageDelay";
      } else if (this.auto == setting) {
         return "auto";
      } else if (this.armorDetection == setting) {
         return "armorDetection";
      } else if (this.totemLimit == setting) {
         return "totemLimit";
      } else if (this.hpLimit == setting) {
         return "hpLimit";
      } else if (this.enemyRange == setting) {
         return "enemyRange";
      } else if (this.messageMode == setting) {
         return "messageMode";
      } else if (this.smart == setting) {
         return "smart";
      } else if (this.autoReset == setting) {
         return "autoReset";
      } else if (this.resetDelay == setting) {
         return "resetDelay";
      } else if (this.autoWalk == setting) {
         return "autoWalk";
      } else if (this.walkRadius == setting) {
         return "walkRadius";
      } else {
         return this.playerContent == setting ? "playerContent" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum ChatMode {
      Public,
      Private;
   }

   public enum Mode {
      Send,
      Receive;
   }

   private static class ResetTask {
      final BlockPos pos;
      final long executeTime;

      ResetTask(BlockPos pos, long executeTime) {
         this.pos = pos;
         this.executeTime = executeTime;
      }
   }
}

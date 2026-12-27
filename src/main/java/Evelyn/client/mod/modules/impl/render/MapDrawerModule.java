package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.Render3DEvent;
import Evelyn.client.api.utils.player.ClientMessage;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.awt.Color;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class MapDrawerModule extends Module {
   public static MapDrawerModule INSTANCE;
   private static final int MAX_PIXELS = 4194304;
   private static final int PREVIEW_ALPHA = 72;
   public final StringSetting mapName = this.add(new StringSetting("MapName", ""));
   public final EnumSetting<MapDrawerModule.BuildMode> buildMode = this.add(new EnumSetting<>("BuildMode", MapDrawerModule.BuildMode.Wool));
   public final BooleanSetting colorPump = this.add(new BooleanSetting("ColorPump", true));
   public final EnumSetting<MapDrawerModule.SwitchMode> switchMode = this.add(new EnumSetting<>("SwitchMode", MapDrawerModule.SwitchMode.Silent));
   public final EnumSetting<MapDrawerModule.RotateMode> rotateMode = this.add(new EnumSetting<>("RotateMode", MapDrawerModule.RotateMode.Normal));
   public final SliderSetting placeDelay = this.add(
      new SliderSetting(
            "PlaceDelay",
            50.0,
            0.0,
            2000.0,
            1.0
         )
         .setSuffix("ms")
   );
   public final SliderSetting previewRange = this.add(
      new SliderSetting(
         "PreviewRange",
         160.0,
         16.0,
         256.0,
         1.0
      )
   );
   public final BooleanSetting packetPlace = this.add(new BooleanSetting("PacketPlace", false));
   public final SliderSetting blocksPerTick = this.add(
      new SliderSetting(
         "BlocksPerTick",
         5.0,
         1.0,
         20.0,
         1.0
      )
   );
   public final BooleanSetting chatNotice = this.add(new BooleanSetting("ChatNotice", true));
   public final BooleanSetting crosshairScanner = this.add(new BooleanSetting("CrosshairScanner", true));
   private MapDrawerModule.MapPattern pattern;
   private String text = "";
   private boolean cachedColorPump = true;
   private BlockPos pos2;
   private Direction direction;
   private boolean building;
   private long nextPlaceTime;
   private boolean missingFileReported;
   private String text2 = "";
   private long lastDistanceNoticeTime;
   private int totalBlocks;
   private int builtBlocks;
   private int refreshTicker;

   public MapDrawerModule() {
      super("MapDrawer", "Preview and automatically build MAPDRAWER map art.", Module.Category.Render);
      this.setChinese("地图画");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      this.building = false;
      this.nextPlaceTime = 0L;
      this.pattern = null;
      this.text = "";
      this.cachedColorPump = this.colorPump.getValue();
      this.pos2 = null;
      this.direction = null;
      this.missingFileReported = false;
      this.text2 = "";
      this.lastDistanceNoticeTime = 0L;
      this.totalBlocks = 0;
      this.builtBlocks = 0;
      this.refreshTicker = 0;

      try {
         Files.createDirectories(this.getPrimaryMapDirectory());
      } catch (IOException exception) {
         this.chatError("无法创建地图目录: " + exception.getMessage());
      }
   }

   @Override
   public void onDisable() {
      this.building = false;
      this.pattern = null;
      this.text = "";
      this.pos2 = null;
      this.direction = null;
      FlowerClient.ROTATION.snapBack();
   }

   @Override
   public String getInfo() {
      if (this.building) {
         return this.builtBlocks + "/" + this.totalBlocks;
      } else if (this.pattern == null) {
         return null;
      } else {
         return this.pos2 == null ? "Preview" : "Locked";
      }
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost() && !nullCheck()) {
         this.refreshPattern();
         if (this.building && this.pattern != null && this.pos2 != null && this.direction != null) {
            if (++this.refreshTicker >= 20) {
               this.refreshTicker = 0;
               this.updateProgress();
            }

            if (System.currentTimeMillis() >= this.nextPlaceTime) {
               int limit = this.rotateMode.is(MapDrawerModule.RotateMode.None) ? this.blocksPerTick.getValueInt() : 1;
               int placed = 0;
               List<BlockPos> attempted = new ArrayList<>();

               for (int i = 0; i < limit; i++) {
                  BlockPos target = this.findNextPlacementTarget(attempted);
                  if (target == null) {
                     break;
                  }

                  attempted.add(target);
                  Block targetBlock = this.getRequiredBlockAt(target);
                  if (targetBlock != null) {
                     if (!this.hasBlockInInventory(targetBlock)) {
                        String name = targetBlock.getName().getString();
                        if (!name.equals(this.text2)) {
                           this.text2 = name;
                           this.chatError("背包缺少方块: §e" + name + "§c，已暂停等待补货");
                        }
                        break;
                     }

                     this.text2 = "";
                     if (this.placeBlockAt(target, targetBlock)) {
                        placed++;
                     }
                  }
               }

               if (placed > 0) {
                  this.nextPlaceTime = System.currentTimeMillis() + this.placeDelay.getValueInt();
               }
            }
         }
      }
   }

   @EventListener
   public void onRender3D(Render3DEvent event) {
      if (!nullCheck()) {
         this.refreshPattern();
         if (this.pattern != null) {
            BlockPos anchor = this.pos2 != null ? this.pos2 : this.getDefaultAnchor();
            Direction facing = this.direction != null ? this.direction : this.getPlayerFacing();
            if (anchor != null && facing != null) {
               this.renderPreview(event, anchor, facing);
               if (this.crosshairScanner.getValue() && this.pos2 != null) {
                  BlockPos target = this.findCrosshairTarget();
                  if (target != null) {
                     Block block = this.getRequiredBlockAt(target);
                     if (block != null) {
                        ClientMessage.display(Component.literal("§b[地图画] §f需要放置: §e" + block.getName().getString()), true);
                        event.drawFill(new AABB(target).inflate(0.003), new Color(90, 255, 110, 90));
                     }
                  }
               }
            }
         }
      }
   }

   public boolean lockPosition() {
      this.refreshPattern();
      if (this.pattern != null && !nullCheck()) {
         BlockPos anchor = this.getDefaultAnchor();
         Direction facing = this.getPlayerFacing();
         if (anchor != null && facing != null) {
            this.pos2 = anchor;
            this.direction = facing;
            this.updateProgress();
            this.chat("§7已锁定建造原点: §f" + anchor.toShortString() + " §7朝向: §f" + facing);
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public void unlockPosition() {
      this.pos2 = null;
      this.direction = null;
      this.building = false;
      FlowerClient.ROTATION.snapBack();
      this.chat("§7已解锁原点，预览跟随视角");
   }

   public boolean startBuilding() {
      this.refreshPattern();
      if (this.pattern == null || nullCheck()) {
         this.chatError("未加载地图文件，请检查 MapName 设置");
         return false;
      }

      if (this.pos2 == null && !this.lockPosition()) {
         return false;
      }

      this.building = true;
      this.nextPlaceTime = 0L;
      this.text2 = "";
      this.updateProgress();
      this.chat("§a开始建造，模式: §e" + this.buildMode.getValue() + "§a，进度: §e" + this.builtBlocks + "/" + this.totalBlocks);
      return true;
   }

   public void stopBuilding() {
      this.building = false;
      FlowerClient.ROTATION.snapBack();
      this.chat("§c建造已停止");
   }

   public boolean isBuilding() {
      return this.building;
   }

   public Path getMapDirectory() {
      return this.getPrimaryMapDirectory();
   }

   private Path getPrimaryMapDirectory() {
      return mc.gameDirectory.toPath().resolve("lyrae").resolve("maps");
   }

   private Path getLegacyMapDirectory() {
      return mc.gameDirectory.toPath().resolve("lalahack").resolve("maps");
   }

   private void refreshPattern() {
      String requested = this.mapName.getValue() == null ? "" : this.mapName.getValue().trim();
      boolean pump = this.colorPump.getValue();
      if (!requested.equals(this.text) || pump != this.cachedColorPump) {
         this.pattern = null;
         this.text = requested;
         this.cachedColorPump = pump;
         this.pos2 = null;
         this.direction = null;
         this.building = false;
         this.missingFileReported = false;
         if (!requested.isEmpty()) {
            String fileName = requested.toLowerCase().endsWith(".map") ? requested : requested + ".map";
            Path primary = this.getPrimaryMapDirectory().resolve(fileName).normalize();
            Path legacy = this.getLegacyMapDirectory().resolve(fileName).normalize();
            Path path = this.isFileInDirectory(primary, this.getPrimaryMapDirectory()) ? primary : (this.isFileInDirectory(legacy, this.getLegacyMapDirectory()) ? legacy : null);
            if (path == null) {
               this.reportMissingMap(requested);
            } else {
               try {
                  this.pattern = MapDrawerModule.MapPattern.read(path, pump);
                  this.totalBlocks = this.pattern.blocks().size();
                  this.chat("§a已载入地图: §f" + requested + " §7(" + this.pattern.width() + "x" + this.pattern.height() + "，有效方块 " + this.totalBlocks + ")");
               } catch (Exception exception) {
                  this.pattern = null;
                  this.reportMissingMap(requested + "（格式错误: " + exception.getMessage() + "）");
               }
            }
         }
      }
   }

   private boolean isFileInDirectory(Path path, Path directory) {
      return path.startsWith(directory.normalize()) && Files.isRegularFile(path);
   }

   private void reportMissingMap(String name) {
      if (!this.missingFileReported) {
         this.missingFileReported = true;
         this.chatError("找不到地图文件: " + name + ".map，目录: .minecraft/lyrae/maps/");
      }
   }

   private BlockPos getDefaultAnchor() {
      return mc.player == null ? null : mc.player.blockPosition().relative(this.getPlayerFacing(), 3);
   }

   private Direction getPlayerFacing() {
      return mc.player == null ? Direction.NORTH : mc.player.getDirection();
   }

   private BlockPos pixelToWorldPos(BlockPos anchor, Direction facing, int x, int y) {
      Direction right = facing.getClockWise();
      int centeredX = x - this.pattern.width() / 2;
      return anchor.relative(right, centeredX).relative(facing, y);
   }

   private void updateProgress() {
      if (this.pattern != null && this.pos2 != null && this.direction != null && mc.level != null) {
         int built = 0;

         for (MapDrawerModule.MapPixel pixel : this.pattern.blocks()) {
            BlockPos target = this.pixelToWorldPos(this.pos2, this.direction, pixel.x(), pixel.y());
            if (mc.level.getBlockState(target).getBlock() == this.getBlockForPixel(pixel)) {
               built++;
            }
         }

         this.builtBlocks = built;
         this.totalBlocks = this.pattern.blocks().size();
      }
   }

   private BlockPos findNextPlacementTarget(List<BlockPos> attempted) {
      Vec3 eye = mc.player.getEyePosition();
      BlockPos reachable = null;
      double reachableDistance = 1.7976931348623157e+308;
      BlockPos nearestMissing = null;
      double nearestMissingDistance = 1.7976931348623157e+308;

      for (MapDrawerModule.MapPixel pixel : this.pattern.blocks()) {
         BlockPos target = this.pixelToWorldPos(this.pos2, this.direction, pixel.x(), pixel.y());
         if (!attempted.contains(target)) {
            Block wanted = this.getBlockForPixel(pixel);
            if (mc.level.getBlockState(target).getBlock() != wanted && mc.level.getBlockState(target).canBeReplaced()) {
               double distance = eye.distanceToSqr(target.getCenter());
               if (distance < nearestMissingDistance) {
                  nearestMissingDistance = distance;
                  nearestMissing = target;
               }

               if (distance <= 36.0
                  && BlockUtil.getPlaceSide(target, 6.0) != null
                  && distance < reachableDistance) {
                  reachableDistance = distance;
                  reachable = target;
               }
            }
         }
      }

      if (reachable != null) {
         return reachable;
      }

      if (nearestMissing != null) {
         long now = System.currentTimeMillis();
         if (now - this.lastDistanceNoticeTime >= 3000L) {
            this.lastDistanceNoticeTime = now;
            this.chat("§e距离下一个未建方块约 " + String.format("%.1f", Math.sqrt(nearestMissingDistance)) + " 格，请靠近");
         }

         return null;
      } else {
         this.building = false;
         this.builtBlocks = this.totalBlocks;
         this.chat("§a地图画建造完成，共放置 §e" + this.totalBlocks + "§a 个方块");
         return null;
      }
   }

   private boolean hasBlockInInventory(Block block) {
      for (int i = 0; i < 36; i++) {
         ItemStack stack = mc.player.getInventory().getItem(i);
         if (stack.getItem() instanceof BlockItem item && item.getBlock() == block) {
            return true;
         }
      }

      return false;
   }

   private boolean placeBlockAt(BlockPos target, Block block) {
      if (this.building && mc.level.getBlockState(target).canBeReplaced()) {
         int oldSlot = mc.player.getInventory().getSelectedSlot();
         MapDrawerModule.SwitchMode mode = this.switchMode.getValue();
         boolean rotate = !this.rotateMode.is(MapDrawerModule.RotateMode.None);
         if (mode == MapDrawerModule.SwitchMode.None) {
            if (mc.player.getMainHandItem().getItem() instanceof BlockItem item && item.getBlock() == block) {
               BlockUtil.placeBlock(target, rotate, this.packetPlace.getValue());
               return true;
            } else {
               return false;
            }
         } else if (mode == MapDrawerModule.SwitchMode.Inventory) {
            int slot = InventoryUtil.findBlockInventorySlot(block);
            if (slot == -1) {
               return false;
            }

            InventoryUtil.inventorySwap(slot, oldSlot);
            BlockUtil.placeBlock(target, rotate, this.packetPlace.getValue());
            InventoryUtil.inventorySwap(slot, oldSlot);
            EntityUtil.syncInventory();
            return true;
         } else {
            int slot = InventoryUtil.findBlock(block);
            if (slot == -1) {
               return false;
            }

            InventoryUtil.switchToSlot(slot);
            BlockUtil.placeBlock(target, rotate, this.packetPlace.getValue());
            if (mode == MapDrawerModule.SwitchMode.Silent) {
               InventoryUtil.switchToSlot(oldSlot);
            }

            return true;
         }
      } else {
         return false;
      }
   }

   private Block getBlockForPixel(MapDrawerModule.MapPixel pixel) {
      return this.buildMode.is(MapDrawerModule.BuildMode.Wool) ? pixel.woolBlock() : pixel.terracottaBlock();
   }

   private Block getRequiredBlockAt(BlockPos target) {
      if (this.pattern != null && this.pos2 != null && this.direction != null) {
         Direction right = this.direction.getClockWise();
         int dx = target.getX() - this.pos2.getX();
         int dz = target.getZ() - this.pos2.getZ();
         int relX = dx * right.getStepX() + dz * right.getStepZ();
         int relY = dx * this.direction.getStepX() + dz * this.direction.getStepZ();
         int x = relX + this.pattern.width() / 2;
         if (x >= 0 && x < this.pattern.width() && relY >= 0 && relY < this.pattern.height()) {
            MapDrawerModule.MapPixel pixel = this.pattern.pixels().get(relY * this.pattern.width() + x);
            return pixel.occupied() ? this.getBlockForPixel(pixel) : null;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private BlockPos findCrosshairTarget() {
      if (this.pattern != null && this.pos2 != null && this.direction != null) {
         Vec3 eye = mc.player.getEyePosition();
         Vec3 look = mc.player.getViewVector(1.0F).normalize();
         if (Math.abs(look.y) < 0.01) {
            return null;
         } else {
            double t = (this.pos2.getY() + 0.5 - eye.y) / look.y;
            if (!(t < 0.0) && !(t > 10.0)) {
               Vec3 hit = eye.add(look.scale(t));
               BlockPos pos = BlockPos.containing(hit.x, this.pos2.getY(), hit.z);
               Block wanted = this.getRequiredBlockAt(pos);
               return wanted != null && mc.level.getBlockState(pos).getBlock() != wanted ? pos : null;
            } else {
               return null;
            }
         }
      } else {
         return null;
      }
   }

   private void renderPreview(Render3DEvent event, BlockPos anchor, Direction facing) {
      Vec3 camera = mc.gameRenderer.getMainCamera().position();
      Direction right = facing.getClockWise();
      int range = this.previewRange.getValueInt();
      int centerX = this.pattern.width() / 2;
      double relativeRight = (camera.x - anchor.getX()) * right.getStepX() + (camera.z - anchor.getZ()) * right.getStepZ();
      double relativeForward = (camera.x - anchor.getX()) * facing.getStepX() + (camera.z - anchor.getZ()) * facing.getStepZ();
      int minX = Math.max(0, (int)Math.floor(relativeRight - range) + centerX);
      int maxX = Math.min(this.pattern.width() - 1, (int)Math.ceil(relativeRight + range) + centerX);
      int minY = Math.max(0, (int)Math.floor(relativeForward - range));
      int maxY = Math.min(this.pattern.height() - 1, (int)Math.ceil(relativeForward + range));
      if (minX <= maxX && minY <= maxY) {
         BufferBuilder buffer = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
         Matrix4f matrix = event.matrixStack.last().pose();
         boolean vertices = false;
         float topY = (float)(anchor.getY() + 1.001 - camera.y);

         for (int y = minY; y <= maxY; y++) {
            int row = y * this.pattern.width();

            for (int x = minX; x <= maxX; x++) {
               MapDrawerModule.MapPixel pixel = this.pattern.pixels().get(row + x);
               if (pixel.occupied()) {
                  int centeredX = x - centerX;
                  double worldX = anchor.getX() + right.getStepX() * centeredX + facing.getStepX() * y;
                  double worldZ = anchor.getZ() + right.getStepZ() * centeredX + facing.getStepZ() * y;
                  double dx = worldX + 0.5 - camera.x;
                  double dz = worldZ + 0.5 - camera.z;
                  if (!(dx * dx + dz * dz > (double)range * range)) {
                     float x1 = (float)(worldX - camera.x);
                     float z1 = (float)(worldZ - camera.z);
                     float x2 = x1 + 1.0F;
                     float z2 = z1 + 1.0F;
                     buffer.addVertex(matrix, x1, topY, z1).setColor(pixel.red(), pixel.green(), pixel.blue(), 72);
                     buffer.addVertex(matrix, x1, topY, z2).setColor(pixel.red(), pixel.green(), pixel.blue(), 72);
                     buffer.addVertex(matrix, x2, topY, z2).setColor(pixel.red(), pixel.green(), pixel.blue(), 72);
                     buffer.addVertex(matrix, x2, topY, z1).setColor(pixel.red(), pixel.green(), pixel.blue(), 72);
                     vertices = true;
                  }
               }
            }
         }

         if (vertices) {
            Render3DUtil.endBuilding(buffer);
         } else {
            buffer.build();
         }
      }
   }

   private void chat(String message) {
      if (this.chatNotice.getValue()) {
         CommandManager.sendMessage("§8[§bMapDrawer§8] §r" + message);
      }
   }

   private void chatError(String message) {
      if (this.chatNotice.getValue()) {
         CommandManager.sendMessage("§8[§bMapDrawer§8] §c" + message);
      }
   }

   private static Block[][] buildWoolBlocks(double[][] sourceR, double[][] sourceG, double[][] sourceB, boolean[][] occupied, boolean pump) {
      int height = sourceR.length;
      int width = sourceR[0].length;
      double[][] r = cloneGrid(sourceR);
      double[][] g = cloneGrid(sourceG);
      double[][] b = cloneGrid(sourceB);
      Block[][] result = new Block[height][width];

      for (int y = 0; y < height; y++) {
         for (int x = 0; x < width; x++) {
            if (occupied[y][x]) {
               double rr = clampChannel(r[y][x]);
               double gg = clampChannel(g[y][x]);
               double bb = clampChannel(b[y][x]);
               int[] adjusted = pump ? applyColorPump((int)rr, (int)gg, (int)bb) : new int[]{(int)rr, (int)gg, (int)bb};
               MapDrawerModule.WoolColor match = findNearestWoolColor(adjusted[0], adjusted[1], adjusted[2]);
               result[y][x] = match.block;
               distributeError(r, g, b, x, y, width, height, rr - match.r, gg - match.g, bb - match.b);
            }
         }
      }

      return result;
   }

   private static Block[][] buildTerracottaBlocks(double[][] sourceR, double[][] sourceG, double[][] sourceB, boolean[][] occupied, boolean pump) {
      int height = sourceR.length;
      int width = sourceR[0].length;
      double[][] r = cloneGrid(sourceR);
      double[][] g = cloneGrid(sourceG);
      double[][] b = cloneGrid(sourceB);
      Block[][] result = new Block[height][width];

      for (int y = 0; y < height; y++) {
         for (int x = 0; x < width; x++) {
            if (occupied[y][x]) {
               double rr = clampChannel(r[y][x]);
               double gg = clampChannel(g[y][x]);
               double bb = clampChannel(b[y][x]);
               int[] adjusted = pump ? applyColorPump((int)rr, (int)gg, (int)bb) : new int[]{(int)rr, (int)gg, (int)bb};
               MapDrawerModule.TerracottaColor match = findNearestTerracottaColor(adjusted[0], adjusted[1], adjusted[2]);
               result[y][x] = match.block;
               distributeError(r, g, b, x, y, width, height, rr - match.r, gg - match.g, bb - match.b);
            }
         }
      }

      return result;
   }

   private static MapDrawerModule.WoolColor findNearestWoolColor(int r, int g, int b) {
      double[] lab = rgbToLab(r, g, b);
      MapDrawerModule.WoolColor best = MapDrawerModule.WoolColor.WHITE;
      double distance = 1.7976931348623157e+308;

      for (MapDrawerModule.WoolColor color : MapDrawerModule.WoolColor.values()) {
         double current = ciede2000Distance(lab[0], lab[1], lab[2], color.labL, color.labA, color.labB);
         if (current < distance) {
            distance = current;
            best = color;
         }
      }

      return best;
   }

   private static MapDrawerModule.TerracottaColor findNearestTerracottaColor(int r, int g, int b) {
      double[] lab = rgbToLab(r, g, b);
      MapDrawerModule.TerracottaColor best = MapDrawerModule.TerracottaColor.WHITE;
      double distance = 1.7976931348623157e+308;

      for (MapDrawerModule.TerracottaColor color : MapDrawerModule.TerracottaColor.values()) {
         double current = ciede2000Distance(lab[0], lab[1], lab[2], color.labL, color.labA, color.labB);
         if (current < distance) {
            distance = current;
            best = color;
         }
      }

      return best;
   }

   private static double clampChannel(double channel) {
      return Math.max(0.0, Math.min(255.0, channel));
   }

   private static double[][] cloneGrid(double[][] source) {
      double[][] result = new double[source.length][];

      for (int i = 0; i < source.length; i++) {
         result[i] = (double[])source[i].clone();
      }

      return result;
   }

   private static int[] applyColorPump(int r, int g, int b) {
      int max = Math.max(r, Math.max(g, b));
      int min = Math.min(r, Math.min(g, b));
      int delta = max - min;
      if (delta >= 8 && max != 0) {
         double saturation = (double)delta / max;
         double brightness = max / 255.0;
         if (brightness > 0.6 && saturation < 0.35) {
            double factor = 1.8;
            return new int[]{(int)clampChannel(max - (max - r) * factor), (int)clampChannel(max - (max - g) * factor), (int)clampChannel(max - (max - b) * factor)};
         } else {
            return new int[]{r, g, b};
         }
      } else {
         return new int[]{r, g, b};
      }
   }

   private static void distributeError(double[][] r, double[][] g, double[][] b, int x, int y, int width, int height, double errorR, double errorG, double errorB) {
      addErrorToPixel(
         r,
         g,
         b,
         x + 1,
         y,
         width,
         height,
         errorR * 7.0 / 16.0,
         errorG * 7.0 / 16.0,
         errorB * 7.0 / 16.0
      );
      addErrorToPixel(
         r,
         g,
         b,
         x - 1,
         y + 1,
         width,
         height,
         errorR * 3.0 / 16.0,
         errorG * 3.0 / 16.0,
         errorB * 3.0 / 16.0
      );
      addErrorToPixel(
         r,
         g,
         b,
         x,
         y + 1,
         width,
         height,
         errorR * 5.0 / 16.0,
         errorG * 5.0 / 16.0,
         errorB * 5.0 / 16.0
      );
      addErrorToPixel(
         r,
         g,
         b,
         x + 1,
         y + 1,
         width,
         height,
         errorR / 16.0,
         errorG / 16.0,
         errorB / 16.0
      );
   }

   private static void addErrorToPixel(double[][] r, double[][] g, double[][] b, int x, int y, int width, int height, double errorR, double errorG, double errorB) {
      if (x >= 0 && x < width && y >= 0 && y < height) {
         r[y][x] = r[y][x] + errorR;
         g[y][x] = g[y][x] + errorG;
         b[y][x] = b[y][x] + errorB;
      }
   }

   private static double[] rgbToLab(int red, int green, int blue) {
      double r = srgbToLinear(red / 255.0) * 100.0;
      double g = srgbToLinear(green / 255.0) * 100.0;
      double b = srgbToLinear(blue / 255.0) * 100.0;
      double x = (
            r * 0.4124
               + g * 0.3576
               + b * 0.1805
         )
         / 95.047;
      double y = (
            r * 0.2126
               + g * 0.7152
               + b * 0.0722
         )
         / 100.0;
      double z = (
            r * 0.0193
               + g * 0.1192
               + b * 0.9505
         )
         / 108.883;
      x = labPivotTransform(x);
      y = labPivotTransform(y);
      z = labPivotTransform(z);
      return new double[]{
         116.0 * y - 16.0,
         500.0 * (x - y),
         200.0 * (y - z)
      };
   }

   private static double srgbToLinear(double channel) {
      return channel > 0.04045
         ? Math.pow(
            (channel + 0.055) / 1.055,
            2.4
         )
         : channel / 12.92;
   }

   private static double labPivotTransform(double component) {
      return component > 0.008856
         ? Math.cbrt(component)
         : 7.787 * component + 0.13793103448275862;
   }

   private static double ciede2000Distance(double l1, double a1, double b1, double l2, double a2, double b2) {
      double avgL = (l1 + l2) / 2.0;
      double c1 = Math.hypot(a1, b1);
      double c2 = Math.hypot(a2, b2);
      double avgC = (c1 + c2) / 2.0;
      double g = 0.5
         * (
            1.0
               - Math.sqrt(
                  Math.pow(avgC, 7.0)
                     / (
                        Math.pow(avgC, 7.0)
                           + Math.pow(25.0, 7.0)
                     )
               )
         );
      double ap1 = a1 * (1.0 + g);
      double ap2 = a2 * (1.0 + g);
      double cp1 = Math.hypot(ap1, b1);
      double cp2 = Math.hypot(ap2, b2);
      double avgCp = (cp1 + cp2) / 2.0;
      double hp1 = hueAngleDegrees(ap1, b1);
      double hp2 = hueAngleDegrees(ap2, b2);
      double deltaHp = hp2 - hp1;
      if (Math.abs(deltaHp) > 180.0) {
         deltaHp += hp2 <= hp1 ? 360.0 : -360.0;
      }

      double avgHp = Math.abs(hp1 - hp2) > 180.0
         ? (hp1 + hp2 + 360.0) / 2.0
         : (hp1 + hp2) / 2.0;
      double t = 1.0
         - 0.17 * Math.cos(Math.toRadians(avgHp - 30.0))
         + 0.24 * Math.cos(Math.toRadians(2.0 * avgHp))
         + 0.32
            * Math.cos(Math.toRadians(3.0 * avgHp + 6.0))
         - 0.2
            * Math.cos(Math.toRadians(4.0 * avgHp - 63.0));
      double deltaL = l2 - l1;
      double deltaC = cp2 - cp1;
      double deltaH = 2.0
         * Math.sqrt(cp1 * cp2)
         * Math.sin(Math.toRadians(deltaHp / 2.0));
      double sl = 1.0
         + 0.015
            * Math.pow(avgL - 50.0, 2.0)
            / Math.sqrt(
               20.0
                  + Math.pow(avgL - 50.0, 2.0)
            );
      double sc = 1.0 + 0.045 * avgCp;
      double sh = 1.0 + 0.015 * avgCp * t;
      double theta = 30.0
         * Math.exp(
            -Math.pow(
               (avgHp - 275.0) / 25.0,
               2.0
            )
         );
      double rc = 2.0
         * Math.sqrt(
            Math.pow(avgCp, 7.0)
               / (
                  Math.pow(avgCp, 7.0)
                     + Math.pow(25.0, 7.0)
               )
         );
      double rt = -Math.sin(Math.toRadians(2.0 * theta)) * rc;
      double dl = deltaL / (3.0 * sl);
      double dc = deltaC / sc;
      double dh = deltaH / sh;
      return Math.sqrt(dl * dl + dc * dc + dh * dh + rt * dc * dh);
   }

   private static double hueAngleDegrees(double a, double b) {
      double result = Math.toDegrees(Math.atan2(b, a));
      return result < 0.0 ? result + 360.0 : result;
   }

   @Override
   public String flowerConfigClassId() {
      return "MapDrawerModule";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mapName == setting) {
         return "mapName";
      } else if (this.buildMode == setting) {
         return "buildMode";
      } else if (this.colorPump == setting) {
         return "colorPump";
      } else if (this.switchMode == setting) {
         return "switchMode";
      } else if (this.rotateMode == setting) {
         return "rotateMode";
      } else if (this.placeDelay == setting) {
         return "placeDelay";
      } else if (this.previewRange == setting) {
         return "previewRange";
      } else if (this.packetPlace == setting) {
         return "packetPlace";
      } else if (this.blocksPerTick == setting) {
         return "blocksPerTick";
      } else if (this.chatNotice == setting) {
         return "chatNotice";
      } else {
         return this.crosshairScanner == setting ? "crosshairScanner" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum BuildMode {
      Wool,
      Terracotta;
   }

   private record MapPattern(int width, int height, List<MapDrawerModule.MapPixel> pixels, List<MapDrawerModule.MapPixel> blocks) {
      static MapDrawerModule.MapPattern read(Path path, boolean useColorPump) throws IOException {
         List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
         if (lines.size() >= 2 && "MAPDRAWER 1".equals(lines.getFirst().trim())) {
            String[] size = lines.get(1).trim().split("\\s+");
            if (size.length != 2) {
               throw new IOException("invalid dimensions");
            }

            int width;
            int height;
            try {
               width = Integer.parseInt(size[0]);
               height = Integer.parseInt(size[1]);
            } catch (NumberFormatException exception) {
               throw new IOException("invalid dimensions", exception);
            }

            if (width >= 1 && height >= 1 && width <= 2048 && height <= 2048 && (long)width * height <= 4194304L && lines.size() == height + 2) {
               double[][] red = new double[height][width];
               double[][] green = new double[height][width];
               double[][] blue = new double[height][width];
               boolean[][] occupied = new boolean[height][width];

               for (int y = 0; y < height; y++) {
                  String[] values = lines.get(y + 2).trim().split("\\s+");
                  if (values.length != width) {
                     throw new IOException("invalid row " + y);
                  }

                  for (int x = 0; x < width; x++) {
                     long argb;
                     try {
                        argb = Long.parseLong(values[x], 16);
                     } catch (NumberFormatException exception) {
                        throw new IOException("invalid pixel at " + x + "," + y, exception);
                     }

                     occupied[y][x] = (argb >>> 24 & 255L) >= 16L;
                     red[y][x] = argb >>> 16 & 255L;
                     green[y][x] = argb >>> 8 & 255L;
                     blue[y][x] = argb & 255L;
                  }
               }

               Block[][] wool = MapDrawerModule.buildWoolBlocks(red, green, blue, occupied, useColorPump);
               Block[][] terracotta = MapDrawerModule.buildTerracottaBlocks(red, green, blue, occupied, useColorPump);
               List<MapDrawerModule.MapPixel> pixels = new ArrayList<>(width * height);

               for (int y = 0; y < height; y++) {
                  for (int x = 0; x < width; x++) {
                     pixels.add(
                        new MapDrawerModule.MapPixel(x, y, (int)red[y][x], (int)green[y][x], (int)blue[y][x], occupied[y][x], wool[y][x], terracotta[y][x])
                     );
                  }
               }

               List<MapDrawerModule.MapPixel> blocks = pixels.stream()
                  .filter(MapDrawerModule.MapPixel::occupied)
                  .sorted(Comparator.comparingInt(MapDrawerModule.MapPixel::y).thenComparingInt(MapDrawerModule.MapPixel::x))
                  .toList();
               return new MapDrawerModule.MapPattern(width, height, pixels, blocks);
            } else {
               throw new IOException("invalid dimensions");
            }
         } else {
            throw new IOException("invalid header");
         }
      }
   }

   private record MapPixel(int x, int y, int red, int green, int blue, boolean occupied, Block woolBlock, Block terracottaBlock) {
   }

   public enum RotateMode {
      None,
      Normal;
   }

   public enum SwitchMode {
      None,
      Normal,
      Silent,
      Inventory;
   }

   private enum TerracottaColor {
      WHITE(Blocks.WHITE_TERRACOTTA, 209, 178, 161),
      ORANGE(Blocks.ORANGE_TERRACOTTA, 161, 83, 37),
      MAGENTA(Blocks.MAGENTA_TERRACOTTA, 149, 88, 108),
      LIGHT_BLUE(Blocks.LIGHT_BLUE_TERRACOTTA, 113, 108, 137),
      YELLOW(Blocks.YELLOW_TERRACOTTA, 186, 133, 35),
      LIME(Blocks.LIME_TERRACOTTA, 103, 117, 52),
      PINK(Blocks.PINK_TERRACOTTA, 161, 78, 78),
      GRAY(Blocks.GRAY_TERRACOTTA, 57, 42, 36),
      LIGHT_GRAY(Blocks.LIGHT_GRAY_TERRACOTTA, 135, 106, 97),
      CYAN(Blocks.CYAN_TERRACOTTA, 86, 91, 91),
      PURPLE(Blocks.PURPLE_TERRACOTTA, 122, 69, 85),
      BLUE(Blocks.BLUE_TERRACOTTA, 74, 59, 91),
      BROWN(Blocks.BROWN_TERRACOTTA, 77, 51, 35),
      GREEN(Blocks.GREEN_TERRACOTTA, 76, 83, 42),
      RED(Blocks.RED_TERRACOTTA, 142, 60, 46),
      BLACK(Blocks.BLACK_TERRACOTTA, 37, 22, 16);

      final Block block;
      final int r;
      final int g;
      final int b;
      final double labL;
      final double labA;
      final double labB;

      TerracottaColor(Block block, int r, int g, int b) {
         this.block = block;
         this.r = r;
         this.g = g;
         this.b = b;
         double[] lab = MapDrawerModule.rgbToLab(r, g, b);
         this.labL = lab[0];
         this.labA = lab[1];
         this.labB = lab[2];
      }
   }

   private enum WoolColor {
      WHITE(Blocks.WHITE_WOOL, 233, 233, 233),
      ORANGE(Blocks.ORANGE_WOOL, 240, 118, 19),
      MAGENTA(Blocks.MAGENTA_WOOL, 189, 68, 179),
      LIGHT_BLUE(Blocks.LIGHT_BLUE_WOOL, 58, 175, 217),
      YELLOW(Blocks.YELLOW_WOOL, 248, 197, 39),
      LIME(Blocks.LIME_WOOL, 112, 185, 25),
      PINK(Blocks.PINK_WOOL, 237, 141, 172),
      GRAY(Blocks.GRAY_WOOL, 62, 68, 71),
      LIGHT_GRAY(Blocks.LIGHT_GRAY_WOOL, 142, 142, 134),
      CYAN(Blocks.CYAN_WOOL, 21, 137, 145),
      PURPLE(Blocks.PURPLE_WOOL, 121, 42, 172),
      BLUE(Blocks.BLUE_WOOL, 53, 57, 157),
      BROWN(Blocks.BROWN_WOOL, 114, 71, 40),
      GREEN(Blocks.GREEN_WOOL, 84, 109, 27),
      RED(Blocks.RED_WOOL, 161, 39, 34),
      BLACK(Blocks.BLACK_WOOL, 20, 21, 25);

      final Block block;
      final int r;
      final int g;
      final int b;
      final double labL;
      final double labA;
      final double labB;

      WoolColor(Block block, int r, int g, int b) {
         this.block = block;
         this.r = r;
         this.g = g;
         this.b = b;
         double[] lab = MapDrawerModule.rgbToLab(r, g, b);
         this.labL = lab[0];
         this.labA = lab[1];
         this.labB = lab[2];
      }
   }
}

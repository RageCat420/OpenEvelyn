package Evelyn.client.mod.modules.impl.render;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.render.ColorUtil;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

public class HoleESP extends Module {
   public static HoleESP INSTANCE;
   public final SliderSetting startFade = this.add(
      new SliderSetting(
         "StartFade",
         5.0,
         1.0,
         20.0
      )
   );
   public final SliderSetting distance = this.add(
      new SliderSetting(
         "Distance",
         6.0,
         1.0,
         20.0
      )
   );
   public final SliderSetting airHeight = this.add(
      new SliderSetting(
         "AirHeight",
         1.0,
         -3.0,
         3.0,
         0.01
      )
   );
   public final BooleanSetting airYCheck = this.add(new BooleanSetting("AirYCheck", true));
   public final SliderSetting height = this.add(
      new SliderSetting(
         "Height",
         1.0,
         -3.0,
         3.0,
         0.1
      )
   );
   public final SliderSetting wallHeight = this.add(
      new SliderSetting(
         "WallHeight",
         3.0,
         -3.0,
         3.0,
         0.1
      )
   );
   public final BooleanSetting sideCheck = this.add(new BooleanSetting("SideCheck", true));
   private final ColorSetting airFill = this.add(new ColorSetting("AirFill", new Color(148, 0, 0, 100)).injectBoolean(true));
   private final ColorSetting airBox = this.add(new ColorSetting("AirBox", new Color(148, 0, 0, 100)).injectBoolean(true));
   private final ColorSetting airFade = this.add(new ColorSetting("AirFade", new Color(148, 0, 0, 0)).injectBoolean(true));
   private final ColorSetting normalFill = this.add(new ColorSetting("UnsafeFill", new Color(255, 0, 0, 50)).injectBoolean(true));
   private final ColorSetting normalBox = this.add(new ColorSetting("UnsafeBox", new Color(255, 0, 0, 100)).injectBoolean(true));
   private final ColorSetting normalFade = this.add(new ColorSetting("UnsafeFade", new Color(255, 0, 0, 0)).injectBoolean(true));
   private final ColorSetting bedrockFill = this.add(new ColorSetting("SafeFill", new Color(8, 255, 79, 50)).injectBoolean(true));
   private final ColorSetting bedrockBox = this.add(new ColorSetting("SafeBox", new Color(8, 255, 79, 100)).injectBoolean(true));
   private final ColorSetting bedrockFade = this.add(new ColorSetting("SafeFade", new Color(8, 255, 79, 100)).injectBoolean(true));
   private final ColorSetting wallFill = this.add(new ColorSetting("WallFill", new Color(0, 255, 255, 128)).injectBoolean(true));
   private final ColorSetting wallBox = this.add(new ColorSetting("WallBox", new Color(0, 225, 255, 255)).injectBoolean(true));
   private final ColorSetting wallFade = this.add(new ColorSetting("WallFade", new Color(0, 255, 255, 64)).injectBoolean(true));
   private final ColorSetting wallSideFill = this.add(new ColorSetting("WallSideFill", new Color(0, 255, 255, 128)).injectBoolean(true));
   private final ColorSetting wallSideBox = this.add(new ColorSetting("WallSideBox", new Color(0, 225, 255, 255)).injectBoolean(true));
   private final ColorSetting wallSideFade = this.add(new ColorSetting("WallSideFade", new Color(0, 255, 255, 64)).injectBoolean(true));
   private final SliderSetting updateDelay = this.add(new SliderSetting("UpdateDelay", 50, 0, 1000));
   private final List<BlockPos> list2 = new ArrayList<>();
   private final List<BlockPos> list3 = new ArrayList<>();
   private final List<BlockPos> list4 = new ArrayList<>();
   private final List<BlockPos> list5 = new ArrayList<>();
   private final List<BlockPos> list6 = new ArrayList<>();
   private final Timer timer = new Timer();
   boolean drawing = false;
   private List<BlockPos> list7 = new ArrayList<>();
   private List<BlockPos> list8 = new ArrayList<>();
   private List<BlockPos> list9 = new ArrayList<>();
   private List<BlockPos> list10 = new ArrayList<>();
   private List<BlockPos> list11 = new ArrayList<>();

   public HoleESP() {
      super("HoleESP", Module.Category.Render);
      this.setChinese("坑透视");
      INSTANCE = this;
      RenderPorts.installHoles(this);
   }

   public void onThread() {
      if (!nullCheck() && !this.isOff() && !this.drawing && this.timer.passedMs(this.updateDelay.getValue())) {
         this.list7 = new ArrayList<>(this.list2);
         this.list8 = new ArrayList<>(this.list3);
         this.list9 = new ArrayList<>(this.list4);
         this.list10 = new ArrayList<>(this.list5);
         this.list11 = new ArrayList<>(this.list6);
         this.timer.reset();
         this.list3.clear();
         this.list2.clear();
         this.list4.clear();
         this.list5.clear();
         this.list6.clear();

         for (BlockPos pos : BlockUtil.getSphere(this.distance.getValueFloat(), mc.player.position())) {
            if (this.isBedrock(pos) && this.isBedrock(pos.above(2)) && this.isBedrock(pos.below())) {
               Direction side = this.findSideDirection(pos);
               if (side != null || !this.sideCheck.getValue()) {
                  this.list5.add(pos);
               }

               if (side != null) {
                  this.list6.add(pos.relative(side));
               }
            }

            HoleESP.Type type = this.isHole(pos);
            if (type == HoleESP.Type.Bedrock) {
               this.list3.add(pos);
            } else if (type == HoleESP.Type.Normal) {
               this.list2.add(pos);
            } else if (type == HoleESP.Type.Air) {
               this.list4.add(pos);
            }
         }
      }
   }

   private Direction findSideDirection(BlockPos pos) {
      double distance = 1.7976931348623157e+308;
      Direction side = null;

      for (Direction direction : Direction.values()) {
         if (direction != Direction.UP && direction != Direction.DOWN) {
            BlockPos offsetPos = pos.relative(direction);
            if (BlockUtil.canCollide(new AABB(offsetPos.below()))
               && !BlockUtil.canCollide(new AABB(offsetPos))
               && !BlockUtil.canCollide(new AABB(offsetPos.above()))) {
               if (side == null) {
                  side = direction;
                  distance = mc.player.getEyePosition().distanceTo(offsetPos.getCenter());
               } else if (mc.player.getEyePosition().distanceTo(offsetPos.getCenter()) < distance) {
                  side = direction;
                  distance = mc.player.getEyePosition().distanceTo(offsetPos.getCenter());
               }
            }
         }
      }

      return side;
   }

   private boolean isBedrock(BlockPos pos) {
      return mc.level.getBlockState(pos).getBlock() == Blocks.BEDROCK;
   }

   HoleESP.Type isHole(BlockPos pos) {
      if (mc.level.isEmptyBlock(pos)
         && (!this.airYCheck.getValue() || pos.getY() == mc.player.getBlockY() - 1 || pos.getY() == mc.player.getBlockY())
         && FlowerClient.HOLE.isHard(pos.above())) {
         return HoleESP.Type.Air;
      }

      int blockProgress = 0;
      boolean bedRock = true;

      for (Direction i : Direction.values()) {
         if (i != Direction.UP && i != Direction.DOWN && FlowerClient.HOLE.isHard(pos.relative(i))) {
            if (mc.level.getBlockState(pos.relative(i)).getBlock() != Blocks.BEDROCK) {
               bedRock = false;
            }

            blockProgress++;
         }
      }

      if (mc.level.isEmptyBlock(pos)
         && mc.level.isEmptyBlock(pos.above())
         && mc.level.isEmptyBlock(pos.above(2))
         && blockProgress > 3
         && BlockUtil.canCollide(mc.player, new AABB(pos.below()))) {
         return bedRock ? HoleESP.Type.Bedrock : HoleESP.Type.Normal;
      } else {
         return FlowerClient.HOLE.isDoubleHole(pos) ? HoleESP.Type.Normal : HoleESP.Type.None;
      }
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      try (Render3DUtil.BoxBatch boxes = Render3DUtil.boxBatch()) {
         this.drawing = true;
         this.renderHoles(matrixStack, this.list8, this.bedrockFill, this.bedrockFade, this.bedrockBox, this.height.getValue());
         this.renderHoles(matrixStack, this.list9, this.airFill, this.airFade, this.airBox, this.airHeight.getValue());
         this.renderHoles(matrixStack, this.list7, this.normalFill, this.normalFade, this.normalBox, this.height.getValue());
         this.renderHoles(matrixStack, this.list10, this.wallFill, this.wallFade, this.wallBox, this.wallHeight.getValue());
         this.renderHoles(matrixStack, this.list11, this.wallSideFill, this.wallSideFade, this.wallSideBox, this.height.getValue());
         this.drawing = false;
      }
   }

   private void renderHoles(PoseStack matrixStack, List<BlockPos> list, ColorSetting fill, ColorSetting fade, ColorSetting box, double height) {
      if (!RenderPorts.drawHoles(matrixStack, list, fill, fade, box, height)) {
         for (BlockPos pos : list) {
            double distance = mc.player.position().distanceTo(pos.getCenter());
            double alpha = distance > this.startFade.getValue()
               ? Math.max(
                  Math.min(
                     1.0,
                     1.0
                        - (distance - this.startFade.getValue()) / (this.distance.getValue() - this.startFade.getValue())
                  ),
                  0.0
               )
               : 1.0;
            AABB espBox = new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + height, pos.getZ() + 1);
            if (fill.booleanValue) {
               if (fade.booleanValue) {
                  Render3DUtil.drawFadeFill(
                     matrixStack,
                     espBox,
                     ColorUtil.injectAlpha(fill.getValue(), (int)(fill.getValue().getAlpha() * alpha)),
                     ColorUtil.injectAlpha(fade.getValue(), (int)(fade.getValue().getAlpha() * alpha))
                  );
               } else {
                  Render3DUtil.drawFill(matrixStack, espBox, ColorUtil.injectAlpha(fill.getValue(), (int)(fill.getValue().getAlpha() * alpha)));
               }
            }

            if (box.booleanValue) {
               Render3DUtil.drawBox(matrixStack, espBox, ColorUtil.injectAlpha(box.getValue(), (int)(box.getValue().getAlpha() * alpha)));
            }
         }
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "HoleESP";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.startFade == setting) {
         return "startFade";
      } else if (this.distance == setting) {
         return "distance";
      } else if (this.airHeight == setting) {
         return "airHeight";
      } else if (this.airYCheck == setting) {
         return "airYCheck";
      } else if (this.height == setting) {
         return "height";
      } else if (this.wallHeight == setting) {
         return "wallHeight";
      } else if (this.sideCheck == setting) {
         return "sideCheck";
      } else if (this.airFill == setting) {
         return "airFill";
      } else if (this.airBox == setting) {
         return "airBox";
      } else if (this.airFade == setting) {
         return "airFade";
      } else if (this.normalFill == setting) {
         return "normalFill";
      } else if (this.normalBox == setting) {
         return "normalBox";
      } else if (this.normalFade == setting) {
         return "normalFade";
      } else if (this.bedrockFill == setting) {
         return "bedrockFill";
      } else if (this.bedrockBox == setting) {
         return "bedrockBox";
      } else if (this.bedrockFade == setting) {
         return "bedrockFade";
      } else if (this.wallFill == setting) {
         return "wallFill";
      } else if (this.wallBox == setting) {
         return "wallBox";
      } else if (this.wallFade == setting) {
         return "wallFade";
      } else if (this.wallSideFill == setting) {
         return "wallSideFill";
      } else if (this.wallSideBox == setting) {
         return "wallSideBox";
      } else if (this.wallSideFade == setting) {
         return "wallSideFade";
      } else {
         return this.updateDelay == setting ? "updateDelay" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum Type {
      None,
      Air,
      Normal,
      Bedrock;
   }
}

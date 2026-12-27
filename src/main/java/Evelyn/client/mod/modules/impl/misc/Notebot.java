package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.notebot.NotebotUtils;
import Evelyn.client.api.utils.notebot.decoder.SongDecoders;
import Evelyn.client.api.utils.notebot.song.Note;
import Evelyn.client.api.utils.notebot.song.Song;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.core.Manager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class Notebot extends Module {
   private final StringSetting fileName = this.add(new StringSetting("FileName", "song.nbs"));
   private final SliderSetting range = this.add(new SliderSetting("Range", 15, 5, 50));
   private final SliderSetting tickDelay = this.add(new SliderSetting("TickDelay", 1, 1, 10));
   private final SliderSetting concurrentTuneBlocks = this.add(new SliderSetting("ConcurrentTuneBlocks", 20, 1, 200));
   private final EnumSetting<NotebotUtils.NotebotMode> mode = this.add(new EnumSetting<>("Mode", NotebotUtils.NotebotMode.ExactInstruments));
   private final BooleanSetting autoRotate = this.add(new BooleanSetting("AutoRotate", false));
   private final BooleanSetting renderBoxes = this.add(new BooleanSetting("RenderBoxes", true));
   private final BooleanSetting renderText = this.add(new BooleanSetting("RenderText", true));
   private Notebot.Stage stage = Notebot.Stage.None;
   private Song song;
   private final Map<BlockPos, BlockState> map = new HashMap<>();
   private final Map<Note, List<BlockPos>> map2 = new HashMap<>();
   private final Map<BlockPos, Integer> map3 = new HashMap<>();
   private final List<BlockPos> list = new ArrayList<>();
   private int tick;
   private int checkDelayTicks;
   private String error;

   public Notebot() {
      super("Notebot", "Automatically plays a song using note blocks around you.", Module.Category.Misc);
      this.setChinese("自动音乐播放器");
   }

   @Override
   public void onEnable() {
      this.stage = Notebot.Stage.None;
      this.error = null;
      this.loadSong();
   }

   @Override
   public void onDisable() {
      this.stage = Notebot.Stage.None;
      this.song = null;
      this.map.clear();
      this.map2.clear();
      this.map3.clear();
      this.list.clear();
   }

   private void loadSong() {
      this.stage = Notebot.Stage.LoadingSong;
      File file = new File(Manager.getFolder(), this.fileName.getValue());
      if (file.exists() && SongDecoders.hasDecoder(file)) {
         try {
            this.song = SongDecoders.parse(file);
            this.tick = 0;
            this.stage = Notebot.Stage.SetUp;
            this.sendMessage("§2Notebot: §floaded \"" + this.song.getTitle() + "\"");
         } catch (Exception e) {
            this.error = "Failed to parse song: " + e.getMessage();
            this.sendMessage("§4Notebot: " + this.error);
            this.disable();
         }
      } else {
         this.error = "Song file not found or unsupported: " + file.getName();
         this.sendMessage("§4Notebot: " + this.error);
         this.disable();
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!nullCheck() && this.song != null) {
         switch (this.stage) {
            case SetUp:
               this.scanNoteBlocks();
               this.groupBlocksByNote();
               this.prepareTuning();
               this.stage = this.list.isEmpty() ? Notebot.Stage.Playing : Notebot.Stage.Tune;
               break;
            case Tune:
               this.tuneBlocks();
               break;
            case WaitingToCheckNoteblocks:
               if (--this.checkDelayTicks <= 0) {
                  this.stage = Notebot.Stage.SetUp;
               }
               break;
            case Playing:
               this.playNotes();
         }
      }
   }

   private void scanNoteBlocks() {
      this.map.clear();

      for (BlockPos pos : BlockUtil.getSphere(this.range.getValueFloat(), mc.player.getEyePosition())) {
         BlockState state = mc.level.getBlockState(pos);
         if (state.getBlock() instanceof NoteBlock) {
            this.map.put(pos.immutable(), state);
         }
      }
   }

   private void groupBlocksByNote() {
      this.map2.clear();

      for (Entry<BlockPos, BlockState> entry : this.map.entrySet()) {
         Note note = NotebotUtils.getNoteFromNoteBlock(entry.getValue(), this.mode.getValue());
         this.map2.computeIfAbsent(note, k -> new ArrayList<>()).add(entry.getKey());
      }
   }

   private void prepareTuning() {
      this.list.clear();
      this.map3.clear();

      for (Note required : this.song.getRequirements()) {
         List<BlockPos> candidates = this.map2.get(required);
         if (candidates != null && !candidates.isEmpty()) {
            BlockPos pos = candidates.remove(0);
            BlockState state = this.map.get(pos);
            int currentLevel = (Integer)state.getValue(NoteBlock.NOTE);
            int hits = NotebotUtils.calcNumberOfHits(currentLevel, required.getNoteLevel());
            if (hits > 0) {
               this.map3.put(pos, hits);
               this.list.add(pos);
            }
         }
      }
   }

   private void tuneBlocks() {
      int tuned = 0;

      while (tuned < this.concurrentTuneBlocks.getValueInt() && !this.list.isEmpty()) {
         BlockPos pos = this.list.get(0);
         Direction side = BlockUtil.getClickSideStrict(pos);
         if (side == null) {
            this.list.remove(0);
            this.map3.remove(pos);
         } else {
            BlockUtil.clickBlock(pos, side, this.autoRotate.getValue(), InteractionHand.MAIN_HAND, true);
            int remaining = this.map3.get(pos) - 1;
            if (remaining <= 0) {
               this.list.remove(0);
               this.map3.remove(pos);
            } else {
               this.map3.put(pos, remaining);
            }

            tuned++;
         }
      }

      if (this.list.isEmpty()) {
         this.checkDelayTicks = this.tickDelay.getValueInt();
         this.stage = Notebot.Stage.WaitingToCheckNoteblocks;
      }
   }

   private void playNotes() {
      for (Note note : this.song.get(this.tick)) {
         List<BlockPos> candidates = this.map2.get(note);
         if (candidates != null && !candidates.isEmpty()) {
            BlockPos pos = candidates.get(0);
            Direction side = BlockUtil.getClickSideStrict(pos);
            if (side != null) {
               if (this.autoRotate.getValue()) {
                  FlowerClient.ROTATION.snapAt(pos.getCenter());
               }

               sendSequencedPacket(id -> new ServerboundPlayerActionPacket(Action.START_DESTROY_BLOCK, pos, side, id));
               if (this.autoRotate.getValue()) {
                  FlowerClient.ROTATION.snapBack();
               }
            }
         }
      }

      this.tick++;
      if (this.tick > this.song.getLastTick()) {
         this.sendMessage("§2Notebot: §ffinished playing \"" + this.song.getTitle() + "\"");
         this.disable();
      }
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      if (this.renderBoxes.getValue()) {
         for (BlockPos pos : this.map.keySet()) {
            Color color = this.stage == Notebot.Stage.Tune && this.map3.containsKey(pos) ? new Color(255, 165, 0, 100) : new Color(0, 255, 0, 60);
            Render3DUtil.drawBox(matrixStack, new AABB(pos), color);
         }
      }
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
      if (!this.renderText.getValue() || this.song == null) {
         ;
      }
   }

   @Override
   public String getInfo() {
      if (this.error != null) {
         return "error";
      }

      return switch (this.stage) {
         case SetUp -> "setup";
         case Tune -> "tuning";
         case WaitingToCheckNoteblocks -> "waiting";
         case Playing -> "playing";
         default -> null;
      };
   }

   @Override
   public String flowerConfigClassId() {
      return "Notebot";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.fileName == setting) {
         return "fileName";
      } else if (this.range == setting) {
         return "range";
      } else if (this.tickDelay == setting) {
         return "tickDelay";
      } else if (this.concurrentTuneBlocks == setting) {
         return "concurrentTuneBlocks";
      } else if (this.mode == setting) {
         return "mode";
      } else if (this.autoRotate == setting) {
         return "autoRotate";
      } else if (this.renderBoxes == setting) {
         return "renderBoxes";
      } else {
         return this.renderText == setting ? "renderText" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private enum Stage {
      None,
      LoadingSong,
      SetUp,
      Tune,
      WaitingToCheckNoteblocks,
      Playing;
   }
}

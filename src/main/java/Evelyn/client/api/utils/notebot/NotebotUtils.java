package Evelyn.client.api.utils.notebot;

import Evelyn.client.api.utils.notebot.song.Note;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;

public class NotebotUtils {
   public static Note getNoteFromNoteBlock(BlockState noteBlock, NotebotUtils.NotebotMode mode) {
      NoteBlockInstrument instrument = null;
      int level = (Integer)noteBlock.getValue(NoteBlock.NOTE);
      if (mode == NotebotUtils.NotebotMode.ExactInstruments) {
         instrument = (NoteBlockInstrument)noteBlock.getValue(NoteBlock.INSTRUMENT);
      }

      return new Note(instrument, level);
   }

   public static int calcNumberOfHits(int from, int to) {
      return from > to ? 25 - from + to : to - from;
   }

   public enum NotebotMode {
      AnyInstrument,
      ExactInstruments;
   }
}

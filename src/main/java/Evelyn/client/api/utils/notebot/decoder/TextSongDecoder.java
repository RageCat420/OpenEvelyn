package Evelyn.client.api.utils.notebot.decoder;

import Evelyn.client.api.utils.notebot.song.Note;
import Evelyn.client.api.utils.notebot.song.Song;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;

public class TextSongDecoder extends SongDecoder {
   @Override
   public Song parse(File file) throws Exception {
      List<String> lines = Files.readAllLines(file.toPath());
      Map<Integer, List<Note>> notes = new HashMap<>();
      String title = file.getName();

      for (String line : lines) {
         if (line.startsWith("// Name: ")) {
            title = line.substring(9);
            continue;
         }

         if (line.isEmpty() || line.startsWith("//")) {
            continue;
         }

         String[] parts = line.split(":");
         if (parts.length < 2) {
            continue;
         }

         try {
            int tick = Integer.parseInt(parts[0].trim());
            int key = Integer.parseInt(parts[1].trim());
            int instrumentIndex = parts.length > 2 ? Integer.parseInt(parts[2].trim()) : 0;
            NoteBlockInstrument instrument = NoteBlockInstrument.values()[instrumentIndex];
            notes.computeIfAbsent(tick, ignored -> new ArrayList<>()).add(new Note(instrument, key));
         } catch (NumberFormatException ignored) {
         }
      }

      return new Song(notes, title);
   }
}

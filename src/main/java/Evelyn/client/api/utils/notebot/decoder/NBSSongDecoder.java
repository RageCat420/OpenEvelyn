package Evelyn.client.api.utils.notebot.decoder;

import Evelyn.client.api.utils.notebot.song.Note;
import Evelyn.client.api.utils.notebot.song.Song;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;

public class NBSSongDecoder extends SongDecoder {
   public static final int NOTE_OFFSET = 33;

   @Override
   public Song parse(File songFile) throws Exception {
      return this.parse(new FileInputStream(songFile), songFile.getName());
   }

   private Song parse(InputStream inputStream, String fileName) throws Exception {
      Map<Integer, List<Note>> notesMap = new HashMap<>();
      DataInputStream in = new DataInputStream(inputStream);
      short length = readShort(in);
      int nbsVersion = 0;
      if (length == 0) {
         nbsVersion = in.readByte();
         in.readByte();
         if (nbsVersion >= 3) {
            length = readShort(in);
         }
      }

      readShort(in);
      String title = readString(in);
      readString(in);
      readString(in);
      readString(in);
      float speed = readShort(in) / 100.0F;
      in.readBoolean();
      in.readByte();
      in.readByte();
      readInt(in);
      readInt(in);
      readInt(in);
      readInt(in);
      readInt(in);
      readString(in);
      if (nbsVersion >= 4) {
         in.readByte();
         in.readByte();
         readShort(in);
      }

      Song song = new Song(notesMap, title != null && !title.isEmpty() ? title : fileName);
      double tick = -1.0;

      while (true) {
         short jumpTicks = readShort(in);
         if (jumpTicks == 0) {
            return song;
         }

         tick += jumpTicks * (20.0F / speed);

         while (true) {
            short jumpLayers = readShort(in);
            if (jumpLayers == 0) {
               break;
            }

            byte instrument = in.readByte();
            byte key = in.readByte();
            if (nbsVersion >= 4) {
               in.readUnsignedByte();
               in.readUnsignedByte();
               readShort(in);
            }

            NoteBlockInstrument inst = fromNBSInstrument(instrument);
            if (inst != null) {
               song.put((int)Math.round(tick), new Note(inst, key - 33));
            }
         }
      }
   }

   private static short readShort(DataInputStream in) throws IOException {
      int b1 = in.readUnsignedByte();
      int b2 = in.readUnsignedByte();
      return (short)(b1 + (b2 << 8));
   }

   private static int readInt(DataInputStream in) throws IOException {
      int b1 = in.readUnsignedByte();
      int b2 = in.readUnsignedByte();
      int b3 = in.readUnsignedByte();
      int b4 = in.readUnsignedByte();
      return b1 + (b2 << 8) + (b3 << 16) + (b4 << 24);
   }

   private static String readString(DataInputStream dataInputStream) throws IOException {
      int length = readInt(dataInputStream);
      if (length < 0) {
         throw new EOFException("Length can't be negative! Length: " + length);
      }
      if (length > dataInputStream.available()) {
         throw new EOFException("Can't read string larger than buffer! Length: " + length + " Available: " + dataInputStream.available());
      }

      StringBuilder builder = new StringBuilder(length);
      for (int i = 0; i < length; i++) {
         char ch = (char)dataInputStream.readByte();
         builder.append(ch == '\r' ? ' ' : ch);
      }
      return builder.toString();
   }

   private static NoteBlockInstrument fromNBSInstrument(int instrument) {
      return switch (instrument) {
         case 0 -> NoteBlockInstrument.HARP;
         case 1 -> NoteBlockInstrument.BASS;
         case 2 -> NoteBlockInstrument.BASEDRUM;
         case 3 -> NoteBlockInstrument.SNARE;
         case 4 -> NoteBlockInstrument.HAT;
         case 5 -> NoteBlockInstrument.GUITAR;
         case 6 -> NoteBlockInstrument.FLUTE;
         case 7 -> NoteBlockInstrument.BELL;
         case 8 -> NoteBlockInstrument.CHIME;
         case 9 -> NoteBlockInstrument.XYLOPHONE;
         case 10 -> NoteBlockInstrument.IRON_XYLOPHONE;
         case 11 -> NoteBlockInstrument.COW_BELL;
         case 12 -> NoteBlockInstrument.DIDGERIDOO;
         case 13 -> NoteBlockInstrument.BIT;
         case 14 -> NoteBlockInstrument.BANJO;
         case 15 -> NoteBlockInstrument.PLING;
         default -> null;
      };
   }



   
}

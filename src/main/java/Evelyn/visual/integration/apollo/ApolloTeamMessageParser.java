package Evelyn.visual.integration.apollo;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class ApolloTeamMessageParser {
   private static final String UPDATE_TYPE = "lunarclient.apollo.team.v1.UpdateTeamMembersMessage";
   private static final String RESET_TYPE = "lunarclient.apollo.team.v1.ResetTeamMembersMessage";
   private static final int MAX_MEMBERS = 4096;

   private ApolloTeamMessageParser() {
   }

   public static ApolloTeamMessageParser.Message parse(byte[] payload) throws IOException {
      ApolloTeamMessageParser.Reader envelope = new ApolloTeamMessageParser.Reader(payload);
      String typeUrl = "";
      byte[] messageBytes = null;

      while (envelope.hasRemaining()) {
         int tag = envelope.readTag();
         switch (tag) {
            case 10:
               typeUrl = envelope.readString();
               break;
            case 18:
               messageBytes = envelope.readBytes();
               break;
            default:
               envelope.skip(tag);
         }
      }

      String type = typeUrl.substring(typeUrl.lastIndexOf(47) + 1);
      if ("lunarclient.apollo.team.v1.ResetTeamMembersMessage".equals(type)) {
         return ApolloTeamMessageParser.Reset.INSTANCE;
      } else {
         return "lunarclient.apollo.team.v1.UpdateTeamMembersMessage".equals(type) && messageBytes != null
            ? parseUpdate(messageBytes)
            : ApolloTeamMessageParser.Ignored.INSTANCE;
      }
   }

   private static ApolloTeamMessageParser.Update parseUpdate(byte[] payload) throws IOException {
      ApolloTeamMessageParser.Reader reader = new ApolloTeamMessageParser.Reader(payload);
      List<ApolloTeamMessageParser.Member> members = new ArrayList<>();

      while (reader.hasRemaining()) {
         int tag = reader.readTag();
         if (tag == 10) {
            if (members.size() >= 4096) {
               throw new IOException("Apollo team update contains too many members");
            }

            ApolloTeamMessageParser.Member member = parseMember(reader.readBytes());
            if (member != null) {
               members.add(member);
            }
         } else {
            reader.skip(tag);
         }
      }

      return new ApolloTeamMessageParser.Update(List.copyOf(members));
   }

   private static ApolloTeamMessageParser.Member parseMember(byte[] payload) throws IOException {
      ApolloTeamMessageParser.Reader reader = new ApolloTeamMessageParser.Reader(payload);
      UUID uuid = null;
      ApolloTeamMessageParser.Location location = null;
      int color = 16777215;
      String name = "";

      while (reader.hasRemaining()) {
         int tag = reader.readTag();
         switch (tag) {
            case 10:
               uuid = parseUuid(reader.readBytes());
               break;
            case 26:
               location = parseLocation(reader.readBytes());
               break;
            case 34:
               color = parseColor(reader.readBytes());
               break;
            case 42:
               name = plainName(reader.readString());
               break;
            default:
               reader.skip(tag);
         }
      }

      return uuid == null
         ? null
         : new ApolloTeamMessageParser.Member(
            uuid,
            name,
            location == null ? "" : location.world,
            location == null ? Double.NaN : location.x,
            location == null ? Double.NaN : location.y,
            location == null ? Double.NaN : location.z,
            0xFF000000 | color & 16777215
         );
   }

   private static UUID parseUuid(byte[] payload) throws IOException {
      ApolloTeamMessageParser.Reader reader = new ApolloTeamMessageParser.Reader(payload);
      long high = 0L;
      long low = 0L;

      while (reader.hasRemaining()) {
         int tag = reader.readTag();
         switch (tag) {
            case 8:
               high = reader.readVarint64();
               break;
            case 9:
               high = reader.readFixed64();
               break;
            case 10:
            case 11:
            case 12:
            case 13:
            case 14:
            case 15:
            default:
               reader.skip(tag);
               break;
            case 16:
               low = reader.readVarint64();
               break;
            case 17:
               low = reader.readFixed64();
         }
      }

      return new UUID(high, low);
   }

   private static ApolloTeamMessageParser.Location parseLocation(byte[] payload) throws IOException {
      ApolloTeamMessageParser.Reader reader = new ApolloTeamMessageParser.Reader(payload);
      String world = "";
      double x = 0.0;
      double y = 0.0;
      double z = 0.0;

      while (reader.hasRemaining()) {
         int tag = reader.readTag();
         switch (tag) {
            case 10:
               world = reader.readString();
               break;
            case 17:
               x = reader.readDouble();
               break;
            case 25:
               y = reader.readDouble();
               break;
            case 33:
               z = reader.readDouble();
               break;
            default:
               reader.skip(tag);
         }
      }

      return new ApolloTeamMessageParser.Location(world, x, y, z);
   }

   private static int parseColor(byte[] payload) throws IOException {
      ApolloTeamMessageParser.Reader reader = new ApolloTeamMessageParser.Reader(payload);
      int color = 16777215;

      while (reader.hasRemaining()) {
         int tag = reader.readTag();
         if (tag == 8) {
            color = (int)reader.readVarint64();
         } else {
            reader.skip(tag);
         }
      }

      return color;
   }

   static String plainName(String source) {
      if (source != null && !source.isBlank()) {
         try {
            StringBuilder output = new StringBuilder();
            appendComponentText(JsonParser.parseString(source), output);
            return output.isEmpty() ? source : output.toString();
         } catch (RuntimeException ignored) {
            return source;
         }
      } else {
         return "";
      }
   }

   private static void appendComponentText(JsonElement element, StringBuilder output) {
      if (element != null && !element.isJsonNull()) {
         if (element.isJsonPrimitive()) {
            output.append(element.getAsString());
         } else if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
               appendComponentText(child, output);
            }
         } else {
            JsonObject object = element.getAsJsonObject();
            if (object.has("text")) {
               appendComponentText(object.get("text"), output);
            }

            JsonArray extra = object.has("extra") && object.get("extra").isJsonArray() ? object.getAsJsonArray("extra") : null;
            if (extra != null) {
               appendComponentText(extra, output);
            }
         }
      }
   }

   public enum Ignored implements ApolloTeamMessageParser.Message {
      INSTANCE;
   }

   private record Location(String world, double x, double y, double z) {
   }

   public record Member(UUID uuid, String name, String world, double x, double y, double z, int color) {
      public boolean hasLocation() {
         return Double.isFinite(this.x) && Double.isFinite(this.y) && Double.isFinite(this.z);
      }
   }

   public sealed interface Message permits ApolloTeamMessageParser.Update, ApolloTeamMessageParser.Reset, ApolloTeamMessageParser.Ignored {
   }

   private static final class Reader {
      private final byte[] data;
      private int position;

      private Reader(byte[] data) {
         this.data = data;
      }

      private boolean hasRemaining() {
         return this.position < this.data.length;
      }

      private int readTag() throws IOException {
         int tag = (int)this.readVarint64();
         if (tag == 0) {
            throw new IOException("Invalid protobuf tag");
         } else {
            return tag;
         }
      }

      private long readVarint64() throws IOException {
         long result = 0L;

         for (int shift = 0; shift < 64; shift += 7) {
            this.require(1);
            int currentByte = this.data[this.position++] & 255;
            result |= (long)(currentByte & 127) << shift;
            if ((currentByte & 128) == 0) {
               return result;
            }
         }

         throw new IOException("Malformed protobuf varint");
      }

      private byte[] readBytes() throws IOException {
         long rawLength = this.readVarint64();
         if (rawLength >= 0L && rawLength <= 2147483647L) {
            int length = (int)rawLength;
            this.require(length);
            byte[] bytes = new byte[length];
            System.arraycopy(this.data, this.position, bytes, 0, length);
            this.position += length;
            return bytes;
         } else {
            throw new IOException("Invalid protobuf length");
         }
      }

      private String readString() throws IOException {
         return new String(this.readBytes(), StandardCharsets.UTF_8);
      }

      private double readDouble() throws IOException {
         return Double.longBitsToDouble(this.readFixed64());
      }

      private long readFixed64() throws IOException {
         this.require(8);
         long bits = 0L;

         for (int index = 0; index < 8; index++) {
            bits |= (long)(this.data[this.position++] & 0xFF) << index * 8;
         }

         return bits;
      }

      private void skip(int tag) throws IOException {
         switch (tag & 7) {
            case 0:
               this.readVarint64();
               break;
            case 1:
               this.advance(8);
               break;
            case 2:
               long length = this.readVarint64();
               if (length < 0L || length > 2147483647L) {
                  throw new IOException("Invalid protobuf length");
               }

               this.advance((int)length);
               break;
            case 3:
            case 4:
            default:
               throw new IOException("Unsupported protobuf wire type " + (tag & 7));
            case 5:
               this.advance(4);
         }
      }

      private void advance(int count) throws IOException {
         this.require(count);
         this.position += count;
      }

      private void require(int count) throws IOException {
         if (count < 0 || count > this.data.length - this.position) {
            throw new IOException("Truncated protobuf payload");
         }
      }
   }

   public enum Reset implements ApolloTeamMessageParser.Message {
      INSTANCE;
   }

   public record Update(List<ApolloTeamMessageParser.Member> members) implements ApolloTeamMessageParser.Message {
   }
}

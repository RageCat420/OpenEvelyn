package Evelyn.client.mod.music;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LrcParser {
   private static final Pattern TAG = Pattern.compile("\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?]");

   private LrcParser() {
   }

   public static List<LrcLine> parse(String text) {
      if (text == null || text.isBlank()) {
         return List.of();
      }

      List<LrcLine> lines = new ArrayList<>();
      for (String raw : text.split("\\r?\\n")) {
         if (raw == null) {
            continue;
         }

         String line = raw.trim();
         if (line.isEmpty()) {
            continue;
         }

         Matcher matcher = TAG.matcher(line);
         int textStart = 0;
         List<Long> timestamps = new ArrayList<>();
         while (matcher.find()) {
            textStart = matcher.end();
            int minutes = Integer.parseInt(matcher.group(1));
            int seconds = Integer.parseInt(matcher.group(2));
            String fraction = matcher.group(3);
            int millis = 0;
            if (fraction != null && !fraction.isEmpty()) {
               if (fraction.length() == 1) {
                  millis = Integer.parseInt(fraction) * 100;
               } else if (fraction.length() == 2) {
                  millis = Integer.parseInt(fraction) * 10;
               } else {
                  millis = Integer.parseInt(fraction.substring(0, 3));
               }
            }
            timestamps.add(minutes * 60000L + seconds * 1000L + millis);
         }

         if (!timestamps.isEmpty()) {
            String content = textStart < line.length() ? line.substring(textStart).trim() : "";
            if (content.isEmpty()) {
               content = " ";
            }

            for (long timestamp : timestamps) {
               lines.add(new LrcLine(timestamp, content));
            }
         }
      }

      lines.sort(Comparator.comparingLong(LrcLine::timeMs));
      return lines;
   }

   public static int findLineIndex(List<LrcLine> lines, long timeMs) {
      if (lines == null || lines.isEmpty()) {
         return -1;
      }

      int low = 0;
      int high = lines.size() - 1;
      int answer = -1;
      while (low <= high) {
         int mid = low + high >>> 1;
         long time = lines.get(mid).timeMs();
         if (time <= timeMs) {
            answer = mid;
            low = mid + 1;
         } else {
            high = mid - 1;
         }
      }
      return answer;
   }
}

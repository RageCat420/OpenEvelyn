package Evelyn.client.mod.commands.impl;

import Evelyn.client.core.Manager;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.commands.Command;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class AiCommand extends Command {
   private static final int TIMEOUT_MS = 30000;
   private static final int MSG_ID = 10600670;
   private static final int SEND_ROUNDS = 5;
   private static final Deque<String[]> history = new ArrayDeque<>();
   private static final String HISTORY_FILE = "ai-history.json";

   public AiCommand() {
      super("ai", "<消息> | clear");
      loadHistory();
   }

   @Override
   public void runCommand(String[] parameters) {
      if (parameters.length == 0 || parameters.length == 1 && parameters[0].equalsIgnoreCase("clear")) {
         if (parameters.length == 0) {
            this.sendUsage();
         } else if (parameters.length == 1 && parameters[0].equalsIgnoreCase("clear")) {
            synchronized (history) {
               history.clear();
            }

            saveHistory();
            this.sendChatMessage("§7[§dAI§7] §a对话历史已清除");
         } else {
            String message = String.join(" ", parameters);
            CommandManager.sendMessageId("§7[§dAI§7] §8思考中...", 10600670);
            String token = "token";
            String hwid = "hwid";
            if (token != null && !token.isEmpty()) {
               String historyJson = buildRecentHistoryJson(5);
               Thread t = new Thread(
                  () -> {
                     try {
                        String body = "{\"token\":\""
                           + esc(token)
                           + "\",\"hwid\":\""
                           + esc(hwid)
                           + "\",\"message\":\""
                           + esc(message)
                           + "\",\"history\":"
                           + historyJson
                           + "}";
                        String url = "https://52.175.50.86/api/index.php?route=/ai-chat";
                        HttpURLConnection conn = (HttpURLConnection)URI.create(url).toURL().openConnection();
                        conn.setRequestMethod("POST");
                        conn.setConnectTimeout(30000);
                        conn.setReadTimeout(30000);
                        conn.setDoOutput(true);
                        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                        conn.setFixedLengthStreamingMode(bytes.length);

                        try (OutputStream out = conn.getOutputStream()) {
                           out.write(bytes);
                        }

                        int code = conn.getResponseCode();
                        InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
                        String resp = in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8);
                        conn.disconnect();
                        if (code == 200) {
                           String reply = extractString(resp, "reply");
                           if (reply != null && !reply.isEmpty()) {
                              synchronized (history) {
                                 history.addLast(new String[]{"user", message});
                                 history.addLast(new String[]{"assistant", reply});
                                 List<String[]> compacted = compactHistory(new ArrayList<>(history));
                                 history.clear();

                                 for (String[] entry : compacted) {
                                    history.addLast(entry);
                                 }
                              }

                              saveHistory();
                              CommandManager.sendMessageId("§7[§dAI§7] §f" + reply, 10600670);
                           } else {
                              CommandManager.sendMessageId("§7[§dAI§7] §c返回内容为空", 10600670);
                           }
                        } else {
                           String err = extractString(resp, "error");
                           CommandManager.sendMessageId("§7[§dAI§7] §c" + (err != null ? err : "HTTP " + code), 10600670);
                        }
                     } catch (Exception e) {
                        CommandManager.sendMessageId("§7[§dAI§7] §c请求失败: " + e.getMessage(), 10600670);
                     }
                  },
                  "FlowerClient-AiCommand"
               );
               t.setDaemon(true);
               t.start();
            } else {
               CommandManager.sendMessageId("§7[§dAI§7] §c请先登录", 10600670);
            }
         }
      } else {
         this.sendChatMessage("§7[§dAI§7] §e离线版本已停用在线 AI 服务");
      }
   }

   private static void saveHistory() {
      try {
         File file = Manager.getFile("ai-history.json");
         List<String[]> snapshot;
         synchronized (history) {
            snapshot = new ArrayList<>(history);
         }

         StringBuilder sb = new StringBuilder("[\n");

         for (int i = 0; i < snapshot.size(); i++) {
            String[] e = snapshot.get(i);
            sb.append("  {\"role\":\"").append(esc(e[0])).append("\",\"content\":\"").append(esc(e[1])).append("\"}");
            if (i < snapshot.size() - 1) {
               sb.append(',');
            }

            sb.append('\n');
         }

         sb.append(']');
         Files.writeString(file.toPath(), sb.toString(), StandardCharsets.UTF_8);
      } catch (Exception error) {
      }
   }

   private static void loadHistory() {
      try {
         File file = Manager.getFile("ai-history.json");
         if (!file.exists()) {
            return;
         }

         String raw = Files.readString(file.toPath(), StandardCharsets.UTF_8).trim();
         if (raw.isEmpty() || raw.charAt(0) != '[') {
            return;
         }

         List<String[]> loaded = parseHistoryJson(raw);
         synchronized (history) {
            history.clear();

            for (String[] e : compactHistory(loaded)) {
               history.addLast(e);
            }
         }
      } catch (Exception error) {
      }
   }

   private static List<String[]> parseHistoryJson(String json) {
      List<String[]> result = new ArrayList<>();
      int i = 0;

      while (i < json.length()) {
         int objStart = json.indexOf(123, i);
         if (objStart < 0) {
            break;
         }

         int objEnd = json.indexOf(125, objStart);
         if (objEnd < 0) {
            break;
         }

         String obj = json.substring(objStart, objEnd + 1);
         String role = extractString(obj, "role");
         String content = extractString(obj, "content");
         if (role != null && content != null && (role.equals("user") || role.equals("assistant"))) {
            result.add(new String[]{role, content});
         }

         i = objEnd + 1;
      }

      return result;
   }

   private static synchronized String buildRecentHistoryJson(int rounds) {
      List<String[]> all = compactHistory(new ArrayList<>(history));
      int start = Math.max(0, all.size() - rounds * 2);
      StringBuilder sb = new StringBuilder("[");

      for (int i = start; i < all.size(); i++) {
         if (i > start) {
            sb.append(',');
         }

         String[] e = all.get(i);
         sb.append("{\"role\":\"").append(esc(e[0])).append("\",\"content\":\"").append(esc(e[1])).append("\"}");
      }

      return sb.append(']').toString();
   }

   private static List<String[]> compactHistory(List<String[]> input) {
      List<String[]> output = new ArrayList<>();
      String lastAssistantKey = "";

      for (String[] entry : input) {
         if (entry != null && entry.length >= 2) {
            String role = entry[0];
            String content = entry[1];
            if (role != null && content != null && !content.isBlank() && (role.equals("user") || role.equals("assistant"))) {
               if (role.equals("assistant")) {
                  String key = normalizeForRepeatCheck(content);
                  if (!key.isEmpty() && key.equals(lastAssistantKey)) {
                     continue;
                  }

                  lastAssistantKey = key;
               }

               output.add(new String[]{role, content});
            }
         }
      }

      return output;
   }

   private static String normalizeForRepeatCheck(String text) {
      return text == null ? "" : text.replaceAll("\\s+", " ").trim();
   }

   private static String extractString(String json, String key) {
      if (json != null && key != null) {
         String marker = "\"" + key + "\"";
         int idx = json.indexOf(marker);
         if (idx < 0) {
            return null;
         }

         int colon = json.indexOf(58, idx + marker.length());
         if (colon < 0) {
            return null;
         }

         int start = json.indexOf(34, colon + 1);
         if (start < 0) {
            return null;
         }

         StringBuilder result = new StringBuilder();
         boolean escaped = false;

         for (int i = start + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escaped) {
               switch (c) {
                  case 'n':
                     result.append('\n');
                     break;
                  case 'r':
                     result.append('\r');
                     break;
                  case 't':
                     result.append('\t');
                     break;
                  default:
                     result.append(c);
               }

               escaped = false;
            } else if (c == '\\') {
               escaped = true;
            } else {
               if (c == '"') {
                  break;
               }

               result.append(c);
            }
         }

         return result.toString();
      } else {
         return null;
      }
   }

   private static String esc(String s) {
      return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
   }

   @Override
   public String[] getAutocorrect(int count, List<String> separated) {
      return null;
   }
}

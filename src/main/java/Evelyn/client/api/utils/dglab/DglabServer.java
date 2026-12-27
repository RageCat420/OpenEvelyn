package Evelyn.client.api.utils.dglab;

import com.google.gson.JsonObject;
import java.net.InetSocketAddress;
import java.util.Timer;
import java.util.TimerTask;
import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

public class DglabServer extends WebSocketServer {
   private boolean isConnected = false;
   private WebSocket client;
   private Timer heartbeatTimer;
   private final String clientId = "1234-123456789-12345-12345-00";
   private final String targetId = "targetId";

   public DglabServer(InetSocketAddress address) {
      super(address);
   }

   public void onOpen(WebSocket conn, ClientHandshake handshake) {
      if (!this.isConnected) {
         this.isConnected = true;
         this.client = conn;
         this.sendJson("bind", "200");
         this.heartbeatTimer = new Timer();
         this.heartbeatTimer.schedule(new TimerTask() {
            @Override
            public void run() {
               if (DglabServer.this.isConnected && DglabServer.this.client != null) {
                  DglabServer.this.sendJson("heartbeat", "200");
               }
            }
         }, 0L, 60000L);
      } else {
         conn.send("{\"type\":\"error\",\"message\":\"400\"}");
      }
   }

   public void onClose(WebSocket conn, int code, String reason, boolean remote) {
      if (conn != null && conn.equals(this.client)) {
         this.isConnected = false;
         this.client = null;
         if (this.heartbeatTimer != null) {
            this.heartbeatTimer.cancel();
            this.heartbeatTimer = null;
         }
      }
   }

   public void onMessage(WebSocket conn, String message) {
      if (message.contains("\"type\":\"bind\"") && message.contains("DGLAB")) {
         this.sendJson("bind", "200");
      }
   }

   public void onError(WebSocket conn, Exception ex) {
      if (!ex.getMessage().contains("Interrupted")) {
         ex.printStackTrace();
      }
   }

   public void onStart() {
      System.out.println("[BetterHurt] 郊狼 WebSocket Server 已启动，端口: " + this.getPort());
   }

   public void sendStrength(int channel, int strength) {
      if (this.isConnected && this.client != null) {
         String msg = "strength-" + channel + "+2+" + strength;
         this.sendJson("msg", msg);
      }
   }

   public void sendWaveform(int channel, String waveformHex) {
      if (this.isConnected && this.client != null) {
         this.sendJson("msg", "clear-" + channel);
         String prefix = channel == 1 ? "pulse-A:[" : "pulse-B:[";
         this.sendJson("msg", prefix + waveformHex + "]");
      }
   }

   public boolean isConnected() {
      return this.isConnected;
   }

   private void sendJson(String type, String message) {
      if (this.client != null && this.client.isOpen()) {
         JsonObject json = new JsonObject();
         json.addProperty("type", type);
         json.addProperty("clientId", "1234-123456789-12345-12345-00");
         json.addProperty("targetId", "targetId");
         json.addProperty("message", message);
         this.client.send(json.toString());
      }
   }
}

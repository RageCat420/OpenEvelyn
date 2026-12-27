package Evelyn.client.proxy;

import Evelyn.client.FlowerClient;
import Evelyn.client.core.impl.CommandManager;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;

public final class ProxyManager {
   private static final String RES_BASE = "assets/flower/zenithproxy/";
   private static final String[] TEMPLATE_FILES = new String[]{"launch.bat", "launcher-py.zip", "requirements.txt", "launch_config.json", "config.json"};
   private static boolean enabled = true;
   private static String targetHost = "2b2t.xin";
   private static int targetPort = 25565;
   private static int listenPort = 25565;
   private static String zenithDirCfg = "";
   private static String launchCommand = "launch.bat";
   private static boolean configLoaded = false;
   private static volatile ProxyManager.State state = ProxyManager.State.STOPPED;
   private static volatile String loginUrl = "";
   private static volatile String loginCode = "";
   private static volatile Process proc;
   private static volatile boolean starting = false;
   private static volatile boolean watcherUp = false;
   private static volatile boolean directOnce = false;

   private ProxyManager() {
   }

   public static void requestDirectConnect() {
      directOnce = true;
   }

   public static boolean consumeDirectOnce() {
      if (directOnce) {
         directOnce = false;
         return true;
      } else {
         return false;
      }
   }

   public static boolean isProxiedTarget(String host, int port) {
      loadConfigOnce();
      return enabled && host != null && host.equalsIgnoreCase(targetHost) && port == targetPort;
   }

   public static String redirectIfProxied(String host, int port) {
      if (!isProxiedTarget(host, port)) {
         return host + ":" + port;
      } else {
         return !isReady() ? host + ":" + port : "localhost:" + listenPort;
      }
   }

   public static boolean isReady() {
      return state == ProxyManager.State.READY && isPortOpen(listenPort);
   }

   public static ProxyManager.State getState() {
      return state;
   }

   public static String getLoginUrl() {
      return loginUrl;
   }

   public static String getLoginCode() {
      return loginCode;
   }

   public static int getListenPort() {
      loadConfigOnce();
      return listenPort;
   }

   public static String getTargetHost() {
      loadConfigOnce();
      return targetHost;
   }

   public static int getTargetPort() {
      loadConfigOnce();
      return targetPort;
   }

   public static boolean isEnabled() {
      loadConfigOnce();
      return enabled;
   }

   public static void ensureStartedAsync() {
      loadConfigOnce();
      if (enabled) {
         if (state != ProxyManager.State.FAILED) {
            ensureWatcher();
            if (!starting) {
               if (!isPortOpen(listenPort)) {
                  starting = true;
                  FlowerClient.THREAD.execute(ProxyManager::startSequence);
               }
            }
         }
      }
   }

   public static synchronized void switchAccount() {
      stopProxy();
      starting = false;
      watcherUp = false;
      state = ProxyManager.State.STOPPED;
      loginUrl = "";
      loginCode = "";
      Path dir = installDir();
      String[] cacheFiles = new String[]{"mc_auth_cache.json", "MSAcache.json", "accounts.json"};

      for (String rel : cacheFiles) {
         Path f = dir.resolve(rel);

         try {
            if (Files.deleteIfExists(f)) {
               System.out.println("[ProxyManager] deleted auth cache: " + f);
            }
         } catch (IOException e) {
            System.err.println("[ProxyManager] failed to delete " + f + ": " + e.getMessage());
         }
      }
   }

   public static synchronized void stopProxy() {
      loadConfigOnce();
      Process p = proc;
      proc = null;
      starting = false;
      loginUrl = "";
      loginCode = "";
      state = ProxyManager.State.STOPPED;
      if (p != null && p.isAlive()) {
         long pid = p.pid();
         boolean isWindows = System.getProperty("os.name", "").toLowerCase().contains("win");
         boolean killedByWindows = false;
         if (isWindows) {
            try {
               killedByWindows = killWindowsTree(pid);
               waitForPortClose();
            } catch (Exception e) {
               System.err.println("[ProxyManager] taskkill failed, falling back: " + e.getMessage());
            }
         }

         if (!killedByWindows) {
            p.descendants().forEach(ProcessHandle::destroyForcibly);
            p.destroyForcibly();
         }

         if (isWindows && isPortOpen(listenPort)) {
            killWindowsZenithListeners();
            waitForPortClose();
         }
      } else {
         if (isWindows() && isPortOpen(listenPort)) {
            killWindowsZenithListeners();
            waitForPortClose();
         }
      }
   }

   private static void startSequence() {
      try {
         if (!isPortOpen(listenPort)) {
            setState(ProxyManager.State.INSTALLING);
            ensureInstalled();
            setState(ProxyManager.State.STARTING);
            launchProcess();
            return;
         }
      } catch (Exception e) {
         setState(ProxyManager.State.FAILED);
         log("§c代理启动失败: " + e.getMessage());
         System.err.println("[ProxyManager] start failed: " + e);
         return;
      } finally {
         starting = false;
      }
   }

   private static void ensureInstalled() throws IOException {
      Path dir = installDir();
      Files.createDirectories(dir);

      for (String name : TEMPLATE_FILES) {
         Path target = dir.resolve(name);
         boolean refresh = name.equals("launch.bat");
         if (!Files.exists(target) || refresh) {
            try (InputStream in = ProxyManager.class.getClassLoader().getResourceAsStream("assets/flower/zenithproxy/" + name)) {
               if (in == null) {
                  throw new IOException("bundled resource missing: assets/flower/zenithproxy/" + name);
               }

               if (refresh) {
                  Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
                  System.out.println("[ProxyManager] refreshed " + name + " -> " + target);
                  continue;
               }

               Files.copy(in, target);
            }

            System.out.println("[ProxyManager] extracted " + name + " -> " + target);
         }
      }
   }

   private static void launchProcess() throws IOException {
      Path dir = installDir();
      String cmd = launchCommand != null && !launchCommand.isBlank() ? launchCommand.trim() : "launch.bat";
      List<String> raw = new ArrayList<>();

      for (String part : cmd.split("\\s+")) {
         if (!part.isEmpty()) {
            raw.add(part);
         }
      }

      if (raw.isEmpty()) {
         throw new IOException("launchCommand is empty or invalid: " + launchCommand);
      }

      List<String> cmdList = new ArrayList<>();
      boolean isWindows = System.getProperty("os.name", "").toLowerCase().contains("win");
      String first = raw.get(0).toLowerCase();
      if (isWindows && (first.endsWith(".bat") || first.endsWith(".cmd"))) {
         cmdList.add("cmd");
         cmdList.add("/c");
      }

      cmdList.addAll(raw);
      Path logDir = dir.resolve("log");
      Files.createDirectories(logDir);
      Path launchLog = logDir.resolve("mod-launch.log");
      ProcessBuilder pb = new ProcessBuilder(cmdList);
      pb.directory(dir.toFile());
      pb.redirectErrorStream(true);
      pb.redirectOutput(launchLog.toFile());
      System.out.println("[ProxyManager] launching: " + String.join(" ", cmdList) + "  (cwd=" + dir + ")");
      proc = pb.start();
   }

   private static synchronized void ensureWatcher() {
      if (!watcherUp) {
         watcherUp = true;
         Thread t = new Thread(ProxyManager::watchLoop, "zenith-status-watch");
         t.setDaemon(true);
         t.start();
      }
   }

   private static void watchLoop() {
      while (true) {
         try {
            updateStateFromLogs();
         } catch (Exception error) {
         }

         try {
            Thread.sleep(1000L);
         } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
         }
      }
   }

   private static void updateStateFromLogs() {
      if (state != ProxyManager.State.STOPPED) {
         Path dir = installDir();
         String text = readTail(dir.resolve("log").resolve("mod-launch.log"), 65536);
         if (text.isEmpty()) {
            text = readTail(dir.resolve("log").resolve("latest.log"), 65536);
         }

         if (!text.isEmpty()) {
            ProxyManager.State newState = null;
            String url = null;
            String code = null;
            String connectedMarker = "Connected to " + targetHost;

            for (String line : text.split("\n")) {
               int li = line.indexOf("Login Here:");
               if (li >= 0) {
                  url = line.substring(li + "Login Here:".length()).trim();
                  newState = ProxyManager.State.LOGIN_REQUIRED;
               } else {
                  int ci = line.indexOf("Code:");
                  if (ci >= 0 && newState == ProxyManager.State.LOGIN_REQUIRED) {
                     code = line.substring(ci + "Code:".length()).trim();
                  } else if (line.contains(connectedMarker)) {
                     newState = ProxyManager.State.READY;
                  } else if (line.contains("Connecting to " + targetHost)) {
                     newState = ProxyManager.State.CONNECTING;
                  }
               }
            }

            if (url != null) {
               loginUrl = url;
            }

            if (code != null) {
               loginCode = code;
            }

            if (newState != null && newState != state) {
               setState(newState);
            }
         }
      }
   }

   private static synchronized void loadConfigOnce() {
      if (!configLoaded) {
         configLoaded = true;
         Path cfg = gameDir().resolve("flower").resolve("zenith.properties");

         try {
            if (Files.notExists(cfg)) {
               writeDefaultConfig(cfg);
            } else {
               Properties p = new Properties();

               try (InputStream in = Files.newInputStream(cfg)) {
                  p.load(in);
               }

               enabled = Boolean.parseBoolean(p.getProperty("enabled", "true").trim());
               targetHost = p.getProperty("targetHost", "2b2t.xin").trim();
               targetPort = parseInt(p.getProperty("targetPort", "25565"), 25565);
               listenPort = parseInt(p.getProperty("listenPort", "25565"), 25565);
               zenithDirCfg = p.getProperty("zenithDir", "").trim();
               launchCommand = p.getProperty("launchCommand", "launch.bat").trim();
            }

            System.out
               .println(
                  "[ProxyManager] config: enabled=" + enabled + " target=" + targetHost + ":" + targetPort + " listen=" + listenPort + " dir=" + installDir()
               );
         } catch (IOException e) {
            System.err.println("[ProxyManager] config read failed: " + e.getMessage());
         }
      }
   }

   private static void writeDefaultConfig(Path cfg) throws IOException {
      Files.createDirectories(cfg.getParent());
      String content = "# ── ZenithProxy session-persistence (auto-managed) ───────────────\n# The mod bundles & launches ZenithProxy for you; you only need to\n# complete the one-time browser login with your own account.\n\nenabled=true\n\n# Server tunnelled through ZenithProxy.\ntargetHost=2b2t.xin\ntargetPort=25565\n\n# Local port ZenithProxy listens on (matches bundled config.json).\nlistenPort=25565\n\n# Install dir. Blank = <gameDir>/zenithproxy (recommended).\nzenithDir=\n\n# Launch command (run inside the install dir).\nlaunchCommand=launch.bat\n";
      Files.writeString(cfg, content);
   }

   private static Path gameDir() {
      return Minecraft.getInstance().gameDirectory.toPath();
   }

   private static Path installDir() {
      loadConfigOnce();
      return zenithDirCfg != null && !zenithDirCfg.isBlank() ? Path.of(zenithDirCfg) : gameDir().resolve("zenithproxy");
   }

   private static boolean isPortOpen(int port) {
      try (Socket s = new Socket()) {
         s.connect(new InetSocketAddress("127.0.0.1", port), 400);
         return true;
      } catch (IOException e) {
         return false;
      }
   }

   private static boolean isWindows() {
      return System.getProperty("os.name", "").toLowerCase().contains("win");
   }

   private static boolean killWindowsTree(long pid) {
      try {
         Process taskkill = new ProcessBuilder("taskkill", "/F", "/T", "/PID", String.valueOf(pid)).redirectErrorStream(true).start();
         boolean exited = taskkill.waitFor(5L, TimeUnit.SECONDS);
         return exited && taskkill.exitValue() == 0;
      } catch (Exception e) {
         System.err.println("[ProxyManager] taskkill failed for pid " + pid + ": " + e.getMessage());
         return false;
      }
   }

   private static void killWindowsZenithListeners() {
      Path dir = installDir().toAbsolutePath().normalize();

      for (Long pid : findWindowsListenPids(listenPort)) {
         if (pid != ProcessHandle.current().pid()) {
            if (isZenithProcess(pid, dir)) {
               killWindowsTree(pid);
            } else {
               System.err.println("[ProxyManager] skip listener pid " + pid + " because it does not look like " + dir);
            }
         }
      }
   }

   private static Set<Long> findWindowsListenPids(int port) {
      Set<Long> pids = new LinkedHashSet<>();
      String command = "Get-NetTCPConnection -LocalPort "
         + port
         + " -State Listen -ErrorAction SilentlyContinue | Select-Object -ExpandProperty OwningProcess -Unique";

      try {
         Process ps = new ProcessBuilder("powershell", "-NoProfile", "-Command", command).redirectErrorStream(true).start();

         String out;
         try (InputStream in = ps.getInputStream()) {
            out = new String(in.readAllBytes(), StandardCharsets.UTF_8);
         }

         ps.waitFor(5L, TimeUnit.SECONDS);

         for (String line : out.split("\\R")) {
            try {
               if (!line.isBlank()) {
                  pids.add(Long.parseLong(line.trim()));
               }
            } catch (NumberFormatException error) {
            }
         }
      } catch (Exception e) {
         System.err.println("[ProxyManager] failed to inspect listen port " + port + ": " + e.getMessage());
      }

      return pids;
   }

   private static boolean isZenithProcess(long pid, Path dir) {
      String command = "$p = Get-CimInstance Win32_Process -Filter \"ProcessId=" + pid + "\"; if ($p) { ($p.ExecutablePath + ' ' + $p.CommandLine) }";

      try {
         Process ps = new ProcessBuilder("powershell", "-NoProfile", "-Command", command).redirectErrorStream(true).start();

         String out;
         try (InputStream in = ps.getInputStream()) {
            out = new String(in.readAllBytes(), StandardCharsets.UTF_8);
         }

         ps.waitFor(5L, TimeUnit.SECONDS);
         String normalized = out.toLowerCase().replace('/', '\\');
         String dirText = dir.toString().toLowerCase().replace('/', '\\');
         return normalized.contains(dirText) || normalized.contains("launcher-py.zip") || normalized.contains("zenithproxy.jar");
      } catch (Exception e) {
         System.err.println("[ProxyManager] failed to inspect pid " + pid + ": " + e.getMessage());
         return false;
      }
   }

   private static void waitForPortClose() {
      for (int i = 0; i < 10; i++) {
         if (!isPortOpen(listenPort)) {
            return;
         }

         try {
            Thread.sleep(200L);
         } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
         }
      }
   }

   private static String readTail(Path file, int maxBytes) {
      try {
         if (Files.notExists(file)) {
            return "";
         }

         long size = Files.size(file);
         byte[] data;
         if (size <= maxBytes) {
            data = Files.readAllBytes(file);
         } else {
            data = new byte[maxBytes];

            try (SeekableByteChannel ch = Files.newByteChannel(file)) {
               ch.position(size - maxBytes);
               ByteBuffer buf = ByteBuffer.wrap(data);

               while (buf.hasRemaining() && ch.read(buf) > 0) {
               }
            }
         }

         return new String(data, StandardCharsets.UTF_8);
      } catch (IOException e) {
         return "";
      }
   }

   private static void setState(ProxyManager.State s) {
      state = s;
      switch (s) {
         case INSTALLING:
            log("§e正在安装排队代理组件…（首次较慢，需下载）");
            break;
         case STARTING:
            log("§e正在启动排队代理…");
            break;
         case LOGIN_REQUIRED:
            log("§b请在浏览器中登录你的正版账号以启用排队代理");
            break;
         case CONNECTING:
            log("§e排队代理正在连接 " + targetHost + " …");
            break;
         case READY:
            log("§a排队代理已就绪");
            break;
         case FAILED:
            log("§c排队代理启动失败，请查看 zenithproxy/log");
      }
   }

   private static void log(String msg) {
      try {
         CommandManager.sendMessage(msg);
      } catch (Throwable error) {
      }
   }

   private static int parseInt(String s, int def) {
      try {
         return Integer.parseInt(s.trim());
      } catch (NumberFormatException e) {
         return def;
      }
   }

   public enum State {
      STOPPED,
      INSTALLING,
      STARTING,
      LOGIN_REQUIRED,
      CONNECTING,
      READY,
      FAILED;
   }
}

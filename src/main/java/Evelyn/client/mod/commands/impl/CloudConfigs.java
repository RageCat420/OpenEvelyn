package Evelyn.client.mod.commands.impl;

/*import Evelyn.client.FlowerClient;
import Evelyn.client.chat.ConfigSchema;
import Evelyn.client.chat.OnlineProtocol;
import Evelyn.client.core.ConfigMigration;
import Evelyn.client.core.Manager;
import Evelyn.client.core.impl.ConfigManager;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.Fonts;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import Evelyn.visual.module.FlowerConfigKeys;
import Evelyn.visual.ui.hud.NewHudMenuBridge;
import com.google.gson.JsonObject;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;

final class CloudConfigs {
   private static final AtomicReference<Object> busy = new AtomicReference<>();
   private static volatile List<OnlineProtocol.CloudEntry> entries = List.of();
   private static volatile String entriesToken = "";
   private static final int MAX_RESPONSE = 16777216;

   private CloudConfigs() {
   }

   static String[] names(String var0) {
      return KeyAuth.isCachedAllowed() && entriesToken.equals(KeyAuth.getStoredToken())
         ? entries.stream().filter(var1 -> var1.type().equalsIgnoreCase(var0)).map(OnlineProtocol.CloudEntry::name).toArray(String[]::new)
         : new String[0];
   }

   static void run(String[] var0, Consumer<String> var1) {
      boolean var2 = var0[0].equalsIgnoreCase("list");
      if (var2 || var0.length >= 3 && Set.of("binds", "module", "all").contains(var0[1].toLowerCase(Locale.ROOT))) {
         String var3 = KeyAuth.getStoredToken();
         if (KeyAuth.isCachedAllowed() && var3 != null && !var3.isBlank()) {
            Object var4 = new Object();
            if (!busy.compareAndSet(null, var4)) {
               var1.accept("§7云参数请求正在处理中");
            } else {
               String var5 = var2 ? "" : var0[1].toLowerCase(Locale.ROOT);
               String var6 = var2 ? "" : String.join(" ", Arrays.copyOfRange(var0, 2, var0.length));
               if (var2 || !var6.isBlank() && var6.length() <= 256 && !var6.contains("/") && !var6.contains("\\") && !var6.matches(".*[\\p{Cntrl}].*")) {
                  var1.accept("§7正在读取网站云参数…");
                  Thread var7 = new Thread(
                     () -> {
                        try {
                           if (sameSession(var3)) {
                              URI var6x = UserNetwork.origin();
                              String var7x = var2 ? "/cloud-config" : "/cloud-config/" + var5 + "/" + var6;
                              JsonObject var8 = OnlineProtocol.request(
                                 var6x, OnlineProtocol.endpoint(var6x, var7x, Map.of("token", var3, "hwid", KeyAuth.getHwid())), null, 16777216, 8000
                              );
                              List<OnlineProtocol.CloudEntry> var9 = var2 ? OnlineProtocol.clouds(var8) : List.of();
                              String var10 = var2 ? "" : OnlineProtocol.cloudContent(var8);
                              Minecraft.getInstance()
                                 .execute(
                                    () -> {
                                       try {
                                          if (sameSession(var3)) {
                                             if (var2) {
                                                entries = var9;
                                                entriesToken = var3;
                                                if (var9.isEmpty()) {
                                                   var1.accept("§7没有可见的云参数");
                                                }

                                                for (OnlineProtocol.CloudEntry var9x : var9) {
                                                   String var10x = var9x.createdAt().length() >= 10 ? var9x.createdAt().substring(0, 10) : var9x.createdAt();
                                                   String var11 = var9x.remark().isBlank() ? "" : " §7备注：§f" + OnlineProtocol.clean(var9x.remark());
                                                   var1.accept(
                                                      "§b"
                                                         + OnlineProtocol.clean(var9x.name())
                                                         + " §7["
                                                         + var9x.type()
                                                         + "] · "
                                                         + OnlineProtocol.clean(var9x.uploader())
                                                         + " · "
                                                         + OnlineProtocol.clean(var10x)
                                                         + var11
                                                   );
                                                }

                                                return;
                                             } else {
                                                apply(var5, var10, var1);
                                                var1.accept("§a已加载云参数：" + OnlineProtocol.clean(var6));
                                                return;
                                             }
                                          }

                                          var1.accept("§e账号会话已改变，本次云参数结果已丢弃");
                                       } catch (Exception var15x) {
                                          var1.accept("§c云参数应用失败：" + safeError(var15x));
                                          return;
                                       } finally {
                                          busy.compareAndSet(var4, null);
                                       }
                                    }
                                 );
                              return;
                           }
                        } catch (Exception var14) {
                           Minecraft.getInstance().execute(() -> {
                              if (sameSession(var3)) {
                                 var1.accept("§c云参数请求失败：" + safeError(var14));
                              }
                           });
                           busy.compareAndSet(var4, null);
                           return;
                        } finally {
                           if (!sameSession(var3)) {
                              busy.compareAndSet(var4, null);
                           }
                        }
                     },
                     "Evelyn-Cloud-Parameters"
                  );
                  var7.setDaemon(true);
                  var7.start();
               } else {
                  busy.compareAndSet(var4, null);
                  var1.accept("§c云参数名称无效");
               }
            }
         } else {
            var1.accept("§c请先登录 Evelyn 网站账号");
         }
      } else {
         var1.accept("§c用法：load cloud <binds/module/all> <配置名称>；load list 查看云列表");
      }
   }

   private static boolean sameSession(String var0) {
      return KeyAuth.isCachedAllowed() && var0.equals(KeyAuth.getStoredToken());
   }

   private static String safeError(Exception var0) {
      String var1 = var0.getMessage();
      return var1 == null || !var1.matches("HTTP [0-9]{3}") && !Set.of("响应超过大小限制", "网络连接失败", "云参数内容无效或超过 2 MB", "备份失败").contains(var1)
         ? var0.getClass().getSimpleName()
         : var1;
   }

   private static void apply(String var0, String var1, Consumer<String> var2) throws Exception {
      if (!var1.isBlank() && var1.contains(":") && var1.getBytes(StandardCharsets.UTF_8).length <= 2097152) {
         String var3 = String.join("\n", ConfigMigration.compatible(Arrays.asList(var1.split("\\R", -1))));
         Map var4 = ConfigSchema.validate(var0, var3, schema());
         Path var5 = Manager.getFile("cfg").toPath();
         Files.createDirectories(var5.resolve("All"));
         String var6 = "before-cloud-" + UUID.randomUUID();
         Path var7 = var5.resolve("All").resolve(var6 + ".cfg");
         Path var8 = Files.createTempFile(var5, "cloud-", ".cfg");
         File var9 = ConfigManager.options;
         ConfigManager var10 = FlowerClient.CONFIG;
         boolean var11 = false;

         try {
            ConfigManager.options = var7.toFile();
            var10.save();
            if (!Files.isRegularFile(var7) || Files.size(var7) == 0L) {
               throw new IllegalStateException("备份失败");
            }

            var2.accept("§7加载前备份：" + var6 + "（load all <此名称> 可恢复）");
            String var12 = ConfigSchema.merge(Files.readString(var7, StandardCharsets.UTF_8), var4);
            Files.writeString(var8, var12, StandardCharsets.UTF_8);
            ConfigManager.options = var8.toFile();
            ConfigManager var13 = new ConfigManager();
            var11 = true;
            switch (var0) {
               case "binds":
                  var13.loadBinds();
                  break;
               case "module":
                  var13.loadModules();
                  break;
               case "all":
                  var13.load();
                  FlowerClient.CONFIG = var13;
                  break;
               default:
                  throw new IllegalArgumentException("参数类型无效");
            }
         } catch (Exception var25) {
            if (var11) {
               try {
                  ConfigManager.options = var7.toFile();
                  new ConfigManager().load();
                  FlowerClient.CONFIG = var10;
               } catch (Exception var24) {
                  var25.addSuppressed(var24);
               }
            }

            throw var25;
         } finally {
            ConfigManager.options = var9;

            try {
               Files.deleteIfExists(var8);
            } catch (IOException var23) {
               System.err.println("[Evelyn-Cloud] 临时参数文件暂时无法清理，当前参数将继续保存。");
            }
         }

         FlowerClient.save();
         if (Fonts.INSTANCE != null) {
            Fonts.INSTANCE.refresh();
         }
      } else {
         throw new IllegalArgumentException("云参数内容无效或超过 2 MB");
      }
   }

   private static Map<String, ConfigSchema.Rule> schema() {
      HashMap var0 = new HashMap();

      for (Module var2 : FlowerClient.MODULE.getModules()) {
         if (!(var2 instanceof NewHudMenuBridge)) {
            String var3 = FlowerConfigKeys.moduleKey(var2);

            for (Setting var5 : var2.getSettings()) {
               String var6 = var3 + "_" + FlowerConfigKeys.settingKey(var2, var5);
               if (var5 instanceof BindSetting) {
                  var0.put(var6, ConfigSchema.integer(ConfigSchema.Scope.BINDS, -9, 348));
                  var0.put(var6 + "_hold", ConfigSchema.bool(ConfigSchema.Scope.BINDS));
               } else if (var5 instanceof BooleanSetting) {
                  var0.put(var6, ConfigSchema.bool(ConfigSchema.Scope.MODULE));
               } else if (var5 instanceof SliderSetting var7) {
                  var0.put(var6, ConfigSchema.slider(var7.getMin(), var7.getMax()));
               } else if (!(var5 instanceof EnumSetting var8)) {
                  if (var5 instanceof ColorSetting var9) {
                     var0.put(var6, ConfigSchema.integer(ConfigSchema.Scope.MODULE, Integer.MIN_VALUE, Integer.MAX_VALUE));
                     var0.put(var6 + "Sync", ConfigSchema.bool(ConfigSchema.Scope.MODULE));
                     if (var9.injectBoolean) {
                        var0.put(var6 + "Boolean", ConfigSchema.bool(ConfigSchema.Scope.MODULE));
                     }
                  } else if (var5 instanceof StringSetting) {
                     var0.put(var6, ConfigSchema.string());
                  }
               } else {
                  ArrayList var10 = new ArrayList();

                  for (Enum var14 : (Enum[])var8.getDefaultValue().getDeclaringClass().getEnumConstants()) {
                     var10.add(var14.name());
                  }

                  var0.put(var6, ConfigSchema.enumeration(var10));
               }
            }

            var0.put(var3 + "_state", ConfigSchema.bool(ConfigSchema.Scope.MODULE));
            if (var2 instanceof HudElement) {
               var0.put(var3 + "_hudAnchor", ConfigSchema.integer(ConfigSchema.Scope.MODULE, Integer.MIN_VALUE, Integer.MAX_VALUE));
               var0.put(var3 + "_hudY", ConfigSchema.integer(ConfigSchema.Scope.MODULE, Integer.MIN_VALUE, Integer.MAX_VALUE));
               var0.put(var3 + "_hudAlign", ConfigSchema.enumeration(Arrays.stream(HudElement.AlignMode.values()).map(Enum::name).toList()));
            }
         }
      }

      return var0;
   }
}
*/
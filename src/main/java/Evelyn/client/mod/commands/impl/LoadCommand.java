package Evelyn.client.mod.commands.impl;

import Evelyn.client.FlowerClient;
import Evelyn.client.core.Manager;
import Evelyn.client.core.impl.ConfigManager;
import Evelyn.client.mod.commands.Command;
import Evelyn.client.mod.modules.impl.client.Fonts;
import java.io.File;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class LoadCommand extends Command {
    public LoadCommand() {
        super("load", "[binds/module/all/cloud/list/clone] <config>");
    }

    @Override
    public void runCommand(String[] array) {
        if (array.length == 0) {
            this.sendUsage();
        } else {
            String text3 = array[0].toLowerCase(Locale.ROOT);
            if (Set.of("list", "cloud", "clone").contains(text3)) {
            } else if (Set.of("binds", "module", "all").contains(text3) && array.length >= 2) {
                String text = String.join(" ", Arrays.copyOfRange(array, 1, array.length));

                String text2 = switch (text3) {
                    case "binds" -> "Binds";
                    case "module" -> "Modules";
                    default -> "All";
                };
                Path path = Manager.getFile("cfg" + File.separator + text2).toPath().toAbsolutePath().normalize();
                Path path2 = path.resolve(text + ".cfg").normalize();
                if (text.isBlank() || text.contains("/") || text.contains("\\") || !path2.startsWith(path)) {
                    this.sendChatMessage("§c参数名称无效");
                } else if (!path2.toFile().isFile()) {
                    this.sendChatMessage("§c本地参数不存在：" + text);
                } else {
                    File file = ConfigManager.options;

                    label119:
                    {
                        try {
                            ConfigManager.options = path2.toFile();
                            ConfigManager configManager = new ConfigManager();
                            switch (text3) {
                                case "binds":
                                    configManager.loadBinds();
                                    break label119;
                                case "module":
                                    configManager.loadModules();
                                    break label119;
                                case "all":
                                    configManager.load();
                                    FlowerClient.CONFIG = configManager;
                                default:
                                    break label119;
                            }
                        } catch (RuntimeException error) {
                            this.sendChatMessage("§c本地参数加载失败：" + error.getClass().getSimpleName());
                        } finally {
                            ConfigManager.options = file;
                        }

                        return;
                    }

                    FlowerClient.save();
                    if (!text3.equals("binds") && Fonts.INSTANCE != null) {
                        Fonts.INSTANCE.refresh();
                    }

                    this.sendChatMessage("§a已加载本地参数：" + text);
                }
            } else {
                this.sendUsage();
            }
        }
    }

    @Override
    public String[] getAutocorrect(int var1, List<String> list2) {
        if (var1 == 1) {
            return new String[]{"binds", "module", "all", "cloud", "list", "clone"};
        }

        if (var1 == 2 && list2.size() >= 2) {
            return switch (((String) list2.get(1)).toLowerCase(Locale.ROOT)) {
                case "binds" -> this.listConfigs("Binds");
                case "module" -> this.listConfigs("Modules");
                case "all" -> this.listConfigs("All");
                case "cloud", "clone" -> new String[]{"binds", "module", "all"};
                default -> null;
            };
        }
        return list2.toArray(new String[0]);
    }

   private String[] listConfigs(String text) {
      File file = Manager.getFile("cfg" + File.separator + text);
      String[] array = file.list((file2, var1x) -> var1x.endsWith(".cfg"));
      return array == null ? new String[0] : Arrays.stream(array).map(text2 -> text2.substring(0, text2.length() - 4)).sorted().toArray(String[]::new);
   }
}

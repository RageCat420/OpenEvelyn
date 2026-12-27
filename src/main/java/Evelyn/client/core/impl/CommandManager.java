package Evelyn.client.core.impl;

import Evelyn.api.interfaces.IChatHudHook;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.render.LegacyChatText;
import Evelyn.client.mod.commands.Command;
import Evelyn.client.mod.commands.impl.AiCommand;
import Evelyn.client.mod.commands.impl.AimCommand;
import Evelyn.client.mod.commands.impl.BindCommand;
import Evelyn.client.mod.commands.impl.BindsCommand;
import Evelyn.client.mod.commands.impl.ChatCommand;
import Evelyn.client.mod.commands.impl.ChatListCommand;
import Evelyn.client.mod.commands.impl.CleanerCommand;
import Evelyn.client.mod.commands.impl.ClipCommand;
import Evelyn.client.mod.commands.impl.ConstructionCommand;
import Evelyn.client.mod.commands.impl.EsuCommand;
import Evelyn.client.mod.commands.impl.FakePlayerCommand;
import Evelyn.client.mod.commands.impl.FastMoveatAiCommand;
import Evelyn.client.mod.commands.impl.FriendCommand;
import Evelyn.client.mod.commands.impl.GamemodeCommand;
import Evelyn.client.mod.commands.impl.GcCommand;
import Evelyn.client.mod.commands.impl.GotoCommand;
import Evelyn.client.mod.commands.impl.IrcCrashCommand;
import Evelyn.client.mod.commands.impl.IrcKickCommand;
import Evelyn.client.mod.commands.impl.KitCommand;
import Evelyn.client.mod.commands.impl.LoadCommand;
import Evelyn.client.mod.commands.impl.MapBuildCommand;
import Evelyn.client.mod.commands.impl.MiniMapCommand;
import Evelyn.client.mod.commands.impl.NetherFlyCommand;
import Evelyn.client.mod.commands.impl.PearlWhitelistCommand;
import Evelyn.client.mod.commands.impl.PeekCommand;
import Evelyn.client.mod.commands.impl.PingCommand;
import Evelyn.client.mod.commands.impl.PlayerListCommand;
import Evelyn.client.mod.commands.impl.PrefixCommand;
import Evelyn.client.mod.commands.impl.RejoinCommand;
import Evelyn.client.mod.commands.impl.ReloadCommand;
import Evelyn.client.mod.commands.impl.SaveCommand;
import Evelyn.client.mod.commands.impl.SexCommand;
import Evelyn.client.mod.commands.impl.SpearFixCommand;
import Evelyn.client.mod.commands.impl.TCommand;
import Evelyn.client.mod.commands.impl.TeleportCommand;
import Evelyn.client.mod.commands.impl.ToggleCommand;
import Evelyn.client.mod.commands.impl.TradeCommand;
import Evelyn.client.mod.commands.impl.XrayCommand;
import Evelyn.client.mod.commands.impl.ZenithCommand;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import java.util.HashMap;

public class CommandManager implements Wrapper {
   private final HashMap<String, Command> commands = new HashMap<>();

   public CommandManager() {
      this.init();
   }

   public void init() {
      this.registerCommand(new NetherFlyCommand());
      this.registerCommand(new AimCommand());
      this.registerCommand(new BindCommand());
      this.registerCommand(new BindsCommand());
      this.registerCommand(new CleanerCommand());
      this.registerCommand(new ClipCommand());
      this.registerCommand(new EsuCommand());
      this.registerCommand(new FakePlayerCommand());
      this.registerCommand(new FriendCommand());
      this.registerCommand(new PlayerListCommand(false));
      this.registerCommand(new PlayerListCommand(true));
      this.registerCommand(new XrayCommand());
      this.registerCommand(new GamemodeCommand());
      this.registerCommand(new KitCommand());
      this.registerCommand(new LoadCommand());
      this.registerCommand(new GotoCommand());
      this.registerCommand(new PingCommand());
      this.registerCommand(new PrefixCommand());
      this.registerCommand(new RejoinCommand());
      this.registerCommand(new ReloadCommand());
      this.registerCommand(new SaveCommand());
      this.registerCommand(new TeleportCommand());
      this.registerCommand(new TCommand());
      this.registerCommand(new ToggleCommand());
      this.registerCommand(new TradeCommand());
      this.registerCommand(new MiniMapCommand());
      this.registerCommand(new MapBuildCommand());
      this.registerCommand(new PeekCommand());
      this.registerCommand(new GcCommand());
      this.registerCommand(new PearlWhitelistCommand());
      this.registerCommand(new SpearFixCommand());
      this.registerCommand(new ChatCommand());
      this.registerCommand(new ChatListCommand());
      this.registerCommand(new IrcCrashCommand());
      this.registerCommand(new IrcKickCommand());
      this.registerCommand(new SexCommand());
      this.registerCommand(new ZenithCommand());
      this.registerCommand(new FastMoveatAiCommand());
      this.registerCommand(new AiCommand());
      this.registerCommand(new ConstructionCommand());
   }

   public static void sendMessage(String message) {
      mc.execute(() -> {
         if (!Module.nullCheck()) {
            if (ClientSetting.INSTANCE.messageStyle.getValue() == ClientSetting.Style.Earth) {
               mc.gui.getChat().addClientSystemMessage(LegacyChatText.parse(message));
            } else if (ClientSetting.INSTANCE.messageStyle.getValue() == ClientSetting.Style.Moon) {
               mc.gui.getChat().addClientSystemMessage(LegacyChatText.parse("§f[§b" + ClientSetting.INSTANCE.hackName.getValue() + "§f] " + message));
            } else {
               ((IChatHudHook)mc.gui.getChat()).alienClient$addMessage(LegacyChatText.parse(ClientSetting.INSTANCE.hackName.getValue() + "§f " + message));
            }
         }
      });
   }

   public static void sendMessageId(String message, int id) {
      mc.execute(
         () -> {
            if (!Module.nullCheck()) {
               if (ClientSetting.INSTANCE.messageStyle.getValue() == ClientSetting.Style.Earth) {
                  ((IChatHudHook)mc.gui.getChat()).alienClient$addMessage(LegacyChatText.parse(message), id);
               } else if (ClientSetting.INSTANCE.messageStyle.getValue() == ClientSetting.Style.Moon) {
                  ((IChatHudHook)mc.gui.getChat())
                     .alienClient$addMessage(LegacyChatText.parse("§f[§b" + ClientSetting.INSTANCE.hackName.getValue() + "§f] " + message), id);
               } else {
                  ((IChatHudHook)mc.gui.getChat())
                     .alienClient$addMessage(LegacyChatText.parse(ClientSetting.INSTANCE.hackName.getValue() + "§f " + message), id);
               }
            }
         }
      );
   }

   public static void sendChatMessageWidthIdNoSync(String message, int id) {
      mc.execute(() -> {
         if (!Module.nullCheck()) {
            ((IChatHudHook)mc.gui.getChat()).alienClient$addMessageOutSync(LegacyChatText.parse("§f" + message), id);
         }
      });
   }

   private void registerCommand(Command command) {
      this.commands.put(command.getName(), command);
   }

   public Command getCommandBySyntax(String string) {
      return this.commands.get(string);
   }

   public HashMap<String, Command> getCommands() {
      return this.commands;
   }

   public void command(String[] commandIn) {
      Command command = this.commands.get(commandIn[0].substring(FlowerClient.getPrefix().length()).toLowerCase());
      if (command == null) {
         sendMessage("§4Invalid Command!");
      } else {
         String[] parameterList = new String[commandIn.length - 1];
         System.arraycopy(commandIn, 1, parameterList, 0, commandIn.length - 1);
         if (parameterList.length == 1 && parameterList[0].equals("help")) {
            command.sendUsage();
            return;
         }

         command.runCommand(parameterList);
      }
   }
}

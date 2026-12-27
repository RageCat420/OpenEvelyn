package Evelyn.client.mod.commands;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.core.impl.CommandManager;
import java.util.List;
import java.util.Objects;

public abstract class Command implements Wrapper {
   protected final String name;
   protected final String syntax;

   public Command(String name, String syntax) {
      this.name = Objects.requireNonNull(name);
      this.syntax = Objects.requireNonNull(syntax);
   }

   public String getName() {
      return this.name;
   }

   public String getSyntax() {
      return this.syntax;
   }

   public abstract void runCommand(String[] array);

   public abstract String[] getAutocorrect(int count, List<String> list);

   public void sendUsage() {
      this.sendChatMessage("§4Parameter error §r" + FlowerClient.getPrefix() + this.getName() + " §7" + this.getSyntax());
   }

   public void sendChatMessage(String message) {
      CommandManager.sendMessage(message);
   }
}

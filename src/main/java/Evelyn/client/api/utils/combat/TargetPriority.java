package Evelyn.client.api.utils.combat;

import Evelyn.client.FlowerClient;
import Evelyn.client.mod.modules.impl.misc.Dog;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class TargetPriority {
   private TargetPriority() {
   }

   public static boolean isDog(Entity entity) {
      return Dog.INSTANCE != null
         && Dog.INSTANCE.isOn()
         && Dog.INSTANCE.priority.getValue()
         && entity instanceof Player player
         && FlowerClient.DOG != null
         && FlowerClient.DOG.contains(player.getGameProfile().name())
         && (FlowerClient.FRIEND == null || !FlowerClient.FRIEND.isFriend(player));
   }

   public static int rank(Entity entity) {
      return isDog(entity) ? 0 : 1;
   }

   public static int compare(Entity candidate, Entity current) {
      return current == null ? -1 : Integer.compare(rank(candidate), rank(current));
   }

   public static <T extends Entity> Comparator<T> comparator() {
      return Comparator.comparingInt(TargetPriority::rank);
   }

   public static <T extends Entity> List<T> ordered(Iterable<T> entities) {
      List<T> result = new ArrayList<>();
      entities.forEach(result::add);
      result.sort(comparator());
      return result;
   }
}

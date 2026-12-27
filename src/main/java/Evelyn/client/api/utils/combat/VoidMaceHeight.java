package Evelyn.client.api.utils.combat;

public final class VoidMaceHeight {
   private VoidMaceHeight() {
   }

   public static VoidMaceHeight.Decision pick(double var0, int var2, VoidMaceHeight.Server server, VoidMaceHeight.Page page) {
      double var5 = Math.max(
         0.0, 1.0 - Math.min(20, Math.max(0, var2)) * server.protectionPerLevel()
      );
      if (Double.isFinite(var0) && !(var0 <= 0.0)) {
         if (server.finisherHP() > 0.0 && var0 <= server.finisherHP()) {
            return new VoidMaceHeight.Decision(VoidMaceHeight.Branch.FINISH, 0.0, var5, Double.NaN, Double.NaN, true);
         }

         VoidMaceHeight.Branch branch;
         double var8;
         if (page.deepKill() && var0 >= Math.min(server.deepMinHP(), server.deepMaxHP()) && var0 <= Math.max(server.deepMinHP(), server.deepMaxHP())) {
            branch = VoidMaceHeight.Branch.DEEP_KILL;
            var8 = page.deepFall();
         } else if (page.lowHP() > 0.0 && var0 <= page.lowHP()) {
            branch = VoidMaceHeight.Branch.LOW_HP;
            var8 = page.lowHPFall();
         } else if (page.autoHeight()) {
            branch = VoidMaceHeight.Branch.AUTO;
            if (var5 <= 0.0 || server.damagePerBlock() <= 0.0) {
               return new VoidMaceHeight.Decision(branch, 0.0, var5, 0.0, var0, false);
            }

            var8 = ((var0 - server.keepHP()) / var5 - server.baseDamage()) / server.damagePerBlock();
         } else {
            branch = VoidMaceHeight.Branch.PAGE;
            var8 = page.deepFall();
         }

         var8 = Math.min(page.maxFall(), Math.max(server.minFall(), var8));
         double var10 = (server.baseDamage() + server.damagePerBlock() * var8) * var5;
         boolean var12 = Double.isFinite(var8) && Double.isFinite(var10) && var8 >= server.minFall();
         return new VoidMaceHeight.Decision(branch, var8, var5, var10, var0 - var10, var12);
      } else {
         return new VoidMaceHeight.Decision(VoidMaceHeight.Branch.PAGE, 0.0, var5, 0.0, var0, false);
      }
   }

   public enum Branch {
      FINISH,
      DEEP_KILL,
      LOW_HP,
      AUTO,
      PAGE;
   }

   public record Decision(VoidMaceHeight.Branch branch, double height, double multiplier, double predictedDamage, double remainingHP, boolean allowed) {
   }

   public record Page(boolean deepKill, double deepFall, boolean autoHeight, double lowHP, double lowHPFall, double maxFall) {
   }

   public record Server(
      double minFall, double keepHP, double baseDamage, double damagePerBlock, double protectionPerLevel, double finisherHP, double deepMinHP, double deepMaxHP
   ) {
   }
}

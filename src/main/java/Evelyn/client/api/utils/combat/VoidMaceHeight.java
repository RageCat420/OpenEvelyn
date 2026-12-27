package Evelyn.client.api.utils.combat;

public final class VoidMaceHeight {
   private VoidMaceHeight() {
   }

   public static VoidMaceHeight.Decision pick(double targetHp, int protectionLevel, VoidMaceHeight.Server server, VoidMaceHeight.Page page) {
      double multiplier = Math.max(
         0.0, 1.0 - Math.min(20, Math.max(0, protectionLevel)) * server.protectionPerLevel()
      );
      if (Double.isFinite(targetHp) && !(targetHp <= 0.0)) {
         if (server.finisherHP() > 0.0 && targetHp <= server.finisherHP()) {
            return new VoidMaceHeight.Decision(VoidMaceHeight.Branch.FINISH, 0.0, multiplier, Double.NaN, Double.NaN, true);
         }

         VoidMaceHeight.Branch branch;
         double height;
         if (page.deepKill() && targetHp >= Math.min(server.deepMinHP(), server.deepMaxHP()) && targetHp <= Math.max(server.deepMinHP(), server.deepMaxHP())) {
            branch = VoidMaceHeight.Branch.DEEP_KILL;
            height = page.deepFall();
         } else if (page.lowHP() > 0.0 && targetHp <= page.lowHP()) {
            branch = VoidMaceHeight.Branch.LOW_HP;
            height = page.lowHPFall();
         } else if (page.autoHeight()) {
            branch = VoidMaceHeight.Branch.AUTO;
            if (multiplier <= 0.0 || server.damagePerBlock() <= 0.0) {
               return new VoidMaceHeight.Decision(branch, 0.0, multiplier, 0.0, targetHp, false);
            }

            height = ((targetHp - server.keepHP()) / multiplier - server.baseDamage()) / server.damagePerBlock();
         } else {
            branch = VoidMaceHeight.Branch.PAGE;
            height = page.deepFall();
         }

         height = Math.min(page.maxFall(), Math.max(server.minFall(), height));
         double predictedDamage = (server.baseDamage() + server.damagePerBlock() * height) * multiplier;
         boolean finite = Double.isFinite(height) && Double.isFinite(predictedDamage) && height >= server.minFall();
         return new VoidMaceHeight.Decision(branch, height, multiplier, predictedDamage, targetHp - predictedDamage, finite);
      } else {
         return new VoidMaceHeight.Decision(VoidMaceHeight.Branch.PAGE, 0.0, multiplier, 0.0, targetHp, false);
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

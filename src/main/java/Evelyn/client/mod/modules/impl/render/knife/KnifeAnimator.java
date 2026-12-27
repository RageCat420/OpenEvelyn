package Evelyn.client.mod.modules.impl.render.knife;

import java.util.concurrent.ThreadLocalRandom;

final class KnifeAnimator {
   static final double SWAP = 0.4;
   private static final double COMBO = 0.6;
   private static final double RESUME = 30.0;
   private final KnifeWeapon weapon;
   private final float[] hands = new float[50];
   private final float[] oldHands = new float[50];
   private final float[] bones;
   private final float[] oldBones;
   private String clip = "";
   private double start;
   private double began;
   private double blend;
   private double seen = Double.NEGATIVE_INFINITY;
   private double slashed = Double.NEGATIVE_INFINITY;
   private double idleSince;
   private int combo;
   private double speed = 1.0;
   private String cutClip;
   private double cutStart;
   private double cutEnd;
   private int plays;
   private String leftClip = "";
   private double leftAt;
   private double leftWhen;
   private boolean sheathed;
   private boolean posed;

   KnifeAnimator(KnifeWeapon knifeWeapon) {
      this.weapon = knifeWeapon;
      this.bones = new float[knifeWeapon.mesh.bones * 10];
      this.oldBones = new float[this.bones.length];
   }

   void show(double var1, boolean var3, double var4) {
      if (this.sheathed != var3) {
         this.sheathed = var3;
         this.seen = Double.NEGATIVE_INFINITY;
      }

      if (var1 - this.seen > 0.4 || var1 < this.seen) {
         String text = this.name("equip");
         String text2 = this.name("equip_special");
         if (this.weapon.hands.has(text2) && ThreadLocalRandom.current().nextFloat() < this.weapon.specialDraw) {
            text = text2;
         }

         this.posed = false;
         this.combo = 0;
         this.slashed = Double.NEGATIVE_INFINITY;
         this.play(this.weapon.hands.has(text) ? text : this.name("idle"), var1, 0.0);
      }

      this.seen = var1;
      this.speed = var4;
      if (!this.idle() && this.elapsed(var1, var4) >= this.weapon.hands.seconds(this.clip)) {
         this.play(this.name("idle"), var1, 0.2);
      }
   }

   boolean slash(double var1, double var3) {
      return this.slash(var1, var3, 0.6);
   }

   boolean slash(double var1, double var3, double var5) {
      if (var1 - this.slashed < var3) {
         return false;
      }

      boolean var7 = this.slashing() || this.combo > 0 && this.idle() && var1 - this.idleSince < var5;
      this.combo = var7 ? this.combo + 1 : 1;
      if (!this.weapon.hands.has(this.name("attack" + this.combo))) {
         this.combo = 1;
      }

      this.slashed = var1;
      this.play(this.name("attack" + this.combo), var1, 0.06);
      return true;
   }

   boolean inspect(double var1) {
      String text = this.name("inspect");
      if (this.idle() && this.weapon.hands.has(text)) {
         this.play(text, var1, 0.2);
         return true;
      } else {
         return false;
      }
   }

   boolean inspectOn(double var1, double var3) {
      double var5 = var1 - this.leftWhen < 30.0 && this.leftClip.equals(this.name("inspect")) && this.leftAt < this.weapon.hands.seconds(this.leftClip) - 1.0
         ? this.leftAt
         : 0.0;
      if (!this.inspect(var1)) {
         return false;
      }

      this.start = var1 - var5 / var3;
      this.leftClip = "";
      return true;
   }

   void finish(double var1) {
      this.combo = this.weapon.hands.has(this.name("attack3")) ? 3 : (this.weapon.hands.has(this.name("attack2")) ? 2 : 1);
      this.slashed = var1;
      this.play(this.name("attack" + this.combo), var1, 0.06);
   }

   void stopInspect(double var1) {
      if (this.inspecting()) {
         this.play(this.name("idle"), var1, 0.15);
      }
   }

   boolean slashing() {
      return this.clip.contains("attack");
   }

   double sinceSlash(double var1) {
      return var1 - this.slashed;
   }

   String cutClip() {
      return this.cutClip;
   }

   double cutElapsed(double var1, double var3) {
      return (var1 - this.cutStart) * var3;
   }

   double cutUntil(double var1) {
      return (this.cutEnd - this.cutStart) * var1;
   }

   int plays() {
      return this.plays;
   }

   boolean inspecting() {
      return this.clip.contains("inspect");
   }

   boolean idle() {
      return this.clip.endsWith("idle");
   }

   double idleFor(double var1) {
      return this.idle() ? var1 - this.idleSince : 0.0;
   }

   String clip() {
      return this.clip;
   }

   double elapsed(double var1, double var3) {
      return Math.max(0.0, var1 - this.start) * var3;
   }

   float[] hands(double var1, double var3) {
      this.weapon.hands.sample(this.clip, this.elapsed(var1, var3), this.idle(), this.hands);
      this.ease(var1, this.oldHands, this.hands);
      this.posed = true;
      return this.hands;
   }

   float[] bones(double var1, double var3) {
      KnifeClips knifeClips = this.weapon.clips;
      if (knifeClips != null && knifeClips.bones == this.weapon.mesh.bones) {
         if (!knifeClips.sample(this.clip, this.elapsed(var1, var3), this.idle(), this.bones) && !knifeClips.sample("idle", 0.0, false, this.bones)) {
            return null;
         }

         this.ease(var1, this.oldBones, this.bones);
         return this.bones;
      } else {
         return null;
      }
   }

   private void ease(double var1, float[] array2, float[] array) {
      if (this.blend > 0.0 && var1 - this.began < this.blend) {
         float var5 = (float)((var1 - this.began) / this.blend);
         KnifeClips.mix(array2, 0, array, 0, var5 * var5 * (3.0F - 2.0F * var5), array, array.length / 10);
      }
   }

   private void play(String text, double var2, double var4) {
      if (this.posed) {
         System.arraycopy(this.hands, 0, this.oldHands, 0, this.hands.length);
         System.arraycopy(this.bones, 0, this.oldBones, 0, this.bones.length);
      }

      if (this.inspecting()) {
         this.leftClip = this.clip;
         this.leftAt = this.elapsed(var2, this.speed);
         this.leftWhen = var2;
      }

      if (this.slashing()) {
         this.cutClip = this.clip;
         this.cutStart = this.start;
         this.cutEnd = var2;
      }

      this.plays++;
      this.blend = this.posed ? var4 : 0.0;
      this.clip = text;
      this.start = var2;
      this.began = var2;
      this.idleSince = var2;
   }

   private String name(String text) {
      return this.sheathed && this.weapon.hands.has("sheathed_" + text) ? "sheathed_" + text : text;
   }
}

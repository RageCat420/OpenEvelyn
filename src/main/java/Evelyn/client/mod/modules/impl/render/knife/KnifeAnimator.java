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

   void show(double now, boolean isSheathed, double playbackSpeed) {
      if (this.sheathed != isSheathed) {
         this.sheathed = isSheathed;
         this.seen = Double.NEGATIVE_INFINITY;
      }

      if (now - this.seen > 0.4 || now < this.seen) {
         String text = this.name("equip");
         String text2 = this.name("equip_special");
         if (this.weapon.hands.has(text2) && ThreadLocalRandom.current().nextFloat() < this.weapon.specialDraw) {
            text = text2;
         }

         this.posed = false;
         this.combo = 0;
         this.slashed = Double.NEGATIVE_INFINITY;
         this.play(this.weapon.hands.has(text) ? text : this.name("idle"), now, 0.0);
      }

      this.seen = now;
      this.speed = playbackSpeed;
      if (!this.idle() && this.elapsed(now, playbackSpeed) >= this.weapon.hands.seconds(this.clip)) {
         this.play(this.name("idle"), now, 0.2);
      }
   }

   boolean slash(double now, double gap) {
      return this.slash(now, gap, 0.6);
   }

   boolean slash(double now, double gap, double comboWindow) {
      if (now - this.slashed < gap) {
         return false;
      }

      boolean chained = this.slashing() || this.combo > 0 && this.idle() && now - this.idleSince < comboWindow;
      this.combo = chained ? this.combo + 1 : 1;
      if (!this.weapon.hands.has(this.name("attack" + this.combo))) {
         this.combo = 1;
      }

      this.slashed = now;
      this.play(this.name("attack" + this.combo), now, 0.06);
      return true;
   }

   boolean inspect(double now) {
      String text = this.name("inspect");
      if (this.idle() && this.weapon.hands.has(text)) {
         this.play(text, now, 0.2);
         return true;
      } else {
         return false;
      }
   }

   boolean inspectOn(double now, double speed) {
      double resumeElapsed = now - this.leftWhen < 30.0 && this.leftClip.equals(this.name("inspect")) && this.leftAt < this.weapon.hands.seconds(this.leftClip) - 1.0
         ? this.leftAt
         : 0.0;
      if (!this.inspect(now)) {
         return false;
      }

      this.start = now - resumeElapsed / speed;
      this.leftClip = "";
      return true;
   }

   void finish(double now) {
      this.combo = this.weapon.hands.has(this.name("attack3")) ? 3 : (this.weapon.hands.has(this.name("attack2")) ? 2 : 1);
      this.slashed = now;
      this.play(this.name("attack" + this.combo), now, 0.06);
   }

   void stopInspect(double now) {
      if (this.inspecting()) {
         this.play(this.name("idle"), now, 0.15);
      }
   }

   boolean slashing() {
      return this.clip.contains("attack");
   }

   double sinceSlash(double now) {
      return now - this.slashed;
   }

   String cutClip() {
      return this.cutClip;
   }

   double cutElapsed(double now, double speed) {
      return (now - this.cutStart) * speed;
   }

   double cutUntil(double speed) {
      return (this.cutEnd - this.cutStart) * speed;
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

   double idleFor(double now) {
      return this.idle() ? now - this.idleSince : 0.0;
   }

   String clip() {
      return this.clip;
   }

   double elapsed(double now, double speed) {
      return Math.max(0.0, now - this.start) * speed;
   }

   float[] hands(double now, double speed) {
      this.weapon.hands.sample(this.clip, this.elapsed(now, speed), this.idle(), this.hands);
      this.ease(now, this.oldHands, this.hands);
      this.posed = true;
      return this.hands;
   }

   float[] bones(double now, double speed) {
      KnifeClips knifeClips = this.weapon.clips;
      if (knifeClips != null && knifeClips.bones == this.weapon.mesh.bones) {
         if (!knifeClips.sample(this.clip, this.elapsed(now, speed), this.idle(), this.bones) && !knifeClips.sample("idle", 0.0, false, this.bones)) {
            return null;
         }

         this.ease(now, this.oldBones, this.bones);
         return this.bones;
      } else {
         return null;
      }
   }

   private void ease(double now, float[] array2, float[] array) {
      if (this.blend > 0.0 && now - this.began < this.blend) {
         float progress = (float)((now - this.began) / this.blend);
         KnifeClips.mix(array2, 0, array, 0, progress * progress * (3.0F - 2.0F * progress), array, array.length / 10);
      }
   }

   private void play(String text, double now, double blendTime) {
      if (this.posed) {
         System.arraycopy(this.hands, 0, this.oldHands, 0, this.hands.length);
         System.arraycopy(this.bones, 0, this.oldBones, 0, this.bones.length);
      }

      if (this.inspecting()) {
         this.leftClip = this.clip;
         this.leftAt = this.elapsed(now, this.speed);
         this.leftWhen = now;
      }

      if (this.slashing()) {
         this.cutClip = this.clip;
         this.cutStart = this.start;
         this.cutEnd = now;
      }

      this.plays++;
      this.blend = this.posed ? blendTime : 0.0;
      this.clip = text;
      this.start = now;
      this.began = now;
      this.idleSince = now;
   }

   private String name(String text) {
      return this.sheathed && this.weapon.hands.has("sheathed_" + text) ? "sheathed_" + text : text;
   }
}

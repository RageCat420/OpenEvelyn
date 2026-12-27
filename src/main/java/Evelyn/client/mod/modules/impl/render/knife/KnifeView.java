package Evelyn.client.mod.modules.impl.render.knife;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class KnifeView {
   private static final double BLAST_GAP = 0.45;
   private final ExecutorService loader = Executors.newSingleThreadExecutor(KnifeView::thread);
   private final KnifeSounds sounds = new KnifeSounds();
   private volatile KnifeView.Loaded loaded;
   private volatile String problem;
   private volatile int serial;
   private String asked = "";
   private KnifeView.Loaded shown;
   private float lastSwing;
   private double nudged = Double.NEGATIVE_INFINITY;
   private double fought = Double.NEGATIVE_INFINITY;
   private KnifeDuel.Mood mood = KnifeDuel.Mood.Normal;
   private KnifeDuel.Mood moodBefore = KnifeDuel.Mood.Normal;
   private final KnifeTrail.World worldTrail = new KnifeTrail.World();
   public final KnifeDuel duel = new KnifeDuel();
   private boolean inspectAsked;
   private boolean passing;
   private final Map<Integer, KnifeBody> bodies = new HashMap<>();
   private volatile KnifeMotion motion;
   private boolean motionAsked;
   private double hidesOffhand = Double.NEGATIVE_INFINITY;

   private static Thread thread(Runnable action) {
      Thread thread2 = new Thread(action, "Evelyn knife loader");
      thread2.setDaemon(true);
      thread2.setPriority(1);
      return thread2;
   }

   public void reset() {
      this.asked = "";
      this.problem = null;
      this.inspectAsked = false;
      this.duel.clear();
      this.worldTrail.clear();
      this.motion = null;
      this.motionAsked = false;
      this.bodies.clear();
      if (this.shown != null) {
         this.sounds.stop();
         this.shown = null;
      }

      int newSerial = ++this.serial;
      this.loader.execute(() -> Minecraft.getInstance().execute(() -> this.replace(newSerial, null)));
   }

   public String takeProblem() {
      String text = this.problem;
      this.problem = null;
      return text;
   }

   public String showing() {
      KnifeView.Loaded loaded2 = this.loaded;
      return loaded2 == null ? null : loaded2.weapon.id;
   }

   public void inspect() {
      this.inspectAsked = true;
   }

   public void interrupt(double time) {
      this.fought = time;
      if (this.shown != null && (!this.passing || !this.duel.lately(time))) {
         this.shown.animator.stopInspect(time);
      }
   }

   public boolean resting(double time) {
      return this.shown != null && this.shown.animator.idleFor(time) > 0.1;
   }

   private void request(KnifeView.Options options, Path path) {
      boolean useShader = options.shader && KnifeShader.usable();
      String text = options.knife + "/" + options.texture + "/" + useShader;
      if (!text.equals(this.asked)) {
         this.asked = text;
         int newSerial = ++this.serial;
         this.loader.execute(() -> this.load(options, useShader, path, newSerial));
      }
   }

   private void load(KnifeView.Options options, boolean useShader, Path path, int generation) {
      if (generation == this.serial) {
         try (KnifePack knifePack = KnifePack.find(path)) {
            if (knifePack != null) {
               KnifeWeapon knifeWeapon = new KnifeWeapon(knifePack, options.knife, options.texture, useShader, generation);
               Minecraft.getInstance().execute(() -> this.replace(generation, new KnifeView.Loaded(knifeWeapon, new KnifeAnimator(knifeWeapon))));
            } else {
               this.problem = "没有找到素材包。请把 blockdelta-config-assets.zip 放进 " + KnifePack.home(path) + " ，再重新打开模块";
            }
         } catch (Exception | OutOfMemoryError error) {
            this.problem = "刀 " + options.knife + " 读取失败：" + error;
         }
      }
   }

   private void replace(int generation, KnifeView.Loaded loaded3) {
      if (generation != this.serial) {
         if (loaded3 != null) {
            loaded3.weapon.release();
         }
      } else {
         KnifeView.Loaded loaded2 = this.loaded;
         this.loaded = loaded3;
         if (loaded2 != null) {
            loaded2.weapon.release();
         }
      }
   }

   private void requestMotion() {
      if (!this.motionAsked) {
         this.motionAsked = true;
         Path path = Minecraft.getInstance().gameDirectory.toPath();
         this.loader.execute(() -> {
            try (KnifePack knifePack = KnifePack.find(path)) {
               if (knifePack != null && knifePack.has("player/motion.bin")) {
                  this.motion = new KnifeMotion(knifePack.data("player/motion.bin"));
               }
            } catch (Exception | OutOfMemoryError error) {
               this.problem = "身体动作读取失败：" + error;
            }
         });
      }
   }

   private KnifeView.Loaded step(KnifeView.Options options, float attackAnim, double time) {
      this.request(options, Minecraft.getInstance().gameDirectory.toPath());
      KnifeView.Loaded loaded2 = this.loaded;
      if (loaded2 == null) {
         return null;
      }

      if (loaded2 != this.shown) {
         this.shown = loaded2;
         this.sounds.stop();
      }

      KnifeAnimator knifeAnimator = loaded2.animator;
      knifeAnimator.show(time, options.sheathed && loaded2.weapon.hasSheath, options.speed);
      boolean swingStarted = attackAnim > 0.0F && (this.lastSwing <= 0.0F || attackAnim < this.lastSwing - 0.01F);
      this.lastSwing = attackAnim;
      this.fight(options, knifeAnimator, this.duel.swing(swingStarted, time), time);
      if ((this.inspectAsked || options.autoInspect > 0.0 && Math.min(knifeAnimator.idleFor(time), time - this.fought) > options.autoInspect) && knifeAnimator.inspect(time)) {
         this.passing = false;
      }

      this.inspectAsked = false;
      this.pass(knifeAnimator, options.speed, time);
      this.sounds.follow(loaded2.weapon, knifeAnimator, time, options.speed, options.volume);
      return loaded2;
   }

   private void pass(KnifeAnimator knifeAnimator, double speed, double time) {
      if (this.duel.occupied(time)) {
         if (knifeAnimator.idleFor(time) > 0.15 && knifeAnimator.inspectOn(time, speed)) {
            this.passing = true;
         }
      } else if (this.passing && !this.duel.lately(time)) {
         this.passing = false;
         knifeAnimator.stopInspect(time);
      }
   }

   private void fight(KnifeView.Options options, KnifeAnimator knifeAnimator, KnifeDuel.Swing swing, double time) {
      if (swing == KnifeDuel.Swing.Nudge) {
         this.interrupt(time);
         if (options.crystals == KnifeView.CrystalSwing.Nudge && time - this.nudged > 0.22) {
            this.nudged = time;
         }
      }

      if ((swing == KnifeDuel.Swing.Slash || swing == KnifeDuel.Swing.Nudge && options.crystals == KnifeView.CrystalSwing.Slash) && knifeAnimator.slash(time, options.gap)) {
         this.mood(KnifeDuel.Mood.Normal);
      }

      if (this.duel.takeBlast(time) && options.blasts && knifeAnimator.slash(time, Math.max(options.gap, 0.45 / options.speed))) {
         this.fought = time;
         this.mood(KnifeDuel.Mood.Normal);
      }

      KnifeDuel.Mood mood2 = this.duel.takeStrike();
      if (mood2 != null) {
         this.fought = time;
         if (knifeAnimator.slashing() && knifeAnimator.sinceSlash(time) < 0.35) {
            this.mood = mood2;
         } else {
            if (mood2 == KnifeDuel.Mood.Kill) {
               knifeAnimator.finish(time);
            } else {
               knifeAnimator.slash(time, 0.0, 4.0);
            }

            this.mood(mood2);
         }
      }
   }

   private void mood(KnifeDuel.Mood mood2) {
      this.moodBefore = this.mood;
      this.mood = mood2;
   }

   public boolean draw(
      KnifeView.Options options,
      AbstractClientPlayer player,
      float partialTick,
      InteractionHand interactionHand,
      float swing,
      boolean hasFoil,
      PoseStack poseStack,
      SubmitNodeCollector submitNodeCollector,
      int packedLight,
      double time
   ) {
      if (interactionHand == InteractionHand.OFF_HAND) {
         return time - this.hidesOffhand < 0.05;
      }

      KnifeView.Loaded loaded2 = this.step(options, swing, time);
      if (loaded2 != null && options.firstPerson) {
         KnifeWeapon knifeWeapon = loaded2.weapon;
         KnifeAnimator knifeAnimator = loaded2.animator;
         float[] array2 = knifeAnimator.hands(time, options.speed);
         knifeWeapon.mesh.pose(knifeAnimator.bones(time, options.speed));
         boolean leftHanded = player.getMainArm() == HumanoidArm.LEFT;
         Matrix4f matrix4f2 = new Matrix4f(poseStack.last().pose()).scale(leftHanded ? -1.0F : 1.0F, 1.0F, 1.0F).translate(options.x, options.y, options.z).scale(-1.0F, 1.0F, -1.0F);
         double nudgeProgress = (time - this.nudged) / 0.2;
         if (nudgeProgress >= 0.0 && nudgeProgress < 1.0) {
            float distance = (float)(Math.sin(Math.PI * Math.sqrt(nudgeProgress)) * (1.0 - nudgeProgress));
            matrix4f2.translate(0.0F, -0.008F * distance, 0.035F * distance).rotateX(0.055F * distance);
         }

         Quaternionf quaternionf = new Quaternionf()
            .rotationYXZ((180.0F - player.getViewYRot(partialTick)) * (float) (Math.PI / 180.0), -player.getViewXRot(partialTick) * (float) (Math.PI / 180.0), 0.0F);
         boolean isSlashing = knifeAnimator.slashing();
         KnifeRenderer.Light light = new KnifeRenderer.Light(packedLight, options.shine, hasFoil ? options.glint : 0.0F, true, quaternionf);
         Matrix4f matrix4f = new Matrix4f(matrix4f2).mul(KnifeClips.matrix(array2, 0)).scale(options.scale);
         KnifeRenderer.mesh(knifeWeapon.mesh, knifeWeapon, matrix4f, isSlashing, light, poseStack, submitNodeCollector);
         double clipElapsed = knifeAnimator.elapsed(time, options.speed);
         if (isSlashing) {
            KnifeTrail.near(options.trail, knifeWeapon, knifeAnimator.clip(), clipElapsed, clipElapsed, options.scale, this.mood, knifeAnimator.plays(), matrix4f2, poseStack, submitNodeCollector);
         }

         if (knifeAnimator.cutClip() != null) {
            KnifeTrail.near(
               options.trail,
               knifeWeapon,
               knifeAnimator.cutClip(),
               knifeAnimator.cutElapsed(time, options.speed),
               knifeAnimator.cutUntil(options.speed),
               options.scale,
               isSlashing ? this.moodBefore : this.mood,
               knifeAnimator.plays() - 1,
               matrix4f2,
               poseStack,
               submitNodeCollector
            );
         }

         for (KnifeWeapon.Prop prop : knifeWeapon.props) {
            double[] array = prop.times().get(knifeAnimator.clip());
            if (array != null && clipElapsed >= array[0] && clipElapsed <= array[1] && prop.clips().sample(knifeAnimator.clip(), clipElapsed, false, prop.pose())) {
               prop.mesh().pose(prop.pose());
               KnifeRenderer.mesh(prop.mesh(), knifeWeapon, matrix4f2, isSlashing, light, poseStack, submitNodeCollector);
            }
         }

         boolean empty = !player.getOffhandItem().isEmpty();
         boolean showLeftArm = options.leftArm == KnifeView.LeftArm.Always || options.leftArm == KnifeView.LeftArm.Auto && (!empty || knifeAnimator.inspecting());
         if (showLeftArm && empty && knifeAnimator.inspecting()) {
            this.hidesOffhand = time;
         }

         if (!player.isInvisible()) {
            KnifeRenderer.arm(player, !leftHanded, leftHanded, matrix4f2, KnifeClips.matrix(array2, 1), KnifeClips.matrix(array2, 3), options.armScale, poseStack, submitNodeCollector, packedLight);
            if (showLeftArm) {
               KnifeRenderer.arm(player, leftHanded, leftHanded, matrix4f2, KnifeClips.matrix(array2, 2), KnifeClips.matrix(array2, 4), options.armScale, poseStack, submitNodeCollector, packedLight);
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public KnifeStance stance(KnifeView.Options options, AbstractClientPlayer player, AvatarRenderState avatarRenderState, boolean isLocalPlayer, boolean holdsKnife, float attackAnim, double time) {
      boolean animateMoves = options.moves && (isLocalPlayer || options.others);
      boolean renderThirdPerson = isLocalPlayer && holdsKnife && options.thirdPerson;
      if (!animateMoves && !renderThirdPerson) {
         return null;
      }

      KnifeView.Loaded loaded2 = !renderThirdPerson ? null : (attackAnim < 0.0F ? this.loaded : this.step(options, attackAnim, time));
      this.requestMotion();
      KnifeMotion knifeMotion = this.motion;
      if (knifeMotion != null && (animateMoves || loaded2 != null) && KnifeBody.possible(player, avatarRenderState)) {
         if (this.bodies.size() > 200) {
            this.bodies.clear();
         }

         KnifeBody knifeBody = this.bodies.computeIfAbsent(player.getId(), integer -> new KnifeBody());
         KnifeBody.Action action = loaded2 == null ? null : new KnifeBody.Action(loaded2.weapon.id, loaded2.animator.clip(), loaded2.animator.elapsed(time, options.speed));
         return knifeBody.pose(knifeMotion, player, avatarRenderState, animateMoves, action, time);
      } else {
         return null;
      }
   }

   public void drawWorld(KnifeView.Options options, KnifeStance knifeStance, boolean hasFoil, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int packedLight, double time) {
      KnifeView.Loaded loaded2 = this.loaded;
      if (loaded2 != null) {
         KnifeWeapon knifeWeapon = loaded2.weapon;
         String text = loaded2.animator.clip();
         double clipElapsed = loaded2.animator.elapsed(time, options.speed);
         float[] array = null;
         if (knifeWeapon.worldClips != null && knifeWeapon.worldClips.bones == knifeWeapon.world.bones) {
            array = new float[knifeWeapon.world.bones * 10];
            if (!knifeWeapon.worldClips.sample(text, clipElapsed, loaded2.animator.idle(), array)
               && (!text.startsWith("sheathed_") || !knifeWeapon.worldClips.sample("sheathed_equip", 999.0, false, array))
               && !knifeWeapon.worldClips.sample("idle", 0.0, false, array)) {
               array = null;
            }
         }

         knifeWeapon.world.pose(array);
         Matrix4f matrix4f = new Matrix4f(poseStack.last().pose()).mul(knifeStance.knife).scale(options.scale);
         KnifeRenderer.mesh(
            knifeWeapon.world,
            knifeWeapon,
            matrix4f,
            text.contains("attack"),
            new KnifeRenderer.Light(packedLight, options.shine, hasFoil ? options.glint : 0.0F, false, new Quaternionf()),
            poseStack,
            submitNodeCollector
         );
         this.worldTrail.draw(options.trail, knifeWeapon, matrix4f, text.contains("attack"), this.mood, time, poseStack, submitNodeCollector);
      }
   }

   public enum CrystalSwing {
      Nudge,
      None,
      Slash;
   }

   public enum LeftArm {
      Auto,
      Always,
      Never;
   }

   private record Loaded(KnifeWeapon weapon, KnifeAnimator animator) {
   }

   public record Options(
      String knife,
      int texture,
      boolean sheathed,
      double speed,
      double gap,
      float scale,
      float armScale,
      float x,
      float y,
      float z,
      float shine,
      float glint,
      KnifeView.LeftArm leftArm,
      float volume,
      double autoInspect,
      boolean shader,
      boolean firstPerson,
      boolean thirdPerson,
      boolean moves,
      boolean others,
      KnifeView.CrystalSwing crystals,
      boolean blasts,
      KnifeTrail.Look trail
   ) {
   }
}

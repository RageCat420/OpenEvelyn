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

      int var1 = ++this.serial;
      this.loader.execute(() -> Minecraft.getInstance().execute(() -> this.replace(var1, null)));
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

   public void interrupt(double var1) {
      this.fought = var1;
      if (this.shown != null && (!this.passing || !this.duel.lately(var1))) {
         this.shown.animator.stopInspect(var1);
      }
   }

   public boolean resting(double var1) {
      return this.shown != null && this.shown.animator.idleFor(var1) > 0.1;
   }

   private void request(KnifeView.Options options, Path path) {
      boolean var3 = options.shader && KnifeShader.usable();
      String text = options.knife + "/" + options.texture + "/" + var3;
      if (!text.equals(this.asked)) {
         this.asked = text;
         int var5 = ++this.serial;
         this.loader.execute(() -> this.load(options, var3, path, var5));
      }
   }

   private void load(KnifeView.Options options, boolean var2, Path path, int var4) {
      if (var4 == this.serial) {
         try (KnifePack knifePack = KnifePack.find(path)) {
            if (knifePack != null) {
               KnifeWeapon knifeWeapon = new KnifeWeapon(knifePack, options.knife, options.texture, var2, var4);
               Minecraft.getInstance().execute(() -> this.replace(var4, new KnifeView.Loaded(knifeWeapon, new KnifeAnimator(knifeWeapon))));
            } else {
               this.problem = "没有找到素材包。请把 blockdelta-config-assets.zip 放进 " + KnifePack.home(path) + " ，再重新打开模块";
            }
         } catch (Exception | OutOfMemoryError var10) {
            this.problem = "刀 " + options.knife + " 读取失败：" + var10;
         }
      }
   }

   private void replace(int var1, KnifeView.Loaded loaded3) {
      if (var1 != this.serial) {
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
            } catch (Exception | OutOfMemoryError var7) {
               this.problem = "身体动作读取失败：" + var7;
            }
         });
      }
   }

   private KnifeView.Loaded step(KnifeView.Options options, float var2, double var3) {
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
      knifeAnimator.show(var3, options.sheathed && loaded2.weapon.hasSheath, options.speed);
      boolean var7 = var2 > 0.0F && (this.lastSwing <= 0.0F || var2 < this.lastSwing - 0.01F);
      this.lastSwing = var2;
      this.fight(options, knifeAnimator, this.duel.swing(var7, var3), var3);
      if ((this.inspectAsked || options.autoInspect > 0.0 && Math.min(knifeAnimator.idleFor(var3), var3 - this.fought) > options.autoInspect) && knifeAnimator.inspect(var3)) {
         this.passing = false;
      }

      this.inspectAsked = false;
      this.pass(knifeAnimator, options.speed, var3);
      this.sounds.follow(loaded2.weapon, knifeAnimator, var3, options.speed, options.volume);
      return loaded2;
   }

   private void pass(KnifeAnimator knifeAnimator, double var2, double var4) {
      if (this.duel.occupied(var4)) {
         if (knifeAnimator.idleFor(var4) > 0.15 && knifeAnimator.inspectOn(var4, var2)) {
            this.passing = true;
         }
      } else if (this.passing && !this.duel.lately(var4)) {
         this.passing = false;
         knifeAnimator.stopInspect(var4);
      }
   }

   private void fight(KnifeView.Options options, KnifeAnimator knifeAnimator, KnifeDuel.Swing swing, double var4) {
      if (swing == KnifeDuel.Swing.Nudge) {
         this.interrupt(var4);
         if (options.crystals == KnifeView.CrystalSwing.Nudge && var4 - this.nudged > 0.22) {
            this.nudged = var4;
         }
      }

      if ((swing == KnifeDuel.Swing.Slash || swing == KnifeDuel.Swing.Nudge && options.crystals == KnifeView.CrystalSwing.Slash) && knifeAnimator.slash(var4, options.gap)) {
         this.mood(KnifeDuel.Mood.Normal);
      }

      if (this.duel.takeBlast(var4) && options.blasts && knifeAnimator.slash(var4, Math.max(options.gap, 0.45 / options.speed))) {
         this.fought = var4;
         this.mood(KnifeDuel.Mood.Normal);
      }

      KnifeDuel.Mood mood2 = this.duel.takeStrike();
      if (mood2 != null) {
         this.fought = var4;
         if (knifeAnimator.slashing() && knifeAnimator.sinceSlash(var4) < 0.35) {
            this.mood = mood2;
         } else {
            if (mood2 == KnifeDuel.Mood.Kill) {
               knifeAnimator.finish(var4);
            } else {
               knifeAnimator.slash(var4, 0.0, 4.0);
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
      float var3,
      InteractionHand interactionHand,
      float var5,
      boolean var6,
      PoseStack poseStack,
      SubmitNodeCollector submitNodeCollector,
      int var9,
      double var10
   ) {
      if (interactionHand == InteractionHand.OFF_HAND) {
         return var10 - this.hidesOffhand < 0.05;
      }

      KnifeView.Loaded loaded2 = this.step(options, var5, var10);
      if (loaded2 != null && options.firstPerson) {
         KnifeWeapon knifeWeapon = loaded2.weapon;
         KnifeAnimator knifeAnimator = loaded2.animator;
         float[] array2 = knifeAnimator.hands(var10, options.speed);
         knifeWeapon.mesh.pose(knifeAnimator.bones(var10, options.speed));
         boolean var16 = player.getMainArm() == HumanoidArm.LEFT;
         Matrix4f matrix4f2 = new Matrix4f(poseStack.last().pose()).scale(var16 ? -1.0F : 1.0F, 1.0F, 1.0F).translate(options.x, options.y, options.z).scale(-1.0F, 1.0F, -1.0F);
         double var18 = (var10 - this.nudged) / 0.2;
         if (var18 >= 0.0 && var18 < 1.0) {
            float var20 = (float)(Math.sin(Math.PI * Math.sqrt(var18)) * (1.0 - var18));
            matrix4f2.translate(0.0F, -0.008F * var20, 0.035F * var20).rotateX(0.055F * var20);
         }

         Quaternionf quaternionf = new Quaternionf()
            .rotationYXZ((180.0F - player.getViewYRot(var3)) * (float) (Math.PI / 180.0), -player.getViewXRot(var3) * (float) (Math.PI / 180.0), 0.0F);
         boolean var21 = knifeAnimator.slashing();
         KnifeRenderer.Light light = new KnifeRenderer.Light(var9, options.shine, var6 ? options.glint : 0.0F, true, quaternionf);
         Matrix4f matrix4f = new Matrix4f(matrix4f2).mul(KnifeClips.matrix(array2, 0)).scale(options.scale);
         KnifeRenderer.mesh(knifeWeapon.mesh, knifeWeapon, matrix4f, var21, light, poseStack, submitNodeCollector);
         double var24 = knifeAnimator.elapsed(var10, options.speed);
         if (var21) {
            KnifeTrail.near(options.trail, knifeWeapon, knifeAnimator.clip(), var24, var24, options.scale, this.mood, knifeAnimator.plays(), matrix4f2, poseStack, submitNodeCollector);
         }

         if (knifeAnimator.cutClip() != null) {
            KnifeTrail.near(
               options.trail,
               knifeWeapon,
               knifeAnimator.cutClip(),
               knifeAnimator.cutElapsed(var10, options.speed),
               knifeAnimator.cutUntil(options.speed),
               options.scale,
               var21 ? this.moodBefore : this.mood,
               knifeAnimator.plays() - 1,
               matrix4f2,
               poseStack,
               submitNodeCollector
            );
         }

         for (KnifeWeapon.Prop prop : knifeWeapon.props) {
            double[] array = prop.times().get(knifeAnimator.clip());
            if (array != null && var24 >= array[0] && var24 <= array[1] && prop.clips().sample(knifeAnimator.clip(), var24, false, prop.pose())) {
               prop.mesh().pose(prop.pose());
               KnifeRenderer.mesh(prop.mesh(), knifeWeapon, matrix4f2, var21, light, poseStack, submitNodeCollector);
            }
         }

         boolean var30 = !player.getOffhandItem().isEmpty();
         boolean var31 = options.leftArm == KnifeView.LeftArm.Always || options.leftArm == KnifeView.LeftArm.Auto && (!var30 || knifeAnimator.inspecting());
         if (var31 && var30 && knifeAnimator.inspecting()) {
            this.hidesOffhand = var10;
         }

         if (!player.isInvisible()) {
            KnifeRenderer.arm(player, !var16, var16, matrix4f2, KnifeClips.matrix(array2, 1), KnifeClips.matrix(array2, 3), options.armScale, poseStack, submitNodeCollector, var9);
            if (var31) {
               KnifeRenderer.arm(player, var16, var16, matrix4f2, KnifeClips.matrix(array2, 2), KnifeClips.matrix(array2, 4), options.armScale, poseStack, submitNodeCollector, var9);
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public KnifeStance stance(KnifeView.Options options, AbstractClientPlayer player, AvatarRenderState avatarRenderState, boolean var4, boolean var5, float var6, double var7) {
      boolean var9 = options.moves && (var4 || options.others);
      boolean var10 = var4 && var5 && options.thirdPerson;
      if (!var9 && !var10) {
         return null;
      }

      KnifeView.Loaded loaded2 = !var10 ? null : (var6 < 0.0F ? this.loaded : this.step(options, var6, var7));
      this.requestMotion();
      KnifeMotion knifeMotion = this.motion;
      if (knifeMotion != null && (var9 || loaded2 != null) && KnifeBody.possible(player, avatarRenderState)) {
         if (this.bodies.size() > 200) {
            this.bodies.clear();
         }

         KnifeBody knifeBody = this.bodies.computeIfAbsent(player.getId(), integer -> new KnifeBody());
         KnifeBody.Action action = loaded2 == null ? null : new KnifeBody.Action(loaded2.weapon.id, loaded2.animator.clip(), loaded2.animator.elapsed(var7, options.speed));
         return knifeBody.pose(knifeMotion, player, avatarRenderState, var9, action, var7);
      } else {
         return null;
      }
   }

   public void drawWorld(KnifeView.Options options, KnifeStance knifeStance, boolean var3, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int var6, double var7) {
      KnifeView.Loaded loaded2 = this.loaded;
      if (loaded2 != null) {
         KnifeWeapon knifeWeapon = loaded2.weapon;
         String text = loaded2.animator.clip();
         double var12 = loaded2.animator.elapsed(var7, options.speed);
         float[] array = null;
         if (knifeWeapon.worldClips != null && knifeWeapon.worldClips.bones == knifeWeapon.world.bones) {
            array = new float[knifeWeapon.world.bones * 10];
            if (!knifeWeapon.worldClips.sample(text, var12, loaded2.animator.idle(), array)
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
            new KnifeRenderer.Light(var6, options.shine, var3 ? options.glint : 0.0F, false, new Quaternionf()),
            poseStack,
            submitNodeCollector
         );
         this.worldTrail.draw(options.trail, knifeWeapon, matrix4f, text.contains("attack"), this.mood, var7, poseStack, submitNodeCollector);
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

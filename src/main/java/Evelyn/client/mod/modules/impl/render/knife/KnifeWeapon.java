package Evelyn.client.mod.modules.impl.render.knife;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

final class KnifeWeapon {
   private static final Set<String> CLIPS = Set.of("idle", "equip", "equip_special", "attack1", "attack2", "attack3", "inspect");
   final String id;
   final KnifeMesh mesh;
   final KnifeMesh world;
   final KnifeClips worldClips;
   final KnifeClips clips;
   final KnifeClips hands;
   final KnifeSweep sweep;
   final KnifeSweep.Tip worldTip;
   final float specialDraw;
   final boolean hasSheath;
   final Map<String, KnifeWeapon.Look> looks = new HashMap<>();
   final List<KnifeWeapon.Prop> props = new ArrayList<>();
   final Map<String, List<KnifeWeapon.Cue>> cues = new HashMap<>();
   final Map<String, List<byte[]>> sounds = new HashMap<>();
   private final List<Identifier> textures = new ArrayList<>();

   private static boolean wanted(String text2) {
      return CLIPS.contains(text2.startsWith("sheathed_") ? text2.substring(9) : text2);
   }

   KnifeWeapon(KnifePack knifePack, String text2, int x, boolean shaderEnabled, int serial) throws IOException {
      this.id = text2;
      String text3 = "weapon/" + text2 + "/";
      this.mesh = new KnifeMesh(knifePack.data(text3 + "first_person.bin"));
      this.world = knifePack.has(text3 + "world.bin") ? new KnifeMesh(knifePack.data(text3 + "world.bin")) : this.mesh;
      this.worldClips = knifePack.has(text3 + "third_person_animations.bin")
         ? KnifeClips.model(knifePack.data(text3 + "third_person_animations.bin"), KnifeWeapon::wanted)
         : null;
      this.hands = KnifeClips.hands(knifePack.data(text3 + "hands.bin"), KnifeWeapon::wanted);
      this.clips = knifePack.has(text3 + "animations.bin") ? KnifeClips.model(knifePack.data(text3 + "animations.bin"), KnifeWeapon::wanted) : null;
      if (this.hands.has("idle") && this.hands.has("attack1")) {
         this.sweep = new KnifeSweep(this.mesh, this.clips, this.hands);
         this.worldTip = KnifeSweep.world(this.world, this.worldClips);
         this.hasSheath = this.hands.has("sheathed_idle");
         JsonObject json2 = knifePack.json(text3 + "playback.json");
         this.specialDraw = (float)number(object(json2, "userOverride"), "specialEquipProbability", 0.3);
         this.readProps(knifePack, text3);
         this.readSounds(knifePack, text3, json2);
         JsonObject json3 = object(knifePack.json(text3 + "effects.json"), "materials");

         try {
            for (KnifeMesh.Part part : this.mesh.parts) {
               this.readLook(knifePack, part.material, json3, x, shaderEnabled, serial);
            }

            for (KnifeMesh.Part part2 : this.world.parts) {
               this.readLook(knifePack, part2.material, json3, x, shaderEnabled, serial);
            }

            for (KnifeWeapon.Prop prop : this.props) {
               for (KnifeMesh.Part part3 : prop.mesh.parts) {
                  this.readLook(knifePack, part3.material, json3, x, shaderEnabled, serial);
               }
            }
         } catch (IOException | RuntimeException | OutOfMemoryError error) {
            this.release();
            throw error;
         }
      } else {
         throw new IOException("idle or attack1 is missing");
      }
   }

   private void readProps(KnifePack knifePack, String text2) throws IOException {
      for (Entry entry2 : object(knifePack.json(text2 + "props.json"), "props").entrySet()) {
         JsonObject json3 = ((JsonElement)entry2.getValue()).getAsJsonObject();
         String text3 = text2 + (json3.has("resourceRoot") ? json3.get("resourceRoot").getAsString() : "props/" + (String)entry2.getKey() + "/");
         if (knifePack.has(text3 + "model.bin")) {
            KnifeMesh knifeMesh = new KnifeMesh(knifePack.data(text3 + "model.bin"));
            KnifeClips knifeClips = knifePack.has(text3 + "animations.bin") ? KnifeClips.model(knifePack.data(text3 + "animations.bin"), KnifeWeapon::wanted) : null;
            if (knifeClips != null && knifeClips.bones == knifeMesh.bones) {
               HashMap map = new HashMap();

               for (Entry entry : object(json3, "clips").entrySet()) {
                  JsonObject json2 = ((JsonElement)entry.getValue()).getAsJsonObject();
                  map.put((String)entry.getKey(), new double[]{number(json2, "start", 0.0), number(json2, "end", 999.0)});
               }

               this.props.add(new KnifeWeapon.Prop(knifeMesh, knifeClips, new float[knifeMesh.bones * 10], map));
            }
         }
      }
   }

   private void readLook(KnifePack knifePack, String text3, JsonObject json, int maxImageSize, boolean shaderEnabled, int serial) throws IOException {
      if (!this.looks.containsKey(text3)) {
         JsonObject json2 = object(json, text3);
         JsonObject json3 = object(json2, "bindings");
         String text9 = "textures/weapon/" + this.id + "/";
         boolean matches = text3.equals("blade");
         boolean matches2 = text3.equals("screen");
         String text6 = first(knifePack, text9, text(json3, "blade", null), text3 + "_blade", text3, matches2 ? "screen02" : null, matches2 ? "screen01" : null, "blade");
         String text4 = first(knifePack, text9, text(json3, "mra", null), matches ? "mra" : text3 + "_mra");
         if (text6 == null) {
            throw new IOException("no texture for " + text3);
         }

         String text8 = text(json2, "profile", "");
         KnifeWeapon.Kind kind = text3.equals("motion_blur")
            ? KnifeWeapon.Kind.BLUR
            : (
               !matches2 && !text8.equals("hologram")
                  ? (!text3.equals("glass") && !text8.equals("glass") && !flag(json2, "translucent", false) ? KnifeWeapon.Kind.SOLID : KnifeWeapon.Kind.GLASS)
                  : KnifeWeapon.Kind.GLOW
            );
         boolean opacityFromMraAlpha = flag(json2, "opacityFromMraAlpha", false);
         boolean baseAlphaIsOpacity = kind != KnifeWeapon.Kind.SOLID || flag(json2, "baseAlphaIsOpacity", false);
         float alphaCutoff = (float)number(json2, "alphaCutoff", 0.1);
         KnifeImage knifeImage4 = KnifeImage.read(knifePack.read(text9 + text6 + ".png"), maxImageSize);
         KnifeImage knifeImage3 = text4 == null ? null : KnifeImage.read(knifePack.read(text9 + text4 + ".png"), maxImageSize);
         if (knifeImage3 != null && (knifeImage3.width != knifeImage4.width || knifeImage3.height != knifeImage4.height)) {
            knifeImage3 = knifeImage3.resized(knifeImage4.width, knifeImage4.height);
         }

         boolean useShader = shaderEnabled && (kind == KnifeWeapon.Kind.SOLID || kind == KnifeWeapon.Kind.GLASS);
         KnifeImage knifeImage = !useShader && kind == KnifeWeapon.Kind.SOLID && knifeImage3 != null ? KnifeImage.shine(knifeImage4, knifeImage3).half() : null;
         knifeImage4.finish(knifeImage3, !useShader, baseAlphaIsOpacity, opacityFromMraAlpha && knifeImage3 != null, alphaCutoff, kind == KnifeWeapon.Kind.SOLID);
         String text10 = "knife/" + serial + "/" + this.id + "_" + this.looks.size();
         Identifier id2 = this.upload(text10, knifeImage4);
         RenderType renderType = null;
         if (useShader) {
            KnifeImage knifeImage5 = knifeImage3 == null || text4.endsWith("_normal")
               ? KnifeImage.plain(-46908)
               : (maxImageSize > 1024 && knifeImage3.width > 1024 ? knifeImage3.half() : knifeImage3);
            String text5 = first(knifePack, text9, text(json3, "normal", null), matches ? "normal" : text3 + "_normal");
            KnifeImage knifeImage2 = text5 == null ? KnifeImage.plain(-32640) : KnifeImage.read(knifePack.read(text9 + text5 + ".png"), Math.min(maxImageSize, 1024));
            String text2 = null;
            String text7 = null;
            if (text8.equals("blood")) {
               text2 = first(knifePack, text9, text(json3, "special_mask", null), text3 + "_special_mask");
               text7 = first(knifePack, text9, text(json3, "energy_pattern", null), text3 + "_energy_pattern");
            }

            boolean present = text2 != null && text7 != null;
            renderType = KnifeShader.type(
               id2,
               this.upload(text10 + "_surface", knifeImage5),
               this.upload(text10 + "_normal", knifeImage2),
               present ? this.upload(text10 + "_mask", KnifeImage.read(knifePack.read(text9 + text2 + ".png"), 512)) : null,
               present ? this.upload(text10 + "_pattern", KnifeImage.read(knifePack.read(text9 + text7 + ".png"), 512)) : null,
               kind == KnifeWeapon.Kind.GLASS
            );
         }

         this.looks
            .put(text3, new KnifeWeapon.Look(id2, knifeImage == null ? null : this.upload(text10 + "_shine", knifeImage), renderType, kind, flag(json2, "twoSided", true)));
      }
   }

   private Identifier upload(String text2, KnifeImage knifeImage) {
      Identifier id2 = Identifier.fromNamespaceAndPath("evelyn", text2);
      NativeImage[] array = knifeImage.levels();
      this.textures.add(id2);
      Minecraft.getInstance().execute(() -> {
         try {
            Minecraft.getInstance().getTextureManager().register(id2, new KnifeTexture(text2, array));
         } finally {
            for (NativeImage nativeImage : array) {
               nativeImage.close();
            }
         }
      });
      return id2;
   }

   void release() {
      List<Identifier> list = List.copyOf(this.textures);
      TextureManager textureManager = Minecraft.getInstance().getTextureManager();
      Minecraft.getInstance().execute(() -> list.forEach(textureManager::release));
   }

   private void readSounds(KnifePack knifePack, String text3, JsonObject json2) throws IOException {
      JsonObject json6 = object(knifePack.json(text3 + "sounds-manifest.json"), "events");

      for (Entry entry : object(json2, "clips").entrySet()) {
         JsonObject json4 = ((JsonElement)entry.getValue()).getAsJsonObject();
         if (wanted((String)entry.getKey()) && json4.has("soundMarkers")) {
            ArrayList list = new ArrayList();

            for (JsonElement json3 : json4.getAsJsonArray("soundMarkers")) {
               JsonObject json5 = json3.getAsJsonObject();
               String text2 = text(json5, "event", "");
               if (!this.sounds.containsKey(text2)) {
                  this.sounds.put(text2, this.samples(knifePack, object(json6, text2)));
               }

               if (!this.sounds.get(text2).isEmpty()) {
                  list.add(new KnifeWeapon.Cue(number(json5, "start", 0.0), text2, flag(json5, "stopOnSequenceExit", true)));
               }
            }

            this.cues.put((String)entry.getKey(), list);
         }
      }
   }

   private List<byte[]> samples(KnifePack knifePack, JsonObject json) throws IOException {
      ArrayList list = new ArrayList();
      if (json.has("sampleIds")) {
         for (JsonElement json2 : json.getAsJsonArray("sampleIds")) {
            String text2 = "sounds/weapon/" + this.id + "/" + json2.getAsString() + ".ogg";
            if (knifePack.has(text2)) {
               list.add(knifePack.read(text2));
            }
         }
      }

      return list;
   }

   private static String first(KnifePack knifePack, String text2, String... array) {
      for (String text3 : array) {
         if (text3 != null && knifePack.has(text2 + text3 + ".png")) {
            return text3;
         }
      }

      return null;
   }

   private static JsonObject object(JsonObject json, String text2) {
      return json.has(text2) && json.get(text2).isJsonObject() ? json.getAsJsonObject(text2) : new JsonObject();
   }

   private static String text(JsonObject json, String text3, String text2) {
      return json.has(text3) && json.get(text3).isJsonPrimitive() ? json.get(text3).getAsString() : text2;
   }

   private static double number(JsonObject json, String text2, double defaultValue) {
      return json.has(text2) && json.get(text2).isJsonPrimitive() ? json.get(text2).getAsDouble() : defaultValue;
   }

   private static boolean flag(JsonObject json, String text2, boolean fallback) {
      return json.has(text2) && json.get(text2).isJsonPrimitive() ? json.get(text2).getAsBoolean() : fallback;
   }

   record Cue(double at, String event, boolean stops) {
   }

   enum Kind {
      SOLID,
      GLASS,
      GLOW,
      BLUR;
   }

   record Look(Identifier color, Identifier shine, RenderType shaded, KnifeWeapon.Kind kind, boolean twoSided) {
   }

   record Prop(KnifeMesh mesh, KnifeClips clips, float[] pose, Map<String, double[]> times) {
   }
}

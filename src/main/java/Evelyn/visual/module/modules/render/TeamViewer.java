package Evelyn.visual.module.modules.render;

import Evelyn.visual.Setsuna;
import Evelyn.visual.event.Listen;
import Evelyn.visual.event.events.Render2DEvent;
import Evelyn.visual.event.events.Render3DEvent;
import Evelyn.visual.integration.apollo.ApolloTeamMessageParser;
import Evelyn.visual.render.SkijaRenderer;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.setting.settings.ColorSetting;
import Evelyn.visual.setting.settings.DoubleSetting;
import Evelyn.visual.ui.hud.EpsilonHudModule;
import Evelyn.visual.util.player.HealthDetectionUtils;
import Evelyn.visual.util.render.WorldToScreen;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.PaintMode;
import io.github.humbleui.skija.Path;
import io.github.humbleui.skija.SamplingMode;
import io.github.humbleui.types.Point;
import io.github.humbleui.types.RRect;
import io.github.humbleui.types.Rect;
import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;
import org.joml.Vector3f;

public final class TeamViewer extends EpsilonHudModule {
   private static final int HEALTH_COLOR = -4668224;
   private static final int BASE_WIDTH = 148;
   private static final int ROW_HEIGHT = 15;
   private static final int PANEL_PADDING = 4;
   private static final int AVATAR_SIZE = 10;
   private static final int TEXT_X = 18;
   private static final int HEALTH_GAP = 5;
   private static final float FONT_SIZE = 7.5F;
   private static final float DIRECTION_SIZE = 2.5F;
   private static final float DIRECTION_SLOT_WIDTH = 8.0F;
   private static final double MARKER_PROJECTION_DISTANCE = 64.0;
   private static final Paint SKIN_PAINT = new Paint().setAntiAlias(false);
   private static final Paint PANEL_BORDER_PAINT = new Paint().setAntiAlias(true).setMode(PaintMode.STROKE).setStrokeWidth(1.0F);
   public static final TeamViewer INSTANCE = new TeamViewer();
   public final BooleanSetting showMarker = this.add(new BooleanSetting("Show Marker", true));
   public final DoubleSetting markerSize = this.add(
      new DoubleSetting(
         "Marker Size",
         7.0,
         2.0,
         20.0,
         0.5
      )
   );
   public final DoubleSetting markerHeight = this.add(
      new DoubleSetting(
         "Marker Height",
         2.5,
         0.0,
         10.0,
         0.1
      )
   );
   public final BooleanSetting background = this.add(new BooleanSetting("Background", true));
   public final ColorSetting backgroundColor = this.add(
      new ColorSetting("Background Color", new Color(18, 26, 24, 208), true).visibleWhen(this.background::get)
   );
   public final BooleanSetting border = this.add(new BooleanSetting("Border", true));
   public final ColorSetting borderColor = this.add(new ColorSetting("Border Color", new Color(44, 57, 53, 160), true).visibleWhen(this.border::get));
   public final DoubleSetting borderRadius = this.add(
      new DoubleSetting(
            "Border Radius",
            2.0,
            0.0,
            12.0,
            0.5
         )
         .visibleWhen(() -> this.background.get() || this.border.get())
   );
   public final DoubleSetting scale = this.add(
      new DoubleSetting(
         "Scale",
         1.0,
         0.65,
         2.0,
         0.05
      )
   );
   public final ColorSetting distanceColor = this.add(new ColorSetting("Distance Color", new Color(105, 207, 210), false));
   private final Map<UUID, TeamViewer.TrackedMember> members = new HashMap<>();
   private final List<TeamViewer.DrawEntry> drawEntries = new ArrayList<>();
   private String selfApolloWorld;
   private int lastDrawnMarkers;
   private long receivedPayloads;
   private long receivedUpdates;
   private long ignoredPayloads;
   private long malformedPayloads;
   private long lastPayloadAt;

   private TeamViewer() {
      super("Team Viewer", 18, 180, 148.0F, 23.0F);
   }

   public void acceptApollo(byte[] payload) {
      synchronized (this) {
         this.receivedPayloads++;
         this.lastPayloadAt = System.currentTimeMillis();
      }

      try {
         ApolloTeamMessageParser.Message message = ApolloTeamMessageParser.parse(payload);
         if (message instanceof ApolloTeamMessageParser.Reset) {
            this.clearTeam();
         } else if (message instanceof ApolloTeamMessageParser.Update update) {
            synchronized (this) {
               this.receivedUpdates++;
            }

            this.applyUpdate(update);
         } else {
            synchronized (this) {
               this.ignoredPayloads++;
            }
         }
      } catch (IOException | RuntimeException error) {
         synchronized (this) {
            this.malformedPayloads++;
         }

         Setsuna.LOGGER.debug("Ignored malformed Apollo team packet", error);
      }
   }

   public synchronized void clearTeam() {
      this.members.clear();
      this.drawEntries.clear();
      this.lastDrawnMarkers = 0;
      this.selfApolloWorld = null;
   }

   private synchronized void applyUpdate(ApolloTeamMessageParser.Update update) {
      long now = System.currentTimeMillis();
      UUID self = this.mc.player == null ? null : this.mc.player.getUUID();

      for (ApolloTeamMessageParser.Member incoming : update.members()) {
         if (incoming.uuid().equals(self)) {
            this.selfApolloWorld = incoming.world();
         }

         this.members.compute(incoming.uuid(), (uuid, existing) -> {
            if (existing == null) {
               return new TeamViewer.TrackedMember(incoming, now);
            }

            existing.update(incoming, now);
            return (TeamViewer.TrackedMember)existing;
         });
      }
   }

   @Listen
   private void onRender3D(Render3DEvent event) {
      synchronized (this) {
         this.drawEntries.clear();
      }

      if (!this.noPlayer() && this.showMarker.get()) {
         List<TeamViewer.MemberFrame> frame = this.frameMembers(System.currentTimeMillis());
         String localWorld;
         synchronized (this) {
            localWorld = this.selfApolloWorld;
         }

         float partialTick = this.mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
         UUID self = this.mc.player.getUUID();
         double guiScale = this.mc.getWindow().getGuiScale();
         Map<UUID, TeamViewer.MemberFrame> markerMembers = new HashMap<>();

         for (TeamViewer.MemberFrame member : frame) {
            markerMembers.put(member.uuid, member);
         }

         this.addLoadedScoreboardMembers(markerMembers);
         List<TeamViewer.DrawEntry> nextEntries = new ArrayList<>();

         for (TeamViewer.MemberFrame member : markerMembers.values()) {
            if (!member.uuid.equals(self) && sameWorld(localWorld, member.world)) {
               Vec3 position = this.resolvePosition(member, partialTick);
               if (position != null) {
                  Vector3f projected = this.projectMarker(position.add(0.0, this.markerHeight.get(), 0.0));
                  if (Float.isFinite(projected.x)
                     && Float.isFinite(projected.y)
                     && !(projected.z < 0.0F)
                     && !(projected.z > 1.0F)) {
                     nextEntries.add(new TeamViewer.DrawEntry(projected.x / (float)guiScale, projected.y / (float)guiScale, member.color));
                  }
               }
            }
         }

         synchronized (this) {
            this.drawEntries.addAll(nextEntries);
            this.lastDrawnMarkers = nextEntries.size();
         }
      } else {
         synchronized (this) {
            this.lastDrawnMarkers = 0;
         }
      }
   }

   private void addLoadedScoreboardMembers(Map<UUID, TeamViewer.MemberFrame> markerMembers) {
      Team selfTeam = this.mc.player.getTeam();
      if (selfTeam != null) {
         for (Player player : this.mc.level.players()) {
            Team team = player.getTeam();
            if (player != this.mc.player && team != null && selfTeam.getName().equals(team.getName())) {
               markerMembers.putIfAbsent(
                  player.getUUID(), new TeamViewer.MemberFrame(player.getUUID(), player.getName().getString(), "", player.position(), teamColor(team))
               );
            }
         }
      }
   }

   private Vector3f projectMarker(Vec3 markerPosition) {
      Vec3 camera = this.mc.gameRenderer.getMainCamera().position();
      Vec3 offset = markerPosition.subtract(camera);
      double distance = offset.length();
      if (distance > 64.0) {
         markerPosition = camera.add(offset.scale(64.0 / distance));
      }

      return WorldToScreen.getWorldPositionToScreen(markerPosition);
   }

   @Listen
   private void onRenderArrows(Render2DEvent event) {
      List<TeamViewer.DrawEntry> entries;
      synchronized (this) {
         entries = List.copyOf(this.drawEntries);
      }

      Canvas canvas = event.canvas();
      float size = this.markerSize.get().floatValue();

      for (TeamViewer.DrawEntry entry : entries) {
         this.drawWorldMarker(canvas, entry.x, entry.y, size, this.applyOpacity(entry.color));
      }
   }

   private void drawWorldMarker(Canvas canvas, float x, float y, float size, int color) {
      float half = size * 0.5F;
      Point[] shadow = new Point[]{
         new Point(x - half - 1.0F, y - half - 1.0F),
         new Point(x, y + half + 1.0F),
         new Point(x + half + 1.0F, y - half - 1.0F)
      };
      Point[] arrow = new Point[]{new Point(x - half, y - half), new Point(x, y + half), new Point(x + half, y - half)};
      Path shadowPath = Path.makePolygon(shadow, true);

      try {
         Path arrowPath = Path.makePolygon(arrow, true);

         try {
            SkijaUi.fillPath(canvas, shadowPath, this.applyOpacity(-1342177280));
            SkijaUi.fillPath(canvas, arrowPath, color);
         } catch (Throwable error3) {
            if (arrowPath != null) {
               try {
                  arrowPath.close();
               } catch (Throwable error) {
                  error3.addSuppressed(error);
               }
            }

            throw error3;
         }

         if (arrowPath != null) {
            arrowPath.close();
         }
      } catch (Throwable error2) {
         if (shadowPath != null) {
            try {
               shadowPath.close();
            } catch (Throwable error4) {
               error2.addSuppressed(error4);
            }
         }

         throw error2;
      }

      if (shadowPath != null) {
         shadowPath.close();
      }
   }

   private void drawDirectionArrow(Canvas canvas, float x, float y, float angle, int color) {
      float cos = (float)Math.cos(angle);
      float sin = (float)Math.sin(angle);
      Point[] shadow = arrowPoints(x, y, 3.25F, cos, sin);
      Point[] arrow = arrowPoints(x, y, 2.5F, cos, sin);
      Path shadowPath = Path.makePolygon(shadow, true);

      try {
         Path arrowPath = Path.makePolygon(arrow, true);

         try {
            SkijaUi.fillPath(canvas, shadowPath, -1342177280);
            SkijaUi.fillPath(canvas, arrowPath, color);
         } catch (Throwable error) {
            if (arrowPath != null) {
               try {
                  arrowPath.close();
               } catch (Throwable error4) {
                  error.addSuppressed(error4);
               }
            }

            throw error;
         }

         if (arrowPath != null) {
            arrowPath.close();
         }
      } catch (Throwable error3) {
         if (shadowPath != null) {
            try {
               shadowPath.close();
            } catch (Throwable error2) {
               error3.addSuppressed(error2);
            }
         }

         throw error3;
      }

      if (shadowPath != null) {
         shadowPath.close();
      }
   }

   private static Point[] arrowPoints(float centerX, float centerY, float size, float cos, float sin) {
      return new Point[]{
         rotatePoint(centerX, centerY, 0.0F, -size, cos, sin),
         rotatePoint(centerX, centerY, -size * 0.65F, size * 0.8F, cos, sin),
         rotatePoint(centerX, centerY, size * 0.65F, size * 0.8F, cos, sin)
      };
   }

   private static Point rotatePoint(float centerX, float centerY, float x, float y, float cos, float sin) {
      return new Point(centerX + x * cos - y * sin, centerY + x * sin + y * cos);
   }

   @Override
   protected void renderHud(Render2DEvent event) {
      if (this.noPlayer()) {
         this.updateBounds(148.0F * this.scale.get().floatValue(), 23.0F * this.scale.get().floatValue());
      } else {
         List<TeamViewer.HudEntry> entries = this.hudEntries();
         float panelScale = this.scale.get().floatValue();
         float baseHeight = entries.isEmpty() ? 23.0F : entries.size() * 15 + 8.0F;
         float width = 148.0F * panelScale;
         float height = baseHeight * panelScale;
         float x = this.renderX(event, width);
         float y = this.renderY(event, height);
         this.updateBounds(width, height);
         if (!entries.isEmpty()) {
            Canvas canvas = event.canvas();
            canvas.save();

            try {
               canvas.translate(x, y);
               canvas.scale(panelScale, panelScale);
               float radius = Math.min(this.borderRadius.get().floatValue(), baseHeight * 0.5F);
               if (this.background.get()) {
                  SkijaUi.rounded(
                     canvas,
                     0.0F,
                     0.0F,
                     148.0F,
                     baseHeight,
                     radius,
                     this.backgroundColor.argb()
                  );
               }

               if (this.border.get()) {
                  drawPanelBorder(canvas, 148.0F, baseHeight, radius, this.borderColor.argb());
               }

               for (int index = 0; index < entries.size(); index++) {
                  this.drawHudRow(canvas, entries.get(index), 4 + index * 15);
               }
            } finally {
               canvas.restore();
            }
         }
      }
   }

   private static void drawPanelBorder(Canvas canvas, float width, float height, float radius, int color) {
      float inset = 0.5F;
      PANEL_BORDER_PAINT.setColor(color);
      canvas.drawRRect(
         RRect.makeXYWH(
            inset,
            inset,
            width - inset * 2.0F,
            height - inset * 2.0F,
            Math.max(0.0F, radius - inset)
         ),
         PANEL_BORDER_PAINT
      );
   }

   private List<TeamViewer.HudEntry> hudEntries() {
      long now = System.currentTimeMillis();
      List<TeamViewer.MemberFrame> frame = this.frameMembers(now);
      String localWorld;
      synchronized (this) {
         localWorld = this.selfApolloWorld;
      }

      UUID self = this.mc.player.getUUID();
      float partialTick = this.mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
      Map<UUID, TeamViewer.HudEntry> entries = new HashMap<>();

      for (TeamViewer.MemberFrame member : frame) {
         if (!member.uuid.equals(self) && sameWorld(localWorld, member.world)) {
            Player player = this.findPlayer(member);
            String name = this.resolveName(member, player);
            if (!name.isBlank()) {
               Vec3 position = player == null ? member.position : this.resolvePosition(member, partialTick);
               Double distance = position != null && position.isFinite() ? this.mc.player.position().distanceTo(position) : null;
               Float direction = this.relativeDirection(position, partialTick);
               entries.put(
                  member.uuid,
                  new TeamViewer.HudEntry(member.uuid, name, distance, member.color, direction, this.resolveHealth(member, player), this.resolveSkin(member))
               );
            }
         }
      }

      this.addScoreboardTeamEntries(entries, partialTick);
      List<TeamViewer.HudEntry> sorted = new ArrayList<>(entries.values());
      sorted.sort((left, right) -> {
         if (left.distance == null && right.distance != null) {
            return 1;
         }

         if (left.distance != null && right.distance == null) {
            return -1;
         }

         if (left.distance != null) {
            int distanceOrder = Double.compare(left.distance, right.distance);
            if (distanceOrder != 0) {
               return distanceOrder;
            }
         }

         return String.CASE_INSENSITIVE_ORDER.compare(left.name, right.name);
      });
      return List.copyOf(sorted);
   }

   private void addScoreboardTeamEntries(Map<UUID, TeamViewer.HudEntry> entries, float partialTick) {
      if (this.mc.getConnection() != null) {
         PlayerInfo selfInfo = this.mc.getConnection().getPlayerInfo(this.mc.player.getUUID());
         Team selfTeam = selfInfo == null ? this.mc.player.getTeam() : selfInfo.getTeam();
         if (selfTeam != null) {
            for (PlayerInfo info : this.mc.getConnection().getListedOnlinePlayers()) {
               UUID uuid = info.getProfile().id();
               Team team = info.getTeam();
               if (!uuid.equals(this.mc.player.getUUID()) && !entries.containsKey(uuid) && team != null && selfTeam.getName().equals(team.getName())) {
                  String name = info.getProfile().name();
                  int color = teamColor(team);
                  TeamViewer.MemberFrame member = new TeamViewer.MemberFrame(uuid, name, "", new Vec3(Double.NaN, Double.NaN, Double.NaN), color);
                  Player player = this.findPlayer(member);
                  Vec3 position = this.resolvePosition(member, partialTick);
                  Double distance = position == null ? null : this.mc.player.position().distanceTo(position);
                  Float direction = this.relativeDirection(position, partialTick);
                  entries.put(uuid, new TeamViewer.HudEntry(uuid, name, distance, color, direction, this.resolveHealth(member, player), skin(info)));
               }
            }
         }
      }
   }

   private void drawHudRow(Canvas canvas, TeamViewer.HudEntry entry, float rowY) {
      float avatarY = rowY + 2.5F;
      this.drawAvatar(canvas, entry, 4.0F, avatarY);
      String health = entry.health == null ? "--" : Integer.toString(entry.health);
      float healthWidth = SkijaUi.textWidth(health, 7.5F);
      float healthX = 144.0F - healthWidth;
      String distance = entry.distance == null ? "--" : Math.round(entry.distance) + "m";
      float distanceWidth = SkijaUi.textWidth(distance, 7.5F);
      float maxNameWidth = Math.max(
         8.0F,
         healthX
            - 5.0F
            - distanceWidth
            - 8.0F
            - 3.0F
            - 18.0F
      );
      String name = fit(entry.name, maxNameWidth);
      float nameWidth = SkijaUi.textWidth(name, 7.5F);
      int nameColor = 0xFF000000 | entry.color & 16777215;
      float directionX = 18.0F + nameWidth + 4.0F;
      float distanceX = 18.0F + nameWidth + 8.0F;
      SkijaUi.textShadow(canvas, name, 18.0F, rowY, 15.0F, nameColor, 7.5F);
      if (entry.direction != null) {
         this.drawDirectionArrow(canvas, directionX, rowY + 7.5F, entry.direction, this.distanceColor.argb());
      }

      SkijaUi.textShadow(canvas, distance, distanceX, rowY, 15.0F, this.distanceColor.argb(), 7.5F);
      SkijaUi.textShadow(canvas, health, healthX, rowY, 15.0F, -4668224, 7.5F);
   }

   private void drawAvatar(Canvas canvas, TeamViewer.HudEntry entry, float x, float y) {
      if (entry.skin != null) {
         try (SkijaRenderer.BorrowedImage borrowed = SkijaRenderer.borrowTexture(entry.skin)) {
            if (borrowed != null) {
               float textureWidth = borrowed.image().getWidth();
               float textureHeight = borrowed.image().getHeight();
               Rect destination = Rect.makeXYWH(x, y, 10.0F, 10.0F);
               drawSkinLayer(canvas, borrowed, destination, textureWidth, textureHeight, 8.0F, 8.0F);
               drawSkinLayer(canvas, borrowed, destination, textureWidth, textureHeight, 40.0F, 8.0F);
               return;
            }
         } catch (Throwable error) {
         }
      }

      SkijaUi.fill(canvas, x, y, 10.0F, 10.0F, 0xFF000000 | entry.color & 16777215);
      SkijaUi.outline(
         canvas,
         x,
         y,
         10.0F,
         10.0F,
         0.0F,
         1.0F,
         -1593835521
      );
   }

   private static void drawSkinLayer(
      Canvas canvas, SkijaRenderer.BorrowedImage borrowed, Rect destination, float textureWidth, float textureHeight, float sourceX, float sourceY
   ) {
      Rect source = Rect.makeLTRB(
         sourceX / 64.0F * textureWidth,
         sourceY / 64.0F * textureHeight,
         (sourceX + 8.0F) / 64.0F * textureWidth,
         (sourceY + 8.0F) / 64.0F * textureHeight
      );
      canvas.drawImageRect(borrowed.image(), source, destination, SamplingMode.DEFAULT, SKIN_PAINT, true);
   }

   private Identifier resolveSkin(TeamViewer.MemberFrame member) {
      if (this.mc.getConnection() == null) {
         return null;
      }

      PlayerInfo info = this.mc.getConnection().getPlayerInfo(member.uuid);
      if (info == null && !member.name.isBlank()) {
         info = this.mc.getConnection().getPlayerInfoIgnoreCase(member.name);
      }

      return skin(info);
   }

   private static Identifier skin(PlayerInfo info) {
      return info != null && info.getSkin() != null && info.getSkin().body() != null ? info.getSkin().body().texturePath() : null;
   }

   private static int teamColor(Team team) {
      Integer color = team.getColor().getColor();
      return 0xFF000000 | (color == null ? 16777215 : color & 16777215);
   }

   private Integer resolveHealth(TeamViewer.MemberFrame member, Player player) {
      Scoreboard scoreboard = this.mc.level.getScoreboard();
      Objective objective = scoreboard.getDisplayObjective(DisplaySlot.LIST);
      if (objective != null) {
         ScoreHolder holder = this.scoreHolder(member, player);
         ReadOnlyScoreInfo score = scoreboard.getPlayerScoreInfo(holder, objective);
         if (score != null) {
            return score.value();
         }
      }

      return player == null ? null : Math.round(HealthDetectionUtils.getHealth(player));
   }

   private ScoreHolder scoreHolder(TeamViewer.MemberFrame member, Player player) {
      if (player != null) {
         return ScoreHolder.fromGameProfile(player.getGameProfile());
      }

      if (this.mc.getConnection() != null) {
         PlayerInfo info = this.mc.getConnection().getPlayerInfo(member.uuid);
         if (info != null) {
            return ScoreHolder.fromGameProfile(info.getProfile());
         }
      }

      return ScoreHolder.forNameOnly(member.name);
   }

   private static String fit(String text, float maximumWidth) {
      if (SkijaUi.textWidth(text, 7.5F) <= maximumWidth) {
         return text;
      }

      String suffix = "...";
      int end = text.length();

      while (end > 0 && SkijaUi.textWidth(text.substring(0, end) + suffix, 7.5F) > maximumWidth) {
         end = text.offsetByCodePoints(end, -1);
      }

      return text.substring(0, end) + suffix;
   }

   private Vec3 resolvePosition(TeamViewer.MemberFrame member, float partialTick) {
      Player player = this.findPlayer(member);
      if (player == null) {
         return member.position.isFinite() ? member.position : null;
      } else {
         return new Vec3(
            Mth.lerp(partialTick, player.xOld, player.getX()),
            Mth.lerp(partialTick, player.yOld, player.getY()),
            Mth.lerp(partialTick, player.zOld, player.getZ())
         );
      }
   }

   private String resolveName(TeamViewer.MemberFrame member, Player player) {
      if (!member.name.isBlank()) {
         return member.name;
      }

      if (player != null) {
         return player.getName().getString();
      }

      if (this.mc.getConnection() != null) {
         PlayerInfo info = this.mc.getConnection().getPlayerInfo(member.uuid);
         if (info != null) {
            return info.getProfile().name();
         }
      }

      return "";
   }

   private static boolean sameWorld(String localWorld, String memberWorld) {
      return localWorld == null || localWorld.isBlank() || memberWorld == null || memberWorld.isBlank() || localWorld.equals(memberWorld);
   }

   private Float relativeDirection(Vec3 position, float partialTick) {
      if (position != null && position.isFinite()) {
         double selfX = Mth.lerp(partialTick, this.mc.player.xOld, this.mc.player.getX());
         double selfZ = Mth.lerp(partialTick, this.mc.player.zOld, this.mc.player.getZ());
         double deltaX = position.x - selfX;
         double deltaZ = position.z - selfZ;
         if (deltaX * deltaX + deltaZ * deltaZ < 1e-08) {
            return null;
         }

         float yawRadians = (float)Math.toRadians(this.mc.player.getYRot(partialTick));
         return (float)(Math.atan2(deltaZ, deltaX) - yawRadians - 1.5707963267948966);
      } else {
         return null;
      }
   }

   private Player findPlayer(TeamViewer.MemberFrame member) {
      for (Player player : this.mc.level.players()) {
         if (player.getUUID().equals(member.uuid) || !member.name.isBlank() && player.getName().getString().equalsIgnoreCase(member.name)) {
            return player;
         }
      }

      return null;
   }

   private synchronized List<TeamViewer.MemberFrame> frameMembers(long now) {
      return this.members.values().stream().map(member -> member.frame(now)).toList();
   }

   public synchronized List<TeamViewer.MemberSnapshot> members() {
      return this.members
         .values()
         .stream()
         .map(TeamViewer.TrackedMember::snapshot)
         .sorted((left, right) -> String.CASE_INSENSITIVE_ORDER.compare(left.name, right.name))
         .toList();
   }

   public Optional<TeamViewer.MemberSnapshot> findMember(String name) {
      return this.members().stream().filter(member -> member.name.equalsIgnoreCase(name)).findFirst();
   }

   public synchronized TeamViewer.Status status() {
      long packetAge = this.lastPayloadAt == 0L ? -1L : System.currentTimeMillis() - this.lastPayloadAt;
      return new TeamViewer.Status(
         this.receivedPayloads,
         this.receivedUpdates,
         this.ignoredPayloads,
         this.malformedPayloads,
         this.members.size(),
         this.lastDrawnMarkers,
         this.selfApolloWorld,
         packetAge
      );
   }

   @Override
   public String getInfo() {
      int remoteMembers = Math.max(0, this.members().size() - (this.mc.player == null ? 0 : 1));
      return remoteMembers == 0 ? null : Integer.toString(remoteMembers);
   }

   @Override
   public int editorColor() {
      return -9842734;
   }

   private record DrawEntry(float x, float y, int color) {
   }

   private record HudEntry(UUID uuid, String name, Double distance, int color, Float direction, Integer health, Identifier skin) {
   }

   private record MemberFrame(UUID uuid, String name, String world, Vec3 position, int color) {
   }

   public record MemberSnapshot(UUID uuid, String name, String world, double x, double y, double z, int color) {
      public String coordinates() {
         return String.format(Locale.ROOT, "%s: X=%.1f Y=%.1f Z=%.1f W=%s", this.name, this.x, this.y, this.z, this.world);
      }
   }

   public record Status(long payloads, long updates, long ignored, long malformed, int members, int drawn, String selfWorld, long lastPacketAgeMs) {
   }

   private static final class TrackedMember {
      private final UUID uuid;
      private String name;
      private String world;
      private int color;
      private double x;
      private double y;
      private double z;
      private double lastX;
      private double lastY;
      private double lastZ;
      private long lastUpdate;
      private long previousUpdate;

      private TrackedMember(ApolloTeamMessageParser.Member member, long now) {
         this.uuid = member.uuid();
         this.name = member.name();
         this.world = member.world();
         this.color = member.color();
         this.x = this.lastX = member.x();
         this.y = this.lastY = member.y();
         this.z = this.lastZ = member.z();
         this.lastUpdate = now;
      }

      private void update(ApolloTeamMessageParser.Member member, long now) {
         if (member.hasLocation()) {
            if (Double.isFinite(this.x) && Double.isFinite(this.y) && Double.isFinite(this.z)) {
               this.lastX = this.x;
               this.lastY = this.y;
               this.lastZ = this.z;
            } else {
               this.lastX = member.x();
               this.lastY = member.y();
               this.lastZ = member.z();
            }

            this.x = member.x();
            this.y = member.y();
            this.z = member.z();
            this.world = member.world();
         }

         if (!member.name().isBlank()) {
            this.name = member.name();
         }

         this.color = member.color();
         this.previousUpdate = this.lastUpdate;
         this.lastUpdate = now;
      }

      private TeamViewer.MemberFrame frame(long now) {
         double progress = this.previousUpdate != 0L && this.previousUpdate != this.lastUpdate
            ? Mth.clamp(
               (double)(now - this.lastUpdate) / (this.lastUpdate - this.previousUpdate),
               0.0,
               1.0
            )
            : 1.0;
         return new TeamViewer.MemberFrame(
            this.uuid,
            this.name,
            this.world,
            new Vec3(Mth.lerp(progress, this.lastX, this.x), Mth.lerp(progress, this.lastY, this.y), Mth.lerp(progress, this.lastZ, this.z)),
            this.color
         );
      }

      private TeamViewer.MemberSnapshot snapshot() {
         return new TeamViewer.MemberSnapshot(this.uuid, this.name, this.world, this.x, this.y, this.z, this.color);
      }
   }
}

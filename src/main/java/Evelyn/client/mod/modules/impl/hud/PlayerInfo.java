package Evelyn.client.mod.modules.impl.hud;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.DeathEvent;
import Evelyn.client.api.utils.render.GuiDrawing;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.api.utils.render.TextUtil;
import Evelyn.client.mod.gui.repository.RepositoryGuiScreen;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.combat.Aura;
import Evelyn.client.mod.modules.impl.combat.AuraPlus;
import Evelyn.client.mod.modules.impl.combat.CrystalBot;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.visual.module.FlowerPortRuntime;
import java.awt.Color;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class PlayerInfo extends Module implements HudElement {
   private static final int PANEL_WIDTH = 136;
   private static final EquipmentSlot[] EQUIPMENT_SLOTS = new EquipmentSlot[]{
      EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND
   };
   private final EnumSetting<PlayerInfo.Mode> mode = this.add(new EnumSetting<>("Mode", PlayerInfo.Mode.Target));
   private final SliderSetting range = this.add(
      new SliderSetting(
         "Range",
         12.0,
         3.0,
         32.0,
         0.5,
         () -> this.mode.is(PlayerInfo.Mode.Target)
      )
   );
   private final SliderSetting sideGap = this.add(
      new SliderSetting(
         "SideGap",
         14.0,
         0.0,
         100.0,
         1.0
      )
   );
   private final SliderSetting deathTime = this.add(
      new SliderSetting(
         "DeathTime",
         1.5,
         0.3,
         5.0,
         0.1
      )
   );
   private long deathStartTime;
   private float followX;
   private float followY;
   private boolean followValid;
   private final SliderSetting sliderSetting = this.add(
      new SliderSetting(
         "Scale",
         1.0,
         0.6,
         2.0,
         0.05
      )
   );
   private final BooleanSetting showName = this.add(new BooleanSetting("Name", true));
   private final BooleanSetting equipment = this.add(new BooleanSetting("Equipment", true));
   private final ColorSetting background = this.add(new ColorSetting("Background", new Color(12, 16, 10, 150)));
   private final ColorSetting accent = this.add(new ColorSetting("Accent", new Color(240, 155, 35)));
   private int elementX = 280;
   private int elementY = 200;
   private HudElement.AlignMode alignMode = HudElement.AlignMode.LEFT;
   private Object world;
   private Object value;
   private Player target;
   private UUID uUID;
   private Identifier id;
   private final ItemStack[] array = new ItemStack[EQUIPMENT_SLOTS.length];
   private String name = "";
   private String text2 = "";
   private float healthRatio;
   private float absorptionRatio;
   private float displayHealthRatio;
   private float lagHealthRatio;
   private float fadeProgress;
   private long lastRenderTime;
   private int ticks;
   private static final float[][] SLOT_OUTLINE_PATHS = new float[][]{
      {
            2.0F,
            4.0F,
            4.0F,
            1.0F,
            12.0F,
            1.0F,
            14.0F,
            4.0F,
            14.0F,
            12.0F,
            10.0F,
            12.0F,
            10.0F,
            8.0F,
            6.0F,
            8.0F,
            6.0F,
            12.0F,
            2.0F,
            12.0F,
            2.0F,
            4.0F
      },
      {
            1.0F,
            2.0F,
            5.0F,
            0.0F,
            6.0F,
            3.0F,
            10.0F,
            3.0F,
            11.0F,
            0.0F,
            15.0F,
            2.0F,
            13.0F,
            6.0F,
            12.0F,
            5.0F,
            12.0F,
            14.0F,
            4.0F,
            14.0F,
            4.0F,
            5.0F,
            3.0F,
            6.0F,
            1.0F,
            2.0F
      },
      {
            3.0F,
            1.0F,
            13.0F,
            1.0F,
            13.0F,
            14.0F,
            9.0F,
            14.0F,
            9.0F,
            6.0F,
            7.0F,
            6.0F,
            7.0F,
            14.0F,
            3.0F,
            14.0F,
            3.0F,
            1.0F
      },
      {
            4.0F,
            1.0F,
            7.0F,
            1.0F,
            7.0F,
            12.0F,
            1.0F,
            12.0F,
            1.0F,
            9.0F,
            4.0F,
            9.0F,
            4.0F,
            1.0F,
            10.0F,
            1.0F,
            13.0F,
            1.0F,
            13.0F,
            9.0F,
            16.0F,
            9.0F,
            16.0F,
            12.0F,
            10.0F,
            12.0F,
            10.0F,
            1.0F
      }
   };

   public PlayerInfo() {
      super("PlayerInfo", "头像、装备、生命和距离面板；可在界面编辑器中拖动。", Module.Category.HUD);
      this.setChinese("人物信息");
      int screenWidth = mc.getWindow().getGuiScaledWidth();
      int screenHeight = mc.getWindow().getGuiScaledHeight();
      this.elementX = Mth.clamp(screenWidth / 2 + 42, 8, Math.max(8, screenWidth - 136 - 8));
      this.elementY = Mth.clamp(screenHeight / 2 - 24, 8, Math.max(8, screenHeight - 70));
      Arrays.fill(this.array, ItemStack.EMPTY);
   }

   @Override
   public void onEnable() {
      this.clear();
   }

   @Override
   public void onDisable() {
      this.clear();
   }

   private void clear() {
      this.world = null;
      this.value = null;
      this.target = null;
      this.uUID = null;
      this.id = null;
      Arrays.fill(this.array, ItemStack.EMPTY);
      this.fadeProgress = 0.0F;
      this.lastRenderTime = 0L;
      this.ticks = 0;
      this.deathStartTime = 0L;
      this.followValid = false;
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (event.isPost()) {
         if (mc.player != null && mc.level != null) {
            if (this.world != mc.level || this.value != mc.player) {
               this.clear();
               this.world = mc.level;
               this.value = mc.player;
            }

            if (this.mode.is(PlayerInfo.Mode.Target) && this.target != null && (!this.target.isAlive() || this.target.getHealth() <= 0.0F)) {
               this.beginDeathAnimation();
            }

            if (this.deathStartTime != 0L) {
               if (System.nanoTime() - this.deathStartTime < this.deathTime.getValue() * 1e+09) {
                  return;
               }

               this.deathStartTime = 0L;
               this.target = null;
               this.fadeProgress = 0.0F;
               this.followValid = false;
            }

            if ((this.ticks++ & 1) == 0) {
               this.target = (Player)(this.mode.is(PlayerInfo.Mode.Self) ? mc.player : this.findTarget());
               if (this.target == null && mc.screen instanceof RepositoryGuiScreen) {
                  this.target = mc.player;
               }

               if (this.target != null) {
                  this.updateTarget(this.target);
               }
            }
         } else {
            this.clear();
         }
      }
   }

   @EventListener
   public void onDeath(DeathEvent event) {
      if (this.mode.is(PlayerInfo.Mode.Target) && this.target != null && event.getPlayer() != null && this.target.getUUID().equals(event.getPlayer().getUUID())
         )
       {
         this.beginDeathAnimation();
      }
   }

   private void beginDeathAnimation() {
      if (this.deathStartTime == 0L) {
         this.deathStartTime = System.nanoTime();
      }

      this.text2 = "EZZZZZZZ";
   }

   private Player findTarget() {
      if (this.isValidTarget(mc.crosshairPickEntity)) {
         return (Player)mc.crosshairPickEntity;
      }

      if (Aura.INSTANCE != null && Aura.INSTANCE.isOn() && this.isValidTarget(Aura.target)) {
         return (Player)Aura.target;
      }

      if (AuraPlus.INSTANCE != null && AuraPlus.INSTANCE.isOn() && this.isValidTarget(AuraPlus.target)) {
         return (Player)AuraPlus.target;
      }

      if (CrystalBot.INSTANCE != null && CrystalBot.INSTANCE.isOn() && this.isValidTarget((Entity)CrystalBot.INSTANCE.target)) {
         return CrystalBot.INSTANCE.target;
      }

      if (this.isValidTarget((Entity)this.target)) {
         return this.target;
      }

      Player closest = null;
      double distance = this.range.getValue() * this.range.getValue();

      for (Player candidate : mc.level.players()) {
         if (this.isValidTarget((Entity)candidate) && (FlowerClient.FRIEND == null || !FlowerClient.FRIEND.isFriend(candidate))) {
            double candidateDistance = mc.player.distanceToSqr(candidate);
            if (candidateDistance <= distance) {
               closest = candidate;
               distance = candidateDistance;
            }
         }
      }

      return closest;
   }

   private boolean isValidTarget(Entity entity) {
      return entity instanceof Player player
         && player != mc.player
         && player.level() == mc.level
         && player.isAlive()
         && !player.isRemoved()
         && !player.isSpectator()
         && mc.player.distanceToSqr(player) <= this.range.getValue() * this.range.getValue();
   }

   private void updateTarget(Player player) {
      float hp = Math.max(0.0F, player.getHealth());
      float max = Math.max(1.0F, player.getMaxHealth());
      float absorption = Math.max(0.0F, player.getAbsorptionAmount());
      this.healthRatio = Mth.clamp(hp / max, 0.0F, 1.0F);
      this.absorptionRatio = Mth.clamp(absorption / max, 0.0F, 1.0F);
      if (!player.getUUID().equals(this.uUID)) {
         this.displayHealthRatio = this.lagHealthRatio = this.healthRatio;
         this.uUID = player.getUUID();
      }

      this.name = player.getName().getString();
      this.text2 = absorption > 0.05F
         ? String.format(Locale.ROOT, "%.1f+%.1f HP  ·  %.1fm", hp, absorption, mc.player.distanceTo(player))
         : String.format(Locale.ROOT, "%.1f HP  ·  %.1fm", hp, mc.player.distanceTo(player));
      this.id = player instanceof AbstractClientPlayer client ? client.getSkin().body().texturePath() : mc.player.getSkin().body().texturePath();

      for (int i = 0; i < EQUIPMENT_SLOTS.length; i++) {
         this.array[i] = player.getItemBySlot(EQUIPMENT_SLOTS[i]).copy();
      }
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor context, float partial) {
      if (!(mc.screen instanceof RepositoryGuiScreen)) {
         this.renderElement(context, partial);
      }
   }

   @Override
   public void renderElement(GuiGraphicsExtractor context, float partial) {
      if (this.isOn() && mc.player != null && mc.level != null && !mc.options.hideGui) {
         if (this.world == mc.level && this.value == mc.player) {
            long now = System.nanoTime();
            float delta = this.lastRenderTime == 0L
               ? 0.016666668F
               : Mth.clamp((float)(now - this.lastRenderTime) / 1e+09F, 0.0F, 0.1F);
            this.lastRenderTime = now;
            boolean editor = mc.screen instanceof RepositoryGuiScreen;
            float deathProgress = this.deathStartTime == 0L
               ? 0.0F
               : Mth.clamp(
                  (float)(now - this.deathStartTime) / (float)(this.deathTime.getValue() * 1e+09),
                  0.0F,
                  1.0F
               );
            boolean present = this.deathStartTime == 0L
               && this.target != null
               && !this.target.isRemoved()
               && this.target.isAlive()
               && (this.mode.is(PlayerInfo.Mode.Self) || this.isValidTarget((Entity)this.target) || editor);
            if (this.mode.is(PlayerInfo.Mode.Target) && !editor && present) {
               double x = Mth.lerp(partial, this.target.xOld, this.target.getX());
               double y = Mth.lerp(partial, this.target.yOld, this.target.getY()) + this.target.getBbHeight() * 0.6;
               double z = Mth.lerp(partial, this.target.zOld, this.target.getZ());
               Vec3 center = TextUtil.worldSpaceToScreenSpace(new Vec3(x, y, z));
               Camera camera = mc.gameRenderer.getMainCamera();
               double yaw = Math.toRadians(camera.yRot());
               double halfWidth = this.target.getBbWidth() * 0.5;
               Vec3 edge = TextUtil.worldSpaceToScreenSpace(new Vec3(x + Math.cos(yaw) * halfWidth, y, z + Math.sin(yaw) * halfWidth));
               if (center.z < 0.0
                  || center.z > 1.0
                  || edge.z < 0.0
                  || edge.z > 1.0) {
                  return;
               }

               this.followX = (float)Math.max(center.x, edge.x) + this.sideGap.getValueFloat();
               this.followY = (float)center.y - this.getElementHeight() * 0.5F;
               this.followValid = true;
               if (this.followX > mc.getWindow().getGuiScaledWidth()
                  || this.followY > mc.getWindow().getGuiScaledHeight()
                  || this.followY + this.getElementHeight() < 0.0F) {
                  return;
               }
            }

            this.fadeProgress = this.fadeProgress
               + ((present ? 1.0F : 0.0F) - this.fadeProgress)
                  * (1.0F - (float)Math.exp(-delta * 14.0F));
            if (this.deathStartTime != 0L) {
               this.fadeProgress = 1.0F - deathProgress;
            }

            this.displayHealthRatio = this.displayHealthRatio + (this.healthRatio - this.displayHealthRatio) * (1.0F - (float)Math.exp(-delta * 15.0F));
            this.lagHealthRatio = this.healthRatio > this.lagHealthRatio
               ? this.healthRatio
               : this.lagHealthRatio + (this.healthRatio - this.lagHealthRatio) * (1.0F - (float)Math.exp(-delta * 3.0F));
            if (this.id != null && !(this.fadeProgress < 0.015F)) {
               GuiDrawing.bind(context);
               context.pose().pushMatrix();

               try {
                  boolean follow = this.mode.is(PlayerInfo.Mode.Target) && !editor && this.followValid;
                  context.pose()
                     .translate(
                        follow ? this.followX : this.getElementX(),
                        (follow ? this.followY : this.elementY) + (1.0F - this.fadeProgress) * 5.0F
                     );
                  context.pose().scale(this.sliderSetting.getValueFloat(), this.sliderSetting.getValueFloat());
                  int h = this.getPanelHeight();
                  Render2DUtil.drawRect(
                     context.pose(), 0.0F, 0.0F, 136.0F, h, this.applyFadeAlpha(this.background.getValue().getRGB())
                  );
                  context.pose().pushMatrix();
                  context.pose().translate(22.0F, 22.0F);
                  context.pose()
                     .rotate(
                        (float)Math.toRadians(-45.0)
                           * (
                              1.0F
                                 - (float)Math.pow(1.0F - deathProgress, 3.0)
                           )
                     );
                  context.pose().translate(-22.0F, -22.0F);
                  context.blit(
                     RenderPipelines.GUI_TEXTURED,
                     this.id,
                     6,
                     6,
                     8.0F,
                     8.0F,
                     32,
                     32,
                     8,
                     8,
                     64,
                     64,
                     this.applyFadeAlpha(-1)
                  );
                  context.blit(
                     RenderPipelines.GUI_TEXTURED,
                     this.id,
                     6,
                     6,
                     40.0F,
                     8.0F,
                     32,
                     32,
                     8,
                     8,
                     64,
                     64,
                     this.applyFadeAlpha(-1)
                  );
                  context.pose().popMatrix();
                  if (this.showName.getValue() && this.deathStartTime == 0L) {
                     context.text(mc.font, mc.font.plainSubstrByWidth(this.name, 88), 44, 6, this.applyFadeAlpha(-1), false);
                  }

                  if (this.deathStartTime != 0L) {
                     context.pose().pushMatrix();
                     context.pose().translate(90.0F, this.getPanelHeight() * 0.5F);
                     context.pose().scale(1.5F, 1.5F);
                     context.text(mc.font, "ezzzzzzz", -mc.font.width("ezzzzzzz") / 2, -9 / 2, this.applyFadeAlpha(-1), false);
                     context.pose().popMatrix();
                  } else {
                     if (this.equipment.getValue()) {
                        for (int i = 0; i < 4; i++) {
                           int x = 44 + i * 21;
                           ItemStack armor = this.array[i + 1];
                           if (armor.isEmpty()) {
                              this.drawSlotOutline(context, i, x, 23);
                           } else if (this.fadeProgress > 0.15F) {
                              context.item(armor, x, 22);
                           }
                        }
                     }

                     int barY = h - 4;
                     context.fill(0, barY, 136, h, this.applyFadeAlpha(1429545226));
                     context.fill(0, barY, Math.round(136.0F * this.lagHealthRatio), h, this.applyFadeAlpha(-1602726865));
                     context.fill(0, barY, Math.round(136.0F * this.displayHealthRatio), h, this.applyFadeAlpha(this.accent.getValue().getRGB()));
                     if (this.absorptionRatio > 0.0F) {
                        context.fill(0, barY, Math.round(136.0F * this.absorptionRatio), barY + 1, this.applyFadeAlpha(-730254));
                     }
                  }
               } finally {
                  context.pose().popMatrix();
               }
            }
         }
      }
   }

   private void drawSlotOutline(GuiGraphicsExtractor context, int slot, int x, int y) {
      float[] path = SLOT_OUTLINE_PATHS[slot];
      int color = this.applyFadeAlpha(-1775395);

      for (int i = 0; i + 3 < path.length; i += 2) {
         if (slot != 3 || i != 12) {
            Render2DUtil.drawLine(context.pose(), x + path[i], y + path[i + 1], x + path[i + 2], y + path[i + 3], color, 1.0F);
         }
      }
   }

   private int applyFadeAlpha(int argb) {
      return Math.round((argb >>> 24) * this.fadeProgress) << 24 | argb & 16777215;
   }

   private int getPanelHeight() {
      return 46;
   }

   @Override
   public String getElementName() {
      return this.getChinese();
   }

   @Override
   public int getElementX() {
      return this.alignMode == HudElement.AlignMode.RIGHT ? this.elementX - this.getElementWidth() : this.elementX;
   }

   @Override
   public void setElementX(int x) {
      this.elementX = this.alignMode == HudElement.AlignMode.RIGHT ? x + this.getElementWidth() : x;
   }

   @Override
   public int getElementY() {
      return this.elementY;
   }

   @Override
   public void setElementY(int y) {
      this.elementY = y;
   }

   @Override
   public int getElementWidth() {
      return (int)Math.ceil(136.0 * this.sliderSetting.getValue());
   }

   @Override
   public int getElementHeight() {
      return (int)Math.ceil(this.getPanelHeight() * this.sliderSetting.getValue());
   }

   @Override
   public boolean isElementVisible() {
      return this.isOn();
   }

   @Override
   public HudElement.AlignMode getAlignMode() {
      return this.alignMode;
   }

   @Override
   public void setAlignMode(HudElement.AlignMode mode) {
      if (mode != this.alignMode) {
         int x = this.getElementX();
         this.alignMode = mode;
         this.setElementX(x);
      }
   }

   @Override
   public int getRightAnchorX() {
      return this.getElementX() + this.getElementWidth();
   }

   @Override
   public void setRightAnchorX(int x) {
      this.setElementX(x - this.getElementWidth());
   }

   @Override
   public String flowerConfigClassId() {
      return "PlayerInfo";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.range == setting) {
         return "range";
      } else if (this.sideGap == setting) {
         return "sideGap";
      } else if (this.deathTime == setting) {
         return "deathTime";
      } else if (this.sliderSetting == setting) {
         return "scale";
      } else if (this.showName == setting) {
         return "showName";
      } else if (this.equipment == setting) {
         return "equipment";
      } else if (this.background == setting) {
         return "background";
      } else {
         return this.accent == setting ? "accent" : super.flowerConfigSettingFieldId(setting);
      }
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      LivingEntity target2 = FlowerPortRuntime.validTarget(this.target);
      return target2 != null ? target2 : super.evelyn$runtimeTarget();
   }

   public enum Mode {
      Target,
      Self;
   }
}

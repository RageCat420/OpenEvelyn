package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.GameLeftEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.Render3DEvent;
import Evelyn.client.features.construction.BuildArea;
import Evelyn.client.features.construction.ConstructionRuntime;
import Evelyn.client.features.construction.ConstructionTask;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import java.awt.Color;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public abstract class ConstructionModule extends Module {
   private final Map<Setting, String> identities = new IdentityHashMap<>();
   public final StringSetting cornerA = this.setting(new StringSetting("CornerA", ""), "cornerA");
   public final StringSetting cornerB = this.setting(new StringSetting("CornerB", ""), "cornerB");
   public final BooleanSetting autoWalk = this.setting(new BooleanSetting("AutoWalk", true), "autoWalk");
   public final BooleanSetting packetMine = this.setting(new BooleanSetting("PacketMine", true), "packetMine");
   public final SliderSetting toolReserve = this.setting(
      new SliderSetting(
         "ToolReserve",
         10.0,
         1.0,
         100.0,
         1.0
      ),
      "toolReserve"
   );
   public final BooleanSetting stopWhenFull = this.setting(new BooleanSetting("StopWhenFull", true), "stopWhenFull");
   public final BooleanSetting scaffold = this.setting(new BooleanSetting("ScaffoldAssist", true), "scaffold");
   public final BooleanSetting cleanup = this.setting(new BooleanSetting("RecoverScaffold", true), "cleanup");
   public final StringSetting scaffoldBlock = this.setting(new StringSetting("ScaffoldBlock", "minecraft:cobblestone"), "scaffoldBlock");
   public final StringSetting protectedBlocks = this.setting(
      new StringSetting("ProtectedBlocks", "minecraft:beacon;minecraft:spawner;minecraft:obsidian"), "protectedBlocks"
   );
   public final BindSetting selectA = this.setting(new BindSetting("SelectA", -1), "selectA");
   public final BindSetting selectB = this.setting(new BindSetting("SelectB", -1), "selectB");
   public final BindSetting panel = this.setting(new BindSetting("ControlPanel", -1), "panel");
   private final Set<BindSetting> held = Collections.newSetFromMap(new IdentityHashMap<>());

   protected ConstructionModule(String text2, String text, String text3) {
      super(text2, text, Module.Category.Player);
      this.setChinese(text3);
   }

   protected final <T extends Setting> T setting(T newSetting, String text) {
      this.identities.put(newSetting, text);
      if (newSetting instanceof StringSetting stringSetting) {
         this.add(stringSetting);
      } else if (newSetting instanceof BooleanSetting booleanSetting) {
         this.add(booleanSetting);
      } else if (newSetting instanceof SliderSetting sliderSetting) {
         this.add(sliderSetting);
      } else if (newSetting instanceof BindSetting bindSetting2) {
         this.add(bindSetting2);
      } else {
         if (!(newSetting instanceof EnumSetting enumSetting)) {
            throw new IllegalArgumentException("Unsupported construction setting");
         }

         this.add(enumSetting);
      }

      return (T)newSetting;
   }

   public final BuildArea area() {
      return BuildArea.between(BuildArea.parse(this.cornerA.getValue()), BuildArea.parse(this.cornerB.getValue()));
   }

   public abstract ConstructionTask createTask();

   public String planFingerprint() {
      return this.getName() + "|" + this.area() + "|" + this.autoWalk.getValue() + "|" + this.scaffold.getValue() + "|" + this.cleanup.getValue();
   }

   @Override
   public void onEnable() {
      this.held.clear();
      this.sendMessage("§b建筑控制：使用 " + FlowerClient.getPrefix() + "build " + (this instanceof BuildClear ? "clear" : "auto") + " panel 打开面板；预览后开始施工。");
   }

   @Override
   public void onDisable() {
      ConstructionRuntime.disabled(this);
      this.held.clear();
   }

   @EventListener
   public void tickConstruction(ClientTickEvent event) {
      if (!event.isPost()) {
         if (!nullCheck() && mc.screen == null) {
            if (this.pressed(this.selectA) && mc.hitResult instanceof BlockHitResult blockHitResult2) {
               this.cornerA.setValue(ConstructionTask.coordinates(blockHitResult2.getBlockPos()));
            }

            if (this.pressed(this.selectB) && mc.hitResult instanceof BlockHitResult blockHitResult) {
               this.cornerB.setValue(ConstructionTask.coordinates(blockHitResult.getBlockPos()));
            }

            if (this.pressed(this.panel)) {
               ConstructionRuntime.open(this);
            }
         }

         ConstructionRuntime.tick(this);
      }
   }

   private boolean pressed(BindSetting bindSetting2) {
      if (!bindSetting2.isPressed()) {
         this.held.remove(bindSetting2);
         return false;
      } else {
         return this.held.add(bindSetting2);
      }
   }

   @EventListener
   public void constructionPacket(PacketEvent.MainReceive mainReceive) {
      ConstructionRuntime.receive(this, mainReceive.getPacket());
   }

   @EventListener
   public void constructionLeave(GameLeftEvent event) {
      ConstructionRuntime.leave(this);
   }

   @EventListener
   public void constructionRender(Render3DEvent event) {
      if (!nullCheck()) {
         try {
            ConstructionTask constructionTask = ConstructionRuntime.task(this);
            BuildArea buildArea = constructionTask == null ? this.area() : constructionTask.area;
            Color color = new Color(75, 185, 235, 160);
            event.drawBox(new AABB(Vec3.atLowerCornerOf(buildArea.min()), Vec3.atLowerCornerOf(buildArea.max().offset(1, 1, 1))), color);
            if (constructionTask != null && constructionTask.target() != null) {
               event.drawBox(new AABB(constructionTask.target()), new Color(255, 190, 70, 220));
            }
         } catch (IllegalArgumentException error) {
         }
      }
   }

   @Override
   public String getInfo() {
      ConstructionTask constructionTask = ConstructionRuntime.task(this);
      return constructionTask == null ? "Preview" : constructionTask.phase() + " " + constructionTask.completed();
   }

   @Override
   public String flowerConfigClassId() {
      return this.getName();
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting2) {
      if (setting2 == this.drawn) {
         return "drawn";
      } else {
         return setting2 == this.getBindSetting() ? "bindSetting" : this.identities.get(setting2);
      }
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      return null;
   }
}

package Evelyn.client.features.construction;

import Evelyn.client.FlowerClient;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class ConstructionModules {
   private final Map<Module, Boolean> originalStates = new LinkedHashMap<>();
   private final Map<BooleanSetting, Boolean> originalSettings = new LinkedHashMap<>();
   private Module speed;
   private Module scaffold;
   private Module printer;
   private boolean packetMining;

   public Module module(String text) {
      return FlowerClient.MODULE == null
         ? null
         : FlowerClient.MODULE.getModules().stream().filter(candidate -> candidate.getName().equals(text)).findFirst().orElse(null);
   }

   public void acquire(boolean packetMiningEnabled) {
      if (!this.originalStates.isEmpty()) {
         throw new IllegalStateException("施工已占用模块，请先释放");
      }

      this.packetMining = packetMiningEnabled;
      this.speed = this.module("SpeedMine");
      this.scaffold = this.module("Scaffold");
      this.printer = this.module("LitematicaPrinter");
      if (this.manualMine()) {
         throw new IllegalStateException("请先结束玩家手动挖掘，再开始施工");
      }

      this.stopMining();

      for (Module module2 : FlowerClient.MODULE.getModules()) {
         boolean contains2 = Set.of("Movement", "Combat", "Mace", "Spear").contains(module2.getCategory().name())
            || module2.getCategory() == Module.Category.Player && !Set.of("SpeedMine", "BuildClear", "AutoBuilder").contains(module2.getName())
            || Set.of("AutoSignIn", "AutoPot", "Freecam", "Bot").contains(module2.getName());
         if (contains2 || module2 == this.speed) {
            this.originalStates.put(module2, module2.isOn());
         }
      }

      this.pauseConflicts();
      if (this.speed != null) {
         for (Setting setting : this.speed.getSettings()) {
            if (setting instanceof BooleanSetting booleanSetting
               && Set.of("Crystal", "SetAir", "NoCollide", "DoubleBreak", "MineAir", "Instant", "PreferWeb", "PreferHead").contains(setting.getName())) {
               this.originalSettings.put(booleanSetting, booleanSetting.getValue());
               booleanSetting.setValueWithoutTask(false);
            }
         }

         if (packetMiningEnabled && this.speed.isOff()) {
            this.speed.enable();
         }
      }

      this.pauseConflicts();
      if (packetMiningEnabled && (this.speed == null || this.speed.isOff())) {
         throw new IllegalStateException("SpeedMine 不可用，无法开始发包施工");
      }
   }

   private void pauseConflicts() {
      for (int index = 0; index < 8; index++) {
         for (Module module2 : this.originalStates.keySet()) {
            if ((module2 != this.speed || !this.packetMining) && module2.isOn()) {
               module2.disable();
            }
         }

         if (this.originalStates.keySet().stream().noneMatch(candidate -> (candidate != this.speed || !this.packetMining) && candidate.isOn())) {
            return;
         }
      }

      throw new IllegalStateException("冲突模块无法稳定暂停，请手动关闭后再施工");
   }

   public boolean wasReenabled() {
      return this.originalStates.keySet().stream().anyMatch(module2 -> module2 == this.speed ? module2.isOn() != this.packetMining : module2.isOn());
   }

   public boolean mine(BlockPos pos) {
      if (this.speed != null && !this.speed.isOff()) {
         invoke(this.speed, "mine", new Class[]{BlockPos.class}, pos);
         return true;
      } else {
         return false;
      }
   }

   public boolean manualMine() {
      return this.speed != null && this.speed.isOn() && Boolean.TRUE.equals(invoke(this.speed, "shouldPauseForManualTarget", new Class[0]));
   }

   public int miningTool(BlockPos pos) {
      return this.speed != null && !this.speed.isOff() ? (Integer)invoke(this.speed, "getTool", new Class[]{BlockPos.class}, pos) : -1;
   }

   public void stopMining() {
      if (this.speed != null && this.speed.isOn()) {
         invoke(this.speed, "cancelAutomatedMining", new Class[0]);
      }
   }

   public boolean placeProjection(BlockPos pos, BlockState state2) {
      if (this.printer == null) {
         return false;
      }

      try {
         Object support = method(this.printer.getClass(), "findSupport", BlockPos.class, BlockState.class).invoke(this.printer, pos, state2);
         int blockIndex = (Integer)method(this.printer.getClass(), "findBlock", Block.class).invoke(this.printer, state2.getBlock());
         if (support != null && blockIndex >= 0) {
            Class type = Class.forName(this.printer.getClass().getName() + "$Placement", true, this.printer.getClass().getClassLoader());
            Constructor constructor = type.getDeclaredConstructor(BlockPos.class, BlockState.class);
            constructor.setAccessible(true);
            return Boolean.TRUE
               .equals(
                  method(this.printer.getClass(), "place", type, Direction.class, int.class).invoke(this.printer, constructor.newInstance(pos, state2), support, blockIndex)
               );
         } else {
            return false;
         }
      } catch (ReflectiveOperationException error) {
         throw new IllegalStateException("当前投影打印机接口不兼容", error);
      }
   }

   public boolean placeScaffold(BlockPos pos) {
      if (this.scaffold == null) {
         return false;
      }

      BooleanSetting booleanSetting = null;
      boolean previousYawStep = false;

      for (Setting setting : this.scaffold.getSettings()) {
         if (setting.getName().equals("YawStep") && setting instanceof BooleanSetting booleanSetting2) {
            booleanSetting = booleanSetting2;
            previousYawStep = booleanSetting2.getValue();
            booleanSetting2.setValueWithoutTask(false);
            break;
         }
      }

      try {
         return Boolean.TRUE.equals(invoke(this.scaffold, "b", new Class[]{BlockPos.class}, pos));
      } finally {
         if (booleanSetting != null) {
            booleanSetting.setValueWithoutTask(previousYawStep);
         }
      }
   }

   public void release() {
      RuntimeException error3 = null;

      try {
         this.stopMining();
      } catch (RuntimeException error2) {
         error3 = error2;
      } finally {
         this.originalSettings.forEach(BooleanSetting::setValueWithoutTask);
         this.originalSettings.clear();
         boolean empty = this.originalStates.isEmpty();

         try {
            for (int index = 0; index < 8 && !empty; index++) {
               for (Entry entry : this.originalStates.entrySet()) {
                  try {
                     if (((Module)entry.getKey()).isOn() != (Boolean)entry.getValue()) {
                        if ((Boolean)entry.getValue()) {
                           ((Module)entry.getKey()).enable();
                        } else {
                           ((Module)entry.getKey()).disable();
                        }
                     }
                  } catch (RuntimeException error) {
                     if (error3 == null) {
                        error3 = error;
                     }
                  }
               }

               empty = this.originalStates.entrySet().stream().allMatch(entry2 -> entry2.getKey().isOn() == entry2.getValue());
            }

            if (!empty && error3 == null) {
               new IllegalStateException("施工已停止，部分模块无法恢复，请检查授权或手动恢复");
            }
         } finally {
            this.originalStates.clear();
         }
      }

      if (error3 != null) {
         throw error3;
      }
   }

   private static Method method(Class<?> type, String text, Class<?>... array) throws ReflectiveOperationException {
      Method method2 = type.getDeclaredMethod(text, array);
      method2.setAccessible(true);
      return method2;
   }

   private static Object invoke(Object target, String text, Class<?>[] array2, Object... array) {
      try {
         return method(target.getClass(), text, array2).invoke(target, array);
      } catch (InvocationTargetException error2) {
         throw new IllegalStateException("施工联动执行失败：" + text, error2.getCause());
      } catch (ReflectiveOperationException error) {
         throw new IllegalStateException("施工联动接口不存在：" + text, error);
      }
   }
}

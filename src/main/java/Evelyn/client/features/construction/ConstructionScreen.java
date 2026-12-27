package Evelyn.client.features.construction;

import Evelyn.client.mod.modules.impl.player.BuildClear;
import Evelyn.client.mod.modules.impl.player.ConstructionModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ConstructionScreen extends Screen {
   private final ConstructionModule module;
   private EditBox editBox;
   private EditBox editBox2;
   private String message = "输入两角坐标，先预览再开始。";

   public ConstructionScreen(ConstructionModule constructionModule) {
      super(Component.literal("Evelyn · " + (constructionModule instanceof BuildClear ? "建筑清场" : "自动建筑")));
      this.module = constructionModule;
   }

   protected void init() {
      int width2 = this.width / 2 - 150;
      int topY = Math.max(20, this.height / 2 - 105);
      this.editBox = (EditBox)this.addRenderableWidget(new EditBox(this.font, width2, topY + 30, 300, 24, Component.literal("角点 A：X Y Z")));
      this.editBox.setMaxLength(100);
      this.editBox.setValue(this.module.cornerA.getValue());
      this.editBox2 = (EditBox)this.addRenderableWidget(new EditBox(this.font, width2, topY + 70, 300, 24, Component.literal("角点 B：X Y Z")));
      this.editBox2.setMaxLength(100);
      this.editBox2.setValue(this.module.cornerB.getValue());
      this.button("预览", width2, topY + 106, 96, () -> {
         this.sync();
         ConstructionRuntime.preview(this.module);
         ConstructionTask currentTask = ConstructionRuntime.task(this.module);
         this.message = "选区 " + currentTask.area.volume() + " 格，蓝图 " + currentTask.blueprint.size() + " 格；地面/保护规则见模块设置。";
      });
      this.button("开始", width2 + 102, topY + 106, 96, () -> {
         this.sync();
         this.minecraft.setScreen(null);
         ConstructionRuntime.start(this.module);
      });
      this.button("继续记录", width2 + 204, topY + 106, 96, () -> {
         this.minecraft.setScreen(null);
         ConstructionRuntime.resume(this.module);
      });
      this.button("暂停并保存", width2, topY + 140, 147, () -> {
         ConstructionRuntime.pause(this.module);
         this.message = "已暂停；继续前请关闭界面。";
      });
      this.button("取消施工", width2 + 153, topY + 140, 147, () -> {
         ConstructionRuntime.cancel(this.module);
         this.message = "已取消；已放置或挖掉的方块保留。";
      });
      this.button("返回游戏", width2, topY + 174, 300, () -> {
         this.sync();
         this.minecraft.setScreen(null);
      });
   }

   private void sync() {
      this.module.cornerA.setValue(this.editBox.getValue());
      this.module.cornerB.setValue(this.editBox2.getValue());
   }

   private void button(String text, int x, int y, int width, ConstructionScreen.Action action) {
      this.addRenderableWidget(Button.builder(Component.literal(text), buttonWidget -> {
         try {
            action.run();
         } catch (Exception error) {
            this.message = "操作失败：" + error.getMessage();
            if (this.minecraft.screen != this) {
               this.minecraft.setScreen(this);
            }
         }
      }).bounds(x, y, width, 26).build());
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      this.extractTransparentBackground(graphics);
      int width2 = this.width / 2 - 150;
      int topY = Math.max(20, this.height / 2 - 105);
      graphics.fill(width2 - 12, topY - 12, width2 + 312, topY + 212, -435152856);
      graphics.text(this.font, this.title, width2, topY - 2, -9119250, true);
      graphics.text(this.font, Component.literal("角点 A（含边界）"), width2, topY + 17, -2958618, false);
      graphics.text(this.font, Component.literal("角点 B（含边界）"), width2, topY + 57, -2958618, false);
      super.extractRenderState(graphics, mouseX, mouseY, delta);
      ConstructionTask constructionTask = ConstructionRuntime.task(this.module);
      String text2 = constructionTask == null ? this.message : constructionTask.status();
      graphics.text(
         this.font,
         Component.literal(this.font.plainSubstrByWidth(text2, Math.max(240, this.width - 32))),
         16,
         Math.min(this.height - 15, topY + 213),
         -12664,
         true
      );
      if (constructionTask != null && !this.message.isEmpty()) {
         graphics.text(
            this.font,
            Component.literal(this.font.plainSubstrByWidth(this.message, Math.max(240, this.width - 32))),
            16,
            Math.min(this.height - 28, topY + 200),
            -3287323,
            false
         );
      }
   }

   private interface Action {
      void run() throws Exception;
   }
}

package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.GameLeftEvent;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;

public final class JoinKill extends Module {
   private ClientPacketListener connection;
   private LocalPlayer commandPlayer;
   private JoinKill.Phase phase = JoinKill.Phase.DONE;
   private int deathWaitTicks;

   public JoinKill() {
      super("JoinKill", "Sends /kill once on joining a server, then automatically respawns.", Module.Category.Misc);
      this.setChinese("入服自杀重生");
   }

   @Override
   public void onEnable() {
      this.reset();
      this.connection = mc.getConnection();
   }

   @Override
   public void onDisable() {
      this.reset();
   }

   @EventListener
   public void onLeave(GameLeftEvent event) {
      this.reset();
   }

   private void reset() {
      this.connection = null;
      this.commandPlayer = null;
      this.phase = JoinKill.Phase.DONE;
      this.deathWaitTicks = 0;
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost()) {
         ClientPacketListener clientPacketListener = mc.getConnection();
         if (clientPacketListener == null) {
            this.reset();
         } else {
            if (clientPacketListener != this.connection) {
               this.reset();
               this.connection = clientPacketListener;
               this.phase = JoinKill.Phase.WAIT_SPAWN;
            }

            if (this.phase != JoinKill.Phase.DONE && !nullCheck() && !mc.hasSingleplayerServer()) {
               if (this.phase == JoinKill.Phase.WAIT_SPAWN) {
                  if (mc.player.isDeadOrDying()) {
                     this.respawn();
                  } else if (mc.player.isAlive()) {
                     this.commandPlayer = mc.player;
                     this.phase = JoinKill.Phase.WAIT_DEATH;
                     this.connection.sendCommand("kill");
                  }
               } else if (mc.player != this.commandPlayer) {
                  this.phase = JoinKill.Phase.DONE;
                  this.commandPlayer = null;
               } else if (mc.player.isDeadOrDying()) {
                  this.respawn();
               } else if (++this.deathWaitTicks >= 200) {
                  this.phase = JoinKill.Phase.DONE;
                  this.commandPlayer = null;
               }
            }
         }
      }
   }

   private void respawn() {
      this.phase = JoinKill.Phase.DONE;
      this.commandPlayer = null;
      mc.player.respawn();
      if (mc.screen instanceof DeathScreen) {
         mc.setScreen(null);
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "JoinKill";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (setting == this.drawn) {
         return "drawn";
      } else {
         return setting == this.getBindSetting() ? "bindSetting" : null;
      }
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      return null;
   }

   private enum Phase {
      DONE,
      WAIT_SPAWN,
      WAIT_DEATH;
   }
}

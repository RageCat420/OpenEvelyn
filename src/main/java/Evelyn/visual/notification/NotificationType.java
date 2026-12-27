package Evelyn.visual.notification;

import Evelyn.visual.ui.UiTheme;

public enum NotificationType {
   INFO(UiTheme.INFO),
   SUCCESS(UiTheme.SUCCESS),
   WARNING(UiTheme.WARNING),
   ERROR(UiTheme.DANGER);

   private final int color;

   NotificationType(int color) {
      this.color = color;
   }

   public int color() {
      return this.color;
   }
}

package Evelyn.visual.notification;

import Evelyn.visual.ui.hud.Notifications;
import java.util.ArrayList;
import java.util.List;

public final class NotificationManager {
   public static final NotificationManager INSTANCE = new NotificationManager();
   private static final int QUEUE_LIMIT = 24;
   private final List<NotificationManager.Entry> entries = new ArrayList<>();
   private final ThreadLocal<Integer> moduleFeedbackSuppression = ThreadLocal.withInitial(() -> 0);
   private boolean ready;
   private NotificationManager.Entry[] menuEntries;
   private float[] menuX;
   private float[] menuY;
   private float menuWidth;
   private float menuHeight;
   private int menuCount;
   private Object menuOwner;
   private long menuFrame;

   private NotificationManager() {
   }

   public synchronized void start() {
      this.entries.clear();
      this.ready = true;
   }

   public synchronized void clear() {
      this.entries.clear();
   }

   public synchronized void post(NotificationType notificationType, String text, String text4) {
      if (this.ready && Notifications.INSTANCE.isEnabled()) {
         String text3 = sanitize(text, "Setsuna");
         String text2 = sanitize(text4, "Updated");
         long now = System.currentTimeMillis();
         if (!this.entries.isEmpty()) {
            NotificationManager.Entry entry = this.entries.getFirst();
            if (entry.title.equals(text3) && entry.message.equals(text2) && now - entry.createdAt < 350L) {
               return;
            }
         }

         this.entries.addFirst(new NotificationManager.Entry(notificationType == null ? NotificationType.INFO : notificationType, text3, text2, now));

         while (this.entries.size() > 24) {
            this.entries.removeLast();
         }
      }
   }

   public synchronized void moduleState(String text, boolean enabled) {
      if (this.moduleFeedbackSuppression.get() <= 0 && this.ready && Notifications.INSTANCE.isEnabled() && Notifications.INSTANCE.moduleState.get()) {
         String text3 = sanitize(text, "Setsuna");
         String text2 = enabled ? "Enabled" : "Disabled";
         NotificationType notificationType = enabled ? NotificationType.SUCCESS : NotificationType.WARNING;
         long now = System.currentTimeMillis();

         for (NotificationManager.Entry entry : this.entries) {
            if (entry.moduleState && entry.title.equals(text3)) {
               entry.type = notificationType;
               entry.message = text2;
               entry.createdAt = now;
               if (entry.visibleAt > 0L) {
                  entry.visibleAt = Math.max(1L, now - 190L);
               }

               return;
            }
         }

         NotificationManager.Entry entry2 = new NotificationManager.Entry(notificationType, text3, text2, now);
         entry2.moduleState = true;
         this.entries.addFirst(entry2);

         while (this.entries.size() > 24) {
            this.entries.removeLast();
         }
      }
   }

   public synchronized void moduleAction(String text) {
      if (this.moduleFeedbackSuppression.get() <= 0 && this.ready && Notifications.INSTANCE.isEnabled() && Notifications.INSTANCE.moduleActions.get()) {
         this.post(NotificationType.INFO, text, "Opened");
      }
   }

   public void withoutModuleFeedback(Runnable action) {
      int moduleFeedbackSuppression2 = this.moduleFeedbackSuppression.get();
      this.moduleFeedbackSuppression.set(moduleFeedbackSuppression2 + 1);

      try {
         action.run();
      } finally {
         if (moduleFeedbackSuppression2 == 0) {
            this.moduleFeedbackSuppression.remove();
         } else {
            this.moduleFeedbackSuppression.set(moduleFeedbackSuppression2);
         }
      }
   }

   public synchronized List<NotificationManager.Entry> visible(long lifetime, int pixelPadding) {
      long now = System.currentTimeMillis();
      long effectiveLifetime = Math.max(250L, lifetime);
      this.entries.removeIf(notificationEntry -> notificationEntry.visibleAt > 0L && now - notificationEntry.visibleAt >= effectiveLifetime);
      int count = Math.min(Math.max(0, pixelPadding), this.entries.size());
      ArrayList list = new ArrayList(count);

      for (int index = 0; index < count; index++) {
         NotificationManager.Entry entry = this.entries.get(index);
         if (entry.visibleAt == 0L) {
            entry.visibleAt = now;
         }

         list.add(entry);
      }

      return list;
   }

   private static String sanitize(String text2, String text) {
      return text2 != null && !text2.isBlank() ? text2.replace('\n', ' ').replace('\r', ' ').trim() : text;
   }

   public synchronized void beginMenuFrame(Object owner) {
      this.menuCount = 0;
      this.menuOwner = owner;
      this.menuFrame = System.nanoTime();
      if (owner != null && this.menuEntries == null) {
         this.menuEntries = new NotificationManager.Entry[6];
         this.menuX = new float[6];
         this.menuY = new float[6];
      }
   }

   public synchronized void menuBounds(NotificationManager.Entry entry, float x, float y, float width, float height) {
      if (this.menuOwner != null && this.menuCount < this.menuEntries.length) {
         this.menuEntries[this.menuCount] = entry;
         this.menuX[this.menuCount] = x;
         this.menuY[this.menuCount++] = y;
         this.menuWidth = width;
         this.menuHeight = height;
      }
   }

   public synchronized NotificationManager.Entry menuHit(float mouseX, float mouseY, Object owner) {
      if (owner != null && owner == this.menuOwner && System.nanoTime() - this.menuFrame <= 300000000L) {
         for (int index = 0; index < this.menuCount; index++) {
            if (mouseX >= this.menuX[index]
               && mouseX <= this.menuX[index] + this.menuWidth
               && mouseY >= this.menuY[index]
               && mouseY <= this.menuY[index] + this.menuHeight
               && this.entries.contains(this.menuEntries[index])) {
               return this.menuEntries[index];
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public synchronized void dismiss(NotificationManager.Entry entry) {
      if (entry != null) {
         this.entries.remove(entry);
      }
   }

   public static final class Entry {
      private volatile NotificationType type;
      private final String title;
      private volatile String message;
      private volatile long createdAt;
      private volatile long visibleAt;
      private boolean moduleState;

      private Entry(NotificationType notificationType, String text2, String text, long createdTime) {
         this.type = notificationType;
         this.title = text2;
         this.message = text;
         this.createdAt = createdTime;
      }

      public NotificationType type() {
         return this.type;
      }

      public String title() {
         return this.title;
      }

      public String message() {
         return this.message;
      }

      public long visibleAt() {
         return this.visibleAt;
      }
   }
}

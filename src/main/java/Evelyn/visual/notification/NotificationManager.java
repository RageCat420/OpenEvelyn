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
         long var6 = System.currentTimeMillis();
         if (!this.entries.isEmpty()) {
            NotificationManager.Entry entry = this.entries.getFirst();
            if (entry.title.equals(text3) && entry.message.equals(text2) && var6 - entry.createdAt < 350L) {
               return;
            }
         }

         this.entries.addFirst(new NotificationManager.Entry(notificationType == null ? NotificationType.INFO : notificationType, text3, text2, var6));

         while (this.entries.size() > 24) {
            this.entries.removeLast();
         }
      }
   }

   public synchronized void moduleState(String text, boolean var2) {
      if (this.moduleFeedbackSuppression.get() <= 0 && this.ready && Notifications.INSTANCE.isEnabled() && Notifications.INSTANCE.moduleState.get()) {
         String text3 = sanitize(text, "Setsuna");
         String text2 = var2 ? "Enabled" : "Disabled";
         NotificationType notificationType = var2 ? NotificationType.SUCCESS : NotificationType.WARNING;
         long var6 = System.currentTimeMillis();

         for (NotificationManager.Entry entry : this.entries) {
            if (entry.moduleState && entry.title.equals(text3)) {
               entry.type = notificationType;
               entry.message = text2;
               entry.createdAt = var6;
               if (entry.visibleAt > 0L) {
                  entry.visibleAt = Math.max(1L, var6 - 190L);
               }

               return;
            }
         }

         NotificationManager.Entry entry2 = new NotificationManager.Entry(notificationType, text3, text2, var6);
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
      int var2 = this.moduleFeedbackSuppression.get();
      this.moduleFeedbackSuppression.set(var2 + 1);

      try {
         action.run();
      } finally {
         if (var2 == 0) {
            this.moduleFeedbackSuppression.remove();
         } else {
            this.moduleFeedbackSuppression.set(var2);
         }
      }
   }

   public synchronized List<NotificationManager.Entry> visible(long var1, int var3) {
      long var4 = System.currentTimeMillis();
      long var6 = Math.max(250L, var1);
      this.entries.removeIf(var4x -> var4x.visibleAt > 0L && var4 - var4x.visibleAt >= var6);
      int count = Math.min(Math.max(0, var3), this.entries.size());
      ArrayList list = new ArrayList(count);

      for (int index = 0; index < count; index++) {
         NotificationManager.Entry entry = this.entries.get(index);
         if (entry.visibleAt == 0L) {
            entry.visibleAt = var4;
         }

         list.add(entry);
      }

      return list;
   }

   private static String sanitize(String text2, String text) {
      return text2 != null && !text2.isBlank() ? text2.replace('\n', ' ').replace('\r', ' ').trim() : text;
   }

   public synchronized void beginMenuFrame(Object value) {
      this.menuCount = 0;
      this.menuOwner = value;
      this.menuFrame = System.nanoTime();
      if (value != null && this.menuEntries == null) {
         this.menuEntries = new NotificationManager.Entry[6];
         this.menuX = new float[6];
         this.menuY = new float[6];
      }
   }

   public synchronized void menuBounds(NotificationManager.Entry entry, float var2, float var3, float var4, float var5) {
      if (this.menuOwner != null && this.menuCount < this.menuEntries.length) {
         this.menuEntries[this.menuCount] = entry;
         this.menuX[this.menuCount] = var2;
         this.menuY[this.menuCount++] = var3;
         this.menuWidth = var4;
         this.menuHeight = var5;
      }
   }

   public synchronized NotificationManager.Entry menuHit(float var1, float var2, Object value) {
      if (value != null && value == this.menuOwner && System.nanoTime() - this.menuFrame <= 300000000L) {
         for (int index = 0; index < this.menuCount; index++) {
            if (var1 >= this.menuX[index]
               && var1 <= this.menuX[index] + this.menuWidth
               && var2 >= this.menuY[index]
               && var2 <= this.menuY[index] + this.menuHeight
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

      private Entry(NotificationType notificationType, String text2, String text, long var4) {
         this.type = notificationType;
         this.title = text2;
         this.message = text;
         this.createdAt = var4;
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

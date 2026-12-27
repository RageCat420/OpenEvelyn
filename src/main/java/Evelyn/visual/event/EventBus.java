package Evelyn.visual.event;

import Evelyn.visual.Setsuna;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

public final class EventBus {
   public static final EventBus INSTANCE = new EventBus();
   private final Map<Class<?>, CopyOnWriteArrayList<EventBus.Handler>> handlers = new ConcurrentHashMap<>();
   private final Map<Class<?>, List<Method>> methodCache = new ConcurrentHashMap<>();

   private EventBus() {
   }

   public void subscribe(Object value) {
      for (Method method : this.scan(value.getClass())) {
         Class type = method.getParameterTypes()[0];
         EventBus.Handler handler = new EventBus.Handler(value, method, method.getAnnotation(Listen.class).priority());
         CopyOnWriteArrayList<EventBus.Handler> list = this.handlers.computeIfAbsent(type, type2 -> new CopyOnWriteArrayList<>());
         this.insertByPriority(list, handler);
      }
   }

   public void unsubscribe(Object value) {
      for (CopyOnWriteArrayList<EventBus.Handler> list : this.handlers.values()) {
         list.removeIf(var1x -> var1x.target == value);
      }
   }

   public <T extends Event> T post(T var1) {
      return this.postTo((T)var1, value -> true);
   }

   public <T extends Event> T postTo(T var1, Predicate<Object> predicate) {
      CopyOnWriteArrayList<EventBus.Handler> list = this.handlers.get(var1.getClass());
      if (list == null) {
         return (T)var1;
      }

      boolean var4 = var1 instanceof CancellableEvent;

      for (EventBus.Handler handler : list) {
         if (predicate.test(handler.target)) {
            handler.invoke(var1);
            if (var4 && ((CancellableEvent)var1).isCancelled()) {
               break;
            }
         }
      }

      return (T)var1;
   }

   private void insertByPriority(CopyOnWriteArrayList<EventBus.Handler> list, EventBus.Handler handler) {
      int var3 = 0;

      while (var3 < list.size() && ((EventBus.Handler)list.get(var3)).priority >= handler.priority) {
         var3++;
      }

      list.add(var3, handler);
   }

   private List<Method> scan(Class<?> type) {
      return this.methodCache.computeIfAbsent(type, EventBus::collectListenMethods);
   }

   private static List<Method> collectListenMethods(Class<?> type) {
      ArrayList list = new ArrayList();

      for (Class type2 = type; type2 != null && type2 != Object.class; type2 = type2.getSuperclass()) {
         for (Method method2 : type2.getDeclaredMethods()) {
            if (method2.isAnnotationPresent(Listen.class)) {
               if (Modifier.isStatic(method2.getModifiers())) {
                  throw new IllegalArgumentException("@Listen method must not be static: " + method2);
               }

               if (method2.getParameterCount() != 1 || !Event.class.isAssignableFrom(method2.getParameterTypes()[0])) {
                  throw new IllegalArgumentException("@Listen method must take a single Event parameter: " + method2);
               }

               method2.setAccessible(true);
               list.add(method2);
            }
         }
      }

      return List.copyOf(list);
   }

   private static final class Handler {
      private final Object target;
      private final Method method;
      private final int priority;

      private Handler(Object value, Method method2, int var3) {
         this.target = value;
         this.method = method2;
         this.priority = var3;
      }

      private void invoke(Event event) {
         try {
            this.method.invoke(this.target, event);
         } catch (Throwable error2) {
            Setsuna.LOGGER.error("Event handler {} threw while handling {}", this.method, event.getClass().getSimpleName(), error2);
         }
      }
   }
}

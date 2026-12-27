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

   public void subscribe(Object listener) {
      for (Method method : this.scan(listener.getClass())) {
         Class type = method.getParameterTypes()[0];
         EventBus.Handler handler = new EventBus.Handler(listener, method, method.getAnnotation(Listen.class).priority());
         CopyOnWriteArrayList<EventBus.Handler> list = this.handlers.computeIfAbsent(type, type2 -> new CopyOnWriteArrayList<>());
         this.insertByPriority(list, handler);
      }
   }

   public void unsubscribe(Object listener) {
      for (CopyOnWriteArrayList<EventBus.Handler> list : this.handlers.values()) {
         list.removeIf(registeredHandler -> registeredHandler.target == listener);
      }
   }

   public <T extends Event> T post(T event) {
      return this.postTo((T)event, target -> true);
   }

   public <T extends Event> T postTo(T event, Predicate<Object> predicate) {
      CopyOnWriteArrayList<EventBus.Handler> list = this.handlers.get(event.getClass());
      if (list == null) {
         return (T)event;
      }

      boolean instance = event instanceof CancellableEvent;

      for (EventBus.Handler handler : list) {
         if (predicate.test(handler.target)) {
            handler.invoke(event);
            if (instance && ((CancellableEvent)event).isCancelled()) {
               break;
            }
         }
      }

      return (T)event;
   }

   private void insertByPriority(CopyOnWriteArrayList<EventBus.Handler> list, EventBus.Handler handler) {
      int index = 0;

      while (index < list.size() && ((EventBus.Handler)list.get(index)).priority >= handler.priority) {
         index++;
      }

      list.add(index, handler);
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

      private Handler(Object listener, Method method2, int z) {
         this.target = listener;
         this.method = method2;
         this.priority = z;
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

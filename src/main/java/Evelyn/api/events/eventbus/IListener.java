package Evelyn.api.events.eventbus;

public interface IListener {
   void call(Object value);

   Class<?> getTarget();

   int getPriority();

   boolean isStatic();
}

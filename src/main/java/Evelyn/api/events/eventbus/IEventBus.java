package Evelyn.api.events.eventbus;

public interface IEventBus {
   void registerLambdaFactory(LambdaListener.Factory factory);

   <T> T post(T event);

   <T extends ICancellable> T post(T event);

   void subscribe(Object listener);

   void subscribe(Class<?> type);

   void subscribe(IListener iListener);

   void unsubscribe(Object listener);

   void unsubscribe(Class<?> type);

   void unsubscribe(IListener iListener);
}

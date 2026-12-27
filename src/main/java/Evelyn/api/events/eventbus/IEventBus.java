package Evelyn.api.events.eventbus;

public interface IEventBus {
   void registerLambdaFactory(LambdaListener.Factory factory);

   <T> T post(T var1);

   <T extends ICancellable> T post(T var1);

   void subscribe(Object value);

   void subscribe(Class<?> type);

   void subscribe(IListener iListener);

   void unsubscribe(Object value);

   void unsubscribe(Class<?> type);

   void unsubscribe(IListener iListener);
}

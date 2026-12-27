package Evelyn.visual.event.events;

import Evelyn.visual.event.Event;

public abstract class TickEvent extends Event {
   public static final class Post extends TickEvent {
   }

   public static final class Pre extends TickEvent {
   }
}

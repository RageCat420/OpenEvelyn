package Evelyn.client.api.utils.player;

import java.util.WeakHashMap;
import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;

public final class InputCompatibility {
   private static final WeakHashMap<ClientInput, InputCompatibility.State> STATES = new WeakHashMap<>();

   private InputCompatibility() {
   }

   private static InputCompatibility.State state(ClientInput input) {
      InputCompatibility.State state = STATES.get(input);
      if (state == null || state.keys != input.keyPresses) {
         state = new InputCompatibility.State(input.keyPresses);
         STATES.put(input, state);
      }

      return state;
   }

   public static synchronized void refresh(ClientInput input) {
      STATES.put(input, new InputCompatibility.State(input.keyPresses));
   }

   public static synchronized float forward(ClientInput input) {
      return state(input).forward;
   }

   public static synchronized float strafe(ClientInput input) {
      return state(input).strafe;
   }

   public static boolean jumping(ClientInput input) {
      return input.keyPresses.jump();
   }

   public static boolean sneaking(ClientInput input) {
      return input.keyPresses.shift();
   }

   public static boolean forwardKey(ClientInput input) {
      return input.keyPresses.forward();
   }

   public static boolean backwardKey(ClientInput input) {
      return input.keyPresses.backward();
   }

   public static boolean leftKey(ClientInput input) {
      return input.keyPresses.left();
   }

   public static boolean rightKey(ClientInput input) {
      return input.keyPresses.right();
   }

   public static synchronized void setForward(ClientInput input, float forwardValue) {
      InputCompatibility.State state = state(input);
      state.forward = forwardValue;
      updateAxes(input, state);
   }

   public static synchronized void setStrafe(ClientInput input, float strafeValue) {
      InputCompatibility.State state = state(input);
      state.strafe = strafeValue;
      updateAxes(input, state);
   }

   private static void updateAxes(ClientInput input, InputCompatibility.State state) {
      Vec2 vector = new Vec2(state.strafe, state.forward);
      input.moveVector = vector.lengthSquared() > 1.0F ? vector.normalized() : vector;
      Input keys = input.keyPresses;
      assignKeys(
         input,
         state,
         new Input(
            state.forward > 0.0F,
            state.forward < 0.0F,
            state.strafe > 0.0F,
            state.strafe < 0.0F,
            keys.jump(),
            keys.shift(),
            keys.sprint()
         )
      );
   }

   private static void assignKeys(ClientInput input, InputCompatibility.State state, Input keys) {
      input.keyPresses = state.keys = keys;
   }

   public static synchronized void setJumping(ClientInput input, boolean jumping) {
      Input k = input.keyPresses;
      assignKeys(input, state(input), new Input(k.forward(), k.backward(), k.left(), k.right(), jumping, k.shift(), k.sprint()));
   }

   public static synchronized void setSneaking(ClientInput input, boolean sneaking) {
      Input k = input.keyPresses;
      assignKeys(input, state(input), new Input(k.forward(), k.backward(), k.left(), k.right(), k.jump(), sneaking, k.sprint()));
   }

   public static synchronized void setForwardKey(ClientInput input, boolean forwardPressed) {
      Input k = input.keyPresses;
      assignKeys(input, state(input), new Input(forwardPressed, k.backward(), k.left(), k.right(), k.jump(), k.shift(), k.sprint()));
   }

   public static synchronized void setBackwardKey(ClientInput input, boolean backwardPressed) {
      Input k = input.keyPresses;
      assignKeys(input, state(input), new Input(k.forward(), backwardPressed, k.left(), k.right(), k.jump(), k.shift(), k.sprint()));
   }

   public static synchronized void setLeftKey(ClientInput input, boolean leftPressed) {
      Input k = input.keyPresses;
      assignKeys(input, state(input), new Input(k.forward(), k.backward(), leftPressed, k.right(), k.jump(), k.shift(), k.sprint()));
   }

   public static synchronized void setRightKey(ClientInput input, boolean rightPressed) {
      Input k = input.keyPresses;
      assignKeys(input, state(input), new Input(k.forward(), k.backward(), k.left(), rightPressed, k.jump(), k.shift(), k.sprint()));
   }

   private static final class State {
      Input keys;
      float forward;
      float strafe;

      State(Input keys) {
         this.keys = keys;
         this.forward = (keys.forward() ? 1 : 0) - (keys.backward() ? 1 : 0);
         this.strafe = (keys.left() ? 1 : 0) - (keys.right() ? 1 : 0);
      }
   }
}

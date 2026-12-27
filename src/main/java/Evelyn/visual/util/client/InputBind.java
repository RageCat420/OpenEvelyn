package Evelyn.visual.util.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

public record InputBind(int keyBind, InputBind.BindAction action, Set<InputBind.Modifier> modifiers) {
   public static final InputBind UNBOUND = new InputBind(-1, InputBind.BindAction.TOGGLE, Set.of());

   public InputBind(int keyBind, InputBind.BindAction action, Set<InputBind.Modifier> modifiers) {
      action = action == null ? InputBind.BindAction.TOGGLE : action;
      if (modifiers != null && !modifiers.isEmpty()) {
         EnumSet enumSet = EnumSet.copyOf(modifiers);
         modifiers = Collections.unmodifiableSet(enumSet);
      } else {
         modifiers = Set.of();
      }

      this.keyBind = keyBind;
      this.action = action;
      this.modifiers = modifiers;
   }

   public InputBind(int slotId) {
      this(slotId, InputBind.BindAction.TOGGLE, Set.of());
   }

   public boolean isUnbound() {
      return this.keyBind == -1;
   }

   public boolean matchesKey(int keyCode) {
      return !KeybindUtils.isMouseButton(this.keyBind) && this.keyBind == keyCode;
   }

   public boolean matchesMouse(int mouseButton) {
      return KeybindUtils.isMouseButton(this.keyBind) && KeybindUtils.decodeMouseButton(this.keyBind) == mouseButton;
   }

   public boolean matchesModifiers(int modifierMask) {
      return this.modifiers.stream().allMatch(requiredModifier -> requiredModifier.isActive(modifierMask));
   }

   public boolean isAffectedByKeyRelease(int keyCode) {
      if (this.matchesKey(keyCode)) {
         return true;
      }

      InputBind.Modifier modifier = InputBind.Modifier.fromKeyCode(keyCode);
      return modifier != null && this.modifiers.contains(modifier) && !modifier.isAnyPressed();
   }

   public InputBind withKey(int keyCode) {
      return keyCode == -1 ? UNBOUND : new InputBind(keyCode, this.action, this.modifiers);
   }

   public JsonObject toJson() {
      JsonObject json = new JsonObject();
      json.addProperty("boundKey", this.keyBind);
      json.addProperty("action", this.action.tag());
      if (!this.modifiers.isEmpty()) {
         JsonArray array = new JsonArray();
         this.modifiers.forEach(boundModifier -> array.add(boundModifier.tag()));
         json.add("modifiers", array);
      }

      return json;
   }

   public static InputBind fromJson(JsonElement json3) {
      if (json3 == null || json3.isJsonNull()) {
         return UNBOUND;
      }

      if (json3.isJsonPrimitive()) {
         return new InputBind(json3.getAsInt());
      }

      JsonObject json2 = json3.getAsJsonObject();
      int keyCode = json2.has("boundKey") ? json2.get("boundKey").getAsInt() : -1;
      InputBind.BindAction bindAction = json2.has("action") ? InputBind.BindAction.fromTag(json2.get("action").getAsString()) : InputBind.BindAction.TOGGLE;
      EnumSet enumSet = EnumSet.noneOf(InputBind.Modifier.class);
      if (json2.has("modifiers") && json2.get("modifiers").isJsonArray()) {
         for (JsonElement json : json2.getAsJsonArray("modifiers")) {
            InputBind.Modifier modifier = InputBind.Modifier.fromTag(json.getAsString());
            if (modifier != null) {
               enumSet.add(modifier);
            }
         }
      }

      return new InputBind(keyCode, bindAction, enumSet);
   }

   public String renderText() {
      StringBuilder builder = new StringBuilder();

      for (InputBind.Modifier modifier : this.modifiers) {
         if (!builder.isEmpty()) {
            builder.append(" + ");
         }

         builder.append(modifier.displayName());
      }

      if (!builder.isEmpty()) {
         builder.append(" + ");
      }

      builder.append(KeybindUtils.format(this.keyBind));
      return builder.append(" (").append(this.action.tag()).append(')').toString();
   }

   public enum BindAction {
      TOGGLE("Toggle"),
      HOLD("Hold"),
      SMART("Smart");

      private final String tag;

      BindAction(String tag) {
         this.tag = tag;
      }

      public String tag() {
         return this.tag;
      }

      public static InputBind.BindAction fromTag(String text) {
         if (text != null) {
            for (InputBind.BindAction bindAction : values()) {
               if (bindAction.tag.equalsIgnoreCase(text) || bindAction.name().equalsIgnoreCase(text)) {
                  return bindAction;
               }
            }
         }

         return TOGGLE;
      }
   }

   public enum Modifier {
      SHIFT("Shift", 1, "Shift", 340, 344),
      CONTROL("Control", 2, "Ctrl", 341, 345),
      ALT("Alt", 4, "Alt", 342, 346),
      SUPER("Super", 8, "Super", 343, 347);

      private final String tag;
      private final int bitMask;
      private final String displayName;
      private final int[] keyCodes;

      Modifier(String tag, int bitMask, String displayName, int... keyCodes) {
         this.tag = tag;
         this.bitMask = bitMask;
         this.displayName = displayName;
         this.keyCodes = keyCodes;
      }

      public String tag() {
         return this.tag;
      }

      public String displayName() {
         return this.displayName;
      }

      public boolean isActive(int mask) {
         return (mask & this.bitMask) != 0;
      }

      public boolean isAnyPressed() {
         for (int keyCode : this.keyCodes) {
            if (KeybindUtils.isPressed(keyCode)) {
               return true;
            }
         }

         return false;
      }

      public static InputBind.Modifier fromTag(String text2) {
         if (text2 != null) {
            String text = text2.trim().toUpperCase(Locale.ROOT);

            for (InputBind.Modifier modifier : values()) {
               if (modifier.tag.toUpperCase(Locale.ROOT).equals(text) || modifier.name().equals(text) || modifier == CONTROL && text.equals("CTRL")) {
                  return modifier;
               }
            }
         }

         return null;
      }

      public static InputBind.Modifier fromKeyCode(int keyCode) {
         for (InputBind.Modifier modifier : values()) {
            for (int candidateCode : modifier.keyCodes) {
               if (candidateCode == keyCode) {
                  return modifier;
               }
            }
         }

         return null;
      }
   }
}

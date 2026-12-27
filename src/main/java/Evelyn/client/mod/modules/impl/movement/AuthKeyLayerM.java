package Evelyn.client.mod.modules.impl.movement;


public final class AuthKeyLayerM {
   private AuthKeyLayerM() {
   }

   public static String segment() {
      return decode(new int[0], 83);
   }

   private static String decode(int[] data, int key) {
      StringBuilder sb = new StringBuilder(data.length);

      for (int i = 0; i < data.length; i++) {
         sb.append((char)(data[i] ^ key + i * 11 & 0xFF));
      }

      return sb.toString();
   }
}

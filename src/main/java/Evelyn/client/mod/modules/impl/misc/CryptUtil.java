package Evelyn.client.mod.modules.impl.misc;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

public class CryptUtil {
   private static final char[] CB = new char[]{'齁', '哦', '噢', '喔', '咕', '咿', '嗯', '啊', '～', '哈', '！', '唔', '哼', '❤', '呃', '呼'};
   private static final int[] CB_MAP = new int[65536];
   private static final int[] PALETTE;

   public static String encode(byte[] array) {
      StringBuilder builder = new StringBuilder(array.length * 2);

      for (byte var5 : array) {
         builder.append(CB[var5 >> 4 & 15]);
         builder.append(CB[var5 & 15]);
      }

      return builder.toString();
   }

   public static byte[] decode(String text2) {
      String text = text2.replaceAll("[^齁哦噢喔咕咿嗯啊～哈！唔哼❤呃呼]", "");
      if ((text.length() & 1) != 0) {
         return null;
      }

      byte[] array = new byte[text.length() / 2];

      for (int index = 0; index < text.length(); index += 2) {
         int var4 = CB_MAP[text.charAt(index)];
         int var5 = CB_MAP[text.charAt(index + 1)];
         if (var4 < 0 || var5 < 0) {
            return null;
         }

         array[index / 2] = (byte)(var4 << 4 | var5);
      }

      return array;
   }

   public static int nearestPaletteIndex(int var0) {
      int var1 = var0 >> 16 & 0xFF;
      int var2 = var0 >> 8 & 0xFF;
      int var3 = var0 & 0xFF;
      int var4 = 0;
      int var5 = Integer.MAX_VALUE;

      for (int index = 0; index < PALETTE.length; index++) {
         int var7 = PALETTE[index] >> 16 & 0xFF;
         int var8 = PALETTE[index] >> 8 & 0xFF;
         int var9 = PALETTE[index] & 0xFF;
         int var10 = var1 - var7;
         int var11 = var2 - var8;
         int var12 = var3 - var9;
         int var13 = var10 * var10 + var11 * var11 + var12 * var12;
         if (var13 < var5) {
            var5 = var13;
            var4 = index;
         }
      }

      return var4;
   }

   public static int paletteColor(int var0) {
      return PALETTE[var0 & 15];
   }

   private static byte[] xorStream(byte[] array, String text, String text2) {
      try {
         MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
         messageDigest.update(text.getBytes(StandardCharsets.UTF_8));
         messageDigest.update(text2.getBytes(StandardCharsets.UTF_8));
         byte[] array2 = messageDigest.digest();
         byte[] array3 = new byte[array.length];

         for (int index = 0; index < array.length; index++) {
            if (index > 0 && index % 32 == 0) {
               messageDigest.reset();
               messageDigest.update(array2);
               messageDigest.update((byte)(index / 32));
               array2 = messageDigest.digest();
            }

            array3[index] = (byte)(array[index] ^ array2[index % 32]);
         }

         return array3;
      } catch (Exception error) {
         return (byte[])array.clone();
      }
   }

   private static String toHex(byte[] array) {
      StringBuilder builder = new StringBuilder(array.length * 2);

      for (byte var5 : array) {
         builder.append(String.format("%02x", var5));
      }

      return builder.toString();
   }

   public static String encryptCodebook(String text, String text2) {
      try {
         int var2 = text.indexOf(123);
         if (var2 >= 0 && text.startsWith("EnemyHere")) {
            int var3 = text.indexOf(125, var2);
            if (var3 < 0) {
               return null;
            }

            String[] array3 = text.substring(var2 + 1, var3).split(",");
            if (array3.length != 4) {
               return null;
            }

            int var5 = Integer.parseInt(array3[0]);
            int var6 = Integer.parseInt(array3[1]);
            int var7 = Integer.parseInt(array3[2]);
            int var8 = Integer.parseInt(array3[3]);
            byte[] array4 = new byte[9];
            array4[0] = 1;
            putInt24(array4, 1, var5);
            array4[4] = (byte)(var6 & 0xFF);
            putInt24(array4, 5, var7);
            array4[8] = (byte)nearestPaletteIndex(var8);
            byte[] array2 = new byte[7];
            new SecureRandom().nextBytes(array2);
            byte[] array = xorStream(array4, text2, toHex(array2));
            byte[] array5 = new byte[16];
            System.arraycopy(array2, 0, array5, 0, 7);
            System.arraycopy(array, 0, array5, 7, 9);
            return encode(array5);
         } else {
            return null;
         }
      } catch (Exception error) {
         return null;
      }
   }

   public static String decryptCodebook(String text, String text2) {
      try {
         byte[] array3 = decode(text);
         if (array3 != null && array3.length >= 16) {
            byte[] array2 = Arrays.copyOf(array3, 7);
            byte[] array = xorStream(Arrays.copyOfRange(array3, 7, array3.length), text2, toHex(array2));
            if (array.length >= 9 && array[0] == 1) {
               int var5 = getInt24(array, 1);
               int var6 = array[4] & 255;
               int var7 = getInt24(array, 5);
               int var8 = paletteColor(array[8] & 15);
               return "EnemyHere{" + var5 + "," + var6 + "," + var7 + "," + var8 + "}";
            } else {
               return null;
            }
         } else {
            return null;
         }
      } catch (Exception error) {
         return null;
      }
   }

   public static String encryptLegacy(String text, String text2) {
      try {
         int var2 = text.indexOf(123);
         if (var2 >= 0 && text.startsWith("EnemyHere")) {
            int var3 = text.indexOf(125, var2);
            if (var3 < 0) {
               return null;
            }

            String[] array3 = text.substring(var2 + 1, var3).split(",");
            if (array3.length != 4) {
               return null;
            }

            int var5 = Integer.parseInt(array3[0]);
            int var6 = Integer.parseInt(array3[1]);
            int var7 = Integer.parseInt(array3[2]);
            int var8 = Integer.parseInt(array3[3]);
            byte[] array2 = new byte[15];
            array2[0] = 1;
            putInt32(array2, 1, var5);
            putShort16(array2, 5, (short)var6);
            putInt32(array2, 7, var7);
            putInt32(array2, 11, var8);
            byte[] array = new byte[8];
            new SecureRandom().nextBytes(array);
            byte[] array5 = xorStream(array2, text2, toHex(array));
            byte[] array4 = new byte[8 + array5.length];
            System.arraycopy(array, 0, array4, 0, 8);
            System.arraycopy(array5, 0, array4, 8, array5.length);
            return Base64.getEncoder().encodeToString(array4);
         } else {
            return null;
         }
      } catch (Exception error) {
         return null;
      }
   }

   public static String decryptLegacy(String text2, String text3) {
      try {
         String text = text2.replaceAll("[^a-zA-Z0-9+/=]", "");
         if (text.length() < 20) {
            return null;
         } else {
            byte[] array2 = Base64.getDecoder().decode(text);
            if (array2.length < 23) {
               return null;
            } else {
               byte[] array3 = Arrays.copyOf(array2, 8);
               byte[] array = xorStream(Arrays.copyOfRange(array2, 8, array2.length), text3, toHex(array3));
               if (array.length >= 15 && array[0] == 1) {
                  int var6 = getInt32(array, 1);
                  short var7 = getShort16(array, 5);
                  int var8 = getInt32(array, 7);
                  int var9 = getInt32(array, 11);
                  return "EnemyHere{" + var6 + "," + var7 + "," + var8 + "," + var9 + "}";
               } else {
                  return null;
               }
            }
         }
      } catch (Exception error) {
         return null;
      }
   }

   public static String decryptAny(String text2, String text) {
      String text4 = text.startsWith("CB:") ? text.substring(3) : text;
      String text3 = decryptCodebook(text2, text4);
      return text3 != null ? text3 : decryptLegacy(text2, text4);
   }

   public static String encryptAuto(String text2, String text) {
      return text.startsWith("CB:") ? encryptCodebook(text2, text.substring(3)) : encryptLegacy(text2, text);
   }

   public static String encrypt(String text, String text2) {
      return encryptAuto(text, text2);
   }

   public static String decrypt(String text2, String text) {
      return decryptAny(text2, text);
   }

   private static void putInt24(byte[] array, int var1, int var2) {
      array[var1] = (byte)(var2 >> 16);
      array[var1 + 1] = (byte)(var2 >> 8);
      array[var1 + 2] = (byte)var2;
   }

   private static int getInt24(byte[] array, int var1) {
      int var2 = (array[var1] & 255) << 16 | (array[var1 + 1] & 255) << 8 | array[var1 + 2] & 255;
      if ((var2 & 8388608) != 0) {
         var2 |= -16777216;
      }

      return var2;
   }

   private static void putInt32(byte[] array, int var1, int var2) {
      array[var1] = (byte)(var2 >> 24);
      array[var1 + 1] = (byte)(var2 >> 16);
      array[var1 + 2] = (byte)(var2 >> 8);
      array[var1 + 3] = (byte)var2;
   }

   private static int getInt32(byte[] array, int var1) {
      return (array[var1] & 0xFF) << 24 | (array[var1 + 1] & 0xFF) << 16 | (array[var1 + 2] & 0xFF) << 8 | array[var1 + 3] & 0xFF;
   }

   private static void putShort16(byte[] array, int var1, short var2) {
      array[var1] = (byte)(var2 >> 8);
      array[var1 + 1] = (byte)var2;
   }

   private static short getShort16(byte[] array, int var1) {
      return (short)((array[var1] & 255) << 8 | array[var1 + 1] & 0xFF);
   }

   static {
      Arrays.fill(CB_MAP, -1);
      int var0 = 0;

      while (var0 < CB.length) {
         CB_MAP[CB[var0]] = var0++;
      }

      PALETTE = new int[]{
         -65536, -30720, -256, -7799040, -16711936, -16711681, -16742145, -7864065, -65281, -30516, -1, -7829368, -16724737, -22016, -65468, -3407872
      };
   }
}

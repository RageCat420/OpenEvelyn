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

      for (byte currentByte : array) {
         builder.append(CB[currentByte >> 4 & 15]);
         builder.append(CB[currentByte & 15]);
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
         int character = CB_MAP[text.charAt(index)];
         int character2 = CB_MAP[text.charAt(index + 1)];
         if (character < 0 || character2 < 0) {
            return null;
         }

         array[index / 2] = (byte)(character << 4 | character2);
      }

      return array;
   }

   public static int nearestPaletteIndex(int rgb) {
      int red = rgb >> 16 & 0xFF;
      int green = rgb >> 8 & 0xFF;
      int blue = rgb & 0xFF;
      int bestIndex = 0;
      int bestDistance = Integer.MAX_VALUE;

      for (int index = 0; index < PALETTE.length; index++) {
         int paletteRed = PALETTE[index] >> 16 & 0xFF;
         int paletteGreen = PALETTE[index] >> 8 & 0xFF;
         int paletteBlue = PALETTE[index] & 0xFF;
         int deltaRed = red - paletteRed;
         int deltaGreen = green - paletteGreen;
         int deltaBlue = blue - paletteBlue;
         int distance = deltaRed * deltaRed + deltaGreen * deltaGreen + deltaBlue * deltaBlue;
         if (distance < bestDistance) {
            bestDistance = distance;
            bestIndex = index;
         }
      }

      return bestIndex;
   }

   public static int paletteColor(int index) {
      return PALETTE[index & 15];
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

      for (byte currentByte : array) {
         builder.append(String.format("%02x", currentByte));
      }

      return builder.toString();
   }

   public static String encryptCodebook(String text, String text2) {
      try {
         int openBrace = text.indexOf(123);
         if (openBrace >= 0 && text.startsWith("EnemyHere")) {
            int closeBrace = text.indexOf(125, openBrace);
            if (closeBrace < 0) {
               return null;
            }

            String[] array3 = text.substring(openBrace + 1, closeBrace).split(",");
            if (array3.length != 4) {
               return null;
            }

            int coordX = Integer.parseInt(array3[0]);
            int coordY = Integer.parseInt(array3[1]);
            int coordZ = Integer.parseInt(array3[2]);
            int color = Integer.parseInt(array3[3]);
            byte[] array4 = new byte[9];
            array4[0] = 1;
            putInt24(array4, 1, coordX);
            array4[4] = (byte)(coordY & 0xFF);
            putInt24(array4, 5, coordZ);
            array4[8] = (byte)nearestPaletteIndex(color);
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
               int int24 = getInt24(array, 1);
               int coordY = array[4] & 255;
               int int242 = getInt24(array, 5);
               int paletteColor2 = paletteColor(array[8] & 15);
               return "EnemyHere{" + int24 + "," + coordY + "," + int242 + "," + paletteColor2 + "}";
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
         int openBrace = text.indexOf(123);
         if (openBrace >= 0 && text.startsWith("EnemyHere")) {
            int closeBrace = text.indexOf(125, openBrace);
            if (closeBrace < 0) {
               return null;
            }

            String[] array3 = text.substring(openBrace + 1, closeBrace).split(",");
            if (array3.length != 4) {
               return null;
            }

            int coordX = Integer.parseInt(array3[0]);
            int coordY = Integer.parseInt(array3[1]);
            int coordZ = Integer.parseInt(array3[2]);
            int color = Integer.parseInt(array3[3]);
            byte[] array2 = new byte[15];
            array2[0] = 1;
            putInt32(array2, 1, coordX);
            putShort16(array2, 5, (short)coordY);
            putInt32(array2, 7, coordZ);
            putInt32(array2, 11, color);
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
                  int int32 = getInt32(array, 1);
                  short short16 = getShort16(array, 5);
                  int int322 = getInt32(array, 7);
                  int int323 = getInt32(array, 11);
                  return "EnemyHere{" + int32 + "," + short16 + "," + int322 + "," + int323 + "}";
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

   private static void putInt24(byte[] array, int offset, int intValue) {
      array[offset] = (byte)(intValue >> 16);
      array[offset + 1] = (byte)(intValue >> 8);
      array[offset + 2] = (byte)intValue;
   }

   private static int getInt24(byte[] array, int offset) {
      int result = (array[offset] & 255) << 16 | (array[offset + 1] & 255) << 8 | array[offset + 2] & 255;
      if ((result & 8388608) != 0) {
         result |= -16777216;
      }

      return result;
   }

   private static void putInt32(byte[] array, int offset, int intValue) {
      array[offset] = (byte)(intValue >> 24);
      array[offset + 1] = (byte)(intValue >> 16);
      array[offset + 2] = (byte)(intValue >> 8);
      array[offset + 3] = (byte)intValue;
   }

   private static int getInt32(byte[] array, int offset) {
      return (array[offset] & 0xFF) << 24 | (array[offset + 1] & 0xFF) << 16 | (array[offset + 2] & 0xFF) << 8 | array[offset + 3] & 0xFF;
   }

   private static void putShort16(byte[] array, int offset, short shortValue) {
      array[offset] = (byte)(shortValue >> 8);
      array[offset + 1] = (byte)shortValue;
   }

   private static short getShort16(byte[] array, int offset) {
      return (short)((array[offset] & 255) << 8 | array[offset + 1] & 0xFF);
   }

   static {
      Arrays.fill(CB_MAP, -1);
      int value = 0;

      while (value < CB.length) {
         CB_MAP[CB[value]] = value++;
      }

      PALETTE = new int[]{
         -65536, -30720, -256, -7799040, -16711936, -16711681, -16742145, -7864065, -65281, -30516, -1, -7829368, -16724737, -22016, -65468, -3407872
      };
   }
}

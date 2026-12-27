package Evelyn.client.vault;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class TokenVault {
   private static final String PREFIX = "FENC1:";
   private static final int GCM_TAG_BITS = 128;
   private static final int IV_BYTES = 12;
   private static final SecureRandom RANDOM = new SecureRandom();

   private TokenVault() {
   }

   public static String encrypt(String text, String secret) throws Exception {
      byte[] iv = new byte[IV_BYTES];
      RANDOM.nextBytes(iv);
      Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
      cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(deriveKey(secret), "AES"), new GCMParameterSpec(GCM_TAG_BITS, iv));
      byte[] encrypted = cipher.doFinal(text.getBytes(StandardCharsets.UTF_8));
      return PREFIX
         + Base64.getUrlEncoder().withoutPadding().encodeToString(iv)
         + "."
         + Base64.getUrlEncoder().withoutPadding().encodeToString(encrypted);
   }

   public static String decrypt(String text, String secret) throws Exception {
      String payload = requirePrefix(text);
      int separator = payload.indexOf(46);
      if (separator <= 0) {
         throw new IllegalArgumentException("bad envelope");
      }

      byte[] iv = Base64.getUrlDecoder().decode(payload.substring(0, separator));
      byte[] encrypted = Base64.getUrlDecoder().decode(payload.substring(separator + 1));
      Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
      cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(deriveKey(secret), "AES"), new GCMParameterSpec(GCM_TAG_BITS, iv));
      return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
   }

   public static boolean isEncrypted(String text) {
      return text != null && text.startsWith(PREFIX);
   }

   private static String requirePrefix(String text) {
      if (text != null && text.startsWith(PREFIX)) {
         return text.substring(PREFIX.length());
      }
      throw new IllegalArgumentException("not encrypted");
   }

   private static byte[] deriveKey(String secret) throws Exception {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      return digest.digest(("forever-token-vault:" + (secret == null ? "" : secret)).getBytes(StandardCharsets.UTF_8));
   }
}

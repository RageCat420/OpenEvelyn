package Evelyn.api.live2d;

import Evelyn.api.utils.win.CpuFeatures;
import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.NativeLibrary;
import com.sun.jna.Pointer;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;

interface CubismCoreLibrary extends Library {
   int csmGetVersion();

   int csmGetLatestMocVersion();

   int csmGetMocVersion(Pointer pointer, int mocSize);

   int csmHasMocConsistency(Pointer pointer, int mocSize);

   Pointer csmReviveMocInPlace(Pointer pointer, int mocSize);

   int csmGetSizeofModel(Pointer pointer);

   Pointer csmInitializeModelInPlace(Pointer pointer, Pointer pointer2, int modelSize);

   void csmUpdateModel(Pointer pointer);

   void csmReadCanvasInfo(Pointer pointer, float[] array, float[] array2, float[] array3);

   int csmGetParameterCount(Pointer pointer);

   Pointer csmGetParameterIds(Pointer pointer);

   Pointer csmGetParameterValues(Pointer pointer);

   Pointer csmGetParameterMinimumValues(Pointer pointer);

   Pointer csmGetParameterMaximumValues(Pointer pointer);

   Pointer csmGetParameterDefaultValues(Pointer pointer);

   int csmGetPartCount(Pointer pointer);

   Pointer csmGetPartIds(Pointer pointer);

   Pointer csmGetPartOpacities(Pointer pointer);

   int csmGetDrawableCount(Pointer pointer);

   Pointer csmGetDrawableIds(Pointer pointer);

   Pointer csmGetDrawableConstantFlags(Pointer pointer);

   Pointer csmGetDrawableDynamicFlags(Pointer pointer);

   Pointer csmGetDrawableTextureIndices(Pointer pointer);

   Pointer csmGetDrawableDrawOrders(Pointer pointer);

   Pointer csmGetRenderOrders(Pointer pointer);

   Pointer csmGetDrawableOpacities(Pointer pointer);

   Pointer csmGetDrawableMaskCounts(Pointer pointer);

   Pointer csmGetDrawableMasks(Pointer pointer);

   Pointer csmGetDrawableVertexCounts(Pointer pointer);

   Pointer csmGetDrawableVertexPositions(Pointer pointer);

   Pointer csmGetDrawableVertexUvs(Pointer pointer);

   Pointer csmGetDrawableIndexCounts(Pointer pointer);

   Pointer csmGetDrawableIndices(Pointer pointer);

   Pointer csmGetDrawableParentPartIndices(Pointer pointer);

   static CubismCoreLibrary load(Path gameDir) throws IOException {
      CubismCoreLibrary cached = CubismCoreLibrary.Holder.core;
      if (cached != null) {
         return cached;
      }

      if (!CpuFeatures.isAvx2Supported()) {
         throw new UnsatisfiedLinkError("Live2DCubismCore.dll requires AVX2, which this CPU does not support");
      }

      synchronized (CubismCoreLibrary.Holder.class) {
         if (CubismCoreLibrary.Holder.core == null) {
            CubismCoreLibrary.Holder.core = loadFrom(extractBundledDll(gameDir));
         }

         return CubismCoreLibrary.Holder.core;
      }
   }

   static CubismCoreLibrary loadFrom(Path extractedDll) {
      if (extractedDll != null && Files.isRegularFile(extractedDll)) {
         try {
            return (CubismCoreLibrary)Native.load(extractedDll.toAbsolutePath().toString(), CubismCoreLibrary.class);
         } catch (UnsatisfiedLinkError error) {
         }
      }

      return loadFromSearchPath();
   }

   static CubismCoreLibrary loadFromSearchPath() {
      UnsatisfiedLinkError last = null;

      for (Path dir : searchDirs()) {
         if (Files.isDirectory(dir)) {
            NativeLibrary.addSearchPath("Live2DCubismCore", dir.toAbsolutePath().toString());
            NativeLibrary.addSearchPath("Live2DCubismCore_MD", dir.toAbsolutePath().toString());
         }
      }

      for (String name : List.of("Live2DCubismCore", "Live2DCubismCore_MD")) {
         try {
            return (CubismCoreLibrary)Native.load(name, CubismCoreLibrary.class);
         } catch (UnsatisfiedLinkError error) {
            last = error;
         }
      }

      throw last == null ? new UnsatisfiedLinkError("Live2DCubismCore.dll not found") : last;
   }

   static Path extractBundledDll(Path gameDir) throws IOException {
      String resourcePath = "/assets/flower/live2d/native/windows/x86_64/Live2DCubismCore.dll";

      try (InputStream input = CubismCoreLibrary.class.getResourceAsStream(resourcePath)) {
         if (input == null) {
            throw new IOException("Bundled Live2DCubismCore.dll not found: " + resourcePath);
         }

         byte[] dllBytes = input.readAllBytes();
         Path outputDir = gameDir.resolve("flower-live2d");
         Files.createDirectories(outputDir);
         Path output = outputDir.resolve("Live2DCubismCore-" + sha256Prefix(dllBytes) + ".dll");
         if (!sameContent(output, dllBytes)) {
            Files.write(output, dllBytes);
         }

         return output;
      }
   }

   static boolean sameContent(Path path, byte[] expected) throws IOException {
      if (Files.isRegularFile(path) && Files.size(path) == expected.length) {
         byte[] current = Files.readAllBytes(path);
         if (current.length != expected.length) {
            return false;
         }

         for (int i = 0; i < expected.length; i++) {
            if (current[i] != expected[i]) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   static String sha256Prefix(byte[] bytes) {
      try {
         byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
         StringBuilder builder = new StringBuilder(16);

         for (int i = 0; i < 8; i++) {
            builder.append(String.format("%02x", digest[i]));
         }

         return builder.toString();
      } catch (NoSuchAlgorithmException exception) {
         throw new IllegalStateException("SHA-256 unavailable", exception);
      }
   }

   static List<Path> searchDirs() {
      Path cwd = Path.of("").toAbsolutePath();
      List<Path> dirs = new ArrayList<>();
      dirs.add(cwd.resolve("run").resolve("live2d"));
      dirs.add(cwd.resolve("live2d"));
      dirs.add(cwd.resolve("lib"));
      dirs.add(cwd);
      return dirs;
   }

   final class Holder {
      private static CubismCoreLibrary core;

      private Holder() {
      }
   }
}

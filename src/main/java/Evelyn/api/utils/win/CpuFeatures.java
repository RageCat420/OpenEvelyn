package Evelyn.api.utils.win;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.management.HotSpotDiagnosticMXBean;
import java.lang.management.ManagementFactory;

public class CpuFeatures {
   private static final int PF_AVX2_INSTRUCTIONS_AVAILABLE = 40;
   private static volatile Boolean avx2Supported;

   public static boolean isAvx2Supported() {
      Boolean cached = avx2Supported;
      if (cached != null) {
         return cached;
      }

      synchronized (CpuFeatures.class) {
         if (avx2Supported == null) {
            avx2Supported = detectAvx2();
         }

         return avx2Supported;
      }
   }

   private static boolean detectAvx2() {
      String osName = System.getProperty("os.name", "").toLowerCase();
      if (!osName.contains("win")) {
         return true;
      }

      Boolean viaHotspot = detectViaHotspotUseAvx();
      if (viaHotspot != null) {
         return viaHotspot;
      }

      try {
         return CpuFeatures.Kernel32Lib.INSTANCE.IsProcessorFeaturePresent(40);
      } catch (Throwable throwable) {
         return true;
      }
   }

   private static Boolean detectViaHotspotUseAvx() {
      try {
         HotSpotDiagnosticMXBean bean = ManagementFactory.getPlatformMXBean(HotSpotDiagnosticMXBean.class);
         if (bean == null) {
            return null;
         }

         String useAvxOption = bean.getVMOption("UseAVX").getValue();
         return Integer.parseInt(useAvxOption.trim()) >= 2;
      } catch (Throwable throwable) {
         return null;
      }
   }

   private CpuFeatures() {
   }

   private interface Kernel32Lib extends Library {
      CpuFeatures.Kernel32Lib INSTANCE = (CpuFeatures.Kernel32Lib)Native.load("kernel32", CpuFeatures.Kernel32Lib.class);

      boolean IsProcessorFeaturePresent(int featureId);
   }
}

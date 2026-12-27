package Evelyn.api.live2d;

import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public class CubismNativeModel implements Closeable {
   private static final int DYNAMIC_FLAG_IS_VISIBLE = 1;
   private static final int CONSTANT_FLAG_BLEND_ADDITIVE = 1;
   private static final int CONSTANT_FLAG_BLEND_MULTIPLICATIVE = 2;
   private static final int MOC_ALIGNMENT = 64;
   private static final int MODEL_ALIGNMENT = 16;
   private final CubismCoreLibrary core;
   private final Memory mocMemory;
   private final Memory modelMemory;
   private final Pointer model;
   private final Map<String, Integer> parameterIndices = new HashMap<>();
   private final Map<Integer, String> partIds = new HashMap<>();
   private final int drawableCount;
   private final int parameterCount;
   private final float canvasWidth;
   private final float canvasHeight;
   private final float originX;
   private final float originY;
   private final float pixelsPerUnit;
   private float boundsMinX;
   private float boundsMinY;
   private float boundsMaxX;
   private float boundsMaxY;

   public static CubismNativeModel load(Minecraft client, Identifier mocId, Path gameDir) throws IOException {
      try (InputStream input = client.getResourceManager().getResourceOrThrow(mocId).open()) {
         CubismCoreLibrary core = CubismCoreLibrary.load(gameDir);
         return new CubismNativeModel(input.readAllBytes(), core);
      }
   }

   private CubismNativeModel(byte[] mocBytes, CubismCoreLibrary core) {
      this.core = core;
      this.mocMemory = new Memory(mocBytes.length + 64);
      Pointer alignedMocMemory = alignedPointer(this.mocMemory, 64);
      alignedMocMemory.write(0L, mocBytes, 0, mocBytes.length);
      int consistent = this.core.csmHasMocConsistency(alignedMocMemory, mocBytes.length);
      if (consistent == 0) {
         throw new IllegalStateException("Invalid Cubism moc3 data");
      }

      Pointer moc = this.core.csmReviveMocInPlace(alignedMocMemory, mocBytes.length);
      if (moc != null && Pointer.nativeValue(moc) != 0L) {
         int modelSize = this.core.csmGetSizeofModel(moc);
         this.modelMemory = new Memory(modelSize + 16);
         Pointer alignedModelMemory = alignedPointer(this.modelMemory, 16);
         this.model = this.core.csmInitializeModelInPlace(moc, alignedModelMemory, modelSize);
         if (this.model != null && Pointer.nativeValue(this.model) != 0L) {
            this.parameterCount = this.core.csmGetParameterCount(this.model);
            this.drawableCount = this.core.csmGetDrawableCount(this.model);
            this.cacheParameterIndices();
            this.cachePartIds();
            float[] size = new float[2];
            float[] origin = new float[2];
            float[] ppu = new float[1];
            this.core.csmReadCanvasInfo(this.model, size, origin, ppu);
            this.canvasWidth = size[0] / Math.max(1.0F, ppu[0]);
            this.canvasHeight = size[1] / Math.max(1.0F, ppu[0]);
            this.originX = origin[0] / Math.max(1.0F, ppu[0]);
            this.originY = origin[1] / Math.max(1.0F, ppu[0]);
            this.pixelsPerUnit = ppu[0];
            this.update();
            this.refreshBounds();
         } else {
            throw new IllegalStateException("Cubism Core failed to initialize model");
         }
      } else {
         throw new IllegalStateException("Cubism Core failed to revive moc");
      }
   }

   private static Pointer alignedPointer(Pointer pointer, int alignment) {
      long address = Pointer.nativeValue(pointer);
      long aligned = address + alignment - 1L & -alignment;
      return pointer.share(aligned - address);
   }

   public void update() {
      this.core.csmUpdateModel(this.model);
   }

   public void setParameter(String id, float parameterValue) {
      Integer index = this.parameterIndices.get(id);
      if (index != null) {
         this.setParameter(index, parameterValue);
      }
   }

   public void setParameter(int index, float parameterValue) {
      if (index >= 0 && index < this.parameterCount) {
         float min = this.core.csmGetParameterMinimumValues(this.model).getFloat(index * 4L);
         float max = this.core.csmGetParameterMaximumValues(this.model).getFloat(index * 4L);
         float clamped = Math.max(min, Math.min(max, parameterValue));
         this.core.csmGetParameterValues(this.model).setFloat(index * 4L, clamped);
      }
   }

   public int getDrawableCount() {
      return this.drawableCount;
   }

   public float getCanvasWidth() {
      return this.canvasWidth;
   }

   public float getCanvasHeight() {
      return this.canvasHeight;
   }

   public float getOriginX() {
      return this.originX;
   }

   public float getOriginY() {
      return this.originY;
   }

   public float getPixelsPerUnit() {
      return this.pixelsPerUnit;
   }

   public float getBoundsMinX() {
      return this.boundsMinX;
   }

   public float getBoundsMinY() {
      return this.boundsMinY;
   }

   public float getBoundsMaxX() {
      return this.boundsMaxX;
   }

   public float getBoundsMaxY() {
      return this.boundsMaxY;
   }

   public float getBoundsWidth() {
      return Math.max(0.001F, this.boundsMaxX - this.boundsMinX);
   }

   public float getBoundsHeight() {
      return Math.max(0.001F, this.boundsMaxY - this.boundsMinY);
   }

   public int getDrawableRenderOrder(int drawableIndex) {
      return this.core.csmGetRenderOrders(this.model).getInt(drawableIndex * 4L);
   }

   public int getDrawableDrawOrder(int drawableIndex) {
      return this.core.csmGetDrawableDrawOrders(this.model).getInt(drawableIndex * 4L);
   }

   public String getDrawableId(int drawableIndex) {
      Pointer idsPointer = this.core.csmGetDrawableIds(this.model);
      Pointer idPointer = idsPointer.getPointer((long)drawableIndex * Native.POINTER_SIZE);
      return idPointer == null ? "" : this.readCString(idPointer);
   }

   public int getDrawableParentPartIndex(int drawableIndex) {
      return this.core.csmGetDrawableParentPartIndices(this.model).getInt(drawableIndex * 4L);
   }

   public String getDrawableParentPartId(int drawableIndex) {
      return this.partIds.getOrDefault(this.getDrawableParentPartIndex(drawableIndex), "");
   }

   public boolean isDrawableVisible(int drawableIndex) {
      byte flags = this.core.csmGetDrawableDynamicFlags(this.model).getByte(drawableIndex);
      return (flags & 1) != 0;
   }

   public boolean isDrawableAdditive(int drawableIndex) {
      byte flags = this.core.csmGetDrawableConstantFlags(this.model).getByte(drawableIndex);
      return (flags & 1) != 0;
   }

   public boolean isDrawableMultiplicative(int drawableIndex) {
      byte flags = this.core.csmGetDrawableConstantFlags(this.model).getByte(drawableIndex);
      return (flags & 2) != 0;
   }

   public int getDrawableTextureIndex(int drawableIndex) {
      return this.core.csmGetDrawableTextureIndices(this.model).getInt(drawableIndex * 4L);
   }

   public float getDrawableOpacity(int drawableIndex) {
      return this.core.csmGetDrawableOpacities(this.model).getFloat(drawableIndex * 4L);
   }

   public int getDrawableVertexCount(int drawableIndex) {
      return this.core.csmGetDrawableVertexCounts(this.model).getInt(drawableIndex * 4L);
   }

   public int getDrawableIndexCount(int drawableIndex) {
      return this.core.csmGetDrawableIndexCounts(this.model).getInt(drawableIndex * 4L);
   }

   public int getDrawableMaskCount(int drawableIndex) {
      return this.core.csmGetDrawableMaskCounts(this.model).getInt(drawableIndex * 4L);
   }

   public float[] getDrawableVertexPositions(int drawableIndex) {
      int count = this.getDrawableVertexCount(drawableIndex) * 2;
      Pointer pointer = this.core.csmGetDrawableVertexPositions(this.model).getPointer((long)drawableIndex * Native.POINTER_SIZE);
      return pointer == null ? new float[0] : pointer.getFloatArray(0L, count);
   }

   public float[] getDrawableVertexUvs(int drawableIndex) {
      int count = this.getDrawableVertexCount(drawableIndex) * 2;
      Pointer pointer = this.core.csmGetDrawableVertexUvs(this.model).getPointer((long)drawableIndex * Native.POINTER_SIZE);
      return pointer == null ? new float[0] : pointer.getFloatArray(0L, count);
   }

   public short[] getDrawableIndices(int drawableIndex) {
      int count = this.getDrawableIndexCount(drawableIndex);
      Pointer pointer = this.core.csmGetDrawableIndices(this.model).getPointer((long)drawableIndex * Native.POINTER_SIZE);
      return pointer == null ? new short[0] : pointer.getShortArray(0L, count);
   }

   private void cacheParameterIndices() {
      Pointer idsPointer = this.core.csmGetParameterIds(this.model);

      for (int i = 0; i < this.parameterCount; i++) {
         Pointer idPointer = idsPointer.getPointer((long)i * Native.POINTER_SIZE);
         if (idPointer != null) {
            String id = this.readCString(idPointer);
            if (!id.isEmpty()) {
               this.parameterIndices.put(id, i);
            }
         }
      }
   }

   private void cachePartIds() {
      int partCount = this.core.csmGetPartCount(this.model);
      Pointer idsPointer = this.core.csmGetPartIds(this.model);

      for (int i = 0; i < partCount; i++) {
         Pointer idPointer = idsPointer.getPointer((long)i * Native.POINTER_SIZE);
         if (idPointer != null) {
            this.partIds.put(i, this.readCString(idPointer));
         }
      }
   }

   private void refreshBounds() {
      float minX = Float.POSITIVE_INFINITY;
      float minY = Float.POSITIVE_INFINITY;
      float maxX = Float.NEGATIVE_INFINITY;
      float maxY = Float.NEGATIVE_INFINITY;

      for (int drawable = 0; drawable < this.drawableCount; drawable++) {
         if (this.isDrawableVisible(drawable)) {
            float[] vertices = this.getDrawableVertexPositions(drawable);

            for (int i = 0; i + 1 < vertices.length; i += 2) {
               minX = Math.min(minX, vertices[i]);
               maxX = Math.max(maxX, vertices[i]);
               minY = Math.min(minY, vertices[i + 1]);
               maxY = Math.max(maxY, vertices[i + 1]);
            }
         }
      }

      if (minX == Float.POSITIVE_INFINITY) {
         minX = this.originX - this.canvasWidth * 0.5F;
         maxX = this.originX + this.canvasWidth * 0.5F;
         minY = this.originY - this.canvasHeight * 0.5F;
         maxY = this.originY + this.canvasHeight * 0.5F;
      }

      this.boundsMinX = minX;
      this.boundsMinY = minY;
      this.boundsMaxX = maxX;
      this.boundsMaxY = maxY;
   }

   private String readCString(Pointer pointer) {
      byte[] bytes = pointer.getByteArray(0L, 128);
      int length = 0;

      while (length < bytes.length && bytes[length] != 0) {
         length++;
      }

      return new String(Arrays.copyOf(bytes, length), StandardCharsets.UTF_8);
   }

   @Override
   public void close() {
      this.parameterIndices.clear();
      this.partIds.clear();
      this.modelMemory.close();
      this.mocMemory.close();
   }
}

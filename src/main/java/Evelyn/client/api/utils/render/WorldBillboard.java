package Evelyn.client.api.utils.render;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.platform.Lighting.Entry;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.ScissorState;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiItemAtlas;
import net.minecraft.client.gui.render.GuiItemAtlas.SlotView;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.GameRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

public final class WorldBillboard {
   private static GuiItemAtlas itemAtlas;
   private static FeatureRenderDispatcher itemFeatures;
   private static ByteBufferBuilder itemMemory;
   private static ByteBufferBuilder crumblingMemory;
   private static final LinkedHashMap<RenderType, ByteBufferBuilder> itemLayerMemory = new LinkedHashMap<>();
   private static BufferBuilder spriteVertices;
   private static Identifier spriteTexture;
   private static ByteBufferBuilder spriteMemory;
   private static int spriteDepth;
   private static ByteBufferBuilder backgroundMemory;
   private static ByteBufferBuilder overlayMemory;
   private static ByteBufferBuilder iconMemory;
   private static BufferBuilder backgroundVertices;
   private static BufferBuilder overlayVertices;
   private static int equipmentDepth;
   private static final List<WorldBillboard.ItemQuad> itemQuads = new ArrayList<>();
   private static final Map<WorldBillboard.StackKey, TrackingItemStackRenderState> itemStates = new HashMap<>();

   private WorldBillboard() {
   }

   public static WorldBillboard.EquipmentBatch equipment() {
      if (equipmentDepth++ == 0) {
         if (backgroundMemory == null) {
            backgroundMemory = new ByteBufferBuilder(65536);
         }

         if (overlayMemory == null) {
            overlayMemory = new ByteBufferBuilder(65536);
         }

         if (iconMemory == null) {
            iconMemory = new ByteBufferBuilder(65536);
         }

         backgroundVertices = new BufferBuilder(backgroundMemory, Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
         overlayVertices = new BufferBuilder(overlayMemory, Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
         itemQuads.clear();
         itemStates.clear();
      }

      return new WorldBillboard.EquipmentBatch();
   }

   public static WorldBillboard.SpriteBatch sprites() {
      if (spriteDepth++ == 0) {
         if (spriteMemory == null) {
            spriteMemory = new ByteBufferBuilder(65536);
         }

         spriteVertices = new BufferBuilder(spriteMemory, Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
         spriteTexture = null;
      }

      return new WorldBillboard.SpriteBatch();
   }

   public static void rectangle(PoseStack pose, float x, float y, float width, float height, int color) {
      rectangle(pose, x, y, width, height, color, false);
   }

   public static void overlayRectangle(PoseStack pose, float x, float y, float width, float height, int color) {
      rectangle(pose, x, y, width, height, color, true);
   }

   private static void rectangle(PoseStack pose, float x, float y, float width, float height, int color, boolean overlay) {
      if (!(width <= 0.0F) && !(height <= 0.0F) && color >>> 24 != 0) {
         boolean batched = equipmentDepth > 0;
         BufferBuilder vertices = batched
            ? (overlay ? overlayVertices : backgroundVertices)
            : Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
         Matrix4f matrix = pose.last().pose();
         vertices.addVertex(matrix, x, y, 0.0F).setColor(color);
         vertices.addVertex(matrix, x, y + height, 0.0F).setColor(color);
         vertices.addVertex(matrix, x + width, y + height, 0.0F).setColor(color);
         vertices.addVertex(matrix, x + width, y, 0.0F).setColor(color);
         if (!batched) {
            WorldDrawing.draw(vertices.buildOrThrow(), false);
         }
      }
   }

   public static void sprite(PoseStack pose, Identifier icon, int x, int y, int width, int height) {
      Minecraft client = Minecraft.getInstance();
      TextureAtlas atlas = client.getAtlasManager().getAtlasOrThrow(AtlasIds.GUI);
      TextureAtlasSprite sprite = atlas.getSprite(icon);
      Matrix4f matrix = pose.last().pose();
      boolean batched = spriteVertices != null;
      BufferBuilder vertices = batched ? spriteVertices : Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      if (batched) {
         if (spriteTexture != null && !spriteTexture.equals(sprite.atlasLocation())) {
            throw new IllegalStateException("Sprite atlas changed inside batch");
         }

         spriteTexture = sprite.atlasLocation();
      }

      vertices.addVertex(matrix, x, y, 0.0F).setUv(sprite.getU0(), sprite.getV0()).setColor(-1);
      vertices.addVertex(matrix, x, y + height, 0.0F).setUv(sprite.getU0(), sprite.getV1()).setColor(-1);
      vertices.addVertex(matrix, x + width, y + height, 0.0F).setUv(sprite.getU1(), sprite.getV1()).setColor(-1);
      vertices.addVertex(matrix, x + width, y, 0.0F).setUv(sprite.getU1(), sprite.getV0()).setColor(-1);
      if (!batched) {
         WorldDrawing.drawTexture(vertices.buildOrThrow(), sprite.atlasLocation(), false);
      }
   }

   public static void item(PoseStack pose, ItemStack item, float x, float y) {
      if (!item.isEmpty()) {
         if (equipmentDepth == 0) {
            try (WorldBillboard.EquipmentBatch batch = equipment()) {
               item(pose, item, x, y);
            }
         } else {
            Minecraft client = Minecraft.getInstance();
            TrackingItemStackRenderState state = itemStates.get(new WorldBillboard.StackKey(item));
            if (state == null) {
               state = new TrackingItemStackRenderState();
               client.getItemModelResolver().updateForTopItem(state, item, ItemDisplayContext.GUI, client.level, null, 0);
               itemStates.put(new WorldBillboard.StackKey(item.copy()), state);
            }

            itemQuads.add(new WorldBillboard.ItemQuad(new Matrix4f(pose.last().pose()), state, x, y));
         }
      }
   }

   private static void flushItems() {
      if (!itemQuads.isEmpty()) {
         Minecraft client = Minecraft.getInstance();
         if (itemAtlas == null) {
            SubmitNodeStorage nodes = new SubmitNodeStorage();
            itemMemory = new ByteBufferBuilder(65536);
            crumblingMemory = new ByteBufferBuilder(4096);

            for (RenderType layer : List.of(
               Sheets.cutoutBlockItemSheet(),
               Sheets.translucentBlockItemSheet(),
               Sheets.cutoutItemSheet(),
               Sheets.translucentItemSheet(),
               RenderTypes.armorEntityGlint(),
               RenderTypes.glint(),
               RenderTypes.glintTranslucent(),
               RenderTypes.entityGlint()
            )) {
               itemLayerMemory.put(layer, new ByteBufferBuilder(layer.bufferSize()));
            }

            BufferSource buffers = MultiBufferSource.immediateWithBuffers(itemLayerMemory, itemMemory);
            itemFeatures = new FeatureRenderDispatcher(
               nodes,
               client.getModelManager(),
               buffers,
               client.getAtlasManager(),
               new OutlineBufferSource(),
               MultiBufferSource.immediate(crumblingMemory),
               client.font,
               new GameRenderState()
            );
            itemAtlas = new GuiItemAtlas(nodes, itemFeatures, buffers, 1024, 32);
         }

         int start = 0;

         while (start < itemQuads.size()) {
            Set<Object> identities = new HashSet<>();

            int end;
            for (end = start; end < itemQuads.size(); end++) {
               Object identity = itemQuads.get(end).state.getModelIdentity();
               if (identities.size() >= 1024 && !identities.contains(identity)) {
                  break;
               }

               identities.add(identity);
            }

            drawItemGroup(start, end, identities);
            start = end;
         }
      }
   }

   private static void drawItemGroup(int start, int end, Set<Object> identities) {
      Minecraft client = Minecraft.getInstance();
      GpuTextureView oldColor = RenderSystem.outputColorTextureOverride;
      GpuTextureView oldDepth = RenderSystem.outputDepthTextureOverride;
      GpuBufferSlice oldProjection = RenderSystem.getProjectionMatrixBuffer();
      ProjectionType oldProjectionType = RenderSystem.getProjectionType();
      ScissorState scissor = RenderSystem.getScissorStateForRenderTypeDraws();
      boolean oldScissor = scissor.enabled();
      int scissorX = scissor.x();
      int scissorY = scissor.y();
      int scissorWidth = scissor.width();
      int scissorHeight = scissor.height();
      Map<Object, SlotView> slots = new HashMap<>();

      try (EntityRenderScope appearance = EntityRenderScope.enter(false, -1)) {
         itemAtlas.tryPrepareFor(identities);

         for (int i = start; i < end; i++) {
            TrackingItemStackRenderState state = itemQuads.get(i).state;
            Object identity = state.getModelIdentity();
            if (!slots.containsKey(identity)) {
               slots.put(identity, itemAtlas.getOrUpdate(state));
            }
         }
      } finally {
         RenderSystem.setProjectionMatrix(oldProjection, oldProjectionType);
         RenderSystem.outputColorTextureOverride = oldColor;
         RenderSystem.outputDepthTextureOverride = oldDepth;
         if (oldScissor) {
            RenderSystem.enableScissorForRenderTypeDraws(scissorX, scissorY, scissorWidth, scissorHeight);
         } else {
            RenderSystem.disableScissorForRenderTypeDraws();
         }

         client.gameRenderer.getLighting().setupFor(Entry.LEVEL);
      }

      BufferBuilder bufferBuilder = new BufferBuilder(iconMemory, Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      GpuTextureView gpuTextureView = null;

      for (int index = start; index < end; index++) {
         WorldBillboard.ItemQuad quad = itemQuads.get(index);
         SlotView slot = slots.get(quad.state.getModelIdentity());
         if (slot != null) {
            gpuTextureView = slot.textureView();
            bufferBuilder.addVertex(quad.pose, quad.x, quad.y, 0.0F).setUv(slot.u0(), slot.v0()).setColor(-1);
            bufferBuilder.addVertex(quad.pose, quad.x, quad.y + 16.0F, 0.0F).setUv(slot.u0(), slot.v1()).setColor(-1);
            bufferBuilder.addVertex(quad.pose, quad.x + 16.0F, quad.y + 16.0F, 0.0F)
               .setUv(slot.u1(), slot.v1())
               .setColor(-1);
            bufferBuilder.addVertex(quad.pose, quad.x + 16.0F, quad.y, 0.0F).setUv(slot.u1(), slot.v0()).setColor(-1);
         }
      }

      MeshData mesh = bufferBuilder.build();
      if (mesh != null) {
         WorldDrawing.drawTexture(mesh, gpuTextureView, false);
      }

      iconMemory.clear();
   }

   public static void endItemFrame() {
      if (itemAtlas != null) {
         itemAtlas.endFrame();
      }

      if (itemFeatures != null) {
         itemFeatures.endFrame();
      }
   }

   public static void close() {
      if (backgroundMemory != null) {
         backgroundMemory.close();
         backgroundMemory = null;
      }

      if (overlayMemory != null) {
         overlayMemory.close();
         overlayMemory = null;
      }

      if (iconMemory != null) {
         iconMemory.close();
         iconMemory = null;
      }

      if (spriteMemory != null) {
         spriteMemory.close();
         spriteMemory = null;
      }

      if (itemAtlas != null) {
         itemAtlas.close();
         itemAtlas = null;
      }

      if (itemFeatures != null) {
         itemFeatures.close();
         itemFeatures = null;
      }

      for (ByteBufferBuilder memory : itemLayerMemory.values()) {
         memory.close();
      }

      itemLayerMemory.clear();
      if (itemMemory != null) {
         itemMemory.close();
         itemMemory = null;
      }

      if (crumblingMemory != null) {
         crumblingMemory.close();
         crumblingMemory = null;
      }
   }

   static {
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)client -> close());
   }

   public static final class EquipmentBatch implements AutoCloseable {
      private boolean closed;

      @Override
      public void close() {
         if (!this.closed) {
            this.closed = true;
            if (--WorldBillboard.equipmentDepth == 0) {
               try {
                  WorldDrawing.draw(WorldBillboard.backgroundVertices.build(), false);
                  WorldBillboard.flushItems();
                  WorldDrawing.draw(WorldBillboard.overlayVertices.build(), false);
               } finally {
                  WorldBillboard.backgroundVertices = null;
                  WorldBillboard.overlayVertices = null;
                  WorldBillboard.backgroundMemory.clear();
                  WorldBillboard.overlayMemory.clear();
                  WorldBillboard.iconMemory.clear();
                  WorldBillboard.itemQuads.clear();
                  WorldBillboard.itemStates.clear();
               }
            }
         }
      }
   }

   private record ItemQuad(Matrix4f pose, TrackingItemStackRenderState state, float x, float y) {
   }

   public static final class SpriteBatch implements AutoCloseable {
      private boolean closed;

      @Override
      public void close() {
         if (!this.closed) {
            this.closed = true;
            if (--WorldBillboard.spriteDepth == 0) {
               BufferBuilder vertices = WorldBillboard.spriteVertices;
               Identifier texture = WorldBillboard.spriteTexture;
               WorldBillboard.spriteVertices = null;
               WorldBillboard.spriteTexture = null;
               WorldDrawing.drawTexture(vertices.build(), texture, false);
               WorldBillboard.spriteMemory.clear();
            }
         }
      }
   }

   private static final class StackKey {
      private final ItemStack stack;
      private final int hash;

      private StackKey(ItemStack stack) {
         this.stack = stack;
         this.hash = 31 * ItemStack.hashItemAndComponents(stack) + stack.getCount();
      }

      @Override
      public int hashCode() {
         return this.hash;
      }

      @Override
      public boolean equals(Object other) {
         return other instanceof WorldBillboard.StackKey key && ItemStack.matches(this.stack, key.stack);
      }
   }
}

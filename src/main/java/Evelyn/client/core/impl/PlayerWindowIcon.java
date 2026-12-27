package Evelyn.client.core.impl;

import Evelyn.asm.accessors.ITokenSession;
import Evelyn.client.mod.modules.impl.client.Skin;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.yggdrasil.ProfileResult;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.player.PlayerSkin;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.glfw.GLFWImage.Buffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class PlayerWindowIcon {
   private static final PlayerWindowIcon INSTANCE = new PlayerWindowIcon();
   private static final int[] ICON_SIZES = new int[]{16, 32, 48, 64};
   private static boolean initialized;
   private User user;
   private GameProfile profile;
   private CompletableFuture<Optional<PlayerSkin>> menuSkin;
   private Identifier appliedId;
   private AbstractTexture appliedTexture;
   private int ticksUntilCheck;
   private boolean warned;

   private PlayerWindowIcon() {
   }

   public static void initialize() {
      if (!initialized) {
         initialized = true;
         ClientTickEvents.END_CLIENT_TICK.register(INSTANCE::tick);
         ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)client -> INSTANCE.clear());
      }
   }

   private void clear() {
      this.user = null;
      this.profile = null;
      this.menuSkin = null;
      this.appliedId = null;
      this.appliedTexture = null;
      this.ticksUntilCheck = 0;
      this.warned = false;
   }

   private void tick(Minecraft client) {
      if (this.user != client.getUser()) {
         this.clear();
         this.user = client.getUser();
      }

      if (this.ticksUntilCheck-- <= 0) {
         this.ticksUntilCheck = 19;
         int platform = GLFW.glfwGetPlatform();
         if (platform != 393218 && platform != 393219) {
            if (client.getWindow().handle() != 0L && this.user != null) {
               try {
                  Identifier id = this.currentSkin(client);
                  AbstractTexture texture = client.getTextureManager().getTexture(id);
                  if (id.equals(this.appliedId) && texture == this.appliedTexture) {
                     return;
                  }

                  if (texture instanceof DynamicTexture dynamic) {
                     NativeImage pixels = dynamic.getPixels();
                     if (pixels == null) {
                        return;
                     }

                     apply(client.getWindow().handle(), pixels);
                  } else {
                     Optional<Resource> resource = client.getResourceManager().getResource(id);
                     if (resource.isEmpty()) {
                        return;
                     }

                     try (InputStream input = resource.get().open()) {
                        NativeImage pixels = NativeImage.read(input);

                        try {
                           apply(client.getWindow().handle(), pixels);
                        } catch (Throwable error2) {
                           if (pixels != null) {
                              try {
                                 pixels.close();
                              } catch (Throwable error) {
                                 error2.addSuppressed(error);
                              }
                           }

                           throw error2;
                        }

                        if (pixels != null) {
                           pixels.close();
                        }
                     }
                  }

                  this.appliedId = id;
                  this.appliedTexture = texture;
                  this.warned = false;
               } catch (IOException | RuntimeException failure) {
                  if (!this.warned) {
                     System.err.println("[FlowerClient] Skin window icon unavailable (" + failure.getClass().getSimpleName() + "); retaining previous icon.");
                     this.warned = true;
                  }
               }
            }
         }
      }
   }

   private Identifier currentSkin(Minecraft client) {
      if (client.player != null) {
         return client.player.getSkin().body().texturePath();
      }

      Skin override = Skin.INSTANCE;
      if (override != null && override.hasSkin()) {
         return override.getSkinTexture();
      }

      CompletableFuture<ProfileResult> future = ((ITokenSession)client).flowerProfileFuture();
      ProfileResult result = future.isCompletedExceptionally() ? null : future.getNow(null);
      GameProfile current = result == null ? new GameProfile(this.user.getProfileId(), this.user.getName()) : result.profile();
      if (!current.equals(this.profile) || this.menuSkin == null) {
         CompletableFuture<Optional<PlayerSkin>> lookup = client.getSkinManager().get(current);
         this.profile = current;
         this.menuSkin = lookup;
      }

      PlayerSkin resolved = this.menuSkin.isCompletedExceptionally() ? null : this.menuSkin.getNow(Optional.empty()).orElse(null);
      return (resolved == null ? DefaultPlayerSkin.get(current) : resolved).body().texturePath();
   }

   private static void apply(long window, NativeImage skin) {
      int unit = skin.getWidth() / 64;
      if (unit >= 1 && skin.getWidth() % 64 == 0 && (skin.getHeight() == 32 * unit || skin.getHeight() == 64 * unit)) {
         ByteBuffer[] buffers = new ByteBuffer[ICON_SIZES.length];

         try {
            MemoryStack stack = MemoryStack.stackPush();

            try {
               Buffer icons = GLFWImage.malloc(ICON_SIZES.length, stack);

               for (int i = 0; i < ICON_SIZES.length; i++) {
                  int size = ICON_SIZES[i];
                  ByteBuffer pixels = MemoryUtil.memAlloc(size * size * 4);
                  buffers[i] = pixels;

                  for (int y = 0; y < size; y++) {
                     for (int x = 0; x < size; x++) {
                        int sx = x * 8 * unit / size;
                        int sy = y * 8 * unit / size;
                        int face = skin.getPixel(8 * unit + sx, 8 * unit + sy);
                        int hat = skin.getPixel(40 * unit + sx, 8 * unit + sy);
                        int alpha = hat >>> 24;
                        pixels.put((byte)blend(face, hat, 16, alpha));
                        pixels.put((byte)blend(face, hat, 8, alpha));
                        pixels.put((byte)blend(face, hat, 0, alpha));
                        pixels.put((byte)-1);
                     }
                  }

                  pixels.flip();
                  ((GLFWImage)icons.get(i)).width(size).height(size).pixels(pixels);
               }

               GLFW.glfwSetWindowIcon(window, icons);
            } catch (Throwable error) {
               if (stack != null) {
                  try {
                     stack.close();
                  } catch (Throwable error2) {
                     error.addSuppressed(error2);
                  }
               }

               throw error;
            }

            if (stack != null) {
               stack.close();
            }
         } finally {
            ByteBuffer[] array = buffers;
            int count = array.length;
            int index = 0;

            while (index < count) {
               ByteBuffer buffer = array[index];
               if (buffer != null) {
                  MemoryUtil.memFree(buffer);
               }

               index++;
            }
         }
      } else {
         throw new IllegalArgumentException("Unsupported skin layout");
      }
   }

   private static int blend(int face, int hat, int shift, int alpha) {
      return ((hat >>> shift & 0xFF) * alpha + (face >>> shift & 0xFF) * (255 - alpha) + 127) / 255;
   }
}

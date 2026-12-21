package io.github.kriskreemurr.quasarmc.unbound.vigil.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * One gate's swirl as a small texture (48x80, one pixel per cell), re-uploaded when the swirl recolours (30/s) and
 * drawn as a single quad. Same pattern as vanilla's map textures (vigil-6: the swirl used to be 3,840 quads a frame).
 */
public final class VigilPortalTexture implements AutoCloseable {
    private static final AtomicInteger IDS = new AtomicInteger();

    final Identifier location;
    private final TextureResources resources;
    private final NativeImage pixels;
    private boolean closed;

    VigilPortalTexture(int w, int h) {
        GpuDevice device = RenderSystem.getDevice();
        int id = IDS.incrementAndGet();
        GpuTexture texture = device.createTexture(() -> "Vigil portal " + id, 5, GpuFormat.RGBA8_UNORM, w, h, 1, 1);
        GpuTextureView view = device.createTextureView(texture);
        resources = new TextureResources(texture, view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
        location = Identifier.fromNamespaceAndPath(QuasarUnbound.MODID, "vigil_portal/" + id);
        Minecraft.getInstance().getTextureManager().registerProvider(location, new ExternalTextureProvider(resources));
        pixels = new NativeImage(w, h, false);
    }

    /** cells are 0xRRGGBB, row by row */
    void upload(int[] cells, int w, int h) {
        if (closed) return;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) pixels.setPixel(x, y, 0xFF000000 | cells[y * w + x]);
        }
        pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), resources.texture());
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        Minecraft.getInstance().getTextureManager().release(location);
        resources.close();
        pixels.close();
    }
}

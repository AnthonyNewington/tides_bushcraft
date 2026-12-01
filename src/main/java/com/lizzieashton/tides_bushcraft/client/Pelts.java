package com.lizzieashton.tides_bushcraft.client;

import com.lizzieashton.tides_bushcraft.TidesBushcraft;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

/**
 * A hide cover's texture: a pelt shape (body, four legs, neck, tail) whose fur is sampled pixel by
 * pixel from the rawhide item's own texture, so each animal's cover looks like its hide.
 */
public final class Pelts {
    public static final int W = 26, L = 32;
    private static final Map<ResourceLocation, ResourceLocation> TEXTURES = new HashMap<>();

    private Pelts() {
    }

    public static void clear() {
        Minecraft mc = Minecraft.getInstance();
        for (ResourceLocation t : TEXTURES.values()) mc.getTextureManager().release(t);
        TEXTURES.clear();
    }

    public static boolean inPelt(int x, int z) {
        if (x < 0 || z < 0 || x >= W || z >= L) return false;
        double cx = x + .5 - 13, cz = z + .5 - 16;
        if (Math.pow(cx / 11.2, 4) + Math.pow(cz / 14.2, 4) <= 1) return true;
        if ((x < 3 || x > 22) && ((z >= 4 && z <= 8) || (z >= 23 && z <= 27))) return true;
        if (z <= 2 && Math.abs(cx) <= 3.5) return true;
        return z >= 29 && Math.abs(cx) <= 1.5;
    }

    /** The pelt texture for a hide item, made on first use. */
    public static ResourceLocation texture(ResourceLocation hideItem) {
        return TEXTURES.computeIfAbsent(hideItem, Pelts::make);
    }

    private static ResourceLocation make(ResourceLocation hideItem) {
        Minecraft mc = Minecraft.getInstance();
        int[][] src = readItemTexture(Looks.itemSprite(hideItem));
        NativeImage img = new NativeImage(W, L, true);
        long seed = 99;
        for (int z = 0; z < L; z++) {
            for (int x = 0; x < W; x++) {
                if (!inPelt(x, z)) {
                    img.setPixelRGBA(x, z, 0);
                    continue;
                }
                seed = seed * 16807L % 2147483647L;
                float k = .93F + .14F * (seed / 2147483647F);
                int[] c = sample(src, x, z);
                if (!inPelt(x - 1, z) || !inPelt(x + 1, z) || !inPelt(x, z - 1) || !inPelt(x, z + 1)) k *= .68F;
                int r = Math.min(255, (int) (c[0] * k)), g = Math.min(255, (int) (c[1] * k)), b = Math.min(255, (int) (c[2] * k));
                img.setPixelRGBA(x, z, 0xFF000000 | (b << 16) | (g << 8) | r);
            }
        }
        ResourceLocation id = TidesBushcraft.id("pelt/" + hideItem.getNamespace() + "/" + hideItem.getPath());
        mc.getTextureManager().register(id, new DynamicTexture(img));
        return id;
    }

    /** Nearest opaque pixel of the item texture to where this pelt pixel falls on it. */
    private static int[] sample(int[][] src, int x, int z) {
        if (src == null) return new int[]{170, 130, 90};
        int n = src.length;
        int u0 = Math.min(n - 1, (int) ((x + .5) / W * n)), v0 = Math.min(n - 1, (int) ((z + .5) / L * n));
        for (int r = 0; r < n; r++) {
            for (int dv = -r; dv <= r; dv++) {
                for (int du = -r; du <= r; du++) {
                    if (Math.max(Math.abs(du), Math.abs(dv)) != r) continue;
                    int u = u0 + du, v = v0 + dv;
                    if (u < 0 || v < 0 || u >= n || v >= n) continue;
                    int abgr = src[v][u];
                    if ((abgr >>> 24) > 128) return new int[]{abgr & 255, (abgr >> 8) & 255, (abgr >> 16) & 255};
                }
            }
        }
        return new int[]{170, 130, 90};
    }

    /** The item's PNG, read straight from the resource packs, as [row][column] ABGR. */
    private static int[][] readItemTexture(TextureAtlasSprite sprite) {
        ResourceLocation name = sprite.contents().name();
        ResourceLocation file = name.withPath(p -> "textures/" + p + ".png");
        Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(file);
        if (res.isEmpty()) return null;
        try (InputStream in = res.get().open(); NativeImage img = NativeImage.read(in)) {
            int n = Math.min(img.getWidth(), img.getHeight());
            int[][] out = new int[n][n];
            for (int v = 0; v < n; v++) for (int u = 0; u < n; u++) out[v][u] = img.getPixelRGBA(u, v);
            return out;
        } catch (Exception e) {
            return null;
        }
    }
}

package com.lizzieashton.tides_bushcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Draws cuboids, poles and planes in pixel units (16 to a block), textured from block-atlas sprites
 * and shaded per face the way Minecraft shades blocks.
 *
 * <p>Models run twice: a counting pass that only tallies each group's parts, then a drawing pass
 * that draws the first share of each group. That's how a half-built bed shows half its sticks.
 */
public final class Painter {
    /** A texture for the sides and, for logs, the ends. */
    public record Tex(TextureAtlasSprite side, TextureAtlasSprite end, java.util.List<Looks.Look> overlays) {
        public Tex(TextureAtlasSprite side, TextureAtlasSprite end) {
            this(side, end, java.util.List.of());
        }
        public java.util.List<Looks.Look> overlays() {
            // Cached textures created before a live class swap have no new field value yet.
            return overlays == null ? java.util.List.of() : overlays;
        }

        public static Tex of(TextureAtlasSprite s) {
            return new Tex(s, s);
        }
    }

    public static final int GROUPS = 11;
    // +x -x +y -y +z -z
    private static final float[] SHADE = {0.6F, 0.6F, 1F, 0.5F, 0.8F, 0.8F};
    private static final int[][] FACES = {{0, 1}, {0, -1}, {1, 1}, {1, -1}, {2, 1}, {2, -1}};

    final PoseStack ps;
    final VertexConsumer vc;
    final int light;
    boolean counting;
    final int[] total = new int[GROUPS], used = new int[GROUPS];
    final float[] frac = new float[GROUPS];
    int group;
    private long seed, seed0;

    Painter(PoseStack ps, VertexConsumer vc, int light, long seed) {
        this.ps = ps;
        this.vc = vc;
        this.light = light;
        this.seed0 = Math.floorMod(seed, 2147483646L) + 1;
    }

    void begin(boolean counting) {
        this.counting = counting;
        java.util.Arrays.fill(used, 0);
        seed = seed0;
    }

    public float rnd() {
        seed = seed * 16807L % 2147483647L;
        return seed / 2147483647F;
    }

    public <T> T pick(T[] a) {
        return a[Math.min(a.length - 1, (int) (rnd() * a.length))];
    }

    public int pick(int[] a) {
        return a[Math.min(a.length - 1, (int) (rnd() * a.length))];
    }

    public void group(int g) {
        group = g;
    }

    /** Whether the next part of the current group is drawn. Call after spending the part's random numbers. */
    boolean gate() {
        int i = used[group]++;
        if (counting) {
            total[group]++;
            return false;
        }
        return i < Math.round(frac[group] * total[group]);
    }

    // ---- primitives ----------------------------------------------------------------------

    public void box(float x0, float y0, float z0, float x1, float y1, float z1, Tex t, int tint) {
        box(x0, y0, z0, x1, y1, z1, t, tint, 0, 0, 0, 'y');
    }

    public void box(float x0, float y0, float z0, float x1, float y1, float z1, Tex t, int tint, float rx, float ry, float rz) {
        box(x0, y0, z0, x1, y1, z1, t, tint, rx, ry, rz, 'y');
    }

    public void box(float x0, float y0, float z0, float x1, float y1, float z1, Tex t, int tint, float rx, float ry, float rz, char axis) {
        if (!gate()) return;
        float cx = (x0 + x1) / 2, cy = (y0 + y1) / 2, cz = (z0 + z1) / 2;
        ps.pushPose();
        ps.translate(cx, cy, cz);
        if (rx != 0) ps.mulPose(Axis.XP.rotation(rx));
        if (ry != 0) ps.mulPose(Axis.YP.rotation(ry));
        if (rz != 0) ps.mulPose(Axis.ZP.rotation(rz));
        rawBox(x0 - cx, y0 - cy, z0 - cz, x1 - cx, y1 - cy, z1 - cz, t, tint, axis);
        ps.popPose();
    }

    /** A box with a flat sprite laid on its top, both turned together (a lump of leaf clutter). */
    public void lump(float x0, float y0, float z0, float x1, float y1, float z1, Tex t, int tint, Tex top, int topTint, float rz) {
        if (!gate()) return;
        float cx = (x0 + x1) / 2, cy = (y0 + y1) / 2, cz = (z0 + z1) / 2;
        ps.pushPose();
        ps.translate(cx, cy, cz);
        if (rz != 0) ps.mulPose(Axis.ZP.rotation(rz));
        rawBox(x0 - cx, y0 - cy, z0 - cz, x1 - cx, y1 - cy, z1 - cz, t, tint, 'y');
        if (top != null) rawFlat(top.side(), x0 - cx - .3F, z0 - cz - .3F, x1 - cx + .3F, z1 - cz + .3F, y1 - cy + .05F, topTint);
        ps.popPose();
    }

    /** A round-ish stick or log from a to b, its grain along its length. */
    public void pole(float[] a, float[] b, float t, Tex bark) {
        if (!gate()) return;
        float len = aim(a, b);
        rawBox(-t / 2, -t / 2, -len / 2, t / 2, t / 2, len / 2, bark, 0xFFFFFF, 'z');
        ps.popPose();
    }

    /** A slab from a to b, w wide and h thick (a row of thatch). */
    public void beam(float[] a, float[] b, float w, float h, Tex t, int tint) {
        if (!gate()) return;
        float len = aim(a, b);
        rawBox(-w / 2, -h / 2, -len / 2, w / 2, h / 2, len / 2, t, tint, 'y');
        ps.popPose();
    }

    /** A horizontal double-sided sprite, tiled every 16 pixels. */
    public void flat(TextureAtlasSprite s, float x0, float z0, float x1, float z1, float y, int tint) {
        if (!gate()) return;
        rawFlat(s, x0, z0, x1, z1, y, tint);
    }

    /** A w by h double-sided sprite standing at (x,y,z), turned by ry then tilted by rx (a fern frond). */
    public void plane(TextureAtlasSprite s, float w, float h, float x, float y, float z, float rx, float ry, int tint) {
        if (!gate()) return;
        ps.pushPose();
        ps.translate(x, y, z);
        ps.mulPose(Axis.YP.rotation(ry));
        ps.mulPose(Axis.XP.rotation(rx));
        float[] c = rgb(tint, 1);
        float hw = w / 2, hh = h / 2;
        quad(new float[]{-hw, -hh, 0}, new float[]{hw, -hh, 0}, new float[]{hw, hh, 0}, new float[]{-hw, hh, 0},
                new float[]{s.getU(0), s.getV(1), s.getU(1), s.getV(1), s.getU(1), s.getV(0), s.getU(0), s.getV(0)}, c, 0, 0, 1);
        quad(new float[]{hw, -hh, 0}, new float[]{-hw, -hh, 0}, new float[]{-hw, hh, 0}, new float[]{hw, hh, 0},
                new float[]{s.getU(1), s.getV(1), s.getU(0), s.getV(1), s.getU(0), s.getV(0), s.getU(1), s.getV(0)}, c, 0, 0, -1);
        ps.popPose();
    }

    // ---- internals -----------------------------------------------------------------------

    /** Push a pose at the middle of a..b with +z pointing along it (three.js's lookAt). Returns the length. */
    private float aim(float[] a, float[] b) {
        Vector3f z = new Vector3f(b[0] - a[0], b[1] - a[1], b[2] - a[2]);
        float len = z.length();
        z.normalize();
        Vector3f up = Math.abs(z.y) > 0.999F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f x = new Vector3f(up).cross(z).normalize();
        Vector3f y = new Vector3f(z).cross(x);
        ps.pushPose();
        ps.translate((a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2);
        ps.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(x, y, z)));
        return len;
    }

    private void rawFlat(TextureAtlasSprite s, float x0, float z0, float x1, float z1, float y, int tint) {
        float[] c = rgb(tint, 1);
        for (float a = x0; a < x1 - 1e-3F; ) {
            float ka = (float) Math.floor(a / 16) * 16, a1 = Math.min(x1, ka + 16);
            for (float b = z0; b < z1 - 1e-3F; ) {
                float kb = (float) Math.floor(b / 16) * 16, b1 = Math.min(z1, kb + 16);
                float u0 = s.getU((a - ka) / 16), u1 = s.getU((a1 - ka) / 16), v0 = s.getV((b - kb) / 16), v1 = s.getV((b1 - kb) / 16);
                quad(new float[]{a, y, b1}, new float[]{a1, y, b1}, new float[]{a1, y, b}, new float[]{a, y, b},
                        new float[]{u0, v1, u1, v1, u1, v0, u0, v0}, c, 0, 1, 0);
                quad(new float[]{a, y, b}, new float[]{a1, y, b}, new float[]{a1, y, b1}, new float[]{a, y, b1},
                        new float[]{u0, v0, u1, v0, u1, v1, u0, v1}, c, 0, -1, 0);
                b = b1;
            }
            a = a1;
        }
    }

    /**
     * Six faces, each tiled every 16 pixels so long poles repeat their texture. The grain axis
     * decides which way the texture's v runs on the sides, and which faces get the end texture.
     */
    private void rawBox(float x0, float y0, float z0, float x1, float y1, float z1, Tex t, int tint, char axis) {
        float[] mn = {x0, y0, z0}, mx = {x1, y1, z1};
        int ga = axis == 'x' ? 0 : axis == 'z' ? 2 : 1;
        // Multipart foliage has separate, often untinted blossom faces. Draw them just above
        // the base faces so they retain their own colours and cannot z-fight with the leaves.
        int layerIndex = 0;
        for (Looks.Look layer : t.overlays()) {
            float offset = .006F * ++layerIndex;
            rawBox(x0 - offset, y0 - offset, z0 - offset, x1 + offset, y1 + offset, z1 + offset,
                    layer.tex(), layer.tint(), axis);
        }
        for (int f = 0; f < 6; f++) {
            int na = FACES[f][0], s = FACES[f][1];
            boolean end = na == ga;
            TextureAtlasSprite sp = end ? t.end() : t.side();
            int va, vs;
            if (!end) {
                va = ga;
                vs = 1;
            } else if (na == 1) {
                va = 2;
                vs = s > 0 ? -1 : 1;
            } else {
                va = 1;
                vs = 1;
            }
            // U = V x N
            float[] V = new float[3], N = new float[3];
            V[va] = vs;
            N[na] = s;
            float[] U = {V[1] * N[2] - V[2] * N[1], V[2] * N[0] - V[0] * N[2], V[0] * N[1] - V[1] * N[0]};
            int ua = U[0] != 0 ? 0 : U[1] != 0 ? 1 : 2;
            int us = U[ua] > 0 ? 1 : -1;
            float plane = s > 0 ? mx[na] : mn[na];
            float ta0 = us > 0 ? mn[ua] : -mx[ua], ta1 = us > 0 ? mx[ua] : -mn[ua];
            float tb0 = vs > 0 ? mn[va] : -mx[va], tb1 = vs > 0 ? mx[va] : -mn[va];
            float[] c = rgb(tint, SHADE[f]);
            for (float a = ta0; a < ta1 - 1e-3F; ) {
                float ka = (float) Math.floor(a / 16 + 1e-4F) * 16, a1 = Math.min(ta1, ka + 16);
                for (float b = tb0; b < tb1 - 1e-3F; ) {
                    float kb = (float) Math.floor(b / 16 + 1e-4F) * 16, b1 = Math.min(tb1, kb + 16);
                    float[][] corners = {{a, b}, {a1, b}, {a1, b1}, {a, b1}};
                    float[][] p = new float[4][3];
                    float[] uv = new float[8];
                    for (int i = 0; i < 4; i++) {
                        p[i][na] = plane;
                        p[i][ua] = us * corners[i][0];
                        p[i][va] = vs * corners[i][1];
                        uv[i * 2] = sp.getU((corners[i][0] - ka) / 16);
                        uv[i * 2 + 1] = sp.getV(1 - (corners[i][1] - kb) / 16);
                    }
                    quad(p[0], p[1], p[2], p[3], uv, c, N[0], N[1], N[2]);
                    b = b1;
                }
                a = a1;
            }
        }
    }

    private static float[] rgb(int tint, float shade) {
        return new float[]{((tint >> 16) & 255) / 255F * shade, ((tint >> 8) & 255) / 255F * shade, (tint & 255) / 255F * shade};
    }

    private void quad(float[] p0, float[] p1, float[] p2, float[] p3, float[] uv, float[] c, float nx, float ny, float nz) {
        PoseStack.Pose pose = ps.last();
        float[][] ps4 = {p0, p1, p2, p3};
        for (int i = 0; i < 4; i++) {
            vc.addVertex(pose, ps4[i][0], ps4[i][1], ps4[i][2])
                    .setColor(c[0], c[1], c[2], 1F)
                    .setUv(uv[i * 2], uv[i * 2 + 1])
                    .setLight(light)
                    .setNormal(pose, nx, ny, nz);
        }
    }
}

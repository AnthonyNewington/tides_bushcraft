package com.lizzieashton.tides_bushcraft.client;

import com.lizzieashton.tides_bushcraft.ModTags.TopKind;
import com.lizzieashton.tides_bushcraft.bed.CampBedBlockEntity;
import com.lizzieashton.tides_bushcraft.bed.CampBedBlockEntity.Kind;
import com.lizzieashton.tides_bushcraft.client.Painter.Tex;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The beds and shelters, in pixels: the bed runs x 0..16 across and z 0..32 from head to foot.
 * Ported from the brainstorm page's three.js mock-ups.
 */
public final class BushcraftModels {
    public static final int G_PEGS = 0, G_BOUGH = 1, G_FRAME = 2, G_STRING = 3, G_CLUTTER = 4, G_TOP = 5, G_SH_FRAME = 6, G_SH_COVER = 7;
    private static final int DRY = 0x8D6A3E;
    private static final int[] DRYS = {0x8D6A3E, 0x9E7442, 0x7A5A34, 0xA8803E, 0x6E5230};
    private static final int BROWN = 0x8A6A3A;

    private BushcraftModels() {
    }

    /** Everything the models draw with, resolved for one bed at one spot. */
    public static final class Looks2 {
        Tex leaf, bark, dry, plantBase, strawBale, wool;
        int leafTint, clutterTint, plantTint;
        Tex clutter;
        TextureAtlasSprite plant, straw;
        TopKind topKind;
        Tex topLeaf;
        int topTint;
        Tex shLeaf, shBark, shClutter;
        int shLeafTint, shClutterTint;
        float wear, wet;

        static Looks2 of(CampBedBlockEntity be, BlockAndTintGetter level, BlockPos pos) {
            Looks2 l = new Looks2();
            l.wear = be.wear;
            l.wet = be.wet;
            Block leafB = Looks.block(be.leafBlock, Blocks.OAK_LEAVES);
            Looks.Look leafLook = Looks.foliage(be.leafBlock, level, pos);
            l.leaf = leafLook.tex();
            l.leafTint = weather(leafLook.tint(), be.wear, be.wet);
            l.bark = Looks.bark(Looks.logFor(be.leafBlock));
            l.dry = Looks.tex(Blocks.OAK_LEAVES);
            l.wool = Looks.tex(Blocks.WHITE_WOOL);
            if (be.clutterBlock != null) {
                Block c = Looks.block(be.clutterBlock, Blocks.AIR);
                if (c != Blocks.AIR) {
                    Looks.Look cl = Looks.look(c, level, pos);
                    l.clutter = cl.tex();
                    l.clutterTint = Looks.darken(cl.tint(), be.wet * .25F);
                }
            }
            l.topKind = be.topKind == null ? TopKind.LEAVES : be.topKind;
            l.topLeaf = l.leaf;
            l.topTint = l.leafTint;
            if (l.topKind == TopKind.FERNS || l.topKind == TopKind.GRASS) {
                Block plant = Looks.block(be.topItem, l.topKind == TopKind.FERNS ? Blocks.FERN : Blocks.SHORT_GRASS);
                Looks.Look pl = Looks.look(plant, level, pos);
                l.plant = pl.tex().side();
                l.plantTint = weather(pl.tint(), be.wear, be.wet);
                l.plantBase = l.dry;
            } else if (l.topKind == TopKind.STRAW) {
                l.straw = Looks.itemSprite(be.topItem);
                Block bale = Looks.block(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("farmersdelight", "straw_bale"), Blocks.HAY_BLOCK);
                l.strawBale = Looks.tex(bale);
            }
            Block shLeafB = be.shLeaf != null ? Looks.block(be.shLeaf, leafB) : leafB;
            Looks.Look sl = Looks.foliage(be.shLeaf != null ? be.shLeaf : be.leafBlock, level, pos);
            l.shLeaf = sl.tex();
            l.shLeafTint = weather(sl.tint(), be.condition().leafWear, be.condition().damp);
            l.shBark = Looks.bark(Looks.logFor(be.shLeaf != null ? be.shLeaf : be.leafBlock));
            if (be.shClutter != null) {
                Block c = Looks.block(be.shClutter, Blocks.AIR);
                if (c != Blocks.AIR) {
                    Looks.Look cl = Looks.look(c, level, pos);
                    l.shClutter = cl.tex();
                    l.shClutterTint = cl.tint();
                }
            }
            return l;
        }

        /** Worn leaves brown off; wet ones darken. */
        static int weather(int tint, float wear, float wet) {
            return Looks.darken(Looks.mix(tint, BROWN, wear * .6F), wet * .25F);
        }
    }

    // ---- beds ----------------------------------------------------------------------------

    public static void bed(Painter p, CampBedBlockEntity be, Looks2 l) {
        switch (be.kind) {
            case SITE -> pegs(p, l);
            case BOUGH -> {
                pegs(p, l);
                bough(p, l, be.wear >= 1, be.wear > .5F);
            }
            case BUSHCRAFT -> bushcraft(p, l, be);
            case RAISED -> raised(p, l, be);
        }
    }

    private static void pegs(Painter p, Looks2 l) {
        p.group(G_PEGS);
        float[][] corners = {{0, 0}, {14.5F, 0}, {0, 30.5F}, {14.5F, 30.5F}};
        for (float[] c : corners) {
            float lean = p.rnd() - .5F;
            p.pole(new float[]{c[0] + .7F, 0, c[1] + .7F}, new float[]{c[0] + .7F + lean, 3.2F, c[1] + .7F}, 1, l.bark);
        }
    }

    private static void bough(Painter p, Looks2 l, boolean rotten, boolean dropping) {
        p.group(G_BOUGH);
        int tint = rotten ? 0x5C4A30 : dropping ? Looks.mix(l.leafTint, BROWN, .45F) : l.leafTint;
        if (rotten) {
            p.box(1, 0, 1, 15, 1.4F, 31, l.dry, 0x5C4A30);
            for (int i = 0; i < 10; i++) {
                float x = 1 + p.rnd() * 11, z = 1 + p.rnd() * 26;
                int c = p.pick(new int[]{0x6A5232, 0x4F4028, 0x7A5A34});
                float ry = p.rnd();
                p.box(x, 1, z, x + 3, 1.9F, z + 4, l.dry, c, 0, ry, 0);
            }
        } else {
            p.box(1, 0, 1.5F, 15, 1.6F, 30.5F, l.leaf, tint);
            for (float z = 2; z < 29; z += 3.4F) p.box(1.5F, 1.2F, z, 14.5F, 3.8F, z + 6, l.leaf, tint, -.3F, 0, 0);
        }
        if (dropping) {
            for (int i = 0; i < 18; i++) {
                float x = -3 + p.rnd() * 22, z = -3 + p.rnd() * 38;
                int c = p.pick(new int[]{0x8A5A2A, 0x6E5230, 0x9E7442});
                p.box(x, 0, z, x + 1.5F, .4F, z + 1.5F, l.dry, c);
            }
        }
    }

    private static void bushcraft(Painter p, Looks2 l, CampBedBlockEntity be) {
        Tex w = l.bark;
        p.group(G_FRAME);
        p.pole(v(-1.5F, 1.1F, 3.4F), v(17.5F, 1.1F, 3), 2.2F, w);
        p.pole(v(-1, 1.1F, 28.6F), v(17, 1.1F, 29), 2.2F, w);
        p.pole(v(1.2F, 3.3F, -1.5F), v(1.4F, 3.3F, 33), 2.4F, w);
        p.pole(v(14.8F, 3.3F, -1), v(14.6F, 3.3F, 33.5F), 2.4F, w);
        p.pole(v(1.3F, 5.6F, .5F), v(1.2F, 5.6F, 31.5F), 2.2F, w);
        p.pole(v(14.7F, 5.6F, -.5F), v(14.8F, 5.6F, 32), 2.2F, w);
        for (float x : new float[]{3.7F, 5.9F, 8.1F, 10.3F, 12.4F}) {
            float z0 = 1 + p.rnd() * 1.5F, dx = (p.rnd() - .5F) * .4F, z1 = 30.5F + p.rnd() * 1.5F;
            p.pole(v(x, 3.2F, z0), v(x + dx, 3.2F, z1), 2.1F, w);
        }
        clutter(p, l, 1.5F, 4.4F, .8F, 14.5F, 7.2F, 31.2F);
        mattress(p, l, be, 7.2F);
        p.group(G_TOP);
        for (int i = 0; i < 7; i++) {
            float z = 2 + p.rnd() * 28, sd = p.rnd() < .5F ? -1 : 1;
            float y0 = 6 + p.rnd() * 2, x1 = 8 + sd * (10 + p.rnd() * 3), y1 = 7 + p.rnd() * 3, z1 = z + (p.rnd() - .5F) * 6;
            p.pole(v(8 + sd * 5, y0, z), v(x1, y1, z1), .8F, w);
        }
    }

    private static void raised(Painter p, Looks2 l, CampBedBlockEntity be) {
        Tex w = l.bark;
        float[][] legs = {{1.5F, 2}, {14.5F, 2}, {1.5F, 30}, {14.5F, 30}};
        p.group(G_FRAME);
        for (float[] c : legs) {
            float lean = (p.rnd() - .5F) * .6F;
            p.pole(v(c[0], 0, c[1]), v(c[0] + lean, 10.5F, c[1]), 2, w);
        }
        for (float[] c : legs) {
            p.pole(v(c[0], 8, c[1]), v(c[0] - 1.6F, 11.8F, c[1]), 1, w);
            p.pole(v(c[0], 8, c[1]), v(c[0] + 1.6F, 11.8F, c[1]), 1, w);
        }
        for (float x : new float[]{1.5F, 14.5F}) {
            p.pole(v(x, 9.6F, -1.5F), v(x, 9.6F, 33.5F), 2.4F, w);
            p.pole(v(x, 7.4F, -1), v(x, 7.4F, 33), 1.6F, w);
        }
        for (float z = .8F; z < 31.5F; z += 2.2F) {
            float a = p.rnd() * .3F, b = p.rnd() * .3F;
            p.pole(v(-.5F, 11.6F, z + a), v(16.5F, 11.6F, z + b), 1.7F, w);
        }
        p.group(G_STRING);
        for (float[] c : legs) p.box(c[0] - 1.6F, 8.4F, c[1] - 1.4F, c[0] + 1.6F, 10.8F, c[1] + 1.4F, l.wool, 0xE2DBC4);
        clutter(p, l, 1, 12.4F, .5F, 15, 13.6F, 31.5F);
        mattress(p, l, be, 13.6F);
    }

    private static void mattress(Painter p, Looks2 l, CampBedBlockEntity be, float y) {
        if (!be.boughMattress && be.savedTop == 0) {
            top(p, l, 1.5F, 14.5F, 1.5F, 30.5F, y);
            return;
        }
        float lift = mattressLift(be);
        p.ps.pushPose();
        p.ps.translate(0, lift, 0);
        bough(p, l, be.wear >= 1, be.wear > .5F);
        p.ps.popPose();
    }

    public static float mattressLift(CampBedBlockEntity be) {
        return be.kind == Kind.RAISED
                ? 7.2F + 6.4F * Math.clamp((be.sticks - 16) / 8F, 0F, 1F)
                : 7.2F * Math.clamp((be.sticks - 4) / 12F, 0F, 1F);
    }

    /** Leaf clutter packed in: dry leaves with the clutter block's own fallen leaves on top, spilling over the sides. */
    private static void clutter(Painter p, Looks2 l, float x0, float y0, float z0, float x1, float y1, float z1) {
        p.group(G_CLUTTER);
        int dry = Looks.darken(DRY, l.wet * .25F);
        p.box(x0, y0, z0, x1, y1, z1, l.dry, dry);
        if (l.clutter != null) p.flat(l.clutter.side(), x0 - .5F, z0 - .5F, x1 + .5F, z1 + .5F, y1 + .05F, l.clutterTint);
        for (int i = 0; i < 10; i++) {
            boolean left = p.rnd() < .5F;
            float x = left ? x0 - 2.3F + p.rnd() : x1 - .5F + p.rnd(), z = z0 + p.rnd() * (z1 - z0 - 4), h = 1.5F + p.rnd() * 2;
            float zl = 3 + p.rnd() * 2;
            int c = Looks.darken(p.pick(DRYS), l.wet * .25F);
            float rz = (p.rnd() - .5F) * .5F;
            p.box(x, y1 - h, z, x + 2.5F, y1 + .3F, z + zl, l.dry, c, 0, 0, rz);
        }
    }

    /** The top layer: lumps of leaves, a heap of ferns or grass, or straw. */
    private static void top(Painter p, Looks2 l, float x0, float x1, float z0, float z1, float y) {
        p.group(G_TOP);
        float w = x1 - x0, d = z1 - z0;
        switch (l.topKind) {
            case LEAVES -> {
                p.box(x0 + .5F, y, z0 + .5F, x1 - .5F, y + 1.4F, z1 - .5F, l.topLeaf, l.topTint);
                for (int i = 0; i < 18; i++) {
                    float bw = 3 + p.rnd() * 3, bd = 3 + p.rnd() * 4, x = x0 - .5F + p.rnd() * (w + 1 - bw), z = z0 - .5F + p.rnd() * (d + 1 - bd), tp = y + 1.2F + p.rnd() * 1.8F;
                    float ry = (p.rnd() - .5F) * .6F;
                    p.box(x, tp - 2.2F, z, x + bw, tp, z + bd, l.topLeaf, l.topTint, 0, ry, 0);
                }
                for (int i = 0; i < 8; i++) {
                    boolean left = p.rnd() < .5F;
                    float x = left ? x0 - 1.5F : x1 - 1, z = z0 + 2 + p.rnd() * (d - 6);
                    p.box(x, y - 1.4F, z, x + 2.5F, y + 1.2F, z + 3, l.topLeaf, l.topTint, 0, 0, left ? .35F : -.35F);
                }
            }
            case STRAW -> {
                p.box(x0 + .5F, y, z0 + .5F, x1 - .5F, y + 1.6F, z1 - .5F, l.strawBale, 0xFFFFFF, 0, 0, 0, 'z');
                for (int i = 0; i < 22; i++) {
                    float a = p.rnd() * 6.3F, r1 = p.rnd(), r2 = p.rnd(), rx = -(float) Math.PI / 2 + (p.rnd() - .5F) * .4F;
                    p.plane(l.straw, 9, 9, x0 + w / 2 + (float) Math.cos(a) * r1 * w * .35F, y + 2, z0 + d / 2 + (float) Math.sin(a) * r2 * d * .38F, rx, a, 0xFFFFFF);
                }
            }
            default -> {
                boolean fern = l.topKind == TopKind.FERNS;
                p.box(x0 + .5F, y, z0 + .5F, x1 - .5F, y + 1, z1 - .5F, l.plantBase, Looks.darken(fern ? 0x5F8A32 : 0x7AA043, l.wet * .25F));
                for (int i = 0; i < 30; i++) {
                    float a = p.rnd() * 6.3F, x = x0 + w / 2 + (float) Math.cos(a) * (1 + p.rnd() * w * .3F), z = z0 + d / 2 + (float) Math.sin(a) * (2 + p.rnd() * d * .33F);
                    float yy = y + 2.5F + p.rnd(), rx = -1 - p.rnd() * .4F;
                    p.plane(l.plant, 12, 12, x, yy, z, rx, a + (float) Math.PI / 2, l.plantTint);
                }
            }
        }
    }

    /** Where a hide cover's middle lies, in pixels above the ground. */
    public static float hideTop(CampBedBlockEntity be) {
        if (be.boughMattress && be.kind != Kind.BOUGH) return mattressLift(be) + (be.wear >= 1 ? 2.4F : 4.6F);
        return switch (be.kind) {
            case BOUGH -> be.wear >= 1 ? 2.4F : 4.6F;
            case BUSHCRAFT -> 10.6F;
            case RAISED -> 17F;
            default -> 2;
        };
    }

    /** The hide, draped: flat on top, falling down the sides and ends. Drawn with the pelt texture. */
    public static void hide(PoseStack ps, VertexConsumer vc, int light, float top) {
        int W = Pelts.W, L = Pelts.L;
        float[][][] pos = new float[W + 1][L + 1][];
        for (int ix = 0; ix <= W; ix++) {
            for (int iz = 0; iz <= L; iz++) {
                float wx = ix - 5, d = Math.abs(wx - 8) - 7.5F, x = wx;
                float y = top + .35F * (float) (Math.sin(ix * .9) * Math.sin(iz * .7));
                if (d > 0) {
                    x = 8 + Math.signum(wx - 8) * (7.5F + d * .3F);
                    y -= d * 1.7F;
                }
                y -= Math.max(Math.max(1.5F - iz, iz - 30.5F), 0) * 1.3F;
                pos[ix][iz] = new float[]{x, Math.max(y, .3F), iz};
            }
        }
        PoseStack.Pose pose = ps.last();
        for (int ix = 0; ix < W; ix++) {
            for (int iz = 0; iz < L; iz++) {
                if (!Pelts.inPelt(ix, iz)) continue;
                int[][] corners = {{ix, iz + 1}, {ix + 1, iz + 1}, {ix + 1, iz}, {ix, iz}};
                for (int[] c : corners) {
                    float[] p = pos[c[0]][c[1]];
                    float[] n = normal(pos, c[0], c[1], W, L);
                    vc.addVertex(pose, p[0], p[1], p[2])
                            .setColor(1F, 1F, 1F, 1F)
                            .setUv(c[0] / (float) W, c[1] / (float) L)
                            .setOverlay(OverlayTexture.NO_OVERLAY)
                            .setLight(light)
                            .setNormal(pose, n[0], n[1], n[2]);
                }
            }
        }
    }

    private static float[] normal(float[][][] pos, int ix, int iz, int W, int L) {
        float[] a = pos[Math.min(W, ix + 1)][iz], b = pos[Math.max(0, ix - 1)][iz];
        float[] c = pos[ix][Math.min(L, iz + 1)], e = pos[ix][Math.max(0, iz - 1)];
        float ux = a[0] - b[0], uy = a[1] - b[1], uz = a[2] - b[2];
        float vx = c[0] - e[0], vy = c[1] - e[1], vz = c[2] - e[2];
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        if (ny < 0) {
            nx = -nx;
            ny = -ny;
            nz = -nz;
        }
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        return len < 1e-5F ? new float[]{0, 1, 0} : new float[]{nx / len, ny / len, nz / len};
    }

    // ---- shelters ------------------------------------------------------------------------

    /** A lean-to is exactly one half of the hut. Its ridge, poles and covering never move. */
    public static void shelter(Painter p, Looks2 l, CampBedBlockEntity be) {
        p.group(G_SH_FRAME);
        for (float z : new float[]{-6, 38}) {
            p.pole(v(8, 0, z), v(8, 36, z), 2.2F, l.shBark);
            p.pole(v(8, 32, z), v(5, 38, z), 1.2F, l.shBark);
            p.pole(v(8, 32, z), v(11, 38, z), 1.2F, l.shBark);
        }
        p.pole(v(8, 36, -10), v(8, 36, 42), 2.6F, l.shBark);
        p.group(10);
        for (float z : new float[]{-6, 38}) {
            p.box(6.3F, 33, z - 1.8F, 9.7F, 36.5F, z + 1.8F, l.wool, 0xD7CBB2);
            p.box(8 + be.shSide * 28 - 1.8F, .5F, z - 1.8F, 8 + be.shSide * 28 + 1.8F, 3, z + 1.8F, l.wool, 0xD7CBB2);
        }
        if (be.shelter == CampBedBlockEntity.Shelter.DEBRIS_HUT)
            for (float z : new float[]{-6, 38})
                p.box(8 - be.shSide * 28 - 1.8F, .5F, z - 1.8F, 8 - be.shSide * 28 + 1.8F, 3, z + 1.8F, l.wool, 0xD7CBB2);
        roofHalf(p, l, be.shSide, G_SH_FRAME, G_SH_COVER);
        if (be.shelter == CampBedBlockEntity.Shelter.DEBRIS_HUT) {
            roofHalf(p, l, -be.shSide, 8, 9);

        }
    }

    private static void roofHalf(Painter p, Looks2 l, int side, int frame, int cover) {
        float edge = 8 + side * 30;
        p.group(frame);
        for (float z = -6; z <= 38; z += 4)
            p.pole(v(8, 36, z), v(edge, .6F, z), 1.6F, l.shBark);
        p.group(cover);
        // Overlapping handfuls rather than ruler-straight, full-width roof strips.
        // Seeded model randomness stays identical on both counting/render passes and each frame.
        for (int row = 0; row < 7; row++) {
            for (int patch = 0; patch < 7; patch++) {
                float a = Math.max(0, (row - .22F - p.rnd() * .12F) / 7F);
                float b = Math.min(1.08F, (row + 1.3F + p.rnd() * .18F) / 7F);
                float z = -6 + patch * 7.4F + (p.rnd() - .5F) * 2.8F;
                float thickness = 3 + p.rnd() * 3.5F;
                float bulge = 1 + 2 * (float) Math.sin((a + b) * Math.PI / 2) + p.rnd() * 1.8F;
                float width = 9 + p.rnd() * 3;
                p.beam(v(8 + side * (30 * a + bulge * .5F), 38 - 36 * a + bulge, z),
                        v(8 + side * (30 * b + bulge * .5F), Math.max(.8F, 38 - 36 * b + bulge), z + (p.rnd() - .5F)),
                        width, thickness, l.shLeaf, l.shLeafTint);
            }
        }
        // Loose tufts break up the ridge and eaves without obstructing the entrance.
        for (int i = 0; i < 12; i++) {
            float z = -8 + i * 4.5F + p.rnd() * 2;
            float width = 3 + p.rnd() * 3, height = 2 + p.rnd() * 3;
            float angle = (p.rnd() - .5F) * .5F;
            p.box(8 - width / 2, 37, z, 8 + width / 2, 38 + height, z + 5,
                    l.shLeaf, l.shLeafTint, 0, angle, angle * .4F);
            float x = edge + side * (p.rnd() * 2);
            p.box(x - 2, .2F, z, x + 2, 3 + height, z + 5,
                    l.shLeaf, l.shLeafTint, 0, -angle, side * .25F);
        }
    }

    public static void turnToFoot(PoseStack ps) {
        ps.translate(16, 0, 32);
        ps.mulPose(Axis.YP.rotationDegrees(180));
    }

    private static float[] v(float x, float y, float z) {
        return new float[]{x, y, z};
    }

    static boolean isKind(CampBedBlockEntity be, Kind k) {
        return be.kind == k;
    }
}

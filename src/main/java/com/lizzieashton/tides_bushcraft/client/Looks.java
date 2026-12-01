package com.lizzieashton.tides_bushcraft.client;

import com.lizzieashton.tides_bushcraft.client.Painter.Tex;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * How the things a bed is built from look: each leaf, plant or clutter block's own texture and
 * tint (so leaves keep their colour, and follow the season), and the bark a leaf's tree has.
 * Sprites are cached until the next resource reload.
 */
public final class Looks {
    private static final Map<String, Object> CACHE = new HashMap<>();

    private Looks() {
    }

    public static void clear() {
        CACHE.clear();
    }

    public static Block block(ResourceLocation id, Block fallback) {
        if (id == null) return fallback;
        Block b = BuiltInRegistries.BLOCK.get(id);
        return b == Blocks.AIR ? fallback : b;
    }

    /** The block's main texture (its particle texture, which for leaves and plants is the texture itself). */
    public static Tex tex(Block b) {
        return (Tex) CACHE.computeIfAbsent("tex:" + BuiltInRegistries.BLOCK.getKey(b), k -> {
            BakedModel m = model(b.defaultBlockState());
            return Tex.of(m.getParticleIcon());
        });
    }

    /** A log's bark on the sides and its rings on the ends. */
    public static Tex bark(Block log) {
        return (Tex) CACHE.computeIfAbsent("bark:" + BuiltInRegistries.BLOCK.getKey(log), k -> {
            BlockState s = log.defaultBlockState();
            BakedModel m = model(s);
            TextureAtlasSprite side = m.getParticleIcon(), end = side;
            List<BakedQuad> up = m.getQuads(s, Direction.UP, RandomSource.create(42));
            if (!up.isEmpty()) end = up.get(0).getSprite();
            List<BakedQuad> north = m.getQuads(s, Direction.NORTH, RandomSource.create(42));
            if (!north.isEmpty()) side = north.get(0).getSprite();
            return new Tex(side, end);
        });
    }

    /** Sticks are all one item, so poles take the bark of the leaves' tree: spruce leaves, spruce poles. */
    public static Block logFor(ResourceLocation leaves) {
        if (leaves == null) return Blocks.OAK_LOG;
        return (Block) CACHE.computeIfAbsent("log:" + leaves, k -> {
            String path = leaves.getPath();
            String base = path.endsWith("_leaves") ? path.substring(0, path.length() - 7) : path;
            for (String suffix : new String[]{"_log", "_stem", "_wood"}) {
                Block b = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(leaves.getNamespace(), base + suffix));
                if (b != Blocks.AIR) return b;
            }
            return Blocks.OAK_LOG;
        });
    }

    public static TextureAtlasSprite itemSprite(ResourceLocation id) {
        return (TextureAtlasSprite) CACHE.computeIfAbsent("item:" + id, k -> {
            Item item = id == null ? Items.STICK : BuiltInRegistries.ITEM.get(id);
            return Minecraft.getInstance().getItemRenderer().getModel(new ItemStack(item), null, null, 0).getParticleIcon();
        });
    }

    /** A texture and the colour it's drawn in. */
    public record Look(Tex tex, int tint) {
    }

    /**
     * How the block is actually drawn at this spot: the texture and tint of its model's own top face,
     * with the model data a placed block would get there (so seasonal models such as Ecliptic
     * Seasons' are followed), coloured only if that face is tinted, through the face's tint index.
     */
    public static Look look(Block b, BlockAndTintGetter level, BlockPos pos) {
        BlockState s = b.defaultBlockState();
        BakedModel m = model(s);
        ModelData data;
        try {
            data = m.getModelData(level, pos, s, ModelData.EMPTY);
        } catch (RuntimeException e) {
            data = ModelData.EMPTY;
        }
        List<BakedQuad> faces = List.of();
        for (Direction d : new Direction[]{Direction.UP, null, Direction.NORTH}) {
            List<BakedQuad> qs = m.getQuads(s, d, RandomSource.create(42), data, null);
            if (!qs.isEmpty()) {
                faces = qs;
                break;
            }
        }
        if (faces.isEmpty()) return new Look(Tex.of(m.getParticleIcon(data)), tint(b, level, pos));
        java.util.ArrayList<Look> layers = new java.util.ArrayList<>();
        for (BakedQuad quad : faces) {
            int color = 0xFFFFFF;
            if (quad.isTinted()) {
                int c = Minecraft.getInstance().getBlockColors().getColor(s, level, pos, quad.getTintIndex());
                color = c == -1 ? 0xFFFFFF : c & 0xFFFFFF;
            }
            Look layer = new Look(Tex.of(quad.getSprite()), color);
            if (!layers.contains(layer)) layers.add(layer);
        }
        Look base = layers.get(0);
        return new Look(new Tex(base.tex().side(), base.tex().end(), List.copyOf(layers.subList(1, layers.size()))), base.tint());
    }

    public static Look foliage(ResourceLocation id, BlockAndTintGetter level, BlockPos pos) {
        if (id != null && id.equals(com.lizzieashton.tides_bushcraft.TidesBushcraft.id("leaf_litter")))
            return new Look(tex(Blocks.OAK_LEAVES), 0x987044);
        return look(block(id, Blocks.OAK_LEAVES), level, pos);
    }

    /** The block's tint at this spot (leaves and grass follow the biome and season), or white. */
    public static int tint(Block b, BlockAndTintGetter level, BlockPos pos) {
        int c = Minecraft.getInstance().getBlockColors().getColor(b.defaultBlockState(), level, pos, 0);
        return c == -1 ? 0xFFFFFF : c & 0xFFFFFF;
    }

    private static BakedModel model(BlockState s) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(s);
    }

    public static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    public static int darken(int c, float k) {
        return mix(c, 0, k);
    }
}

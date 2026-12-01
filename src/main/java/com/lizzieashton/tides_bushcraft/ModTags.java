package com.lizzieashton.tides_bushcraft;

import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.Tags;

/** The early-game things the builds take. Mods' items join through these tags, so no new items are needed. */
public final class ModTags {
    /** Fallen-leaf blocks: Regions Unexplored's leaf litter. */
    public static final TagKey<Item> LEAF_CLUTTER = ItemTags.create(TidesBushcraft.id("leaf_clutter"));
    public static final TagKey<Item> FERNS = ItemTags.create(TidesBushcraft.id("bed_tops/ferns"));
    public static final TagKey<Item> GRASS = ItemTags.create(TidesBushcraft.id("bed_tops/grass"));
    public static final TagKey<Item> STRAW = ItemTags.create(TidesBushcraft.id("bed_tops/straw"));
    /** Rawhides that can be thrown over a bed: Leather Works'. */
    public static final TagKey<Item> HIDES = ItemTags.create(TidesBushcraft.id("hides"));

    private ModTags() {
    }

    public static boolean isStick(ItemStack s) {
        return s.is(Tags.Items.RODS_WOODEN);
    }

    public static boolean isString(ItemStack s) {
        return s.is(Tags.Items.STRINGS);
    }

    public static boolean isLeaves(ItemStack s) {
        return s.is(ItemTags.LEAVES);
    }

    public static boolean isFoliage(ItemStack s) {
        return isLeaves(s) || isClutter(s);
    }

    public static boolean isClutter(ItemStack s) {
        return s.is(LEAF_CLUTTER);
    }

    public static boolean isHide(ItemStack s) {
        return s.is(HIDES);
    }

    /** Anything the builds take. */
    public static boolean isMaterial(ItemStack s) {
        return isStick(s) || isString(s) || isClutter(s) || isHide(s) || topKind(s) != null;
    }

    /** What a bed's top layer is made of, or null if the item can't top a bed. */
    public static TopKind topKind(ItemStack s) {
        if (isFoliage(s)) return TopKind.LEAVES;
        if (s.is(FERNS)) return TopKind.FERNS;
        if (s.is(GRASS)) return TopKind.GRASS;
        if (s.is(STRAW)) return TopKind.STRAW;
        return null;
    }

    public enum TopKind { LEAVES, FERNS, GRASS, STRAW }
}

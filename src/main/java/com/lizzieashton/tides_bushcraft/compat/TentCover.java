package com.lizzieashton.tides_bushcraft.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;

/** A real Simply Tents canvas roof overhead, not proximity to a tent outside. */
public final class TentCover {
    public static boolean overhead(Level level, BlockPos pos) {
        for (int y = 1; y <= 6; y++) {
            BlockPos at = pos.above(y);
            var state = level.getBlockState(at);
            var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            if (id.getNamespace().equals("simplytents") && id.getPath().equals("tent_roof_block")) {
                boolean openOrWall = false;
                for (var entry : state.getValues().entrySet())
                    if ((entry.getKey().getName().equals("open") || entry.getKey().getName().equals("is_wall"))
                            && Boolean.TRUE.equals(entry.getValue())) openOrWall = true;
                if (!openOrWall) return true;
            }
            if (!state.getCollisionShape(level, at).isEmpty()) return false;
        }
        return false;
    }
}

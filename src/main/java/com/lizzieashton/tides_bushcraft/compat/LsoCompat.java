package com.lizzieashton.tides_bushcraft.compat;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import sfiomn.legendarysurvivaloverhaul.api.temperature.TemperatureUtil;
import sfiomn.legendarysurvivaloverhaul.common.attachments.temperature.TemperatureAttachment;
import sfiomn.legendarysurvivaloverhaul.util.AttachmentUtil;

/** Legendary Survival Overhaul: only loaded when it's installed. */
public final class LsoCompat {
    private static final UUID BED = UUID.fromString("7a1c2e40-b05c-4d1a-9b7e-3c8e5f2d1b60");
    /** Middle of LSO's normal band (cold below 10, hot above 20). A warm bed brings you here, never past it. */
    private static final float COMFORTABLE = 15F;

    private LsoCompat() {
    }

    /** Warmth from the bed, in LSO's degrees, while the player lies in it. 0 removes it. */
    public static void setBedWarmth(Player player, float warmth) {
        TemperatureUtil.addTemperatureModifier(player, warmth, BED);
    }

    public static void setTentWarmth(Player player, boolean covered) {
        float warmth = covered ? Math.max(0, Math.min(4, COMFORTABLE - TemperatureUtil.getWorldTemperature(player.level(), player.blockPosition()))) : 0;
        TemperatureUtil.addTemperatureModifier(player, warmth, UUID.fromString("b2ac5ca4-d739-4910-8e49-e677598a1ad3"));
    }

    /**
     * The night is skipped in an instant, so set body temperature to what a night in this bed
     * would leave you at: the world's temperature at the bed plus the bed's warmth. A cold bed
     * wakes you cold; a warm one brings you towards comfortable, never past it.
     */
    public static void wake(Player player, Level level, BlockPos bed, float warmth) {
        float night = TemperatureUtil.getWorldTemperature(level, bed) + warmth;
        TemperatureAttachment temp = AttachmentUtil.getTempAttachment(player);
        if (temp == null) return;
        temp.setTemperatureLevel(Mth.clamp(night, 1, COMFORTABLE));
        setBedWarmth(player, 0);
    }
}

package com.lizzieashton.tides_bushcraft.compat;

import com.anthonynewington.pae.climate.LocalClimate;
import com.anthonynewington.pae.climate.Wind;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Only loaded when PAE is installed. Its climate also answers historical machine replay. */
public final class PaeWeather {
    public static float[] at(ServerLevel level, BlockPos pos) {
        var climate = LocalClimate.at(level, pos);
        float rain = LocalClimate.isRainingOn(level, pos) ? Math.max(.1F, climate.rainIntensity()) : 0;
        float wind = Math.max(0, climate.wind() / Wind.from(Wind.Band.STRONG_BREEZE) - .7F);
        return new float[]{rain, wind};
    }
}

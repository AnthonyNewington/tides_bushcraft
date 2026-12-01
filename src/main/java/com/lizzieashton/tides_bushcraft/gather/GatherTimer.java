package com.lizzieashton.tides_bushcraft.gather;

/** Server-clock effort: repeated packets cannot accelerate gathering. */
public final class GatherTimer {
    private long started = -1, last = -1;
    public boolean advance(long now) {
        if (started < 0 || now < last || now - last > 20) started = now;
        last = now;
        if (now - started < 120) return false;
        started = now;
        return true;
    }
    public int percent(long now) { return started < 0 ? 0 : (int) Math.clamp((now - started) * 100 / 120, 0, 100); }
}

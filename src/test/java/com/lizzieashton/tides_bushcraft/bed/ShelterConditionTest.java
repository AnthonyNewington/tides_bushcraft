package com.lizzieashton.tides_bushcraft.bed;

/** Standalone regression checks; no Minecraft bootstrap needed for the decay model. */
public final class ShelterConditionTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    private static ShelterCondition simulate(int seconds, float rain, float wind) {
        ShelterCondition c = new ShelterCondition();
        for (int i = 0; i < seconds; i++) c.advance(1F / 1200F, rain, wind, false);
        return c;
    }
    public static void main(String[] args) {
        var timer = new com.lizzieashton.tides_bushcraft.gather.GatherTimer();
        for (int i = 0; i < 1000; i++) check(!timer.advance(0), "Packet spam cannot replace elapsed time");
        for (int t = 8; t < 120; t += 8) check(!timer.advance(t), "Gathering must take six seconds");
        check(timer.advance(120), "Continuous gathering completes at six seconds");
        check(!timer.advance(150), "Pausing resets effort");
        for (int t = 158; t < 270; t += 8) check(!timer.advance(t), "Resumed gathering needs fresh effort");
        check(timer.advance(270), "Resumed work completes after six seconds");
        check(!timer.advance(10), "Clock rewind resets safely");
        ShelterCondition dry = simulate(1200, 0, 0);
        check(dry.cover() < .001F, "Leaves should need renewal after a dry day");
        check(!dry.collapsed(), "A dry frame should survive its first day");
        dry.leaves(); dry.leaves(); dry.leaves(); dry.leaves();
        check(dry.cover() > .999F, "Four foliage repairs must renew daily cover");
        ShelterCondition storm = simulate(1200, 1, 1.5F);
        check(storm.collapsed(), "A prolonged storm should collapse an unattended frame");
        check(storm.damp > .99F, "Rain must soak the shelter");
        ShelterCondition calm = simulate(300, 0, 0), rain = simulate(300, 1, 0), windy = simulate(300, 0, 1.5F);
        check(rain.leafWear > calm.leafWear && rain.frameWear > calm.frameWear, "Rain accelerates both kinds of wear");
        check(windy.leafWear > calm.leafWear && windy.frameWear > calm.frameWear, "Wind accelerates both kinds of wear");
        float oldFrame = windy.frameWear, oldLeaves = windy.leafWear;
        windy.stick();
        check(windy.frameWear < oldFrame && windy.leafWear == oldLeaves, "Stick repairs only the frame");
        ShelterCondition fire = simulate(200, 1, 0), air = simulate(200, 1, 0);
        fire.advance(.1F, 0, 0, true); air.advance(.1F, 0, 0, false);
        check(fire.damp < air.damp, "Nearby fire dries faster");
        ShelterCondition coarse = new ShelterCondition(), fine = simulate(300, .5F, .8F);
        coarse.advance(.25F, .5F, .8F, false);
        check(Math.abs(coarse.leafWear - fine.leafWear) < .0001F
                && Math.abs(coarse.frameWear - fine.frameWear) < .0001F
                && Math.abs(coarse.damp - fine.damp) < .0001F, "Replay partition must not change wear/dampness");
        check(simulate(4801, 0, 0).collapsed(), "Unmaintained dry frames eventually fall down");
        System.out.println("Gather timer and shelter condition checks passed: daily foliage, storms, repairs, drying and replay equivalence");
    }
}

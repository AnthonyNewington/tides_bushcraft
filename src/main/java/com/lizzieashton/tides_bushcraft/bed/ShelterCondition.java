package com.lizzieashton.tides_bushcraft.bed;

/** Time-based shelter decay, shared by live ticking and PAE's historical replay. */
public final class ShelterCondition {
    public float leafWear, frameWear, damp;

    public void advance(float days, float rain, float strongWind, boolean fire) {
        if (days <= 0) return;
        rain = Math.clamp(rain, 0F, 1F);
        strongWind = Math.clamp(strongWind, 0F, 3F);
        float target = rain > 0 ? 1 : 0;
        float speed = rain > 0 ? 20 * rain : (fire ? 12 : 3);
        damp = target + (damp - target) * (float) Math.exp(-days * speed);
        leafWear = Math.min(1, leafWear + days * (1 + rain + strongWind * .75F));
        frameWear = Math.min(1, frameWear + days * (.25F + rain * .25F + strongWind * strongWind * .6F));
    }

    public float cover() { return Math.max(0, 1 - leafWear); }
    public float strength() { return Math.max(0, 1 - frameWear); }
    public boolean collapsed() { return frameWear >= 1; }
    public void leaves() { leafWear = Math.max(0, leafWear - .25F); }
    public void stick() { frameWear = Math.max(0, frameWear - .125F); }
}

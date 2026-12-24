package dev.ascendant.client;

import net.minecraft.util.Mth;

/** A tick-updated value that eases toward its target and interpolates between frames. */
public final class Smooth {
    private float prev, now;

    public void to(float target, float rate) {
        prev = now;
        now += (target - now) * rate;
        if (Math.abs(target - now) < 1.0e-4f) now = target;
    }

    public void step(float target, float amount) {
        prev = now;
        now = Mth.approach(now, target, amount);
    }

    /** Moves there this tick, still interpolating between frames. */
    public void snapTo(float value) { prev = now; now = value; }
    public void snap(float value) { prev = now = value; }
    public float at(float partial) { return Mth.lerp(partial, prev, now); }
    public float get() { return now; }
}

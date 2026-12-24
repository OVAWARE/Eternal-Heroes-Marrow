package dev.ascendant.client.anim;

@FunctionalInterface
public interface Ease {
    float at(float t);

    Ease LINEAR = t -> t;
    Ease IN = t -> t * t * t;
    Ease OUT = t -> 1 - (1 - t) * (1 - t) * (1 - t);
    Ease IN_OUT = t -> t * t * (3 - 2 * t);
    /** Explosive start: most of the travel happens in the first frames. */
    Ease SNAP = t -> 1 - (float) Math.pow(1 - t, 5);
    /** Overshoots, then settles. */
    Ease BACK = t -> { float u = t - 1; return 1 + 2.4f * u * u * u + 1.4f * u * u; };
}

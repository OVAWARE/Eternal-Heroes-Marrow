package dev.ascendant.core;

public enum FlightMode {
    /** On the ground (or simply falling). */
    NONE,
    /** Casual, upright flight with full 3D strafing. */
    HOVER,
    /** Committed, horizontal flight along the look vector. Builds up to supersonic. */
    BOOST,
    /** Overdrive's sprint: never leaves the ground, but goes just as fast. */
    RUN,
    /** In the middle of one of Malevolent's leaps; see {@link Leap}. */
    LEAP,
    /** Weaver on the end of a thread, thrown off the end of one, and stuck to a wall; see {@link Swing}. */
    SWING, SOAR, CLING;

    public static FlightMode byId(int id) {
        return id >= 0 && id < values().length ? values()[id] : NONE;
    }

    public boolean airborne() { return this == HOVER || this == BOOST; }

    /** Covering ground faster than vanilla expects anyone to. */
    public boolean fast() { return this == BOOST || this == RUN || this == LEAP || this == SWING || this == SOAR; }

    /** Any of Weaver's own. */
    public boolean woven() { return this == SWING || this == SOAR || this == CLING; }
}

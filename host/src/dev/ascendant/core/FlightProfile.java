package dev.ascendant.core;

/**
 * How one hero moves: which {@link MoveStyle}, and how fast. Speeds are blocks per tick.
 *
 * <pre>{@code
 * FlightProfile.fly(0.42, 0.42, 0.13, 0.36).boost(0.75, 3.3, 0.034).ploughing()   // the full thing
 * FlightProfile.fly(0.30, 0.62, 0.09, 0.28)                                       // only ever floats
 * FlightProfile.on(MoveStyle.WALK)                                                // stays on the ground
 * }</pre>
 *
 * @param runs    fast flight on foot: sprints across the air instead of flying flat out
 * @param ploughs goes through whatever is in the way instead of round it
 */
public record FlightProfile(MoveStyle style, double hoverSpeed, double hoverFastSpeed, double hoverAccel, double verticalSpeed,
                            boolean canBoost, double boostStart, double boostMax, double boostAccel,
                            boolean runs, boolean ploughs) {
    /** Floats. Add {@link #boost} for somebody who can also get somewhere. */
    public static FlightProfile fly(double speed, double fast, double accel, double vertical) {
        return new FlightProfile(MoveStyle.FLY, speed, fast, accel, vertical, false, 0, 0, 0, false, false);
    }

    /** Anyone who doesn't. */
    public static FlightProfile on(MoveStyle style) {
        return new FlightProfile(style, 0.3, 0.3, 0.1, 0, false, SpeedRun.START, SpeedRun.TOP, 0, false, false);
    }

    public FlightProfile boost(double start, double max, double accel) {
        return new FlightProfile(style, hoverSpeed, hoverFastSpeed, hoverAccel, verticalSpeed, true, start, max, accel, runs, ploughs);
    }

    public FlightProfile running() {
        return new FlightProfile(style, hoverSpeed, hoverFastSpeed, hoverAccel, verticalSpeed, canBoost, boostStart, boostMax, boostAccel, true, ploughs);
    }

    public FlightProfile ploughing() {
        return new FlightProfile(style, hoverSpeed, hoverFastSpeed, hoverAccel, verticalSpeed, canBoost, boostStart, boostMax, boostAccel, runs, true);
    }

    /** Whether they are able to break the sound barrier at all. */
    public boolean outrunsSound() { return boostMax > SONIC; }

    /** Speed at which a boosting hero breaks the sound barrier. */
    public static final double SONIC = 1.9;
    /** Re-arm threshold, so hovering around the limit doesn't spam booms. */
    public static final double SONIC_EXIT = 1.45;
}

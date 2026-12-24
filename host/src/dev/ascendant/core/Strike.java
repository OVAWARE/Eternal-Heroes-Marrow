package dev.ascendant.core;

/**
 * One hit of a hero's bare-handed string.
 *
 * @param clip    animation to play
 * @param contact ticks from input to the hit landing; must match the clip
 * @param recover ticks before the next strike may start
 * @param damage  multiplier on the hero's punch damage
 * @param reach   how far the hit connects
 * @param forward push away from the attacker, blocks per tick
 * @param up      upward push
 */
public record Strike(String clip, int contact, int recover, float damage, double reach, double forward, double up, Kind kind) {
    public enum Kind {
        /** Keeps the target in range for the next hit. */
        LIGHT,
        /** Knocks the target into the air to be followed. */
        LAUNCHER,
        /** Drives the target into the ground. */
        SLAM,
        /** Drags the target in from further away. */
        PULL,
        /** String ender that sends the target flying. */
        FINISHER
    }
}

package dev.ascendant.core;

/**
 * How a hero fights a locked target.
 *
 * @param range        furthest a target can be locked
 * @param seesThrough  keeps the lock when the target breaks line of sight
 * @param showsHealth  reads the target's exact health
 * @param chase        furthest a punch will close the gap from the ground
 * @param airChase     the same while flying
 * @param blinks       closes the gap by folding space instead of charging
 * @param softChase    gap closed without a lock
 */
public record LockProfile(double range, boolean seesThrough, boolean showsHealth, double chase, double airChase, boolean blinks, double softChase) {
    public static final float BLINK_COST = 7;
}

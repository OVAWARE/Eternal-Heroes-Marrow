package dev.ascendant.core;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Weaver on a thread: it sticks where he is looking and he pulls himself along it, hand over hand. It has to be stuck to something
 * worth being pulled to, so there is no getting anywhere in the open. Also hanging on to walls. Runs on the local player.
 */
public final class Swing {
    public static final double REACH = 34, TOP = 1.55;
    private static final double GRIP = 0.16, NEAR = 1.9;
    /** Where to look for something to stick to, as (up, across) from the crosshair. Straight ahead first. */
    private static final int[][] SEARCH = {{0, 0}, {-6, 0}, {-12, 0}, {-6, 9}, {-6, -9}, {0, 9}, {0, -9}, {-20, 0}, {-14, 18}, {-14, -18}, {-29, 0}, {-26, 14}, {-26, -14}, {-39, 0}, {-22, 30}, {-22, -30}, {-50, 0}, {-42, 24}, {-42, -24}, {-62, 0}};

    public static Vec3 anchor;
    public static double length;
    public static int ticks;
    private static int stuck;

    private Swing() {}

    public static Vec3 hand(Vec3 feet) { return feet.add(0, 1.5, 0); }

    /** What a thread shot now would stick to: a wall, a roof or a tree close to the crosshair. Never the ground underneath. */
    public static Vec3 find(Player p) {
        Vec3 from = hand(p.position());
        for (int[] s : SEARCH) {
            float pitch = p.getXRot() + s[0];
            if (pitch < -89) continue;
            BlockHitResult hit = Combat.clip(p, from, from.add(Vec3.directionFromRotation(pitch, p.getYRot() + s[1]).scale(REACH)));
            if (hit.getType() != HitResult.Type.BLOCK || hit.getDirection() == Direction.UP) continue;
            Vec3 at = hit.getLocation();
            if (at.y > from.y - 1 && at.distanceTo(from) > NEAR + 0.8) return at;
        }
        return null;
    }

    /** @return false if there was nothing in reach for the thread to stick to */
    public static boolean begin(Player p) {
        anchor = find(p);
        if (anchor == null) return false;
        length = anchor.distanceTo(hand(p.position()));
        ticks = stuck = 0;
        return true;
    }

    /** There, or caught on something on the way. */
    public static boolean spent(Player p) { return anchor == null || hand(p.position()).distanceTo(anchor) < NEAR || stuck > 5 || ticks > 70; }

    /** Letting go keeps what speed he has. Right at the end of the thread it is a hop, to clear the edge. */
    public static void release(Player p) {
        Vec3 v = p.getDeltaMovement();
        if (anchor != null && hand(p.position()).distanceTo(anchor) < NEAR + 0.6) v = new Vec3(v.x * 0.55, Math.max(0.52, v.y * 0.5), v.z * 0.55);
        p.setDeltaMovement(v.length() > TOP ? v.normalize().scale(TOP) : v);
        anchor = null;
        ticks = 0;
    }

    static void travel(Player p, FlightMode mode, Vec3 input) {
        ticks++;
        if (mode == FlightMode.CLING) {
            cling(p, input);
            return;
        }
        Vec3 v = p.getDeltaMovement();
        float yaw = p.getYRot() * Mth.DEG_TO_RAD;
        double len = Math.max(1, input.horizontalDistance());
        Vec3 steer = new Vec3(input.x * Mth.cos(yaw) - input.z * Mth.sin(yaw), 0, input.z * Mth.cos(yaw) + input.x * Mth.sin(yaw)).scale(0.030 / len);
        if (mode == FlightMode.SOAR || anchor == null) {
            // Nothing holding him up but how fast he was going.
            v = new Vec3(v.x * 0.985 + steer.x, v.y * 0.99 - 0.072, v.z * 0.985 + steer.z);
        } else {
            Vec3 to = anchor.subtract(hand(p.position()));
            double far = to.length();
            to = to.scale(1 / Math.max(0.01, far));
            // Each pull is an arm's length: a heave, then a moment while the other hand reaches past.
            double heave = 0.72 + 0.38 * Math.max(0, Math.sin(ticks * 0.62)), along = v.dot(to), want = Math.min(TOP, 0.45 + 0.075 * ticks);
            Vec3 across = v.subtract(to.scale(along));
            // What isn't toward the thread swings, and dies away. His weight still hangs off the end of it.
            v = to.scale(along + Math.clamp(want - along, 0, 0.19) * heave).add(across.scale(0.93)).add(steer.scale(0.8)).add(0, -0.045, 0);
            length = Math.min(length, far);
            Vec3 rel = hand(p.position()).add(v).subtract(anchor);
            double d = rel.length();
            // The thread only gets shorter.
            if (d > length + 0.02) v = v.subtract(rel.scale((d - length) / d));
            if (v.length() > TOP) v = v.normalize().scale(TOP);
        }
        if (HeroFlight.rooted) v = v.scale(0.85);
        Vec3 was = p.position();
        p.setDeltaMovement(v);
        p.move(MoverType.SELF, v);
        stuck = mode == FlightMode.SWING && p.position().distanceTo(was) < 0.12 && ticks > 4 ? stuck + 1 : 0;
        p.calculateEntityAnimation(false);
    }

    private static boolean solid(Player p, Direction d) {
        return !p.level().noBlockCollision(p, p.getBoundingBox().deflate(0, 0.25, 0).move(d.getStepX() * GRIP, 0, d.getStepZ() * GRIP));
    }

    /** The wall he is up against, the one he is facing if there is a choice. */
    public static Direction wall(Player p) {
        Vec3 look = Vec3.directionFromRotation(0, p.getYRot());
        Direction best = null;
        double most = -2;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            double k = look.x * d.getStepX() + look.z * d.getStepZ();
            if (k > most && solid(p, d)) {
                most = k;
                best = d;
            }
        }
        return best;
    }

    public static boolean facing(Player p, Direction wall) {
        Vec3 look = Vec3.directionFromRotation(0, p.getYRot());
        return wall != null && look.x * wall.getStepX() + look.z * wall.getStepZ() > 0.45;
    }

    private static void cling(Player p, Vec3 input) {
        Direction w = wall(p);
        if (w == null) return;
        Vec3 look = Vec3.directionFromRotation(0, p.getYRot()), side = new Vec3(look.z, 0, -look.x);
        // Facing the wall, forward is up. Facing away from it, forward is down.
        double up = facing(p, w) || look.x * w.getStepX() + look.z * w.getStepZ() > -0.3 ? input.z : -input.z;
        Vec3 along = side.scale(input.x);
        along = w.getAxis() == Direction.Axis.X ? new Vec3(0, 0, along.z) : new Vec3(along.x, 0, 0);
        double pace = p.isSprinting() ? 0.34 : 0.23;
        Vec3 want = along.scale(pace).add(0, HeroFlight.rooted ? 0 : up * pace, 0), v = p.getDeltaMovement();
        v = new Vec3(Mth.lerp(0.5, v.x, want.x), Mth.lerp(0.5, v.y, want.y), Mth.lerp(0.5, v.z, want.z));
        Vec3 press = new Vec3(w.getStepX(), 0, w.getStepZ()).scale(0.08);
        p.move(MoverType.SELF, v.add(press));
        p.setDeltaMovement(v);
        p.calculateEntityAnimation(false);
    }

    /** Kicks off the wall, the way he is looking if that is away from it. */
    public static void kickOff(Player p) {
        Direction w = wall(p);
        Vec3 look = p.getLookAngle(), off = w == null ? Vec3.ZERO : new Vec3(-w.getStepX(), 0, -w.getStepZ());
        double into = look.dot(off);
        Vec3 dir = into < 0.2 ? look.add(off.scale(0.7 - into)) : look;
        p.setDeltaMovement(new Vec3(dir.x, 0, dir.z).normalize().scale(0.75).add(0, 0.62 + 0.3 * Math.max(0, look.y), 0));
        ticks = 0;
    }
}

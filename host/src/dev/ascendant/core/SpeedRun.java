package dev.ascendant.core;

import dev.ascendant.hero.overdrive.OverdriveAbilities;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Running at the speed of sound: over water, up walls, round trees, and (while phasing) through things. Local player only. */
public final class SpeedRun {
    public static final double START = 0.42, TOP = 5.6;
    /** Where he shifts up for the second time: Mach 2. */
    public static final double SECOND = FlightProfile.SONIC * 2;
    /** Speed below which water no longer holds. */
    private static final double AFLOAT = 0.55;

    public static double speed;
    public static boolean braking, phasing, climbing, onWater;
    /** Side of the last dodge around an obstacle, and how long ago it was. */
    public static int dodge, sinceDodge = 99;
    private static Vec3 heading = new Vec3(0, 0, 1);
    private static double lastY;

    private SpeedRun() {}

    /** How strongly time slows for everyone else at this pace, 0..1. */
    public static float slow(double speed) { return (float) Math.clamp((speed - 0.6) / 1.5, 0, 1); }

    /** Whether physics should let this player through walls. */
    public static boolean phasing(Player p, HeroData d) { return p.isLocalPlayer() ? phasing : d.isActive(OverdriveAbilities.PHASE); }

    public static void begin(Player p) {
        speed = Math.max(START, p.getDeltaMovement().horizontalDistance());
        heading = Vec3.directionFromRotation(0, p.getYRot());
        braking = climbing = onWater = false;
        lastY = p.getY();
    }

    /** @return true once a braking run has come to rest */
    public static boolean finished() { return braking && speed < 0.32; }

    /** Off the line like a shot, a push to get through the sound barrier, then a long pull to the top. Hills count. */
    private static double gain(Player p) {
        double g = speed < 1 ? 0.075 : speed < FlightProfile.SONIC ? 0.052 : 0.062 * (1 - 0.55 * (speed - FlightProfile.SONIC) / (TOP - FlightProfile.SONIC));
        double fell = p.onGround() || onWater ? lastY - p.getY() : 0;
        return g + Math.clamp(fell * 0.03, -0.02, 0.05);
    }

    static void travel(Player p, HeroData data, Vec3 input) {
        boolean run = data.flight == FlightMode.RUN;
        HeroFlight.slip(p, 2);
        Vec3 v = p.getDeltaMovement(), look = Vec3.directionFromRotation(0, p.getYRot()), side = new Vec3(look.z, 0, -look.x);
        boolean ground = p.onGround() || onWater;
        sinceDodge++;
        if (run) {
            if (HeroFlight.rooted) speed *= 0.55;
            else if (braking) speed *= ground ? 0.80 : 0.95;
            else speed = HeroFlight.uncharted(p, heading, speed) ? Math.max(1.6, speed - 0.25) : Math.min(TOP, speed + gain(p));
            Vec3 want = look.add(side.scale(input.x * 0.4)).normalize();
            double turn = 1 - Math.clamp(heading.dot(want), 0, 1);
            // Sharp at a jog, long carving bends flat out.
            Vec3 steered = heading.lerp(want, Mth.lerp(Math.min(1, speed / 3), 0.65, 0.30));
            heading = steered.lengthSqr() < 1.0e-4 ? want : steered.normalize();
            speed *= 1 - turn * 0.14;
        } else {
            double len = Math.max(1, input.horizontalDistance());
            Vec3 walk = look.scale(input.z / len).add(side.scale(input.x / len)).scale(p.isSprinting() ? 0.34 : 0.24);
            v = v.lerp(new Vec3(walk.x, v.y, walk.z), 0.4);
            speed = v.horizontalDistance();
            if (speed > 0.01) heading = v.multiply(1, 0, 1).normalize();
        }

        double vy = v.y;
        if (climbing && !braking && speed > 0.5) {
            vy = Math.min(2.4, speed * 0.62);
            speed *= 0.99;
        } else if (ground && HeroFlight.vertical > 0) vy = 0.44 + 0.10 * speed;
        else if (ground) vy = -0.08;
        else vy = (vy - 0.08) * 0.98;

        Vec3 step = heading.scale(climbing ? Math.min(speed, 0.6) : speed);
        if (run && !phasing && !climbing && speed > 0.7) step = step.add(dodge(p, step));
        lastY = p.getY();
        int n = Math.max(1, Mth.ceil(Math.max(step.length(), climbing ? vy : 0) / 0.85));
        boolean wall = false, snap = ground && vy <= 0;
        onWater = false;
        for (int i = 0; i < n && (!wall || climbing); i++) {
            Vec3 part = new Vec3(step.x / n, vy / n, step.z / n);
            if (phasing) through(p, part);
            else {
                p.setDeltaMovement(part);
                p.move(MoverType.SELF, part);
                wall = p.horizontalCollision && !p.minorHorizontalCollision;
                // Over the top: no sailing on up into the sky.
                if (climbing && !wall) break;
            }
            // Stay on the ground over crests and down slopes instead of sailing off every bump.
            if (snap && !p.onGround()) {
                Vec3 down = Entity.collideBoundingBox(p, new Vec3(0, -1.3, 0), p.getBoundingBox(), p.level(), List.of());
                if (down.y > -1.29 && down.y < -1.0e-4) p.move(MoverType.SELF, down);
            }
            if (run && vy <= 0 && speed > AFLOAT && skim(p)) vy = 0;
        }
        boolean was = climbing;
        climbing = run && wall && speed > 0.6 && !braking;
        // Over the top: keep the run, lose the climb.
        if (was && !climbing) vy = Math.min(vy, 0.30);
        if (wall && !climbing) speed *= 0.3;
        if (p.verticalCollision && !climbing) vy = 0;
        p.setDeltaMovement(heading.x * speed, vy, heading.z * speed);
        p.calculateEntityAnimation(false);
    }

    /** Fast enough, water is just another floor. */
    private static boolean skim(Player p) {
        for (double drop : new double[]{-0.05, 0.6}) {
            BlockPos at = BlockPos.containing(p.getX(), p.getY() + drop, p.getZ());
            FluidState f = p.level().getFluidState(at);
            if (f.isEmpty() || !p.level().getFluidState(at.above()).isEmpty() || p.level().getBlockState(at.above()).isSolid()) continue;
            double top = at.getY() + f.getHeight(p.level(), at) + 0.02;
            if (p.getY() > top + 0.05) continue;
            p.setPos(p.getX(), top, p.getZ());
            p.setOnGround(true);
            onWater = true;
            return true;
        }
        return false;
    }

    private static boolean clear(Player p, AABB box, Vec3 step) {
        int n = Math.max(1, Mth.ceil(step.length() / 0.45));
        for (int i = 1; i <= n; i++) if (!p.level().noBlockCollision(p, box.move(step.scale(i / (double) n)))) return false;
        return true;
    }

    /** A tree in the way is something to step around, not to run up. */
    private static Vec3 dodge(Player p, Vec3 step) {
        AABB box = p.getBoundingBox().move(0, p.maxUpStep() + 0.05, 0);
        Vec3 ahead = step.scale(1.35);
        if (clear(p, box, ahead)) return Vec3.ZERO;
        Vec3 side = new Vec3(heading.z, 0, -heading.x);
        for (double off = 0.6; off <= 1.9; off += 0.43) {
            for (int s : new int[]{dodge == 0 ? 1 : dodge, dodge == 0 ? -1 : -dodge}) {
                Vec3 over = side.scale(off * s);
                if (!clear(p, box, over) || !clear(p, box.move(over), ahead)) continue;
                dodge = s;
                sinceDodge = 0;
                return over;
            }
        }
        return Vec3.ZERO;
    }

    /** Walls are no obstacle; floors still are, and ordinary steps are still climbed. */
    private static void through(Player p, Vec3 part) {
        p.setPos(p.getX() + part.x, p.getY(), p.getZ() + part.z);
        AABB box = p.getBoundingBox().deflate(0.02);
        if (!p.level().noBlockCollision(p, box)) {
            for (double up = 0.125; up <= 1.05; up += 0.125) {
                if (!p.level().noBlockCollision(p, box.move(0, up, 0))) continue;
                p.setPos(p.getX(), p.getY() + up, p.getZ());
                break;
            }
        }
        boolean was = p.noPhysics;
        p.noPhysics = false;
        p.move(MoverType.SELF, new Vec3(0, part.y, 0));
        p.noPhysics = was;
    }
}

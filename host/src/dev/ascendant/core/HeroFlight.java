package dev.ascendant.core;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Flight physics. Runs on the controlling client (player movement is client-authoritative in vanilla too);
 * the server only suppresses its own gravity pass.
 */
public final class HeroFlight {
    /** Vertical intent captured from raw input: -1 descend, +1 ascend. Local player only. */
    public static int vertical;
    /** Set while an ability roots the local player. */
    public static boolean rooted;

    /** A lunge toward someone, overriding all other movement while set. Local player only. */
    public static net.minecraft.world.phys.Vec3 dash;
    /** Whether the local player has someone in their grip. */
    public static boolean carrying;

    // ------------------------------------------------------------------ feel. Local player only.
    /** How far a sidestep moves on each tick of it. */
    private static final double[] SLIP = {0.55, 0.95, 0.95, 0.80, 0.60, 0.42, 0.28, 0.16, 0.08};
    private static Vec3 slip = Vec3.ZERO;
    private static int slipping = 99;
    /** Ticks left of the kick that setting off gives, and speed owed back for the last hard turn. */
    private static int surge;
    private static double owed;
    /** 0..1: how long he has been floating the same way without letting up. */
    private static double cruise;

    private HeroFlight() {}

    /** Whether he is about to outrun the world: better to ease off than to stop dead at its edge and wait. */
    static boolean uncharted(Player p, Vec3 dir, double speed) {
        if (speed < 1.6) return false;
        Vec3 at = p.position().add(dir.multiply(1, 0, 1).scale(Math.min(48, speed * 12)));
        return !p.level().hasChunk(Mth.floor(at.x) >> 4, Mth.floor(at.z) >> 4);
    }

    /** Going from floating to flying. */
    public static void begin() {
        surge = 12;
        owed = 0;
    }

    /** A quick slide out of the way. @param way 0 left, 1 right, 2 back */
    public static void evade(Player p, int way) {
        Vec3 look = Vec3.directionFromRotation(0, p.getYRot()), right = new Vec3(-look.z, 0, look.x);
        slip = way == 0 ? right.scale(-1) : way == 1 ? right : look.scale(-1);
        slipping = 0;
    }

    /** Plays out a sidestep on top of whatever else the movement is doing. @param rate how many ticks of it to get through in one */
    static void slip(Player p, int rate) {
        if (slipping >= SLIP.length) return;
        Vec3 keep = p.getDeltaMovement();
        for (int i = 0; i < rate && slipping < SLIP.length; i++) p.move(MoverType.SELF, slip.scale(SLIP[slipping++]));
        p.setDeltaMovement(keep);
    }

    /** @return true if vanilla travel should be skipped */
    public static boolean travel(Player player, Vec3 input) {
        HeroData data = HeroData.get(player);
        Hero hero = data.hero();
        if (data.absent > 0) {
            player.resetFallDistance();
            player.setDeltaMovement(Vec3.ZERO);
            return true;
        }
        if (hero != null && dash != null && player.isLocalPlayer() && !player.isPassenger()) {
            player.resetFallDistance();
            player.setDeltaMovement(dash);
            player.move(MoverType.SELF, dash);
            player.calculateEntityAnimation(false);
            return true;
        }
        if (hero == null || player.isPassenger() || player.isSpectator()) return false;
        return hero.flight().style().travel().go(player, data, input);
    }

    /** {@link MoveStyle#FLY}. */
    static boolean fly(Player player, HeroData data, Vec3 input) {
        if (!data.flight.airborne()) return false;
        player.resetFallDistance();
        if (!player.isLocalPlayer()) return true;

        slip(player, 1);
        FlightProfile f = data.flightProfile();
        Vec3 v = player.getDeltaMovement();
        if (data.flight == FlightMode.BOOST && f.canBoost()) {
            v = f.runs() ? run(player, f, v, input) : f.ploughs() ? Plow.ahead(player, boost(player, f, v, input), carrying) : boost(player, f, v, input);
        } else {
            v = hover(player, f, v, input);
            owed = 0;
        }
        player.setDeltaMovement(v);
        player.move(MoverType.SELF, v);
        // move() zeroes blocked axes; keep that so hugging a wall doesn't bank up speed.
        player.calculateEntityAnimation(false);
        return true;
    }

    private static Vec3 hover(Player player, FlightProfile f, Vec3 v, Vec3 input) {
        // Builds up the longer he keeps going one way, so nudges stay small and crossings don't drag.
        boolean pushing = input.horizontalDistanceSqr() > 0.01 || vertical != 0;
        cruise = Math.clamp(cruise + (pushing && !rooted ? 0.028 : -0.12), 0, 1);
        double k = 1 + 0.5 * cruise * cruise * (3 - 2 * cruise), speed = (player.isSprinting() ? f.hoverFastSpeed() : f.hoverSpeed()) * k;
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        double len = Math.max(1, input.horizontalDistance());
        double sx = input.x / len, fz = input.z / len;
        Vec3 want = new Vec3(sx * Mth.cos(yaw) - fz * Mth.sin(yaw), 0, fz * Mth.cos(yaw) + sx * Mth.sin(yaw)).scale(speed);
        want = want.add(0, vertical * f.verticalSpeed() * k, 0);
        if (rooted) want = Vec3.ZERO;
        // Coming out of boost the hero is well above hover speed: brake harder, it reads as an air-brake.
        double over = Math.max(0, v.length() - speed * 1.3);
        // Quick to answer a push, longer to drift to a halt.
        double answer = pushing && v.lengthSqr() < want.lengthSqr() ? 1.6 : 1;
        return v.lerp(want, Math.min(0.26, f.hoverAccel() * answer + over * 0.06));
    }

    /** Sprinting on air: quick to start, quick to turn, and it only climbs as steeply as legs could. */
    private static Vec3 run(Player player, FlightProfile f, Vec3 v, Vec3 input) {
        Vec3 look = player.getLookAngle();
        Vec3 flat = Vec3.directionFromRotation(0, player.getYRot()), side = new Vec3(flat.z, 0, -flat.x);
        double speed = Math.min(f.boostMax(), Math.max(f.boostStart(), v.horizontalDistance()) + f.boostAccel());
        Vec3 dir = flat.add(side.scale(input.x * 0.35)).normalize();
        Vec3 want = dir.scale(speed * (1 - 0.25 * Math.abs(look.y))).add(0, look.y * speed * 0.75 + vertical * 0.35, 0);
        return rooted ? v.scale(0.7) : v.lerp(want, 0.38);
    }

    private static Vec3 boost(Player player, FlightProfile f, Vec3 v, Vec3 input) {
        Vec3 look = player.getLookAngle();
        double speed = Math.max(f.boostStart(), v.length());
        // Ease through the approach to the sound barrier, then surge past it.
        double accel = f.boostAccel();
        if (speed > FlightProfile.SONIC - 0.45 && speed < FlightProfile.SONIC) accel *= 0.7;
        else if (speed >= FlightProfile.SONIC) accel *= 2.6;
        if (surge > 0) {
            surge--;
            accel *= 2.4;
        }
        // Down is free, up has to be paid for.
        double fall = -look.y, cap = f.boostMax() * (1 + fall * (fall > 0 ? 0.28 : 0.16));
        if (fall > 0) accel += fall * 0.035;
        // Those who can't break the sound barrier can't fall through it either.
        if (f.boostMax() < FlightProfile.SONIC) cap = Math.min(cap, FlightProfile.SONIC - 0.06);

        Vec3 dir = v.lengthSqr() < 1.0e-4 ? look : v.normalize();
        double agility = Math.clamp(0.36 - speed * 0.05, 0.17, 0.36);
        Vec3 steered = dir.lerp(look, agility);
        dir = steered.lengthSqr() < 1.0e-4 ? look : steered.normalize();
        // Hard turns lean on speed, and most of it comes back on the way out of them.
        double turn = 1 - Math.clamp(dir.dot(look), 0, 1), lost = speed * turn * 0.14;
        speed -= lost;
        owed = Math.min(0.9, owed + lost * 0.75);
        if (turn < 0.02 && owed > 0) {
            double back = Math.min(owed, 0.07);
            owed -= back;
            accel += back;
        }
        // No getting back up to speed inside a mountain.
        if (Plow.since < 5) accel = owed = 0;
        if (uncharted(player, dir, speed)) {
            accel = 0;
            speed = Math.max(1.6, speed - 0.20);
        }
        if (speed <= cap) speed = accel > 0 ? Math.min(cap, Mth.lerp(0.02, speed + accel, cap)) : speed;
        // What a dive gave him lasts a while after he levels out.
        else speed = Math.max(cap, speed - 0.004 - (speed - cap) * 0.03);
        double strafe = input.x * 0.10;
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        return dir.scale(speed).add(Mth.cos(yaw) * strafe, vertical * 0.10, Mth.sin(yaw) * strafe);
    }
}

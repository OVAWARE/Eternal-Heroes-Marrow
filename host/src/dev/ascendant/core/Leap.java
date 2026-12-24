package dev.ascendant.core;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** One bound across half a village: thrown by the legs, steered only a little on the way. Local player only. */
public final class Leap {
    /** Leaps in a row before he has to touch the ground. */
    public static final int CHAIN = 2;
    public static int ticks, used;

    private Leap() {}

    public static void begin(Player p) {
        Vec3 look = p.getLookAngle();
        ticks = 0;
        used++;
        // Aimed at the ground from the air, it is an attack.
        Vec3 v = look.y < -0.45 && !p.onGround() ? look.scale(1.8) : look.scale(1.42).add(0, Math.clamp(0.72 - look.y * 0.35, 0.3, 0.85), 0);
        p.setOnGround(false);
        p.setDeltaMovement(v);
    }

    static void travel(Player p, Vec3 input) {
        ticks++;
        Vec3 v = p.getDeltaMovement();
        float yaw = p.getYRot() * Mth.DEG_TO_RAD;
        double sx = input.x, fz = input.z, len = Math.max(1, input.horizontalDistance());
        Vec3 steer = new Vec3(sx * Mth.cos(yaw) - fz * Mth.sin(yaw), 0, fz * Mth.cos(yaw) + sx * Mth.sin(yaw)).scale(0.034 / len);
        v = new Vec3(v.x * 0.985 + steer.x, v.y * 0.99 - 0.075, v.z * 0.985 + steer.z);
        if (HeroFlight.rooted) v = v.scale(0.9);
        p.setDeltaMovement(v);
        p.move(MoverType.SELF, v);
        p.calculateEntityAnimation(false);
    }
}

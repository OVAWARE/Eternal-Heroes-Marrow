package dev.ascendant.core;

import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** A few blocks of air folded out of the way. In between he only falls, and slowly. Counts with {@link Leap}. Local player only. */
public final class Skip {
    public static final int CHAIN = 3;
    private static final int FOLD = 2;
    private static Vec3 way = Vec3.ZERO;

    private Skip() {}

    public static void begin(Player p) {
        Leap.ticks = 0;
        Leap.used++;
        Vec3 look = p.getLookAngle();
        way = new Vec3(look.x, Math.max(look.y, -0.9) + 0.14, look.z).normalize();
        p.setOnGround(false);
        p.setDeltaMovement(way.scale(0.5));
    }

    static void travel(Player p, Vec3 input) {
        int t = Leap.ticks++;
        Vec3 v = p.getDeltaMovement();
        if (t < FOLD) v = way.scale(3.1);
        else if (t == FOLD) v = way.scale(0.46).add(0, 0.12, 0);
        else {
            float yaw = p.getYRot() * net.minecraft.util.Mth.DEG_TO_RAD, s = net.minecraft.util.Mth.sin(yaw), c = net.minecraft.util.Mth.cos(yaw);
            double len = Math.max(1, input.horizontalDistance());
            v = new Vec3(v.x * 0.94 + (input.x * c - input.z * s) * 0.036 / len, v.y * 0.98 - 0.052, v.z * 0.94 + (input.z * c + input.x * s) * 0.036 / len);
        }
        if (HeroFlight.rooted) v = v.scale(0.8);
        p.setDeltaMovement(v);
        p.move(MoverType.SELF, v);
        p.calculateEntityAnimation(false);
    }
}

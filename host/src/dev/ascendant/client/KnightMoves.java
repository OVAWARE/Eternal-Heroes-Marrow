package dev.ascendant.client;

import dev.ascendant.core.FlightMode;
import dev.ascendant.core.HeroData;
import dev.ascendant.core.HeroFlight;
import dev.ascendant.core.Heroes;
import dev.ascendant.hero.knight.KnightAbilities;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The Knight's own ways of getting about: rolling out of the way, and rising to roar. Local player only. */
public final class KnightMoves {
    private static final int ROLL = 7;
    private static Vec3 dir = Vec3.ZERO;
    private static int left;

    private KnightMoves() {}

    /** The way the keys point, or straight back if they don't. */
    static void dodge(LocalPlayer p) {
        float yaw = p.getYRot() * Mth.DEG_TO_RAD, f = p.input.getMoveVector().y, s = p.input.getMoveVector().x;
        if (Math.abs(f) + Math.abs(s) < 0.1f) f = HeroFlight.vertical == 0 ? -1 : 0;
        boolean air = HeroData.get(p).flight.airborne();
        dir = new Vec3(s * Mth.cos(yaw) - f * Mth.sin(yaw), air ? HeroFlight.vertical * 0.8 : 0, f * Mth.cos(yaw) + s * Mth.sin(yaw)).normalize();
        left = ROLL;
    }

    static void tick(LocalPlayer p) {
        HeroData d = HeroData.get(p);
        if (!d.is(Heroes.KNIGHT)) {
            left = 0;
            return;
        }
        ClientHero h = ClientHero.of(p);
        if (h.using(KnightAbilities.ROARING)) {
            left = 0;
            if (h.slotTicks == 2 && !d.flight.airborne()) FlightControls.set(p, d, FlightMode.HOVER);
            HeroFlight.dash = new Vec3(0, h.slotTicks > 4 && h.slotTicks < KnightAbilities.ROAR_OPEN - 2 ? 0.07 : 0, 0);
            return;
        }
        if (left <= 0) return;
        if (--left == 0) p.setDeltaMovement(dir.scale(0.32));
        else HeroFlight.dash = dir.scale(0.45 + 0.85 * left / ROLL);
    }
}

package dev.ascendant.hero.overdrive;

import dev.ascendant.core.*;
import dev.ascendant.core.Strike.Kind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Already there. Who they are, and what the server does about it. */
public final class OverdriveHero implements HeroLogic {
    private OverdriveHero() {}

    public static Hero define() {
        return new Hero("overdrive", 0xFFFFC21E, 0xFFFF5A1F,
                FlightProfile.on(MoveStyle.RUN),
                List.of(OverdriveAbilities.THROW, OverdriveAbilities.PHASE, OverdriveAbilities.CYCLONE,
                        OverdriveAbilities.BLITZ, OverdriveAbilities.SNATCH, OverdriveAbilities.ZERO_SECOND),
                new int[]{0, 1, Hero.FUSED, 2, Hero.KEY_GRAB, Hero.KEY_ULTIMATE},
                // Speedster: more hits than anyone can count, none of them heavy until the last.
                List.of(new Strike("od_jab", 1, 3, 0.6f, 2.5, 0.05, 0.05, Kind.LIGHT),
                        new Strike("od_cross", 1, 3, 0.6f, 2.5, 0.05, 0.05, Kind.LIGHT),
                        new Strike("od_hook", 1, 3, 0.65f, 2.5, 0.05, 0.05, Kind.LIGHT),
                        new Strike("od_elbow", 1, 3, 0.65f, 2.5, 0.05, 0.05, Kind.LIGHT),
                        new Strike("od_knee", 2, 4, 0.8f, 2.6, 0.08, 0.10, Kind.LIGHT),
                        new Strike("od_jab", 1, 3, 0.6f, 2.5, 0.05, 0.05, Kind.LIGHT),
                        new Strike("od_cross", 1, 3, 0.6f, 2.5, 0.05, 0.05, Kind.LIGHT),
                        new Strike("od_flurry", 2, 6, 1.3f, 2.8, 0.06, 0.08, Kind.LIGHT),
                        new Strike("od_uppercut", 2, 7, 1.1f, 2.7, 0.10, 0.85, Kind.LAUNCHER),
                        new Strike("od_finale", 4, 12, 2.6f, 3.2, 2.1, 0.40, Kind.FINISHER)),
                new LockProfile(48, false, false, 26, 8, false, 9),
                100, 0.55f, -4, 4,
                new OverdriveHero());
    }

    @Override public Body body() { return new Body(0.4, 0.65, 0, 0); }
    @Override public SoundEvent arrival() { return ModRegistry.S_TRANSFORM_OVERDRIVE.get(); }
    @Override public void leave(ServerPlayer p, HeroData d) { Overdrive.leave(p, d); }
    @Override public void tick(ServerPlayer p, HeroData d, Vec3 previous) { Overdrive.tick(p, d); }
    @Override public boolean carriesGently() { return true; }

    @Override
    public boolean click(ServerPlayer p, HeroData d, boolean right) {
        if (Overdrive.rider(p) != null) Overdrive.putDown(p, !right);
        else if (right && d.held != null) Grab.setDown(p, d);
        else return false;
        return true;
    }

    @Override
    public void hurt(dev.ascendant.core.Damage event, ServerPlayer p, HeroData d) {
        if (d.isActive(OverdriveAbilities.PHASE)) event.setCanceled(true);
    }
}

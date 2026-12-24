package dev.ascendant.hero.caldera;

import dev.ascendant.core.*;
import dev.ascendant.core.Strike.Kind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;

import java.util.List;

/** Rock, mostly. Who they are, and what the server does about it. */
public final class CalderaHero implements HeroLogic {
    private CalderaHero() {}

    public static Hero define() {
        return new Hero("caldera", 0xFFFF7A22, 0xFFFFD24A,
                // On a slab of himself.
                FlightProfile.fly(0.34, 0.50, 0.10, 0.34).boost(0.80, 1.80, 0.038),
                CalderaAbilities.ALL,
                new int[]{0, 1, Hero.FUSED, 2, Hero.KEY_GRAB, Hero.KEY_ULTIMATE},
                // Heavy and in no hurry.
                List.of(new Strike("cd_hook", 3, 7, 1.0f, 2.6, 0.16, 0.06, Kind.LIGHT),
                        new Strike("cd_hook_l", 3, 7, 1.0f, 2.6, 0.16, 0.06, Kind.LIGHT),
                        new Strike("cd_head", 3, 7, 1.2f, 2.6, 0.18, 0.08, Kind.LIGHT),
                        new Strike("cd_upper", 4, 10, 1.5f, 2.8, 0.12, 0.95, Kind.LAUNCHER),
                        new Strike("cd_stomp", 6, 15, 2.6f, 3.4, 0.30, -1.2, Kind.SLAM)),
                new LockProfile(46, false, false, 14, 26, false, 5),
                100, 0.55f, 8, 7,
                new CalderaHero());
    }

    @Override public Body body() { return Body.DEFAULT.scaled(-0.1); }
    @Override public SoundEvent arrival() { return ModRegistry.S_TRANSFORM_CALDERA.get(); }
    @Override public float regen(ServerPlayer p, HeroData d) { return Caldera.stoked(p) ? Caldera.STOKED : 1; }
    /** He is warmer than that himself. */
    @Override public void hurt(dev.ascendant.core.Damage event, ServerPlayer p, HeroData d) { if (event.getSource().is(DamageTypeTags.IS_FIRE)) event.setCanceled(true); }
}

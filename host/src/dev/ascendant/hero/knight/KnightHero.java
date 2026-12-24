package dev.ascendant.hero.knight;

import dev.ascendant.core.*;
import dev.ascendant.core.Strike.Kind;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageType;

import java.util.List;

/** It does not talk. Who they are, and what the server does about it. */
public final class KnightHero implements HeroLogic {
    private KnightHero() {}

    public static Hero define() {
        return new Hero("knight", 0xFFE8E4F4, 0xFF6A4E9A,
                // Drifts, until it folds into something with wings.
                FlightProfile.fly(0.36, 0.58, 0.10, 0.34).boost(0.90, 2.9, 0.045),
                List.of(KnightAbilities.SWORDS, KnightAbilities.BOX, KnightAbilities.TUNNEL, KnightAbilities.STARS, KnightAbilities.GRIP, KnightAbilities.ROARING),
                new int[]{0, 1, Hero.FUSED, 2, Hero.KEY_GRAB, Hero.KEY_ULTIMATE},
                // Duelist: an arm that is also a sword, so everything reaches further than it looks and nothing is thrown.
                List.of(new Strike("kn_slash", 3, 6, 1.0f, 3.5, 0.16, 0.08, Kind.LIGHT),
                        new Strike("kn_return", 3, 6, 1.0f, 3.5, 0.16, 0.08, Kind.LIGHT),
                        new Strike("kn_thrust", 3, 7, 1.2f, 4.4, 0.30, 0.08, Kind.LIGHT),
                        new Strike("kn_rise", 4, 9, 1.4f, 3.5, 0.16, 0.95, Kind.LAUNCHER),
                        new Strike("kn_wheel", 5, 14, 2.4f, 4.0, 1.4, 0.35, Kind.FINISHER)),
                new LockProfile(52, true, false, 18, 34, false, 6),
                100, 0.45f, 12, 7,
                new KnightHero());
    }

    @Override public SoundEvent arrival() { return ModRegistry.S_TRANSFORM_KNIGHT.get(); }
    @Override public ResourceKey<DamageType> fists(Strike strike) { return Combat.SWORD; }
    @Override public boolean rightClicks() { return true; }
    @Override public void hurt(dev.ascendant.core.Damage event, ServerPlayer p, HeroData d) { HeroLogic.rolled(event, d); }

    @Override
    public boolean click(ServerPlayer p, HeroData d, boolean right) {
        if (right) KnightAbilities.dodge(p, d);
        return right;
    }
}

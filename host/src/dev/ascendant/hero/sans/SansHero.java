package dev.ascendant.hero.sans;

import dev.ascendant.core.*;
import dev.ascendant.core.Strike.Kind;
import dev.ascendant.net.Net;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** He knows how this goes. Who they are, and what the server does about it. */
public final class SansHero implements HeroLogic {
    private SansHero() {}

    public static Hero define() {
        return new Hero("sans", 0xFF38D8F0, 0xFFFFE04A,
                // Walks. Slowly, if anybody lets him.
                FlightProfile.on(MoveStyle.WALK),
                SansAbilities.ALL,
                new int[]{0, 1, Hero.FUSED, 2, Hero.KEY_GRAB, Hero.KEY_ULTIMATE},
                // Quick, light and lazy: most of it is done with bones, and none of it waits its turn.
                List.of(new Strike("sa_swipe", 2, 3, 0.6f, 3.0, 0.08, 0.04, Kind.LIGHT),
                        new Strike("sa_swipe_back", 2, 3, 0.6f, 3.0, 0.08, 0.04, Kind.LIGHT),
                        new Strike("sa_jab", 2, 4, 0.7f, 3.3, 0.10, 0.05, Kind.LIGHT),
                        new Strike("sa_kick", 2, 4, 0.7f, 2.7, 0.10, 0.08, Kind.LIGHT),
                        new Strike("sa_lift", 3, 7, 1.0f, 3.0, 0.10, 0.95, Kind.LAUNCHER),
                        new Strike("sa_smash", 5, 12, 1.9f, 3.4, 0.30, -2.2, Kind.SLAM)),
                new LockProfile(50, false, true, 14, 24, false, 5),
                100, 0.80f, -10, 4,
                new SansHero());
    }

    @Override public Body body() { return Body.DEFAULT.scaled(-0.16); }
    @Override public SoundEvent arrival() { return ModRegistry.S_TRANSFORM_SANS.get(); }
    @Override public void arrive(ServerPlayer p, HeroData d) { d.schedule(20, () -> Net.voice(p, Voice.HEYA)); }
    @Override public void tick(ServerPlayer p, HeroData d, Vec3 previous) { Sans.tick(p, d); }
    @Override public ResourceKey<DamageType> fists(Strike strike) { return Combat.KARMA; }

    @Override
    public void hurt(dev.ascendant.core.Damage event, ServerPlayer p, HeroData d) {
        if (Sans.dodges(p, d, event.getSource(), event.getAmount())) event.setCanceled(true);
    }
}

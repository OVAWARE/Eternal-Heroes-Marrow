package dev.ascendant.hero.frisk;

import dev.ascendant.core.*;
import dev.ascendant.core.Strike.Kind;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** They just don't stop. Who they are, and what the server does about it. */
public final class FriskHero implements HeroLogic {
    private FriskHero() {}

    public static Hero define() {
        return new Hero("frisk", 0xFFFF3040, 0xFF4F9DFF,
                // One foot in front of the other.
                FlightProfile.on(MoveStyle.WALK),
                FriskAbilities.ALL,
                new int[]{0, 1, Hero.FUSED, 2, Hero.KEY_GRAB, Hero.KEY_ULTIMATE},
                // Not much behind any one of them. They just don't stop.
                List.of(new Strike("fr_swing", 2, 5, 0.8f, 2.7, 0.10, 0.06, Kind.LIGHT),
                        new Strike("fr_back", 2, 5, 0.8f, 2.7, 0.10, 0.06, Kind.LIGHT),
                        new Strike("fr_poke", 2, 5, 0.9f, 3.0, 0.16, 0.06, Kind.LIGHT),
                        new Strike("fr_shove", 3, 7, 1.0f, 2.6, 0.55, 0.20, Kind.LIGHT),
                        new Strike("fr_over", 4, 11, 1.9f, 3.0, 1.1, 0.40, Kind.FINISHER)),
                new LockProfile(40, false, true, 12, 16, false, 5),
                100, 0.55f, 4, 5.5f,
                new FriskHero());
    }

    @Override public Body body() { return Body.DEFAULT.scaled(-0.14); }
    @Override public SoundEvent arrival() { return ModRegistry.S_TRANSFORM_FRISK.get(); }
    @Override public void leave(ServerPlayer p, HeroData d) { Frisk.leave(p, d); }
    @Override public void tick(ServerPlayer p, HeroData d, Vec3 previous) { Frisk.tick(p, d); }
    @Override public ResourceKey<DamageType> fists(Strike strike) { return Combat.DETERMINATION; }
    @Override public float power(HeroData d) { return Frisk.power(d); }
}

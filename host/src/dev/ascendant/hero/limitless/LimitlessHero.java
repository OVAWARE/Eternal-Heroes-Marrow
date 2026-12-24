package dev.ascendant.hero.limitless;

import dev.ascendant.core.*;
import dev.ascendant.core.Strike.Kind;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Nothing reaches him. Who they are, and what the server does about it. */
public final class LimitlessHero implements HeroLogic {
    private LimitlessHero() {}

    public static Hero define() {
        return new Hero("limitless", 0xFF5AC8FF, 0xFF9A4DFF,
                FlightProfile.fly(0.30, 0.62, 0.09, 0.28),
                List.of(LimitlessAbilities.BLUE, LimitlessAbilities.RED, LimitlessAbilities.HOLLOW_PURPLE,
                        LimitlessAbilities.INFINITY, LimitlessAbilities.DOMAIN_EXPANSION),
                new int[]{0, 1, Hero.FUSED, 2, Hero.KEY_ULTIMATE},
                // Technician: quick, light hits that control spacing; almost all the damage is in the last one.
                List.of(new Strike("palm_right", 2, 5, 0.75f, 2.4, 0.12, 0.08, Kind.LIGHT),
                        new Strike("backfist", 2, 5, 0.75f, 2.4, 0.12, 0.08, Kind.LIGHT),
                        new Strike("kick", 4, 8, 1.1f, 2.9, 0.95, 0.28, Kind.LIGHT),
                        new Strike("blue_pull", 3, 7, 0.6f, 9, 0, 0.12, Kind.PULL),
                        new Strike("black_flash", 4, 14, 3.4f, 3.0, 2.3, 0.45, Kind.FINISHER)),
                new LockProfile(36, true, true, 18, 24, true, 4),
                100, 0.40f, 10, 6,
                new LimitlessHero());
    }

    @Override public ResourceKey<DamageType> fists(Strike strike) { return strike.kind() != Kind.LIGHT ? Combat.CURSED : Combat.IMPACT; }
    @Override public void tick(ServerPlayer p, HeroData d, Vec3 previous) { if (d.infinity) InfinityBarrier.tick(p, d); }

    @Override
    public void hurt(dev.ascendant.core.Damage event, ServerPlayer p, HeroData d) {
        if (d.infinity && InfinityBarrier.blocks(p, d, event.getSource())) event.setCanceled(true);
    }
}

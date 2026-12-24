package dev.ascendant.hero.flowery;

import dev.ascendant.core.*;
import dev.ascendant.core.Strike.Kind;
import dev.ascendant.net.Net;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** A showman with six friends and a way out. Who they are, and what the server does about it. */
public final class FloweryHero implements HeroLogic {
    private FloweryHero() {}

    public static Hero define() {
        return new Hero("flowery", 0xFFFFD23A, 0xFFFF7FB6,
                FlightProfile.fly(0.34, 0.34, 0.12, 0.30).boost(0.70, 1.30, 0.035).running(),
                List.of(FloweryAbilities.MY_JARONA, FloweryAbilities.THICKET, FloweryAbilities.FOUR_WAY,
                        FloweryAbilities.FRIENDS, FloweryAbilities.HONEY_KISS, FloweryAbilities.OMEGA),
                new int[]{0, 1, Hero.FUSED, 2, Hero.KEY_GRAB, Hero.KEY_ULTIMATE},
                // Showman: the fastest hands of the three and constant motion, but it takes the whole routine to hurt.
                List.of(new Strike("bloom_jab", 2, 4, 0.7f, 2.4, 0.14, 0.08, Kind.LIGHT),
                        new Strike("bloom_cross", 2, 5, 0.75f, 2.4, 0.14, 0.08, Kind.LIGHT),
                        new Strike("bloom_kick", 3, 6, 0.95f, 2.8, 0.20, 0.20, Kind.LIGHT),
                        new Strike("bloom_spin", 4, 8, 1.25f, 2.9, 0.12, 0.82, Kind.LAUNCHER),
                        new Strike("bloom_finale", 5, 13, 2.2f, 3.1, 1.7, 0.45, Kind.FINISHER)),
                new LockProfile(44, false, false, 18, 30, false, 6),
                100, 0.50f, 4, 6,
                new FloweryHero());
    }

    /** What the light makes of him. */
    private static final FlightProfile OMEGA = FlightProfile.fly(0.50, 0.50, 0.16, 0.42).boost(1.00, 1.80, 0.060).running();

    @Override public FlightProfile flight(Hero hero, HeroData d) { return d.omega > 0 ? OMEGA : hero.flight(); }
    @Override public SoundEvent arrival() { return ModRegistry.S_TRANSFORM_FLOWERY.get(); }
    @Override public void arrive(ServerPlayer p, HeroData d) { d.schedule(6, () -> Net.voice(p, Voice.WATCH_AND_LEARN)); }
    @Override public void tick(ServerPlayer p, HeroData d, Vec3 previous) { Flowery.tick(p, d, previous); }
    @Override public float regen(ServerPlayer p, HeroData d) { return d.omega > 0 ? 1.6f : 1; }
    @Override public float power(HeroData d) { return Flowery.power(d); }
    @Override public ResourceKey<DamageType> fists(Strike strike) { return Combat.FLOWERS; }

    @Override
    public void swing(ServerPlayer p, HeroData d, Strike strike) {
        if (strike.kind() == Kind.LIGHT && p.getRandom().nextInt(3) != 0) return;
        Net.voice(p, strike.kind() == Kind.FINISHER ? Voice.TAKE_THAT : p.getRandom().nextBoolean() ? Voice.HOO : Voice.HUH);
    }

    @Override
    public void hurt(dev.ascendant.core.Damage event, ServerPlayer p, HeroData d) {
        if (Flowery.deflects(p, d, event.getSource())) event.setCanceled(true);
        // It has done this to him before.
        if (event.getSource().getEntity() instanceof ServerPlayer by && HeroData.get(by).is(Heroes.KNIGHT)) event.setAmount(event.getAmount() * 1.25f);
    }
}

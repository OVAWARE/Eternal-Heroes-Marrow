package dev.ascendant.hero.jevil;

import dev.ascendant.core.*;
import dev.ascendant.core.Strike.Kind;
import dev.ascendant.net.Net;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** He can do anything. Who they are, and what the server does about it. */
public final class JevilHero implements HeroLogic {
    private JevilHero() {}

    public static Hero define() {
        return new Hero("jevil", 0xFFB45CFF, 0xFFC8F03C,
                // Bounces about, until he is a knife.
                FlightProfile.fly(0.38, 0.56, 0.15, 0.36).boost(0.85, 1.85, 0.05),
                JevilAbilities.ALL,
                new int[]{0, 1, Hero.FUSED, 2, Hero.KEY_GRAB, Hero.KEY_ULTIMATE},
                // Trickster: nothing hits very hard and nothing comes from where the last one did.
                List.of(new Strike("jv_slap", 2, 4, 0.7f, 2.5, 0.12, 0.08, Kind.LIGHT),
                        new Strike("jv_slap_back", 2, 4, 0.7f, 2.5, 0.12, 0.08, Kind.LIGHT),
                        new Strike("jv_tail", 3, 6, 0.95f, 3.3, 0.18, 0.12, Kind.LIGHT),
                        new Strike("jv_butt", 3, 6, 1.0f, 3.2, 0.16, 0.10, Kind.LIGHT),
                        new Strike("jv_box", 4, 9, 1.3f, 2.9, 0.12, 0.95, Kind.LAUNCHER),
                        new Strike("jv_wheel", 5, 13, 2.3f, 3.2, 1.6, 0.42, Kind.FINISHER)),
                new LockProfile(46, false, false, 18, 30, false, 6),
                100, 0.55f, 2, 6,
                new JevilHero());
    }

    @Override public Body body() { return Body.DEFAULT.scaled(-0.2); }
    @Override public SoundEvent arrival() { return ModRegistry.S_TRANSFORM_JEVIL.get(); }
    @Override public void arrive(ServerPlayer p, HeroData d) { d.schedule(14, () -> Net.voice(p, Voice.CHAOS_CHAOS)); }
    @Override public void tick(ServerPlayer p, HeroData d, Vec3 previous) { Jevil.tick(p, d); }
    @Override public ResourceKey<DamageType> fists(Strike strike) { return Combat.CHAOS; }
    @Override public boolean rightClicks() { return true; }
    @Override public void hurt(dev.ascendant.core.Damage event, ServerPlayer p, HeroData d) { HeroLogic.rolled(event, d); }

    @Override
    public boolean click(ServerPlayer p, HeroData d, boolean right) {
        if (!right || d.held != null) return false;
        Jevil.vanish(p, d);
        return true;
    }

    @Override
    public void moved(ServerPlayer p, HeroData d, FlightMode old, FlightMode now) {
        if (now != FlightMode.BOOST) return;
        Net.fx(p.level(), Fx.JEVIL_POOF, p.position().add(0, 0.8, 0), p.getLookAngle(), 2, p);
        p.level().playSound(null, p.blockPosition(), ModRegistry.S_SCYTHE_THROW.get(), p.getSoundSource(), 1.1f, 0.8f);
        // Not every single time.
        if (p.tickCount - d.saidAt > 300 || p.tickCount < d.saidAt) {
            d.saidAt = p.tickCount;
            Net.voice(p, Voice.METAMORPHOSIS);
        }
    }
}

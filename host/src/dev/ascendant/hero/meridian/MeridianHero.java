package dev.ascendant.hero.meridian;

import dev.ascendant.core.*;
import dev.ascendant.core.Strike.Kind;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** The light, and what it throws behind it. */
public final class MeridianHero implements HeroLogic {
    /** Quicker off the mark as Midnight, and nowhere near as fast once going. */
    private static final FlightProfile DARK = FlightProfile.fly(0.52, 0.52, 0.20, 0.42).boost(0.95, 2.3, 0.07);
    /** Arms a good deal longer than they were. */
    private static final List<Strike> CLAWS = List.of(
            new Strike("mi_claw", 3, 5, 0.95f, 3.5, 0.16, 0.08, Kind.LIGHT),
            new Strike("mi_claw_left", 3, 5, 0.95f, 3.5, 0.16, 0.08, Kind.LIGHT),
            new Strike("mi_drag", 4, 8, 1.1f, 6.5, 0, 0, Kind.PULL),
            new Strike("mi_rake", 5, 13, 2.0f, 4.0, 1.9, 0.4, Kind.FINISHER));

    public static Hero define() {
        return new Hero("meridian", 0xFFFF7A5C, 0xFFF6EBDD,
                FlightProfile.fly(0.44, 0.44, 0.15, 0.38).boost(0.80, 3.6, 0.036).ploughing(),
                List.of(MeridianAbilities.ZENITH_RAY, MeridianAbilities.SOLSTICE, MeridianAbilities.HIGH_NOON, MeridianAbilities.SHADOWBURN,
                        dev.ascendant.hero.paragon.ParagonAbilities.GRAB, MeridianAbilities.MIDNIGHT),
                new int[]{0, 1, Hero.FUSED, 2, Hero.KEY_GRAB, Hero.KEY_ULTIMATE},
                // Not trying very hard: one hand, open, and the other one at his side.
                List.of(new Strike("me_jab", 3, 5, 0.95f, 2.5, 0.20, 0.10, Kind.LIGHT),
                        new Strike("me_back", 3, 6, 1.0f, 2.6, 0.24, 0.12, Kind.LIGHT),
                        new Strike("me_lift", 4, 8, 1.3f, 2.6, 0.15, 0.95, Kind.LAUNCHER),
                        new Strike("me_push", 5, 14, 2.1f, 3.0, 2.2, 0.35, Kind.FINISHER)),
                new LockProfile(64, false, false, 16, 44, false, 5),
                100, 0.45f, 20, 9,
                new MeridianHero());
    }

    @Override public Body body() { return new Body(0.25, 0.4, 9, 0); }
    @Override public SoundEvent arrival() { return ModRegistry.S_TRANSFORM_MERIDIAN.get(); }
    @Override public float punchPitch() { return 0.98f; }

    @Override public FlightProfile flight(Hero hero, HeroData d) { return Meridian.dark(d) ? DARK : hero.flight(); }
    @Override public List<Strike> combo(Hero hero, HeroData d) { return Meridian.dark(d) ? CLAWS : hero.combo(); }
    @Override public ResourceKey<DamageType> fists(Strike strike) { return strike.clip().startsWith("mi_") ? Combat.UMBRA : Combat.IMPACT; }
    @Override public float power(HeroData d) { return Meridian.dark(d) ? 1.25f : 1; }
    @Override public float regen(ServerPlayer p, HeroData d) { return Meridian.dark(d) ? 1.5f : 1; }

    @Override public void tick(ServerPlayer p, HeroData d, Vec3 previous) { Meridian.tick(p, d); }
    @Override public void leave(ServerPlayer p, HeroData d) { Meridian.drop(d); }

    @Override
    public void hurt(dev.ascendant.core.Damage event, ServerPlayer p, HeroData d) {
        // Nothing gets in while one is becoming the other, and not much once it is dark.
        if (d.act == MeridianAbilities.ACT_TURN) event.setCanceled(true);
        else if (Meridian.dark(d)) event.setAmount(event.getAmount() * 0.7f);
    }
}

package dev.ascendant.hero.ironclad;

import dev.ascendant.core.*;
import dev.ascendant.core.Strike.Kind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;

import java.util.List;

/** A man in a machine. Who they are, and what the server does about it. */
public final class IroncladHero implements HeroLogic {
    private IroncladHero() {}

    public static Hero define() {
        return new Hero("ironclad", 0xFFF2B02E, 0xFF62E6FF,
                // Four rockets and a great deal of practice.
                FlightProfile.fly(0.42, 0.66, 0.12, 0.42).boost(1.00, 2.25, 0.045),
                IroncladAbilities.ALL,
                new int[]{0, 1, Hero.FUSED, 2, Hero.KEY_GRAB, Hero.KEY_ULTIMATE},
                // Boxer in a machine: straight lines, and a rocket behind the last two.
                List.of(new Strike("ic_jab", 2, 5, 0.8f, 2.6, 0.12, 0.05, Kind.LIGHT),
                        new Strike("ic_cross", 2, 5, 0.9f, 2.7, 0.14, 0.05, Kind.LIGHT),
                        new Strike("ic_elbow", 3, 6, 1.1f, 2.6, 0.16, 0.08, Kind.LIGHT),
                        new Strike("ic_upper", 4, 9, 1.4f, 2.8, 0.14, 1.00, Kind.LAUNCHER),
                        new Strike("ic_palm", 4, 13, 2.4f, 3.4, 1.8, 0.30, Kind.FINISHER)),
                new LockProfile(60, false, true, 18, 34, false, 6),
                100, 0.50f, 8, 7,
                new IroncladHero());
    }

    @Override public SoundEvent arrival() { return ModRegistry.S_TRANSFORM_IRONCLAD.get(); }

    @Override
    public void hurt(dev.ascendant.core.Damage event, ServerPlayer p, HeroData d) {
        if (Ironclad.blocks(p, d, event.getSource(), event.getAmount())) event.setCanceled(true);
        else event.setAmount(event.getAmount() * 0.8f);
    }
}

package dev.ascendant.hero.paragon;

import dev.ascendant.core.*;
import dev.ascendant.core.Strike.Kind;

import java.util.List;

/** The strongest man alive, and what that sounds like. Who they are, and what the server does about it. */
public final class ParagonHero implements HeroLogic {
    private ParagonHero() {}

    public static Hero define() {
        return new Hero("paragon", 0xFFFFB84A, 0xFFE0293B,
                FlightProfile.fly(0.42, 0.42, 0.13, 0.36).boost(0.75, 3.3, 0.034).ploughing(),
                List.of(ParagonAbilities.HEAT_VISION, ParagonAbilities.THUNDERCLAP, ParagonAbilities.METEOR_PUNCH, ParagonAbilities.GRAB),
                new int[]{0, 1, 2, Hero.KEY_GRAB},
                // Brawler: heavy, deliberate, throws people around. Long charge, long recovery on the enders.
                List.of(new Strike("punch_right", 3, 6, 1.0f, 2.4, 0.22, 0.10, Kind.LIGHT),
                        new Strike("punch_left", 3, 6, 1.0f, 2.4, 0.22, 0.10, Kind.LIGHT),
                        new Strike("body_hook", 3, 8, 1.25f, 2.4, 0.18, 0.16, Kind.LIGHT),
                        new Strike("punch_finisher", 5, 10, 1.5f, 2.6, 0.22, 1.05, Kind.LAUNCHER),
                        new Strike("hammer", 5, 16, 2.3f, 3.0, 0.45, -2.5, Kind.SLAM)),
                new LockProfile(64, false, false, 16, 44, false, 5),
                100, 0.45f, 20, 9,
                new ParagonHero());
    }

    @Override public Body body() { return new Body(0.25, 0.4, 9, 0); }
    @Override public float punchPitch() { return 0.94f; }
}

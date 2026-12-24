package dev.ascendant.hero.gloam;

import dev.ascendant.core.*;
import dev.ascendant.core.Strike.Kind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Never on his own. Who they are, and what the server does about it. */
public final class GloamHero implements HeroLogic {
    private GloamHero() {}

    public static Hero define() {
        return new Hero("gloam", 0xFF35D6A0, 0xFFE8E0CC,
                // Hanging from something with wings.
                FlightProfile.fly(0.34, 0.46, 0.09, 0.32).boost(0.75, 1.75, 0.032),
                GloamAbilities.ALL,
                new int[]{0, 1, Hero.FUSED, 2, Hero.KEY_GRAB, Hero.KEY_ULTIMATE},
                // Summoner: hands and feet are for keeping people busy until something bigger gets there.
                List.of(new Strike("gl_jab", 2, 5, 0.8f, 2.6, 0.14, 0.08, Kind.LIGHT),
                        new Strike("gl_cross", 2, 5, 0.8f, 2.6, 0.14, 0.08, Kind.LIGHT),
                        new Strike("gl_low", 3, 6, 0.95f, 3.0, 0.16, 0.08, Kind.LIGHT),
                        new Strike("gl_knee", 3, 8, 1.2f, 2.7, 0.14, 0.92, Kind.LAUNCHER),
                        new Strike("gl_heel", 4, 14, 2.2f, 3.1, 0.35, -2.4, Kind.SLAM)),
                new LockProfile(44, false, false, 15, 28, false, 5),
                100, 0.45f, 8, 6,
                new GloamHero());
    }

    @Override public SoundEvent arrival() { return ModRegistry.S_TRANSFORM_GLOAM.get(); }
    @Override public void leave(ServerPlayer p, HeroData d) { Gloam.leave(p, d); }
    @Override public void tick(ServerPlayer p, HeroData d, Vec3 previous) { Gloam.tick(p, d); }
    @Override public float regen(ServerPlayer p, HeroData d) { return Gloam.dark(p) ? Gloam.FED : 1; }
    @Override public void hurt(dev.ascendant.core.Damage event, ServerPlayer p, HeroData d) { if (Gloam.sunk(d)) event.setCanceled(true); }
}

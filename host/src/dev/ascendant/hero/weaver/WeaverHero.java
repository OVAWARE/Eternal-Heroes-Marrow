package dev.ascendant.hero.weaver;

import dev.ascendant.core.*;
import dev.ascendant.core.Strike.Kind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Red thread, and something for it to hold on to. Who they are, and what the server does about it. */
public final class WeaverHero implements HeroLogic {
    private WeaverHero() {}

    public static Hero define() {
        return new Hero("weaver", 0xFFE8283A, 0xFFF4EAE8,
                FlightProfile.on(MoveStyle.SWING),
                List.of(WeaverAbilities.TETHER, WeaverAbilities.BOBBIN, WeaverAbilities.LOOM_SHOT, WeaverAbilities.SAFETY_NET, WeaverAbilities.WHIRL, WeaverAbilities.STRUNG_UP),
                new int[]{0, 1, Hero.FUSED, 2, Hero.KEY_GRAB, Hero.KEY_ULTIMATE},
                // Acrobat: mostly feet, light and quick, and the longest leap to a target of anyone on the ground.
                List.of(new Strike("wv_palm", 2, 5, 0.8f, 3.1, 0.14, 0.08, Kind.LIGHT),
                        new Strike("wv_hook", 2, 5, 0.8f, 3.1, 0.14, 0.08, Kind.LIGHT),
                        new Strike("wv_sweep", 3, 6, 1.0f, 3.4, 0.18, 0.10, Kind.LIGHT),
                        new Strike("wv_rise", 3, 8, 1.2f, 3.2, 0.14, 0.95, Kind.LAUNCHER),
                        new Strike("wv_drop", 4, 8, 1.3f, 3.4, 0.30, -1.3, Kind.SLAM),
                        new Strike("wv_finish", 4, 13, 2.2f, 3.8, 1.6, 0.42, Kind.FINISHER)),
                new LockProfile(46, false, false, 20, 26, false, 6),
                100, 0.55f, 8, 6,
                new WeaverHero());
    }

    @Override public Body body() { return new Body(0.25, 0.65, 0, 0); }
    @Override public SoundEvent arrival() { return ModRegistry.S_TRANSFORM_WEAVER.get(); }
    @Override public void tick(ServerPlayer p, HeroData d, Vec3 previous) { Weaver.tick(p, d, previous); }
    @Override public void moved(ServerPlayer p, HeroData d, FlightMode old, FlightMode now) { Weaver.moved(p, d, old, now); }

    @Override
    public void hurt(dev.ascendant.core.Damage event, ServerPlayer p, HeroData d) {
        if (Weaver.sidesteps(p, d, event.getSource())) event.setCanceled(true);
    }
}

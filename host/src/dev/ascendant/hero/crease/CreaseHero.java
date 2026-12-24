package dev.ascendant.hero.crease;

import dev.ascendant.core.*;
import dev.ascendant.core.Strike.Kind;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Never goes the long way round. */
public final class CreaseHero implements HeroLogic {
    public static Hero define() {
        return new Hero("crease", 0xFF4FE3DC, 0xFFFF4FA3,
                FlightProfile.on(MoveStyle.SKIP),
                List.of(CreaseAbilities.SHORTCUT, CreaseAbilities.FOLD, CreaseAbilities.TESSERACT, CreaseAbilities.LOOP, CreaseAbilities.POCKET, CreaseAbilities.CLOSED_WORLD),
                new int[]{0, 1, Hero.FUSED, 2, Hero.KEY_GRAB, Hero.KEY_ULTIMATE},
                // Flat hands and straight lines, like somebody making paper aeroplanes out of people.
                List.of(new Strike("cr_edge", 3, 5, 0.95f, 2.8, 0.20, 0.10, Kind.LIGHT),
                        new Strike("cr_back", 3, 6, 1.0f, 2.8, 0.22, 0.12, Kind.LIGHT),
                        new Strike("cr_reach", 4, 8, 1.1f, 6.5, 0, 0, Kind.PULL),
                        new Strike("cr_lift", 4, 8, 1.3f, 2.8, 0.15, 0.95, Kind.LAUNCHER),
                        new Strike("cr_press", 5, 14, 2.1f, 3.2, 2.0, 0.35, Kind.FINISHER)),
                new LockProfile(48, false, false, 14, 14, false, 4.5),
                100, 0.45f, 16, 8,
                new CreaseHero());
    }

    @Override public Body body() { return new Body(0.30, 0.6, 0, 0); }
    @Override public SoundEvent arrival() { return ModRegistry.S_TRANSFORM_CREASE.get(); }
    @Override public float punchPitch() { return 1.18f; }

    @Override public void tick(ServerPlayer p, HeroData d, Vec3 previous) { Crease.tick(p, d); }
    @Override public void leave(ServerPlayer p, HeroData d) { Crease.letGo(p); }

    @Override
    public boolean click(ServerPlayer p, HeroData d, boolean right) {
        if (d.omega == 0) return false;
        if (right) Crease.squeeze(p);
        else Crease.unpack(p);
        return true;
    }

    @Override
    public void moved(ServerPlayer p, HeroData d, FlightMode old, FlightMode now) {
        if (now != FlightMode.LEAP) return;
        Net.anim(p, "cr_skip");
        Net.fx(p.level(), Fx.SKIP, p.position().add(0, 1, 0), p.getLookAngle(), 1, p);
        p.level().playSound(null, p.blockPosition(), ModRegistry.S_SKIP.get(), p.getSoundSource(), 0.9f, 0.95f + p.getRandom().nextFloat() * 0.15f);
    }
}

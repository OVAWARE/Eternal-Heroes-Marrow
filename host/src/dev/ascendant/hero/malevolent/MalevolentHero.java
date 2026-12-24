package dev.ascendant.hero.malevolent;

import dev.ascendant.core.*;
import dev.ascendant.core.Strike.Kind;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** A king, of a sort. Who they are, and what the server does about it. */
public final class MalevolentHero implements HeroLogic {
    private MalevolentHero() {}

    public static Hero define() {
        return new Hero("malevolent", 0xFFE0243A, 0xFF5C0A14,
                FlightProfile.on(MoveStyle.LEAP),
                List.of(MalevolentAbilities.DISMANTLE, MalevolentAbilities.CLEAVE, MalevolentAbilities.WORLD_SLASH,
                        MalevolentAbilities.FUGA, MalevolentAbilities.REVERSE, MalevolentAbilities.SHRINE),
                new int[]{0, 1, Hero.FUSED, 2, Hero.KEY_GRAB, Hero.KEY_ULTIMATE},
                // Butcher: not fast, not fancy. Every hit is meant to be the last one.
                List.of(new Strike("mal_claw", 3, 6, 1.0f, 2.7, 0.20, 0.08, Kind.LIGHT),
                        new Strike("mal_rip", 3, 6, 1.0f, 2.7, 0.20, 0.08, Kind.LIGHT),
                        new Strike("mal_elbow", 3, 7, 1.25f, 2.5, 0.14, 0.10, Kind.LIGHT),
                        new Strike("mal_rise", 4, 9, 1.5f, 2.9, 0.15, 0.98, Kind.LAUNCHER),
                        new Strike("mal_axe", 5, 15, 2.5f, 3.2, 0.40, -2.6, Kind.SLAM)),
                new LockProfile(48, false, false, 20, 14, false, 6),
                100, 0.45f, 16, 8,
                new MalevolentHero());
    }

    @Override public Body body() { return new Body(0.35, 0.65, 0, 0); }
    @Override public SoundEvent arrival() { return ModRegistry.S_TRANSFORM_MALEVOLENT.get(); }

    @Override
    public void moved(ServerPlayer p, HeroData d, FlightMode old, FlightMode now) {
        if (now == FlightMode.LEAP) {
            Net.anim(p, "mal_leap");
            Net.fx(p.level(), Fx.LEAP, p.position(), p.getLookAngle(), 1, p);
            p.level().playSound(null, p.blockPosition(), ModRegistry.S_LEAP.get(), p.getSoundSource(), 1.3f, 0.95f + p.getRandom().nextFloat() * 0.1f);
        } else if (old == FlightMode.LEAP) touchdown(p, d);
    }

    /** The end of a leap. Harder the further he fell. */
    private static void touchdown(ServerPlayer player, HeroData data) {
        double fall = -data.motion.y;
        if (fall < 0.45 || Combat.clip(player, player.position().add(0, 0.5, 0), player.position().add(0, -2.5, 0)).getType() != HitResult.Type.BLOCK) return;
        ServerLevel level = player.level();
        float power = (float) Math.clamp(fall / 1.1, 0.5, 1.5);
        Net.anim(player, "mal_land");
        Net.fx(level, Fx.HERO_LANDING, player.position(), new Vec3(0, 1, 0), power, player);
        level.playSound(null, player.blockPosition(), ModRegistry.S_LANDING.get(), player.getSoundSource(), 1.2f * power, 0.85f);
        if (power > 0.9) Destruction.sphere(level, player, player.position().add(0, -0.8, 0), 1.6 * power, 3, 0);
        Combat.shockwave(player, player.position(), 4.5 * power, 8 * power, 0.9 * power);
    }
}

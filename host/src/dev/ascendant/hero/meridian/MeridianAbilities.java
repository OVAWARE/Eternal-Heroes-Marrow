package dev.ascendant.hero.meridian;

import dev.ascendant.core.*;
import dev.ascendant.entity.LastHourEntity;
import dev.ascendant.entity.Domain;
import dev.ascendant.net.Net;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** The same six keys mean something else once Midnight is out. */
public final class MeridianAbilities {
    public static final int LANCE_FULL = 26, LANCE_MIN = 5;
    /** Ticks from raising the hand to the light going out behind somebody. */
    public static final int SHADOW_AT = 6;
    public static final int SUNS_FIRE = 38;
    /** When the light gives out, and when he can move again. */
    public static final int DARK_FLIP = 28, DARK_TURN = 48, DARK_TICKS = 480;
    public static final int LAST_HOUR_AT = 22;
    public static final int ACT_TURN = 1, ACT_LAST_HOUR = 2;

    private static void sound(Ability.Context c, SoundEvent s, float volume, float pitch) {
        c.level().playSound(null, c.player().blockPosition(), s, c.player().getSoundSource(), volume, pitch);
    }

    /** Hold: a sun in the palm of the hand. Let go: a line of it. As Midnight, tendrils. */
    public static final Ability ZENITH_RAY = new Ability("zenith_ray", 34, 10) {
        @Override public Ability fuse(Ability other) { return other == SOLSTICE ? HIGH_NOON : null; }
        @Override public int maxTicks() { return 100; }
        @Override public int minTicks() { return LANCE_MIN; }
        @Override public boolean sustained() { return true; }
        @Override public float drain() { return 0.12f; }
        @Override public boolean whileHolding() { return false; }

        @Override
        public void start(Context c) {
            boolean dark = Meridian.dark(c.data());
            Net.anim(c.player(), dark ? "mi_coil" : "me_lance");
            sound(c, (dark ? ModRegistry.S_TENDRIL_COIL : ModRegistry.S_LANCE_CHARGE).get(), 1, 1);
        }

        @Override
        public void end(Context c, int t) {
            float k = Math.clamp(t / (float) LANCE_FULL, 0, 1);
            if (Meridian.dark(c.data())) Meridian.tendrils(c.player(), c.data(), k);
            else Meridian.lance(c.player(), c.data(), k);
        }
    };

    /** Hold: everything in the air near him stays there. Let go: it goes back. As Midnight, a step through the dark. */
    public static final Ability SOLSTICE = new Ability("solstice", 70, 10) {
        @Override public Ability fuse(Ability other) { return other == ZENITH_RAY ? HIGH_NOON : null; }
        @Override public int maxTicks() { return 120; }
        @Override public int minTicks() { return 4; }
        @Override public boolean sustained() { return true; }
        @Override public float drain() { return 0.35f; }
        @Override public boolean whileHolding() { return false; }
        @Override public int cooldownAfter(HeroData d, int t) { return Meridian.dark(d) ? 26 : cooldown(); }

        @Override
        public void start(Context c) {
            boolean dark = Meridian.dark(c.data());
            Net.anim(c.player(), dark ? "mi_melt" : "me_still");
            sound(c, (dark ? ModRegistry.S_MELT : ModRegistry.S_STILL).get(), 1.1f, 1);
        }

        @Override
        public void tick(Context c, int t) {
            if (!Meridian.dark(c.data())) Meridian.still(c.player(), c.data());
            else if (t == 4) {
                Meridian.melt(c.player(), c.data());
                HeroServer.stopAbility(c.player(), c.data(), false);
            }
        }

        @Override public void end(Context c, int t) { if (!Meridian.dark(c.data())) Meridian.fling(c.player(), c.data()); }
    };

    /** Both at once: all of it, out of him, in every direction. As Midnight, in from every direction. */
    public static final Ability HIGH_NOON = new Ability("high_noon", 340, 40) {
        @Override public int maxTicks() { return SUNS_FIRE + 12; }
        @Override public boolean fusedFrom(Ability part) { return part == ZENITH_RAY || part == SOLSTICE; }
        @Override public boolean roots() { return true; }
        @Override public boolean whileHolding() { return false; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "me_suns");
            sound(c, (Meridian.dark(c.data()) ? ModRegistry.S_ECLIPSE_CHARGE : ModRegistry.S_SUNS_CHARGE).get(), 2, 1);
        }

        @Override
        public void tick(Context c, int t) {
            if (t < SUNS_FIRE && Meridian.dark(c.data())) Meridian.draw(c.player(), t);
            if (t == SUNS_FIRE) Meridian.suns(c.player(), c.data());
        }
    };

    /** A look, and all that is left of them is a mark on the ground. */
    public static final Ability SHADOWBURN = new Ability("shadowburn", 100, 18) {
        @Override public boolean whileHolding() { return false; }
        @Override public int cooldownAfter(HeroData d, int t) { return Meridian.dark(d) ? 70 : cooldown(); }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "me_imprint");
            c.data().schedule(SHADOW_AT, () -> Meridian.imprint(c.player(), c.data()));
        }
    };

    /** Out comes the other one. Once it is out: the lights go off for everybody. */
    public static final Ability MIDNIGHT = new Ability("midnight", 900, 0) {
        @Override public boolean ready(HeroData d) { return d.act == 0; }
        @Override public boolean isToggledOn(HeroData d) { return d.omega > 0; }
        @Override public int maxTicks() { return DARK_TURN; }
        @Override public boolean roots() { return true; }
        @Override public boolean opensDomain() { return true; }
        @Override public boolean whileHolding() { return false; }
        /** The long wait starts when it goes back in, not when it comes out. */
        @Override public int cooldownAfter(HeroData d, int t) { return 30; }

        @Override
        public void start(Context c) {
            boolean dark = Meridian.dark(c.data());
            c.data().act = dark ? ACT_LAST_HOUR : ACT_TURN;
            Net.anim(c.player(), dark ? "last_hour" : "midnight");
            sound(c, (dark ? ModRegistry.S_LAST_HOUR_CAST : ModRegistry.S_MIDNIGHT_OUT).get(), 2, 1);
        }

        @Override
        public void tick(Context c, int t) {
            HeroData d = c.data();
            if (d.act == ACT_TURN && t == DARK_FLIP) Meridian.turn(c.player(), d);
            if (d.act != ACT_LAST_HOUR) return;
            if (t == LAST_HOUR_AT && Domain.of(c.player()) == null) {
                LastHourEntity.open(c.player());
                sound(c, ModRegistry.S_LAST_HOUR_OPEN.get(), 4, 1);
            }
            if (t == LAST_HOUR_AT + 10) HeroServer.stopAbility(c.player(), d, false);
        }

        @Override public void end(Context c, int t) { if (c.data().act == ACT_TURN) c.data().act = 0; }
    };

    private MeridianAbilities() {}
}

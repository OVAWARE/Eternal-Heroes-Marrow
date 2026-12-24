package dev.ascendant.hero.crease;

import dev.ascendant.core.*;
import dev.ascendant.entity.*;
import dev.ascendant.net.Net;
import net.minecraft.sounds.SoundEvent;

public final class CreaseAbilities {
    /** How long he takes to line one up, at least. */
    public static final int AIM = 5;
    public static final int TESS_FULL = 34;
    public static final int LOOP_AT = 6, POCKET_AT = 6;
    public static final int WORLD_AT = 18;

    static void sound(Ability.Context c, SoundEvent s, float volume, float pitch) {
        c.level().playSound(null, c.player().blockPosition(), s, c.player().getSoundSource(), volume, pitch);
    }

    /** Hold to choose where it comes out, let go to open it. Again while it is open: shut it. */
    public static final Ability SHORTCUT = new Ability("wormhole", 130, 12) {
        @Override public Ability fuse(Ability other) { return other == FOLD ? TESSERACT : null; }
        @Override public int maxTicks() { return 100; }
        @Override public int minTicks() { return AIM; }
        @Override public boolean sustained() { return true; }
        @Override public int cooldownAfter(HeroData d, int t) { return d.variant == 1 ? 90 : cooldown(); }

        @Override
        public void start(Context c) {
            GateEntity open = GateEntity.of(c.player());
            c.data().variant = open != null ? 1 : 0;
            Net.anim(c.player(), "cr_draw");
            if (open != null) open.shut();
            else sound(c, ModRegistry.S_SHORTCUT_AIM.get(), 0.8f, 1);
        }

        @Override public void tick(Context c, int t) { if (c.data().variant == 1 && t >= 2) HeroServer.stopAbility(c.player(), c.data(), false); }

        @Override
        public void end(Context c, int t) {
            if (c.data().variant == 1) return;
            Net.anim(c.player(), "cr_open");
            Crease.gate(c.player());
        }
    };

    /** Hold to choose how far, let go: there and here are the same place for a moment, and whatever was in between is in between. */
    public static final Ability FOLD = new Ability("fold", 110, 18) {
        @Override public Ability fuse(Ability other) { return other == SHORTCUT ? TESSERACT : null; }
        @Override public int maxTicks() { return 100; }
        @Override public int minTicks() { return AIM; }
        @Override public boolean sustained() { return true; }
        @Override public void start(Context c) {
            Net.anim(c.player(), "cr_measure");
            sound(c, ModRegistry.S_SHORTCUT_AIM.get(), 0.8f, 0.8f);
        }

        @Override
        public void end(Context c, int t) {
            Net.anim(c.player(), "cr_fold");
            Crease.fold(c.player(), c.data());
        }
    };

    /** Both: one corner more than there is room for, and then not. */
    public static final Ability TESSERACT = new Ability("tesseract", 300, 38) {
        @Override public int maxTicks() { return TESS_FULL + 10; }
        @Override public boolean fusedFrom(Ability part) { return part == SHORTCUT || part == FOLD; }
        @Override public boolean roots() { return true; }
        @Override public boolean whileHolding() { return false; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "cr_tess");
            Crease.tesseract(c.player(), c.data());
        }
    };

    /** The bottom of a very short drop is the top of it. Again: it isn't any more. */
    public static final Ability LOOP = new Ability("loop", 150, 20) {
        @Override public int cooldownAfter(HeroData d, int t) { return d.variant == 1 ? 120 : 16; }

        @Override
        public void start(Context c) {
            LoopEntity open = LoopEntity.of(c.player());
            c.data().variant = open != null ? 1 : 0;
            if (open != null) {
                Net.anim(c.player(), "cr_shut");
                open.shut();
                return;
            }
            Net.anim(c.player(), "cr_loop");
            c.data().schedule(LOOP_AT, () -> Crease.loop(c.player(), c.data()));
        }
    };

    /** Everybody in front of him, folded up small. Again, or left click: thrown, and unfolded where they land. */
    public static final Ability POCKET = new Ability("pocket", 60, 14) {
        @Override public boolean isToggledOn(HeroData d) { return d.omega > 0; }
        @Override public int cooldownAfter(HeroData d, int t) { return d.variant == 1 ? 150 : 12; }

        @Override
        public void start(Context c) {
            c.data().variant = c.data().omega > 0 ? 1 : 0;
            if (c.data().omega > 0) {
                Crease.unpack(c.player());
                return;
            }
            Net.anim(c.player(), "cr_pocket");
            c.data().schedule(POCKET_AT, () -> Crease.pack(c.player(), c.data()));
        }
    };

    /** The horizon comes up on both sides and shuts overhead. */
    public static final Ability CLOSED_WORLD = new Ability("closed_world", 1400, 60) {
        @Override public int maxTicks() { return WORLD_AT + 26; }
        @Override public boolean roots() { return true; }
        @Override public boolean opensDomain() { return true; }
        @Override public boolean whileHolding() { return false; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "cr_world");
            sound(c, ModRegistry.S_ROUND_CAST.get(), 2, 1);
        }

        @Override public void tick(Context c, int t) { if (t == WORLD_AT && Domain.of(c.player()) == null) ClosedWorldEntity.open(c.player()); }
    };

    private CreaseAbilities() {}
}

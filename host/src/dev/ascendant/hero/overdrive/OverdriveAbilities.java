package dev.ascendant.hero.overdrive;

import dev.ascendant.core.*;
import dev.ascendant.entity.CycloneEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Overdrive: the faster he goes, the longer everyone else's second lasts. */
public final class OverdriveAbilities {
    public static final int ZERO_TICKS = 120, ZERO_WINDUP = 9, BLITZ_WINDUP = 4, BLITZ_STEP = 2;
    public static final double BOLT_RANGE = 56, BLITZ_REACH = 15;

    /** How much lightning one tick of holding is worth. Running is what really builds it. Shared with the client. */
    public static float gather(double speed) { return 0.006f + 0.016f * (float) Math.clamp(speed, 0, 2.6); }

    /** Lightning gathered by running, thrown by hand. */
    public static final Ability THROW = new Ability("lightning_throw", 50, 14) {
        @Override public Ability fuse(Ability other) { return other == PHASE ? CYCLONE : null; }
        @Override public int maxTicks() { return 200; }
        @Override public int minTicks() { return 6; }
        @Override public boolean sustained() { return true; }
        @Override public boolean clicks(boolean right) { return true; }

        @Override
        public void start(Context c) { c.data().charge = 0.18f; }

        @Override
        public void tick(Context c, int t) { c.data().charge = Math.min(1, c.data().charge + gather(c.data().motion.length())); }

        /** Left throws it straight. Right lets it jump from one body to the next. */
        @Override
        public void click(Context c, int t, boolean right) {
            c.data().variant = right ? 2 : 1;
            c.data().releaseQueued = true;
        }

        @Override
        public void end(Context c, int t) {
            Overdrive.bolt(c.player(), c.data(), c.data().charge, c.data().variant == 2);
            c.data().charge = 0;
        }
    };

    /** Vibrating so fast that walls and blows find nothing to touch. */
    public static final Ability PHASE = new Ability("phase", 60, 6) {
        @Override public Ability fuse(Ability other) { return other == THROW ? CYCLONE : null; }
        @Override public int maxTicks() { return 140; }
        @Override public int minTicks() { return 5; }
        @Override public boolean sustained() { return true; }
        @Override public float drain() { return 0.45f; }
        /** Letting go inside a wall waits for the other side. */
        @Override public boolean canRelease(HeroData data, int ticks) { return ticks >= minTicks() && !data.inWall; }
        @Override public boolean whileHolding() { return false; }

        @Override
        public void start(Context c) {
            c.data().safe = c.player().position();
            c.data().inWall = false;
        }
    };

    /** Both arms spinning until the air goes with them. */
    public static final Ability CYCLONE = new Ability("cyclone", 220, 26) {
        @Override public boolean fusedFrom(Ability part) { return part == THROW || part == PHASE; }
        @Override public int maxTicks() { return 130; }
        @Override public int minTicks() { return 14; }
        @Override public boolean sustained() { return true; }
        @Override public boolean whileHolding() { return false; }
        @Override public boolean clicks(boolean right) { return true; }

        @Override
        public void start(Context c) {
            ServerPlayer p = c.player();
            CycloneEntity e = new CycloneEntity(ModRegistry.CYCLONE.get(), c.level());
            e.setOwner(p);
            Vec3 flat = Vec3.directionFromRotation(0, p.getYRot());
            e.setPos(p.position().add(flat.scale(4)));
            c.level().addFreshEntity(e);
            c.data().summoned = e;
            c.data().reach = 6;
        }

        @Override
        public void tick(Context c, int t) {
            if (!(c.data().summoned instanceof CycloneEntity e)) return;
            boolean push = c.data().mouse[0], pull = c.data().mouse[1];
            if (push != pull) c.data().reach = Math.clamp(c.data().reach + (push ? 0.9 : -0.7), 4, 26);
            e.steer(c.player(), c.data().reach, push == pull ? 0 : push ? 1 : -1);
        }

        @Override
        public void end(Context c, int t) {
            if (c.data().summoned instanceof CycloneEntity e) e.burst();
        }
    };

    /** Between one tick of the clock and the next, everyone in reach gets hit. */
    public static final Ability BLITZ = new Ability("blitz", 160, 24) {
        @Override public int maxTicks() { return 40; }
        @Override public boolean roots() { return true; }
        @Override public boolean whileHolding() { return false; }
        @Override public int cooldownAfter(HeroData data, int ticks) { return data.blitz.isEmpty() ? 16 : cooldown(); }
        @Override public void start(Context c) { Overdrive.blitzStart(c.player(), c.data()); }

        @Override
        public void tick(Context c, int t) {
            if (Overdrive.blitzTick(c.player(), c.data(), t)) HeroServer.stopAbility(c.player(), c.data(), false);
        }
    };

    /** Takes someone along for the run: enemies by the collar, friends on his back. */
    public static final Ability SNATCH = new Ability("snatch", 12, 0) {
        @Override public boolean isToggledOn(HeroData data) { return data.held != null || data.seeking; }

        @Override
        public void start(Context c) {
            HeroData d = c.data();
            ServerPlayer p = c.player();
            if (Overdrive.rider(p) != null) Overdrive.putDown(p, false);
            else if (d.held != null) Grab.setDown(p, d);
            else if (d.seeking) d.seeking = false;
            else if (!Grab.attempt(p, d) && !Overdrive.carry(p)) {
                if (d.flight == FlightMode.RUN) d.seeking = true;
                else Grab.miss(p);
            }
        }
    };

    /** The second hand stops. He doesn't. */
    public static final Ability ZERO_SECOND = new Ability("zero_second", 1100, 60) {
        @Override public int maxTicks() { return 18; }
        @Override public boolean ready(HeroData data) { return data.stop == 0; }
        @Override public boolean roots() { return true; }

        @Override
        public void start(Context c) {
            c.level().playSound(null, c.player().blockPosition(), ModRegistry.S_ZERO_START.get(), c.player().getSoundSource(), 2f, 1);
        }

        @Override
        public void tick(Context c, int t) { if (t == ZERO_WINDUP) Overdrive.stopTime(c.player(), c.data()); }
    };

    private OverdriveAbilities() {}
}

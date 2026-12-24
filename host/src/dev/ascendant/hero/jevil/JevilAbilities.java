package dev.ascendant.hero.jevil;

import dev.ascendant.core.*;
import dev.ascendant.entity.*;
import dev.ascendant.hero.flowery.Flowery;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Jevil: he can do anything. */
public final class JevilAbilities {
    public static final int WORLD_OPEN = 34, SPIN = 22, FUSE = 8;
    /** Ticks between volleys, by suit. */
    private static final int[] EVERY = {9, 14, 8, 9};

    private static void sound(Ability.Context c, SoundEvent s, float volume, float pitch) {
        c.level().playSound(null, c.player().blockPosition(), s, c.player().getSoundSource(), volume, pitch);
    }

    private static LivingEntity target(Ability.Context c, double range) { return Flowery.target(c.player(), c.data(), range); }

    /** Out of the hand, and which way that is to whatever he is after. */
    private static Vec3 hand(ServerPlayer p) { return p.getEyePosition().add(p.getLookAngle().scale(0.9)).add(0, -0.25, 0); }
    private static Vec3 aim(Ability.Context c, Vec3 from, LivingEntity e) {
        if (e != null) return e.getBoundingBox().getCenter().subtract(from).normalize();
        return c.player().getLookAngle();
    }

    /** Cards, for as long as the key is down. */
    public static final Ability SUITS = new Ability("suits", 40, 6) {
        @Override public Ability fuse(Ability other) { return other == BOMB ? CAROUSEL : null; }
        @Override public int maxTicks() { return 110; }
        @Override public boolean sustained() { return true; }
        @Override public int minTicks() { return 6; }
        @Override public float drain() { return 0.30f; }
        @Override public boolean clicks(boolean right) { return true; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "jv_cards");
            c.data().ring = 0;
        }

        @Override
        public void tick(Context c, int t) {
            if (c.data().ring > 0) c.data().ring--;
            int suit = Jevil.suit(c.data());
            if (t < 4 || (t - 4) % EVERY[suit] != 0) return;
            ServerPlayer p = c.player();
            LivingEntity e = target(c, 30);
            Vec3 from = hand(p), dir = aim(c, from, e);
            switch (suit) {
                case SuitShot.SPADE -> { for (int i = -2; i <= 2; i++) SuitShot.straight(p, suit, from, dir.yRot(i * 0.13f).scale(0.95), 2.5f, 0); }
                case SuitShot.HEART -> SuitShot.square(p, from.add(dir.scale(0.6)), dir.scale(0.62), 4);
                case SuitShot.CLUB -> { for (int i = -1; i <= 1; i++) SuitShot.straight(p, suit, from, dir.yRot(i * 0.09f).scale(1.15), 3, 0); }
                default -> {
                    // From under their feet, or in a line along the floor if there is nobody to stand on it.
                    Vec3 at = e != null ? e.position() : p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(4 + (t / EVERY[suit]) % 5 * 2.2));
                    SuitShot.rise(p, ShadeEntity.floor(p, at, 1.5, 12), 5);
                }
            }
            sound(c, ModRegistry.S_SUIT_FIRE.get(), 0.8f, 0.9f + suit * 0.12f + p.getRandom().nextFloat() * 0.08f);
        }

        /** Left: ten of them round somebody, closing. Right: another suit. */
        @Override
        public void click(Context c, int t, boolean right) {
            HeroData d = c.data();
            if (right) {
                d.element = (Jevil.suit(d) + 1) % 4;
                d.dirty = true;
                sound(c, ModRegistry.S_JINGLE.get(), 0.6f, 0.9f + d.element * 0.15f);
                return;
            }
            LivingEntity e = target(c, 30);
            boolean free = AscendantConfig.FREE_CASTING.get() || c.player().isCreative();
            if (d.ring > 0 || !free && d.energy < 8) return;
            if (!free) d.energy -= 8;
            d.ring = 24;
            HitResult hit = Combat.clip(c.player(), c.player().getEyePosition(), c.player().getEyePosition().add(c.player().getLookAngle().scale(14)));
            SuitShot.gather(c.player(), e != null ? e.getBoundingBox().getCenter() : hit.getLocation().add(0, 0.8, 0), e, 10, 2.5f);
            Net.anim(c.player(), "jv_snap");
            sound(c, ModRegistry.S_SUIT_FIRE.get(), 1.1f, 0.7f);
        }
    };

    /** One, two, three in the air. What is in each of them is anybody's guess, though it does say on the side. */
    public static final Ability BOMB = new Ability("chaos_bomb", 90, 12) {
        @Override public Ability fuse(Ability other) { return other == SUITS ? CAROUSEL : null; }
        @Override public int maxTicks() { return 120; }
        @Override public int minTicks() { return 5; }
        @Override public boolean sustained() { return true; }
        @Override public boolean clicks(boolean right) { return !right; }

        @Override public void start(Context c) { Net.anim(c.player(), "jv_juggle"); }

        @Override
        public void tick(Context c, int t) {
            if (t != 2 && t != 13 && t != 24) return;
            ChaosBomb.juggle(c.player(), t / 11);
            sound(c, ModRegistry.S_BOMB_TOSS.get(), 0.7f, 1 + t * 0.012f);
        }

        private void toss(Context c, ChaosBomb b, float spread) {
            Vec3 from = c.player().getEyePosition();
            LivingEntity e = target(c, 26);
            Vec3 dir = c.player().getLookAngle();
            double speed = 1.05;
            if (e != null) {
                // Enough of a lob to come down on them.
                Vec3 to = e.getBoundingBox().getCenter().subtract(from);
                double ticks = to.length() / speed;
                dir = to.add(0, 0.5 * 0.055 * ticks * ticks, 0).normalize();
            } else dir = dir.add(0, 0.14, 0).normalize();
            b.toss(dir.yRot(spread).scale(speed));
            sound(c, ModRegistry.S_BOMB_TOSS.get(), 1, 0.85f);
        }

        /** Just the one. */
        @Override
        public void click(Context c, int t, boolean right) {
            List<ChaosBomb> l = ChaosBomb.held(c.player());
            if (l.isEmpty()) return;
            Net.anim(c.player(), "jv_lob");
            toss(c, l.get(0), 0);
            if (l.size() == 1 && t > 24) HeroServer.stopAbility(c.player(), c.data(), true);
        }

        @Override
        public void end(Context c, int t) {
            List<ChaosBomb> l = ChaosBomb.held(c.player());
            Net.anim(c.player(), l.isEmpty() ? "jv_snap" : "jv_lob");
            for (int i = 0; i < l.size(); i++) toss(c, l.get(i), (i - (l.size() - 1) / 2f) * 0.16f);
        }
    };

    public static final Ability CAROUSEL = new Ability("carousel", 300, 30) {
        @Override public int maxTicks() { return FUSE + 10; }
        @Override public boolean fusedFrom(Ability part) { return part == SUITS || part == BOMB; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "jv_carousel");
            sound(c, ModRegistry.S_CAROUSEL.get(), 1.4f, 1);
            if (c.player().getRandom().nextBoolean()) Net.voice(c.player(), Voice.CHAOS_CHAOS);
        }

        @Override public void tick(Context c, int t) { if (t == FUSE - 4) CarouselEntity.open(c.player()); }
    };

    /** Four of them, going round. */
    public static final Ability DEVILSKNIFE = new Ability("devilsknife", 150, 16) {
        @Override public int maxTicks() { return 110; }
        @Override public int minTicks() { return 8; }
        @Override public boolean sustained() { return true; }
        @Override public float drain() { return 0.35f; }
        @Override public boolean clicks(boolean right) { return !right; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "jv_knives");
            ScytheEntity.ring(c.player());
            sound(c, ModRegistry.S_SCYTHE_THROW.get(), 1.2f, 0.7f);
        }

        private void hurl(Context c, ScytheEntity s, float spread) {
            LivingEntity e = target(c, 32);
            Vec3 to = e != null ? e.getBoundingBox().getCenter() : c.player().getEyePosition().add(c.player().getLookAngle().scale(18));
            s.hurl(e, to.subtract(s.position()).normalize().yRot(spread));
        }

        @Override
        public void click(Context c, int t, boolean right) {
            List<ScytheEntity> l = ScytheEntity.held(c.player());
            if (l.isEmpty()) return;
            Net.anim(c.player(), "jv_snap");
            hurl(c, l.get(0), 0);
            if (l.size() == 1) HeroServer.stopAbility(c.player(), c.data(), true);
        }

        @Override
        public void end(Context c, int t) {
            List<ScytheEntity> l = ScytheEntity.held(c.player());
            if (l.isEmpty()) return;
            Net.anim(c.player(), "jv_hurl");
            for (int i = 0; i < l.size(); i++) hurl(c, l.get(i), (i - (l.size() - 1) / 2f) * 0.45f);
        }
    };

    /** It has to do something. */
    public static final Ability PIROUETTE = new Ability("pirouette", 200, 10) {
        @Override public int maxTicks() { return SPIN; }
        @Override public boolean whileHolding() { return false; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "jv_pirouette");
            sound(c, ModRegistry.S_PIROUETTE.get(), 1.2f, 1);
        }

        @Override public void tick(Context c, int t) { if (t == SPIN - 6) Jevil.spin(c.player(), c.data(), Jevil.next(c.player(), c.data())); }
    };

    public static final Ability WORLD_REVOLVING = new Ability("world_revolving", 1000, 60) {
        @Override public int maxTicks() { return 46; }
        @Override public boolean roots() { return true; }
        @Override public boolean opensDomain() { return true; }
        @Override public boolean whileHolding() { return false; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "world_revolving");
            sound(c, ModRegistry.S_REVOLVE_CAST.get(), 2, 1);
            c.data().schedule(8, () -> Net.voice(c.player(), Voice.I_CAN_DO_ANYTHING));
        }

        @Override
        public void tick(Context c, int t) {
            if (t != WORLD_OPEN) return;
            RevolvingEntity r = new RevolvingEntity(ModRegistry.REVOLVING.get(), c.level());
            r.setOwner(c.player());
            r.setPos(ShadeEntity.floor(c.player(), c.player().position(), 0.5, 24));
            r.setYRot(c.player().getYRot());
            c.level().addFreshEntity(r);
            sound(c, ModRegistry.S_REVOLVE_OPEN.get(), 4, 1);
        }
    };

    public static final List<Ability> ALL = List.of(SUITS, BOMB, CAROUSEL, DEVILSKNIFE, PIROUETTE, WORLD_REVOLVING);

    private JevilAbilities() {}
}

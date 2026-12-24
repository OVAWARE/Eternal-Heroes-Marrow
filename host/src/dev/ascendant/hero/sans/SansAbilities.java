package dev.ascendant.hero.sans;

import dev.ascendant.core.*;
import dev.ascendant.entity.BlasterEntity;
import dev.ascendant.entity.BoneEntity;
import dev.ascendant.entity.JudgementEntity;
import dev.ascendant.entity.ShadeEntity;
import dev.ascendant.entity.SoulEntity;
import dev.ascendant.hero.flowery.Flowery;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Sans: the easiest one to beat, by his own account. Nothing he does hits hard, and nothing he does only hits once. */
public final class SansAbilities {
    public static final int WAIT = 13, HALL_OPEN = 30, RING = 8, MOST_BLASTERS = 4;

    private static void sound(Ability.Context c, SoundEvent s, float volume, float pitch) {
        c.level().playSound(null, c.player().blockPosition(), s, c.player().getSoundSource(), volume, pitch);
    }

    private static LivingEntity target(Ability.Context c, double range) { return Flowery.target(c.player(), c.data(), range); }
    private static boolean free(ServerPlayer p) { return AscendantConfig.FREE_CASTING.get() || p.isCreative(); }

    /** Out of the air on either side of him, for as long as the key is down. They don't stop at the first person they go through. */
    public static final Ability BONES = new Ability("bones", 24, 5) {
        @Override public Ability fuse(Ability other) { return other == BLASTER ? CROSSFIRE : null; }
        @Override public int maxTicks() { return 120; }
        @Override public int minTicks() { return 7; }
        @Override public boolean sustained() { return true; }
        @Override public float drain() { return 0.32f; }
        @Override public boolean clicks(boolean right) { return true; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "sa_bones");
            c.data().ring = 0;
        }

        @Override
        public void tick(Context c, int t) {
            if (c.data().ring > 0) c.data().ring--;
            if (t < 2 || t % 3 != 2) return;
            ServerPlayer p = c.player();
            LivingEntity e = target(c, 34);
            Vec3 look = p.getLookAngle(), side = Vec3.directionFromRotation(0, p.getYRot() + 90);
            // Left, right, left, each from its own height.
            int n = t / 3, s = n % 2 == 0 ? 1 : -1;
            Vec3 from = p.getEyePosition().add(side.scale(s * (0.9 + 0.35 * (n * 5 % 4)))).add(0, 0.1 + 0.32 * (n * 3 % 4), 0).add(look.scale(0.3));
            Vec3 at = e != null ? e.getBoundingBox().getCenter().add(e.getDeltaMovement().multiply(4, 0, 4)) : Combat.ray(p, p.getEyePosition(), look, 34, 0.3, x -> x instanceof LivingEntity && Combat.canHarm(p, x)).getLocation();
            BoneEntity.shoot(p, from, at.subtract(from).normalize().scale(1.25), 1.5f);
            sound(c, ModRegistry.S_BONE_THROW.get(), 0.6f, 0.9f + p.getRandom().nextFloat() * 0.25f);
        }

        /** Left: a wall of them along the floor. Right: up from under somebody. */
        @Override
        public void click(Context c, int t, boolean right) {
            HeroData d = c.data();
            ServerPlayer p = c.player();
            if (d.ring > 0 || !free(p) && d.energy < 9) return;
            if (!free(p)) d.energy -= 9;
            d.ring = 16;
            Net.anim(p, "sa_flick");
            if (right) {
                LivingEntity e = target(c, 30);
                HitResult hit = Combat.clip(p, p.getEyePosition(), p.getEyePosition().add(p.getLookAngle().scale(24)));
                BoneEntity.grid(p, ShadeEntity.floor(p, e != null ? e.position() : hit.getLocation(), 1.5, 14), 2, 8, 2.6f);
            } else {
                Vec3 f = Vec3.directionFromRotation(0, p.getYRot()), s = new Vec3(-f.z, 0, f.x);
                Vec3 feet = ShadeEntity.floor(p, p.position().add(f.scale(1.6)), 1.5, 10);
                // A gap to get through, for anyone quick enough.
                int gap = p.getRandom().nextInt(5) - 2;
                for (int i = -4; i <= 4; i++) BoneEntity.slide(p, feet.add(s.scale(i * 0.62)), f.scale(0.78), i == gap ? 0.9f : 2.5f + 0.25f * ((i * i) % 3));
            }
            sound(c, ModRegistry.S_BONE_RISE.get(), 1, 1);
        }
    };

    /** One for each moment the key is held. All of them look where he does until he lets go. */
    public static final Ability BLASTER = new Ability("gaster_blaster", 60, 10) {
        @Override public Ability fuse(Ability other) { return other == BONES ? CROSSFIRE : null; }
        @Override public int maxTicks() { return 130; }
        @Override public int minTicks() { return 4; }
        @Override public boolean sustained() { return true; }
        @Override public boolean clicks(boolean right) { return !right; }

        @Override public void start(Context c) { Net.anim(c.player(), "sa_summon"); }

        @Override
        public void tick(Context c, int t) {
            if (t < 2 || (t - 2) % 9 != 0) return;
            int n = (t - 2) / 9;
            ServerPlayer p = c.player();
            if (n >= MOST_BLASTERS || n > 0 && !free(p) && c.data().energy < 8) return;
            if (n > 0 && !free(p)) c.data().energy -= 8;
            BlasterEntity.hold(p, n);
            sound(c, ModRegistry.S_BLASTER_CALL.get(), 0.9f, 1 + n * 0.06f);
        }

        /** Only the oldest. */
        @Override
        public void click(Context c, int t, boolean right) {
            List<BlasterEntity> l = BlasterEntity.held(c.player());
            if (l.isEmpty()) return;
            Net.anim(c.player(), "sa_flick");
            l.get(0).release(0);
        }

        @Override
        public void end(Context c, int t) {
            List<BlasterEntity> l = BlasterEntity.held(c.player());
            if (l.isEmpty()) return;
            Net.anim(c.player(), "sa_flick");
            for (int i = 0; i < l.size(); i++) l.get(i).release(i * 3);
        }
    };

    /** Bones on every side so that they stay put, and then every blaster in the circle, one after another. */
    public static final Ability CROSSFIRE = new Ability("crossfire", 260, 28) {
        @Override public int maxTicks() { return 16; }
        @Override public boolean fusedFrom(Ability part) { return part == BONES || part == BLASTER; }

        @Override
        public void start(Context c) {
            ServerPlayer p = c.player();
            Net.anim(p, "sa_crossfire");
            LivingEntity e = target(c, 34);
            HitResult hit = Combat.clip(p, p.getEyePosition(), p.getEyePosition().add(p.getLookAngle().scale(20)));
            Vec3 floor = ShadeEntity.floor(p, e != null ? e.position() : hit.getLocation(), 1.5, 14);
            boolean high = e != null && e.getY() - floor.y > 2.5;
            Vec3 mid = high ? e.getBoundingBox().getCenter() : floor.add(0, 0.9, 0);
            if (!high) BoneEntity.cage(p, floor, 2.6, 14, 46);
            else SoulEntity.slam(p, e, new Vec3(0, -1, 0), null);
            for (int i = 0; i < RING; i++) {
                Vec3 out = new Vec3(6.5, 0, 0).yRot((float) (-Math.PI * 2 * i / RING));
                BlasterEntity.place(p, mid.add(out).add(0, 0.7, 0), high ? floor.add(0, 0.9, 0) : mid, 0.9f, WAIT + i * 4, 10, 1.1f);
            }
            sound(c, ModRegistry.S_BLASTER_CALL.get(), 1.4f, 0.8f);
        }
    };

    public static final Ability SHORTCUT = new Ability("shortcut", 34, 10) {
        @Override
        public void start(Context c) {
            Vec3 at = Sans.shortcut(c.player(), c.data());
            if (at == null) return;
            Net.anim(c.player(), "sa_arrive");
            if (c.player().getRandom().nextInt(6) == 0) Net.voice(c.player(), Voice.SHORTCUT);
        }
    };

    /** Somebody else's gravity, in his left hand. */
    public static final Ability BLUE_SOUL = new Ability("blue_soul", 110, 14) {
        @Override public int maxTicks() { return 150; }
        @Override public int minTicks() { return 4; }
        @Override public boolean sustained() { return true; }
        @Override public float drain() { return 0.12f; }
        @Override public boolean clicks(boolean right) { return true; }
        @Override public boolean whileHolding() { return false; }
        /** There was nobody there. */
        @Override public int cooldownAfter(HeroData d, int ticks) { return d.variant == 1 ? cooldown() : 12; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "sa_soul");
            seize(c);
        }

        private void seize(Context c) {
            LivingEntity e = target(c, 32);
            if (e == null) return;
            c.data().variant = 1;
            SoulEntity.seize(c.player(), e);
            sound(c, ModRegistry.S_SOUL_SEIZE.get(), 1.3f, 1);
            if (c.player().getRandom().nextInt(7) == 0) Net.voice(c.player(), Voice.GRAVITY);
        }

        @Override
        public void tick(Context c, int t) {
            // Still looking for somebody.
            if (c.data().variant == 0 && t % 2 == 0) seize(c);
            else if (c.data().variant == 1 && t > 3 && SoulEntity.of(c.player()) == null) HeroServer.stopAbility(c.player(), c.data(), true);
        }

        /** Left: at whatever he is looking at. Right: the floor, or the ceiling if that is where they already are. */
        @Override
        public void click(Context c, int t, boolean right) {
            SoulEntity s = SoulEntity.of(c.player());
            if (s == null) return;
            if (right) s.plunge();
            else s.throwAt(c.player().getLookAngle());
        }

        @Override
        public void end(Context c, int t) {
            SoulEntity s = SoulEntity.of(c.player());
            if (s != null) s.drop();
        }
    };

    public static final Ability BAD_TIME = new Ability("bad_time", 1000, 60) {
        @Override public int maxTicks() { return 44; }
        @Override public boolean roots() { return true; }
        @Override public boolean opensDomain() { return true; }
        @Override public boolean whileHolding() { return false; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "bad_time");
            sound(c, ModRegistry.S_HALL_CAST.get(), 2, 1);
            c.data().schedule(9, () -> Net.voice(c.player(), Voice.BAD_TIME));
        }

        @Override
        public void tick(Context c, int t) {
            if (t != HALL_OPEN) return;
            JudgementEntity j = new JudgementEntity(ModRegistry.JUDGEMENT.get(), c.level());
            j.setOwner(c.player());
            j.setPos(ShadeEntity.floor(c.player(), c.player().position(), 0.5, 24));
            j.setYRot(c.player().getYRot());
            c.level().addFreshEntity(j);
            sound(c, ModRegistry.S_HALL_OPEN.get(), 4, 1);
        }
    };

    public static final List<Ability> ALL = List.of(BONES, BLASTER, CROSSFIRE, SHORTCUT, BLUE_SOUL, BAD_TIME);

    private SansAbilities() {}
}

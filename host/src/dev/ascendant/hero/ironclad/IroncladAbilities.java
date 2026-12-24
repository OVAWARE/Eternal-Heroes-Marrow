package dev.ascendant.hero.ironclad;

import dev.ascendant.core.*;
import dev.ascendant.entity.*;
import dev.ascendant.hero.flowery.Flowery;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Ironclad: everything is a weapon if it is bolted on properly. */
public final class IroncladAbilities {
    public static final int EVERY = 5, WINDUP = 12, MAX_LOCKS = 8, CALL = 18;
    public static final double BEAM_RANGE = 48, BEAM_WIDTH = 0.8;
    /** Ticks into the ability at which each cut lands. */
    public static final int[] CUTS = {5, 13, 22};

    private static LivingEntity target(Ability.Context c, double range) { return Flowery.target(c.player(), c.data(), range); }

    private static Vec3 aim(Ability.Context c, Vec3 from, double range) {
        LivingEntity e = target(c, range);
        if (e != null) return e.getBoundingBox().getCenter().subtract(from).normalize();
        ServerPlayer p = c.player();
        return Combat.clip(p, p.getEyePosition(), p.getEyePosition().add(p.getLookAngle().scale(range))).getLocation().subtract(from).normalize();
    }

    /** One palm, then the other. */
    public static final Ability REPULSOR = new Ability("repulsor", 30, 4) {
        @Override public Ability fuse(Ability other) { return other == MISSILES ? UNIBEAM : null; }
        @Override public int maxTicks() { return 140; }
        @Override public int minTicks() { return 6; }
        @Override public boolean sustained() { return true; }
        @Override public float drain() { return 0.28f; }
        @Override public boolean clicks(boolean right) { return !right; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "ic_repulse");
            c.data().ring = 0;
        }

        @Override
        public void tick(Context c, int t) {
            if (c.data().ring > 0) {
                c.data().ring--;
                return;
            }
            if (t < 3 || (t - 3) % EVERY != 0) return;
            int hand = (t - 3) / EVERY % 2;
            Vec3 from = Ironclad.palm(c.player(), hand);
            IronShot.bolt(c.player(), from, aim(c, from, 40).scale(2.4), 3.5f);
            Ironclad.sound(c.player(), ModRegistry.S_REPULSOR.get(), 0.7f, 0.95f + hand * 0.08f + c.player().getRandom().nextFloat() * 0.05f);
        }

        /** Both at once. */
        @Override
        public void click(Context c, int t, boolean right) {
            boolean free = AscendantConfig.FREE_CASTING.get() || c.player().isCreative();
            if (c.data().ring > 0 || !free && c.data().energy < 10) return;
            if (!free) c.data().energy -= 10;
            c.data().ring = 16;
            ServerPlayer p = c.player();
            Net.anim(p, "ic_blast");
            Vec3 from = p.getEyePosition().add(p.getLookAngle().scale(0.9)).add(0, -0.2, 0), dir = aim(c, from, 40);
            c.data().schedule(3, () -> {
                IronShot.blast(p, from, dir.scale(1.7), 11);
                Ironclad.sound(p, ModRegistry.S_REPULSOR_BLAST.get(), 1.3f, 1);
                if (HeroData.get(p).flight.airborne() || !p.onGround()) Combat.shove(p, dir.scale(-0.35));
            });
        }
    };

    /** Look at them while it is held, and let go. */
    public static final Ability MISSILES = new Ability("micro_missiles", 130, 14) {
        @Override public Ability fuse(Ability other) { return other == REPULSOR ? UNIBEAM : null; }
        @Override public int maxTicks() { return 90; }
        @Override public int minTicks() { return 5; }
        @Override public boolean sustained() { return true; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "ic_paint");
            c.data().locks.clear();
        }

        @Override
        public void tick(Context c, int t) {
            List<Integer> locks = c.data().locks;
            if (t < 3 || t % 3 != 0 || locks.size() >= MAX_LOCKS) return;
            ServerPlayer p = c.player();
            Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
            LivingEntity best = null;
            double score = 0;
            for (LivingEntity e : c.level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, eye.add(look.scale(48))).inflate(12), e -> Combat.canHarm(p, e))) {
                Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
                double dot = to.normalize().dot(look), len = to.length();
                if (len > 48 || dot < 0.93 || !p.hasLineOfSight(e)) continue;
                // New ones first; after that, whoever is nearest the middle again.
                double s = dot - java.util.Collections.frequency(locks, e.getId()) * 0.2 + 1;
                if (s > score) {
                    score = s;
                    best = e;
                }
            }
            if (best == null) return;
            locks.add(best.getId());
            Net.fx(c.level(), Fx.IRON_LOCK, best.getBoundingBox().getCenter(), Vec3.ZERO, 1, best, p.getId());
            Ironclad.sound(p, ModRegistry.S_MISSILE_LOCK.get(), 0.7f, 0.9f + locks.size() * 0.07f);
        }

        @Override
        public void end(Context c, int t) {
            ServerPlayer p = c.player();
            if (!p.isAlive()) return;
            Net.anim(p, "ic_salvo");
            List<Integer> locks = List.copyOf(c.data().locks);
            c.data().locks.clear();
            for (int i = 0; i < MAX_LOCKS; i++) {
                int k = i;
                c.data().schedule(1 + i, () -> {
                    LivingEntity e = !locks.isEmpty() && c.level().getEntity(locks.get(k % locks.size())) instanceof LivingEntity l && l.isAlive() ? l : null;
                    Vec3 side = Vec3.directionFromRotation(0, p.getYRot() + (k % 2 == 0 ? 90 : -90));
                    Vec3 from = p.position().add(0, 1.62, 0).add(side.scale(0.55)).subtract(p.getLookAngle().multiply(1, 0, 1).scale(0.2));
                    IronShot.missile(p, from, side.scale(0.35 + 0.08 * (k / 2)).add(0, 0.55, 0).add(p.getLookAngle().scale(0.3)), e, 6);
                    if (k % 2 == 0) Ironclad.sound(p, ModRegistry.S_MISSILE_FIRE.get(), 0.9f, 0.9f + k * 0.03f);
                });
            }
        }
    };

    public static final Ability UNIBEAM = new Ability("unibeam", 280, 26) {
        @Override public int maxTicks() { return WINDUP + 58; }
        @Override public int minTicks() { return WINDUP + 6; }
        @Override public boolean sustained() { return true; }
        @Override public float drain() { return 0.55f; }
        @Override public boolean fusedFrom(Ability part) { return part == REPULSOR || part == MISSILES; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "ic_unibeam");
            Ironclad.sound(c.player(), ModRegistry.S_UNIBEAM_START.get(), 1.4f, 1);
        }

        @Override
        public void tick(Context c, int t) {
            if (t < WINDUP) return;
            ServerPlayer p = c.player();
            Vec3 from = p.position().add(0, 1.25, 0), look = p.getLookAngle();
            HitResult wall = Combat.clip(p, p.getEyePosition(), p.getEyePosition().add(look.scale(BEAM_RANGE)));
            Vec3 end = wall.getLocation(), dir = end.subtract(from).normalize();
            if (HeroData.get(p).flight.airborne()) Combat.shove(p, dir.scale(-0.05));
            if (t % 2 != 0) return;
            for (LivingEntity e : c.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(BEAM_WIDTH + 1), e -> Combat.canHarm(p, e))) {
                if (e.getBoundingBox().inflate(BEAM_WIDTH).clip(from, end).isEmpty() && !e.getBoundingBox().inflate(BEAM_WIDTH).contains(from)) continue;
                if (Ironclad.hurt(p, null, e, 3)) Combat.shove(e, dir.scale(0.5).add(0, 0.06, 0));
            }
            if (wall.getType() != HitResult.Type.MISS && t % 4 == 0) Destruction.sphere(c.level(), p, end.add(look.scale(0.4)), 1.7, 12, 0.02f);
        }
    };

    /** Whatever it stops goes back out when it comes down. */
    public static final Ability AEGIS = new Ability("aegis", 110, 6) {
        @Override public int maxTicks() { return 160; }
        @Override public int minTicks() { return 6; }
        @Override public boolean sustained() { return true; }
        @Override public float drain() { return 0.20f; }
        @Override public boolean clicks(boolean right) { return !right; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "ic_aegis");
            c.data().stored = 0;
            c.data().ring = 0;
            Ironclad.sound(c.player(), ModRegistry.S_AEGIS_UP.get(), 1, 1);
        }

        @Override public void tick(Context c, int t) { if (c.data().ring > 0) c.data().ring--; }

        /** Behind it, and forwards. */
        @Override
        public void click(Context c, int t, boolean right) {
            if (c.data().ring > 0) return;
            c.data().ring = 18;
            ServerPlayer p = c.player();
            Vec3 dir = p.getLookAngle();
            Net.anim(p, "ic_bash");
            Combat.shove(p, dir.scale(1.25).add(0, 0.08, 0));
            Set<Integer> met = new HashSet<>();
            for (int i = 1; i <= 6; i++) c.data().schedule(i, () -> {
                for (LivingEntity e : c.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(1.4).move(dir), e -> Combat.canHarm(p, e))) {
                    if (!met.add(e.getId())) continue;
                    if (Ironclad.hurt(p, null, e, 7)) Combat.launch(p, e, dir.multiply(1, 0.3, 1).scale(1.1).add(0, 0.35, 0));
                    Net.fx(c.level(), Fx.AEGIS_HIT, e.getBoundingBox().getCenter(), dir, 1.3f, p, 1);
                    Ironclad.sound(p, ModRegistry.S_AEGIS_HIT.get(), 1.2f, 0.7f);
                }
            });
        }

        @Override
        public void end(Context c, int t) {
            ServerPlayer p = c.player();
            float k = c.data().stored / Ironclad.STORE;
            c.data().stored = 0;
            if (!p.isAlive() || k < 0.05f) return;
            Net.anim(p, "ic_release");
            double r = 5 + 6 * k;
            for (LivingEntity e : c.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r), e -> Combat.canHarm(p, e) && e.distanceTo(p) < r))
                if (Ironclad.hurt(p, null, e, 5 + 19 * k)) Combat.launch(p, e, e.position().subtract(p.position()).normalize().scale(0.6 + k).add(0, 0.4, 0));
            Net.fx(c.level(), Fx.AEGIS_BURST, p.position().add(0, 1, 0), p.getLookAngle(), (float) r, p);
            Ironclad.sound(p, ModRegistry.S_REPULSOR_BLAST.get(), 1 + k, 0.75f);
        }
    };

    /** Three cuts, a lunge behind each. */
    public static final Ability ARC_BLADE = new Ability("arc_blade", 130, 14) {
        @Override public int maxTicks() { return 30; }
        @Override public boolean whileHolding() { return false; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "ic_blade");
            Ironclad.sound(c.player(), ModRegistry.S_ARC_BLADE.get(), 1, 0.8f);
        }

        @Override
        public void tick(Context c, int t) {
            ServerPlayer p = c.player();
            ServerLevel level = c.level();
            for (int i = 0; i < 3; i++) {
                LivingEntity e = target(c, 14);
                Vec3 dir = e != null ? e.getBoundingBox().getCenter().subtract(p.getEyePosition()).normalize() : p.getLookAngle();
                if (t == CUTS[i] - 3) {
                    double gap = e == null ? 3 : Math.max(0, e.distanceTo(p) - 1.6);
                    Combat.shove(p, dir.multiply(1, HeroData.get(p).flight.airborne() ? 1 : 0.3, 1).scale(Math.min(1.5, 0.30 + gap * 0.24)));
                }
                if (t != CUTS[i]) continue;
                Vec3 mid = p.getEyePosition().add(dir.scale(2.2));
                float reach = i == 2 ? 3.8f : 3f;
                for (LivingEntity hit : level.getEntitiesOfClass(LivingEntity.class, new AABB(mid, mid).inflate(reach), o -> Combat.canHarm(p, o))) {
                    if (hit.getBoundingBox().getCenter().subtract(p.getEyePosition()).normalize().dot(dir) < 0.2 && hit.distanceTo(p) > 1.5) continue;
                    if (!Ironclad.hurt(p, null, hit, i == 2 ? 12 : 7)) continue;
                    if (i == 2) Combat.launch(p, hit, dir.multiply(1, 0.2, 1).scale(1.2).add(0, 0.45, 0));
                    else Combat.shove(hit, dir.scale(0.15).add(0, 0.12, 0));
                }
                // Arrows as well.
                for (Projectile shot : level.getEntitiesOfClass(Projectile.class, new AABB(mid, mid).inflate(reach), o -> o.getOwner() != p)) shot.discard();
                Net.fx(level, Fx.ARC_CUT, p.getEyePosition().add(dir.scale(1.7)).add(0, -0.25, 0), dir, i == 2 ? 1.4f : 1, p, i);
                Ironclad.sound(p, ModRegistry.S_ARC_BLADE.get(), 1.1f, 1.05f + i * 0.1f);
            }
        }
    };

    /** The rest of the wardrobe. */
    public static final Ability LEGION = new Ability("legion", 1100, 60) {
        @Override public int maxTicks() { return CALL + 14; }
        @Override public boolean whileHolding() { return false; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "ic_legion");
            Ironclad.sound(c.player(), ModRegistry.S_LEGION_CALL.get(), 2, 1);
        }

        @Override
        public void tick(Context c, int t) {
            if (t != CALL) return;
            ServerPlayer p = c.player();
            LivingEntity e = target(c, 40);
            Vec3 at = e != null ? e.position() : Combat.clip(p, p.getEyePosition(), p.getEyePosition().add(p.getLookAngle().scale(26))).getLocation();
            LegionEntity.call(p, ShadeEntity.floor(p, at, 1.5, 40));
        }
    };

    public static final List<Ability> ALL = List.of(REPULSOR, MISSILES, UNIBEAM, AEGIS, ARC_BLADE, LEGION);

    private IroncladAbilities() {}
}

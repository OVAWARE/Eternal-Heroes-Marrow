package dev.ascendant.hero.caldera;

import dev.ascendant.core.*;
import dev.ascendant.entity.*;
import dev.ascendant.hero.flowery.Flowery;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Caldera: a mountain with a grudge. */
public final class CalderaAbilities {
    public static final int CALL = 16, ERUPT = 8, MOUNTAIN_OPEN = 34, BUGS = 12;
    public static final double JET = 12;

    private static LivingEntity target(Ability.Context c, double range) { return Flowery.target(c.player(), c.data(), range); }

    /** They hatch for as long as it is held, and leave when it isn't. */
    public static final Ability EMBERS = new Ability("ember_swarm", 90, 8) {
        @Override public Ability fuse(Ability other) { return other == VENT ? METEOR : null; }
        @Override public int maxTicks() { return 100; }
        @Override public int minTicks() { return 6; }
        @Override public boolean sustained() { return true; }
        @Override public float drain() { return 0.18f; }
        @Override public boolean clicks(boolean right) { return !right; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "cd_hatch");
            Caldera.sound(c.player(), ModRegistry.S_EMBER_HATCH.get(), 1, 1);
        }

        @Override
        public void tick(Context c, int t) {
            if (t % 4 == 2 && t / 4 < BUGS) EmberBug.hatch(c.player(), t / 4);
        }

        /** Three of them. */
        @Override
        public void click(Context c, int t, boolean right) {
            List<EmberBug> l = EmberBug.waiting(c.player());
            if (l.isEmpty()) return;
            Net.anim(c.player(), "cd_flick");
            for (int i = 0; i < Math.min(3, l.size()); i++) l.get(i).go(target(c, 36), i);
            Caldera.sound(c.player(), ModRegistry.S_EMBER_HATCH.get(), 0.8f, 1.4f);
        }

        @Override
        public void end(Context c, int t) {
            List<EmberBug> l = EmberBug.waiting(c.player());
            if (l.isEmpty()) return;
            Net.anim(c.player(), "cd_send");
            for (int i = 0; i < l.size(); i++) l.get(i).go(target(c, 36), i);
            Caldera.sound(c.player(), ModRegistry.S_EMBER_HATCH.get(), 1.2f, 1.25f);
        }
    };

    /** On the ground, on a wall, on the ceiling. */
    public static final Ability VENT = new Ability("vent", 60, 14) {
        @Override public Ability fuse(Ability other) { return other == EMBERS ? METEOR : null; }
        @Override public int maxTicks() { return 12; }

        @Override public void start(Context c) { Net.anim(c.player(), "cd_vent"); }

        @Override
        public void tick(Context c, int t) {
            if (t != 4) return;
            ServerPlayer p = c.player();
            LivingEntity e = target(c, 28);
            Vec3 eye = p.getEyePosition();
            BlockHitResult hit = Combat.clip(p, eye, eye.add(p.getLookAngle().scale(26)));
            // Beside whoever it is for, if there is somebody.
            if (e != null) {
                Vec3 beside = e.position().add(p.position().subtract(e.position()).multiply(1, 0, 1).normalize().yRot(0.9f).scale(2.4));
                hit = Combat.clip(p, beside.add(0, 1.5, 0), beside.add(0, -8, 0));
            } else if (hit.getType() == HitResult.Type.MISS) hit = Combat.clip(p, hit.getLocation(), hit.getLocation().add(0, -30, 0));
            if (hit.getType() == HitResult.Type.MISS) return;
            VentEntity.open(p, hit.getLocation(), hit.getDirection());
        }
    };

    public static final Ability METEOR = new Ability("meteor", 420, 36) {
        @Override public int maxTicks() { return CALL + 16; }
        @Override public boolean fusedFrom(Ability part) { return part == EMBERS || part == VENT; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "cd_meteor");
            Caldera.sound(c.player(), ModRegistry.S_METEOR_CALL.get(), 2, 1);
        }

        @Override
        public void tick(Context c, int t) {
            if (t != CALL) return;
            ServerPlayer p = c.player();
            LivingEntity e = target(c, 48);
            Vec3 at = e != null ? e.position() : Combat.clip(p, p.getEyePosition(), p.getEyePosition().add(p.getLookAngle().scale(36))).getLocation();
            MeteorEntity.call(p, ShadeEntity.floor(p, at, 1.5, 48));
        }
    };

    /** Both hands open. Left click puts one of them on somebody. */
    public static final Ability INFERNO = new Ability("inferno", 70, 6) {
        @Override public int maxTicks() { return 100; }
        @Override public int minTicks() { return 6; }
        @Override public boolean sustained() { return true; }
        @Override public float drain() { return 0.42f; }
        @Override public boolean clicks(boolean right) { return !right; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "cd_inferno");
            c.data().ring = 0;
        }

        @Override
        public void tick(Context c, int t) {
            if (c.data().ring > 0) {
                c.data().ring--;
                return;
            }
            if (t < 4 || t % 3 != 0) return;
            ServerPlayer p = c.player();
            Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), end = Combat.clip(p, eye, eye.add(look.scale(JET))).getLocation();
            double len = end.distanceTo(eye);
            for (LivingEntity e : c.level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(2.5), e -> Combat.canHarm(p, e))) {
                Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
                double along = to.dot(look), off = to.subtract(look.scale(along)).length();
                if (along < 0 || along > len + 1 || off > 0.7 + along * 0.16 + e.getBbWidth() * 0.5 || !p.hasLineOfSight(e)) continue;
                if (Caldera.hurt(p, null, e, 2.5f, 80)) Combat.shove(e, look.scale(0.12).add(0, 0.02, 0));
            }
            if (t % 9 == 0) Destruction.kindle(c.level(), p, end, 2, 0.12f);
        }

        /** Across the gap, hand first. */
        @Override
        public void click(Context c, int t, boolean right) {
            boolean free = AscendantConfig.FREE_CASTING.get() || c.player().isCreative();
            if (c.data().ring > 0 || !free && c.data().energy < 12) return;
            if (!free) c.data().energy -= 12;
            c.data().ring = 20;
            ServerPlayer p = c.player();
            LivingEntity e = target(c, 16);
            Vec3 dir = e != null ? e.getBoundingBox().getCenter().subtract(p.getEyePosition()).normalize() : p.getLookAngle();
            Net.anim(p, "cd_palm");
            Combat.shove(p, dir.scale(1.4).add(0, 0.06, 0));
            boolean[] done = {false};
            for (int i = 1; i <= 11; i++) c.data().schedule(i, () -> {
                if (done[0]) return;
                // All the way there, whatever the floor has to say about it.
                if (e != null && e.isAlive() && e.distanceTo(p) > 1.6) {
                    p.setDeltaMovement(e.getBoundingBox().getCenter().subtract(p.position().add(0, 0.9, 0)).normalize().scale(1.35).add(0, 0.04, 0));
                    p.syncVelocity = true;
                }
                for (LivingEntity o : c.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(1.1).move(dir.scale(0.9)), o -> Combat.canHarm(p, o))) {
                    done[0] = true;
                    p.setDeltaMovement(Vec3.ZERO);
                    p.syncVelocity = true;
                    Vec3 at = o.getEyePosition();
                    for (LivingEntity n : c.level().getEntitiesOfClass(LivingEntity.class, o.getBoundingBox().inflate(2.5), n -> Combat.canHarm(p, n)))
                        if (Caldera.hurt(p, null, n, n == o ? 13 : 6, 140)) Combat.launch(p, n, dir.multiply(1, 0.2, 1).scale(n == o ? 1.4 : 0.6).add(0, 0.42, 0));
                    Net.fx(c.level(), Fx.MAGMA_HIT, at, dir, 1, p);
                    Caldera.sound(p, ModRegistry.S_MAGMA_HIT.get(), 1.5f, 1);
                    return;
                }
            });
        }
    };

    /** Straight up, and nobody left standing where he was. */
    public static final Ability ERUPTION = new Ability("eruption", 180, 16) {
        @Override public int maxTicks() { return ERUPT + 14; }
        @Override public boolean whileHolding() { return false; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "cd_eruption");
            Caldera.sound(c.player(), ModRegistry.S_VENT_RISE.get(), 1.2f, 0.8f);
        }

        @Override
        public void tick(Context c, int t) {
            if (t != ERUPT) return;
            ServerPlayer p = c.player();
            Vec3 at = p.position();
            Set<Integer> met = new HashSet<>();
            for (LivingEntity e : c.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(6, 3, 6), e -> Combat.canHarm(p, e) && e.distanceTo(p) < 6.5)) {
                if (met.add(e.getId()) && Caldera.hurt(p, null, e, 12, 120)) Combat.launch(p, e, e.position().subtract(at).multiply(1, 0, 1).normalize().scale(0.8).add(0, 0.95, 0));
            }
            Destruction.sphere(c.level(), p, at.add(0, -0.6, 0), 2.6, 3, 0.02f);
            p.setDeltaMovement(p.getLookAngle().multiply(0.5, 0, 0.5).add(0, 1.35, 0));
            p.syncVelocity = true;
            Net.fx(c.level(), Fx.ERUPTION, at, new Vec3(0, 1, 0), 1, p);
            Caldera.sound(p, ModRegistry.S_ERUPTION.get(), 2, 1);
        }
    };

    public static final Ability IRON_MOUNTAIN = new Ability("iron_mountain", 1000, 60) {
        @Override public int maxTicks() { return 46; }
        @Override public boolean roots() { return true; }
        @Override public boolean opensDomain() { return true; }
        @Override public boolean whileHolding() { return false; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "iron_mountain");
            Caldera.sound(c.player(), ModRegistry.S_MOUNTAIN_CAST.get(), 2, 1);
        }

        @Override
        public void tick(Context c, int t) {
            if (t != MOUNTAIN_OPEN) return;
            MountainEntity m = new MountainEntity(ModRegistry.MOUNTAIN.get(), c.level());
            m.setOwner(c.player());
            m.setPos(ShadeEntity.floor(c.player(), c.player().position(), 0.5, 24));
            m.setYRot(c.player().getYRot());
            c.level().addFreshEntity(m);
            Caldera.sound(c.player(), ModRegistry.S_MOUNTAIN_OPEN.get(), 4, 1);
        }
    };

    public static final List<Ability> ALL = List.of(EMBERS, VENT, METEOR, INFERNO, ERUPTION, IRON_MOUNTAIN);

    private CalderaAbilities() {}
}

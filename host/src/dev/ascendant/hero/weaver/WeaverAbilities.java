package dev.ascendant.hero.weaver;

import dev.ascendant.core.Ability;
import dev.ascendant.core.Anchors;
import dev.ascendant.core.AscendantConfig;
import dev.ascendant.core.Combat;
import dev.ascendant.core.Destruction;
import dev.ascendant.core.Fx;
import dev.ascendant.core.Grab;
import dev.ascendant.core.HeroData;
import dev.ascendant.core.HeroServer;
import dev.ascendant.core.ModRegistry;
import dev.ascendant.entity.BobbinEntity;
import dev.ascendant.entity.NetEntity;
import dev.ascendant.entity.TangleEntity;
import dev.ascendant.entity.ThreadEntity;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Weaver: silk, and everything in the room tied to everything else. */
public final class WeaverAbilities {
    public static final double RANGE = 34, WHIRL_RADIUS = 4.4;
    public static final int LOOM_FULL = 26, STRUNG_AT = 10, STRUNG_END = STRUNG_AT + TangleEntity.PULL + 18;

    private static void sound(Ability.Context c, SoundEvent s, float volume, float pitch) {
        c.level().playSound(null, c.player().blockPosition(), s, c.player().getSoundSource(), volume, pitch);
    }

    private static LivingEntity target(ServerPlayer p, double range) {
        if (p.level().getEntity(HeroData.get(p).lockTarget) instanceof LivingEntity l && l.isAlive() && l.distanceTo(p) < range) return l;
        HitResult hit = Combat.ray(p, p.getEyePosition(), p.getLookAngle(), range, 0.8, e -> e instanceof LivingEntity && Combat.canHarm(p, e));
        return hit instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity l ? l : null;
    }

    private static void hurt(ServerPlayer p, LivingEntity e, float damage) {
        e.setInvulnerableTime(0);
        e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(p, Combat.THREAD), AscendantConfig.damage(damage));
    }

    /** A thread on whatever is over there, and then a decision about who moves. */
    public static final Ability TETHER = new Ability("tether", 40, 8) {
        @Override public Ability fuse(Ability other) { return other == BOBBIN ? LOOM_SHOT : null; }
        @Override public int maxTicks() { return 120; }
        @Override public int minTicks() { return 6; }
        @Override public boolean sustained() { return true; }
        @Override public boolean clicks(boolean right) { return true; }

        private ThreadEntity line(Context c) { return c.data().summoned instanceof ThreadEntity t && !t.isRemoved() && !t.isLoose() ? t : null; }

        @Override
        public void tick(Context c, int t) {
            ServerPlayer p = c.player();
            if (t == 2) {
                LivingEntity e = target(p, RANGE);
                if (e != null) {
                    c.data().summoned = ThreadEntity.tie(p, e, 130);
                    Combat.shove(e, p.position().subtract(e.position()).normalize().scale(0.12));
                } else {
                    Vec3 eye = p.getEyePosition();
                    var hit = Combat.clip(p, eye, eye.add(p.getLookAngle().scale(RANGE)));
                    ThreadEntity line = ThreadEntity.line(p, hit.getLocation(), false, 130);
                    // Nothing out there: it comes back empty.
                    if (hit.getType() == HitResult.Type.MISS) line.letGo();
                    c.data().summoned = line;
                }
                sound(c, ModRegistry.S_THREAD_SHOOT.get(), 1, 1);
            }
            ThreadEntity line = line(c);
            if (t <= 2 || line == null) return;
            LivingEntity e = line.target();
            if (c.data().focused) {
                Vec3 to = line.position();
                if (to.distanceTo(p.getEyePosition()) < (e == null ? 2.2 : 2.6 + e.getBbWidth() * 0.5) || c.data().chainWindow-- <= 0) {
                    if (e != null && e.distanceTo(p) < 6) kick(c, e);
                    HeroServer.stopAbility(p, c.data(), false);
                }
            } else if (e != null && e.distanceTo(p) > RANGE * 0.7) {
                // It only stretches so far.
                e.setDeltaMovement(e.getDeltaMovement().add(p.position().subtract(e.position()).normalize().scale(0.14)));
                e.syncVelocity = true;
            }
        }

        private void kick(Context c, LivingEntity e) {
            ServerPlayer p = c.player();
            Vec3 dir = e.getBoundingBox().getCenter().subtract(p.getEyePosition()).normalize();
            hurt(p, e, 13);
            Combat.launch(p, e, dir.multiply(1.5, 0.5, 1.5).add(0, 0.42, 0));
            Net.anim(p, "wv_dropkick");
            Net.fx(c.level(), Fx.THREAD_KICK, e.getBoundingBox().getCenter(), dir, 1, p);
            sound(c, ModRegistry.S_PUNCH_HEAVY.get(), 1.3f, 1.1f);
        }

        /** Left: here. Right: there. */
        @Override
        public void click(Context c, int t, boolean right) {
            ThreadEntity line = line(c);
            if (line == null || c.data().focused) return;
            ServerPlayer p = c.player();
            LivingEntity e = line.target();
            if (right) {
                c.data().focused = true;
                c.data().chainWindow = 40;
                c.data().dirty = true;
                Net.anim(p, "wv_zip");
                sound(c, ModRegistry.S_THREAD_REEL.get(), 1, 1.1f);
                return;
            }
            Net.anim(p, "wv_yank");
            sound(c, ModRegistry.S_THREAD_SNAP.get(), 1.2f, 1);
            Net.fx(c.level(), Fx.YANK, line.position(), p.getEyePosition().subtract(line.position()).normalize(), 1, p);
            if (e != null) {
                Vec3 spot = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(2)), d = spot.subtract(e.position());
                hurt(p, e, 5);
                // Drag eats most of the sideways part; the arc needs enough hang time to get here.
                Combat.launch(p, e, d.multiply(1, 0, 1).scale(0.115).add(0, Math.clamp(0.34 + d.horizontalDistance() * 0.012 + d.y * 0.10, 0.2, 1.4), 0));
                line.letGo();
                c.data().summoned = null;
                HeroServer.stopAbility(p, c.data(), true);
            } else {
                Destruction.sphere(c.level(), p, line.position(), 1.7, 4, 0.5f);
                line.letGo();
                c.data().summoned = null;
                HeroServer.stopAbility(p, c.data(), false);
            }
        }

        @Override
        public void end(Context c, int t) {
            ThreadEntity line = line(c);
            boolean zipped = c.data().focused;
            c.data().summoned = null;
            if (line == null) return;
            line.letGo();
            if (!zipped && line.target() != null) ThreadEntity.wrap(c.player(), line.target(), 70);
        }
    };

    /** A spool, thrown. */
    public static final Ability BOBBIN = new Ability("bobbin", 110, 16) {
        @Override public Ability fuse(Ability other) { return other == TETHER ? LOOM_SHOT : null; }
        @Override public int maxTicks() { return 8; }

        @Override
        public void tick(Context c, int t) {
            // The first moment is left free, in case this is half of something else.
            if (t == 2) Net.anim(c.player(), "wv_throw");
            if (t != 5) return;
            ServerPlayer p = c.player();
            BobbinEntity e = new BobbinEntity(ModRegistry.BOBBIN.get(), c.level());
            e.setOwner(p);
            e.setPos(p.getEyePosition().add(p.getLookAngle().scale(0.8)).add(0, -0.15, 0));
            e.setDeltaMovement(p.getLookAngle().scale(1.35).add(0, 0.08, 0));
            c.level().addFreshEntity(e);
            sound(c, ModRegistry.S_WHOOSH.get(), 0.9f, 1.3f);
        }
    };

    /** Two threads, and himself for the arrow. */
    public static final Ability LOOM_SHOT = new Ability("loom_shot", 180, 24) {
        @Override public int maxTicks() { return 70; }
        @Override public int minTicks() { return 9; }
        @Override public boolean sustained() { return true; }
        @Override public boolean roots() { return true; }
        @Override public boolean whileHolding() { return false; }
        @Override public boolean fusedFrom(Ability part) { return part == TETHER || part == BOBBIN; }
        @Override public boolean possible(ServerPlayer p) { return Anchors.loom(p) != null; }

        @Override
        public void start(Context c) {
            ServerPlayer p = c.player();
            Vec3[] posts = Anchors.loom(p);
            if (posts != null) for (int s = 0; s < 2; s++) ThreadEntity.line(p, posts[s], s == 0, maxTicks());
            sound(c, ModRegistry.S_LOOM_DRAW.get(), 1.1f, 1);
        }

        @Override
        public void end(Context c, int t) {
            ServerPlayer p = c.player();
            drop(p);
            float power = Math.clamp(t / (float) LOOM_FULL, 0.35f, 1);
            c.data().hurl = 10 + (int) (14 * power);
            c.data().hurlPower = power;
            c.data().hurlHit.clear();
            Net.anim(p, "wv_hurl");
            Net.fx(c.level(), Fx.LOOM_FIRE, p.position().add(0, 1, 0), p.getLookAngle(), power, p);
            sound(c, ModRegistry.S_LOOM_FIRE.get(), 1.8f, 1.15f - 0.2f * power);
        }
    };

    /** Lets go of every line this player is on the end of. */
    public static void drop(ServerPlayer p) {
        for (ThreadEntity t : p.level().getEntitiesOfClass(ThreadEntity.class, p.getBoundingBox().inflate(48), t -> t.owner() == p && (t.kind() == ThreadEntity.LINE || t.kind() == ThreadEntity.LEFT))) t.letGo();
    }

    /** Somewhere soft to land. */
    public static final Ability SAFETY_NET = new Ability("safety_net", 150, 18) {
        /** Where it would go and which way it would face: up against whatever he is looking at. */
        private Vec3[] place(ServerPlayer p) {
            Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
            boolean flat = look.y < -0.62;
            var hit = Combat.clip(p, eye, eye.add(look.scale(flat ? 14 : 9)));
            return new Vec3[]{flat ? hit.getLocation().add(0, hit.getType() == HitResult.Type.MISS ? 0 : 1.1, 0) : hit.getLocation().subtract(look.scale(0.6)), flat ? new Vec3(0, 1, 0) : look};
        }

        @Override
        public boolean possible(ServerPlayer p) {
            Vec3[] at = place(p);
            return Anchors.count(Anchors.net(p, at[0], at[1], NetEntity.RADIUS, NetEntity.LINES)) >= 3;
        }

        @Override
        public void start(Context c) {
            ServerPlayer p = c.player();
            Vec3[] at = place(p);
            for (NetEntity old : c.level().getEntitiesOfClass(NetEntity.class, p.getBoundingBox().inflate(80), n -> n.owner() == p)) old.discard();
            NetEntity net = new NetEntity(ModRegistry.NET.get(), c.level());
            net.setOwner(p);
            net.aim(at[1], p.getId());
            net.setPos(at[0]);
            net.tie(Anchors.net(p, at[0], at[1], NetEntity.RADIUS, NetEntity.LINES));
            c.level().addFreshEntity(net);
            Net.anim(p, "wv_net");
            Net.fx(c.level(), Fx.NET_OPEN, net.position(), net.normal(), 1, p);
            sound(c, ModRegistry.S_NET_OPEN.get(), 1.3f, 1);
        }
    };

    /** Somebody on a string. */
    public static final Ability WHIRL = new Ability("whirl", 130, 16) {
        @Override public int maxTicks() { return 80; }
        @Override public int minTicks() { return 12; }
        @Override public boolean sustained() { return true; }
        @Override public boolean clicks(boolean right) { return true; }
        @Override public boolean whileHolding() { return false; }

        private LivingEntity caught(Context c) { return c.data().summoned instanceof ThreadEntity t && !t.isLoose() ? t.target() : null; }

        @Override
        public void tick(Context c, int t) {
            ServerPlayer p = c.player();
            if (t == 2) {
                LivingEntity e = target(p, 22);
                if (e == null || !Grab.grabbable(p, e)) {
                    HeroServer.stopAbility(p, c.data(), true);
                    return;
                }
                c.data().summoned = ThreadEntity.tie(p, e, 100);
                sound(c, ModRegistry.S_THREAD_SHOOT.get(), 1, 0.9f);
                Vec3 d = e.position().subtract(p.position());
                c.data().whirl = Math.atan2(d.z, d.x);
                c.data().hurlHit.clear();
            }
            LivingEntity e = caught(c);
            if (t <= 3 || e == null) {
                if (t > 3) HeroServer.stopAbility(p, c.data(), true);
                return;
            }
            c.data().whirl += 0.16 + 0.26 * Math.clamp((t - 4) / 24.0, 0, 1);
            double a = c.data().whirl, r = WHIRL_RADIUS + e.getBbWidth() * 0.5, now = e.position().subtract(p.position()).horizontalDistance();
            r = Math.max(r, now * 0.84);
            Vec3 want = p.position().add(Math.cos(a) * r, 1.1 - e.getBbHeight() * 0.3, Math.sin(a) * r), step = want.subtract(e.position());
            if (step.length() > 2.6) step = step.normalize().scale(2.6);
            e.setDeltaMovement(Vec3.ZERO);
            e.move(MoverType.SELF, step);
            e.resetFallDistance();
            e.needsSync = true;
            if (t % 8 == 0) sound(c, ModRegistry.S_WHOOSH.get(), 0.8f, 0.7f + 0.3f * Math.min(1, t / 28f));
            if (t % 12 == 0) c.data().hurlHit.clear();
            for (LivingEntity o : c.level().getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(0.7), o -> o != e && Combat.canHarm(p, o))) {
                if (!c.data().hurlHit.add(o.getId())) continue;
                hurt(p, o, 8);
                hurt(p, e, 3);
                Combat.launch(p, o, step.multiply(1, 0, 1).normalize().scale(1.1).add(0, 0.4, 0));
                Net.fx(c.level(), Fx.SPARK, o.getBoundingBox().getCenter(), step.normalize(), 1.6f, p);
                sound(c, ModRegistry.S_PUNCH_HEAVY.get(), 1, 1.1f);
            }
        }

        /** Left: away. Right: down. */
        @Override
        public void click(Context c, int t, boolean right) { if (t > 6) finish(c, right); }

        private void finish(Context c, boolean slam) {
            ServerPlayer p = c.player();
            LivingEntity e = caught(c);
            if (e == null) return;
            ((ThreadEntity) c.data().summoned).letGo();
            c.data().summoned = null;
            Vec3 look = p.getLookAngle(), flat = look.multiply(1, 0, 1).normalize();
            // Let go of at the right moment, whatever moment that was.
            Vec3 from = p.position().add(flat.scale(2.6)).add(0, slam ? 2.6 : 1, 0);
            if (c.level().noCollision(e, e.getDimensions(e.getPose()).makeBoundingBox(from))) e.teleportTo(from.x, from.y, from.z);
            hurt(p, e, slam ? 12 : 8);
            if (slam) Combat.spike(p, e, flat.scale(0.5).add(0, -1.9, 0));
            else Combat.launch(p, e, look.scale(2.7).add(0, 0.12, 0));
            Net.anim(p, slam ? "wv_slam" : "wv_yank");
            Net.fx(c.level(), Fx.YANK, e.getBoundingBox().getCenter(), slam ? new Vec3(0, -1, 0) : look, 1.4f, p);
            sound(c, ModRegistry.S_THREAD_SNAP.get(), 1.4f, slam ? 0.8f : 1);
            HeroServer.stopAbility(p, c.data(), true);
        }

        @Override public void end(Context c, int t) { finishOnRelease(c); }

        private void finishOnRelease(Context c) {
            LivingEntity e = caught(c);
            if (e == null) return;
            ((ThreadEntity) c.data().summoned).letGo();
            c.data().summoned = null;
            ServerPlayer p = c.player();
            double a = c.data().whirl;
            hurt(p, e, 5);
            Combat.launch(p, e, new Vec3(-Math.sin(a), 0.25, Math.cos(a)).scale(1.7));
            Net.anim(p, "wv_yank");
            sound(c, ModRegistry.S_THREAD_SNAP.get(), 1.2f, 1.1f);
        }
    };

    /** Up, with everybody else on the end of a thread, off each of them in turn, and then all of it down at once. */
    public static final Ability STRUNG_UP = new Ability("strung_up", 1000, 60) {
        @Override public int maxTicks() { return STRUNG_END; }
        @Override public boolean possible(ServerPlayer p) { return Anchors.count(Anchors.web(p, middle(p), TangleEntity.corners())) >= 5; }

        /** Ten blocks up, or as near to that as the roof allows. */
        private Vec3 middle(ServerPlayer p) {
            Vec3 from = p.position().add(0, 1, 0), floor = Combat.clip(p, from, from.add(0, -12, 0)).getLocation();
            double top = Combat.clip(p, from, new Vec3(from.x, floor.y + 11.5, from.z)).getLocation().y - 1.5;
            return new Vec3(p.getX(), Math.max(floor.y + 1.2, top), p.getZ());
        }
        @Override public boolean roots() { return true; }
        @Override public boolean whileHolding() { return false; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "strung_up");
            sound(c, ModRegistry.S_STRUNG_CAST.get(), 2.6f, 1);
        }

        @Override
        public void tick(Context c, int t) {
            if (t != STRUNG_AT) return;
            ServerPlayer p = c.player();
            TangleEntity e = new TangleEntity(ModRegistry.TANGLE.get(), c.level());
            e.setOwner(p);
            Vec3 mid = middle(p);
            e.setPos(mid);
            e.tie(Anchors.web(p, mid, TangleEntity.corners()));
            c.level().addFreshEntity(e);
            c.data().summoned = e;
            Net.fx(c.level(), Fx.STRING_OPEN, e.position(), new Vec3(0, 1, 0), TangleEntity.RADIUS, p);
        }
    };

    private WeaverAbilities() {}
}

package dev.ascendant.hero.overdrive;

import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static dev.ascendant.hero.overdrive.OverdriveAbilities.*;

/** Server side of Overdrive: what running does to time, and what he gets done in it. */
public final class Overdrive {
    /** How far slowed and stopped time reach. The client uses the same numbers. */
    public static final double SLOW_RADIUS = 26, STOP_RADIUS = 48;
    private static final int CHAIN = 6;

    private Overdrive() {}

    public static void tick(ServerPlayer p, HeroData d) {
        double speed = d.flight == FlightMode.RUN ? d.motion.length() : 0;
        if (d.flight == FlightMode.RUN) p.resetFallDistance();
        if (d.stop > 0) {
            if (--d.stop == 0) resume(p, d);
            else {
                TimeField.project(p, 1, STOP_RADIUS, true);
                bystanders(p, STOP_RADIUS, 4);
            }
        } else if (d.isActive(BLITZ) && d.activeTicks > BLITZ_WINDUP && !d.blitz.isEmpty()) TimeField.project(p, 1, BLITZ_REACH + 5, true);
        else {
            float slow = SpeedRun.slow(speed);
            TimeField.project(p, slow, SLOW_RADIUS, false);
            if (slow > 0.3f) bystanders(p, SLOW_RADIUS * 0.7, slow > 0.75f ? 2 : 1);
        }
        phase(p, d);
        int riders = p.getPassengers().size();
        if (riders != d.riders) {
            d.riders = riders;
            // The one being ridden is the only one vanilla doesn't tell.
            p.connection.send(new ClientboundSetPassengersPacket(p));
        }
    }

    /** People keep their own time, so all it can do to them is drag. */
    private static void bystanders(ServerPlayer p, double radius, int strength) {
        if (p.tickCount % 5 != 0) return;
        for (Player o : p.level().getEntitiesOfClass(Player.class, p.getBoundingBox().inflate(radius), o -> o != p && o.getVehicle() != p && Combat.canHarm(p, o)))
            o.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 12, strength, true, false, true), p);
    }

    // ------------------------------------------------------------------ phase

    private static boolean buried(ServerPlayer p) { return !p.level().noBlockCollision(p, p.getBoundingBox().deflate(0.06)); }

    private static void phase(ServerPlayer p, HeroData d) {
        boolean on = d.isActive(PHASE);
        if (on || d.safe != null) {
            d.inWall = buried(p);
            if (!d.inWall) d.safe = p.position();
        }
        if (on) p.noPhysics = true;
        else if (d.safe != null) {
            // Out of breath halfway through a wall: back to the last place he fitted.
            if (d.inWall) {
                p.connection.teleport(d.safe.x, d.safe.y, d.safe.z, p.getYRot(), p.getXRot());
                d.lastPos = null;
            }
            d.safe = null;
            d.inWall = false;
        }
    }

    // ------------------------------------------------------------------ lightning

    static void bolt(ServerPlayer p, HeroData d, float charge, boolean chain) {
        ServerLevel level = p.level();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        Net.anim(p, "od_throw");
        HitResult hit = Combat.ray(p, eye, look, BOLT_RANGE, 0.45, e -> Combat.canHarm(p, e) && e != d.held);
        Vec3 hand = p.position().add(0, 1.35, 0).add(Vec3.directionFromRotation(0, p.getYRot() + 90).scale(0.42)).add(look.scale(0.5)), at = hit.getLocation();
        float damage = 5 + 23 * charge;
        level.playSound(null, p.blockPosition(), ModRegistry.S_BOLT.get(), p.getSoundSource(), 1.5f + charge, 1.15f - 0.3f * charge);
        Net.fx(level, Fx.BOLT, hand, at.subtract(hand), 0.35f + 0.65f * charge, p);
        if (!(hit instanceof EntityHitResult eh)) {
            if (hit.getType() == HitResult.Type.BLOCK && charge > 0.5f) Destruction.sphere(level, p, at, 0.8 + 1.4 * charge, 6, 0.25f);
            splash(p, at, 2.2 + 1.8 * charge, damage * 0.5f, null);
            return;
        }
        if (!(eh.getEntity() instanceof LivingEntity first)) return;
        zap(p, first, chain ? damage * 0.8f : damage, look, 0.7 + 1.3 * charge);
        if (!chain) {
            splash(p, at, 1.6 + 1.6 * charge, damage * 0.35f, first);
            return;
        }
        Set<Entity> struck = new HashSet<>(Set.of(first));
        LivingEntity from = first;
        for (int i = 1; i < CHAIN; i++) {
            LivingEntity last = from, next = level.getEntitiesOfClass(LivingEntity.class, last.getBoundingBox().inflate(11), e -> !struck.contains(e) && Combat.canHarm(p, e) && last.hasLineOfSight(e))
                    .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(last))).orElse(null);
            if (next == null) break;
            struck.add(next);
            Vec3 a = last.getBoundingBox().getCenter();
            float share = damage * (0.75f - 0.08f * i);
            d.schedule(i * 2, () -> {
                if (!next.isAlive()) return;
                Vec3 to = next.getBoundingBox().getCenter().subtract(a);
                Net.fx(level, Fx.BOLT, a, to, 0.3f + 0.45f * charge, p);
                level.playSound(null, next.blockPosition(), ModRegistry.S_BOLT.get(), p.getSoundSource(), 0.8f, 1.4f);
                zap(p, next, share, to.normalize(), 0.5);
            });
            from = next;
        }
    }

    private static void zap(ServerPlayer p, LivingEntity e, float damage, Vec3 dir, double force) {
        e.setInvulnerableTime(0);
        e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(p, Combat.LIGHTNING), AscendantConfig.damage(damage));
        Combat.launch(p, e, dir.multiply(1, 0.4, 1).add(0, 0.3, 0).scale(force));
    }

    private static void splash(ServerPlayer p, Vec3 at, double radius, float damage, Entity except) {
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius), e -> e != except && Combat.canHarm(p, e)))
            zap(p, e, damage, e.getBoundingBox().getCenter().subtract(at).normalize(), 0.6);
    }

    // ------------------------------------------------------------------ blitz

    static void blitzStart(ServerPlayer p, HeroData d) {
        d.blitz.clear();
        List<LivingEntity> near = new ArrayList<>(p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(BLITZ_REACH),
                e -> Combat.canHarm(p, e) && e != d.held && e.distanceTo(p) < BLITZ_REACH && p.hasLineOfSight(e)));
        // Nearest neighbour each time: the shortest path is the one he'd run.
        Vec3 at = p.position();
        while (!near.isEmpty() && d.blitz.size() < 12) {
            Vec3 from = at;
            LivingEntity next = near.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(from))).get();
            near.remove(next);
            d.blitz.add(next);
            at = next.position();
        }
        Net.anim(p, d.blitz.isEmpty() ? "grab" : "od_blitz");
        p.level().playSound(null, p.blockPosition(), (d.blitz.isEmpty() ? ModRegistry.S_WHOOSH : ModRegistry.S_BLITZ).get(), p.getSoundSource(), 1.4f, 1);
    }

    /** @return whether it is over */
    static boolean blitzTick(ServerPlayer p, HeroData d, int t) {
        if (d.blitz.isEmpty()) return t >= 3;
        int k = t - BLITZ_WINDUP;
        if (k < 0) return false;
        ServerLevel level = p.level();
        int i = k / BLITZ_STEP;
        Vec3 home = p.position().add(0, 1, 0);
        if (i < d.blitz.size()) {
            if (k % BLITZ_STEP != 0) return false;
            LivingEntity e = d.blitz.get(i);
            Vec3 from = i == 0 ? home : d.blitz.get(i - 1).getBoundingBox().getCenter(), to = e.getBoundingBox().getCenter();
            Net.fx(level, Fx.BLITZ_HIT, to, to.subtract(from), e.getBbWidth(), p, i);
            level.playSound(null, e.blockPosition(), ModRegistry.S_PUNCH.get(), p.getSoundSource(), 0.8f, 1.2f + i * 0.05f);
            return false;
        }
        if (i == d.blitz.size()) {
            if (k % BLITZ_STEP == 0) Net.fx(level, Fx.BLITZ_END, home, home.subtract(d.blitz.getLast().getBoundingBox().getCenter()), 1, p);
            return false;
        }
        // Time notices.
        TimeField.end(p);
        for (LivingEntity e : d.blitz) {
            if (!e.isAlive() || e.level() != level) continue;
            Vec3 away = e.position().subtract(p.position()).multiply(1, 0, 1);
            zap(p, e, 13, away.lengthSqr() < 1.0e-4 ? p.getLookAngle() : away.normalize(), 1.5);
        }
        level.playSound(null, p.blockPosition(), ModRegistry.S_PUNCH_HEAVY.get(), p.getSoundSource(), 1.6f, 1.1f);
        return true;
    }

    // ------------------------------------------------------------------ passengers

    public static Player rider(Player p) {
        for (Entity e : p.getPassengers()) if (e instanceof Player o) return o;
        return null;
    }

    static boolean carry(ServerPlayer p) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        ServerPlayer friend = p.level().getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(4), o -> o != p && !o.isSpectator() && !o.isPassenger() && !o.isShiftKeyDown()
                && o.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) > 0.6 && p.hasLineOfSight(o)).stream().min(Comparator.comparingDouble(o -> o.distanceToSqr(p))).orElse(null);
        if (friend == null || !friend.startRiding(p, true, true)) return false;
        Net.anim(p, "grab");
        p.level().playSound(null, p.blockPosition(), ModRegistry.S_WHOOSH.get(), p.getSoundSource(), 0.8f, 1.2f);
        return true;
    }

    public static void putDown(ServerPlayer p, boolean thrown) {
        Player r = rider(p);
        if (r == null) return;
        Vec3 look = p.getLookAngle();
        r.stopRiding();
        if (thrown) {
            Net.anim(p, "throw");
            r.setDeltaMovement(look.scale(1.7).add(0, 0.35, 0));
            p.level().playSound(null, p.blockPosition(), ModRegistry.S_WHOOSH.get(), p.getSoundSource(), 1.2f, 0.7f);
        } else r.setDeltaMovement(Vec3.ZERO);
        r.resetFallDistance();
        r.syncVelocity = true;
    }

    // ------------------------------------------------------------------ zero second

    static void stopTime(ServerPlayer p, HeroData d) {
        d.stop = ZERO_TICKS;
        d.banked.clear();
        d.dirty = true;
        TimeField.project(p, 1, STOP_RADIUS, true);
        Net.fx(p.level(), Fx.ZERO_START, p.position().add(0, 1, 0), Vec3.ZERO, 1, p);
    }

    /** Hits on someone outside time wait until they are back in it. */
    public static boolean bank(LivingEntity target, DamageSource source, float amount) {
        if (!(source.getEntity() instanceof ServerPlayer p) || target instanceof Player) return false;
        HeroData d = HeroData.get(p);
        if (d.stop <= 0 || !TimeField.stopped(target)) return false;
        float total = d.banked.merge(target, amount, Float::sum);
        Net.fx(p.level(), Fx.ZERO_MARK, target.getBoundingBox().getCenter(), Vec3.ZERO, total, p, target.getId());
        p.level().playSound(null, target.blockPosition(), ModRegistry.S_ZERO_MARK.get(), p.getSoundSource(), 0.6f, Math.min(2, 0.9f + total * 0.012f));
        return true;
    }

    /** Whether a blow connected even though it hasn't hurt yet. */
    public static boolean landed(HeroData d, LivingEntity target) { return d.stop > 0 && d.banked.containsKey(target); }

    private static void resume(ServerPlayer p, HeroData d) {
        Map<LivingEntity, Float> due = new LinkedHashMap<>(d.banked);
        d.banked.clear();
        d.dirty = true;
        TimeField.end(p);
        ServerLevel level = p.level();
        Net.fx(level, Fx.ZERO_END, p.position().add(0, 1, 0), Vec3.ZERO, 1, p);
        level.playSound(null, p.blockPosition(), ModRegistry.S_ZERO_END.get(), p.getSoundSource(), 2f, 1);
        due.forEach((e, sum) -> {
            if (!e.isAlive() || e.level() != level) return;
            e.setInvulnerableTime(0);
            e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(p, Combat.LIGHTNING), sum);
            if (e.getDeltaMovement().length() < 0.6) Combat.launch(p, e, e.position().subtract(p.position()).normalize().add(0, 0.4, 0).scale(Math.min(2.2, 0.4 + sum * 0.03)));
            Net.fx(level, Fx.ZERO_HIT, e.getBoundingBox().getCenter(), e.getDeltaMovement(), Math.clamp(sum / 40, 0.3f, 1.6f), p);
        });
    }

    /** Leaves nobody frozen, stuck or carried when he stops being Overdrive. */
    public static void leave(ServerPlayer p, HeroData d) {
        if (d.stop > 0) resume(p, d);
        d.stop = 0;
        TimeField.end(p);
        putDown(p, false);
        phase(p, d);
        p.noPhysics = p.isSpectator();
    }
}

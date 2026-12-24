package dev.ascendant.hero.sans;

import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** What Sans does without getting his hands out of his pockets: karma, and not being where the punch went. */
public final class Sans {
    /** Most karma one body can hold, and how much of a hit is left behind as it. */
    public static final float MOST = 16, SHARE = 0.75f;
    /** Ticks one sidestep covers, and what it costs before the size of the hit is counted. */
    private static final int REFLEX = 5;
    private static final float DODGE = 7;
    public static final double RANGE = 26;

    private static final class Karma {
        float amount;
        int wait;
        long told = -100;
    }

    private static final Map<LivingEntity, Karma> KARMA = new WeakHashMap<>();

    private Sans() {}

    // ------------------------------------------------------------------ karma

    /**
     * All of his damage comes through here. Being hurt a moment ago is no protection from it, and it doesn't protect anybody
     * from whatever comes next either: the target's own grace period is put back the way it was.
     */
    public static boolean hurt(ServerPlayer by, Entity direct, LivingEntity e, float damage) {
        int grace = e.getInvulnerableTime();
        e.setInvulnerableTime(0);
        boolean landed = e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(direct == null ? by : direct, by, Combat.KARMA), AscendantConfig.damage(damage));
        e.setInvulnerableTime(grace);
        return landed;
    }

    /** Whatever got through leaves something behind. */
    public static void sink(LivingEntity e, float dealt) {
        if (dealt <= 0 || !e.isAlive()) return;
        Karma k = KARMA.computeIfAbsent(e, x -> new Karma());
        k.amount = Math.min(MOST, k.amount + dealt * SHARE);
        tell(e, k, false);
    }

    private static void tell(LivingEntity e, Karma k, boolean now) {
        if (!(e.level() instanceof ServerLevel level) || !now && level.getGameTime() - k.told < 4) return;
        k.told = level.getGameTime();
        Net.fx(level, Fx.KARMA, e.getBoundingBox().getCenter(), Vec3.ZERO, k.amount, e);
    }

    /** It goes on draining after he has stopped, quicker the more of it there is. It never quite finishes the job. */
    public static void drain(ServerLevel level) {
        if (KARMA.isEmpty()) return;
        for (var it = new ArrayList<>(KARMA.entrySet()).iterator(); it.hasNext(); ) {
            var entry = it.next();
            LivingEntity e = entry.getKey();
            Karma k = entry.getValue();
            if (e == null || e.level() != level) continue;
            if (!e.isAlive() || e.isRemoved()) {
                KARMA.remove(e);
                continue;
            }
            if (TimeField.waiting(e) || --k.wait > 0) continue;
            k.wait = Math.max(2, 11 - (int) (k.amount * 0.6f));
            float bite = Math.min(0.5f, k.amount);
            k.amount -= bite;
            if (e.getHealth() > 1) e.setHealth(Math.max(1, e.getHealth() - bite));
            else k.amount = 0;
            tell(e, k, k.amount <= 0);
            if (k.amount <= 0) KARMA.remove(e);
        }
    }

    // ------------------------------------------------------------------ not being there

    /** He will not just stand there and take it, for as long as he has the energy not to. */
    public static boolean dodges(ServerPlayer p, HeroData d, DamageSource source, float amount) {
        if (source.getEntity() == null && source.getDirectEntity() == null || source.getEntity() == p) return false;
        // Did they think he was just going to stand there? This time, yes.
        if (Combat.certain) return false;
        if (d.reflex > 0) return true;
        boolean free = AscendantConfig.FREE_CASTING.get() || p.isCreative();
        float cost = Math.min(26, DODGE + amount * 1.1f) * (source.is(Combat.KARMA) ? 1.6f : 1);
        if (!free) {
            if (d.energy < cost) return false;
            d.energy -= cost;
        }
        d.reflex = REFLEX;
        Vec3 from = (source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity()).position().subtract(p.position()).multiply(1, 0, 1);
        from = from.lengthSqr() < 0.01 ? p.getLookAngle().multiply(1, 0, 1).normalize() : from.normalize();
        // To the side it wasn't aimed at, if there is a floor-width of room there.
        int side = p.getRandom().nextBoolean() ? 1 : -1;
        Vec3 step = Vec3.ZERO;
        for (int i = 0; i < 2 && step == Vec3.ZERO; i++, side = -side) {
            Vec3 to = new Vec3(-from.z, 0, from.x).scale(side * 1.1);
            if (p.level().noCollision(p, p.getBoundingBox().move(to).deflate(0.02))) step = to;
        }
        double turn = Vec3.directionFromRotation(0, p.getYRot()).cross(new Vec3(0, 1, 0)).dot(step);
        Net.anim(p, turn >= 0 ? "sa_dodge" : "sa_dodge_l");
        Net.fx(p.level(), Fx.MISS, p.position().add(0, p.getBbHeight(), 0), step, 1, p);
        if (d.activeSlot < 0 && step != Vec3.ZERO) Combat.shove(p, step.scale(0.5));
        p.level().playSound(null, p.blockPosition(), ModRegistry.S_SANS_MISS.get(), p.getSoundSource(), 0.9f, 0.95f + p.getRandom().nextFloat() * 0.1f);
        if (p.getRandom().nextInt(12) == 0) Net.voice(p, Voice.NOPE);
        return true;
    }

    public static void tick(ServerPlayer p, HeroData d) {
        if (d.reflex > 0) d.reflex--;
    }

    // ------------------------------------------------------------------ a shortcut

    /** Behind his target, or at the end of the way he is looking. @return where he went, or null if there was nowhere */
    static Vec3 shortcut(ServerPlayer p, HeroData d) {
        ServerLevel level = p.level();
        Vec3 from = p.position(), eye = p.getEyePosition(), look = p.getLookAngle();
        List<Vec3> spots = new ArrayList<>();
        boolean behind = false;
        // Whoever is locked, or else whoever he is looking straight at.
        LivingEntity aim = level.getEntity(d.lockTarget) instanceof LivingEntity l && Combat.canHarm(p, l) && l.distanceTo(p) < RANGE ? l : null;
        if (aim == null) {
            Vec3 stop = Combat.clip(p, eye, eye.add(look.scale(RANGE))).getLocation();
            var seen = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(level, p, eye, stop, p.getBoundingBox().expandTowards(look.scale(RANGE)).inflate(1.5), x -> x instanceof LivingEntity l && Combat.canHarm(p, l), 0.5f);
            if (seen != null) aim = (LivingEntity) seen.getEntity();
        }
        if (aim != null) {
            LivingEntity e = aim;
            Vec3 away = e.position().subtract(from).multiply(1, 0, 1);
            away = away.lengthSqr() < 0.01 ? look.multiply(1, 0, 1).normalize() : away.normalize();
            for (float turn : new float[]{0, 0.8f, -0.8f, 1.6f}) spots.add(e.position().add(away.yRot(turn).scale(1.8 + e.getBbWidth() * 0.5)));
            behind = true;
        }
        HitResult wall = Combat.clip(p, eye, eye.add(look.scale(RANGE)));
        double far = wall.getLocation().distanceTo(eye) - (wall.getType() == HitResult.Type.MISS ? 0 : 0.5);
        for (double k = far; k > 1; k -= Math.max(0.7, far * 0.08)) spots.add(eye.add(look.scale(k)).add(0, -p.getEyeHeight() * (wall.getType() == HitResult.Type.MISS ? 1 : 0.5), 0));
        for (Vec3 to : spots) for (double lift : new double[]{0, 0.6, 1.1, 1.7}) {
            Vec3 at = to.add(0, lift, 0);
            if (!level.isInWorldBounds(net.minecraft.core.BlockPos.containing(at)) || !level.noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(at))) continue;
            Net.fx(level, Fx.SHORTCUT, from.add(0, 0.9, 0), at.subtract(from), 0, p);
            float yaw = p.getYRot(), pitch = p.getXRot();
            LivingEntity e = behind && aim.distanceToSqr(at) < 25 ? aim : null;
            if (e != null) {
                Vec3 at2 = e.getBoundingBox().getCenter().subtract(at.add(0, p.getEyeHeight(), 0));
                yaw = (float) (Mth.atan2(at2.z, at2.x) * Mth.RAD_TO_DEG) - 90;
                pitch = (float) -(Mth.atan2(at2.y, at2.horizontalDistance()) * Mth.RAD_TO_DEG);
            }
            p.connection.teleport(new net.minecraft.world.entity.PositionMoveRotation(at, Vec3.ZERO, yaw, pitch), Set.<Relative>of());
            p.resetFallDistance();
            d.lastPos = null;
            d.waveAt = null;
            d.reflex = 8;
            Net.fx(level, Fx.SHORTCUT, at.add(0, 0.9, 0), at.subtract(from), 1, p);
            level.playSound(null, p.blockPosition(), ModRegistry.S_SHORTCUT.get(), p.getSoundSource(), 1, 1);
            return at;
        }
        return null;
    }
}

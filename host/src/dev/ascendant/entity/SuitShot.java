package dev.ascendant.entity;

import dev.ascendant.core.Combat;
import dev.ascendant.core.Fx;
import dev.ascendant.core.ModRegistry;
import dev.ascendant.hero.jevil.Jevil;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** One pip off a playing card, and the way it was told to travel. */
public class SuitShot extends PowerEntity {
    public static final int SPADE = 0, HEART = 1, CLUB = 2, DIAMOND = 3;
    /** Flat out; closing in on a spot from all round it; up out of the floor; and round a middle that is itself going somewhere. */
    public static final int STRAIGHT = 0, GATHER = 1, RISE = 2, SPIN = 3;
    /** Ticks a gathering ring takes to shut, and a riser waits under the floor. */
    public static final int SHUT = 24, WARN = 10, UP = 12;
    private static final EntityDataAccessor<Integer> SUIT = SynchedEntityData.defineId(SuitShot.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(SuitShot.class, EntityDataSerializers.INT);

    private LivingEntity target;
    private Vec3 middle = Vec3.ZERO;
    private double angle, wide = 1;
    private float damage = 3;
    private int life = 34, wait;
    private final Set<Integer> struck = new HashSet<>();

    public SuitShot(EntityType<?> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(SUIT, 0);
        b.define(MODE, 0);
    }

    public int suit() { return entityData.get(SUIT); }
    public int mode() { return entityData.get(MODE); }

    private static SuitShot make(ServerPlayer by, int suit, int mode, Vec3 at, float damage) {
        SuitShot s = new SuitShot(ModRegistry.SUIT.get(), by.level());
        s.setOwner(by);
        s.entityData.set(SUIT, suit);
        s.entityData.set(MODE, mode);
        s.damage = damage;
        s.middle = at;
        s.setPos(at);
        return s;
    }

    private void go() { level().addFreshEntity(this); }

    /** @param wait ticks it hangs there first */
    public static void straight(ServerPlayer by, int suit, Vec3 from, Vec3 velocity, float damage, int wait) {
        SuitShot s = make(by, suit, STRAIGHT, from, damage);
        s.setDeltaMovement(velocity);
        s.wait = wait;
        s.go();
    }

    /** Spades, evenly round somebody, all of them on their way in. */
    public static void gather(ServerPlayer by, Vec3 at, LivingEntity on, int n, float damage) {
        for (int i = 0; i < n; i++) {
            SuitShot s = make(by, SPADE, GATHER, at, damage);
            s.target = on;
            s.angle = Math.PI * 2 * i / n;
            s.setPos(s.around(0));
            s.go();
        }
    }

    public static void rise(ServerPlayer by, Vec3 floor, float damage) { make(by, DIAMOND, RISE, floor, damage).go(); }

    /** Four hearts at the corners of a square that turns as it goes. */
    public static void square(ServerPlayer by, Vec3 from, Vec3 velocity, float damage) {
        for (int i = 0; i < 4; i++) {
            SuitShot s = make(by, HEART, SPIN, from, damage);
            s.setDeltaMovement(velocity);
            s.angle = Math.PI / 2 * i;
            s.setPos(s.around(0));
            s.go();
        }
    }

    private Vec3 around(int t) {
        if (mode() == GATHER) {
            double k = 1 - t / (double) SHUT, r = 5.4 * k * (0.45 + 0.55 * k), a = angle + t * 0.15;
            return middle.add(Math.cos(a) * r, 0, Math.sin(a) * r);
        }
        // Stood up across the way it is going, so that it is a square to whoever is in front of it.
        Vec3 f = getDeltaMovement().normalize(), side = f.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0e-4 ? new Vec3(1, 0, 0) : side.normalize();
        double a = angle + t * 0.34, r = Math.min(1, t / 5.0) * wide;
        return middle.add(side.scale(Math.cos(a) * r)).add(side.cross(f).scale(Math.sin(a) * r));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || tickCount > life + wait) {
            discard();
            return;
        }
        switch (mode()) {
            case GATHER -> {
                if (target != null && target.isAlive() && tickCount < SHUT - 5) middle = target.getBoundingBox().getCenter();
                setPos(around(tickCount));
                if (tickCount < SHUT) return;
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.9), e -> Combat.canHarm(owner(), e))) hit(e, new Vec3(0, 0.02, 0));
                end(level, position(), new Vec3(0, 1, 0));
            }
            case RISE -> {
                if (tickCount < WARN) return;
                int t = tickCount - WARN;
                setPos(middle.add(0, 3.2 * Math.sin(Math.min(1, t / (double) UP) * Math.PI * 0.62), 0));
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.45, 0.7, 0.45), e -> Combat.canHarm(owner(), e))) if (struck.add(e.getId())) hit(e, new Vec3(0, 0.42, 0));
                if (t >= UP) end(level, position(), new Vec3(0, 1, 0));
            }
            default -> {
                if (tickCount <= wait) return;
                Vec3 from = position(), to;
                if (mode() == SPIN) {
                    middle = middle.add(getDeltaMovement());
                    to = around(tickCount);
                } else to = from.add(getDeltaMovement());
                Vec3 v = to.subtract(from);
                HitResult hit = Combat.ray(this, from, v.normalize(), v.length(), 0.32, e -> e instanceof LivingEntity && Combat.canHarm(owner(), e));
                if (hit.getType() == HitResult.Type.MISS) {
                    setPos(to);
                    return;
                }
                if (hit instanceof EntityHitResult h && h.getEntity() instanceof LivingEntity e) hit(e, getDeltaMovement().normalize().scale(0.16).add(0, 0.05, 0));
                end(level, hit.getLocation(), v.normalize());
            }
        }
    }

    private void hit(LivingEntity e, Vec3 push) {
        if (Jevil.hurt(owner(), this, e, damage)) Combat.shove(e, push);
    }

    private void end(ServerLevel level, Vec3 at, Vec3 dir) {
        Net.fx(level, Fx.SUIT_HIT, at, dir, 1, owner(), suit());
        discard();
    }
}

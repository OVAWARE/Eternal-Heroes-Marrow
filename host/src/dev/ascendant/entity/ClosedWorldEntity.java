package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.crease.Crease;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * A world that goes round and comes back. The land to either side of him is rolled up until it meets overhead, so there is a
 * floor and a floor, and nobody but him gets to say which is which. In the end the one comes down on the other.
 */
public final class ClosedWorldEntity extends Domain {
    public static final float RADIUS = 27;
    public static final int OPEN_TICKS = 48, LIFE = 330, CLOSE_TICKS = 24, HALF = 46, CRUSH = LIFE - CLOSE_TICKS - 15;
    /** The strip that stays flat, to either side; what it is rolled round; and how far along it that goes on for. */
    public static final double FLAT = 13, ROUND = 10, LONG = 76;

    /** Which turn somebody last hit the ground in, so that it only counts once. */
    private final Map<LivingEntity, Integer> landed = new HashMap<>();

    public ClosedWorldEntity(EntityType<?> type, Level level) {
        super(type, level);

    }

    public static void open(ServerPlayer p) {
        ClosedWorldEntity w = new ClosedWorldEntity(ModRegistry.CLOSED_WORLD.get(), p.level());
        w.setOwner(p);
        w.setPos(ShadeEntity.floor(p, p.position(), 0.5, 24));
        w.setYRot(p.getYRot());
        p.level().addFreshEntity(w);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), ModRegistry.S_ROUND_OPEN.get(), p.getSoundSource(), 4, 1);
    }

    @Override public float size() { return RADIUS; }
    @Override public int openTicks() { return OPEN_TICKS; }
    @Override public int life() { return LIFE; }
    @Override public int closeTicks() { return CLOSE_TICKS; }

    /** It is a place from the start, and until it lets go. */
    @Override
    public float radius(float partial) {
        float k = Math.clamp(open(partial) * 5, 0, 1), c = Math.clamp((close(partial) - 0.6f) / 0.4f, 0, 1);
        return RADIUS * k * (2 - k) * (1 - c);
    }

    /** How far round the land has been rolled, 0..1. */
    public float rolled(float partial) {
        float a = open(partial), c = Math.clamp(close(partial) * 1.25f, 0, 1);
        a = a * a * (3 - 2 * a);
        c = c * c * (3 - 2 * c);
        return a * (1 - c);
    }

    /** How far down the other floor has come, 0..1. */
    public float crush(float partial) {
        float t = Math.clamp((tickCount + partial - CRUSH) / (LIFE - CLOSE_TICKS - CRUSH), 0, 1), c = close(partial);
        return t * t * t * (1 - Math.clamp(c * 2.2f, 0, 1));
    }

    /** Which floor everybody is falling towards: 1 for the one they came in on, -1 for the other. */
    public int down(float partial) {
        float t = tickCount + partial - OPEN_TICKS - 6;
        return t < 0 || t >= CRUSH - OPEN_TICKS - 14 || (int) (t / HALF) % 2 == 1 ? 1 : -1;
    }

    private int turn() { return tickCount < OPEN_TICKS + 6 ? -1 : (tickCount - OPEN_TICKS - 6) / HALF; }

    @Override
    protected void govern(ServerLevel level, ServerPlayer owner) {
        if (tickCount < OPEN_TICKS + 6) return;
        int down = down(0), was = down(-1), turn = turn();
        if (down != was) level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_ROUND_FLIP.get(), getSoundSource(), 3, down < 0 ? 1.1f : 0.9f);
        if (tickCount == CRUSH) level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_ROUND_FALL.get(), getSoundSource(), 4, 1);
        double top = getY() + ROUND * 2;
        // It's round for him as well. Further off than this, he left some other way.
        Vec3 me = owner.position().subtract(position());
        double far = me.horizontalDistance();
        if (tickCount < CRUSH && far > RADIUS - 1.5 && far < RADIUS + 5 && Math.abs(me.y) < ROUND * 2) around(level, owner, me, far, false);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS + 6, ROUND * 2 + 4, RADIUS + 6), e -> Combat.canHarm(owner, e) && !Crease.holds(e) && !ImprintEntity.holds(e))) {
            Vec3 q = e.position().subtract(position());
            double r = q.horizontalDistance();
            if (r > RADIUS + 5) continue;
            if (r > RADIUS - 1.5) {
                around(level, e, q, r, down < 0);
                continue;
            }
            Vec3 v = e.getDeltaMovement();
            if (tickCount >= CRUSH) {
                e.setDeltaMovement(v.x * 0.5, Math.min(v.y, -0.6), v.z * 0.5);
                e.syncVelocity = true;
                continue;
            }
            double room = top - e.getY() - e.getBbHeight() - 0.2;
            if (down < 0) {
                double up = room < 0.1 ? 0.08 : Math.min(Math.min(1.5, v.y + 0.20), Math.max(0.1, room));
                e.setDeltaMovement(v.x * 0.92, up, v.z * 0.92);
                e.syncVelocity = true;
                if (room < 0.7 || e.verticalCollision && !e.onGround() && v.y > 0.1) land(level, owner, e, turn, new Vec3(0, -1, 0));
            } else if (e.onGround()) {
                if (turn > 0) land(level, owner, e, turn, new Vec3(0, 1, 0));
            } else if (v.y > -1.7) {
                e.setDeltaMovement(v.x, v.y - 0.10, v.z);
                e.syncVelocity = true;
            }
            e.resetFallDistance();
        }
    }

    /** Out one side, in at the other. */
    private void around(ServerLevel level, LivingEntity e, Vec3 q, double r, boolean aloft) {
        Vec3 to = position().add(q.multiply(-1, 0, -1).scale((RADIUS - 3) / r));
        Vec3 ground = aloft ? new Vec3(to.x, e.getY(), to.z) : ShadeEntity.floor(e, new Vec3(to.x, e.getY(), to.z), 8, 24);
        Net.fx(level, Fx.WARPED, e.getBoundingBox().getCenter(), q.normalize(), 0, e);
        Crease.put(e, ground.add(0, 0.05, 0), e.getDeltaMovement());
        Net.fx(level, Fx.WARPED, ground.add(0, 1, 0), q.normalize(), 1, e);
    }

    private void land(ServerLevel level, ServerPlayer owner, LivingEntity e, int turn, Vec3 normal) {
        if (landed.getOrDefault(e, -1) == turn) return;
        landed.put(e, turn);
        Crease.hurt(owner, this, e, 9);
        Vec3 at = normal.y < 0 ? new Vec3(e.getX(), getY() + ROUND * 2, e.getZ()) : e.position();
        Net.fx(level, Fx.FELL, at, normal, 1, owner);
        level.playSound(null, at.x, at.y, at.z, ModRegistry.S_PUNCH_HEAVY.get(), getSoundSource(), 1.4f, 0.8f);
    }

    @Override
    protected void closing(ServerLevel level) {
        // Cut short, it only unrolls.
        if (crushed()) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS, ROUND * 2, RADIUS), e -> owner() != null && Combat.canHarm(owner(), e) && !Crease.holds(e) && e.position().subtract(position()).horizontalDistance() < RADIUS)) {
                Crease.hurt(owner(), this, e, 42);
                if (e.isAlive()) Combat.shove(e, new Vec3(0, 0.2, 0));
            }
        }
        Net.fx(level, Fx.WORLD_SHUT, position(), new Vec3(0, 1, 0), crushed() ? 1 : 0, this);
        level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_ROUND_CRUSH.get(), getSoundSource(), 4, 1);
    }

    private int longest;
    private boolean crushed() { return longest >= CRUSH + 10; }

    @Override
    public void tick() {
        if (tickCount < LIFE - CLOSE_TICKS - 1) longest = tickCount + 1;
        super.tick();
    }
}

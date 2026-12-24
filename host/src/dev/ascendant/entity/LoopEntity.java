package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.crease.Crease;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * A hole in the ground that comes out just above itself. Somebody falls into it, and goes on falling. As far as the server
 * is concerned they never move; where they are on the way down is the same sum for everybody, from how long it has been.
 */
public final class LoopEntity extends PowerEntity {
    public static final int OPEN = 6, LASTS = 120, SHUT = 8;
    private static final EntityDataAccessor<Integer> VICTIM = SynchedEntityData.defineId(LoopEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BORN = SynchedEntityData.defineId(LoopEntity.class, EntityDataSerializers.INT);
    /** Ticks after that at which it shuts. */
    private static final EntityDataAccessor<Integer> END = SynchedEntityData.defineId(LoopEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> HEIGHT = SynchedEntityData.defineId(LoopEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> WIDTH = SynchedEntityData.defineId(LoopEntity.class, EntityDataSerializers.FLOAT);
    private static final Map<LivingEntity, LoopEntity> HELD = new WeakHashMap<>();

    private LivingEntity victim;
    private boolean done;

    public LoopEntity(EntityType<?> type, Level level) {
        super(type, level);

    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(VICTIM, -1);
        b.define(BORN, 0);
        b.define(END, LASTS);
        b.define(HEIGHT, 6f);
        b.define(WIDTH, 1.2f);
    }

    public static boolean holds(Entity e) { return !HELD.isEmpty() && e instanceof LivingEntity l && HELD.containsKey(l); }

    public static LoopEntity of(ServerPlayer p) {
        for (LoopEntity l : HELD.values()) if (l.owner() == p && !l.done) return l;
        return null;
    }

    public int victimId() { return entityData.get(VICTIM); }
    public int end() { return entityData.get(END); }
    /** From the hole in the ground to the one above it, and how wide they are. */
    public float height() { return entityData.get(HEIGHT); }
    public float width() { return entityData.get(WIDTH); }
    public float age(float partial) { return (int) level().getGameTime() - entityData.get(BORN) + partial; }

    /** 0 shut, 1 wide open. */
    public float wide(float partial) {
        float t = age(partial), in = Math.clamp(t / OPEN, 0, 1), out = Math.clamp((t - end()) / 5, 0, 1);
        return (1 - (1 - in) * (1 - in)) * (1 - out);
    }

    /** Blocks fallen altogether so far. Faster and faster, up to a point. */
    public static float fallen(float t) {
        t = Math.max(0, t - OPEN + 2);
        float full = 26, a = 0.55f / full;
        return t < full ? a * t * t * 0.5f : a * full * full * 0.5f + (t - full) * 0.55f;
    }

    /** How far off the ground they are at the moment. */
    public float drop(float partial) {
        float t = age(partial), h = height();
        if (t >= end()) return 0;
        float d = -fallen(t);
        return d - h * Mth.floor(d / h);
    }

    public static void open(ServerPlayer by, LivingEntity e) {
        ServerLevel level = by.level();
        LoopEntity l = new LoopEntity(ModRegistry.LOOP.get(), level);
        l.setOwner(by);
        l.victim = e;
        Vec3 at = ShadeEntity.floor(e, e.position(), 0.4, 24);
        var over = Combat.clip(e, at.add(0, e.getBbHeight() * 0.9, 0), at.add(0, 7, 0));
        double room = over.getType() == HitResult.Type.MISS ? 6.2 : over.getLocation().y - at.y - 0.1;
        l.setPos(at);
        l.entityData.set(VICTIM, e.getId());
        l.entityData.set(BORN, (int) level.getGameTime());
        l.entityData.set(HEIGHT, (float) Math.clamp(Math.max(room, e.getBbHeight() + 0.6), 2.4, Math.max(6.2, e.getBbHeight() + 3)));
        l.entityData.set(WIDTH, Math.max(1.6f, e.getBbWidth() * 0.9f + 0.6f));
        HELD.put(e, l);
        e.setDeltaMovement(Vec3.ZERO);
        e.stopRiding();
        if (e instanceof ServerPlayer p) {
            HeroData d = HeroData.get(p);
            HeroServer.stopAbility(p, d, true);
            Grab.drop(p, d);
            d.absent = LASTS + 2;
            d.dirty = true;
            Crease.put(p, at, Vec3.ZERO);
        } else e.snapTo(at.x, at.y, at.z, e.getYRot(), e.getXRot());
        level.addFreshEntity(l);
        Net.fx(level, Fx.LOOPED, at, new Vec3(0, 1, 0), l.width(), by);
    }

    public void shut() {
        if (!done && age(0) < end()) entityData.set(END, Math.max(OPEN + 2, (int) age(0)));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        int t = (int) age(0);
        if (done) {
            if (t > end() + SHUT) discard();
            return;
        }
        if (victim == null || !victim.isAlive() || victim.isRemoved() || victim.level() != level || ownerGone()) {
            if (t < end()) entityData.set(END, t);
            letGo();
            return;
        }
        victim.setDeltaMovement(Vec3.ZERO);
        victim.resetFallDistance();
        if (victim instanceof ServerPlayer p && t % 10 == 0 && p.position().distanceToSqr(position()) > 0.5) Crease.put(p, position(), Vec3.ZERO);
        if (t < end()) return;
        // All of it at once.
        LivingEntity e = victim;
        letGo();
        float speed = Math.clamp((t - OPEN) / 60f, 0.1f, 1.6f);
        Crease.hurt(owner(), this, e, 8 + 16 * speed);
        if (e.isAlive()) Combat.shove(e, new Vec3(0, 0.28, 0));
        Net.fx(level, Fx.LOOP_SHUT, position(), new Vec3(0, 1, 0), 0.6f + 0.7f * speed, owner());
        level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_LOOP_SHUT.get(), getSoundSource(), 2, 1.1f - 0.15f * speed);
        if (speed > 0.8f) for (LivingEntity o : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4), o -> o != e && Combat.canHarm(owner(), o) && o.onGround())) {
            Crease.hurt(owner(), this, o, 6);
            Combat.shove(o, o.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.5).add(0, 0.35, 0));
        }
    }

    private void letGo() {
        done = true;
        if (victim == null) return;
        HELD.remove(victim);
        if (victim instanceof ServerPlayer p) {
            HeroData.get(p).absent = 0;
            HeroData.get(p).dirty = true;
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (!level().isClientSide() && victim != null && HELD.get(victim) == this) letGo();
    }
}

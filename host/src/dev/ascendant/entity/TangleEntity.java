package dev.ascendant.entity;

import dev.ascendant.core.Anchors;
import dev.ascendant.core.AscendantConfig;
import dev.ascendant.core.Combat;
import dev.ascendant.core.Fx;
import dev.ascendant.core.Grab;
import dev.ascendant.core.ModRegistry;
import dev.ascendant.net.Net;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** A web pulled tight between the ground, the trees and whatever else is standing, everyone nearby hung up in them, and Weaver bouncing about in the middle. */
public class TangleEntity extends PowerEntity {
    /** When each kick lands: a little sooner every time. */
    public static final int[] HITS = {27, 33, 38, 43, 47, 51, 54};
    public static final int HOISTED = 20, GRAB = 59, PULL = 64, LAND = 69, LIFE = 80, PINS = 11;
    public static final float RADIUS = 10.5f;
    public static final double REACH = 26;
    private static final int MOST = 20;
    private static final EntityDataAccessor<String> ROUTE = SynchedEntityData.defineId(TangleEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> TIES = SynchedEntityData.defineId(TangleEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> WHOSE = SynchedEntityData.defineId(TangleEntity.class, EntityDataSerializers.INT);

    private static final class Caught {
        final LivingEntity who;
        final ThreadEntity line;
        final Vec3 slot;
        Vec3 knock = Vec3.ZERO;
        boolean kicked;

        Caught(LivingEntity who, ThreadEntity line, Vec3 slot) {
            this.who = who;
            this.line = line;
            this.slot = slot;
        }
    }

    private final List<Caught> caught = new ArrayList<>();

    public TangleEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(ROUTE, "{}").define(TIES, "{}").define(WHOSE, -1); }

    @Override
    public void setOwner(net.minecraft.server.level.ServerPlayer owner) {
        super.setOwner(owner);
        entityData.set(WHOSE, owner.getId());
    }

    public boolean ownedBy(net.minecraft.world.entity.Entity e) { return entityData.get(WHOSE) == e.getId(); }

    // ------------------------------------------------------------------ where everything is; the same on both sides

    public void tie(Vec3[] anchors) { entityData.set(TIES, Anchors.write(new CompoundTag(), position(), anchors).toString()); }
    /** The block corner {@code i} is tied to, from the middle, or null if there was none in reach. */
    public Vec3 tied(int i) { return Anchors.read(dev.ascendant.core.Anchors.decode(entityData.get(TIES)), i); }

    public static Vec3[] corners() {
        Vec3[] all = new Vec3[PINS];
        Arrays.setAll(all, TangleEntity::pin);
        return all;
    }

    /** One corner of the web, where the lines across it are knotted to the one that holds it. */
    public static Vec3 pin(int i) {
        double a = i * Math.PI * 2 / PINS + 0.5 * Math.sin(i * 7.3), r = RADIUS * (0.86 + 0.14 * Math.sin(i * 4.1));
        return new Vec3(Math.cos(a) * r, (i * 5 % PINS) / (PINS - 1.0) * 9 - 3.2, Math.sin(a) * r);
    }

    private LivingEntity target(int i) {
        int[] r = dev.ascendant.core.Anchors.decode(entityData.get(ROUTE)).getIntArray("r").orElseGet(() -> new int[0]);
        return i < r.length && level().getEntity(r[i]) instanceof LivingEntity l && l.isAlive() ? l : null;
    }

    /** Where he touches on bounce {@code i}: somebody, or failing that a thread. */
    private Vec3 middle(int i, float partial) {
        LivingEntity e = target(i);
        if (e != null) return e.getPosition(partial).add(0, e.getBbHeight() * 0.5, 0);
        double a = i * 2.4 + 0.7;
        return position().add(Math.cos(a) * 6, 1.6 * Math.sin(a * 1.7), Math.sin(a) * 6);
    }

    /** The way out and round between one bounce and the next. The shorter the hop, the wider he has to go. */
    private Vec3 bend(Vec3 a, Vec3 b, int i) {
        double wide = Math.max(8.5 - a.distanceTo(b) * 0.7, 1.4), turn = i * 2.4;
        return a.add(b).scale(0.5).add(Math.cos(turn) * wide, 1.2, Math.sin(turn) * wide);
    }

    private Vec3 touch(int i, float partial) {
        if (i < 0) return position();
        Vec3 b = middle(i, partial), in = b.subtract(bend(i == 0 ? position() : middle(i - 1, partial), b, i));
        LivingEntity e = target(i);
        return b.subtract(in.normalize().scale(e == null ? 0.3 : e.getBbWidth() * 0.5 + 0.75));
    }

    /** Where the middle of Weaver ought to be {@code t} ticks in, up to {@link #PULL}. */
    public Vec3 path(float t, float partial) {
        int last = HITS.length - 1, start = HITS[0] - 5;
        if (t <= start) return position();
        if (t >= HITS[last]) {
            Vec3 a = touch(last, partial), b = position().add(0, 2.2, 0);
            float u = Math.clamp((t - HITS[last]) / (GRAB - HITS[last]), 0, 1);
            return a.lerp(b, u * (2 - u));
        }
        int i = 0;
        while (HITS[i] < t) i++;
        int from = i == 0 ? start : HITS[i - 1];
        Vec3 a = touch(i - 1, partial), b = touch(i, partial), c = bend(i == 0 ? position() : middle(i - 1, partial), middle(i, partial), i);
        double u = (t - from) / (HITS[i] - from), v = 1 - u;
        return a.scale(v * v).add(c.scale(2 * u * v)).add(b.scale(u * u));
    }

    /** Ticks since the last kick landed, or a lot. */
    public static float sinceHit(float t) {
        float since = 99;
        for (int h : HITS) if (t >= h) since = t - h;
        return since;
    }

    // ------------------------------------------------------------------ what happens

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || tickCount > LIFE) {
            discard();
            return;
        }
        if (tickCount == 2) gather(level);
        if (tickCount > 3 && tickCount < PULL) for (Caught c : caught) lift(c);
        for (int i = 0; i < HITS.length; i++) if (tickCount == HITS[i]) kick(level, i);
        if (tickCount == PULL) pull(level);
        if (tickCount == LAND) land(level);
    }

    private void gather(ServerLevel level) {
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, new AABB(owner().position(), owner().position()).inflate(REACH, 16, REACH), e -> Combat.canHarm(owner(), e) && e.distanceTo(owner()) < REACH);
        near.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(owner())));
        int n = Math.min(MOST, near.size());
        for (int i = 0; i < n; i++) {
            LivingEntity e = near.get(i);
            // Sunflower spacing: as even as it gets for any number, and each one is most of the way across from the last.
            double a = i * 2.39996, r = 3.6 + 5.4 * Math.sqrt((i + 0.5) / Math.max(7, n));
            boolean light = Grab.grabbable(owner(), e) || e instanceof Player;
            caught.add(new Caught(e, ThreadEntity.hoist(owner(), this, e, PULL), light ? position().add(Math.cos(a) * r, (i * 2 % 5 - 2) * 1.05, Math.sin(a) * r) : null));
        }
        if (n == 0) return;
        CompoundTag tag = new CompoundTag();
        int[] route = new int[HITS.length];
        Arrays.setAll(route, i -> caught.get(i % n).who.getId());
        tag.putIntArray("r", route);
        entityData.set(ROUTE, tag.toString());
    }

    private void lift(Caught c) {
        LivingEntity e = c.who;
        if (!e.isAlive() || c.slot == null) return;
        float k = Math.clamp((tickCount - 3) / (float) (HOISTED - 3), 0, 1);
        Vec3 d = c.slot.subtract(e.getBoundingBox().getCenter()).scale(0.05 + 0.24 * k * k);
        if (d.length() > 1.6) d = d.normalize().scale(1.6);
        d = d.add(c.knock);
        c.knock = c.knock.scale(0.62);
        e.setDeltaMovement(d);
        e.resetFallDistance();
        e.needsSync = true;
        if (e instanceof Player) e.syncVelocity = true;
        else e.move(MoverType.SELF, d.scale(0.35));
    }

    private void kick(ServerLevel level, int i) {
        LivingEntity e = target(i);
        if (e == null) return;
        Vec3 mid = e.getBoundingBox().getCenter(), dir = mid.subtract(owner().getBoundingBox().getCenter());
        dir = dir.lengthSqr() < 1e-4 ? new Vec3(0, 1, 0) : dir.normalize();
        for (Caught c : caught) if (c.who == e) {
            hurt(e, c.kicked ? 1 : 6);
            c.kicked = true;
            c.knock = dir.scale(0.85);
        }
        Net.fx(level, Fx.STRING_KICK, mid, dir, 1 + 0.08f * i, owner());
        level.playSound(null, e.blockPosition(), ModRegistry.S_PUNCH_HEAVY.get(), getSoundSource(), 1.4f, 0.95f + 0.06f * i);
        level.playSound(null, e.blockPosition(), ModRegistry.S_THREAD_SNAP.get(), getSoundSource(), 1.1f, 0.8f + 0.11f * i);
    }

    private void hurt(LivingEntity e, float damage) {
        e.setInvulnerableTime(0);
        e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(this, owner(), Combat.THREAD), AscendantConfig.damage(damage));
    }

    private void pull(ServerLevel level) {
        for (Caught c : caught) {
            c.line.letGo();
            if (!c.who.isAlive()) continue;
            Vec3 in = position().subtract(c.who.position()).multiply(1, 0, 1);
            Combat.spike(owner(), c.who, in.scale(0.02).add(0, c.slot == null ? 0 : -2.6, 0));
        }
        Net.fx(level, Fx.STRING_PULL, position(), new Vec3(0, -1, 0), RADIUS, owner());
        level.playSound(null, blockPosition(), ModRegistry.S_STRUNG_PULL.get(), getSoundSource(), 5, 1);
    }

    private void land(ServerLevel level) {
        for (Caught c : caught) if (c.who.isAlive()) hurt(c.who, 24);
        Vec3 ground = Combat.clip(owner(), position(), position().add(0, -30, 0)).getLocation();
        Net.fx(level, Fx.HERO_LANDING, ground, new Vec3(0, 1, 0), 0.9f, owner());
        Net.fx(level, Fx.STRING_LAND, ground, new Vec3(0, 1, 0), RADIUS, owner());
    }
}

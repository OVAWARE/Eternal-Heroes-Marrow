package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Somebody's shadow, burned into the ground, with them in it. While it lasts they can't be seen, touched or do anything about
 * it. It ends with them being thrown back out, or, if they had little enough left in them, with nothing but the mark.
 */
public final class ImprintEntity extends PowerEntity {
    /** Ticks they take to go down, and to come back up. */
    public static final int FALL = 7, RISE = 6;
    /** How long a mark lasts that nobody is coming back from, and how long any of them take to go. */
    public static final int STAIN = 700, FADE = 60;

    private static final EntityDataAccessor<Integer> VICTIM = SynchedEntityData.defineId(ImprintEntity.class, EntityDataSerializers.INT);
    /** Game time it began, so that everybody agrees how far along it is, and how long after that it lets go. */
    private static final EntityDataAccessor<Integer> BORN = SynchedEntityData.defineId(ImprintEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LASTS = SynchedEntityData.defineId(ImprintEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GONE = SynchedEntityData.defineId(ImprintEntity.class, EntityDataSerializers.BOOLEAN);
    private static final Map<LivingEntity, ImprintEntity> HELD = new WeakHashMap<>();

    private LivingEntity victim;
    private boolean done;
    /** Hurting them itself, which is the one thing that can. */
    private static boolean itself;

    public ImprintEntity(EntityType<?> type, Level level) {
        super(type, level);

    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(VICTIM, -1);
        b.define(BORN, 0);
        b.define(LASTS, 0);
        b.define(GONE, false);
    }

    public static boolean holds(Entity e) { return !HELD.isEmpty() && e instanceof LivingEntity l && HELD.containsKey(l); }
    /** Whether a blow should pass straight through somebody because there is nobody there. */
    public static boolean shelters(Entity e) { return !itself && holds(e); }

    public int victimId() { return entityData.get(VICTIM); }
    public int lasts() { return entityData.get(LASTS); }
    /** Whether they are never coming back out. */
    public boolean gone() { return entityData.get(GONE); }
    public float age(float partial) { return (int) level().getGameTime() - entityData.get(BORN) + partial; }

    /** @param away the way the shadow falls */
    public static void burn(ServerPlayer by, LivingEntity e, Vec3 away, int ticks, boolean gone) {
        ServerLevel level = by.level();
        ImprintEntity i = new ImprintEntity(ModRegistry.IMPRINT.get(), level);
        i.setOwner(by);
        i.victim = e;
        Vec3 at = ShadeEntity.floor(e, e.position(), 0.4, 32);
        i.setPos(at);
        i.setYRot(ShadeEntity.yaw(away));
        i.entityData.set(VICTIM, e.getId());
        i.entityData.set(BORN, (int) level.getGameTime());
        i.entityData.set(LASTS, ticks);
        i.entityData.set(GONE, gone);
        HELD.put(e, i);
        e.setDeltaMovement(Vec3.ZERO);
        e.stopRiding();
        if (e instanceof ServerPlayer p) {
            HeroData d = HeroData.get(p);
            HeroServer.stopAbility(p, d, true);
            Grab.drop(p, d);
            d.absent = ticks;
            d.dirty = true;
        } else e.snapTo(at.x, at.y, at.z, e.getYRot(), e.getXRot());
        level.addFreshEntity(i);
        Net.fx(level, Fx.IMPRINT, e.position(), away, e.getBbHeight(), by);
    }

    /** Everybody out, now. */
    public static void release(ServerPlayer by) {
        for (ImprintEntity i : java.util.List.copyOf(HELD.values())) if (i.owner() == by && !i.gone()) i.entityData.set(LASTS, (int) i.age(0));
    }

    private boolean hurt(float damage) {
        itself = true;
        try {
            victim.setInvulnerableTime(0);
            return victim.hurtServer((net.minecraft.server.level.ServerLevel) victim.level(), Combat.source(this, owner() == null ? this : owner(), Combat.UMBRA), AscendantConfig.damage(damage));
        } finally {
            itself = false;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        int t = (int) age(0);
        if (gone()) {
            if (t == FALL && victim != null && victim.isAlive()) take(level);
            if (t >= STAIN || t < 0) discard();
            return;
        }
        if (done) {
            if (t > lasts() + FADE) discard();
            return;
        }
        if (victim == null || !victim.isAlive() || victim.isRemoved() || victim.level() != level) {
            letGo();
            return;
        }
        if (victim instanceof ServerPlayer p) {
            p.setDeltaMovement(Vec3.ZERO);
            if (t % 10 == 0 && p.position().distanceToSqr(position()) > 4) p.connection.teleport(getX(), getY(), getZ(), p.getYRot(), p.getXRot());
        }
        if (t >= lasts()) {
            LivingEntity e = victim;
            letGo();
            if (hurt(12) && e.isAlive()) {
                Vec3 f = Vec3.directionFromRotation(0, getYRot());
                Combat.shove(e, f.scale(0.35).add(0, 0.55, 0));
            }
            Net.fx(level, Fx.IMPRINT_OUT, position(), Vec3.directionFromRotation(0, getYRot()), e.getBbHeight(), owner());
            level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_IMPRINT_OUT.get(), getSoundSource(), 1.1f, 1);
        } else if (t > FALL && t % 20 == 0 && !(victim instanceof ServerPlayer)) hurt(1.5f);
    }

    /** They drop what they were carrying, and that is all of them there is. */
    private void take(ServerLevel level) {
        LivingEntity e = victim;
        hurt(e.getHealth() * 4 + 40);
        if (e.isAlive()) {
            // Something saved them.
            entityData.set(GONE, false);
            entityData.set(LASTS, FALL + 30);
            return;
        }
        HELD.remove(e);
        e.remove(RemovalReason.KILLED);
        Net.fx(level, Fx.IMPRINT_OUT, position(), Vec3.ZERO, 0, owner());
    }

    private void letGo() {
        done = true;
        if (victim == null) return;
        HELD.remove(victim);
        if (victim instanceof ServerPlayer p) {
            HeroData.get(p).absent = 0;
            HeroData.get(p).dirty = true;
        }
        if (age(0) < lasts()) entityData.set(LASTS, (int) age(0));
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (!level().isClientSide() && victim != null && HELD.get(victim) == this) letGo();
    }
}

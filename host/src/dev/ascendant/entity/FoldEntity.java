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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** A strip of land standing up on its edge, so that he can step over what used to be the far end of it. */
public final class FoldEntity extends PowerEntity {
    /** Up, held, stepped across, and down again. */
    public static final int UP = 13, STEP = 15, DOWN = 18, FLAT = 32;
    /** As steep as it gets. */
    public static final float STEEP = 1.50f;
    private static final EntityDataAccessor<org.joml.Vector3fc> FAR = SynchedEntityData.defineId(FoldEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> WHO = SynchedEntityData.defineId(FoldEntity.class, EntityDataSerializers.INT);

    private final Set<LivingEntity> caught = new HashSet<>();

    public FoldEntity(EntityType<?> type, Level level) {
        super(type, level);

    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(FAR, new org.joml.Vector3f(1, 0, 0));
        b.define(WHO, -1);
    }

    public static void open(ServerPlayer by, Vec3 to) {
        FoldEntity f = new FoldEntity(ModRegistry.FOLD.get(), by.level());
        f.setOwner(by);
        f.setPos(by.position());
        f.entityData.set(FAR, to.subtract(by.position()).toVector3f());
        f.entityData.set(WHO, by.getId());
        by.level().addFreshEntity(f);
    }

    public Vec3 to() { return position().add(new Vec3(entityData.get(FAR))); }
    public Vec3 along() { return to().subtract(position()).multiply(1, 0, 1).normalize(); }
    public double length() { return to().subtract(position()).horizontalDistance(); }
    public int who() { return entityData.get(WHO); }
    public boolean stepped(float partial) { return tickCount + partial >= STEP; }

    /** How steep it is just now, 0..1. */
    public float steep(float partial) {
        float t = tickCount + partial, a = Math.clamp(t / UP, 0, 1), b = Math.clamp((t - DOWN) / (FLAT - DOWN), 0, 1);
        a = a * a * (3 - 2 * a);
        b = b * b * (3 - 2 * b);
        return a * (1 - b);
    }

    private boolean within(Vec3 p) {
        Vec3 q = p.subtract(position()), f = along();
        double s = q.dot(f), u = Math.abs(q.dot(new Vec3(-f.z, 0, f.x)));
        return s > 1 && s < length() - 0.6 && u < Crease.FOLD_WIDE;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || tickCount > FLAT + 6) {
            discard();
            return;
        }
        Vec3 f = along(), mid = position().add(to()).scale(0.5);
        if (tickCount < STEP) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), to()).inflate(Crease.FOLD_WIDE + 1, 9, Crease.FOLD_WIDE + 1), e -> Combat.canHarm(owner(), e) && within(e.position()) && !Crease.holds(e))) {
                caught.add(e);
                // The ground they are on is going somewhere; they had better go with it.
                if (!(e instanceof ServerPlayer)) e.setDeltaMovement(e.getDeltaMovement().scale(0.2));
            }
        }
        if (tickCount == STEP) {
            ServerPlayer p = owner();
            Crease.put(p, to().add(0, 0.02, 0), Vec3.ZERO);
            int hit = 0;
            for (LivingEntity e : caught) {
                if (!e.isAlive() || e.level() != level || !Crease.hurt(p, this, e, 17)) continue;
                hit++;
                Vec3 in = mid.subtract(e.position()).multiply(1, 0, 1);
                Combat.launch(p, e, in.scale(0.05).add(0, 0.62, 0));
            }
            Net.fx(level, Fx.FOLDED, position().add(to()).scale(0.5), f.scale(length()), 1, p, hit);
            level.playSound(null, mid.x, mid.y, mid.z, ModRegistry.S_FOLD_SNAP.get(), getSoundSource(), 2.6f, 1);
        }
    }
}

package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.caldera.Caldera;
import dev.ascendant.hero.caldera.CalderaAbilities;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/** A fly with a coal for a body. Goes off when it gets there. */
public class EmberBug extends PowerEntity {
    private static final EntityDataAccessor<Integer> INDEX = SynchedEntityData.defineId(EmberBug.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> OFF = SynchedEntityData.defineId(EmberBug.class, EntityDataSerializers.BOOLEAN);

    private LivingEntity target;
    private int since, wait;

    public EmberBug(EntityType<?> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(INDEX, 0);
        b.define(OFF, false);
    }

    public int index() { return entityData.get(INDEX); }
    public boolean off() { return entityData.get(OFF); }

    public static void hatch(ServerPlayer by, int i) {
        EmberBug b = new EmberBug(ModRegistry.EMBER.get(), by.level());
        b.setOwner(by);
        b.entityData.set(INDEX, i);
        b.setPos(by.getEyePosition().add(0, 0.5, 0));
        by.level().addFreshEntity(b);
    }

    public static List<EmberBug> waiting(ServerPlayer p) {
        List<EmberBug> l = p.level().getEntitiesOfClass(EmberBug.class, p.getBoundingBox().inflate(12), b -> b.owner() == p && !b.off() && !b.isRemoved());
        l.sort(Comparator.comparingInt(EmberBug::index));
        return l;
    }

    public void go(LivingEntity at, int wait) {
        entityData.set(OFF, true);
        target = at;
        this.wait = wait;
        since = tickCount;
        setDeltaMovement(getDeltaMovement().add(owner().getLookAngle().scale(0.4)));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        ServerPlayer by = owner();
        if (ownerGone() || tickCount > 220 || off() && tickCount - since > 70) {
            if (!ownerGone()) pop(level, null);
            discard();
            return;
        }
        double t = tickCount + index() * 7.3;
        Vec3 v = getDeltaMovement();
        if (!off() || tickCount - since < wait) {
            if (!off() && !HeroData.get(by).isActive(CalderaAbilities.EMBERS) && tickCount > 3) {
                go(null, 0);
                return;
            }
            // Round his head, never quite the same way twice.
            double a = t * 0.19 + index() * 2.4, r = 1.3 + 0.5 * Math.sin(t * 0.13);
            Vec3 to = by.getEyePosition().add(Math.cos(a) * r, 0.5 + 0.5 * Math.sin(t * 0.23), Math.sin(a) * r);
            v = v.scale(0.6).add(to.subtract(position()).scale(0.18));
        } else {
            Vec3 to = target != null && target.isAlive() ? target.getBoundingBox().getCenter().subtract(position()).normalize() : by.getLookAngle();
            double k = Math.min(1, (tickCount - since - wait) / 14.0);
            Vec3 stray = new Vec3(Math.sin(t * 0.61), Math.cos(t * 0.47), Math.sin(t * 0.39 + 2)).scale(0.13 * (1 - 0.7 * k));
            v = v.scale(0.80).add(to.scale(0.10 + 0.14 * k)).add(stray);
        }
        setDeltaMovement(v);
        if (off() && v.lengthSqr() > 1.0e-4) {
            HitResult hit = Combat.ray(this, position(), v.normalize(), v.length(), 0.35, e -> e instanceof LivingEntity && Combat.canHarm(by, e));
            if (hit.getType() != HitResult.Type.MISS) {
                setPos(hit.getLocation());
                pop(level, hit instanceof net.minecraft.world.phys.EntityHitResult h && h.getEntity() instanceof LivingEntity e ? e : null);
                discard();
                return;
            }
        }
        setPos(position().add(v));
    }

    private void pop(ServerLevel level, LivingEntity struck) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.5), e -> Combat.canHarm(owner(), e)))
            if (Caldera.hurt(owner(), this, e, e == struck ? 4 : 2, 60)) Combat.shove(e, e.position().subtract(position()).normalize().scale(0.12).add(0, 0.14, 0));
        Net.fx(level, Fx.EMBER_POP, position(), new Vec3(0, 1, 0), 1, owner());
        level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_EMBER_POP.get(), getSoundSource(), 0.8f, 0.9f + random.nextFloat() * 0.3f);
    }
}

package dev.ascendant.entity;

import dev.ascendant.core.AscendantConfig;
import dev.ascendant.core.Combat;
import dev.ascendant.core.Fx;
import dev.ascendant.core.ModRegistry;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Swords circling somebody, all pointed at them. When they turn red, they go, one after another. */
public class SwordRing extends PowerEntity {
    public static final int COUNT = 8, GAP = 2, CROSS = 5, HOLD = 90;
    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(SwordRing.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FIRE = SynchedEntityData.defineId(SwordRing.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> TIGHT = SynchedEntityData.defineId(SwordRing.class, EntityDataSerializers.BOOLEAN);

    private float radius = 7, radiusO = 7, squeeze;

    public SwordRing(EntityType<?> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(TARGET, -1);
        b.define(FIRE, -1);
        b.define(TIGHT, false);
    }

    public void follow(LivingEntity e) { entityData.set(TARGET, e.getId()); }
    public void tighten(boolean on) { entityData.set(TIGHT, on); }
    public boolean fired() { return entityData.get(FIRE) >= 0; }
    public int fireAt() { return entityData.get(FIRE); }

    public void fire() {
        if (fired()) return;
        entityData.set(FIRE, tickCount + 5);
        level().playSound(null, blockPosition(), ModRegistry.S_SWORD_LOCK.get(), getSoundSource(), 1.3f, 1);
    }

    private Vec3 dir(int i, float t) {
        float a = i * Mth.TWO_PI / COUNT + t * 0.085f, lift = 0.42f * Mth.sin(i * 2.4f + 0.6f) + 0.16f;
        return new Vec3(Mth.cos(a), lift, Mth.sin(a)).normalize();
    }

    /** 0 still waiting; up to 1 as it goes through; past that it is on its way out. */
    public float flight(int i, float t) { return fired() ? Math.max(0, (t - fireAt() - i * GAP) / CROSS) : 0; }

    /** Where sword {@code i} is relative to the middle of the ring. It always points along minus {@link #aim}. */
    public Vec3 offset(int i, float t, float partial) {
        float k = flight(i, t), r = Mth.lerp(partial, radiusO, radius);
        return aim(i, t).scale(r * (1 - 2.4 * k) + (k <= 0 && fired() ? 0.8 * Math.clamp((t - fireAt() + 5) / 5, 0, 1) : 0));
    }

    public Vec3 aim(int i, float t) { return dir(i, fired() ? Math.min(t, fireAt() + i * GAP) : t); }

    @Override
    public void tick() {
        super.tick();
        LivingEntity target = level().getEntity(entityData.get(TARGET)) instanceof LivingEntity e && e.isAlive() ? e : null;
        if (target != null) setPos(target.getBoundingBox().getCenter());
        radiusO = radius;
        float body = target == null ? 0 : Math.max(target.getBbWidth(), target.getBbHeight()) * 0.4f;
        radius += ((entityData.get(TIGHT) ? 1.7f : 3.4f) + body - radius) * 0.22f;
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone()) {
            discard();
            return;
        }
        if (!fired()) {
            if (tickCount > HOLD) fire();
            // Squeezed, there is nowhere left to step.
            if (entityData.get(TIGHT)) {
                squeeze = Math.min(1, squeeze + 0.05f);
                if (target != null && Combat.canHarm(owner(), target)) {
                    target.setDeltaMovement(target.getDeltaMovement().multiply(0.35, 0.6, 0.35));
                    target.syncVelocity = true;
                }
            }
            return;
        }
        int since = tickCount - fireAt();
        if (since > COUNT * GAP + CROSS * 2) discard();
        for (int i = 0; i < COUNT; i++) {
            if (since == i * GAP) level.playSound(null, blockPosition(), ModRegistry.S_SWORD_FIRE.get(), getSoundSource(), 0.9f, 0.9f + 0.04f * i);
            if (since != i * GAP + 2) continue;
            Vec3 d = aim(i, tickCount).scale(-1);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(1.3), e -> Combat.canHarm(owner(), e))) {
                e.setInvulnerableTime(0);
                if (e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(this, owner(), Combat.SWORD), AscendantConfig.damage(4 * (1 + 0.6f * squeeze)))) Combat.shove(e, d.scale(0.10).add(0, 0.05, 0));
                Net.fx(level, Fx.SWORD_HIT, e.getBoundingBox().getCenter(), d, 1, owner());
            }
        }
    }
}

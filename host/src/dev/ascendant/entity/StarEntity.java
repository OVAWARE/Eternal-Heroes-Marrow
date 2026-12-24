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

/** Drifts out, grows, stops, comes back the way it went, turns red, and breaks. */
public class StarEntity extends PowerEntity {
    public static final int STOP = 20, RED = 32, BURST = 44;
    private static final EntityDataAccessor<Integer> LIT = SynchedEntityData.defineId(StarEntity.class, EntityDataSerializers.INT);

    private Vec3 out = Vec3.ZERO;
    private int burstAt = BURST;

    public StarEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(LIT, RED); }

    public void send(Vec3 velocity) {
        out = velocity;
        setDeltaMovement(velocity);
    }

    /** Break now, or as good as: each one a beat after the last. */
    public void hurry(int delay) {
        if (burstAt <= tickCount + delay + 3) return;
        burstAt = tickCount + delay + 3;
        entityData.set(LIT, Math.min(entityData.get(LIT), tickCount));
    }

    /** Swings it toward somewhere else. */
    public void steer(Vec3 to) {
        Vec3 d = to.subtract(position());
        if (d.length() > 0.5) setDeltaMovement(getDeltaMovement().lerp(d.normalize().scale(Math.min(0.8, d.length() * 0.2)), 0.25));
    }

    public float red(float partial) { return Math.clamp((tickCount + partial - entityData.get(LIT)) / 4, 0, 1); }

    public float size(float partial) {
        float t = tickCount + partial, grow = Math.clamp(t / STOP, 0, 1);
        return 0.34f + 0.72f * grow * (2 - grow) + red(partial) * (0.16f + 0.10f * Mth.sin(t * 1.9f));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone()) {
            discard();
            return;
        }
        Vec3 v = getDeltaMovement();
        v = tickCount < STOP ? v.scale(0.90) : tickCount < RED ? v.lerp(out.scale(-0.16), 0.12) : v.scale(0.9);
        setDeltaMovement(v);
        boolean wall = Combat.clip(this, position(), position().add(v)).getType() != net.minecraft.world.phys.HitResult.Type.MISS;
        if (wall) setDeltaMovement(v.scale(-0.2));
        else setPos(position().add(v));
        boolean touched = !level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(size(0) * 0.7), e -> Combat.canHarm(owner(), e)).isEmpty();
        if (tickCount == entityData.get(LIT)) level.playSound(null, blockPosition(), ModRegistry.S_SWORD_LOCK.get(), getSoundSource(), 0.7f, 1.4f);
        if (tickCount >= burstAt || touched && tickCount > 3) burst(level);
    }

    private void burst(ServerLevel level) {
        Vec3 at = position();
        LivingEntity nearest = null;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(12), e -> Combat.canHarm(owner(), e))) {
            double d = e.getBoundingBox().getCenter().distanceTo(at);
            if (d < 3.2 + e.getBbWidth() * 0.5) {
                e.setInvulnerableTime(0);
                e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(this, owner(), Combat.STAR), AscendantConfig.damage((float) (9 - d)));
                Combat.shove(e, e.getBoundingBox().getCenter().subtract(at).normalize().scale(0.45).add(0, 0.25, 0));
            }
            if (nearest == null || d < nearest.getBoundingBox().getCenter().distanceTo(at)) nearest = e;
        }
        // Six points, six shards, and the first of them knows where it's going.
        Vec3 first = nearest == null ? new Vec3(random.nextGaussian(), 0.1, random.nextGaussian()).normalize() : nearest.getBoundingBox().getCenter().subtract(at).normalize();
        Vec3 side = first.cross(new Vec3(0, 1, 0)).lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : first.cross(new Vec3(0, 1, 0)).normalize();
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            ShardShot.fire(owner(), at, first.scale(Math.cos(a)).add(side.scale(Math.sin(a))).scale(0.95), true);
        }
        Net.fx(level, Fx.STAR_BURST, at, first, size(0), owner());
        level.playSound(null, blockPosition(), ModRegistry.S_STAR_BURST.get(), getSoundSource(), 1.3f, 0.92f + random.nextFloat() * 0.2f);
        discard();
    }
}

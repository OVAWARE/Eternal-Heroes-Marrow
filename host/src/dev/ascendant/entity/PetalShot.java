package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.flowery.Flowery;
import dev.ascendant.hero.flowery.Friend;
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

/** Small things the friends throw: Blue's flowers, Yellow's shots, and the butterflies those turn into. */
public class PetalShot extends PowerEntity {
    public static final int FLOWER = 0, SHOT = 1, BUTTERFLY = 2;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(PetalShot.class, EntityDataSerializers.INT);

    private LivingEntity target;

    public PetalShot(EntityType<?> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(KIND, 0); }

    public int kind() { return entityData.get(KIND); }

    public static void fire(ServerPlayer by, int kind, Vec3 from, Vec3 velocity, LivingEntity target) {
        PetalShot s = new PetalShot(ModRegistry.SHOT.get(), by.level());
        s.setOwner(by);
        s.entityData.set(KIND, kind);
        s.target = target;
        s.setPos(from);
        s.setDeltaMovement(velocity);
        by.level().addFreshEntity(s);
    }

    public static void butterflies(ServerPlayer by, Vec3 at, int count) {
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2 * i / count + by.getRandom().nextDouble();
            fire(by, BUTTERFLY, at.add(Math.cos(a) * 0.4, 0.5, Math.sin(a) * 0.4), new Vec3(Math.cos(a) * 0.35, 0.28, Math.sin(a) * 0.35), null);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        int kind = kind();
        if (ownerGone() || tickCount > (kind == BUTTERFLY ? 90 : 50)) {
            discard();
            return;
        }
        Vec3 v = getDeltaMovement();
        if (kind == BUTTERFLY) {
            if (target == null || !target.isAlive()) {
                target = null;
                if (tickCount % 5 == 0) {
                    double best = 12 * 12;
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(12), e -> Combat.canHarm(owner(), e))) {
                        double d = e.distanceToSqr(this);
                        if (d < best) {
                            best = d;
                            target = e;
                        }
                    }
                }
            }
            Vec3 want = target == null || tickCount < 12 ? new Vec3(0, 0.02, 0) : target.getBoundingBox().getCenter().subtract(position()).normalize().scale(0.55);
            v = v.lerp(want, 0.12).add((random.nextDouble() - 0.5) * 0.10, Math.sin(tickCount * 0.9 + getId()) * 0.05, (random.nextDouble() - 0.5) * 0.10);
        } else if (target != null && target.isAlive()) {
            Vec3 to = target.getBoundingBox().getCenter().subtract(position());
            v = v.lerp(to.normalize().scale(kind == SHOT ? 1.7 : 0.95), kind == SHOT ? 0.3 : Math.min(0.5, 0.06 + tickCount * 0.02));
        } else if (kind == FLOWER) v = v.add(0, -0.035, 0);
        setDeltaMovement(v);
        HitResult hit = Combat.ray(this, position(), v.normalize(), v.length(), 0.35, e -> Combat.canHarm(owner(), e));
        boolean struck = hit instanceof EntityHitResult;
        if (hit.getType() == HitResult.Type.MISS || !struck && kind == BUTTERFLY) {
            setPos(position().add(!struck && hit.getType() != HitResult.Type.MISS ? v.scale(-0.5) : v));
            return;
        }
        Vec3 at = hit.getLocation();
        if (struck && ((EntityHitResult) hit).getEntity() instanceof LivingEntity e) {
            Flowery.hurt(owner(), this, e, kind == FLOWER ? 4 : kind == SHOT ? 5 : 1.5f);
            if (kind != BUTTERFLY) Combat.shove(e, v.normalize().scale(0.2).add(0, kind == FLOWER ? 0.3 : 0.16, 0));
        }
        if (kind == SHOT) butterflies(owner(), at.subtract(v.normalize().scale(0.3)), 3);
        Net.fx(level, Fx.SHOT_HIT, at, v.normalize(), kind == BUTTERFLY ? 0.45f : 1, owner(), (kind == FLOWER ? Friend.BLUE : Friend.YELLOW).ordinal());
        level.playSound(null, at.x, at.y, at.z, ModRegistry.S_JARONA_HIT.get(), owner().getSoundSource(), kind == BUTTERFLY ? 0.35f : 0.7f, kind == BUTTERFLY ? 1.8f : 1.3f);
        discard();
    }

    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 96 * 96; }
}

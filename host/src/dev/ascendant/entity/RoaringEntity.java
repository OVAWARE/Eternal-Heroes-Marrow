package dev.ascendant.entity;

import dev.ascendant.core.AscendantConfig;
import dev.ascendant.core.Combat;
import dev.ascendant.core.Destruction;
import dev.ascendant.core.Fx;
import dev.ascendant.core.ModRegistry;
import dev.ascendant.net.Net;
import net.minecraft.core.BlockPos;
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

/** The Roaring: a dark fountain. Everything falls toward it and goes up with it, stars first, until one cut ends it. */
public class RoaringEntity extends PowerEntity {
    public static final int CUT = 74, LIFE = 92;
    public static final double RANGE = 34;
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(RoaringEntity.class, EntityDataSerializers.INT);

    public RoaringEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(OWNER, -1); }

    @Override
    public void setOwner(ServerPlayer owner) {
        super.setOwner(owner);
        entityData.set(OWNER, owner.getId());
    }

    public int ownerId() { return entityData.get(OWNER); }

    /** 0..1: how much of the sky is gone. */
    public float night(float partial) {
        float t = tickCount + partial;
        return Math.min(Math.clamp(t / 14, 0, 1), Math.clamp((LIFE - t) / 12, 0, 1));
    }

    /** Tilt of the last cut. */
    public Vec3 normal() {
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.cos(yaw) * 0.2, 1, -Mth.sin(yaw) * 0.2).normalize();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || tickCount > LIFE) {
            discard();
            return;
        }
        if (tickCount == CUT) {
            cut(level);
            return;
        }
        if (tickCount > CUT) return;
        float k = tickCount / (float) CUT;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(RANGE), e -> Combat.canHarm(owner(), e))) {
            Vec3 to = position().subtract(e.getBoundingBox().getCenter());
            double dist = to.length();
            if (dist > RANGE) continue;
            // Dragged along the ground until they reach it, then carried up and round.
            Vec3 flat = to.multiply(1, 0, 1);
            double out = flat.length();
            Vec3 in = out < 0.1 ? new Vec3(1, 0, 0) : flat.scale(1 / out), round = new Vec3(-in.z, 0, in.x);
            boolean caught = out < 5.5;
            double lift = caught ? Math.clamp((3.5 + e.getId() % 5 * 1.6 + to.y) * 0.12, -0.3, 0.45) : 0.05;
            Vec3 want = in.scale(Math.clamp((out - 3.6) * 0.09, -0.3, 0.6)).add(round.scale(caught ? 0.34 + 0.2 * k : 0.14)).add(0, lift, 0);
            e.setDeltaMovement(e.getDeltaMovement().lerp(want, 0.18 + 0.2 * k));
            e.resetFallDistance();
            e.syncVelocity = true;
            if (tickCount % 8 == 0) {
                e.setInvulnerableTime(0);
                e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(this, owner(), Combat.ROARING), AscendantConfig.damage(1.5f));
            }
        }
    }

    private void cut(ServerLevel level) {
        Vec3 at = position(), n = normal();
        level.playSound(null, blockPosition(), ModRegistry.S_ROAR_CUT.get(), getSoundSource(), 6, 1);
        Net.fx(level, Fx.ROAR_CUT, at, n, (float) RANGE, owner());
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(RANGE), e -> Combat.canHarm(owner(), e) && e.distanceToSqr(at) < RANGE * RANGE)) {
            Vec3 rel = e.getBoundingBox().getCenter().subtract(at);
            e.setInvulnerableTime(0);
            e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(this, owner(), Combat.ROARING), AscendantConfig.damage(36 + e.getMaxHealth() * 0.2f));
            Net.fx(level, Fx.SWORD_HIT, e.getBoundingBox().getCenter(), rel.normalize(), 2.4f, owner());
            Combat.launch(owner(), e, rel.normalize().scale(1.5).add(n.scale(rel.dot(n) < 0 ? -0.3 : 0.7)));
        }
        // Everything standing higher than the blade is now two things.
        for (int x = -22; x <= 22; x++) for (int z = -22; z <= 22; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > 22 || d < 2) continue;
            BlockPos pos = BlockPos.containing(at.x + x, at.y - (x * n.x + z * n.z) / n.y, at.z + z);
            if (!level.getBlockState(pos).isAir()) Destruction.cut(level, owner(), pos, 4, 0);
        }
    }
}

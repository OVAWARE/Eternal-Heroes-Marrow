package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Fuga: fire, drawn like a bow. */
public class FugaArrow extends PowerEntity {
    private static final EntityDataAccessor<Float> CHARGE = SynchedEntityData.defineId(FugaArrow.class, EntityDataSerializers.FLOAT);

    public FugaArrow(EntityType<?> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(CHARGE, 0f); }
    public void setCharge(float c) { entityData.set(CHARGE, c); }
    public float charge() { return entityData.get(CHARGE); }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || tickCount > 50) {
            if (!ownerGone()) blast(level, position());
            discard();
            return;
        }
        Vec3 v = getDeltaMovement();
        HitResult hit = Combat.ray(this, position(), v.normalize(), v.length(), 0.4, e -> Combat.canHarm(owner(), e));
        if (hit.getType() != HitResult.Type.MISS) {
            blast(level, hit.getLocation());
            discard();
        } else setPos(position().add(v));
    }

    private void blast(ServerLevel level, Vec3 at) {
        float c = charge();
        double radius = 4.5 + 5.5 * c;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius), e -> Combat.canHarm(owner(), e))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(at);
            double falloff = 1 - Math.min(1, to.length() / radius) * 0.7;
            e.setInvulnerableTime(0);
            e.igniteForSeconds(4 + 6 * c);
            e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(this, owner(), Combat.FUGA), AscendantConfig.damage((float) ((14 + 26 * c) * falloff)));
            Combat.launch(owner(), e, to.normalize().add(0, 0.45, 0).scale((0.8 + 1.3 * c) * falloff));
        }
        Destruction.sphere(level, owner(), at, 1.8 + 3 * c, 8, 0);
        Destruction.kindle(level, owner(), at, (int) (4 + 5 * c), 0.35f);
        Net.fx(level, Fx.FUGA_BLAST, at, getDeltaMovement().normalize(), 0.5f + 0.7f * c, owner());
        level.playSound(null, at.x, at.y, at.z, ModRegistry.S_FUGA_BLAST.get(), getSoundSource(), 4, 1.15f - 0.25f * c);
        if (Domain.of(owner()) instanceof ShrineEntity s && at.distanceTo(s.position()) < ShrineEntity.RADIUS + 4) s.ignite();
    }
}

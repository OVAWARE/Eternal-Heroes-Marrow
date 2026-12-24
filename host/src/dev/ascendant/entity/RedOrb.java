package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Cursed Technique Reversal: divergence, released all at once. */
public class RedOrb extends PowerEntity {
    private static final EntityDataAccessor<Float> CHARGE = SynchedEntityData.defineId(RedOrb.class, EntityDataSerializers.FLOAT);

    public RedOrb(EntityType<?> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(CHARGE, 0f); }

    public void setCharge(float c) { entityData.set(CHARGE, c); }
    /** Share of the usual damage, for shots that come several at a time. */
    public float share = 1;
    public float charge() { return entityData.get(CHARGE); }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || tickCount > 60) {
            if (!ownerGone()) blast(level, position());
            discard();
            return;
        }
        Vec3 v = getDeltaMovement();
        HitResult hit = Combat.ray(this, position(), v.normalize(), v.length(), 0.5, e -> Combat.canHarm(owner(), e));
        if (hit.getType() != HitResult.Type.MISS) {
            blast(level, hit.getLocation());
            discard();
        } else {
            setPos(position().add(v));
        }
    }

    private void blast(ServerLevel level, Vec3 at) {
        float charge = charge();
        double radius = 5 + 4 * charge;
        for (Entity e : level.getEntities(this, new AABB(at, at).inflate(radius), e -> e != owner() && !e.isSpectator() && !(e instanceof PowerEntity))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(at);
            double falloff = 1 - Math.min(1, to.length() / radius) * 0.75;
            Vec3 push = to.normalize().add(0, 0.35, 0).scale((1.8 + 2.2 * charge) * falloff);
            if (e instanceof LivingEntity l) {
                if (!Combat.canHarm(owner(), l)) continue;
                l.setInvulnerableTime(0);
                l.hurtServer((net.minecraft.server.level.ServerLevel) l.level(), Combat.source(this, owner(), Combat.CURSED), AscendantConfig.damage((float) ((12 + 16 * charge) * falloff * share)));
                Combat.launch(owner(), l, push);
            } else {
                Combat.shove(e, push);
            }
        }
        Destruction.sphere(level, owner(), at, 2 + 2.2 * charge, 8, 0.15f);
        Net.fx(level, Fx.RED_BLAST, at, getDeltaMovement().normalize(), 0.6f + 0.6f * charge, owner());
        level.playSound(null, at.x, at.y, at.z, ModRegistry.S_RED_BLAST.get(), getSoundSource(), 3f, 1.1f - 0.2f * charge);
    }
}

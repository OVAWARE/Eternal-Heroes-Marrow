package dev.ascendant.entity;

import dev.ascendant.core.AscendantConfig;
import dev.ascendant.core.Combat;
import dev.ascendant.core.Fx;
import dev.ascendant.core.ModRegistry;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A spool wound far too tight. */
public class BobbinEntity extends PowerEntity {
    public static final double RADIUS = 5.5;

    public BobbinEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {}

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone()) {
            discard();
            return;
        }
        Vec3 v = getDeltaMovement().scale(0.985).add(0, -0.03, 0), from = position();
        HitResult hit = Combat.ray(this, from, v.normalize(), v.length(), 0.35, e -> e instanceof LivingEntity && Combat.canHarm(owner(), e));
        setDeltaMovement(v);
        setPos(hit.getType() == HitResult.Type.MISS ? from.add(v) : hit.getLocation().subtract(v.normalize().scale(0.2)));
        if (hit.getType() != HitResult.Type.MISS || tickCount > 50) burst(level);
    }

    private void burst(ServerLevel level) {
        Vec3 at = position();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(RADIUS), e -> Combat.canHarm(owner(), e))) {
            Vec3 in = at.subtract(e.getBoundingBox().getCenter());
            if (in.length() > RADIUS + e.getBbWidth() * 0.5) continue;
            e.setInvulnerableTime(0);
            e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(this, owner(), Combat.THREAD), AscendantConfig.damage(7));
            Combat.shove(e, in.multiply(1, 0, 1).scale(0.28).add(0, 0.16, 0));
            ThreadEntity.wrap(owner(), e, 90);
        }
        Net.fx(level, Fx.BOBBIN_BURST, at, getDeltaMovement(), (float) RADIUS, owner());
        level.playSound(null, blockPosition(), ModRegistry.S_BOBBIN_BURST.get(), getSoundSource(), 1.6f, 0.95f + random.nextFloat() * 0.1f);
        discard();
    }
}

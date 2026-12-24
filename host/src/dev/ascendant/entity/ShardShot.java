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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A sliver thrown off by something bigger breaking: a star's shard, or a diamond out of a split. */
public class ShardShot extends PowerEntity {
    private static final EntityDataAccessor<Boolean> RED = SynchedEntityData.defineId(ShardShot.class, EntityDataSerializers.BOOLEAN);
    public static final int LIFE = 18;

    public ShardShot(EntityType<?> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(RED, false); }

    public boolean red() { return entityData.get(RED); }

    public static void fire(ServerPlayer by, Vec3 from, Vec3 velocity, boolean red) {
        ShardShot s = new ShardShot(ModRegistry.SHARD.get(), by.level());
        s.setOwner(by);
        s.entityData.set(RED, red);
        s.setPos(from);
        s.setDeltaMovement(velocity);
        by.level().addFreshEntity(s);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || tickCount > LIFE) {
            discard();
            return;
        }
        Vec3 v = getDeltaMovement();
        HitResult hit = Combat.ray(this, position(), v.normalize(), v.length(), 0.3, e -> e instanceof LivingEntity && Combat.canHarm(owner(), e));
        if (hit.getType() == HitResult.Type.MISS) {
            setPos(position().add(v));
            return;
        }
        if (hit instanceof EntityHitResult h && h.getEntity() instanceof LivingEntity e) {
            e.setInvulnerableTime(0);
            if (e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(this, owner(), Combat.STAR), AscendantConfig.damage(3))) Combat.shove(e, v.normalize().scale(0.18).add(0, 0.05, 0));
        }
        Net.fx(level, Fx.SHARD_HIT, hit.getLocation(), v.normalize(), 1, owner(), red() ? 1 : 0);
        discard();
    }
}

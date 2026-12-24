package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.caldera.Caldera;
import dev.ascendant.net.Net;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/** A small volcano on whatever he pointed at, and it has opinions about who walks past. */
public class VentEntity extends PowerEntity {
    public static final int GROW = 10, LIFE = 260, SINK = 14, AGAIN = 24, JET = 12;
    public static final double REACH = 11;
    private static final int MOST = 3;
    private static final EntityDataAccessor<Direction> FACE = SynchedEntityData.defineId(VentEntity.class, EntityDataSerializers.DIRECTION);
    /** Who it is spitting at, or -1. */
    private static final EntityDataAccessor<Integer> AT = SynchedEntityData.defineId(VentEntity.class, EntityDataSerializers.INT);

    /** Client: how long it has been going down for. */
    public float sunk;
    private int since = -99;
    private boolean sinking;

    public VentEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(FACE, Direction.UP);
        b.define(AT, -1);
    }

    public Direction face() { return entityData.get(FACE); }
    public int at() { return entityData.get(AT); }
    public Vec3 normal() { return Vec3.atLowerCornerOf(face().getUnitVec3i()); }
    public Vec3 mouth() { return position().add(normal().scale(1.3)); }

    public static void open(ServerPlayer by, Vec3 at, Direction face) {
        List<VentEntity> old = by.level().getEntitiesOfClass(VentEntity.class, by.getBoundingBox().inflate(96), v -> v.owner() == by && !v.sinking);
        old.sort(Comparator.comparingInt(v -> -v.tickCount));
        for (int i = 0; i <= old.size() - MOST; i++) old.get(i).sink();
        VentEntity v = new VentEntity(ModRegistry.VENT.get(), by.level());
        v.setOwner(by);
        v.entityData.set(FACE, face);
        v.setPos(at);
        v.setYRot(by.getRandom().nextInt(4) * 90);
        by.level().addFreshEntity(v);
        Net.fx(by.level(), Fx.VENT_OPEN, at, v.normal(), 1, by);
        by.level().playSound(null, at.x, at.y, at.z, ModRegistry.S_VENT_RISE.get(), by.getSoundSource(), 1.3f, 1);
    }

    private void sink() {
        if (sinking) return;
        sinking = true;
        entityData.set(AT, -2);
        since = tickCount;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && at() == -2) sunk++;
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || sinking && tickCount - since > SINK) {
            discard();
            return;
        }
        if (sinking) return;
        if (tickCount > LIFE) {
            sink();
            return;
        }
        ServerPlayer by = owner();
        int t = tickCount - since;
        if (t == JET) entityData.set(AT, -1);
        if (t < JET) {
            if (t % 3 != 0 || !(level.getEntity(at()) instanceof LivingEntity aim)) return;
            Vec3 from = mouth(), to = aim.getBoundingBox().getCenter(), dir = to.subtract(from).normalize(), end = Combat.clip(this, from, from.add(dir.scale(REACH + 2))).getLocation();
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(1), e -> Combat.canHarm(by, e)))
                if (e.getBoundingBox().inflate(0.6).clip(from, end).isPresent() && Caldera.hurt(by, this, e, 2.5f, 60)) Combat.shove(e, dir.scale(0.2).add(0, 0.08, 0));
            return;
        }
        if (tickCount < GROW || t < AGAIN) return;
        Vec3 mouth = mouth();
        level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(REACH), e -> Combat.canHarm(by, e) && e.getBoundingBox().getCenter().subtract(mouth).dot(normal()) > -0.8
                        && Combat.clip(this, mouth, e.getBoundingBox().getCenter()).getType() == net.minecraft.world.phys.HitResult.Type.MISS)
                .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(this))).ifPresent(e -> {
                    since = tickCount;
                    entityData.set(AT, e.getId());
                    level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_VENT_SPIT.get(), getSoundSource(), 1.1f, 0.9f + random.nextFloat() * 0.2f);
                });
    }
}

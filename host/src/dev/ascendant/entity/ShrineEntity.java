package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Malevolent Shrine. No walls: it is painted straight onto the world, and everything it covers gets cut. */
public class ShrineEntity extends Domain {
    public static final float RADIUS = 32;
    public static final int OPEN_TICKS = 18, LIFE = 250, CLOSE_TICKS = 22, BURN = 34;
    /** How far behind the caster the shrine itself stands. */
    public static final double BEHIND = 10;
    private static final EntityDataAccessor<Integer> LIT = SynchedEntityData.defineId(ShrineEntity.class, EntityDataSerializers.INT);

    public ShrineEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(LIT, -1);
    }

    @Override public float size() { return RADIUS; }
    @Override public int openTicks() { return OPEN_TICKS; }
    @Override public int life() { return LIFE; }
    @Override public int closeTicks() { return CLOSE_TICKS; }

    public Vec3 altar() { return position().subtract(Vec3.directionFromRotation(0, getYRot()).scale(BEHIND)); }
    /** Ticks since it was set alight, or -1. */
    public float burning(float partial) { return entityData.get(LIT) < 0 ? -1 : tickCount + partial - entityData.get(LIT); }

    /** The dust of everything it has cut hangs in the air, and burns. */
    public void ignite() {
        if (entityData.get(LIT) >= 0 || clashing() || tickCount >= LIFE - CLOSE_TICKS) return;
        tickCount = Math.min(tickCount, LIFE - CLOSE_TICKS - BURN);
        entityData.set(LIT, tickCount);
        if (level() instanceof ServerLevel level) {
            Net.fx(level, Fx.SHRINE_IGNITE, position().add(0, 1, 0), Vec3.ZERO, 1, owner());
            level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_SHRINE_IGNITE.get(), getSoundSource(), 5, 1);
        }
    }

    @Override
    protected void closing(ServerLevel level) {
        Net.fx(level, Fx.SHRINE_END, altar(), Vec3.ZERO, 1, this);
        level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_SHRINE_END.get(), getSoundSource(), 3, 1);
    }

    @Override
    protected void govern(ServerLevel level, ServerPlayer owner) {
        if (tickCount < OPEN_TICKS / 2) return;
        int lit = entityData.get(LIT);
        if (lit >= 0) {
            burn(level, owner, tickCount - lit);
            return;
        }
        if (tickCount % 5 == 0) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(RADIUS), e -> contains(e.position(), 0) && Combat.canHarm(owner, e))) {
                e.setInvulnerableTime(0);
                e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(this, owner, Combat.SLASH), AscendantConfig.damage(2.2f + Math.min(6, e.getMaxHealth() * 0.012f)));
            }
        }
        // It takes the scenery apart from the top down.
        float r = radius(0);
        Vec3 altar = altar();
        for (int i = 0; i < 16; i++) {
            double a = random.nextDouble() * Math.PI * 2, d = Math.sqrt(random.nextDouble()) * r;
            double x = getX() + Math.cos(a) * d, z = getZ() + Math.sin(a) * d;
            if (d < 3.5 || altar.distanceToSqr(x, altar.y, z) < 49 || owner.distanceToSqr(x, owner.getY(), z) < 9) continue;
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(x, 0, z)).below();
            int deep = 1 + random.nextInt(3);
            for (int k = 0; k < deep; k++) {
                BlockPos pos = top.below(k);
                if (pos.getY() < getY() - 3 || Destruction.cut(level, owner, pos, 5, 0) < 0) break;
            }
        }
    }

    private void burn(ServerLevel level, ServerPlayer owner, int t) {
        if (t == 7 || t == 16 || t == 25) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(RADIUS + 2), e -> e.distanceToSqr(this) < RADIUS * RADIUS && Combat.canHarm(owner, e))) {
                e.setInvulnerableTime(0);
                e.igniteForSeconds(8);
                e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(this, owner, Combat.FUGA), AscendantConfig.damage(18));
                Vec3 out = e.position().subtract(position()).multiply(1, 0, 1).normalize();
                Combat.launch(owner, e, out.scale(0.9).add(0, 0.7, 0));
            }
        }
        if (t >= 6 && t < 26) {
            for (int i = 0; i < 2; i++) {
                double a = random.nextDouble() * Math.PI * 2, d = (0.25 + 0.7 * random.nextDouble()) * RADIUS;
                double x = getX() + Math.cos(a) * d, z = getZ() + Math.sin(a) * d;
                if (owner.distanceToSqr(x, owner.getY(), z) < 36) continue;
                BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(x, 0, z)).below();
                if (Math.abs(top.getY() - getY()) > 9) continue;
                Destruction.sphere(level, owner, Vec3.atCenterOf(top), 2 + random.nextDouble() * 1.6, 6, 0);
                Destruction.kindle(level, owner, Vec3.atCenterOf(top), 4, 0.25f);
            }
        }
        if (t >= BURN) collapse();
    }
}

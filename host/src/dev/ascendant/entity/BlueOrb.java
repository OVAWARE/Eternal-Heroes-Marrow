package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Cursed Technique Lapse: a point everything falls towards. */
public class BlueOrb extends PowerEntity {
    public static final double REACH = 13;
    private static final int MAX_DEBRIS = 40;
    private final List<FallingBlockEntity> debris = new ArrayList<>();

    public BlueOrb(EntityType<?> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    public void steer(Vec3 target) {
        Vec3 next = position().lerp(target, 0.28);
        setPos(next);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || tickCount > 200) {
            release(0.2);
            discard();
            return;
        }
        double ramp = Math.min(1, tickCount / 12.0);
        for (Entity e : level.getEntities(this, getBoundingBox().inflate(REACH), e -> e != owner() && !e.isSpectator() && !(e instanceof PowerEntity))) {
            if (e instanceof LivingEntity l && !Combat.canHarm(owner(), l)) continue;
            Vec3 to = position().subtract(e.getBoundingBox().getCenter());
            double d = to.length();
            if (d > REACH) continue;
            double pull = ramp * (0.10 + 0.42 / Math.max(1, d * 0.45));
            // Swirl makes the pull read as an orbit instead of a straight tug.
            Vec3 swirl = new Vec3(-to.z, 0, to.x).normalize().scale(pull * 0.45 * Math.min(1, d / 3));
            Vec3 v = e.getDeltaMovement().scale(0.86).add(to.normalize().scale(pull)).add(swirl);
            if (e instanceof FallingBlockEntity) {
                // Debris settles into a ring around the core instead of piling up on top of it and hiding it.
                double ring = 2.3 + (e.getId() % 5) * 0.35;
                Vec3 in = to.normalize();
                v = e.getDeltaMovement().scale(0.80).add(in.scale((d - ring) * 0.11)).add(new Vec3(-in.z, 0, in.x).scale(0.10 * ramp));
            } else if (d < 1.4) v = v.scale(0.5);
            e.setDeltaMovement(v);
            e.syncVelocity = true;
            e.resetFallDistance();
            if (e instanceof LivingEntity l && d < 2.2 && tickCount % 8 == 0) {
                l.setInvulnerableTime(0);
                l.hurtServer((net.minecraft.server.level.ServerLevel) l.level(), Combat.source(this, owner(), Combat.CURSED), AscendantConfig.damage(3));
            }
        }
        debris.removeIf(Entity::isRemoved);
        if (tickCount > 8 && tickCount % 2 == 0 && debris.size() < MAX_DEBRIS) ripBlock(level);
        for (FallingBlockEntity f : debris) f.time = 1; // keep them from timing out or re-landing
    }

    /** Tears an exposed block loose and lets the pull take it. */
    private void ripBlock(ServerLevel level) {
        for (int i = 0; i < 6; i++) {
            Vec3 dir = new Vec3(random.nextGaussian(), random.nextGaussian() - 0.6, random.nextGaussian()).normalize();
            var hit = Combat.clip(this, position(), position().add(dir.scale(7)));
            if (hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) continue;
            BlockPos pos = hit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            float hardness = state.getDestroySpeed(level, pos);
            if (hardness < 0 || hardness > 3 || state.hasBlockEntity() || !state.getFluidState().isEmpty()
                    || !Destruction.allowed(level, owner(), pos) || !state.isCollisionShapeFullBlock(level, pos)) continue;
            FallingBlockEntity f = FallingBlockEntity.fall(level, pos, state);
            f.setNoGravity(true);
            f.dropItem = false;
            f.setPos(f.getX() + hit.getDirection().getStepX() * 0.4, f.getY() + (hit.getDirection() == Direction.UP ? 0.5 : 0), f.getZ() + hit.getDirection().getStepZ() * 0.4);
            f.setDeltaMovement(dir.scale(-0.3));
            debris.add(f);
            return;
        }
    }

    private void release(double force) {
        for (FallingBlockEntity f : debris) {
            f.setNoGravity(false);
            Vec3 out = f.position().subtract(position()).normalize().add(random.nextGaussian() * 0.4, 0.5 + random.nextDouble() * 0.5, random.nextGaussian() * 0.4);
            f.setDeltaMovement(out.scale(force));
            f.syncVelocity = true;
        }
        debris.clear();
    }

    public void implode() {
        if (!(level() instanceof ServerLevel level) || ownerGone()) return;
        Combat.shockwave(owner(), position(), 5.5, 16, 0.9);
        release(0.9);
        Net.fx(level, Fx.BLUE_IMPLODE, position(), Vec3.ZERO, 1, owner());
        level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_BLUE_END.get(), getSoundSource(), 2f, 1);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide()) release(0.2);
        super.remove(reason);
    }
}

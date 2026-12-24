package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.flowery.Flowery;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.HashSet;
import java.util.Set;

/**
 * A wall of thorns and bamboo racing away from the caster. Where every stalk stands follows from the seed, so the
 * client can draw the same thicket the server is hitting things with.
 */
public class ThicketEntity extends PowerEntity {
    public static final int ROWS = 20, STAND = 46, SINK = 8, LIFE = ROWS + STAND + SINK;
    public static final float SPACING = 1.05f;
    private static final EntityDataAccessor<Integer> SEED = SynchedEntityData.defineId(ThicketEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> PRISM = SynchedEntityData.defineId(ThicketEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> PLUCKED = SynchedEntityData.defineId(ThicketEntity.class, EntityDataSerializers.INT);

    /** Ground height per row, or NaN until worked out. Rows with nothing below grow out of thin air. */
    private final float[] ground = new float[ROWS];
    private final Set<Integer> struck = new HashSet<>();

    public ThicketEntity(EntityType<?> type, Level level) {
        super(type, level);

        java.util.Arrays.fill(ground, Float.NaN);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(SEED, 0);
        b.define(PRISM, false);
        b.define(PLUCKED, 0);
    }

    public void plant(ServerPlayer by, boolean prism) {
        entityData.set(SEED, by.getRandom().nextInt(1 << 20));
        entityData.set(PRISM, prism);
        setYRot(by.getYRot());
        setPos(by.position());
    }

    public int seed() { return entityData.get(SEED); }
    public boolean prism() { return entityData.get(PRISM); }
    public int columns() { return prism() ? 7 : 5; }
    public boolean plucked(int row) { return (entityData.get(PLUCKED) >> row / 4 & 1) != 0; }

    public float hash(int row, int column, int salt) {
        int h = seed() * 73 + row * 19349663 ^ column * 83492791 ^ salt * 2654435;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65535f;
    }

    /** One stalk in every fourth row is blue. */
    public boolean blue(int row, int column) { return row % 4 == 2 && column == (int) (hash(row, 0, 9) * columns() * 0.999f); }

    public Vec3 forward() { return Vec3.directionFromRotation(0, getYRot()); }

    /** Foot of a stalk in world space. */
    public Vec3 foot(int row, int column) {
        Vec3 f = forward(), r = new Vec3(-f.z, 0, f.x);
        double along = 1.6 + row * SPACING + (hash(row, column, 1) - 0.5) * 0.6, side = (column - (columns() - 1) / 2.0) * 0.95 + (hash(row, column, 2) - 0.5) * 0.55;
        Vec3 at = position().add(f.scale(along)).add(r.scale(side));
        return new Vec3(at.x, ground(row), at.z);
    }

    public float ground(int row) {
        if (!Float.isNaN(ground[row])) return ground[row];
        float start = row == 0 ? (float) getY() : ground(row - 1);
        Vec3 at = position().add(forward().scale(1.6 + row * SPACING));
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = Mth.floor(start + 2.2f); y > start - 5; y--) {
            p.set(Mth.floor(at.x), y, Mth.floor(at.z));
            VoxelShape s = level().getBlockState(p).getCollisionShape(level(), p);
            if (s.isEmpty()) continue;
            float top = (float) (y + s.max(net.minecraft.core.Direction.Axis.Y));
            if (top <= start + 2.2f) return ground[row] = top;
        }
        return ground[row] = start;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || tickCount >= LIFE) {
            discard();
            return;
        }
        int row = tickCount - 1;
        if (row >= ROWS) return;
        Vec3 f = forward();
        double half = columns() * 0.5 + 0.35;
        Vec3 mid = position().add(f.scale(1.6 + row * SPACING));
        mid = new Vec3(mid.x, ground(row), mid.z);
        for (var e : level.getEntities(this, new AABB(mid, mid).inflate(half, 0.6, half).expandTowards(0, 3.2, 0), e -> !struck.contains(e.getId()))) {
            Vec3 to = e.position().subtract(mid);
            if (Math.abs(to.x * f.x + to.z * f.z) > 1.1 + e.getBbWidth() * 0.5) continue;
            if (e instanceof Projectile shot && shot.getOwner() != owner()) {
                shot.setDeltaMovement(shot.getDeltaMovement().scale(-0.2));
                shot.syncVelocity = true;
                struck.add(e.getId());
            } else if (e instanceof LivingEntity l && Combat.canHarm(owner(), l)) {
                struck.add(l.getId());
                Flowery.hurt(owner(), this, l, 8);
                Combat.shove(l, f.scale(0.35).add(0, 0.62, 0));
                l.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1), owner());
                dev.ascendant.net.Net.fx(level, Fx.THORN_HIT, l.getBoundingBox().getCenter(), new Vec3(0, 1, 0), 1, owner());
                level.playSound(null, l.blockPosition(), ModRegistry.S_JARONA_HIT.get(), getSoundSource(), 0.7f, 0.7f);
            }
        }
    }

    /** Takes a blue stalk crossed by the segment, if one is standing there. */
    public Vec3 pluck(Vec3 from, Vec3 to) {
        for (int row = 2; row < ROWS; row += 4) {
            if (plucked(row) || tickCount < row + 2 || tickCount > row + STAND + 4) continue;
            for (int c = 0; c < columns(); c++) {
                if (!blue(row, c)) continue;
                Vec3 foot = foot(row, c);
                AABB box = new AABB(foot, foot.add(0, 3.4, 0)).inflate(1.15, 0.6, 1.15);
                if (!box.contains(from) && !box.contains(to) && box.clip(from, to).isEmpty()) continue;
                entityData.set(PLUCKED, entityData.get(PLUCKED) | 1 << row / 4);
                return foot.add(0, 1.4, 0);
            }
        }
        return null;
    }
}

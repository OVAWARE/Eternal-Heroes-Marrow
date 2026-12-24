package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** A cut that has left the hand. One line, a grid of them, or the one that divides the world itself. */
public class SlashEntity extends PowerEntity {
    public static final int LINE = 0, GRID = 1, WORLD = 2;
    /** Lines each way in a grid. */
    public static final int MESH = 4;
    private static final EntityDataAccessor<Float> ROLL = SynchedEntityData.defineId(SlashEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> WIDTH = SynchedEntityData.defineId(SlashEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(SlashEntity.class, EntityDataSerializers.INT);

    private final Set<LivingEntity> struck = new HashSet<>();
    private final Set<BlockPos> seen = new HashSet<>();
    private float edge = 36, damage = 6;

    public SlashEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(ROLL, 0f);
        b.define(WIDTH, 3f);
        b.define(KIND, 0);
    }

    /** @param edge how much hardness it can go through before it is spent */
    public SlashEntity shape(int kind, float roll, float width, float damage, float edge) {
        entityData.set(KIND, kind);
        entityData.set(ROLL, roll);
        entityData.set(WIDTH, width);
        this.damage = damage;
        this.edge = edge;
        return this;
    }

    public int kind() { return entityData.get(KIND); }
    public float width() { return entityData.get(WIDTH); }
    public int lifetime() { return kind() == WORLD ? 34 : 18; }

    /** Unit vectors along the cut and across it, square to the way it is going. */
    public Vec3[] frame() {
        Vec3 d = getDeltaMovement().normalize(), side = d.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(d);
        float c = Mth.cos(entityData.get(ROLL)), s = Mth.sin(entityData.get(ROLL));
        return new Vec3[]{side.scale(c).add(up.scale(s)), up.scale(c).subtract(side.scale(s))};
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || tickCount > lifetime()) {
            discard();
            return;
        }
        Vec3 from = position(), v = getDeltaMovement(), to = from.add(v), d = v.normalize();
        Vec3[] f = frame();
        int kind = kind();
        double half = width() * 0.5, len = v.length();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(half + 1), e -> !struck.contains(e) && Combat.canHarm(owner(), e) && !Grab.isHeld(e))) {
            Vec3 rel = e.getBoundingBox().getCenter().subtract(from);
            double along = rel.dot(d), a = Math.abs(rel.dot(f[0])), b = Math.abs(rel.dot(f[1])), body = Math.max(e.getBbWidth(), e.getBbHeight()) * 0.5;
            if (along < -1 || along > len + e.getBbWidth() || a > half + body || b > (kind == GRID ? half + body : body + 0.3)) continue;
            struck.add(e);
            e.setInvulnerableTime(0);
            float hit = kind == WORLD ? damage + e.getMaxHealth() * 0.3f : damage;
            if (e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(this, owner(), kind == WORLD ? Combat.WORLD : Combat.SLASH), AscendantConfig.damage(hit)))
                Combat.shove(e, d.scale(kind == LINE ? 0.25 : 0.7).add(0, 0.12, 0));
            Net.fx(level, Fx.SLASH_HIT, e.getBoundingBox().getCenter(), f[0], kind == LINE ? Math.min(2.2f, 1 + (float) body * 0.4f) : 2.4f, owner(), kind);
            level.playSound(null, e.blockPosition(), ModRegistry.S_CUT.get(), getSoundSource(), 0.9f, 0.9f + random.nextFloat() * 0.25f);
        }
        if (kind == GRID) for (int i = 0; i < MESH; i++) {
            double o = (i / (MESH - 1.0) - 0.5) * width();
            carve(level, from, d, len, f[0], f[1].scale(o), half);
            carve(level, from, d, len, f[1], f[0].scale(o), half);
        }
        else carve(level, from, d, len, f[0], Vec3.ZERO, half);
        setPos(to);
        if (edge <= 0) discard();
    }

    private void carve(ServerLevel level, Vec3 from, Vec3 d, double len, Vec3 axis, Vec3 offset, double half) {
        float hardest = kind() == WORLD ? 60 : 4;
        for (double s = 0; s < len; s += 0.6) {
            Vec3 at = from.add(d.scale(s)).add(offset);
            for (double a = -half; a <= half && edge > 0; a += 0.6) {
                BlockPos pos = BlockPos.containing(at.add(axis.scale(a)));
                if (!seen.add(pos)) continue;
                float h = Destruction.cut(level, owner(), pos, hardest, 0);
                if (h < 0) edge = kind() == WORLD ? edge : edge - 4;
                else edge -= kind() == WORLD ? 0 : h;
            }
        }
    }
}

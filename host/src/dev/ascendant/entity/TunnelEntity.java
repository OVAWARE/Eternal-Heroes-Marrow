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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Two walls of swords with a corridor between them, and then no corridor. */
public class TunnelEntity extends PowerEntity {
    public static final int ROWS = 10, HIGH = 3, FIRST = 24, CROSS = 5, LAST = 54, LIFE = 66;
    public static final double SPACING = 2.4;
    private static final EntityDataAccessor<org.joml.Vector3fc> DIR = SynchedEntityData.defineId(TunnelEntity.class, EntityDataSerializers.VECTOR3);

    public TunnelEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(DIR, new Vector3f(0, 0, 1)); }

    public void aim(Vec3 dir) { entityData.set(DIR, dir.toVector3f()); }
    public Vec3 dir() { return new Vec3(entityData.get(DIR)); }
    public Vec3 side() { return dir().cross(new Vec3(0, 1, 0)).normalize(); }

    public static int fires(int row) { return FIRST + row * 2; }

    /** Distance from the middle to either wall. */
    public static double half(float t) { return Mth.lerp(Math.clamp((t - 10) / (LAST - 14f), 0, 1), 5.2, 2.6); }

    /** 1 at its own wall, -1 at the other one. */
    public static float across(int row, float t) {
        float a = Math.clamp((t - fires(row)) / CROSS, 0, 1), b = Math.clamp((t - LAST) / CROSS, 0, 1);
        return 1 - 2 * a + 2 * b;
    }

    /** How red the line across this row is. */
    public static float warning(int row, float t) {
        float a = Math.clamp((t - fires(row) + 12) / 10, 0, 1) * (t < fires(row) + 2 ? 1 : 0), b = Math.clamp((t - LAST + 9) / 8, 0, 1) * (t < LAST + 2 ? 1 : 0);
        return Math.max(a, b);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || tickCount > LIFE) {
            discard();
            return;
        }
        Vec3 d = dir(), side = side(), up = side.cross(d);
        double half = half(tickCount), len = ROWS * SPACING;
        Vec3 mid = position().add(d.scale(len / 2));
        boolean finale = tickCount == LAST + 2;
        if (tickCount == LAST) level.playSound(null, mid.x, mid.y, mid.z, ModRegistry.S_TUNNEL_CLOSE.get(), getSoundSource(), 2.2f, 1);
        for (int r = 0; r < ROWS; r++) if (tickCount == fires(r)) {
            Vec3 at = position().add(d.scale((r + 0.5) * SPACING));
            level.playSound(null, at.x, at.y, at.z, ModRegistry.S_SWORD_FIRE.get(), getSoundSource(), 1.2f, 0.8f + r * 0.04f);
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(mid, mid).inflate(len / 2 + 4), e -> Combat.canHarm(owner(), e))) {
            Vec3 rel = e.getBoundingBox().getCenter().subtract(position());
            double along = rel.dot(d), off = rel.dot(side), high = rel.dot(up);
            if (along < -0.5 || along > len + 0.5 || Math.abs(off) > half + 1.2 || Math.abs(high) > 3.4 + e.getBbHeight() * 0.5) continue;
            int row = Math.clamp((int) (along / SPACING), 0, ROWS - 1);
            if (tickCount == fires(row) + 2 || finale) {
                e.setInvulnerableTime(0);
                e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(this, owner(), Combat.SWORD), AscendantConfig.damage(finale ? 15 : 9));
                Net.fx(level, Fx.SWORD_HIT, e.getBoundingBox().getCenter(), side, finale ? 1.7f : 1.2f, owner());
            }
            // The way out is the way the walls run, and it's a long way.
            Vec3 v = e.getDeltaMovement();
            if (tickCount > 6) {
                double push = Math.abs(off) > half - 1 ? -Math.signum(off) * 0.22 : 0;
                e.setDeltaMovement(v.multiply(0.55, 0.9, 0.55).add(side.scale(push)));
                e.syncVelocity = true;
            }
        }
        if (finale) Net.fx(level, Fx.TUNNEL_CLOSE, mid, d, (float) len, owner());
    }
}

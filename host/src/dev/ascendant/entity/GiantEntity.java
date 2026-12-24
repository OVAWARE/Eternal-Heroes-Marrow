package dev.ascendant.entity;

import dev.ascendant.core.*;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

/** What the night is for. Waist deep in it, and wading to wherever the most people are. */
public class GiantEntity extends ShadeEntity {
    public static final int RISE = 0, WADE = 1, RIGHT = 2, LEFT = 3, BOTH = 4, SINK = 5;
    public static final int UP = 32, HIT = 15, DONE = 34, BOTH_HIT = 24, BOTH_DONE = 44, DOWN = 26;
    /** How far in front of itself a fist comes down. */
    public static final double ARM = 7.6;
    /** How much is left to whoever called it: enough that it does its work from beside them and not in front of their face. */
    private static final double ROOM = 8;
    private static final EntityDataAccessor<org.joml.Vector3fc> AIM = SynchedEntityData.defineId(GiantEntity.class, EntityDataSerializers.VECTOR3);
    private NightEntity night;
    private boolean right, last;
    private LivingEntity mark;

    public GiantEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(AIM, new Vector3f());
    }

    public Vec3 aim() { return new Vec3(entityData.get(AIM)); }

    static GiantEntity raise(NightEntity night, ServerPlayer by) {
        GiantEntity e = new GiantEntity(ModRegistry.GIANT.get(), by.level());
        e.setOwner(by);
        e.night = night;
        e.setYRot(night.getYRot());
        e.setPos(night.position().subtract(Vec3.directionFromRotation(0, night.getYRot()).scale(NightEntity.BEHIND)));
        by.level().addFreshEntity(e);
        return e;
    }

    /** Both hands, and then it is over. */
    void finish() { last = true; }
    void sink() { if (state() != SINK) go(SINK); }
    boolean finished() { return state() == SINK; }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || night == null || night.isRemoved()) {
            if (state() != SINK) go(SINK);
        }
        int t = in();
        if (state() == SINK) {
            if (t >= DOWN) discard();
            return;
        }
        ServerPlayer p = owner();
        switch (state()) {
            case RISE -> {
                if (t == 8) sound(ModRegistry.S_GIANT.get(), 5, 1);
                if (t >= UP) go(WADE);
            }
            case WADE -> wade(level, p, t);
            default -> {
                boolean both = state() == BOTH;
                Vec3 to = aim().subtract(position()).multiply(1, 0, 1);
                if (t < 10) face(to, 8);
                if (t == (both ? BOTH_HIT : HIT)) strike(level, p, both);
                if (t >= (both ? BOTH_DONE : DONE)) {
                    if (both) go(SINK);
                    else go(WADE);
                }
            }
        }
    }

    private void wade(ServerLevel level, ServerPlayer p, int t) {
        if (night.clashing()) return;
        if (t % 5 == 0 || mark == null || !mark.isAlive()) mark = crowd(level, p);
        if (mark == null) {
            if (last) sink();
            return;
        }
        Vec3 to = mark.position().subtract(position()).multiply(1, 0, 1);
        double d = to.length();
        face(to, 7);
        if (Math.abs(d - ARM) > 1) {
            Vec3 next = position().add(to.normalize().scale(Math.clamp(d - ARM, -0.6, 0.6)));
            // Never on top of whoever called it.
            Vec3 off = next.subtract(p.position()).multiply(1, 0, 1);
            if (off.length() < ROOM) {
                // Round the outside of them, whichever way is shorter.
                Vec3 want = mark.position().subtract(p.position());
                double now = Math.atan2(position().z - p.getZ(), position().x - p.getX()), goal = Math.atan2(want.z, want.x), turn = Mth.wrapDegrees((goal - now) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
                double a = now + Math.clamp(turn, -0.09, 0.09);
                next = new Vec3(p.getX() + Math.cos(a) * ROOM, getY(), p.getZ() + Math.sin(a) * ROOM);
            }
            if (next.subtract(night.position()).horizontalDistance() < NightEntity.RADIUS - 2) setPos(next);
        }
        float off = Math.abs(Mth.degreesDifference(getYRot(), yaw(to)));
        if (t < 7 || off > 26 || d > ARM + 1.8) return;
        Vec3 lead = mark.position().add(mark.getDeltaMovement().multiply(6, 0, 6)).subtract(position()).multiply(1, 0, 1), at = position().add(lead.normalize().scale(Math.min(lead.length(), ARM + 1.4)));
        entityData.set(AIM, new Vec3(at.x, night.getY(), at.z).toVector3f());
        right = !right;
        sound(ModRegistry.S_GIANT.get(), 3, last ? 0.8f : 1.25f);
        go(last ? BOTH : right ? RIGHT : LEFT);
    }

    /** Whoever has the most company. */
    private LivingEntity crowd(ServerLevel level, ServerPlayer p) {
        List<LivingEntity> all = level.getEntitiesOfClass(LivingEntity.class, night.getBoundingBox().inflate(NightEntity.RADIUS), e -> Combat.canHarm(p, e) && night.contains(e.position(), 0));
        LivingEntity best = null;
        double most = -1;
        for (LivingEntity e : all) {
            double n = -e.distanceTo(this) * 0.04 + (e == mark ? 0.5 : 0);
            for (LivingEntity o : all) if (o.distanceToSqr(e) < 16) n++;
            if (n > most || best == null) {
                most = n;
                best = e;
            }
        }
        return best;
    }

    private void strike(ServerLevel level, ServerPlayer p, boolean both) {
        Vec3 at = aim();
        double reach = both ? 8.5 : 4.4;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(reach, 6, reach), e -> Combat.canHarm(p, e))) {
            Vec3 out = e.position().subtract(at).multiply(1, 0, 1);
            double d = out.length();
            if (d > reach) continue;
            boolean under = d < (both ? 4.4 : 2.6);
            hurt(e, (both ? 38 : 20) * (under ? 1 : 0.55f));
            if (!e.isAlive()) continue;
            if (under) Combat.spike(p, e, new Vec3(0, -1.8, 0));
            else Combat.launch(p, e, out.normalize().scale(both ? 1.5 : 1).add(0, 0.7, 0));
        }
        Destruction.sphere(level, p, at.add(0, -0.6, 0), both ? 4 : 2.7, 6, 0);
        fx(Fx.GIANT_SLAM, at, new Vec3(0, 1, 0), both ? 2 : 1);
        level.playSound(null, at.x, at.y, at.z, ModRegistry.S_GIANT_SLAM.get(), getSoundSource(), 5, both ? 0.8f : 1.05f);
    }
}

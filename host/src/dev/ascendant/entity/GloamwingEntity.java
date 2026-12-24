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

import java.util.HashSet;
import java.util.Set;

/** The hounds and the owl at once: runs everyone down, wheels round overhead, and comes back for whoever it was after. */
public class GloamwingEntity extends ShadeEntity {
    public static final int RISE = 0, CHARGE = 1, WHEEL = 2, STOOP = 3, SINK = 4;
    public static final int UP = 12, RUN = 15, TURN = 15, FALL = 5, DOWN = 14;
    private static final EntityDataAccessor<Integer> CASTER = SynchedEntityData.defineId(GloamwingEntity.class, EntityDataSerializers.INT);
    private Vec3 dir = Vec3.ZERO, from = Vec3.ZERO, over = Vec3.ZERO, mark = Vec3.ZERO;
    private final Set<LivingEntity> struck = new HashSet<>();

    public GloamwingEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(CASTER, -1);
    }

    public int caster() { return entityData.get(CASTER); }

    public static void loose(ServerPlayer by, LivingEntity at) {
        GloamwingEntity e = new GloamwingEntity(ModRegistry.GLOAMWING.get(), by.level());
        e.setOwner(by);
        e.entityData.set(CASTER, by.getId());
        e.hunt(at);
        Vec3 look = by.getLookAngle(), flat = look.multiply(1, 0, 1).normalize();
        e.setPos(floor(by, by.position().add(flat.scale(2.6)), 2, 6));
        e.dir = at == null ? flat : at.position().subtract(e.position()).multiply(1, 0, 1).normalize();
        e.mark = at != null ? at.position() : floor(by, by.position().add(flat.scale(17)), 3, 12);
        e.setYRot(yaw(e.dir));
        by.level().addFreshEntity(e);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone()) {
            discard();
            return;
        }
        ServerPlayer p = owner();
        int t = in();
        if (prey != null && prey.isAlive()) mark = prey.position();
        switch (state()) {
            case RISE -> {
                if (t < UP) return;
                sound(ModRegistry.S_GLOAMWING.get(), 2.2f, 1);
                go(CHARGE);
            }
            case CHARGE -> {
                if (t < 6 && prey != null) dir = dir.lerp(mark.subtract(position()).multiply(1, 0, 1).normalize(), 0.3).normalize();
                Vec3 next = position().add(dir.scale(Math.min(1.7, 0.7 + t * 0.2))), ground = floor(p, next, 1.6, 2.5);
                setPos(next.x, Mth.lerp(0.6, getY(), ground.y), next.z);
                face(dir, 30);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.3, 0.8, 1.3), e -> Combat.canHarm(p, e) && !struck.contains(e))) {
                    struck.add(e);
                    hurt(e, 14);
                    Vec3 out = e.position().subtract(position()).multiply(1, 0, 1);
                    // Whoever it is after goes straight up, to be met on the way down.
                    if (e.isAlive()) Combat.launch(p, e, e == prey ? new Vec3(dir.x * 0.5, 1.05, dir.z * 0.5) : dir.scale(1.0).add(out.normalize().scale(0.9)).add(0, 0.55, 0));
                    fx(Fx.SHADE_BITE, e.getBoundingBox().getCenter(), dir, 2);
                    sound(ModRegistry.S_PUNCH_HEAVY.get(), 1.2f, 0.8f);
                }
                if (t < RUN) return;
                from = position();
                over = mark.add(0, 10, 0);
                go(WHEEL);
            }
            case WHEEL -> {
                over = over.lerp(mark.add(0, 10, 0), 0.4);
                double u = Math.clamp((t + 1) / (double) TURN, 0, 1), v = 1 - u;
                Vec3 way = from.add(dir.scale(9)).add(0, 9, 0), was = position();
                setPos(from.scale(v * v).add(way.scale(2 * u * v)).add(over.scale(u * u)));
                Vec3 d = position().subtract(was);
                face(d, 40);
                setXRot(Mth.approachDegrees(getXRot(), pitch(d), 20));
                if (t < TURN) return;
                from = position();
                mark = floor(p, mark, 1, 12);
                go(STOOP);
            }
            case STOOP -> {
                float k = Math.clamp((t + 1) / (float) FALL, 0, 1);
                setPos(from.lerp(mark, k * k));
                setXRot(80);
                if (t < FALL) return;
                setXRot(0);
                crash(level, p);
                go(SINK);
            }
            default -> { if (t >= DOWN) discard(); }
        }
    }

    private void crash(ServerLevel level, ServerPlayer p) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4.6, 3.5, 4.6), e -> Combat.canHarm(p, e))) {
            Vec3 out = e.position().subtract(position()).multiply(1, 0, 1);
            boolean under = e == prey || out.length() < 1.6;
            hurt(e, under ? 20 : 11);
            if (!e.isAlive()) continue;
            if (under) Combat.spike(p, e, new Vec3(0, -1.6, 0));
            else Combat.launch(p, e, out.normalize().scale(1.1).add(0, 0.6, 0));
        }
        Destruction.sphere(level, p, position().add(0, -0.4, 0), 2.6, 5, 0.1f);
        fx(Fx.SHADE_CRASH, position(), new Vec3(0, 1, 0), 1.5f);
        sound(ModRegistry.S_SHADE_CRASH.get(), 3, 1);
    }
}

package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.sans.Sans;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;

/** A bone. It hurts for as long as it is touching you, which is the whole trouble with it. */
public class BoneEntity extends PowerEntity {
    /** Thrown, stood in whatever it hit, out of a surface and back in again, and standing up but on the move. */
    public static final int SHOT = 0, STUCK = 1, RISE = 2, SLIDE = 3;
    /** Ticks it takes one to come all the way out, and to go back. */
    public static final int UP = 2, DOWN = 4;
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(BoneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WAIT = SynchedEntityData.defineId(BoneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HOLD = SynchedEntityData.defineId(BoneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(BoneEntity.class, EntityDataSerializers.FLOAT);
    /** The way it points. */
    private static final EntityDataAccessor<org.joml.Vector3fc> WAY = SynchedEntityData.defineId(BoneEntity.class, EntityDataSerializers.VECTOR3);
    /** When each body was last hurt by a bone that stands still: a dozen of them together are one floor, not a dozen floors. */
    private static final Map<LivingEntity, Long> STOOD = new WeakHashMap<>();

    private float damage = 1;
    private int stuck;

    public BoneEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(MODE, SHOT);
        b.define(WAIT, 0);
        b.define(HOLD, 0);
        b.define(LENGTH, 1f);
        b.define(WAY, new Vector3f(0, 1, 0));
    }

    public int mode() { return entityData.get(MODE); }
    public int delay() { return entityData.get(WAIT); }
    public float length() { return entityData.get(LENGTH); }
    public Vec3 way() { return new Vec3(entityData.get(WAY)); }

    /** How much of it is out, 0..1. */
    public float out(float partial) {
        if (mode() < RISE) return 1;
        float t = tickCount + partial - delay();
        return Math.clamp(Math.min(t / UP, (delay() + entityData.get(HOLD) + UP + DOWN - tickCount - partial) / DOWN), 0, 1);
    }

    private static BoneEntity make(ServerPlayer by, int mode, Vec3 at, Vec3 way, float length, float damage) {
        BoneEntity b = new BoneEntity(ModRegistry.BONE.get(), by.level());
        b.setOwner(by);
        b.entityData.set(MODE, mode);
        b.entityData.set(LENGTH, length);
        b.entityData.set(WAY, way.normalize().toVector3f());
        b.damage = damage;
        b.setPos(at);
        return b;
    }

    public static void shoot(ServerPlayer by, Vec3 from, Vec3 velocity, float length) {
        BoneEntity b = make(by, SHOT, from, velocity, length, 1);
        b.setDeltaMovement(velocity);
        by.level().addFreshEntity(b);
    }

    /** Out of a floor, a wall or a ceiling. */
    public static void rise(ServerPlayer by, Vec3 surface, Vec3 normal, float length, int wait, int hold) {
        BoneEntity b = make(by, RISE, surface, normal, length, 1);
        b.entityData.set(WAIT, wait);
        b.entityData.set(HOLD, hold);
        by.level().addFreshEntity(b);
    }

    public static void slide(ServerPlayer by, Vec3 floor, Vec3 velocity, float length) {
        BoneEntity b = make(by, SLIDE, floor, new Vec3(0, 1, 0), length, 1.2f);
        b.entityData.set(HOLD, 26);
        b.setDeltaMovement(velocity);
        by.level().addFreshEntity(b);
    }

    /** A patch of them. */
    public static void grid(ServerPlayer by, Vec3 floor, int radius, int wait, float length) {
        for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
            if (x * x + z * z > radius * radius + 1) continue;
            Vec3 at = ShadeEntity.floor(by, floor.add(x * 0.85, 0, z * 0.85), 1.5, 4);
            rise(by, at, new Vec3(0, 1, 0), length * (0.75f + 0.25f * ((x + z) & 1)), wait + (Math.abs(x) + Math.abs(z)) / 2, 11);
        }
    }

    /** Bars. */
    public static void cage(ServerPlayer by, Vec3 floor, double radius, int n, int hold) {
        for (int i = 0; i < n; i++) {
            Vec3 at = ShadeEntity.floor(by, floor.add(new Vec3(radius, 0, 0).yRot((float) (Math.PI * 2 * i / n))), 1.5, 4);
            rise(by, at, new Vec3(0, 1, 0), i % 2 == 0 ? 2.9f : 2.4f, 1 + i % 3, hold);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone()) {
            discard();
            return;
        }
        switch (mode()) {
            case SHOT -> fly(level);
            case STUCK -> { if (++stuck > 9) discard(); }
            default -> {
                if (tickCount > delay() + entityData.get(HOLD) + UP + DOWN) {
                    discard();
                    return;
                }
                if (mode() == SLIDE) {
                    Vec3 to = position().add(getDeltaMovement());
                    if (Combat.clip(this, position().add(0, 1.2, 0), to.add(0, 1.2, 0)).getType() != HitResult.Type.MISS) {
                        discard();
                        return;
                    }
                    setPos(ShadeEntity.floor(this, to, 1.2, 2.5));
                }
                float k = out(0);
                if (k > 0.2f) stand(level, k);
            }
        }
    }

    private void fly(ServerLevel level) {
        Vec3 from = position(), v = getDeltaMovement(), dir = v.normalize(), half = dir.scale(length() * 0.5);
        HitResult hit = Combat.clip(this, from, from.add(v).add(half));
        boolean wall = hit.getType() != HitResult.Type.MISS;
        Vec3 to = wall ? hit.getLocation().subtract(half.scale(0.6)) : from.add(v);
        for (LivingEntity e : touching(level, from.subtract(half), to.add(half), 0.22)) {
            if (Sans.hurt(owner(), this, e, damage)) Combat.shove(e, e.getDeltaMovement().scale(0.8).add(dir.scale(0.06)));
        }
        setPos(to);
        if (wall) {
            entityData.set(MODE, STUCK);
            setDeltaMovement(Vec3.ZERO);
            Net.fx(level, Fx.BONE_CHIP, hit.getLocation(), dir.scale(-1), 0.6f, owner());
            level.playSound(null, blockPosition(), ModRegistry.S_BONE_HIT.get(), getSoundSource(), 0.5f, 1.1f + random.nextFloat() * 0.3f);
        } else if (tickCount > 34) discard();
    }

    private void stand(ServerLevel level, float k) {
        Vec3 way = way();
        long now = level.getGameTime();
        boolean moving = mode() == SLIDE;
        for (LivingEntity e : touching(level, position(), position().add(way.scale(length() * k)), 0.24)) {
            Long last = moving ? null : STOOD.get(e);
            if (last != null && now - last < 2 && now >= last) continue;
            if (!moving) STOOD.put(e, now);
            if (!Sans.hurt(owner(), this, e, damage)) continue;
            if (moving) Combat.shove(e, getDeltaMovement().scale(0.35).add(0, 0.12, 0));
            // Only the first touch lifts anybody.
            else if (tickCount <= delay() + UP + 1 && way.y > 0.5) Combat.shove(e, new Vec3(0, 0.34, 0));
        }
    }

    private java.util.List<LivingEntity> touching(ServerLevel level, Vec3 a, Vec3 b, double fat) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(a, b).inflate(fat + 0.1), e -> Combat.canHarm(owner(), e) && (e.getBoundingBox().inflate(fat).contains(a) || e.getBoundingBox().inflate(fat).clip(a, b).isPresent()));
    }
}

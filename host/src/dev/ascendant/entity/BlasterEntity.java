package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.flowery.Flowery;
import dev.ascendant.hero.sans.Sans;
import dev.ascendant.hero.sans.SansAbilities;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The skull of something that breathed light, and still does. */
public class BlasterEntity extends PowerEntity {
    /** Ticks it takes to swing in, open its mouth before a shot, and leave after one. */
    public static final int ARRIVE = 7, OPEN = 7, LEAVE = 14;
    public static final double RANGE = 52;
    private static final EntityDataAccessor<org.joml.Vector3fc> AIM = SynchedEntityData.defineId(BlasterEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(BlasterEntity.class, EntityDataSerializers.FLOAT);
    /** The tick of its life the shot goes off on, or -1 for whenever he lets go. */
    private static final EntityDataAccessor<Integer> FIRE = SynchedEntityData.defineId(BlasterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BEAM = SynchedEntityData.defineId(BlasterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(BlasterEntity.class, EntityDataSerializers.INT);
    /** Where it hangs round him while it is held, or -1 if it never was. */
    private static final EntityDataAccessor<Integer> INDEX = SynchedEntityData.defineId(BlasterEntity.class, EntityDataSerializers.INT);

    private float damage = 0.7f;

    public BlasterEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(AIM, new Vector3f(0, 0, 1));
        b.define(SIZE, 1f);
        b.define(FIRE, -1);
        b.define(BEAM, 14);
        b.define(OWNER, -1);
        b.define(INDEX, -1);
    }

    public Vec3 aim() { return new Vec3(entityData.get(AIM)); }
    public float size() { return entityData.get(SIZE); }
    public int fireAt() { return entityData.get(FIRE); }
    public int beam() { return entityData.get(BEAM); }
    public int index() { return entityData.get(INDEX); }
    public boolean waiting() { return fireAt() < 0; }

    /** Ticks since the shot went off. Below zero before it. */
    public float since(float partial) { return waiting() ? -100 : tickCount + partial - fireAt(); }
    public boolean firing(float partial) { float t = since(partial); return t >= 0 && t < beam(); }

    /** Where the light comes out. */
    public Vec3 mouth(float partial) { return getPosition(partial).add(aim().scale(0.7 * size())); }

    private static BlasterEntity make(ServerPlayer by, Vec3 at, Vec3 aim, float size, int beam, float damage) {
        BlasterEntity b = new BlasterEntity(ModRegistry.BLASTER.get(), by.level());
        b.setOwner(by);
        b.entityData.set(OWNER, by.getId());
        b.entityData.set(AIM, aim.normalize().toVector3f());
        b.entityData.set(SIZE, size);
        b.entityData.set(BEAM, beam);
        b.damage = damage;
        b.setPos(at);
        return b;
    }

    public static void hold(ServerPlayer by, int index) {
        BlasterEntity b = make(by, by.getEyePosition(), by.getLookAngle(), 1, 14, 0.7f);
        b.entityData.set(INDEX, index);
        b.setPos(b.post());
        by.level().addFreshEntity(b);
    }

    /** @param damage for every tick somebody is in the light, all of which count */
    public static void place(ServerPlayer by, Vec3 at, Vec3 towards, float size, int wait, int beam, float damage) {
        BlasterEntity b = make(by, at, towards.subtract(at), size, beam, damage * 0.45f);
        b.entityData.set(FIRE, wait);
        by.level().addFreshEntity(b);
    }

    /** All of his that are still waiting for him, oldest first. */
    public static List<BlasterEntity> held(ServerPlayer p) {
        List<BlasterEntity> l = new ArrayList<>(p.level().getEntitiesOfClass(BlasterEntity.class, p.getBoundingBox().inflate(12), b -> b.owner() == p && b.waiting() && !b.isRemoved()));
        l.sort(Comparator.comparingInt(BlasterEntity::index));
        return l;
    }

    public void release(int delay) {
        if (waiting()) entityData.set(FIRE, Math.max(tickCount + 3, ARRIVE + OPEN - 2) + delay);
    }

    /** Over his shoulders: right, left, and then another pair higher up. */
    private Vec3 post() {
        ServerPlayer p = owner();
        int i = index(), s = i % 2 == 0 ? 1 : -1;
        Vec3 f = Vec3.directionFromRotation(0, p.getYRot()), side = new Vec3(-f.z, 0, f.x);
        return p.getEyePosition().add(side.scale(s * (i < 2 ? 1.9 : 1.15))).add(f.scale(i < 2 ? 0.2 : -0.5)).add(0, i < 2 ? 0.45 : 1.7, 0);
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
        if (index() >= 0) {
            if (waiting() && !HeroData.get(p).isActive(SansAbilities.BLASTER) && tickCount > 2) release(0);
            if (since(0) < 0) setPos(position().lerp(post(), 0.5));
            if (since(0) < beam()) {
                LivingEntity e = Flowery.target(p, HeroData.get(p), 40);
                Vec3 at = e != null ? e.getBoundingBox().getCenter() : Combat.ray(p, p.getEyePosition(), p.getLookAngle(), RANGE, 0, x -> false).getLocation();
                // Follows him quickly until it fires, and only leans after.
                Vec3 aim = aim().lerp(at.subtract(position()).normalize(), since(0) < 0 ? 0.6 : 0.10).normalize();
                entityData.set(AIM, aim.toVector3f());
            }
        }
        if (waiting()) return;
        int t = tickCount - fireAt();
        if (t == 0) {
            level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_BLASTER_FIRE.get(), getSoundSource(), 0.9f + 0.5f * size(), 1.12f - 0.12f * size());
            Net.fx(level, Fx.BLASTER_FIRE, mouth(0), aim(), size(), p);
        }
        if (t >= 0 && t < beam()) burn(level, p, t);
        // Knocked back by its own shot, and it keeps going.
        if (t >= 0) setPos(position().subtract(aim().scale(t < beam() ? 0.05 : 0.10 * (t - beam()))));
        if (t > beam() + LEAVE) discard();
    }

    private void burn(ServerLevel level, ServerPlayer p, int t) {
        Vec3 from = mouth(0), aim = aim();
        HitResult hit = Combat.clip(this, from, from.add(aim.scale(RANGE)));
        Vec3 to = hit.getLocation();
        double fat = 0.42 * size();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(fat + 0.2), e -> Combat.canHarm(p, e))) {
            AABB box = e.getBoundingBox().inflate(fat);
            if (!box.contains(from) && box.clip(from, to).isEmpty()) continue;
            if (Sans.hurt(p, this, e, damage)) Combat.shove(e, e.getDeltaMovement().scale(0.8).add(aim.scale(0.05)));
        }
        if (hit.getType() != HitResult.Type.MISS && t == 1) Destruction.sphere(level, p, to, 0.9 * size(), 2.5f, 0.2f);
    }
}

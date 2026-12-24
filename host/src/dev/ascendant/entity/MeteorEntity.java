package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.caldera.Caldera;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Maximum: Meteor. It stays where it will land, and the sky does the rest. */
public class MeteorEntity extends PowerEntity {
    public static final int DROP = 46;
    public static final float SIZE = 4.6f;
    private static final double HEIGHT = 74, REACH = 13;
    private static final EntityDataAccessor<org.joml.Vector3fc> FROM = SynchedEntityData.defineId(MeteorEntity.class, EntityDataSerializers.VECTOR3);

    public MeteorEntity(EntityType<?> type, Level level) { super(type, level); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(FROM, new Vector3f(0, (float) HEIGHT, 0)); }

    public static void call(ServerPlayer by, Vec3 floor) {
        MeteorEntity m = new MeteorEntity(ModRegistry.METEOR.get(), by.level());
        m.setOwner(by);
        m.setPos(floor);
        // Over his shoulder, so that he gets to watch it go past.
        Vec3 back = by.position().subtract(floor).multiply(1, 0, 1);
        back = back.lengthSqr() < 1 ? by.getLookAngle().multiply(-1, 0, -1).normalize() : back.normalize();
        m.entityData.set(FROM, new Vector3f((float) back.x * 34, (float) HEIGHT, (float) back.z * 34));
        by.level().addFreshEntity(m);
    }

    public Vec3 from() { return new Vec3(entityData.get(FROM)); }

    /** The middle of the rock, from the spot it is going to hit. */
    public Vec3 rock(float t) {
        double k = 1 - t / DROP;
        return from().scale(Math.max(-0.01, k * (0.55 + 0.45 * k))).add(0, SIZE * 0.55, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone()) {
            discard();
            return;
        }
        if (tickCount == DROP - 24) level.playSound(null, getX(), getY() + 10, getZ(), ModRegistry.S_METEOR_FALL.get(), getSoundSource(), 5, 1);
        if (tickCount < DROP) return;
        ServerPlayer by = owner();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(REACH), e -> Combat.canHarm(by, e))) {
            Vec3 out = e.position().subtract(position());
            double d = out.length();
            if (d > REACH) continue;
            if (Caldera.hurt(by, this, e, (float) (46 * (1 - 0.75 * d / REACH)), 200)) Combat.launch(by, e, out.multiply(1, 0, 1).normalize().scale(1.7 * (1 - d / 20)).add(0, 0.9, 0));
        }
        Destruction.sphere(level, by, position().add(0, 0.6, 0), 7, 8, 0.01f);
        Destruction.kindle(level, by, position(), 10, 0.10f);
        Net.fx(level, Fx.METEOR_HIT, position(), new Vec3(0, 1, 0), 1, this);
        level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_METEOR_HIT.get(), getSoundSource(), 7, 1);
        discard();
    }
}

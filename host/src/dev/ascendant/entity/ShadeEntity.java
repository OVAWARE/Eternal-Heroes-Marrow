package dev.ascendant.entity;

import dev.ascendant.core.AscendantConfig;
import dev.ascendant.core.Combat;
import dev.ascendant.core.Fx;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Something that lives in Gloam's shadow and has been let out of it. Always doing exactly one thing; the client poses it from that. */
public abstract class ShadeEntity extends PowerEntity {
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(ShadeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PREY = SynchedEntityData.defineId(ShadeEntity.class, EntityDataSerializers.INT);
    private int since;
    protected LivingEntity prey;

    protected ShadeEntity(EntityType<?> type, Level level) {
        super(type, level);

    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(STATE, 0);
        b.define(PREY, -1);
    }

    public int state() { return entityData.get(STATE); }
    /** Ticks into whatever it is doing now. */
    public float in(float partial) { return tickCount - since + partial; }
    protected int in() { return tickCount - since; }

    protected void go(int state) {
        since = tickCount;
        entityData.set(STATE, state);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key) && level().isClientSide()) since = tickCount;
    }

    protected void hunt(LivingEntity e) {
        prey = e;
        entityData.set(PREY, e == null ? -1 : e.getId());
    }

    public LivingEntity prey() { return level().getEntity(entityData.get(PREY)) instanceof LivingEntity l ? l : null; }

    protected boolean hurt(LivingEntity e, float damage) {
        e.setInvulnerableTime(0);
        return e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(this, owner(), Combat.SHADOW), AscendantConfig.damage(damage));
    }

    protected void sound(SoundEvent s, float volume, float pitch) { level().playSound(null, getX(), getY(), getZ(), s, getSoundSource(), volume, pitch); }
    protected void fx(Fx fx, Vec3 at, Vec3 dir, float scale) { Net.fx((ServerLevel) level(), fx, at, dir, scale, owner()); }

    /** Brings someone along without letting go of them. */
    protected static void carry(LivingEntity e, Vec3 to) {
        Vec3 d = to.subtract(e.position());
        if (d.length() > 2.6) d = d.normalize().scale(2.6);
        e.resetFallDistance();
        e.needsSync = true;
        if (e instanceof Player) {
            // They move themselves; all this can do is insist.
            e.setDeltaMovement(d.scale(0.9));
            e.syncVelocity = true;
        } else {
            e.setDeltaMovement(Vec3.ZERO);
            e.move(net.minecraft.world.entity.MoverType.SELF, d);
        }
    }

    /** The ground at or under a spot, or the spot itself if there is none for a long way. */
    public static Vec3 floor(net.minecraft.world.entity.Entity by, Vec3 near, double up, double down) {
        var hit = Combat.clip(by, near.add(0, up, 0), near.add(0, -down, 0));
        return hit.getType() == HitResult.Type.MISS ? near : hit.getLocation();
    }

    protected static float yaw(Vec3 dir) { return (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90; }
    protected static float pitch(Vec3 dir) { return (float) -(Mth.atan2(dir.y, dir.horizontalDistance()) * Mth.RAD_TO_DEG); }
    protected void face(Vec3 dir, float most) {
        if (dir.lengthSqr() < 1e-5) return;
        setYRot(Mth.approachDegrees(getYRot(), yaw(dir), most));
    }
}

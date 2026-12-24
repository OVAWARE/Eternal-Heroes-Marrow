package dev.ascendant.entity;

import dev.ascendant.core.Anchors;
import dev.ascendant.core.AscendantConfig;
import dev.ascendant.core.Combat;
import dev.ascendant.core.Fx;
import dev.ascendant.core.ModRegistry;
import dev.ascendant.net.Net;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** A net strung between whatever blocks are near. Holds on to anyone it doesn't know and throws back anyone it does. */
public class NetEntity extends PowerEntity {
    public static final float RADIUS = 4;
    /** Lines holding it up. */
    public static final int LINES = 8;
    public static final int OPEN = 6, LIFE = 200, FADE = 8;
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(NetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STRUCK = SynchedEntityData.defineId(NetEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<String> TIES = SynchedEntityData.defineId(NetEntity.class, EntityDataSerializers.STRING);

    private final Map<Entity, Integer> caught = new HashMap<>();
    /** Client: ticks since something last landed in it. */
    public int since = 99;

    public NetEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(OWNER, -1).define(STRUCK, 0).define(TIES, "{}"); }

    public void tie(Vec3[] anchors) { entityData.set(TIES, Anchors.write(new CompoundTag(), position(), anchors).toString()); }
    /** What line {@code i} is stuck to, from the middle of the net, or null if it found nothing. */
    public Vec3 tied(int i) { return Anchors.read(dev.ascendant.core.Anchors.decode(entityData.get(TIES)), i); }

    public void aim(Vec3 normal, int owner) {
        entityData.set(OWNER, owner);
        setYRot((float) (Mth.atan2(normal.z, normal.x) * Mth.RAD_TO_DEG) - 90);
        setXRot((float) -(Mth.atan2(normal.y, normal.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    public Vec3 normal() { return Vec3.directionFromRotation(getXRot(), getYRot()); }
    public boolean ownedBy(Entity e) { return entityData.get(OWNER) == e.getId(); }

    public float open(float partial) {
        float t = tickCount + partial, in = Math.clamp(t / OPEN, 0, 1), out = Math.clamp((LIFE + FADE - t) / FADE, 0, 1);
        return in * (2 - in) * out;
    }

    /** Whether a box moving by {@code v} goes through the net this tick. */
    public boolean crosses(AABB box, Vec3 v) {
        if (tickCount < OPEN - 2 || tickCount > LIFE) return false;
        Vec3 n = normal(), rel = box.getCenter().subtract(position());
        double half = (Math.abs(n.x) * box.getXsize() + Math.abs(n.y) * box.getYsize() + Math.abs(n.z) * box.getZsize()) * 0.5 + 0.12;
        double now = rel.dot(n), next = now + v.dot(n);
        return rel.subtract(n.scale(now)).length() < RADIUS + 0.3 && (Math.abs(now) < half || Math.abs(next) < half || now * next < 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STRUCK.equals(key) && tickCount > 1) since = 0;
    }

    @Override
    public void tick() {
        super.tick();
        since++;
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || tickCount > LIFE + FADE) {
            discard();
            return;
        }
        Vec3 n = normal();
        for (Entity e : level.getEntities(this, new AABB(position(), position()).inflate(RADIUS + 2))) {
            if (!crosses(e.getBoundingBox(), e.getDeltaMovement())) continue;
            if (e instanceof Projectile shot) {
                if (shot.getOwner() == owner()) continue;
                shot.discard();
                struck(level, e.position(), n);
            } else if (e instanceof LivingEntity l && Combat.canHarm(owner(), l)) {
                Integer last = caught.get(l);
                if (last != null && tickCount - last < 60) continue;
                caught.put(l, tickCount);
                Combat.shove(l, l.getDeltaMovement().scale(-0.2));
                l.hurtServer((net.minecraft.server.level.ServerLevel) l.level(), Combat.source(this, owner(), Combat.THREAD), AscendantConfig.damage(4));
                ThreadEntity.wrap(owner(), l, 60);
                struck(level, l.getBoundingBox().getCenter(), n);
            }
        }
    }

    private void struck(ServerLevel level, Vec3 at, Vec3 n) {
        entityData.set(STRUCK, entityData.get(STRUCK) + 1);
        Net.fx(level, Fx.NET_CATCH, at, n, 1, owner());
        level.playSound(null, blockPosition(), ModRegistry.S_NET_BOUNCE.get(), getSoundSource(), 1, 0.85f + random.nextFloat() * 0.1f);
    }
}

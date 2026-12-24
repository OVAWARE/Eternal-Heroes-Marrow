package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.crease.Crease;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/** Two places with no distance between them. Whatever goes into either end comes out of the other still going the same way. */
public final class GateEntity extends PowerEntity {
    public static final float RADIUS = 1.35f;
    public static final int OPEN = 9, LIFE = 320, CLOSE = 9;
    private static final EntityDataAccessor<org.joml.Vector3fc> FAR = SynchedEntityData.defineId(GateEntity.class, EntityDataSerializers.VECTOR3);
    /** How old it was when it started to close, or -1. */
    private static final EntityDataAccessor<Integer> SHUT = SynchedEntityData.defineId(GateEntity.class, EntityDataSerializers.INT);
    private static final Set<GateEntity> ACTIVE = new HashSet<>();
    /** Who has just been through, so that they don't go straight back. */
    private final Map<Entity, Integer> through = new HashMap<>();

    public GateEntity(EntityType<?> type, Level level) {
        super(type, level);

    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(FAR, new Vector3f());
        b.define(SHUT, -1);
    }

    public static void open(ServerPlayer by, Vec3 near, Vec3 far) {
        GateEntity g = new GateEntity(ModRegistry.GATE.get(), by.level());
        g.setOwner(by);
        g.setPos(near);
        g.entityData.set(FAR, far.subtract(near).toVector3f());
        by.level().addFreshEntity(g);
        // They are standing right at it; let them walk in rather than be swallowed.
        g.through.put(by, 6);
    }

    public static GateEntity of(ServerPlayer p) {
        for (GateEntity g : ACTIVE) if (g.owner() == p && g.entityData.get(SHUT) < 0 && !g.isRemoved()) return g;
        return null;
    }

    public Vec3 far() { return position().add(new Vec3(entityData.get(FAR))); }

    /** 0 shut, 1 as wide as it gets. */
    public float wide(float partial) {
        float t = tickCount + partial, in = Math.min(1, t / OPEN), out = entityData.get(SHUT) < 0 ? 0 : Math.min(1, Math.max(0, t - entityData.get(SHUT)) / CLOSE);
        in = 1 - (1 - in) * (1 - in) * (1 - in);
        return in * (1 - out * out);
    }

    public void shut() {
        if (entityData.get(SHUT) >= 0) return;
        entityData.set(SHUT, tickCount);
        for (Vec3 at : new Vec3[]{position(), far()}) level().playSound(null, at.x, at.y, at.z, ModRegistry.S_SHORTCUT_CLOSE.get(), getSoundSource(), 1.2f, 1);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        ACTIVE.add(this);
        int shut = entityData.get(SHUT);
        if (shut >= 0) {
            if (tickCount > shut + CLOSE) discard();
            return;
        }
        if (tickCount >= LIFE || ownerGone()) {
            shut();
            return;
        }
        for (Iterator<Map.Entry<Entity, Integer>> i = through.entrySet().iterator(); i.hasNext(); ) {
            var e = i.next();
            if (e.getValue() <= 1) i.remove();
            else e.setValue(e.getValue() - 1);
        }
        if (tickCount < OPEN - 3) return;
        pass(level, position(), far());
        pass(level, far(), position());
    }

    private void pass(ServerLevel level, Vec3 in, Vec3 out) {
        for (Entity e : level.getEntities(this, new AABB(in, in).inflate(5), e -> !(e instanceof PowerEntity) && !e.isPassenger() && !through.containsKey(e) && (e instanceof LivingEntity || e instanceof Projectile || e instanceof ItemEntity || e.isPushable()))) {
            if (Crease.holds(e) || Grab.isHeld(e) || ImprintEntity.holds(e)) continue;
            Vec3 mid = e.getBoundingBox().getCenter(), v = e instanceof ServerPlayer p ? HeroData.get(p).motion : e.getDeltaMovement();
            if (e instanceof ServerPlayer p && HeroData.get(p).hero() == null) v = p.getKnownMovement();
            boolean shot = e instanceof Projectile;
            // Anything fast may be past it by the next time anybody looks.
            Vec3 on = mid.add(shot ? v : Vec3.ZERO), line = on.subtract(mid);
            double k = line.lengthSqr() < 1e-6 ? 0 : Math.max(0, Math.min(1, in.subtract(mid).dot(line) / line.lengthSqr()));
            if (mid.add(line.scale(k)).distanceTo(in) > RADIUS * (shot ? 1.1 : 0.82) + e.getBbWidth() * 0.2) continue;
            go(level, e, in, out, v);
        }
    }

    private void go(ServerLevel level, Entity e, Vec3 in, Vec3 out, Vec3 v) {
        Vec3 way = v.lengthSqr() > 0.002 ? v.normalize() : in.subtract(e.getBoundingBox().getCenter()).multiply(1, 0, 1).normalize();
        if (way.lengthSqr() < 0.5) way = e.getLookAngle();
        double half = e.getBbHeight() / 2;
        Vec3 to = null;
        // Out of the far side, going on the way they were; if there is something there, then any side at all.
        double yaw = Math.atan2(way.z, way.x);
        for (int i = 0; i < 8 && to == null; i++) {
            double a = yaw + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * Math.PI / 4;
            Vec3 w = i == 0 ? way : new Vec3(Math.cos(a), 0, Math.sin(a));
            for (double lift : new double[]{0, 0.7, 1.4}) {
                Vec3 feet = out.add(w.scale(RADIUS + 0.35 + e.getBbWidth() * 0.5)).add(0, lift - half, 0);
                if (e instanceof Projectile || level.noCollision(e, e.getDimensions(e.getPose()).makeBoundingBox(feet))) {
                    to = feet;
                    break;
                }
            }
        }
        if (to == null) to = out.add(0, -half, 0);
        through.put(e, 14);
        Vec3 going = e instanceof Projectile ? e.getDeltaMovement() : v.add(way.scale(0.12));
        if (going.length() > 3.5 && !(e instanceof Projectile)) going = going.normalize().scale(3.5);
        Crease.put(e, to, going);
        if (e instanceof net.minecraft.world.entity.Mob m) m.getNavigation().stop();
        Net.fx(level, Fx.WARPED, in, way, 0, e);
        Net.fx(level, Fx.WARPED, out, way, 1, e);
        level.playSound(null, in.x, in.y, in.z, ModRegistry.S_SHORTCUT_PASS.get(), getSoundSource(), 0.9f, 1.1f);
        level.playSound(null, out.x, out.y, out.z, ModRegistry.S_SHORTCUT_PASS.get(), getSoundSource(), 0.9f, 1);
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        ACTIVE.remove(this);
    }
}

package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.crease.Crease;
import dev.ascendant.net.Net;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** A room the size of a fist, with people in it. It sits on his hand until he throws it, and then it is not that size any more. */
public final class PocketEntity extends PowerEntity {
    private static final EntityDataAccessor<String> WHO = SynchedEntityData.defineId(PocketEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> HOLDER = SynchedEntityData.defineId(PocketEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SQUEEZED = SynchedEntityData.defineId(PocketEntity.class, EntityDataSerializers.INT);
    private static final Map<LivingEntity, PocketEntity> HELD = new WeakHashMap<>();
    private static boolean itself;

    private final List<LivingEntity> in = new ArrayList<>();
    private int flying;

    public PocketEntity(EntityType<?> type, Level level) {
        super(type, level);

    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(WHO, "{}");
        b.define(HOLDER, -1);
        b.define(SQUEEZED, -100);
    }

    public static boolean holds(Entity e) { return !HELD.isEmpty() && e instanceof LivingEntity l && HELD.containsKey(l); }
    /** Nothing from out here reaches in there. */
    public static boolean shelters(Entity e) { return !itself && holds(e); }

    public static PocketEntity of(ServerPlayer p) {
        for (PocketEntity k : HELD.values()) if (k.owner() == p && k.flying == 0) return k;
        return null;
    }

    public static void open(ServerPlayer by, List<LivingEntity> who) {
        PocketEntity k = new PocketEntity(ModRegistry.POCKET.get(), by.level());
        k.setOwner(by);
        k.setPos(by.getX(), by.getY() + 1, by.getZ());
        k.entityData.set(HOLDER, by.getId());
        for (LivingEntity e : who) {
            k.in.add(e);
            HELD.put(e, k);
            e.setDeltaMovement(Vec3.ZERO);
            e.stopRiding();
        }
        k.list();
        by.level().addFreshEntity(k);
    }

    private void list() {
        CompoundTag t = new CompoundTag();
        t.putIntArray("in", in.stream().mapToInt(Entity::getId).toArray());
        entityData.set(WHO, t.toString());
    }

    public int[] who() { return dev.ascendant.core.Anchors.decode(entityData.get(WHO)).getIntArray("in").orElseGet(() -> new int[0]); }
    /** Whose hand it is on, or -1 once it has been thrown. */
    public int holder() { return entityData.get(HOLDER); }
    /** Ticks since it was last squeezed. */
    public float squeezed(float partial) { return tickCount + partial - entityData.get(SQUEEZED); }
    public int count() { return in.size(); }

    private boolean hurt(LivingEntity e, float damage) {
        itself = true;
        try {
            return Crease.hurt(owner(), this, e, damage);
        } finally {
            itself = false;
        }
    }

    public boolean squeeze() {
        if (tickCount - entityData.get(SQUEEZED) < 9) return false;
        entityData.set(SQUEEZED, tickCount);
        for (LivingEntity e : List.copyOf(in)) hurt(e, 4);
        return true;
    }

    public void send(Vec3 from, Vec3 v) {
        flying = 1;
        entityData.set(HOLDER, -1);
        setPos(from);
        setDeltaMovement(v);
        needsSync = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            if (holder() < 0) setPos(position().add(getDeltaMovement()));
            return;
        }
        if (in.removeIf(e -> !e.isAlive() || e.isRemoved() || e.level() != level)) list();
        if (in.isEmpty()) {
            discard();
            return;
        }
        if (ownerGone()) {
            unfold(position(), Vec3.ZERO);
            return;
        }
        if (flying == 0) {
            setPos(owner().getX(), owner().getY() + 1, owner().getZ());
            if (tickCount > Crease.POCKET_TICKS || HeroData.get(owner()).hero() != Heroes.CREASE) unfold(owner().position().add(owner().getLookAngle().multiply(2, 0, 2)).add(0, 0.3, 0), Vec3.ZERO);
        } else {
            flying++;
            Vec3 v = getDeltaMovement(), from = position();
            HitResult hit = Combat.ray(owner(), from, v.normalize(), v.length(), 0.4, e -> e instanceof LivingEntity && Combat.canHarm(owner(), e) && !in.contains(e));
            if (hit.getType() != HitResult.Type.MISS || flying > 34) {
                unfold(hit.getType() == HitResult.Type.MISS ? from.add(v) : hit.getLocation().subtract(v.normalize().scale(0.6)), v);
                return;
            }
            setPos(from.add(v));
            setDeltaMovement(v.scale(0.99).add(0, -0.025, 0));
        }
        // They are wherever it is, or the game would forget about them.
        for (LivingEntity e : in) e.snapTo(getX(), getY(), getZ(), e.getYRot(), e.getXRot());
    }

    /** Full size, all of them, and there is only so much room. */
    public void unfold(Vec3 at, Vec3 v) {
        if (isRemoved() || !(level() instanceof ServerLevel level)) return;
        boolean thrown = v.lengthSqr() > 0;
        int n = in.size(), i = 0;
        for (LivingEntity e : List.copyOf(in)) {
            HELD.remove(e);
            double a = Math.PI * 2 * i++ / n + 0.6;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a)), to = at;
            for (double r = 1.1; r >= 0; r -= 0.55) {
                Vec3 q = at.add(out.scale(n == 1 ? 0 : r));
                q = ShadeEntity.floor(e, q, 0.3, 1.2);
                if (level.noCollision(e, e.getDimensions(e.getPose()).makeBoundingBox(q))) { to = q; break; }
            }
            Crease.put(e, to, Vec3.ZERO);
            if (!thrown || owner() == null) continue;
            Crease.hurt(owner(), this, e, 11);
            if (e.isAlive()) Combat.launch(owner(), e, out.scale(0.55).add(v.multiply(1, 0, 1).scale(0.35)).add(0, 0.55, 0));
        }
        if (thrown && owner() != null) for (LivingEntity o : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(3.2), o -> !in.contains(o) && Combat.canHarm(owner(), o))) {
            Crease.hurt(owner(), this, o, 11);
            Combat.launch(owner(), o, o.position().subtract(at).multiply(1, 0, 1).normalize().scale(0.8).add(0, 0.5, 0));
        }
        in.clear();
        Net.fx(level, Fx.UNPACKED, at.add(0, 0.8, 0), v, thrown ? 1 : 0.6f, owner());
        level.playSound(null, at.x, at.y, at.z, ModRegistry.S_POCKET_OUT.get(), getSoundSource(), 1.6f, 1);
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (level().isClientSide()) return;
        for (LivingEntity e : in) if (HELD.get(e) == this) HELD.remove(e);
    }
}

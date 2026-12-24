package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.jevil.Jevil;
import dev.ascendant.hero.jevil.JevilAbilities;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The Devilsknife: round and round its owner, out at somebody and back, or straight down. */
public class ScytheEntity extends PowerEntity {
    public static final int ORBIT = 0, OUT = 1, BACK = 2, FALL = 3;
    /** Falling: ticks to the ground, and how long it stays stuck there. */
    public static final int DROP = 15, STUCK = 14;
    public static final double HEIGHT = 24;
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(ScytheEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> INDEX = SynchedEntityData.defineId(ScytheEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(ScytheEntity.class, EntityDataSerializers.FLOAT);

    private LivingEntity target;
    private Vec3 floor = Vec3.ZERO;
    private int since;
    private float damage = 6;
    private final Map<Integer, Integer> struck = new HashMap<>();

    public ScytheEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(STATE, 0);
        b.define(INDEX, 0);
        b.define(SIZE, 1f);
    }

    public int state() { return entityData.get(STATE); }
    public int index() { return entityData.get(INDEX); }
    public float size() { return entityData.get(SIZE); }

    private static ScytheEntity make(ServerPlayer by, int state, Vec3 at, float size, float damage) {
        ScytheEntity s = new ScytheEntity(ModRegistry.SCYTHE.get(), by.level());
        s.setOwner(by);
        s.entityData.set(STATE, state);
        s.entityData.set(SIZE, size);
        s.damage = damage;
        s.setPos(at);
        return s;
    }

    public static void ring(ServerPlayer by) {
        for (int i = 0; i < 4; i++) {
            ScytheEntity s = make(by, ORBIT, by.position().add(0, 1, 0), 1, 5);
            s.entityData.set(INDEX, i);
            by.level().addFreshEntity(s);
        }
    }

    /** @param floor where it will hit */
    public static void drop(ServerPlayer by, Vec3 floor, float size, float damage) {
        ScytheEntity s = make(by, FALL, floor.add(0, HEIGHT, 0), size, damage);
        s.floor = floor;
        s.setYRot(by.getRandom().nextFloat() * 360);
        by.level().addFreshEntity(s);
    }

    public static List<ScytheEntity> held(ServerPlayer p) {
        List<ScytheEntity> l = p.level().getEntitiesOfClass(ScytheEntity.class, p.getBoundingBox().inflate(16), s -> s.owner() == p && s.state() == ORBIT && !s.isRemoved());
        l.sort(Comparator.comparingInt(ScytheEntity::index));
        return l;
    }

    public void hurl(LivingEntity at, Vec3 dir) {
        entityData.set(STATE, OUT);
        target = at;
        since = tickCount;
        damage = 8;
        struck.clear();
        setDeltaMovement(dir.scale(1.25));
        level().playSound(null, blockPosition(), ModRegistry.S_SCYTHE_THROW.get(), getSoundSource(), 1f, 0.95f + random.nextFloat() * 0.15f);
    }

    /** Where it is on its way round: four of them, all swinging out and all swinging in. */
    public static Vec3 orbit(int i, float t) {
        double a = t * 0.27 + i * Math.PI / 2, r = Math.min(1, t / 6.0) * (3.3 + 1.6 * Math.sin(t * 0.15 - 0.6));
        return new Vec3(Math.cos(a) * r, 0.9, Math.sin(a) * r);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || tickCount > 260) {
            discard();
            return;
        }
        ServerPlayer by = owner();
        switch (state()) {
            case ORBIT -> {
                if (!HeroData.get(by).isActive(JevilAbilities.DEVILSKNIFE) && tickCount > 3) {
                    discard();
                    return;
                }
                setPos(by.position().add(orbit(index(), tickCount)));
                cut(level, 1.3, 8);
            }
            case OUT, BACK -> {
                Vec3 to = state() == BACK ? by.getBoundingBox().getCenter() : target != null && target.isAlive() ? target.getBoundingBox().getCenter() : null, v = getDeltaMovement();
                if (state() == OUT && target != null && struck.containsKey(target.getId())) to = null;
                if (to != null) v = v.scale(0.72).add(to.subtract(position()).normalize().scale(0.42));
                if (state() == OUT && (tickCount - since > 15 || Combat.clip(this, position(), position().add(v)).getType() != HitResult.Type.MISS)) {
                    entityData.set(STATE, BACK);
                    since = tickCount;
                    struck.clear();
                    v = v.scale(-0.4);
                }
                setDeltaMovement(v);
                setPos(position().add(v));
                cut(level, 1.2, 60);
                if (state() == BACK && (distanceTo(by) < 1.8 || tickCount - since > 40)) discard();
            }
            default -> {
                if (tickCount < DROP) {
                    double k = tickCount / (double) DROP;
                    setPos(floor.add(0, HEIGHT * (1 - k * k), 0));
                    return;
                }
                setPos(floor);
                if (tickCount == DROP) land(level);
                if (tickCount > DROP + STUCK) discard();
            }
        }
    }

    private void cut(ServerLevel level, double reach, int again) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(reach, 0.8, reach), e -> Combat.canHarm(owner(), e))) {
            if (struck.getOrDefault(e.getId(), -99) > tickCount - again) continue;
            struck.put(e.getId(), tickCount);
            if (Jevil.hurt(owner(), this, e, damage)) Combat.shove(e, e.position().subtract(owner().position()).multiply(1, 0, 1).normalize().scale(0.22).add(0, 0.12, 0));
            Net.fx(level, Fx.CARD_HIT, e.getBoundingBox().getCenter(), new Vec3(0, 1, 0), 1, owner(), 4);
            level.playSound(null, e.blockPosition(), ModRegistry.S_SCYTHE_CUT.get(), getSoundSource(), 0.8f, 1 + random.nextFloat() * 0.2f);
        }
    }

    private void land(ServerLevel level) {
        double r = 1.4 + size() * 0.8;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r, 3 + size(), r), e -> Combat.canHarm(owner(), e))) {
            Vec3 out = e.position().subtract(floor).multiply(1, 0, 1);
            if (out.length() > r + e.getBbWidth() * 0.5) continue;
            if (Jevil.hurt(owner(), this, e, damage)) Combat.launch(owner(), e, out.normalize().scale(0.25).add(0, 0.55 + size() * 0.05, 0));
        }
        Net.fx(level, Fx.KNIFE_LAND, floor, new Vec3(0, 1, 0), size() / 3, owner());
        if (size() > 5) Destruction.sphere(level, owner(), floor.add(0, -0.4, 0), 3.2, 4, 0.05f);
        level.playSound(null, floor.x, floor.y, floor.z, ModRegistry.S_KNIFE_LAND.get(), getSoundSource(), 1 + size() * 0.25f, size() > 5 ? 0.7f : 0.95f + random.nextFloat() * 0.15f);
    }
}

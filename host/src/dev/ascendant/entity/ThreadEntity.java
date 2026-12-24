package dev.ascendant.entity;

import dev.ascendant.core.Fx;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/** One length of silk: between a hand and a place, a hand and somebody, or wound round and round somebody. */
public class ThreadEntity extends PowerEntity {
    /** Right hand to a point, left hand to a point, hand to a target, wound round a target, target up into a tangle. */
    public static final int LINE = 0, LEFT = 1, TIE = 2, WRAP = 3, HOIST = 4;
    /** Ticks a line takes to get where it is going, and to fall away afterwards. */
    public static final int SHOOT = 3, FADE = 7;

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(ThreadEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FROM = SynchedEntityData.defineId(ThreadEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(ThreadEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LOOSE = SynchedEntityData.defineId(ThreadEntity.class, EntityDataSerializers.BOOLEAN);
    private static final Map<LivingEntity, ThreadEntity> WRAPPED = new WeakHashMap<>();

    private int life = 200;
    /** Client: ticks since it was let go of. */
    public int loose;

    public ThreadEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(KIND, LINE).define(FROM, -1).define(TARGET, -1).define(LOOSE, false);
    }

    private static ThreadEntity make(ServerPlayer owner, int kind, Entity from, Entity target, Vec3 at, int life) {
        ThreadEntity e = new ThreadEntity(dev.ascendant.core.ModRegistry.THREAD.get(), owner.level());
        e.setOwner(owner);
        e.entityData.set(KIND, kind);
        e.entityData.set(FROM, from.getId());
        e.entityData.set(TARGET, target == null ? -1 : target.getId());
        e.life = life;
        e.setPos(at);
        owner.level().addFreshEntity(e);
        return e;
    }

    public static ThreadEntity line(ServerPlayer owner, Vec3 to, boolean left, int life) { return make(owner, left ? LEFT : LINE, owner, null, to, life); }
    public static ThreadEntity tie(ServerPlayer owner, LivingEntity target, int life) { return make(owner, TIE, owner, target, target.getBoundingBox().getCenter(), life); }
    public static ThreadEntity hoist(ServerPlayer owner, Entity tangle, LivingEntity target, int life) { return make(owner, HOIST, tangle, target, target.getBoundingBox().getCenter(), life); }

    /** Winds somebody up. Bosses shrug it off, and players work loose twice as fast. */
    public static void wrap(ServerPlayer owner, LivingEntity target, int ticks) {
        if (!target.isAlive() || target.typeHolder().is(dev.ascendant.Ascendant.BOSSES)) return;
        if (target instanceof Player) ticks /= 2;
        ThreadEntity old = WRAPPED.get(target);
        if (old != null && !old.isRemoved() && !old.isLoose()) {
            old.life = Math.max(old.life, old.tickCount + ticks);
            return;
        }
        WRAPPED.put(target, make(owner, WRAP, owner, target, target.getBoundingBox().getCenter(), ticks));
        Net.fx((ServerLevel) target.level(), Fx.SNAG, target.getBoundingBox().getCenter(), Vec3.ZERO, target.getBbWidth() + 0.5f, owner);
    }

    public int kind() { return entityData.get(KIND); }
    public Entity from() { return level().getEntity(entityData.get(FROM)); }
    public int fromId() { return entityData.get(FROM); }
    public LivingEntity target() { return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity l ? l : null; }
    public boolean isLoose() { return entityData.get(LOOSE); }
    public boolean winds() { return kind() == WRAP || kind() == HOIST; }

    /** Falls away rather than vanishing. */
    public void letGo() {
        if (isLoose()) return;
        entityData.set(LOOSE, true);
        life = tickCount + FADE;
    }

    @Override
    public void tick() {
        super.tick();
        if (isLoose()) loose++;
        LivingEntity t = target();
        if (t != null) setPos(t.getBoundingBox().getCenter());
        if (!(level() instanceof ServerLevel)) return;
        if (ownerGone() || tickCount >= life + (isLoose() ? 0 : FADE)) {
            discard();
            return;
        }
        if (tickCount >= life || entityData.get(TARGET) >= 0 && (t == null || !t.isAlive())) letGo();
        if (kind() == HOIST && from() == null) letGo();
        if (isLoose() || t == null || kind() != WRAP) return;
        Vec3 v = t.getDeltaMovement();
        if (t.onGround()) t.setDeltaMovement(0, Math.min(0, v.y), 0);
        t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 5, 9, false, false, false));
        t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 5, 3, false, false, false));
        if (t instanceof Mob m) m.getNavigation().stop();
        if (t instanceof Creeper c) c.setSwellDir(-1);
    }
}

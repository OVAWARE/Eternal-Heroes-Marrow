package dev.ascendant.entity;

import dev.ascendant.core.AscendantConfig;
import dev.ascendant.core.Combat;
import dev.ascendant.core.Destruction;
import dev.ascendant.core.Fx;
import dev.ascendant.core.HeroData;
import dev.ascendant.core.ModRegistry;
import dev.ascendant.hero.knight.KnightAbilities;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The Knight's hold on one thing. Where that thing should be follows from where the Knight is looking; closed, the hold hurts. */
public class GripEntity extends PowerEntity {
    /** Ticks between squeezes. */
    public static final int SQUEEZE = 8;
    private static final double BREAK = 46;
    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(GripEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(GripEntity.class, EntityDataSerializers.INT);
    /** -1 pulling, 1 pushing. */
    private static final EntityDataAccessor<Integer> FLOW = SynchedEntityData.defineId(GripEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SHUT = SynchedEntityData.defineId(GripEntity.class, EntityDataSerializers.BOOLEAN);

    private Vec3 offset = Vec3.ZERO, speed = Vec3.ZERO;
    private int slamWait, held;
    // Client: both of the above, eased, and how far the ripples have travelled.
    private float shut, shutO, flow, flowO, phase, phaseO;

    public GripEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(TARGET, -1);
        b.define(OWNER, -1);
        b.define(FLOW, 0);
        b.define(SHUT, false);
    }

    /** @param offset where it stays relative to the spot being looked at */
    public void take(ServerPlayer owner, Entity e, Vec3 offset) {
        setOwner(owner);
        entityData.set(OWNER, owner.getId());
        entityData.set(TARGET, e.getId());
        this.offset = offset.length() > 2.5 ? offset.normalize().scale(2.5) : offset;
        speed = e.getDeltaMovement();
        setPos(e.getBoundingBox().getCenter());
    }

    public void steer(boolean hostile, int flow) {
        entityData.set(SHUT, hostile && target() instanceof LivingEntity l && Combat.canHarm(owner(), l));
        entityData.set(FLOW, flow);
    }

    public Entity target() { return level().getEntity(entityData.get(TARGET)); }
    public int ownerId() { return entityData.get(OWNER); }
    public int flow() { return entityData.get(FLOW); }
    public boolean shut() { return entityData.get(SHUT); }
    public float shut(float partial) { return Mth.lerp(partial, shutO, shut); }
    public float flow(float partial) { return Mth.lerp(partial, flowO, flow); }
    public float phase(float partial) { return Mth.lerp(partial, phaseO, phase); }

    /** The middle of whatever is held, where it is being drawn. */
    public Vec3 middle(float partial) {
        Entity e = target();
        return e == null ? getPosition(partial) : e.getPosition(partial).add(0, e.getBbHeight() * 0.5, 0);
    }

    /** How big a hand it takes. */
    public float size() {
        Entity e = target();
        return e == null ? 0.6f : Math.max(e.getBbWidth() * 0.75f, e.getBbHeight() * 0.55f) + 0.15f;
    }

    /** 1 at the moment of a squeeze, then easing off. */
    public float squeeze(float partial) {
        float k = 1 - ((tickCount + partial) % SQUEEZE) / SQUEEZE;
        return k * k * shut(partial);
    }

    @Override
    public void tick() {
        super.tick();
        Entity e = target();
        if (e != null) setPos(e.getBoundingBox().getCenter());
        if (!(level() instanceof ServerLevel level)) {
            shutO = shut;
            flowO = flow;
            phaseO = phase;
            shut = Mth.approach(shut, shut() ? 1 : 0, 0.2f);
            flow += (flow() - flow) * 0.35f;
            phase += 0.006f + flow * 0.05f;
            return;
        }
        if (ownerGone() || e == null || e.isRemoved() || !e.isAlive() || HeroData.get(owner()).activeAbility() != KnightAbilities.GRIP || e.distanceTo(owner()) > BREAK) {
            discard();
            return;
        }
        carry(level, e);
    }

    private void carry(ServerLevel level, Entity e) {
        boolean closed = shut();
        held++;
        if (slamWait > 0) slamWait--;
        Vec3 at = e.getBoundingBox().getCenter(), goal = owner().getEyePosition().add(owner().getLookAngle().scale(HeroData.get(owner()).reach)).add(offset);
        // Anything the size of a person comes along at once. A ravager takes some persuading.
        double heavy = Math.clamp(1.6 / (e.getBbWidth() * e.getBbWidth() * e.getBbHeight() + 0.01), 0.4, 1), max = (closed ? 2.3 : 1.7) * heavy;
        Vec3 want = goal.subtract(at).scale(0.36);
        if (want.length() > max) want = want.normalize().scale(max);
        speed = speed.lerp(want, 0.45);
        if (closed && e instanceof LivingEntity l) crush(level, l, at);
        move(e, speed);
        if (e instanceof Mob m) m.getNavigation().stop();
    }

    private static void move(Entity e, Vec3 v) {
        e.setDeltaMovement(v);
        // Something with its mind switched off doesn't move itself, even when pushed.
        if (e instanceof Mob m && m.isNoAi()) e.move(net.minecraft.world.entity.MoverType.SELF, v);
        e.needsSync = true;
        e.syncVelocity = true;
        e.resetFallDistance();
    }

    private void crush(ServerLevel level, LivingEntity e, Vec3 at) {
        ServerPlayer p = owner();
        if (tickCount % SQUEEZE == 0) {
            hurt(e, 2.4f + Math.min(2, held / 40f));
            level.playSound(null, e.blockPosition(), ModRegistry.S_SWORD_LOCK.get(), p.getSoundSource(), 0.5f, 0.6f);
        }
        double v = speed.length();
        if (v < 0.6 || slamWait > 0) return;
        Vec3 dir = speed.scale(1 / v);
        for (LivingEntity o : level.getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().expandTowards(speed).inflate(0.2), o -> o != e && Combat.canHarm(p, o))) {
            if (o.getInvulnerableTime() > 10 || heldBy(level, p, o)) continue;
            o.hurtServer((net.minecraft.server.level.ServerLevel) o.level(), Combat.source(p, Combat.GRIP), AscendantConfig.damage((float) (3 + v * 3)));
            Combat.launch(p, o, dir.scale(0.5 + v * 0.4).add(0, 0.25, 0));
            Net.fx(level, Fx.PUNCH_HIT, o.getBoundingBox().getCenter(), dir, 1, p);
        }
        double half = Math.abs(dir.x) * e.getBbWidth() / 2 + Math.abs(dir.y) * e.getBbHeight() / 2 + Math.abs(dir.z) * e.getBbWidth() / 2;
        BlockHitResult hit = Combat.clip(e, at, at.add(dir.scale(half + v)));
        if (hit.getType() != HitResult.Type.BLOCK) return;
        // Into the wall, or the floor. It can be done again, but not every tick.
        slamWait = 12;
        hurt(e, (float) (3 + v * 5));
        Net.fx(level, Fx.WALL_CRASH, hit.getLocation(), Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i()), (float) Math.min(1.2, 0.35 + v * 0.35), p);
        level.playSound(null, e.blockPosition(), ModRegistry.S_PUNCH_HEAVY.get(), p.getSoundSource(), 1.3f, 0.75f);
        if (v > 1.1) Destruction.sphere(level, p, hit.getLocation(), 0.7 + v * 0.45, 3, 0.2f);
        speed = speed.scale(-0.12);
    }

    private static boolean heldBy(ServerLevel level, ServerPlayer p, Entity e) {
        for (GripEntity g : KnightAbilities.grips(level, p)) if (g.target() == e) return true;
        return false;
    }

    private void hurt(LivingEntity e, float amount) {
        e.setInvulnerableTime(0);
        e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(owner(), Combat.GRIP), AscendantConfig.damage(amount));
    }

    /** Fingers off. Whatever it was doing, it goes on doing. */
    public void release() {
        Entity e = target();
        if (e != null && !isRemoved()) {
            if (shut() && speed.length() > 0.5 && e instanceof LivingEntity l) Combat.launch(owner(), l, speed.scale(1.15));
            else move(e, speed);
        }
        discard();
    }
}

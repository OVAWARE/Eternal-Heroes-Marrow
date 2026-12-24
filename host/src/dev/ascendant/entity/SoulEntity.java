package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.sans.Sans;
import dev.ascendant.hero.sans.SansAbilities;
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
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/** A soul turned blue: down, for whoever it belongs to, is now whichever way Sans says it is. */
public class SoulEntity extends PowerEntity {
    public static final int HANG = 0, FALL = 1, PINNED = 2;
    /** Longest fall, ticks spent flat against what they hit, and how far his head has to turn in three ticks to count as a flick. */
    private static final int LONGEST = 20, PIN = 11;
    private static final double FLICK = Math.cos(Math.toRadians(24)), LEASH = 48;
    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(SoulEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(SoulEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(SoulEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<org.joml.Vector3fc> WAY = SynchedEntityData.defineId(SoulEntity.class, EntityDataSerializers.VECTOR3);

    /** One fall and it is over, without anybody holding on. */
    private boolean once;
    private Domain arena;
    private int since, slams, rest;
    private double reach;
    private final ArrayDeque<Vec3> looks = new ArrayDeque<>();
    private final Set<Entity> struck = new HashSet<>();

    public SoulEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(TARGET, -1);
        b.define(OWNER, -1);
        b.define(STATE, HANG);
        b.define(WAY, new Vector3f(0, -1, 0));
    }

    public LivingEntity target() { return level().getEntity(entityData.get(TARGET)) instanceof LivingEntity l ? l : null; }
    public int ownerId() { return entityData.get(OWNER); }
    public int state() { return entityData.get(STATE); }
    public Vec3 way() { return new Vec3(entityData.get(WAY)); }
    public boolean loose() { return once; }

    private static SoulEntity make(ServerPlayer by, LivingEntity e) {
        SoulEntity s = new SoulEntity(ModRegistry.BLUE_SOUL.get(), by.level());
        s.setOwner(by);
        s.entityData.set(OWNER, by.getId());
        s.entityData.set(TARGET, e.getId());
        s.setPos(e.getBoundingBox().getCenter());
        s.reach = Math.clamp(e.getBoundingBox().getCenter().distanceTo(by.getEyePosition()), 4.5, 18);
        return s;
    }

    public static void seize(ServerPlayer by, LivingEntity e) {
        SoulEntity s = make(by, e);
        by.level().addFreshEntity(s);
        Net.fx(by.level(), Fx.SOUL_TURN, e.getBoundingBox().getCenter(), new Vec3(0, 1, 0), e.getBbHeight(), e);
    }

    /** @param arena somewhere with walls of its own, or null */
    public static void slam(ServerPlayer by, LivingEntity e, Vec3 way, Domain arena) {
        SoulEntity s = make(by, e);
        s.once = true;
        s.arena = arena;
        by.level().addFreshEntity(s);
        s.fall(way);
    }

    /** The one he is holding. */
    public static SoulEntity of(ServerPlayer p) {
        for (SoulEntity s : p.level().getEntitiesOfClass(SoulEntity.class, p.getBoundingBox().inflate(LEASH + 8), s -> s.owner() == p && !s.once && !s.isRemoved())) return s;
        return null;
    }

    // ------------------------------------------------------------------ orders

    /** At whatever is under the crosshair; or straight away from him, if that is them. */
    public void throwAt(Vec3 look) {
        LivingEntity e = target();
        if (e == null || rest > 0) return;
        Vec3 eye = owner().getEyePosition(), at = e.getBoundingBox().getCenter(), to = Combat.clip(owner(), eye, eye.add(look.scale(60))).getLocation().subtract(at);
        fall(to.length() < 2 || at.subtract(eye).normalize().dot(look) > 0.985 ? look : to.normalize());
    }

    public void plunge() {
        LivingEntity e = target();
        if (e == null || rest > 0) return;
        Vec3 at = e.position();
        boolean down = Combat.clip(e, at.add(0, 0.2, 0), at.add(0, -1.7, 0)).getType() == HitResult.Type.MISS;
        fall(new Vec3(0, down ? -1 : 1, 0));
    }

    /** Down is that way now. */
    private void fall(Vec3 way) {
        way = way.normalize();
        entityData.set(WAY, way.toVector3f());
        entityData.set(STATE, FALL);
        since = 0;
        rest = 7;
        struck.clear();
        looks.clear();
        ServerPlayer p = owner();
        if (!once) {
            HeroData d = HeroData.get(p);
            if (!AscendantConfig.FREE_CASTING.get() && !p.isCreative()) d.energy = Math.max(0, d.energy - 4);
            Vec3 f = Vec3.directionFromRotation(0, p.getYRot());
            double side = way.dot(new Vec3(-f.z, 0, f.x));
            Net.anim(p, way.y > 0.6 ? "sa_fling_up" : way.y < -0.6 ? "sa_fling_down" : side > 0.35 ? "sa_fling" : side < -0.35 ? "sa_fling_l" : "sa_flick");
        }
        LivingEntity e = target();
        if (e == null) return;
        Net.fx(p.level(), Fx.SOUL_FALL, e.getBoundingBox().getCenter(), way, e.getBbHeight(), e);
        p.level().playSound(null, e.blockPosition(), ModRegistry.S_SOUL_FALL.get(), p.getSoundSource(), 1.1f, 0.9f + random.nextFloat() * 0.2f);
    }

    /** Let go. Everything is as heavy as it was, and they are usually a long way up. */
    public void drop() {
        LivingEntity e = target();
        if (e != null && !isRemoved() && !e.onGround()) Combat.spike(owner(), e, new Vec3(0, -1.7, 0));
        discard();
    }

    // ------------------------------------------------------------------ every tick

    @Override
    public void tick() {
        super.tick();
        LivingEntity e = target();
        if (e != null) setPos(e.getBoundingBox().getCenter());
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || e == null || !e.isAlive() || e.isRemoved() || e.distanceTo(owner()) > LEASH + (once ? 24 : 0) || !once && !HeroData.get(owner()).isActive(SansAbilities.BLUE_SOUL) || tickCount > 400) {
            discard();
            return;
        }
        if (rest > 0) rest--;
        since++;
        if (e instanceof Mob m) m.getNavigation().stop();
        switch (state()) {
            case FALL -> falling(level, e);
            case PINNED -> {
                move(e, way().scale(0.16));
                if (since < PIN) break;
                if (once) discard();
                else hang();
            }
            default -> {
                if (once) discard();
                else hover(e);
            }
        }
        if (!once && !isRemoved()) flick();
    }

    private void hang() {
        entityData.set(STATE, HANG);
        since = 0;
    }

    private void hover(LivingEntity e) {
        ServerPlayer p = owner();
        Vec3 goal = p.getEyePosition().add(p.getLookAngle().scale(reach)).add(0, 0.3 + 0.15 * Math.sin(tickCount * 0.2), 0), want = goal.subtract(e.getBoundingBox().getCenter()).scale(0.14);
        if (want.length() > 0.5) want = want.normalize().scale(0.5);
        move(e, e.getDeltaMovement().lerp(want, 0.4));
    }

    /** He turned his head, and so did gravity. */
    private void flick() {
        Vec3 look = owner().getLookAngle();
        if (state() == HANG && rest == 0 && looks.size() >= 3) {
            Vec3 was = looks.peekFirst();
            if (was.dot(look) < FLICK) {
                Vec3 mid = was.add(look).normalize(), way = look.subtract(was);
                fall(way.subtract(mid.scale(way.dot(mid))));
                return;
            }
        }
        looks.addLast(look);
        if (looks.size() > 3) looks.removeFirst();
    }

    private void falling(ServerLevel level, LivingEntity e) {
        ServerPlayer p = owner();
        Vec3 way = way(), at = e.getBoundingBox().getCenter();
        double v = Math.min(2.5, 0.9 + since * 0.45), half = (Math.abs(way.x) + Math.abs(way.z)) * e.getBbWidth() / 2 + Math.abs(way.y) * e.getBbHeight() / 2;
        for (LivingEntity o : level.getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().expandTowards(way.scale(v)).inflate(0.2), o -> o != e && Combat.canHarm(p, o))) {
            if (!struck.add(o)) continue;
            Sans.hurt(p, this, o, 3);
            Combat.launch(p, o, way.scale(0.9).add(0, 0.25, 0));
        }
        var hit = Combat.clip(e, at, at.add(way.scale(half + v)));
        if (hit.getType() != HitResult.Type.MISS) {
            land(level, e, hit.getLocation(), Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i()), v, true);
            return;
        }
        if (arena != null) {
            // The hall ends where it ends, whatever is outside.
            Vec3 to = at.add(way.scale(v + half)), c = arena.position();
            double r = arena.size() - 1.5, high = c.y + JudgementEntity.CEILING;
            Vec3 flat = to.subtract(c).multiply(1, 0, 1);
            if (flat.length() > r || to.y > high) {
                land(level, e, at.add(way.scale(half)), to.y > high ? new Vec3(0, -1, 0) : flat.normalize().scale(-1), v, false);
                return;
            }
        }
        if (since > LONGEST) {
            hang();
            return;
        }
        move(e, way.scale(v));
    }

    private void land(ServerLevel level, LivingEntity e, Vec3 at, Vec3 normal, double v, boolean real) {
        ServerPlayer p = owner();
        entityData.set(STATE, PINNED);
        entityData.set(WAY, normal.scale(-1).toVector3f());
        since = 0;
        // Each time round there is a little less left to break.
        float worth = (float) Math.pow(0.88, slams++);
        Sans.hurt(p, this, e, (float) (3 + v * 1.8) * worth);
        Net.fx(level, Fx.WALL_CRASH, at, normal, (float) (0.45 + v * 0.22), p);
        Net.fx(level, Fx.SOUL_LAND, at, normal, (float) v, e);
        level.playSound(null, e.blockPosition(), ModRegistry.S_SOUL_LAND.get(), p.getSoundSource(), 1.3f, 0.92f + random.nextFloat() * 0.12f);
        if (real && v > 1.2) Destruction.sphere(level, p, at.subtract(normal.scale(0.4)), 0.6 + v * 0.35, 3, 0.2f);
        move(e, normal.scale(-0.2));
        // And whatever they landed on grows teeth.
        Vec3 a = Math.abs(normal.y) > 0.9 ? new Vec3(1, 0, 0) : normal.cross(new Vec3(0, 1, 0)).normalize(), b = normal.cross(a);
        for (int i = 0; i < 6; i++) {
            Vec3 o = i == 0 ? Vec3.ZERO : a.scale(Math.cos(i * 1.257) * 0.95).add(b.scale(Math.sin(i * 1.257) * 0.95)), from = at.add(o).add(normal.scale(0.9));
            HitResult wall = Combat.clip(p, from, from.subtract(normal.scale(3.4)));
            if (wall.getType() == HitResult.Type.MISS && real) continue;
            BoneEntity.rise(p, real ? wall.getLocation() : at.add(o), normal, i == 0 ? 1.7f : 1.3f + 0.4f * random.nextFloat(), 3 + i / 2, 8);
        }
    }

    private static void move(LivingEntity e, Vec3 v) {
        e.setDeltaMovement(v);
        // Something with its mind switched off doesn't move itself, even when pushed.
        if (e instanceof Mob m && m.isNoAi()) e.move(MoverType.SELF, v);
        e.needsSync = true;
        e.syncVelocity = true;
        e.resetFallDistance();
    }
}

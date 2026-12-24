package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.gloam.Gloam;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** One of the pack. When it can't get somewhere on foot it goes back into the ground and comes up there instead. */
public class HoundEntity extends ShadeEntity {
    public static final int RISE = 0, RUN = 1, LEAP = 2, SINK = 3;
    public static final int LIFE = 300, UP = 9, DOWN = 8;
    private static final double GRAVITY = 0.085, SPEED = 0.60;
    private static final EntityDataAccessor<Integer> COAT = SynchedEntityData.defineId(HoundEntity.class, EntityDataSerializers.INT);

    private int left = LIFE, rest = 6, stuck, told;
    private boolean wild;
    private Vec3 speed = Vec3.ZERO;

    public HoundEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(COAT, 0);
    }

    /** 0 the black one, 1 the pale one. */
    public int coat() { return entityData.get(COAT); }
    public boolean wild() { return wild; }
    @Override public float maxUpStep() { return 1.1f; }

    public static HoundEntity call(ServerPlayer by, Vec3 near, int coat, boolean wild, int life) {
        HoundEntity e = new HoundEntity(ModRegistry.HOUND.get(), by.level());
        e.setOwner(by);
        e.entityData.set(COAT, coat);
        e.wild = wild;
        e.left = life;
        e.setPos(floor(by, near, 1.5, 8));
        e.setYRot(by.getYRot());
        by.level().addFreshEntity(e);
        e.sound(ModRegistry.S_SHADE_RISE.get(), 0.9f, 0.9f + 0.2f * coat);
        return e;
    }

    public static List<HoundEntity> pack(ServerPlayer p) {
        return p.level().getEntitiesOfClass(HoundEntity.class, p.getBoundingBox().inflate(96), h -> h.owner() == p && h.left > 0);
    }

    /** Pointed at somebody: nothing else matters for a while. */
    public void sic(LivingEntity at) {
        hunt(at);
        told = 100;
        rest = 0;
    }

    public void dismiss() { left = 0; }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone()) {
            discard();
            return;
        }
        ServerPlayer p = owner();
        left--;
        if (rest > 0) rest--;
        if (told > 0) told--;
        if (left <= 0 && state() != SINK && state() != RISE) go(SINK);
        switch (state()) {
            case RISE -> { if (in() >= UP) go(RUN); }
            case SINK -> {
                if (in() < DOWN) return;
                if (left <= 0) {
                    discard();
                    return;
                }
                Vec3 to = prey != null ? prey.position().add(position().subtract(prey.position()).multiply(1, 0, 1).normalize().scale(2.6)) : heel(p);
                setPos(floor(p, to, 1.2, 10));
                speed = Vec3.ZERO;
                stuck = 0;
                go(RISE);
            }
            case LEAP -> leap(p);
            default -> run(p);
        }
    }

    private Vec3 heel(ServerPlayer p) {
        Vec3 f = Vec3.directionFromRotation(0, p.getYRot()), side = new Vec3(-f.z, 0, f.x);
        return p.position().add(side.scale(coat() == 0 ? 1.9 : -1.9)).subtract(f.scale(0.4));
    }

    private void run(ServerPlayer p) {
        if (prey != null && (!prey.isAlive() || prey.level() != level() || prey.distanceTo(p) > 48)) {
            hunt(null);
            told = 0;
        }
        if (told <= 0 && tickCount % 6 == getId() % 6) hunt(Gloam.prey(p, this, 22));
        Vec3 goal = prey != null ? prey.position() : heel(p), to = goal.subtract(position()), flat = to.multiply(1, 0, 1);
        double d = flat.length();
        boolean chase = prey != null;
        if (chase && rest <= 0 && onGround() && d < 5.2 + prey.getBbWidth() && Math.abs(to.y) < 4) {
            Vec3 aim = prey.getBoundingBox().getCenter().subtract(position()).add(prey.getDeltaMovement().multiply(4, 0, 4));
            speed = new Vec3(aim.x / 6, Math.max(0.24, (aim.y - 0.4) / 6 + GRAVITY * 3.5), aim.z / 6);
            setYRot(yaw(aim));
            go(LEAP);
            return;
        }
        // Circles a little while it waits for another go.
        double want = chase ? (d > 3.4 ? SPEED : 0.22) : Math.min(SPEED, Math.max(0, d - 0.7) * 0.22);
        Vec3 dir = d < 0.05 ? Vec3.ZERO : flat.scale(1 / d);
        if (chase && d < 3.4) dir = dir.yRot(coat() == 0 ? 1.5f : -1.5f);
        Vec3 flatSpeed = speed.multiply(1, 0, 1).lerp(dir.scale(want), 0.35);
        double vy = onGround() ? -0.08 : speed.y - GRAVITY;
        if (onGround() && horizontalCollision && want > 0.1) vy = 0.56;
        speed = new Vec3(flatSpeed.x, Math.max(-1.6, vy), flatSpeed.z);
        Vec3 before = position();
        move(MoverType.SELF, speed);
        if (verticalCollision) speed = speed.multiply(1, 0, 1);
        if (flatSpeed.length() > 0.04) face(flatSpeed, 32);
        else if (!chase) setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), p.getYRot(), 12));
        boolean blocked = want > 0.2 && position().subtract(before).horizontalDistance() < 0.08 || to.y > 3.5 && d < 5 || to.y < -5 && onGround() && d < 5;
        stuck = blocked ? stuck + 1 : Math.max(0, stuck - 1);
        if (stuck > 14 || d > 26 || Math.abs(to.y) > 24) go(SINK);
    }

    private void leap(ServerPlayer p) {
        speed = speed.add(0, -GRAVITY, 0);
        Vec3 dir = speed.normalize();
        move(MoverType.SELF, speed);
        setXRot(pitch(dir));
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.55), e -> Combat.canHarm(p, e) && (e == prey || prey == null))) {
            if (!hurt(e, told > 0 ? 8 : 5)) break;
            Vec3 flat = speed.multiply(1, 0, 1).normalize();
            Combat.shove(e, flat.scale(told > 0 ? 0.55 : 0.28).add(0, 0.16, 0));
            fx(Fx.SHADE_BITE, e.getBoundingBox().getCenter().subtract(flat.scale(e.getBbWidth() * 0.4)), flat, told > 0 ? 1.35f : 1);
            sound(ModRegistry.S_HOUND_BITE.get(), 0.9f, 0.9f + random.nextFloat() * 0.25f);
            speed = flat.scale(-0.20).add(0, 0.30, 0);
            rest = told > 0 ? 7 : 13 + random.nextInt(6);
            setXRot(0);
            go(RUN);
            return;
        }
        if (in() > 16 || onGround() && in() > 3 || horizontalCollision) {
            setXRot(0);
            rest = 8;
            speed = speed.multiply(0.5, 0, 0.5);
            go(RUN);
        }
    }

    /** Wherever the prey is standing right now, for whoever draws the head. */
    public Vec3 gaze() { return prey() == null ? null : prey().getEyePosition(); }
}

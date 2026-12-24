package dev.ascendant.entity;

import dev.ascendant.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Comes up under somebody with its mouth open. */
public class SerpentEntity extends ShadeEntity {
    public static final int LURK = 0, HOLD = 1, SLAM = 2, HURL = 3, SINK = 4;
    public static final int WARN = 7, RISE = 6, PATIENCE = 50, SLAM_AT = 6, SLAM_END = 13, HURL_AT = 5, HURL_END = 13, DOWN = 11;
    public static final double TALL = 5.4, REACH = 5.2;

    public SerpentEntity(EntityType<?> type, Level level) { super(type, level); }

    public static SerpentEntity call(ServerPlayer by, LivingEntity at, Vec3 spot) {
        SerpentEntity e = new SerpentEntity(ModRegistry.SERPENT.get(), by.level());
        e.setOwner(by);
        e.hunt(at);
        e.setPos(floor(by, at != null ? at.position() : spot, 1, 10));
        // It comes up looking the way its owner is.
        e.setYRot(by.getYRot());
        by.level().addFreshEntity(e);
        e.sound(ModRegistry.S_SHADE_RISE.get(), 1.3f, 0.7f);
        return e;
    }

    public boolean holding() { return state() == HOLD && prey != null && prey.isAlive(); }
    public void slam() { if (holding()) go(SLAM); }
    public void hurl() { if (holding()) go(HURL); }
    public boolean done() { return state() == SINK || isRemoved(); }

    /** The middle of its mouth, from where it came up. The same on both sides. */
    public Vec3 mouth(float partial) {
        float t = in(partial);
        Vec3 f = Vec3.directionFromRotation(0, getYRot());
        double sway = Math.sin((tickCount + partial) * 0.12) * 0.25;
        Vec3 top = f.scale(0.5 + sway).add(0, TALL + sway * 0.6, 0);
        return switch (state()) {
            case LURK -> new Vec3(0, -2.4, 0);
            case HOLD -> {
                double k = Math.clamp(t / RISE, 0, 1);
                k = 1 - Math.pow(1 - k, 3);
                yield new Vec3(0, -1.5, 0).lerp(top, k * (1 + 0.10 * Math.sin(k * Math.PI)));
            }
            case SLAM -> {
                // Back a little, and then over in an arc.
                double wind = Math.clamp(t / 3, 0, 1), fall = Math.clamp((t - 3) / (SLAM_AT - 3), 0, 1), a = -0.30 * wind + (Math.PI / 2 + 0.30) * fall * fall;
                yield f.scale(Math.sin(a) * REACH + 0.5).add(0, Math.max(0.55, Math.cos(a) * TALL), 0);
            }
            case HURL -> {
                double wind = Math.clamp(t / 3, 0, 1), snap = Math.clamp((t - 3) / 3, 0, 1);
                snap = snap * (2 - snap);
                yield f.scale(0.5 - 2.4 * wind * (1 - snap) + 3.4 * snap).add(0, TALL - 0.9 * wind + 0.2 * snap, 0);
            }
            default -> top.scale(1 - 0.4 * Math.clamp(t / DOWN, 0, 1)).add(0, -(TALL + 3) * Math.pow(Math.clamp(t / DOWN, 0, 1), 2), 0);
        };
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone()) {
            discard();
            return;
        }
        ServerPlayer p = owner();
        int t = in();
        if (state() == LURK) {
            // The ground follows whoever it wants until it moves.
            if (prey != null && prey.isAlive() && t < WARN - 2) setPos(floor(p, prey.position(), 1, 10));
            if (t >= WARN) erupt(level, p);
            return;
        }
        if (state() == SINK) {
            if (t >= DOWN) discard();
            return;
        }
        if (prey == null || !prey.isAlive()) {
            if (state() != HOLD || t > RISE + 4) go(SINK);
            return;
        }
        if (state() == HOLD) {
            // Its owner steers it round to face where they are looking.
            if (t > RISE) face(p.getLookAngle().multiply(1, 0, 1), 9);
            if (t % 12 == 11) {
                hurt(prey, 2.5f);
                sound(ModRegistry.S_HOUND_BITE.get(), 0.9f, 0.6f);
            }
            if (t > PATIENCE) {
                go(SLAM);
                return;
            }
        }
        boolean gone = state() == SLAM && t >= SLAM_AT || state() == HURL && t >= HURL_AT;
        if (!gone && (Grab.grabbable(p, prey) || prey instanceof Player)) carry(prey, position().add(mouth(0)).add(0, -prey.getBbHeight() * 0.82, 0));
        if (state() == SLAM && t == SLAM_AT) {
            Vec3 at = floor(p, position().add(mouth(0)), 2, 6);
            prey.setPos(at.x, at.y + 0.1, at.z);
            hurt(prey, 17);
            Combat.spike(p, prey, new Vec3(0, -1.4, 0));
            Combat.shockwave(p, at, 4.5, 8, 0.8);
            Destruction.sphere(level, p, at.add(0, -0.4, 0), 2.1, 5, 0.1f);
            fx(Fx.SHADE_CRASH, at, new Vec3(0, 1, 0), 1.1f);
            sound(ModRegistry.S_SHADE_CRASH.get(), 2.2f, 1.15f);
        }
        if (state() == HURL && t == HURL_AT) {
            Vec3 look = p.getLookAngle();
            hurt(prey, 8);
            Combat.hurl(p, prey, look.scale(2.6).add(0, 0.2, 0));
            fx(Fx.SHADE_BITE, position().add(mouth(0)), look, 2);
            sound(ModRegistry.S_WHOOSH.get(), 1.6f, 0.6f);
        }
        if (state() == SLAM && t >= SLAM_END || state() == HURL && t >= HURL_END) go(SINK);
    }

    private void erupt(ServerLevel level, ServerPlayer p) {
        LivingEntity caught = null;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(2.0, 2.4, 2.0), e -> Combat.canHarm(p, e))) {
            if (caught == null || e == prey || caught != prey && e.distanceToSqr(this) < caught.distanceToSqr(this)) caught = e;
            hurt(e, 8);
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(2.0, 2.4, 2.0), e -> Combat.canHarm(p, e))) {
            if (e != caught) Combat.launch(p, e, e.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.6).add(0, 0.7, 0));
        }
        hunt(caught != null && caught.isAlive() ? caught : null);
        fx(Fx.SHADE_BURST, position(), new Vec3(0, 1, 0), 1.3f);
        sound(ModRegistry.S_SERPENT.get(), 2.2f, 1);
        go(HOLD);
    }
}

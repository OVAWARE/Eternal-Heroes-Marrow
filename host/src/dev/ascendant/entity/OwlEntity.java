package dev.ascendant.entity;

import dev.ascendant.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Down, and then up again with somebody. */
public class OwlEntity extends ShadeEntity {
    public static final int DIVE = 0, CARRY = 1, LEAVE = 2;
    public static final int LIFT = 24, AWAY = 14;
    private static final int RANGE = 26;
    private Vec3 aim = Vec3.ZERO, heading = Vec3.ZERO;

    public OwlEntity(EntityType<?> type, Level level) { super(type, level); }

    public static void send(ServerPlayer by, LivingEntity at) {
        OwlEntity e = new OwlEntity(ModRegistry.OWL.get(), by.level());
        e.setOwner(by);
        Vec3 look = by.getLookAngle(), side = new Vec3(-look.z, 0, look.x).normalize();
        e.hunt(at);
        e.aim = by.getEyePosition().add(look.scale(34));
        e.setPos(by.getEyePosition().add(side.scale(-1.1)).add(0, 1.5, 0).subtract(look.multiply(1, 0, 1).scale(0.6)));
        e.heading = look.add(0, 0.25, 0).normalize();
        e.setYRot(by.getYRot());
        by.level().addFreshEntity(e);
    }

    /** How far under it whoever it is holding hangs. */
    public static double hang(LivingEntity e) { return e.getBbHeight() + 0.05; }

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
        if (state() == DIVE) {
            Vec3 from = position(), to = (prey != null && prey.isAlive() ? prey.getBoundingBox().getCenter().add(0, prey.getBbHeight() * 0.3, 0) : aim).subtract(from);
            heading = heading.lerp(to.normalize(), Math.clamp(0.16 + t * 0.05, 0, 0.8)).normalize();
            double speed = Math.min(1.75, 0.55 + t * 0.12);
            Vec3 next = from.add(heading.scale(Math.min(speed, to.length() + 0.4)));
            LivingEntity hit = null;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, next).inflate(1.1), e -> Combat.canHarm(p, e))) if (hit == null || e == prey || hit != prey && e.distanceToSqr(this) < hit.distanceToSqr(this)) hit = e;
            setPos(next);
            face(heading, 40);
            setXRot(pitch(heading));
            if (hit != null) {
                seize(p, hit);
                return;
            }
            boolean wall = t > 2 && Combat.clip(p, from, next).getType() != HitResult.Type.MISS;
            if (wall || t > RANGE) go(LEAVE);
        } else if (state() == CARRY) {
            if (prey == null || !prey.isAlive() || prey.level() != level) {
                go(LEAVE);
                return;
            }
            double up = 0.62 * Math.sin(Math.PI * Math.clamp((t + 3) / (LIFT + 5.0), 0, 1));
            boolean roof = Combat.clip(p, position(), position().add(0, up + 1.2, 0)).getType() != HitResult.Type.MISS;
            Vec3 on = heading.multiply(1, 0, 1).scale(0.16 * (1 - t / (float) LIFT));
            setPos(position().add(on.x, roof ? 0 : up, on.z));
            face(on, 10);
            setXRot(0);
            carry(prey, position().subtract(0, hang(prey), 0));
            if (t < LIFT) return;
            Combat.spike(p, prey, new Vec3(0, -2.4, 0));
            hurt(prey, 6);
            fx(Fx.SHADE_BITE, prey.getBoundingBox().getCenter().add(0, prey.getBbHeight() * 0.5, 0), new Vec3(0, -1, 0), 1.4f);
            sound(ModRegistry.S_OWL_CRY.get(), 1.4f, 1.15f);
            go(LEAVE);
        } else {
            Vec3 off = heading.multiply(1, 0, 1).normalize().scale(0.55).add(0, 0.5, 0);
            setPos(position().add(off));
            face(off, 20);
            setXRot(-25);
            if (t >= AWAY) discard();
        }
    }

    private void seize(ServerPlayer p, LivingEntity e) {
        hurt(e, 7);
        fx(Fx.SHADE_BITE, e.getBoundingBox().getCenter().add(0, e.getBbHeight() * 0.3, 0), heading, 1.5f);
        sound(ModRegistry.S_OWL_CRY.get(), 1.4f, 0.95f);
        if (e.isAlive() && (Grab.grabbable(p, e) || e instanceof Player)) {
            hunt(e);
            setPos(e.position().add(0, hang(e), 0));
            go(CARRY);
        } else {
            if (e.isAlive()) Combat.shove(e, heading.scale(0.4));
            go(LEAVE);
        }
    }
}

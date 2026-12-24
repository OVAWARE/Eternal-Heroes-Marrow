package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A tornado on a leash. Stands on the ground, goes where it is pointed. */
public class CycloneEntity extends PowerEntity {
    public static final double RADIUS = 6, HEIGHT = 11;
    private int lean;

    public CycloneEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    /** @param lean 1 pushing what it holds away from its maker, -1 bringing it back */
    public void steer(ServerPlayer by, double reach, int lean) {
        this.lean = lean;
        Vec3 flat = Vec3.directionFromRotation(0, by.getYRot()), eye = by.getEyePosition();
        double open = Combat.clip(by, eye, eye.add(flat.scale(reach))).getLocation().distanceTo(eye);
        Vec3 want = by.position().add(flat.scale(Math.max(3, Math.min(reach, open))));
        Vec3 ground = Combat.clip(by, want.add(0, 3, 0), want.add(0, -12, 0)).getLocation();
        Vec3 step = ground.subtract(position()).scale(0.2);
        setPos(position().add(step.length() > 1.3 ? step.normalize().scale(1.3) : step));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || tickCount > 200) {
            discard();
            return;
        }
        double ramp = Math.min(1, tickCount / 14.0);
        Vec3 ahead = position().subtract(owner().position()).multiply(1, 0, 1).normalize();
        for (Entity e : level.getEntities(this, getBoundingBox().inflate(RADIUS + 1, HEIGHT, RADIUS + 1), e -> e != owner() && !e.isSpectator() && !(e instanceof PowerEntity) && e.getVehicle() != owner())) {
            if (e instanceof LivingEntity l && (!Combat.canHarm(owner(), l) || Grab.isHeld(l))) continue;
            Vec3 to = position().subtract(e.position());
            double y = -to.y, r = to.horizontalDistance();
            if (r > RADIUS + 1 || y < -1.5 || y > HEIGHT) continue;
            Vec3 in = r < 0.05 ? new Vec3(1, 0, 0) : new Vec3(to.x / r, 0, to.z / r), round = new Vec3(-in.z, 0, in.x);
            // Wider the higher they get, like the funnel itself.
            double ring = 1.3 + 0.28 * Math.max(0, y);
            Vec3 want = round.scale(0.85 * ramp).add(in.scale((r - ring) * 0.22)).add(0, y > HEIGHT * 0.72 ? -0.05 : 0.30 * ramp, 0).add(ahead.scale(lean * 0.35));
            e.setDeltaMovement(e.getDeltaMovement().lerp(want, e instanceof Player ? 0.25 : 0.4));
            e.needsSync = e.syncVelocity = true;
            e.resetFallDistance();
            if (e instanceof LivingEntity l && tickCount % 10 == 0) {
                l.setInvulnerableTime(0);
                l.hurtServer((net.minecraft.server.level.ServerLevel) l.level(), Combat.source(this, owner(), Combat.IMPACT), AscendantConfig.damage(2.5f));
            }
        }
    }

    /** Lets everything go at once. */
    public void burst() {
        if (!(level() instanceof ServerLevel level) || ownerGone()) return;
        Vec3 mid = position().add(0, 2, 0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS, HEIGHT, RADIUS), e -> Combat.canHarm(owner(), e))) {
            Vec3 out = e.position().subtract(position()).multiply(1, 0, 1).normalize();
            e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(this, owner(), Combat.IMPACT), AscendantConfig.damage(6));
            Combat.launch(owner(), e, out.scale(1.4).add(0, 0.55, 0));
        }
        Net.fx(level, Fx.CYCLONE_END, mid, Vec3.ZERO, 1, owner());
        level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_WHOOSH.get(), getSoundSource(), 2f, 0.5f);
    }
}

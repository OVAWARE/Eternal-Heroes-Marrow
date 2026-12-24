package dev.ascendant.hero.limitless;

import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/** The space between you and them, divided forever. */
public final class InfinityBarrier {
    /** Distance from the body's axis: a skin around the hero, not a bubble. */
    public static final double RADIUS = 0.78;
    private static final double REACH = 5;

    private InfinityBarrier() {}

    public static void tick(ServerPlayer player, HeroData data) {
        if (!player.isCreative() && !AscendantConfig.FREE_CASTING.get()) {
            data.energy -= 0.45f; // a touch above regen: it can't stay up forever
            if (data.energy <= 0) {
                data.infinity = false;
                data.dirty = true;
                return;
            }
        }
        for (Entity e : player.level().getEntities(player, player.getBoundingBox().inflate(REACH), e -> e instanceof Projectile || e instanceof LivingEntity)) {
            if (e instanceof Projectile p && p.getOwner() == player) continue;
            if (e instanceof LivingEntity l && !Combat.canHarm(player, l)) continue;
            Vec3 to = e.getBoundingBox().getCenter().subtract(axis(player, e.getBoundingBox().getCenter()));
            double gap = to.length() - RADIUS - e.getBbWidth() * 0.5;
            if (gap > REACH - RADIUS) continue;
            Vec3 out = to.normalize();
            Vec3 v = e.getDeltaMovement();
            double inward = -v.dot(out);
            if (e instanceof Projectile) {
                if (inward <= 0.001) continue;
                // Zeno: every tick covers a fraction of what's left, so it never arrives.
                double allowed = Math.max(0, gap) * 0.35;
                if (inward > allowed) {
                    double k = allowed / Math.max(1.0e-4, inward);
                    e.setDeltaMovement(v.scale(k));
                    e.setNoGravity(true);
                    e.syncVelocity = true;
                }
                if (gap < 0.12 && e.tickCount % 12 == 0) {
                    ripple(player, e.position(), 0.6f);
                    if (e.tickCount > 40) {
                        e.setNoGravity(false);
                        e.setDeltaMovement(out.scale(0.08));
                        e.syncVelocity = true;
                    }
                }
            } else if (gap < 0.35) {
                Vec3 flat = new Vec3(out.x, 0, out.z).normalize();
                double k = Math.max(0, 0.35 - gap);
                e.setDeltaMovement(v.add(flat.scale(Math.max(0, -v.dot(flat)) + k * 0.12)));
                e.syncVelocity = true;
                if (e.tickCount % 14 == 0) ripple(player, e.getBoundingBox().getCenter(), 0.5f);
            }
        }
    }

    public static boolean blocks(ServerPlayer player, HeroData data, DamageSource source) {
        // Dividing a distance forever is no help when the distance itself has been cut.
        if (source.is(Combat.WORLD)) return false;
        Entity cause = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
        Vec3 from = cause != null ? cause.getBoundingBox().getCenter() : source.getSourcePosition();
        if (from == null || cause == player) return false;
        if (!player.isCreative()) data.energy -= 1.5f;
        ripple(player, from, 1);
        return true;
    }

    /** Nearest point on the line from shins to brow. */
    private static Vec3 axis(ServerPlayer player, Vec3 to) {
        return new Vec3(player.getX(), Math.clamp(to.y, player.getY() + 0.4, player.getY() + player.getBbHeight() - 0.35), player.getZ());
    }

    private static void ripple(ServerPlayer player, Vec3 from, float strength) {
        Vec3 axis = axis(player, from), dir = from.subtract(axis).normalize();
        Net.fx(player.level(), Fx.INFINITY_BLOCK, axis.add(dir.scale(RADIUS)), dir, strength, player);
        player.level().playSound(null, player.blockPosition(), ModRegistry.S_INFINITY_BLOCK.get(), player.getSoundSource(), 0.35f + 0.4f * strength, 0.9f + player.getRandom().nextFloat() * 0.3f);
    }
}

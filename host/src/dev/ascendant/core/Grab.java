package dev.ascendant.core;

import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** Picking someone up, taking them for a flight, and deciding what they land on. */
public final class Grab {
    private static final Set<LivingEntity> HELD = new HashSet<>();
    public static final double REACH = 6.5, REACH_LOCKED = 9;
    /** Ticks of winding up for everything he has, and the speeds a flick and a full swing leave the hand at. */
    public static final int WIND = 16;
    private static final double FLICK = 3.1, FULL = 4.9, FASTEST = 5.4;

    private Grab() {}

    public static boolean isHeld(Entity e) { return !HELD.isEmpty() && HELD.contains(e); }

    /** Installed by the client, which knows captives by who is holding them. */
    public static java.util.function.Predicate<Entity> clientHeld = e -> false;

    public static boolean pinned(Entity e) {
        return e.level().isClientSide() ? clientHeld.test(e) : e instanceof LivingEntity l && isHeld(l);
    }

    public static boolean grabbable(Player player, Entity e) {
        return e instanceof LivingEntity l && !(e instanceof Player) && l.isAlive() && Combat.canHarm(player, l)
                && !l.typeHolder().is(dev.ascendant.Ascendant.BOSSES) && l.getBbWidth() < 3.2f && l.getBbHeight() < 4.5f;
    }

    /** Feet position of a held target. {@code fast} is 0 when standing or hovering, 1 at full boost. Shared with the client. */
    public static Vec3 anchor(Vec3 feet, float eye, Vec3 look, LivingEntity target, float fast, float wound) {
        double w = target.getBbWidth(), neck = neck(target), depth = slender(target) ? 0 : w * 0.45;
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1.0e-4 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 right = new Vec3(-flat.z, 0, flat.x);
        // By the throat, at the end of a raised right arm, feet off the floor if they are no taller than the hero.
        Vec3 hoist = feet.add(flat.scale(0.56 + depth)).add(right.scale(0.12)).add(0, Math.max(0.08, eye - neck), 0);
        // Driven ahead like a battering ram, still by the throat.
        Vec3 ram = feet.add(0, eye * 0.55 + 0.1, 0).add(look.scale(1.35 + depth)).add(0, -neck, 0);
        // Hauled back over the shoulder, ready to go.
        Vec3 cocked = feet.add(flat.scale(-0.30)).add(right.scale(0.80 + depth)).add(0, eye + 0.18 - neck, 0);
        return hoist.lerp(ram, fast).lerp(cocked, wound);
    }

    /** Upright bodies have a neck above their feet; on four legs it is out in front. */
    public static boolean slender(LivingEntity e) { return e.getBbHeight() > e.getBbWidth() * 2.2f; }

    /** Height of the throat above the feet. */
    public static float neck(LivingEntity e) {
        float k = e instanceof net.minecraft.world.entity.monster.Creeper ? 0.69f : slender(e) ? 0.86f : 0.8f;
        return e.getEyeHeight() * k;
    }

    public static float fast(double speed) { return Math.clamp((float) (speed - 0.5) / 0.8f, 0, 1); }

    static Vec3 anchor(ServerPlayer player, HeroData data, LivingEntity target) {
        return anchor(player.position(), player.getEyeHeight(), player.getLookAngle(), target, data.flight == FlightMode.BOOST ? fast(data.motion.length()) : 0, data.winding ? Math.min(1, data.wind / (float) WIND) : 0);
    }

    /** @return whether anyone was in reach */
    public static boolean attempt(ServerPlayer player, HeroData data) {
        ServerLevel level = player.level();
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        double sweep = Math.min(3, data.motion.length() * 1.5);
        LivingEntity best = null;
        if (level.getEntity(data.lockTarget) instanceof LivingEntity l && grabbable(player, l) && l.getBoundingBox().distanceToSqr(eye) < Mth.square(REACH_LOCKED + sweep)) best = l;
        if (best == null) {
            double score = 0.55;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(REACH + sweep), e -> grabbable(player, e))) {
                Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
                if (to.length() - e.getBbWidth() * 0.5 > REACH + sweep || !player.hasLineOfSight(e)) continue;
                double s = to.normalize().dot(look) - to.length() * 0.02;
                if (s > score) {
                    score = s;
                    best = e;
                }
            }
        }
        if (best != null) seize(player, data, best);
        return best != null;
    }

    /** A hand closing on nothing. */
    public static void miss(ServerPlayer player) {
        Net.anim(player, "grab");
        player.level().playSound(null, player.blockPosition(), ModRegistry.S_WHOOSH.get(), player.getSoundSource(), 0.6f, 1.2f);
    }

    private static void seize(ServerPlayer player, HeroData data, LivingEntity best) {
        ServerLevel level = player.level();
        miss(player);
        data.seeking = false;
        data.tossed = null;
        best.stopRiding();
        best.ejectPassengers();
        best.setDeltaMovement(Vec3.ZERO);
        Combat.forget(best);
        data.held = best;
        data.dirty = true;
        HELD.add(best);
        level.playSound(null, best.blockPosition(), ModRegistry.S_PUNCH_HEAVY.get(), player.getSoundSource(), 0.7f, 1.25f);
        // Meets them half way.
        Vec3 to = best.position().subtract(player.position());
        if (to.length() > 3 && data.flight != FlightMode.BOOST && data.flight != FlightMode.RUN) {
            player.setDeltaMovement(to.normalize().scale(Math.min(1.1, to.length() * 0.18)));
            player.syncVelocity = true;
        }
    }

    /** Empty-handed: catches whoever a waiting grab flies into, or someone thrown earlier who hasn't come down yet. */
    static void seek(ServerPlayer player, HeroData data, Vec3 from) {
        boolean flying = data.flight != FlightMode.NONE && HeroServer.canAct(player);
        if (data.seeking && !flying) {
            data.seeking = false;
            data.dirty = true;
        }
        LivingEntity t = data.tossed;
        if (t != null) {
            int age = player.tickCount - data.tossedAt;
            if (!t.isAlive() || t.isRemoved() || t.level() != player.level() || age > 300 || age < 0 || age > 5 && (t.onGround() || t.isInWater())) data.tossed = t = null;
            // They have to get away first, or a throw at full speed would end where it began.
            else if (t.distanceToSqr(player) > 36 || age > 30) data.tossedClear = true;
        }
        if (!flying || data.activeSlot >= 0 && !data.activeAbility().whileHolding()) return;
        if (t != null && data.tossedClear && grabbable(player, t) && crosses(player, data, from, t, 3.4)) {
            seize(player, data, t);
            return;
        }
        if (!data.seeking) return;
        LivingEntity best = null;
        AABB path = player.getBoundingBox().expandTowards(from.subtract(player.position())).expandTowards(data.motion).inflate(2);
        for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, path, e -> grabbable(player, e))) {
            if (crosses(player, data, from, e, 1.3) && (best == null || e.distanceToSqr(from) < best.distanceToSqr(from))) best = e;
        }
        if (best != null) seize(player, data, best);
    }

    /** Whether this tick's flight, and a little of the next, passes within {@code margin} of someone. */
    private static boolean crosses(ServerPlayer player, HeroData data, Vec3 from, LivingEntity e, double margin) {
        Vec3 up = new Vec3(0, player.getBbHeight() * 0.5, 0), a = from.add(up), b = player.position().add(up).add(data.motion.scale(0.5));
        AABB box = e.getBoundingBox().inflate(margin + 0.3, margin + 0.6, margin + 0.3);
        return box.contains(a) || box.contains(b) || box.clip(a, b).isPresent();
    }

    /** Remembers someone sent flying, so that catching up with them catches them. */
    public static void track(ServerPlayer player, HeroData data, LivingEntity e) {
        data.tossed = e;
        data.tossedAt = player.tickCount;
        data.tossedClear = false;
    }

    /** A free hand to the ribs of whoever the other one is holding. */
    static void pummel(ServerPlayer player, HeroData data) {
        if (data.punchLock > 0 || data.winding) return;
        data.blows = player.tickCount - data.blowAt < 24 ? data.blows + 1 : 1;
        data.blowAt = player.tickCount;
        // Two to soften them up and one that means it.
        boolean heavy = data.blows % 3 == 0;
        data.punchLock = heavy ? 11 : 6;
        Net.anim(player, heavy ? "headbutt" : "pummel");
        player.level().playSound(null, player.blockPosition(), ModRegistry.S_WHOOSH.get(), player.getSoundSource(), 0.6f, 1.1f);
        data.schedule(3, () -> {
            LivingEntity e = data.held;
            if (e == null || !e.isAlive()) return;
            Vec3 look = player.getLookAngle(), at = e.position().add(0, neck(e) * 0.7, 0).subtract(look.scale(e.getBbWidth() * 0.5));
            e.setInvulnerableTime(0);
            e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(player, Combat.IMPACT), AscendantConfig.damage((data.hero() == null ? 6 : data.hero().punchDamage()) * (heavy ? 2.2f : 1.1f)));
            Net.fx(player.level(), Fx.SPARK, at, look, heavy ? 1.8f : 1, player);
            player.level().playSound(null, e.blockPosition(), (heavy ? ModRegistry.S_PUNCH_HEAVY : ModRegistry.S_PUNCH).get(), player.getSoundSource(), 1f, 0.9f + player.getRandom().nextFloat() * 0.12f);
        });
    }

    static void tick(ServerPlayer player, HeroData data) {
        LivingEntity e = data.held;
        if (!e.isAlive() || e.isRemoved() || e.level() != player.level() || !HeroServer.canAct(player)) {
            drop(player, data);
            return;
        }
        Vec3 at = anchor(player, data, e);
        Vec3 flat = player.getLookAngle();
        e.snapTo(at.x, at.y, at.z, (float) (Mth.atan2(-flat.z, -flat.x) * Mth.RAD_TO_DEG) - 90, 0);
        e.setYHeadRot(e.getYRot());
        e.setYBodyRot(e.getYRot());
        e.setDeltaMovement(Vec3.ZERO);
        e.resetFallDistance();
        if (data.winding && data.wind < WIND) data.wind++;
        boolean gently = data.hero() != null && data.hero().logic().carriesGently();
        if (speedy(data) && !gently) grind(player, data, e);
        if (data.mouse[1] && data.activeSlot < 0 && !gently) pummel(player, data);
        // Whatever Paragon flies through, they go through first.
        double speed = data.motion.length();
        if (speed > 0.8 && player.tickCount - data.plowSound <= 1 && player.tickCount % 3 == 0) {
            e.setInvulnerableTime(0);
            e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(player, Combat.IMPACT), AscendantConfig.damage((float) (1.5 + speed * 1.8)));
            Net.fx(player.level(), Fx.PUNCH_HIT, e.getBoundingBox().getCenter(), data.motion.normalize(), 1, player);
        }
    }

    private static boolean speedy(HeroData data) { return data.motion.length() > 0.7; }

    /** Flying low with someone in front: they find out what the ground is made of. */
    private static void grind(ServerPlayer player, HeroData data, LivingEntity e) {
        if (player.tickCount % 3 != 0) return;
        ServerLevel level = player.level();
        Vec3 feet = e.position();
        var hit = Combat.clip(player, feet.add(0, e.getBbHeight() * 0.5, 0), feet.add(0, -0.8, 0));
        if (hit.getType() != HitResult.Type.BLOCK) return;
        var state = level.getBlockState(hit.getBlockPos());
        double speed = data.motion.length();
        e.setInvulnerableTime(0);
        e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(player, Combat.IMPACT), AscendantConfig.damage((float) Math.min(6, 1 + speed * 1.4)));
        Vec3 at = hit.getLocation();
        level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, state), at.x, at.y + 0.1, at.z, 26, 0.35, 0.1, 0.35, 0.25);
        Net.fx(level, Fx.GRIND, at, data.motion.normalize(), (float) Math.min(2, speed), player, net.minecraft.world.level.block.Block.getId(state));
        level.playSound(null, at.x, at.y, at.z, state.getSounds(level).breakSound().map(h -> h.value()).orElse(ModRegistry.S_PUNCH.get()), player.getSoundSource(), 1.1f, 0.7f);
    }

    /** Lets go. At speed they keep the hero's momentum. */
    public static void drop(ServerPlayer player, HeroData data) {
        LivingEntity e = release(player, data);
        if (e == null) return;
        if (speedy(data)) {
            Combat.hurl(player, e, cap(data.motion.scale(1.15)));
            Net.fx(player.level(), Fx.THROW, e.getBoundingBox().getCenter(), data.motion.normalize(), 0.3f, player, e.getId());
        }
        else e.syncVelocity = true;
    }

    /** Sets them on their feet, however fast the hero is going. */
    public static void setDown(ServerPlayer player, HeroData data) {
        LivingEntity e = release(player, data);
        if (e == null) return;
        e.setDeltaMovement(Vec3.ZERO);
        e.resetFallDistance();
        e.syncVelocity = true;
    }

    private static LivingEntity release(ServerPlayer player, HeroData data) {
        LivingEntity e = data.held;
        if (e == null) return null;
        data.held = null;
        data.winding = false;
        data.wind = data.blows = 0;
        data.dirty = true;
        HELD.remove(e);
        if (!e.isAlive() || e.isRemoved() || e.level() != player.level()) return null;
        // Never leave them inside a wall.
        if (!e.level().noCollision(e, e.getBoundingBox().deflate(0.05))) {
            Vec3 p = player.position();
            e.snapTo(p.x, p.y + 0.1, p.z, e.getYRot(), e.getXRot());
        }
        return e;
    }

    private static Vec3 cap(Vec3 v) { return v.length() > FASTEST ? v.normalize().scale(FASTEST) : v; }

    /** Starts hauling them back. The longer it goes on, the further they will go. */
    static void wind(ServerPlayer player, HeroData data) {
        if (data.winding) return;
        // Cuts a beating short rather than being swallowed by it.
        data.punchLock = 0;
        data.winding = true;
        data.wind = 0;
        data.dirty = true;
        player.level().playSound(null, player.blockPosition(), ModRegistry.S_WHOOSH.get(), player.getSoundSource(), 0.6f, 0.6f);
    }

    static void toss(ServerPlayer player, HeroData data) {
        if (!data.winding || data.punchLock > 0) return;
        float power = Math.min(1, data.wind / (float) WIND);
        data.punchLock = 12;
        ServerLevel level = player.level();
        Net.anim(player, "hurl");
        level.playSound(null, player.blockPosition(), ModRegistry.S_WHOOSH.get(), player.getSoundSource(), 1.2f, 0.8f - 0.25f * power);
        // Leaves the hand as the arm comes through.
        data.schedule(2, () -> {
            LivingEntity e = release(player, data);
            if (e == null) return;
            Vec3 look = aim(player, data, e);
            double carry = Math.max(0, data.motion.dot(look));
            Combat.hurl(player, e, cap(look.scale(Mth.lerp(power, FLICK, FULL) + carry * 0.7).add(0, 0.10, 0)));
            track(player, data, e);
            Net.fx(level, Fx.THROW, e.getBoundingBox().getCenter(), look, 0.35f + 0.65f * power, player, e.getId());
            level.playSound(null, player.blockPosition(), ModRegistry.S_PUNCH_HEAVY.get(), player.getSoundSource(), 1f + 0.6f * power, 1.15f - 0.3f * power);
            // Hard enough that the air behind them claps shut.
            if (power > 0.95f) level.playSound(null, player.blockPosition(), ModRegistry.S_SONIC_BOOM.get(), player.getSoundSource(), 0.9f, 1.35f);
        });
    }

    /** At whoever is locked on, or whatever the crosshair is on, from where the target actually is. */
    private static Vec3 aim(ServerPlayer player, HeroData data, LivingEntity e) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle(), from = e.getBoundingBox().getCenter();
        if (player.level().getEntity(data.lockTarget) instanceof LivingEntity l && l != e && l.isAlive()) {
            // Far targets have moved by the time a body gets there.
            Vec3 at = l.getBoundingBox().getCenter(), to = at.add(l.getDeltaMovement().multiply(1, 0, 1).scale(at.distanceTo(from) / FULL)).subtract(from);
            if (to.normalize().dot(look) > 0.6) return to.normalize();
        }
        HitResult hit = Combat.ray(player, eye, look, 48, 0.3, o -> o != e && Combat.canHarm(player, o));
        Vec3 to = hit.getLocation().subtract(from);
        return to.dot(look) < 1.2 ? look : to.normalize();
    }

    /** The flight ended in terrain, with them in front. */
    static void crash(ServerPlayer player, HeroData data, Vec3 at, float power) {
        LivingEntity e = release(player, data);
        if (e == null) return;
        e.setInvulnerableTime(0);
        e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(player, Combat.IMPACT), AscendantConfig.damage(10 + 16 * power));
        e.setInvulnerableTime(12);
        Net.fx(player.level(), Fx.SLAM_IMPACT, at, data.motion.normalize().scale(-1), power, player);
    }

}

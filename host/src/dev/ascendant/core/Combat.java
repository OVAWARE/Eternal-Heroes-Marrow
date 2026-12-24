package dev.ascendant.core;

import dev.ascendant.Ascendant;
import dev.ascendant.hero.overdrive.Overdrive;
import dev.ascendant.net.Net;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

public final class Combat {
    public static final ResourceKey<DamageType> IMPACT = damageType("impact");
    public static final ResourceKey<DamageType> HEAT = damageType("heat_vision");
    public static final ResourceKey<DamageType> CURSED = damageType("cursed_technique");
    public static final ResourceKey<DamageType> VOID = damageType("infinite_void");

    public static final ResourceKey<DamageType> LIGHTNING = damageType("lightning");
    public static final ResourceKey<DamageType> SLASH = damageType("slash");
    public static final ResourceKey<DamageType> WORLD = damageType("world_slash");
    public static final ResourceKey<DamageType> FUGA = damageType("fuga");
    public static final ResourceKey<DamageType> SWORD = damageType("knight_sword");
    public static final ResourceKey<DamageType> STAR = damageType("knight_star");
    public static final ResourceKey<DamageType> GRIP = damageType("knight_grip");
    public static final ResourceKey<DamageType> THREAD = damageType("thread");
    public static final ResourceKey<DamageType> ROARING = damageType("roaring");
    public static final ResourceKey<DamageType> SHADOW = damageType("shadow");
    public static final ResourceKey<DamageType> CHAOS = damageType("chaos");
    public static final ResourceKey<DamageType> REPULSE = damageType("repulse");
    public static final ResourceKey<DamageType> MAGMA = damageType("magma");
    public static final ResourceKey<DamageType> FLOWERS = damageType("flowers");

    public static final ResourceKey<DamageType> SUNFIRE = damageType("sunfire");
    public static final ResourceKey<DamageType> UMBRA = damageType("umbra");
    public static final ResourceKey<DamageType> CREASED = damageType("creased");
    public static final ResourceKey<DamageType> KARMA = damageType("karma");
    public static final ResourceKey<DamageType> DETERMINATION = damageType("determination");

    /** Someone in flight who didn't choose to be. */
    private static final class Launch {
        final ServerPlayer by;
        long until;
        Vec3 velocity;
        /** Thrown bodies go through walls until they run out of speed. */
        boolean thrown;
        /** Driven downward: craters where it lands. */
        boolean slam;
        /** Sent flying by a combo, which keeps its landing modest too. */
        boolean quiet;
        final java.util.Set<Entity> struck = new java.util.HashSet<>();

        Launch(ServerPlayer by, long until, Vec3 velocity) {
            this.by = by;
            this.until = until;
            this.velocity = velocity;
        }

        /** How many it has been through. */
        int walls;
    }

    /** Set while a blow lands that nobody gets out of the way of. */
    public static boolean certain;

    private static final Map<LivingEntity, Launch> LAUNCHED = new HashMap<>();

    private Combat() {}

    private static ResourceKey<DamageType> damageType(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, net.minecraft.resources.Identifier.withDefaultNamespace("ascendant/" + name));
    }

    public static DamageSource source(Entity attacker, ResourceKey<DamageType> type) {
        return new DamageSource(attacker.registryAccess().getOrThrow(type), attacker);
    }

    public static DamageSource source(Entity direct, Entity attacker, ResourceKey<DamageType> type) {
        return new DamageSource(direct.registryAccess().getOrThrow(type), direct, attacker);
    }

    public static boolean canHarm(Entity attacker, Entity target) {
        if (target == attacker || !target.isAlive() || target.isSpectator() || !target.isAttackable()) return false;
        if (Allegiance.peace(attacker, target)) return false;
        if (target instanceof Player tp) return !tp.isCreative() && (!(attacker instanceof Player ap) || ap.canHarmPlayer(tp));
        return !(target instanceof TamableAnimal pet && pet.getOwner() == attacker);
    }

    public static BlockHitResult clip(Entity viewer, Vec3 from, Vec3 to) {
        return viewer.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, viewer));
    }

    /** First block or entity along a ray. Shared by server hits and client beams so both agree on where a beam ends. */
    public static HitResult ray(Entity viewer, Vec3 from, Vec3 dir, double range, double fat, Predicate<Entity> filter) {
        Vec3 to = from.add(dir.scale(range));
        BlockHitResult block = clip(viewer, from, to);
        Vec3 end = block.getLocation();
        AABB box = new AABB(from, end).inflate(1 + fat);
        Entity best = null;
        Vec3 bestPos = null;
        double bestD = from.distanceToSqr(end);
        for (Entity e : viewer.level().getEntities(viewer, box, filter)) {
            AABB b = e.getBoundingBox().inflate(fat);
            Vec3 at = b.contains(from) ? from : b.clip(from, end).orElse(null);
            if (at == null) continue;
            double d = from.distanceToSqr(at);
            if (d < bestD) {
                bestD = d;
                best = e;
                bestPos = at;
            }
        }
        return best != null ? new EntityHitResult(best, bestPos) : block;
    }

    // ------------------------------------------------------------------ melee

    static void strike(ServerPlayer player, Hero hero, Strike strike, int lockedId) {
        if (!player.isAlive()) return;
        ServerLevel level = player.level();
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        LivingEntity locked = level.getEntity(lockedId) instanceof LivingEntity l && canHarm(player, l)
                && l.getBoundingBox().distanceToSqr(eye) < Mth.square(strike.reach() + 2.2) ? l : null;
        // A lock forgives sloppy aim: the blow goes where the target is.
        Vec3 dir = locked != null ? locked.getBoundingBox().getCenter().subtract(eye).normalize() : look;
        boolean pull = strike.kind() == Strike.Kind.PULL;
        Vec3 centre = eye.add(dir.scale(pull ? strike.reach() * 0.5 : 2));
        double reach = pull ? strike.reach() * 0.6 : strike.reach();
        float damage = AscendantConfig.damage(hero.punchDamage() * strike.damage() * hero.logic().power(HeroData.get(player)));
        LivingEntity held = HeroData.get(player).held;
        LivingEntity first = null;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(centre, centre).inflate(reach), e -> canHarm(player, e) && e != held)) {
            Vec3 to = target.getBoundingBox().getCenter().subtract(eye);
            if (target != locked && (to.length() > 1 && to.normalize().dot(dir) < (pull ? 0.7 : 0.45) || !player.hasLineOfSight(target))) continue;
            target.setInvulnerableTime(0);
            if (!target.hurtServer((net.minecraft.server.level.ServerLevel) target.level(), source(player, hero.logic().fists(strike)), damage) && !Overdrive.landed(HeroData.get(player), target)) continue;
            Vec3 flat = new Vec3(dir.x, 0, dir.z).normalize();
            switch (strike.kind()) {
                case LIGHT -> {
                    shove(target, flat.scale(strike.forward()).add(0, target.onGround() ? strike.up() : 0.16 + strike.up(), 0));
                    if (strike.forward() > 0.6) launch(player, target, dir.scale(strike.forward()).add(0, strike.up(), 0));
                }
                case LAUNCHER -> launch(player, target, flat.scale(strike.forward()).add(0, strike.up(), 0));
                case SLAM -> spike(player, target, flat.scale(strike.forward()).add(0, strike.up(), 0));
                case PULL -> {
                    Vec3 spot = player.position().add(new Vec3(look.x, 0, look.z).normalize().scale(1.7));
                    // Air drag and friction eat most of it, hence the overshoot.
                    shove(target, spot.subtract(target.position()).scale(0.34).add(0, 0.14, 0));
                }
                case FINISHER -> launch(player, target, dir.scale(strike.forward()).add(0, strike.up(), 0));
            }
            Launch flung = LAUNCHED.get(target);
            if (flung != null) flung.quiet = true;
            if (first == null || target == locked || first != locked && target.distanceToSqr(player) < first.distanceToSqr(player)) first = target;
        }
        if (first == null) return;
        Vec3 at = first.getBoundingBox().getCenter().add(0, first.getBbHeight() * 0.15, 0).subtract(dir.scale(first.getBbWidth() * 0.5));
        boolean heavy = strike.kind() != Strike.Kind.LIGHT;
        Vec3 out = strike.kind() == Strike.Kind.LAUNCHER ? dir.add(0, 1.4, 0).normalize() : strike.kind() == Strike.Kind.SLAM ? dir.add(0, -1.6, 0).normalize() : dir;
        // Combos are read through the animation and the sound; the light show belongs to powers.
        Net.fx(level, Fx.SPARK, at, out, heavy ? 1.6f : 1, player);
        level.playSound(null, at.x, at.y, at.z, (heavy ? ModRegistry.S_PUNCH_HEAVY : ModRegistry.S_PUNCH).get(), player.getSoundSource(), 1.1f, hero.logic().punchPitch() + level.getRandom().nextFloat() * 0.12f);
        player.causeFoodExhaustion(0.1f);
    }

    public static void shove(Entity target, Vec3 velocity) {
        double resist = target instanceof LivingEntity l ? 1 - l.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE) : 1;
        target.setDeltaMovement(target.getDeltaMovement().scale(0.2).add(velocity.scale(Math.max(0, resist))));
        target.needsSync = true;
        target.syncVelocity = true;
    }

    /** Drives a target into the ground. */
    public static void spike(ServerPlayer by, LivingEntity target, Vec3 velocity) {
        launch(by, target, velocity);
        LAUNCHED.get(target).slam = true;
    }

    /** Shoves a target hard enough that hitting a wall on the way leaves a mark. */
    public static void launch(ServerPlayer by, LivingEntity target, Vec3 velocity) {
        target.setOnGround(false);
        shove(target, velocity);
        LAUNCHED.put(target, new Launch(by, target.level().getGameTime() + 30, velocity));
    }

    /** Throws a body. Knockback resistance doesn't help someone who has already been picked up. */
    public static void hurl(ServerPlayer by, LivingEntity target, Vec3 velocity) {
        target.setOnGround(false);
        target.setDeltaMovement(velocity);
        target.needsSync = true;
        target.syncVelocity = true;
        Launch l = new Launch(by, target.level().getGameTime() + 110, velocity);
        l.thrown = true;
        LAUNCHED.put(target, l);
    }

    static void forget(LivingEntity e) { LAUNCHED.remove(e); }

    static void tickLaunched(ServerLevel level) {
        if (LAUNCHED.isEmpty()) return;
        for (var entry : new java.util.ArrayList<>(LAUNCHED.entrySet())) {
            LivingEntity e = entry.getKey();
            Launch l = entry.getValue();
            if (e.isRemoved() || !e.isAlive()) {
                LAUNCHED.remove(e);
                continue;
            }
            if (e.level() != level) continue;
            // Someone hanging in slowed time hasn't travelled, landed or run out of flight yet.
            if (TimeField.waiting(e)) {
                l.until++;
                continue;
            }
            double speed = l.velocity.length();
            boolean ground = e.verticalCollision && l.velocity.y < -0.35;
            if (level.getGameTime() > l.until) {
                LAUNCHED.remove(e);
                continue;
            }
            if (l.thrown && speed > 0.8) bowl(level, e, l, speed);
            if (l.slam && ground) {
                LAUNCHED.remove(e);
                hit(level, e, l, new Vec3(0, -1, 0), 7, Fx.SLAM_IMPACT, 0.9f, 1.7);
            } else if ((e.horizontalCollision || l.thrown && ground) && speed > 1) {
                Vec3 dir = l.velocity.normalize();
                if (!l.thrown) {
                    LAUNCHED.remove(e);
                    hit(level, e, l, dir, 6, Fx.WALL_CRASH, 0.8f, 0);
                } else if (speed > 1.1 && drill(level, e, l, dir) > 0) {
                    // Through the wall and out the other side, a little slower each time.
                    l.velocity = l.velocity.scale(0.84);
                    e.setDeltaMovement(l.velocity);
                    e.needsSync = e.syncVelocity = true;
                    continue;
                } else {
                    LAUNCHED.remove(e);
                    float force = (float) Math.clamp(speed / 3, 0.5, 1.7);
                    hit(level, e, l, dir, 5 + 9 * force, Fx.SLAM_IMPACT, 0.7f + 0.7f * force, 1.3 + 1.3 * force);
                    // Whoever was standing there wishes they hadn't been.
                    e.setInvulnerableTime(12);
                    shockwave(l.by, e.position(), 2.5 + 2 * force, 6 * force, 0.8 * force);
                }
            }
            l.velocity = e.getDeltaMovement();
            // Vanilla air drag would stop a thrown body within a few metres.
            if (l.thrown && speed > 0.9 && l.velocity.length() > 0.6) {
                l.velocity = new Vec3(l.velocity.x * 1.07, l.velocity.y + 0.03, l.velocity.z * 1.07);
                e.setDeltaMovement(l.velocity);
                // The first asks for its position to go out every tick, or they would be seen flying in jerks.
                e.needsSync = e.syncVelocity = true;
            }
        }
    }

    private static int drill(ServerLevel level, LivingEntity e, Launch l, Vec3 dir) {
        Vec3 centre = e.getBoundingBox().getCenter().add(dir.scale(1.1 + e.getBbWidth() * 0.5));
        net.minecraft.world.level.block.state.BlockState state = level.getBlockState(net.minecraft.core.BlockPos.containing(centre));
        int n = Destruction.sphere(level, l.by, centre, 1.25 + Math.max(e.getBbWidth(), e.getBbHeight()) * 0.5, 6, 0.08f);
        if (n == 0) return 0;
        // The first wall is the one that hurts. By the third there isn't much left to break.
        float speed = (float) l.velocity.length();
        boolean first = l.walls++ == 0;
        e.setInvulnerableTime(0);
        e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), source(l.by, IMPACT), AscendantConfig.damage(first ? 4 + speed * 3.2f : 1.5f + speed));
        if (first && speed > 2) {
            Net.fx(level, Fx.SLAM_IMPACT, e.getBoundingBox().getCenter().add(dir.scale(0.5)), dir.scale(-1), 0.6f + speed * 0.2f, e);
            level.playSound(null, e.blockPosition(), ModRegistry.S_PUNCH_HEAVY.get(), e.getSoundSource(), 1.6f, 0.5f);
        }
        if (state.isAir()) state = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
        Net.fx(level, Fx.PLOW, centre, dir, 1, e, net.minecraft.world.level.block.Block.getId(state));
        level.playSound(null, e.blockPosition(), ModRegistry.S_PUNCH_HEAVY.get(), e.getSoundSource(), 1f, 0.65f);
        return n;
    }

    /** A thrown body takes others with it. */
    private static void bowl(ServerLevel level, LivingEntity e, Launch l, double speed) {
        for (LivingEntity o : level.getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().expandTowards(l.velocity).inflate(0.4), o -> o != e && canHarm(l.by, o))) {
            if (!l.struck.add(o)) continue;
            o.hurtServer((net.minecraft.server.level.ServerLevel) o.level(), source(l.by, IMPACT), AscendantConfig.damage((float) (4 + speed * 3)));
            launch(l.by, o, l.velocity.scale(0.7).add(0, 0.35, 0));
            Net.fx(level, Fx.PUNCH_HIT, o.getBoundingBox().getCenter(), l.velocity.normalize(), 1, e);
            level.playSound(null, o.blockPosition(), ModRegistry.S_PUNCH_HEAVY.get(), e.getSoundSource(), 0.8f, 1.1f);
        }
    }

    private static void hit(ServerLevel level, LivingEntity e, Launch l, Vec3 dir, float damage, Fx fx, float power, double crater) {
        Vec3 centre = e.getBoundingBox().getCenter();
        BlockHitResult wall = clip(e, centre, centre.add(dir.scale(e.getBbWidth() + e.getBbHeight() * 0.5 + 0.8)));
        Vec3 at = wall.getLocation(), normal = wall.getType() == HitResult.Type.MISS ? dir.scale(-1) : Vec3.atLowerCornerOf(wall.getDirection().getUnitVec3i());
        e.setInvulnerableTime(0);
        e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), source(l.by, IMPACT), AscendantConfig.damage(damage));
        Net.fx(level, l.quiet ? Fx.SPARK : fx, at, normal, l.quiet ? 1.6f : power, e);
        if (crater > 0 && !l.quiet) Destruction.sphere(level, l.by, at.subtract(normal.scale(0.3)), crater, 6, 0.2f);
        level.playSound(null, e.blockPosition(), ModRegistry.S_PUNCH_HEAVY.get(), e.getSoundSource(), 1.2f, 0.75f);
    }

    // ------------------------------------------------------------------ area

    /** Radial push with falloff. */
    public static void shockwave(ServerPlayer player, Vec3 centre, double radius, double damage, double force) {
        for (Entity e : player.level().getEntities(player, new AABB(centre, centre).inflate(radius), e -> !Grab.isHeld(e) && e.isPushable() || e instanceof net.minecraft.world.entity.item.ItemEntity)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(centre);
            double d = to.length();
            if (d > radius) continue;
            double falloff = 1 - d / radius * 0.7;
            if (e instanceof LivingEntity l) {
                if (!canHarm(player, l)) continue;
                l.hurtServer((net.minecraft.server.level.ServerLevel) l.level(), source(player, IMPACT), AscendantConfig.damage((float) (damage * falloff)));
                launch(player, l, to.normalize().add(0, 0.45, 0).scale(force * falloff));
            } else {
                shove(e, to.normalize().add(0, 0.4, 0).scale(force * falloff));
            }
        }
    }
}

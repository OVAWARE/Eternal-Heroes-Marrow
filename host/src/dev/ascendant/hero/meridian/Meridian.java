package dev.ascendant.hero.meridian;

import dev.ascendant.core.*;
import dev.ascendant.entity.Domain;
import dev.ascendant.entity.ImprintEntity;
import dev.ascendant.hero.flowery.Flowery;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** What his powers do, on the server. */
public final class Meridian {
    private static final int AGAIN = 900, SNAP_AGAIN = 3600;
    public static final double STILL = 8, SUNS = 13;
    /** How long somebody stays a shadow: anybody, a player, and everybody at once. */
    private static final int BURNED = 110, BURNED_PLAYER = 60, BURNED_DARK = 80;

    /** Things stopped in mid-air, and whether they minded gravity before. */
    private static final Map<Entity, Boolean> STOPPED = new WeakHashMap<>();

    private Meridian() {}

    /** Whether it is Midnight at the moment. */
    public static boolean dark(HeroData d) { return d.omega > 0; }

    private static void play(ServerPlayer p, Vec3 at, SoundEvent s, float volume, float pitch) { p.level().playSound(null, at.x, at.y, at.z, s, p.getSoundSource(), volume, pitch); }

    private static boolean hurt(ServerPlayer p, LivingEntity e, float damage, boolean dark) {
        e.setInvulnerableTime(0);
        return e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(p, dark ? Combat.UMBRA : Combat.SUNFIRE), AscendantConfig.damage(damage * (dark ? 1.25f : 1)));
    }

    private static List<LivingEntity> near(ServerPlayer p, Vec3 at, double r) {
        return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r), e -> Combat.canHarm(p, e) && !ImprintEntity.holds(e) && e.getBoundingBox().getCenter().distanceTo(at) < r + e.getBbWidth() / 2);
    }

    /** Towards whoever is locked on to, or wherever he is looking. */
    private static Vec3 aim(ServerPlayer p, HeroData d, Vec3 from) {
        return p.level().getEntity(d.lockTarget) instanceof LivingEntity l && Combat.canHarm(p, l) && l.distanceTo(p) < 60 ? l.getBoundingBox().getCenter().subtract(from).normalize() : p.getLookAngle();
    }

    // ------------------------------------------------------------------ every tick

    static void tick(ServerPlayer p, HeroData d) {
        Ability now = d.activeAbility();
        if (!d.still.isEmpty() && now != MeridianAbilities.SOLSTICE) drop(d);
        if (d.act == MeridianAbilities.ACT_TURN && now != MeridianAbilities.MIDNIGHT) d.act = 0;
        if (d.act == MeridianAbilities.ACT_LAST_HOUR) {
            if (now != MeridianAbilities.MIDNIGHT && Domain.of(p) == null) fade(p, d);
        } else if (d.omega > 0 && d.act == 0 && --d.omega == 0) fade(p, d);
        // Close enough to dying, and it stops asking to be let out.
        long time = p.level().getGameTime();
        if (d.omega == 0 && d.act == 0 && p.getHealth() < p.getMaxHealth() * 0.25f && p.isAlive() && time >= d.snapped && !p.isCreative()) {
            d.snapped = time + SNAP_AGAIN;
            HeroServer.force(p, MeridianAbilities.MIDNIGHT);
        }
    }

    // ------------------------------------------------------------------ Midnight

    /** The light has gone out. */
    static void turn(ServerPlayer p, HeroData d) {
        d.omega = MeridianAbilities.DARK_TICKS;
        d.dirty = true;
        p.heal(10);
        Net.fx(p.level(), Fx.MIDNIGHT_OUT, p.position(), new Vec3(0, 1, 0), 1, p);
        for (LivingEntity e : near(p, p.position().add(0, 1, 0), 7)) {
            hurt(p, e, 6, true);
            e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0, true, false, false));
            Combat.launch(p, e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(1.1).add(0, 0.4, 0));
        }
    }

    /** And back on. */
    static void fade(ServerPlayer p, HeroData d) {
        d.omega = d.act = 0;
        d.dirty = true;
        int slot = d.hero().slotOf(MeridianAbilities.MIDNIGHT);
        d.cooldown[slot] = d.cooldownMax[slot] = AscendantConfig.FREE_CASTING.get() || p.isCreative() ? 20 : AGAIN;
        Net.anim(p, "me_return");
        Net.fx(p.level(), Fx.MIDNIGHT_GONE, p.position(), new Vec3(0, 1, 0), 1, p);
        play(p, p.position(), ModRegistry.S_MIDNIGHT_BACK.get(), 1.4f, 1);
    }

    // ------------------------------------------------------------------ Z

    static void lance(ServerPlayer p, HeroData d, float k) {
        ServerLevel level = p.level();
        boolean full = k >= 1;
        Vec3 eye = p.getEyePosition(), dir = aim(p, d, eye);
        BlockHitResult hit = Combat.clip(p, eye, eye.add(dir.scale(64)));
        Vec3 end = hit.getLocation();
        double wide = 0.35 + 0.55 * k;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1.5), e -> Combat.canHarm(p, e) && !ImprintEntity.holds(e) && (e.getBoundingBox().inflate(wide).clip(eye, end).isPresent() || e.getBoundingBox().inflate(wide).contains(eye)))) {
            if (!hurt(p, e, Mth.lerp(k, 8, 26), false)) continue;
            e.igniteForSeconds(full ? 5 : 2);
            Combat.launch(p, e, dir.scale(0.5 + 1.1 * k).add(0, 0.2, 0));
        }
        if (hit.getType() != HitResult.Type.MISS) {
            Destruction.sphere(level, p, end, full ? 3.4 : 1.1 + k, 8, 0.25f);
            if (full) for (LivingEntity e : near(p, end, 5)) hurt(p, e, 10, false);
        }
        Net.anim(p, "me_lance_fire");
        Net.fx(level, Fx.ZENITH_RAY, eye, end.subtract(eye), k, p, hit.getType() == HitResult.Type.MISS ? 0 : 1);
        play(p, eye, (full ? ModRegistry.S_LANCE_FULL : ModRegistry.S_LANCE).get(), 1.6f, 1.1f - 0.15f * k);
    }

    /** One for each of them, and then for each of them again. */
    static void tendrils(ServerPlayer p, HeroData d, float k) {
        int count = 3 + Math.round(5 * k);
        double range = 14 + 8 * k;
        Vec3 look = p.getLookAngle(), eye = p.getEyePosition();
        List<LivingEntity> in = near(p, eye, range);
        in.removeIf(e -> e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) < 0.55 || !p.hasLineOfSight(e));
        in.sort(Comparator.comparingDouble(e -> e.distanceToSqr(p)));
        Net.anim(p, "mi_strike");
        play(p, eye, ModRegistry.S_TENDRIL.get(), 1.4f, 1);
        for (int i = 0; i < count; i++) {
            LivingEntity e = in.isEmpty() ? null : in.get(i % in.size());
            int at = i;
            d.schedule(2 + i * 2, () -> tendril(p, e, at, range));
        }
    }

    private static void tendril(ServerPlayer p, LivingEntity e, int i, double range) {
        Vec3 look = p.getLookAngle(), back = p.position().add(0, 1.15, 0).subtract(look.multiply(1, 0, 1).normalize().scale(0.25)), to;
        if (e == null || !e.isAlive() || ImprintEntity.holds(e)) {
            // Nobody there: the ground will do.
            var r = p.getRandom();
            Vec3 way = look.add((r.nextDouble() - 0.5) * 0.7, (r.nextDouble() - 0.6) * 0.4, (r.nextDouble() - 0.5) * 0.7).normalize();
            to = Combat.clip(p, p.getEyePosition(), p.getEyePosition().add(way.scale(range * 0.7))).getLocation();
        } else {
            to = e.getBoundingBox().getCenter();
            hurt(p, e, 7, true);
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 2, true, false, false));
            Vec3 in = p.position().subtract(e.position());
            Combat.shove(e, in.length() < 3 ? new Vec3(0, 0.15, 0) : in.normalize().scale(0.45).add(0, 0.16, 0));
        }
        Net.fx(p.level(), Fx.TENDRIL, back, to.subtract(back), e == null ? 0.7f : 1, p, i);
        play(p, to, ModRegistry.S_TENDRIL_HIT.get(), 0.8f, 0.9f + 0.05f * i);
    }

    // ------------------------------------------------------------------ X

    /** Whether something has been told to stay where it is. */
    public static boolean waits(Entity e) { return !STOPPED.isEmpty() && STOPPED.containsKey(e); }

    static void still(ServerPlayer p, HeroData d) {
        Vec3 mid = p.position().add(0, 1, 0);
        for (Projectile e : p.level().getEntitiesOfClass(Projectile.class, new AABB(mid, mid).inflate(STILL), e -> e.getOwner() != p && !waits(e) && e.getDeltaMovement().lengthSqr() > 0.01)) {
            if (d.still.size() >= 80 || e.position().distanceTo(mid) > STILL) continue;
            STOPPED.put(e, e.isNoGravity());
            d.still.add(e);
            e.setDeltaMovement(Vec3.ZERO);
            e.setNoGravity(true);
            e.syncVelocity = true;
            Net.fx(p.level(), Fx.STILLED, e.position(), e.getLookAngle(), 1, p);
            play(p, e.position(), ModRegistry.S_INFINITY_BLOCK.get(), 0.5f, 1.5f);
        }
        for (LivingEntity e : near(p, mid, STILL)) {
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 6, 5, true, false, false));
            e.setDeltaMovement(e.getDeltaMovement().multiply(0.25, 0.7, 0.25));
            e.syncVelocity = true;
        }
    }

    /** All of it back the way it came, or whichever way he is looking. */
    static void fling(ServerPlayer p, HeroData d) {
        Vec3 eye = p.getEyePosition(), look = aim(p, d, eye), at = Combat.clip(p, eye, eye.add(look.scale(48))).getLocation();
        List<Entity> all = new ArrayList<>(d.still);
        drop(d);
        for (Entity e : all) {
            if (e.isRemoved()) continue;
            if (e instanceof Projectile q) q.setOwner(p);
            e.setDeltaMovement(at.subtract(e.position()).normalize().scale(3));
            e.syncVelocity = true;
        }
        for (LivingEntity e : near(p, p.position().add(0, 1, 0), STILL)) {
            if (e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) < 0.1) continue;
            hurt(p, e, 6 + Math.min(8, all.size()), false);
            Combat.launch(p, e, look.scale(1.7).add(0, 0.35, 0));
        }
        Net.anim(p, "me_fling");
        Net.fx(p.level(), Fx.FLUNG, eye, look, 1, p);
        play(p, eye, ModRegistry.S_FLING.get(), 1.4f, 1);
    }

    /** Lets go of everything without sending it anywhere. */
    static void drop(HeroData d) {
        for (Entity e : d.still) {
            Boolean floats = STOPPED.remove(e);
            if (floats != null && !e.isRemoved()) e.setNoGravity(floats);
        }
        d.still.clear();
    }

    /** Down into the floor here, up out of it over there. */
    static void melt(ServerPlayer p, HeroData d) {
        ServerLevel level = p.level();
        LivingEntity e = Flowery.target(p, d, 32);
        Vec3 from = p.position(), eye = p.getEyePosition(), to = null;
        if (e != null) {
            // Behind them, if there is a behind.
            Vec3 f = Vec3.directionFromRotation(0, e.getYRot());
            for (Vec3 way : new Vec3[]{f.scale(-1), new Vec3(-f.z, 0, f.x), new Vec3(f.z, 0, -f.x), f}) {
                Vec3 spot = e.position().add(way.scale(1.2 + e.getBbWidth() / 2));
                if (to == null && level.noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(spot))) to = spot;
            }
        }
        if (to == null) {
            BlockHitResult hit = Combat.clip(p, eye, eye.add(p.getLookAngle().scale(24)));
            Vec3 spot = hit.getLocation().subtract(p.getLookAngle().scale(hit.getType() == HitResult.Type.MISS ? 0 : 0.6)).add(Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i()).scale(hit.getType() == HitResult.Type.MISS ? 0 : 0.3));
            for (double up : new double[]{0, 0.5, 1, -1, -1.6}) if (to == null && level.noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(spot.add(0, up, 0)))) to = spot.add(0, up, 0);
        }
        if (to == null) return;
        Net.fx(level, Fx.MELT, from, to.subtract(from), 0, p);
        float yaw = e == null ? 0 : (float) (Mth.atan2(e.getZ() - to.z, e.getX() - to.x) * Mth.RAD_TO_DEG) - 90;
        p.connection.teleport(new net.minecraft.world.entity.PositionMoveRotation(to, Vec3.ZERO, yaw, 0), e == null ? Set.of(Relative.X_ROT, Relative.Y_ROT) : Set.of(Relative.X_ROT));
        p.resetFallDistance();
        d.lastPos = null;
        Net.fx(level, Fx.MELT, to, to.subtract(from), 1, p);
        play(p, to, ModRegistry.S_MELT.get(), 1, 1.35f);
    }

    // ------------------------------------------------------------------ Z and X

    static void draw(ServerPlayer p, int t) {
        Vec3 mid = p.position().add(0, 1.4, 0);
        for (LivingEntity e : near(p, mid, SUNS + 3)) {
            Vec3 in = mid.subtract(e.getBoundingBox().getCenter());
            double l = in.length();
            if (l < 2.2) e.setDeltaMovement(e.getDeltaMovement().scale(0.5));
            else Combat.shove(e, in.scale((0.12 + 0.30 * t / MeridianAbilities.SUNS_FIRE) / l).add(0, 0.05, 0));
        }
    }

    static void suns(ServerPlayer p, HeroData d) {
        boolean dark = dark(d);
        ServerLevel level = p.level();
        Vec3 mid = p.position().add(0, 1.2, 0);
        for (LivingEntity e : near(p, mid, SUNS)) {
            Vec3 out = e.getBoundingBox().getCenter().subtract(mid);
            float k = (float) (1 - 0.6 * out.length() / SUNS);
            hurt(p, e, 36 * k, dark);
            if (!e.isAlive()) continue;
            if (!dark) e.igniteForSeconds(6);
            else e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, true, false, false));
            Combat.launch(p, e, out.lengthSqr() < 0.01 ? new Vec3(0, 1, 0) : out.normalize().scale(1.4 + 1.4 * k).add(0, 0.5, 0));
        }
        // The ground straight down is left alone, so that he still has something to stand on.
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5;
            Destruction.sphere(level, p, p.position().add(Math.cos(a) * 5.5, 0.2, Math.sin(a) * 5.5), 1.9, 4, 0.1f);
        }
        Net.fx(level, dark ? Fx.ECLIPSE : Fx.SUNS, mid, new Vec3(0, 1, 0), 1, p);
        play(p, mid, (dark ? ModRegistry.S_ECLIPSE : ModRegistry.S_SUNS).get(), 4, 1);
    }

    // ------------------------------------------------------------------ C

    static void imprint(ServerPlayer p, HeroData d) {
        if (!p.isAlive() || d.hero() != Heroes.MERIDIAN) return;
        if (!dark(d)) {
            LivingEntity e = Flowery.target(p, d, 28);
            if (e == null || !p.hasLineOfSight(e)) {
                int slot = d.hero().slotOf(MeridianAbilities.SHADOWBURN);
                d.cooldown[slot] = Math.min(d.cooldown[slot], 10);
                d.energy = Math.min(d.hero().maxEnergy(), d.energy + MeridianAbilities.SHADOWBURN.cost());
                return;
            }
            burn(p, e, p.position(), e instanceof ServerPlayer ? BURNED_PLAYER : BURNED);
            return;
        }
        // Everybody it can see.
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        List<LivingEntity> in = near(p, eye, 20);
        in.removeIf(e -> e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) < 0.5 || !p.hasLineOfSight(e));
        in.sort(Comparator.comparingDouble(e -> e.distanceToSqr(p)));
        for (int i = 0; i < Math.min(8, in.size()); i++) {
            LivingEntity e = in.get(i);
            d.schedule(1 + i, () -> burn(p, e, p.position(), e instanceof ServerPlayer ? BURNED_PLAYER : BURNED_DARK));
        }
    }

    /**
     * Leaves nothing of somebody but their shadow, for a while. Those with little enough left in them don't come back from it.
     *
     * @param light where the light was, so that they fall away from it
     */
    public static void burn(ServerPlayer p, LivingEntity e, Vec3 light, int ticks) {
        if (!e.isAlive() || !Combat.canHarm(p, e) || ImprintEntity.holds(e)) return;
        if (Grab.isHeld(e)) Grab.drop(p, HeroData.get(p));
        Vec3 away = e.position().subtract(light).multiply(1, 0, 1);
        away = away.lengthSqr() < 0.01 ? p.getLookAngle().multiply(1, 0, 1).normalize() : away.normalize();
        // Some things cast too much of a shadow to be put into it.
        if (e.typeHolder().is(dev.ascendant.Ascendant.BOSSES) || e.getBbWidth() > 4.5) {
            hurt(p, e, 18, true);
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 3, true, false, false));
            Net.fx(p.level(), Fx.UMBRA_HIT, e.getBoundingBox().getCenter(), away, 2, p);
            return;
        }
        boolean gone = !(e instanceof ServerPlayer) && e.getHealth() <= AscendantConfig.damage(12) * (dark(HeroData.get(p)) ? 1.25f : 1);
        ImprintEntity.burn(p, e, away, ticks, gone);
        play(p, e.position(), ModRegistry.S_IMPRINT.get(), 1.5f, 0.95f + 0.1f * p.getRandom().nextFloat());
    }
}

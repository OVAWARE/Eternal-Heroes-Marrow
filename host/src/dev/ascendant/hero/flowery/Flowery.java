package dev.ascendant.hero.flowery;

import dev.ascendant.core.*;
import dev.ascendant.entity.BloomStep;
import dev.ascendant.entity.FriendEntity;
import dev.ascendant.entity.PetalShot;
import dev.ascendant.entity.ThicketEntity;
import dev.ascendant.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Server-side rules that run alongside Flowery's abilities: dash hits, parries, stepping stones, the Omega clock. */
public final class Flowery {
    public static final int PETAL_FADE = 20 * 60;
    private static final float[] DASH_DAMAGE = {7, 8, 13};
    /** Blocks between footfalls; a little more than the width of a flower. */
    private static final double STRIDE = 2.0;

    private Flowery() {}

    public static void play(ServerPlayer p, SoundEvent s, float volume, float pitch) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), s, p.getSoundSource(), volume, pitch);
    }

    public static float power(HeroData d) { return d.omega > 0 ? 1.4f : 1; }

    /** The locked target, or whoever is roughly under the crosshair. */
    public static LivingEntity target(ServerPlayer p, HeroData d, double range) {
        if (p.level().getEntity(d.lockTarget) instanceof LivingEntity l && Combat.canHarm(p, l) && l.distanceTo(p) < range * 1.4) return l;
        return Combat.ray(p, p.getEyePosition(), p.getLookAngle(), range, 0.9, e -> e instanceof LivingEntity && Combat.canHarm(p, e)) instanceof EntityHitResult h
                && h.getEntity() instanceof LivingEntity l ? l : null;
    }

    public static boolean hurt(ServerPlayer by, Entity direct, LivingEntity target, float damage) {
        target.setInvulnerableTime(0);
        return target.hurtServer((net.minecraft.server.level.ServerLevel) target.level(), Combat.source(direct == null ? by : direct, by, Combat.FLOWERS), AscendantConfig.damage(damage * power(HeroData.get(by))));
    }

    // ------------------------------------------------------------------ every tick

    public static void tick(ServerPlayer player, HeroData d, Vec3 previous) {
        boolean dashing = d.isActive(FloweryAbilities.MY_JARONA);
        if (!dashing && d.chain > 0) {
            boolean spent = d.chain >= FloweryAbilities.CHAIN;
            if (spent || --d.chainWindow <= 0) {
                d.chain = 0;
                if (!spent && !player.isCreative() && !AscendantConfig.FREE_CASTING.get()) d.cooldown[0] = d.cooldownMax[0] = 40;
                d.dirty = true;
            }
        }
        if (d.act != 0 && !d.isActive(FloweryAbilities.OMEGA)) {
            d.act = 0;
            d.dirty = true;
        }
        if (d.petals != 0 && d.omega == 0 && --d.petalFade <= 0) {
            d.petals = 0;
            d.dirty = true;
        }
        if (d.omega > 0 && d.act == 0 && --d.omega == 0) wane(player, d);
        if (d.dashLeft > 0) {
            d.dashLeft--;
            sweep(player, d, previous);
        }
        if (d.flight == FlightMode.BOOST) steps(player, d);
        else d.stepAt = null;
    }

    /** Leaves a trail of solid flowers in the air for anyone to follow. */
    private static void steps(ServerPlayer player, HeroData d) {
        Vec3 now = player.position();
        if (d.stepAt == null || d.stepAt.distanceToSqr(now) > 400) {
            d.stepAt = now;
            step(player, d, now);
            return;
        }
        for (double gap = now.distanceTo(d.stepAt); gap >= STRIDE; gap = now.distanceTo(d.stepAt)) {
            d.stepAt = d.stepAt.add(now.subtract(d.stepAt).scale(STRIDE / gap));
            // By the time the flower reaches their screen the runner has moved on: open it where the foot will be.
            step(player, d, d.stepAt.add(d.motion.scale(Math.min(6, 2 + player.connection.latency() / 50.0))));
        }
    }

    private static void step(ServerPlayer player, HeroData d, Vec3 at) {
        ServerLevel level = player.level();
        BlockPos pos = BlockPos.containing(at);
        if (!level.isLoaded(pos) || !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) return;
        BloomStep s = new BloomStep(ModRegistry.BLOOM.get(), level);
        s.setOwner(player);
        s.open(player.getId(), d.omega > 0 ? 1 + d.stepCount % Friend.COUNT : 0, d.stepCount++);
        s.setPos(at.x, at.y - BloomStep.HEIGHT - 0.03, at.z);
        level.addFreshEntity(s);
        level.playSound(null, at.x, at.y, at.z, ModRegistry.S_BLOOM.get(), player.getSoundSource(), 0.55f, new float[]{1, 1.122f, 1.26f, 1.498f, 1.682f, 1.498f, 1.26f, 1.122f}[d.stepCount & 7] * 0.9f);
    }

    /** Hits everyone the dash actually passed through since last tick. */
    private static void sweep(ServerPlayer player, HeroData d, Vec3 previous) {
        Vec3 from = previous.add(0, 0.9, 0), to = player.position().add(0, 0.9, 0);
        double moved = from.distanceTo(to);
        boolean prism = d.act == FloweryAbilities.ACT_PRISM;
        if (moved < 0.8 || moved > 30) return;
        Vec3 dir = to.subtract(from).normalize();
        double fat = prism ? 2.8 : 0.85;
        for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(fat + 0.5), e -> Combat.canHarm(player, e) && !d.dashStruck.contains(e.getId()))) {
            AABB box = e.getBoundingBox().inflate(fat);
            if (!box.contains(from) && !box.contains(to) && box.clip(from, to).isEmpty()) continue;
            d.dashStruck.add(e.getId());
            Vec3 at = e.getBoundingBox().getCenter();
            if (prism) {
                hurt(player, null, e, 24);
                Combat.launch(player, e, dir.scale(2.2).add(0, 0.8, 0));
                Net.fx(player.level(), Fx.PRISM_HIT, at, dir, 1, player, d.cycle++ % Friend.COUNT + 1);
                play(player, ModRegistry.S_PUNCH_HEAVY.get(), 1.2f, 1.2f);
                continue;
            }
            int n = Math.min(d.chain, DASH_DAMAGE.length - 1);
            boolean last = n == DASH_DAMAGE.length - 1;
            hurt(player, null, e, DASH_DAMAGE[n]);
            if (last) Combat.launch(player, e, dir.scale(1.3).add(0, 0.55, 0));
            else Combat.shove(e, dir.scale(0.12).add(0, 0.34, 0));
            if (d.element >= 0) infuse(player, d, Friend.byId(d.element), e, dir);
            Net.fx(player.level(), Fx.JARONA_HIT, at, dir, last ? 1.4f : 1, player, d.element + 1);
            player.level().playSound(null, at.x, at.y, at.z, (last ? ModRegistry.S_PUNCH_HEAVY : ModRegistry.S_PUNCH).get(), player.getSoundSource(), 1.1f, 1.15f + n * 0.1f);
            player.level().playSound(null, at.x, at.y, at.z, ModRegistry.S_JARONA_HIT.get(), player.getSoundSource(), 0.9f, 1 + n * 0.12f);
        }
        // Arrows are thin and a dash is quick: catch them along the whole path, not just where he happens to be.
        for (Projectile shot : player.level().getEntitiesOfClass(Projectile.class, new AABB(from, to).inflate(1.6), s -> s.getOwner() != player && s.getDeltaMovement().lengthSqr() > 0.04)) {
            if (d.parriedAt != player.tickCount) parry(player, d, shot);
        }
        if (!prism && !d.refreshed) {
            for (ThicketEntity t : player.level().getEntitiesOfClass(ThicketEntity.class, player.getBoundingBox().inflate(32))) {
                Vec3 at = t.pluck(from, to);
                if (at == null) continue;
                d.refreshed = true;
                d.energy = Math.min(d.hero().maxEnergy(), d.energy + 10);
                Net.fx(player.level(), Fx.PLUCK, at, dir, 1, player);
                play(player, ModRegistry.S_PETALS_FULL.get(), 0.8f, 1.5f);
                break;
            }
        }
    }

    /** As Omega, each Jarona borrows from the next friend in line. */
    public static void infuse(ServerPlayer player, HeroData d, Friend f, LivingEntity e, Vec3 dir) {
        switch (f) {
            case ORANGE -> {
                hurt(player, null, e, 4);
                Combat.launch(player, e, dir.scale(1.7).add(0, 0.5, 0));
            }
            case GREEN -> e.igniteForSeconds(5);
            case SETH -> e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 3), player);
            case AQUA -> {
                for (int i = 1; i <= 3; i++) d.schedule(4 * i, () -> {
                    if (!e.isAlive()) return;
                    hurt(player, null, e, 2);
                    Net.fx(player.level(), Fx.SHOT_HIT, e.getBoundingBox().getCenter(), dir, 0.8f, player, Friend.AQUA.ordinal());
                    player.level().playSound(null, e.blockPosition(), ModRegistry.S_KNIVES.get(), player.getSoundSource(), 0.6f, 1.5f);
                });
            }
            case BLUE -> Combat.launch(player, e, new Vec3(0, 1.0, 0));
            case YELLOW -> PetalShot.butterflies(player, e.getBoundingBox().getCenter(), 4);
        }
    }

    // ------------------------------------------------------------------ defence

    /** @return true if the hit never lands */
    public static boolean deflects(ServerPlayer player, HeroData d, DamageSource source) {
        if (d.act == FloweryAbilities.ACT_TRANSFORM || d.act == FloweryAbilities.ACT_PRISM && d.activeTicks >= FloweryAbilities.PRISM_CHARGE) return true;
        if (d.isActive(FloweryAbilities.FOUR_WAY)) return d.activeTicks >= FloweryAbilities.SPLIT;
        if (!d.isActive(FloweryAbilities.MY_JARONA)) return false;
        int t = d.activeTicks - FloweryAbilities.windup(d);
        if (t < -4 || t > 4) return false;
        Entity direct = source.getDirectEntity();
        if (direct == null) return false;
        if (d.parriedAt != player.tickCount) parry(player, d, direct);
        return true;
    }

    /** Sends an attack back where it came from. */
    private static void parry(ServerPlayer player, HeroData d, Entity direct) {
        ServerLevel level = player.level();
        d.parriedAt = player.tickCount;
        d.refreshed = true;
        d.energy = Math.min(d.hero().maxEnergy(), d.energy + 15);
        Vec3 from = player.getBoundingBox().getCenter(), away = direct.getBoundingBox().getCenter().subtract(from).normalize();
        if (direct instanceof Projectile shot) {
            Vec3 back = shot.getDeltaMovement().scale(-1.3);
            // The projectile reacts to a failed hit by itself right after this; have the last word.
            d.schedule(1, () -> {
                if (shot.isRemoved()) return;
                Vec3 v = shot.getOwner() instanceof LivingEntity o && o != player && o.isAlive() ? o.getEyePosition().subtract(shot.position()).normalize().scale(Math.max(1.4, back.length())) : back;
                shot.setOwner(player);
                shot.setDeltaMovement(v);
                shot.needsSync = shot.syncVelocity = true;
            });
        } else if (direct instanceof LivingEntity l && Combat.canHarm(player, l)) {
            d.schedule(1, () -> {
                hurt(player, null, l, 5);
                Combat.launch(player, l, away.scale(1.25).add(0, 0.45, 0));
                l.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 2), player);
            });
        }
        Net.fx(level, Fx.PARRY, from.add(away.scale(0.8)), away, 1, player);
        play(player, ModRegistry.S_PARRY.get(), 1.3f, 1);
        Net.voice(player, Voice.TAKE_THAT);
    }

    /** Ja-st kidding: the flash without the dash. Whoever braced for it is left off balance. */
    public static void feint(ServerPlayer player) {
        HeroData d = HeroData.get(player);
        if (!d.isActive(FloweryAbilities.MY_JARONA) || d.activeTicks >= FloweryAbilities.windup(d)) return;
        HeroServer.stopAbility(player, d, true);
        d.cooldown[0] = d.cooldownMax[0] = 8;
        d.energy = Math.min(d.hero().maxEnergy(), d.energy + FloweryAbilities.MY_JARONA.cost());
        Net.anim(player, "jarona_feint");
        Net.fx(player.level(), Fx.FEINT, player.position().add(0, 0.95, 0), player.getLookAngle(), 1, player);
        play(player, ModRegistry.S_FEINT.get(), 0.9f, 1);
        Net.voice(player, Voice.JUST_KIDDING);
        for (Mob m : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(8), m -> m.getTarget() == player && Combat.canHarm(player, m))) {
            m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 4), player);
            m.getNavigation().stop();
        }
    }

    // ------------------------------------------------------------------ honey kiss

    /** Never mends an enemy: anything hostile that can't be charmed is passed over. */
    private static boolean kissable(ServerPlayer by, Entity e) {
        if (!e.isAlive() || e.isSpectator()) return false;
        return !(e instanceof Mob m) || Allegiance.charmable(by, m) || Allegiance.owns(by, m) || !(m instanceof net.minecraft.world.entity.monster.Enemy) && m.getTarget() != by;
    }

    static void kiss(ServerPlayer player, HeroData d) {
        if (!player.isAlive()) return;
        ServerLevel level = player.level();
        LivingEntity to = level.getEntity(d.lockTarget) instanceof LivingEntity l && kissable(player, l) && l.distanceTo(player) < 16 ? l
                : Combat.ray(player, player.getEyePosition(), player.getLookAngle(), 14, 0.5, e -> e instanceof LivingEntity && kissable(player, e)) instanceof EntityHitResult h
                && h.getEntity() instanceof LivingEntity l ? l : player;
        boolean charm = to instanceof Mob m && Allegiance.charmable(player, m);
        if (charm) Allegiance.charm(player, (Mob) to, 20 * 12);
        else {
            to.heal(8 * power(d));
            to.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1), player);
        }
        Vec3 lips = player.getEyePosition().add(0, -0.15, 0);
        Net.fx(level, Fx.KISS, lips, to == player ? Vec3.ZERO : to.getBoundingBox().getCenter().subtract(lips), charm ? 1 : 0, player, to.getId());
        play(player, ModRegistry.S_KISS.get(), 1f, charm ? 0.9f : 1.1f);
    }

    // ------------------------------------------------------------------ omega

    static void transform(ServerPlayer player, HeroData d, int t) {
        int i = (t - 5) / 3;
        if (t >= 5 && (t - 5) % 3 == 0 && i < Friend.COUNT) {
            FriendEntity.gather(player, Friend.byId(i));
            play(player, ModRegistry.S_FRIEND.get(), 0.9f, (float) Math.pow(2, new int[]{0, 2, 4, 7, 9, 12}[i] / 12.0) * 0.9f);
        }
        if (t != FloweryAbilities.MERGE) return;
        d.petals = 0;
        d.friendNext = 0;
        d.omega = FloweryAbilities.OMEGA_TIME + FloweryAbilities.TRANSFORM - FloweryAbilities.MERGE;
        d.energy = d.hero().maxEnergy();
        d.dirty = true;
        player.heal(10);
        Net.fx(player.level(), Fx.OMEGA_BURST, player.position().add(0, 1, 0), new Vec3(0, 1, 0), 1, player);
        play(player, ModRegistry.S_OMEGA_BURST.get(), 3, 1);
        Net.voice(player, Voice.OMEGA_FLOWERY);
        Combat.shockwave(player, player.position(), 9, 8, 1.6);
    }

    static void prism(ServerPlayer player, HeroData d, int t) {
        int since = t - FloweryAbilities.PRISM_CHARGE;
        if (since == 0) {
            d.dashLeft = FloweryAbilities.PRISM_RUSH + 6;
            d.dashStruck.clear();
            Net.anim(player, "prism_dash");
            Net.fx(player.level(), Fx.PRISM_LAUNCH, player.position().add(0, 0.95, 0), player.getLookAngle(), 1, player);
            play(player, ModRegistry.S_PRISM_RUSH.get(), 3, 1);
        }
        boolean stopped = since > 7 && d.motion.length() < 0.5;
        if (!stopped && since < FloweryAbilities.PRISM_RUSH + 3) return;
        Vec3 at = player.position().add(0, 0.9, 0);
        d.omega = 0;
        d.dashLeft = 0;
        Net.fx(player.level(), Fx.PRISM_BLOW, at, new Vec3(0, 1, 0), 1, player);
        play(player, ModRegistry.S_PRISM_BLOW.get(), 4, 1);
        Combat.shockwave(player, at, 10, 26, 2.2);
        Destruction.sphere(player.level(), player, at.add(0, -0.6, 0), 3.6, 6, 0.15f);
        Net.anim(player, "prism_end");
        HeroServer.stopAbility(player, d, false);
    }

    private static void wane(ServerPlayer player, HeroData d) {
        d.dirty = true;
        Net.fx(player.level(), Fx.OMEGA_END, player.position().add(0, 0.95, 0), Vec3.ZERO, 1, player);
        play(player, ModRegistry.S_FEINT.get(), 1f, 0.7f);
    }
}

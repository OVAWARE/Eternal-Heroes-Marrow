package dev.ascendant.hero.jevil;

import dev.ascendant.core.*;
import dev.ascendant.entity.CarouselEntity;
import dev.ascendant.net.Net;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** What Jevil does between tricks, and what his spins do to people. */
public final class Jevil {
    /** Ticks nothing can touch him after he has gone somewhere else. */
    public static final int GONE = 7;
    public static final double HOP = 8;
    /** Ticks the eighth spin lasts. */
    public static final int BOON = 200;
    private static final int SOFT = 160;
    /** Everyone whose defence has gone, and the game time it comes back. */
    private static final Map<LivingEntity, Long> SOFTENED = new WeakHashMap<>();

    private Jevil() {}

    public static int suit(HeroData d) { return Math.max(0, d.element); }

    /** All of his damage comes through here, so that a good spin counts for every kind of it. */
    public static boolean hurt(ServerPlayer by, net.minecraft.world.entity.Entity direct, LivingEntity e, float damage) {
        e.setInvulnerableTime(0);
        HeroData d = HeroData.get(by);
        return e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(direct == null ? by : direct, by, Combat.CHAOS), AscendantConfig.damage(d.is(Heroes.JEVIL) && d.boon > 0 ? damage * 1.6f : damage));
    }

    /** What a hit is worth against somebody whose guard has been spun off. */
    public static float softness(LivingEntity e) {
        if (SOFTENED.isEmpty()) return 1;
        Long until = SOFTENED.get(e);
        if (until == null) return 1;
        if (e.level().getGameTime() <= until) return 1.4f;
        SOFTENED.remove(e);
        return 1;
    }

    public static void tick(ServerPlayer p, HeroData d) {
        if (d.boon > 0) d.boon--;
    }

    // ------------------------------------------------------------------ somewhere else

    /** Not there any more. Behind whoever is locked if there is anyone, otherwise the way he is looking. */
    public static void vanish(ServerPlayer p, HeroData d) {
        if (d.dodge != 0) return;
        ServerLevel level = p.level();
        Vec3 from = p.position();
        List<Vec3> spots = new ArrayList<>();
        if (level.getEntity(d.lockTarget) instanceof LivingEntity e && Combat.canHarm(p, e) && e.distanceTo(p) < 16) {
            Vec3 away = e.position().subtract(from).multiply(1, 0, 1).normalize();
            double gap = 1.5 + e.getBbWidth() * 0.5;
            for (float turn : new float[]{0, 0.9f, -0.9f}) spots.add(e.position().add(away.yRot(turn).scale(gap)));
        }
        Vec3 look = p.getLookAngle(), dir = d.flight.airborne() ? look : look.multiply(1, 0, 1).normalize();
        HitResult wall = Combat.clip(p, p.getEyePosition(), p.getEyePosition().add(dir.scale(HOP)));
        double far = Math.max(0, wall.getLocation().distanceTo(p.getEyePosition()) - (wall.getType() == HitResult.Type.MISS ? 0 : 0.6));
        for (double k = far; k > 1; k -= 1) spots.add(from.add(dir.scale(k)));
        for (Vec3 to : spots) for (double lift : new double[]{0, 0.6, 1.1}) {
            Vec3 at = to.add(0, lift, 0);
            if (!level.noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(at))) continue;
            d.dodge = GONE;
            Net.fx(level, Fx.JEVIL_POOF, from.add(0, 0.8, 0), at.subtract(from), 0, p);
            p.connection.teleport(new net.minecraft.world.entity.PositionMoveRotation(at, Vec3.ZERO, 0, 0), Set.of(Relative.X_ROT, Relative.Y_ROT));
            p.resetFallDistance();
            d.lastPos = null;
            Net.fx(level, Fx.JEVIL_POOF, at.add(0, 0.8, 0), at.subtract(from), 1, p);
            Net.anim(p, "jv_appear");
            level.playSound(null, p.blockPosition(), ModRegistry.S_JEVIL_VANISH.get(), p.getSoundSource(), 1, 0.92f + p.getRandom().nextFloat() * 0.16f);
            if (p.getRandom().nextInt(4) == 0) Net.voice(p, Voice.UEE_HEE);
            return;
        }
    }

    // ------------------------------------------------------------------ nine spins

    /** The next spin out of the bag. Every one of them comes up before any does twice. */
    static int next(ServerPlayer p, HeroData d) {
        if (d.spins.isEmpty()) {
            for (int i = 1; i <= 9; i++) d.spins.add(i);
            Collections.shuffle(d.spins, new java.util.Random(p.getRandom().nextLong()));
            // Not the same one twice running when the bag is filled again.
            if (d.spins.get(0) == d.lastSpin) d.spins.add(d.spins.remove(0));
        }
        return d.lastSpin = d.spins.remove(0);
    }

    static void spin(ServerPlayer p, HeroData d, int n) {
        ServerLevel level = p.level();
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(12, 6, 12), e -> Combat.canHarm(p, e));
        p.sendSystemMessage(Component.translatable("spin.ascendant." + n), true);
        Net.fx(level, Fx.SPIN, p.position(), new Vec3(0, 1, 0), 1, p, n);
        switch (n) {
            case 2 -> {
                // Everyone's, his own included.
                long until = level.getGameTime() + SOFT;
                SOFTENED.put(p, until);
                for (LivingEntity e : near) SOFTENED.put(e, until);
            }
            case 3 -> {
                for (int i = 0; i < 8; i++) d.schedule(1 + i * 3, () -> {
                    for (LivingEntity e : near) if (e.isAlive()) {
                        hurt(p, null, e, 2);
                        Net.fx(level, Fx.CARD_HIT, e.getBoundingBox().getCenter(), new Vec3(0, 1, 0), 0.8f, p, 4);
                    }
                });
            }
            case 4 -> {
                for (LivingEntity e : near) {
                    Allegiance.settle(e);
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 140, 1));
                }
                p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 140, 1));
            }
            case 5 -> CarouselEntity.bird(p);
            case 6 -> p.heal(8);
            case 7 -> jumble(p, near);
            case 8 -> d.boon = BOON;
            case 9 -> {
                p.setHealth(p.getMaxHealth());
                d.energy = d.hero().maxEnergy();
            }
            default -> {}
        }
    }

    /** Everybody's health goes in a hat, as a share of what they could have, and comes out in a different order. */
    private static void jumble(ServerPlayer p, List<LivingEntity> near) {
        List<LivingEntity> all = new ArrayList<>();
        // Too big to be part of the joke.
        for (LivingEntity e : near) if (e.getMaxHealth() <= 200) all.add(e);
        all.add(p);
        if (all.size() < 2) return;
        List<Float> shares = new ArrayList<>();
        for (LivingEntity e : all) shares.add(e.getHealth() / e.getMaxHealth());
        Collections.rotate(shares, 1 + p.getRandom().nextInt(all.size() - 1));
        for (int i = 0; i < all.size(); i++) {
            LivingEntity e = all.get(i);
            // It can go badly for him. It can't kill anyone.
            e.setHealth(Math.max(e == p ? e.getMaxHealth() * 0.25f : 1, shares.get(i) * e.getMaxHealth()));
        }
    }
}

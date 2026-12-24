package dev.ascendant.hero.weaver;

import dev.ascendant.core.AscendantConfig;
import dev.ascendant.core.Combat;
import dev.ascendant.core.FlightMode;
import dev.ascendant.core.Fx;
import dev.ascendant.core.HeroData;
import dev.ascendant.core.ModRegistry;
import dev.ascendant.core.Swing;
import dev.ascendant.entity.ThreadEntity;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What Weaver does without being asked: swings, feels things coming, and lands on people. */
public final class Weaver {
    /** Ticks between one shot sidestepped and the next. */
    private static final int REFLEX = 70;

    private Weaver() {}

    /** Called when the way he is moving changes. */
    public static void moved(ServerPlayer p, HeroData d, FlightMode old, FlightMode now) {
        if (old == FlightMode.SWING && d.line != null) {
            d.line.letGo();
            d.line = null;
        }
        if (now == FlightMode.SWING) {
            Vec3 to = Swing.find(p);
            if (to == null) return;
            d.line = ThreadEntity.line(p, to, (d.swings++ & 1) == 1, 400);
            Net.anim(p, d.line.kind() == ThreadEntity.LEFT ? "wv_line_left" : "wv_line");
            p.level().playSound(null, p.blockPosition(), ModRegistry.S_THREAD_SHOOT.get(), p.getSoundSource(), 0.8f, 0.95f + p.getRandom().nextFloat() * 0.15f);
        } else if (old == FlightMode.SWING && now == FlightMode.SOAR && d.motion.length() > 0.6) Net.anim(p, "wv_flip");
    }

    /** A shot that would have landed, if there had still been anybody there. */
    public static boolean sidesteps(ServerPlayer p, HeroData d, DamageSource source) {
        if (!(source.getDirectEntity() instanceof Projectile shot) || d.reflex > 0) return false;
        d.reflex = REFLEX;
        Net.anim(p, "wv_dodge");
        Vec3 from = shot.position().subtract(p.getEyePosition());
        Net.fx(p.level(), Fx.SENSE, p.getEyePosition(), from.normalize(), 1.6f, p);
        p.level().playSound(null, p.blockPosition(), ModRegistry.S_SENSE.get(), p.getSoundSource(), 0.8f, 1.1f);
        return true;
    }

    public static void tick(ServerPlayer p, HeroData d, Vec3 previous) {
        if (d.reflex > 0) d.reflex--;
        if (d.hurl > 0) hurl(p, d, previous);
        if (p.tickCount % 14 == 0) sense(p);
    }

    /** Threads run out in every direction, and he can feel who is standing on them. */
    private static void sense(ServerPlayer p) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        Mob worst = null;
        double most = 0;
        for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(22, 12, 22), m -> m.getTarget() == p && m.isAlive())) {
            Vec3 to = m.getBoundingBox().getCenter().subtract(eye);
            double behind = 1 - to.normalize().dot(look);
            // Only worth mentioning if he can't already see it.
            if (behind < 0.55) continue;
            double k = behind / (4 + to.length());
            if (k > most) {
                most = k;
                worst = m;
            }
        }
        if (worst == null) return;
        Vec3 to = worst.getBoundingBox().getCenter().subtract(eye);
        Net.fx(p.level(), Fx.SENSE, eye, to.normalize(), to.length() < 7 ? 1.2f : 0.7f, p);
        if (to.length() < 7 && p.tickCount % 28 == 0) p.level().playSound(null, p.blockPosition(), ModRegistry.S_SENSE.get(), p.getSoundSource(), 0.35f, 1);
    }

    /** Loosed from the loom: everything along the way finds out about it. */
    private static void hurl(ServerPlayer p, HeroData d, Vec3 previous) {
        d.hurl--;
        double speed = d.motion.length();
        AABB swept = p.getBoundingBox().expandTowards(previous.subtract(p.position())).inflate(1.0);
        Vec3 dir = speed < 0.05 ? p.getLookAngle() : d.motion.normalize();
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, swept, e -> Combat.canHarm(p, e))) {
            if (!d.hurlHit.add(e.getId())) continue;
            e.setInvulnerableTime(0);
            e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(p, Combat.THREAD), AscendantConfig.damage(10 + 14 * d.hurlPower));
            Combat.launch(p, e, dir.scale(1.3 + d.hurlPower).add(0, 0.38, 0));
            Net.fx(p.level(), Fx.THREAD_KICK, e.getBoundingBox().getCenter(), dir, 1.4f, p);
            p.level().playSound(null, e.blockPosition(), ModRegistry.S_PUNCH_HEAVY.get(), p.getSoundSource(), 1.3f, 1);
        }
        boolean stopped = d.hurlPower > 0.6f && d.hurl < 22 && (p.onGround() || p.horizontalCollision || speed < 0.25);
        if (!stopped) return;
        d.hurl = 0;
        Net.fx(p.level(), Fx.HERO_LANDING, p.position(), new Vec3(0, 1, 0), 0.8f, p);
        p.level().playSound(null, p.blockPosition(), ModRegistry.S_LANDING.get(), p.getSoundSource(), 1.2f, 1.1f);
        Combat.shockwave(p, p.position(), 4.5, 8, 0.8);
    }
}

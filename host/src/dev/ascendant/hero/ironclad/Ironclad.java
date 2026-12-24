package dev.ascendant.hero.ironclad;

import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** What the suit does whichever weapon is out. */
public final class Ironclad {
    /** The most a raised shield can hand back. */
    public static final float STORE = 30;

    private Ironclad() {}

    static void sound(ServerPlayer p, SoundEvent s, float volume, float pitch) {
        p.level().playSound(null, p.blockPosition(), s, p.getSoundSource(), volume, pitch);
    }

    public static boolean hurt(ServerPlayer by, Entity direct, LivingEntity e, float damage) {
        e.setInvulnerableTime(0);
        return e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(direct == null ? by : direct, by, Combat.REPULSE), AscendantConfig.damage(damage));
    }

    /** One of the two palms: 0 right, 1 left. */
    public static Vec3 palm(ServerPlayer p, int hand) {
        Vec3 look = p.getLookAngle(), side = Vec3.directionFromRotation(0, p.getYRot() + 90);
        return p.getEyePosition().add(look.scale(0.7)).add(side.scale(hand == 0 ? 0.42 : -0.42)).add(0, -0.34, 0);
    }

    /** Whether the raised shield is in the way of this. It keeps what it stops. */
    public static boolean blocks(ServerPlayer p, HeroData d, DamageSource s, float amount) {
        if (!d.isActive(IroncladAbilities.AEGIS)) return false;
        Vec3 from = s.getSourcePosition();
        if (from == null) return false;
        Vec3 to = from.subtract(p.getEyePosition()).normalize();
        if (to.dot(p.getLookAngle()) < 0.1) return false;
        d.stored = Math.min(STORE, d.stored + amount);
        d.energy = Math.max(0, d.energy - amount * 0.6f);
        ServerLevel level = p.level();
        Net.fx(level, Fx.AEGIS_HIT, p.getEyePosition().add(to.scale(1.1)), to, 0.6f + Math.min(1, amount / 12), p);
        level.playSound(null, p.blockPosition(), ModRegistry.S_AEGIS_HIT.get(), p.getSoundSource(), 0.9f, 0.9f + p.getRandom().nextFloat() * 0.2f);
        if (s.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile shot) shot.discard();
        return true;
    }
}

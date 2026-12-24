package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.meridian.Meridian;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A sundial the size of a street with Midnight standing in the middle of it. Its shadow goes round once, and takes everybody it passes over. */
public final class LastHourEntity extends Domain {
    public static final float RADIUS = 28;
    public static final int OPEN_TICKS = 72, LIFE = 200, CLOSE_TICKS = 18;

    public LastHourEntity(EntityType<?> type, Level level) { super(type, level); }

    public static void open(ServerPlayer p) {
        LastHourEntity b = new LastHourEntity(ModRegistry.LAST_HOUR.get(), p.level());
        b.setOwner(p);
        b.setPos(ShadeEntity.floor(p, p.position(), 0.5, 24));
        b.setYRot(p.getYRot());
        p.level().addFreshEntity(b);
    }

    @Override public float size() { return RADIUS; }
    @Override public int openTicks() { return OPEN_TICKS; }
    @Override public int life() { return LIFE; }
    @Override public int closeTicks() { return CLOSE_TICKS; }

    /** The dial is there almost at once; it is the hand that takes its time. */
    @Override
    public float radius(float partial) {
        float k = Math.clamp(open(partial) * 7, 0, 1), close = 1 - close(partial);
        return RADIUS * k * k * (3 - 2 * k) * close * close * (3 - 2 * close);
    }

    /** How much of the way round the hand has been, 0..1. It hesitates on every hour. */
    public float swept(float partial) {
        float h = Math.clamp((open(partial) - 0.12f) / 0.88f, 0, 1) * 12, f = h - Mth.floor(h);
        return Math.min(1, (Mth.floor(h) + f * f * (3 - 2 * f)) / 12);
    }

    /** Where it started from, as an angle from x towards z. */
    public float noon() { return (getYRot() + 90) * Mth.DEG_TO_RAD; }

    /** Whether the hand has been over a spot yet. */
    public boolean passed(Vec3 at) {
        double a = Mth.atan2(at.z - getZ(), at.x - getX()) - noon();
        return (a / Mth.TWO_PI % 1 + 1) % 1 <= swept(0);
    }

    @Override
    protected void govern(ServerLevel level, ServerPlayer owner) {
        int left = LIFE - CLOSE_TICKS - tickCount;
        if (left <= 12) return;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius(0)), e -> Combat.canHarm(owner, e) && !ImprintEntity.holds(e) && contains(e.position(), 0) && passed(e.position()))) {
            if ((tickCount + e.getId()) % 3 == 0 && e.getInvulnerableTime() <= 10) Meridian.burn(owner, e, position(), left + 40);
        }
    }

    @Override
    protected void closing(ServerLevel level) {
        if (owner() != null) ImprintEntity.release(owner());
        Net.fx(level, Fx.LAST_HOUR_END, position(), new Vec3(0, 1, 0), 1, this);
        level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_LAST_HOUR_END.get(), getSoundSource(), 4, 1);
    }
}

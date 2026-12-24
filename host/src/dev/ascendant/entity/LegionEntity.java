package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.ironclad.Ironclad;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/** Eight empty suits. They come down, take a place round somebody, shoot, and then all look at the same spot. */
public class LegionEntity extends PowerEntity {
    public static final int SUITS = 8, ARRIVE = 26, GATHER = 130, BEAMS = 150, BLOW = 182, LIFE = 214;
    /** Ticks between one suit's shots. */
    public static final int EVERY = 16;
    private static final double REACH = 18;

    public LegionEntity(EntityType<?> type, Level level) { super(type, level); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {}

    public static void call(ServerPlayer by, Vec3 floor) {
        LegionEntity l = new LegionEntity(ModRegistry.LEGION.get(), by.level());
        l.setOwner(by);
        l.setPos(floor);
        l.setYRot(by.getYRot());
        by.level().addFreshEntity(l);
    }

    /** Where one of them is, from the middle of it all. The same sum on both sides, so nothing has to be sent. */
    public static Vec3 seat(int i, float t) {
        double a = i * Math.PI * 2 / SUITS + t * 0.016, high = i % 2 == 0 ? 4.2 : 7.6;
        float in = ease(Math.clamp((t - i * 1.5f) / (ARRIVE - 10), 0, 1)), up = ease(Math.clamp((t - GATHER) / (BEAMS - GATHER), 0, 1)), out = Math.clamp((t - BLOW - 6 - i) / 20f, 0, 1);
        double r = Mth.lerp(up, 10.5 + 1.2 * Math.sin(t * 0.05 + i * 2.3), 9), y = Mth.lerp(up, high + 0.5 * Math.sin(t * 0.09 + i * 1.7), 8.5);
        Vec3 at = new Vec3(Math.cos(a) * r, y, Math.sin(a) * r);
        // Out of the sky from every side, and back up into it.
        Vec3 far = new Vec3(Math.cos(a) * 34, 46 + 5 * (i % 3), Math.sin(a) * 34);
        return at.lerp(far, 1 - in).add(new Vec3(Math.cos(a) * 26, 60, Math.sin(a) * 26).scale(out * out));
    }

    private static float ease(float k) { return 1 - (1 - k) * (1 - k) * (1 - k); }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || tickCount > LIFE) {
            discard();
            return;
        }
        ServerPlayer by = owner();
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(REACH), e -> Combat.canHarm(by, e));
        // It drifts after whoever is left, so that running isn't quite enough.
        if (tickCount < GATHER && !near.isEmpty()) {
            LivingEntity e = near.stream().min(Comparator.comparingDouble(o -> o.distanceToSqr(this))).get();
            Vec3 to = e.position().subtract(position());
            double d = to.horizontalDistance();
            if (d > 1) setPos(position().add(to.multiply(1, 0.25, 1).normalize().scale(Math.min(0.16, d * 0.05))));
        }
        if (tickCount >= ARRIVE && tickCount < GATHER) {
            for (int i = 0; i < SUITS; i++) {
                if ((tickCount - ARRIVE + i * 2) % EVERY != 0) continue;
                Vec3 from = position().add(seat(i, tickCount)).add(0, 1.2, 0);
                LivingEntity e = near.isEmpty() ? null : near.get(random.nextInt(near.size()));
                Vec3 to = e != null ? e.getBoundingBox().getCenter().add(e.getDeltaMovement().multiply(3, 0, 3)) : position().add(random.nextGaussian() * 3, 0, random.nextGaussian() * 3);
                IronShot.bolt(by, from, to.subtract(from).normalize().scale(2.2), 4);
                level.playSound(null, from.x, from.y, from.z, ModRegistry.S_REPULSOR.get(), getSoundSource(), 0.7f, 0.85f + random.nextFloat() * 0.2f);
            }
        }
        if (tickCount == GATHER + 6) level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_UNIBEAM_START.get(), getSoundSource(), 3, 0.7f);
        if (tickCount >= BEAMS && tickCount < BLOW) {
            for (LivingEntity e : near) {
                Vec3 to = position().subtract(e.position());
                double d = to.horizontalDistance();
                if (d > 9) continue;
                if (d > 1) Combat.shove(e, to.multiply(1, 0, 1).normalize().scale(0.18));
                if (tickCount % 4 == 0 && d < 3.2) Ironclad.hurt(by, this, e, 3);
            }
        }
        if (tickCount == BLOW) {
            for (LivingEntity e : near) {
                Vec3 out = e.position().subtract(position());
                double d = out.length();
                if (d > 11) continue;
                if (Ironclad.hurt(by, this, e, (float) (40 * (1 - d / 16)))) Combat.launch(by, e, out.normalize().scale(1.3).add(0, 0.8, 0));
            }
            Destruction.sphere(level, by, position(), 5, 6, 0.02f);
            Net.fx(level, Fx.LEGION_BLOW, position(), new Vec3(0, 1, 0), 1, this);
            level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_LEGION_BLOW.get(), getSoundSource(), 5, 1);
        }
    }
}

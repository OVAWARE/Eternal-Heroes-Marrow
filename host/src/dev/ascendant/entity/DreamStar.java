package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.frisk.Frisk;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Somebody's wish, on its way down. */
public class DreamStar extends PowerEntity {
    public static final int FALL = 13;
    private static final double RADIUS = 2.3;
    private static final EntityDataAccessor<Integer> HUE = SynchedEntityData.defineId(DreamStar.class, EntityDataSerializers.INT);

    public DreamStar(EntityType<?> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(HUE, 0); }

    public int hue() { return entityData.get(HUE); }

    public static void fall(ServerPlayer by, Vec3 onto, int hue) {
        DreamStar s = new DreamStar(ModRegistry.DREAM_STAR.get(), by.level());
        s.setOwner(by);
        s.entityData.set(HUE, hue);
        // Always out of the same corner of the sky.
        Vec3 way = new Vec3(0.55, -1.25, 0.25);
        s.setPos(onto.subtract(way.scale(FALL)));
        s.setDeltaMovement(way);
        by.level().addFreshEntity(s);
    }

    @Override
    public void tick() {
        super.tick();
        setPos(position().add(getDeltaMovement()));
        if (!(level() instanceof ServerLevel level) || tickCount < FALL) return;
        if (!ownerGone()) {
            Net.fx(level, Fx.DREAM_HIT, position(), new Vec3(0, 1, 0), 1, owner(), hue());
            level.playSound(null, blockPosition(), ModRegistry.S_DREAM_HIT.get(), getSoundSource(), 0.7f, 0.9f + random.nextFloat() * 0.35f);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS), e -> Combat.canHarm(owner(), e) && !Allegiance.friendly(owner(), e))) {
                if (Frisk.hurt(owner(), this, e, 6)) Combat.shove(e, e.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.25).add(0, 0.2, 0));
            }
        }
        discard();
    }
}

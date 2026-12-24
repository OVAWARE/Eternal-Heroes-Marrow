package dev.ascendant.entity;

import dev.ascendant.core.Allegiance;
import dev.ascendant.core.Combat;
import dev.ascendant.core.ModRegistry;
import dev.ascendant.hero.frisk.FriskAbilities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Dinner, in the air. Whoever it is for catches it; anywhere else it lands and waits. */
public class TreatEntity extends PowerEntity {
    private static final EntityDataAccessor<Integer> ITEM = SynchedEntityData.defineId(TreatEntity.class, EntityDataSerializers.INT);
    private static final int LASTS = 400;
    private LivingEntity to;

    public TreatEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(ITEM, 0); }

    public int item() { return entityData.get(ITEM); }

    public static void toss(ServerPlayer by, int item) {
        TreatEntity t = new TreatEntity(ModRegistry.TREAT.get(), by.level());
        t.setOwner(by);
        t.entityData.set(ITEM, item);
        t.setPos(by.getEyePosition().add(by.getLookAngle().scale(0.6)).add(0, -0.2, 0));
        HitResult hit = Combat.ray(by, by.getEyePosition(), by.getLookAngle(), 28, 1.0, e -> e instanceof LivingEntity l && l.isAlive() && Allegiance.friendly(by, l));
        if (hit instanceof EntityHitResult h) t.to = (LivingEntity) h.getEntity();
        t.setDeltaMovement(by.getLookAngle().scale(0.95).add(0, 0.14, 0));
        by.level().addFreshEntity(t);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        if (owner() == null || tickCount > LASTS) {
            discard();
            return;
        }
        if (!onGround()) {
            Vec3 v = getDeltaMovement();
            if (to != null && to.isAlive() && to.level() == level()) v = to.getBoundingBox().getCenter().subtract(position()).normalize().scale(1.0);
            else v = v.scale(0.98).add(0, -0.05, 0);
            Vec3 next = position().add(v);
            HitResult wall = Combat.clip(this, position(), next);
            if (to == null && wall.getType() != HitResult.Type.MISS) {
                next = wall.getLocation().add(0, 0.12, 0);
                boolean floor = v.y < 0 && Combat.clip(this, next, next.add(0, -0.4, 0)).getType() != HitResult.Type.MISS;
                v = floor ? Vec3.ZERO : new Vec3(-v.x * 0.2, v.y, -v.z * 0.2);
                setOnGround(floor);
            }
            setPos(next);
            setDeltaMovement(v);
        }
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.5), e -> e.isAlive() && !e.isSpectator())) {
            // They have to mean to pick it up again.
            if (e == owner() && tickCount < 20 || !Allegiance.friendly(owner(), e) && e != owner()) continue;
            FriskAbilities.feed(e, item());
            discard();
            return;
        }
    }
}

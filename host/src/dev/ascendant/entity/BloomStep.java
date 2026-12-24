package dev.ascendant.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** A flower that opens underfoot and holds for a few seconds, solid enough for anyone to stand on. */
public class BloomStep extends PowerEntity {
    public static final float WIDTH = 1.9f, HEIGHT = 0.2f;
    public static final int SOLID = 60, LIFE = 70;
    private static final EntityDataAccessor<Integer> RUNNER = SynchedEntityData.defineId(BloomStep.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(BloomStep.class, EntityDataSerializers.INT);

    public BloomStep(EntityType<?> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(RUNNER, -1);
        b.define(LOOK, 0);
    }

    /** @param hue 0 golden, otherwise one of the friends' colours + 1 */
    public void open(int runner, int hue, int seed) {
        entityData.set(RUNNER, runner);
        entityData.set(LOOK, hue | (seed & 1023) << 3);
    }

    public int runner() { return entityData.get(RUNNER); }
    public int hue() { return entityData.get(LOOK) & 7; }
    public int seed() { return entityData.get(LOOK) >> 3; }

    @Override public boolean canBeCollidedWith(net.minecraft.world.entity.Entity other) { return tickCount < SOLID && !isRemoved(); }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount >= LIFE) discard();
    }

    /** Whether something is standing on one, so servers don't mistake them for a cheater. */
    public static boolean under(Entity e) {
        return !e.level().getEntitiesOfClass(BloomStep.class, e.getBoundingBox().inflate(0.6, 0.6, 0.6)).isEmpty();
    }
}

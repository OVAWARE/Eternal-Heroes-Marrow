package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.caldera.Caldera;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** The floor cracks, glows, and then isn't there any more. */
public class GeyserEntity extends PowerEntity {
    public static final int WARN = 18, SPOUT = 16;
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(GeyserEntity.class, EntityDataSerializers.FLOAT);
    private final Set<Integer> struck = new HashSet<>();
    private float damage;

    public GeyserEntity(EntityType<?> type, Level level) { super(type, level); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(SIZE, 1.6f); }
    /** Radius in blocks. */
    public float size() { return entityData.get(SIZE); }

    public static void open(ServerPlayer by, Vec3 floor, float size, float damage) {
        GeyserEntity g = new GeyserEntity(ModRegistry.GEYSER.get(), by.level());
        g.setOwner(by);
        g.entityData.set(SIZE, size);
        g.damage = damage;
        g.setPos(floor);
        by.level().addFreshEntity(g);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || tickCount > WARN + SPOUT) {
            discard();
            return;
        }
        if (tickCount == WARN) level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_GEYSER.get(), getSoundSource(), 0.9f + size() * 0.25f, size() > 4 ? 0.65f : 0.9f + random.nextFloat() * 0.25f);
        if (tickCount < WARN || tickCount > WARN + 9) return;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(size() + 1, 0, size() + 1).expandTowards(0, 4 + size() * 2.5, 0), e -> Combat.canHarm(owner(), e))) {
            Vec3 out = e.position().subtract(position()).multiply(1, 0, 1);
            if (out.length() > size() + e.getBbWidth() * 0.5 || !struck.add(e.getId())) continue;
            if (Caldera.hurt(owner(), this, e, damage, 100)) Combat.launch(owner(), e, out.normalize().scale(0.2).add(0, 0.8 + size() * 0.08, 0));
        }
    }
}

package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.caldera.Caldera;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Coffin of the Iron Mountain: the inside of a volcano, and it isn't asleep. */
public class MountainEntity extends Domain {
    public static final float RADIUS = 26;
    public static final int OPEN_TICKS = 22, LIFE = 300, CLOSE_TICKS = 26, FINALE = 206;
    private static final int LAST = 30;

    public MountainEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override public float size() { return RADIUS; }
    @Override public int openTicks() { return OPEN_TICKS; }
    @Override public int life() { return LIFE; }
    @Override public int closeTicks() { return CLOSE_TICKS; }

    private Vec3 floor(Vec3 at) { return ShadeEntity.floor(this, new Vec3(at.x, Math.max(at.y, getY()) + 0.2, at.z), 1.5, 14); }

    @Override
    protected void govern(ServerLevel level, ServerPlayer owner) {
        if (tickCount < OPEN_TICKS) return;
        List<LivingEntity> caught = level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS), e -> Combat.canHarm(owner, e) && contains(e.position(), 0));
        // Nobody who isn't him can so much as breathe in here.
        if (tickCount % 16 == 0) for (LivingEntity e : caught) Caldera.hurt(owner, this, e, 1.5f, 60);
        if (tickCount < FINALE) {
            if (tickCount % 9 == 0) {
                Vec3 at = caught.isEmpty() || random.nextInt(4) == 0 ? position().add(new Vec3(5 + random.nextDouble() * 17, 0, 0).yRot(random.nextFloat() * 6.28f)) : lead(caught.get(random.nextInt(caught.size())));
                GeyserEntity.open(owner, floor(at), 1.5f + random.nextFloat() * 0.8f, 8);
            }
            return;
        }
        int t = tickCount - FINALE;
        // Ring by ring, from the walls in, and then the middle.
        for (int ring = 0; ring < 2; ring++) {
            if (t != ring * 8) continue;
            int n = 8 - ring * 2;
            double r = 14 - ring * 5;
            for (int i = 0; i < n; i++) GeyserEntity.open(owner, floor(position().add(new Vec3(r, 0, 0).yRot((float) (i * Math.PI * 2 / n + ring * 0.3)))), 2.4f, 10);
        }
        if (t == LAST - GeyserEntity.WARN + 6) GeyserEntity.open(owner, floor(position()), 7.5f, 30);
        if (t == LAST) for (LivingEntity e : caught) Combat.launch(owner, e, position().subtract(e.position()).multiply(0.10, 0, 0.10).add(0, 0.25, 0));
        if (t == LAST + 40) collapse();
    }

    private Vec3 lead(LivingEntity e) { return e.position().add(e.getDeltaMovement().multiply(1, 0, 1).scale(GeyserEntity.WARN * 0.6)); }

    @Override
    protected void closing(ServerLevel level) {
        Net.fx(level, Fx.MOUNTAIN_END, position(), new Vec3(0, 1, 0), 1, this);
        level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_MOUNTAIN_END.get(), getSoundSource(), 3, 1);
    }
}

package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** The World Revolving: the floor goes round, and everybody on it does too. */
public class RevolvingEntity extends Domain {
    public static final float RADIUS = 26;
    public static final int OPEN_TICKS = 20, LIFE = 300, CLOSE_TICKS = 24, FINALE = 200;
    /** Turn of the floor in radians a tick, shared with the shader. */
    public static final double TURN = 0.022;
    /** Ticks into the finale at which the last one is let go. */
    private static final int LAST = 34;

    public RevolvingEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override public float size() { return RADIUS; }
    @Override public int openTicks() { return OPEN_TICKS; }
    @Override public int life() { return LIFE; }
    @Override public int closeTicks() { return CLOSE_TICKS; }

    private Vec3 floor(Vec3 at) { return ShadeEntity.floor(this, new Vec3(at.x, Math.max(at.y, getY()) + 0.2, at.z), 1.5, 14); }

    @Override
    protected void govern(ServerLevel level, ServerPlayer owner) {
        if (tickCount < OPEN_TICKS) return;
        List<LivingEntity> caught = level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS), e -> Combat.canHarm(owner, e) && contains(e.position(), 0));
        for (LivingEntity e : caught) {
            Vec3 out = e.position().subtract(position()).multiply(1, 0, 1);
            double r = out.length();
            if (r < 1.2 || !e.onGround() && e.getDeltaMovement().y > 0.2) continue;
            // Round with the floor, and a little further in each time.
            Vec3 way = new Vec3(-out.z, 0, out.x).scale(TURN).add(out.scale(r > 9 ? -0.09 / r : 0));
            if (!(e instanceof Player)) e.move(MoverType.SELF, way);
            else if (tickCount % 2 == 0) {
                e.setDeltaMovement(e.getDeltaMovement().add(way.scale(0.45)));
                e.syncVelocity = true;
            }
        }
        if (tickCount < FINALE) {
            if (tickCount % 10 == 0) {
                Vec3 at = caught.isEmpty() || random.nextInt(4) == 0 ? position().add(new Vec3(4 + random.nextDouble() * 14, 0, 0).yRot(random.nextFloat() * 6.28f)) : ahead(caught.get(random.nextInt(caught.size())));
                ScytheEntity.drop(owner, floor(at), 3, 8);
            }
            if (tickCount % 36 == 18 && !caught.isEmpty()) {
                LivingEntity e = caught.get(random.nextInt(caught.size()));
                SuitShot.gather(owner, e.getBoundingBox().getCenter(), e, 10, 2);
                level.playSound(null, e.blockPosition(), ModRegistry.S_SUIT_FIRE.get(), getSoundSource(), 1f, 0.8f);
            }
            return;
        }
        int t = tickCount - FINALE;
        if (t == 0) Net.voice(owner, Voice.FINAL_CHAOS);
        Vec3 heart = position();
        if (t >= 6 && t < 30 && t % 3 == 0) {
            int i = (t - 6) / 3;
            ScytheEntity.drop(owner, floor(heart.add(new Vec3(8.5, 0, 0).yRot((float) (i * Math.PI / 4)))), 3.4f, 9);
        }
        if (t == LAST) ScytheEntity.drop(owner, floor(heart), 9.5f, 34);
        if (t == LAST - 8) for (LivingEntity e : caught) Combat.launch(owner, e, heart.subtract(e.position()).multiply(0.13, 0, 0.13).add(0, 0.3, 0));
        if (t == LAST + ScytheEntity.DROP + 22) collapse();
    }

    /** Where the floor will have taken them by the time it comes down. */
    private Vec3 ahead(LivingEntity e) {
        return position().add(e.position().subtract(position()).yRot((float) (-TURN * ScytheEntity.DROP)));
    }

    @Override
    protected void closing(ServerLevel level) {
        Net.fx(level, Fx.WORLD_END, position(), new Vec3(0, 1, 0), 1, this);
        level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_REVOLVE_END.get(), getSoundSource(), 3, 1);
    }
}

package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** The last corridor: gold light, a long way to the door, and somebody standing in it. The lights go out between one thing and the next. */
public class JudgementEntity extends Domain {
    public static final float RADIUS = 24;
    /** How high the ceiling is for anybody falling up. */
    public static final double CEILING = 11;
    public static final int OPEN_TICKS = 20, CLOSE_TICKS = 24, LIFE = 320;
    /** Ticks each blackout lasts, and when they start. The shader reads these as well. */
    public static final int DARK = 8;
    public static final int[] BLACKOUTS = {84, 172};
    private static final int FLOOR = 24, CIRCLE = 44, TOSS = 94, TOSSES = 5, EVERY = 15, SPIRAL = 182, SPIRAL_END = 236, LAST = 242, LAST_FIRE = 26;

    public JudgementEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override public float size() { return RADIUS; }
    @Override public int openTicks() { return OPEN_TICKS; }
    @Override public int life() { return LIFE; }
    @Override public int closeTicks() { return CLOSE_TICKS; }

    /** 1 while the lights are out. */
    public static float dark(float t) {
        for (int b : BLACKOUTS) if (t >= b && t < b + DARK) return 1;
        return 0;
    }

    private Vec3 floor(Vec3 at) { return ShadeEntity.floor(this, new Vec3(at.x, Math.max(at.y, getY()) + 0.2, at.z), 1.5, 14); }

    @Override
    protected void govern(ServerLevel level, ServerPlayer owner) {
        int t = tickCount;
        List<LivingEntity> caught = level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS), e -> Combat.canHarm(owner, e) && contains(e.position(), 0));
        for (int b : BLACKOUTS) if (t == b || t == b + DARK) level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_HALL_DARK.get(), getSoundSource(), 2.5f, t == b ? 0.8f : 1.1f);
        if (t < FLOOR) return;
        // Everything is aimed at somebody, or at the middle of the room if they have all gone.
        LivingEntity one = caught.isEmpty() ? null : caught.get((t / 40) % caught.size());
        Vec3 there = floor(one != null ? one.position() : position());

        if (t == FLOOR) for (LivingEntity e : caught) SoulEntity.slam(owner, e, new Vec3(0, -1, 0), this);
        if (t == FLOOR + 6) {
            int n = 0;
            for (LivingEntity e : caught) if (n++ < 6) BoneEntity.grid(owner, floor(e.position()), 2, 5, 2.2f);
            level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_BONE_RISE.get(), getSoundSource(), 2, 0.9f);
        }
        if (t == CIRCLE) for (int i = 0; i < 10; i++) {
            Vec3 out = new Vec3(9, 0, 0).yRot((float) (-Math.PI * 2 * i / 10));
            BlasterEntity.place(owner, there.add(out).add(0, 1.9, 0), there.add(0, 0.9, 0), 1.1f, 12 + i * 2, 9, 1.1f);
        }

        // Every wall in turn, then the ceiling, then the floor.
        if (t >= TOSS && t < TOSS + TOSSES * EVERY && (t - TOSS) % EVERY == 0) {
            int i = (t - TOSS) / EVERY;
            Vec3 f = Vec3.directionFromRotation(0, getYRot()), way = switch (i) { case 0 -> new Vec3(-f.z, 0, f.x); case 1 -> new Vec3(f.z, 0, -f.x); case 2 -> new Vec3(0, 1, 0); case 3 -> f; default -> new Vec3(0, -1, 0); };
            for (LivingEntity e : caught) SoulEntity.slam(owner, e, way, this);
            Net.anim(owner, i == 0 ? "sa_fling" : i == 1 ? "sa_fling_l" : i == 2 ? "sa_fling_up" : i == 3 ? "sa_flick" : "sa_fling_down");
        }

        if (t >= SPIRAL && t < SPIRAL_END && t % 2 == 0) {
            int i = (t - SPIRAL) / 2;
            double a = i * 0.46;
            Vec3 out = new Vec3(Math.cos(a) * 8.5, 2.1, Math.sin(a) * 8.5);
            BlasterEntity.place(owner, there.add(out), there.add(0, 0.8, 0), 1, 9, 6, 1);
        }

        if (t == LAST) {
            Net.voice(owner, Voice.THAT_ALL);
            for (LivingEntity e : caught) SoulEntity.slam(owner, e, new Vec3(0, -1, 0), this);
            for (int i = 0; i < 4; i++) {
                Vec3 out = new Vec3(11, 0, 0).yRot((float) (Math.PI / 4 + Math.PI / 2 * i));
                BlasterEntity.place(owner, there.add(out).add(0, 5, 0), there.add(0, 0.4, 0), 3, LAST_FIRE, 20, 1.4f);
            }
            level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_BLASTER_CALL.get(), getSoundSource(), 3, 0.55f);
        }
        if (t == LAST + LAST_FIRE + 26) collapse();
    }

    @Override
    protected void closing(ServerLevel level) {
        Net.fx(level, Fx.HALL_END, position(), new Vec3(0, 1, 0), 1, this);
        level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_HALL_END.get(), getSoundSource(), 3, 1);
    }
}

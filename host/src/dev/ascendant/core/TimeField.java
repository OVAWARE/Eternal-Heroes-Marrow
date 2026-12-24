package dev.ascendant.core;

import dev.ascendant.entity.PowerEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Slowed time. Everything caught in a field runs on its own clock: its ticks are spread out over several of the world's,
 * and the renderer asks {@link #partial} how far between two of them it is, so slow motion stays perfectly smooth.
 * Server and client each keep their own copy; both work it out from the same rules.
 */
public final class TimeField {
    /** @param slow 0 normal .. 1 as slow as running gets; @param stop nothing inside moves at all */
    private record Field(Level level, Vec3 at, float slow, double radius, boolean stop, long until) {}

    private static final class Clock {
        /** How far into its current tick the entity is, and how much further each world tick takes it. */
        float at, rate = 1;
        boolean waiting;
        /** Where its last real tick started from. The world overwrites these every tick, due or not. */
        double x, y, z;
        float yaw, pitch;

        void keep(Entity e) {
            x = e.xOld; y = e.yOld; z = e.zOld;
            yaw = e.yRotO; pitch = e.xRotO;
        }

        void restore(Entity e) {
            e.xo = e.xOld = x;
            e.yo = e.yOld = y;
            e.zo = e.zOld = z;
            e.yRotO = yaw;
            e.xRotO = pitch;
            e.tickCount--;
        }
    }

    private static final class Side {
        final Map<Integer, Field> fields = new HashMap<>();
        final Map<Entity, Clock> clocks = new WeakHashMap<>();
    }

    private static final Side SERVER = new Side(), CLIENT = new Side();
    /** What is left of an entity's speed at the heart of a full-strength field. */
    private static final float SLOWEST = 0.07f;

    private TimeField() {}

    private static Side side(Level level) { return level.isClientSide() ? CLIENT : SERVER; }

    /** Call every tick while wanted; a field nobody renews is gone within a few ticks. */
    public static void project(Entity owner, float slow, double radius, boolean stop) {
        Side s = side(owner.level());
        if (slow <= 0.01f && !stop) s.fields.remove(owner.getId());
        else s.fields.put(owner.getId(), new Field(owner.level(), owner.position().add(0, 1, 0), slow, radius, stop, owner.level().getGameTime() + 4));
    }

    public static void end(Entity owner) { side(owner.level()).fields.remove(owner.getId()); }

    public static void clearClient() {
        CLIENT.fields.clear();
        CLIENT.clocks.clear();
    }

    /** People keep their own time, and so do powers and whoever is being carried. */
    private static boolean immune(Entity e) {
        return e instanceof Player || e instanceof PowerEntity || Grab.pinned(e) || !e.getPassengers().isEmpty() && e.hasPassenger(p -> p instanceof Player);
    }

    private static float rate(Side s, Entity e) {
        if (s.fields.isEmpty() || immune(e)) return 1;
        float rate = 1;
        long now = e.level().getGameTime();
        for (Field f : s.fields.values()) {
            if (f.level != e.level() || f.until < now) continue;
            double d = e.position().distanceTo(f.at);
            if (d > f.radius) continue;
            float k = (float) Math.clamp((f.radius - d) / (f.radius * 0.4), 0, 1);
            float r = f.stop ? 0 : 1 - f.slow * k * (1 - SLOWEST);
            if (!f.stop && e.typeHolder().is(dev.ascendant.Ascendant.BOSSES)) r = Math.max(r, 0.5f);
            rate = Math.min(rate, r);
        }
        return rate;
    }

    /** Advances an entity's clock by one world tick. @return true if it isn't due a tick of its own yet */
    public static boolean waits(Entity e) {
        Side s = side(e.level());
        Clock c = s.clocks.get(e);
        if (c == null && s.fields.isEmpty()) return false;
        float want = rate(s, e);
        if (c == null) {
            if (want >= 1) return false;
            s.clocks.put(e, c = new Clock());
        }
        c.at += c.rate;
        c.waiting = c.at < 0.999f;
        if (c.waiting) c.restore(e);
        else {
            c.keep(e);
            c.at = 0;
            if (want >= 1) {
                s.clocks.remove(e);
                return false;
            }
        }
        // Whole steps to the next tick, so motion on screen never has to jump to catch up.
        float left = 1 - c.at;
        c.rate = want <= 0.001f ? 0 : left / Mth.ceil(left / want - 0.02f);
        return c.waiting;
    }

    /** Whether this entity sat out the current world tick. */
    public static boolean waiting(Entity e) {
        Clock c = side(e.level()).clocks.get(e);
        return c != null && c.waiting;
    }

    public static boolean stopped(Entity e) { return rate(side(e.level()), e) <= 0.001f; }

    /** The partial tick to draw an entity at. */
    public static float partial(Entity e, float partial) {
        if (CLIENT.clocks.isEmpty()) return partial;
        Clock c = CLIENT.clocks.get(e);
        return c == null ? partial : Math.min(1, c.at + c.rate * partial);
    }

    /** 0..1: how slow the world looks (and sounds) from here. */
    public static float strengthAt(Level level, Vec3 at) {
        float k = 0;
        for (Field f : side(level).fields.values()) {
            if (f.level != level || f.until < level.getGameTime()) continue;
            double d = at.distanceTo(f.at);
            if (d < f.radius) k = Math.max(k, (f.stop ? 1 : f.slow) * (float) Math.clamp((f.radius - d) / (f.radius * 0.4), 0, 1));
        }
        return k;
    }
}

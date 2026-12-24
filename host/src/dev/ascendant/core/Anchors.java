package dev.ascendant.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Finds real blocks for Weaver's threads to stick to. Nothing he makes hangs from thin air. */
public final class Anchors {
    public static CompoundTag decode(String data) {
        try { return net.minecraft.nbt.TagParser.parseCompoundFully(data); }
        catch (com.mojang.brigadier.exceptions.CommandSyntaxException ex) { return new CompoundTag(); }
    }
    /** Synced positions are kept as whole sixteenths of a block. */
    private static final double GRID = 16;

    private Anchors() {}

    /** The first block along a direction, or null if there isn't one within reach. */
    public static Vec3 block(Entity viewer, Vec3 from, Vec3 dir, double reach) {
        BlockHitResult hit = Combat.clip(viewer, from, from.add(dir.normalize().scale(reach)));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : null;
    }

    /** The first of several directions, in order of preference, with a block at the end of it. */
    public static Vec3 first(Entity viewer, Vec3 from, double reach, Vec3... dirs) {
        for (Vec3 d : dirs) {
            Vec3 at = block(viewer, from, d, reach);
            if (at != null) return at;
        }
        return null;
    }

    /** Two points to stretch a loom between: walls or trees either side of the way ahead, or pegs in the ground. */
    public static Vec3 [] loom(Entity p) {
        Vec3 from = p.position().add(0, 1.4, 0);
        Vec3[] out = new Vec3[2];
        for (int s = 0; s < 2; s++) {
            Vec3[] dirs = new Vec3[14];
            int n = 0;
            for (int pitch : new int[]{-14, -34, 4}) for (int turn : new int[]{42, 62, 28}) dirs[n++] = Vec3.directionFromRotation(pitch, p.getYRot() + (s == 0 ? -turn : turn));
            for (int pitch : new int[]{16, 28, 45, 65, 85}) dirs[n++] = Vec3.directionFromRotation(pitch, p.getYRot() + (s == 0 ? -44 : 44));
            out[s] = first(p, from, 13, dirs);
            if (out[s] == null) return null;
        }
        return out;
    }

    /** Guy lines for a net: outward to a wall if there is one, or down to the ground in front and behind, like a tent. */
    public static Vec3[] net(Entity viewer, Vec3 mid, Vec3 normal, double radius, int lines) {
        Vec3 up = new Vec3(0, 1, 0), x = Math.abs(normal.y) > 0.95 ? new Vec3(1, 0, 0) : normal.cross(up).normalize(), y = x.cross(normal).normalize();
        Vec3[] found = new Vec3[lines];
        for (int i = 0; i < lines; i++) {
            double a = i * Math.PI * 2 / lines + 0.39;
            Vec3 out = x.scale(Math.cos(a)).add(y.scale(Math.sin(a))), hem = mid.add(out.scale(radius)), lean = normal.scale(i % 2 == 0 ? 0.9 : -0.9);
            // The hem itself may already be inside a wall.
            Vec3 at = block(viewer, mid, out, radius);
            found[i] = at != null ? at : first(viewer, hem, 13, out, out.add(0, -0.5, 0), out.add(lean).add(0, -1.1, 0), lean.add(0, -1.5, 0), new Vec3(0, -1, 0));
        }
        return found;
    }

    /** Where each corner of a web in the air is tied down. Roofs, walls and trees first, then the ground. */
    public static Vec3[] web(Entity viewer, Vec3 mid, Vec3[] corners) {
        Vec3[] found = new Vec3[corners.length];
        for (int i = 0; i < corners.length; i++) {
            Vec3 c = corners[i], flat = new Vec3(c.x, 0, c.z).normalize(), at = block(viewer, mid, c, c.length());
            found[i] = at != null ? at : first(viewer, mid.add(c), 26, flat.add(0, 0.7, 0), flat, flat.add(0, -0.45, 0), flat.add(0, -0.9, 0), flat.add(0, -1.8, 0), new Vec3(0, -1, 0));
        }
        return found;
    }

    public static int count(Vec3[] found) {
        int n = 0;
        for (Vec3 v : found) if (v != null) n++;
        return n;
    }

    // ------------------------------------------------------------------ syncing

    public static CompoundTag write(CompoundTag tag, Vec3 origin, Vec3[] found) {
        int[] v = new int[found.length * 3];
        for (int i = 0; i < found.length; i++) {
            Vec3 d = found[i] == null ? null : found[i].subtract(origin);
            v[i * 3] = d == null ? Integer.MIN_VALUE : (int) Math.round(d.x * GRID);
            v[i * 3 + 1] = d == null ? 0 : (int) Math.round(d.y * GRID);
            v[i * 3 + 2] = d == null ? 0 : (int) Math.round(d.z * GRID);
        }
        tag.putIntArray("a", v);
        return tag;
    }

    /** @return the anchor relative to the origin it was written with, or null if that line found nothing */
    public static Vec3 read(CompoundTag tag, int i) {
        int[] v = tag.getIntArray("a").orElseGet(() -> new int[0]);
        return i * 3 + 2 >= v.length || v[i * 3] == Integer.MIN_VALUE ? null : new Vec3(v[i * 3] / GRID, v[i * 3 + 1] / GRID, v[i * 3 + 2] / GRID);
    }
}

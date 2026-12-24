package dev.ascendant.client;

import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Target lock. The camera follows the target, but the mouse always wins: small movements look around it and a firm
 * flick jumps to the next one over.
 */
public final class LockOn {
    private static LivingEntity target;
    private static int since, hidden;
    private static float flick;
    private static float lastYaw;
    private static long lastFrame;
    private static int switchLock;
    private static final Matrix4f VIEW_PROJ = new Matrix4f();
    private static Vec3 cam = Vec3.ZERO;

    private LockOn() {}

    public static LivingEntity target() { return target; }
    /** Ticks since this target was acquired. */
    public static float age(float partial) { return since + partial; }

    public static void toggle(LocalPlayer p) {
        if (target != null) set(p, null);
        else set(p, find(p, p.getLookAngle(), 0.72, null, range(p)));
    }

    public static void clear() { target = null; }

    private static double range(LocalPlayer p) {
        Hero h = HeroData.get(p).hero();
        return h == null ? 0 : h.lock().range();
    }

    private static void set(LocalPlayer p, LivingEntity next) {
        if (next == target) return;
        target = next;
        since = hidden = 0;
        flick = 0;
        switchLock = 7;
        lastYaw = p.getYRot();
        Net.send(5, next == null ? -1 : next.getId(), 0);
        if (next != null) p.playSound(ModRegistry.S_UI.get(), 0.5f, 1.5f);
    }

    public static boolean valid(LocalPlayer p, LivingEntity e) {
        return e.isAlive() && !e.isRemoved() && !(e instanceof ArmorStand) && Combat.canHarm(p, e) && e.getId() != ClientHero.of(p).held;
    }

    /** Best target around {@code dir}, by angle first and distance second. */
    static LivingEntity find(LocalPlayer p, Vec3 dir, double cone, LivingEntity except, double range) {
        Vec3 eye = p.getEyePosition();
        boolean through = HeroData.get(p).hero() != null && HeroData.get(p).hero().lock().seesThrough();
        LivingEntity best = null;
        double top = -1;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range), e -> e != p && e != except && valid(p, e))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double d = to.length(), dot = to.scale(1 / Math.max(0.01, d)).dot(dir);
            if (d > range || dot < cone) continue;
            double score = dot * 1.6 - d / range * 0.55 + (e instanceof net.minecraft.world.entity.monster.Enemy ? 0.12 : 0);
            if (score > top && (through || sees(p, e))) {
                top = score;
                best = e;
            }
        }
        return best;
    }

    private static boolean sees(LocalPlayer p, LivingEntity e) {
        Vec3 eye = p.getEyePosition();
        return Combat.clip(p, eye, e.getBoundingBox().getCenter()).getType() == HitResult.Type.MISS
                || Combat.clip(p, eye, e.getEyePosition()).getType() == HitResult.Type.MISS;
    }

    public static void tick(LocalPlayer p) {
        if (switchLock > 0) switchLock--;
        flick *= 0.72f;
        if (target == null) return;
        since++;
        Hero hero = HeroData.get(p).hero();
        if (hero == null || !p.isAlive() || p.isSpectator()) {
            set(p, null);
            return;
        }
        if (!valid(p, target)) {
            // Roll on to whoever is next in a brawl; otherwise let go.
            boolean grabbed = target.getId() == ClientHero.of(p).held;
            set(p, grabbed ? null : find(p, p.getLookAngle(), -0.25, target, 18));
            return;
        }
        if (target.distanceTo(p) > hero.lock().range() * 1.25) {
            set(p, null);
            return;
        }
        hidden = hero.lock().seesThrough() || sees(p, target) ? 0 : hidden + 1;
        if (hidden > 50) set(p, null);
        else if (switchLock == 0 && Math.abs(flick) > 24) {
            LivingEntity next = beside(p, Math.signum(flick));
            if (next != null) set(p, next);
            flick = 0;
        }
    }

    /** Nearest target on one side of the current one. */
    private static LivingEntity beside(LocalPlayer p, float side) {
        Vec3 eye = p.getEyePosition();
        float now = yawTo(eye, target.getBoundingBox().getCenter());
        LivingEntity best = null;
        float least = 80;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range(p)), e -> e != p && e != target && valid(p, e))) {
            float d = Mth.wrapDegrees(yawTo(eye, e.getBoundingBox().getCenter()) - now) * side;
            float cost = d + (float) Math.abs(e.distanceTo(p) - target.distanceTo(p)) * 0.8f;
            if (d > 1 && d < 80 && cost < least && (HeroData.get(p).hero().lock().seesThrough() || sees(p, e))) {
                least = cost;
                best = e;
            }
        }
        return best;
    }

    private static float yawTo(Vec3 from, Vec3 to) { return (float) (Mth.atan2(to.z - from.z, to.x - from.x) * Mth.RAD_TO_DEG) - 90; }

    /** Runs once per rendered frame, after the mouse has moved the player. */
    public static void frame(float partial) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastFrame) / 1.0e9f);
        lastFrame = now;
        if (p == null || target == null || mc.isPaused() || mc.gui.screen() != null || HeroFlight.rooted) {
            if (p != null) lastYaw = p.getYRot();
            return;
        }
        flick += Mth.wrapDegrees(p.getYRot() - lastYaw);
        Vec3 eye = p.getEyePosition(partial);
        Vec3 at = target.getPosition(partial).add(0, target.getBbHeight() * 0.62, 0);
        Vec3 d = at.subtract(eye);
        if (d.lengthSqr() > 0.5) {
            float yaw = Mth.wrapDegrees(yawTo(eye, at) - p.getYRot());
            float pitch = (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG) - p.getXRot();
            // Close in, the angle changes violently: follow more loosely so the view never whips.
            float rate = (float) Math.clamp(d.length() / 4, 0.45, 1) * (since < 6 ? 9 : 13);
            // Straight overhead or underfoot, yaw is meaningless.
            float steep = (float) Math.clamp(d.horizontalDistance() / 1.5, 0, 1);
            float k = 1 - (float) Math.exp(-dt * rate);
            turn(p, yaw * k * steep, pitch * k);
        }
        lastYaw = p.getYRot();
    }

    private static void turn(LocalPlayer p, float yaw, float pitch) {
        p.setYRot(p.getYRot() + yaw);
        p.yRotO += yaw;
        float x = Math.clamp(p.getXRot() + pitch, -90, 90);
        p.xRotO += x - p.getXRot();
        p.setXRot(x);
    }

}

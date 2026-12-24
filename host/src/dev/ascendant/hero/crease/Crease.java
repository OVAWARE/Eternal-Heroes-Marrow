package dev.ascendant.hero.crease;

import dev.ascendant.core.*;
import dev.ascendant.entity.*;
import dev.ascendant.hero.flowery.Flowery;
import dev.ascendant.net.Net;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** What he does with the distance between things. */
public final class Crease {
    public static final double GATE_RANGE = 48, FOLD_RANGE = 40, FOLD_LEAST = 9, TESS_RANGE = 26, LOOP_RANGE = 26, POCKET_RANGE = 9;
    /** Half the width of the strip that goes into a fold. */
    public static final double FOLD_WIDE = 5.5;
    public static final int POCKET_MAX = 4, POCKET_TICKS = 400;

    private Crease() {}

    public static boolean hurt(ServerPlayer by, Entity direct, LivingEntity e, float damage) {
        e.setInvulnerableTime(0);
        return e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(direct == null ? by : direct, by, Combat.CREASED), AscendantConfig.damage(damage));
    }

    /** Puts anybody anywhere without turning their head. */
    public static void put(Entity e, Vec3 to, Vec3 going) {
        if (e instanceof ServerPlayer p) {
            p.connection.teleport(new net.minecraft.world.entity.PositionMoveRotation(to, Vec3.ZERO, 0, 0), Set.of(Relative.X_ROT, Relative.Y_ROT));
            HeroData.get(p).lastPos = null;
        } else e.snapTo(to.x, to.y, to.z, e.getYRot(), e.getXRot());
        e.resetFallDistance();
        if (going == null) return;
        e.setDeltaMovement(going);
        e.needsSync = true;
        e.syncVelocity = true;
    }

    // ------------------------------------------------------------------ aiming; the client asks as well, to show it

    /** Where the far end of a wormhole would be: its middle, a little off the ground and clear of the walls. */
    public static Vec3 mouth(Player p, double range) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        var hit = Combat.clip(p, eye, eye.add(look.scale(range)));
        Vec3 at = hit.getLocation();
        if (hit.getType() != HitResult.Type.MISS) at = at.add(Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i()).scale(GateEntity.RADIUS + 1.0));
        return lift(p, at);
    }

    private static Vec3 lift(Player p, Vec3 at) {
        var down = Combat.clip(p, at.add(0, 0.2, 0), at.add(0, -GateEntity.RADIUS - 0.1, 0));
        if (down.getType() != HitResult.Type.MISS) at = down.getLocation().add(0, GateEntity.RADIUS + 0.1, 0);
        return at;
    }

    /** And the near one, at arm's length. */
    public static Vec3 near(Player p) {
        Vec3 flat = p.getLookAngle().multiply(1, 0, 1), eye = p.getEyePosition();
        flat = flat.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, p.getYRot()) : flat.normalize();
        var hit = Combat.clip(p, eye, eye.add(flat.scale(2.9)));
        return lift(p, hit.getType() == HitResult.Type.MISS ? hit.getLocation().add(0, -0.3, 0) : hit.getLocation().subtract(flat.scale(1.2)));
    }

    /** Where a fold would put him down. */
    public static Vec3 landing(Player p) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), flat = look.multiply(1, 0, 1);
        flat = flat.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, p.getYRot()) : flat.normalize();
        var hit = Combat.clip(p, eye, eye.add(look.scale(FOLD_RANGE)));
        // At the foot of a wall, not on top of it.
        double back = hit.getType() == HitResult.Type.MISS || hit.getDirection().getAxis().isVertical() ? 0 : 0.9;
        double far = Math.clamp(hit.getLocation().subtract(eye).multiply(1, 0, 1).length() - back, FOLD_LEAST, FOLD_RANGE);
        Vec3 best = null;
        // If there is no standing there, then a little nearer.
        for (double d = far; d >= 4 && best == null; d -= 1) {
            Vec3 over = p.position().add(flat.scale(d));
            for (double up : new double[]{0.6, 3, 7, 14}) {
                var floor = Combat.clip(p, over.add(0, up, 0), over.add(0, -20, 0));
                if (floor.getType() == HitResult.Type.MISS || floor.isInside()) continue;
                Vec3 at = floor.getLocation();
                if (p.level().noCollision(p, p.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(at.add(0, 0.02, 0)))) {
                    best = at;
                    break;
                }
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ doing

    static void gate(ServerPlayer p) {
        Vec3 near = near(p), far = mouth(p, GATE_RANGE);
        if (near.distanceTo(far) < 4.5) {
            p.sendSystemMessage(Component.translatable("message.ascendant.too_close"), true);
            return;
        }
        GateEntity.open(p, near, far);
        Flowery.play(p, ModRegistry.S_SHORTCUT_OPEN.get(), 1.4f, 1);
        p.level().playSound(null, far.x, far.y, far.z, ModRegistry.S_SHORTCUT_OPEN.get(), p.getSoundSource(), 1.4f, 1.1f);
    }

    static void fold(ServerPlayer p, HeroData d) {
        Vec3 to = landing(p);
        if (to == null) {
            p.sendSystemMessage(Component.translatable("message.ascendant.nowhere"), true);
            return;
        }
        FoldEntity.open(p, to);
        Flowery.play(p, ModRegistry.S_FOLD_UP.get(), 2, 1);
    }

    static void tesseract(ServerPlayer p, HeroData d) {
        LivingEntity e = Flowery.target(p, d, TESS_RANGE);
        Vec3 at = e != null ? e.position().add(0, Math.max(2.2, e.getBbHeight() * 0.7), 0) : Combat.clip(p, p.getEyePosition(), p.getEyePosition().add(p.getLookAngle().scale(18))).getLocation().subtract(p.getLookAngle()).add(0, 2.0, 0);
        TesseractEntity.open(p, at);
        p.level().playSound(null, at.x, at.y, at.z, ModRegistry.S_TESS_CHARGE.get(), p.getSoundSource(), 2.4f, 1);
    }

    static void loop(ServerPlayer p, HeroData d) {
        if (!p.isAlive()) return;
        LivingEntity e = Flowery.target(p, d, LOOP_RANGE);
        if (e == null || LoopEntity.holds(e) || PocketEntity.holds(e) || ImprintEntity.holds(e) || Grab.isHeld(e) || e.getBbWidth() > 3.2) {
            p.sendSystemMessage(Component.translatable("message.ascendant.nobody"), true);
            return;
        }
        LoopEntity.open(p, e);
        p.level().playSound(null, e.getX(), e.getY(), e.getZ(), ModRegistry.S_LOOP_OPEN.get(), p.getSoundSource(), 1.6f, 1);
    }

    private static boolean folds(ServerPlayer p, LivingEntity e) {
        return !(e instanceof Player) && Combat.canHarm(p, e) && e.getMaxHealth() < 150 && e.getBbWidth() < 2.6 && !e.isPassenger() && !e.isVehicle()
                && !LoopEntity.holds(e) && !PocketEntity.holds(e) && !ImprintEntity.holds(e) && !Grab.isHeld(e);
    }

    static void pack(ServerPlayer p, HeroData d) {
        if (!p.isAlive() || d.omega > 0) return;
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        List<LivingEntity> in = p.level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, eye).inflate(POCKET_RANGE), e -> {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            return folds(p, e) && to.length() < POCKET_RANGE && (to.length() < 2 || to.normalize().dot(look) > 0.55) && p.hasLineOfSight(e);
        }).stream().sorted(Comparator.comparingDouble(e -> e.distanceToSqr(p))).limit(POCKET_MAX).toList();
        if (in.isEmpty()) {
            p.sendSystemMessage(Component.translatable("message.ascendant.nobody"), true);
            return;
        }
        for (LivingEntity e : in) Net.fx(p.level(), Fx.POCKETED, e.getBoundingBox().getCenter(), eye.subtract(e.position()), e.getBbHeight(), p);
        PocketEntity.open(p, in);
        d.omega = in.size();
        d.dirty = true;
        Flowery.play(p, ModRegistry.S_POCKET_IN.get(), 1.2f, 1);
    }

    static void squeeze(ServerPlayer p) {
        PocketEntity k = PocketEntity.of(p);
        if (k == null || !k.squeeze()) return;
        Net.anim(p, "cr_squeeze");
        Flowery.play(p, ModRegistry.S_POCKET_SQUEEZE.get(), 1, 0.95f + p.getRandom().nextFloat() * 0.1f);
    }

    static void unpack(ServerPlayer p) {
        PocketEntity k = PocketEntity.of(p);
        if (k == null) return;
        Net.anim(p, "cr_throw");
        p.level().playSound(null, p.blockPosition(), ModRegistry.S_WHOOSH.get(), p.getSoundSource(), 1, 1.2f);
        k.send(p.getEyePosition().add(p.getLookAngle().scale(0.6)), p.getLookAngle().scale(1.7));
        long wait = 90;
        HeroData d = HeroData.get(p);
        int slot = d.hero().slotOf(CreaseAbilities.POCKET);
        if (!p.isCreative() && !AscendantConfig.FREE_CASTING.get()) d.cooldown[slot] = d.cooldownMax[slot] = (int) Math.max(d.cooldown[slot], wait);
    }

    static void tick(ServerPlayer p, HeroData d) {
        PocketEntity k = PocketEntity.of(p);
        int n = k == null ? 0 : k.count();
        if (n != d.omega) {
            d.omega = n;
            d.dirty = true;
        }
    }

    /** Everything of his goes back to being the shape it was. */
    static void letGo(ServerPlayer p) {
        GateEntity g = GateEntity.of(p);
        if (g != null) g.shut();
        LoopEntity l = LoopEntity.of(p);
        if (l != null) l.shut();
        PocketEntity k = PocketEntity.of(p);
        if (k != null) k.unfold(p.position().add(0, 0.2, 0), Vec3.ZERO);
        HeroData.get(p).omega = 0;
    }

    /** Whether somebody is somewhere with no say in what happens to them. */
    public static boolean holds(Entity e) { return LoopEntity.holds(e) || PocketEntity.holds(e); }
}

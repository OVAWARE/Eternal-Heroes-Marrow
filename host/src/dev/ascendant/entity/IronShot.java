package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.ironclad.Ironclad;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What leaves the suit: a bolt out of a palm, both palms at once, or something with a motor of its own. */
public class IronShot extends PowerEntity {
    public static final int BOLT = 0, BLAST = 1, MISSILE = 2;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(IronShot.class, EntityDataSerializers.INT);

    private LivingEntity target;
    private float damage;

    public IronShot(EntityType<?> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(KIND, 0); }
    public int kind() { return entityData.get(KIND); }

    private static void fire(ServerPlayer by, int kind, Vec3 from, Vec3 v, LivingEntity at, float damage) {
        IronShot s = new IronShot(ModRegistry.IRON_SHOT.get(), by.level());
        s.setOwner(by);
        s.entityData.set(KIND, kind);
        s.damage = damage;
        s.target = at;
        s.setPos(from);
        s.setDeltaMovement(v);
        by.level().addFreshEntity(s);
    }

    public static void bolt(ServerPlayer by, Vec3 from, Vec3 v, float damage) { fire(by, BOLT, from, v, null, damage); }
    public static void blast(ServerPlayer by, Vec3 from, Vec3 v, float damage) { fire(by, BLAST, from, v, null, damage); }
    public static void missile(ServerPlayer by, Vec3 from, Vec3 v, LivingEntity at, float damage) { fire(by, MISSILE, from, v, at, damage); }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || tickCount > (kind() == MISSILE ? 70 : 26)) {
            if (!ownerGone() && kind() == MISSILE) burst(level, position(), new Vec3(0, 1, 0), null);
            discard();
            return;
        }
        Vec3 v = getDeltaMovement();
        if (kind() == MISSILE) {
            // Up and out on the last of the kick, and then the motor.
            if (tickCount < 6) v = v.scale(0.86);
            else {
                Vec3 to = target != null && target.isAlive() ? target.getBoundingBox().getCenter().subtract(position()).normalize() : owner().getLookAngle();
                double weave = 0.16 * Math.sin(tickCount * 0.7 + getId() * 1.9);
                Vec3 side = to.cross(new Vec3(0, 1, 0));
                double speed = Math.min(1.5, 0.35 + (tickCount - 6) * 0.11), turn = Math.min(0.55, 0.14 + (tickCount - 6) * 0.03);
                v = v.normalize().scale(1 - turn).add(to.scale(turn)).add(side.scale(weave * (1 - turn))).normalize().scale(speed);
            }
            setDeltaMovement(v);
        }
        Vec3 from = position();
        HitResult hit = Combat.ray(this, from, v.normalize(), v.length(), kind() == BLAST ? 0.7 : 0.25, e -> e instanceof LivingEntity && Combat.canHarm(owner(), e));
        if (hit.getType() == HitResult.Type.MISS) {
            setPos(from.add(v));
            return;
        }
        LivingEntity struck = hit instanceof net.minecraft.world.phys.EntityHitResult h && h.getEntity() instanceof LivingEntity e ? e : null;
        burst(level, hit.getLocation(), v.normalize(), struck);
        discard();
    }

    private void burst(ServerLevel level, Vec3 at, Vec3 dir, LivingEntity struck) {
        ServerPlayer by = owner();
        if (kind() == BOLT) {
            if (struck != null && Ironclad.hurt(by, this, struck, damage)) Combat.shove(struck, dir.scale(0.22).add(0, 0.05, 0));
        } else {
            double r = kind() == BLAST ? 3.4 : 2.4;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(r), e -> Combat.canHarm(by, e))) {
                float k = e == struck ? 1 : 0.6f;
                if (!Ironclad.hurt(by, this, e, damage * k)) continue;
                if (kind() == BLAST) Combat.launch(by, e, dir.scale(1.3 * k).add(0, 0.35, 0));
                else Combat.shove(e, e.position().subtract(at).normalize().scale(0.2).add(0, 0.16, 0));
            }
            if (struck == null) Destruction.sphere(level, by, at.add(dir.scale(0.3)), kind() == BLAST ? 1.9 : 1.2, 4, 0.03f);
            level.playSound(null, at.x, at.y, at.z, ModRegistry.S_MISSILE_BURST.get(), getSoundSource(), kind() == BLAST ? 1.2f : 0.8f, kind() == BLAST ? 0.8f : 0.95f + random.nextFloat() * 0.2f);
        }
        Net.fx(level, Fx.IRON_HIT, at, dir, 1, by, kind());
    }
}

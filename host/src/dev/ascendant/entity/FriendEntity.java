package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.flowery.Flowery;
import dev.ascendant.hero.flowery.FloweryAbilities;
import dev.ascendant.hero.flowery.Friend;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** One of the six, here to do their thing and go. Client effects and poses read the same timings. */
public class FriendEntity extends PowerEntity {
    /** Tick each friend starts their attack, and how long they stay. */
    public static final int ORANGE_GO = 11, FIRE_FROM = 9, FIRE_TO = 40, KNIVES_GO = 17;
    public static final int KNIVES = 14;
    public static final double KNIFE_SPEED = 1.25, WORDS_RADIUS = 3.7;
    private static final int[] LIFE = {34, 48, 96, 46, 44, 42};

    private static final EntityDataAccessor<Integer> WHO = SynchedEntityData.defineId(FriendEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CASTER = SynchedEntityData.defineId(FriendEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GATHER = SynchedEntityData.defineId(FriendEntity.class, EntityDataSerializers.BOOLEAN);
    /** Knives that have already landed, by bit. */
    private static final EntityDataAccessor<Integer> SPENT = SynchedEntityData.defineId(FriendEntity.class, EntityDataSerializers.INT);

    private LivingEntity target;
    private Vec3 seat = Vec3.ZERO, going = Vec3.ZERO;
    private Vec3 spot = Vec3.ZERO;
    private boolean struck;

    public FriendEntity(EntityType<?> type, Level level) {
        super(type, level);

    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(WHO, 0);
        b.define(CASTER, -1);
        b.define(GATHER, false);
        b.define(SPENT, 0);
    }

    public Friend friend() { return Friend.byId(entityData.get(WHO)); }
    public int caster() { return entityData.get(CASTER); }
    public boolean gathering() { return entityData.get(GATHER); }
    public boolean spent(int knife) { return (entityData.get(SPENT) >> knife & 1) != 0; }
    public int lifespan() { return LIFE[friend().ordinal()]; }

    /** @param seat place in the line-up when all six come at once, or -1 */
    public static void call(ServerPlayer by, HeroData d, Friend who, int seat, boolean omega) {
        FriendEntity e = new FriendEntity(ModRegistry.FRIEND.get(), by.level());
        e.setOwner(by);
        e.entityData.set(WHO, who.ordinal());
        e.entityData.set(CASTER, by.getId());
        e.target = Flowery.target(by, d, 28);
        // Right, up, forward from the hero's eyes. The line-up fans out behind them.
        e.seat = seat < 0 ? new Vec3(who.ordinal() % 2 == 0 ? 1.35 : -1.35, 0.15, 0.5) : new Vec3(Mth.cos((seat + 0.5f) / 6 * Mth.PI) * 2.7, 0.2 + Mth.sin((seat + 0.5f) / 6 * Mth.PI) * 1.5, 0.1);
        e.setYRot(by.getYRot());
        e.setXRot(by.getXRot());
        e.setPos(e.seatPos(by));
        e.spot = e.target != null ? e.target.position() : Combat.ray(by, by.getEyePosition(), by.getLookAngle(), 11, 0.2, x -> false).getLocation();
        by.level().addFreshEntity(e);
        Net.fx(by.level(), Fx.FRIEND_POP, e.position().add(0, 0.4, 0), by.getLookAngle(), 1, by, who.ordinal());
    }

    /** Joins the circle closing in on Flowery. */
    public static void gather(ServerPlayer by, Friend who) {
        FriendEntity e = new FriendEntity(ModRegistry.FRIEND.get(), by.level());
        e.setOwner(by);
        e.entityData.set(WHO, who.ordinal());
        e.entityData.set(CASTER, by.getId());
        e.entityData.set(GATHER, true);
        e.setPos(orbit(by.position(), who, HeroData.get(by).activeTicks));
        by.level().addFreshEntity(e);
        Net.fx(by.level(), Fx.FRIEND_POP, e.position().add(0, 0.4, 0), new Vec3(0, 1, 0), 1, by, who.ordinal());
    }

    /** Place in the closing circle, {@code t} ticks into the transformation. */
    public static Vec3 orbit(Vec3 feet, Friend who, double t) {
        double k = Math.clamp(t / FloweryAbilities.MERGE, 0, 1), in = Math.clamp((t - 26) / (FloweryAbilities.MERGE - 26.0), 0, 1);
        double a = who.ordinal() * Math.PI / 3 + 9.5 * k * k, r = 2.5 * (1 - in * in);
        return feet.add(Math.cos(a) * r, 0.55 + 0.5 * k + Math.sin(t * 0.2 + who.ordinal()) * 0.12 * (1 - in), Math.sin(a) * r);
    }

    private Vec3 seatPos(ServerPlayer p) {
        Vec3 look = Vec3.directionFromRotation(p.getXRot() * 0.4f, p.getYRot()), right = new Vec3(-Mth.cos(p.getYRot() * Mth.DEG_TO_RAD), 0, -Mth.sin(p.getYRot() * Mth.DEG_TO_RAD));
        return p.getEyePosition().add(right.scale(seat.x)).add(0, seat.y - 0.55, 0).add(look.scale(seat.z));
    }

    /** Where a knife is {@code t} ticks into the friend's life, given the wall's frame. */
    public Vec3 knife(int i, double t, Vec3 at) {
        Vec3 dir = Vec3.directionFromRotation(getXRot(), getYRot()), right = new Vec3(-Mth.cos(getYRot() * Mth.DEG_TO_RAD), 0, -Mth.sin(getYRot() * Mth.DEG_TO_RAD)), up = right.cross(dir);
        int row = i / 7, col = i % 7;
        double fan = Math.clamp((t - 3 - Math.abs(col - 3)) / 5, 0, 1), go = Math.max(0, t - KNIVES_GO - (col * 5 % 7) * 0.6);
        fan = fan * (2 - fan);
        return at.add(right.scale((col - 3 + row * 0.5 - 0.25) * 0.62 * fan)).add(up.scale((row - 0.5) * 0.85 * fan + 0.55)).add(dir.scale(1.2 - 0.35 * Math.sin(Math.clamp((t - KNIVES_GO + 5) / 5, 0, 1) * Math.PI) + go * KNIFE_SPEED));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone()) {
            discard();
            return;
        }
        ServerPlayer p = owner();
        HeroData d = HeroData.get(p);
        int t = tickCount;
        if (gathering()) {
            if (d.act != FloweryAbilities.ACT_TRANSFORM || d.activeTicks >= FloweryAbilities.MERGE) {
                discard();
                return;
            }
            setPos(orbit(p.position(), friend(), d.activeTicks + 1));
            Vec3 in = p.position().subtract(position());
            setYRot((float) (Mth.atan2(in.z, in.x) * Mth.RAD_TO_DEG) - 90);
            return;
        }
        if (t >= lifespan()) {
            discard();
            return;
        }
        Vec3 aim = target != null && target.isAlive() ? target.getBoundingBox().getCenter().subtract(position().add(0, 0.5, 0)).normalize() : p.getLookAngle();
        boolean fixed = friend() == Friend.AQUA && t >= 3 || friend() == Friend.ORANGE && t >= ORANGE_GO;
        if (!fixed) {
            setYRot((float) (Mth.atan2(aim.z, aim.x) * Mth.RAD_TO_DEG) - 90);
            setXRot((float) -(Mth.atan2(aim.y, aim.horizontalDistance()) * Mth.RAD_TO_DEG));
            if (friend() != Friend.SETH) setPos(position().lerp(seatPos(p), 0.45));
        }
        switch (friend()) {
            case ORANGE -> orange(level, p, t, aim);
            case GREEN -> {
                if (t >= FIRE_FROM && t < FIRE_TO && t % 3 == 0) fire(level, p, aim);
                if (t == FIRE_FROM) sound(level, ModRegistry.S_FIRE.get(), 1.2f, 1);
            }
            case SETH -> words(level, p, t);
            case AQUA -> knives(level, p, t);
            case BLUE -> {
                if (t >= 8 && t <= 28 && t % 4 == 0) {
                    Vec3 side = aim.cross(new Vec3(0, 1, 0)).normalize().scale((t / 4 % 2 == 0 ? 1 : -1) * 0.28);
                    PetalShot.fire(p, PetalShot.FLOWER, position().add(0, 0.6, 0).add(aim.scale(0.5)), aim.scale(0.7).add(side).add(0, 0.30, 0), target);
                    sound(level, ModRegistry.S_BLOOM.get(), 0.9f, 0.9f + t * 0.02f);
                }
            }
            case YELLOW -> {
                if (t == 9 || t == 16 || t == 23) {
                    PetalShot.fire(p, PetalShot.SHOT, position().add(0, 0.55, 0).add(aim.scale(0.6)), aim.scale(1.7), target);
                    sound(level, ModRegistry.S_SHOT.get(), 1f, 1 + (t - 9) * 0.015f);
                    Net.fx(level, Fx.SHOT_HIT, position().add(0, 0.55, 0).add(aim.scale(0.8)), aim, 0.5f, p, Friend.YELLOW.ordinal());
                }
            }
        }
    }

    private void sound(ServerLevel level, net.minecraft.sounds.SoundEvent s, float volume, float pitch) {
        level.playSound(null, getX(), getY(), getZ(), s, net.minecraft.sounds.SoundSource.PLAYERS, volume, pitch);
    }

    private void orange(ServerLevel level, ServerPlayer p, int t, Vec3 aim) {
        if (t < ORANGE_GO) return;
        if (t == ORANGE_GO) {
            going = aim;
            sound(level, ModRegistry.S_JARONA_DASH.get(), 1f, 1.25f);
        }
        if (struck) {
            setPos(position().add(going.scale(-0.18 * Math.max(0, 1 - (t - spot.y) / 8))).add(0, 0.05, 0));
            return;
        }
        if (t > ORANGE_GO + 14) return;
        if (target != null && target.isAlive()) going = going.lerp(aim, 0.5).normalize();
        Vec3 from = position().add(0, 0.5, 0);
        HitResult hit = Combat.ray(this, from, going, 1.75, 0.45, e -> Combat.canHarm(p, e));
        setPos(hit.getType() == HitResult.Type.MISS ? position().add(going.scale(1.7)) : hit.getLocation().subtract(going.scale(0.7)).add(0, -0.5, 0));
        if (hit.getType() == HitResult.Type.MISS) return;
        struck = true;
        spot = new Vec3(0, t, 0);
        if (hit instanceof EntityHitResult h && h.getEntity() instanceof LivingEntity e) {
            Flowery.hurt(p, this, e, 11);
            Combat.launch(p, e, going.scale(1.6).add(0, 0.5, 0));
        }
        Net.fx(level, Fx.PUNCH_FINISHER, hit.getLocation(), going, 1, this);
        sound(level, ModRegistry.S_PUNCH_HEAVY.get(), 1.2f, 1.2f);
    }

    private void fire(ServerLevel level, ServerPlayer p, Vec3 aim) {
        Vec3 from = position().add(0, 0.5, 0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8.5), e -> Combat.canHarm(p, e))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(from);
            double dist = to.length();
            if (dist > 8.5 || dist > 1.2 && to.normalize().dot(aim) < 0.86) continue;
            if (Combat.clip(this, from, e.getBoundingBox().getCenter()).getType() != HitResult.Type.MISS) continue;
            Flowery.hurt(p, this, e, 1.6f);
            e.igniteForSeconds(4);
        }
    }

    /** Seth reads at them: nobody gets out of a good chapter quickly. */
    private void words(ServerLevel level, ServerPlayer p, int t) {
        Vec3 centre = target != null && target.isAlive() && t < 14 ? target.position() : spot;
        spot = centre;
        Vec3 want = centre.add(0, 2.1, 0);
        setPos(position().lerp(want, t < 4 ? 0.08 : 0.32));
        if (t == 10) sound(level, ModRegistry.S_WORDS.get(), 1.1f, 1);
        if (t < 12 || t % 5 != 0) return;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(centre, centre).inflate(WORDS_RADIUS, 2.6, WORDS_RADIUS), e -> Combat.canHarm(p, e))) {
            if (e.position().subtract(centre).horizontalDistance() > WORDS_RADIUS) continue;
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 14, 3), p);
            if (t % 15 == 0) Flowery.hurt(p, this, e, 2.5f);
        }
    }

    private void knives(ServerLevel level, ServerPlayer p, int t) {
        if (t == 4) sound(level, ModRegistry.S_KNIVES.get(), 0.9f, 1.2f);
        if (t == KNIVES_GO) sound(level, ModRegistry.S_KNIVES.get(), 1.3f, 0.9f);
        if (t < KNIVES_GO) return;
        int spent = entityData.get(SPENT);
        for (int i = 0; i < KNIVES; i++) {
            if ((spent >> i & 1) != 0) continue;
            Vec3 from = knife(i, t, position()), to = knife(i, t + 1, position());
            double step = to.distanceTo(from);
            if (step < 0.01) continue;
            HitResult hit = Combat.ray(this, from, to.subtract(from).scale(1 / step), step, 0.3, e -> Combat.canHarm(p, e));
            if (hit.getType() == HitResult.Type.MISS) continue;
            spent |= 1 << i;
            if (hit instanceof EntityHitResult h && h.getEntity() instanceof LivingEntity e) {
                Flowery.hurt(p, this, e, 3);
                Combat.shove(e, Vec3.directionFromRotation(getXRot(), getYRot()).scale(0.22).add(0, 0.08, 0));
            }
            Net.fx(level, Fx.SHOT_HIT, hit.getLocation(), Vec3.directionFromRotation(getXRot(), getYRot()), 0.6f, p, Friend.AQUA.ordinal());
        }
        entityData.set(SPENT, spent);
    }
}

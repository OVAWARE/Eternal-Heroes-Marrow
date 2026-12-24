package dev.ascendant.entity;

import dev.ascendant.core.Combat;
import dev.ascendant.core.Fx;
import dev.ascendant.core.HeroData;
import dev.ascendant.core.ModRegistry;
import dev.ascendant.hero.jevil.Jevil;
import dev.ascendant.hero.jevil.JevilAbilities;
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

import java.util.Comparator;
import java.util.List;

/** Round, lit, and with a suit on the side that says what is in it. */
public class ChaosBomb extends PowerEntity {
    private static final EntityDataAccessor<Integer> SUIT = SynchedEntityData.defineId(ChaosBomb.class, EntityDataSerializers.INT);
    /** Entity id of whoever is still juggling it, or -1 once it has been let go of. */
    private static final EntityDataAccessor<Integer> HELD = SynchedEntityData.defineId(ChaosBomb.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> INDEX = SynchedEntityData.defineId(ChaosBomb.class, EntityDataSerializers.INT);
    private int thrownAt;

    public ChaosBomb(EntityType<?> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(SUIT, 0);
        b.define(HELD, -1);
        b.define(INDEX, 0);
    }

    public int suit() { return entityData.get(SUIT); }
    public int holder() { return entityData.get(HELD); }
    public int index() { return entityData.get(INDEX); }

    public static ChaosBomb juggle(ServerPlayer by, int index) {
        ChaosBomb b = new ChaosBomb(ModRegistry.BOMB.get(), by.level());
        b.setOwner(by);
        b.entityData.set(SUIT, by.getRandom().nextInt(4));
        b.entityData.set(HELD, by.getId());
        b.entityData.set(INDEX, index);
        b.setPos(by.getEyePosition());
        by.level().addFreshEntity(b);
        return b;
    }

    /** Whatever this hero has in the air at the moment, longest first. */
    public static List<ChaosBomb> held(ServerPlayer p) {
        List<ChaosBomb> l = p.level().getEntitiesOfClass(ChaosBomb.class, p.getBoundingBox().inflate(12), b -> b.owner() == p && b.holder() >= 0 && !b.isRemoved());
        l.sort(Comparator.comparingInt(ChaosBomb::index));
        return l;
    }

    public void toss(Vec3 velocity) {
        entityData.set(HELD, -1);
        thrownAt = tickCount;
        setPos(owner().getEyePosition().add(0, -0.1, 0).add(owner().getLookAngle().scale(0.6)));
        setDeltaMovement(velocity);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || tickCount > 200) {
            discard();
            return;
        }
        if (holder() >= 0) {
            if (!HeroData.get(owner()).isActive(JevilAbilities.BOMB)) discard();
            else setPos(owner().getEyePosition());
            return;
        }
        Vec3 v = getDeltaMovement();
        HitResult hit = Combat.ray(this, position(), v.normalize(), v.length(), 0.35, e -> e instanceof LivingEntity && Combat.canHarm(owner(), e));
        if (hit.getType() != HitResult.Type.MISS || tickCount - thrownAt > 60) {
            setPos(hit.getType() == HitResult.Type.MISS ? position() : hit.getLocation().subtract(v.normalize().scale(0.3)));
            burst(level);
            return;
        }
        setPos(position().add(v));
        setDeltaMovement(v.scale(0.99).add(0, -0.055, 0));
    }

    private void burst(ServerLevel level) {
        ServerPlayer by = owner();
        Vec3 at = position().add(0, 0.35, 0);
        LivingEntity near = null;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(14), e -> Combat.canHarm(by, e))) {
            double d = e.distanceToSqr(this);
            if (d < 3.2 * 3.2 && Jevil.hurt(by, this, e, 7)) Combat.launch(by, e, e.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.35).add(0, 0.5, 0));
            if (near == null || d < near.distanceToSqr(this)) near = e;
        }
        Vec3 aim = near == null ? getDeltaMovement().multiply(1, 0, 1).add(0, 0.1, 0).normalize() : near.getBoundingBox().getCenter().subtract(at).normalize();
        switch (suit()) {
            case SuitShot.SPADE -> { for (int i = 0; i < 10; i++) SuitShot.straight(by, SuitShot.SPADE, at, new Vec3(Math.cos(i * Math.PI / 5), 0.06, Math.sin(i * Math.PI / 5)).scale(0.7), 3, 0); }
            case SuitShot.HEART -> SuitShot.square(by, at, aim.scale(0.6), 4);
            case SuitShot.CLUB -> { for (int i = -1; i <= 1; i++) SuitShot.straight(by, SuitShot.CLUB, at.add(0, 0.5, 0), aim.yRot(i * 0.30f).scale(0.75), 4, 5); }
            default -> { for (int i = 0; i < 3; i++) SuitShot.straight(by, SuitShot.DIAMOND, at.add(0, 0.7 + i * 0.7, 0), aim.scale(1.25), 4, 5 + i * 5); }
        }
        Net.fx(level, Fx.BOMB_BURST, at, new Vec3(0, 1, 0), 1, by, suit());
        level.playSound(null, at.x, at.y, at.z, ModRegistry.S_BOMB_BURST.get(), getSoundSource(), 1.5f, 0.92f + random.nextFloat() * 0.16f);
        discard();
    }
}

package dev.ascendant.entity;

import dev.ascendant.core.Combat;
import dev.ascendant.core.Fx;
import dev.ascendant.core.ModRegistry;
import dev.ascendant.hero.jevil.Jevil;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** The merry-go-round: two rows of animals on poles, going opposite ways round whoever paid for it. Or, now and then, a single duck. */
public class CarouselEntity extends PowerEntity {
    public static final int RIDE = 0, BIRD = 1;
    public static final int LIFE = 130, OPEN = 12, CLOSE = 12, OUTER = 6, SEATS = 10;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(CarouselEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(CarouselEntity.class, EntityDataSerializers.INT);
    private final Map<Integer, Integer> struck = new HashMap<>();

    public CarouselEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(KIND, 0);
        b.define(OWNER, -1);
    }

    public int kind() { return entityData.get(KIND); }
    public int ownerId() { return entityData.get(OWNER); }

    public static void open(ServerPlayer by) {
        CarouselEntity c = new CarouselEntity(ModRegistry.CAROUSEL.get(), by.level());
        c.setOwner(by);
        c.entityData.set(OWNER, by.getId());
        c.setPos(by.position());
        by.level().addFreshEntity(c);
    }

    /** It has nothing to do with anything. */
    public static void bird(ServerPlayer by) {
        CarouselEntity c = new CarouselEntity(ModRegistry.CAROUSEL.get(), by.level());
        c.setOwner(by);
        c.entityData.set(KIND, BIRD);
        Vec3 f = Vec3.directionFromRotation(0, by.getYRot()), side = new Vec3(-f.z, 0, f.x);
        c.setPos(by.position().add(f.scale(5)).subtract(side.scale(11)).add(0, 1.8, 0));
        c.setDeltaMovement(side.scale(0.27));
        c.setYRot((float) (Mth.atan2(side.z, side.x) * Mth.RAD_TO_DEG) - 90);
        by.level().addFreshEntity(c);
    }

    /** How far open it is, so the animals come out from the middle and go back into it. */
    public static float grown(float t) { return Math.clamp(Math.min(t / OPEN, (LIFE - t) / CLOSE), 0, 1); }

    public static double angle(int i, float t) { return i < OUTER ? t * 0.085 + i * Math.PI * 2 / OUTER : -t * 0.12 + (i - OUTER) * Math.PI * 2 / (SEATS - OUTER); }

    public static Vec3 seat(int i, float t) {
        double a = angle(i, t), k = grown(t), r = (i < OUTER ? 6.2 : 3.5) * (0.25 + 0.75 * k * (2 - k));
        return new Vec3(Math.cos(a) * r, 0.55 + 0.45 * Math.sin(t * 0.21 + i * 2.1), Math.sin(a) * r);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || tickCount > (kind() == BIRD ? 82 : LIFE)) {
            discard();
            return;
        }
        if (kind() == BIRD) {
            setPos(position().add(getDeltaMovement()));
            if (tickCount == 14 || tickCount == 40 || tickCount == 58) level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_QUACK.get(), getSoundSource(), 1.1f, 0.9f + random.nextFloat() * 0.25f);
            return;
        }
        setPos(owner().position());
        if (tickCount < OPEN || tickCount > LIFE - CLOSE) return;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8.5, 3, 8.5), e -> Combat.canHarm(owner(), e))) {
            if (struck.getOrDefault(e.getId(), -99) > tickCount - 9) continue;
            for (int i = 0; i < SEATS; i++) {
                Vec3 at = position().add(seat(i, tickCount));
                double reach = 1.05 + e.getBbWidth() * 0.5, dx = e.getX() - at.x, dz = e.getZ() - at.z;
                if (dx * dx + dz * dz > reach * reach || Math.abs(e.getY() + e.getBbHeight() * 0.5 - at.y - 0.8) > 1.6 + e.getBbHeight() * 0.5) continue;
                struck.put(e.getId(), tickCount);
                double a = angle(i, tickCount), way = i < OUTER ? 1 : -1;
                if (Jevil.hurt(owner(), this, e, 5)) Combat.launch(owner(), e, new Vec3(-Math.sin(a) * way, 0, Math.cos(a) * way).scale(0.62).add(0, 0.34, 0));
                Net.fx(level, Fx.CARD_HIT, e.getBoundingBox().getCenter(), new Vec3(0, 1, 0), 1, owner(), i % 4);
                level.playSound(null, e.blockPosition(), ModRegistry.S_PUNCH_HEAVY.get(), getSoundSource(), 0.8f, 1.25f);
                break;
            }
        }
    }
}

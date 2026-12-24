package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.flowery.Flowery;
import dev.ascendant.hero.flowery.Friend;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** One quarter of a Four-Way Jarona. */
public class JaronaClone extends PowerEntity {
    public static final int RUN = 6, FADE = 5;
    private static final double SPEED = 2.4;
    private static final EntityDataAccessor<Integer> CASTER = SynchedEntityData.defineId(JaronaClone.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DELAY = SynchedEntityData.defineId(JaronaClone.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HUE = SynchedEntityData.defineId(JaronaClone.class, EntityDataSerializers.INT);

    private LivingEntity target;
    private Vec3 mid = Vec3.ZERO, dir = Vec3.ZERO;
    private int index;
    private final java.util.Set<Integer> struck = new java.util.HashSet<>();

    public JaronaClone(EntityType<?> type, Level level) {
        super(type, level);

    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(CASTER, -1);
        b.define(DELAY, 0);
        b.define(HUE, -1);
    }

    public void aim(LivingEntity target, Vec3 mid, Vec3 from, int delay, int index, int hue) {
        this.target = target;
        this.mid = mid;
        this.index = index;
        entityData.set(CASTER, owner().getId());
        entityData.set(DELAY, delay);
        entityData.set(HUE, hue);
        setPos(from);
        face();
    }

    public int caster() { return entityData.get(CASTER); }
    public int delay() { return entityData.get(DELAY); }
    /** A friend's colour, or -1 for plain Jarona blue. */
    public int hue() { return entityData.get(HUE); }

    private void face() {
        if (target != null && target.isAlive()) mid = target.position();
        dir = mid.subtract(position()).normalize();
        setYRot((float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        int t = tickCount - delay();
        if (ownerGone() || t > RUN + FADE) {
            discard();
            return;
        }
        if (t <= 0) {
            face();
            if (t == 0) {
                Net.fx(level, Fx.JARONA, position().add(0, 0.95, 0), dir, 0.7f, this, hue() + 1);
                level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_JARONA_DASH.get(), owner().getSoundSource(), 1.1f, 1 + index * 0.07f);
            }
            return;
        }
        if (t > RUN) return;
        Vec3 from = position().add(0, 0.9, 0);
        setPos(position().add(dir.scale(SPEED)));
        Vec3 to = position().add(0, 0.9, 0);
        boolean last = index == 3;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.4), e -> Combat.canHarm(owner(), e) && !struck.contains(e.getId()))) {
            AABB box = e.getBoundingBox().inflate(0.9);
            if (!box.contains(from) && !box.contains(to) && box.clip(from, to).isEmpty()) continue;
            struck.add(e.getId());
            Flowery.hurt(owner(), this, e, last ? 12 : 6);
            // Hold them in place for the next one.
            if (last) Combat.launch(owner(), e, dir.scale(1.5).add(0, 0.7, 0));
            else Combat.shove(e, new Vec3(0, 0.24, 0));
            if (hue() >= 0) Flowery.infuse(owner(), HeroData.get(owner()), Friend.byId(hue()), e, dir);
            Net.fx(level, Fx.JARONA_HIT, e.getBoundingBox().getCenter(), dir, last ? 1.5f : 1, owner(), hue() + 1);
            level.playSound(null, e.blockPosition(), (last ? ModRegistry.S_PUNCH_HEAVY : ModRegistry.S_PUNCH).get(), owner().getSoundSource(), 1.1f, 1.1f + index * 0.1f);
            level.playSound(null, e.blockPosition(), ModRegistry.S_JARONA_HIT.get(), owner().getSoundSource(), 0.9f, 1 + index * 0.12f);
        }
    }
}

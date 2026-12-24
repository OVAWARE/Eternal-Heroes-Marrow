package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Moonless Night: everyone's shadow at once, ankle deep, and what lives in it. */
public class NightEntity extends Domain {
    public static final float RADIUS = 26;
    public static final int OPEN_TICKS = 22, LIFE = 290, CLOSE_TICKS = 26, FINALE = 200;
    /** Where the giant comes up. */
    public static final double BEHIND = 9;
    private GiantEntity giant;

    public NightEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override public float size() { return RADIUS; }
    @Override public int openTicks() { return OPEN_TICKS; }
    @Override public int life() { return LIFE; }
    @Override public int closeTicks() { return CLOSE_TICKS; }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel) || ownerGone()) return;
        if (tickCount == 6) giant = GiantEntity.raise(this, owner());
    }

    @Override
    protected void govern(ServerLevel level, ServerPlayer owner) {
        if (tickCount < OPEN_TICKS) return;
        List<LivingEntity> caught = level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS), e -> Combat.canHarm(owner, e) && contains(e.position(), 0));
        if (tickCount % 5 == 0) for (LivingEntity e : caught) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 14, 2, true, false, false));
        if (tickCount % 20 == 0) for (LivingEntity e : caught) {
            e.setInvulnerableTime(0);
            e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(this, owner, Combat.SHADOW), AscendantConfig.damage(2));
        }
        if (tickCount % 24 == 0 && tickCount < FINALE && !caught.isEmpty() && HoundEntity.pack(owner).stream().filter(HoundEntity::wild).count() < 4) {
            LivingEntity e = caught.get(random.nextInt(caught.size()));
            double a = random.nextDouble() * Math.PI * 2;
            HoundEntity.call(owner, e.position().add(Math.cos(a) * 3.2, 0, Math.sin(a) * 3.2), random.nextInt(2), true, LIFE - CLOSE_TICKS - tickCount).sic(e);
        }
        if (giant == null) return;
        if (tickCount == FINALE) giant.finish();
        if (tickCount > FINALE && giant.finished() && tickCount < LIFE - CLOSE_TICKS - 8) collapse();
    }

    @Override
    protected void closing(ServerLevel level) {
        if (giant != null) giant.sink();
        if (owner() != null) for (HoundEntity h : HoundEntity.pack(owner())) if (h.wild()) h.dismiss();
        Net.fx(level, Fx.NIGHT_END, position(), new Vec3(0, 1, 0), 1, this);
        level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_NIGHT_END.get(), getSoundSource(), 3, 1);
    }
}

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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Infinite Void. Everyone inside but the caster perceives everything, and so can do nothing. */
public class DomainEntity extends Domain {
    public static final float RADIUS = 27;
    public static final int OPEN_TICKS = 16;
    public static final int LIFE = 260;
    public static final int CLOSE_TICKS = 14;
    /** How long someone with a domain of their own has to answer before the void has them. */
    private static final int ANSWER = 45;

    public DomainEntity(EntityType<?> type, Level level) { super(type, level); }

    @Override public float size() { return RADIUS; }
    @Override public int openTicks() { return OPEN_TICKS; }
    @Override public int life() { return LIFE; }
    @Override public int closeTicks() { return CLOSE_TICKS; }

    public static boolean isFrozen(LivingEntity e) {
        if (ACTIVE.isEmpty()) return false;
        for (Domain any : ACTIVE) {
            if (!(any instanceof DomainEntity d) || d.clashing()) continue;
            if (d.level() == e.level() && d.owner() != null && d.contains(e.position(), 0) && Combat.canHarm(d.owner(), e)
                    && !e.typeHolder().is(dev.ascendant.Ascendant.BOSSES) && !d.answering(e)) return true;
        }
        return false;
    }

    private boolean answering(LivingEntity e) {
        if (!(e instanceof ServerPlayer p)) return false;
        if (Domain.of(p) != null) return true;
        HeroData data = HeroData.get(p);
        Ability now = data.activeAbility();
        if (now != null && now.opensDomain()) return true;
        if (tickCount > ANSWER || data.hero() == null) return false;
        for (int i = 0; i < data.hero().abilities().size(); i++) if (data.hero().ability(i).opensDomain() && data.cooldown[i] == 0) return true;
        return false;
    }

    @Override
    protected void closing(ServerLevel level) {
        Net.fx(level, Fx.DOMAIN_COLLAPSE, position(), Vec3.ZERO, 1, this);
        level.playSound(null, blockPosition(), ModRegistry.S_DOMAIN_END.get(), getSoundSource(), 3, 1);
        if (!ownerGone()) hurtAll(level, owner(), 14);
    }

    @Override
    protected void govern(ServerLevel level, ServerPlayer owner) {
        if (tickCount % 20 == 0) hurtAll(level, owner, 2);
    }

    private void hurtAll(ServerLevel level, ServerPlayer owner, float damage) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(RADIUS), e -> contains(e.position(), 0) && Combat.canHarm(owner, e))) {
            if (e instanceof ServerPlayer p && Domain.of(p) != null) continue;
            e.setInvulnerableTime(0);
            e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(this, owner, Combat.VOID), AscendantConfig.damage(damage));
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 9, false, false));
            if (e instanceof ServerPlayer) {
                e.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 30, 4, false, false));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 4, false, false));
            }
        }
    }
}

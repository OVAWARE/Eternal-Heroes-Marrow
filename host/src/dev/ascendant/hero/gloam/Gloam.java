package dev.ascendant.hero.gloam;

import dev.ascendant.Ascendant;
import dev.ascendant.core.*;
import dev.ascendant.entity.HoundEntity;
import dev.ascendant.entity.NightEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;

/** What Gloam is doing between powers: feeding on the dark, and being somewhere underfoot. */
public final class Gloam {
    /** Light level below which the dark starts paying. */
    public static final int DARK = 8;
    public static final float FED = 1.7f;
    private static final net.minecraft.resources.Identifier SUNK = Ascendant.id("sunk");

    private Gloam() {}

    public static boolean sunk(HeroData d) { return d.isActive(GloamAbilities.SINK); }

    public static boolean dark(ServerPlayer p) {
        return night(p) || p.level().getMaxLocalRawBrightness(net.minecraft.core.BlockPos.containing(p.getEyePosition())) < DARK;
    }

    private static boolean night(ServerPlayer p) { return dev.ascendant.entity.Domain.of(p) instanceof NightEntity; }

    public static void tick(ServerPlayer p, HeroData d) {
        swim(p, sunk(d));
        if (sunk(d) && p.tickCount % 4 == 0) {
            for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32), m -> m.getTarget() == p)) Allegiance.settle(m);
        }
        // The hounds only count as spent once they have gone home.
        if (d.pack && p.tickCount % 5 == 0 && HoundEntity.pack(p).stream().allMatch(HoundEntity::wild)) {
            d.pack = false;
            boolean free = AscendantConfig.FREE_CASTING.get() || p.isCreative();
            d.cooldown[0] = d.cooldownMax[0] = free ? 6 : 160;
        }
    }

    /** Faster and over anything, for as long as there is no body to hold up. */
    private static void swim(ServerPlayer p, boolean on) {
        for (var a : java.util.List.of(Attributes.MOVEMENT_SPEED, Attributes.STEP_HEIGHT)) {
            var at = p.getAttribute(a);
            if (at == null || at.hasModifier(SUNK) == on) continue;
            if (on) at.addTransientModifier(a == Attributes.MOVEMENT_SPEED ? new AttributeModifier(SUNK, 1.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE) : new AttributeModifier(SUNK, 1.2, AttributeModifier.Operation.ADD_VALUE));
            else at.removeModifier(SUNK);
        }
    }

    /** Somebody else now. */
    public static void leave(ServerPlayer p, HeroData d) {
        swim(p, false);
        d.pack = false;
        for (HoundEntity h : HoundEntity.pack(p)) h.dismiss();
    }

    /** Who a hound left to itself would go for: whoever its owner is fighting, then whatever is hostile and near. */
    public static LivingEntity prey(ServerPlayer p, Entity hound, double range) {
        LivingEntity hit = p.getLastHurtMob(), by = p.getLastHurtByMob();
        if (hit != null && p.tickCount - p.getLastHurtMobTimestamp() < 160 && Combat.canHarm(p, hit) && hit.distanceTo(p) < range * 1.5) return hit;
        if (by != null && p.tickCount - p.getLastHurtByMobTimestamp() < 160 && Combat.canHarm(p, by) && by.distanceTo(p) < range * 1.5) return by;
        LivingEntity best = null;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range, range * 0.6, range), e -> (e instanceof Enemy || e instanceof Mob m && m.getTarget() == p) && Combat.canHarm(p, e))) {
            if (best == null || e.distanceToSqr(hound) < best.distanceToSqr(hound)) best = e;
        }
        return best;
    }
}

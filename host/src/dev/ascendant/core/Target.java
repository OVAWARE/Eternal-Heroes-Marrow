package dev.ascendant.core;
import net.minecraft.world.entity.LivingEntity;
final class Target {
    final LivingEntity mob;
    LivingEntity target;
    Target(LivingEntity mob, LivingEntity target) { this.mob = mob; this.target = target; }
    LivingEntity getEntity() { return mob; }
    LivingEntity getNewAboutToBeSetTarget() { return target; }
    void setNewAboutToBeSetTarget(LivingEntity value) { target = value; }
    void setCanceled(boolean cancel) { if (cancel) target = mob instanceof net.minecraft.world.entity.Mob m ? m.getTarget() : null; }
}

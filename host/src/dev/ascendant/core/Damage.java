package dev.ascendant.core;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;

public final class Damage {
    private final LivingEntity entity;
    private final DamageSource source;
    private float amount;
    private boolean canceled;
    public Damage(LivingEntity entity, DamageSource source, float amount) {
        this.entity = entity;
        this.source = source;
        this.amount = amount;
    }
    public LivingEntity getEntity() { return entity; }
    public DamageSource getSource() { return source; }
    public float getAmount() { return amount; }
    public float getNewDamage() { return amount; }
    public void setAmount(float value) { amount = value; }
    public boolean isCanceled() { return canceled; }
    public void setCanceled(boolean value) { canceled = value; }
}
record EntityTick(net.minecraft.world.entity.Entity getEntity) {}

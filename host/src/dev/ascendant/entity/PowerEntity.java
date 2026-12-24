package dev.ascendant.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Base for short-lived power manifestations. Never saved; visuals are drawn by the client FX pipeline, not an entity model. */
public abstract class PowerEntity extends Entity {
    private ServerPlayer owner;

    protected PowerEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public void setOwner(ServerPlayer owner) { this.owner = owner; }
    public ServerPlayer owner() { return owner; }

    protected boolean ownerGone() {
        return owner == null || !owner.isAlive() || owner.isRemoved() || owner.level() != level();
    }

    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput tag) {}
    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput tag) {}
    @Override public boolean hurtServer(net.minecraft.server.level.ServerLevel l, net.minecraft.world.damagesource.DamageSource source, float amount) { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 256 * 256; }
}

package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** A place that belongs to someone. Two of them can't share the same ground: whoever pushes harder keeps theirs. */
public abstract class Domain extends PowerEntity {
    public static final int CLASH_TICKS = 110;
    /** What a click is worth out of 100, and how fast an undecided clash sinks back to even. */
    private static final float PUSH = 5.5f, SETTLE = 0.985f;
    private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(Domain.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(Domain.class, EntityDataSerializers.INT);
    /** Entity id of the domain it is fighting, or -1, and which way that is going: 100 has won. */
    private static final EntityDataAccessor<Integer> RIVAL = SynchedEntityData.defineId(Domain.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SWAY = SynchedEntityData.defineId(Domain.class, EntityDataSerializers.FLOAT);
    protected static final Set<Domain> ACTIVE = new HashSet<>();

    private Domain rival;
    private int clash;
    /** Client: smoothed {@link #sway()}. */
    public float shown, shownO;

    protected Domain(EntityType<?> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(AGE, 0);
        b.define(OWNER, -1);
        b.define(RIVAL, -1);
        b.define(SWAY, 0f);
    }

    public abstract float size();
    public abstract int openTicks();
    public abstract int life();
    public abstract int closeTicks();
    /** What being inside does to people. Not called while it is being fought over. */
    protected abstract void govern(ServerLevel level, ServerPlayer owner);
    protected abstract void closing(ServerLevel level);

    @Override
    public void setOwner(ServerPlayer owner) {
        super.setOwner(owner);
        entityData.set(OWNER, owner.getId());
    }

    public int ownerId() { return entityData.get(OWNER); }
    public boolean clashing() { return entityData.get(RIVAL) >= 0; }
    public float sway() { return entityData.get(SWAY); }
    public Domain rival() { return entityData.get(RIVAL) >= 0 && level().getEntity(entityData.get(RIVAL)) instanceof Domain d ? d : null; }

    /** Late arrivals see it at its real age instead of watching it open again. */
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (AGE.equals(key) && level().isClientSide() && Math.abs(tickCount - entityData.get(AGE)) > 6) tickCount = entityData.get(AGE);
    }

    public float open(float partial) { return Math.clamp((tickCount + partial) / openTicks(), 0, 1); }
    public float close(float partial) { return Math.clamp((tickCount + partial - (life() - closeTicks())) / closeTicks(), 0, 1); }
    public boolean settled() { return tickCount >= openTicks() && tickCount < life() - closeTicks(); }

    public float radius(float partial) {
        float open = 1 - open(partial), close = 1 - close(partial);
        return size() * (1 - open * open * open) * close * close * (3 - 2 * close);
    }

    public boolean contains(Vec3 p, float partial) {
        double r = radius(partial);
        return p.distanceToSqr(position()) < r * r;
    }

    public void collapse() {
        if (tickCount >= life() - closeTicks()) return;
        tickCount = life() - closeTicks();
        entityData.set(AGE, tickCount);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            shownO = shown;
            shown += (sway() - shown) * 0.35f;
            return;
        }
        ACTIVE.add(this);
        if (tickCount % 10 == 0) entityData.set(AGE, tickCount);
        if (tickCount >= life()) {
            discard();
            return;
        }
        if (ownerGone() || tickCount > openTicks() && owner().position().distanceTo(position()) > size() * 1.05) collapse();
        if (tickCount == life() - closeTicks()) {
            part();
            closing(level);
        }
        if (ownerGone() || tickCount > life() - closeTicks()) return;
        contest(level);
        if (rival == null) govern(level, owner());
    }

    // ------------------------------------------------------------------ clash

    private void contest(ServerLevel level) {
        if (rival != null) {
            if (rival.isRemoved() || rival.rival != this || rival.tickCount >= rival.life() - rival.closeTicks()) {
                part();
                return;
            }
            // The older of the two keeps score for both.
            if (rival.getId() < getId()) return;
            clash++;
            sway(entityData.get(SWAY) * SETTLE);
            float s = entityData.get(SWAY);
            if (Math.abs(s) < 99 && clash < CLASH_TICKS) return;
            Domain other = rival;
            Vec3 mid = position().lerp(other.position(), 0.5).add(0, 2, 0);
            Net.fx(level, Fx.CLASH_END, mid, Vec3.ZERO, 1, s > 8 ? owner() : s < -8 ? other.owner() : null);
            level.playSound(null, mid.x, mid.y, mid.z, ModRegistry.S_CLASH_END.get(), getSoundSource(), 4, 1);
            part();
            // Too close to call takes both.
            if (s < 8) collapse();
            if (s > -8) other.collapse();
            return;
        }
        for (Domain d : ACTIVE) {
            if (d == this || d.level() != level || d.rival != null || d.isRemoved() || d.ownerGone() || d.owner() == owner() || d.tickCount >= d.life() - d.closeTicks()) continue;
            if (d.position().distanceTo(position()) > (d.size() + size()) * 0.62 || !Combat.canHarm(owner(), d.owner()) && !Combat.canHarm(d.owner(), owner())) continue;
            rival = d;
            d.rival = this;
            clash = d.clash = 0;
            entityData.set(RIVAL, d.getId());
            d.entityData.set(RIVAL, getId());
            sway(0);
            Net.fx(level, Fx.CLASH_START, position().lerp(d.position(), 0.5).add(0, 2, 0), d.position().subtract(position()), 1, owner());
            level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_CLASH.get(), getSoundSource(), 4, 1);
            return;
        }
    }

    private void sway(float v) {
        entityData.set(SWAY, Math.clamp(v, -100, 100));
        if (rival != null) rival.entityData.set(SWAY, -entityData.get(SWAY));
    }

    private void part() {
        if (rival != null && rival.rival == this) {
            rival.rival = null;
            rival.entityData.set(RIVAL, -1);
        }
        rival = null;
        entityData.set(RIVAL, -1);
    }

    /** One shove from a caster whose domain is being contested. @return true if there was anything to shove against */
    public static boolean push(ServerPlayer p) {
        for (Domain d : ACTIVE) {
            if (d.owner() != p || d.rival == null) continue;
            d.sway(d.entityData.get(SWAY) + PUSH);
            return true;
        }
        return false;
    }

    public static Domain of(Player p) {
        for (Domain d : ACTIVE) if (d.owner() == p && !d.isRemoved()) return d;
        return null;
    }

    static List<Domain> active() { return new ArrayList<>(ACTIVE); }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        ACTIVE.remove(this);
    }
}

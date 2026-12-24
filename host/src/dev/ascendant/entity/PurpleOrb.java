package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/** Hollow Technique: imaginary mass. Erases, rather than breaks, what it passes through. */
public class PurpleOrb extends PowerEntity {
    public static final int LIFE = 64;
    public static final float RADIUS = 2.9f;

    public PurpleOrb(EntityType<?> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {}

    /** Shared by server erasure and client rendering. */
    public float radius(float partial) {
        float t = tickCount + partial;
        float in = Math.clamp(t / 7f, 0, 1);
        float out = Math.clamp((LIFE - t) / 8f, 0, 1);
        return (0.8f + (RADIUS - 0.8f) * in * (2 - in)) * out;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (ownerGone() || tickCount > LIFE) {
            discard();
            return;
        }
        double r = radius(0);
        // Two half-steps: the orb outruns its own radius otherwise and leaves ribs in the tunnel.
        for (int i = 0; i < 2; i++) {
            setPos(position().add(getDeltaMovement().scale(0.5)));
            Destruction.sphere(level, owner(), position(), r + 0.3, Float.MAX_VALUE, 0);
        }
        for (Entity e : level.getEntities(this, new AABB(position(), position()).inflate(r + 0.5), e -> e != owner() && !(e instanceof PowerEntity))) {
            if (e instanceof LivingEntity l) {
                if (!Combat.canHarm(owner(), l)) continue;
                l.setInvulnerableTime(0);
                l.hurtServer((net.minecraft.server.level.ServerLevel) l.level(), Combat.source(this, owner(), Combat.CURSED), AscendantConfig.damage(26));
                l.setDeltaMovement(getDeltaMovement().scale(0.8));
                l.syncVelocity = true;
            } else if (!(e instanceof net.minecraft.world.entity.player.Player)) {
                if (AscendantConfig.BLOCK_DAMAGE.get()) e.discard();
            }
        }
        if (tickCount == LIFE - 8) Net.fx(level, Fx.PURPLE_FADE, position(), getDeltaMovement().normalize(), 1, owner());
    }
}

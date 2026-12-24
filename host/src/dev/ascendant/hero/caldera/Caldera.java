package dev.ascendant.hero.caldera;

import dev.ascendant.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** What Caldera is made of. */
public final class Caldera {
    /** How much faster energy comes back somewhere hot. */
    public static final float STOKED = 1.8f;

    private Caldera() {}

    static void sound(ServerPlayer p, SoundEvent s, float volume, float pitch) {
        p.level().playSound(null, p.blockPosition(), s, p.getSoundSource(), volume, pitch);
    }

    /** Everything of his leaves people alight. */
    public static boolean hurt(ServerPlayer by, Entity direct, LivingEntity e, float damage, int burn) {
        e.setInvulnerableTime(0);
        if (!e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(direct == null ? by : direct, by, Combat.MAGMA), AscendantConfig.damage(damage))) return false;
        if (burn > 0) e.igniteForTicks(burn);
        return true;
    }

    /** Lava, fire, or a place that is all of that. */
    public static boolean stoked(ServerPlayer p) {
        return p.isInLava() || p.level().dimension() == net.minecraft.world.level.Level.NETHER || p.getBlockStateOn().is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK)
                || p.level().getBlockState(p.blockPosition()).is(net.minecraft.tags.BlockTags.FIRE);
    }
}

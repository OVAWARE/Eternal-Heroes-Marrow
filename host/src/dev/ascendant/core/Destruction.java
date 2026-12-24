package dev.ascendant.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class Destruction {
    private Destruction() {}

    public static boolean allowed(ServerLevel level, ServerPlayer player, BlockPos pos) {
        return AscendantConfig.BLOCK_DAMAGE.get() && player.mayBuild() && level.isInWorldBounds(pos) && level.mayInteract(player, pos);
    }

    /** Takes out a single block. @return its hardness, 0 for air, or -1 if it held */
    public static float cut(ServerLevel level, ServerPlayer player, BlockPos pos, float maxHardness, float dropChance) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || !state.getFluidState().isEmpty()) return 0;
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0 || hardness > maxHardness || !allowed(level, player, pos)) return -1;
        if (dropChance > 0 && level.getRandom().nextFloat() < dropChance) Block.dropResources(state, level, pos.immutable(), level.getBlockEntity(pos), player, player.getMainHandItem());
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        return hardness;
    }

    /** Leaves patches of fire on whatever ground is left. */
    public static void kindle(ServerLevel level, ServerPlayer player, Vec3 centre, int radius, float chance) {
        if (level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER) == 0) return;
        BlockPos c = BlockPos.containing(centre);
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-radius, -radius, -radius), c.offset(radius, radius / 2, radius))) {
            if (level.getRandom().nextFloat() > chance || pos.distSqr(c) > radius * radius || !level.isEmptyBlock(pos) || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP) || !allowed(level, player, pos)) continue;
            level.setBlock(pos, net.minecraft.world.level.block.BaseFireBlock.getState(level, pos), Block.UPDATE_ALL);
        }
    }

    /** Clears a rough sphere. Blocks at or above {@code maxHardness}, and unbreakable ones, survive. */
    public static int sphere(ServerLevel level, ServerPlayer player, Vec3 centre, double radius, float maxHardness, float dropChance) {
        if (!AscendantConfig.BLOCK_DAMAGE.get()) return 0;
        int broken = 0;
        BlockPos min = BlockPos.containing(centre.x - radius, centre.y - radius, centre.z - radius);
        BlockPos max = BlockPos.containing(centre.x + radius, centre.y + radius, centre.z + radius);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            double d = Vec3.atCenterOf(pos).distanceTo(centre);
            // Positional noise keeps the edge from looking like a perfect voxel ball.
            double rough = ((pos.asLong() * 0x9E3779B97F4A7C15L) >>> 60) / 15.0 * 0.6;
            if (d > radius - rough) continue;
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            float hardness = state.getDestroySpeed(level, pos);
            if (hardness < 0 || hardness >= maxHardness || !allowed(level, player, pos)) continue;
            if (dropChance > 0 && level.getRandom().nextFloat() < dropChance) Block.dropResources(state, level, pos.immutable(), level.getBlockEntity(pos), player, player.getMainHandItem());
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            broken++;
        }
        return broken;
    }
}

package dev.ascendant.core;

import dev.ascendant.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Flying through solid ground. Movement belongs to the client, so the client finds the blocks in its way, removes its
 * own copies and tells the server in the same tick; the server re-checks every one and restores any it disagrees with.
 */
public final class Plow {
    /** Speed needed to break into solid ground, and the speed at which it finally stops you. */
    public static final double ENTER = 1.45, STALL = 0.95;
    /** Blocks this hard never give way (obsidian, ancient debris is below it, bedrock is unbreakable). */
    public static final float MAX_HARDNESS = 49;
    /** Speed lost per block travelled, per point of hardness: roughly 40 blocks of stone from top speed. */
    private static final double DRAG = 0.036;
    /** Ticks of travel cleared in advance, so chunk meshes have caught up by the time the camera gets there. */
    private static final double AHEAD = 2.3;
    private static final float FRAGILE = 0.35f;

    public interface Listener { void broke(Vec3 at, Vec3 dir, BlockState state, int count); }
    /** Installed by the client for immediate feedback. */
    public static Listener listener = (a, d, s, c) -> {};
    /** Ticks since the local player last went through something; 0 means right now. */
    public static int since = 100;

    private Plow() {}

    private static boolean breakable(Level level, BlockPos pos, BlockState state) {
        float h = state.getDestroySpeed(level, pos);
        return h >= 0 && h < MAX_HARDNESS;
    }

    /** Clears the way for this tick's movement. Returns the velocity left afterwards. Local player only. */
    static Vec3 ahead(Player player, Vec3 v, boolean carrying) {
        double speed = v.length();
        if (since < 100) since++;
        if (speed < STALL || !AscendantConfig.BLOCK_DAMAGE.get() || !player.mayBuild()) return v;
        Level level = player.level();
        Vec3 dir = v.normalize();
        boolean momentum = speed > (since < 6 ? STALL : ENTER);
        boolean dive = dir.y < -0.35;
        // A steep dive into open ground is a landing. A roof or a floor is just in the way.
        boolean floors = !dive ? dir.y < -0.12 && since < 4 : thin(player, dir);
        double grow = carrying ? 1.0 : 0.62;
        AABB body = player.getBoundingBox().inflate(grow, 0.45, grow);
        AABB core = player.getBoundingBox().inflate(0.05);
        AABB sweep = body.expandTowards(v.scale(AHEAD));
        double feet = player.getY() + 0.01;
        List<BlockPos> out = new ArrayList<>();
        double resistance = 0;
        int solid = 0;
        BlockState sample = null;
        boolean blocked = false;
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(sweep.minX, sweep.minY, sweep.minZ), BlockPos.containing(sweep.maxX, sweep.maxY, sweep.maxZ))) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.getCollisionShape(level, pos).isEmpty()) continue;
            if (!floors && pos.getY() + 1 <= feet) continue;
            // Distance from the flight line, so the tunnel is round rather than a box.
            Vec3 rel = Vec3.atCenterOf(pos).subtract(player.getBoundingBox().getCenter());
            double along = Math.clamp(rel.dot(dir), 0, speed * AHEAD + 0.8);
            Vec3 off = rel.subtract(dir.scale(along));
            boolean inCore = Math.abs(off.x) < 0.85 && Math.abs(off.z) < 0.85 && Math.abs(off.y) < 1.45;
            if (!inCore && off.length() > 1.25 + grow * 0.9) continue;
            if (!breakable(level, pos, state)) {
                blocked |= inCore;
                continue;
            }
            float h = state.getDestroySpeed(level, pos);
            if (!momentum && h > FRAGILE) continue;
            if (out.size() >= 128) break;
            if (inCore) {
                resistance += h;
                solid++;
            }
            if (sample == null || h > FRAGILE) sample = state;
            out.add(pos.immutable());
        }
        if (out.isEmpty() || solid == 0 && !momentum) return v;
        for (BlockPos pos : out) level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE | Block.UPDATE_KNOWN_SHAPE);
        Net.plow(out);
        if (solid == 0) return v;
        since = 0;
        // Cross-section of the hitbox is about four cells, so this is mean hardness times distance.
        double loss = DRAG * Math.min(speed * 1.6, solid / 4.0) * (resistance / solid);
        listener.broke(player.getBoundingBox().getCenter().add(dir.scale(1.2)), dir, sample, out.size());
        double left = Math.max(blocked ? 0.75 : 0.6, speed - loss);
        return dir.scale(left);
    }

    /** Whether there is open space again within a few blocks along the dive. */
    private static boolean thin(Player player, Vec3 dir) {
        Level level = player.level();
        Vec3 from = player.position();
        boolean hit = false;
        for (double d = 0; d < 9; d += 0.5) {
            BlockPos p = BlockPos.containing(from.add(dir.scale(d)));
            boolean solid = !level.getBlockState(p).getCollisionShape(level, p).isEmpty();
            if (solid) hit = true;
            else if (hit && level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty()) return d < 6.5;
        }
        return false;
    }

    public static void server(ServerPlayer player, List<BlockPos> blocks) {
        HeroData data = HeroData.get(player);
        ServerLevel level = player.level();
        boolean ok = data.hero() != null && data.hero().flight().ploughs() && data.flight == FlightMode.BOOST && HeroServer.canAct(player);
        BlockState sample = null;
        int broken = 0;
        for (BlockPos pos : blocks) {
            if (!level.isLoaded(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            if (!ok || pos.distToCenterSqr(player.position()) > 14 * 14 || !breakable(level, pos, state) || !Destruction.allowed(level, player, pos)) {
                player.connection.send(new ClientboundBlockUpdatePacket(level, pos));
                continue;
            }
            if (level.getRandom().nextFloat() < 0.06f) Block.dropResources(state, level, pos, level.getBlockEntity(pos), player, player.getMainHandItem());
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            if (sample == null || state.getDestroySpeed(level, pos) > FRAGILE) sample = state;
            broken++;
        }
        if (broken == 0) return;
        Vec3 dir = data.motion.lengthSqr() < 0.01 ? player.getLookAngle() : data.motion.normalize();
        Vec3 at = player.getBoundingBox().getCenter().add(dir.scale(1.2));
        Net.fx(level, Fx.PLOW, at, dir, Math.min(1.5f, broken / 16f), player, Block.getId(sample));
        if (player.tickCount - data.plowSound >= 3) {
            data.plowSound = player.tickCount;
            level.playSound(null, at.x, at.y, at.z, ModRegistry.S_PUNCH_HEAVY.get(), player.getSoundSource(), 0.9f, 0.6f + level.getRandom().nextFloat() * 0.15f);
            level.playSound(null, at.x, at.y, at.z, sample.getSounds(level).breakSound().map(h -> h.value()).orElse(ModRegistry.S_PUNCH.get()), player.getSoundSource(), 1.6f, 0.7f);
        }
    }

    /** Pressure waves take out windows. Larger radii spread outward over a few ticks. */
    static void shatterGlass(ServerPlayer player, Vec3 centre, int radius) {
        if (!AscendantConfig.BLOCK_DAMAGE.get()) return;
        ServerLevel level = player.level();
        BlockPos o = BlockPos.containing(centre);
        List<List<BlockPos>> shells = new ArrayList<>();
        for (int i = 0; i <= radius / 4; i++) shells.add(new ArrayList<>());
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-radius, -radius, -radius), o.offset(radius, radius, radius))) {
            double d = p.distSqr(o);
            if (d > radius * radius || !level.isLoaded(p)) continue;
            if (glass(level.getBlockState(p)) && Destruction.allowed(level, player, p)) shells.get((int) (Math.sqrt(d) / 4)).add(p.immutable());
        }
        for (int i = 0; i < shells.size(); i++) {
            List<BlockPos> shell = shells.get(i);
            if (shell.isEmpty()) continue;
            if (i == 0) shatter(level, shell);
            else HeroData.get(player).schedule(i, () -> shatter(level, shell));
        }
    }

    private static boolean glass(BlockState s) {
        return s.is(dev.ascendant.Ascendant.GLASS) || s.is(dev.ascendant.Ascendant.PANES);
    }

    private static void shatter(ServerLevel level, List<BlockPos> blocks) {
        int n = 0;
        for (BlockPos p : blocks) {
            BlockState s = level.getBlockState(p);
            if (!glass(s)) continue;
            // The break event carries sound and particles; a whole facade at once only needs a couple of dozen.
            if (n++ < 24) level.levelEvent(2001, p, Block.getId(s));
            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

}

package dev.ascendant.hero.paragon;

import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class ParagonAbilities {
    public static final double HEAT_RANGE = 72;
    public static final int HEAT_WINDUP = 5;
    private static final float BLAST_COST = 10, FOCUS_DRAIN = 0.5f;
    public static final int CLAP_CONTACT = 8;
    public static final int METEOR_FULL = 26;
    public static final int METEOR_CONTACT = 5;

    /** Twin beams from the eyes for as long as the key is held. */
    public static final Ability HEAT_VISION = new Ability("heat_vision", 16, 4) {
        @Override public int maxTicks() { return 160; }
        @Override public int minTicks() { return HEAT_WINDUP + 4; }
        @Override public boolean sustained() { return true; }
        @Override public float drain() { return 0.75f; }
        @Override public boolean clicks(boolean right) { return true; }

        /** Left: everything at once, wherever the beams are resting. Right, held: drawn to a cutting edge. */
        @Override
        public void click(Context c, int t, boolean right) {
            HeroData d = c.data();
            var player = c.player();
            boolean free = player.isCreative() || AscendantConfig.FREE_CASTING.get();
            if (right || t < HEAT_WINDUP || d.punchLock > 0 || !free && d.energy < BLAST_COST) return;
            HitResult hit = Combat.ray(player, player.getEyePosition(), player.getLookAngle(), HEAT_RANGE, 0.15, e -> Combat.canHarm(player, e));
            if (hit.getType() == HitResult.Type.MISS) return;
            d.punchLock = 12;
            if (!free) d.energy -= BLAST_COST;
            Vec3 at = hit.getLocation(), n = hit instanceof BlockHitResult b ? Vec3.atLowerCornerOf(b.getDirection().getUnitVec3i()) : player.getLookAngle().scale(-1);
            Combat.shockwave(player, at.add(n.scale(0.3)), 3.6, 11, 0.9);
            Destruction.sphere(c.level(), player, at, 1.7, 6, 0.2f);
            Net.fx(c.level(), Fx.METEOR_IMPACT, at, n, 0.35f, player);
            c.level().playSound(null, at.x, at.y, at.z, ModRegistry.S_RED_BLAST.get(), player.getSoundSource(), 1.1f, 1.5f);
        }

        @Override
        public void tick(Context c, int t) {
            if (t < HEAT_WINDUP) return;
            boolean focus = c.data().mouse[1];
            if (focus != c.data().focused) {
                c.data().focused = focus;
                c.data().dirty = true;
            }
            if (focus && !c.player().isCreative() && !AscendantConfig.FREE_CASTING.get()) c.data().energy -= FOCUS_DRAIN;
            var player = c.player();
            HitResult hit = Combat.ray(player, player.getEyePosition(), player.getLookAngle(), HEAT_RANGE, 0.15, e -> Combat.canHarm(player, e));
            if (hit instanceof EntityHitResult eh) {
                Entity target = eh.getEntity();
                target.igniteForSeconds(4);
                if (t % 3 == 0) {
                    target.setInvulnerableTime(0);
                    target.hurtServer((net.minecraft.server.level.ServerLevel) target.level(), Combat.source(player, Combat.HEAT), AscendantConfig.damage(focus ? 6 : 3.5f));
                }
            } else if (hit instanceof BlockHitResult bh && hit.getType() == HitResult.Type.BLOCK) {
                scorch(c, bh, t);
                if (focus && t % 3 == 0) Destruction.sphere(c.level(), player, bh.getLocation().subtract(Vec3.atLowerCornerOf(bh.getDirection().getUnitVec3i()).scale(0.5)), 0.95, 6, 0.3f);
            }
        }

        private void scorch(Context c, BlockHitResult hit, int t) {
            BlockPos pos = hit.getBlockPos();
            if (!Destruction.allowed(c.level(), c.player(), pos)) return;
            BlockState state = c.level().getBlockState(pos);
            if (state.getBlock() instanceof TntBlock) {
                c.level().addFreshEntity(new net.minecraft.world.entity.item.PrimedTnt(c.level(), pos.getX()+0.5, pos.getY(), pos.getZ()+0.5, c.player()));
                c.level().removeBlock(pos, false);
            } else if (state.is(Blocks.ICE) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.SNOW) || state.is(Blocks.PACKED_ICE)) {
                c.level().setBlockAndUpdate(pos, state.is(Blocks.SNOW) ? Blocks.AIR.defaultBlockState() : Blocks.WATER.defaultBlockState());
            } else if (t % 4 == 0 && c.level().getRandom().nextFloat() < 0.5f) {
                BlockPos fire = pos.relative(hit.getDirection());
                if (c.level().isEmptyBlock(fire) && BaseFireBlock.canBePlacedAt(c.level(), fire, hit.getDirection())
                        && state.ignitedByLava()) {
                    c.level().setBlockAndUpdate(fire, BaseFireBlock.getState(c.level(), fire));
                }
            }
        }
    };

    /** A clap hard enough to be a weapon: a cone of compressed air. */
    public static final Ability THUNDERCLAP = new Ability("thunderclap", 100, 18) {
        @Override public boolean whileHolding() { return false; }
        @Override public int maxTicks() { return 16; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "thunderclap");
            c.level().playSound(null, c.player().blockPosition(), ModRegistry.S_WHOOSH.get(), c.player().getSoundSource(), 0.8f, 0.7f);
        }

        @Override
        public void tick(Context c, int t) {
            if (t != CLAP_CONTACT) return;
            var player = c.player();
            Vec3 look = player.getLookAngle();
            Vec3 from = player.getEyePosition().add(look.scale(0.9)).add(0, -0.35, 0);
            Net.fx(c.level(), Fx.THUNDERCLAP, from, look, 1, player);
            c.level().playSound(null, player.blockPosition(), ModRegistry.S_CLAP.get(), player.getSoundSource(), 2.2f, 1);
            double range = 15;
            for (Entity e : c.level().getEntities(player, new AABB(from, from.add(look.scale(range))).inflate(6), e -> !e.isSpectator())) {
                Vec3 to = e.getBoundingBox().getCenter().subtract(from);
                double d = to.length();
                if (d > range || d > 1.5 && to.normalize().dot(look) < 0.72) continue;
                double falloff = 1 - d / range * 0.6;
                Vec3 push = to.normalize().lerp(look, 0.6).add(0, 0.28, 0).scale(2.6 * falloff);
                if (e instanceof LivingEntity target) {
                    if (!Combat.canHarm(player, target)) continue;
                    target.hurtServer((net.minecraft.server.level.ServerLevel) target.level(), Combat.source(player, Combat.IMPACT), AscendantConfig.damage((float) (10 * falloff)));
                    Combat.launch(player, target, push);
                } else {
                    Combat.shove(e, push);
                }
            }
            if (AscendantConfig.BLOCK_DAMAGE.get()) {
                // Only fragile things in the cone give way: glass, leaves, plants.
                for (double d = 1.5; d < 11; d += 1.5) Destruction.sphere(c.level(), player, from.add(look.scale(d)), 0.6 + d * 0.3, 0.35f, 0.1f);
            }
        }
    };

    /** Hold to wind up, release to lunge. A full charge hits like a falling star. */
    public static final Ability METEOR_PUNCH = new Ability("meteor_punch", 120, 15) {
        @Override public boolean whileHolding() { return false; }
        @Override public int maxTicks() { return 100; }
        @Override public int minTicks() { return 8; }
        @Override public boolean sustained() { return true; }
        @Override public boolean clicks(boolean right) { return true; }

        /** Lets it go another way: left goes up through the jaw, right goes down through the floor. */
        @Override
        public void click(Context c, int t, boolean right) {
            c.data().variant = right ? 2 : 1;
            c.data().releaseQueued = true;
        }

        @Override
        public void start(Context c) {
            c.level().playSound(null, c.player().blockPosition(), ModRegistry.S_CHARGE.get(), c.player().getSoundSource(), 0.9f, 1);
        }

        @Override
        public void end(Context c, int t) {
            var player = c.player();
            float charge = Math.min(1, t / (float) METEOR_FULL);
            int variant = c.data().variant;
            Net.anim(player, variant == 1 ? "punch_finisher" : variant == 2 ? "hammer" : "meteor_release");
            c.level().playSound(null, player.blockPosition(), ModRegistry.S_WHOOSH.get(), player.getSoundSource(), 1.2f, 0.6f);
            c.data().punchLock = 14;
            c.data().schedule(METEOR_CONTACT, () -> {
                if (variant == 1) uppercut(c, charge);
                else if (variant == 2) quake(c, charge);
                else strike(c, charge);
            });
        }

        /** Straight up, and within reach of a second helping: fly after them to catch them. */
        private void uppercut(Context c, float charge) {
            var player = c.player();
            if (!player.isAlive()) return;
            Vec3 look = player.getLookAngle(), flat = new Vec3(look.x, 0, look.z).normalize();
            HitResult hit = Combat.ray(player, player.getEyePosition(), look, 5, 0.7, e -> Combat.canHarm(player, e));
            Vec3 at = hit instanceof EntityHitResult ? hit.getLocation() : player.getEyePosition().add(flat.scale(1.3));
            if (hit instanceof EntityHitResult eh && eh.getEntity() instanceof LivingEntity target) {
                target.setInvulnerableTime(0);
                target.hurtServer((net.minecraft.server.level.ServerLevel) target.level(), Combat.source(player, Combat.IMPACT), AscendantConfig.damage(12 + 22 * charge));
                Combat.launch(player, target, flat.scale(0.25).add(0, 1.4 + 1.8 * charge, 0));
                if (Grab.grabbable(player, target)) Grab.track(player, c.data(), target);
            }
            Net.fx(c.level(), Fx.METEOR_IMPACT, at, new Vec3(0, 1, 0), 0.3f + 0.5f * charge, player);
            c.level().playSound(null, at.x, at.y, at.z, ModRegistry.S_PUNCH_HEAVY.get(), player.getSoundSource(), 1.4f + charge, 1.15f - 0.2f * charge);
        }

        /** Both fists into the floor. In the air, into whoever is in front, who then finds the floor. */
        private void quake(Context c, float charge) {
            var player = c.player();
            if (!player.isAlive()) return;
            Vec3 look = player.getLookAngle(), flat = new Vec3(look.x, 0, look.z).normalize();
            if (Combat.ray(player, player.getEyePosition(), look, 5, 0.8, e -> Combat.canHarm(player, e)) instanceof EntityHitResult eh && eh.getEntity() instanceof LivingEntity target && !target.onGround()) {
                target.setInvulnerableTime(0);
                target.hurtServer((net.minecraft.server.level.ServerLevel) target.level(), Combat.source(player, Combat.IMPACT), AscendantConfig.damage(12 + 22 * charge));
                Combat.spike(player, target, flat.scale(0.4).add(0, -2.2 - 1.2 * charge, 0));
                Net.fx(c.level(), Fx.METEOR_IMPACT, eh.getLocation(), new Vec3(0, -1, 0), 0.3f + 0.4f * charge, player);
            }
            Vec3 from = player.getEyePosition().add(flat.scale(1.4));
            BlockHitResult floor = Combat.clip(player, from, from.add(0, -4, 0));
            c.level().playSound(null, player.blockPosition(), ModRegistry.S_PUNCH_HEAVY.get(), player.getSoundSource(), 1.4f + charge, 0.8f);
            if (floor.getType() != HitResult.Type.BLOCK) return;
            Vec3 at = floor.getLocation();
            Combat.shockwave(player, at, 4.5 + 6 * charge, 6 + 10 * charge, 0.9 + 0.7 * charge);
            Destruction.sphere(c.level(), player, at.subtract(0, 0.4, 0), 1.2 + 1.8 * charge, 12, 0.35f);
            Net.fx(c.level(), Fx.METEOR_IMPACT, at, new Vec3(0, 1, 0), 0.5f + charge, player);
            c.level().playSound(null, at.x, at.y, at.z, ModRegistry.S_LANDING.get(), player.getSoundSource(), 1.6f, 0.9f);
        }

        private void strike(Context c, float charge) {
            var player = c.player();
            if (!player.isAlive()) return;
            Vec3 look = player.getLookAngle();
            HitResult hit = Combat.ray(player, player.getEyePosition(), look, 5.5, 0.6, e -> Combat.canHarm(player, e));
            Vec3 at = hit.getLocation();
            float power = 0.5f + charge;
            boolean air = hit.getType() == HitResult.Type.MISS;
            if (hit instanceof EntityHitResult eh && eh.getEntity() instanceof LivingEntity target) {
                target.setInvulnerableTime(0);
                target.hurtServer((net.minecraft.server.level.ServerLevel) target.level(), Combat.source(player, Combat.IMPACT), AscendantConfig.damage(14 + 26 * charge));
                Combat.launch(player, target, look.scale(1.6 + 2.6 * charge).add(0, 0.35, 0));
            }
            Combat.shockwave(player, at, 2.5 + 4.5 * charge, 6 + 10 * charge, 0.8 + charge);
            Vec3 normal = hit instanceof BlockHitResult bh && !air ? Vec3.atLowerCornerOf(bh.getDirection().getUnitVec3i()) : look.scale(-1);
            if (!air) Destruction.sphere(c.level(), player, at.subtract(normal.scale(0.4)), 1 + 2.4 * charge, 12, 0.35f);
            Net.fx(c.level(), Fx.METEOR_IMPACT, at, air || !(hit instanceof BlockHitResult) ? look.scale(-1) : normal, power, player);
            c.level().playSound(null, at.x, at.y, at.z, ModRegistry.S_PUNCH_HEAVY.get(), player.getSoundSource(), 1.4f + charge, 1.05f - 0.25f * charge);
            if (charge > 0.8f) c.level().playSound(null, at.x, at.y, at.z, ModRegistry.S_CLAP.get(), player.getSoundSource(), 1.4f, 0.8f);
        }
    };

    /**
     * Seize whoever is in reach; press again to let go. Nobody in reach while flying: the next body flown into is taken.
     * With someone in hand the mouse is theirs: left throws, right hits.
     */
    public static final Ability GRAB = new Ability("grab", 12, 0) {
        @Override public boolean isToggledOn(HeroData data) { return data.held != null || data.seeking; }

        @Override
        public void start(Context c) {
            HeroData d = c.data();
            if (d.held != null) Grab.drop(c.player(), d);
            else if (d.seeking) d.seeking = false;
            else if (!Grab.attempt(c.player(), d)) {
                if (d.flight.airborne()) {
                    d.seeking = true;
                    c.level().playSound(null, c.player().blockPosition(), ModRegistry.S_WHOOSH.get(), c.player().getSoundSource(), 0.5f, 1.5f);
                } else Grab.miss(c.player());
            }
        }
    };

    private ParagonAbilities() {}
}

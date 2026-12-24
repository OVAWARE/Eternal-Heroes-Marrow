package dev.ascendant.hero.knight;

import dev.ascendant.core.Ability;
import dev.ascendant.core.AscendantConfig;
import dev.ascendant.core.Combat;
import dev.ascendant.core.Destruction;
import dev.ascendant.core.Fx;
import dev.ascendant.core.HeroData;
import dev.ascendant.core.ModRegistry;
import dev.ascendant.entity.GripEntity;
import dev.ascendant.entity.RoaringEntity;
import dev.ascendant.entity.ShardShot;
import dev.ascendant.entity.StarEntity;
import dev.ascendant.entity.SwordRing;
import dev.ascendant.entity.TunnelEntity;
import dev.ascendant.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The Roaring Knight: a shape cut out of the picture, and everything it does is another cut. */
public final class KnightAbilities {
    public static final int TUNNEL_CAST = 12, ROAR_OPEN = 28, ROAR_END = ROAR_OPEN + RoaringEntity.CUT + 14;
    public static final double GRIP_RANGE = 28, FOUNTAIN = 9, BOX_RANGE = 30, BOX_HALF = 11;
    /** How many things can be held at once. */
    public static final int GRIP_MOST = 6;
    /** Turns before the split comes back round to level, and how far it leans to begin with. */
    public static final int TURNS = 4;
    /** Ticks of a dodge that nothing can touch, and until the next. */
    public static final int DODGE = 9, DODGE_AGAIN = 20;

    private static void sound(Ability.Context c, SoundEvent s, float volume, float pitch) {
        c.level().playSound(null, c.player().blockPosition(), s, c.player().getSoundSource(), volume, pitch);
    }

    private static LivingEntity target(ServerPlayer p, double range) {
        if (p.level().getEntity(HeroData.get(p).lockTarget) instanceof LivingEntity l && l.isAlive() && l.distanceTo(p) < range + 10) return l;
        HitResult hit = Combat.ray(p, p.getEyePosition(), p.getLookAngle(), range, 1.4, e -> e instanceof LivingEntity && Combat.canHarm(p, e));
        return hit instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity l ? l : null;
    }

    public static float roll(int turns) { return 0.30f + turns * (float) Math.PI / TURNS; }

    /** Rolls into a ball and is somewhere else. */
    public static void dodge(ServerPlayer p, HeroData d) {
        if (d.dodge != 0) return;
        d.dodge = DODGE;
        Net.anim(p, "kn_dodge");
        p.level().playSound(null, p.blockPosition(), ModRegistry.S_KNIGHT_DODGE.get(), p.getSoundSource(), 1, 0.95f + p.getRandom().nextFloat() * 0.1f);
    }

    /** Swords around whoever you are looking at. */
    public static final Ability SWORDS = new Ability("tracking_swords", 70, 14) {
        @Override public Ability fuse(Ability other) { return other == BOX ? TUNNEL : null; }
        @Override public int maxTicks() { return SwordRing.HOLD; }
        @Override public int minTicks() { return 8; }
        @Override public boolean sustained() { return true; }
        @Override public boolean clicks(boolean right) { return true; }

        @Override
        public void start(Context c) {
            // Held back a moment, in case this is the first half of something else.
            c.data().summoned = null;
        }

        private SwordRing ring(Context c) { return c.data().summoned instanceof SwordRing r && !r.isRemoved() ? r : null; }

        private void spawn(Context c) {
            ServerPlayer p = c.player();
            LivingEntity e = target(p, 40);
            SwordRing r = new SwordRing(ModRegistry.SWORDS.get(), c.level());
            r.setOwner(p);
            if (e != null) {
                r.follow(e);
                r.setPos(e.getBoundingBox().getCenter());
            } else {
                Vec3 eye = p.getEyePosition();
                r.setPos(eye.lerp(Combat.clip(p, eye, eye.add(p.getLookAngle().scale(12))).getLocation(), 0.9));
            }
            c.level().addFreshEntity(r);
            c.data().summoned = r;
            c.level().playSound(null, r.blockPosition(), ModRegistry.S_SWORD_RING.get(), p.getSoundSource(), 1.4f, 1);
        }

        @Override
        public void tick(Context c, int t) {
            if (t == 3) spawn(c);
            SwordRing r = ring(c);
            if (r != null) r.tighten(c.data().mouse[1]);
        }

        @Override
        public void click(Context c, int t, boolean right) {
            SwordRing r = ring(c);
            if (right || r == null || r.fired()) return;
            Net.anim(c.player(), "kn_command");
            r.fire();
        }

        @Override
        public void end(Context c, int t) {
            SwordRing r = ring(c);
            c.data().summoned = null;
            if (r == null || r.fired()) return;
            Net.anim(c.player(), "kn_command");
            r.fire();
        }
    };

    /** One line, drawn through whatever is in front, and the two halves pushed apart. */
    public static final Ability BOX = new Ability("box_splitter", 100, 20) {
        @Override public Ability fuse(Ability other) { return other == SWORDS ? TUNNEL : null; }
        @Override public int maxTicks() { return 80; }
        @Override public int minTicks() { return 9; }
        @Override public boolean sustained() { return true; }
        @Override public boolean clicks(boolean right) { return true; }

        @Override
        public void start(Context c) {
            c.data().chain = 0;
            c.data().focused = false;
            c.data().dirty = true;
            sound(c, ModRegistry.S_SPLIT_AIM.get(), 1, 1);
        }

        /** Left adds a second line across the first. Right turns them. */
        @Override
        public void click(Context c, int t, boolean right) {
            if (right) c.data().chain = (c.data().chain + 1) % TURNS;
            else c.data().focused = !c.data().focused;
            c.data().dirty = true;
            sound(c, ModRegistry.S_SWORD_LOCK.get(), 0.6f, right ? 1.6f : 1.3f);
        }

        @Override
        public void end(Context c, int t) {
            HeroData d = c.data();
            ServerPlayer p = c.player();
            int turns = d.chain;
            boolean cross = d.focused;
            d.chain = 0;
            d.focused = false;
            d.dirty = true;
            Net.anim(p, "kn_split");
            sound(c, ModRegistry.S_SPLIT_CUT.get(), 2.4f, cross ? 0.88f : 1);
            Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
            Net.fx(c.level(), Fx.BOX_CUT, eye, look, 1, p, turns | (cross ? 8 : 0));
            cut(c, eye, look, roll(turns));
            if (cross) cut(c, eye, look, roll(turns) + (float) Math.PI / 2);
        }

        private void cut(Context c, Vec3 eye, Vec3 look, float roll) {
            ServerPlayer p = c.player();
            ServerLevel level = c.level();
            Vec3[] f = frame(look, roll);
            double reach = Math.min(BOX_RANGE, Combat.clip(p, eye, eye.add(look.scale(BOX_RANGE))).getLocation().distanceTo(eye) + 5);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, eye.add(look.scale(reach))).inflate(BOX_HALF), e -> Combat.canHarm(p, e))) {
                Vec3 rel = e.getBoundingBox().getCenter().subtract(eye);
                double along = rel.dot(look), a = Math.abs(rel.dot(f[0])), b = rel.dot(f[1]);
                if (along < 0 || along > reach + e.getBbWidth() || a > Math.min(BOX_HALF, 2 + along) || Math.abs(b) > Math.max(e.getBbWidth(), e.getBbHeight()) * 0.5 + 0.7) continue;
                e.setInvulnerableTime(0);
                e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(p, Combat.SWORD), AscendantConfig.damage(17));
                Net.fx(level, Fx.SWORD_HIT, e.getBoundingBox().getCenter(), f[0], 1.6f, p);
                Combat.launch(p, e, f[1].scale(b < 0 ? -1.15 : 1.15).add(look.scale(0.25)).add(0, 0.22, 0));
            }
            java.util.Set<BlockPos> seen = new java.util.HashSet<>();
            int budget = 280;
            for (double s = 2; s < reach && budget > 0; s += 0.7) {
                double half = Math.min(BOX_HALF, 1 + s * 0.55);
                for (double a = -half; a <= half; a += 0.7) {
                    BlockPos pos = BlockPos.containing(eye.add(look.scale(s)).add(f[0].scale(a)));
                    if (seen.add(pos) && !level.getBlockState(pos).isAir() && Destruction.cut(level, p, pos, 3, 0) >= 0) budget--;
                }
            }
            // What the picture was held together with.
            for (int i = 0; i < 10; i++) {
                double s = 4 + i * 1.7, side = i % 2 == 0 ? 1 : -1;
                if (s > reach) break;
                Vec3 from = eye.add(look.scale(s)).add(f[0].scale((level.getRandom().nextDouble() - 0.5) * Math.min(BOX_HALF, s)));
                ShardShot.fire(p, from, f[1].scale(side * 0.7).add(look.scale(0.35)).add(f[0].scale((level.getRandom().nextDouble() - 0.5) * 0.5)), false);
            }
        }
    };

    /** Along the cut, and across it. */
    public static Vec3[] frame(Vec3 look, float roll) {
        Vec3 side = look.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(look);
        double c = Math.cos(roll), s = Math.sin(roll);
        return new Vec3[]{side.scale(c).add(up.scale(s)), up.scale(c).subtract(side.scale(s))};
    }

    /** Both hands: a corridor, for as long as it lasts. */
    public static final Ability TUNNEL = new Ability("sword_tunnel", 320, 38) {
        @Override public int maxTicks() { return 26; }
        @Override public boolean roots() { return true; }
        @Override public boolean whileHolding() { return false; }
        @Override public boolean fusedFrom(Ability part) { return part == SWORDS || part == BOX; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "kn_tunnel");
            if (c.data().summoned instanceof SwordRing r) r.discard();
        }

        @Override
        public void tick(Context c, int t) {
            if (t != TUNNEL_CAST) return;
            ServerPlayer p = c.player();
            LivingEntity e = target(p, 26);
            Vec3 from = p.position().add(0, 1.1, 0), dir = e == null ? p.getLookAngle() : e.getBoundingBox().getCenter().subtract(from).normalize();
            dir = new Vec3(dir.x, Math.max(-0.45, Math.min(0.45, dir.y)), dir.z).normalize();
            TunnelEntity w = new TunnelEntity(ModRegistry.TUNNEL.get(), c.level());
            w.setOwner(p);
            w.aim(dir);
            // Start close enough behind whoever it is for that there are rows on both sides of them.
            double back = e == null ? 2 : Math.max(2, e.distanceTo(p) - TunnelEntity.ROWS * TunnelEntity.SPACING * 0.5);
            w.setPos(from.add(dir.scale(back)));
            c.level().addFreshEntity(w);
            sound(c, ModRegistry.S_TUNNEL_OPEN.get(), 2, 1);
        }
    };

    private static java.util.List<StarEntity> stars(Ability.Context c) {
        return c.level().getEntitiesOfClass(StarEntity.class, c.player().getBoundingBox().inflate(50), s -> s.owner() == c.player());
    }

    /** Stars. */
    public static final Ability STARS = new Ability("stars", 110, 20) {
        @Override public int maxTicks() { return StarEntity.BURST + 6; }
        @Override public int minTicks() { return 10; }
        @Override public boolean sustained() { return true; }
        @Override public boolean clicks(boolean right) { return true; }
        @Override public Ability fuse(Ability other) { return other == GRIP ? GRIP : null; }
        @Override public void start(Context c) { Net.anim(c.player(), "kn_stars"); }

        @Override
        public void tick(Context c, int t) {
            ServerPlayer p = c.player();
            if (t == 5) {
                Vec3 look = p.getLookAngle(), side = frame(look, 0)[0], up = frame(look, 0)[1];
                for (int i = 0; i < 5; i++) {
                    double a = (i - 2) * 0.36, lift = i % 2 == 0 ? 0.10 : 0.30;
                    StarEntity s = new StarEntity(ModRegistry.STAR.get(), c.level());
                    s.setOwner(p);
                    s.setPos(p.getEyePosition().add(look.scale(1.2)).add(0, -0.2, 0));
                    s.send(look.scale(Math.cos(a)).add(side.scale(Math.sin(a))).add(up.scale(lift - 0.08)).normalize().scale(1.15 + 0.12 * (i % 3)));
                    c.level().addFreshEntity(s);
                }
                sound(c, ModRegistry.S_STAR_CAST.get(), 1.5f, 1);
            }
            if (t > 12 && c.data().mouse[1]) {
                HitResult hit = Combat.ray(p, p.getEyePosition(), p.getLookAngle(), 26, 0.6, e -> e instanceof LivingEntity && Combat.canHarm(p, e));
                for (StarEntity s : stars(c)) s.steer(hit.getLocation());
            }
        }

        /** Left: now. Right, held: over there. */
        @Override
        public void click(Context c, int t, boolean right) {
            if (right || t < 8) return;
            int i = 0;
            for (StarEntity s : stars(c)) s.hurry(i++ * 2);
            Net.anim(c.player(), "kn_command");
        }
    };

    /** Everything {@code p} has hold of. */
    public static java.util.List<GripEntity> grips(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player p) {
        return level.getEntitiesOfClass(GripEntity.class, p.getBoundingBox().inflate(60), g -> g.ownerId() == p.getId() && !g.isRemoved());
    }

    /** Picks things up without touching them. With the stars' key held as well, the hand closes. */
    public static final Ability GRIP = new Ability("telekinesis", 30, 6) {
        @Override public int maxTicks() { return 600; }
        @Override public int minTicks() { return 3; }
        @Override public boolean sustained() { return true; }
        @Override public float drain() { return 0.12f; }
        @Override public boolean clicks(boolean right) { return true; }
        @Override public int alongside() { return 2; }
        @Override public int cooldownAfter(HeroData d, int ticks) { return d.variant == 1 ? 130 : cooldown(); }

        private boolean hostile(HeroData d) { return d.pressed[d.hero().slotOf(STARS)]; }

        @Override
        public void start(Context c) {
            sound(c, ModRegistry.S_BEAM_START.get(), 1, 1);
            // Came here by way of the stars: they were only the other hand getting ready.
            if (hostile(c.data())) for (StarEntity s : stars(c)) if (s.tickCount < 12) s.discard();
        }

        @Override
        public void tick(Context c, int t) {
            HeroData d = c.data();
            ServerPlayer p = c.player();
            boolean hostile = hostile(d);
            if (hostile != d.focused) {
                d.focused = hostile;
                d.dirty = true;
                sound(c, hostile ? ModRegistry.S_BEAM_THROW.get() : ModRegistry.S_BEAM_START.get(), 1, hostile ? 0.7f : 1.2f);
            }
            if (hostile) {
                d.variant = 1;
                if (!p.isCreative() && !AscendantConfig.FREE_CASTING.get()) d.energy -= 0.45f;
            }
            int flow = d.mouse[0] ? 1 : d.mouse[1] ? -1 : 0;
            java.util.List<GripEntity> mine = grips(c.level(), p);
            if (!mine.isEmpty()) {
                // No use reaching further than the thing has got; it would only have to come all the way back.
                double far = 0;
                for (GripEntity g : mine) far = Math.max(far, g.position().distanceTo(p.getEyePosition()));
                d.reach = Math.clamp(d.reach + flow * (hostile ? 1.1 : 0.8), 2.6, Math.max(3, Math.min(GRIP_RANGE, far + 4)));
            }
            for (GripEntity g : mine) g.steer(hostile, flow);
            if (mine.size() < GRIP_MOST) take(c, mine, hostile, flow);
        }

        /** The first is whatever is being looked at. After that, whatever the view passes over joins it. */
        private void take(Context c, java.util.List<GripEntity> mine, boolean hostile, int flow) {
            ServerPlayer p = c.player();
            HeroData d = c.data();
            java.util.Set<Entity> had = new java.util.HashSet<>();
            for (GripEntity g : mine) had.add(g.target());
            Entity e = mine.isEmpty() ? p.level().getEntity(d.lockTarget) : null;
            if (e == null || !liftable(p, e) || e.distanceTo(p) > GRIP_RANGE || !p.hasLineOfSight(e)) {
                HitResult hit = Combat.ray(p, p.getEyePosition(), p.getLookAngle(), mine.isEmpty() ? GRIP_RANGE : d.reach + 4, mine.isEmpty() ? 0.7 : 0.35, x -> !had.contains(x) && liftable(p, x));
                e = hit instanceof EntityHitResult r ? r.getEntity() : null;
            }
            if (e == null) return;
            Vec3 at = e.getBoundingBox().getCenter(), eye = p.getEyePosition();
            if (mine.isEmpty()) d.reach = Math.clamp(at.distanceTo(eye), 3, GRIP_RANGE);
            GripEntity g = new GripEntity(ModRegistry.GRIP.get(), c.level());
            g.take(p, e, mine.isEmpty() ? Vec3.ZERO : at.subtract(eye.add(p.getLookAngle().scale(d.reach))));
            g.steer(hostile, flow);
            c.level().addFreshEntity(g);
            c.level().playSound(null, e.blockPosition(), ModRegistry.S_SWORD_LOCK.get(), p.getSoundSource(), 0.8f, 1.5f);
        }

        private boolean liftable(ServerPlayer p, Entity e) {
            if (e == p || !e.isAlive() || e.isSpectator() || e.getRootVehicle() == p.getRootVehicle() || e instanceof dev.ascendant.entity.PowerEntity) return false;
            if (e instanceof net.minecraft.world.entity.player.Player) return Combat.canHarm(p, e);
            return e instanceof LivingEntity || e instanceof net.minecraft.world.entity.vehicle.VehicleEntity || e instanceof net.minecraft.world.entity.item.ItemEntity
                    || e instanceof net.minecraft.world.entity.item.PrimedTnt || e instanceof net.minecraft.world.entity.item.FallingBlockEntity || e instanceof net.minecraft.world.entity.projectile.Projectile;
        }

        /** The buttons work held down; the click itself is only the jolt at the start. */
        @Override
        public void click(Context c, int t, boolean right) {
            java.util.List<GripEntity> mine = grips(c.level(), c.player());
            if (mine.isEmpty()) return;
            c.data().reach = Math.clamp(c.data().reach + (right ? -1.5 : 1.5), 2.6, GRIP_RANGE);
            Vec3 way = c.player().getLookAngle().scale(right ? -1 : 1);
            for (GripEntity g : mine) Net.fx(c.level(), Fx.GRIP_JOLT, g.position(), way, g.size(), c.player(), c.data().focused ? 1 : 0);
            sound(c, right ? ModRegistry.S_BEAM_START.get() : ModRegistry.S_BEAM_THROW.get(), 0.8f, right ? 0.8f : 1.2f);
        }

        @Override
        public void end(Context c, int t) {
            for (GripEntity g : grips(c.level(), c.player())) g.release();
        }
    };

    /** Where the ground gives way: ahead, as far as there is room, on whatever floor there is. */
    private static Vec3 spring(ServerPlayer p) {
        Vec3 from = p.position().add(0, 1.3, 0), ahead = Vec3.directionFromRotation(0, p.getYRot());
        Vec3 to = from.add(ahead.scale(Math.max(2.5, Combat.clip(p, from, from.add(ahead.scale(FOUNTAIN))).getLocation().distanceTo(from) - 1)));
        HitResult floor = Combat.clip(p, to, to.add(0, -16, 0));
        return floor.getType() == HitResult.Type.MISS ? to : floor.getLocation().add(0, 1.3, 0);
    }

    /** The Roaring: the blade goes into the ground, and what is under the ground comes out. */
    public static final Ability ROARING = new Ability("the_roaring", 1100, 65) {
        @Override public int maxTicks() { return ROAR_END; }
        @Override public boolean roots() { return true; }
        @Override public boolean whileHolding() { return false; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "the_roaring");
            sound(c, ModRegistry.S_ROAR_CAST.get(), 2.4f, 1);
        }

        @Override
        public void tick(Context c, int t) {
            if (t != ROAR_OPEN) return;
            RoaringEntity e = new RoaringEntity(ModRegistry.ROARING.get(), c.level());
            e.setOwner(c.player());
            e.setPos(spring(c.player()));
            e.setYRot(c.player().getYRot());
            c.level().addFreshEntity(e);
            Net.fx(c.level(), Fx.ROAR_OPEN, e.position(), e.position().subtract(c.player().position()).multiply(1, 0, 1), 1, c.player());
            sound(c, ModRegistry.S_ROAR.get(), 6, 1);
        }
    };

    private KnightAbilities() {}
}

package dev.ascendant.hero.malevolent;

import dev.ascendant.core.*;
import dev.ascendant.entity.FugaArrow;
import dev.ascendant.entity.ShrineEntity;
import dev.ascendant.entity.SlashEntity;
import dev.ascendant.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The King of Curses: two techniques, both of them knives, and a third nobody lives to describe. */
public final class MalevolentAbilities {
    public static final int CLEAVE_HIT = 4, FUGA_FULL = 30, WORLD_FIRE = 34, SHRINE_OPEN = 34;
    public static final double WEB = 9;

    private static void sound(Ability.Context c, SoundEvent s, float volume, float pitch) {
        c.level().playSound(null, c.player().blockPosition(), s, c.player().getSoundSource(), volume, pitch);
    }

    private static boolean free(ServerPlayer p) { return p.isCreative() || AscendantConfig.FREE_CASTING.get(); }

    private static void slash(Ability.Context c, int kind, float roll, float width, float damage, float edge, double speed) {
        SlashEntity e = new SlashEntity(ModRegistry.SLASH.get(), c.level());
        e.setOwner(c.player());
        e.shape(kind, roll, width, damage, edge);
        Vec3 look = c.player().getLookAngle();
        e.setDeltaMovement(look.scale(speed));
        e.setPos(c.player().getEyePosition().add(look.scale(0.9)).add(0, -0.15, 0));
        c.level().addFreshEntity(e);
    }

    /** Cuts thrown from a distance, as many as he can be bothered to flick. */
    public static final Ability DISMANTLE = new Ability("dismantle", 30, 6) {
        @Override public Ability fuse(Ability other) { return other == CLEAVE ? WORLD_SLASH : null; }
        @Override public int maxTicks() { return 160; }
        @Override public int minTicks() { return 3; }
        @Override public boolean sustained() { return true; }
        @Override public boolean clicks(boolean right) { return true; }

        @Override
        public void start(Context c) {
            c.data().stepCount = 0;
            c.data().chainWindow = 0;
        }

        /** Left: one after another for as long as it's down. Right: a whole mesh of them. */
        @Override
        public void click(Context c, int t, boolean right) {
            if (c.data().chainWindow > 0) return;
            if (right) mesh(c);
            else flick(c);
        }

        @Override
        public void tick(Context c, int t) {
            if (c.data().chainWindow > 0) c.data().chainWindow--;
            else if (c.data().mouse[0]) flick(c);
        }

        private boolean pay(Context c, float cost) {
            if (free(c.player())) return true;
            if (c.data().energy < cost) return false;
            c.data().energy -= cost;
            return true;
        }

        private void flick(Context c) {
            if (!pay(c, 2.6f)) return;
            int n = c.data().stepCount++;
            c.data().chainWindow = 3;
            float roll = (n % 2 == 0 ? 0.55f : -0.55f) + (c.level().getRandom().nextFloat() - 0.5f) * 0.9f;
            slash(c, SlashEntity.LINE, roll, 3.4f, 5, 14, 3.1);
            Net.anim(c.player(), n % 2 == 0 ? "mal_flick" : "mal_flick_l");
            sound(c, ModRegistry.S_DISMANTLE.get(), 0.9f, 1.1f + c.level().getRandom().nextFloat() * 0.25f);
        }

        private void mesh(Context c) {
            if (!pay(c, 14)) return;
            c.data().stepCount++;
            c.data().chainWindow = 16;
            Net.anim(c.player(), "mal_mesh");
            c.data().schedule(3, () -> {
                slash(c, SlashEntity.GRID, 0.35f, 7.5f, 14, 90, 2.5);
                sound(c, ModRegistry.S_DISMANTLE.get(), 1.4f, 0.75f);
            });
        }

        /** Let go without having used it, it's one big one. */
        @Override
        public void end(Context c, int t) {
            if (c.data().stepCount > 0) return;
            Net.anim(c.player(), "mal_wide");
            slash(c, SlashEntity.LINE, 0.12f, 7, 12, 60, 2.9);
            sound(c, ModRegistry.S_DISMANTLE.get(), 1.3f, 0.85f);
        }
    };

    /** By touch. It measures whatever it is cutting and cuts exactly that much. */
    public static final Ability CLEAVE = new Ability("cleave", 110, 18) {
        @Override public Ability fuse(Ability other) { return other == DISMANTLE ? WORLD_SLASH : null; }
        @Override public int maxTicks() { return 13; }

        @Override
        public void start(Context c) {
            boolean down = aim(c.player()) == null;
            c.data().variant = down ? 1 : 0;
            Net.anim(c.player(), down ? "mal_web" : "mal_cleave");
        }

        private LivingEntity aim(ServerPlayer p) {
            HitResult hit = Combat.ray(p, p.getEyePosition(), p.getLookAngle(), 5, 0.6, e -> e instanceof LivingEntity && Combat.canHarm(p, e));
            return hit instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity l ? l : null;
        }

        @Override
        public void tick(Context c, int t) {
            if (t != CLEAVE_HIT) return;
            ServerPlayer p = c.player();
            LivingEntity e = aim(p);
            if (e != null) {
                e.setInvulnerableTime(0);
                Vec3 mid = e.getBoundingBox().getCenter(), look = p.getLookAngle();
                boolean cut = e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(p, Combat.SLASH), AscendantConfig.damage(9 + Math.min(55, e.getMaxHealth() * 0.24f)));
                Net.fx(c.level(), Fx.CLEAVE, mid, look, Math.max(e.getBbWidth(), e.getBbHeight()), p, e.getId());
                sound(c, ModRegistry.S_CLEAVE.get(), 1.6f, 1);
                if (cut) Combat.launch(p, e, look.scale(0.9).add(0, 0.35, 0));
            } else web(c);
        }

        private void web(Context c) {
            ServerPlayer p = c.player();
            Vec3 eye = p.getEyePosition();
            var hit = Combat.clip(p, eye, eye.add(p.getLookAngle().scale(4.5)));
            if (hit.getType() == HitResult.Type.MISS) hit = Combat.clip(p, eye, eye.add(0, -3.4, 0));
            if (hit.getType() == HitResult.Type.MISS) return;
            ServerLevel level = c.level();
            Vec3 at = hit.getLocation(), n = Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i());
            Vec3 u = Math.abs(n.y) > 0.5 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0), w = n.cross(u);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(WEB), e -> Combat.canHarm(p, e))) {
                Vec3 to = e.position().add(0, 0.3, 0).subtract(at);
                double off = to.dot(n), flat = to.subtract(n.scale(off)).length();
                if (off < -1.5 || off > 3 || flat > WEB) continue;
                e.setInvulnerableTime(0);
                e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(p, Combat.SLASH), AscendantConfig.damage((float) (13 * (1 - flat / WEB * 0.5) + Math.min(20, e.getMaxHealth() * 0.08))));
                Combat.launch(p, e, n.scale(0.75).add(to.normalize().scale(0.35)));
            }
            long seed = level.getRandom().nextInt(1000);
            for (int ray = 0; ray < 11; ray++) {
                double a = ray / 11.0 * Math.PI * 2 + seed;
                Vec3 dir = u.scale(Math.cos(a)).add(w.scale(Math.sin(a)));
                double reach = WEB * (0.55 + 0.4 * level.getRandom().nextDouble());
                for (double d = 0.8; d < reach; d += 0.8) Destruction.cut(level, p, BlockPos.containing(at.add(dir.scale(d)).subtract(n.scale(0.4))), 5, 0);
            }
            Destruction.sphere(level, p, at.subtract(n.scale(0.6)), 1.9, 5, 0);
            Net.fx(level, Fx.SPIDERWEB, at, n, (float) WEB, p, (int) seed);
            sound(c, ModRegistry.S_CLEAVE.get(), 1.8f, 0.75f);
        }
    };

    /** Both at once, and what they cut isn't the target but the place it is standing in. */
    public static final Ability WORLD_SLASH = new Ability("world_slash", 520, 48) {
        @Override public int maxTicks() { return 48; }
        @Override public boolean roots() { return true; }
        @Override public boolean sustained() { return true; }
        @Override public boolean whileHolding() { return false; }
        @Override public boolean fusedFrom(Ability part) { return part == DISMANTLE || part == CLEAVE; }
        @Override public boolean canRelease(int t) { return t < WORLD_FIRE - 6; }
        @Override public int cooldownAfter(int t) { return t < WORLD_FIRE ? 30 : cooldown(); }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "world_slash");
            sound(c, ModRegistry.S_WORLD_CAST.get(), 1.6f, 1);
        }

        @Override
        public void tick(Context c, int t) {
            if (t != WORLD_FIRE) return;
            slash(c, SlashEntity.WORLD, 0.16f, 26, 34, 1, 3.2);
            Net.fx(c.level(), Fx.WORLD_CUT, c.player().getEyePosition(), c.player().getLookAngle(), 1, c.player());
            sound(c, ModRegistry.S_WORLD_CUT.get(), 5, 1);
        }

        @Override
        public void end(Context c, int t) {
            if (t >= WORLD_FIRE) return;
            c.data().energy += cost() * 0.7f;
            Net.anim(c.player(), "purple_fizzle");
        }
    };

    /** "Open." */
    public static final Ability FUGA = new Ability("fuga", 170, 26) {
        @Override public int maxTicks() { return 110; }
        @Override public int minTicks() { return 9; }
        @Override public boolean sustained() { return true; }
        @Override public boolean whileHolding() { return false; }
        @Override public void start(Context c) { sound(c, ModRegistry.S_FUGA_DRAW.get(), 1.4f, 1); }

        @Override
        public void end(Context c, int t) {
            ServerPlayer p = c.player();
            float charge = Math.min(1, t / (float) FUGA_FULL);
            FugaArrow e = new FugaArrow(ModRegistry.FUGA.get(), c.level());
            e.setOwner(p);
            e.setCharge(charge);
            Vec3 look = p.getLookAngle();
            e.setPos(p.getEyePosition().add(look.scale(1.4)).add(0, -0.1, 0));
            e.setDeltaMovement(look.scale(2.2 + 1.2 * charge));
            c.level().addFreshEntity(e);
            Net.anim(p, "fuga_loose");
            Net.fx(c.level(), Fx.FUGA_FIRE, e.position(), look, charge, p);
            sound(c, ModRegistry.S_FUGA_LOOSE.get(), 2, 1.1f - 0.2f * charge);
        }
    };

    /** Reverse cursed technique: a negative times a negative. */
    public static final Ability REVERSE = new Ability("reverse_cursed", 140, 10) {
        @Override public int maxTicks() { return 160; }
        @Override public int minTicks() { return 6; }
        @Override public boolean sustained() { return true; }
        @Override public float drain() { return 0.75f; }

        @Override
        public void start(Context c) {
            for (MobEffectInstance e : new java.util.ArrayList<>(c.player().getActiveEffects())) if (e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) c.player().removeEffect(e.getEffect());
            c.player().clearFire();
        }

        @Override
        public void tick(Context c, int t) { if (t % 4 == 3) c.player().heal(1.6f); }
    };

    /** Malevolent Shrine. */
    public static final Ability SHRINE = new Ability("malevolent_shrine", 1000, 60) {
        @Override public int maxTicks() { return 46; }
        @Override public boolean roots() { return true; }
        @Override public boolean opensDomain() { return true; }
        @Override public boolean whileHolding() { return false; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "malevolent_shrine");
            sound(c, ModRegistry.S_SHRINE_CAST.get(), 2, 1);
        }

        @Override
        public void tick(Context c, int t) {
            if (t != SHRINE_OPEN) return;
            ShrineEntity s = new ShrineEntity(ModRegistry.SHRINE.get(), c.level());
            s.setOwner(c.player());
            s.setPos(c.player().position());
            s.setYRot(c.player().getYRot());
            c.level().addFreshEntity(s);
            sound(c, ModRegistry.S_SHRINE_OPEN.get(), 4, 1);
        }
    };

    private MalevolentAbilities() {}
}

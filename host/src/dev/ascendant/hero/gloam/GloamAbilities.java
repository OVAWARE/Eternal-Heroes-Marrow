package dev.ascendant.hero.gloam;

import dev.ascendant.core.*;
import dev.ascendant.entity.*;
import dev.ascendant.hero.flowery.Flowery;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Gloam: a shadow with a great many things in it. */
public final class GloamAbilities {
    public static final int NIGHT_OPEN = 34, SINK_FULL = 5, FUSE = 10;

    private static void sound(Ability.Context c, SoundEvent s, float volume, float pitch) {
        c.level().playSound(null, c.player().blockPosition(), s, c.player().getSoundSource(), volume, pitch);
    }

    private static LivingEntity target(Ability.Context c, double range) { return Flowery.target(c.player(), c.data(), range); }

    /** Two of them, out of the ground either side. Once they are out, the same key points them at somebody. */
    public static final Ability HOUNDS = new Ability("shadow_hounds", 24, 20) {
        @Override public Ability fuse(Ability other) { return other == OWL ? GLOAMWING : null; }
        @Override public int maxTicks() { return 7; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), c.data().pack ? "gl_sic" : "gl_hounds");
        }

        @Override
        public void tick(Context c, int t) {
            // The first moment is left free, in case this is half of something else.
            if (t != 3) return;
            ServerPlayer p = c.player();
            LivingEntity e = target(c, 34);
            if (c.data().pack) {
                c.data().energy = Math.min(c.data().hero().maxEnergy(), c.data().energy + cost());
                if (e != null) for (HoundEntity h : HoundEntity.pack(p)) if (!h.wild()) h.sic(e);
                sound(c, ModRegistry.S_HOUND_HOWL.get(), 0.8f, 1.5f);
                return;
            }
            Vec3 f = Vec3.directionFromRotation(0, p.getYRot()), side = new Vec3(-f.z, 0, f.x);
            for (int i = 0; i < 2; i++) {
                HoundEntity h = HoundEntity.call(p, p.position().add(side.scale(i == 0 ? 1.5 : -1.5)).add(f.scale(1.2)), i, false, HoundEntity.LIFE);
                if (e != null) h.sic(e);
            }
            c.data().pack = true;
            Net.fx(c.level(), Fx.SHADE_CALL, p.position(), f, 1, p);
            sound(c, ModRegistry.S_HOUND_HOWL.get(), 1.2f, 1);
        }
    };

    public static final Ability OWL = new Ability("night_owl", 120, 18) {
        @Override public Ability fuse(Ability other) { return other == HOUNDS ? GLOAMWING : null; }
        @Override public int maxTicks() { return 8; }
        @Override public void start(Context c) { Net.anim(c.player(), "gl_owl"); }

        @Override
        public void tick(Context c, int t) {
            if (t != 4) return;
            OwlEntity.send(c.player(), target(c, 34));
            sound(c, ModRegistry.S_OWL_CRY.get(), 1.2f, 1.05f);
        }
    };

    /** All of them at once, in one skin. */
    public static final Ability GLOAMWING = new Ability("gloamwing", 280, 30) {
        @Override public int maxTicks() { return FUSE + 8; }
        @Override public boolean fusedFrom(Ability part) { return part == HOUNDS || part == OWL; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "gl_wing");
            // They have to be somewhere to be put together.
            if (c.data().pack) for (HoundEntity h : HoundEntity.pack(c.player())) if (!h.wild()) h.dismiss();
            sound(c, ModRegistry.S_SHADE_RISE.get(), 1.4f, 0.6f);
        }

        @Override
        public void tick(Context c, int t) { if (t == FUSE - 6) GloamwingEntity.loose(c.player(), target(c, 34)); }
    };

    /** Down into it. */
    public static final Ability SINK = new Ability("sink", 70, 8) {
        @Override public int maxTicks() { return 110; }
        @Override public int minTicks() { return SINK_FULL + 3; }
        @Override public boolean sustained() { return true; }
        @Override public float drain() { return 0.35f; }
        @Override public boolean whileHolding() { return false; }

        @Override
        public void start(Context c) {
            Net.fx(c.level(), Fx.SHADE_SINK, c.player().position(), new Vec3(0, 1, 0), 1, c.player());
            sound(c, ModRegistry.S_SINK_IN.get(), 1.1f, 1);
        }

        @Override
        public void end(Context c, int t) {
            ServerPlayer p = c.player();
            Vec3 at = p.position(), look = p.getLookAngle();
            for (LivingEntity e : c.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(3, 1.6, 3), e -> Combat.canHarm(p, e))) {
                e.setInvulnerableTime(0);
                e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(p, Combat.SHADOW), AscendantConfig.damage(10));
                if (e.isAlive()) Combat.launch(p, e, e.position().subtract(at).multiply(1, 0, 1).normalize().scale(0.35).add(0, 1.0, 0));
            }
            p.setDeltaMovement(look.x * 0.3, 0.6, look.z * 0.3);
            p.syncVelocity = true;
            Net.anim(p, "gl_rise");
            Net.fx(c.level(), Fx.SHADE_BURST, at, new Vec3(0, 1, 0), 0.9f, p);
            sound(c, ModRegistry.S_SINK_OUT.get(), 1.3f, 1);
        }
    };

    /** Something underneath them. */
    public static final Ability SERPENT = new Ability("serpent", 220, 24) {
        @Override public int maxTicks() { return SerpentEntity.WARN + SerpentEntity.PATIENCE + 20; }
        @Override public boolean clicks(boolean right) { return true; }
        @Override public boolean whileHolding() { return false; }

        private SerpentEntity it(Context c) { return c.data().shade instanceof SerpentEntity s ? s : null; }

        @Override
        public void start(Context c) {
            ServerPlayer p = c.player();
            LivingEntity e = target(c, 26);
            var hit = Combat.clip(p, p.getEyePosition(), p.getEyePosition().add(p.getLookAngle().scale(20)));
            Vec3 spot = hit.getType() == HitResult.Type.MISS ? p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(9)) : hit.getLocation();
            c.data().shade = SerpentEntity.call(p, e, spot);
            Net.anim(p, "gl_serpent");
        }

        @Override
        public void tick(Context c, int t) {
            SerpentEntity s = it(c);
            if (s == null || s.done()) HeroServer.stopAbility(c.player(), c.data(), false);
        }

        /** Left: down. Right: away. */
        @Override
        public void click(Context c, int t, boolean right) {
            SerpentEntity s = it(c);
            if (s == null || !s.holding()) return;
            Net.anim(c.player(), right ? "gl_serpent_hurl" : "gl_serpent_slam");
            if (right) s.hurl();
            else s.slam();
        }

        @Override public void end(Context c, int t) { c.data().shade = null; }
    };

    public static final Ability MOONLESS_NIGHT = new Ability("moonless_night", 1000, 60) {
        @Override public int maxTicks() { return 46; }
        @Override public boolean roots() { return true; }
        @Override public boolean opensDomain() { return true; }
        @Override public boolean whileHolding() { return false; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "moonless_night");
            sound(c, ModRegistry.S_NIGHT_CAST.get(), 2, 1);
        }

        @Override
        public void tick(Context c, int t) {
            if (t != NIGHT_OPEN) return;
            NightEntity n = new NightEntity(ModRegistry.NIGHT.get(), c.level());
            n.setOwner(c.player());
            // In the air it lies on whatever is below.
            n.setPos(ShadeEntity.floor(c.player(), c.player().position(), 0.5, 24));
            n.setYRot(c.player().getYRot());
            c.level().addFreshEntity(n);
            sound(c, ModRegistry.S_NIGHT_OPEN.get(), 4, 1);
        }
    };

    public static final List<Ability> ALL = List.of(HOUNDS, OWL, GLOAMWING, SINK, SERPENT, MOONLESS_NIGHT);

    private GloamAbilities() {}
}

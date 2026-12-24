package dev.ascendant.hero.frisk;

import dev.ascendant.core.*;
import dev.ascendant.entity.TreatEntity;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** FIGHT, ACT, ITEM and MERCY, the way they have always been laid out. */
public final class FriskAbilities {
    public static final int STICK = 0, GLOVE = 1, SHOES = 2, PAN = 3, WEAPONS = 4;
    public static final int PIE = 0, SNOWMAN = 1, BURGER = 2, ITEMS = 3;
    public static final double FIGHT_RANGE = 14;
    /** Ticks into the red slash that the world goes, that it is cut, and that it comes back. */
    public static final int RED_DARK = 14, RED_CUT = 22, RED_BACK = 52, RED_LENGTH = 62;
    /** And into the other one that it begins. */
    public static final int DREAM_AT = 24, DREAM_CAST = 36;
    private static final int[] SWEEP = {16, 14, 12, 19};
    /** How far off the middle still counts as the middle. */
    private static final float[] SWEET = {0.09f, 0.075f, 0.085f, 0.07f};

    /** Where the bar is, 0..1, this many ticks after it set off. It turns round at the ends. */
    public static float bar(int weapon, float t) {
        float k = Math.max(0, t) / SWEEP[Math.floorMod(weapon, WEAPONS)] % 2;
        return k > 1 ? 2 - k : k;
    }

    public static float sweet(int weapon) { return SWEET[Math.floorMod(weapon, WEAPONS)]; }

    private FriskAbilities() {}

    private static boolean free(ServerPlayer p) { return AscendantConfig.FREE_CASTING.get() || p.isCreative(); }
    private static boolean spend(Ability.Context c, float cost) {
        if (free(c.player())) return true;
        if (c.data().energy < cost) return false;
        c.data().energy -= cost;
        return true;
    }

    /** All in the timing. */
    public static final Ability FIGHT = new Ability("fight", 26, 8) {
        @Override public Ability fuse(Ability other) { return other == ACT ? MERCY : null; }
        @Override public int maxTicks() { return 80; }
        @Override public boolean sustained() { return true; }
        @Override public boolean clicks(boolean right) { return right; }

        @Override
        public void start(Context c) {
            c.data().mark = -1;
            Net.anim(c.player(), "fr_ready");
        }

        /** Another weapon, and the bar starts over. */
        @Override
        public void click(Context c, int t, boolean right) {
            HeroData d = c.data();
            d.weapon = (d.weapon + 1) % WEAPONS;
            d.activeTicks = 0;
            d.dirty = true;
            Frisk.sound(c.player(), ModRegistry.S_MENU.get(), 0.6f, 1);
        }

        @Override
        public void end(Context c, int t) {
            HeroData d = c.data();
            ServerPlayer p = c.player();
            // Where they saw it, as long as that is somewhere it can have been.
            int at = d.mark >= 0 && Math.abs(d.mark - t) <= 14 ? d.mark : t;
            float off = Math.abs(bar(d.weapon, at) - 0.5f), aim = Math.clamp(1 - off * 2, 0, 1);
            boolean perfect = off <= SWEET[d.weapon] + 1e-3;
            LivingEntity e = Frisk.target(p, d, FIGHT_RANGE);
            Net.anim(p, d.weapon == GLOVE ? "fr_flurry" : d.weapon == SHOES ? "fr_kick" : d.weapon == PAN ? "fr_pan" : "fr_slash");
            Frisk.sound(p, ModRegistry.S_WHOOSH.get(), 0.8f, perfect ? 0.8f : 1.1f);
            if (e == null) return;
            int weapon = d.weapon;
            d.schedule(4, () -> swing(p, d, e, weapon, aim, perfect));
        }
    };

    private static void swing(ServerPlayer p, HeroData d, LivingEntity e, int weapon, float aim, boolean perfect) {
        if (!Combat.canHarm(p, e) || !d.is(Heroes.FRISK)) return;
        float k = perfect ? 1.9f : 0.25f + 0.85f * aim * aim;
        int hits = weapon == GLOVE ? 4 : 1;
        for (int i = 0; i < hits; i++) {
            boolean last = i == hits - 1;
            Runnable blow = () -> blow(p, d, e, weapon, k, perfect, last, false);
            if (i == 0) blow.run();
            else d.schedule(i * 3, blow);
        }
    }

    private static void blow(ServerPlayer p, HeroData d, LivingEntity e, int weapon, float k, boolean perfect, boolean last, boolean certain) {
        if (!Combat.canHarm(p, e)) return;
        float damage = k * (weapon == STICK ? 14 : weapon == GLOVE ? 4.6f : weapon == SHOES ? 13 : 16), before = e.getHealth();
        Combat.certain = certain;
        boolean landed;
        try { landed = Frisk.hurt(p, null, e, damage); } finally { Combat.certain = false; }
        Vec3 at = e.getBoundingBox().getCenter(), dir = at.subtract(p.getEyePosition()).normalize(), flat = dir.multiply(1, 0, 1).normalize();
        if (!landed) {
            // He always steps aside for the first one. A blow that good has another behind it.
            if (!certain && perfect && last) d.schedule(9, () -> {
                Net.anim(p, "fr_slash");
                d.schedule(3, () -> blow(p, d, e, weapon, weapon == GLOVE ? k * 3 : k, true, true, true));
            });
            return;
        }
        Net.fx(p.level(), Fx.FIGHT_HIT, at, dir, perfect ? 1 : Math.min(0.9f, k * 0.8f), e, Math.max(1, Math.round((before - e.getHealth()) * 10)) << 3 | weapon);
        Frisk.sound(p, (perfect ? ModRegistry.S_FIGHT_PERFECT : ModRegistry.S_FIGHT_HIT).get(), 1, weapon == PAN ? 0.8f : weapon == GLOVE ? 1.25f : 1);
        switch (weapon) {
            case GLOVE -> Combat.shove(e, flat.scale(last ? 0.7 : 0.1).add(0, last ? 0.3 : 0.05, 0));
            case SHOES -> Combat.launch(p, e, flat.scale(perfect ? 0.7 : 0.4).add(0, perfect ? 1.1 : 0.7, 0));
            case PAN -> {
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, perfect ? 60 : 30, 4), p);
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0), p);
                if (perfect) for (LivingEntity o : p.level().getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(3), o -> o != e && Combat.canHarm(p, o))) {
                    if (Frisk.hurt(p, null, o, damage * 0.5f)) Combat.shove(o, o.position().subtract(e.position()).multiply(1, 0, 1).normalize().scale(0.6).add(0, 0.25, 0));
                }
            }
            default -> Combat.shove(e, flat.scale(perfect ? 0.8 : 0.35).add(0, 0.2, 0));
        }
    }

    /** A menu that is open for as long as the key is down. */
    public static final Ability ACT = new Ability("act", 8, 0) {
        @Override public Ability fuse(Ability other) { return other == FIGHT ? MERCY : null; }
        @Override public int maxTicks() { return 600; }
        @Override public boolean sustained() { return true; }
        @Override public boolean clicks(boolean right) { return true; }

        @Override
        public void start(Context c) {
            c.data().chainWindow = 0;
            Net.anim(c.player(), "fr_act_hold");
        }

        @Override public void tick(Context c, int t) { if (c.data().ring > 0) c.data().ring--; }

        @Override
        public void click(Context c, int t, boolean right) {
            HeroData d = c.data();
            if (right) {
                d.option = (d.option + 1) % 3;
                d.dirty = true;
                Frisk.sound(c.player(), ModRegistry.S_MENU.get(), 0.6f, 1);
            } else say(c);
        }

        /** A tap does whatever is picked, without the menu getting in the way. */
        @Override public void end(Context c, int t) { if (t < 7 && c.data().chainWindow == 0) say(c); }

        private void say(Context c) {
            HeroData d = c.data();
            LivingEntity e = Frisk.target(c.player(), d, Frisk.REACH);
            if (e == null || d.ring > 0 || !spend(c, 7)) return;
            d.ring = 13;
            d.chainWindow = 1;
            Net.anim(c.player(), d.option == Frisk.CHECK ? "fr_check" : d.option == Frisk.CALM ? "fr_calm" : "fr_threaten");
            Frisk.act(c.player(), d, e, d.option);
        }
    };

    public static final Ability MERCY = new Ability("mercy", 20, 5) {
        @Override public int maxTicks() { return 14; }
        @Override public boolean fusedFrom(Ability part) { return part == FIGHT || part == ACT; }

        @Override public void start(Context c) { Net.anim(c.player(), "fr_mercy"); }

        @Override
        public void tick(Context c, int t) {
            if (t != 6) return;
            ServerPlayer p = c.player();
            if (Frisk.spare(p, c.data())) {
                Frisk.sound(p, ModRegistry.S_SPARE.get(), 1, 1);
                return;
            }
            LivingEntity e = Frisk.target(p, c.data(), Frisk.REACH);
            Net.fx(p.level(), Fx.NOT_YET, e == null ? p.getEyePosition().add(p.getLookAngle()) : e.getBoundingBox().getCenter(), Vec3.ZERO, 1, e == null ? p : e, e == null ? 0 : (int) Frisk.mercy(e));
            Frisk.sound(p, ModRegistry.S_MENU.get(), 0.8f, 0.6f);
        }
    };

    /** Once to put it down, once to come back to it. */
    public static final Ability SAVE = new Ability("save_load", 300, 0) {
        @Override public boolean isToggledOn(HeroData d) { return d.saved(); }
        @Override public int cooldownAfter(HeroData d, int t) { return d.absent > 0 ? cooldown() : d.save != null ? 16 : d.variant == 1 ? 40 : cooldown(); }

        @Override
        public void start(Context c) {
            HeroData d = c.data();
            if (d.save == null) Frisk.save(c.player(), d);
            else if (c.player().isShiftKeyDown()) {
                d.variant = 1;
                Frisk.unsave(d);
                Frisk.sound(c.player(), ModRegistry.S_MENU.get(), 0.7f, 0.7f);
            } else Frisk.load(c.player(), d);
        }
    };

    /** Something to eat. It is in their hand for as long as the key is, in case somebody else needs it more. */
    public static final Ability ITEM = new Ability("item", 200, 0) {
        @Override public int maxTicks() { return 100; }
        @Override public int minTicks() { return 8; }
        @Override public boolean sustained() { return true; }
        @Override public boolean clicks(boolean right) { return !right; }

        @Override
        public void start(Context c) {
            c.data().thrown = false;
            Net.anim(c.player(), "fr_item");
        }

        @Override
        public void click(Context c, int t, boolean right) {
            HeroData d = c.data();
            if (d.thrown) return;
            d.thrown = true;
            Net.anim(c.player(), "fr_throw");
            TreatEntity.toss(c.player(), d.item);
            Frisk.sound(c.player(), ModRegistry.S_WHOOSH.get(), 0.6f, 1.3f);
            next(d);
            d.schedule(1, () -> HeroServer.stopAbility(c.player(), d, true));
        }

        @Override
        public void end(Context c, int t) {
            HeroData d = c.data();
            if (d.thrown) return;
            feed(c.player(), d.item);
            Net.anim(c.player(), "fr_eat");
            next(d);
        }
    };

    private static void next(HeroData d) {
        d.item = (d.item + 1) % ITEMS;
        d.dirty = true;
    }

    /** What each of them is good for. */
    public static void feed(LivingEntity e, int item) {
        e.heal(item == PIE ? 20 : item == BURGER ? 12 : 9);
        if (item == SNOWMAN) {
            e.clearFire();
            e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200));
        }
        if (item == BURGER) e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 0));
        if (e.level() instanceof net.minecraft.server.level.ServerLevel level) {
            Net.fx(level, Fx.TREAT, e.getBoundingBox().getCenter(), Vec3.ZERO, 1, e, item);
            level.playSound(null, e.blockPosition(), ModRegistry.S_HEAL.get(), e.getSoundSource(), 1, 1);
        }
    }

    /** What it turns out to be depends on what they have been. */
    public static final Ability DETERMINED = new Ability("hopes_and_dreams", 1400, 45) {
        @Override public boolean ready(HeroData d) { return d.dreams <= 0; }
        @Override public boolean isToggledOn(HeroData d) { return d.dreams > 0; }
        @Override public int maxTicks() { return RED_LENGTH; }
        @Override public boolean roots() { return true; }

        @Override
        public void start(Context c) {
            HeroData d = c.data();
            d.act = Frisk.killer(d) ? 2 : 1;
            d.doomed.clear();
            boolean red = d.act == 2;
            Net.anim(c.player(), red ? "fr_red" : "fr_dream");
            Net.fx(c.level(), red ? Fx.RED_SLASH : Fx.DREAM_CALL, c.player().position().add(0, 1, 0), c.player().getLookAngle(), 1, c.player());
            Frisk.sound(c.player(), (red ? ModRegistry.S_RED_SLASH : ModRegistry.S_DREAM_CALL).get(), 1.6f, 1);
        }

        @Override
        public void tick(Context c, int t) {
            HeroData d = c.data();
            ServerPlayer p = c.player();
            if (d.act == 1) {
                if (t == DREAM_AT) {
                    d.dreams = Frisk.DREAMS;
                    d.dirty = true;
                    Net.fx(c.level(), Fx.DREAM_START, p.position(), Vec3.ZERO, 1, p, Frisk.DREAMS);
                    Combat.shockwave(p, p.position().add(0, 0.8, 0), 8, 6, 1.0);
                } else if (t == DREAM_CAST) d.schedule(1, () -> { if (d.isActive(DETERMINED)) HeroServer.stopAbility(p, d, false); });
                return;
            }
            if (t == RED_DARK) {
                d.doomed.addAll(Frisk.sighted(p, 40));
                for (LivingEntity e : d.doomed) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, RED_BACK - RED_DARK + 4, 9, false, false), p);
            } else if (t == RED_BACK) {
                for (LivingEntity e : new ArrayList<>(d.doomed)) {
                    if (!e.isAlive() || e.level() != p.level()) continue;
                    Vec3 at = e.getBoundingBox().getCenter(), dir = at.subtract(p.getEyePosition()).normalize();
                    float before = e.getHealth();
                    if (!Frisk.hurt(p, null, e, 44)) continue;
                    Combat.launch(p, e, dir.multiply(1, 0, 1).normalize().scale(0.9).add(0, 0.45, 0));
                    Net.fx(c.level(), Fx.FIGHT_HIT, at, dir, 1, e, Math.max(1, Math.round((before - e.getHealth()) * 10)) << 3 | 4);
                }
                d.doomed.clear();
            }
        }

        @Override
        public void end(Context c, int t) {
            c.data().act = 0;
            c.data().doomed.clear();
        }
    };

    public static final List<Ability> ALL = List.of(FIGHT, ACT, MERCY, SAVE, ITEM, DETERMINED);
}

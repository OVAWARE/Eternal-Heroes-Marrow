package dev.ascendant.hero.frisk;

import dev.ascendant.Ascendant;
import dev.ascendant.core.*;
import dev.ascendant.entity.SaveStar;
import dev.ascendant.net.Net;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** What keeps Frisk going: determination, the people they let live, and what it does to them if they don't. */

public final class Frisk {
    public static final int MAX_LOVE = 20, KILLER = 5;
    /** Ticks until they can refuse again. */
    public static final int REFUSE_AGAIN = 3600;
    /** Ticks a boss or a player keeps the peace, which is also how long the peace keeps them. */
    public static final int TRUCE = 160;
    public static final int DREAMS = 160;
    public static final double REACH = 16;
    public static final int CHECK = 0, CALM = 1, THREATEN = 2;

    /** Where they were, and in what state. */
    public record Save(ResourceKey<Level> level, Vec3 at, float yaw, float pitch, float health) {}

    private static final class Meter {
        float fill;
        int last = -1, repeats;
        long touched, seen;
    }

    private static final Map<LivingEntity, Meter> METERS = new WeakHashMap<>();
    private Frisk() {}

    // ------------------------------------------------------------------ LV

    /** Total worth of the kills it takes to get to a level. */
    private static float worth(int lv) { return lv * (lv - 1) * 0.5f; }

    public static int level(float exp) {
        int lv = 1;
        while (lv < MAX_LOVE && exp >= worth(lv + 1)) lv++;
        return lv;
    }

    public static boolean killer(HeroData d) { return d.love >= KILLER; }

    /** What LV does to everything they do. */
    public static float power(HeroData d) { return d.is(Heroes.FRISK) ? 1 + 0.04f * (d.love - 1) : 1; }

    private static void exp(ServerPlayer p, HeroData d, float exp) {
        int before = d.love;
        d.exp = Math.clamp(exp, 0, worth(MAX_LOVE));
        d.love = level(d.exp);
        if (d.love == before) return;
        d.dirty = true;
        Net.fx(p.level(), Fx.LOVE, p.getEyePosition(), Vec3.ZERO, d.love > before ? 1 : 0, p, d.love);
        if (d.love > before) sound(p, ModRegistry.S_LOVE_UP.get(), 0.9f, d.love >= KILLER ? 0.7f : 1);
    }

    // ------------------------------------------------------------------ damage

    static void sound(ServerPlayer p, SoundEvent s, float volume, float pitch) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), s, p.getSoundSource(), volume, pitch);
    }

    public static boolean hurt(ServerPlayer by, Entity direct, LivingEntity e, float damage) {
        e.setInvulnerableTime(0);
        Meter m = METERS.get(e);
        float open = m != null && m.seen > e.level().getGameTime() ? 1.25f : 1;
        return e.hurtServer((net.minecraft.server.level.ServerLevel) e.level(), Combat.source(direct == null ? by : direct, by, Combat.DETERMINATION), AscendantConfig.damage(damage * open * power(HeroData.get(by))));
    }

    public static LivingEntity target(ServerPlayer p, HeroData d, double range) {
        if (p.level().getEntity(d.lockTarget) instanceof LivingEntity l && Combat.canHarm(p, l) && l.distanceTo(p) < range * 1.3) return l;
        return Combat.ray(p, p.getEyePosition(), p.getLookAngle(), range, 0.6, e -> e instanceof LivingEntity && Combat.canHarm(p, e)) instanceof EntityHitResult h
                && h.getEntity() instanceof LivingEntity l ? l : null;
    }

    // ------------------------------------------------------------------ mercy

    private static boolean boss(LivingEntity e) { return !(e instanceof Mob) || e.typeHolder().is(dev.ascendant.Ascendant.BOSSES) || e.getType() == net.minecraft.world.entity.EntityTypes.WARDEN; }

    private static void tell(ServerPlayer by, LivingEntity e, int data) {
        Net.fx(by.level(), Fx.MERCY_METER, e.getBoundingBox().getCenter(), Vec3.ZERO, by.getId(), e, data);
    }

    public static float mercy(LivingEntity e) {
        Meter m = METERS.get(e);
        return m == null ? 0 : m.fill;
    }

    private static Meter meter(LivingEntity e) {
        long now = e.level().getGameTime();
        Meter m = METERS.computeIfAbsent(e, x -> new Meter());
        // Nobody stays touched by a kind word for ever.
        if (now - m.touched > 1200) m.fill = 0;
        m.touched = now;
        return m;
    }

    /** One line of the ACT menu, said to somebody. */
    static void act(ServerPlayer p, HeroData d, LivingEntity e, int option) {
        Net.fx(p.level(), Fx.ACT, e.getBoundingBox().getCenter(), Vec3.ZERO, p.getId(), e, option);
        if (option == CHECK) {
            // Only looking. Nobody minds, nobody changes their mind, and it shows where to hit them.
            METERS.computeIfAbsent(e, x -> new Meter()).seen = e.level().getGameTime() + 200;
            sound(p, ModRegistry.S_ACT.get(), 0.9f, 1);
            return;
        }
        Meter m = meter(e);
        m.repeats = option == m.last ? m.repeats + 1 : 0;
        m.last = option;
        float worn = 1 - Math.clamp(e.getHealth() / e.getMaxHealth(), 0, 1);
        float gain = option == CALM ? 24 : 18 + 26 * worn;
        gain *= 1 + 1.4f * worn;
        // Saying the same thing again gets half as far each time, and nobody quite believes it from a killer.
        gain *= Math.max(0.3f, (float) Math.pow(0.6, m.repeats)) * Math.max(0.3f, 1 - 0.04f * (d.love - 1));
        if (boss(e)) gain *= 0.6f;
        m.fill = Math.min(100, m.fill + gain);
        if (option == CALM) {
            Allegiance.calm(e, 60);
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0), p);
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), p);
        } else {
            Allegiance.calm(e, 50);
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 1), p);
            Vec3 away = e.position().subtract(p.position()).multiply(1, 0, 1);
            away = away.lengthSqr() < 0.01 ? p.getLookAngle().multiply(1, 0, 1).normalize() : away.normalize();
            Combat.shove(e, away.scale(0.5).add(0, 0.18, 0));
            Vec3 run = e.position().add(away.scale(10));
            if (e instanceof Mob mob) mob.getNavigation().moveTo(run.x, run.y, run.z, 1.35);
        }
        tell(p, e, (int) m.fill);
        sound(p, (m.fill >= 100 ? ModRegistry.S_MERCY_READY : ModRegistry.S_ACT).get(), 0.9f, option == THREATEN ? 0.8f : 1.15f);
        Allegiance.fought(p, e);
    }

    /** Lets everyone go whose name has turned yellow. @return whether there was anybody */
    static boolean spare(ServerPlayer p, HeroData d) {
        List<LivingEntity> ready = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(REACH), e -> mercy(e) >= 100 && Combat.canHarm(p, e) && e.distanceTo(p) < REACH);
        for (LivingEntity e : ready) {
            METERS.remove(e);
            Net.fx(p.level(), Fx.SPARE, e.getBoundingBox().getCenter(), Vec3.ZERO, e.getBbHeight(), e, p.getId());
            if (boss(e)) Allegiance.truce(p, e, TRUCE);
            else {
                Allegiance.befriend(p, (Mob) e);
                e.heal(e.getMaxHealth() * 0.5f);
            }
        }
        if (ready.isEmpty()) return false;
        exp(p, d, worth(Math.max(1, d.love - 1)));
        d.energy = Math.min(d.hero().maxEnergy(), d.energy + 25);
        p.heal(4);
        return true;
    }

    // ------------------------------------------------------------------ SAVE

    /** Ticks from the key to the heart reaching the place, and from the key to being back at it. */
    public static final int SAVE_AT = 9, LOAD_AT = 30;
    /** How long putting themselves back together takes, once they are there. */
    public static final int REMADE = 12;

    static void save(ServerPlayer p, HeroData d) {
        d.save = new Save(p.level().dimension(), p.position(), p.getYRot(), p.getXRot(), p.getHealth());
        d.dirty = true;
        star(p, d);
        Net.anim(p, "fr_save");
        Net.fx(p.level(), Fx.SAVED, p.position(), d.star.position().subtract(p.position()), 1, p);
        sound(p, ModRegistry.S_SAVE.get(), 1, 1);
    }

    private static void star(ServerPlayer p, HeroData d) {
        d.star = SaveStar.place(p, d.save.at());
    }

    static void unsave(HeroData d) {
        if (d.star != null) d.star.discard();
        d.star = null;
        d.save = null;
        d.dirty = true;
    }

    /** Time runs backwards until they are where the star is. Nothing can get at them on the way, because they aren't anywhere. */
    static void load(ServerPlayer p, HeroData d) {
        Save s = d.save;
        if (p.level().getServer().getLevel(s.level()) == null) {
            unsave(d);
            return;
        }
        d.absent = LOAD_AT + REMADE;
        d.dirty = true;
        p.stopRiding();
        p.setDeltaMovement(Vec3.ZERO);
        p.syncVelocity = true;
        Net.anim(p, "fr_unmake");
        boolean near = s.level() == p.level().dimension();
        Net.fx(p.level(), Fx.LOADED, p.position(), near ? s.at().subtract(p.position()) : Vec3.ZERO, 0, p, near ? 1 : 0);
        sound(p, ModRegistry.S_REWIND.get(), 1, 1);
        d.schedule(LOAD_AT, () -> arrive(p, d));
    }

    private static void arrive(ServerPlayer p, HeroData d) {
        Save s = d.save;
        ServerLevel level = s == null ? null : p.level().getServer().getLevel(s.level());
        if (level == null || !p.isAlive()) {
            d.absent = 0;
            return;
        }
        Vec3 star = d.star == null ? new Vec3(0, 0.8, 0) : d.star.position().subtract(s.at());
        p.teleportTo(level, s.at().x, s.at().y, s.at().z, java.util.Set.of(), s.yaw(), s.pitch(), true);
        p.setDeltaMovement(Vec3.ZERO);
        p.syncVelocity = true;
        p.resetFallDistance();
        p.clearFire();
        d.lastPos = null;
        d.waveAt = null;
        // It remembers them as they were. If they have only got better since, it lets them keep that.
        p.setHealth(Math.min(p.getMaxHealth(), Math.max(p.getHealth(), s.health())));
        p.setInvulnerableTime(20);
        unsave(d);
        Net.anim(p, "fr_load");
        Net.fx(level, Fx.LOADED, s.at(), star, 1, p);
        sound(p, ModRegistry.S_LOAD.get(), 1, 1);
    }

    // ------------------------------------------------------------------ every tick

    public static void tick(ServerPlayer p, HeroData d) {
        if (d.dreams > 0) dream(p, d);
        if (d.save != null && p.tickCount % 20 == 0 && p.level().dimension() == d.save.level() && p.position().distanceTo(d.save.at()) < 48 && (d.star == null || d.star.isRemoved())) star(p, d);
    }

    public static void leave(ServerPlayer p, HeroData d) {
        if (d.star != null) d.star.discard();
        d.star = null;
    }

    /** Hopes and Dreams, for as long as it holds. */
    private static void dream(ServerPlayer p, HeroData d) {
        int t = DREAMS - d.dreams--;
        if (d.dreams <= 0) {
            d.dirty = true;
            Net.fx(p.level(), Fx.DREAM_END, p.position().add(0, 1, 0), Vec3.ZERO, 1, p);
            return;
        }
        if (t % 8 == 0) for (LivingEntity e : Allegiance.friends(p, 24)) {
            HOPE.put(e, p.level().getGameTime() + 10);
            e.heal(1);
            if (e != p && t % 24 == 0) Net.fx(p.level(), Fx.TREAT, e.getBoundingBox().getCenter(), Vec3.ZERO, 0.5f, e);
        }
        if (t % 2 != 0) return;
        List<LivingEntity> foes = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(22), e -> Combat.canHarm(p, e) && e.distanceTo(p) < 22 && Allegiance.hostile(p, e));
        Vec3 at;
        if (!foes.isEmpty()) {
            LivingEntity e = foes.get(p.getRandom().nextInt(foes.size()));
            at = e.position().add(e.getDeltaMovement().multiply(6, 0, 6)).add(p.getRandom().nextGaussian() * 0.5, 0, p.getRandom().nextGaussian() * 0.5);
        } else {
            if (t % 6 != 0) return;
            double a = p.getRandom().nextDouble() * Math.PI * 2, r = 5 + 11 * p.getRandom().nextDouble();
            at = p.position().add(Math.cos(a) * r, 0, Math.sin(a) * r);
        }
        dev.ascendant.entity.DreamStar.fall(p, dev.ascendant.entity.ShadeEntity.floor(p, at, 2, 8), t / 2);
    }

    /** Until when somebody can't die. */
    private static final Map<LivingEntity, Long> HOPE = new WeakHashMap<>();

    // ------------------------------------------------------------------ rules

    /** But it refused. */

    public static void onDeath(dev.ascendant.core.Damage event) {
        LivingEntity e = event.getEntity();
        if (!(e.level() instanceof ServerLevel level)) return;
        boolean final_ = event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        Long hope = HOPE.get(e);
        if (!final_ && hope != null && hope > level.getGameTime()) {
            event.setCanceled(true);
            e.setHealth(1);
            return;
        }
        if (!final_ && e instanceof ServerPlayer p && HeroData.get(p).is(Heroes.FRISK) && HeroData.get(p).refused <= level.getGameTime()) {
            event.setCanceled(true);
            refuse(p, HeroData.get(p));
            return;
        }
        if (event.getSource().getEntity() instanceof ServerPlayer p && p != e && HeroData.get(p).is(Heroes.FRISK)) {
            HeroData d = HeroData.get(p);
            exp(p, d, d.exp + (e instanceof Player ? 10 : Math.clamp(e.getMaxHealth() / 20, 0.25f, 15)));
        }
    }

    private static void refuse(ServerPlayer p, HeroData d) {
        ServerLevel level = p.level();
        d.refused = level.getGameTime() + REFUSE_AGAIN;
        d.dirty = true;
        HeroServer.stopAbility(p, d, true);
        p.setHealth(p.getMaxHealth() * 0.5f);
        p.removeAllEffects();
        p.clearFire();
        // Nothing gets in while it is putting itself back together.
        p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40, 4, false, false));
        Net.anim(p, "fr_refuse");
        Net.fx(level, Fx.REFUSE, p.position().add(0, p.getBbHeight() * 0.6, 0), Vec3.ZERO, 1, p);
        sound(p, ModRegistry.S_REFUSE.get(), 1.2f, 1);
        d.schedule(REFUSE_AT, () -> {
            if (p.isAlive()) Combat.shockwave(p, p.position().add(0, 0.8, 0), 6, 3, 1.1);
        });
    }

    /** Ticks from the heart breaking to it changing its mind. */
    public static final int REFUSE_AT = 26;

    // ------------------------------------------------------------------ one red slash

    /** Everyone who is going to be sorry, picked before the lights go out. */
    static List<LivingEntity> sighted(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, eye).inflate(range), e -> {
            if (!Combat.canHarm(p, e) || Allegiance.friendly(p, e) && !(e.getId() == HeroData.get(p).lockTarget)) return false;
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            return to.length() < range && (to.length() < 2.5 || to.normalize().dot(look) > 0.55) && p.hasLineOfSight(e);
        });
    }
}

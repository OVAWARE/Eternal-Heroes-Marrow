package dev.ascendant.client;

import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The local player's combo string, and getting into range for it. */
public final class Melee {
    private static int combo, comboTimer, cooldown;
    private static LivingEntity dashTarget;
    private static int dashTicks;

    private Melee() {}

    public static int combo() { return comboTimer > 0 ? combo : 0; }

    public static void reset() {
        combo = comboTimer = cooldown = 0;
        stopDash();
    }

    public static void tick(LocalPlayer p) {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (cooldown > 0) cooldown--;
        if (dashTarget != null) dash(p);
        else HeroFlight.dash = null;
    }

    /** Digging with bare hands, dressed up. */
    static void mine(LocalPlayer p) {
        ClientHero h = ClientHero.of(p);
        if (cooldown > 0 || h.slot >= 0) return;
        cooldown = 6;
        h.play("punch_right");
    }

    private static java.util.List<Strike> blows(LocalPlayer p, Hero hero) { return hero.logic().combo(hero, HeroData.get(p)); }

    public static void attack(LocalPlayer p) {
        ClientHero h = ClientHero.of(p);
        Hero hero = HeroData.get(p).hero();
        if (cooldown > 0 || h.slot >= 0 || h.held >= 0 || HeroFlight.rooted || dashTarget != null) return;
        Strike strike = blows(p, hero).get(combo % blows(p, hero).size());
        LockProfile lock = hero.lock();
        LivingEntity target = LockOn.target();
        boolean air = HeroData.get(p).flight.airborne();
        double chase = target != null ? air ? lock.airChase() : lock.chase() : lock.softChase();
        if (target == null) target = LockOn.find(p, p.getLookAngle(), 0.86, null, lock.softChase() + 1.5);
        if (target != null) {
            double gap = gap(p, target);
            if (gap > strike.reach() + 0.5 && gap < chase) {
                if (!lock.blinks()) {
                    dashTarget = target;
                    dashTicks = 0;
                    h.play("dash");
                    return;
                }
                if (p.isCreative() || HeroData.get(p).energy >= LockProfile.BLINK_COST) {
                    Net.send(4, target.getId(), 0);
                }
            }
        }
        strike(p, h, hero, strike, target);
    }

    private static double gap(LocalPlayer p, LivingEntity e) { return Math.sqrt(e.getBoundingBox().distanceToSqr(p.getEyePosition())); }

    private static void strike(LocalPlayer p, ClientHero h, Hero hero, Strike s, LivingEntity target) {
        h.play(s.clip());
        boolean heavy = s.kind() != Strike.Kind.LIGHT;
        p.level().playLocalSound(p, ModRegistry.S_WHOOSH.get(), SoundSource.PLAYERS, 0.7f, heavy ? 0.8f : 1.05f + p.getRandom().nextFloat() * 0.1f);
        Net.send(6, combo, target == null ? -1 : target.getId());
        combo = (combo + 1) % blows(p, hero).size();
        comboTimer = s.recover() + 14;
        cooldown = s.recover();
        // Trading blows in mid-air holds you up there.
        if (!p.onGround() && !HeroData.get(p).flight.airborne()) p.setDeltaMovement(p.getDeltaMovement().multiply(0.4, 0, 0.4).add(0, 0.16, 0));
    }

    /** Paragon closes distance the direct way. */
    private static void dash(LocalPlayer p) {
        LivingEntity t = dashTarget;
        ClientHero h = ClientHero.of(p);
        Hero hero = HeroData.get(p).hero();
        if (hero == null || !t.isAlive() || t.isRemoved() || h.slot >= 0 || HeroFlight.rooted || ++dashTicks > 22) {
            stopDash();
            return;
        }
        Strike s = blows(p, hero).get(combo % blows(p, hero).size());
        Vec3 centre = t.getBoundingBox().getCenter();
        double lift = t.onGround() && p.getY() < t.getY() + 1.5 ? t.getY() - p.getY() : centre.y - (p.getY() + 1.15);
        Vec3 flat = new Vec3(centre.x - p.getX(), 0, centre.z - p.getZ());
        double keep = 1.15 + t.getBbWidth() * 0.5, away = flat.horizontalDistance();
        Vec3 go = (away > keep ? flat.scale((away - keep) / away) : Vec3.ZERO).add(0, lift, 0);
        double left = go.length();
        if (gap(p, t) <= Math.min(1.9, s.reach()) || left < 0.5 || dashTicks > 3 && (p.horizontalCollision && h.speed < 0.2)) {
            stopDash();
            p.setDeltaMovement(go.lengthSqr() < 1.0e-4 ? Vec3.ZERO : go.normalize().scale(0.2));
            strike(p, h, hero, s, t);
            return;
        }
        double speed = Math.min(left, Mth.lerp(Math.min(1, dashTicks / 3.0), 1.2, 3.0));
        HeroFlight.dash = go.scale(speed / left);
    }

    private static void stopDash() {
        dashTarget = null;
        HeroFlight.dash = null;
    }
}

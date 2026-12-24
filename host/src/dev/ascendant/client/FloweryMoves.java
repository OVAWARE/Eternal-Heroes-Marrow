package dev.ascendant.client;

import dev.ascendant.core.*;
import dev.ascendant.hero.flowery.FloweryAbilities;
import dev.ascendant.net.Net;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Steers the local player through Flowery's dashes. Runs after {@link Melee}, which clears last tick's dash. */
public final class FloweryMoves {
    private static final double PRISM_SPEED = 3.1;
    private static Ability last;
    private static Vec3 dir;
    private static int ticks;
    private static boolean feinted;

    private FloweryMoves() {}

    static void reset() {
        last = null;
        dir = null;
    }

    /** Called with the sneak key as pressed, before flight turns it into "descend". */
    static void sneak(LocalPlayer p, boolean down) {
        ClientHero h = ClientHero.of(p);
        if (!down || feinted || !h.using(FloweryAbilities.MY_JARONA) || h.slotTicks >= FloweryAbilities.windup(HeroData.get(p)) - 1) return;
        feinted = true;
        Net.send(9,0,0);
    }

    static void tick(LocalPlayer p) {
        ClientHero h = ClientHero.of(p);
        HeroData d = HeroData.get(p);
        Ability now = d.hero() == Heroes.FLOWERY ? h.ability() : null;
        if (now != last || now != null && h.slotTicks <= 1 && dir != null) {
            if (dir != null) p.setDeltaMovement(dir.scale(0.32));
            last = now;
            dir = null;
            ticks = 0;
            feinted = false;
        }
        if (now == FloweryAbilities.MY_JARONA) jarona(p, h, d);
        else if (now == FloweryAbilities.OMEGA) {
            if (d.act == FloweryAbilities.ACT_PRISM) prism(p, h);
            else {
                // Comes out of it floating.
                if (h.slotTicks == FloweryAbilities.MERGE) hover(p, d);
                HeroFlight.dash = new Vec3(0, h.slotTicks > 3 && h.slotTicks < 40 ? 0.05 : 0, 0);
            }
        }
    }

    private static void hover(LocalPlayer p, HeroData d) {
        if (!d.flight.airborne()) FlightControls.set(p, d, FlightMode.HOVER);
    }

    private static void jarona(LocalPlayer p, ClientHero h, HeroData d) {
        int t = h.slotTicks - FloweryAbilities.windup(d);
        if (t < 0) {
            // Hangs in the air while he gathers himself.
            HeroFlight.dash = p.getDeltaMovement().scale(0.55);
            return;
        }
        if (dir == null) {
            LivingEntity target = LockOn.target();
            if (target == null || target.distanceTo(p) > 24) target = LockOn.find(p, p.getLookAngle(), 0.92, null, 15);
            Vec3 look = p.getLookAngle(), to = target == null ? null : target.getBoundingBox().getCenter().subtract(p.position().add(0, 0.9, 0));
            if (to != null && to.length() > 0.6) {
                dir = to.normalize();
                // Through them and out the other side.
                ticks = (int) Math.ceil(Math.min(FloweryAbilities.DASH * FloweryAbilities.DASH_SPEED, to.length() + 4.5) / FloweryAbilities.DASH_SPEED);
            } else {
                dir = p.onGround() && look.y < 0.1 ? new Vec3(look.x, 0, look.z).normalize() : look;
                ticks = 5;
            }
        }
        if (ticks <= 0) return;
        boolean blocked = t > 1 && p.horizontalCollision && h.speed < 0.6;
        if (blocked || --ticks == 0) {
            ticks = 0;
            p.setDeltaMovement(dir.scale(blocked ? -0.2 : 0.45));
            return;
        }
        HeroFlight.dash = dir.scale(FloweryAbilities.DASH_SPEED);
    }

    private static void prism(LocalPlayer p, ClientHero h) {
        int t = h.slotTicks - FloweryAbilities.PRISM_CHARGE;
        if (t < 0) {
            HeroFlight.dash = new Vec3(0, t > -20 && t < -8 ? 0.04 : 0, 0);
            return;
        }
        if (dir == null) {
            hover(p, HeroData.get(p));
            LivingEntity target = LockOn.target();
            dir = target != null && target.distanceTo(p) < 50 ? target.getBoundingBox().getCenter().subtract(p.position().add(0, 0.9, 0)).normalize() : p.getLookAngle();
        }
        dir = dir.lerp(p.getLookAngle(), 0.10).normalize();
        HeroFlight.dash = t < FloweryAbilities.PRISM_RUSH ? dir.scale(PRISM_SPEED) : dir.scale(0.4);
    }
}

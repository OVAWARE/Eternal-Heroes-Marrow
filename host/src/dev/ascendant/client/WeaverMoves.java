package dev.ascendant.client;

import dev.ascendant.core.FlightMode;
import dev.ascendant.core.HeroData;
import dev.ascendant.core.HeroFlight;
import dev.ascendant.core.Heroes;
import dev.ascendant.core.ModRegistry;
import dev.ascendant.core.Swing;
import dev.ascendant.entity.NetEntity;
import dev.ascendant.entity.TangleEntity;
import dev.ascendant.entity.ThreadEntity;
import dev.ascendant.hero.weaver.WeaverAbilities;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Weaver getting about: up threads, up walls, off nets, and out of a loom. Local player only. */
public final class WeaverMoves {
    private static int air, stuck, drawn, bounced;
    private static boolean zipping;
    private static double pace;

    private WeaverMoves() {}

    /** What a thread would stick to if he shot one now, for showing him. Null on the ground or with nothing about. */
    public static Vec3 mark;

    /** Jump in the air to shoot a thread, and hold it to pull himself up. One press, one thread. Walk into a wall to climb it. */
    static void steer(LocalPlayer p, HeroData d, Input in, boolean jumpWas) {
        boolean busy = p.isPassenger() || p.isInWater() || p.isInLava() || p.isFallFlying() || p.getAbilities().flying || !p.isAlive();
        boolean pressed = in.jumping && !jumpWas, ground = p.onGround(), rooted = HeroFlight.rooted;
        air = ground || busy ? 0 : air + 1;
        if (stuck > 0) stuck--;
        if (busy) {
            FlightControls.set(p, d, FlightMode.NONE);
            return;
        }
        Direction wall = Swing.wall(p);
        boolean climbs = stuck == 0 && in.forwardImpulse > 0.1f && Swing.facing(p, wall) && !rooted;
        switch (d.flight) {
            case CLING -> {
                if (wall == null) {
                    // Over the top.
                    Vec3 v = p.getDeltaMovement(), look = Vec3.directionFromRotation(0, p.getYRot());
                    p.setDeltaMovement(v.y > 0.05 ? look.scale(0.26).add(0, 0.40, 0) : v);
                    stuck = 4;
                    FlightControls.set(p, d, FlightMode.SOAR);
                } else if (pressed && !rooted) {
                    Swing.kickOff(p);
                    stuck = 7;
                    FlightControls.set(p, d, FlightMode.SOAR);
                } else if (in.shiftKeyDown || ground && in.forwardImpulse <= 0) {
                    stuck = 10;
                    FlightControls.set(p, d, FlightMode.NONE);
                }
            }
            case SWING -> {
                boolean there = Swing.anchor != null && Swing.spent(p);
                if (wall != null && !rooted && (there || climbs && p.horizontalCollision)) cling(p, d);
                else if (ground && Swing.ticks > 6) {
                    Swing.anchor = null;
                    FlightControls.set(p, d, FlightMode.NONE);
                } else if (!in.jumping || rooted || Swing.spent(p)) {
                    Swing.release(p);
                    FlightControls.set(p, d, FlightMode.SOAR);
                }
            }
            default -> {
                if (d.flight == FlightMode.SOAR && ground && Swing.ticks > 2) {
                    FlightControls.set(p, d, FlightMode.NONE);
                    break;
                }
                if (ground || rooted || HeroFlight.dash != null) break;
                if (climbs && (p.horizontalCollision || air > 3)) cling(p, d);
                else if (pressed && air > 1 && Swing.begin(p)) FlightControls.set(p, d, FlightMode.SWING);
            }
        }
        // Holding on to a wall is not sneaking, and up there jump means let go.
        if (d.flight.woven()) in.jumping = in.shiftKeyDown = false;
    }

    private static void cling(LocalPlayer p, HeroData d) {
        Swing.anchor = null;
        Swing.ticks = 0;
        p.setDeltaMovement(p.getDeltaMovement().multiply(0, 0.5, 0));
        FlightControls.set(p, d, FlightMode.CLING);
    }

    private static void soar(LocalPlayer p, HeroData d, Vec3 v) {
        p.setDeltaMovement(v);
        p.setOnGround(false);
        Swing.anchor = null;
        Swing.ticks = 0;
        FlightControls.set(p, d, FlightMode.SOAR);
    }

    static void tick(LocalPlayer p) {
        HeroData d = HeroData.get(p);
        if (!d.is(Heroes.WEAVER)) {
            zipping = false;
            drawn = 0;
            mark = null;
            return;
        }
        boolean free = air > 1 && (d.flight == FlightMode.NONE || d.flight == FlightMode.SOAR) && HeroFlight.dash == null && !HeroFlight.rooted;
        mark = free ? Swing.find(p) : null;
        ClientHero h = ClientHero.of(p);
        zip(p, d, h);
        if (h.using(WeaverAbilities.LOOM_SHOT)) {
            // Walks himself back against the pull, and hangs there if there is no floor.
            Vec3 back = Vec3.directionFromRotation(0, p.getYRot()).scale(-0.11 * Math.max(0, 1 - drawn / (float) WeaverAbilities.LOOM_FULL));
            HeroFlight.dash = back.add(0, drawn < 6 && p.onGround() ? 0.05 : 0, 0);
            drawn++;
        } else if (drawn > 0) {
            float power = Math.clamp(drawn / (float) WeaverAbilities.LOOM_FULL, 0.35f, 1);
            drawn = 0;
            stuck = 8;
            soar(p, d, p.getLookAngle().scale(1.0 + 0.85 * power).add(0, 0.12, 0));
        }
        strung(p, h);
        nets(p, d);
    }

    /** Up into the middle of it, from one of them to the next, and straight down. */
    private static void strung(LocalPlayer p, ClientHero h) {
        if (!h.using(WeaverAbilities.STRUNG_UP)) return;
        TangleEntity web = tangle(p);
        if (web == null) {
            if (h.slotTicks >= WeaverAbilities.STRUNG_AT - 4 && h.slotTicks < WeaverAbilities.STRUNG_AT + 20) HeroFlight.dash = new Vec3(0, 0.95, 0);
        } else if (web.tickCount < TangleEntity.PULL) {
            Vec3 d = web.path(web.tickCount + 1, 1).subtract(p.position().add(0, 0.9, 0));
            double most = web.tickCount < TangleEntity.HITS[0] - 5 ? 1.3 : 5;
            HeroFlight.dash = d.length() > most ? d.normalize().scale(most) : d;
        } else if (!p.onGround()) HeroFlight.dash = new Vec3(0, -2.6, 0);
    }

    public static TangleEntity tangle(net.minecraft.world.entity.player.Player p) {
        for (var e : ((net.minecraft.client.multiplayer.ClientLevel) p.level()).entitiesForRendering()) if (e instanceof TangleEntity t && t.ownedBy(p)) return t;
        return null;
    }

    /** Down the thread to whatever is at the other end. */
    private static void zip(LocalPlayer p, HeroData d, ClientHero h) {
        ThreadEntity line = h.using(WeaverAbilities.TETHER) && d.focused ? mine(p) : null;
        if (line != null) {
            var e = line.target();
            Vec3 to = (e != null ? e.getBoundingBox().getCenter() : line.position()).subtract(p.getEyePosition().add(0, -0.5, 0));
            pace = Math.min(1.85, zipping ? pace + 0.22 : 0.5);
            zipping = true;
            HeroFlight.dash = to.length() < 1.7 ? Vec3.ZERO : to.normalize().scale(Math.min(pace, to.length() - 1.4));
            return;
        }
        if (!zipping) return;
        zipping = false;
        // Off the top of them, or up on to the ledge.
        soar(p, d, p.getLookAngle().multiply(0.25, 0, 0.25).add(0, 0.58, 0));
    }

    private static ThreadEntity mine(LocalPlayer p) {
        for (var e : ((net.minecraft.client.multiplayer.ClientLevel)p.level()).entitiesForRendering())
            if (e instanceof ThreadEntity t && t.fromId() == p.getId() && !t.isLoose() && (t.kind() == ThreadEntity.TIE || t.kind() == ThreadEntity.LINE)) return t;
        return null;
    }

    /** His own nets throw him back harder than he went in. */
    private static void nets(LocalPlayer p, HeroData d) {
        if (bounced > 0) bounced--;
        Vec3 v = p.getDeltaMovement();
        if (bounced > 0 || HeroFlight.dash != null || v.length() < 0.12) return;
        for (var e : ((net.minecraft.client.multiplayer.ClientLevel)p.level()).entitiesForRendering()) {
            if (!(e instanceof NetEntity net) || !net.ownedBy(p) || !net.crosses(p.getBoundingBox(), v)) continue;
            Vec3 n = net.normal();
            double into = v.dot(n), side = net.position().subtract(p.getBoundingBox().getCenter()).dot(n);
            // Already on the way out.
            if (into * side < 0) continue;
            Vec3 out = v.subtract(n.scale(into)).subtract(n.scale(Math.signum(into) * Math.clamp(Math.abs(into) * 1.2, 0.95, 1.7)));
            soar(p, d, Math.abs(n.y) > 0.8 ? out : out.add(0, 0.35, 0));
            bounced = 8;
            net.since = 0;
            p.level().playLocalSound(p, ModRegistry.S_NET_BOUNCE.get(), p.getSoundSource(), 1.2f, 1.1f);
            return;
        }
    }
}

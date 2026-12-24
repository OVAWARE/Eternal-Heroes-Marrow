package dev.ascendant.client;

import dev.ascendant.core.SpeedRun;
import dev.ascendant.hero.overdrive.OverdriveAbilities;

import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Turns raw movement keys into flight state changes for the local player. */
public final class FlightControls {
    private static boolean jumpWas;
    private static int jumpWindow;
    private static int boostLockout;
    /** Left, right, back: whether it was down, and ticks left for the second tap. */
    private static final boolean[] STEP = new boolean[3];
    private static final int[] TAP = new int[3];
    private static int evadeLock;

    /** The keys behind one {@link MoveStyle}. */
    @FunctionalInterface
    public interface Controls {
        /** Every tick, before they move. @param jumpWas whether jump was down last time @return whether it is now */
        boolean steer(LocalPlayer player, HeroData data, Input in, boolean jumpWas);
    }

    private static final java.util.Map<MoveStyle, Controls> CONTROLS = new java.util.HashMap<>();

    static {
        register(MoveStyle.WALK, FlightControls::walk);
        register(MoveStyle.FLY, FlightControls::fly);
        register(MoveStyle.RUN, FlightControls::run);
        register(MoveStyle.LEAP, (p, d, in, was) -> leap(p, d, in, was, Leap.CHAIN, Leap::begin));
        register(MoveStyle.SKIP, (p, d, in, was) -> {
            if (d.flight == FlightMode.NONE) evade(p, false, in);
            return leap(p, d, in, was, dev.ascendant.core.Skip.CHAIN, dev.ascendant.core.Skip::begin);
        });
        register(MoveStyle.SWING, (player, data, in, jumpWas) -> {
            WeaverMoves.steer(player, data, in, jumpWas);
            return Minecraft.getInstance().options.keyJump.isDown() && !HeroFlight.rooted;
        });
    }

    private FlightControls() {}

    public static void register(MoveStyle style, Controls controls) { CONTROLS.put(style, controls); }

    public static void onInput(LocalPlayer player) {
        var in = new Input(player);
        HeroData data = HeroData.get(player);
        Hero hero = data.hero();
        HeroFlight.vertical = 0;
        HeroFlight.rooted = false;
        if (hero == null || player.isSpectator()) {
            jumpWas = in.jumping;
            return;
        }
        FloweryMoves.sneak(player, in.shiftKeyDown);
        Ability ability = ClientHero.of(player).ability();
        if (ability != null && ability.roots() || data.absent > 0) {
            HeroFlight.rooted = true;
            in.leftImpulse = in.forwardImpulse = 0;
            in.up = in.down = in.left = in.right = in.jumping = in.shiftKeyDown = false;
        }

        jumpWas = CONTROLS.getOrDefault(hero.flight().style(), (p, d, i, held) -> i.jumping).steer(player, data, in, jumpWas);
    }

    /** {@link MoveStyle#FLY}. */
    private static boolean fly(LocalPlayer player, HeroData data, Input in, boolean jumpWas) {
        Hero hero = data.hero();
        // Double-tap jump toggles flight, replacing vanilla's creative toggle while ascended.
        if (jumpWindow > 0) jumpWindow--;
        if (in.jumping && !jumpWas && !player.isPassenger()) {
            if (jumpWindow > 0) {
                jumpWindow = 0;
                set(player, data, data.flight.airborne() ? FlightMode.NONE : FlightMode.HOVER);
            } else {
                jumpWindow = 8;
            }
        }
        if (!data.flight.airborne()) return in.jumping;
        evade(player, data.flight == FlightMode.HOVER, in);

        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        HeroFlight.vertical = (in.jumping ? 1 : 0) - (in.shiftKeyDown ? 1 : 0);
        in.shiftKeyDown = false; // descending is not sneaking

        if (boostLockout > 0) boostLockout--;
        boolean forward = in.forwardImpulse > 0.1f;
        boolean wantsBoost = forward && !HeroFlight.rooted && !player.isUsingItem();
        if (data.flight == FlightMode.HOVER && hero.flight().canBoost() && wantsBoost && boostLockout == 0
                && (Minecraft.getInstance().options.keySprint.isDown() || player.isSprinting())) {
            set(player, data, FlightMode.BOOST);
        } else if (data.flight == FlightMode.BOOST && !wantsBoost) {
            boostLockout = 4;
            set(player, data, FlightMode.HOVER);
            player.setSprinting(false);
        }
        return in.jumping;
    }

    /** {@link MoveStyle#WALK}: nothing but stepping out of the way. */
    private static boolean walk(LocalPlayer player, HeroData data, Input in, boolean jumpWas) {
        if (player.onGround() && !player.isPassenger() && !player.isInWater() && !in.shiftKeyDown) evade(player, true, in);
        return in.jumping;
    }

    /** Two quick taps to one side: a barrel roll in flight, a sidestep when floating or running. */
    private static void evade(LocalPlayer player, boolean back, Input in) {
        if (evadeLock > 0) evadeLock--;
        boolean[] now = {in.left, in.right, back && in.down};
        for (int i = 0; i < 3; i++) {
            if (TAP[i] > 0) TAP[i]--;
            if (now[i] && !STEP[i]) {
                if (TAP[i] > 0 && evadeLock == 0 && !HeroFlight.rooted && !player.isUsingItem()) {
                    TAP[i] = 0;
                    evadeLock = 14;
                    HeroFlight.evade(player, i);
                    ClientHero.of(player).play("evade_" + i);
                    Net.send(3, HeroServer.EVADE + i, 0);
                } else TAP[i] = 7;
            }
            STEP[i] = now[i];
        }
    }

    private static boolean run(LocalPlayer player, HeroData data, Input in, boolean jumpWas) {
        SpeedRun.phasing = ClientHero.of(player).using(OverdriveAbilities.PHASE);
        player.noPhysics = SpeedRun.phasing || player.isSpectator();
        HeroFlight.vertical = in.jumping ? 1 : 0;
        boolean forward = in.forwardImpulse > 0.1f && !player.isUsingItem() && !player.isPassenger();
        boolean sprint = Minecraft.getInstance().options.keySprint.isDown() || player.isSprinting();
        if (data.flight != FlightMode.RUN) {
            if (!forward || !sprint || HeroFlight.rooted || in.shiftKeyDown || player.isUnderWater() || player.getAbilities().flying || player.isFallFlying()) return in.jumping;
            SpeedRun.begin(player);
            set(player, data, FlightMode.RUN);
        } else {
            evade(player, false, in);
            SpeedRun.braking = !forward && !HeroFlight.rooted || in.shiftKeyDown;
            if (SpeedRun.finished() || player.isPassenger() || player.isUnderWater() && SpeedRun.speed < 0.6 && !SpeedRun.phasing) {
                set(player, data, FlightMode.NONE);
                player.setSprinting(false);
            }
        }
        return in.jumping;
    }

    /** Jump, and jump again off nothing: the second one is the real one. */
    private static boolean leap(LocalPlayer player, HeroData data, Input in, boolean jumpWas, int chain, java.util.function.Consumer<net.minecraft.world.entity.player.Player> begin) {
        boolean busy = player.isPassenger() || player.isInWater() || player.isInLava() || player.onClimbable() || player.isFallFlying() || player.getAbilities().flying;
        if (player.onGround() || busy) Leap.used = 0;
        if (data.flight == FlightMode.LEAP) {
            boolean down = player.onGround() && Leap.ticks > 1;
            if (down || busy || !player.isAlive() || Leap.ticks > 240) set(player, data, FlightMode.NONE);
        }
        if (!in.jumping || jumpWas || busy || player.onGround() || HeroFlight.rooted || Leap.used >= chain || player.isUsingItem()) return in.jumping;
        // Already on his way: change direction in the air. The server only hears about changes, so land for an instant first.
        if (data.flight == FlightMode.LEAP) set(player, data, FlightMode.NONE);
        begin.accept(player);
        set(player, data, FlightMode.LEAP);
        return in.jumping;
    }

    /** After movement resolves: landings and wall hits. */
    public static void afterTick(LocalPlayer player) {
        HeroData data = HeroData.get(player);
        if (!data.flight.airborne()) return;
        if (!player.isAlive() || player.isPassenger() || player.isInWater() && data.flight == FlightMode.HOVER && HeroFlight.vertical < 0) {
            set(player, data, FlightMode.NONE);
            return;
        }
        ClientHero h = ClientHero.of(player);
        if (data.flight == FlightMode.BOOST) {
            boolean floor = player.onGround() && player.getLookAngle().y < -0.35;
            if (floor) {
                set(player, data, FlightMode.NONE);
                player.setDeltaMovement(Vec3.ZERO);
            } else if (player.horizontalCollision && !player.minorHorizontalCollision && h.speed > 0.7) {
                boostLockout = 14;
                set(player, data, FlightMode.HOVER);
                player.setSprinting(false);
                player.setDeltaMovement(player.getLookAngle().scale(data.hero().flight().runs() ? -0.12 : -0.35));
            }
        } else if (player.onGround() && HeroFlight.vertical < 0) {
            set(player, data, FlightMode.NONE);
        }
    }

    public static void set(LocalPlayer player, HeroData data, FlightMode mode) {
        if (data.flight == mode) return;
        FlightMode old = data.flight;
        data.flight = mode;
        if (mode == FlightMode.BOOST) HeroFlight.begin();
        Net.send(3, mode.ordinal(), 0);
        if (old == FlightMode.NONE && mode.airborne()) {
            if (player.onGround()) player.setDeltaMovement(player.getDeltaMovement().add(0, 0.55, 0));
        }
    }
}

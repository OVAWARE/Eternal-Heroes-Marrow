package dev.ascendant.client;

import dev.ascendant.client.anim.*;




import net.minecraft.util.Mth;

/** Procedural base layer: idle stances and flight. Written fresh every frame from smoothed motion state. */
public final class Locomotion {
    private static final Pose IDLE = new Pose(), HOVER = new Pose(), BOOST = new Pose();

    private Locomotion() {}

    public static void pose(ClientHero h, float partial, Pose out) {
        out.clear();
        float t = h.age + partial;
        float air = Ease.IN_OUT.at(h.air.at(partial)), boost = Ease.IN_OUT.at(h.boost.at(partial)) * air;


        float running = Ease.IN_OUT.at(h.run.at(partial));
        float idle = h.idle.at(partial) * (1 - air) * (1 - running) * (1 - h.leap.at(partial)) * (1 - h.woven(partial));
        if (idle > 0.001f) out.over(chooseIdle(h, t, partial), idle);
        if (air > 0.001f) out.over(chooseAir(h, t, partial), air);
        if (boost > 0.001f) out.over(chooseBoost(h, t, partial), boost);
        if (running > 0.001f) out.over(sprint(h, partial), running);
        float leap = Ease.IN_OUT.at(h.leap.at(partial));
        if (leap > 0.001f) out.over(leaping(h, t), leap);
        float soar = Ease.IN_OUT.at(h.soar.at(partial)), swing = Ease.IN_OUT.at(h.swing.at(partial)), cling = Ease.IN_OUT.at(h.cling.at(partial));
        if (soar > 0.001f) out.over(soaring(h, t), soar);
        if (swing > 0.001f) out.over(swinging(h, t), swing);
        if (cling > 0.001f) out.over(climbing(h, partial), cling);
        float carry = Ease.IN_OUT.at(h.carry.at(partial));
        if (carry > 0.001f) {
            // One hand around their throat; both arms out in front once they've become a battering ram.
            float strain = Mth.sin(t * 0.9f) * 1.5f, ram = boost;
            Pose p = IDLE.clear().rArm(Mth.lerp(ram, 125 + strain, 172), 0, Mth.lerp(ram, 19, 6), 0, 2);
            if (ram > 0.01f) {
                p.lArm(172, 0, 6, 0, 2);
                p.w[Pose.L_ARM] = ram;
            }
            out.over(p, carry);
            float wound = Ease.OUT.at(h.wound.at(partial)) * carry;
            if (wound > 0.001f) {
                // Coiled right round, them hanging off the end of it, the other arm sighting along the throw.
                float shake = Mth.sin(t * 2.6f) * 1.6f * wound * wound;
                Pose w = IDLE.clear().torso(-14, -58 + shake, 6).head(6, 0, 0).rArm(148 + shake, 44, 0, 0, 34).lArm(88, 4, 10, 0, 6);
                if (ram < 0.5f) w.rLeg(-16, 9, 36).lLeg(28, 9, 44).move(0, -1.8f, -2.2f);
                w.w[Pose.ROOT] *= 1 - air;
                w.w[Pose.R_LEG] = w.w[Pose.L_LEG] *= 1 - 0.7f * air;
                out.over(w, wound);
            }
        }
        float evading = h.evading(partial);
        if (evading < 1) {
            float bump = Mth.sin(evading * Mth.PI), way = h.evade == 0 ? -1 : h.evade == 1 ? 1 : 0;
            int r = Pose.ROOT * Pose.CH;
            // All the way round when he is lying on the air; only a lean when he is upright.
            out.v[r + 1] += way * 360 * Ease.IN_OUT.at(evading) * boost;
            out.v[r + 2] += way * 34 * bump * (1 - boost);
            if (h.evade == 2) out.v[r] -= 26 * bump;
            if (out.w[Pose.ROOT] < 0.01f) out.w[Pose.ROOT] = bump;
        }
        float spin = h.spin.at(partial);
        if (spin > 0.001f) {
            // Too fast to follow: each arm is drawn somewhere else on its circle every frame.
            float turn = t * 97 % 360;
            out.over(IDLE.clear().torso(6, 0, 0).head(-4, 0, 0).rArm(turn, 8, 6, 0, 0).lArm(turn + 180, 8, 6, 0, 0).rLeg(-16, 8, 14).lLeg(20, 8, 26).move(0, -1.2f, 0), spin);
        }
    }

    /** Paragon on the ground: chest out, fists loose, weight even. */
    public static Pose resolute(float t, float walk) {
        float breathe = Mth.sin(t * 0.07f);
        float still = 1 - walk;
        Pose p = IDLE.clear().torso(-4 - breathe * 0.8f, 0, 0).arms(-7 - breathe, 13 + breathe, 0, 0, 20).rLeg(-2, 5, 1).lLeg(2, 5, 1);
        p.w[Pose.R_ARM] = p.w[Pose.L_ARM] = p.w[Pose.R_LEG] = p.w[Pose.L_LEG] = still;
        return p;
    }

    /** Meridian: hands folded behind him, looking a little over everybody's head. He has all day. */
    public static Pose noon(float t, float walk) {
        float breathe = Mth.sin(t * 0.06f), still = 1 - walk;
        Pose p = IDLE.clear().torso(-5 - breathe * 0.7f, 0, 0).head(5, 0, 0).rArm(-34, 9, 26, 0, 62).lArm(-34, 9, 26, 0, 62).rLeg(-1, 4, 1).lLeg(3, 4, 2);
        p.w[Pose.R_ARM] = p.w[Pose.L_ARM] = p.w[Pose.R_LEG] = p.w[Pose.L_LEG] = still;
        return p;
    }

    /** Crease: a hand in his pocket, weight on one leg, head on one side; the other turns over whatever he has in it. */
    public static Pose pocketed(float t, float walk, boolean full) {
        float breathe = Mth.sin(t * 0.07f), still = 1 - walk;
        Pose p = IDLE.clear().torso(-3 - breathe * 0.7f, 7, 2).head(2, -5, -5).lArm(-6, 16, 0, 0, 34).rLeg(-5, 3, 2).lLeg(4, 6, 6);
        if (full) p.rArm(58 + breathe * 2, 12, 4, 80, 58);
        else p.rArm(10 + breathe, 9, 0, 0, 24);
        p.w[Pose.L_ARM] = p.w[Pose.R_LEG] = p.w[Pose.L_LEG] = still;
        p.w[Pose.R_ARM] = full ? 1 : still;
        return p;
    }

    /** Midnight: bent the wrong way, arms hanging, head on one side. Every so often it jerks round to a new angle, like the hand of a clock. */
    public static Pose midnight(float t, float walk) {
        float tick = t / 28f, f = tick - Mth.floor(tick), snap = Math.min(1, f * 6), still = 1 - walk;
        float a = angle(Mth.floor(tick) - 1), b = angle(Mth.floor(tick)), tilt = Mth.lerp(snap, a, b);
        Pose p = IDLE.clear().torso(20, tilt * 0.4f, -4).head(-16, -tilt * 0.6f, tilt).rArm(14 + Mth.sin(t * 0.05f) * 3, 12, 0, 0, 16).lArm(10 - Mth.sin(t * 0.043f) * 3, 15, 0, 0, 22).rLeg(-12, 6, 22).lLeg(8, 7, 20).move(0, -0.9f, 0);
        p.w[Pose.R_ARM] = p.w[Pose.L_ARM] = p.w[Pose.R_LEG] = p.w[Pose.L_LEG] = still;
        p.w[Pose.ROOT] = still;
        return p;
    }

    private static float angle(int i) { return ((i * 7919) % 5 - 2) * 11; }

    /** Hung from nothing by the back of the neck, swinging. */
    public static Pose pendulum(ClientHero h, float t, float partial) {
        float fwd = Math.clamp(h.localForward.at(partial), -1, 1), side = Math.clamp(h.localSide.at(partial), -1, 1), swing = Mth.sin(t * 0.09f);
        Pose p = HOVER.clear();
        p.torso(12 + 8 * fwd, -side * 8, 0).head(4 - 14 * fwd, 0, 9 * swing);
        p.arms(-12 - 22 * fwd, 24 + 4 * swing, 0, 0, 18).rLeg(6 - 18 * fwd + 4 * swing, 2, 16).lLeg(12 - 20 * fwd - 4 * swing, 3, 28);
        p.root(20 * fwd, 0, -side * 15 + 4 * swing);
        p.move(0, 1.4f + 0.6f * Mth.sin(t * 0.18f), 0);
        return p;
    }

    /** Overdrive standing still, which he is bad at: weight on his toes, fingers flicking, always about to leave. */
    public static Pose ready(float t, float walk) {
        float bounce = Math.abs(Mth.sin(t * 0.16f)), twitch = Mth.sin(t * 0.9f) * Math.max(0, Mth.sin(t * 0.05f));
        Pose p = IDLE.clear().torso(7 + bounce, 5, 0).head(-6, 0, 0).rArm(-12 + twitch * 3, 11, 4, 0, 62 + bounce * 5).lArm(20 - twitch * 3, 10, 4, 0, 72 - bounce * 5)
                .rLeg(-13, 4, 15 + 4 * bounce).lLeg(17, 4, 24 + 4 * bounce);
        for (int b = Pose.R_ARM; b <= Pose.L_LEG; b++) p.w[b] = 1 - walk;
        p.move(0, 0.15f - bounce * 0.5f, 0);
        p.w[Pose.ROOT] = 1 - walk;
        return p;
    }

    /** Malevolent with nothing to kill: chin up, one arm folded inside the robe, looking down at whoever is there. */
    public static Pose sovereign(float t, float walk) {
        float breathe = Mth.sin(t * 0.06f), sway = Mth.sin(t * 0.031f);
        Pose p = IDLE.clear().torso(-6 - breathe * 0.8f, -9, -2 + sway).head(-7, 6, 7 + sway * 1.5f)
                .rArm(-6 - breathe, 15, 0, 0, 16).lArm(34 + breathe, 3, 30, 10, 96).rLeg(-5, 7, 3).lLeg(7, 6, 7);
        for (int b = Pose.R_ARM; b <= Pose.L_LEG; b++) p.w[b] = 1 - walk;
        p.w[Pose.TORSO] = p.w[Pose.HEAD] = 1 - walk * 0.6f;
        return p;
    }

    /** The Knight never stands. It hangs there with its toes pointed, and leans when it wants to be somewhere. */
    public static Pose glide(ClientHero h, float t, float partial, float lift) {
        float fwd = Math.clamp(h.localForward.at(partial), -1, 1), side = Math.clamp(h.localSide.at(partial), -1, 1), up = Math.clamp(h.localUp.at(partial), -1, 1);
        float bob = Mth.sin(t * 0.07f), sway = Mth.sin(t * 0.043f + 1);
        Pose p = HOVER.clear();
        p.torso(-3 + 9 * fwd + bob * 0.8f, -6 - side * 8, sway * 1.4f).head(5 - 4 * bob * 0.3f, 4, -3 + sway);
        p.rArm(-12 - 30 * fwd + bob * 2 - 10 * up, 21 + sway * 2 - 7 * up, 0, 20, 26).lArm(4 - 40 * fwd - bob * 2 - 10 * up, 17 - sway * 2 - 7 * up, 0, 20, 34);
        p.rLeg(3 - 24 * fwd + bob * 2, 2, 10 + 12 * Math.abs(fwd)).lLeg(17 - 34 * fwd - bob * 2, 3, 34 - 6 * fwd);
        p.root(19 * fwd, 0, -side * 14);
        p.move(0, lift + bob * 0.9f, 0);
        return p;
    }

    /** Folded into something with wings: arms straight out, a long slow beat, legs together behind. */
    public static Pose bird(ClientHero h, float t, float partial) {
        float fast = Math.clamp((float) (h.speed - 0.8) / 1.4f, 0, 1), climb = h.climb.at(partial), beat = Mth.sin(t * 0.62f), lag = Mth.sin(t * 0.62f - 0.9f);
        float reach = 20 * (1 - fast * 0.4f) * Math.clamp(0.75f + climb / 60, 0.25f, 1.4f), swept = 14 + 26 * fast + Math.max(0, -climb) * 0.35f;
        Pose p = BOOST.clear();
        p.torso(-6, 0, 0).head(0, 0, 0);
        p.rArm(-beat * reach - 4, 96 - swept, 0, 0, 14 + 12 * lag).lArm(-beat * reach - 4, 96 - swept, 0, 0, 14 + 12 * lag);
        p.rLeg(-6 + lag * 3, -1, 6).lLeg(-10 - lag * 3, -1, 10);
        p.root(86 - climb, h.bank.at(partial), 0);
        p.move(0, beat * -1.4f * (1 - fast * 0.6f), 0);
        return p;
    }

    /** Jevil can't stand still: up and down on bent knees, head going the other way, hands about to do something. */
    public static Pose jester(float t, float walk) {
        float beat = Mth.sin(t * 0.32f), sway = Mth.sin(t * 0.16f), up = Math.abs(sway);
        Pose p = IDLE.clear().torso(9 + 2 * beat, 0, 5 * sway).head(-7 - 2 * beat, 0, -11 * sway).rArm(46 + 9 * sway, 16, 0, 0, 84 + 8 * beat).lArm(46 - 9 * sway, 16, 0, 0, 84 - 8 * beat).rLeg(8 + 5 * sway, 9, 26 - 10 * up).lLeg(8 - 5 * sway, 9, 26 - 10 * up);
        for (int b = Pose.R_ARM; b <= Pose.L_LEG; b++) p.w[b] = b < Pose.R_LEG ? 1 - walk * 0.6f : 1 - walk;
        p.move(0.5f * sway, -0.9f + 0.9f * up, 0);
        p.w[Pose.ROOT] = 1 - walk;
        return p;
    }

    /** Ironclad on the ground: weight even, arms held off the hips by the plating. Nothing sways; servos don't. */
    public static Pose parked(float t, float walk) {
        float breathe = Mth.sin(t * 0.05f), scan = Math.clamp(Mth.sin(t * 0.021f) * 3, -1, 1);
        Pose p = IDLE.clear().torso(-3 - 0.5f * breathe, 0, 0).head(1, 7 * scan, 0).arms(-3, 13, 0, 0, 18).rLeg(-4, 7, 3).lLeg(4, 7, 4);
        for (int b = Pose.R_ARM; b <= Pose.L_LEG; b++) p.w[b] = 1 - walk;
        p.w[Pose.TORSO] = p.w[Pose.HEAD] = 1 - walk * 0.6f;
        return p;
    }

    /** Standing on his own exhaust, palms down to keep it level. */
    public static Pose jets(ClientHero h, float t, float partial) {
        float fwd = Math.clamp(h.localForward.at(partial), -1, 1), side = Math.clamp(h.localSide.at(partial), -1, 1), up = Math.clamp(h.localUp.at(partial), -1, 1);
        float bob = Mth.sin(t * 0.09f), trim = Mth.sin(t * 0.43f) + Mth.sin(t * 0.71f + 1);
        Pose p = HOVER.clear();
        p.torso(-4 + 6 * fwd, -side * 7, side * 3).head(0, 0, 0);
        p.rArm(-14 - 16 * fwd + trim * 1.4f, 30 - 8 * up + 8 * side, 0, 0, 16).lArm(-14 - 16 * fwd - trim * 1.4f, 30 - 8 * up - 8 * side, 0, 0, 16);
        p.rLeg(-4 - 14 * fwd + trim * 0.8f, 4, 10).lLeg(6 - 16 * fwd - trim * 0.8f, 4, 18);
        p.root(28 * fwd, 0, -side * 18);
        p.move(0, 1.1f + bob * 0.9f, 0);
        return p;
    }

    /** Flat out: arms back along the sides, thrust from both ends of him. */
    public static Pose missile(ClientHero h, float t, float partial) {
        float sonic = Ease.IN_OUT.at(h.sonic.at(partial)), shake = (Mth.sin(t * 2.7f) + Mth.sin(t * 4.1f)) * 0.5f, bank = h.bank.at(partial);
        Pose p = BOOST.clear();
        p.torso(-6, 0, 0).head(0, 0, 0);
        p.rArm(-12 + shake + bank * 0.25f, Mth.lerp(sonic, 15, 7), 0, 0, 5).lArm(-12 - shake - bank * 0.25f, Mth.lerp(sonic, 15, 7), 0, 0, 5);
        p.rLeg(-3 + shake * 0.6f, 2, 3).lLeg(-3 - shake * 0.6f, 2, 3);
        p.root(90 - h.climb.at(partial), bank, 0);
        p.move(0, 0, 0);
        return p;
    }

    /** Caldera waiting, which he hates. */
    public static Pose simmer(float t, float walk) {
        float breathe = Mth.sin(t * 0.11f), twitch = Math.max(0, Mth.sin(t * 0.037f) - 0.86f) * 7, tap = Math.max(0, Mth.sin(t * 0.5f)) * Math.max(0, Mth.sin(t * 0.029f + 2) - 0.3f);
        Pose p = IDLE.clear().torso(11 + 1.6f * breathe, 4, 0).head(-7 - breathe, -4 + 10 * twitch, 8 * twitch).rArm(12 + 2 * breathe, 24, 0, 0, 46 + 14 * twitch).lArm(12 + 2 * breathe, 24, 0, 0, 46 + 14 * twitch)
                .rLeg(-6 + 10 * tap, 10, 12).lLeg(8, 10, 14);
        for (int b = Pose.R_ARM; b <= Pose.L_LEG; b++) p.w[b] = b < Pose.R_LEG ? 1 - walk * 0.5f : 1 - walk;
        p.w[Pose.TORSO] = p.w[Pose.HEAD] = 1 - walk * 0.4f;
        p.move(0, -0.7f + 0.2f * breathe, 0);
        p.w[Pose.ROOT] = 1 - walk;
        return p;
    }

    /** Arms folded, on his rock. */
    public static Pose perched(ClientHero h, float t, float partial) {
        float fwd = Math.clamp(h.localForward.at(partial), -1, 1), side = Math.clamp(h.localSide.at(partial), -1, 1), sway = Mth.sin(t * 0.06f);
        Pose p = HOVER.clear();
        p.torso(4 + 8 * fwd, -side * 8, 2 * sway - side * 5).head(-4 - 4 * fwd, 0, 0);
        p.rArm(48, 0, 36, 0, 92).lArm(42, 0, 40, 0, 96);
        p.rLeg(-6 - 6 * Math.abs(fwd), 11, 12 + 8 * Math.abs(fwd)).lLeg(8 + 6 * Math.abs(fwd), 11, 14 + 8 * Math.abs(fwd));
        p.root(6 * fwd, 0, -side * 7 + 2 * sway);
        p.move(0, -0.5f, 0);
        return p;
    }

    /** Side on and low, the way anybody stands on something moving this fast. */
    public static Pose surf(ClientHero h, float t, float partial) {
        float bank = h.bank.at(partial), climb = h.climb.at(partial), wob = Mth.sin(t * 0.7f) * 0.8f;
        Pose p = BOOST.clear();
        p.torso(24, 34, 0).head(-12, 0, 0).rArm(30 + wob, 64, 0, 0, 26).lArm(66 - wob, 40, 0, 0, 20).rLeg(-24, 12, 40).lLeg(38, 10, 58);
        p.root(12 - climb * 0.25f, bank * 0.7f, 0);
        p.move(0, -2.4f + 0.2f * wob, 0);
        return p;
    }

    /** Bouncing on nothing, legs crossed, as if there were a chair. */
    public static Pose bobbing(ClientHero h, float t, float partial) {
        float fwd = Math.clamp(h.localForward.at(partial), -1, 1), side = Math.clamp(h.localSide.at(partial), -1, 1), beat = Mth.sin(t * 0.22f), sway = Mth.sin(t * 0.11f);
        Pose p = HOVER.clear();
        p.torso(8 + 8 * fwd, -side * 9, 6 * sway).head(-10 - 6 * fwd, 0, -12 * sway);
        p.rArm(40 - 30 * fwd + 8 * beat, 46 + 8 * sway, 0, 0, 56).lArm(40 - 30 * fwd - 8 * beat, 46 - 8 * sway, 0, 0, 56);
        p.rLeg(62 - 50 * fwd, 14, 92 - 26 * fwd + 6 * beat).lLeg(54 - 50 * fwd, 14, 96 - 20 * fwd - 6 * beat);
        p.root(18 * fwd, 0, -side * 15 + 4 * sway);
        p.move(0, 1.5f * beat, 0);
        return p;
    }

    /** Gloam at rest: a bit hunched, hands out of the way in the coat, and always listening to something. */
    public static Pose lurk(float t, float walk) {
        float breathe = Mth.sin(t * 0.07f), hark = Math.max(0, Mth.sin(t * 0.023f) - 0.4f) * 1.6f;
        Pose p = IDLE.clear().torso(7 + breathe, -10, 2).head(4 + breathe, 8 + hark * 14, 5 + hark * 7).rArm(16 + breathe, 8, 6, 20, 58).lArm(4 - breathe, 15, 0, 0, 30).rLeg(-7, 5, 8).lLeg(10, 6, 14);
        for (int b = Pose.R_ARM; b <= Pose.L_LEG; b++) p.w[b] = 1 - walk;
        p.move(0, -0.5f, 0);
        p.w[Pose.ROOT] = 1 - walk;
        return p;
    }

    /** Held up by the shoulders: everything below them just swings. */
    public static Pose hang(ClientHero h, float t, float partial) {
        float fwd = Math.clamp(h.localForward.at(partial), -1, 1), side = Math.clamp(h.localSide.at(partial), -1, 1), beat = Mth.sin(t * 0.52f - 0.7f), sway = Mth.sin(t * 0.06f);
        Pose p = HOVER.clear();
        p.torso(2 + 5 * fwd, -side * 7, sway * 2).head(-2 - 8 * fwd, 0, -sway * 2);
        p.rArm(168, 12, 0, 0, 34 + 3 * beat).lArm(-6 - 14 * fwd + 3 * sway, 17 + 3 * beat, 0, 0, 24);
        p.rLeg(-4 - 20 * fwd + 4 * sway, 3, 14 + 8 * Math.abs(fwd) + 3 * beat).lLeg(10 - 24 * fwd - 4 * sway, 3, 34 - 3 * beat);
        p.root(17 * fwd, 0, -side * 13);
        p.move(0, 0.9f * beat, 0);
        return p;
    }

    /** At speed: both hands up on its legs, streaming out behind. */
    public static Pose borne(ClientHero h, float t, float partial) {
        float fast = Math.clamp((float) (h.speed - 0.7) / 1.0f, 0, 1), climb = h.climb.at(partial), flap = Mth.sin(t * 0.6f - 0.7f) * (1 - fast * 0.6f), trail = Mth.sin(t * 0.34f);
        Pose p = BOOST.clear();
        p.torso(6, 0, 0).head(-26 - 8 * fast, 0, 0).arms(160, 8, 0, 0, 24);
        p.rLeg(-16 - 8 * fast + trail * 4, 3, 22 + 5 * trail).lLeg(-8 - 10 * fast - trail * 4, 3, 32 - 5 * trail);
        p.root(30 + 16 * fast - climb * 0.35f, h.bank.at(partial), 0);
        p.move(0, flap, 0);
        return p;
    }

    /** Weaver at rest: weight on the back foot, hip out, a needle going round and round in the fingers of one hand. */
    public static Pose tailor(float t, float walk) {
        float breathe = Mth.sin(t * 0.075f), sway = Mth.sin(t * 0.037f), spin = Mth.sin(t * 0.5f);
        Pose p = IDLE.clear().torso(3 + breathe * 0.8f, 16, -4 - sway).head(1, -12, 5 + sway * 2)
                .rArm(48 + spin * 1.5f, 4, 14, 0, 72 + spin * 4).lArm(-20, 30 + breathe, 0, 50, 84).rLeg(12, 5, 20).lLeg(-9, 7, 9);
        for (int b = Pose.R_ARM; b <= Pose.L_LEG; b++) p.w[b] = 1 - walk;
        p.w[Pose.TORSO] = p.w[Pose.HEAD] = 1 - walk * 0.7f;
        p.move(0, -0.35f, 0);
        p.w[Pose.ROOT] = 1 - walk;
        return p;
    }

    /** Up a thread hand over hand, laid out along it: one arm reaching while the other hauls down past the chest. */
    public static Pose swinging(ClientHero h, float t) {
        double flat = h.velocity.horizontalDistance();
        float steep = Math.clamp((float) (Mth.atan2(h.velocity.y, flat) * Mth.RAD_TO_DEG), -10, 90), lean = 62 * (1 - Math.max(0, steep) / 90), up = 90 + Math.max(0, steep) + lean;
        float pull = Mth.sin(t * 0.62f), r = 0.5f + 0.5f * pull, l = 1 - r;
        Pose p = BOOST.clear();
        p.torso(-6, 15 * pull, -5 * pull).head(-lean * 0.5f, 0, 0);
        p.rArm(up - 74 * l, 5, 6, 0, 6 + 104 * l).lArm(up - 74 * r, 5, 6, 0, 6 + 104 * r);
        p.rLeg(18 + 34 * l, 4, 22 + 62 * l).lLeg(18 + 34 * r, 4, 22 + 62 * r);
        p.root(lean, 0, Math.clamp(h.localSide.get(), -1, 1) * -12);
        p.move(0, 0, 0);
        return p;
    }

    /** Nothing holding him up, and no hurry about it. */
    public static Pose soaring(ClientHero h, float t) {
        float fall = Math.clamp((float) -h.velocity.y / 0.7f + 0.2f, 0, 1), rise = 1 - fall, flap = Mth.sin(t * 1.3f) * 2;
        Pose p = BOOST.clear();
        p.torso(Mth.lerp(fall, -14, 14), 0, 0).head(-8, 0, 0);
        p.rArm(Mth.lerp(fall, 30, 34) + flap, Mth.lerp(fall, 62, 94), 0, 0, Mth.lerp(fall, 24, 10)).lArm(Mth.lerp(fall, -24, 30) - flap, Mth.lerp(fall, 70, 94), 0, 0, Mth.lerp(fall, 18, 10));
        p.rLeg(Mth.lerp(fall, 58, -14), 7, Mth.lerp(fall, 100, 42)).lLeg(Mth.lerp(fall, -18, 10), 7, Mth.lerp(fall, 26, 70));
        p.root(Mth.lerp(fall, -6, 34), 0, -Math.clamp(h.localSide.get(), -1, 1) * 12);
        p.move(0, 0, 0);
        return p;
    }

    /** Fingers and toes, knees wide, close in against the wall; reaching with one side and pushing with the other. */
    public static Pose climbing(ClientHero h, float partial) {
        float s = Mth.sin(h.stride.at(partial));
        Pose p = BOOST.clear();
        p.torso(12, 7 * s, 4 * s).head(-14, 0, 0);
        p.rArm(142 + 26 * s, 20, 0, 0, 50 - 34 * s).lArm(142 - 26 * s, 20, 0, 0, 50 + 34 * s);
        p.rLeg(66 - 26 * s, 34, 104 - 34 * s).lLeg(66 + 26 * s, 34, 104 + 34 * s);
        p.root(-4, 0, 4 * s);
        p.move(0, 1 + 0.4f * Math.abs(s), 1.4f);
        return p;
    }

    /** Going up, everything trails; coming down, he's already aiming the landing. */
    public static Pose leaping(ClientHero h, float t) {
        float up = Math.clamp((float) h.velocity.y / 0.9f, -1, 1), fall = Math.clamp(-up + 0.15f, 0, 1), rise = 1 - fall, flap = Mth.sin(t * 1.7f) * 1.5f;
        Pose p = BOOST.clear();
        p.torso(Mth.lerp(fall, 12, 22), Mth.lerp(fall, -10, 14), 0).head(-10, 0, 0);
        p.rArm(-38 * rise + 96 * fall + flap, 26 + 26 * fall, 0, 0, 24 + 40 * fall).lArm(-56 * rise - 30 * fall - flap, 30 + 20 * fall, 0, 0, 20);
        p.rLeg(Mth.lerp(fall, 62, 34), 6, Mth.lerp(fall, 98, 62)).lLeg(Mth.lerp(fall, -26, 8), 5, Mth.lerp(fall, 34, 80));
        p.root(Mth.lerp(fall, 14, 8), 0, 0);
        p.move(0, 0, 0);
        return p;
    }

    /** Flat out: low, long strides that get lower with speed. Up a wall he leans back until it is the floor. */
    public static Pose sprint(ClientHero h, float partial) {
        float a = h.stride.at(partial), s = Mth.sin(a), c = Mth.cos(a), fast = Math.clamp((float) (h.speed - 0.4) / 1.8f, 0, 1), wall = Ease.IN_OUT.at(h.wall.at(partial));
        Pose p = BOOST.clear();
        p.torso(16 + 13 * fast, 13 * s, 0).head(-10 - 12 * fast + 14 * wall, 0, 0);
        p.rLeg(22 + 62 * s, 1, 18 + 88 * Math.max(0, c)).lLeg(22 - 62 * s, 1, 18 + 88 * Math.max(0, -c));
        p.rArm(-2 - 70 * s, 8, 10, 0, 94 - 10 * s).lArm(-2 + 70 * s, 8, 10, 0, 94 + 10 * s);
        p.root(8 + 14 * fast - 100 * wall, 0, h.bank.at(partial) * 0.75f);
        p.move(0, -0.6f * fast + 1.7f * Math.abs(c), 0);
        return p;
    }

    /** Limitless on the ground: hands in pockets, unbothered, walking or not. */
    public static Pose pockets(float t, float walk) {
        float breathe = Mth.sin(t * 0.06f);
        Pose p = IDLE.clear().torso(-3 - breathe * 0.6f, 0, 1.5f).head(0, 0, 3)
                .arms(-14 + breathe * 0.6f, 13, 0, 0, 42).rLeg(-3, 3, 4).lLeg(3, 2, 0);
        p.w[Pose.R_LEG] = p.w[Pose.L_LEG] = 1 - walk;
        return p;
    }

    /** Sans on the ground. He could stand up straighter, and doesn't. */
    /** Frisk, waiting to see what everybody is going to do. */
    public static Pose quiet(float t, float walk) {
        float breathe = Mth.sin(t * 0.055f), look = Mth.sin(t * 0.013f);
        Pose p = IDLE.clear().torso(1 + breathe * 0.7f, 0, 0).head(3 * Math.max(0, Mth.sin(t * 0.019f)), 9 * look * look * look, 2.5f * Mth.sin(t * 0.017f))
                .rArm(4 - breathe * 0.8f, 6, 0, 0, 22).lArm(2 - breathe * 0.8f, 6, 0, 0, 10).rLeg(-1, 2, 1).lLeg(1, 2, 1).move(0, 0, 0);
        p.w[Pose.R_LEG] = p.w[Pose.L_LEG] = 1 - walk;
        return p;
    }

    public static Pose slouch(float t, float walk) {
        float breathe = Mth.sin(t * 0.05f), nod = Math.max(0, Mth.sin(t * 0.021f));
        Pose p = IDLE.clear().torso(5 + breathe * 0.8f, 0, 0).head(-2 + 5 * nod * nod, 0, 2 * Mth.sin(t * 0.017f))
                .arms(-10 + breathe * 0.8f, 15, 0, 0, 50).rLeg(-2, 5, 3).lLeg(2, 5, 2).move(0, -0.2f, 0);
        p.w[Pose.R_LEG] = p.w[Pose.L_LEG] = 1 - walk;
        return p;
    }

    /** Flowery on the ground: hand on hip, weight on one leg, aware of being looked at. */
    public static Pose showman(float t, float walk) {
        float breathe = Mth.sin(t * 0.07f), sway = Mth.sin(t * 0.035f);
        Pose p = IDLE.clear().torso(-3 - breathe * 0.6f, 6, 3 + sway).head(-2, -4, -5 - sway * 1.5f)
                .rArm(-16, 34 + breathe, 0, 62, 88).lArm(-4 + breathe, 11, 0, 0, 16).rLeg(2, 2, 0).lLeg(9, 8, 14);
        for (int b = Pose.R_ARM; b <= Pose.L_LEG; b++) p.w[b] = 1 - walk;
        p.w[Pose.TORSO] = 1 - walk * 0.7f;
        return p;
    }

    /** Hanging upright in the air like something on display: toes down, one knee drawn up, a hand held out. */
    public static Pose levitate(ClientHero h, float t, float partial) {
        float side = h.localSide.at(partial), f = Math.clamp(h.localForward.at(partial), -1, 1);
        float bob = Mth.sin(t * 0.055f), sway = Mth.sin(t * 0.037f + 1);
        Pose p = HOVER.clear();
        p.torso(-5 + 5 * f + bob, 5 - side * 6, 2 + sway * 1.5f).head(-3, 0, -4 - sway * 2);
        p.rArm(-14 - 8 * f, 33 + bob * 2, 0, 60, 86).lArm(26 + sway * 5 - 20 * f, 42 + bob * 4, 0, -50, 34);
        p.rLeg(30 - 22 * f + bob * 2, 2, 66 - 12 * bob).lLeg(-5 - 10 * f - bob * 2, 2, 8);
        p.root(13 * f, 0, -side * 10 + sway);
        p.move(0, 2 + bob * 2.2f, 0);
        return p;
    }

    /** A flat-out sprint across nothing at all. */
    public static Pose run(ClientHero h, float partial) {
        float a = h.stride.at(partial), s = Mth.sin(a), c = Mth.cos(a), climb = Math.clamp(h.climb.at(partial), -50, 50);
        Pose p = BOOST.clear();
        p.torso(17, 15 * s, 0).head(-12, 0, 0);
        // Knees fold while a leg swings forward and open out as it drives back.
        p.rLeg(20 + 58 * s, 1, 16 + 84 * Math.max(0, c)).lLeg(20 - 58 * s, 1, 16 + 84 * Math.max(0, -c));
        p.rArm(4 - 62 * s, 10, 8, 0, 88 - 14 * s).lArm(4 + 62 * s, 10, 8, 0, 88 + 14 * s);
        p.root(10 - climb * 0.35f, 0, h.bank.at(partial) * 0.42f);
        p.move(0, 0.6f + 1.8f * Math.abs(c), 0);
        return p;
    }

    public static Pose hover(ClientHero h, float t, float partial) {
        float fwd = h.localForward.at(partial), side = h.localSide.at(partial), up = h.localUp.at(partial);
        float bob = Mth.sin(t * 0.085f), sway = Mth.sin(t * 0.053f + 1);
        float go = Math.clamp(Math.abs(fwd) + Math.abs(side) * 0.6f, 0, 1), f = Math.clamp(fwd, -1, 1);
        Pose p = HOVER.clear();
        p.torso(-5 + 9 * f, -side * 8, side * 3 + sway * 0.8f).head(0, 0, 0);
        // One knee drawn up at rest; both legs stream behind once moving.
        p.rLeg(-7 - 16 * f + bob * 1.6f, 2, 9 + 14 * go).lLeg(Mth.lerp(go, 24, -20 * f) - bob * 2.2f, 3, Mth.lerp(go, 54, 26));
        float lift = Math.clamp(up, -1, 1);
        p.arms(-9 - 20 * f - 8 * lift + bob * 2, 17 + 6 * go + sway * 1.6f - 6 * lift, 0, 0, 24 - 8 * go);
        p.root(26 * f, 0, -side * 17);
        p.move(0, 1.2f + bob * 1.1f, 0);
        return p;
    }

    public static Pose drift(ClientHero h, float t, float partial) {
        float fwd = h.localForward.at(partial), side = h.localSide.at(partial);
        float bob = Mth.sin(t * 0.06f), sway = Mth.sin(t * 0.041f + 2);
        float f = Math.clamp(fwd, -1, 1);
        Pose p = HOVER.clear();
        p.torso(-6 + 5 * f, -side * 6, sway * 1.2f).head(0, 0, 3 + sway);
        // Reclined with ankles crossed, hands never leaving the pockets.
        p.rLeg(14 - 18 * f + bob * 1.5f, -3, 26).lLeg(5 - 16 * f + bob, -2, 9);
        p.arms(-15, 13, 0, 0, 44);
        p.root(-9 + 27 * f, 0, -side * 13 + sway);
        p.move(0, 1.5f + bob * 1.6f, 0);
        return p;
    }

    public static Pose boost(ClientHero h, float t, float partial) {
        float sonic = Ease.IN_OUT.at(h.sonic.at(partial));
        float shake = (Mth.sin(t * 2.9f) + Mth.sin(t * 4.3f)) * 0.5f * (0.4f + sonic);
        Pose p = BOOST.clear();
        p.torso(-7, 0, 0).head(0, 0, 0);
        // Subsonic: one fist leads. Past the barrier both do, tight to the head.
        p.rArm(174 + shake * 0.6f, Mth.lerp(sonic, 1, -3), 0, 0, 3);
        float l = sonic;
        p.lArm(Mth.lerp(l, -10, 174) - shake * 0.6f, Mth.lerp(l, 10, -3), 0, 0, Mth.lerp(l, 12, 3));
        p.rLeg(-5 + shake, 1.5f, 5 - 3 * sonic).lLeg(-1 - shake + 7 * (1 - sonic), 1.5f, 5 + 20 * (1 - sonic));
        p.root(90 - h.climb.at(partial), h.bank.at(partial), 0);
        p.move(0, 0, 0);
        return p;
    }

    private static Pose chooseIdle(ClientHero h, float t, float partial) {
        return switch(h.data.hero().id()) {
            case "caldera" -> simmer(t, h.walk.at(partial));
            case "crease" -> pocketed(t, h.walk.at(partial), h.data.omega > 0);
            case "flowery" -> showman(t, h.walk.at(partial));
            case "frisk" -> quiet(t, h.walk.at(partial));
            case "gloam" -> lurk(t, h.walk.at(partial));
            case "ironclad" -> parked(t, h.walk.at(partial));
            case "jevil" -> jester(t, h.walk.at(partial));
            case "knight" -> glide(h, t, partial, 3.4f);
            case "limitless" -> pockets(t, h.walk.at(partial));
            case "malevolent" -> sovereign(t, h.walk.at(partial));
            case "meridian" -> h.dark.at(partial) > 0.5f ? midnight(t, h.walk.at(partial)) : noon(t, h.walk.at(partial));
            case "overdrive" -> ready(t, h.walk.at(partial));
            case "sans" -> slouch(t, h.walk.at(partial));
            case "weaver" -> tailor(t, h.walk.at(partial));
            default -> resolute(t, h.walk.at(partial));
        };
    }

    private static Pose chooseAir(ClientHero h, float t, float partial) {
        return switch(h.data.hero().id()) {
            case "caldera" -> perched(h, t, partial);
            case "flowery" -> levitate(h, t, partial);
            case "gloam" -> hang(h, t, partial);
            case "ironclad" -> jets(h, t, partial);
            case "jevil" -> bobbing(h, t, partial);
            case "knight" -> glide(h, t, partial, 1.2f);
            case "limitless" -> drift(h, t, partial);
            case "meridian" -> h.dark.at(partial) > 0.5f ? pendulum(h, t, partial) : hover(h, t, partial);
            default -> hover(h, t, partial);
        };
    }

    private static Pose chooseBoost(ClientHero h, float t, float partial) {
        return switch(h.data.hero().id()) {
            case "caldera" -> surf(h, t, partial);
            case "flowery" -> run(h, partial);
            case "gloam" -> borne(h, t, partial);
            case "ironclad" -> missile(h, t, partial);
            case "knight" -> bird(h, t, partial);
            default -> boost(h, t, partial);
        };
    }
}

package dev.ascendant.client.anim;

import dev.ascendant.hero.flowery.FloweryAbilities;
import dev.ascendant.hero.limitless.LimitlessAbilities;
import dev.ascendant.hero.caldera.CalderaAbilities;
import dev.ascendant.hero.ironclad.IroncladAbilities;
import dev.ascendant.hero.malevolent.MalevolentAbilities;
import dev.ascendant.hero.paragon.ParagonAbilities;

import java.util.HashMap;
import java.util.Map;

/** Every hand-keyed animation in the mod. Contact frames line up with the server timings in the ability classes. */
public final class Clips {
    private static final Map<String, Clip> ALL = new HashMap<>();

    private Clips() {}

    public static Clip get(String name) { return ALL.get(name); }

    private static Clip add(Clip c) { ALL.put(c.name, c); return c; }

    private static void swing(int hands, float contact, String... names) {
        for (String n : names) java.util.Objects.requireNonNull(ALL.get(n), n).swing(hands, contact);
    }

    static {
        // ---- melee: contact at tick 3
        Clip right = add(new Clip("punch_right").fade(0.6f, 4)
                .key(0, p -> p.torso(4, -28, 0).head(0, 0, 0).rArm(28, 26, 0, 0, 118).lArm(62, 14, 22, 0, 88).rLeg(-14, 4, 14).lLeg(16, 4, 14).move(0, -0.6f, -1))
                .key(1.4f, Ease.OUT, p -> p.torso(2, -38, 0).head(0, 0, 0).rArm(14, 34, 0, 0, 128).lArm(72, 12, 26, 0, 80).rLeg(-18, 4, 18).lLeg(20, 4, 20).move(0, -1, -1.5f))
                .key(3, Ease.SNAP, p -> p.torso(14, 46, -4).head(-4, 0, 0).rArm(92, 0, 16, 0, 0).lArm(24, 22, 8, 0, 122).rLeg(-26, 3, 10).lLeg(30, 3, 34).move(0, -1.6f, 3.5f))
                .key(4.6f, Ease.LINEAR, p -> p.torso(15, 50, -5).head(-4, 0, 0).rArm(92, 0, 20, 0, 2).lArm(20, 24, 8, 0, 124).rLeg(-27, 3, 10).lLeg(31, 3, 36).move(0, -1.7f, 3.8f))
                .key(8, p -> p.torso(4, 10, 0).head(0, 0, 0).rArm(48, 12, 14, 0, 84).lArm(48, 14, 18, 0, 92).rLeg(-8, 3, 8).lLeg(10, 3, 10).move(0, -0.5f, 0.5f)));
        right.fp(new Clip("punch_right_fp").fade(0.5f, 4)
                .key(0, p -> p.rArm(60, 26, 4, 0, 70).lArm(76, 10, 20, 0, 60))
                .key(1.4f, Ease.OUT, p -> p.rArm(44, 34, 0, 0, 96).rArmMove(1, 1, -2).lArm(80, 10, 22, 0, 62))
                .key(3, Ease.SNAP, p -> p.rArm(103, 0, 24, 20, 0).rArmMove(-1.5f, 0.6f, 9).lArm(54, 22, 10, 0, 90).lArmMove(0, -2, -2))
                .key(4.4f, Ease.LINEAR, p -> p.rArm(103, 0, 27, 24, 2).rArmMove(-1.5f, 0.6f, 9.6f).lArm(52, 22, 10, 0, 92).lArmMove(0, -2, -2))
                .key(8, p -> p.rArm(66, 14, 12, 0, 56).lArm(70, 12, 18, 0, 66)));
        add(right.mirrored("punch_left"));

        // Rising finisher: contact at tick 5
        add(new Clip("punch_finisher").fade(0.8f, 6)
                .key(0, p -> p.torso(18, -30, 4).head(-8, 0, 0).rArm(-8, 22, 0, 0, 92).lArm(66, 12, 24, 0, 92).rLeg(-6, 6, 38).lLeg(28, 6, 44).move(0, -2.4f, 0))
                .key(3, Ease.OUT, p -> p.torso(26, -48, 8).head(-14, 0, 0).rArm(-34, 26, 0, 0, 84).lArm(74, 12, 28, 0, 84).rLeg(-4, 6, 52).lLeg(38, 6, 58).move(0, -3.6f, -1))
                .key(5, Ease.SNAP, p -> p.torso(-10, 44, -8).head(-10, 0, 0).rArm(142, 2, 14, 0, 26).lArm(4, 30, 0, 0, 104).rLeg(-24, 4, 8).lLeg(18, 4, 6).move(0, 2.2f, 4))
                .key(8, Ease.LINEAR, p -> p.torso(-13, 50, -9).head(-10, 0, 0).rArm(152, 2, 16, 0, 20).lArm(0, 32, 0, 0, 106).rLeg(-27, 4, 8).lLeg(16, 4, 6).move(0, 2.6f, 4))
                .key(14, p -> p.torso(2, 8, 0).head(0, 0, 0).rArm(40, 14, 10, 0, 70).lArm(40, 14, 14, 0, 80).rLeg(-6, 3, 6).lLeg(8, 3, 8).move(0, 0, 0))
                .fp(new Clip("punch_finisher_fp").fade(0.6f, 5)
                        .key(0, p -> p.rArm(40, 20, 0, 0, 70).rArmMove(0, -2, 0).lArm(78, 10, 22, 0, 62))
                        .key(3, Ease.OUT, p -> p.rArm(24, 24, 0, 0, 84).rArmMove(1, -4, -1).lArm(84, 10, 26, 0, 60))
                        .key(5, Ease.SNAP, p -> p.rArm(118, 0, 24, 30, 22).rArmMove(-3, 4, 5).lArm(50, 26, 6, 0, 90).lArmMove(1, -4, -2))
                        .key(8, Ease.LINEAR, p -> p.rArm(126, 0, 26, 30, 18).rArmMove(-3, 5, 5).lArm(48, 26, 6, 0, 90).lArmMove(1, -4, -2))
                        .key(14, p -> p.rArm(66, 14, 12, 0, 56).lArm(66, 14, 14, 0, 66))));

        // Low to the ribs: contact at tick 3, leaves the left hand high for the launcher that follows.
        add(new Clip("body_hook").fade(0.6f, 5)
                .key(0, p -> p.torso(20, -34, 10).head(-6, 0, 0).rArm(24, 48, 0, 0, 96).lArm(84, 12, 22, 0, 96).rLeg(-22, 6, 34).lLeg(26, 6, 40).move(0, -2.4f, 0))
                .key(1.4f, Ease.OUT, p -> p.torso(24, -52, 14).head(-8, 0, 0).rArm(16, 62, 0, 0, 92).lArm(88, 12, 24, 0, 94).rLeg(-24, 6, 40).lLeg(30, 6, 46).move(-0.5f, -3, -0.5f))
                .key(3, Ease.SNAP, p -> p.torso(18, 58, -10).head(-8, 0, 0).rArm(70, 0, 46, 0, 78).lArm(78, 14, 20, 0, 104).rLeg(-28, 4, 26).lLeg(34, 5, 40).move(0.6f, -2.4f, 3))
                .key(5, Ease.LINEAR, p -> p.torso(18, 64, -11).head(-8, 0, 0).rArm(68, 0, 54, 0, 80).lArm(76, 14, 20, 0, 104).rLeg(-28, 4, 26).lLeg(34, 5, 41).move(0.6f, -2.4f, 3.2f))
                .key(9, p -> p.torso(10, 6, 0).head(0, 0, 0).rArm(44, 16, 8, 0, 80).lArm(56, 14, 18, 0, 92).rLeg(-12, 4, 18).lLeg(16, 4, 22).move(0, -1.2f, 1))
                .fp(new Clip("body_hook_fp").fade(0.5f, 5)
                        .key(0, p -> p.rArm(52, 44, 0, 0, 70).rArmMove(2, -2, 0).lArm(82, 10, 22, 0, 60))
                        .key(1.4f, Ease.OUT, p -> p.rArm(46, 56, 0, 0, 74).rArmMove(3, -3, -1).lArm(84, 10, 24, 0, 60))
                        .key(3, Ease.SNAP, p -> p.rArm(80, 0, 52, 40, 58).rArmMove(-1, 0.4f, 6).lArm(78, 12, 18, 0, 66).lArmMove(0, -1, -1))
                        .key(5, Ease.LINEAR, p -> p.rArm(79, 0, 60, 40, 60).rArmMove(-1.6f, 0.4f, 6).lArm(78, 12, 18, 0, 66).lArmMove(0, -1, -1))
                        .key(9, p -> p.rArm(68, 14, 12, 0, 50).lArm(68, 14, 14, 0, 66).lArmMove(0, -3, 0))));

        // Both fists, straight down: contact at tick 5
        add(new Clip("hammer").fade(0.8f, 7)
                .key(0, p -> p.torso(-8, 0, 0).head(4, 0, 0).arms(120, 4, 16, 0, 60).rLeg(-14, 6, 30).lLeg(10, 6, 40).move(0, 0.4f, 0))
                .key(3, Ease.OUT, p -> p.torso(-26, 0, 0).head(14, 0, 0).arms(196, 0, 20, 0, 54).rLeg(-22, 6, 50).lLeg(20, 6, 62).move(0, 1.4f, -2))
                .key(5, Ease.SNAP, p -> p.torso(46, 0, 0).head(-22, 0, 0).arms(58, 0, 24, 0, 6).rLeg(-34, 5, 30).lLeg(34, 5, 36).move(0, -2.6f, 3.5f))
                .key(9, Ease.LINEAR, p -> p.torso(50, 0, 0).head(-24, 0, 0).arms(50, 0, 25, 0, 6).rLeg(-35, 5, 32).lLeg(35, 5, 38).move(0, -2.9f, 3.7f))
                .key(15, p -> p.torso(6, 0, 0).head(0, 0, 0).arms(34, 14, 8, 0, 60).rLeg(-8, 4, 10).lLeg(10, 4, 12).move(0, -0.6f, 0.5f))
                .fp(new Clip("hammer_fp").fade(0.6f, 6)
                        .key(0, p -> p.arms(118, 0, 18, 20, 50).rArmMove(-1, 1, 1).lArmMove(1, 1, 1))
                        .key(3, Ease.OUT, p -> p.arms(150, 0, 20, 20, 44).rArmMove(-1.5f, 4, 0).lArmMove(1.5f, 4, 0))
                        .key(5, Ease.SNAP, p -> p.arms(84, 0, 27, 20, 4).rArmMove(-2.4f, 0.2f, 7).lArmMove(2.4f, 0.2f, 7))
                        .key(9, Ease.LINEAR, p -> p.arms(78, 0, 27, 20, 4).rArmMove(-2.4f, -0.4f, 7).lArmMove(2.4f, -0.4f, 7))
                        .key(15, p -> p.arms(66, 14, 12, 0, 52).rArmMove(0.5f, -2, 0).lArmMove(0, -6, 0))));

        // Covering ground with a fist cocked. Interrupted by the strike it leads into.
        add(new Clip("dash").fade(1, 4)
                .key(0, p -> p.torso(30, -34, 0).head(-20, 0, 0).rArm(20, 40, 0, 0, 112).lArm(96, 4, 16, 0, 10).rLeg(-38, 5, 60).lLeg(34, 5, 30).move(0, -1.4f, 0))
                .key(20, Ease.LINEAR, p -> p.torso(36, -40, 0).head(-24, 0, 0).rArm(14, 46, 0, 0, 118).lArm(100, 4, 16, 0, 6).rLeg(-42, 5, 66).lLeg(38, 5, 34).move(0, -1.2f, 0))
                .fp(new Clip("dash_fp").fade(1, 4)
                        .key(0, p -> p.rArm(56, 34, 0, 0, 84).rArmMove(2, -1, -1).lArm(94, 2, 20, 20, 4).lArmMove(0, 0, 4))
                        .key(20, Ease.LINEAR, p -> p.rArm(52, 38, 0, 0, 90).rArmMove(2.4f, -1, -2).lArm(96, 2, 20, 20, 4).lArmMove(0, 0.4f, 5))));

        add(new Clip("grab").fade(0.5f, 6)
                .key(0, p -> p.torso(6, -14, 0).head(0, 0, 0).rArm(60, 24, 0, 0, 70).lArm(10, 16, 0, 0, 40))
                .key(2, Ease.SNAP, p -> p.torso(14, 34, 0).head(-4, 0, 0).rArm(108, 0, 26, 0, 0).lArm(-8, 20, 0, 0, 50).rLeg(-18, 4, 10).lLeg(20, 4, 20).move(0, -0.8f, 2))
                .key(7, Ease.OUT, p -> p.torso(0, 14, 0).head(0, 0, 0).rArm(125, 0, 22, 0, 2).lArm(-4, 16, 0, 0, 36).rLeg(-4, 4, 4).lLeg(6, 4, 6).move(0, 0, 0))
                .fp(new Clip("grab_fp").fade(0.4f, 5)
                        .key(0, p -> p.rArm(70, 24, 6, 0, 60))
                        .key(2, Ease.SNAP, p -> p.rArm(102, 0, 22, 30, 0).rArmMove(-1, 1, 9))
                        .key(7, Ease.OUT, p -> p.rArm(100, 0, 17, 30, 2).rArmMove(-0.5f, 1.2f, 6))));

        // The free hand, while the other keeps its grip: contact at tick 3
        add(new Clip("pummel").fade(0.6f, 4)
                .key(0, p -> p.torso(2, 10, 0).lArm(10, 30, 0, 0, 100))
                .key(1.5f, Ease.OUT, p -> p.torso(-2, 18, 0).lArm(-24, 26, 0, 0, 122))
                .key(3, Ease.SNAP, p -> p.torso(6, -10, 0).lArm(70, 0, 16, 0, 14).lArmMove(0, 0, -1))
                .key(5, Ease.LINEAR, p -> p.torso(7, -12, 0).lArm(72, 0, 18, 0, 16).lArmMove(0, 0, -1))
                .key(9, p -> p.torso(0, 6, 0).lArm(6, 16, 0, 0, 60))
                .fp(new Clip("pummel_fp").fade(0.5f, 4)
                        .key(0, p -> p.lArm(64, 22, 6, 20, 80).lArmMove(-1, -4, 0))
                        .key(1.5f, Ease.OUT, p -> p.lArm(56, 28, 4, 20, 96).lArmMove(-2, -3, -3))
                        .key(3, Ease.SNAP, p -> p.lArm(92, 0, 26, 40, 4).lArmMove(1.5f, -1.2f, 8))
                        .key(5, Ease.LINEAR, p -> p.lArm(91, 0, 27, 40, 6).lArmMove(1.5f, -1.4f, 8))
                        .key(9, p -> p.lArm(62, 14, 12, 0, 60).lArmMove(0, -9, 0))));

        // Release at tick 4
        add(new Clip("throw").fade(0.8f, 7)
                .key(0, p -> p.torso(-4, -30, 0).head(0, 0, 0).rArm(110, 20, 0, 0, 30).lArm(60, 10, 10, 0, 30).rLeg(-6, 6, 20).lLeg(20, 6, 30).move(0, -1, -1))
                .key(2.5f, Ease.OUT, p -> p.torso(-16, -62, 6).head(4, 0, 0).rArm(150, 40, 0, 0, 40).lArm(84, 4, 8, 0, 8).rLeg(-14, 8, 34).lLeg(26, 8, 44).move(0, -1.8f, -2.4f))
                .key(4, Ease.SNAP, p -> p.torso(22, 48, -8).head(-10, 0, 0).rArm(94, 0, 14, 0, 0).lArm(-20, 26, 0, 0, 60).rLeg(-36, 4, 12).lLeg(36, 4, 40).move(0, -1.8f, 5))
                .key(9, Ease.LINEAR, p -> p.torso(30, 60, -10).head(-14, 0, 0).rArm(58, 0, 34, 0, 6).lArm(-26, 28, 0, 0, 62).rLeg(-38, 4, 14).lLeg(38, 4, 42).move(0, -2, 5.4f))
                .key(16, p -> p.torso(4, 8, 0).head(0, 0, 0).arms(24, 14, 4, 0, 46).rLeg(-6, 4, 8).lLeg(8, 4, 10).move(0, -0.4f, 0.5f))
                .fp(new Clip("throw_fp").fade(0.6f, 6)
                        .key(0, p -> p.rArm(108, 12, 6, 20, 30).rArmMove(0, 1, 2))
                        .key(2.5f, Ease.OUT, p -> p.rArm(132, 34, 0, 0, 50).rArmMove(3, 3, -4).lArm(92, 2, 20, 20, 6).lArmMove(0, -1, 3))
                        .key(4, Ease.SNAP, p -> p.rArm(102, 0, 26, 40, 0).rArmMove(-2, 1.4f, 11).lArm(50, 26, 6, 0, 80).lArmMove(0, -5, -2))
                        .key(9, Ease.LINEAR, p -> p.rArm(84, 0, 40, 40, 4).rArmMove(-2.5f, -0.5f, 10).lArm(50, 26, 6, 0, 80).lArmMove(0, -6, -2))
                        .key(16, p -> p.rArm(74, 10, 14, 10, 36).rArmMove(1, -1, 1))));

        // Already wound up by the time this starts. Release at tick 2
        add(new Clip("hurl").fade(1.5f, 7)
                .key(0, p -> p.torso(-14, -58, 6).head(6, 0, 0).rArm(148, 44, 0, 0, 34).lArm(88, 4, 10, 0, 6).rLeg(-16, 9, 36).lLeg(28, 9, 44).move(0, -1.8f, -2.2f))
                .key(2, Ease.SNAP, p -> p.torso(24, 50, -8).head(-10, 0, 0).rArm(92, 0, 12, 0, 0).lArm(-24, 28, 0, 0, 58).rLeg(-38, 4, 12).lLeg(38, 4, 40).move(0, -1.8f, 5.4f))
                .key(4, Ease.OUT, p -> p.torso(36, 72, -12).head(-18, 0, 0).rArm(48, 0, 40, 0, 6).lArm(-32, 32, 0, 0, 62).rLeg(-42, 4, 16).lLeg(42, 4, 44).move(0, -2.4f, 6.4f))
                .key(9, Ease.LINEAR, p -> p.torso(38, 76, -12).head(-20, 0, 0).rArm(40, 0, 44, 0, 8).lArm(-34, 32, 0, 0, 62).rLeg(-42, 4, 16).lLeg(42, 4, 44).move(0, -2.5f, 6.4f))
                .key(16, p -> p.torso(4, 8, 0).head(0, 0, 0).arms(24, 14, 4, 0, 46).rLeg(-6, 4, 8).lLeg(8, 4, 10).move(0, -0.4f, 0.5f))
                .fp(new Clip("hurl_fp").fade(1, 6)
                        .key(0, p -> p.rArm(132, 34, 0, 0, 50).rArmMove(3, 3, -4))
                        .key(2, Ease.SNAP, p -> p.rArm(102, 0, 26, 40, 0).rArmMove(-2, 1.4f, 12))
                        .key(5, Ease.OUT, p -> p.rArm(80, 0, 44, 40, 4).rArmMove(-3, -2, 11))
                        .key(16, p -> p.rArm(74, 10, 14, 10, 36).rArmMove(1, -1, 1))));

        // Pulls them in and meets them with his forehead: contact at tick 3
        add(new Clip("headbutt").fade(0.6f, 4)
                .key(0, p -> p.torso(-4, 4, 0).head(-8, 0, 0))
                .key(1.6f, Ease.OUT, p -> p.torso(-20, 6, 0).head(-26, 0, 0).lArm(30, 34, 0, 0, 70).rLeg(-10, 5, 20).lLeg(14, 5, 24).move(0, -0.8f, -2.4f))
                .key(3, Ease.SNAP, p -> p.torso(30, 0, 0).head(24, 0, 0).lArm(-30, 30, 0, 0, 40).rLeg(-28, 4, 12).lLeg(24, 4, 26).move(0, -1.2f, 4.6f))
                .key(6, Ease.LINEAR, p -> p.torso(28, 0, 0).head(20, 0, 0).lArm(-30, 30, 0, 0, 42).rLeg(-28, 4, 12).lLeg(24, 4, 26).move(0, -1.2f, 4.2f))
                .key(12, p -> p.torso(0, 6, 0).head(0, 0, 0).lArm(6, 16, 0, 0, 50).rLeg(-4, 4, 6).lLeg(6, 4, 8).move(0, 0, 0)));

        // ---- Limitless melee: loose, upright, one hand never quite leaving the pocket
        add(new Clip("palm_right").fade(0.4f, 4)
                .key(0, p -> p.torso(-2, -20, 0).head(0, 0, 0).rArm(50, 14, 0, 0, 104).lArm(0, 8, 0, 0, 26).rLeg(-8, 3, 8).lLeg(8, 3, 6))
                .key(2, Ease.SNAP, p -> p.torso(6, 38, 0).head(0, 0, 3).rArm(90, 0, 14, -80, 2).lArm(0, 8, 0, 0, 26).rLeg(-22, 3, 8).lLeg(22, 3, 16).move(0, -0.8f, 2.6f))
                .key(4, Ease.LINEAR, p -> p.torso(6, 41, 0).head(0, 0, 3).rArm(90, 0, 17, -80, 3).lArm(0, 8, 0, 0, 26).rLeg(-22, 3, 8).lLeg(22, 3, 16).move(0, -0.8f, 2.8f))
                .key(7, p -> p.torso(0, 8, 0).head(0, 0, 2).rArm(44, 10, 8, -40, 70).lArm(0, 8, 0, 0, 26).rLeg(-6, 3, 4).lLeg(8, 3, 4))
                .fp(new Clip("palm_right_fp").fade(0.4f, 4)
                        .key(0, p -> p.rArm(64, 20, 4, -40, 74))
                        .key(2, Ease.SNAP, p -> p.rArm(100, 0, 22, -80, 2).rArmMove(-1, 0.8f, 9))
                        .key(4, Ease.LINEAR, p -> p.rArm(100, 0, 24, -80, 3).rArmMove(-1, 0.8f, 9.3f))
                        .key(7, p -> p.rArm(78, 10, 14, -30, 40).rArmMove(1, -0.6f, 1))));
        add(new Clip("backfist").fade(0.4f, 4)
                .key(0, p -> p.torso(0, 34, 0).head(0, 0, 0).lArm(84, 0, 60, 0, 96).rArm(20, 14, 0, 0, 70).rLeg(-16, 3, 8).lLeg(14, 3, 10))
                .key(2, Ease.SNAP, p -> p.torso(4, -46, 0).head(0, 0, -3).lArm(90, 0, -26, 0, 4).rArm(10, 18, 0, 0, 74).rLeg(16, 3, 14).lLeg(-20, 3, 8).move(0, -0.8f, 2))
                .key(4, Ease.LINEAR, p -> p.torso(4, -50, 0).head(0, 0, -3).lArm(90, 0, -32, 0, 5).rArm(10, 18, 0, 0, 74).rLeg(16, 3, 14).lLeg(-20, 3, 8).move(0, -0.8f, 2.1f))
                .key(7, p -> p.torso(0, -8, 0).head(0, 0, 0).lArm(30, 12, 4, 0, 60).rArm(30, 12, 4, 0, 70).rLeg(6, 3, 4).lLeg(-6, 3, 4))
                .fp(new Clip("backfist_fp").fade(0.4f, 4)
                        .key(0, p -> p.lArm(92, 0, 54, 30, 74).lArmMove(2, 0.5f, 3).rArm(76, 12, 12, 0, 46).rArmMove(1.4f, -1.4f, 0))
                        .key(2, Ease.SNAP, p -> p.lArm(98, 0, -4, 30, 6).lArmMove(1, 0.8f, 8).rArm(74, 14, 12, 0, 50).rArmMove(1.6f, -1.8f, -1))
                        .key(4, Ease.LINEAR, p -> p.lArm(98, 4, -10, 30, 8).lArmMove(0, 0.8f, 8).rArm(74, 14, 12, 0, 50).rArmMove(1.6f, -1.8f, -1))
                        .key(7, p -> p.lArm(74, 14, 8, 0, 50).lArmMove(0, -5, 0).rArm(78, 8, 13, -10, 24).rArmMove(1.4f, -1.2f, 1))));
        // Straight side kick: contact at tick 4
        add(new Clip("kick").fade(0.6f, 6)
                .key(0, p -> p.torso(-4, -10, 4).head(0, 0, 0).rArm(20, 20, 0, 0, 60).lArm(30, 20, 0, 0, 70).rLeg(60, 4, 100).lLeg(-4, 4, 10).move(0, -0.4f, 0))
                .key(2.4f, Ease.OUT, p -> p.torso(-14, -24, 8).head(8, 0, 0).rArm(10, 30, 0, 0, 60).lArm(44, 20, 0, 0, 76).rLeg(98, 4, 118).lLeg(-6, 4, 14).move(0, -0.6f, -0.6f))
                .key(4, Ease.SNAP, p -> p.torso(-34, -34, 12).head(20, 0, 0).rArm(-20, 40, 0, 0, 40).lArm(50, 24, 0, 0, 70).rLeg(96, 6, 2).lLeg(-10, 6, 12).move(0, -0.8f, 3.4f))
                .key(7, Ease.LINEAR, p -> p.torso(-36, -36, 13).head(21, 0, 0).rArm(-22, 42, 0, 0, 40).lArm(50, 24, 0, 0, 70).rLeg(97, 6, 3).lLeg(-10, 6, 12).move(0, -0.8f, 3.6f))
                .key(11, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(16, 12, 0, 0, 46).rLeg(14, 4, 40).lLeg(-2, 3, 4).move(0, -0.2f, 1))
                .fp(new Clip("kick_fp").fade(0.5f, 5)
                        .key(0, p -> p.rLeg(70, 2, 96).rLegMove(0, 2, 0).rArm(74, 16, 8, 0, 50).rArmMove(2, -2, 0).lArm(76, 12, 10, 0, 56).lArmMove(0, -3, 0))
                        .key(2.4f, Ease.OUT, p -> p.rLeg(104, 2, 104).rLegMove(0, 5, 2).rArm(72, 20, 6, 0, 54).rArmMove(3, -2.4f, -1).lArm(78, 12, 10, 0, 58).lArmMove(0, -3, 0))
                        .key(4, Ease.SNAP, p -> p.rLeg(97, -3, 2).rLegMove(1, 6.4f, 11).rArm(68, 26, 4, 0, 56).rArmMove(4, -3, -2).lArm(76, 14, 10, 0, 58).lArmMove(0, -4, 0))
                        .key(7, Ease.LINEAR, p -> p.rLeg(96, -3, 3).rLegMove(1, 6.2f, 11).rArm(68, 26, 4, 0, 56).rArmMove(4, -3, -2).lArm(76, 14, 10, 0, 58).lArmMove(0, -4, 0))
                        .key(11, p -> p.rLeg(40, 2, 50).rLegMove(0, -3, 0).rArm(78, 8, 13, -10, 26).rArmMove(1.4f, -1.4f, 1).lArm(60, 14, 10, 0, 50).lArmMove(0, -8, 0))));
        // A small Blue in the palm, yanked back to the chest: contact at tick 3
        add(new Clip("blue_pull").fade(0.5f, 5)
                .key(0, p -> p.torso(2, 20, 0).head(0, 0, 0).lArm(90, 0, 10, -60, 4).rArm(10, 14, 0, 0, 70).rLeg(10, 3, 8).lLeg(-12, 3, 8))
                .key(3, Ease.IN, p -> p.torso(-8, 34, 0).head(0, 0, 0).lArm(70, 10, 16, -40, 96).rArm(-10, 26, 0, 0, 96).rLeg(18, 4, 22).lLeg(-14, 4, 10).move(0, -1, -1.4f))
                .key(7, p -> p.torso(-4, 30, 0).head(0, 0, 0).lArm(56, 12, 14, -20, 96).rArm(-16, 30, 0, 0, 100).rLeg(20, 4, 24).lLeg(-14, 4, 10).move(0, -1.2f, -1.2f))
                .fp(new Clip("blue_pull_fp").fade(0.4f, 5)
                        .key(0, p -> p.lArm(98, 0, 20, -70, 4).lArmMove(0, 1, 8).rArm(66, 24, 4, 0, 70).rArmMove(2, -2, -1))
                        .key(3, Ease.IN, p -> p.lArm(82, 6, 22, -50, 64).lArmMove(0, 0, 0).rArm(58, 34, 0, 0, 86).rArmMove(3, -1.6f, -2))
                        .key(7, p -> p.lArm(74, 10, 18, -30, 66).lArmMove(0, -3, 0).rArm(56, 36, 0, 0, 90).rArmMove(3, -1.4f, -2))));
        // Contact at tick 4
        add(new Clip("black_flash").fade(0.4f, 8)
                .key(0, p -> p.torso(8, -46, 4).head(0, 0, 0).rArm(20, 40, 0, 0, 116).lArm(76, 6, 14, 0, 30).rLeg(-16, 6, 24).lLeg(26, 6, 36).move(0, -1.8f, -1))
                .key(2.5f, Ease.OUT, p -> p.torso(10, -62, 6).head(0, 0, 0).rArm(10, 52, 0, 0, 126).lArm(84, 4, 10, 0, 16).rLeg(-20, 6, 32).lLeg(32, 6, 46).move(0, -2.6f, -1.8f))
                .key(4, Ease.SNAP, p -> p.torso(18, 60, -8).head(-10, 0, 0).rArm(92, 0, 16, 0, 0).lArm(-30, 30, 0, 0, 80).rLeg(-38, 3, 14).lLeg(40, 4, 48).move(0, -2.4f, 5.5f))
                .key(10, Ease.LINEAR, p -> p.torso(20, 64, -9).head(-10, 0, 0).rArm(92, 0, 19, 0, 0).lArm(-34, 32, 0, 0, 80).rLeg(-39, 3, 14).lLeg(41, 4, 50).move(0, -2.5f, 5.8f))
                .key(16, p -> p.torso(0, 6, 0).head(0, 0, 2).rArm(26, 12, 4, 0, 50).lArm(0, 8, 0, 0, 26).rLeg(-4, 3, 4).lLeg(6, 3, 6))
                .fp(new Clip("black_flash_fp").fade(0.4f, 6)
                        .key(0, p -> p.rArm(54, 36, 0, 0, 94).rArmMove(2, 0.5f, -2).lArm(90, 4, 14, 20, 20).lArmMove(0, -1, 2))
                        .key(2.5f, Ease.OUT, p -> p.rArm(50, 46, 0, 0, 104).rArmMove(3.4f, 1, -3).lArm(92, 4, 16, 20, 12).lArmMove(0, -1, 3))
                        .key(4, Ease.SNAP, p -> p.rArm(103, 0, 27, 40, 0).rArmMove(-2.2f, 1.2f, 12).lArm(40, 30, 0, 0, 90).lArmMove(2, -6, -3))
                        .key(10, Ease.LINEAR, p -> p.rArm(103, 0, 29, 40, 2).rArmMove(-2.2f, 1, 12.4f).lArm(38, 30, 0, 0, 90).lArmMove(2, -6, -3))
                        .key(16, p -> p.rArm(78, 8, 13, -10, 26).rArmMove(1.4f, -1.4f, 1))));
        add(new Clip("purple_fizzle").fade(1, 6)
                .key(0, p -> p.torso(-4, 0, 0).head(-4, 0, 0).arms(84, 0, -10, 0, 30))
                .key(3, Ease.OUT, p -> p.torso(-10, 0, 0).head(-6, 0, 0).arms(70, 30, 0, 0, 50).rLeg(8, 4, 14).lLeg(-8, 4, 6).move(0, -0.4f, -1.5f))
                .fp(new Clip("purple_fizzle_fp").fade(1, 6)
                        .key(0, p -> p.arms(92, 0, 0, 0, 20).rArmMove(0, 1, 3).lArmMove(0, 1, 3))
                        .key(3, Ease.OUT, p -> p.arms(82, 24, 0, 0, 44).rArmMove(3, 0, -1).lArmMove(-3, 0, -1))));

        // ---- Paragon
        add(new Clip("heat_vision").fade(2, 6).hold()
                .key(0, p -> p.torso(-6, 0, 0).head(6, 0, 0).arms(-6, 12, 0, 0, 26))
                .key(ParagonAbilities.HEAT_WINDUP, Ease.BACK, p -> p.torso(11, 0, 0).head(-5, 0, 0).arms(-26, 22, 0, 0, 34)));
        ALL.get("heat_vision").fp(new Clip("heat_vision_fp").fade(2, 5).hold()
                .key(0, p -> p.rArm(92, 6, 14, 15, 20).rArmMove(1.3f, 0.1f, 2.4f)));

        int clap = ParagonAbilities.CLAP_CONTACT;
        add(new Clip("thunderclap").fade(1, 6)
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(70, 40, 0, 0, 40).rLeg(-6, 6, 8).lLeg(10, 6, 10).move(0, -0.5f, 0))
                .key(clap - 2.4f, Ease.OUT, p -> p.torso(-16, 0, 0).head(4, 0, 0).arms(88, 0, -78, 0, 14).rLeg(-14, 8, 16).lLeg(14, 8, 18).move(0, -1.2f, -2))
                .key(clap, Ease.SNAP, p -> p.torso(20, 0, 0).head(-10, 0, 0).arms(90, 0, 27, 70, 4).rLeg(-24, 6, 10).lLeg(28, 6, 32).move(0, -1.8f, 3))
                .key(clap + 5, Ease.LINEAR, p -> p.torso(22, 0, 0).head(-11, 0, 0).arms(90, 0, 25, 70, 6).rLeg(-25, 6, 10).lLeg(29, 6, 34).move(0, -1.9f, 3.2f))
                .fp(new Clip("thunderclap_fp").fade(1, 5)
                        .key(0, p -> p.arms(80, 20, -20, 0, 30))
                        .key(clap - 2.4f, Ease.OUT, p -> p.arms(88, 0, -62, 0, 18).rArmMove(1, 1, 0).lArmMove(-1, 1, 0))
                        .key(clap, Ease.SNAP, p -> p.arms(101, 0, 26, 60, 4).rArmMove(-3, 1.5f, 8).lArmMove(3, 1.5f, 8))
                        .key(clap + 5, Ease.LINEAR, p -> p.arms(100, 0, 24, 60, 6).rArmMove(-3, 1.2f, 8).lArmMove(3, 1.2f, 8))));

        add(new Clip("meteor_charge").fade(2.5f, 5).hold()
                .key(0, p -> p.torso(4, -20, 0).head(0, 0, 0).rArm(40, 30, 0, 0, 100).lArm(70, 10, 10, 0, 40).rLeg(-10, 6, 16).lLeg(16, 6, 20).move(0, -1, 0))
                .key(ParagonAbilities.METEOR_FULL * 0.5f, Ease.OUT, p -> p.torso(8, -56, 4).head(0, 0, 0).rArm(56, 58, -34, 0, 126).lArm(84, 6, 4, 0, 12).rLeg(-24, 8, 34).lLeg(30, 8, 46).move(0, -2.8f, -2))
                .key(ParagonAbilities.METEOR_FULL, p -> p.torso(10, -64, 6).head(0, 0, 0).rArm(60, 64, -40, 0, 132).lArm(88, 4, 4, 0, 8).rLeg(-26, 8, 40).lLeg(33, 8, 54).move(0, -3.4f, -2.6f))
                .fp(new Clip("meteor_charge_fp").fade(2.5f, 5).hold()
                        .key(0, p -> p.rArm(60, 26, 4, 0, 70).lArm(80, 6, 10, 0, 30))
                        .key(ParagonAbilities.METEOR_FULL, Ease.OUT, p -> p.rArm(66, 40, -26, 0, 108).rArmMove(3, 3, 0).lArm(88, 4, 8, 20, 8).lArmMove(-2, 0, 2))));
        int hit = ParagonAbilities.METEOR_CONTACT;
        add(new Clip("meteor_release").fade(0.5f, 7)
                .key(0, p -> p.torso(10, -66, 6).head(0, 0, 0).rArm(60, 64, -40, 0, 132).lArm(88, 4, 4, 0, 8).rLeg(-26, 8, 40).lLeg(33, 8, 54).move(0, -3.4f, -2.6f))
                .key(hit, Ease.IN, p -> p.torso(28, 62, -8).head(-16, 0, 0).rArm(94, 0, 20, 0, 0).lArm(-30, 28, 0, 0, 70).rLeg(-42, 3, 16).lLeg(44, 4, 58).move(0, -3.2f, 7))
                .key(hit + 6, Ease.LINEAR, p -> p.torso(30, 66, -9).head(-16, 0, 0).rArm(94, 0, 23, 0, 0).lArm(-34, 30, 0, 0, 72).rLeg(-44, 3, 16).lLeg(45, 4, 60).move(0, -3.4f, 7.4f))
                .key(hit + 13, p -> p.torso(6, 12, 0).head(0, 0, 0).rArm(40, 14, 10, 0, 60).lArm(36, 14, 12, 0, 70).rLeg(-10, 4, 10).lLeg(12, 4, 14).move(0, -0.8f, 1))
                .fp(new Clip("meteor_release_fp").fade(0.4f, 6)
                        .key(0, p -> p.rArm(66, 40, -26, 0, 108).rArmMove(3, 3, 0).lArm(88, 4, 8, 20, 8).lArmMove(-2, 0, 2))
                        .key(hit, Ease.IN, p -> p.rArm(103, 0, 26, 40, 0).rArmMove(-2f, 1.4f, 12).lArm(40, 30, 0, 0, 90).lArmMove(2, -6, -3))
                        .key(hit + 6, Ease.LINEAR, p -> p.rArm(103, 0, 28, 40, 2).rArmMove(-2f, 1.2f, 12.5f).lArm(38, 30, 0, 0, 90).lArmMove(2, -6, -3))
                        .key(hit + 13, p -> p.rArm(66, 14, 12, 0, 56).lArm(66, 14, 14, 0, 66))));

        // Three-point landing: slam, hold the beat, rise.
        add(new Clip("hero_landing").fade(0.4f, 8).fullBody()
                .key(0, p -> p.torso(52, 18, 0).head(18, 0, 0).rArm(66, 8, 6, 0, 4).lArm(-58, 40, 0, 0, 12).rLeg(6, 10, 104).lLeg(84, 14, 100).root(0, 0, 0).move(0, -7.6f, 0))
                .key(2, Ease.SNAP, p -> p.torso(60, 22, 0).head(26, 0, 0).rArm(66, 6, 6, 0, 2).lArm(-74, 44, 0, 0, 8).rLeg(4, 10, 112).lLeg(92, 14, 108).root(0, 0, 0).move(0, -8.6f, 0))
                .key(12, Ease.LINEAR, p -> p.torso(58, 21, 0).head(24, 0, 0).rArm(65, 6, 6, 0, 3).lArm(-70, 43, 0, 0, 10).rLeg(4, 10, 111).lLeg(91, 14, 107).root(0, 0, 0).move(0, -8.4f, 0))
                .key(17, Ease.IN_OUT, p -> p.torso(48, 14, 0).head(-24, 0, 0).rArm(54, 8, 6, 0, 12).lArm(-34, 30, 0, 0, 20).rLeg(2, 9, 96).lLeg(80, 12, 92).root(0, 0, 0).move(0, -7, 0))
                .key(28, Ease.IN_OUT, p -> p.torso(-4, 0, 0).head(0, 0, 0).arms(-6, 14, 0, 0, 18).rLeg(-2, 4, 2).lLeg(3, 4, 4).root(0, 0, 0).move(0, 0, 0)));

        add(new Clip("transform_paragon").fade(1, 8)
                .key(0, p -> p.torso(30, 0, 0).head(24, 0, 0).arms(40, 6, 30, 0, 120).rLeg(-4, 4, 26).lLeg(10, 4, 34).move(0, -2, 0))
                .key(9, Ease.IN, p -> p.torso(36, 0, 0).head(28, 0, 0).arms(46, 4, 34, 0, 128).rLeg(-4, 4, 36).lLeg(14, 4, 46).move(0, -3, 0))
                .key(13, Ease.SNAP, p -> p.torso(-16, 0, 0).head(-16, 0, 0).arms(-22, 48, 0, 0, 16).rLeg(-4, 8, 0).lLeg(4, 8, 0).move(0, 0.6f, 0))
                .key(28, Ease.LINEAR, p -> p.torso(-14, 0, 0).head(-13, 0, 0).arms(-18, 42, 0, 0, 20).rLeg(-3, 8, 0).lLeg(3, 8, 0).move(0, 0.3f, 0))
                .fp(new Clip("transform_paragon_fp").fade(1, 8)
                        .key(0, p -> p.arms(78, 8, 18, 0, 60).rArmMove(0, -3, 0).lArmMove(0, -3, 0))
                        .key(9, Ease.IN, p -> p.arms(84, 6, 24, 0, 76).rArmMove(0, -1, 2).lArmMove(0, -1, 2))
                        .key(13, Ease.SNAP, p -> p.arms(82, 26, 0, 0, 34).rArmMove(1, -1.5f, 1).lArmMove(-1, -1.5f, 1))
                        .key(28, p -> p.arms(72, 12, 10, 0, 44).rArmMove(1, -1.5f, 0).lArmMove(0, -6, 0))));
        add(new Clip("transform_limitless").fade(2, 10)
                .key(0, p -> p.torso(0, 0, 0).head(12, 0, 0).rArm(20, 8, 0, 0, 40).lArm(0, 8, 0, 0, 26))
                .key(8, Ease.OUT, p -> p.torso(-3, -8, 0).head(8, 0, 6).rArm(128, 6, 34, 20, 104).lArm(0, 8, 0, 0, 26))
                .key(20, Ease.LINEAR, p -> p.torso(-5, -10, 0).head(0, 0, 8).rArm(131, 6, 36, 20, 104).lArm(0, 8, 0, 0, 26))
                .key(28, p -> p.torso(0, 0, 0).head(0, 0, 0).rArm(20, 12, 0, 0, 50).lArm(0, 8, 0, 0, 26))
                .fp(new Clip("transform_limitless_fp").fade(2, 8)
                        .key(0, p -> p.rArm(60, 14, 8, 0, 60).rArmMove(0, -8, 0))
                        .key(8, Ease.OUT, p -> p.rArm(92, 4, 24, 20, 46).rArmMove(-0.5f, -0.5f, 4))
                        .key(18, Ease.LINEAR, p -> p.rArm(94, 4, 25, 26, 44).rArmMove(-0.5f, -0.3f, 4))
                        .key(28, p -> p.rArm(78, 8, 13, -10, 26).rArmMove(1.4f, -1.4f, 1))));

        flowery();
        overdrive();
        malevolent();
        knight();
        weaver();
        gloam();
        meridian();
        crease();
        jevil();
        sans();
        frisk();
        ironclad();
        caldera();

        // ---- Limitless
        add(new Clip("blue").fade(1.5f, 6).hold()
                .key(0, p -> p.torso(0, -14, 0).head(0, 0, 0).rArm(40, 20, 0, 0, 96).lArm(0, 8, 0, 0, 26))
                .key(5, Ease.BACK, p -> p.torso(2, 24, 0).head(0, 0, 0).rArm(90, 0, 20, -60, 12).lArm(0, 8, 0, 0, 26))
                .fp(new Clip("blue_fp").fade(1.5f, 5).hold()
                        .key(0, p -> p.rArm(66, 20, 0, 0, 66))
                        .key(5, Ease.BACK, p -> p.rArm(94, 0, 18, -70, 16).rArmMove(1, 1, 4))));
        add(new Clip("red").fade(1.5f, 5).hold()
                .key(0, p -> p.torso(0, -10, 0).head(4, 0, 0).rArm(60, 10, 10, 0, 110).lArm(0, 8, 0, 0, 26))
                .key(7, Ease.OUT, p -> p.torso(-2, 30, 0).head(0, 0, 4).rArm(88, 0, 28, 30, 6).lArm(0, 8, 0, 0, 26))
                .key(LimitlessAbilities.RED_FULL, p -> p.torso(-4, 34, 0).head(0, 0, 5).rArm(90, 0, 32, 34, 3).lArm(0, 8, 0, 0, 26))
                .fp(new Clip("red_fp").fade(1.5f, 5).hold()
                        .key(0, p -> p.rArm(70, 14, 4, 0, 80))
                        .key(7, Ease.OUT, p -> p.rArm(93, 0, 26, 40, 8).rArmMove(0, 1, 4))));
        add(new Clip("red_fire").fade(0.3f, 6)
                .key(0, p -> p.torso(-4, 34, 0).head(0, 0, 5).rArm(90, 0, 32, 34, 3).lArm(0, 8, 0, 0, 26))
                .key(1.5f, Ease.SNAP, p -> p.torso(-14, 8, 0).head(-4, 0, 3).rArm(126, 4, 18, 20, 30).lArm(-6, 14, 0, 0, 30))
                .key(8, p -> p.torso(-4, 16, 0).head(0, 0, 2).rArm(80, 4, 18, 10, 36).lArm(0, 8, 0, 0, 26))
                .fp(new Clip("red_fire_fp").fade(0.3f, 5)
                        .key(0, p -> p.rArm(93, 0, 26, 40, 8).rArmMove(0, 1, 4))
                        .key(1.5f, Ease.SNAP, p -> p.rArm(124, 4, 14, 30, 40).rArmMove(1, 2, -2))
                        .key(8, p -> p.rArm(78, 10, 12, 0, 50))));
        add(new Clip("red_repel").fade(0.3f, 7)
                .key(0, p -> p.torso(14, 0, 0).head(-6, 0, 0).arms(70, 0, 44, 0, 90).move(0, -0.8f, 0))
                .key(1.5f, Ease.SNAP, p -> p.torso(-12, 0, 0).head(6, 0, 0).arms(74, 66, 0, 20, 4).rLeg(-10, 8, 14).lLeg(10, 8, 14).move(0, -0.6f, 0))
                .key(6, Ease.LINEAR, p -> p.torso(-13, 0, 0).head(6, 0, 0).arms(70, 70, 0, 20, 6).rLeg(-10, 8, 14).lLeg(10, 8, 14).move(0, -0.6f, 0))
                .key(11, p -> p.torso(-2, 0, 0).head(0, 0, 0).arms(16, 14, 0, 0, 30).rLeg(-4, 3, 4).lLeg(4, 3, 4).move(0, 0, 0))
                .fp(new Clip("red_repel_fp").fade(0.3f, 6)
                        .key(0, p -> p.arms(88, 0, 34, 30, 60).rArmMove(-1, 0, 2).lArmMove(1, 0, 2))
                        .key(1.5f, Ease.SNAP, p -> p.arms(98, 22, 0, 40, 0).rArmMove(3, 1, 5).lArmMove(-3, 1, 5))
                        .key(6, Ease.LINEAR, p -> p.arms(97, 25, 0, 40, 2).rArmMove(3.4f, 1, 4.6f).lArmMove(-3.4f, 1, 4.6f))
                        .key(11, p -> p.arms(76, 14, 10, 0, 40).rArmMove(1, -3, 0).lArmMove(0, -9, 0))));
        add(new Clip("infinity").fade(2, 6)
                .key(0, p -> p.rArm(40, 10, 0, 0, 90).head(0, 0, 0))
                .key(5, Ease.OUT, p -> p.rArm(74, 8, 20, 10, 66).head(-3, 0, 5))
                .key(12, Ease.LINEAR, p -> p.rArm(77, 8, 21, 10, 63).head(-3, 0, 6))
                .fp(new Clip("infinity_fp").fade(2, 6)
                        .key(0, p -> p.rArm(60, 16, 6, 0, 80))
                        .key(5, Ease.OUT, p -> p.rArm(84, 6, 20, 30, 46).rArmMove(-1, 2, 2))
                        .key(12, Ease.LINEAR, p -> p.rArm(85, 6, 20, 30, 44).rArmMove(-1, 2, 2))));

        int merge = LimitlessAbilities.PURPLE_MERGE, fire = LimitlessAbilities.PURPLE_FIRE;
        add(new Clip("hollow_purple").fade(2, 9)
                .key(0, p -> p.torso(0, 0, 0).head(6, 0, 0).arms(20, 14, 0, 0, 50).rLeg(-3, 4, 2).lLeg(4, 4, 4))
                .key(8, Ease.BACK, p -> p.torso(-5, 0, 0).head(-2, 0, 0).arms(84, 0, -66, -40, 22).rLeg(-8, 6, 6).lLeg(10, 6, 10))
                .key(merge - 9, Ease.LINEAR, p -> p.torso(-7, 0, 0).head(-2, 0, 0).arms(86, 0, -70, -40, 18).rLeg(-9, 6, 6).lLeg(11, 6, 11))
                .key(merge, Ease.IN, p -> p.torso(8, 0, 0).head(2, 0, 0).arms(84, 0, 26, 30, 34).rLeg(-14, 6, 10).lLeg(16, 6, 20).move(0, -0.8f, 0))
                .key(fire - 3, Ease.IN_OUT, p -> p.torso(-6, -26, 0).head(0, 0, 0).rArm(80, 4, 6, 30, 72).lArm(10, 12, 0, 0, 40).rLeg(-16, 6, 14).lLeg(18, 6, 24).move(0, -1.2f, -1))
                .key(fire, Ease.SNAP, p -> p.torso(10, 40, 0).head(-4, 0, 0).rArm(92, 0, 26, 40, 0).lArm(-16, 18, 0, 0, 36).rLeg(-24, 5, 10).lLeg(28, 5, 34).move(0, -1.6f, 3))
                .key(fire + 8, Ease.LINEAR, p -> p.torso(8, 42, 0).head(-4, 0, 0).rArm(94, 0, 28, 40, 2).lArm(-14, 18, 0, 0, 34).rLeg(-24, 5, 10).lLeg(28, 5, 34).move(0, -1.6f, 3))
                .fp(new Clip("hollow_purple_fp").fade(2, 7)
                        .key(0, p -> p.arms(70, 16, 4, 0, 50))
                        .key(8, Ease.BACK, p -> p.arms(92, 0, -26, -60, 18).rArmMove(2, 1, 3).lArmMove(-2, 1, 3))
                        .key(merge - 9, Ease.LINEAR, p -> p.arms(92, 0, -30, -60, 16).rArmMove(2, 1.4f, 3).lArmMove(-2, 1.4f, 3))
                        .key(merge, Ease.IN, p -> p.arms(90, 0, 22, 20, 14).rArmMove(0, 1.5f, 3).lArmMove(0, 1.5f, 3))
                        .key(fire - 3, Ease.IN_OUT, p -> p.rArm(84, 6, 12, 20, 60).rArmMove(1, 1, -1).lArm(60, 20, 0, 0, 60).lArmMove(0, -5, 0))
                        .key(fire, Ease.SNAP, p -> p.rArm(95, 0, 24, 40, 2).rArmMove(-1, 1.5f, 7).lArm(40, 30, 0, 0, 70).lArmMove(0, -8, 0))
                        .key(fire + 8, Ease.LINEAR, p -> p.rArm(96, 0, 25, 40, 3).rArmMove(-1, 1.5f, 6.6f).lArm(40, 30, 0, 0, 70).lArmMove(0, -8, 0))));

        // Hand sign held in front of the face, blindfold off.
        int open = LimitlessAbilities.DOMAIN_OPEN;
        add(new Clip("domain_expansion").fade(2, 12)
                .key(0, p -> p.torso(0, 0, 0).head(10, 0, 0).rArm(20, 10, 0, 0, 40).lArm(0, 8, 0, 0, 26).rLeg(-2, 4, 2).lLeg(3, 4, 3))
                .key(9, Ease.OUT, p -> p.torso(2, 6, 0).head(16, 0, 0).rArm(56, 27, 24, 9, 78).lArm(0, 8, 0, 0, 26).rLeg(-2, 4, 2).lLeg(3, 4, 3))
                .key(15, Ease.LINEAR, p -> p.torso(2, 6, 0).head(16, 0, 0).rArm(58, 25, 23, 9, 77).lArm(0, 8, 0, 0, 26).rLeg(-2, 4, 2).lLeg(3, 4, 3))
                .key(23, Ease.IN_OUT, p -> p.torso(-3, 10, 0).head(-2, 0, 0).rArm(60, 23, 22, 9, 77).lArm(0, 8, 0, 0, 26).rLeg(-2, 4, 2).lLeg(3, 4, 3))
                .key(open, Ease.LINEAR, p -> p.torso(-4, 11, 0).head(-4, 0, 0).rArm(61, 22, 21, 10, 77).lArm(0, 8, 0, 0, 26).rLeg(-2, 4, 2).lLeg(3, 4, 3))
                .key(open + 24, Ease.LINEAR, p -> p.torso(-6, 12, 0).head(-6, 0, 0).rArm(62, 21, 20, 10, 77).lArm(0, 8, 0, 0, 26).rLeg(-2, 4, 2).lLeg(3, 4, 3))
                .fp(new Clip("domain_expansion_fp").fade(2, 8)
                        .key(0, p -> p.rArm(66, 14, 8, 0, 60))
                        .key(10, Ease.OUT, p -> p.rArm(88, 2, 32, 70, 52).rArmMove(-1, 2.6f, 2))
                        .key(open + 20, Ease.LINEAR, p -> p.rArm(89, 2, 33, 70, 50).rArmMove(-1, 2.8f, 2))));
        // In first person every blow is the hand everybody already knows, thrown with the one the body throws.
        swing(1, 3, "punch_right", "body_hook", "mal_claw", "mal_elbow", "kn_slash", "kn_return", "kn_thrust", "bloom_kick", "wv_sweep", "wv_rise");
        swing(1, 2, "palm_right", "bloom_cross", "wv_palm", "od_knee", "od_uppercut", "grab");
        swing(1, 4, "kick", "black_flash", "bloom_spin", "od_finale", "mal_rise", "kn_rise", "wv_drop", "wv_finish", "throw");
        swing(1, 2, "hurl");
        swing(1, 1, "od_cross", "od_hook");
        swing(1, 5, "punch_finisher", "kn_wheel");
        swing(2, 3, "punch_left", "mal_rip", "blue_pull", "pummel", "headbutt");
        swing(2, 2, "backfist", "bloom_jab", "wv_hook");
        swing(2, 1, "od_jab", "od_elbow");
        swing(3, 5, "hammer", "bloom_finale", "mal_axe");
        swing(4, 2, "od_flurry");
        swing(1, 3, "cr_edge", "cr_back");
        swing(1, 4, "cr_reach", "cr_lift");
        swing(3, 5, "cr_press");
        swing(1, 2, "cr_throw");
        swing(0, 0, "cr_skip");
        swing(1, 3, "me_jab", "me_back", "mi_claw");
        swing(2, 3, "mi_claw_left");
        swing(1, 4, "me_lift");
        swing(3, 5, "me_push", "mi_rake");
        swing(3, 4, "mi_drag");
        swing(1, 3, "gl_low", "gl_sic", "gl_rise", "gl_serpent_slam");
        swing(1, 2, "gl_jab");
        swing(2, 2, "gl_cross");
        swing(1, 5, "gl_serpent_hurl");
        swing(3, 3, "gl_knee");
        swing(1, 4, "gl_heel");
        swing(1, 2, "ic_jab");
        swing(2, 2, "ic_cross");
        swing(1, 3, "ic_elbow", "cd_hook");
        swing(1, 4, "ic_upper", "ic_palm");
        swing(2, 3, "cd_hook_l");
        swing(3, 3, "cd_head");
        swing(2, 4, "cd_upper");
        swing(3, 6, "cd_stomp");
        swing(1, 1, "cd_flick");
        swing(1, 2, "cd_send");
        swing(1, 2, "fr_swing", "fr_back", "fr_poke");
        swing(3, 3, "fr_shove");
        swing(3, 4, "fr_over");
        swing(3, 2, "fr_flurry");
        swing(3, 4, "fr_pan");
        swing(1, 3, "fr_throw");
        swing(1, 2, "sa_swipe");
        swing(2, 2, "sa_swipe_back");
        swing(1, 3, "sa_jab", "sa_lift");
        swing(1, 3, "sa_kick");
        swing(3, 5, "sa_smash");
        swing(1, 1, "sa_flick", "sa_fling", "sa_fling_up", "sa_fling_down", "sa_arrive");
        swing(2, 1, "sa_fling_l");
        swing(0, 0, "sa_dodge", "sa_dodge_l");
        swing(1, 2, "jv_slap", "jv_hurl");
        swing(2, 2, "jv_slap_back");
        swing(1, 3, "jv_tail", "jv_butt");
        swing(3, 4, "jv_box");
        swing(3, 5, "jv_wheel");
        swing(1, 1, "jv_snap", "jv_lob");
        swing(0, 0, "jv_appear");
        swing(0, 0, "gl_hounds", "gl_owl", "gl_wing", "gl_serpent", "dash", "wv_line", "wv_line_left", "od_charge");
        // So is anything simply thrown or flicked.
        swing(1, 1, "mal_flick", "mal_flick_l", "mal_wide", "red_fire", "od_throw");
        swing(1, 2, "kn_command", "wv_yank");
        swing(1, 3, "wv_throw");
        swing(1, MalevolentAbilities.CLEAVE_HIT, "mal_cleave");
    }

    /** All elbows and knees. Nothing starts from where the last one finished. */
    /** Machine-made: short, square, no wasted movement. Everything ends back on guard. */
    private static void ironclad() {
        Clip jab = new Clip("ic_jab").fade(0.4f, 5)
                .key(0, p -> p.torso(4, -18, 0).head(-2, 0, 0).rArm(66, 12, 0, 0, 104).lArm(58, 8, 14, 0, 96).rLeg(-12, 6, 14).lLeg(14, 6, 18).move(0, -0.8f, -0.4f))
                .key(1, Ease.IN, p -> p.torso(2, -28, 0).head(-2, 0, 0).rArm(56, 18, 0, 0, 122).lArm(62, 6, 18, 0, 98).rLeg(-14, 6, 16).lLeg(16, 6, 20).move(0, -1, -0.8f))
                .key(2, Ease.SNAP, p -> p.torso(8, 32, 0).head(-6, 0, 0).rArm(90, 0, 10, 0, 0).lArm(46, 12, 10, 0, 108).rLeg(20, 5, 16).lLeg(-22, 6, 12).move(0, -1.1f, 2.2f))
                .key(4, Ease.LINEAR, p -> p.torso(8, 34, 0).head(-6, 0, 0).rArm(90, 0, 12, 0, 2).lArm(46, 12, 10, 0, 108).rLeg(20, 5, 16).lLeg(-22, 6, 12).move(0, -1.1f, 2.2f))
                .key(8, p -> p.torso(4, -8, 0).head(-2, 0, 0).rArm(60, 10, 6, 0, 96).lArm(60, 10, 6, 0, 96).rLeg(-8, 6, 12).lLeg(10, 6, 14).move(0, -0.7f, 0.4f));
        add(jab);
        add(jab.mirrored("ic_cross"));
        add(new Clip("ic_elbow").fade(0.4f, 6)
                .key(0, p -> p.torso(4, 26, 0).head(-2, 0, 0).rArm(70, 40, 0, 0, 130).lArm(50, 10, 10, 0, 100).rLeg(-10, 6, 16).lLeg(14, 6, 20).move(0, -1, -0.4f))
                .key(1.8f, Ease.IN, p -> p.torso(6, -34, 0).head(-4, 0, 0).rArm(76, 70, 0, 0, 140).lArm(46, 14, 10, 0, 104).rLeg(-12, 6, 18).lLeg(16, 6, 22).move(0, -1.2f, -0.6f))
                .key(3, Ease.SNAP, p -> p.torso(12, 52, 0).head(-8, 0, 0).rArm(94, 10, 52, 0, 146).lArm(20, 26, 0, 0, 90).rLeg(24, 6, 22).lLeg(-26, 6, 14).move(0, -1.5f, 3))
                .key(6, Ease.LINEAR, p -> p.torso(12, 55, 0).head(-8, 0, 0).rArm(94, 10, 54, 0, 146).lArm(20, 26, 0, 0, 90).rLeg(24, 6, 22).lLeg(-26, 6, 14).move(0, -1.5f, 3))
                .key(10, p -> p.torso(4, 0, 0).head(-2, 0, 0).rArm(60, 10, 6, 0, 96).lArm(60, 10, 6, 0, 96).rLeg(-8, 6, 12).lLeg(10, 6, 14).move(0, -0.7f, 0.4f)));
        // The boots help.
        add(new Clip("ic_upper").fade(0.4f, 7)
                .key(0, p -> p.torso(14, -20, 0).head(-8, 0, 0).rArm(10, 14, 0, 0, 84).lArm(60, 10, 10, 0, 100).rLeg(-6, 8, 40).lLeg(20, 8, 44).move(0, -2.4f, 0))
                .key(2.6f, Ease.IN, p -> p.torso(24, -34, 0).head(-14, 0, 0).rArm(-16, 14, 0, 0, 92).lArm(62, 10, 12, 0, 100).rLeg(4, 8, 62).lLeg(34, 8, 66).move(0, -4, -0.6f))
                .key(4, Ease.SNAP, p -> p.torso(-14, 36, 0).head(8, 0, 0).rArm(154, 0, 14, 0, 26).lArm(-12, 26, 0, 0, 50).rLeg(-16, 5, 6).lLeg(16, 5, 40).move(0, 2.6f, 2))
                .key(8, Ease.OUT, p -> p.torso(-14, 40, 0).head(8, 0, 0).rArm(160, 0, 14, 0, 20).lArm(-14, 28, 0, 0, 46).rLeg(-14, 5, 8).lLeg(18, 5, 46).move(0, 3.2f, 2))
                .key(13, p -> p.torso(4, 0, 0).head(-2, 0, 0).rArm(60, 10, 6, 0, 96).lArm(60, 10, 6, 0, 96).rLeg(-8, 6, 12).lLeg(10, 6, 14).move(0, -0.7f, 0)));
        add(new Clip("ic_palm").fade(0.4f, 8)
                .key(0, p -> p.torso(0, -30, 0).head(0, 0, 0).rArm(50, 26, 0, 0, 126).lArm(84, 0, 16, 0, 20).rLeg(-16, 8, 22).lLeg(20, 8, 28).move(0, -1.6f, -1))
                .key(2.8f, Ease.IN, p -> p.torso(-4, -46, 0).head(2, 0, 0).rArm(40, 34, 0, 0, 138).lArm(88, 0, 20, 0, 10).rLeg(-20, 8, 26).lLeg(24, 8, 34).move(0, -2, -1.8f))
                .key(4, Ease.SNAP, p -> p.torso(14, 44, 0).head(-8, 0, 0).rArm(92, 0, 18, 60, 0).lArm(-24, 24, 0, 0, 60).rLeg(28, 6, 20).lLeg(-32, 6, 14).move(0, -2, 3.6f))
                .key(6, Ease.OUT, p -> p.torso(4, 34, 0).head(-4, 0, 0).rArm(100, 4, 14, 60, 16).lArm(-20, 24, 0, 0, 60).rLeg(24, 6, 18).lLeg(-28, 6, 14).move(0, -1.6f, 2.4f))
                .key(14, p -> p.torso(4, 0, 0).head(-2, 0, 0).rArm(60, 10, 6, 0, 96).lArm(60, 10, 6, 0, 96).rLeg(-8, 6, 12).lLeg(10, 6, 14).move(0, -0.7f, 0)));

        // One palm and then the other, for as long as anybody is standing.
        Clip rep = new Clip("ic_repulse").fade(1.5f, 6).returns(), repFp = new Clip("ic_repulse_fp").fade(1.5f, 5).hold();
        rep.key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(70, 10, 10, 60, 40).rLeg(-8, 7, 12).lLeg(12, 7, 16).move(0, -0.8f, 0));
        repFp.key(0, p -> p.arms(80, 6, 10, 0, 40).rArmMove(0, -1, 0).lArmMove(0, -1, 0));
        for (int i = 0; i < 26; i++) {
            float at = 3 + i * 5, r = i % 2 == 0 ? 1 : 0, l = 1 - r;
            rep.key(at, Ease.IN_OUT, p -> p.torso(2, 9 * (r - l), 0).head(-2, 0, 0).rArm(90, 2, 10, 70, 6 + 26 * l).lArm(90, 2, 10, 70, 6 + 26 * r).rLeg(-10, 7, 14).lLeg(14, 7, 18).move(0, -0.9f, 0.4f));
            rep.key(at + 1, Ease.SNAP, p -> p.torso(-3, 3 * (r - l), 0).head(1, 0, 0).rArm(90 + 16 * r, 4, 8, 70, 6 + 26 * l + 22 * r).lArm(90 + 16 * l, 4, 8, 70, 6 + 26 * r + 22 * l).rLeg(-10, 7, 14).lLeg(14, 7, 18).move(0, -0.9f, -0.4f));
            repFp.key(at, Ease.IN_OUT, p -> p.arms(92, 4, 12, 0, 12).rArmMove(0.4f, 0, 1.2f).lArmMove(-0.4f, 0, 1.2f));
            repFp.key(at + 1, Ease.SNAP, p -> p.arms(92, 4, 12, 0, 12).rArm(92 + 14 * r, 4, 12, 0, 12 + 12 * r).lArm(92 + 14 * l, 4, 12, 0, 12 + 12 * l).rArmMove(0.4f, 0, 1.2f - 3.2f * r).lArmMove(-0.4f, 0, 1.2f - 3.2f * l));
        }
        add(rep.fp(repFp));
        add(new Clip("ic_blast").fade(0.4f, 7)
                .key(0, p -> p.torso(4, 0, 0).head(-2, 0, 0).arms(84, 0, 10, 70, 60).rLeg(-12, 7, 16).lLeg(14, 7, 20).move(0, -1, -0.6f))
                .key(2, Ease.SNAP, p -> p.torso(12, 0, 0).head(-8, 0, 0).arms(90, 0, 22, 70, 0).rLeg(-20, 6, 12).lLeg(26, 6, 26).move(0, -1.6f, 2.6f))
                .key(5, Ease.OUT, p -> p.torso(-10, 0, 0).head(4, 0, 0).arms(108, 6, 12, 70, 24).rLeg(-14, 7, 14).lLeg(18, 7, 22).move(0, -1.2f, -1.4f))
                .key(12, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(84, 4, 10, 70, 30).rLeg(-10, 7, 14).lLeg(12, 7, 16).move(0, -0.8f, 0))
                .fp(new Clip("ic_blast_fp").fade(0.4f, 5)
                        .key(0, p -> p.arms(90, 2, 20, 0, 50).rArmMove(0, 0, -1).lArmMove(0, 0, -1))
                        .key(2, Ease.SNAP, p -> p.arms(94, 0, 22, 0, 0).rArmMove(0.6f, 0.4f, 3.4f).lArmMove(-0.6f, 0.4f, 3.4f))
                        .key(6, Ease.OUT, p -> p.arms(110, 4, 14, 0, 24).rArmMove(0.4f, 0.6f, -1.6f).lArmMove(-0.4f, 0.6f, -1.6f))));
        // Braced, with the shoulders open and the head doing the work.
        add(new Clip("ic_paint").fade(2, 6).hold()
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(10, 14, 0, 0, 30))
                .key(5, Ease.BACK, p -> p.torso(10, 0, 0).head(-6, 0, 0).arms(-18, 30, 0, 0, 40).rLeg(-12, 12, 26).lLeg(12, 12, 28).move(0, -1.8f, 0))
                .key(80, Ease.LINEAR, p -> p.torso(12, 0, 0).head(-6, 0, 0).arms(-20, 32, 0, 0, 42).rLeg(-13, 12, 28).lLeg(13, 12, 30).move(0, -2, 0)));
        add(new Clip("ic_salvo").fade(0.6f, 8)
                .key(0, p -> p.torso(16, 0, 0).head(-10, 0, 0).arms(-24, 34, 0, 0, 44).rLeg(-14, 12, 32).lLeg(14, 12, 34).move(0, -2.6f, 0))
                .key(2, Ease.SNAP, p -> p.torso(2, 0, 0).head(0, 0, 0).arms(-34, 44, 0, 0, 24).rLeg(-12, 12, 22).lLeg(14, 12, 24).move(0, -1.4f, -1))
                .key(4, Ease.LINEAR, p -> p.torso(8, 0, 0).head(-4, 0, 0).arms(-28, 40, 0, 0, 30).rLeg(-12, 12, 24).lLeg(14, 12, 26).move(0, -1.6f, -0.6f))
                .key(6, Ease.SNAP, p -> p.torso(1, 0, 0).head(0, 0, 0).arms(-36, 46, 0, 0, 22).rLeg(-12, 12, 22).lLeg(14, 12, 24).move(0, -1.4f, -1.2f))
                .key(14, p -> p.torso(4, 0, 0).head(-2, 0, 0).arms(-10, 20, 0, 0, 24).rLeg(-6, 8, 12).lLeg(8, 8, 14).move(0, -0.8f, 0)));
        // Everything out of the way of the chest.
        int wind = IroncladAbilities.WINDUP;
        add(new Clip("ic_unibeam").fade(2, 9).hold()
                .key(0, p -> p.torso(6, 0, 0).head(2, 0, 0).arms(40, 6, 30, 0, 90).rLeg(-6, 6, 14).lLeg(8, 6, 16).move(0, -0.8f, 0))
                .key(wind - 2, Ease.IN_OUT, p -> p.torso(22, 0, 0).head(-12, 0, 0).arms(58, 0, 40, 0, 104).rLeg(-16, 10, 34).lLeg(18, 10, 38).move(0, -2.6f, -0.4f))
                .key(wind, Ease.SNAP, p -> p.torso(-13, 0, 0).head(9, 0, 0).arms(-34, 46, 0, 0, 30).rLeg(-20, 10, 20).lLeg(24, 10, 34).move(0, -2, 1.4f))
                .key(wind + 4, Ease.OUT, p -> p.torso(-9, 0, 0).head(6, 0, 0).arms(-30, 44, 0, 0, 34).rLeg(-20, 10, 22).lLeg(24, 10, 36).move(0, -2.2f, -0.6f))
                .key(90, Ease.LINEAR, p -> p.torso(-8, 0, 0).head(5, 0, 0).arms(-30, 46, 0, 0, 36).rLeg(-21, 10, 24).lLeg(25, 10, 38).move(0, -2.3f, -1))
                .fp(new Clip("ic_unibeam_fp").fade(2, 6).hold()
                        .key(0, p -> p.arms(84, 0, 20, 0, 60).rArmMove(0, -1, 0).lArmMove(0, -1, 0))
                        .key(wind - 2, Ease.IN_OUT, p -> p.arms(92, 0, 34, 0, 60).rArmMove(-1, -0.4f, 1).lArmMove(1, -0.4f, 1))
                        .key(wind, Ease.SNAP, p -> p.arms(76, 30, 0, 0, 10).rArmMove(0, -3, -2).lArmMove(0, -3, -2))));
        // The shield is on the left arm; the right one waits behind it.
        add(new Clip("ic_aegis").fade(1, 6).returns()
                .key(0, p -> p.torso(0, 10, 0).head(0, 0, 0).lArm(60, 0, 20, 0, 90).rArm(10, 14, 0, 0, 60))
                .key(3, Ease.BACK, p -> p.torso(10, 24, 0).head(-6, 0, 0).lArm(88, 0, 26, 0, 58).rArm(-8, 20, 0, 0, 86).rLeg(18, 8, 34).lLeg(-20, 8, 32).move(0, -2, 0.6f))
                .key(80, Ease.LINEAR, p -> p.torso(12, 25, 0).head(-7, 0, 0).lArm(88, 0, 26, 0, 60).rArm(-8, 20, 0, 0, 88).rLeg(18, 8, 36).lLeg(-20, 8, 34).move(0, -2.2f, 0.6f))
                .fp(new Clip("ic_aegis_fp").fade(1, 5).hold()
                        .key(0, p -> p.lArm(70, 0, 20, 0, 60).lArmMove(0, -2, 0))
                        .key(3, Ease.BACK, p -> p.lArm(96, 0, 24, 0, 40).lArmMove(0, 0.2f, 1.4f))));
        add(new Clip("ic_bash").fade(0.4f, 6)
                .key(0, p -> p.torso(2, 40, 0).head(-2, 0, 0).lArm(80, 0, 30, 0, 100).rArm(-14, 20, 0, 0, 80).rLeg(14, 8, 30).lLeg(-10, 8, 26).move(0, -1.8f, -1.4f))
                .key(2, Ease.SNAP, p -> p.torso(14, -26, 0).head(-8, 0, 0).lArm(92, 0, 8, 0, 30).rArm(-26, 24, 0, 0, 70).rLeg(26, 8, 26).lLeg(-30, 8, 26).move(0, -2, 4))
                .key(5, Ease.LINEAR, p -> p.torso(14, -26, 0).head(-8, 0, 0).lArm(92, 0, 8, 0, 32).rArm(-26, 24, 0, 0, 70).rLeg(26, 8, 26).lLeg(-30, 8, 26).move(0, -2, 4))
                .key(10, p -> p.torso(10, 24, 0).head(-6, 0, 0).lArm(88, 0, 26, 0, 58).rArm(-8, 20, 0, 0, 86).rLeg(18, 8, 34).lLeg(-20, 8, 32).move(0, -2, 0.6f))
                .fp(new Clip("ic_bash_fp").fade(0.4f, 5)
                        .key(0, p -> p.lArm(92, 0, 28, 0, 70).lArmMove(0, 0, -1.4f))
                        .key(2, Ease.SNAP, p -> p.lArm(98, 0, 18, 0, 14).lArmMove(0, 0.6f, 4.6f))
                        .key(8, p -> p.lArm(96, 0, 24, 0, 40).lArmMove(0, 0.2f, 1.4f))));
        add(new Clip("ic_release").fade(0.4f, 8)
                .key(0, p -> p.torso(18, 0, 0).head(-6, 0, 0).arms(84, 0, 44, 0, 100).rLeg(-10, 8, 40).lLeg(14, 8, 42).move(0, -3, 0))
                .key(2, Ease.SNAP, p -> p.torso(-12, 0, 0).head(6, 0, 0).arms(62, 82, 0, 0, 8).rLeg(-12, 14, 10).lLeg(12, 14, 12).move(0, 0, 0))
                .key(8, Ease.LINEAR, p -> p.torso(-10, 0, 0).head(5, 0, 0).arms(58, 80, 0, 0, 12).rLeg(-12, 14, 12).lLeg(12, 14, 14).move(0, -0.3f, 0)));
        // Across, back, and down through whatever is left. The cuts land on 5, 13 and 22.
        add(new Clip("ic_blade").fade(1, 7).fullBody()
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).rArm(40, 20, 0, 0, 90).lArm(20, 16, 0, 0, 50).rLeg(-8, 7, 16).lLeg(10, 7, 18).root(0, 0, 0).move(0, -0.8f, 0))
                .key(3.4f, Ease.OUT, p -> p.torso(2, -52, 0).head(-2, 0, 0).rArm(92, 84, 0, 0, 30).lArm(66, 0, 20, 0, 60).rLeg(-18, 8, 26).lLeg(20, 8, 30).root(0, 0, 0).move(0, -1.8f, -1.6f))
                .key(5, Ease.SNAP, p -> p.torso(12, 48, 0).head(-8, 0, 0).rArm(88, 0, 58, 0, 6).lArm(-24, 30, 0, 0, 50).rLeg(28, 7, 24).lLeg(-28, 7, 20).root(0, 0, 0).move(0, -1.8f, 3))
                .key(8.5f, Ease.LINEAR, p -> p.torso(12, 56, 0).head(-8, 0, 0).rArm(84, 0, 66, 0, 26).lArm(-24, 30, 0, 0, 50).rLeg(28, 7, 26).lLeg(-28, 7, 22).root(0, 0, 0).move(0, -2, 3))
                .key(11.4f, Ease.IN_OUT, p -> p.torso(16, 62, 0).head(-10, 0, 0).rArm(60, 0, 70, 0, 60).lArm(-10, 24, 0, 0, 70).rLeg(26, 7, 34).lLeg(-24, 7, 30).root(0, 0, 0).move(0, -2.8f, 2))
                .key(13, Ease.SNAP, p -> p.torso(-4, -34, 0).head(4, 0, 0).rArm(112, 72, 0, 0, 0).lArm(40, 0, 20, 0, 80).rLeg(-22, 8, 18).lLeg(26, 8, 24).root(0, 0, 0).move(0, -1.2f, 3.4f))
                .key(16, Ease.LINEAR, p -> p.torso(-4, -38, 0).head(4, 0, 0).rArm(118, 78, 0, 0, 4).lArm(40, 0, 20, 0, 80).rLeg(-22, 8, 18).lLeg(26, 8, 24).root(0, 0, 0).move(0, -1.2f, 3.2f))
                .key(20.4f, Ease.OUT, p -> p.torso(-22, -20, 0).head(10, 0, 0).rArm(196, 8, 0, 0, 40).lArm(110, 10, 0, 0, 30).rLeg(-12, 6, 30).lLeg(24, 6, 50).root(0, 0, 0).move(0, 2.4f, 0))
                .key(22, Ease.SNAP, p -> p.torso(34, 16, 0).head(-20, 0, 0).rArm(54, 0, 14, 0, 0).lArm(-34, 26, 0, 0, 40).rLeg(34, 7, 40).lLeg(-30, 7, 40).root(0, 0, 0).move(0, -3.4f, 4))
                .key(26, Ease.LINEAR, p -> p.torso(34, 18, 0).head(-20, 0, 0).rArm(50, 0, 14, 0, 0).lArm(-34, 26, 0, 0, 40).rLeg(34, 7, 40).lLeg(-30, 7, 40).root(0, 0, 0).move(0, -3.4f, 4))
                .key(32, p -> p.torso(4, 0, 0).head(-2, 0, 0).rArm(40, 14, 0, 0, 80).lArm(40, 14, 0, 0, 80).rLeg(-8, 6, 12).lLeg(10, 6, 14).root(0, 0, 0).move(0, -0.7f, 0))
                .fp(new Clip("ic_blade_fp").fade(1, 6)
                        .key(0, p -> p.rArm(80, 20, 0, 0, 60).rArmMove(1, -2, 0))
                        .key(3.4f, Ease.OUT, p -> p.rArm(98, 48, 0, 0, 24).rArmMove(3, 0.4f, 0))
                        .key(5, Ease.SNAP, p -> p.rArm(92, 0, 52, 0, 6).rArmMove(-3, 0, 2.4f))
                        .key(8.5f, Ease.LINEAR, p -> p.rArm(88, 0, 62, 0, 14).rArmMove(-4, -0.6f, 1.6f))
                        .key(11.4f, Ease.IN_OUT, p -> p.rArm(74, 0, 62, 0, 30).rArmMove(-4, -2, 0.6f))
                        .key(13, Ease.SNAP, p -> p.rArm(108, 34, 0, 0, 4).rArmMove(2, 1.4f, 2.4f))
                        .key(16, Ease.LINEAR, p -> p.rArm(114, 42, 0, 0, 8).rArmMove(3, 1.6f, 1.6f))
                        .key(20.4f, Ease.OUT, p -> p.rArm(150, 6, 0, 0, 30).rArmMove(0, 3, 0))
                        .key(22, Ease.SNAP, p -> p.rArm(74, 0, 22, 0, 0).rArmMove(-1, -0.6f, 3.2f))
                        .key(27, Ease.LINEAR, p -> p.rArm(66, 0, 22, 0, 4).rArmMove(-1, -1.6f, 2.4f))));
        // One arm up. They were already on the way.
        add(new Clip("ic_legion").fade(1.5f, 9)
                .key(0, p -> p.torso(4, 0, 0).head(4, 0, 0).rArm(60, 10, 16, 0, 110).lArm(4, 14, 0, 0, 26).rLeg(-4, 8, 8).lLeg(6, 8, 8).move(0, -0.4f, 0))
                .key(8, Ease.IN_OUT, p -> p.torso(10, -8, 0).head(12, 0, 0).rArm(74, 4, 34, 0, 124).lArm(-6, 18, 0, 0, 40).rLeg(-6, 10, 16).lLeg(8, 10, 16).move(0, -1, 0))
                .key(13, Ease.SNAP, p -> p.torso(-10, 10, 0).head(-14, 0, 0).rArm(172, 10, 0, 0, 6).lArm(-16, 24, 0, 0, 30).rLeg(-8, 11, 4).lLeg(8, 11, 6).move(0, 0, 0))
                .key(32, Ease.LINEAR, p -> p.torso(-12, 12, 0).head(-18, 0, 0).rArm(174, 10, 0, 0, 4).lArm(-18, 25, 0, 0, 30).rLeg(-8, 11, 4).lLeg(8, 11, 6).move(0, 0, 0)));
        // Arms out, chin up, and let the machine do it. Pieces land from the boots upwards: see SuitLayer.
        add(new Clip("transform_ironclad").fade(0.4f, 10).fullBody()
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(10, 20, 0, 0, 10).rLeg(0, 6, 0).lLeg(0, 6, 0).root(0, 0, 0).move(0, 0, 0))
                .key(5, Ease.OUT, p -> p.torso(-8, 0, 0).head(-8, 0, 0).arms(20, 62, 0, 0, 6).rLeg(-2, 9, 0).lLeg(2, 9, 0).root(0, 0, 0).move(0, 2, 0))
                .key(9, Ease.IN_OUT, p -> p.torso(-10, 0, 0).head(-12, 0, 0).arms(24, 74, 0, 0, 4).rLeg(-4, 10, 6).lLeg(4, 10, 6).root(0, 0, 0).move(0, 3.4f, 0))
                .key(14, Ease.SNAP, p -> p.torso(4, 0, 0).head(-4, 0, 0).arms(26, 70, 0, 0, 8).rLeg(-4, 10, 8).lLeg(4, 10, 8).root(0, 0, 0).move(0, 3, 0))
                .key(20, Ease.OUT, p -> p.torso(-6, 0, 0).head(-10, 0, 0).arms(30, 56, 0, 0, 20).rLeg(-4, 9, 8).lLeg(4, 9, 8).root(0, 0, 0).move(0, 2.6f, 0))
                .key(25, Ease.SNAP, p -> p.torso(12, 0, 0).head(12, 0, 0).arms(-6, 24, 0, 0, 50).rLeg(-16, 10, 30).lLeg(16, 10, 34).root(0, 0, 0).move(0, -2.6f, 0))
                .key(33, Ease.IN_OUT, p -> p.torso(-6, 0, 0).head(-4, 0, 0).arms(-10, 22, 0, 0, 26).rLeg(-5, 9, 2).lLeg(5, 9, 2).root(0, 0, 0).move(0, 0, 0)));
    }

    /** All temper: hooks, headbutts and stamping, with the weight thrown in behind. */
    private static void caldera() {
        Clip hook = new Clip("cd_hook").fade(0.4f, 5)
                .key(0, p -> p.torso(12, -30, -4).head(-6, 0, 0).rArm(60, 50, 0, 0, 80).lArm(30, 24, 0, 0, 80).rLeg(-12, 9, 22).lLeg(16, 9, 26).move(0, -1.4f, -0.4f))
                .key(1.8f, Ease.IN, p -> p.torso(8, -54, -8).head(-6, 0, 0).rArm(66, 82, 0, 0, 70).lArm(34, 30, 0, 0, 90).rLeg(-16, 9, 26).lLeg(20, 9, 32).move(0, -1.8f, -1.2f))
                .key(3, Ease.SNAP, p -> p.torso(20, 48, 8).head(-12, 0, -8).rArm(88, 0, 50, 0, 34).lArm(-20, 46, 0, 0, 60).rLeg(28, 7, 24).lLeg(-28, 9, 18).move(0, -1.9f, 3))
                .key(5, Ease.LINEAR, p -> p.torso(20, 54, 9).head(-12, 0, -10).rArm(86, 0, 60, 0, 38).lArm(-24, 48, 0, 0, 60).rLeg(30, 7, 24).lLeg(-28, 9, 18).move(0, -1.9f, 3))
                .key(10, p -> p.torso(10, 0, 0).head(-4, 0, 0).arms(24, 22, 0, 0, 62).rLeg(-6, 8, 14).lLeg(8, 8, 16).move(0, -0.9f, 0.4f));
        add(hook);
        add(hook.mirrored("cd_hook_l"));
        // With the mountain.
        add(new Clip("cd_head").fade(0.4f, 6)
                .key(0, p -> p.torso(-10, 0, 0).head(-14, 0, 0).arms(-10, 40, 0, 0, 60).rLeg(-10, 9, 18).lLeg(16, 9, 26).move(0, -0.8f, -1))
                .key(1.8f, Ease.IN, p -> p.torso(-22, 0, 0).head(-26, 0, 0).arms(-24, 54, 0, 0, 50).rLeg(-14, 9, 22).lLeg(20, 9, 32).move(0, -1, -1.8f))
                .key(3, Ease.SNAP, p -> p.torso(44, 0, 0).head(34, 0, 0).arms(-54, 42, 0, 0, 24).rLeg(28, 9, 34).lLeg(-26, 9, 24).move(0, -2.2f, 3.4f))
                .key(6, Ease.LINEAR, p -> p.torso(44, 0, 0).head(30, 0, 0).arms(-52, 44, 0, 0, 26).rLeg(28, 9, 34).lLeg(-26, 9, 24).move(0, -2.2f, 3.4f))
                .key(11, p -> p.torso(10, 0, 0).head(-4, 0, 0).arms(24, 22, 0, 0, 62).rLeg(-6, 8, 14).lLeg(8, 8, 16).move(0, -0.9f, 0.4f)));
        add(new Clip("cd_upper").fade(0.4f, 7)
                .key(0, p -> p.torso(24, 20, 0).head(-12, 0, 0).lArm(6, 20, 0, 0, 80).rArm(40, 30, 0, 0, 80).rLeg(16, 9, 46).lLeg(-4, 9, 44).move(0, -2.8f, 0))
                .key(2.6f, Ease.IN, p -> p.torso(34, 36, 0).head(-20, 0, 0).lArm(-20, 22, 0, 0, 70).rArm(44, 34, 0, 0, 84).rLeg(26, 9, 68).lLeg(4, 9, 64).move(0, -4.2f, -0.6f))
                .key(4, Ease.SNAP, p -> p.torso(-20, -40, 0).head(10, 0, 0).lArm(160, 0, 16, 0, 20).rArm(-24, 36, 0, 0, 50).rLeg(20, 8, 40).lLeg(-16, 8, 6).move(0, 2, 2.4f))
                .key(8, Ease.OUT, p -> p.torso(-20, -44, 0).head(10, 0, 0).lArm(168, 0, 14, 0, 14).rArm(-26, 38, 0, 0, 46).rLeg(22, 8, 46).lLeg(-14, 8, 8).move(0, 2.4f, 2.4f))
                .key(14, p -> p.torso(10, 0, 0).head(-4, 0, 0).arms(24, 22, 0, 0, 62).rLeg(-6, 8, 14).lLeg(8, 8, 16).move(0, -0.9f, 0)));
        add(new Clip("cd_stomp").fade(0.5f, 8).fullBody()
                .key(0, p -> p.torso(-6, 0, 0).head(6, 0, 0).arms(30, 50, 0, 0, 70).rLeg(60, 6, 80).lLeg(0, 6, 10).root(0, 0, 0).move(0, 0, 0))
                .key(3.6f, Ease.OUT, p -> p.torso(-18, 0, 0).head(16, 0, 0).arms(140, 50, 0, 0, 60).rLeg(104, 8, 110).lLeg(-6, 6, 4).root(0, 0, 0).move(0, 2.4f, 0))
                .key(6, Ease.IN, p -> p.torso(32, 0, 0).head(-12, 0, 0).arms(20, 50, 0, 0, 40).rLeg(34, 12, 34).lLeg(-10, 12, 44).root(0, 0, 0).move(0, -3.6f, 1))
                .key(9, Ease.LINEAR, p -> p.torso(34, 0, 0).head(-14, 0, 0).arms(16, 54, 0, 0, 40).rLeg(34, 12, 36).lLeg(-10, 12, 46).root(0, 0, 0).move(0, -3.8f, 1))
                .key(16, p -> p.torso(10, 0, 0).head(-4, 0, 0).arms(24, 22, 0, 0, 62).rLeg(-6, 8, 14).lLeg(8, 8, 16).root(0, 0, 0).move(0, -0.9f, 0)));

        // Palm up, and out they come.
        add(new Clip("cd_hatch").fade(1.5f, 6).returns()
                .key(0, p -> p.torso(6, 0, 0).head(-2, 0, 0).rArm(40, 14, 0, 0, 80).lArm(4, 16, 0, 0, 40))
                .key(5, Ease.BACK, p -> p.torso(-4, 14, 0).head(-6, 0, -6).rArm(66, 14, 0, 90, 64).lArm(-16, 22, 0, 0, 70).rLeg(-6, 9, 8).lLeg(8, 9, 10).move(0, -0.6f, 0))
                .key(80, Ease.LINEAR, p -> p.torso(-6, 16, 0).head(-8, 0, -8).rArm(70, 14, 0, 90, 62).lArm(-16, 22, 0, 0, 74).rLeg(-6, 9, 8).lLeg(8, 9, 10).move(0, -0.6f, 0))
                .fp(new Clip("cd_hatch_fp").fade(1.5f, 5).hold()
                        .key(0, p -> p.rArm(76, 6, 8, 60, 40).rArmMove(0, -1.6f, 0))
                        .key(5, Ease.BACK, p -> p.rArm(92, 4, 12, 90, 30).rArmMove(0, 0.2f, 1))));
        add(new Clip("cd_flick").fade(0.4f, 6)
                .key(0, p -> p.torso(0, -14, 0).head(-4, 0, 0).rArm(96, 26, 0, 40, 100))
                .key(1.6f, Ease.SNAP, p -> p.torso(8, 26, 0).head(-6, 0, 0).rArm(94, 0, 22, 40, 4))
                .key(6, Ease.LINEAR, p -> p.torso(8, 28, 0).head(-6, 0, 0).rArm(92, 0, 24, 40, 8)));
        add(new Clip("cd_send").fade(0.4f, 8)
                .key(0, p -> p.torso(-10, -36, 0).head(0, 0, 0).rArm(130, 50, 0, 0, 60).lArm(20, 30, 0, 0, 50).rLeg(-12, 9, 16).lLeg(16, 9, 22).move(0, -0.8f, -1))
                .key(2, Ease.SNAP, p -> p.torso(18, 40, 0).head(-12, 0, 0).rArm(90, 0, 24, 0, 0).lArm(-30, 36, 0, 0, 40).rLeg(26, 8, 20).lLeg(-26, 9, 14).move(0, -1.6f, 3))
                .key(9, Ease.LINEAR, p -> p.torso(18, 42, 0).head(-12, 0, 0).rArm(88, 0, 24, 0, 2).lArm(-30, 36, 0, 0, 40).rLeg(26, 8, 20).lLeg(-26, 9, 14).move(0, -1.6f, 3)));
        add(new Clip("cd_vent").fade(0.5f, 7)
                .key(0, p -> p.torso(4, -10, 0).head(-4, 0, 0).rArm(60, 20, 0, 0, 90).lArm(10, 20, 0, 0, 50).move(0, -0.8f, 0))
                .key(2.6f, Ease.IN, p -> p.torso(18, -20, 0).head(-10, 0, 0).rArm(40, 16, 0, 90, 60).lArm(-6, 24, 0, 0, 60).rLeg(-10, 9, 30).lLeg(14, 9, 34).move(0, -2.4f, 0))
                .key(4, Ease.SNAP, p -> p.torso(-10, 18, 0).head(0, 0, 0).rArm(108, 6, 0, 90, 34).lArm(-18, 30, 0, 0, 50).rLeg(-10, 9, 6).lLeg(12, 9, 8).move(0, 0.4f, 0.6f))
                .key(11, Ease.LINEAR, p -> p.torso(-10, 20, 0).head(0, 0, 0).rArm(112, 6, 0, 90, 30).lArm(-18, 30, 0, 0, 50).rLeg(-10, 9, 6).lLeg(12, 9, 8).move(0, 0, 0.6f))
                .fp(new Clip("cd_vent_fp").fade(0.5f, 5)
                        .key(0, p -> p.rArm(76, 0, 14, 60, 40).rArmMove(0, -2, 0))
                        .key(2.6f, Ease.IN, p -> p.rArm(70, 0, 14, 90, 40).rArmMove(0, -3, 0))
                        .key(4, Ease.SNAP, p -> p.rArm(106, 0, 14, 90, 26).rArmMove(0, 1.6f, 1.6f))
                        .key(10, Ease.LINEAR, p -> p.rArm(108, 0, 14, 90, 26).rArmMove(0, 1.4f, 1.4f))));
        // Reaches up, takes hold of something, and pulls.
        int call = CalderaAbilities.CALL;
        add(new Clip("cd_meteor").fade(1, 10)
                .key(0, p -> p.torso(10, 0, 0).head(4, 0, 0).arms(30, 20, 0, 0, 60).rLeg(-6, 10, 20).lLeg(8, 10, 22).move(0, -1.4f, 0))
                .key(7, Ease.OUT, p -> p.torso(-18, 0, 0).head(-24, 0, 0).arms(166, 26, 0, 0, 10).rLeg(-8, 12, 6).lLeg(8, 12, 8).move(0, 0.6f, 0))
                .key(call - 2, Ease.LINEAR, p -> p.torso(-22, 0, 0).head(-28, 0, 0).arms(172, 24, 0, 0, 16).rLeg(-8, 12, 4).lLeg(8, 12, 6).move(0, 1, 0))
                .key(call + 1, Ease.SNAP, p -> p.torso(30, 0, 0).head(-16, 0, 0).arms(46, 20, 0, 0, 30).rLeg(-14, 13, 40).lLeg(16, 13, 44).move(0, -3.4f, 0.6f))
                .key(call + 12, Ease.LINEAR, p -> p.torso(28, 0, 0).head(-20, 0, 0).arms(42, 22, 0, 0, 34).rLeg(-14, 13, 40).lLeg(16, 13, 44).move(0, -3.4f, 0.6f))
                .fp(new Clip("cd_meteor_fp").fade(1, 6)
                        .key(0, p -> p.arms(80, 8, 0, 0, 50).rArmMove(0, -2, 0).lArmMove(0, -2, 0))
                        .key(7, Ease.OUT, p -> p.arms(122, 10, 0, 0, 14).rArmMove(0, 1.4f, 1).lArmMove(0, 1.4f, 1))
                        .key(call - 2, Ease.LINEAR, p -> p.arms(126, 10, 0, 0, 18).rArmMove(0, 1.8f, 1).lArmMove(0, 1.8f, 1))
                        .key(call + 1, Ease.SNAP, p -> p.arms(80, 6, 0, 0, 14).rArmMove(0, -1, 2).lArmMove(0, -1, 2))));
        Clip fire = new Clip("cd_inferno").fade(1.5f, 7).returns(), fireFp = new Clip("cd_inferno_fp").fade(1.5f, 5).hold();
        fire.key(0, p -> p.torso(-6, 0, 0).head(0, 0, 0).arms(60, 30, 0, 0, 100).rLeg(-10, 10, 20).lLeg(14, 10, 26).move(0, -1.2f, -1));
        fireFp.key(0, p -> p.arms(84, 8, 8, 40, 56).rArmMove(0, -1, -1).lArmMove(0, -1, -1));
        for (int i = 0; i < 40; i++) {
            float w = i % 2 == 0 ? 1 : -1;
            fire.key(3 + i * 3, i == 0 ? Ease.SNAP : Ease.IN_OUT, p -> p.torso(14 + w, 2 * w, 0).head(-9, 0, 0).arms(89 + w, 2, 13, 40, 9).rLeg(-22, 9, 22).lLeg(26, 9, 34).move(0, -2.2f + 0.15f * w, 1.8f));
            fireFp.key(3 + i * 3, i == 0 ? Ease.SNAP : Ease.IN_OUT, p -> p.arms(93 + 0.8f * w, 3, 12, 40, 10).rArmMove(0.3f, 0.12f * w, 1.6f).lArmMove(-0.3f, -0.12f * w, 1.6f));
        }
        add(fire.fp(fireFp));
        add(new Clip("cd_palm").fade(0.6f, 8)
                .key(0, p -> p.torso(4, -40, 0).head(-2, 0, 0).rArm(60, 40, 0, 60, 110).lArm(60, 10, 10, 0, 50).rLeg(-20, 9, 30).lLeg(26, 9, 40).move(0, -2, -1.4f))
                .key(3, Ease.SNAP, p -> p.torso(28, 46, 0).head(-18, 0, 0).rArm(94, 0, 20, 60, 0).lArm(-40, 30, 0, 0, 40).rLeg(34, 7, 20).lLeg(-34, 9, 30).move(0, -2.4f, 4))
                .key(12, Ease.LINEAR, p -> p.torso(26, 46, 0).head(-18, 0, 0).rArm(92, 0, 20, 60, 2).lArm(-40, 30, 0, 0, 40).rLeg(34, 7, 20).lLeg(-34, 9, 30).move(0, -2.4f, 4))
                .fp(new Clip("cd_palm_fp").fade(0.5f, 6)
                        .key(0, p -> p.rArm(92, 8, 0, 60, 60).rArmMove(1, 0, -2))
                        .key(3, Ease.SNAP, p -> p.rArm(98, 0, 26, 60, 0).rArmMove(-0.6f, 1, 4.4f))
                        .key(11, Ease.LINEAR, p -> p.rArm(98, 0, 26, 60, 2).rArmMove(-0.6f, 1, 4))));
        // Both fists into the floor. The floor answers.
        int up = CalderaAbilities.ERUPT;
        add(new Clip("cd_eruption").fade(0.6f, 10).fullBody()
                .key(0, p -> p.torso(-8, 0, 0).head(4, 0, 0).arms(100, 30, 0, 0, 70).rLeg(-4, 10, 8).lLeg(4, 10, 8).root(0, 0, 0).move(0, 0, 0))
                .key(up - 3, Ease.OUT, p -> p.torso(-22, 0, 0).head(12, 0, 0).arms(176, 16, 0, 0, 50).rLeg(-10, 10, 20).lLeg(8, 10, 24).root(0, 0, 0).move(0, 1.4f, 0))
                .key(up, Ease.IN, p -> p.torso(58, 0, 0).head(-24, 0, 0).arms(64, 8, 0, 0, 4).rLeg(40, 14, 84).lLeg(20, 14, 84).root(0, 0, 0).move(0, -6, 0))
                .key(up + 3, Ease.SNAP, p -> p.torso(-24, 0, 0).head(-6, 0, 0).arms(-30, 66, 0, 0, 20).rLeg(-12, 12, 10).lLeg(20, 12, 40).root(0, 0, 0).move(0, 0, 0))
                .key(up + 13, Ease.LINEAR, p -> p.torso(-16, 0, 0).head(-6, 0, 0).arms(-20, 62, 0, 0, 26).rLeg(-8, 12, 14).lLeg(18, 12, 44).root(0, 0, 0).move(0, 0, 0)));
        // Hands together in front of him, fingers up. Then he lets the lid off.
        int open = CalderaAbilities.MOUNTAIN_OPEN;
        add(new Clip("iron_mountain").fade(2, 12).fullBody()
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(20, 14, 0, 0, 40).rLeg(-2, 8, 2).lLeg(2, 8, 2).root(0, 0, 0).move(0, 0, 0))
                .key(9, Ease.OUT, p -> p.torso(-4, 0, 0).head(4, 0, 0).arms(62, 0, 42, 0, 96).rLeg(-4, 10, 6).lLeg(4, 10, 6).root(0, 0, 0).move(0, -0.4f, 0))
                .key(open - 5, Ease.LINEAR, p -> p.torso(8, 0, 0).head(12, 0, 0).arms(66, 0, 46, 0, 100).rLeg(-8, 11, 16).lLeg(8, 11, 16).root(0, 0, 0).move(0, -1.2f, 0))
                .key(open - 1, Ease.IN, p -> p.torso(20, 0, 0).head(18, 0, 0).arms(70, 0, 48, 0, 108).rLeg(-12, 12, 30).lLeg(12, 12, 30).root(0, 0, 0).move(0, -2.6f, 0))
                .key(open + 1, Ease.SNAP, p -> p.torso(-20, 0, 0).head(-20, 0, 0).arms(74, 88, 0, 0, 16).rLeg(-10, 14, 4).lLeg(10, 14, 6).root(0, 0, 0).move(0, 0.6f, 0))
                .key(open + 26, Ease.LINEAR, p -> p.torso(-16, 0, 0).head(-14, 0, 0).arms(68, 84, 0, 0, 22).rLeg(-8, 13, 6).lLeg(8, 13, 8).root(0, 0, 0).move(0, 0, 0)));
        // Up out of the floor, a shoulder at a time.
        add(new Clip("transform_caldera").fade(0.4f, 10).fullBody()
                .key(0, p -> p.torso(40, 0, 0).head(30, 0, 0).arms(30, 16, 0, 0, 90).rLeg(50, 10, 110).lLeg(40, 10, 110).root(0, 0, 0).move(0, -8, 0))
                .key(12, Ease.IN_OUT, p -> p.torso(48, 0, 0).head(34, 0, 0).arms(40, 10, 10, 0, 110).rLeg(56, 10, 118).lLeg(46, 10, 118).root(0, 0, 0).move(0, -9, 0))
                .key(16, Ease.SNAP, p -> p.torso(-24, 0, 0).head(-26, 0, 0).arms(120, 60, 0, 0, 40).rLeg(-8, 13, 4).lLeg(8, 13, 4).root(0, 0, 0).move(0, 2.6f, 0))
                .key(25, Ease.LINEAR, p -> p.torso(-26, 0, 0).head(-28, 0, 0).arms(112, 66, 0, 0, 34).rLeg(-8, 13, 4).lLeg(8, 13, 4).root(0, 0, 0).move(0, 1.4f, 0))
                .key(35, Ease.IN_OUT, p -> p.torso(8, 0, 0).head(-6, 0, 0).arms(10, 22, 0, 0, 50).rLeg(-6, 9, 10).lLeg(6, 9, 10).root(0, 0, 0).move(0, -0.7f, 0)));
    }

    /** The least he can get away with. The other hand stays in its pocket. */
    private static void sans() {
        Clip swipe = new Clip("sa_swipe").fade(0.5f, 6)
                .key(0, p -> p.torso(2, -28, 0).head(0, 0, 4).rArm(84, 70, 0, 0, 50).lArm(-10, 15, 0, 0, 50).rLeg(-8, 6, 14).lLeg(10, 6, 14).move(0, -0.6f, -0.4f))
                .key(1, Ease.IN, p -> p.torso(2, -38, 0).head(0, 0, 4).rArm(84, 86, 0, 0, 40).lArm(-10, 15, 0, 0, 50).rLeg(-10, 6, 16).lLeg(12, 6, 16).move(0, -0.7f, -0.6f))
                .key(2, Ease.SNAP, p -> p.torso(8, 34, 0).head(-4, 0, -4).rArm(88, 0, 50, 0, 2).lArm(-14, 17, 0, 0, 52).rLeg(14, 6, 14).lLeg(-14, 6, 10).move(0, -0.7f, 1.4f))
                .key(5, Ease.LINEAR, p -> p.torso(8, 40, 0).head(-4, 0, -5).rArm(82, 0, 60, 0, 6).lArm(-14, 17, 0, 0, 52).rLeg(16, 6, 14).lLeg(-16, 6, 10).move(0, -0.7f, 1.5f));
        add(swipe);
        add(swipe.mirrored("sa_swipe_back"));
        add(new Clip("sa_jab").fade(0.5f, 6)
                .key(0, p -> p.torso(-2, -30, 0).head(0, 0, 0).rArm(40, 24, 0, 0, 100).lArm(-10, 15, 0, 0, 50).move(0, -0.5f, -1))
                .key(1.6f, Ease.IN, p -> p.torso(-4, -40, 0).head(0, 0, 0).rArm(30, 28, 0, 0, 116).lArm(-10, 15, 0, 0, 50).move(0, -0.6f, -1.4f))
                .key(3, Ease.SNAP, p -> p.torso(14, 34, 0).head(-10, 0, 0).rArm(92, 0, 14, 0, 0).lArm(-20, 17, 0, 0, 52).rLeg(24, 5, 24).lLeg(-22, 5, 14).move(0, -1.4f, 3))
                .key(7, Ease.LINEAR, p -> p.torso(13, 34, 0).head(-10, 0, 0).rArm(90, 0, 14, 0, 2).lArm(-20, 17, 0, 0, 52).rLeg(24, 5, 24).lLeg(-22, 5, 14).move(0, -1.4f, 3)));
        // Both hands in his pockets.
        add(new Clip("sa_kick").fade(0.5f, 6)
                .key(0, p -> p.torso(4, 0, 0).head(0, 0, 0).arms(-10, 15, 0, 0, 50).rLeg(-26, 4, 40).lLeg(4, 4, 8).move(0, -0.3f, 0))
                .key(1.6f, Ease.IN, p -> p.torso(8, 0, 0).head(-2, 0, 0).arms(-10, 15, 0, 0, 50).rLeg(-38, 4, 66).lLeg(6, 4, 12).move(0, -0.5f, -0.6f))
                .key(3, Ease.SNAP, p -> p.torso(-16, 0, 0).head(12, 0, 0).arms(-14, 17, 0, 0, 50).rLeg(92, 2, 2).lLeg(-4, 4, 6).move(0, 0, 1.6f))
                .key(7, Ease.LINEAR, p -> p.torso(-15, 0, 0).head(12, 0, 0).arms(-14, 17, 0, 0, 50).rLeg(86, 2, 6).lLeg(-4, 4, 6).move(0, 0, 1.5f)));
        add(new Clip("sa_lift").fade(0.5f, 7)
                .key(0, p -> p.torso(18, -26, 0).head(-10, 0, 0).rArm(-10, 24, 0, 0, 20).lArm(-10, 15, 0, 0, 50).rLeg(10, 6, 30).lLeg(-10, 6, 30).move(0, -1.6f, 0))
                .key(1.6f, Ease.IN, p -> p.torso(24, -34, 0).head(-14, 0, 0).rArm(-22, 26, 0, 0, 10).lArm(-10, 15, 0, 0, 50).rLeg(12, 6, 36).lLeg(-12, 6, 36).move(0, -2, 0))
                .key(3, Ease.SNAP, p -> p.torso(-14, 26, 0).head(-14, 0, 0).rArm(164, 6, 0, 0, 0).lArm(-18, 17, 0, 0, 52).rLeg(-6, 5, 4).lLeg(6, 5, 4).move(0, 1.2f, 0.8f))
                .key(8, Ease.LINEAR, p -> p.torso(-13, 28, 0).head(-14, 0, 0).rArm(168, 8, 0, 0, 4).lArm(-18, 17, 0, 0, 52).rLeg(-6, 5, 4).lLeg(6, 5, 4).move(0, 0.8f, 0.8f)));
        add(new Clip("sa_smash").fade(0.5f, 8)
                .key(0, p -> p.torso(-6, 0, 0).head(-6, 0, 0).arms(150, 10, 0, 0, 50))
                .key(3, Ease.OUT, p -> p.torso(-18, 0, 0).head(-10, 0, 0).arms(186, 6, 0, 0, 40).rLeg(-12, 6, 20).lLeg(6, 6, 12).move(0, 1.4f, -1))
                .key(5, Ease.SNAP, p -> p.torso(38, 0, 0).head(-24, 0, 0).arms(64, 0, 14, 0, 4).rLeg(34, 7, 52).lLeg(-26, 7, 30).move(0, -3, 3))
                .key(11, Ease.LINEAR, p -> p.torso(36, 0, 0).head(-24, 0, 0).arms(60, 0, 14, 0, 6).rLeg(34, 7, 52).lLeg(-26, 7, 30).move(0, -3, 3)));

        // Two fingers up, and up they come.
        Clip bones = new Clip("sa_bones").fade(1.2f, 6).returns(), bonesFp = new Clip("sa_bones_fp").fade(1.2f, 5).hold();
        for (int i = 0; i <= 14; i++) {
            float f = i % 2;
            bones.key(i * 4.5f, f > 0 ? Ease.SNAP : Ease.IN_OUT, p -> p.torso(2 + 3 * f, 14, 0).head(-2, 0, 3).rArm(82 + 12 * f, 6, 14, 0, 24 - 20 * f).lArm(-12, 15, 0, 0, 50).rLeg(-3, 5, 4).lLeg(4, 5, 4));
            bonesFp.key(i * 4.5f, f > 0 ? Ease.SNAP : Ease.IN_OUT, p -> p.rArm(92 + 8 * f, 0, 14, 20, 26 - 20 * f).rArmMove(0, 0.4f + f, 2 + 3 * f));
        }
        add(bones.fp(bonesFp));
        add(new Clip("sa_flick").fade(0.4f, 6)
                .key(0, p -> p.torso(4, -8, 0).head(0, 0, 0).rArm(50, 10, 20, 0, 90).lArm(-12, 15, 0, 0, 50))
                .key(2, Ease.SNAP, p -> p.torso(-2, 20, 0).head(-4, 0, 4).rArm(112, 14, 0, 0, 8).lArm(-14, 16, 0, 0, 50).move(0, 0.2f, 0.6f))
                .key(8, Ease.LINEAR, p -> p.torso(-2, 20, 0).head(-4, 0, 4).rArm(108, 14, 0, 0, 12).lArm(-14, 16, 0, 0, 50).move(0, 0.1f, 0.6f)));
        add(new Clip("sa_summon").fade(1, 7).hold()
                .key(0, p -> p.torso(4, 0, 0).head(4, 0, 0).rArm(40, 20, 0, 0, 80).lArm(-12, 15, 0, 0, 50))
                .key(4, Ease.BACK, p -> p.torso(-5, 8, 0).head(4, 0, -4).rArm(154, 26, 0, 0, 14).lArm(-14, 16, 0, 0, 50).rLeg(-4, 6, 6).lLeg(5, 6, 4))
                .key(14, p -> p.torso(-5, 10, 0).head(4, 0, -5).rArm(150, 28, 0, 0, 20).lArm(-14, 16, 0, 0, 50).rLeg(-4, 6, 6).lLeg(5, 6, 4))
                .fp(new Clip("sa_summon_fp").fade(1, 5).hold()
                        .key(0, p -> p.rArm(80, 10, 10, 0, 60).rArmMove(0, -3, 0))
                        .key(4, Ease.BACK, p -> p.rArm(118, 10, 6, 30, 14).rArmMove(2, 1.6f, 3))));
        add(new Clip("sa_crossfire").fade(0.8f, 9)
                .key(0, p -> p.torso(10, 0, 0).head(6, 0, 0).arms(50, 0, 44, 0, 90))
                .key(4, Ease.IN, p -> p.torso(14, 0, 0).head(8, 0, 0).arms(64, 0, 52, 0, 90).move(0, -1, 0))
                .key(7, Ease.SNAP, p -> p.torso(-10, 0, 0).head(-4, 0, 0).arms(96, 82, 0, 0, 8).rLeg(-4, 9, 4).lLeg(-2, 9, 4).move(0, 0.8f, 0))
                .key(26, Ease.LINEAR, p -> p.torso(-9, 0, 0).head(-4, 0, 3).arms(98, 80, 0, 0, 12).rLeg(-4, 9, 4).lLeg(-2, 9, 4).move(0, 0.4f, 0)));
        // As if he had been standing there the whole time.
        add(new Clip("sa_arrive").fade(0, 9)
                .key(0, p -> p.torso(-4, 0, 0).head(8, -30, 6).rArm(20, 24, 0, 0, 90).lArm(-10, 15, 0, 0, 50).rLeg(-3, 5, 4).lLeg(4, 5, 4))
                .key(4, Ease.OUT, p -> p.torso(-6, 0, 0).head(-4, -12, 5).rArm(56, 60, 0, 0, 70).lArm(-12, 16, 0, 0, 50).rLeg(-3, 5, 4).lLeg(4, 5, 4))
                .key(12, Ease.IN_OUT, p -> p.torso(4, 0, 0).head(-2, 0, 2).arms(-10, 15, 0, 0, 50).rLeg(-2, 5, 3).lLeg(2, 5, 2)));
        // An open hand, and it closes.
        add(new Clip("sa_soul").fade(1, 6).hold()
                .key(0, p -> p.torso(2, -8, 0).head(0, 0, 0).rArm(60, 20, 0, 0, 80).lArm(-12, 15, 0, 0, 50))
                .key(4, Ease.BACK, p -> p.torso(4, 26, 0).head(-6, 0, 4).rArm(94, 0, 18, 40, 4).lArm(-16, 16, 0, 0, 50).rLeg(-8, 6, 8).lLeg(10, 6, 12).move(0, -0.5f, 0.6f))
                .key(16, p -> p.torso(4, 26, 0).head(-6, 0, 4).rArm(98, 0, 18, 40, 12).lArm(-16, 16, 0, 0, 50).rLeg(-8, 6, 8).lLeg(10, 6, 12).move(0, -0.6f, 0.6f))
                .fp(new Clip("sa_soul_fp").fade(1, 5).hold()
                        .key(0, p -> p.rArm(78, 10, 10, 0, 50).rArmMove(0, -3, 0))
                        .key(4, Ease.BACK, p -> p.rArm(98, 0, 16, 60, 8).rArmMove(1, 1.2f, 5))));
        Clip fling = new Clip("sa_fling").fade(0.4f, 7)
                .key(0, p -> p.torso(4, 40, 0).head(-4, 0, 0).rArm(88, 0, 50, 0, 20).lArm(-14, 16, 0, 0, 50).move(0, -0.5f, 0.4f))
                .key(2, Ease.SNAP, p -> p.torso(2, -30, -4).head(-4, 0, 8).rArm(90, 88, 0, 0, 0).lArm(-14, 16, 0, 0, 50).rLeg(-6, 9, 8).lLeg(8, 9, 12).move(0, -0.8f, 0))
                .key(9, Ease.LINEAR, p -> p.torso(2, -32, -4).head(-4, 0, 8).rArm(88, 92, 0, 0, 4).lArm(-14, 16, 0, 0, 50).rLeg(-6, 9, 8).lLeg(8, 9, 12).move(0, -0.8f, 0));
        add(fling);
        add(fling.mirrored("sa_fling_l"));
        add(new Clip("sa_fling_up").fade(0.4f, 7)
                .key(0, p -> p.torso(14, 8, 0).head(4, 0, 0).rArm(40, 6, 0, 0, 30).lArm(-12, 15, 0, 0, 50).move(0, -1.2f, 0))
                .key(2, Ease.SNAP, p -> p.torso(-12, 10, 0).head(-10, 0, 0).rArm(172, 8, 0, 0, 0).lArm(-16, 16, 0, 0, 50).move(0, 0.8f, 0))
                .key(9, Ease.LINEAR, p -> p.torso(-11, 10, 0).head(-10, 0, 0).rArm(170, 10, 0, 0, 4).lArm(-16, 16, 0, 0, 50).move(0, 0.4f, 0)));
        add(new Clip("sa_fling_down").fade(0.4f, 7)
                .key(0, p -> p.torso(-8, 0, 0).head(-6, 0, 0).rArm(166, 8, 0, 0, 10).lArm(-12, 15, 0, 0, 50).move(0, 0.6f, 0))
                .key(2, Ease.SNAP, p -> p.torso(26, 14, 0).head(-14, 0, 0).rArm(38, 6, 0, 0, 0).lArm(-24, 17, 0, 0, 50).rLeg(16, 6, 30).lLeg(-12, 6, 20).move(0, -1.8f, 1))
                .key(9, Ease.LINEAR, p -> p.torso(25, 14, 0).head(-14, 0, 0).rArm(36, 6, 0, 0, 2).lArm(-24, 17, 0, 0, 50).rLeg(16, 6, 30).lLeg(-12, 6, 20).move(0, -1.8f, 1)));
        // One step to the side, hands where they were.
        Clip dodge = new Clip("sa_dodge").fade(0.3f, 6)
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(-10, 15, 0, 0, 50))
                .key(1.6f, Ease.SNAP, p -> p.torso(-4, -10, 22).head(2, 6, -14).arms(-10, 17, 0, 0, 50).rLeg(0, 26, 10).lLeg(0, -14, 2).move(-7, -1, 0))
                .key(5, Ease.LINEAR, p -> p.torso(-4, -10, 20).head(2, 6, -14).arms(-10, 17, 0, 0, 50).rLeg(0, 24, 10).lLeg(0, -12, 2).move(-6.4f, -1, 0))
                .key(9, Ease.IN_OUT, p -> p.torso(4, 0, 0).head(-2, 0, 0).arms(-10, 15, 0, 0, 50).rLeg(-2, 5, 3).lLeg(2, 5, 2).move(0, -0.2f, 0));
        add(dodge);
        add(dodge.mirrored("sa_dodge_l"));
        // Looks at the floor for a bit. Then he doesn't.
        int open = dev.ascendant.hero.sans.SansAbilities.HALL_OPEN;
        add(new Clip("bad_time").fade(1.6f, 10)
                .key(0, p -> p.torso(6, 0, 0).head(8, 0, 0).arms(-10, 15, 0, 0, 50).rLeg(-2, 5, 3).lLeg(2, 5, 2))
                .key(10, Ease.IN_OUT, p -> p.torso(12, 0, 0).head(26, 0, 0).arms(-8, 15, 0, 0, 50).rLeg(-2, 5, 3).lLeg(2, 5, 2).move(0, -0.4f, 0))
                .key(open - 8, Ease.LINEAR, p -> p.torso(12, 0, 0).head(27, 0, 0).arms(-8, 15, 0, 0, 50).rLeg(-2, 5, 3).lLeg(2, 5, 2).move(0, -0.4f, 0))
                .key(open - 2, Ease.IN_OUT, p -> p.torso(2, 0, 0).head(-4, 0, 0).arms(-10, 15, 0, 0, 50).rLeg(-2, 5, 3).lLeg(2, 5, 2))
                .key(open + 2, Ease.SNAP, p -> p.torso(-6, 10, 0).head(-4, 0, 5).rArm(120, 44, 0, 0, 30).lArm(-14, 16, 0, 0, 50).rLeg(-4, 7, 4).lLeg(4, 7, 4))
                .key(open + 24, Ease.LINEAR, p -> p.torso(-6, 10, 0).head(-4, 0, 7).rArm(116, 46, 0, 0, 36).lArm(-14, 16, 0, 0, 50).rLeg(-4, 7, 4).lLeg(4, 7, 4)));
        // A hand out of the dark, to shake. It turns out to be fine.
        add(new Clip("transform_sans").fade(0.4f, 10)
                .key(0, p -> p.torso(10, 0, 0).head(24, 0, 0).arms(-8, 15, 0, 0, 50).rLeg(-2, 5, 3).lLeg(2, 5, 2).move(0, -0.4f, 0))
                .key(17, Ease.LINEAR, p -> p.torso(10, 0, 0).head(24, 0, 0).arms(-8, 15, 0, 0, 50).rLeg(-2, 5, 3).lLeg(2, 5, 2).move(0, -0.4f, 0))
                .key(21, Ease.SNAP, p -> p.torso(-2, 0, 0).head(-6, 0, 0).arms(-10, 15, 0, 0, 50).rLeg(-2, 5, 3).lLeg(2, 5, 2))
                .key(28, Ease.IN_OUT, p -> p.torso(4, 14, 0).head(-4, 0, 5).rArm(74, 6, 6, 0, 16).lArm(-12, 15, 0, 0, 50).rLeg(-3, 5, 4).lLeg(4, 5, 4))
                .key(38, Ease.LINEAR, p -> p.torso(4, 14, 0).head(-4, 0, 6).rArm(74, 6, 6, 0, 18).lArm(-12, 15, 0, 0, 50).rLeg(-3, 5, 4).lLeg(4, 5, 4))
                .key(46, Ease.IN_OUT, p -> p.torso(5, 0, 0).head(-2, 0, 2).arms(-10, 15, 0, 0, 50).rLeg(-2, 5, 3).lLeg(2, 5, 2)));
    }

    /** Everything Frisk does is small and quick, apart from the things that aren't. */
    private static void frisk() {
        add(new Clip("fr_swing").fade(0.4f, 5)
                .key(0, p -> p.torso(4, -26, 0).head(0, 0, 0).rArm(120, 46, 0, 0, 60).lArm(14, 14, 0, 0, 40).rLeg(-8, 4, 10).lLeg(10, 4, 14).move(0, -0.4f, -0.4f))
                .key(2, Ease.SNAP, p -> p.torso(10, 32, 0).head(-4, 0, 0).rArm(72, 0, 34, 0, 6).lArm(-16, 18, 0, 0, 40).rLeg(18, 4, 14).lLeg(-18, 4, 12).move(0, -0.8f, 1.6f))
                .key(4, Ease.LINEAR, p -> p.torso(10, 38, 0).head(-4, 0, 0).rArm(62, 0, 46, 0, 10).lArm(-18, 18, 0, 0, 40).rLeg(18, 4, 14).lLeg(-18, 4, 12).move(0, -0.8f, 1.7f)));
        add(new Clip("fr_back").fade(0.4f, 5)
                .key(0, p -> p.torso(8, 36, 0).head(-4, 0, 0).rArm(74, 0, 58, 0, 60).lArm(-14, 18, 0, 0, 40).rLeg(14, 4, 12).lLeg(-14, 4, 12).move(0, -0.8f, 0.8f))
                .key(2, Ease.SNAP, p -> p.torso(6, -30, 0).head(-2, 0, 0).rArm(88, 62, 0, 0, 4).lArm(24, 12, 0, 0, 40).rLeg(-16, 4, 12).lLeg(18, 4, 16).move(0, -0.8f, 1.6f))
                .key(4, Ease.LINEAR, p -> p.torso(6, -34, 0).head(-2, 0, 0).rArm(84, 72, 0, 0, 8).lArm(26, 12, 0, 0, 40).rLeg(-16, 4, 12).lLeg(18, 4, 16).move(0, -0.8f, 1.6f)));
        add(new Clip("fr_poke").fade(0.4f, 5)
                .key(0, p -> p.torso(2, -34, 0).head(0, 0, 0).rArm(40, 14, 0, 0, 100).lArm(40, 10, 10, 0, 30).rLeg(-10, 4, 12).lLeg(12, 4, 18).move(0, -0.6f, -0.8f))
                .key(2, Ease.SNAP, p -> p.torso(14, 38, 0).head(-6, 0, 0).rArm(86, 0, 12, 0, 0).lArm(-24, 14, 0, 0, 40).rLeg(28, 4, 22).lLeg(-26, 4, 10).move(0, -1.4f, 3.2f))
                .key(4, Ease.LINEAR, p -> p.torso(14, 40, 0).head(-6, 0, 0).rArm(86, 0, 14, 0, 2).lArm(-24, 14, 0, 0, 40).rLeg(28, 4, 22).lLeg(-26, 4, 10).move(0, -1.4f, 3.4f)));
        add(new Clip("fr_shove").fade(0.4f, 6)
                .key(0, p -> p.torso(-6, 0, 0).head(2, 0, 0).arms(64, 6, 0, 0, 100).rLeg(-10, 4, 18).lLeg(12, 4, 22).move(0, -0.8f, -1))
                .key(3, Ease.SNAP, p -> p.torso(22, 0, 0).head(-12, 0, 0).arms(92, 4, 0, 0, 4).rLeg(28, 4, 26).lLeg(-28, 4, 12).move(0, -1.6f, 3))
                .key(6, Ease.LINEAR, p -> p.torso(22, 0, 0).head(-12, 0, 0).arms(90, 4, 0, 0, 8).rLeg(28, 4, 26).lLeg(-28, 4, 12).move(0, -1.6f, 3)));
        Clip over = new Clip("fr_over").fade(0.5f, 8)
                .key(0, p -> p.torso(-6, -10, 0).head(-4, 0, 0).rArm(140, 10, 0, 0, 40).lArm(130, 4, 12, 0, 60).rLeg(-8, 4, 14).lLeg(8, 4, 16))
                .key(2.6f, Ease.OUT, p -> p.torso(-18, -14, 0).head(-8, 0, 0).rArm(186, 8, 0, 0, 50).lArm(172, 4, 16, 0, 70).rLeg(-16, 5, 24).lLeg(10, 5, 10).move(0, 1.6f, -1.2f))
                .key(4, Ease.SNAP, p -> p.torso(34, 14, 0).head(-20, 0, 0).rArm(58, 0, 10, 0, 2).lArm(50, 0, 16, 0, 20).rLeg(34, 5, 44).lLeg(-28, 5, 26).move(0, -2.6f, 3.4f))
                .key(9, Ease.LINEAR, p -> p.torso(33, 16, 0).head(-20, 0, 0).rArm(54, 0, 12, 0, 4).lArm(46, 0, 18, 0, 24).rLeg(34, 5, 44).lLeg(-28, 5, 26).move(0, -2.6f, 3.4f));
        add(over);

        // Weapon back, eyes on whoever it is, waiting for the middle.
        add(new Clip("fr_ready").fade(2, 4).hold()
                .key(0, p -> p.torso(4, -20, 0).head(0, 0, 0).rArm(80, 30, 0, 0, 70).lArm(50, 8, 10, 0, 30))
                .key(5, Ease.OUT, p -> p.torso(6, -40, 0).head(-2, 0, 0).rArm(116, 58, 0, 0, 74).lArm(78, 4, 14, 0, 14).rLeg(-22, 5, 26).lLeg(22, 5, 30).move(0, -1.6f, -1))
                .key(30, p -> p.torso(7, -44, 0).head(-2, 0, 0).rArm(118, 62, 0, 0, 78).lArm(80, 4, 14, 0, 12).rLeg(-22, 5, 28).lLeg(22, 5, 32).move(0, -1.8f, -1.2f))
                .fp(new Clip("fr_ready_fp").fade(1.4f, 4).hold()
                        .key(0, p -> p.rArm(88, 10, 4, 10, 30))
                        .key(5, Ease.OUT, p -> p.rArm(92, 27, 0, 20, 34).rArmMove(3, -2.2f, 4))
                        .key(30, p -> p.rArm(94, 29, 0, 20, 36).rArmMove(3.2f, -2.1f, 3.6f))));
        add(new Clip("fr_slash").fade(0.3f, 8)
                .key(0, p -> p.torso(4, -44, 0).head(-2, 0, 0).rArm(124, 64, 0, 0, 60).lArm(70, 4, 14, 0, 20).rLeg(-22, 5, 28).lLeg(22, 5, 32).move(0, -1.6f, -1))
                .key(3, Ease.SNAP, p -> p.torso(24, 60, 0).head(-12, 0, 0).rArm(60, 0, 62, 0, 0).lArm(-40, 26, 0, 0, 20).rLeg(38, 5, 36).lLeg(-36, 5, 16).move(0, -2.6f, 5))
                .key(9, Ease.LINEAR, p -> p.torso(23, 66, 0).head(-12, 0, 0).rArm(54, 0, 74, 0, 4).lArm(-42, 28, 0, 0, 20).rLeg(38, 5, 36).lLeg(-36, 5, 16).move(0, -2.6f, 5.2f))
                .fp(new Clip("fr_slash_fp").fade(0.3f, 6)
                        .key(0, p -> p.rArm(108, 20, 0, 24, 30).rArmMove(3, -1, 3))
                        .key(3, Ease.SNAP, p -> p.rArm(78, 0, 40, 30, 4).rArmMove(-3, -2.4f, 7))
                        .key(8, Ease.LINEAR, p -> p.rArm(72, 0, 48, 30, 6).rArmMove(-4, -4, 7))));
        Clip flurry = new Clip("fr_flurry").fade(0.3f, 7);
        for (int i = 0; i < 5; i++) {
            float s = i % 2 == 0 ? 1 : -1;
            flurry.key(i * 3 + 0.5f, Ease.SNAP, p -> p.torso(14, 34 * s, 0).head(-6, 0, 0).rArm(s > 0 ? 92 : 50, 4, 12, 0, s > 0 ? 0 : 110).lArm(s > 0 ? 50 : 92, 4, 12, 0, s > 0 ? 110 : 0).rLeg(20, 5, 26).lLeg(-20, 5, 20).move(0, -1.6f, 2.6f + 0.4f * s));
        }
        add(flurry);
        add(new Clip("fr_kick").fade(0.3f, 8).fullBody()
                .key(0, p -> p.torso(10, -20, 0).head(0, 0, 0).arms(30, 50, 0, 0, 30).rLeg(-10, 6, 40).lLeg(10, 6, 30).root(0, 0, 0).move(0, -1.6f, 0))
                .key(3, Ease.SNAP, p -> p.torso(-22, 0, 0).head(14, 0, 0).arms(40, 88, 0, 0, 6).rLeg(118, 2, 0).lLeg(-6, 3, 2).root(0, 200, 0).move(0, 3, 2.4f))
                .key(6, Ease.OUT, p -> p.torso(-18, 0, 0).head(10, 0, 0).arms(60, 80, 0, 0, 10).rLeg(96, 4, 10).lLeg(-6, 3, 4).root(0, 330, 0).move(0, 3, 2.4f))
                .key(10, p -> p.torso(4, 0, 0).head(0, 0, 0).arms(20, 40, 0, 0, 20).rLeg(6, 4, 16).lLeg(-4, 4, 10).root(0, 360, 0).move(0, -0.4f, 1)));
        add(new Clip("fr_pan").fade(0.3f, 9)
                .key(0, p -> p.torso(-16, -20, 0).head(-6, 0, 0).rArm(178, 20, 0, 0, 40).lArm(150, 6, 18, 0, 50).rLeg(-14, 5, 26).lLeg(12, 5, 12).move(0, 1.2f, -1))
                .key(3.4f, Ease.SNAP, p -> p.torso(40, 16, 0).head(-24, 0, 0).rArm(66, 0, 10, 0, 0).lArm(56, 0, 18, 0, 14).rLeg(36, 6, 52).lLeg(-30, 6, 34).move(0, -3.4f, 4))
                .key(5, Ease.OUT, p -> p.torso(34, 16, 0).head(-22, 0, 0).rArm(82, 0, 10, 0, 6).lArm(66, 0, 18, 0, 20).rLeg(34, 6, 50).lLeg(-30, 6, 34).move(0, -3.0f, 4))
                .key(10, Ease.LINEAR, p -> p.torso(36, 16, 0).head(-22, 0, 0).rArm(72, 0, 10, 0, 4).lArm(60, 0, 18, 0, 18).rLeg(34, 6, 50).lLeg(-30, 6, 34).move(0, -3.2f, 4)));

        add(new Clip("fr_act_hold").fade(1.5f, 5).hold()
                .key(0, p -> p.torso(1, 0, 0).head(0, 0, 0).arms(8, 6, 0, 0, 20))
                .key(5, Ease.IN_OUT, p -> p.torso(2, 6, 0).head(-2, 0, 5).rArm(46, 4, 22, 0, 96).lArm(30, 4, 26, 0, 84).rLeg(-2, 3, 2).lLeg(3, 3, 3)));
        add(new Clip("fr_check").fade(0.8f, 7)
                .key(0, p -> p.torso(4, 0, 0).head(0, 0, 0).rArm(60, 6, 0, 0, 80).lArm(10, 8, 0, 0, 20))
                .key(4, Ease.OUT, p -> p.torso(20, 8, 0).head(-10, 0, 12).rArm(92, 0, 14, 0, 122).lArm(-8, 12, 0, 0, 30).rLeg(10, 4, 14).lLeg(-10, 4, 6).move(0, -0.6f, 1.4f))
                .key(12, Ease.LINEAR, p -> p.torso(20, 8, 0).head(-10, 0, 14).rArm(92, 0, 14, 0, 124).lArm(-8, 12, 0, 0, 30).rLeg(10, 4, 14).lLeg(-10, 4, 6).move(0, -0.6f, 1.4f)));
        add(new Clip("fr_calm").fade(0.8f, 8)
                .key(0, p -> p.torso(2, 0, 0).head(0, 0, 0).arms(40, 10, 0, 0, 50))
                .key(4, Ease.IN_OUT, p -> p.torso(8, 0, 0).head(-4, 0, 7).arms(62, 26, 0, -60, 26).rLeg(4, 3, 6).lLeg(-4, 3, 4).move(0, -0.3f, 0.6f))
                .key(13, Ease.IN_OUT, p -> p.torso(8, 0, 0).head(-4, 0, 8).arms(50, 30, 0, -60, 26).rLeg(4, 3, 6).lLeg(-4, 3, 4).move(0, -0.3f, 0.6f)));
        add(new Clip("fr_threaten").fade(0.5f, 8)
                .key(0, p -> p.torso(-8, 0, 0).head(8, 0, 0).arms(-10, 10, 0, 0, 30).move(0, 0.2f, -0.6f))
                .key(3, Ease.SNAP, p -> p.torso(18, 0, 0).head(2, 0, 0).arms(-34, 26, 0, 0, 24).rLeg(26, 5, 26).lLeg(-18, 5, 8).move(0, -1.2f, 2.4f))
                .key(12, Ease.LINEAR, p -> p.torso(18, 0, 0).head(2, 0, 0).arms(-36, 26, 0, 0, 26).rLeg(26, 5, 26).lLeg(-18, 5, 8).move(0, -1.2f, 2.4f)));
        // Puts the stick down and holds out a hand.
        add(new Clip("fr_mercy").fade(1, 10)
                .key(0, p -> p.torso(4, 0, 0).head(4, 0, 0).arms(10, 8, 0, 0, 30))
                .key(6, Ease.IN_OUT, p -> p.torso(10, 10, 0).head(-6, 0, 6).rArm(74, 0, 6, 70, 14).lArm(4, 8, 0, 0, 16).rLeg(12, 3, 12).lLeg(-10, 3, 6).move(0, -0.5f, 1.4f))
                .key(24, Ease.LINEAR, p -> p.torso(10, 10, 0).head(-6, 0, 9).rArm(78, 0, 6, 70, 10).lArm(4, 8, 0, 0, 16).rLeg(12, 3, 12).lLeg(-10, 3, 6).move(0, -0.5f, 1.4f)));
        // Their heart is in their hands, then it is out there, and then it is theirs again.
        int lit = dev.ascendant.hero.frisk.Frisk.SAVE_AT, gone = dev.ascendant.hero.frisk.Frisk.LOAD_AT;
        add(new Clip("fr_save").fade(0.6f, 9)
                .key(0, p -> p.torso(8, 0, 0).head(14, 0, 0).arms(40, 0, 30, 0, 110))
                .key(3, Ease.OUT, p -> p.torso(16, 0, 0).head(22, 0, 0).arms(58, 0, 40, 0, 118).rLeg(14, 4, 34).lLeg(-8, 4, 22).move(0, -1.8f, 0))
                .key(lit - 1, Ease.IN, p -> p.torso(2, 0, 0).head(-2, 0, 0).arms(96, 0, 10, 0, 34).rLeg(6, 4, 10).lLeg(-5, 4, 6).move(0, 0.2f, -1.2f))
                .key(lit + 2, Ease.BACK, p -> p.torso(-15, 0, 0).head(-16, 0, 0).arms(84, 78, 0, -30, 10).rLeg(-8, 6, 5).lLeg(6, 6, 3).move(0, 1.8f, 0.6f))
                .key(lit + 11, Ease.LINEAR, p -> p.torso(-12, 0, 0).head(-14, 0, 0).arms(78, 72, 0, -30, 14).rLeg(-7, 6, 5).lLeg(6, 6, 3).move(0, 1.3f, 0.4f))
                .key(lit + 18, Ease.IN_OUT, p -> p.torso(4, 0, 0).head(8, 0, 0).rArm(62, 0, 40, 0, 112).lArm(12, 6, 0, 0, 14).rLeg(-2, 3, 2).lLeg(2, 3, 2)));
        // Lets go of here.
        add(new Clip("fr_unmake").fade(1.5f, 1).hold()
                .key(0, p -> p.torso(4, 0, 0).head(10, 0, 0).arms(20, 4, 10, 0, 40))
                .key(4, Ease.OUT, p -> p.torso(18, 0, 0).head(30, 0, 0).arms(62, 0, 42, 0, 118).rLeg(10, 4, 26).lLeg(-6, 4, 20).move(0, -1, 0))
                .key(8, Ease.SNAP, p -> p.torso(-20, 0, 0).head(-26, 0, 0).arms(-24, 62, 0, 0, 16).rLeg(-16, 8, 20).lLeg(-8, 8, 34).move(0, 3.4f, 0))
                .key(gone, Ease.LINEAR, p -> p.torso(-24, 0, 0).head(-30, 0, 0).arms(-30, 70, 0, 0, 20).rLeg(-20, 9, 26).lLeg(-10, 9, 40).move(0, 7, 0)));
        // Comes together on one knee, and looks up.
        add(new Clip("fr_load").fade(0, 9)
                .key(0, p -> p.torso(-10, 0, 0).head(-12, 0, 0).arms(30, 60, 0, 0, 30).rLeg(-8, 6, 24).lLeg(4, 6, 36).move(0, 4, 0))
                .key(7, Ease.IN, p -> p.torso(34, 0, 0).head(30, 0, 0).rArm(64, 0, 10, 0, 6).lArm(-18, 26, 0, 0, 30).rLeg(66, 6, 94).lLeg(-14, 6, 80).move(0, -6.2f, 0))
                .key(13, Ease.LINEAR, p -> p.torso(35, 0, 0).head(26, 0, 0).rArm(64, 0, 10, 0, 8).lArm(-16, 24, 0, 0, 32).rLeg(66, 6, 94).lLeg(-14, 6, 80).move(0, -6.4f, 0))
                .key(19, Ease.IN_OUT, p -> p.torso(12, 0, 0).head(-6, 0, 0).rArm(58, 0, 40, 0, 112).lArm(6, 8, 0, 0, 20).rLeg(24, 4, 40).lLeg(-8, 4, 26).move(0, -2.2f, 0))
                .key(26, Ease.IN_OUT, p -> p.torso(-2, 0, 0).head(-2, 0, 0).rArm(60, 0, 40, 0, 112).lArm(6, 6, 0, 0, 14).rLeg(-1, 3, 1).lLeg(1, 3, 1)));
        add(new Clip("fr_item").fade(1, 5).hold()
                .key(0, p -> p.torso(4, 0, 0).head(8, 0, 0).rArm(40, 8, 0, 0, 60).lArm(20, 8, 0, 0, 40))
                .key(4, Ease.OUT, p -> p.torso(4, 6, 0).head(10, 0, 4).rArm(56, 0, 14, 0, 62).lArm(46, 0, 30, 0, 60))
                .fp(new Clip("fr_item_fp").fade(1, 5).hold()
                        .key(0, p -> p.rArm(70, 0, 8, 0, 30).rArmMove(0, -3, 0))
                        .key(4, Ease.OUT, p -> p.rArm(80, 0, 2, 0, 22).rArmMove(1, -0.8f, 5))));
        Clip eat = new Clip("fr_eat").fade(0.6f, 6).key(0, p -> p.torso(4, 6, 0).head(4, 0, 0).rArm(70, 0, 16, 0, 90).lArm(30, 4, 20, 0, 60));
        for (int i = 0; i < 4; i++) {
            float up = i % 2;
            eat.key(3 + i * 3, Ease.IN_OUT, p -> p.torso(5, 4, 0).head(-2 + 9 * up, 0, 0).rArm(94, 0, 20, 0, 116 - 6 * up).lArm(30, 4, 20, 0, 60));
        }
        add(eat);
        add(new Clip("fr_throw").fade(0.4f, 7)
                .key(0, p -> p.torso(-8, -30, 0).head(0, 0, 0).rArm(130, 34, 0, 0, 90).lArm(60, 4, 10, 0, 10).rLeg(-16, 4, 18).lLeg(16, 4, 14))
                .key(3, Ease.SNAP, p -> p.torso(20, 34, 0).head(-8, 0, 0).rArm(82, 0, 16, 0, 2).lArm(-20, 14, 0, 0, 30).rLeg(24, 4, 22).lLeg(-22, 4, 10).move(0, -1.2f, 2.4f))
                .key(8, Ease.LINEAR, p -> p.torso(20, 38, 0).head(-8, 0, 0).rArm(64, 0, 24, 0, 4).lArm(-20, 14, 0, 0, 30).rLeg(24, 4, 22).lLeg(-22, 4, 10).move(0, -1.2f, 2.4f)));

        // Down on one knee, and then not.
        int up = dev.ascendant.hero.frisk.Frisk.REFUSE_AT;
        add(new Clip("fr_refuse").fade(0.6f, 10)
                .key(0, p -> p.torso(14, 0, 0).head(20, 0, 0).arms(10, 10, 0, 0, 20))
                .key(5, Ease.IN, p -> p.torso(34, 0, 0).head(30, 0, 0).rArm(70, 0, 44, 0, 104).lArm(20, 6, 0, 0, 10).rLeg(66, 6, 92).lLeg(-14, 6, 78).move(0, -6, 0))
                .key(up - 3, Ease.LINEAR, p -> p.torso(37, 0, 0).head(32, 0, 0).rArm(72, 0, 46, 0, 108).lArm(20, 6, 0, 0, 10).rLeg(66, 6, 92).lLeg(-14, 6, 78).move(0, -6.2f, 0))
                .key(up + 2, Ease.SNAP, p -> p.torso(-14, 0, 0).head(-10, 0, 0).arms(20, 58, 0, 0, 10).rLeg(-10, 8, 6).lLeg(8, 8, 6).move(0, 1.2f, 0))
                .key(up + 14, Ease.IN_OUT, p -> p.torso(2, 0, 0).head(-2, 0, 0).arms(8, 10, 0, 0, 20).rLeg(-2, 4, 3).lLeg(3, 4, 3)));
        int dream = dev.ascendant.hero.frisk.FriskAbilities.DREAM_AT;
        add(new Clip("fr_dream").fade(1.5f, 14)
                .key(0, p -> p.torso(4, 0, 0).head(10, 0, 0).arms(20, 6, 0, 0, 40))
                .key(8, Ease.IN_OUT, p -> p.torso(8, 0, 0).head(16, 0, 0).arms(64, 0, 34, 0, 106).rLeg(-2, 2, 1).lLeg(2, 2, 1))
                .key(dream - 3, Ease.LINEAR, p -> p.torso(10, 0, 0).head(18, 0, 0).arms(66, 0, 36, 0, 110).rLeg(-2, 2, 1).lLeg(2, 2, 1).move(0, 0.6f, 0))
                .key(dream + 1, Ease.BACK, p -> p.torso(-14, 0, 0).head(-16, 0, 0).arms(70, 84, 0, -40, 8).rLeg(-8, 5, 10).lLeg(6, 5, 4).move(0, 4.5f, 0))
                .key(dream + 16, Ease.IN_OUT, p -> p.torso(-12, 0, 0).head(-14, 0, 0).arms(66, 80, 0, -40, 12).rLeg(-7, 5, 12).lLeg(7, 5, 6).move(0, 3.6f, 0)));
        // Head down. Walks the weapon round behind. The rest happens in the dark.
        int cut = dev.ascendant.hero.frisk.FriskAbilities.RED_CUT, back = dev.ascendant.hero.frisk.FriskAbilities.RED_BACK;
        add(new Clip("fr_red").fade(1.5f, 12)
                .key(0, p -> p.torso(4, 0, 0).head(14, 0, 0).arms(4, 6, 0, 0, 12))
                .key(8, Ease.IN_OUT, p -> p.torso(10, -14, 0).head(24, 0, 0).rArm(20, 26, 0, 0, 20).lArm(4, 6, 0, 0, 12).rLeg(-8, 4, 10).lLeg(10, 4, 14).move(0, -0.8f, 0))
                .key(cut - 4, Ease.OUT, p -> p.torso(12, -58, 0).head(-2, 0, 0).rArm(96, 84, 0, 0, 40).lArm(80, 6, 14, 0, 20).rLeg(-26, 5, 36).lLeg(26, 5, 40).move(0, -2.4f, -1.6f))
                .key(cut, Ease.SNAP, p -> p.torso(28, 74, 0).head(-14, 0, 0).rArm(88, 0, 70, 0, 0).lArm(-46, 34, 0, 0, 10).rLeg(44, 5, 46).lLeg(-44, 5, 20).move(0, -3.4f, 6))
                .key(back + 4, Ease.LINEAR, p -> p.torso(27, 78, 0).head(-10, 0, 0).rArm(84, 0, 76, 0, 2).lArm(-46, 36, 0, 0, 10).rLeg(44, 5, 46).lLeg(-44, 5, 20).move(0, -3.4f, 6)));
        // Face down in the flowers. Gets up.
        add(new Clip("transform_frisk").fade(0.2f, 10).fullBody()
                .key(0, p -> p.torso(0, 0, 0).head(0, 40, 0).arms(150, 30, 0, 0, 40).rLeg(0, 6, 4).lLeg(0, 6, 20).root(84, 0, 0).move(0, -12, 0))
                .key(12, Ease.LINEAR, p -> p.torso(0, 0, 0).head(0, 40, 0).arms(150, 30, 0, 0, 40).rLeg(0, 6, 4).lLeg(0, 6, 20).root(84, 0, 0).move(0, -12, 0))
                .key(20, Ease.IN_OUT, p -> p.torso(34, 0, 0).head(-10, 0, 0).arms(56, 10, 0, 0, 6).rLeg(70, 6, 96).lLeg(-10, 6, 80).root(10, 0, 0).move(0, -6, 0))
                .key(30, Ease.IN_OUT, p -> p.torso(-4, 0, 0).head(-10, 0, 0).arms(4, 14, 0, 0, 16).rLeg(-1, 3, 2).lLeg(1, 3, 2).root(0, 0, 0).move(0, 0.4f, 0))
                .key(42, Ease.IN_OUT, p -> p.torso(1, 0, 0).head(0, 0, 0).rArm(4, 6, 0, 0, 22).lArm(2, 6, 0, 0, 10).rLeg(-1, 2, 1).lLeg(1, 2, 1).root(0, 0, 0)));
    }

    /** Crease: straight fingers, straight lines, and never in a hurry to get there, since he already is. */
    private static void crease() {
        // ---- contact at tick 3, 3, 4, 4 and 5
        add(new Clip("cr_edge").fade(0.6f, 6)
                .key(0, p -> p.torso(0, -24, 0).head(0, 0, 0).rArm(76, -18, 40, 90, 86).lArm(-6, 16, 0, 0, 34).rLeg(-6, 4, 6).lLeg(8, 4, 8))
                .key(3, Ease.SNAP, p -> p.torso(4, 40, 0).head(-2, 0, 0).rArm(90, 30, 0, 90, 2).lArm(-14, 20, 0, 0, 34).rLeg(-20, 4, 10).lLeg(18, 4, 16).move(0, -0.7f, 1.8f))
                .key(5, Ease.LINEAR, p -> p.torso(4, 44, 0).head(-2, 0, 0).rArm(90, 38, 0, 90, 4).lArm(-14, 20, 0, 0, 34).rLeg(-20, 4, 10).lLeg(18, 4, 16).move(0, -0.7f, 1.9f))
                .key(9, p -> p.torso(-2, 6, 0).head(0, 0, 0).rArm(20, 12, 0, 0, 40).lArm(-6, 16, 0, 0, 34).rLeg(-4, 3, 2).lLeg(4, 5, 4)));
        add(new Clip("cr_back").fade(0.6f, 6)
                .key(0, p -> p.torso(3, 44, 0).head(0, 0, 0).rArm(88, -44, 0, 60, 70).lArm(-6, 16, 0, 0, 34).rLeg(-8, 4, 8).lLeg(10, 4, 10))
                .key(3, Ease.SNAP, p -> p.torso(0, -48, 0).head(0, 0, 0).rArm(88, 62, 0, 90, 0).lArm(-20, 24, 0, 0, 30).rLeg(14, 5, 12).lLeg(-18, 4, 10).move(0, -0.7f, 1.2f))
                .key(5, Ease.LINEAR, p -> p.torso(0, -52, 0).head(0, 0, 0).rArm(86, 68, 0, 90, 3).lArm(-20, 24, 0, 0, 30).rLeg(14, 5, 12).lLeg(-18, 4, 10).move(0, -0.7f, 1.2f))
                .key(10, p -> p.torso(-2, 0, 0).head(0, 0, 0).rArm(10, 14, 0, 0, 36).lArm(-6, 16, 0, 0, 34).rLeg(-4, 3, 2).lLeg(4, 5, 4)));
        // Out, take hold of nothing, and have it nearer.
        add(new Clip("cr_reach").fade(0.6f, 7)
                .key(0, p -> p.torso(4, 26, 0).head(0, 0, 0).rArm(94, 4, 10, 0, 4).lArm(-6, 16, 0, 0, 34).rLeg(-14, 4, 8).lLeg(12, 4, 12))
                .key(2, Ease.OUT, p -> p.torso(8, 36, 0).head(-4, 0, 0).rArm(96, 0, 12, -60, 0).lArm(-12, 18, 0, 0, 34).rLeg(-20, 4, 12).lLeg(18, 4, 18).move(0, -0.8f, 2))
                .key(4, Ease.SNAP, p -> p.torso(-10, -26, 0).head(4, 0, 0).rArm(62, 30, 0, -90, 124).lArm(6, 22, 0, 0, 50).rLeg(12, 4, 16).lLeg(-14, 4, 16).move(0, -1, -2))
                .key(7, Ease.LINEAR, p -> p.torso(-11, -28, 0).head(4, 0, 0).rArm(60, 32, 0, -90, 126).lArm(6, 22, 0, 0, 50).rLeg(12, 4, 16).lLeg(-14, 4, 16).move(0, -1, -2.1f))
                .key(13, p -> p.torso(-2, 0, 0).head(0, 0, 0).rArm(14, 14, 0, 0, 40).lArm(-6, 16, 0, 0, 34).rLeg(-4, 3, 2).lLeg(4, 5, 4)));
        add(new Clip("cr_lift").fade(0.6f, 7)
                .key(0, p -> p.torso(12, -20, 0).head(-8, 0, 0).rArm(4, 12, 0, 90, 30).lArm(-6, 16, 0, 0, 34).rLeg(-10, 5, 24).lLeg(12, 5, 30).move(0, -1.6f, 0))
                .key(4, Ease.SNAP, p -> p.torso(-12, 22, 0).head(-10, 0, 0).rArm(158, 4, 0, 90, 4).lArm(-26, 22, 0, 0, 30).rLeg(-8, 5, 4).lLeg(8, 5, 8).move(0, 1, 1))
                .key(7, Ease.LINEAR, p -> p.torso(-13, 24, 0).head(-10, 0, 0).rArm(164, 4, 0, 90, 4).lArm(-26, 22, 0, 0, 30).rLeg(-8, 5, 4).lLeg(8, 5, 8).move(0, 1.2f, 1))
                .key(13, p -> p.torso(-2, 0, 0).head(0, 0, 0).rArm(14, 14, 0, 0, 40).lArm(-6, 16, 0, 0, 34).rLeg(-4, 3, 2).lLeg(4, 5, 4)));
        // Both hands shut, like a book.
        add(new Clip("cr_press").fade(0.6f, 9)
                .key(0, p -> p.torso(-2, 0, 0).head(2, 0, 0).arms(80, 40, 0, 90, 20).rLeg(-6, 5, 10).lLeg(10, 5, 14).move(0, -0.6f, 0))
                .key(3, Ease.OUT, p -> p.torso(-12, 0, 0).head(6, 0, 0).arms(86, 82, 0, 90, 8).rLeg(-12, 6, 18).lLeg(14, 6, 22).move(0, -1.2f, -1.4f))
                .key(5, Ease.SNAP, p -> p.torso(14, 0, 0).head(-6, 0, 0).arms(92, 0, 16, 90, 6).rLeg(-26, 5, 14).lLeg(26, 5, 26).move(0, -1.6f, 3))
                .key(9, Ease.LINEAR, p -> p.torso(15, 0, 0).head(-6, 0, 0).arms(92, 0, 17, 90, 8).rLeg(-26, 5, 14).lLeg(26, 5, 26).move(0, -1.6f, 3.1f))
                .key(16, p -> p.torso(-2, 0, 0).head(0, 0, 0).arms(10, 14, 0, 0, 36).rLeg(-4, 3, 2).lLeg(4, 5, 4)));

        // ---- somewhere else: drawn on the air with two fingers, and then pushed open
        add(new Clip("cr_draw").fade(2, 5).hold()
                .key(0, p -> p.torso(0, -8, 0).head(0, 0, 0).rArm(60, 14, 6, 0, 70).lArm(-6, 16, 0, 0, 34))
                .key(5, Ease.BACK, p -> p.torso(-2, 24, 0).head(0, 0, 3).rArm(92, 2, 14, 80, 16).lArm(-6, 16, 0, 0, 34).rLeg(-8, 4, 4).lLeg(8, 4, 8))
                .fp(new Clip("cr_draw_fp").fade(2, 4).hold()
                        .key(0, p -> p.rArm(66, 14, 8, 0, 60))
                        .key(5, Ease.BACK, p -> p.rArm(94, 4, 16, 90, 24).rArmMove(0.6f, -0.4f, 3))));
        add(new Clip("cr_open").fade(0.3f, 8)
                .key(0, p -> p.torso(-2, 24, 0).head(0, 0, 3).rArm(92, 2, 14, 80, 16).lArm(40, 10, 10, 0, 80))
                .key(2, Ease.SNAP, p -> p.torso(8, 0, 0).head(-4, 0, 0).arms(90, 4, 14, 90, 4).rLeg(-18, 4, 10).lLeg(18, 4, 18).move(0, -0.8f, 1.6f))
                .key(5, Ease.OUT, p -> p.torso(-6, 0, 0).head(2, 0, 0).arms(88, 54, 0, 90, 16).rLeg(-16, 4, 12).lLeg(18, 4, 20).move(0, -0.8f, 0.4f))
                .key(13, p -> p.torso(-2, 0, 0).head(0, 0, 0).rArm(10, 12, 0, 0, 34).lArm(-6, 16, 0, 0, 34).rLeg(-4, 3, 2).lLeg(4, 5, 4))
                .fp(new Clip("cr_open_fp").fade(0.2f, 6)
                        .key(0, p -> p.arms(92, 4, 20, 90, 20).rArmMove(0, 0, 3).lArmMove(0, 0, 3))
                        .key(2, Ease.SNAP, p -> p.arms(94, 0, 22, 90, 2).rArmMove(-1, 0.6f, 5).lArmMove(1, 0.6f, 5))
                        .key(5, Ease.OUT, p -> p.arms(96, 26, 0, 90, 4).rArmMove(3, 0.6f, 4).lArmMove(-3, 0.6f, 4))
                        .key(12, p -> p.arms(66, 24, 0, 40, 40).rArmMove(3, -7, 0).lArmMove(-3, -7, 0))));

        // ---- the fold: both hands flat on the ground there is, then up, like shutting a door
        add(new Clip("cr_measure").fade(2, 5).hold()
                .key(0, p -> p.torso(4, 0, 0).head(0, 0, 0).arms(40, 20, 0, 0, 40))
                .key(5, Ease.BACK, p -> p.torso(8, 0, 0).head(-4, 0, 0).arms(62, 26, 0, 0, 14).rLeg(-10, 5, 12).lLeg(10, 5, 14).move(0, -0.6f, 0))
                .fp(new Clip("cr_measure_fp").fade(2, 4).hold()
                        .key(0, p -> p.arms(60, 18, 0, 0, 40).rArmMove(0, -3, 0).lArmMove(0, -3, 0))
                        .key(5, Ease.BACK, p -> p.arms(82, 16, 0, 0, 10).rArmMove(1, -0.6f, 3).lArmMove(-1, -0.6f, 3))));
        add(new Clip("cr_fold").fade(0.3f, 9)
                .key(0, p -> p.torso(14, 0, 0).head(-6, 0, 0).arms(40, 40, 0, 0, 10).rLeg(-12, 6, 22).lLeg(12, 6, 24).move(0, -1.6f, 0))
                .key(11, Ease.IN_OUT, p -> p.torso(-10, 0, 0).head(2, 0, 0).arms(96, 48, 0, 60, 14).rLeg(-10, 6, 10).lLeg(12, 6, 14).move(0, 0, -0.4f))
                .key(14, Ease.SNAP, p -> p.torso(10, 0, 0).head(-4, 0, 0).arms(92, 0, 20, 90, 6).rLeg(-24, 5, 12).lLeg(24, 5, 20).move(0, -1, 2.4f))
                .key(18, Ease.LINEAR, p -> p.torso(10, 0, 0).head(-4, 0, 0).arms(92, 0, 20, 90, 8).rLeg(-24, 5, 12).lLeg(24, 5, 20).move(0, -1, 2.4f))
                .key(26, p -> p.torso(-2, 0, 0).head(0, 0, 0).rArm(10, 12, 0, 0, 34).lArm(-6, 16, 0, 0, 34).rLeg(-4, 3, 2).lLeg(4, 5, 4))
                .fp(new Clip("cr_fold_fp").fade(0.3f, 7)
                        .key(0, p -> p.arms(76, 26, 0, 0, 10).rArmMove(2, -3, 3).lArmMove(-2, -3, 3))
                        .key(11, Ease.IN_OUT, p -> p.arms(104, 28, 0, 60, 6).rArmMove(3, 2, 3).lArmMove(-3, 2, 3))
                        .key(14, Ease.SNAP, p -> p.arms(94, 0, 26, 90, 4).rArmMove(-1.6f, 0.4f, 4).lArmMove(1.6f, 0.4f, 4))
                        .key(18, Ease.LINEAR, p -> p.arms(94, 0, 26, 90, 6).rArmMove(-1.6f, 0.4f, 4).lArmMove(1.6f, 0.4f, 4))
                        .key(25, p -> p.arms(66, 14, 6, 0, 46).rArmMove(1, -7, 0).lArmMove(-1, -7, 0))));

        // ---- one corner too many
        int full = dev.ascendant.hero.crease.CreaseAbilities.TESS_FULL;
        add(new Clip("cr_tess").fade(2, 10)
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(40, 10, 10, 0, 60))
                .key(8, Ease.BACK, p -> p.torso(-4, 0, 0).head(0, 0, 0).rArm(108, 6, 10, 80, 30).lArm(70, 6, 10, -80, 30).rLeg(-10, 6, 10).lLeg(12, 6, 14).move(0, -0.6f, 0))
                .key(20, Ease.IN_OUT, p -> p.torso(-2, 10, 0).head(0, 0, 0).rArm(76, 20, 0, 120, 36).lArm(104, 16, 0, -40, 34).rLeg(-12, 6, 12).lLeg(14, 6, 16).move(0, -0.8f, 0))
                .key(full - 2, Ease.IN, p -> p.torso(-10, -6, 0).head(4, 0, 0).arms(88, 58, 0, 90, 24).rLeg(-14, 7, 18).lLeg(16, 7, 22).move(0, -1.4f, -1.4f))
                .key(full, Ease.SNAP, p -> p.torso(12, 0, 0).head(-6, 0, 0).arms(90, 0, 24, 90, 30).rLeg(-24, 6, 14).lLeg(24, 6, 24).move(0, -1.6f, 2))
                .key(full + 6, Ease.LINEAR, p -> p.torso(12, 0, 0).head(-6, 0, 0).arms(90, 0, 25, 90, 32).rLeg(-24, 6, 14).lLeg(24, 6, 24).move(0, -1.6f, 2))
                .key(full + 14, p -> p.torso(-2, 0, 0).head(0, 0, 0).arms(10, 14, 0, 0, 36).rLeg(-4, 3, 2).lLeg(4, 5, 4))
                .fp(new Clip("cr_tess_fp").fade(2, 7)
                        .key(0, p -> p.arms(70, 16, 6, 0, 50))
                        .key(8, Ease.BACK, p -> p.rArm(106, 6, 14, 80, 26).rArmMove(0, 1.6f, 3).lArm(84, 6, 14, -80, 26).lArmMove(0, -1.6f, 3))
                        .key(20, Ease.IN_OUT, p -> p.rArm(86, 10, 8, 120, 26).rArmMove(1.4f, -0.8f, 3).lArm(104, 10, 8, -40, 26).lArmMove(-1.4f, 1.4f, 3))
                        .key(full - 2, Ease.IN, p -> p.arms(96, 28, 0, 90, 14).rArmMove(3.4f, 0.8f, 2.4f).lArmMove(-3.4f, 0.8f, 2.4f))
                        .key(full, Ease.SNAP, p -> p.arms(94, 0, 26, 90, 12).rArmMove(-1.8f, 0.6f, 4).lArmMove(1.8f, 0.6f, 4))
                        .key(full + 6, Ease.LINEAR, p -> p.arms(94, 0, 26, 90, 14).rArmMove(-1.8f, 0.6f, 4).lArmMove(1.8f, 0.6f, 4))
                        .key(full + 13, p -> p.arms(66, 16, 6, 0, 50).rArmMove(1, -7, 0).lArmMove(-1, -7, 0))));

        // ---- the drop: a finger drawn from the ceiling to the floor. And shut.
        add(new Clip("cr_loop").fade(1, 9)
                .key(0, p -> p.torso(-2, 8, 0).head(0, 0, 0).rArm(120, 6, 6, 0, 40).lArm(-6, 16, 0, 0, 34))
                .key(3, Ease.OUT, p -> p.torso(-8, 14, 0).head(-4, 0, 0).rArm(156, 4, 4, 0, 14).lArm(-6, 16, 0, 0, 34).rLeg(-6, 4, 4).lLeg(8, 4, 8))
                .key(6, Ease.SNAP, p -> p.torso(10, 20, 0).head(-2, 0, 0).rArm(52, 2, 14, 0, 0).lArm(-16, 20, 0, 0, 34).rLeg(-16, 4, 12).lLeg(16, 4, 18).move(0, -0.9f, 1))
                .key(11, Ease.LINEAR, p -> p.torso(10, 20, 0).head(-2, 0, 0).rArm(50, 2, 14, 0, 2).lArm(-16, 20, 0, 0, 34).rLeg(-16, 4, 12).lLeg(16, 4, 18).move(0, -0.9f, 1))
                .key(18, p -> p.torso(-2, 0, 0).head(0, 0, 0).rArm(10, 12, 0, 0, 34).lArm(-6, 16, 0, 0, 34).rLeg(-4, 3, 2).lLeg(4, 5, 4))
                .fp(new Clip("cr_loop_fp").fade(1, 6)
                        .key(0, p -> p.rArm(104, 8, 12, 0, 40).rArmMove(0, 1, 1))
                        .key(3, Ease.OUT, p -> p.rArm(118, 4, 16, 0, 20).rArmMove(0, 2.6f, 3))
                        .key(6, Ease.SNAP, p -> p.rArm(80, 0, 20, 0, 0).rArmMove(-0.6f, -1.6f, 5))
                        .key(11, Ease.LINEAR, p -> p.rArm(79, 0, 20, 0, 2).rArmMove(-0.6f, -1.8f, 5))
                        .key(17, p -> p.rArm(66, 14, 8, 0, 50).rArmMove(0.6f, -6, 0))));
        add(new Clip("cr_shut").fade(0.4f, 8)
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).rArm(90, 4, 10, 0, 30).lArm(-6, 16, 0, 0, 34))
                .key(2, Ease.SNAP, p -> p.torso(-4, -14, 0).head(2, 0, 0).rArm(66, 12, 10, 180, 116).lArm(-6, 16, 0, 0, 34))
                .key(6, Ease.LINEAR, p -> p.torso(-4, -14, 0).head(2, 0, 0).rArm(66, 12, 10, 180, 118).lArm(-6, 16, 0, 0, 34))
                .key(13, p -> p.torso(-2, 0, 0).head(0, 0, 0).rArm(10, 12, 0, 0, 34).lArm(-6, 16, 0, 0, 34))
                .fp(new Clip("cr_shut_fp").fade(0.4f, 5)
                        .key(0, p -> p.rArm(94, 4, 16, 0, 12).rArmMove(0, 0, 4))
                        .key(2, Ease.SNAP, p -> p.rArm(100, 8, 14, 90, 60).rArmMove(0.6f, 0.6f, 0.6f))
                        .key(6, Ease.LINEAR, p -> p.rArm(100, 8, 14, 90, 62).rArmMove(0.6f, 0.6f, 0.6f))
                        .key(12, p -> p.rArm(66, 14, 8, 0, 50).rArmMove(0.6f, -6, 0))));

        // ---- the pocket
        add(new Clip("cr_pocket").fade(1, 8)
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(80, 40, 0, 60, 20))
                .key(3, Ease.OUT, p -> p.torso(4, 0, 0).head(-2, 0, 0).arms(90, 58, 0, 90, 6).rLeg(-14, 5, 12).lLeg(14, 5, 16).move(0, -0.7f, 1))
                .key(6, Ease.SNAP, p -> p.torso(-6, 6, 0).head(8, 0, 0).rArm(64, 6, 18, 90, 76).lArm(76, 6, 18, 90, 76).rLeg(8, 5, 10).lLeg(-8, 5, 10).move(0, -0.6f, -0.8f))
                .key(10, Ease.LINEAR, p -> p.torso(-6, 6, 0).head(9, 0, 0).rArm(63, 6, 18, 90, 78).lArm(75, 6, 18, 90, 78).rLeg(8, 5, 10).lLeg(-8, 5, 10).move(0, -0.6f, -0.8f))
                .key(16, p -> p.torso(-2, 4, 0).head(4, 0, 0).rArm(58, 12, 4, 80, 58).lArm(-6, 16, 0, 0, 34).rLeg(-4, 3, 2).lLeg(4, 5, 4))
                .fp(new Clip("cr_pocket_fp").fade(1, 6)
                        .key(0, p -> p.arms(90, 22, 0, 60, 14).rArmMove(1, 0, 3).lArmMove(-1, 0, 3))
                        .key(3, Ease.OUT, p -> p.arms(96, 30, 0, 90, 4).rArmMove(3, 0.6f, 5).lArmMove(-3, 0.6f, 5))
                        .key(6, Ease.SNAP, p -> p.arms(92, 2, 30, 90, 40).rArmMove(-0.6f, 0, 1.6f).lArmMove(0.6f, 0, 1.6f))
                        .key(10, Ease.LINEAR, p -> p.arms(92, 2, 30, 90, 42).rArmMove(-0.6f, 0, 1.6f).lArmMove(0.6f, 0, 1.6f))
                        .key(16, p -> p.rArm(84, 8, 14, 80, 30).rArmMove(0.8f, -0.8f, 1.4f).lArm(66, 14, 8, 0, 50).lArmMove(-1, -8, 0))));
        add(new Clip("cr_squeeze").fade(0.6f, 6)
                .key(0, p -> p.torso(0, 0, 0).head(4, 0, 0).rArm(62, 10, 8, 80, 66))
                .key(2, Ease.SNAP, p -> p.torso(4, 8, 0).head(6, 0, 0).rArm(72, 4, 20, 120, 88))
                .key(6, p -> p.torso(-2, 4, 0).head(4, 0, 0).rArm(58, 12, 4, 80, 58))
                .fp(new Clip("cr_squeeze_fp").fade(0.6f, 5)
                        .key(0, p -> p.rArm(84, 8, 14, 80, 30).rArmMove(0.8f, -0.8f, 1.4f))
                        .key(2, Ease.SNAP, p -> p.rArm(92, 4, 22, 130, 48).rArmMove(-0.2f, 0.4f, 0.6f))
                        .key(6, p -> p.rArm(84, 8, 14, 80, 30).rArmMove(0.8f, -0.8f, 1.4f))));
        add(new Clip("cr_throw").fade(0.4f, 8)
                .key(0, p -> p.torso(-8, -30, 0).head(2, 0, 0).rArm(130, 30, 0, 0, 96).lArm(70, 6, 10, 0, 20).rLeg(12, 4, 14).lLeg(-14, 4, 12).move(0, -0.6f, -1))
                .key(1.6f, Ease.SNAP, p -> p.torso(14, 38, 0).head(-4, 0, 0).rArm(92, 0, 14, 0, 0).lArm(-24, 24, 0, 0, 40).rLeg(-22, 4, 14).lLeg(22, 4, 24).move(0, -1.2f, 2.4f))
                .key(5, Ease.LINEAR, p -> p.torso(15, 44, 0).head(-4, 0, 0).rArm(82, -8, 14, 0, 4).lArm(-26, 24, 0, 0, 40).rLeg(-22, 4, 14).lLeg(22, 4, 24).move(0, -1.2f, 2.6f))
                .key(12, p -> p.torso(-2, 0, 0).head(0, 0, 0).rArm(10, 12, 0, 0, 34).lArm(-6, 16, 0, 0, 34).rLeg(-4, 3, 2).lLeg(4, 5, 4)));

        // ---- the horizon, by both ends
        int world = dev.ascendant.hero.crease.CreaseAbilities.WORLD_AT;
        add(new Clip("cr_world").fade(2, 14)
                .key(0, p -> p.torso(0, 0, 0).head(6, 0, 0).arms(10, 12, 0, 0, 30).rLeg(-2, 4, 2).lLeg(3, 4, 3))
                .key(9, Ease.IN_OUT, p -> p.torso(10, 0, 0).head(12, 0, 0).arms(40, 10, 30, 90, 70).rLeg(-8, 6, 20).lLeg(8, 6, 22).move(0, -1.2f, 0))
                .key(world - 3, Ease.OUT, p -> p.torso(14, 0, 0).head(14, 0, 0).arms(20, 64, 0, 90, 10).rLeg(-10, 8, 26).lLeg(10, 8, 28).move(0, -1.8f, 0))
                .key(world + 22, Ease.IN_OUT, p -> p.torso(-10, 0, 0).head(-14, 0, 0).arms(168, 34, 0, 90, 10).rLeg(-4, 6, 4).lLeg(4, 6, 6).move(0, 0.2f, 0))
                .key(world + 28, Ease.SNAP, p -> p.torso(-6, 0, 0).head(-12, 0, 0).arms(166, 0, 12, 90, 30).rLeg(-4, 6, 4).lLeg(4, 6, 6).move(0, 0, 0))
                .key(world + 36, Ease.LINEAR, p -> p.torso(-6, 0, 0).head(-12, 0, 0).arms(166, 0, 13, 90, 32).rLeg(-4, 6, 4).lLeg(4, 6, 6).move(0, 0, 0))
                .fp(new Clip("cr_world_fp").fade(2, 8)
                        .key(0, p -> p.arms(66, 14, 8, 0, 50))
                        .key(world - 3, Ease.OUT, p -> p.arms(84, 30, 0, 90, 10).rArmMove(3, -2, 3).lArmMove(-3, -2, 3))
                        .key(world + 22, Ease.IN_OUT, p -> p.arms(126, 14, 6, 90, 12).rArmMove(1, 3, 3).lArmMove(-1, 3, 3))
                        .key(world + 30, p -> p.arms(120, 0, 26, 90, 30).rArmMove(-1, 2, 3).lArmMove(1, 2, 3))));
        add(new Clip("cr_skip").fade(0.4f, 7)
                .key(0, p -> p.torso(18, 0, 0).head(-10, 0, 0).arms(60, 8, 20, 0, 90))
                .key(1, Ease.SNAP, p -> p.torso(26, 0, 0).head(-18, 0, 0).rArm(120, -4, 14, 0, 8).lArm(-40, 16, 0, 0, 20))
                .key(5, p -> p.torso(10, 0, 0).head(-6, 0, 0).rArm(40, 24, 0, 0, 30).lArm(-10, 26, 0, 0, 26)));
        add(new Clip("transform_crease").fade(0.4f, 12).fullBody()
                .key(0, p -> p.torso(50, 0, 0).head(30, 0, 0).arms(110, 0, 40, 0, 130).rLeg(110, 2, 130).lLeg(110, 2, 130).root(0, -90, 0).move(0, -5, 0))
                .key(5, Ease.LINEAR, p -> p.torso(46, 0, 0).head(30, 0, 0).arms(110, 0, 40, 0, 130).rLeg(104, 2, 126).lLeg(104, 2, 126).root(0, -30, 0).move(0, -3, 0))
                .key(9, Ease.SNAP, p -> p.torso(-10, 0, 0).head(-6, 0, 0).arms(80, 80, 0, 90, 4).rLeg(-4, 14, 6).lLeg(4, 14, 6).root(0, 0, 0).move(0, 0.6f, 0))
                .key(14, Ease.LINEAR, p -> p.torso(-10, 0, 0).head(-6, 0, 0).arms(76, 80, 0, 90, 6).rLeg(-4, 12, 6).lLeg(4, 12, 6).root(0, 0, 0).move(0, 0, 0))
                .key(24, p -> p.torso(-3, 7, 2).head(2, -5, -5).rArm(10, 9, 0, 0, 24).lArm(-6, 16, 0, 0, 34).rLeg(-5, 3, 2).lLeg(4, 6, 6).root(0, 0, 0))
                .fp(new Clip("transform_crease_fp").fade(1, 8)
                        .key(0, p -> p.arms(92, 0, 34, 0, 60))
                        .key(9, Ease.SNAP, p -> p.arms(98, 30, 0, 90, 4).rArmMove(3, 1, 4).lArmMove(-3, 1, 4))
                        .key(22, p -> p.arms(66, 14, 8, 0, 50).rArmMove(1, -5, 0).lArmMove(-1, -7, 0))));
    }

    /** Meridian, who doesn't hurry; and Midnight, whose arms are longer than they were. */
    private static void meridian() {
        // ---- noon: contact at tick 3, 3, 4 and 5
        add(new Clip("me_jab").fade(0.6f, 6)
                .key(0, p -> p.torso(0, -14, 0).head(0, 0, 0).rArm(40, 10, 10, 0, 100).lArm(-34, 9, 26, 0, 62).rLeg(-4, 4, 4).lLeg(6, 4, 6))
                .key(3, Ease.SNAP, p -> p.torso(3, 34, 0).head(-2, 0, 0).rArm(94, -2, 12, 0, 4).lArm(-34, 9, 26, 0, 62).rLeg(-16, 4, 8).lLeg(14, 4, 12).move(0, -0.4f, 1.6f))
                .key(5, Ease.LINEAR, p -> p.torso(3, 36, 0).head(-2, 0, 0).rArm(94, -2, 13, 0, 6).lArm(-34, 9, 26, 0, 62).rLeg(-16, 4, 8).lLeg(14, 4, 12).move(0, -0.4f, 1.7f))
                .key(9, p -> p.torso(-3, 0, 0).head(3, 0, 0).rArm(-20, 10, 20, 0, 60).lArm(-34, 9, 26, 0, 62).rLeg(-2, 4, 2).lLeg(4, 4, 3)));
        add(new Clip("me_back").fade(0.6f, 6)
                .key(0, p -> p.torso(2, 40, 0).head(0, 0, 0).rArm(84, -40, 0, 0, 60).lArm(-34, 9, 26, 0, 62).rLeg(-6, 4, 6).lLeg(8, 4, 8))
                .key(3, Ease.SNAP, p -> p.torso(0, -46, 3).head(0, 0, 0).rArm(82, 46, 0, 30, 6).lArm(-34, 9, 26, 0, 62).rLeg(10, 6, 10).lLeg(-14, 4, 8).move(0, -0.5f, 1))
                .key(5, Ease.LINEAR, p -> p.torso(0, -50, 3).head(0, 0, 0).rArm(80, 52, 0, 30, 10).lArm(-34, 9, 26, 0, 62).rLeg(10, 6, 10).lLeg(-14, 4, 8).move(0, -0.5f, 1))
                .key(10, p -> p.torso(-3, 0, 0).head(3, 0, 0).rArm(-10, 14, 14, 0, 50).lArm(-34, 9, 26, 0, 62).rLeg(-2, 4, 2).lLeg(4, 4, 3)));
        add(new Clip("me_lift").fade(0.6f, 7)
                .key(0, p -> p.torso(14, 10, 0).head(-8, 0, 0).arms(10, 18, 0, 0, 40).rLeg(-10, 5, 24).lLeg(10, 5, 26).move(0, -1.4f, 0))
                .key(4, Ease.SNAP, p -> p.torso(-10, -8, 0).head(-12, 0, 0).rArm(150, 8, 6, 60, 14).lArm(-20, 20, 0, 0, 40).rLeg(-6, 5, 4).lLeg(8, 5, 6).move(0, 0.8f, 1))
                .key(8, Ease.LINEAR, p -> p.torso(-12, -8, 0).head(-13, 0, 0).rArm(156, 8, 6, 60, 12).lArm(-22, 20, 0, 0, 40).rLeg(-6, 5, 4).lLeg(8, 5, 6).move(0, 1, 1))
                .key(13, p -> p.torso(-3, 0, 0).head(3, 0, 0).rArm(10, 12, 0, 0, 40).lArm(-20, 10, 16, 0, 56).rLeg(-2, 4, 2).lLeg(4, 4, 3)));
        add(new Clip("me_push").fade(0.6f, 8)
                .key(0, p -> p.torso(-4, 0, 0).head(4, 0, 0).arms(70, 30, 0, 0, 120).rLeg(-6, 5, 10).lLeg(10, 5, 16).move(0, -0.8f, -1))
                .key(2.6f, Ease.OUT, p -> p.torso(-10, 0, 0).head(6, 0, 0).arms(74, 40, 0, 0, 128).rLeg(-10, 5, 16).lLeg(12, 5, 20).move(0, -1.2f, -2))
                .key(5, Ease.SNAP, p -> p.torso(16, 0, 0).head(-8, 0, 0).arms(96, 4, 10, 0, 2).rLeg(-28, 5, 12).lLeg(26, 5, 24).move(0, -1.6f, 3))
                .key(9, Ease.LINEAR, p -> p.torso(17, 0, 0).head(-8, 0, 0).arms(97, 5, 10, 0, 4).rLeg(-28, 5, 12).lLeg(26, 5, 24).move(0, -1.6f, 3.2f))
                .key(15, p -> p.torso(-3, 0, 0).head(3, 0, 0).arms(10, 12, 0, 0, 40).rLeg(-2, 4, 2).lLeg(4, 4, 3)));

        // ---- the ray: a sun on the palm, then the palm turned round
        add(new Clip("me_lance").fade(2, 5).hold()
                .key(0, p -> p.torso(0, -10, 0).head(0, 0, 0).rArm(50, 14, 0, 60, 60).lArm(-34, 9, 26, 0, 62))
                .key(8, Ease.BACK, p -> p.torso(-4, -30, 0).head(0, 0, 0).rArm(86, 24, 0, 80, 74).lArm(-34, 9, 26, 0, 62))
                .key(dev.ascendant.hero.meridian.MeridianAbilities.LANCE_FULL, Ease.IN_OUT, p -> p.torso(-8, -40, 0).head(0, 0, 0).rArm(92, 34, 0, 90, 84).lArm(24, 20, 0, 0, 30))
                .fp(new Clip("me_lance_fp").fade(2, 4).hold()
                        .key(0, p -> p.rArm(70, 14, 8, 30, 50))
                        .key(8, Ease.BACK, p -> p.rArm(92, 8, 14, 60, 30).rArmMove(1.0f, 1.2f, 3))
                        .key(dev.ascendant.hero.meridian.MeridianAbilities.LANCE_FULL, Ease.IN_OUT, p -> p.rArm(92, 10, 14, 70, 36).rArmMove(1.6f, 1.3f, 2))));
        add(new Clip("me_lance_fire").fade(0.3f, 7)
                .key(0, p -> p.torso(-8, -40, 0).head(0, 0, 0).rArm(92, 34, 0, 90, 84).lArm(24, 20, 0, 0, 30))
                .key(1.4f, Ease.SNAP, p -> p.torso(4, 26, 0).head(0, 0, 0).rArm(91, 0, 14, 0, 0).lArm(-20, 24, 0, 0, 40).rLeg(-18, 4, 10).lLeg(18, 4, 18).move(0, -0.8f, 1))
                .key(4, Ease.OUT, p -> p.torso(-6, 14, 0).head(2, 0, 0).rArm(108, 4, 10, 0, 20).lArm(-24, 26, 0, 0, 40).rLeg(-16, 4, 12).lLeg(18, 4, 20).move(0, -0.8f, -1.4f))
                .key(12, p -> p.torso(-3, 0, 0).head(3, 0, 0).rArm(30, 12, 6, 0, 40).lArm(-30, 10, 22, 0, 58).rLeg(-2, 4, 2).lLeg(4, 4, 3))
                .fp(new Clip("me_lance_fire_fp").fade(0.2f, 6)
                        .key(0, p -> p.rArm(92, 10, 14, 70, 36).rArmMove(1.6f, 1.3f, 2))
                        .key(1.2f, Ease.SNAP, p -> p.rArm(95, 6, 12, 10, 4).rArmMove(2.2f, -0.8f, 5))
                        .key(4, Ease.OUT, p -> p.rArm(98, 6, 12, 10, 14).rArmMove(2.4f, -1.4f, 2))
                        .key(11, p -> p.rArm(80, 10, 12, 0, 40)))
        );

        // ---- solstice: one hand up, and everything waits
        add(new Clip("me_still").fade(1.5f, 6).hold()
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).lArm(40, 12, 8, 0, 90).rArm(-34, 9, 26, 0, 62))
                .key(5, Ease.BACK, p -> p.torso(-5, 24, 0).head(0, 0, 0).lArm(100, 6, 4, 0, 22).rArm(-34, 9, 26, 0, 62).rLeg(-6, 4, 4).lLeg(8, 4, 6))
                .fp(new Clip("me_still_fp").fade(1.5f, 5).hold()
                        .key(0, p -> p.lArm(70, 12, 10, 0, 60).rArm(66, 14, 8, 0, 60))
                        .key(5, Ease.BACK, p -> p.lArm(104, 6, 12, -20, 20).lArmMove(0, 1.4f, 3).rArm(66, 14, 8, 0, 60).rArmMove(0, -3, 0))));
        add(new Clip("me_fling").fade(0.4f, 8)
                .key(0, p -> p.torso(-10, 34, 0).head(0, 0, 0).lArm(118, 30, 0, 0, 70).rArm(-30, 12, 20, 0, 56).rLeg(-8, 4, 8).lLeg(10, 4, 12))
                .key(2, Ease.SNAP, p -> p.torso(14, -36, 0).head(-4, 0, 0).lArm(92, -6, 14, 0, 0).rArm(-36, 24, 0, 0, 40).rLeg(18, 4, 20).lLeg(-22, 4, 12).move(0, -1.2f, 2.2f))
                .key(6, Ease.LINEAR, p -> p.torso(15, -40, 0).head(-4, 0, 0).lArm(90, -8, 14, 0, 4).rArm(-36, 24, 0, 0, 40).rLeg(18, 4, 20).lLeg(-22, 4, 12).move(0, -1.2f, 2.4f))
                .key(13, p -> p.torso(-3, 0, 0).head(3, 0, 0).lArm(20, 10, 6, 0, 40).rArm(-30, 10, 22, 0, 58).rLeg(-2, 4, 2).lLeg(4, 4, 3))
                .fp(new Clip("me_fling_fp").fade(0.3f, 6)
                        .key(0, p -> p.lArm(112, 24, 0, 0, 60).lArmMove(2, 3, -2))
                        .key(2, Ease.SNAP, p -> p.lArm(96, 0, 20, 0, 2).lArmMove(0, 0.6f, 7))
                        .key(10, p -> p.lArm(66, 14, 12, 0, 56))));

        // ---- high noon
        int noon = dev.ascendant.hero.meridian.MeridianAbilities.SUNS_FIRE;
        add(new Clip("me_suns").fade(2, 10).fullBody()
                .key(0, p -> p.torso(0, 0, 0).head(4, 0, 0).arms(0, 10, 0, 0, 20).rLeg(0, 3, 2).lLeg(0, 3, 2).root(0, 0, 0))
                .key(12, Ease.IN_OUT, p -> p.torso(-8, 0, 0).head(-24, 0, 0).arms(110, 46, 0, 0, 40).rLeg(4, 3, 14).lLeg(-10, 3, 34).root(0, 0, 0).move(0, 3, 0))
                .key(noon - 6, Ease.IN_OUT, p -> p.torso(-14, 0, 0).head(-34, 0, 0).arms(162, 20, 0, 0, 18).rLeg(8, 3, 20).lLeg(-12, 3, 42).root(-4, 0, 0).move(0, 5, 0))
                .key(noon - 1, Ease.OUT, p -> p.torso(22, 0, 0).head(12, 0, 0).arms(70, 10, 40, 0, 110).rLeg(-50, 4, 90).lLeg(-56, 4, 96).root(6, 0, 0).move(0, 4, 0))
                .key(noon + 1, Ease.SNAP, p -> p.torso(-24, 0, 0).head(-20, 0, 0).arms(80, 84, 0, 0, 4).rLeg(10, 10, 10).lLeg(6, 10, 22).root(-6, 0, 0).move(0, 5, 0))
                .key(noon + 8, Ease.LINEAR, p -> p.torso(-26, 0, 0).head(-20, 0, 0).arms(76, 88, 0, 0, 8).rLeg(12, 11, 12).lLeg(8, 11, 24).root(-6, 0, 0).move(0, 4.4f, 0))
                .key(noon + 16, p -> p.torso(-3, 0, 0).head(3, 0, 0).arms(10, 14, 0, 0, 30).rLeg(-2, 4, 2).lLeg(4, 4, 3).root(0, 0, 0))
                .fp(new Clip("me_suns_fp").fade(2, 8)
                        .key(0, p -> p.arms(70, 16, 8, 0, 50))
                        .key(noon - 6, Ease.IN_OUT, p -> p.arms(128, 8, 18, 20, 30).rArmMove(0, 3, 2).lArmMove(0, 3, 2))
                        .key(noon - 1, Ease.OUT, p -> p.arms(84, 4, 36, 20, 80))
                        .key(noon + 1, Ease.SNAP, p -> p.arms(94, 40, 0, 0, 6).rArmMove(4, 0, 4).lArmMove(-4, 0, 4))
                        .key(noon + 14, p -> p.arms(66, 14, 12, 0, 56))));

        // ---- shadowburn: two fingers, turned over
        add(new Clip("me_imprint").fade(0.6f, 7)
                .key(0, p -> p.torso(-2, -8, 0).head(0, 0, 0).rArm(60, 20, 0, 0, 80))
                .key(4, Ease.OUT, p -> p.torso(-6, -16, 0).head(-4, 0, 0).rArm(124, 14, 0, 0, 40))
                .key(dev.ascendant.hero.meridian.MeridianAbilities.SHADOW_AT, Ease.SNAP, p -> p.torso(8, 18, 0).head(4, 0, 0).rArm(78, 0, 14, 90, 4))
                .key(10, Ease.LINEAR, p -> p.torso(9, 20, 0).head(5, 0, 0).rArm(72, 0, 14, 96, 6))
                .key(16, p -> p.torso(-3, 0, 0).head(3, 0, 0).rArm(-10, 10, 14, 0, 50))
                .fp(new Clip("me_imprint_fp").fade(0.5f, 6)
                        .key(0, p -> p.rArm(80, 16, 8, 0, 56))
                        .key(4, Ease.OUT, p -> p.rArm(118, 10, 14, 0, 40).rArmMove(0.6f, 2.4f, 0))
                        .key(dev.ascendant.hero.meridian.MeridianAbilities.SHADOW_AT, Ease.SNAP, p -> p.rArm(84, 0, 20, 90, 6).rArmMove(-0.6f, 0, 5))
                        .key(14, p -> p.rArm(70, 12, 12, 0, 50))));
        add(new Clip("me_return").fade(0.6f, 10).fullBody()
                .key(0, p -> p.torso(30, 0, 0).head(20, 0, 0).arms(30, 14, 10, 0, 50).rLeg(-30, 5, 60).lLeg(6, 5, 60).root(0, 0, 0).move(0, -4, 0))
                .key(8, Ease.OUT, p -> p.torso(34, 0, 0).head(22, 0, 0).arms(40, 10, 16, 0, 60).rLeg(-34, 5, 66).lLeg(4, 5, 64).root(0, 0, 0).move(0, -4.6f, 0))
                .key(20, Ease.IN_OUT, p -> p.torso(-6, 0, 0).head(-4, 0, 0).arms(0, 14, 0, 0, 20).rLeg(-2, 4, 2).lLeg(3, 4, 3).root(0, 0, 0)));

        // ---- midnight: contact at 3, 3, 4 and 5
        Clip claw = add(new Clip("mi_claw").fade(0.4f, 5)
                .key(0, p -> p.torso(16, -30, 6).head(-10, 0, 8).rArm(150, 40, 0, 0, 40).lArm(10, 20, 0, 0, 20).rLeg(-10, 8, 30).lLeg(14, 8, 34).move(0, -1.8f, -1))
                .key(3, Ease.SNAP, p -> p.torso(28, 44, -8).head(-20, 0, -10).rArm(66, -26, 20, 0, 0).lArm(-24, 30, 0, 0, 20).rLeg(-30, 8, 26).lLeg(28, 8, 40).move(0, -2.4f, 4))
                .key(5, Ease.LINEAR, p -> p.torso(30, 52, -10).head(-20, 0, -10).rArm(48, -30, 24, 0, 6).lArm(-26, 32, 0, 0, 20).rLeg(-30, 8, 26).lLeg(28, 8, 40).move(0, -2.5f, 4.2f))
                .key(9, p -> p.torso(18, 8, 0).head(-14, 0, 6).arms(14, 13, 0, 0, 20).rLeg(-12, 6, 22).lLeg(8, 7, 20).move(0, -0.9f, 0)));
        add(claw.mirrored("mi_claw_left"));
        add(new Clip("mi_drag").fade(0.4f, 7)
                .key(0, p -> p.torso(10, 0, 0).head(-6, 0, 0).arms(80, 30, 0, 0, 90).rLeg(-10, 8, 24).lLeg(12, 8, 26).move(0, -1.2f, -1))
                .key(2, Ease.SNAP, p -> p.torso(24, 0, 0).head(-16, 0, 0).arms(98, 10, 0, 0, 0).rLeg(-26, 8, 20).lLeg(24, 8, 32).move(0, -2, 3.5f))
                .key(4, Ease.LINEAR, p -> p.torso(25, 0, 0).head(-16, 0, 0).arms(96, 6, 6, 0, 0).rLeg(-26, 8, 20).lLeg(24, 8, 32).move(0, -2, 3.6f))
                .key(7, Ease.OUT, p -> p.torso(-8, 0, 0).head(4, 0, 0).arms(50, 20, 0, 0, 116).rLeg(-8, 8, 20).lLeg(16, 8, 30).move(0, -1.4f, -2))
                .key(12, p -> p.torso(18, 0, 0).head(-14, 0, 6).arms(14, 13, 0, 0, 20).rLeg(-12, 6, 22).lLeg(8, 7, 20).move(0, -0.9f, 0)));
        add(new Clip("mi_rake").fade(0.4f, 9)
                .key(0, p -> p.torso(-10, 0, 0).head(0, 0, 0).arms(150, 30, 0, 0, 30).rLeg(-8, 8, 30).lLeg(12, 8, 34).move(0, -1.6f, -1))
                .key(3, Ease.OUT, p -> p.torso(-24, 0, 0).head(8, 0, 0).arms(178, 26, 0, 0, 20).rLeg(-6, 8, 34).lLeg(16, 8, 40).move(0, -1.2f, -2.5f))
                .key(5, Ease.SNAP, p -> p.torso(46, 0, 0).head(-30, 0, 0).arms(44, -14, 20, 0, 0).rLeg(-36, 8, 50).lLeg(20, 8, 60).move(0, -4, 4))
                .key(9, Ease.LINEAR, p -> p.torso(48, 0, 0).head(-30, 0, 0).arms(24, -10, 20, 0, 4).rLeg(-36, 8, 50).lLeg(20, 8, 60).move(0, -4, 4.2f))
                .key(16, p -> p.torso(18, 0, 0).head(-14, 0, 6).arms(14, 13, 0, 0, 20).rLeg(-12, 6, 22).lLeg(8, 7, 20).move(0, -0.9f, 0)));
        add(new Clip("mi_coil").fade(2, 4).hold()
                .key(0, p -> p.torso(20, 0, 0).head(-14, 0, 0).arms(10, 16, 0, 0, 20))
                .key(10, Ease.IN_OUT, p -> p.torso(34, 0, 0).head(-26, 0, 0).arms(-30, 40, 0, 0, 40).rLeg(-18, 8, 34).lLeg(12, 8, 34).move(0, -2.2f, 0))
                .fp(new Clip("mi_coil_fp").fade(2, 4).hold().key(0, p -> p.arms(56, 30, 0, 0, 60).rArmMove(3, -1, 0).lArmMove(-3, -1, 0))));
        add(new Clip("mi_strike").fade(0.4f, 9)
                .key(0, p -> p.torso(34, 0, 0).head(-26, 0, 0).arms(-30, 40, 0, 0, 40).move(0, -2.2f, 0))
                .key(2, Ease.SNAP, p -> p.torso(-14, 0, 0).head(-4, 0, 0).arms(70, 62, 0, 0, 10).rLeg(-14, 8, 16).lLeg(14, 8, 20).move(0, 0, 1))
                .key(12, Ease.LINEAR, p -> p.torso(-10, 0, 0).head(-4, 0, 0).arms(60, 58, 0, 0, 20).rLeg(-14, 8, 16).lLeg(14, 8, 20).move(0, 0, 1))
                .key(20, p -> p.torso(18, 0, 0).head(-14, 0, 6).arms(14, 13, 0, 0, 20).rLeg(-12, 6, 22).lLeg(8, 7, 20).move(0, -0.9f, 0))
                .fp(new Clip("mi_strike_fp").fade(0.3f, 7)
                        .key(0, p -> p.arms(56, 30, 0, 0, 60).rArmMove(3, -1, 0).lArmMove(-3, -1, 0))
                        .key(2, Ease.SNAP, p -> p.arms(98, 26, 0, 0, 10).rArmMove(2, 1, 4).lArmMove(-2, 1, 4))
                        .key(14, p -> p.arms(66, 14, 10, 0, 56))));
        add(new Clip("mi_melt").fade(0.4f, 5).fullBody()
                .key(0, p -> p.torso(20, 0, 0).head(10, 0, 0).arms(10, 14, 0, 0, 20).rLeg(-12, 6, 22).lLeg(8, 7, 20).root(0, 0, 0))
                .key(4, Ease.IN, p -> p.torso(50, 0, 0).head(30, 0, 0).arms(0, 30, 0, 0, 30).rLeg(-60, 8, 120).lLeg(-50, 8, 120).root(0, 0, 0).move(0, -16, 0))
                .key(5, Ease.LINEAR, p -> p.torso(50, 0, 0).head(30, 0, 0).arms(0, 30, 0, 0, 30).rLeg(-60, 8, 120).lLeg(-50, 8, 120).root(0, 0, 0).move(0, -16, 0))
                .key(10, Ease.OUT, p -> p.torso(18, 0, 0).head(-14, 0, 6).arms(20, 24, 0, 0, 20).rLeg(-12, 6, 22).lLeg(8, 7, 20).root(0, 0, 0).move(0, -0.9f, 0)));

        // ---- the light giving out
        int flip = dev.ascendant.hero.meridian.MeridianAbilities.DARK_FLIP, turn = dev.ascendant.hero.meridian.MeridianAbilities.DARK_TURN;
        add(new Clip("midnight").fade(2, 9).fullBody()
                .key(0, p -> p.torso(-4, 0, 0).head(4, 0, 0).arms(-10, 12, 0, 0, 30).rLeg(0, 4, 2).lLeg(0, 4, 2).root(0, 0, 0))
                .key(8, Ease.OUT, p -> p.torso(24, 6, 0).head(18, 0, 0).rArm(76, 6, 40, 0, 110).lArm(20, 20, 0, 0, 40).rLeg(-18, 6, 40).lLeg(10, 6, 40).root(0, 0, 0).move(0, -2, 0))
                .key(16, Ease.IN_OUT, p -> p.torso(44, -8, 6).head(26, 0, -10).arms(120, 10, 30, 0, 130).rLeg(-40, 6, 80).lLeg(6, 6, 84).root(0, 0, 0).move(0, -5.6f, 0))
                .key(flip - 2, Ease.LINEAR, p -> p.torso(50, 4, -6).head(30, 0, 12).arms(126, 8, 32, 0, 134).rLeg(-44, 6, 86).lLeg(4, 6, 90).root(0, 0, 0).move(0, -6.2f, 0))
                .key(flip + 1, Ease.SNAP, p -> p.torso(-30, 0, 0).head(-26, 0, 0).arms(30, 74, 0, 0, 10).rLeg(4, 8, 10).lLeg(-4, 8, 24).root(-4, 0, 0).move(0, 4, 0))
                .key(flip + 9, Ease.LINEAR, p -> p.torso(-34, 0, 0).head(-20, 0, 16).arms(22, 66, 0, 0, 24).rLeg(8, 8, 16).lLeg(0, 8, 30).root(-4, 0, 0).move(0, 4.4f, 0))
                .key(turn, Ease.IN_OUT, p -> p.torso(20, 0, -4).head(-16, 0, 22).rArm(14, 12, 0, 0, 16).lArm(10, 15, 0, 0, 22).rLeg(-12, 6, 22).lLeg(8, 7, 20).root(0, 0, 0).move(0, -0.9f, 0)));
        int hour = dev.ascendant.hero.meridian.MeridianAbilities.LAST_HOUR_AT;
        add(new Clip("last_hour").fade(2, 9).fullBody()
                .key(0, p -> p.torso(20, 0, 0).head(-10, 0, 10).arms(14, 13, 0, 0, 20).rLeg(-12, 6, 22).lLeg(8, 7, 20).root(0, 0, 0))
                .key(12, Ease.IN_OUT, p -> p.torso(-10, 0, 0).head(-16, 0, 0).rArm(172, 4, 0, 0, 4).lArm(-10, 20, 0, 0, 24).rLeg(-4, 6, 8).lLeg(6, 6, 10).root(0, 0, 0).move(0, 1, 0))
                .key(hour - 3, Ease.LINEAR, p -> p.torso(-13, 0, 0).head(-18, 0, 0).rArm(176, 4, 0, 0, 0).lArm(-12, 20, 0, 0, 24).rLeg(-4, 6, 8).lLeg(6, 6, 10).root(0, 0, 0).move(0, 1.2f, 0))
                .key(hour, Ease.SNAP, p -> p.torso(34, 20, 0).head(-6, 0, 0).rArm(40, 0, 10, 0, 0).lArm(-40, 34, 0, 0, 20).rLeg(-50, 8, 80).lLeg(22, 8, 76).root(0, 0, 0).move(0, -5, 1))
                .key(hour + 24, Ease.LINEAR, p -> p.torso(36, 20, 0).head(-10, 0, 0).rArm(38, 0, 10, 0, 0).lArm(-42, 34, 0, 0, 20).rLeg(-50, 8, 80).lLeg(22, 8, 76).root(0, 0, 0).move(0, -5, 1))
                .key(hour + 34, p -> p.torso(20, 0, -4).head(-16, 0, 11).arms(14, 13, 0, 0, 20).rLeg(-12, 6, 22).lLeg(8, 7, 20).root(0, 0, 0).move(0, -0.9f, 0)));

        // ---- noon comes round
        add(new Clip("transform_meridian").fade(0.4f, 12).fullBody()
                .key(0, p -> p.torso(16, 0, 0).head(24, 0, 0).arms(-4, 8, 0, 0, 10).rLeg(0, 2, 2).lLeg(0, 2, 2).root(0, 0, 0))
                .key(10, Ease.IN_OUT, p -> p.torso(6, 0, 0).head(14, 0, 0).arms(24, 44, 0, 40, 10).rLeg(4, 2, 6).lLeg(-2, 2, 14).root(0, 0, 0).move(0, 3, 0))
                .key(24, Ease.IN_OUT, p -> p.torso(-14, 0, 0).head(-26, 0, 0).arms(66, 78, 0, 60, 8).rLeg(8, 2, 10).lLeg(-6, 2, 26).root(-3, 0, 0).move(0, 6, 0))
                .key(34, Ease.LINEAR, p -> p.torso(-15, 0, 0).head(-27, 0, 0).arms(68, 80, 0, 60, 8).rLeg(8, 2, 10).lLeg(-6, 2, 26).root(-3, 0, 0).move(0, 6, 0))
                .key(48, Ease.IN_OUT, p -> p.torso(-5, 0, 0).head(5, 0, 0).arms(-34, 9, 26, 0, 62).rLeg(-1, 4, 1).lLeg(3, 4, 2).root(0, 0, 0)));
    }

    private static void jevil() {
        Clip slap = new Clip("jv_slap").fade(0.4f, 5)
                .key(0, p -> p.torso(10, -34, -6).head(-6, 0, 8).rArm(80, 74, 0, 0, 60).lArm(20, 40, 0, 0, 70).rLeg(-10, 8, 30).lLeg(14, 8, 34).move(0, -1.4f, -0.4f))
                .key(1, Ease.IN, p -> p.torso(8, -46, -8).head(-6, 0, 10).rArm(78, 92, 0, 0, 74).lArm(14, 46, 0, 0, 74).rLeg(-12, 8, 32).lLeg(16, 8, 38).move(0, -1.6f, -0.8f))
                .key(2, Ease.SNAP, p -> p.torso(14, 40, 8).head(-10, 0, -10).rArm(88, 0, 48, 0, 4).lArm(-26, 50, 0, 0, 50).rLeg(24, 6, 26).lLeg(-26, 8, 20).move(0, -1.4f, 2.4f))
                .key(4, Ease.LINEAR, p -> p.torso(14, 46, 9).head(-10, 0, -12).rArm(86, 0, 56, 0, 8).lArm(-30, 54, 0, 0, 50).rLeg(26, 6, 26).lLeg(-28, 8, 20).move(0, -1.4f, 2.6f))
                .key(8, p -> p.torso(10, 0, 0).head(-4, 0, 0).rArm(30, 24, 0, 0, 70).lArm(26, 26, 0, 0, 70).rLeg(-4, 8, 20).lLeg(6, 8, 22).move(0, -1, 0.4f));
        add(slap);
        add(slap.mirrored("jv_slap_back"));
        // Back turned, and round comes the tail.
        add(new Clip("jv_tail").fade(0.4f, 6).fullBody()
                .key(0, p -> p.torso(16, 20, 0).head(-8, 0, 0).arms(30, 40, 0, 0, 60).rLeg(-10, 8, 34).lLeg(12, 8, 34).root(0, -30, 0).move(0, -1.4f, 0))
                .key(3, Ease.IN, p -> p.torso(24, 10, 0).head(-14, 40, 0).arms(40, 74, 0, 0, 20).rLeg(-16, 10, 40).lLeg(18, 10, 40).root(0, 190, 0).move(0, -1.8f, 1.4f))
                .key(6, Ease.OUT, p -> p.torso(18, 0, 0).head(-10, 10, 0).arms(40, 66, 0, 0, 24).rLeg(-12, 10, 34).lLeg(14, 10, 34).root(0, 330, 0).move(0, -1.4f, 1.4f))
                .key(10, p -> p.torso(10, 0, 0).head(-4, 0, 0).arms(26, 26, 0, 0, 60).rLeg(-4, 8, 20).lLeg(6, 8, 22).root(0, 360, 0).move(0, -1, 0.4f)));
        // Head first. The body stays put and the head doesn't: see SuitLayer.
        add(new Clip("jv_butt").fade(0.4f, 6)
                .key(0, p -> p.torso(-10, 0, 0).head(-10, 0, 0).arms(-20, 40, 0, 0, 40).rLeg(-10, 8, 20).lLeg(14, 8, 26).move(0, -0.6f, -1))
                .key(1.8f, Ease.IN, p -> p.torso(-18, 0, 0).head(-16, 0, 0).arms(-34, 50, 0, 0, 30).rLeg(-14, 8, 24).lLeg(18, 8, 32).move(0, -0.8f, -1.6f))
                .key(3, Ease.SNAP, p -> p.torso(46, 0, 0).head(-10, 0, 0).arms(-60, 40, 0, 0, 10).rLeg(26, 8, 34).lLeg(-26, 8, 26).move(0, -2, 3))
                .key(6, Ease.LINEAR, p -> p.torso(44, 0, 0).head(-12, 0, 0).arms(-56, 42, 0, 0, 14).rLeg(26, 8, 34).lLeg(-26, 8, 26).move(0, -2, 3))
                .key(10, p -> p.torso(10, 0, 0).head(-4, 0, 0).arms(26, 26, 0, 0, 60).rLeg(-4, 8, 20).lLeg(6, 8, 22).move(0, -1, 0.4f)));
        // Down into the box, lid shut, and out of it.
        add(new Clip("jv_box").fade(0.4f, 7).fullBody()
                .key(0, p -> p.torso(30, 0, 0).head(10, 0, 0).arms(70, 10, 30, 0, 110).rLeg(50, 10, 100).lLeg(50, 10, 100).root(0, 0, 0).move(0, -5, 0))
                .key(2.4f, Ease.OUT, p -> p.torso(46, 0, 0).head(20, 0, 0).arms(84, 6, 34, 0, 124).rLeg(74, 10, 130).lLeg(74, 10, 130).root(0, 0, 0).move(0, -8, 0))
                .key(4, Ease.SNAP, p -> p.torso(-14, 0, 0).head(-20, 0, 0).arms(158, 30, 0, 0, 0).rLeg(-10, 22, 6).lLeg(-10, 22, 6).root(0, 0, 0).move(0, 6, 1))
                .key(9, Ease.OUT, p -> p.torso(-12, 0, 0).head(-20, 0, 0).arms(150, 44, 0, 0, 6).rLeg(-6, 26, 14).lLeg(-6, 26, 14).root(0, 0, 0).move(0, 8, 1))
                .key(15, Ease.IN, p -> p.torso(10, 0, 0).head(-4, 0, 0).arms(26, 26, 0, 0, 60).rLeg(-4, 8, 20).lLeg(6, 8, 22).root(0, 0, 0).move(0, -1, 0)));
        // A cartwheel, and whoever it goes through.
        add(new Clip("jv_wheel").fade(0.4f, 8).fullBody()
                .key(0, p -> p.torso(0, 60, 0).head(0, -40, 0).arms(166, 26, 0, 0, 4).rLeg(0, 14, 6).lLeg(0, 14, 6).root(0, 60, 0).move(0, 0, 0))
                .key(2, Ease.IN, p -> p.torso(0, 20, 0).head(0, -40, 0).arms(168, 30, 0, 0, 2).rLeg(0, 34, 0).lLeg(0, 34, 0).root(0, 80, -40).move(0, 0, 1))
                .key(5, Ease.LINEAR, p -> p.torso(0, 0, 0).head(0, -30, 0).arms(168, 34, 0, 0, 0).rLeg(0, 44, 0).lLeg(0, 44, 0).root(0, 85, -200).move(0, 1, 6))
                .key(9, Ease.OUT, p -> p.torso(0, 0, 0).head(0, -30, 0).arms(166, 34, 0, 0, 0).rLeg(0, 40, 0).lLeg(0, 40, 0).root(0, 80, -360).move(0, 0, 6))
                .key(13, Ease.OUT, p -> p.torso(-10, 0, 8).head(-6, 0, 10).arms(110, 60, 0, 0, 20).rLeg(-4, 14, 6).lLeg(6, 14, 6).root(0, 0, -360).move(0, 0.4f, 3))
                .key(19, p -> p.torso(10, 0, 0).head(-4, 0, 0).arms(26, 26, 0, 0, 60).rLeg(-4, 8, 20).lLeg(6, 8, 22).root(0, 0, -360).move(0, -1, 0)));

        // A fan of cards held up in one hand, and the other flicking them out of it.
        Clip cards = new Clip("jv_cards").fade(1.2f, 6).returns();
        Clip cardsFp = new Clip("jv_cards_fp").fade(1.2f, 5).hold();
        for (int i = 0; i <= 14; i++) {
            float f = i % 2, lean = (i % 4 < 2 ? 1 : -1) * 5;
            cards.key(i * 4, f > 0 ? Ease.SNAP : Ease.IN_OUT, p -> p.torso(4, 10 + 16 * f, lean).head(-4, 0, -lean * 1.6f).rArm(84, 6, 34 - 40 * f, 0, 70 - 66 * f).lArm(76, 10, 22, 0, 74).rLeg(-8, 8, 16).lLeg(10, 8, 18).move(0, -0.7f - 0.5f * f, 0));
            cardsFp.key(i * 4, f > 0 ? Ease.SNAP : Ease.IN_OUT, p -> p.rArm(94, 0, 30 - 24 * f, 10, 40 - 36 * f).rArmMove(0, 0.6f, 2 + 4 * f).lArm(90, 4, 16, 0, 50).lArmMove(0, 0, 1));
        }
        add(cards.fp(cardsFp));
        // Fingers. It is not clear why that does anything.
        add(new Clip("jv_snap").fade(0.5f, 6)
                .key(0, p -> p.torso(0, -10, 0).head(-4, 0, 6).rArm(110, 30, 0, 0, 80))
                .key(2, Ease.SNAP, p -> p.torso(-8, 16, 4).head(-10, 0, 12).rArm(150, 24, 0, 0, 30))
                .key(8, Ease.LINEAR, p -> p.torso(-8, 18, 4).head(-10, 0, 12).rArm(148, 24, 0, 0, 34)));
        Clip juggle = new Clip("jv_juggle").fade(1.2f, 6).returns();
        Clip juggleFp = new Clip("jv_juggle_fp").fade(1.2f, 5).hold();
        for (int i = 0; i <= 20; i++) {
            float f = i % 2, g = 1 - f;
            juggle.key(i * 6.6f, Ease.IN_OUT, p -> p.torso(-4, 6 * (f - g), 0).head(-16, 0, 6 * (f - g)).rArm(44 + 30 * f, 6 + 8 * g, 0, 0, 60).lArm(44 + 30 * g, 6 + 8 * f, 0, 0, 60).rLeg(-4, 9, 10 + 10 * f).lLeg(4, 9, 10 + 10 * g).move(0, -0.7f, 0));
            juggleFp.key(i * 6.6f, Ease.IN_OUT, p -> p.arms(88, 8, 0, 0, 30).rArmMove(1, -1.4f + 2.2f * f, 1).lArmMove(-1, -1.4f + 2.2f * g, 1));
        }
        add(juggle.fp(juggleFp));
        add(new Clip("jv_lob").fade(0.4f, 6)
                .key(0, p -> p.torso(-10, -30, 0).head(0, 0, 0).rArm(170, 20, 0, 0, 60).lArm(70, 10, 0, 0, 20).move(0, -0.6f, -1))
                .key(2, Ease.SNAP, p -> p.torso(24, 34, 0).head(-14, 0, 0).rArm(74, 0, 20, 0, 4).lArm(-20, 40, 0, 0, 40).rLeg(24, 6, 26).lLeg(-22, 8, 16).move(0, -1.4f, 2.6f))
                .key(8, Ease.LINEAR, p -> p.torso(22, 36, 0).head(-14, 0, 0).rArm(70, 0, 22, 0, 6).lArm(-20, 40, 0, 0, 40).rLeg(24, 6, 26).lLeg(-22, 8, 16).move(0, -1.4f, 2.6f)));
        // Tickets, please.
        add(new Clip("jv_carousel").fade(0.8f, 9)
                .key(0, p -> p.torso(20, 0, 0).head(10, 0, 0).arms(60, 0, 40, 0, 90).rLeg(20, 10, 50).lLeg(20, 10, 50).move(0, -2, 0))
                .key(4, Ease.IN, p -> p.torso(28, 0, 0).head(14, 0, 0).arms(70, 0, 46, 0, 100).rLeg(30, 10, 70).lLeg(30, 10, 70).move(0, -3.4f, 0))
                .key(7, Ease.SNAP, p -> p.torso(-14, 0, 0).head(-14, 0, 10).arms(70, 94, 0, 0, 6).rLeg(-6, 16, 0).lLeg(-6, 16, 0).move(0, 2.4f, 0))
                .key(20, Ease.LINEAR, p -> p.torso(-12, 0, 0).head(-12, 0, 14).arms(74, 96, 0, 0, 10).rLeg(-4, 14, 0).lLeg(-4, 14, 0).move(0, 0, 0)));
        add(new Clip("jv_knives").fade(1, 7).hold()
                .key(0, p -> p.torso(10, 0, 0).head(0, 0, 0).arms(60, 0, 40, 0, 90))
                .key(4, Ease.BACK, p -> p.torso(-6, 0, 0).head(-6, 0, -8).arms(84, 84, 0, 0, 10).rLeg(-6, 12, 10).lLeg(6, 12, 10).move(0, -0.4f, 0))
                .key(12, p -> p.torso(-6, 0, 6).head(-6, 0, 10).arms(88, 88, 0, 0, 16).rLeg(-6, 12, 14).lLeg(6, 12, 8).move(0, -0.6f, 0))
                .fp(new Clip("jv_knives_fp").fade(1, 5).hold()
                        .key(0, p -> p.rArm(80, 10, 10, 0, 50).rArmMove(0, -2, 0))
                        .key(4, Ease.BACK, p -> p.rArm(96, 6, 10, 0, 20).rArmMove(1.4f, 0.4f, 3))));
        add(new Clip("jv_hurl").fade(0.4f, 7)
                .key(0, p -> p.torso(-10, -40, 0).head(0, 0, 0).arms(120, 60, 0, 0, 40).move(0, 0, -1))
                .key(2, Ease.SNAP, p -> p.torso(26, 36, 0).head(-14, 0, 0).arms(86, 0, 26, 0, 0).rLeg(26, 6, 26).lLeg(-26, 8, 18).move(0, -1.6f, 3))
                .key(9, Ease.LINEAR, p -> p.torso(24, 38, 0).head(-14, 0, 0).arms(84, 0, 28, 0, 0).rLeg(26, 6, 26).lLeg(-26, 8, 18).move(0, -1.6f, 3)));
        // Up on one toe, four times round, and a bow.
        add(new Clip("jv_pirouette").fade(0.6f, 8).fullBody()
                .key(0, p -> p.torso(8, -30, 0).head(0, 0, 0).arms(60, 40, 0, 0, 40).rLeg(-10, 8, 30).lLeg(16, 8, 30).root(0, -40, 0).move(0, -1.4f, 0))
                .key(5, Ease.IN, p -> p.torso(-6, 0, 0).head(-8, 0, 0).arms(168, 8, 0, 0, 30).rLeg(0, 2, 0).lLeg(50, 40, 100).root(0, 260, 0).move(0, 1.4f, 0))
                .key(15, Ease.LINEAR, p -> p.torso(-6, 0, 0).head(-8, 0, 0).arms(168, 8, 0, 0, 30).rLeg(0, 2, 0).lLeg(50, 40, 100).root(0, 1300, 0).move(0, 2.4f, 0))
                .key(18, Ease.OUT, p -> p.torso(-14, 0, 0).head(-16, 0, 8).arms(110, 80, 0, 0, 4).rLeg(-4, 12, 4).lLeg(8, 14, 4).root(0, 1440, 0).move(0, 0, 0))
                .key(26, Ease.LINEAR, p -> p.torso(-12, 0, 0).head(-14, 0, 12).arms(112, 82, 0, 0, 6).rLeg(-4, 12, 4).lLeg(8, 14, 4).root(0, 1440, 0).move(0, 0, 0)));
        add(new Clip("jv_appear").fade(0.2f, 7)
                .key(0, p -> p.torso(30, 0, 0).head(-20, 0, 0).arms(40, 10, 20, 0, 110).rLeg(50, 12, 90).lLeg(50, 12, 90).move(0, 2, 0))
                .key(4, Ease.BACK, p -> p.torso(-8, 0, 6).head(-8, 0, 14).arms(100, 70, 0, 0, 60).rLeg(-4, 14, 10).lLeg(6, 14, 10).move(0, 0, 0))
                .key(9, p -> p.torso(-6, 0, 4).head(-6, 0, 10).arms(94, 66, 0, 0, 66).rLeg(-4, 12, 12).lLeg(6, 12, 12).move(0, 0, 0)));
        // Winding himself up, one full turn at a time.
        add(new Clip("world_revolving").fade(1.2f, 9).fullBody()
                .key(0, p -> p.torso(16, 0, 0).head(16, 0, 0).arms(40, 6, 30, 0, 100).rLeg(10, 8, 30).lLeg(10, 8, 30).root(0, 0, 0).move(0, -1.6f, 0))
                .key(9, Ease.IN_OUT, p -> p.torso(24, 0, 0).head(0, 0, 16).arms(66, 0, 40, 0, 110).rLeg(24, 10, 60).lLeg(24, 10, 60).root(0, 0, 0).move(0, -3, 0))
                .key(20, Ease.IN_OUT, p -> p.torso(-10, 0, 0).head(-10, 0, -18).arms(100, 70, 0, 0, 50).rLeg(-4, 10, 8).lLeg(4, 10, 8).root(0, 0, 0).move(0, 0.6f, 0))
                .key(34, Ease.IN, p -> p.torso(-4, 0, 0).head(-6, 0, 0).arms(88, 92, 0, 0, 0).rLeg(0, 3, 0).lLeg(40, 34, 90).root(0, 1080, 0).move(0, 5, 0))
                .key(48, Ease.OUT, p -> p.torso(-16, 0, 0).head(-18, 0, 10).arms(120, 74, 0, 0, 8).rLeg(-6, 18, 14).lLeg(10, 18, 20).root(0, 1800, 0).move(0, 6, 0))
                .key(66, Ease.IN_OUT, p -> p.torso(-8, 0, 0).head(-8, 0, 14).arms(104, 74, 0, 0, 14).rLeg(-4, 12, 6).lLeg(6, 12, 6).root(0, 1800, 0).move(0, 0, 0)));
        add(new Clip("transform_jevil").fade(0.4f, 9).fullBody()
                .key(0, p -> p.torso(50, 0, 0).head(30, 0, 0).arms(90, 4, 40, 0, 120).rLeg(80, 10, 130).lLeg(80, 10, 130).root(0, 0, 0).move(0, -8, 0))
                .key(12, Ease.IN_OUT, p -> p.torso(54, 0, 0).head(34, 0, 0).arms(94, 4, 44, 0, 124).rLeg(84, 10, 134).lLeg(84, 10, 134).root(0, 0, 0).move(0, -8.6f, 0))
                .key(16, Ease.SNAP, p -> p.torso(-14, 0, 0).head(-20, 0, 0).arms(160, 30, 0, 0, 0).rLeg(-10, 24, 10).lLeg(-10, 24, 10).root(0, 90, 0).move(0, 9, 0))
                .key(25, Ease.IN_OUT, p -> p.torso(-6, 0, 0).head(-10, 0, 0).arms(120, 70, 0, 0, 10).rLeg(-4, 16, 12).lLeg(4, 16, 12).root(0, 720, 0).move(0, 0, 0))
                .key(38, Ease.LINEAR, p -> p.torso(-8, 0, 6).head(-8, 0, 16).arms(100, 74, 0, 0, 24).rLeg(-4, 13, 10).lLeg(6, 13, 10).root(0, 720, 0).move(0, 0, 0)));
    }

    /** Quick, showy, always up on his toes. */
    private static void flowery() {
        add(new Clip("transform_flowery").fade(2, 9)
                .key(0, p -> p.torso(14, 0, 0).head(18, 0, 0).arms(30, 6, 40, 0, 110).rLeg(6, 2, 20).lLeg(-4, 2, 26).move(0, -1.4f, 0))
                .key(8, Ease.OUT, p -> p.torso(-10, 160, 0).head(-6, 0, 0).arms(120, 30, 0, 0, 24).rLeg(44, 2, 92).lLeg(0, 2, 0).move(0, 2, 0))
                .key(14, Ease.BACK, p -> p.torso(-8, 352, 6).head(-4, 0, -10).rArm(-16, 34, 0, 62, 88).lArm(150, 26, 0, 0, 8).rLeg(0, 2, 0).lLeg(12, 10, 16).move(0, 0, 0))
                .key(26, Ease.LINEAR, p -> p.torso(-7, 356, 5).head(-4, 0, -9).rArm(-16, 34, 0, 62, 88).lArm(154, 28, 0, 0, 10).rLeg(0, 2, 0).lLeg(12, 10, 16).move(0, 0, 0))
                .key(32, p -> p.torso(-3, 360, 3).head(-2, 0, -5).rArm(-16, 34, 0, 62, 88).lArm(10, 14, 0, 0, 20).rLeg(2, 2, 0).lLeg(9, 8, 14).move(0, 0, 0))
                .fp(new Clip("transform_flowery_fp").fade(2, 8)
                        .key(0, p -> p.arms(76, 8, 20, 0, 66).rArmMove(0, -3, 0).lArmMove(0, -3, 0))
                        .key(8, Ease.OUT, p -> p.arms(112, 24, 0, 30, 20).rArmMove(1, 1, 2).lArmMove(-1, 1, 2))
                        .key(26, Ease.LINEAR, p -> p.lArm(118, 4, 16, 50, 10).lArmMove(-1, 2, 3).rArm(70, 14, 14, 0, 50).rArmMove(1, -5, 0))
                        .key(32, p -> p.lArm(60, 14, 10, 0, 50).lArmMove(0, -9, 0).rArm(96, 2, 14, -25, 8).rArmMove(1.2f, 0.4f, 3))));

        // My Jarona. Contact with the air at tick 9 (5 when chained).
        Clip windup = new Clip("jarona_windup").fade(1, 4).fullBody()
                .key(0, p -> p.torso(4, 0, 0).head(0, 0, 0).arms(10, 14, 0, 0, 50).rLeg(-4, 3, 10).lLeg(8, 3, 14))
                .key(6, Ease.OUT, p -> p.torso(24, -52, 0).head(-12, 0, 0).rArm(-38, 26, 0, 0, 74).lArm(74, 0, 46, 0, 70).rLeg(-26, 5, 40).lLeg(38, 5, 78).root(0, 0, 0).move(0, -2.4f, -4))
                .key(9, Ease.LINEAR, p -> p.torso(28, -60, 0).head(-14, 0, 0).rArm(-44, 28, 0, 0, 80).lArm(78, 0, 50, 0, 74).rLeg(-30, 5, 46).lLeg(42, 5, 86).root(0, 0, 0).move(0, -3, -5))
                .fp(new Clip("jarona_windup_fp").fade(1, 3)
                        .key(0, p -> p.arms(76, 10, 14, 0, 40))
                        .key(6, Ease.OUT, p -> p.lArm(88, 0, 42, 30, 60).lArmMove(1, 0.4f, 2).rArm(60, 34, 0, 0, 80).rArmMove(2.6f, -1.6f, -3))
                        .key(9, Ease.LINEAR, p -> p.lArm(90, 0, 46, 30, 64).lArmMove(1.4f, 0.6f, 2).rArm(56, 38, 0, 0, 86).rArmMove(3, -2, -4)));
        add(windup);
        add(new Clip("jarona_windup_quick").fade(0.8f, 3).fullBody()
                .key(0, p -> p.torso(10, 60, 0).head(0, 0, 0).arms(30, 20, 0, 0, 60).rLeg(20, 3, 50).lLeg(-10, 3, 30).root(0, 120, 0).move(0, 1, 0))
                .key(5, Ease.OUT, p -> p.torso(28, -60, 0).head(-14, 0, 0).rArm(-44, 28, 0, 0, 80).lArm(78, 0, 50, 0, 74).rLeg(-30, 5, 46).lLeg(42, 5, 86).root(0, 360, 0).move(0, -2, -4))
                .fp(new Clip("jarona_windup_quick_fp").fade(0.8f, 3)
                        .key(0, p -> p.arms(84, 6, 20, 0, 40))
                        .key(5, Ease.OUT, p -> p.lArm(90, 0, 46, 30, 64).lArmMove(1.4f, 0.6f, 2).rArm(56, 38, 0, 0, 86).rArmMove(3, -2, -4))));
        add(new Clip("jarona_dash").fade(0.4f, 5).fullBody()
                .key(0, p -> p.torso(20, 20, 0).head(0, 0, 0).rArm(120, 0, 10, 0, 20).lArm(-30, 22, 0, 0, 20).rLeg(-20, 3, 20).lLeg(20, 3, 60).root(36, 0, 0).move(0, 0, 2))
                .key(1.5f, Ease.SNAP, p -> p.torso(4, 26, 0).head(0, 0, 0).rArm(172, 0, 6, 0, 0).lArm(-34, 18, 0, 0, 10).rLeg(-22, 3, 14).lLeg(34, 3, 96).root(66, 0, 0).move(0, 0, 2))
                .key(7, Ease.LINEAR, p -> p.torso(2, 24, 0).head(0, 0, 0).rArm(174, 0, 6, 0, 0).lArm(-36, 18, 0, 0, 8).rLeg(-24, 3, 12).lLeg(30, 3, 92).root(68, 0, 0).move(0, 0, 2))
                .key(11, Ease.OUT, p -> p.torso(8, -10, 0).head(0, 0, 0).rArm(60, 30, 0, 0, 30).lArm(30, 34, 0, 0, 30).rLeg(-16, 5, 40).lLeg(30, 5, 70).root(8, 0, 0).move(0, -1.4f, 0))
                .fp(new Clip("jarona_dash_fp").fade(0.4f, 4)
                        .key(0, p -> p.rArm(90, 0, 24, 30, 20).rArmMove(0, 0, 4).lArm(50, 26, 0, 0, 40).lArmMove(0, -8, 0))
                        .key(1.5f, Ease.SNAP, p -> p.rArm(98, 0, 22, 30, 0).rArmMove(-1, 1, 10).lArm(40, 30, 0, 0, 40).lArmMove(0, -11, 0))
                        .key(7, Ease.LINEAR, p -> p.rArm(98, 0, 22, 30, 0).rArmMove(-1, 1, 9).lArm(40, 30, 0, 0, 40).lArmMove(0, -11, 0))
                        .key(11, p -> p.rArm(92, 8, 16, 0, 22).rArmMove(1, 0, 3).lArm(60, 14, 10, 0, 50).lArmMove(0, -9, 0))));
        // Straightens up as if nothing had happened, with a wag of the finger.
        add(new Clip("jarona_feint").fade(1, 8)
                .key(0, p -> p.torso(24, -50, 0).head(-10, 0, 0).rArm(-38, 26, 0, 0, 74).lArm(74, 0, 46, 0, 70).rLeg(-26, 5, 40).lLeg(38, 5, 78).move(0, -2.4f, -4))
                .key(4, Ease.BACK, p -> p.torso(-10, 14, 6).head(-4, 6, -14).rArm(74, 16, 4, 0, 104).lArm(-16, 34, 0, 62, 88).rLeg(0, 2, 0).lLeg(10, 9, 14).move(0, 0, 0))
                .key(7, p -> p.torso(-10, 14, 6).head(-4, 6, -10).rArm(74, 4, 16, 0, 104).lArm(-16, 34, 0, 62, 88).rLeg(0, 2, 0).lLeg(10, 9, 14))
                .key(10, p -> p.torso(-10, 14, 6).head(-4, 6, -16).rArm(74, 20, 0, 0, 104).lArm(-16, 34, 0, 62, 88).rLeg(0, 2, 0).lLeg(10, 9, 14))
                .key(13, p -> p.torso(-9, 12, 5).head(-4, 6, -12).rArm(72, 6, 12, 0, 104).lArm(-16, 34, 0, 62, 88).rLeg(0, 2, 0).lLeg(10, 9, 14))
                .fp(new Clip("jarona_feint_fp").fade(1, 6)
                        .key(0, p -> p.lArm(88, 0, 42, 30, 60).lArmMove(1, 0.4f, 2).rArm(60, 34, 0, 0, 80).rArmMove(2.6f, -1.6f, -3))
                        .key(4, Ease.BACK, p -> p.rArm(104, 8, 8, 0, 60).rArmMove(0, 1, 2))
                        .key(7, p -> p.rArm(104, 0, 20, 0, 60).rArmMove(0, 1, 2))
                        .key(10, p -> p.rArm(104, 10, 4, 0, 60).rArmMove(0, 1, 2))
                        .key(13, p -> p.rArm(102, 2, 16, 0, 60).rArmMove(0, 1, 2))));
        add(new Clip("four_way").fade(1.5f, 8).fullBody()
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(30, 20, 0, 0, 50).rLeg(0, 3, 10).lLeg(8, 3, 14).root(0, 0, 0))
                .key(FloweryAbilities.SPLIT - 1, Ease.IN_OUT, p -> p.torso(16, 0, 0).head(14, 0, 0).arms(74, 0, 58, 0, 84).rLeg(40, 3, 88).lLeg(24, 3, 84).root(0, 0, 0).move(0, 3, 0))
                .key(FloweryAbilities.SPLIT + 1, Ease.SNAP, p -> p.torso(-16, 0, 0).head(-10, 0, 0).arms(96, 82, 0, 0, 4).rLeg(-8, 14, 12).lLeg(16, 14, 40).root(0, 0, 0).move(0, 5, 0))
                .key(FloweryAbilities.SPLIT_END - 6, Ease.LINEAR, p -> p.torso(-12, 0, 0).head(-6, 0, 0).arms(90, 78, 0, 0, 10).rLeg(-4, 10, 16).lLeg(20, 10, 48).root(0, 0, 0).move(0, 6, 0))
                .key(FloweryAbilities.SPLIT_END, p -> p.torso(-4, 0, 0).head(0, 0, 0).arms(10, 20, 0, 0, 30).rLeg(0, 3, 4).lLeg(8, 3, 10).root(0, 0, 0).move(0, 0, 0))
                .fp(new Clip("four_way_fp").fade(1.5f, 6)
                        .key(0, p -> p.arms(76, 10, 14, 0, 40))
                        .key(FloweryAbilities.SPLIT - 1, Ease.IN_OUT, p -> p.arms(88, 0, 50, 20, 60).rArmMove(-1, 0, 2).lArmMove(1, 0, 2))
                        .key(FloweryAbilities.SPLIT + 1, Ease.SNAP, p -> p.arms(94, 26, 0, -30, 6).rArmMove(1, 1, 5).lArmMove(-1, 1, 5))
                        .key(FloweryAbilities.SPLIT_END - 6, Ease.LINEAR, p -> p.arms(90, 26, 0, -30, 10).rArmMove(1, 0.6f, 4).lArmMove(-1, 0.6f, 4))
                        .key(FloweryAbilities.SPLIT_END, p -> p.arms(76, 10, 14, 0, 40).lArmMove(0, -8, 0))));

        int rise = FloweryAbilities.THICKET_RISE;
        add(new Clip("thicket").fade(1, 7)
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(20, 14, 0, 0, 50))
                .key(rise - 2, Ease.OUT, p -> p.torso(34, 0, 0).head(-14, 0, 0).arms(34, 16, 0, 0, 30).rLeg(-14, 5, 36).lLeg(24, 5, 52).move(0, -2.4f, 0))
                .key(rise, Ease.SNAP, p -> p.torso(-14, 0, 0).head(6, 0, 0).arms(118, 18, 0, -40, 10).rLeg(-12, 5, 8).lLeg(14, 5, 12).move(0, 0.4f, 1))
                .key(rise + 7, Ease.LINEAR, p -> p.torso(-15, 0, 0).head(6, 0, 0).arms(126, 22, 0, -40, 14).rLeg(-12, 5, 8).lLeg(14, 5, 12).move(0, 0.4f, 1))
                .fp(new Clip("thicket_fp").fade(1, 6)
                        .key(0, p -> p.arms(74, 10, 12, 0, 40))
                        .key(rise - 2, Ease.OUT, p -> p.arms(62, 10, 16, -40, 24).rArmMove(0, -3, 2).lArmMove(0, -3, 2))
                        .key(rise, Ease.SNAP, p -> p.arms(106, 12, 6, -60, 12).rArmMove(0, 1.4f, 5).lArmMove(0, 1.4f, 5))
                        .key(rise + 7, p -> p.arms(98, 14, 6, -50, 20).rArmMove(0, 0, 3).lArmMove(0, 0, 3))));
        // A flourish toward whoever is arriving, then a snap of the fingers.
        add(new Clip("friend_call").fade(1.2f, 7)
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).rArm(40, 0, 40, 0, 90).lArm(-16, 34, 0, 62, 88))
                .key(4, Ease.BACK, p -> p.torso(-6, -24, 5).head(0, 10, -8).rArm(100, 62, 0, -60, 12).lArm(-16, 34, 0, 62, 88).rLeg(0, 3, 2).lLeg(10, 8, 14))
                .key(12, Ease.LINEAR, p -> p.torso(-6, -27, 5).head(0, 10, -9).rArm(102, 66, 0, -60, 14).lArm(-16, 34, 0, 62, 88).rLeg(0, 3, 2).lLeg(10, 8, 14))
                .fp(new Clip("friend_call_fp").fade(1, 6)
                        .key(0, p -> p.rArm(86, 0, 44, 20, 70))
                        .key(4, Ease.BACK, p -> p.rArm(98, 20, 0, -60, 10).rArmMove(1, 1, 5))
                        .key(12, Ease.LINEAR, p -> p.rArm(98, 24, 0, -60, 12).rArmMove(1.4f, 0.8f, 5))));
        // Fingers to the lips, then away with it. Leaves at tick 7.
        add(new Clip("honey_kiss").fade(1.5f, 8)
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).rArm(40, 10, 0, 0, 80).lArm(-16, 34, 0, 62, 88))
                .key(4, Ease.OUT, p -> p.torso(4, 12, 0).head(8, 0, -6).rArm(80, 0, 40, 0, 132).lArm(-16, 34, 0, 62, 88).rLeg(0, 2, 0).lLeg(6, 4, 10))
                .key(7, Ease.OUT, p -> p.torso(-2, 26, 6).head(-4, 0, -14).rArm(92, 14, 8, -80, 14).lArm(-16, 34, 0, 62, 88).rLeg(0, 2, 0).lLeg(-22, 2, 84))
                .key(14, Ease.LINEAR, p -> p.torso(-3, 28, 7).head(-4, 0, -15).rArm(94, 20, 6, -80, 16).lArm(-16, 34, 0, 62, 88).rLeg(0, 2, 0).lLeg(-24, 2, 90))
                .fp(new Clip("honey_kiss_fp").fade(1.5f, 6)
                        .key(0, p -> p.rArm(76, 10, 14, 0, 60))
                        .key(4, Ease.OUT, p -> p.rArm(104, 0, 40, 10, 96).rArmMove(-2, 0, -2))
                        .key(7, Ease.OUT, p -> p.rArm(98, 6, 12, -80, 8).rArmMove(0, 1, 7))
                        .key(14, Ease.LINEAR, p -> p.rArm(98, 10, 10, -80, 12).rArmMove(0.4f, 0.6f, 6))));

        int merge = FloweryAbilities.MERGE, done = FloweryAbilities.TRANSFORM;
        add(new Clip("omega_transform").fade(2, 9).fullBody()
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(10, 14, 0, 0, 30).rLeg(0, 2, 2).lLeg(4, 2, 6).root(0, 0, 0).move(0, 0, 0))
                .key(8, Ease.OUT, p -> p.torso(-8, 0, 0).head(-10, 0, 0).arms(60, 58, 0, -60, 14).rLeg(-4, 3, 10).lLeg(6, 3, 22).root(0, 0, 0).move(0, 1, 0))
                .key(26, Ease.LINEAR, p -> p.torso(-12, 0, 0).head(-16, 0, 0).arms(84, 70, 0, -70, 10).rLeg(-6, 3, 14).lLeg(8, 3, 30).root(0, 0, 0).move(0, 2, 0))
                .key(merge - 3, Ease.IN, p -> p.torso(30, 0, 0).head(24, 0, 0).arms(66, 0, 66, 0, 108).rLeg(64, 3, 112).lLeg(58, 3, 108).root(12, 0, 0).move(0, 3, 0))
                .key(merge + 2, Ease.SNAP, p -> p.torso(-24, 0, 0).head(-20, 0, 0).arms(112, 66, 0, -40, 0).rLeg(-10, 9, 6).lLeg(14, 9, 34).root(-6, 0, 0).move(0, 3, 0))
                .key(done - 8, Ease.LINEAR, p -> p.torso(-18, 0, 0).head(-14, 0, 0).arms(100, 62, 0, -40, 6).rLeg(-8, 7, 8).lLeg(16, 7, 42).root(-4, 0, 0).move(0, 2.4f, 0))
                .key(done, p -> p.torso(-5, 5, 2).head(-3, 0, -4).rArm(-14, 33, 0, 60, 86).lArm(26, 42, 0, -50, 34).rLeg(20, 2, 50).lLeg(-5, 2, 8).root(0, 0, 0).move(0, 2, 0))
                .fp(new Clip("omega_transform_fp").fade(2, 6)
                        .key(0, p -> p.arms(70, 14, 6, 0, 40))
                        .key(26, Ease.OUT, p -> p.arms(92, 28, 0, -70, 10).rArmMove(1, 0, 4).lArmMove(-1, 0, 4))
                        .key(merge - 3, Ease.IN, p -> p.arms(86, 0, 48, 0, 70))
                        .key(merge + 2, Ease.SNAP, p -> p.arms(108, 24, 0, -50, 0).rArmMove(1, 1, 5).lArmMove(-1, 1, 5))
                        .key(done, p -> p.arms(76, 10, 14, 0, 40).lArmMove(0, -8, 0))));
        int charge = FloweryAbilities.PRISM_CHARGE;
        add(new Clip("prism_charge").fade(2, 6).fullBody().hold()
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(20, 20, 0, 0, 40).rLeg(0, 3, 6).lLeg(6, 3, 12).root(0, 0, 0))
                .key(12, Ease.OUT, p -> p.torso(-10, 0, 0).head(-6, 0, 0).arms(150, 40, 0, 0, 10).rLeg(-8, 5, 20).lLeg(20, 5, 60).root(0, 0, 0).move(0, 2, 0))
                .key(charge - 1, Ease.IN_OUT, p -> p.torso(30, -66, 0).head(-16, 0, 0).rArm(-50, 30, 0, 0, 84).lArm(80, 0, 54, 0, 78).rLeg(-34, 5, 52).lLeg(48, 5, 96).root(4, 0, 0).move(0, 0, -7))
                .fp(new Clip("prism_charge_fp").fade(2, 4).hold()
                        .key(0, p -> p.arms(76, 10, 14, 0, 40))
                        .key(12, Ease.OUT, p -> p.arms(118, 16, 0, -30, 14).rArmMove(1, 2, 3).lArmMove(-1, 2, 3))
                        .key(charge - 1, Ease.IN_OUT, p -> p.lArm(90, 0, 48, 30, 66).lArmMove(1.4f, 0.6f, 2).rArm(54, 40, 0, 0, 90).rArmMove(3.2f, -2, -5))));
        add(new Clip("prism_dash").fade(0.4f, 5).fullBody().hold()
                .key(0, p -> p.torso(10, 20, 0).head(0, 0, 0).rArm(130, 0, 10, 0, 10).lArm(-30, 20, 0, 0, 10).rLeg(-20, 3, 20).lLeg(20, 3, 60).root(50, 0, 0))
                .key(2, Ease.SNAP, p -> p.torso(-4, 0, 0).head(0, 0, 0).arms(176, 0, 10, 0, 0).rLeg(-14, 3, 8).lLeg(-8, 3, 14).root(84, 0, 0))
                .key(16, Ease.LINEAR, p -> p.torso(-4, 0, 0).head(0, 0, 0).arms(176, 0, 10, 0, 0).rLeg(-14, 3, 8).lLeg(-8, 3, 14).root(84, 1080, 0))
                .fp(new Clip("prism_dash_fp").fade(0.4f, 4).hold()
                        .key(0, p -> p.arms(92, 0, 22, 30, 10).rArmMove(0, 0, 5).lArmMove(0, 0, 5))
                        .key(2, Ease.SNAP, p -> p.arms(98, 0, 21, 30, 0).rArmMove(-1, 1, 10).lArmMove(1, 1, 10))
                        .key(16, Ease.LINEAR, p -> p.arms(98, 0, 21, 30, 0).rArmMove(-1, 1, 9).lArmMove(1, 1, 9))));
        add(new Clip("prism_end").fade(1, 10).fullBody()
                .key(0, p -> p.torso(-16, 0, 0).head(-10, 0, 0).arms(100, 70, 0, 0, 4).rLeg(-8, 12, 10).lLeg(16, 12, 40).root(0, 0, 0).move(0, 2, 0))
                .key(9, Ease.LINEAR, p -> p.torso(-10, 0, 0).head(-6, 0, 0).arms(90, 64, 0, 0, 10).rLeg(-4, 8, 14).lLeg(14, 8, 40).root(0, 0, 0).move(0, 1, 0))
                .key(17, p -> p.torso(-3, 6, 3).head(-2, 0, -5).rArm(-16, 34, 0, 62, 88).lArm(6, 12, 0, 0, 20).rLeg(2, 2, 0).lLeg(9, 8, 14).root(0, 0, 0).move(0, 0, 0)));

        // ---- the routine: jab, cross, high kick, spinning lift, and a cartwheel of a finish
        Clip jab = new Clip("bloom_jab").fade(0.4f, 4)
                .key(0, p -> p.torso(2, 20, 0).head(0, 0, 0).lArm(60, 8, 10, 0, 100).rArm(60, 8, 10, 0, 104).rLeg(-8, 3, 12).lLeg(12, 3, 16).move(0, 0.4f, 0))
                .key(2, Ease.SNAP, p -> p.torso(8, -34, 0).head(0, 0, 0).lArm(91, 0, 12, 50, 0).rArm(56, 14, 14, 0, 116).rLeg(-22, 3, 34).lLeg(26, 3, 22).move(0, -0.4f, 3))
                .key(3, Ease.LINEAR, p -> p.torso(8, -36, 0).head(0, 0, 0).lArm(91, 0, 14, 50, 0).rArm(56, 14, 14, 0, 116).rLeg(-22, 3, 34).lLeg(26, 3, 22).move(0, -0.4f, 3.2f))
                .key(5, p -> p.torso(2, 10, 0).head(0, 0, 0).lArm(60, 8, 10, 0, 96).rArm(60, 8, 10, 0, 104).rLeg(-8, 3, 12).lLeg(10, 3, 14).move(0, 0.2f, 0))
                .fp(new Clip("bloom_jab_fp").fade(0.4f, 4)
                        .key(0, p -> p.lArm(74, 10, 16, 0, 72).lArmMove(0, 0, -1).rArm(78, 10, 14, 0, 54).rArmMove(1, -1, 0))
                        .key(2, Ease.SNAP, p -> p.lArm(98, 0, 22, 40, 0).lArmMove(1, 1, 9).rArm(76, 14, 12, 0, 62).rArmMove(1.6f, -1.4f, -1))
                        .key(3, Ease.LINEAR, p -> p.lArm(98, 0, 23, 40, 0).lArmMove(1, 1, 9.4f).rArm(76, 14, 12, 0, 62).rArmMove(1.6f, -1.4f, -1))
                        .key(5, p -> p.lArm(76, 12, 14, 0, 56).lArmMove(0, -4, 0).rArm(82, 6, 14, 0, 34).rArmMove(1.2f, -0.6f, 1)));
        add(jab);
        add(jab.mirrored("bloom_cross"));
        add(new Clip("bloom_kick").fade(0.5f, 5).fullBody()
                .key(0, p -> p.torso(-4, 26, 0).head(0, 0, 0).arms(50, 20, 0, 0, 80).rLeg(30, 4, 96).lLeg(-4, 3, 8).root(0, 0, 0).move(0, 0.4f, 0))
                .key(3, Ease.SNAP, p -> p.torso(-26, 44, 12).head(10, -10, 0).rArm(-20, 34, 0, 0, 20).lArm(70, 30, 0, 0, 40).rLeg(112, 6, 0).lLeg(-10, 3, 10).root(-10, 0, 0).move(0, 1, 3))
                .key(5, Ease.LINEAR, p -> p.torso(-27, 46, 12).head(10, -10, 0).rArm(-22, 34, 0, 0, 20).lArm(70, 30, 0, 0, 40).rLeg(116, 6, 4).lLeg(-10, 3, 10).root(-11, 0, 0).move(0, 1, 3))
                .key(8, p -> p.torso(0, 6, 0).head(0, 0, 0).arms(40, 16, 0, 0, 70).rLeg(20, 4, 60).lLeg(0, 3, 8).root(0, 0, 0).move(0, 0, 0))
                .fp(new Clip("bloom_kick_fp").fade(0.5f, 4)
                        .key(0, p -> p.arms(74, 14, 10, 0, 50))
                        .key(3, Ease.SNAP, p -> p.arms(70, 22, 0, 0, 50).rArmMove(2, -3, 0).lArmMove(-2, -2, 0).rLeg(100, 0, 0).rLegMove(-1, 3, 6))
                        .key(5, Ease.LINEAR, p -> p.arms(70, 22, 0, 0, 50).rArmMove(2, -3, 0).lArmMove(-2, -2, 0).rLeg(103, 0, 4).rLegMove(-1, 3.4f, 5.6f))
                        .key(8, p -> p.arms(78, 10, 14, 0, 40).rArmMove(1, -1, 1).lArmMove(0, -5, 0).rLeg(40, 0, 60).rLegMove(0, -8, 0))));
        add(new Clip("bloom_spin").fade(0.6f, 6).fullBody()
                .key(0, p -> p.torso(16, -30, 0).head(0, 0, 0).arms(20, 30, 0, 0, 60).rLeg(-10, 5, 50).lLeg(30, 5, 70).root(0, 0, 0).move(0, -2.6f, 0))
                .key(4, Ease.OUT, p -> p.torso(-12, 30, 0).head(-6, 0, 0).rArm(168, 6, 0, 0, 0).lArm(20, 60, 0, 0, 10).rLeg(-14, 3, 10).lLeg(50, 3, 100).root(0, -360, 0).move(0, 3, 2))
                .key(9, Ease.OUT, p -> p.torso(-14, 26, 0).head(-10, 0, 0).rArm(174, 8, 0, 0, 2).lArm(20, 66, 0, 0, 14).rLeg(-14, 3, 10).lLeg(46, 3, 96).root(0, -540, 0).move(0, 4, 2))
                .key(12, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(40, 20, 0, 0, 50).rLeg(0, 3, 10).lLeg(10, 3, 20).root(0, -720, 0).move(0, 0, 0))
                .fp(new Clip("bloom_spin_fp").fade(0.6f, 5)
                        .key(0, p -> p.rArm(58, 14, 8, 0, 60).rArmMove(0, -4, 0))
                        .key(4, Ease.SNAP, p -> p.rArm(124, 0, 14, 60, 8).rArmMove(-1, 4, 5).lArm(80, 26, 0, 0, 40).lArmMove(-1, -4, 0))
                        .key(9, Ease.LINEAR, p -> p.rArm(130, 0, 14, 60, 8).rArmMove(-1, 5, 4).lArm(80, 26, 0, 0, 40).lArmMove(-1, -5, 0))
                        .key(12, p -> p.rArm(80, 8, 14, 0, 40).rArmMove(1, -1, 1))));
        // Whirls once and drives both palms home on tick 5.
        add(new Clip("bloom_finale").fade(0.6f, 8).fullBody()
                .key(0, p -> p.torso(6, -40, 0).head(0, 0, 0).arms(40, 30, 0, 0, 60).rLeg(-10, 4, 30).lLeg(16, 4, 40).root(0, 0, 0).move(0, -1, 0))
                .key(3, Ease.LINEAR, p -> p.torso(10, 0, 0).head(0, 0, 0).arms(46, 0, 40, 0, 110).rLeg(20, 4, 70).lLeg(-10, 4, 40).root(0, 230, 0).move(0, 1.4f, 0))
                .key(5, Ease.SNAP, p -> p.torso(24, 0, 0).head(-14, 0, 0).arms(98, 0, 14, -80, 0).rLeg(-40, 4, 14).lLeg(46, 4, 58).root(0, 360, 0).move(0, -2, 6))
                .key(11, Ease.LINEAR, p -> p.torso(26, 0, 0).head(-15, 0, 0).arms(98, 0, 16, -80, 2).rLeg(-42, 4, 14).lLeg(48, 4, 60).root(0, 360, 0).move(0, -2.2f, 6.4f))
                .key(17, p -> p.torso(-3, 6, 3).head(-2, 0, -5).rArm(-16, 34, 0, 62, 88).lArm(6, 12, 0, 0, 20).rLeg(2, 2, 0).lLeg(9, 8, 14).root(0, 360, 0).move(0, 0, 0))
                .fp(new Clip("bloom_finale_fp").fade(0.6f, 6)
                        .key(0, p -> p.arms(70, 20, 6, 0, 60))
                        .key(3, Ease.IN_OUT, p -> p.arms(80, 0, 36, 0, 96).rArmMove(0, -1, -2).lArmMove(0, -1, -2))
                        .key(5, Ease.SNAP, p -> p.arms(98, 0, 18, -70, 0).rArmMove(-1, 1, 10).lArmMove(1, 1, 10))
                        .key(11, Ease.LINEAR, p -> p.arms(97, 0, 20, -70, 2).rArmMove(-1, 1, 9.4f).lArmMove(1, 1, 9.4f))
                        .key(17, p -> p.arms(76, 10, 14, 0, 40).lArmMove(0, -8, 0))));
    }

    /** Overdrive: almost no wind-up and almost no follow-through. Each blow starts where the last one stopped. */
    private static void gloam() {
        // Hands and feet, thrown from the hip of a long coat.
        Clip jab = new Clip("gl_jab").fade(0.4f, 5)
                .key(0, p -> p.torso(8, -26, 0).head(-4, 0, 0).rArm(50, 14, 0, 0, 106).lArm(62, 6, 14, 0, 70).rLeg(-16, 4, 18).lLeg(18, 4, 22).move(0, -0.9f, -0.4f))
                .key(1, Ease.IN, p -> p.torso(8, -33, 0).head(-4, 0, 0).rArm(46, 17, 0, 0, 116).lArm(66, 6, 14, 0, 66).rLeg(-18, 4, 18).lLeg(20, 4, 24).move(0, -1, -0.8f))
                .key(2, Ease.SNAP, p -> p.torso(13, 32, 0).head(-8, 0, 0).rArm(90, 0, 30, 0, 3).lArm(40, 14, 8, 0, 96).rLeg(22, 4, 24).lLeg(-26, 4, 14).move(0, -1.2f, 3))
                .key(4, Ease.LINEAR, p -> p.torso(13, 34, 0).head(-8, 0, 0).rArm(89, 0, 32, 0, 5).lArm(38, 14, 8, 0, 98).rLeg(23, 4, 25).lLeg(-27, 4, 14).move(0, -1.2f, 3.2f))
                .key(7, p -> p.torso(7, 0, 0).head(0, 0, 0).rArm(30, 12, 6, 0, 66).lArm(24, 12, 6, 0, 66).rLeg(4, 4, 14).lLeg(-8, 4, 12).move(0, -0.5f, 0.5f))
                .fp(new Clip("gl_jab_fp").fade(0.4f, 4)
                        .key(0, p -> p.rArm(82, 10, 8, 0, 48).rArmMove(2.6f, -1.8f, -3))
                        .key(2, Ease.SNAP, p -> p.rArm(100, 0, 22, 30, 0).rArmMove(-1.2f, 1.4f, 9.4f))
                        .key(4, Ease.LINEAR, p -> p.rArm(100, 0, 22, 30, 0).rArmMove(-1.2f, 1.4f, 9))
                        .key(7, p -> p.rArm(90, 4, 14, 0, 24).rArmMove(1, -1.4f, 1)));
        add(jab);
        add(jab.mirrored("gl_cross"));
        // Boot to the shin, coat following it round.
        add(new Clip("gl_low").fade(0.4f, 6)
                .key(0, p -> p.torso(10, 26, 0).head(-4, -12, 0).rArm(20, 26, 0, 0, 60).lArm(44, 14, 6, 0, 80).rLeg(-24, 8, 50).lLeg(12, 6, 26).move(0, -1.2f, -0.6f))
                .key(1.6f, Ease.IN, p -> p.torso(12, 34, 0).head(-6, -16, 0).rArm(14, 32, 0, 0, 62).lArm(48, 14, 6, 0, 80).rLeg(-32, 12, 66).lLeg(14, 6, 30).move(0, -1.4f, -1))
                .key(3, Ease.SNAP, p -> p.torso(-7, -30, -6).head(2, 14, 0).rArm(-26, 40, 0, 0, 30).lArm(54, 22, 0, 0, 70).rLeg(62, 2, 2).lLeg(-8, 6, 28).move(0, -1.2f, 2.2f))
                .key(5, Ease.LINEAR, p -> p.torso(-8, -34, -7).head(2, 16, 0).rArm(-28, 42, 0, 0, 30).lArm(52, 24, 0, 0, 70).rLeg(60, -4, 4).lLeg(-8, 6, 28).move(0, -1.2f, 2.3f))
                .key(9, p -> p.torso(6, 0, 0).head(0, 0, 0).rArm(20, 14, 0, 0, 56).lArm(24, 14, 0, 0, 60).rLeg(-6, 4, 18).lLeg(8, 4, 14).move(0, -0.4f, 0.4f))
                .fp(new Clip("gl_low_fp").fade(0.4f, 5)
                        .key(0, p -> p.rLeg(20, 10, 60).rLegMove(0, 2, 2).rArm(80, 20, 0, 0, 40).rArmMove(3, -4, 0))
                        .key(3, Ease.SNAP, p -> p.rLeg(74, 0, 2).rLegMove(0.6f, 4.4f, 9).rArm(80, 24, 0, 0, 40).rArmMove(4, -5, 0))
                        .key(5, Ease.LINEAR, p -> p.rLeg(72, -4, 4).rLegMove(0.6f, 4.4f, 9).rArm(80, 24, 0, 0, 40).rArmMove(4, -5, 0))
                        .key(9, p -> p.rLeg(20, 0, 40).rLegMove(0, -3, 0).rArm(90, 4, 14, 0, 24).rArmMove(1, -1.4f, 1))));
        // Both hands behind somebody's head, and up.
        add(new Clip("gl_knee").fade(0.4f, 7)
                .key(0, p -> p.torso(12, 0, 0).head(-6, 0, 0).arms(104, 4, 14, 0, 16).rLeg(-26, 5, 40).lLeg(14, 5, 18).move(0, -1.2f, 0))
                .key(1.7f, Ease.IN, p -> p.torso(16, 0, 0).head(-8, 0, 0).arms(112, 2, 16, 0, 10).rLeg(-36, 5, 60).lLeg(16, 5, 22).move(0, -1.8f, -0.6f))
                .key(3, Ease.SNAP, p -> p.torso(-15, 0, 0).head(16, 0, 0).arms(60, 6, 18, 0, 74).rLeg(112, 2, 112).lLeg(-14, 4, 4).move(0, 2.4f, 3))
                .key(6, Ease.LINEAR, p -> p.torso(-17, 0, 0).head(18, 0, 0).arms(56, 8, 18, 0, 78).rLeg(116, 2, 114).lLeg(-16, 4, 4).move(0, 2.8f, 3.2f))
                .key(11, p -> p.torso(3, 0, 0).head(0, 0, 0).arms(26, 14, 6, 0, 60).rLeg(10, 4, 24).lLeg(-4, 4, 10).move(0, 0, 0.6f))
                .fp(new Clip("gl_knee_fp").fade(0.4f, 5)
                        .key(0, p -> p.arms(100, 0, 14, 20, 16).rArmMove(0, 0, 3).lArmMove(0, 0, 3))
                        .key(3, Ease.SNAP, p -> p.arms(74, 6, 16, 20, 60).rArmMove(1, -2, 0).lArmMove(-1, -2, 0).rLeg(96, 0, 96).rLegMove(0.6f, 7, 6))
                        .key(6, Ease.LINEAR, p -> p.arms(72, 6, 16, 20, 62).rArmMove(1, -2.4f, 0).lArmMove(-1, -2.4f, 0).rLeg(98, 0, 98).rLegMove(0.6f, 7.4f, 6))
                        .key(11, p -> p.arms(88, 6, 14, 0, 28).rArmMove(1, -1.6f, 1).lArmMove(-1, -6, 1).rLeg(20, 0, 40).rLegMove(0, -3, 0))));
        // All the way up, and then the heel.
        add(new Clip("gl_heel").fade(0.5f, 8)
                .key(0, p -> p.torso(-6, 0, 0).head(4, 0, 0).arms(30, 30, 0, 0, 40).rLeg(70, 4, 40).lLeg(-8, 4, 10).move(0, 0.4f, 0))
                .key(2.4f, Ease.OUT, p -> p.torso(-24, 0, 0).head(16, 0, 0).arms(10, 52, 0, 0, 24).rLeg(158, 2, 6).lLeg(-12, 4, 4).move(0, 2, 0.6f))
                .key(4, Ease.SNAP, p -> p.torso(28, 0, 0).head(-20, 0, 0).arms(-34, 40, 0, 0, 20).rLeg(38, 3, 0).lLeg(-30, 5, 44).move(0, -1.6f, 3.4f))
                .key(8, Ease.LINEAR, p -> p.torso(30, 0, 0).head(-22, 0, 0).arms(-36, 42, 0, 0, 20).rLeg(36, 3, 0).lLeg(-31, 5, 46).move(0, -1.8f, 3.5f))
                .key(15, p -> p.torso(6, 0, 0).head(0, 0, 0).arms(14, 14, 0, 0, 46).rLeg(-4, 4, 10).lLeg(6, 4, 12).move(0, -0.4f, 0.4f))
                .fp(new Clip("gl_heel_fp").fade(0.5f, 6)
                        .key(0, p -> p.rLeg(80, 0, 40).rLegMove(0, 5, 5).arms(74, 24, 0, 0, 34).rArmMove(3, -4, 0).lArmMove(-3, -4, 0))
                        .key(2.4f, Ease.OUT, p -> p.rLeg(140, 0, 4).rLegMove(0.6f, 6, 8).arms(74, 30, 0, 0, 34).rArmMove(4, -5, 0).lArmMove(-4, -5, 0))
                        .key(4, Ease.SNAP, p -> p.rLeg(62, 0, 0).rLegMove(0.6f, 4, 10).arms(70, 34, 0, 0, 34).rArmMove(5, -6, 0).lArmMove(-5, -6, 0))
                        .key(8, Ease.LINEAR, p -> p.rLeg(60, 0, 0).rLegMove(0.6f, 3.8f, 10).arms(70, 34, 0, 0, 34).rArmMove(5, -6, 0).lArmMove(-5, -6, 0))
                        .key(15, p -> p.rLeg(20, 0, 40).rLegMove(0, -3, 0).arms(88, 6, 14, 0, 26).rArmMove(1, -1.6f, 1).lArmMove(-1, -6, 1))));

        // Shadow puppets. The dog: one hand on the other, thumbs up for ears.
        add(new Clip("gl_hounds").fade(0.8f, 6)
                .key(0, p -> p.torso(4, 0, 0).head(6, 0, 0).arms(50, 6, 22, 0, 70))
                .key(2.5f, Ease.SNAP, p -> p.torso(8, 0, 0).head(8, 0, 0).rArm(82, 0, 40, 0, 26).lArm(72, 0, 40, 0, 30).rLeg(-10, 6, 14).lLeg(12, 6, 18).move(0, -1.2f, 0))
                .key(5, Ease.OUT, p -> p.torso(10, 0, 0).head(2, 0, 0).rArm(88, 0, 38, 0, 18).lArm(78, 0, 38, 0, 22).rLeg(-12, 6, 16).lLeg(14, 6, 20).move(0, -1.6f, 0.8f))
                .key(9, Ease.LINEAR, p -> p.torso(8, 0, 0).head(0, 0, 0).rArm(86, 0, 38, 0, 20).lArm(76, 0, 38, 0, 24).move(0, -1.2f, 0.5f))
                .fp(new Clip("gl_hounds_fp").fade(0.6f, 5)
                        .key(0, p -> p.arms(76, 8, 16, 0, 46).rArmMove(1, -4, 0).lArmMove(-1, -4, 0))
                        .key(2.5f, Ease.SNAP, p -> p.rArm(97, 0, 33, 0, 18).lArm(90, 0, 33, 0, 20).rArmMove(-1, 0.8f, 4).lArmMove(1, -0.2f, 4))
                        .key(9, Ease.LINEAR, p -> p.rArm(98, 0, 33, 0, 16).lArm(91, 0, 33, 0, 18).rArmMove(-1, 1, 5).lArmMove(1, 0, 5))));
        add(new Clip("gl_sic").fade(0.6f, 6)
                .key(0, p -> p.torso(4, -18, 0).head(0, 0, 0).rArm(60, 20, 0, 0, 80))
                .key(3, Ease.SNAP, p -> p.torso(9, 24, 0).head(-4, 0, 0).rArm(94, 0, 22, 0, 0).lArm(-10, 18, 0, 0, 44).rLeg(16, 4, 16).lLeg(-14, 4, 10).move(0, -0.8f, 1.4f))
                .key(8, Ease.LINEAR, p -> p.torso(9, 25, 0).head(-4, 0, 0).rArm(94, 0, 22, 0, 0).lArm(-10, 18, 0, 0, 44).rLeg(16, 4, 16).lLeg(-14, 4, 10).move(0, -0.8f, 1.4f))
                .fp(new Clip("gl_sic_fp").fade(0.5f, 5)
                        .key(0, p -> p.rArm(80, 10, 8, 0, 50).rArmMove(2, -2, -2))
                        .key(3, Ease.SNAP, p -> p.rArm(98, 0, 18, 20, 0).rArmMove(-0.8f, 1, 7))
                        .key(8, Ease.LINEAR, p -> p.rArm(98, 0, 18, 20, 0).rArmMove(-0.8f, 1, 6.6f))));
        // The bird: wrists crossed, hands for wings.
        add(new Clip("gl_owl").fade(0.8f, 6)
                .key(0, p -> p.torso(2, 0, 0).head(2, 0, 0).arms(70, 0, 46, 0, 60))
                .key(2, Ease.OUT, p -> p.torso(6, 0, 0).head(4, 0, 0).arms(84, 0, 58, 0, 46).move(0, -0.8f, 0))
                .key(4, Ease.SNAP, p -> p.torso(-8, 0, 0).head(-8, 0, 0).arms(118, 34, 0, 0, 14).rLeg(-8, 5, 8).lLeg(10, 5, 14).move(0, 0.8f, 0.6f))
                .key(9, Ease.LINEAR, p -> p.torso(-8, 0, 0).head(-8, 0, 0).arms(124, 40, 0, 0, 12).rLeg(-8, 5, 8).lLeg(10, 5, 14).move(0, 0.8f, 0.6f))
                .fp(new Clip("gl_owl_fp").fade(0.6f, 5)
                        .key(0, p -> p.arms(90, 0, 40, 0, 34).rArmMove(-1, -3, 2).lArmMove(1, -3, 2))
                        .key(2, Ease.OUT, p -> p.arms(98, 0, 46, 0, 28).rArmMove(-3, 0, 4).lArmMove(3, 0, 4))
                        .key(4, Ease.SNAP, p -> p.arms(114, 16, 0, 0, 10).rArmMove(1, 2, 5).lArmMove(-1, 2, 5))
                        .key(9, Ease.LINEAR, p -> p.arms(118, 22, 0, 0, 10).rArmMove(1.4f, 2.4f, 5).lArmMove(-1.4f, 2.4f, 5))));
        // One, the other, and the two of them pushed together.
        add(new Clip("gl_wing").fade(0.8f, 8)
                .key(0, p -> p.torso(-4, 0, 0).head(0, 0, 0).arms(80, 60, 0, 0, 20))
                .key(5, Ease.OUT, p -> p.torso(-10, 0, 0).head(-4, 0, 0).arms(90, 78, 0, 0, 14).rLeg(-10, 7, 14).lLeg(12, 7, 20).move(0, -0.6f, -0.8f))
                .key(8, Ease.SNAP, p -> p.torso(12, 0, 0).head(-4, 0, 0).arms(90, 0, 40, 0, 20).rLeg(-18, 7, 24).lLeg(20, 7, 30).move(0, -2, 1.4f))
                .key(12, Ease.OUT, p -> p.torso(-12, 0, 0).head(-14, 0, 0).arms(142, 22, 0, 0, 16).rLeg(-12, 7, 14).lLeg(14, 7, 20).move(0, 0, 0.6f))
                .key(17, Ease.LINEAR, p -> p.torso(-12, 0, 0).head(-14, 0, 0).arms(146, 24, 0, 0, 14).rLeg(-12, 7, 14).lLeg(14, 7, 20).move(0, 0, 0.6f))
                .fp(new Clip("gl_wing_fp").fade(0.6f, 6)
                        .key(0, p -> p.arms(94, 24, 0, 0, 16).rArmMove(1, -2, 2).lArmMove(-1, -2, 2))
                        .key(5, Ease.OUT, p -> p.arms(98, 32, 0, 0, 14).rArmMove(2, 0, 3).lArmMove(-2, 0, 3))
                        .key(8, Ease.SNAP, p -> p.arms(98, 0, 32, 0, 16).rArmMove(-1, 0.6f, 5).lArmMove(1, 0.6f, 5))
                        .key(12, Ease.OUT, p -> p.arms(122, 10, 4, 0, 10).rArmMove(0.6f, 2, 5).lArmMove(-0.6f, 2, 5))
                        .key(17, Ease.LINEAR, p -> p.arms(124, 11, 4, 0, 10).rArmMove(0.6f, 2, 5).lArmMove(-0.6f, 2, 5))));

        // Straight down, as if the ground had been water all along.
        add(new Clip("gl_sink").fade(0.6f, 1).fullBody().hold()
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(10, 10, 0, 0, 20).move(0, 0, 0))
                .key(2, Ease.IN, p -> p.torso(10, 0, 0).head(10, 0, 0).arms(60, 30, 0, 0, 30).rLeg(-6, 3, 10).lLeg(8, 3, 14).move(0, -8, 0))
                .key(5, Ease.LINEAR, p -> p.torso(4, 0, 0).head(16, 0, 0).arms(168, 8, 0, 0, 6).rLeg(0, 2, 0).lLeg(0, 2, 0).move(0, -36, 0)));
        add(new Clip("gl_rise").fade(0.2f, 7).fullBody()
                .key(0, p -> p.torso(20, 0, 0).head(-10, 0, 0).rArm(20, 10, 0, 0, 100).lArm(40, 20, 0, 0, 60).rLeg(30, 4, 80).lLeg(20, 4, 70).move(0, -22, 0))
                .key(3, Ease.SNAP, p -> p.torso(-14, 30, -6).head(-10, 0, 0).rArm(170, 0, 10, 0, 6).lArm(-20, 30, 0, 0, 40).rLeg(-16, 4, 10).lLeg(24, 4, 60).move(0, 2, 0))
                .key(9, Ease.LINEAR, p -> p.torso(-10, 34, -6).head(-10, 0, 0).rArm(174, 0, 12, 0, 8).lArm(-24, 32, 0, 0, 40).rLeg(-12, 4, 14).lLeg(28, 4, 66).move(0, 1.4f, 0))
                .key(15, p -> p.torso(4, 0, 0).head(0, 0, 0).arms(16, 14, 0, 0, 40).rLeg(4, 4, 18).lLeg(-4, 4, 14).move(0, 0, 0))
                .fp(new Clip("gl_rise_fp").fade(0.2f, 6)
                        .key(0, p -> p.rArm(80, 6, 14, 0, 60).rArmMove(0, -8, 0))
                        .key(3, Ease.SNAP, p -> p.rArm(138, 0, 18, 30, 6).rArmMove(-2, 4, 6))
                        .key(9, Ease.LINEAR, p -> p.rArm(142, 0, 18, 30, 8).rArmMove(-2, 4, 5))
                        .key(15, p -> p.rArm(90, 4, 14, 0, 24).rArmMove(1, -1.4f, 1))));

        // The snake is an arm: held up, and whatever the wrist does it does.
        add(new Clip("gl_serpent").fade(1, 6).hold()
                .key(0, p -> p.torso(14, -14, 0).head(-6, 0, 0).rArm(20, 20, 0, 0, 60).lArm(10, 18, 0, 0, 50).rLeg(-14, 6, 22).lLeg(16, 6, 28).move(0, -1.8f, 0))
                .key(6, Ease.OUT, p -> p.torso(18, -18, 0).head(-10, 0, 0).rArm(6, 24, 0, 0, 74).lArm(20, 18, 0, 0, 56).rLeg(-16, 6, 26).lLeg(18, 6, 32).move(0, -2.4f, 0))
                .key(8, Ease.SNAP, p -> p.torso(-7, 16, 0).head(-4, 0, 0).rArm(128, 6, 6, 0, 24).lArm(-14, 20, 0, 0, 40).rLeg(-8, 5, 8).lLeg(12, 5, 16).move(0, 0.4f, 0.6f))
                .key(14, Ease.LINEAR, p -> p.torso(-4, 14, 0).head(-2, 0, 0).rArm(122, 6, 6, 0, 30).lArm(-10, 18, 0, 0, 40).rLeg(-8, 5, 8).lLeg(12, 5, 16).move(0, 0, 0.4f))
                .fp(new Clip("gl_serpent_fp").fade(0.6f, 5).hold()
                        .key(0, p -> p.rArm(74, 14, 8, 0, 50).rArmMove(2, -4, 0))
                        .key(6, Ease.OUT, p -> p.rArm(66, 16, 6, 0, 64).rArmMove(3, -6, -2))
                        .key(8, Ease.SNAP, p -> p.rArm(118, 0, 14, 30, 16).rArmMove(-0.6f, 2.4f, 5))
                        .key(14, Ease.LINEAR, p -> p.rArm(114, 0, 14, 30, 20).rArmMove(-0.4f, 1.8f, 4))));
        add(new Clip("gl_serpent_slam").fade(0.6f, 7)
                .key(0, p -> p.torso(-4, 14, 0).head(-2, 0, 0).rArm(130, 6, 6, 0, 24))
                .key(3, Ease.OUT, p -> p.torso(-14, 6, 0).head(4, 0, 0).rArm(166, 6, 6, 0, 26).lArm(20, 20, 0, 0, 40).move(0, 0.8f, -0.6f))
                .key(6, Ease.SNAP, p -> p.torso(28, 24, 0).head(-18, 0, 0).rArm(52, 0, 16, 0, 2).lArm(-28, 24, 0, 0, 30).rLeg(18, 5, 30).lLeg(-24, 5, 26).move(0, -2.4f, 2.4f))
                .key(12, Ease.LINEAR, p -> p.torso(29, 25, 0).head(-18, 0, 0).rArm(50, 0, 16, 0, 2).lArm(-28, 24, 0, 0, 30).rLeg(18, 5, 30).lLeg(-24, 5, 26).move(0, -2.4f, 2.4f))
                .fp(new Clip("gl_serpent_slam_fp").fade(0.5f, 6)
                        .key(0, p -> p.rArm(114, 0, 14, 30, 20).rArmMove(-0.4f, 1.8f, 4))
                        .key(3, Ease.OUT, p -> p.rArm(144, 0, 14, 30, 16).rArmMove(0, 4, 2))
                        .key(6, Ease.SNAP, p -> p.rArm(80, 0, 18, 30, 0).rArmMove(-1, -1, 8))
                        .key(12, Ease.LINEAR, p -> p.rArm(79, 0, 18, 30, 0).rArmMove(-1, -1.2f, 7.6f))));
        add(new Clip("gl_serpent_hurl").fade(0.6f, 7)
                .key(0, p -> p.torso(-4, 14, 0).head(-2, 0, 0).rArm(130, 10, 0, 0, 40))
                .key(3, Ease.OUT, p -> p.torso(-8, -36, 0).head(2, 0, 0).rArm(140, 40, 0, 0, 60).lArm(60, 8, 0, 0, 20).move(0, -0.6f, -1.6f))
                .key(5, Ease.SNAP, p -> p.torso(18, 42, 0).head(-8, 0, 0).rArm(96, 0, 24, 0, 0).lArm(-24, 24, 0, 0, 50).rLeg(24, 4, 26).lLeg(-28, 4, 16).move(0, -1.4f, 3.4f))
                .key(12, Ease.LINEAR, p -> p.torso(19, 44, 0).head(-8, 0, 0).rArm(94, 0, 26, 0, 0).lArm(-24, 24, 0, 0, 50).rLeg(24, 4, 26).lLeg(-28, 4, 16).move(0, -1.4f, 3.4f))
                .fp(new Clip("gl_serpent_hurl_fp").fade(0.5f, 6)
                        .key(0, p -> p.rArm(114, 0, 14, 30, 20).rArmMove(-0.4f, 1.8f, 4))
                        .key(3, Ease.OUT, p -> p.rArm(112, 20, 0, 30, 50).rArmMove(3, 2, -3))
                        .key(5, Ease.SNAP, p -> p.rArm(101, 0, 20, 30, 0).rArmMove(-1.4f, 1.4f, 9))
                        .key(12, Ease.LINEAR, p -> p.rArm(101, 0, 20, 30, 0).rArmMove(-1.4f, 1.4f, 8.6f))));

        // Hands together over the mask, lowered, and then both palms to the ground.
        add(new Clip("moonless_night").fade(1.5f, 8).fullBody()
                .key(0, p -> p.torso(4, 0, 0).head(6, 0, 0).arms(40, 8, 20, 0, 70))
                .key(8, Ease.IN_OUT, p -> p.torso(2, 0, 0).head(14, 0, 0).arms(96, 0, 36, 0, 62).rLeg(-4, 5, 4).lLeg(4, 5, 6))
                .key(26, Ease.IN_OUT, p -> p.torso(-4, 0, 0).head(-4, 0, 0).arms(110, 0, 34, 0, 56).rLeg(-4, 5, 4).lLeg(4, 5, 6).move(0, 0.2f, 0))
                .key(33, Ease.OUT, p -> p.torso(-16, 0, 0).head(-12, 0, 0).arms(158, 16, 6, 0, 20).rLeg(-8, 6, 10).lLeg(8, 6, 12).move(0, 0.6f, 0))
                .key(37, Ease.SNAP, p -> p.torso(50, 0, 0).head(-34, 0, 0).arms(56, 10, 4, 0, 6).rLeg(-22, 8, 86).lLeg(52, 8, 92).move(0, -7, 1))
                .key(45, Ease.LINEAR, p -> p.torso(50, 0, 0).head(-38, 0, 0).arms(56, 10, 4, 0, 6).rLeg(-22, 8, 86).lLeg(52, 8, 92).move(0, -7, 1))
                .key(56, Ease.IN_OUT, p -> p.torso(-8, 0, 0).head(-8, 0, 0).arms(-8, 24, 0, 0, 14).rLeg(-6, 7, 4).lLeg(6, 7, 4).move(0, 0, 0))
                .key(66, Ease.LINEAR, p -> p.torso(-8, 0, 0).head(-6, 0, 0).arms(-6, 22, 0, 0, 14).rLeg(-6, 7, 4).lLeg(6, 7, 4).move(0, 0, 0)));
        // Up out of the ground, shake it off.
        add(new Clip("transform_gloam").fade(0.2f, 8).fullBody()
                .key(0, p -> p.torso(20, 0, 0).head(24, 0, 0).arms(20, 6, 20, 0, 80).move(0, -34, 0))
                .key(14, Ease.OUT, p -> p.torso(24, 0, 0).head(26, 0, 0).arms(26, 6, 24, 0, 84).rLeg(-4, 4, 6).lLeg(4, 4, 8).move(0, -0.6f, 0))
                .key(18, Ease.IN_OUT, p -> p.torso(20, 0, 0).head(20, 0, 0).arms(30, 6, 24, 0, 84).rLeg(-4, 4, 6).lLeg(4, 4, 8).move(0, -0.6f, 0))
                .key(21, Ease.SNAP, p -> p.torso(-12, 0, 0).head(-14, 0, 0).arms(-24, 34, 0, 0, 16).rLeg(-8, 7, 8).lLeg(8, 7, 10).move(0, 0.4f, 0))
                .key(34, Ease.LINEAR, p -> p.torso(-8, 0, 0).head(-8, 0, 0).arms(-18, 28, 0, 0, 18).rLeg(-6, 6, 6).lLeg(6, 6, 8).move(0, 0, 0)));
    }

    private static void weaver() {
        // Open hands, long legs, and never the same foot on the floor twice.
        Clip palm = new Clip("wv_palm").fade(0.4f, 5)
                .key(0, p -> p.torso(4, -28, 0).head(0, 0, 0).rArm(62, 12, 0, 0, 100).lArm(70, 0, 14, 0, 50).rLeg(-16, 4, 18).lLeg(20, 4, 24).move(0, -0.8f, -0.6f))
                .key(1, Ease.IN, p -> p.torso(4, -34, 0).head(0, 0, 0).rArm(60, 14, 0, 0, 112).lArm(74, 0, 14, 0, 46).rLeg(-18, 4, 18).lLeg(22, 4, 26).move(0, -0.9f, -1))
                .key(2, Ease.SNAP, p -> p.torso(11, 34, 0).head(-6, 0, 0).rArm(92, 0, 32, 90, 2).lArm(26, 14, 0, 0, 96).rLeg(24, 4, 26).lLeg(-30, 4, 14).move(0, -1.2f, 3.4f))
                .key(4, Ease.LINEAR, p -> p.torso(11, 36, 0).head(-6, 0, 0).rArm(91, 0, 34, 90, 4).lArm(24, 14, 0, 0, 98).rLeg(25, 4, 27).lLeg(-31, 4, 14).move(0, -1.2f, 3.6f))
                .key(7, p -> p.torso(4, 4, 0).head(0, 0, 0).rArm(30, 12, 6, 0, 60).lArm(20, 12, 6, 0, 66).rLeg(6, 4, 14).lLeg(-8, 4, 12).move(0, -0.4f, 0.6f))
                .fp(new Clip("wv_palm_fp").fade(0.4f, 4)
                        .key(0, p -> p.rArm(84, 8, 8, 0, 44).rArmMove(2.6f, -1.6f, -3))
                        .key(2, Ease.SNAP, p -> p.rArm(102, 0, 22, 50, 0).rArmMove(-1.2f, 1.8f, 9.6f))
                        .key(4, Ease.LINEAR, p -> p.rArm(102, 0, 22, 50, 0).rArmMove(-1.2f, 1.8f, 9.2f))
                        .key(7, p -> p.rArm(90, 4, 14, 0, 24).rArmMove(1, -1.4f, 1)));
        add(palm);
        add(palm.mirrored("wv_hook"));
        // One hand to the floor, one leg all the way round.
        add(new Clip("wv_sweep").fade(0.4f, 6).fullBody()
                .key(0, p -> p.torso(18, 34, 0).head(-10, -20, 0).rArm(20, 30, 0, 0, 40).lArm(40, 20, 0, 0, 50).rLeg(-20, 8, 40).lLeg(24, 6, 48).root(0, 40, 0).move(0, -1.8f, 0))
                .key(2, Ease.IN, p -> p.torso(20, 40, 0).head(-12, -26, 0).rArm(16, 36, 0, 0, 40).lArm(46, 20, 0, 0, 50).rLeg(-10, 30, 60).lLeg(28, 6, 56).root(4, 80, 0).move(0, -2.2f, 0))
                .key(3, Ease.SNAP, p -> p.torso(-16, -30, -14).head(0, 20, 0).rArm(-30, 54, 0, 0, 20).lArm(30, 50, 0, 0, 40).rLeg(98, 8, 2).lLeg(-4, 6, 26).root(0, -20, -10).move(0, -0.8f, 2.4f))
                .key(5, Ease.OUT, p -> p.torso(-18, -44, -16).head(0, 26, 0).rArm(-34, 56, 0, 0, 20).lArm(26, 54, 0, 0, 40).rLeg(94, -14, 6).lLeg(-4, 6, 24).root(0, -56, -10).move(0, -0.8f, 2.6f))
                .key(9, p -> p.torso(4, 0, 0).head(0, 0, 0).rArm(24, 14, 0, 0, 56).lArm(20, 14, 0, 0, 60).rLeg(8, 4, 16).lLeg(-8, 4, 12).root(0, 0, 0).move(0, -0.4f, 0))
                .fp(new Clip("wv_sweep_fp").fade(0.4f, 5)
                        .key(0, p -> p.rLeg(30, 20, 60).rLegMove(0, 4, 2).rArm(80, 20, 0, 0, 40).rArmMove(3, -4, 0))
                        .key(2, Ease.IN, p -> p.rLeg(50, 34, 60).rLegMove(0, 4, 2).rArm(80, 24, 0, 0, 40).rArmMove(4, -5, 0))
                        .key(3, Ease.SNAP, p -> p.rLeg(92, 12, 2).rLegMove(1, 6.4f, 11).rArm(80, 24, 0, 0, 40).rArmMove(5, -7, 0))
                        .key(5, Ease.OUT, p -> p.rLeg(90, -22, 4).rLegMove(1, 6.4f, 11).rArm(80, 24, 0, 0, 40).rArmMove(4, -6, 0))
                        .key(9, p -> p.rLeg(20, 0, 40).rLegMove(0, -3, 0).rArm(88, 6, 12, 0, 26).rArmMove(1, -2, 1))));
        // Straight up off both hands, heels first.
        add(new Clip("wv_rise").fade(0.4f, 7).fullBody()
                .key(0, p -> p.torso(30, 0, 0).head(-18, 0, 0).arms(-24, 18, 0, 0, 40).rLeg(46, 5, 84).lLeg(34, 5, 78).root(0, 0, 0).move(0, -3, 0))
                .key(2, Ease.IN, p -> p.torso(34, 0, 0).head(-20, 0, 0).arms(-34, 20, 0, 0, 40).rLeg(52, 5, 92).lLeg(38, 5, 84).root(6, 0, 0).move(0, -3.4f, 0))
                .key(3, Ease.SNAP, p -> p.torso(-26, 0, 0).head(8, 0, 0).arms(-40, 40, 0, 0, 14).rLeg(128, 3, 4).lLeg(20, 5, 60).root(-50, 0, 0).move(0, 3, 2))
                .key(8, Ease.LINEAR, p -> p.torso(-20, 0, 0).head(0, 0, 0).arms(30, 50, 0, 0, 30).rLeg(96, 4, 90).lLeg(84, 5, 100).root(-230, 0, 0).move(0, 7, 0))
                .key(12, p -> p.torso(10, 0, 0).head(-4, 0, 0).arms(20, 30, 0, 0, 40).rLeg(20, 5, 40).lLeg(14, 5, 36).root(-360, 0, 0).move(0, 0, 0))
                .fp(new Clip("wv_rise_fp").fade(0.4f, 5)
                        .key(0, p -> p.rLeg(20, 4, 70).rLegMove(0, 4, 2).arms(74, 14, 0, 0, 30).rArmMove(2, -4, 0).lArmMove(-2, -4, 0))
                        .key(3, Ease.SNAP, p -> p.rLeg(116, 0, 2).rLegMove(0.6f, 5.4f, 10).arms(74, 20, 0, 0, 30).rArmMove(4, -6, 0).lArmMove(-4, -6, 0))
                        .key(7, Ease.OUT, p -> p.rLeg(124, 0, 10).rLegMove(0.6f, 5.4f, 10).arms(80, 20, 0, 0, 30).rArmMove(4, -5, 0).lArmMove(-4, -5, 0))
                        .key(12, p -> p.rLeg(20, 0, 40).rLegMove(0, -3, 0).arms(88, 6, 12, 0, 26).rArmMove(1, -2, 1).lArmMove(-1, -6, 1))));
        add(new Clip("wv_drop").fade(0.4f, 6).fullBody()
                .key(0, p -> p.torso(10, 0, 0).head(0, 0, 0).arms(60, 30, 0, 0, 50).rLeg(70, 4, 100).lLeg(80, 4, 100).root(0, 0, 0).move(0, 3, 0))
                .key(3, Ease.IN, p -> p.torso(-10, 0, 0).head(0, 0, 0).arms(40, 56, 0, 0, 30).rLeg(150, 3, 10).lLeg(40, 4, 90).root(250, 0, 0).move(0, 6, 1))
                .key(4, Ease.SNAP, p -> p.torso(22, 0, 0).head(-10, 0, 0).arms(-30, 60, 0, 0, 16).rLeg(58, 2, 0).lLeg(-10, 4, 50).root(360, 0, 0).move(0, 0.4f, 3))
                .key(7, Ease.LINEAR, p -> p.torso(24, 0, 0).head(-12, 0, 0).arms(-32, 58, 0, 0, 18).rLeg(46, 2, 6).lLeg(-14, 4, 54).root(360, 0, 0).move(0, -1, 3))
                .key(11, p -> p.torso(4, 0, 0).head(0, 0, 0).arms(16, 16, 0, 0, 50).rLeg(8, 4, 16).lLeg(-8, 4, 12).root(360, 0, 0).move(0, -0.3f, 0))
                .fp(new Clip("wv_drop_fp").fade(0.4f, 5)
                        .key(0, p -> p.rLeg(90, 4, 60).rLegMove(0, 4, 2).arms(80, 20, 0, 0, 30).rArmMove(4, -4, 0).lArmMove(-4, -4, 0))
                        .key(3, Ease.IN, p -> p.rLeg(132, 4, 0).rLegMove(0.6f, 5.4f, 10).arms(80, 20, 0, 0, 30).rArmMove(4, -4, 0).lArmMove(-4, -4, 0))
                        .key(4, Ease.SNAP, p -> p.rLeg(90, 2, 0).rLegMove(1, 6.4f, 11).arms(80, 24, 0, 0, 30).rArmMove(5, -5, 0).lArmMove(-5, -5, 0))
                        .key(7, Ease.LINEAR, p -> p.rLeg(82, 2, 6).rLegMove(1, 6, 11).arms(80, 24, 0, 0, 30).rArmMove(5, -5, 0).lArmMove(-5, -5, 0))
                        .key(11, p -> p.rLeg(10, 0, 30).rLegMove(0, -3, 0).arms(88, 6, 12, 0, 26).rArmMove(1, -2, 1).lArmMove(-1, -8, 1))));
        // Both feet, all of his weight, sideways on.
        Clip finish = new Clip("wv_finish").fade(0.4f, 8).fullBody()
                .key(0, p -> p.torso(24, 0, 0).head(-10, 0, 0).arms(40, 20, 0, 0, 80).rLeg(96, 3, 128).lLeg(104, 3, 130).root(-20, 0, 0).move(0, 1, -2))
                .key(3, Ease.IN, p -> p.torso(28, 0, 0).head(-14, 0, 0).arms(46, 20, 0, 0, 90).rLeg(104, 3, 136).lLeg(112, 3, 138).root(-44, 0, 0).move(0, 3, -3))
                .key(4, Ease.SNAP, p -> p.torso(-14, 0, 0).head(26, 0, 0).arms(-24, 48, 0, 0, 16).rLeg(20, 1, 0).lLeg(24, 1, 0).root(-78, 0, 0).move(0, 3, 6))
                .key(8, Ease.LINEAR, p -> p.torso(-16, 0, 0).head(28, 0, 0).arms(-28, 52, 0, 0, 14).rLeg(18, 1, 0).lLeg(22, 1, 2).root(-84, 0, 0).move(0, 3.4f, 6))
                .key(14, p -> p.torso(4, 0, 0).head(0, 0, 0).arms(14, 26, 0, 0, 40).rLeg(20, 5, 40).lLeg(14, 5, 36).root(-360, 0, 0).move(0, 0, 0))
                .fp(new Clip("wv_finish_fp").fade(0.4f, 6)
                        .key(0, p -> p.rLeg(70, 2, 100).rLegMove(0, 4, 2).arms(78, 20, 0, 0, 40).rArmMove(4, -4, 0).lArmMove(-4, -4, 0))
                        .key(3, Ease.IN, p -> p.rLeg(78, 2, 118).rLegMove(0, 4, 2).arms(78, 24, 0, 0, 40).rArmMove(5, -4, 0).lArmMove(-5, -4, 0))
                        .key(4, Ease.SNAP, p -> p.rLeg(92, 0, 0).rLegMove(1, 6.4f, 11).arms(78, 30, 0, 0, 30).rArmMove(6, -6, 0).lArmMove(-6, -6, 0))
                        .key(8, Ease.LINEAR, p -> p.rLeg(90, 0, 2).rLegMove(1, 6.4f, 11).arms(78, 30, 0, 0, 30).rArmMove(6, -6, 0).lArmMove(-6, -6, 0))
                        .key(14, p -> p.rLeg(10, 0, 40).rLegMove(0, -3, 0).arms(88, 6, 12, 0, 26).rArmMove(1, -2, 1).lArmMove(-1, -8, 1)));
        add(finish);
        add(finish.mirrored("wv_dropkick"));

        add(new Clip("wv_tether").fade(1, 5).hold()
                .key(0, p -> p.torso(4, 30, 0).head(0, 0, 0).rArm(40, 0, 40, 0, 100).lArm(10, 14, 0, 0, 50))
                .key(2, Ease.SNAP, p -> p.torso(-2, -34, 0).head(-2, 0, 0).rArm(94, 0, 4, 0, 2).lArm(48, 6, 10, 0, 96))
                .key(6, Ease.OUT, p -> p.torso(-10, -46, 0).head(-2, 0, 0).rArm(90, 0, 8, 0, 14).lArm(66, 0, 22, 0, 92))
                .fp(new Clip("wv_tether_fp").fade(1, 4).hold()
                        .key(0, p -> p.rArm(88, 0, 34, 0, 50).rArmMove(-1, -1, -1))
                        .key(2, Ease.SNAP, p -> p.rArm(103, 0, 12, 0, 0).rArmMove(1.2f, 1.2f, 5.6f))
                        .key(6, Ease.OUT, p -> p.rArm(101, 0, 12, 0, 8).rArmMove(1.6f, 1, 2.6f))));
        add(new Clip("wv_yank").fade(0.3f, 7)
                .key(0, p -> p.torso(8, -40, 0).head(-4, 0, 0).rArm(96, 0, 4, 0, 0).lArm(80, 0, 26, 0, 40).rLeg(26, 5, 34).lLeg(-26, 5, 16).move(0, -1, 2))
                .key(2, Ease.SNAP, p -> p.torso(-22, 54, 0).head(-4, 0, 0).rArm(50, 44, 0, 0, 116).lArm(20, 30, 0, 0, 100).rLeg(-22, 5, 20).lLeg(30, 5, 40).move(0, -1.6f, -2.6f))
                .key(6, Ease.LINEAR, p -> p.torso(-24, 58, 0).head(-4, 0, 0).rArm(46, 48, 0, 0, 120).lArm(16, 32, 0, 0, 102).rLeg(-24, 5, 20).lLeg(32, 5, 42).move(0, -1.7f, -2.8f))
                .key(11, p -> p.torso(2, 0, 0).head(0, 0, 0).rArm(20, 14, 0, 0, 50).lArm(18, 14, 0, 0, 56).rLeg(8, 4, 16).lLeg(-8, 4, 12).move(0, -0.4f, 0))
                .fp(new Clip("wv_yank_fp").fade(0.3f, 5)
                        .key(0, p -> p.rArm(103, 0, 14, 0, 0).rArmMove(0.6f, 1.2f, 5.6f))
                        .key(2, Ease.SNAP, p -> p.rArm(98, 16, 0, 0, 42).rArmMove(3.6f, 0.6f, -3))
                        .key(6, Ease.LINEAR, p -> p.rArm(98, 18, 0, 0, 46).rArmMove(4, 0.6f, -3.4f))
                        .key(11, p -> p.rArm(90, 4, 14, 0, 24).rArmMove(1, -1.4f, 1))));
        add(new Clip("wv_zip").fade(1, 6).fullBody()
                .key(0, p -> p.torso(10, -20, 0).head(-8, 0, 0).rArm(110, 0, 4, 0, 4).lArm(90, 0, 14, 0, 40).rLeg(20, 4, 40).lLeg(-10, 4, 40).root(10, 0, 0).move(0, 0, 0))
                .key(4, Ease.OUT, p -> p.torso(6, -14, 0).head(-20, 0, 0).rArm(166, 0, 4, 0, 4).lArm(-20, 24, 0, 0, 20).rLeg(-12, 4, 24).lLeg(-24, 4, 44).root(54, 0, 0).move(0, 1, 0))
                .key(30, Ease.LINEAR, p -> p.torso(6, -14, 0).head(-20, 0, 0).rArm(168, 0, 4, 0, 4).lArm(-22, 24, 0, 0, 20).rLeg(-12, 4, 28).lLeg(-24, 4, 40).root(56, 0, 0).move(0, 1, 0))
                .fp(new Clip("wv_zip_fp").fade(1, 5)
                        .key(0, p -> p.rArm(102, 0, 12, 0, 8).rArmMove(1.4f, 1, 3))
                        .key(3, Ease.OUT, p -> p.rArm(108, 0, 12, 0, 0).rArmMove(1.2f, 1.8f, 5.6f))
                        .key(30, Ease.LINEAR, p -> p.rArm(108, 0, 12, 0, 0).rArmMove(1.2f, 1.8f, 5.6f))));
        add(new Clip("wv_throw").fade(0.5f, 7)
                .key(0, p -> p.torso(-10, -40, 0).head(0, 0, 0).rArm(150, 30, 0, 0, 90).lArm(80, 0, 10, 0, 10).rLeg(-20, 4, 26).lLeg(26, 4, 16).move(0, -0.4f, -1.4f))
                .key(3, Ease.SNAP, p -> p.torso(24, 40, 0).head(-12, 0, 0).rArm(66, 0, 36, 0, 6).lArm(-30, 30, 0, 0, 30).rLeg(28, 4, 30).lLeg(-30, 4, 20).move(0, -1.4f, 3))
                .key(7, Ease.LINEAR, p -> p.torso(27, 46, 0).head(-12, 0, 0).rArm(50, 0, 44, 0, 10).lArm(-34, 30, 0, 0, 30).rLeg(29, 4, 30).lLeg(-32, 4, 20).move(0, -1.5f, 3))
                .key(12, p -> p.torso(2, 0, 0).head(0, 0, 0).rArm(20, 14, 0, 0, 50).lArm(18, 14, 0, 0, 56).rLeg(8, 4, 16).lLeg(-8, 4, 12).move(0, -0.4f, 0))
                .fp(new Clip("wv_throw_fp").fade(0.5f, 5)
                        .key(0, p -> p.rArm(118, 16, 0, 0, 30).rArmMove(4, 3.4f, -1))
                        .key(3, Ease.SNAP, p -> p.rArm(103, 0, 20, 0, 0).rArmMove(0, 1.6f, 7.5f))
                        .key(7, Ease.LINEAR, p -> p.rArm(97, 0, 24, 0, 4).rArmMove(-0.6f, 0.4f, 6.5f))
                        .key(12, p -> p.rArm(90, 4, 14, 0, 24).rArmMove(1, -1.4f, 1))));
        float full = dev.ascendant.hero.weaver.WeaverAbilities.LOOM_FULL;
        add(new Clip("wv_draw").fade(2, 3).fullBody().hold()
                .key(0, p -> p.torso(-4, 0, 0).head(0, 0, 0).arms(96, 34, 0, 0, 6).rLeg(-6, 6, 16).lLeg(14, 6, 24).root(0, 0, 0).move(0, 0, 0))
                .key(full, Ease.OUT, p -> p.torso(-24, 0, 0).head(12, 0, 0).arms(102, 46, 0, 0, 4).rLeg(54, 7, 84).lLeg(80, 7, 96).root(-20, 0, 0).move(0, -1.5f, -2))
                .fp(new Clip("wv_draw_fp").fade(2, 3).hold()
                        .key(0, p -> p.arms(98, 10, 0, 0, 6).rArmMove(1.4f, 0.8f, 3).lArmMove(-1.4f, 0.8f, 3))
                        .key(full, Ease.OUT, p -> p.arms(104, 18, 0, 0, 0).rArmMove(3, 2, 5.4f).lArmMove(-3, 2, 5.4f))));
        add(new Clip("wv_hurl").fade(0.3f, 9).fullBody()
                .key(0, p -> p.torso(-20, 0, 0).head(8, 0, 0).arms(110, 40, 0, 0, 0).rLeg(60, 5, 90).lLeg(80, 5, 96).root(0, 0, 0).move(0, 0, 0))
                .key(2, Ease.SNAP, p -> p.torso(4, 0, 0).head(-24, 0, 0).rArm(172, 0, 4, 0, 0).lArm(-24, 18, 0, 0, 8).rLeg(-6, 2, 6).lLeg(-14, 2, 22).root(76, 0, 0).move(0, 0, 0))
                .key(14, Ease.LINEAR, p -> p.torso(4, 0, 0).head(-24, 0, 0).rArm(174, 0, 4, 0, 0).lArm(-26, 18, 0, 0, 8).rLeg(-6, 2, 8).lLeg(-16, 2, 26).root(80, 360, 0).move(0, 0, 0))
                .key(20, p -> p.torso(4, 0, 0).head(-6, 0, 0).arms(30, 60, 0, 0, 20).rLeg(10, 6, 50).lLeg(0, 6, 50).root(30, 360, 0).move(0, 0, 0))
                .fp(new Clip("wv_hurl_fp").fade(0.3f, 7)
                        .key(0, p -> p.arms(104, 20, 0, 0, 0).rArmMove(3, 2, 5).lArmMove(-3, 2, 5))
                        .key(2, Ease.SNAP, p -> p.arms(106, 0, 14, 0, 0).rArmMove(0.4f, 1.4f, 5.8f).lArmMove(-0.4f, 1.4f, 5.8f))
                        .key(14, Ease.LINEAR, p -> p.arms(105, 0, 13, 0, 0).rArmMove(0.6f, 1.2f, 5.6f).lArmMove(-0.6f, 1.2f, 5.6f))
                        .key(20, p -> p.arms(92, 6, 12, 0, 20).rArmMove(1, -1.4f, 1).lArmMove(-1, -6, 1))));
        // Gathered in to the chest, and flung open like a bedsheet.
        add(new Clip("wv_net").fade(0.5f, 8)
                .key(0, p -> p.torso(16, 0, 0).head(-6, 0, 0).arms(64, 0, 40, 0, 104).rLeg(18, 4, 28).lLeg(-12, 4, 22).move(0, -1, -1))
                .key(2, Ease.IN, p -> p.torso(20, 0, 0).head(-8, 0, 0).arms(60, 0, 46, 0, 112).rLeg(22, 4, 32).lLeg(-14, 4, 24).move(0, -1.2f, -1.4f))
                .key(4, Ease.SNAP, p -> p.torso(-8, 0, 0).head(-4, 0, 0).arms(100, 48, 0, 70, 2).rLeg(24, 4, 20).lLeg(-26, 4, 14).move(0, -0.8f, 2.4f))
                .key(11, Ease.LINEAR, p -> p.torso(-9, 0, 0).head(-4, 0, 0).arms(102, 56, 0, 70, 4).rLeg(24, 4, 20).lLeg(-26, 4, 14).move(0, -0.8f, 2.4f))
                .key(16, p -> p.torso(2, 0, 0).head(0, 0, 0).arms(18, 14, 0, 0, 50).rLeg(8, 4, 16).lLeg(-8, 4, 12).move(0, -0.4f, 0))
                .fp(new Clip("wv_net_fp").fade(0.5f, 6)
                        .key(0, p -> p.arms(90, 0, 34, 0, 44).rArmMove(0, 0, 0).lArmMove(0, 0, 0))
                        .key(4, Ease.SNAP, p -> p.arms(103, 10, 0, 40, 0).rArmMove(1.8f, 1.6f, 5.4f).lArmMove(-1.8f, 1.6f, 5.4f))
                        .key(11, Ease.LINEAR, p -> p.arms(103, 16, 0, 40, 0).rArmMove(2.6f, 1.6f, 5).lArmMove(-2.6f, 1.6f, 5))
                        .key(16, p -> p.arms(90, 4, 14, 0, 24).rArmMove(1, -1.4f, 1).lArmMove(-1, -6, 1))));
        Clip whirl = new Clip("wv_whirl").fade(1, 5).hold()
                .key(0, p -> p.torso(0, 24, 0).head(0, 0, 0).rArm(80, 0, 20, 0, 40).lArm(76, 0, 20, 0, 40).rLeg(12, 7, 20).lLeg(-12, 7, 18).move(0, -1, 0));
        Clip whirlFp = new Clip("wv_whirl_fp").fade(1, 4).hold().key(0, p -> p.rArm(98, 0, 14, 0, 20).rArmMove(1, 0, 2));
        for (int i = 0; i < 80; i++) {
            // Overhead, round and round, hips going the other way.
            float a = i * 0.8f, s = net.minecraft.util.Mth.sin(a), k = net.minecraft.util.Mth.cos(a), grow = Math.min(1, i / 8f);
            whirl.key(2 + i, Ease.LINEAR, p -> p.torso(-6 + 7 * k * grow, -14 * s, 7 * s * grow).head(-4, 10 * s, 0).rArm(158 + 14 * k * grow, 10 + 15 * s * grow, 0, 0, 24).lArm(20 - 10 * k, 34, 0, 0, 40).rLeg(12 + 6 * s, 8, 24).lLeg(-10 - 6 * s, 8, 20).move(0.6f * s, -1.2f, 0.6f * k));
            whirlFp.key(2 + i, Ease.LINEAR, p -> p.rArm(114 + 5 * k * grow, 6 + 4 * s * grow, 0, 0, 6).rArmMove(1.8f + 1.4f * s * grow, 2.4f + 0.7f * k * grow, 3.2f));
        }
        add(whirl.fp(whirlFp));
        add(new Clip("wv_slam").fade(0.3f, 8)
                .key(0, p -> p.torso(-24, 0, 0).head(0, 0, 0).arms(176, 6, 0, 0, 20).rLeg(-18, 5, 24).lLeg(18, 5, 20).move(0, 1, -1))
                .key(3, Ease.SNAP, p -> p.torso(50, 0, 0).head(-26, 0, 0).arms(56, 0, 10, 0, 6).rLeg(30, 6, 54).lLeg(-18, 6, 46).move(0, -3, 3))
                .key(8, Ease.LINEAR, p -> p.torso(53, 0, 0).head(-28, 0, 0).arms(50, 0, 10, 0, 8).rLeg(32, 6, 56).lLeg(-20, 6, 48).move(0, -3.2f, 3))
                .key(14, p -> p.torso(2, 0, 0).head(0, 0, 0).arms(18, 14, 0, 0, 50).rLeg(8, 4, 16).lLeg(-8, 4, 12).move(0, -0.4f, 0))
                .fp(new Clip("wv_slam_fp").fade(0.3f, 6)
                        .key(0, p -> p.arms(122, 0, 8, 0, 10).rArmMove(1.4f, 4, 3).lArmMove(-1.4f, 4, 3))
                        .key(3, Ease.SNAP, p -> p.arms(88, 0, 16, 0, 0).rArmMove(0, -2, 5).lArmMove(0, -2, 5))
                        .key(8, Ease.LINEAR, p -> p.arms(84, 0, 16, 0, 0).rArmMove(0, -3, 5).lArmMove(0, -3, 5))
                        .key(14, p -> p.arms(90, 4, 14, 0, 24).rArmMove(1, -1.4f, 1).lArmMove(-1, -6, 1))));
        Clip shoot = new Clip("wv_line").fade(0.5f, 5)
                .key(0, p -> p.rArm(120, 20, 0, 0, 80))
                .key(2, Ease.SNAP, p -> p.rArm(180, 4, 0, 0, 0))
                .key(5, Ease.LINEAR, p -> p.rArm(176, 6, 0, 0, 4))
                .fp(new Clip("wv_line_fp").fade(0.5f, 5)
                        .key(0, p -> p.rArm(96, 8, 0, 0, 40).rArmMove(3, -1, -2))
                        .key(2, Ease.SNAP, p -> p.rArm(122, 6, 0, 0, 0).rArmMove(2, 3, 4.6f))
                        .key(5, Ease.LINEAR, p -> p.rArm(118, 8, 0, 0, 4).rArmMove(2.4f, 2.6f, 3.2f)));
        add(shoot);
        add(shoot.mirrored("wv_line_left"));
        add(new Clip("wv_flip").fade(1.5f, 7).fullBody()
                .key(0, p -> p.torso(10, 0, 0).head(0, 0, 0).arms(120, 20, 0, 0, 30).rLeg(80, 4, 90).lLeg(60, 4, 90).root(0, 0, 0).move(0, 0, 0))
                .key(4, Ease.LINEAR, p -> p.torso(34, 0, 0).head(16, 0, 0).arms(70, 4, 10, 0, 90).rLeg(112, 3, 128).lLeg(116, 3, 130).root(-130, 0, 0).move(0, 1, 0))
                .key(10, Ease.OUT, p -> p.torso(-12, 0, 0).head(0, 0, 0).arms(24, 70, 0, 0, 16).rLeg(20, 7, 40).lLeg(-10, 7, 30).root(-360, 0, 0).move(0, 0, 0))
                .fp(new Clip("wv_flip_fp").fade(1.5f, 5).key(0, p -> p.arms(94, 20, 0, 0, 20).rArmMove(4, -3, 0).lArmMove(-4, -3, 0)).key(8, p -> p.arms(94, 24, 0, 0, 20).rArmMove(5, -4, 0).lArmMove(-5, -4, 0))));
        add(new Clip("wv_dodge").fade(0.3f, 6).fullBody()
                .key(0, p -> p.torso(-10, 10, 0).head(0, 0, 0).arms(20, 30, 0, 0, 40).rLeg(6, 6, 30).lLeg(-6, 6, 30).root(0, 0, 0).move(0, -1, 0))
                .key(2, Ease.SNAP, p -> p.torso(-52, 24, 20).head(-24, 0, 0).rArm(-40, 60, 0, 0, 10).lArm(30, 80, 0, 0, 10).rLeg(34, 10, 74).lLeg(16, 12, 70).root(-22, 0, 16).move(-3, -4.6f, -2))
                .key(6, Ease.LINEAR, p -> p.torso(-55, 26, 20).head(-24, 0, 0).rArm(-44, 62, 0, 0, 10).lArm(26, 82, 0, 0, 10).rLeg(35, 10, 76).lLeg(17, 12, 72).root(-24, 0, 16).move(-3.2f, -4.8f, -2))
                .key(12, p -> p.torso(2, 0, 0).head(0, 0, 0).arms(18, 14, 0, 0, 50).rLeg(8, 4, 16).lLeg(-8, 4, 12).root(0, 0, 0).move(0, -0.4f, 0))
                .fp(new Clip("wv_dodge_fp").fade(0.3f, 5).key(0, p -> p.arms(90, 10, 4, 0, 20).lArmMove(-1, -2, 0)).key(2, Ease.SNAP, p -> p.arms(100, 26, 0, 0, 8).rArmMove(4, 1, 2).lArmMove(-4, 1, 2)).key(8, p -> p.arms(94, 14, 0, 0, 20).rArmMove(3, -2, 1).lArmMove(-3, -2, 1))));

        float up = dev.ascendant.hero.weaver.WeaverAbilities.STRUNG_AT, hauled = up + dev.ascendant.entity.TangleEntity.HOISTED, grab = up + dev.ascendant.entity.TangleEntity.GRAB, pull = up + dev.ascendant.entity.TangleEntity.PULL, land = up + dev.ascendant.entity.TangleEntity.LAND;
        Clip strung = new Clip("strung_up").fade(2, 10).fullBody()
                .key(0, p -> p.torso(4, 0, 0).head(0, 0, 0).arms(20, 16, 0, 0, 60).rLeg(4, 5, 8).lLeg(-4, 5, 8).root(0, 0, 0).move(0, 0, 0))
                .key(up - 5, Ease.IN_OUT, p -> p.torso(42, 0, 0).head(-24, 0, 0).arms(-46, 18, 0, 0, 20).rLeg(62, 7, 112).lLeg(40, 7, 104).root(0, 0, 0).move(0, -5, 0))
                .key(up - 3, Ease.SNAP, p -> p.torso(-14, 0, 0).head(-20, 0, 0).arms(172, 14, 0, 0, 2).rLeg(-10, 3, 6).lLeg(-22, 3, 30).root(0, 0, 0).move(0, 0, 0))
                .key(up, Ease.IN, p -> p.torso(34, 0, 0).head(16, 0, 0).arms(64, 0, 34, 0, 104).rLeg(110, 4, 130).lLeg(114, 4, 132).root(-200, 0, 0).move(0, 0, 0))
                .key(up + 2, Ease.SNAP, p -> p.torso(-24, 0, 0).head(-8, 0, 0).arms(70, 88, 0, 0, 0).rLeg(24, 24, 20).lLeg(-24, 20, 34).root(-360, 0, 0).move(0, 0, 0))
                .key(up + 6, Ease.LINEAR, p -> p.torso(-26, 0, 0).head(-10, 0, 0).arms(66, 84, 0, 0, 4).rLeg(20, 24, 24).lLeg(-22, 20, 38).root(-360, 0, 0).move(0, 0, 0));
        for (int i = 1; i <= 3; i++) {
            // Hand under hand, hauling them up.
            float s = i % 2 == 0 ? 1 : -1;
            strung.key(up + 6 + i * (hauled - up - 6) / 3, Ease.IN_OUT, p -> p.torso(-6 + s * 4, s * 24, s * 9).head(-6, 0, 0).rArm(92 + s * 58, 26, 0, 0, 50 - s * 44).lArm(92 - s * 58, 26, 0, 0, 50 + s * 44).rLeg(30 + s * 18, 10, 60).lLeg(10 - s * 18, 10, 66).root(-360, 0, s * 8).move(0, 0, 0));
        }
        Clip strungFp = new Clip("strung_up_fp").fade(2, 8)
                .key(0, p -> p.arms(84, 0, 20, 0, 40).lArmMove(0, -3, 0))
                .key(up - 3, Ease.SNAP, p -> p.arms(120, 10, 0, 0, 0).rArmMove(2, 3, 4).lArmMove(-2, 3, 4))
                .key(up + 2, Ease.SNAP, p -> p.arms(100, 24, 0, 0, 0).rArmMove(3.4f, 1.4f, 4).lArmMove(-3.4f, 1.4f, 4))
                .key(hauled, Ease.IN_OUT, p -> p.arms(104, 12, 0, 0, 20).rArmMove(2, 1, 1).lArmMove(-2, 1, 1));
        int[] hits = dev.ascendant.entity.TangleEntity.HITS;
        float over = -360;
        for (int i = 0; i < hits.length; i++) {
            // A flying side kick, a knee, a heel straight up and a spinning kick, and round again.
            float at = up + hits[i], base = over;
            int kind = i % 4;
            boolean left = i % 2 == 1;
            strung.key(at - 2, Ease.IN, p -> p.torso(30, 0, 0).head(-6, 0, 0).arms(58, 6, 10, 0, 98).rLeg(106, 3, 132).lLeg(100, 3, 128).root(base - 24, 0, 0).move(0, 0, 0));
            java.util.function.Consumer<Pose> hit = switch (kind) {
                case 0 -> p -> p.torso(-14, 18, 0).head(30, 0, 0).rArm(-30, 50, 0, 0, 14).lArm(70, 30, 0, 0, 80).rLeg(24, 1, 0).lLeg(92, 6, 116).root(base - 74, 0, 12).move(0, 0, 0);
                case 1 -> p -> p.torso(16, -20, 0).head(-14, 0, 0).rArm(-44, 40, 0, 0, 30).lArm(-30, 44, 0, 0, 30).rLeg(-20, 4, 60).lLeg(116, 2, 128).root(base + 26, 0, -10).move(0, 0, 0);
                case 2 -> p -> p.torso(-30, 0, 0).head(10, 0, 0).arms(-40, 48, 0, 0, 10).rLeg(134, 2, 2).lLeg(14, 5, 74).root(base - 44, 0, 0).move(0, 0, 0);
                default -> p -> p.torso(-10, 44, -22).head(0, -20, 0).rArm(20, 72, 0, 0, 20).lArm(40, 64, 0, 0, 40).rLeg(40, 5, 96).lLeg(96, 20, 0).root(base - 6, 360, -24).move(0, 0, 0);
            };
            strung.key(at, Ease.SNAP, hit).key(at + 1, Ease.LINEAR, hit);
            // Over backwards off the first few. After that there isn't time.
            if (kind == 3) strung.key(at + 1.05f, Ease.LINEAR, p -> p.torso(-10, 44, -22).head(0, -20, 0).rArm(20, 72, 0, 0, 20).lArm(40, 64, 0, 0, 40).rLeg(40, 5, 96).lLeg(96, 20, 0).root(base - 6, 0, -24).move(0, 0, 0));
            if (i < 3) over -= 360;
            strungFp.key(at - 1.5f, Ease.IN, p -> p.rLeg(78, 2, 118).rLegMove(0, 4, 2).arms(80, 20, 0, 0, 40).rArmMove(3, -3, 0).lArmMove(-3, -3, 0));
            if (left) strungFp.key(at, Ease.SNAP, p -> p.rLeg(20, 0, 60).rLegMove(0, -3, 0).rArm(99, 0, 22, 50, 0).rArmMove(-1.2f, 1.8f, 9).lArm(80, 20, 0, 0, 40).lArmMove(-3, -3, 0));
            else strungFp.key(at, Ease.SNAP, p -> p.rLeg(97, -3, 2).rLegMove(1, 6.4f, 11).arms(78, 26, 0, 0, 30).rArmMove(5, -4, 0).lArmMove(-5, -4, 0));
        }
        float done = over - 360;
        add(strung.key(grab - 2, Ease.IN, p -> p.torso(30, 0, 0).head(10, 0, 0).arms(50, 4, 20, 0, 104).rLeg(110, 4, 130).lLeg(112, 4, 132).root(done + 150, 0, 0).move(0, 0, 0))
                .key(grab, Ease.SNAP, p -> p.torso(-18, 0, 0).head(-6, 0, 0).arms(80, 86, 0, 0, 0).rLeg(20, 18, 30).lLeg(-20, 16, 50).root(done, 0, 0).move(0, 0, 0))
                .key(pull - 1, Ease.IN_OUT, p -> p.torso(-34, 0, 0).head(-10, 0, 0).arms(186, 8, 0, 0, 4).rLeg(-24, 7, 74).lLeg(-10, 7, 92).root(done, 0, 0).move(0, 0, 0))
                .key(pull + 1, Ease.SNAP, p -> p.torso(44, 0, 0).head(-26, 0, 0).arms(8, 12, 0, 0, 14).rLeg(74, 5, 104).lLeg(34, 5, 92).root(done + 10, 0, 0).move(0, 0, 0))
                .key(land - 1, Ease.LINEAR, p -> p.torso(46, 0, 0).head(-28, 0, 0).arms(0, 14, 0, 0, 16).rLeg(78, 5, 106).lLeg(30, 5, 90).root(done + 10, 0, 0).move(0, 0, 0))
                .key(land, Ease.SNAP, p -> p.torso(58, 0, 0).head(-20, 0, 0).rArm(44, 6, 10, 0, 6).lArm(-50, 40, 0, 0, 10).rLeg(62, 8, 98).lLeg(-8, 7, 88).root(done, 0, 0).move(0, -5.4f, 1))
                .key(land + 7, Ease.LINEAR, p -> p.torso(56, 0, 0).head(-24, 0, 0).rArm(42, 6, 10, 0, 8).lArm(-48, 38, 0, 0, 12).rLeg(62, 8, 98).lLeg(-8, 7, 88).root(done, 0, 0).move(0, -5.4f, 1))
                .key(land + 14, p -> p.torso(2, 0, 0).head(0, 0, 0).arms(10, 14, 0, 0, 40).rLeg(6, 4, 12).lLeg(-6, 4, 10).root(done, 0, 0).move(0, -0.3f, 0))
                .fp(strungFp.key(grab, Ease.SNAP, p -> p.rLeg(10, 0, 40).rLegMove(0, -6, 0).arms(100, 24, 0, 0, 0).rArmMove(3.4f, 1.4f, 4).lArmMove(-3.4f, 1.4f, 4))
                        .key(pull - 1, Ease.IN_OUT, p -> p.rLeg(10, 0, 40).rLegMove(0, -8, 0).arms(120, 8, 0, 0, 0).rArmMove(2, 3.4f, 4).lArmMove(-2, 3.4f, 4))
                        .key(pull + 1, Ease.SNAP, p -> p.rLeg(10, 0, 40).rLegMove(0, -8, 0).arms(84, 0, 12, 0, 0).rArmMove(0, -3, 5).lArmMove(0, -3, 5))
                        .key(land + 13, p -> p.rLeg(0, 0, 0).rLegMove(0, -10, 0).arms(88, 0, 14, 0, 20).rArmMove(1, -4, 2).lArmMove(-1, -8, 2))));
        add(new Clip("transform_weaver").fade(0.5f, 10).fullBody()
                .key(0, p -> p.torso(6, 0, 0).head(20, 0, 0).arms(56, 0, 52, 0, 112).rLeg(2, 1, 2).lLeg(-2, 1, 2).root(0, 0, 0).move(0, 0, 0))
                .key(11, Ease.IN_OUT, p -> p.torso(12, 0, 0).head(30, 0, 0).arms(60, 0, 56, 0, 118).rLeg(2, 0, 2).lLeg(-2, 0, 2).root(0, 720, 0).move(0, 1.6f, 0))
                .key(13, Ease.SNAP, p -> p.torso(-18, 0, 0).head(-12, 0, 0).arms(74, 78, 0, 0, 4).rLeg(8, 8, 10).lLeg(-14, 8, 14).root(0, 720, 0).move(0, 1.2f, 0))
                .key(22, Ease.LINEAR, p -> p.torso(-15, 0, 0).head(-10, 0, 0).arms(68, 72, 0, 0, 8).rLeg(8, 8, 10).lLeg(-14, 8, 14).root(0, 720, 0).move(0, 0, 0))
                .key(32, p -> p.torso(3, 16, -4).head(1, -12, 5).rArm(48, 4, 14, 0, 72).lArm(-20, 30, 0, 50, 84).rLeg(12, 5, 20).lLeg(-9, 7, 9).root(0, 720, 0).move(0, -0.35f, 0))
                .fp(new Clip("transform_weaver_fp").fade(0.5f, 8)
                        .key(0, p -> p.arms(92, 0, 48, 0, 50).lArmMove(0, 0, 0))
                        .key(11, Ease.LINEAR, p -> p.arms(94, 0, 52, 0, 50).rArmMove(0, 1, 0).lArmMove(0, 1, 0))
                        .key(13, Ease.SNAP, p -> p.arms(100, 18, 0, 30, 4).rArmMove(3, 1.4f, 4).lArmMove(-3, 1.4f, 4))
                        .key(24, Ease.LINEAR, p -> p.arms(98, 14, 0, 30, 8).rArmMove(2.4f, 1.2f, 4).lArmMove(-2.4f, 1.2f, 4))));
    }

    private static void knight() {
        // Its forearm is the sword. Everything is one long line from the shoulder.
        add(new Clip("kn_slash").fade(0.4f, 6)
                .key(0, p -> p.torso(0, -30, 0).head(0, 0, 0).rArm(96, 62, 0, 0, 34).lArm(-14, 24, 0, 0, 30).move(0, 0, -1))
                .key(2, Ease.IN, p -> p.torso(-2, -40, 0).head(0, 0, 0).rArm(104, 78, 0, 0, 40).lArm(-16, 26, 0, 0, 30).move(0, 0, -1.6f))
                .key(3, Ease.SNAP, p -> p.torso(12, 48, 0).head(-6, 0, 0).rArm(84, 0, 52, 0, 4).lArm(-34, 34, 0, 0, 20).move(0, -0.6f, 4))
                .key(5, Ease.OUT, p -> p.torso(14, 58, 0).head(-6, 0, 0).rArm(78, 0, 66, 0, 6).lArm(-38, 36, 0, 0, 20).move(0, -0.8f, 4.4f))
                .key(8, p -> p.torso(2, 6, 0).head(0, 0, 0).rArm(20, 18, 0, 0, 24).lArm(-4, 18, 0, 0, 28).move(0, 0, 0))
                .fp(new Clip("kn_slash_fp").fade(0.4f, 5)
                        .key(0, p -> p.rArm(101, 6, 0, 0, 10).rArmMove(3, 1.6f, 3))
                        .key(2, Ease.IN, p -> p.rArm(104, 11, 0, 0, 10).rArmMove(3.8f, 2, 3))
                        .key(3, Ease.SNAP, p -> p.rArm(108, 0, 22, 0, 0).rArmMove(0.2f, 1.4f, 4.5f))
                        .key(5, Ease.OUT, p -> p.rArm(103, 0, 34, 0, 0).rArmMove(-0.6f, 1, 4.5f))
                        .key(8, p -> p.rArm(92, 4, 16, 0, 18).rArmMove(1, -1, 2))));
        add(new Clip("kn_return").fade(0.4f, 6)
                .key(0, p -> p.torso(8, 50, 0).head(-4, 0, 0).rArm(80, 0, 62, 0, 30).lArm(-30, 30, 0, 0, 20).move(0, -0.4f, 0))
                .key(2, Ease.IN, p -> p.torso(8, 58, 0).head(-4, 0, 0).rArm(78, 0, 74, 0, 44).lArm(-32, 30, 0, 0, 20).move(0, -0.4f, -0.6f))
                .key(3, Ease.SNAP, p -> p.torso(4, -46, 0).head(-4, 0, 0).rArm(98, 72, 0, 0, 2).lArm(10, 22, 0, 0, 44).move(0, 0, 3.4f))
                .key(5, Ease.OUT, p -> p.torso(4, -56, 0).head(-4, 0, 0).rArm(104, 88, 0, 0, 4).lArm(12, 22, 0, 0, 46).move(0, 0, 3.8f))
                .key(8, p -> p.torso(0, -8, 0).head(0, 0, 0).rArm(20, 22, 0, 0, 24).lArm(0, 18, 0, 0, 30).move(0, 0, 0))
                .fp(new Clip("kn_return_fp").fade(0.4f, 5)
                        .key(0, p -> p.rArm(103, 0, 32, 0, 0).rArmMove(-0.4f, 1, 4.5f))
                        .key(2, Ease.IN, p -> p.rArm(103, 0, 36, 0, 0).rArmMove(-0.8f, 1, 4.5f))
                        .key(3, Ease.SNAP, p -> p.rArm(101, 4, 0, -20, 2).rArmMove(2, 1.6f, 6))
                        .key(5, Ease.OUT, p -> p.rArm(103, 11, 0, -20, 2).rArmMove(3.6f, 2, 5))
                        .key(8, p -> p.rArm(92, 6, 14, 0, 18).rArmMove(1, -1, 2))));
        add(new Clip("kn_thrust").fade(0.4f, 6)
                .key(0, p -> p.torso(-2, -44, 0).head(0, 0, 0).rArm(66, 24, 0, 0, 96).lArm(60, 6, 0, 0, 20).move(0, 0, -1.6f))
                .key(2, Ease.IN, p -> p.torso(-4, -52, 0).head(0, 0, 0).rArm(62, 28, 0, 0, 112).lArm(66, 6, 0, 0, 16).move(0, 0, -2.4f))
                .key(3, Ease.SNAP, p -> p.torso(16, 44, 0).head(-8, 0, 0).rArm(92, 0, 40, 0, 0).lArm(-44, 26, 0, 0, 10).move(0, -0.6f, 6.5f))
                .key(6, Ease.LINEAR, p -> p.torso(17, 46, 0).head(-8, 0, 0).rArm(92, 0, 42, 0, 0).lArm(-46, 26, 0, 0, 10).move(0, -0.6f, 7))
                .key(9, p -> p.torso(2, 6, 0).head(0, 0, 0).rArm(20, 18, 0, 0, 24).lArm(-4, 18, 0, 0, 28).move(0, 0, 0))
                .fp(new Clip("kn_thrust_fp").fade(0.4f, 5)
                        .key(0, p -> p.rArm(84, 10, 6, 0, 40).rArmMove(3, -1.6f, -3))
                        .key(2, Ease.IN, p -> p.rArm(84, 12, 4, 0, 46).rArmMove(3.4f, -1.8f, -4))
                        .key(3, Ease.SNAP, p -> p.rArm(103, 0, 19, 0, 0).rArmMove(0, 1.4f, 5.6f))
                        .key(6, Ease.LINEAR, p -> p.rArm(103, 0, 20, 0, 0).rArmMove(0, 1.4f, 5.8f))
                        .key(9, p -> p.rArm(92, 4, 16, 0, 18).rArmMove(1, -1, 2))));
        add(new Clip("kn_rise").fade(0.5f, 7).fullBody()
                .key(0, p -> p.torso(26, 30, 0).head(-14, 0, 0).rArm(-10, 26, 0, 0, 10).lArm(20, 26, 0, 0, 30).rLeg(24, 4, 50).lLeg(-6, 4, 40).move(0, -1.5f, 0))
                .key(3, Ease.IN, p -> p.torso(30, 38, 0).head(-16, 0, 0).rArm(-34, 26, 0, 0, 8).lArm(26, 26, 0, 0, 30).rLeg(28, 4, 58).lLeg(-8, 4, 46).move(0, -2, 0))
                .key(4, Ease.SNAP, p -> p.torso(-18, -26, 0).head(-10, 0, 0).rArm(172, 0, 6, 0, 0).lArm(-26, 40, 0, 0, 10).rLeg(-14, 3, 12).lLeg(-26, 3, 20).move(0, 4.5f, 3))
                .key(8, Ease.LINEAR, p -> p.torso(-21, -30, 0).head(-10, 0, 0).rArm(178, 0, 4, 0, 0).lArm(-30, 42, 0, 0, 10).rLeg(-16, 3, 14).lLeg(-28, 3, 24).move(0, 5, 3))
                .key(12, p -> p.torso(-2, -4, 0).head(0, 0, 0).rArm(24, 20, 0, 0, 24).lArm(0, 18, 0, 0, 30).rLeg(3, 2, 10).lLeg(16, 3, 32).move(0, 3, 0))
                .fp(new Clip("kn_rise_fp").fade(0.5f, 5)
                        .key(0, p -> p.rArm(54, 4, 12, 0, 6).rArmMove(1, -4, 2))
                        .key(4, Ease.SNAP, p -> p.rArm(114, 0, 15, 0, 0).rArmMove(0.6f, 1.6f, 5))
                        .key(8, Ease.LINEAR, p -> p.rArm(119, 0, 14, 0, 0).rArmMove(0.6f, 1.8f, 5))
                        .key(12, p -> p.rArm(92, 4, 16, 0, 18).rArmMove(1, -1, 2))));
        // Right round, once, arm out: the whole of it turns into the edge of a circle.
        add(new Clip("kn_wheel").fade(0.5f, 8).fullBody()
                .key(0, p -> p.torso(8, -50, 0).head(0, 30, 0).rArm(92, 80, 0, 0, 20).lArm(80, 0, 30, 0, 60).rLeg(20, 3, 60).lLeg(0, 3, 50).root(0, 0, 0).move(0, 1, 0))
                .key(3, Ease.IN, p -> p.torso(10, -62, 0).head(0, 40, 0).rArm(92, 90, 0, 0, 20).lArm(84, 0, 40, 0, 70).rLeg(26, 3, 70).lLeg(4, 3, 60).root(6, -40, 0).move(0, 2, 0))
                .key(6, Ease.LINEAR, p -> p.torso(14, 20, 0).head(0, 0, 0).rArm(92, 70, 0, 0, 0).lArm(60, 40, 0, 0, 20).rLeg(-10, 8, 30).lLeg(-20, 8, 50).root(12, 230, 0).move(0, 3, 4))
                .key(9, Ease.OUT, p -> p.torso(16, 50, 0).head(-6, 0, 0).rArm(84, 0, 60, 0, 0).lArm(-40, 50, 0, 0, 10).rLeg(-16, 6, 24).lLeg(-26, 6, 40).root(8, 360, 0).move(0, 2, 6))
                .key(12, Ease.LINEAR, p -> p.torso(17, 54, 0).head(-6, 0, 0).rArm(82, 0, 64, 0, 0).lArm(-42, 50, 0, 0, 10).rLeg(-16, 6, 24).lLeg(-26, 6, 40).root(8, 360, 0).move(0, 2, 6))
                .key(17, p -> p.torso(0, 0, 0).head(0, 0, 0).rArm(10, 20, 0, 0, 24).lArm(0, 18, 0, 0, 30).rLeg(3, 2, 10).lLeg(16, 3, 32).root(0, 360, 0).move(0, 3, 0))
                .fp(new Clip("kn_wheel_fp").fade(0.5f, 6)
                        .key(0, p -> p.rArm(99, 8, 0, 0, 8).rArmMove(3.4f, 1, 3))
                        .key(4, Ease.IN, p -> p.rArm(99, 13, 0, 0, 8).rArmMove(4.4f, 1.4f, 3))
                        .key(5, Ease.SNAP, p -> p.rArm(107, 0, 22, 0, 0).rArmMove(0.2f, 1.5f, 5))
                        .key(9, Ease.OUT, p -> p.rArm(103, 0, 37, 0, 0).rArmMove(-0.8f, 1.2f, 4.5f))
                        .key(15, p -> p.rArm(92, 4, 16, 0, 18).rArmMove(1, -1, 2))));

        // One hand out, palm down, and they arrange themselves.
        add(new Clip("kn_hold").fade(2, 5).hold()
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).rArm(50, 10, 0, 0, 50))
                .key(6, Ease.OUT, p -> p.torso(-4, -16, 0).head(-4, 0, 3).rArm(98, 12, 0, 90, 10))
                .fp(new Clip("kn_hold_fp").fade(2, 5).hold()
                        .key(0, p -> p.rArm(84, 6, 12, 0, 24))
                        .key(6, Ease.OUT, p -> p.rArm(101, 6, 14, 90, 8).rArmMove(1.6f, 1.6f, 4))));
        add(new Clip("kn_command").fade(0.3f, 7)
                .key(0, p -> p.torso(-6, -24, 0).head(-4, 0, 0).rArm(120, 30, 0, 90, 50))
                .key(2, Ease.SNAP, p -> p.torso(10, 26, 0).head(-6, 0, 0).rArm(86, 0, 26, 0, 0))
                .key(7, Ease.LINEAR, p -> p.torso(11, 28, 0).head(-6, 0, 0).rArm(84, 0, 28, 0, 2))
                .key(12, p -> p.torso(0, 0, 0).head(0, 0, 0).rArm(20, 16, 0, 0, 26))
                .fp(new Clip("kn_command_fp").fade(0.3f, 6)
                        .key(0, p -> p.rArm(116, 14, 0, 90, 20).rArmMove(3, 3, 1))
                        .key(2, Ease.SNAP, p -> p.rArm(104, 0, 21, 0, 0).rArmMove(0, 1.2f, 5))
                        .key(7, Ease.LINEAR, p -> p.rArm(103, 0, 22, 0, 2).rArmMove(0, 1, 5))
                        .key(12, p -> p.rArm(92, 4, 16, 0, 18).rArmMove(1, -1, 2))));
        add(new Clip("kn_aim").fade(2, 3).hold()
                .key(0, p -> p.torso(0, -10, 0).head(0, 0, 0).rArm(60, 30, 0, 0, 40).lArm(30, 20, 0, 0, 30))
                .key(7, Ease.OUT, p -> p.torso(-10, -46, 0).head(-2, 0, 0).rArm(158, 34, 0, 0, 56).lArm(88, 0, 10, 0, 6))
                .fp(new Clip("kn_aim_fp").fade(2, 3).hold()
                        .key(0, p -> p.rArm(96, 14, 6, 0, 24))
                        .key(7, Ease.OUT, p -> p.rArm(122, 24, 0, 0, 26).rArmMove(4, 4.4f, 0))));
        add(new Clip("kn_split").fade(0.2f, 9).fullBody()
                .key(0, p -> p.torso(-12, -50, 0).head(-2, 0, 0).rArm(160, 36, 0, 0, 50).lArm(80, 0, 10, 0, 10).rLeg(20, 4, 50).lLeg(-10, 4, 40).move(0, 3, -1))
                .key(1.5f, Ease.SNAP, p -> p.torso(34, 56, 0).head(-20, 0, 0).rArm(44, 0, 46, 0, 0).lArm(-54, 44, 0, 0, 10).rLeg(-30, 6, 20).lLeg(10, 6, 60).move(0, 0.5f, 6))
                .key(9, Ease.LINEAR, p -> p.torso(37, 62, 0).head(-22, 0, 0).rArm(38, 0, 52, 0, 2).lArm(-58, 46, 0, 0, 10).rLeg(-32, 6, 22).lLeg(12, 6, 64).move(0, 0.2f, 6.4f))
                .key(17, p -> p.torso(0, 0, 0).head(0, 0, 0).rArm(16, 20, 0, 0, 24).lArm(0, 18, 0, 0, 30).rLeg(3, 2, 10).lLeg(16, 3, 32).move(0, 3, 0))
                .fp(new Clip("kn_split_fp").fade(0.2f, 6)
                        .key(0, p -> p.rArm(124, 26, 0, 0, 20).rArmMove(4, 5, 0))
                        .key(1.5f, Ease.SNAP, p -> p.rArm(101, 0, 38, 0, 0).rArmMove(-1, 0.8f, 5))
                        .key(8, Ease.LINEAR, p -> p.rArm(99, 0, 42, 0, 2).rArmMove(-1.4f, 0.4f, 5))
                        .key(15, p -> p.rArm(92, 4, 16, 0, 18).rArmMove(1, -1, 2))));
        // Arms wide, then brought together, and the walls do the same.
        float walls = dev.ascendant.hero.knight.KnightAbilities.TUNNEL_CAST;
        add(new Clip("kn_tunnel").fade(2, 9)
                .key(0, p -> p.torso(4, 0, 0).head(4, 0, 0).arms(40, 20, 0, 0, 60))
                .key(walls - 4, Ease.OUT, p -> p.torso(14, 0, 0).head(8, 0, 0).arms(70, 0, 40, 0, 100))
                .key(walls, Ease.SNAP, p -> p.torso(-16, 0, 0).head(-10, 0, 0).arms(88, 78, 0, 0, 6))
                .key(walls + 14, Ease.LINEAR, p -> p.torso(-10, 0, 0).head(-8, 0, 0).arms(90, 52, 0, 0, 8))
                .fp(new Clip("kn_tunnel_fp").fade(2, 7)
                        .key(0, p -> p.arms(86, 0, 26, 0, 40).rArmMove(0, -1, 2).lArmMove(0, -1, 2))
                        .key(walls - 4, Ease.OUT, p -> p.arms(92, 0, 44, 0, 40).rArmMove(-1, 0, 2).lArmMove(1, 0, 2))
                        .key(walls, Ease.SNAP, p -> p.arms(102, 26, 0, 0, 2).rArmMove(3, 2.6f, 5).lArmMove(-3, 2.6f, 5))
                        .key(walls + 14, Ease.LINEAR, p -> p.arms(102, 14, 0, 0, 4).rArmMove(2, 2.4f, 5).lArmMove(-2, 2.4f, 5))));
        add(new Clip("kn_stars").fade(1, 8)
                .key(0, p -> p.torso(6, 40, 0).head(0, 0, 0).rArm(70, 0, 60, 0, 90).lArm(-10, 24, 0, 0, 30))
                .key(4, Ease.IN, p -> p.torso(8, 50, 0).head(0, 0, 0).rArm(76, 0, 70, 0, 100).lArm(-14, 24, 0, 0, 30))
                .key(6, Ease.SNAP, p -> p.torso(-6, -40, 0).head(-6, 0, 0).rArm(100, 66, 0, 90, 4).lArm(-30, 36, 0, 0, 20))
                .key(14, Ease.LINEAR, p -> p.torso(-7, -44, 0).head(-6, 0, 0).rArm(102, 72, 0, 90, 6).lArm(-32, 36, 0, 0, 20))
                .key(20, p -> p.torso(0, 0, 0).head(0, 0, 0).rArm(16, 18, 0, 0, 26).lArm(0, 18, 0, 0, 30))
                .fp(new Clip("kn_stars_fp").fade(1, 6)
                        .key(0, p -> p.rArm(92, 0, 50, 0, 40).rArmMove(-2, 0, 1))
                        .key(4, Ease.IN, p -> p.rArm(92, 0, 60, 0, 48).rArmMove(-3, 0, 1))
                        .key(6, Ease.SNAP, p -> p.rArm(103, 2, 8, 40, 4).rArmMove(1.4f, 1.6f, 3.5f))
                        .key(14, Ease.LINEAR, p -> p.rArm(103, 6, 0, 40, 6).rArmMove(2.4f, 1.6f, 3.5f))
                        .key(20, p -> p.rArm(92, 4, 16, 0, 18).rArmMove(1, -1, 2))));
        // One arm out, palm up to it. In first person low and to the side, out of the way of what it's holding.
        add(new Clip("kn_grip").fade(2, 6).hold()
                .key(0, p -> p.torso(4, 10, 0).head(0, 0, 0).rArm(60, 10, 0, 0, 80))
                .key(3, Ease.SNAP, p -> p.torso(-6, -26, 0).head(-2, 0, 0).rArm(92, 0, 2, 90, 8).lArm(-24, 34, 0, 0, 24))
                .fp(new Clip("kn_grip_fp").fade(2, 5).hold()
                        .key(0, p -> p.rArm(84, 6, 10, 0, 40).rArmMove(2, -3, 0))
                        .key(3, Ease.SNAP, p -> p.rArm(98, 4, 8, 60, 0).rArmMove(3.4f, -0.6f, 2))));
        add(new Clip("kn_pull").fade(2.5f, 5).hold()
                .key(0, p -> p.torso(-12, -44, 0).head(-2, 0, 0).rArm(74, 26, 0, 90, 74).lArm(-10, 30, 0, 0, 30))
                .fp(new Clip("kn_pull_fp").fade(2.5f, 5).hold()
                        .key(0, p -> p.rArm(94, 6, 6, 60, 16).rArmMove(3.8f, -0.9f, 0.2f))));
        add(new Clip("kn_push").fade(1.5f, 5).hold()
                .key(0, p -> p.torso(14, 24, 0).head(-6, 0, 0).rArm(94, 0, 26, 90, 0).lArm(-40, 40, 0, 0, 14))
                .fp(new Clip("kn_push_fp").fade(1.5f, 5).hold()
                        .key(0, p -> p.rArm(100, 1, 12, 60, 0).rArmMove(2.6f, 0.2f, 5.5f))));
        // Both hands now, closing.
        add(new Clip("kn_crush").fade(2, 6).hold()
                .key(0, p -> p.torso(10, 0, 0).head(-8, 0, 0).arms(84, 8, 14, 90, 34).rLeg(10, 4, 30).lLeg(22, 4, 46))
                .fp(new Clip("kn_crush_fp").fade(2, 5).hold()
                        .key(0, p -> p.arms(96, 6, 14, 60, 16).rArmMove(3.4f, -1, 2.5f).lArmMove(-3.4f, -1, 2.5f))));
        // A ball. Twice round.
        add(new Clip("kn_dodge").fade(0.4f, 5).fullBody()
                .key(0, p -> p.torso(50, 0, 0).head(40, 0, 0).arms(70, 0, 30, 0, 110).rLeg(118, 2, 140).lLeg(126, 2, 140).root(0, 0, 0).move(0, 3, 0))
                .key(9, Ease.OUT, p -> p.torso(58, 0, 0).head(50, 0, 0).arms(76, 0, 36, 0, 120).rLeg(126, 2, 144).lLeg(132, 2, 144).root(720, 0, 0).move(0, 4, 0))
                .key(12, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(10, 30, 0, 0, 26).rLeg(3, 2, 10).lLeg(16, 3, 32).root(720, 0, 0).move(0, 3, 0))
                .fp(new Clip("kn_dodge_fp").fade(0.4f, 4)
                        .key(0, p -> p.arms(70, 0, 50, 0, 60).rArmMove(-2, 0, 0).lArmMove(2, 0, 0))
                        .key(6, Ease.LINEAR, p -> p.arms(76, 0, 60, 0, 70).rArmMove(-2, 1, 0).lArmMove(2, 1, 0))
                        .key(10, p -> p.arms(92, 6, 14, 0, 18).rArmMove(1, -1, 2).lArmMove(-1, -8, 2))));

        float open = dev.ascendant.hero.knight.KnightAbilities.ROAR_OPEN, cut = open + dev.ascendant.entity.RoaringEntity.CUT;
        Clip roar = new Clip("the_roaring").fade(3, 12).fullBody()
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(0, 18, 0, 0, 24).rLeg(3, 2, 10).lLeg(16, 3, 32).move(0, 2, 0))
                // Blade up over its head, higher, and then all the way into the ground.
                .key(9, Ease.OUT, p -> p.torso(-6, -10, 0).head(-8, 0, 0).rArm(160, 14, 0, 0, 8).lArm(150, 10, 20, 0, 40).rLeg(-12, 4, 30).lLeg(6, 4, 54).move(0, 7, 0))
                .key(open - 5, Ease.IN_OUT, p -> p.torso(-10, -14, 0).head(-10, 0, 0).rArm(176, 12, 0, 0, 0).lArm(164, 8, 20, 0, 46).rLeg(-18, 4, 40).lLeg(4, 4, 66).move(0, 11, 0))
                .key(open - 1, Ease.SNAP, p -> p.torso(46, 4, 0).head(-20, 0, 0).rArm(56, 0, 10, 0, 0).lArm(48, 0, 30, 0, 20).rLeg(40, 4, 78).lLeg(66, 4, 104).move(0, -5, 1))
                .key(open + 8, Ease.LINEAR, p -> p.torso(48, 4, 0).head(-24, 0, 0).rArm(58, 0, 10, 0, 0).lArm(50, 0, 30, 0, 20).rLeg(42, 4, 80).lLeg(68, 4, 106).move(0, -5.4f, 1))
                .key(open + 13, Ease.SNAP, p -> p.torso(-30, 0, 0).head(-34, 0, 0).arms(10, 92, 0, 0, 22).rLeg(-14, 8, 20).lLeg(-4, 8, 36).move(0, 3, 0));
        for (int i = 1; i <= 5; i++) {
            float s = i % 2 == 0 ? 1 : -1, at = open + 13 + i * 10;
            roar.key(at, Ease.IN_OUT, p -> p.torso(-28 + s * 3, s * 4, s * 2).head(-30 - s * 5, s * 5, s * 3).arms(6 + s * 6, 90 + s * 5, 0, 0, 24 - s * 5).rLeg(-14 + s * 3, 8, 20).lLeg(-4 - s * 3, 8, 36).move(0, 3 + s * 0.8f, 0));
        }
        add(roar.key(cut - 4, Ease.IN, p -> p.torso(-16, -56, 0).head(-8, 30, 0).rArm(100, 86, 0, 0, 40).lArm(70, 0, 40, 0, 60).rLeg(10, 6, 40).lLeg(-4, 6, 50).move(0, 3, -1))
                .key(cut, Ease.SNAP, p -> p.torso(14, 66, 0).head(-6, -20, 0).rArm(88, 0, 62, 0, 0).lArm(-50, 60, 0, 0, 10).rLeg(-22, 6, 20).lLeg(-6, 6, 50).move(0, 2.5f, 3))
                .key(cut + 10, Ease.LINEAR, p -> p.torso(16, 70, 0).head(-6, -22, 0).rArm(86, 0, 66, 0, 0).lArm(-52, 60, 0, 0, 10).rLeg(-22, 6, 20).lLeg(-6, 6, 50).move(0, 2.5f, 3))
                .key(cut + 16, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(0, 18, 0, 0, 24).rLeg(3, 2, 10).lLeg(16, 3, 32).move(0, 2, 0))
                .fp(new Clip("the_roaring_fp").fade(3, 8)
                        .key(0, p -> p.arms(80, 10, 10, 0, 40).lArmMove(0, -3, 0))
                        .key(open - 5, Ease.IN_OUT, p -> p.arms(150, 4, 10, 0, 20).rArmMove(0, 3, 0))
                        .key(open - 1, Ease.SNAP, p -> p.arms(66, 0, 20, 0, 0).rArmMove(-2, 0, 4))
                        .key(open + 8, Ease.LINEAR, p -> p.arms(66, 0, 20, 0, 0).rArmMove(-2, 0, 4))
                        .key(open + 13, Ease.SNAP, p -> p.arms(100, 34, 0, 0, 10).rArmMove(4, 2, 3).lArmMove(-4, 2, 3))
                        .key(cut - 4, Ease.LINEAR, p -> p.arms(100, 36, 0, 0, 10).rArmMove(5, 2, 3).lArmMove(-5, 2, 3))
                        .key(cut, Ease.SNAP, p -> p.arms(88, 0, 50, 40, 0).rArmMove(-4, -1, 7).lArmMove(0, -10, 0))
                        .key(cut + 14, p -> p.arms(92, 4, 16, 0, 18).rArmMove(1, -1, 2).lArmMove(0, -10, 0))));
        add(new Clip("transform_knight").fade(0.5f, 10).fullBody()
                .key(0, p -> p.torso(56, 0, 0).head(44, 0, 0).arms(66, 0, 40, 0, 118).rLeg(96, 2, 128).lLeg(108, 2, 130).move(0, -3, 0))
                .key(9, Ease.LINEAR, p -> p.torso(60, 0, 0).head(48, 0, 0).arms(68, 0, 42, 0, 122).rLeg(100, 2, 132).lLeg(112, 2, 134).move(0, 0, 0))
                .key(12, Ease.SNAP, p -> p.torso(-22, 0, 0).head(-22, 0, 0).arms(16, 74, 0, 0, 14).rLeg(-10, 5, 8).lLeg(-2, 5, 20).move(0, 6, 0))
                .key(24, Ease.LINEAR, p -> p.torso(-20, 0, 0).head(-18, 0, 0).arms(12, 66, 0, 0, 18).rLeg(-8, 5, 10).lLeg(2, 5, 24).move(0, 5, 0))
                .key(34, p -> p.torso(-3, -6, 0).head(4, 0, 0).arms(-6, 20, 0, 0, 28).rLeg(3, 2, 10).lLeg(16, 3, 32).move(0, 3.4f, 0))
                .fp(new Clip("transform_knight_fp").fade(0.5f, 8)
                        .key(0, p -> p.arms(90, 0, 50, 0, 60))
                        .key(9, Ease.LINEAR, p -> p.arms(92, 0, 52, 0, 60).rArmMove(0, 1, 0).lArmMove(0, 1, 0))
                        .key(12, Ease.SNAP, p -> p.arms(98, 16, 4, 60, 10).rArmMove(2, 1.4f, 4).lArmMove(-2, 1.4f, 4))
                        .key(26, Ease.LINEAR, p -> p.arms(98, 14, 6, 70, 10).rArmMove(2, 1.4f, 4).lArmMove(-2, 1.4f, 4))));
    }

    private static void malevolent() {
        // Hooked fingers, dragged through people.
        Clip claw = new Clip("mal_claw").fade(0.4f, 5)
                .key(0, p -> p.torso(4, 34, -6).head(-4, 0, 0).rArm(118, 48, 0, 0, 62).lArm(20, 18, 0, 0, 40).rLeg(18, 6, 22).lLeg(-20, 5, 14).move(0, -0.8f, -1))
                .key(2, Ease.IN, p -> p.torso(6, 40, -8).head(-4, 0, 0).rArm(134, 54, 0, 0, 58).lArm(24, 18, 0, 0, 44).rLeg(20, 6, 24).lLeg(-22, 5, 14).move(0, -0.9f, -1.4f))
                .key(3, Ease.SNAP, p -> p.torso(20, -46, 8).head(-10, 0, 0).rArm(72, 0, 48, 20, 18).lArm(-28, 30, 0, 0, 30).rLeg(-34, 5, 26).lLeg(30, 5, 30).move(0, -1.8f, 4))
                .key(5, Ease.OUT, p -> p.torso(24, -58, 10).head(-10, 0, 0).rArm(46, 0, 58, 20, 24).lArm(-34, 32, 0, 0, 30).rLeg(-36, 5, 28).lLeg(32, 5, 32).move(0, -2, 4.2f))
                .key(7, p -> p.torso(8, -10, 0).head(-6, 0, 0).rArm(24, 16, 8, 0, 40).lArm(6, 16, 0, 0, 40).rLeg(-10, 5, 10).lLeg(10, 5, 12).move(0, -0.6f, 1))
                .fp(new Clip("mal_claw_fp").fade(0.4f, 4)
                        .key(0, p -> p.rArm(104, 34, 0, -30, 44).rArmMove(4, 2.4f, 1))
                        .key(2, Ease.IN, p -> p.rArm(110, 40, 0, -40, 44).rArmMove(5, 3.2f, 1))
                        .key(3, Ease.SNAP, p -> p.rArm(94, 0, 44, 40, 14).rArmMove(-2, 0.4f, 8))
                        .key(5, Ease.OUT, p -> p.rArm(80, 0, 62, 50, 20).rArmMove(-5, -3.4f, 6))
                        .key(7, p -> p.rArm(88, 6, 18, 0, 30).rArmMove(1, -1.6f, 2)));
        add(claw);
        add(claw.mirrored("mal_rip"));
        add(new Clip("mal_elbow").fade(0.4f, 5).fullBody()
                .key(0, p -> p.torso(4, 60, 0).head(-4, -30, 0).rArm(82, 10, 30, 0, 118).lArm(30, 14, 0, 0, 70).rLeg(8, 8, 30).lLeg(-14, 6, 22).move(0, -1.4f, -1))
                .key(2, Ease.IN, p -> p.torso(4, 68, 0).head(-4, -34, 0).rArm(84, 10, 34, 0, 122).lArm(32, 14, 0, 0, 74).rLeg(10, 8, 34).lLeg(-16, 6, 24).move(0, -1.6f, -1.4f))
                .key(3, Ease.SNAP, p -> p.torso(16, -72, 4).head(-10, 46, 0).rArm(88, 26, 40, 0, 126).lArm(-20, 26, 0, 0, 60).rLeg(-40, 8, 34).lLeg(34, 6, 26).move(0, -2.2f, 5))
                .key(5, Ease.LINEAR, p -> p.torso(17, -76, 4).head(-10, 48, 0).rArm(88, 26, 40, 0, 126).lArm(-22, 26, 0, 0, 60).rLeg(-42, 8, 36).lLeg(36, 6, 26).move(0, -2.3f, 5.2f))
                .key(8, p -> p.torso(6, -8, 0).head(-4, 0, 0).rArm(20, 14, 6, 0, 40).lArm(6, 14, 0, 0, 40).rLeg(-8, 5, 10).lLeg(10, 5, 12).move(0, -0.6f, 1))
                .fp(new Clip("mal_elbow_fp").fade(0.4f, 4)
                        .key(0, p -> p.rArm(86, 24, 0, 0, 96).rArmMove(4, -1, 0))
                        .key(3, Ease.SNAP, p -> p.rArm(98, 0, 66, 30, 104).rArmMove(-1, 3.4f, 7))
                        .key(5, Ease.LINEAR, p -> p.rArm(98, 0, 72, 30, 104).rArmMove(-2, 3.4f, 7))
                        .key(8, p -> p.rArm(88, 6, 18, 0, 34).rArmMove(1, -1.6f, 2))));
        // Two fingers, straight up, and the ground comes with it.
        add(new Clip("mal_rise").fade(0.5f, 6).fullBody()
                .key(0, p -> p.torso(24, 26, 0).head(-14, 0, 0).rArm(-20, 14, 0, 0, 14).lArm(30, 16, 0, 0, 50).rLeg(-30, 6, 50).lLeg(24, 6, 56).move(0, -3, 0))
                .key(3, Ease.IN, p -> p.torso(28, 32, 0).head(-16, 0, 0).rArm(-34, 14, 0, 0, 12).lArm(34, 16, 0, 0, 54).rLeg(-34, 6, 58).lLeg(28, 6, 62).move(0, -3.6f, 0))
                .key(4, Ease.SNAP, p -> p.torso(-14, -30, 0).head(-8, 0, 0).rArm(158, 4, 0, 0, 2).lArm(-30, 28, 0, 0, 24).rLeg(-8, 5, 4).lLeg(20, 5, 14).move(0, 1.2f, 2))
                .key(7, Ease.LINEAR, p -> p.torso(-17, -34, 0).head(-8, 0, 0).rArm(166, 4, 0, 0, 2).lArm(-34, 28, 0, 0, 24).rLeg(-8, 5, 4).lLeg(22, 5, 16).move(0, 1.3f, 2))
                .key(11, p -> p.torso(-2, -4, 0).head(-4, 0, 0).rArm(30, 14, 0, 0, 30).lArm(4, 14, 0, 0, 30).rLeg(-4, 5, 4).lLeg(6, 5, 6).move(0, 0, 0))
                .fp(new Clip("mal_rise_fp").fade(0.5f, 5)
                        .key(0, p -> p.rArm(50, 8, 10, 0, 10).rArmMove(1, -4, 1))
                        .key(4, Ease.SNAP, p -> p.rArm(128, 0, 16, 60, 4).rArmMove(0, 4.6f, 6))
                        .key(7, Ease.LINEAR, p -> p.rArm(134, 0, 16, 60, 4).rArmMove(0, 5.4f, 6))
                        .key(11, p -> p.rArm(90, 4, 16, 0, 20).rArmMove(1, -0.6f, 2))));
        add(new Clip("mal_axe").fade(0.5f, 8).fullBody()
                .key(0, p -> p.torso(-8, 0, 0).head(-4, 0, 0).arms(40, 26, 0, 0, 30).rLeg(40, 4, 40).lLeg(-6, 4, 10).move(0, 0, 0))
                .key(4, Ease.OUT, p -> p.torso(-24, 8, 0).head(4, 0, 0).arms(-30, 40, 0, 0, 20).rLeg(152, 2, 6).lLeg(-10, 4, 6).move(0, 1.4f, -1))
                .key(5, Ease.SNAP, p -> p.torso(34, -8, 0).head(-18, 0, 0).arms(-50, 34, 0, 0, 24).rLeg(26, 3, 0).lLeg(18, 6, 44).move(0, -2.4f, 4))
                .key(10, Ease.LINEAR, p -> p.torso(36, -8, 0).head(-18, 0, 0).arms(-46, 34, 0, 0, 26).rLeg(24, 3, 2).lLeg(20, 6, 46).move(0, -2.6f, 4))
                .key(18, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(0, 12, 0, 0, 16).rLeg(-2, 5, 2).lLeg(3, 5, 3).move(0, 0, 0))
                .fp(new Clip("mal_axe_fp").fade(0.5f, 6)
                        .key(0, p -> p.rArm(80, 20, 0, 0, 40).rArmMove(3, -2, 0).rLeg(60, 0, 40).rLegMove(1, -6, 2))
                        .key(4, Ease.OUT, p -> p.rArm(60, 30, 0, 0, 40).rArmMove(4, -5, 0).rLeg(142, 0, 4).rLegMove(0, 9, 4))
                        .key(5, Ease.SNAP, p -> p.rArm(60, 34, 0, 0, 40).rArmMove(5, -6, 0).rLeg(66, 0, 0).rLegMove(0, 1, 8))
                        .key(9, Ease.LINEAR, p -> p.rArm(60, 34, 0, 0, 40).rArmMove(5, -6, 0).rLeg(58, 0, 2).rLegMove(0, -1, 8))
                        .key(17, p -> p.rArm(90, 6, 16, 0, 16).rArmMove(1, 0, 2).rLeg(20, 0, 20).rLegMove(0, -10, 0))));

        // Techniques. He barely lifts a hand for these.
        add(new Clip("mal_ready").fade(2, 5).hold()
                .key(0, p -> p.torso(-2, -6, 0).head(-4, 0, 3).rArm(40, 12, 0, 0, 40))
                .key(4, Ease.OUT, p -> p.torso(-4, -14, 0).head(-4, 0, 4).rArm(92, 6, 6, 80, 18))
                .fp(new Clip("mal_ready_fp").fade(2, 5).hold()
                        .key(0, p -> p.rArm(84, 8, 10, 0, 24))
                        .key(4, Ease.OUT, p -> p.rArm(97, 4, 18, 80, 14).rArmMove(1, 1, 3.4f))));
        Clip flick = new Clip("mal_flick").fade(0.2f, 4)
                .key(0, p -> p.torso(0, 14, 0).head(-4, 0, 3).rArm(104, 26, 0, 60, 50))
                .key(1, Ease.SNAP, p -> p.torso(4, -26, 0).head(-6, 0, 3).rArm(90, 0, 30, 90, 2))
                .key(3, Ease.OUT, p -> p.torso(4, -32, 0).head(-6, 0, 3).rArm(82, 0, 44, 90, 6))
                .key(6, p -> p.torso(-4, -14, 0).head(-4, 0, 4).rArm(92, 6, 6, 80, 18))
                .fp(new Clip("mal_flick_fp").fade(0.2f, 4)
                        .key(0, p -> p.rArm(102, 18, 0, 50, 34).rArmMove(3, 2, 1))
                        .key(1, Ease.SNAP, p -> p.rArm(96, 0, 38, 90, 2).rArmMove(-1, 0.6f, 7))
                        .key(3, Ease.OUT, p -> p.rArm(90, 0, 52, 90, 6).rArmMove(-3, -0.8f, 6))
                        .key(6, p -> p.rArm(97, 4, 18, 80, 14).rArmMove(1, 1, 3.4f)));
        add(flick);
        add(new Clip("mal_flick_l").fade(0.2f, 4)
                .key(0, p -> p.torso(2, -34, 0).head(-6, 0, 3).rArm(86, 0, 52, 90, 34))
                .key(1, Ease.SNAP, p -> p.torso(-2, 20, 0).head(-4, 0, 3).rArm(98, 30, 0, 70, 2))
                .key(3, Ease.OUT, p -> p.torso(-2, 26, 0).head(-4, 0, 3).rArm(104, 40, 0, 70, 6))
                .key(6, p -> p.torso(-4, -14, 0).head(-4, 0, 4).rArm(92, 6, 6, 80, 18))
                .fp(new Clip("mal_flick_l_fp").fade(0.2f, 4)
                        .key(0, p -> p.rArm(92, 0, 52, 90, 30).rArmMove(-3, 0, 4))
                        .key(1, Ease.SNAP, p -> p.rArm(99, 12, 2, 80, 2).rArmMove(3, 2.0f, 7))
                        .key(3, Ease.OUT, p -> p.rArm(102, 22, 0, 80, 6).rArmMove(5, 2.8f, 5))
                        .key(6, p -> p.rArm(97, 4, 18, 80, 14).rArmMove(1, 1, 3.4f))));
        add(new Clip("mal_mesh").fade(0.6f, 6)
                .key(0, p -> p.torso(-6, 0, 0).head(-2, 0, 0).arms(130, 34, 0, 30, 70).rLeg(-10, 6, 12).lLeg(12, 6, 12))
                .key(2, Ease.IN, p -> p.torso(-10, 0, 0).head(0, 0, 0).arms(142, 40, 0, 30, 72).rLeg(-10, 6, 14).lLeg(14, 6, 14))
                .key(3, Ease.SNAP, p -> p.torso(14, 0, 0).head(-10, 0, 0).arms(84, 0, 34, 60, 6).rLeg(-24, 6, 22).lLeg(24, 6, 20))
                .key(8, Ease.OUT, p -> p.torso(16, 0, 0).head(-10, 0, 0).arms(66, 0, 48, 60, 12).rLeg(-24, 6, 22).lLeg(24, 6, 20))
                .key(13, p -> p.torso(-4, -14, 0).head(-4, 0, 4).rArm(92, 6, 6, 80, 18).lArm(10, 10, 0, 0, 20).rLeg(-4, 5, 4).lLeg(4, 5, 4))
                .fp(new Clip("mal_mesh_fp").fade(0.6f, 5)
                        .key(0, p -> p.arms(112, 26, 0, 20, 50).rArmMove(3, 3, 0).lArmMove(-3, 3, 0))
                        .key(3, Ease.SNAP, p -> p.arms(94, 0, 40, 60, 6).rArmMove(-1, 0.6f, 7).lArmMove(1, 0.6f, 7))
                        .key(8, Ease.OUT, p -> p.arms(84, 0, 56, 60, 12).rArmMove(-3, -2.6f, 6).lArmMove(3, -2.6f, 6))
                        .key(13, p -> p.rArm(97, 4, 18, 80, 14).rArmMove(1, 1, 3.4f).lArm(60, 14, 10, 0, 50).lArmMove(0, -11, 0))));
        add(new Clip("mal_wide").fade(0.3f, 7)
                .key(0, p -> p.torso(0, 30, 0).head(-4, 0, 0).rArm(96, 50, 0, 40, 40).lArm(10, 14, 0, 0, 30))
                .key(1, Ease.SNAP, p -> p.torso(8, -48, 0).head(-8, 0, 0).rArm(90, 0, 52, 90, 0).lArm(-22, 24, 0, 0, 20))
                .key(5, Ease.OUT, p -> p.torso(8, -58, 0).head(-8, 0, 0).rArm(82, 0, 68, 90, 6).lArm(-26, 24, 0, 0, 20))
                .key(11, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(0, 10, 0, 0, 18))
                .fp(new Clip("mal_wide_fp").fade(0.3f, 6)
                        .key(0, p -> p.rArm(100, 30, 0, 50, 30).rArmMove(5, 1.6f, 1))
                        .key(1, Ease.SNAP, p -> p.rArm(97, 0, 48, 90, 0).rArmMove(-3, 0.8f, 8))
                        .key(5, Ease.OUT, p -> p.rArm(92, 0, 66, 90, 6).rArmMove(-7, -1, 6))
                        .key(11, p -> p.rArm(97, 2, 14, 0, 8).rArmMove(1.2f, 0.6f, 3))));
        float hit = MalevolentAbilities.CLEAVE_HIT;
        add(new Clip("mal_cleave").fade(0.4f, 6)
                .key(0, p -> p.torso(-4, 30, 0).head(-4, 0, 0).rArm(60, 24, 0, 0, 96).lArm(20, 14, 0, 0, 40).rLeg(16, 6, 20).lLeg(-16, 6, 12).move(0, -0.6f, -1))
                .key(hit - 1, Ease.IN, p -> p.torso(-6, 38, 0).head(-4, 0, 0).rArm(58, 28, 0, 0, 106).lArm(24, 14, 0, 0, 44).rLeg(20, 6, 24).lLeg(-18, 6, 14).move(0, -0.8f, -1.6f))
                .key(hit, Ease.SNAP, p -> p.torso(20, -44, 0).head(-10, 0, 0).rArm(94, 0, 14, 0, 0).lArm(-30, 28, 0, 0, 24).rLeg(-38, 5, 28).lLeg(34, 5, 24).move(0, -2, 5))
                .key(hit + 6, Ease.LINEAR, p -> p.torso(21, -46, 0).head(-10, 0, 0).rArm(94, 0, 14, 0, 0).lArm(-32, 28, 0, 0, 24).rLeg(-38, 5, 28).lLeg(34, 5, 24).move(0, -2, 5.2f))
                .key(hit + 12, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(0, 10, 0, 0, 18).rLeg(-3, 5, 2).lLeg(3, 5, 2).move(0, 0, 0))
                .fp(new Clip("mal_cleave_fp").fade(0.4f, 5)
                        .key(0, p -> p.rArm(80, 14, 6, 0, 80).rArmMove(2, -1, -1))
                        .key(hit - 1, Ease.IN, p -> p.rArm(78, 16, 4, 0, 90).rArmMove(2.6f, -1, -2.6f))
                        .key(hit, Ease.SNAP, p -> p.rArm(101, 0, 20, 0, 0).rArmMove(-0.6f, 2.2f, 11))
                        .key(hit + 6, Ease.LINEAR, p -> p.rArm(101, 0, 21, 0, 0).rArmMove(-0.8f, 2.2f, 11))
                        .key(hit + 12, p -> p.rArm(97, 2, 14, 0, 8).rArmMove(1.2f, 0.6f, 3))));
        add(new Clip("mal_web").fade(0.4f, 8).fullBody()
                .key(0, p -> p.torso(-8, 16, 0).head(-2, 0, 0).rArm(150, 14, 0, 0, 40).lArm(20, 20, 0, 0, 30).rLeg(-4, 6, 6).lLeg(6, 6, 6).move(0, 0.6f, 0))
                .key(hit - 1, Ease.IN, p -> p.torso(-14, 20, 0).head(0, 0, 0).rArm(166, 14, 0, 0, 36).lArm(24, 20, 0, 0, 30).rLeg(-6, 6, 8).lLeg(8, 6, 8).move(0, 1, 0))
                .key(hit, Ease.SNAP, p -> p.torso(58, -18, 0).head(-34, 0, 0).rArm(74, 2, 4, 0, 0).lArm(-48, 34, 0, 0, 20).rLeg(-64, 10, 96).lLeg(30, 8, 86).move(0, -6.6f, 1))
                .key(hit + 8, Ease.LINEAR, p -> p.torso(59, -18, 0).head(-34, 0, 0).rArm(74, 2, 4, 0, 0).lArm(-50, 34, 0, 0, 20).rLeg(-64, 10, 98).lLeg(30, 8, 88).move(0, -6.8f, 1))
                .key(hit + 17, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(0, 10, 0, 0, 18).rLeg(-3, 5, 2).lLeg(3, 5, 2).move(0, 0, 0))
                .fp(new Clip("mal_web_fp").fade(0.4f, 6)
                        .key(0, p -> p.rArm(130, 6, 10, 0, 30).rArmMove(1, 5, 1))
                        .key(hit, Ease.SNAP, p -> p.rArm(76, 0, 20, 0, 0).rArmMove(-1, -0.6f, 9))
                        .key(hit + 8, Ease.LINEAR, p -> p.rArm(75, 0, 20, 0, 0).rArmMove(-1, -0.8f, 9))
                        .key(hit + 15, p -> p.rArm(97, 2, 14, 0, 8).rArmMove(1.2f, 0.6f, 3))));
        float cut = MalevolentAbilities.WORLD_FIRE;
        add(new Clip("world_slash").fade(2, 10).fullBody()
                .key(0, p -> p.torso(0, 0, 0).head(4, 0, 0).arms(40, 6, 14, 0, 70).rLeg(-4, 6, 4).lLeg(5, 6, 5))
                .key(9, Ease.OUT, p -> p.torso(4, 0, 0).head(10, 0, 0).arms(84, 0, 34, 30, 60).rLeg(-6, 7, 8).lLeg(8, 7, 9).move(0, -0.5f, 0))
                .key(cut - 7, Ease.LINEAR, p -> p.torso(8, 0, 0).head(8, 0, 0).arms(88, 0, 36, 30, 62).rLeg(-10, 8, 16).lLeg(12, 8, 18).move(0, -1.2f, 0))
                .key(cut - 1, Ease.IN, p -> p.torso(-4, 40, 0).head(-2, 0, 0).rArm(108, 56, 0, 60, 48).lArm(92, 6, 20, 0, 8).rLeg(14, 8, 26).lLeg(-16, 8, 18).move(0, -1.6f, -1.4f))
                .key(cut, Ease.SNAP, p -> p.torso(14, -62, 0).head(-10, 0, 0).rArm(92, 0, 60, 90, 0).lArm(-34, 34, 0, 0, 16).rLeg(-44, 8, 34).lLeg(40, 8, 26).move(0, -2.8f, 5))
                .key(cut + 9, Ease.LINEAR, p -> p.torso(16, -68, 0).head(-10, 0, 0).rArm(88, 0, 70, 90, 2).lArm(-38, 34, 0, 0, 16).rLeg(-46, 8, 36).lLeg(42, 8, 28).move(0, -3, 5.2f))
                .key(cut + 20, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(0, 10, 0, 0, 18).rLeg(-3, 5, 2).lLeg(3, 5, 2).move(0, 0, 0))
                .fp(new Clip("world_slash_fp").fade(2, 8)
                        .key(0, p -> p.arms(80, 8, 14, 0, 50))
                        .key(9, Ease.OUT, p -> p.arms(96, 0, 40, 50, 30).rArmMove(-0.4f, 1.0f, 4).lArmMove(0.4f, 1.0f, 4))
                        .key(cut - 7, Ease.LINEAR, p -> p.arms(97, 0, 42, 50, 30).rArmMove(-0.8f, 1.1f, 4).lArmMove(0.8f, 1.1f, 4))
                        .key(cut - 1, Ease.IN, p -> p.rArm(100, 34, 0, 60, 30).rArmMove(6, 2, 1).lArm(94, 0, 26, 0, 8).lArmMove(0, 0, 5))
                        .key(cut, Ease.SNAP, p -> p.rArm(98, 0, 56, 90, 0).rArmMove(-4, 1, 9).lArm(60, 14, 10, 0, 50).lArmMove(0, -11, 0))
                        .key(cut + 9, Ease.LINEAR, p -> p.rArm(94, 0, 70, 90, 4).rArmMove(-8, -0.6f, 7).lArm(60, 14, 10, 0, 50).lArmMove(0, -11, 0))
                        .key(cut + 18, p -> p.rArm(97, 2, 14, 0, 8).rArmMove(1.2f, 0.6f, 3).lArm(60, 14, 10, 0, 50).lArmMove(0, -11, 0))));
        float full = MalevolentAbilities.FUGA_FULL;
        // Side on to the target, bow arm locked out and the string hand drawn back to the corner of the jaw.
        add(new Clip("fuga_draw").fade(2, 3).hold()
                .key(0, p -> p.torso(4, -10, 0).head(2, 0, 0).arms(70, 0, 24, 0, 40).rLeg(-4, 6, 4).lLeg(6, 6, 6))
                .key(5, Ease.OUT, p -> p.torso(-1, -52, 0).head(-2, 0, 0).lArm(96, 0, -20, 0, 0).rArm(106, 22, 47, 52, 12).rLeg(-16, 10, 10).lLeg(16, 8, 14).move(0, -0.8f, 0))
                .key(9, Ease.IN_OUT, p -> p.torso(-2, -60, 0).head(-2, 0, 0).lArm(96, 0, -28, 0, 0).rArm(106, 18, 38, 56, 30).rLeg(-22, 12, 14).lLeg(20, 8, 18).move(0, -1.2f, 0))
                .key(full, Ease.IN_OUT, p -> p.torso(-3, -62, 0).head(-2, 0, -3).lArm(96, 0, -30, 0, 0).rArm(102, 0, -25, 79, 105).rLeg(-26, 12, 18).lLeg(24, 8, 20).move(0, -1.5f, -0.4f))
                .fp(new Clip("fuga_draw_fp").fade(2, 3).hold()
                        .key(0, p -> p.arms(86, 6, 20, 0, 34))
                        .key(5, Ease.OUT, p -> p.lArm(102, 0, 32, 0, 14).lArmMove(0, -2.6f, 8).rArm(88, 6, 30, 30, 20).rArmMove(1, 0, 2))
                        .key(full, Ease.IN_OUT, p -> p.lArm(112, 0, 32, 0, 0).lArmMove(0, -2, 9).rArm(89, 41, 1, 31, 33).rArmMove(3, 0, -3))));
        add(new Clip("fuga_loose").fade(0.2f, 9)
                .key(0, p -> p.torso(-3, -62, 0).head(-2, 0, -3).lArm(96, 0, -30, 0, 0).rArm(102, 0, -25, 79, 105).rLeg(-26, 12, 18).lLeg(24, 8, 20).move(0, -1.5f, -0.4f))
                .key(1, Ease.SNAP, p -> p.torso(-7, -70, 0).head(-2, 0, 0).lArm(101, 0, -39, 0, 0).rArm(107, 0, -64, 83, 60).rLeg(-28, 12, 22).lLeg(28, 8, 22).move(0, -1.8f, -1.2f))
                .key(7, Ease.LINEAR, p -> p.torso(-6, -68, 0).head(-2, 0, 0).lArm(97, 0, -37, 0, 0).rArm(104, 0, -68, 83, 54).rLeg(-28, 12, 22).lLeg(28, 8, 22).move(0, -1.7f, -1))
                .key(15, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(0, 10, 0, 0, 18).rLeg(-3, 5, 2).lLeg(3, 5, 2).move(0, 0, 0))
                .fp(new Clip("fuga_loose_fp").fade(0.2f, 7)
                        .key(0, p -> p.lArm(112, 0, 32, 0, 0).lArmMove(0, -2, 9).rArm(89, 41, 1, 31, 33).rArmMove(3, 0, -3))
                        .key(1, Ease.SNAP, p -> p.lArm(119, 0, 31, 0, 0).lArmMove(-0.6f, -1.1f, 7).rArm(92, 52, 0, 31, 20).rArmMove(6, 0, -4))
                        .key(6, Ease.LINEAR, p -> p.lArm(114, 0, 32, 0, 0).lArmMove(-0.2f, -1.9f, 8.4f).rArm(90, 50, 0, 31, 24).rArmMove(7, -2, -4))
                        .key(13, p -> p.rArm(97, 2, 14, 0, 8).rArmMove(1.2f, 0.6f, 3).lArm(60, 14, 10, 0, 50).lArmMove(0, -11, 0))));
        add(new Clip("mal_reverse").fade(3, 6).hold()
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).rArm(40, 8, 20, 0, 90))
                .key(6, Ease.OUT, p -> p.torso(6, 0, 0).head(10, 0, 0).rArm(66, 2, 44, 0, 104).lArm(0, 14, 0, 0, 20))
                .fp(new Clip("mal_reverse_fp").fade(3, 6).hold()
                        .key(0, p -> p.rArm(80, 8, 20, 0, 40))
                        .key(6, Ease.OUT, p -> p.rArm(94, 0, 44, 120, 58).rArmMove(-1.6f, 1.6f, 1))));
        float shrine = MalevolentAbilities.SHRINE_OPEN;
        add(new Clip("malevolent_shrine").fade(2, 12)
                .key(0, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(20, 8, 6, 0, 50).rLeg(-3, 6, 3).lLeg(4, 6, 4))
                .key(8, Ease.OUT, p -> p.torso(4, 0, 0).head(12, 0, 0).arms(72, 0, 39, 0, 78).rLeg(-3, 7, 3).lLeg(4, 7, 4))
                .key(shrine - 6, Ease.LINEAR, p -> p.torso(5, 0, 0).head(10, 0, 0).arms(75, 0, 40, 0, 80).rLeg(-3, 7, 3).lLeg(4, 7, 4))
                .key(shrine, Ease.SNAP, p -> p.torso(-8, 0, 0).head(-10, 0, 0).arms(80, 0, 40, 0, 74).rLeg(-5, 9, 4).lLeg(6, 9, 5))
                .key(shrine + 24, Ease.LINEAR, p -> p.torso(-9, 0, 0).head(-12, 0, 0).arms(80, 0, 40, 0, 74).rLeg(-5, 9, 4).lLeg(6, 9, 5))
                .fp(new Clip("malevolent_shrine_fp").fade(2, 8)
                        .key(0, p -> p.arms(70, 8, 12, 0, 60))
                        .key(9, Ease.OUT, p -> p.arms(92, 0, 42, 0, 46).rArmMove(-0.4f, 1.4f, 2).lArmMove(0.4f, 1.4f, 2))
                        .key(shrine + 20, Ease.LINEAR, p -> p.arms(93, 0, 42, 0, 46).rArmMove(-0.4f, 1.6f, 2).lArmMove(0.4f, 1.6f, 2))));
        add(new Clip("mal_leap").fade(0.2f, 6)
                .key(0, p -> p.torso(34, 0, 0).head(-20, 0, 0).arms(-60, 16, 0, 0, 20).rLeg(-10, 5, 50).lLeg(20, 5, 60))
                .key(3, Ease.OUT, p -> p.torso(10, 0, 0).head(-10, 0, 0).arms(-46, 26, 0, 0, 18).rLeg(50, 5, 90).lLeg(-26, 5, 30))
                .fp(new Clip("mal_leap_fp").fade(0.2f, 6)
                        .key(0, p -> p.rArm(80, 10, 14, 0, 30).rArmMove(2, -4, -1))
                        .key(6, p -> p.rArm(94, 4, 14, 0, 12).rArmMove(1.4f, -0.6f, 2))));
        add(new Clip("mal_land").fade(0.2f, 9).fullBody()
                .key(0, p -> p.torso(44, 10, 0).head(-24, 0, 0).rArm(40, 14, 0, 0, 10).lArm(-60, 36, 0, 0, 20).rLeg(-70, 12, 104).lLeg(24, 10, 88).move(0, -6.4f, 0))
                .key(5, Ease.LINEAR, p -> p.torso(42, 10, 0).head(-26, 0, 0).rArm(38, 14, 0, 0, 12).lArm(-56, 36, 0, 0, 20).rLeg(-68, 12, 102).lLeg(24, 10, 86).move(0, -6.2f, 0))
                .key(12, p -> p.torso(0, 0, 0).head(0, 0, 0).arms(0, 10, 0, 0, 18).rLeg(-3, 5, 2).lLeg(3, 5, 2).move(0, 0, 0))
                .fp(new Clip("mal_land_fp").fade(0.2f, 6)
                        .key(0, p -> p.rArm(70, 4, 14, 0, 10).rArmMove(1, -4, 4))
                        .key(9, p -> p.rArm(97, 2, 14, 0, 8).rArmMove(1.2f, 0.6f, 3))));
        // Both hands down over his face, and it isn't the same face underneath.
        add(new Clip("transform_malevolent").fade(0.5f, 10)
                .key(0, p -> p.torso(18, 0, 0).head(26, 0, 0).arms(118, 0, 36, 0, 104).rLeg(-4, 6, 14).lLeg(8, 6, 16).move(0, -0.8f, 0))
                .key(9, Ease.LINEAR, p -> p.torso(24, 0, 0).head(30, 0, 0).arms(120, 0, 37, 0, 108).rLeg(-6, 6, 20).lLeg(10, 6, 22).move(0, -1.2f, 0))
                .key(13, Ease.SNAP, p -> p.torso(-24, 0, 0).head(-26, 0, 0).arms(30, 62, 0, 0, 30).rLeg(-8, 10, 4).lLeg(8, 10, 6).move(0, 0.2f, 0))
                .key(24, Ease.LINEAR, p -> p.torso(-26, 0, 0).head(-30, 0, 0).arms(26, 66, 0, 0, 30).rLeg(-8, 10, 4).lLeg(8, 10, 6).move(0, 0.2f, 0))
                .key(33, p -> p.torso(-4, -6, 0).head(-6, 0, 5).arms(0, 12, 0, 0, 18).rLeg(-4, 6, 2).lLeg(5, 6, 4).move(0, 0, 0))
                .fp(new Clip("transform_malevolent_fp").fade(0.5f, 8)
                        .key(0, p -> p.arms(112, 0, 40, 100, 40).rArmMove(-1, 4, 0).lArmMove(1, 4, 0))
                        .key(9, Ease.LINEAR, p -> p.arms(113, 0, 40, 100, 40).rArmMove(-1, 4.6f, 0).lArmMove(1, 4.6f, 0))
                        .key(13, Ease.SNAP, p -> p.arms(92, 16, 6, 160, 26).rArmMove(2, 0, 3).lArmMove(-2, 0, 3))
                        .key(26, Ease.LINEAR, p -> p.arms(93, 16, 6, 170, 26).rArmMove(2, 0.4f, 3).lArmMove(-2, 0.4f, 3))));
    }

    private static void overdrive() {
        Clip jab = new Clip("od_jab").fade(0.2f, 3)
                .key(0, p -> p.torso(14, 24, 0).head(-8, 0, 0).lArm(66, 6, 12, 0, 96).rArm(64, 8, 12, 0, 104).rLeg(-26, 4, 26).lLeg(28, 4, 34).move(0, -1.2f, 0))
                .key(1, Ease.SNAP, p -> p.torso(20, -36, 0).head(-10, 0, 0).lArm(92, 0, 12, 60, 0).rArm(52, 14, 14, 0, 118).rLeg(-32, 4, 22).lLeg(34, 4, 34).move(0, -1.5f, 4))
                .key(2, Ease.LINEAR, p -> p.torso(20, -37, 0).head(-10, 0, 0).lArm(92, 0, 13, 60, 2).rArm(52, 14, 14, 0, 118).rLeg(-32, 4, 22).lLeg(34, 4, 34).move(0, -1.5f, 4))
                .key(4, p -> p.torso(14, 0, 0).head(-8, 0, 0).arms(62, 8, 12, 0, 98).rLeg(-20, 4, 22).lLeg(24, 4, 30).move(0, -1, 1))
                .fp(new Clip("od_jab_fp").fade(0.2f, 3)
                        .key(0, p -> p.lArm(80, 6, 18, 0, 64).lArmMove(0, 0, 0).rArm(80, 8, 16, 0, 60).rArmMove(0.6f, -0.6f, 0))
                        .key(1, Ease.SNAP, p -> p.lArm(99, 0, 23, 50, 0).lArmMove(1.4f, 1.2f, 10).rArm(76, 12, 14, 0, 70).rArmMove(1.4f, -1.4f, -1.4f))
                        .key(2, Ease.LINEAR, p -> p.lArm(99, 0, 23, 50, 0).lArmMove(1.4f, 1.2f, 10).rArm(76, 12, 14, 0, 70).rArmMove(1.4f, -1.4f, -1.4f))
                        .key(4, p -> p.arms(82, 8, 16, 0, 58).rArmMove(1, -0.8f, 0.5f).lArmMove(-0.5f, -2, 0)));
        add(jab);
        add(jab.mirrored("od_cross"));
        Clip hook = new Clip("od_hook").fade(0.2f, 3)
                .key(0, p -> p.torso(14, -34, 0).head(-8, 0, 0).rArm(76, 46, 0, 0, 80).lArm(66, 8, 14, 0, 104).rLeg(-24, 5, 26).lLeg(28, 5, 34).move(0, -1.4f, 1))
                .key(1, Ease.SNAP, p -> p.torso(18, 48, -4).head(-10, 0, 0).rArm(90, 6, 44, 0, 74).lArm(56, 14, 12, 0, 116).rLeg(-34, 5, 20).lLeg(32, 5, 36).move(0, -1.6f, 3.4f))
                .key(2, Ease.LINEAR, p -> p.torso(18, 52, -4).head(-10, 0, 0).rArm(90, 4, 50, 0, 76).lArm(56, 14, 12, 0, 116).rLeg(-34, 5, 20).lLeg(32, 5, 36).move(0, -1.6f, 3.4f))
                .key(4, p -> p.torso(14, 8, 0).head(-8, 0, 0).arms(62, 8, 12, 0, 98).rLeg(-20, 4, 22).lLeg(24, 4, 30).move(0, -1, 1))
                .fp(new Clip("od_hook_fp").fade(0.2f, 3)
                        .key(0, p -> p.rArm(84, 34, 0, 0, 60).rArmMove(3, 0, 2).lArm(78, 8, 16, 0, 64).lArmMove(0, -2, 0))
                        .key(1, Ease.SNAP, p -> p.rArm(96, 0, 58, 40, 50).rArmMove(-1, 1.4f, 7).lArm(74, 14, 14, 0, 72).lArmMove(-1, -3, -1))
                        .key(2, Ease.LINEAR, p -> p.rArm(96, 0, 64, 40, 52).rArmMove(-1.6f, 1.4f, 7).lArm(74, 14, 14, 0, 72).lArmMove(-1, -3, -1))
                        .key(4, p -> p.arms(82, 8, 16, 0, 58).rArmMove(1, -0.8f, 0.5f).lArmMove(-0.5f, -2, 0)));
        add(hook);
        add(hook.mirrored("od_elbow"));
        add(new Clip("od_knee").fade(0.3f, 4).fullBody()
                .key(0, p -> p.torso(20, 10, 0).head(-10, 0, 0).arms(96, 4, 20, 0, 40).rLeg(-30, 4, 60).lLeg(16, 4, 30).move(0, -1.4f, 0))
                .key(2, Ease.SNAP, p -> p.torso(-14, -18, 0).head(-4, 0, 0).arms(46, 12, 20, 0, 84).rLeg(104, 0, 118).lLeg(-22, 3, 6).move(0, 1.6f, 5))
                .key(3, Ease.LINEAR, p -> p.torso(-15, -18, 0).head(-4, 0, 0).arms(44, 12, 20, 0, 86).rLeg(108, 0, 120).lLeg(-22, 3, 6).move(0, 1.7f, 5))
                .key(6, p -> p.torso(12, 0, 0).head(-8, 0, 0).arms(60, 8, 12, 0, 96).rLeg(-10, 4, 24).lLeg(18, 4, 26).move(0, -0.8f, 1))
                .fp(new Clip("od_knee_fp").fade(0.3f, 4)
                        .key(0, p -> p.arms(104, 0, 26, 0, 10).rArmMove(-0.5f, 0.6f, 5).lArmMove(0.5f, 0.6f, 5))
                        .key(2, Ease.SNAP, p -> p.arms(72, 6, 24, 0, 66).rArmMove(0, -1.6f, 0).lArmMove(0, -1.6f, 0).rLeg(102, 0, 96).rLegMove(1, 5.4f, 5))
                        .key(3, Ease.LINEAR, p -> p.arms(72, 6, 24, 0, 66).rArmMove(0, -1.6f, 0).lArmMove(0, -1.6f, 0).rLeg(104, 0, 98).rLegMove(1, 5.6f, 5))
                        .key(6, p -> p.arms(82, 8, 16, 0, 56).rArmMove(1, -0.6f, 0.6f).lArmMove(-0.5f, -3, 0).rLeg(40, 0, 60).rLegMove(0, -8, 0))));
        // A dozen punches in the space of two; the eye gets four of them.
        Clip flurry = new Clip("od_flurry").fade(0.2f, 4), flurryFp = new Clip("od_flurry_fp").fade(0.2f, 4);
        for (int i = 0; i < 7; i++) {
            float side = i % 2 == 0 ? 1 : -1, high = (i * 37 % 23) - 11;
            flurry.key(i, Ease.LINEAR, p -> p.torso(22, 34 * side, 0).head(-10, 0, 0).rArm(side > 0 ? 92 + high : 58, 4, 12, 40, side > 0 ? 0 : 118).lArm(side < 0 ? 92 + high : 58, 4, 12, 40, side < 0 ? 0 : 118)
                    .rLeg(-32, 5, 24).lLeg(36, 5, 38).move(0, -1.8f, 4));
            flurryFp.key(i, Ease.LINEAR, p -> p.rArm(side > 0 ? 98 + high * 0.6f : 76, 2, 22, 40, side > 0 ? 0 : 70).rArmMove(0, side > 0 ? 1.2f : -1.4f, side > 0 ? 10 : -1)
                    .lArm(side < 0 ? 98 + high * 0.6f : 76, 2, 22, 40, side < 0 ? 0 : 70).lArmMove(0, side < 0 ? 1.2f : -1.4f, side < 0 ? 10 : -1));
        }
        add(flurry.fp(flurryFp));
        add(new Clip("od_uppercut").fade(0.4f, 5)
                .key(0, p -> p.torso(30, -34, 6).head(-16, 0, 0).rArm(-20, 20, 0, 0, 84).lArm(70, 8, 14, 0, 100).rLeg(-10, 5, 62).lLeg(44, 5, 78).move(0, -3.8f, 0))
                .key(2, Ease.SNAP, p -> p.torso(-14, 44, -6).head(-14, 0, 0).rArm(158, 0, 12, 0, 18).lArm(10, 24, 0, 0, 100).rLeg(-26, 4, 6).lLeg(26, 4, 40).move(0, 3, 4))
                .key(5, Ease.LINEAR, p -> p.torso(-17, 50, -7).head(-16, 0, 0).rArm(166, 0, 14, 0, 14).lArm(6, 26, 0, 0, 102).rLeg(-28, 4, 6).lLeg(22, 4, 36).move(0, 3.4f, 4))
                .key(9, p -> p.torso(10, 4, 0).head(-6, 0, 0).arms(56, 8, 12, 0, 92).rLeg(-12, 4, 18).lLeg(18, 4, 24).move(0, -0.6f, 1))
                .fp(new Clip("od_uppercut_fp").fade(0.4f, 5)
                        .key(0, p -> p.rArm(50, 16, 6, 0, 70).rArmMove(0, -5, 0).lArm(80, 8, 18, 0, 60).lArmMove(0, -1, 0))
                        .key(2, Ease.SNAP, p -> p.rArm(122, 0, 22, 30, 18).rArmMove(-2.4f, 4.4f, 5).lArm(62, 18, 8, 0, 80).lArmMove(0, -5, -1))
                        .key(5, Ease.LINEAR, p -> p.rArm(128, 0, 22, 30, 18).rArmMove(-2.4f, 5.4f, 4).lArm(60, 18, 8, 0, 80).lArmMove(0, -6, -1))
                        .key(9, p -> p.arms(82, 8, 16, 0, 56).rArmMove(1, -0.6f, 0.6f).lArmMove(-0.5f, -3, 0))));
        // Gone and back again inside the wind-up: the shoulder arrives before the fist does.
        add(new Clip("od_finale").fade(0.4f, 8).fullBody()
                .key(0, p -> p.torso(26, -40, 0).head(-14, 0, 0).rArm(-30, 26, 0, 0, 90).lArm(76, 4, 20, 0, 70).rLeg(-44, 5, 50).lLeg(48, 5, 80).root(6, 0, 0).move(0, -3.4f, -5))
                .key(2.6f, Ease.OUT, p -> p.torso(30, -62, 0).head(-16, 0, 0).rArm(-48, 28, 0, 0, 84).lArm(82, 2, 24, 0, 60).rLeg(-50, 5, 52).lLeg(54, 5, 88).root(8, 0, 0).move(0, -4, -7))
                .key(4, Ease.SNAP, p -> p.torso(24, 56, -6).head(-14, 0, 0).rArm(96, 0, 14, 60, 0).lArm(-36, 26, 0, 0, 80).rLeg(-54, 4, 6).lLeg(58, 4, 74).root(12, 0, 0).move(0, -2.6f, 9))
                .key(8, Ease.LINEAR, p -> p.torso(26, 62, -7).head(-15, 0, 0).rArm(94, 0, 18, 60, 2).lArm(-40, 26, 0, 0, 80).rLeg(-56, 4, 6).lLeg(60, 4, 76).root(12, 0, 0).move(0, -2.8f, 10))
                .key(15, p -> p.torso(8, 6, 0).head(-6, 0, 0).arms(40, 8, 10, 0, 80).rLeg(-12, 4, 16).lLeg(16, 4, 24).root(0, 0, 0).move(0, -0.6f, 0))
                .fp(new Clip("od_finale_fp").fade(0.4f, 6)
                        .key(0, p -> p.rArm(52, 26, 0, 0, 80).rArmMove(2, -4, -3).lArm(94, 0, 30, 30, 36).lArmMove(0, 0, 3))
                        .key(2.6f, Ease.OUT, p -> p.rArm(42, 32, 0, 0, 88).rArmMove(3, -6, -5).lArm(98, 0, 32, 30, 30).lArmMove(0, 0.4f, 4))
                        .key(4, Ease.SNAP, p -> p.rArm(100, 0, 24, 60, 0).rArmMove(-2.4f, 1.8f, 13).lArm(56, 24, 0, 0, 90).lArmMove(0, -8, -3))
                        .key(8, Ease.LINEAR, p -> p.rArm(100, 0, 25, 60, 0).rArmMove(-2.6f, 1.8f, 13.6f).lArm(56, 24, 0, 0, 90).lArmMove(0, -9, -3))
                        .key(15, p -> p.arms(82, 8, 16, 0, 50).rArmMove(1, -0.6f, 1).lArmMove(-0.5f, -7, 0))));

        // Lightning held behind the ear like a javelin, then thrown like one.
        add(new Clip("od_charge").fade(1.2f, 4).hold()
                .key(0, p -> p.torso(4, -10, 0).head(0, 0, 0).rArm(60, 20, 0, 0, 90).lArm(40, 10, 8, 0, 60))
                .key(5, Ease.BACK, p -> p.torso(-6, -50, 4).head(2, 0, 0).rArm(103, 2, -31, 4, 23).lArm(88, 2, 6, 0, 6))
                .fp(new Clip("od_charge_fp").fade(1.2f, 4).hold()
                        .key(0, p -> p.rArm(80, 14, 8, 0, 50))
                        .key(5, Ease.BACK, p -> p.rArm(104, 22, 0, -30, 54).rArmMove(3, 1.6f, 1).lArm(92, 0, 20, 20, 10).lArmMove(0, -1.6f, 4))));
        add(new Clip("od_throw").fade(0.3f, 7)
                .key(0, p -> p.torso(-10, -58, 5).head(2, 0, 0).rArm(97, 0, -20, 5, 20).lArm(88, 2, 6, 0, 6).rLeg(-14, 6, 24).lLeg(22, 6, 30).move(0, -1, -2))
                .key(1.4f, Ease.SNAP, p -> p.torso(26, 50, -8).head(-14, 0, 0).rArm(98, 0, 12, 0, 0).lArm(-24, 24, 0, 0, 60).rLeg(-40, 4, 10).lLeg(38, 4, 44).move(0, -2, 6))
                .key(6, Ease.LINEAR, p -> p.torso(32, 60, -9).head(-16, 0, 0).rArm(70, 0, 28, 0, 4).lArm(-30, 26, 0, 0, 62).rLeg(-42, 4, 12).lLeg(40, 4, 46).move(0, -2.2f, 6.4f))
                .key(13, p -> p.torso(8, 6, 0).head(-6, 0, 0).arms(20, 10, 4, 0, 60).rLeg(-10, 4, 14).lLeg(14, 4, 20).move(0, -0.4f, 0.4f))
                .fp(new Clip("od_throw_fp").fade(0.3f, 6)
                        .key(0, p -> p.rArm(114, 24, 0, 0, 54).rArmMove(3, 2.4f, -1))
                        .key(1.4f, Ease.SNAP, p -> p.rArm(102, 0, 24, 40, 0).rArmMove(-1.4f, 1.4f, 11).lArm(50, 26, 6, 0, 80).lArmMove(0, -6, -2))
                        .key(6, Ease.LINEAR, p -> p.rArm(94, 0, 30, 40, 2).rArmMove(-2, 0, 11).lArm(50, 26, 6, 0, 80).lArmMove(0, -8, -2))
                        .key(13, p -> p.rArm(92, 4, 14, 0, 16).rArmMove(1.2f, 0, 3))));
        add(new Clip("od_phase").fade(1, 3).hold()
                .key(0, p -> p.torso(4, 0, 0).head(0, 0, 0).arms(10, 10, 0, 0, 30))
                .key(3, Ease.OUT, p -> p.torso(14, 0, 0).head(-8, 0, 0).arms(96, 4, 6, 0, 18))
                .fp(new Clip("od_phase_fp").fade(1, 3).hold()
                        .key(0, p -> p.arms(80, 10, 10, 0, 40))
                        .key(3, Ease.OUT, p -> p.arms(98, 0, 12, -60, 10).rArmMove(-0.5f, 1, 6).lArmMove(0.5f, 1, 6))));
        // A sprinter's start; what happens after tick 4 is nobody's business but his.
        add(new Clip("od_blitz").fade(0.5f, 6).fullBody()
                .key(0, p -> p.torso(10, 0, 0).head(0, 0, 0).arms(20, 10, 0, 0, 60).rLeg(-10, 4, 20).lLeg(14, 4, 24).root(0, 0, 0).move(0, -0.6f, 0))
                .key(4, Ease.OUT, p -> p.torso(46, 0, 0).head(-38, 0, 0).rArm(58, 6, 6, 0, 0).lArm(-46, 14, 0, 0, 30).rLeg(-34, 4, 74).lLeg(80, 4, 112).root(8, 0, 0).move(0, -6, 2))
                .key(30, Ease.LINEAR, p -> p.torso(46, 0, 0).head(-38, 0, 0).rArm(58, 6, 6, 0, 0).lArm(-46, 14, 0, 0, 30).rLeg(-34, 4, 74).lLeg(80, 4, 112).root(8, 0, 0).move(0, -6, 2))
                .fp(new Clip("od_blitz_fp").fade(0.5f, 5)
                        .key(0, p -> p.arms(76, 10, 14, 0, 50))
                        .key(4, Ease.OUT, p -> p.rArm(104, 0, 18, 30, 6).rArmMove(-0.5f, 1, 8).lArm(56, 26, 0, 0, 80).lArmMove(-1, -4, -3))
                        .key(30, Ease.LINEAR, p -> p.rArm(104, 0, 18, 30, 6).rArmMove(-0.5f, 1, 8).lArm(56, 26, 0, 0, 80).lArmMove(-1, -4, -3))));
        // One hand up, as if to a clock. The click is on ZERO_WINDUP.
        float zero = dev.ascendant.hero.overdrive.OverdriveAbilities.ZERO_WINDUP;
        add(new Clip("od_zero").fade(1, 8)
                .key(0, p -> p.torso(6, 0, 0).head(8, 0, 0).rArm(40, 10, 20, 0, 110).lArm(-10, 14, 0, 0, 40).rLeg(-4, 4, 6).lLeg(8, 4, 12).move(0, -0.4f, 0))
                .key(zero - 1.6f, Ease.OUT, p -> p.torso(-8, -16, 0).head(-6, 0, 0).rArm(126, 10, 6, 0, 84).lArm(-24, 20, 0, 0, 50).rLeg(-8, 5, 4).lLeg(10, 5, 14).move(0, 0.2f, 0))
                .key(zero, Ease.SNAP, p -> p.torso(4, 14, 0).head(0, 0, 0).rArm(94, 0, 12, 0, 0).lArm(-28, 24, 0, 0, 56).rLeg(-14, 6, 6).lLeg(18, 6, 24).move(0, -1.2f, 1.5f))
                .key(zero + 8, Ease.LINEAR, p -> p.torso(4, 16, 0).head(0, 0, 0).rArm(94, 0, 14, 0, 2).lArm(-28, 24, 0, 0, 56).rLeg(-14, 6, 6).lLeg(18, 6, 24).move(0, -1.2f, 1.6f))
                .fp(new Clip("od_zero_fp").fade(1, 6)
                        .key(0, p -> p.rArm(74, 8, 24, 0, 80).rArmMove(0, -3, 0))
                        .key(zero - 1.6f, Ease.OUT, p -> p.rArm(108, 0, 26, -80, 50).rArmMove(-1, 2, 2))
                        .key(zero, Ease.SNAP, p -> p.rArm(98, 0, 22, -90, 0).rArmMove(-2, 1.2f, 9))
                        .key(zero + 8, Ease.LINEAR, p -> p.rArm(98, 0, 22, -90, 1).rArmMove(-2, 1.2f, 9.2f))));
        // Skids to a stop from somewhere else, straightens, flicks the static off one hand.
        add(new Clip("transform_overdrive").fade(0.5f, 9)
                .key(0, p -> p.torso(-22, 40, 0).head(4, -20, 0).rArm(-30, 50, 0, 0, 20).lArm(60, 34, 0, 0, 40).rLeg(70, 6, 30).lLeg(-26, 6, 96).move(0, -5, -4))
                .key(7, Ease.OUT, p -> p.torso(-14, 26, 0).head(4, -12, 0).rArm(-20, 44, 0, 0, 30).lArm(50, 30, 0, 0, 50).rLeg(60, 6, 34).lLeg(-20, 6, 84).move(0, -4.2f, -2))
                .key(13, Ease.BACK, p -> p.torso(4, 0, 0).head(0, 0, 0).rArm(96, 26, 0, 0, 96).lArm(-10, 14, 0, 0, 40).rLeg(-8, 4, 8).lLeg(12, 4, 16).move(0, 0, 0))
                .key(18, Ease.SNAP, p -> p.torso(6, 10, 0).head(-2, 0, 0).rArm(24, 44, 0, 0, 10).lArm(-10, 14, 0, 0, 40).rLeg(-10, 4, 10).lLeg(14, 4, 18).move(0, -0.2f, 0))
                .key(28, p -> p.torso(7, 5, 0).head(-6, 0, 0).rArm(-12, 11, 4, 0, 62).lArm(20, 10, 4, 0, 72).rLeg(-13, 4, 15).lLeg(17, 4, 24).move(0, 0, 0))
                .fp(new Clip("transform_overdrive_fp").fade(0.5f, 8)
                        .key(0, p -> p.arms(70, 34, 0, 0, 40).rArmMove(3, -3, 0).lArmMove(-3, -3, 0))
                        .key(13, Ease.BACK, p -> p.rArm(100, 8, 16, -40, 60).rArmMove(1, 1, 1).lArm(60, 14, 10, 0, 50).lArmMove(0, -8, 0))
                        .key(18, Ease.SNAP, p -> p.rArm(92, 30, 0, 20, 4).rArmMove(3, 0, 6).lArm(60, 14, 10, 0, 50).lArmMove(0, -10, 0))
                        .key(28, p -> p.rArm(97, 2, 14, -25, 8).rArmMove(1.2f, 0.6f, 3))));
    }
}

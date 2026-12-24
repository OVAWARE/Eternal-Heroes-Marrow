package dev.ascendant.client.anim;

import net.minecraft.util.Mth;

/**
 * A full-body pose. Angles are degrees in "actor terms" (raise forward, swing out, turn in), converted to model axes
 * once here so clips never have to think about mirrored signs. Each bone carries a weight; 0 leaves vanilla alone.
 */
public final class Pose {
    public static final int TORSO = 0, HEAD = 1, R_ARM = 2, L_ARM = 3, R_LEG = 4, L_LEG = 5, ROOT = 6, BONES = 7;
    /** rx, ry, rz, twist, bend, px, py, pz */
    public static final int CH = 8;

    public final float[] v = new float[BONES * CH];
    public final float[] w = new float[BONES];

    /** What else the body has turned into, for heroes whose shape changes. See KnightMesh. */
    public final float[] form = new float[5];

    private Pose bone(int b, float rx, float ry, float rz, float twist, float bend) {
        int i = b * CH;
        v[i] = rx; v[i + 1] = ry; v[i + 2] = rz; v[i + 3] = twist; v[i + 4] = bend;
        w[b] = 1;
        return this;
    }

    private Pose shift(int b, float x, float y, float z) {
        int i = b * CH + 5;
        v[i] = x; v[i + 1] = y; v[i + 2] = z;
        w[b] = 1;
        return this;
    }

    /** @param lean forward, @param turn to the actor's left, @param tilt toward the actor's right */
    public Pose torso(float lean, float turn, float tilt) { return bone(TORSO, lean, -turn, tilt, 0, 0); }
    /** Offsets added on top of wherever the player is looking. */
    public Pose head(float down, float left, float tilt) { return bone(HEAD, down, -left, tilt, 0, 0); }
    public Pose rArm(float raise, float out, float in, float twist, float bend) { return bone(R_ARM, -raise, -in, out, -twist, bend); }
    public Pose lArm(float raise, float out, float in, float twist, float bend) { return bone(L_ARM, -raise, in, -out, twist, bend); }
    public Pose arms(float raise, float out, float in, float twist, float bend) { return rArm(raise, out, in, twist, bend).lArm(raise, out, in, twist, bend); }
    public Pose rLeg(float raise, float out, float bend) { return bone(R_LEG, -raise, 0, out, 0, -bend); }
    public Pose lLeg(float raise, float out, float bend) { return bone(L_LEG, -raise, 0, -out, 0, -bend); }
    /** Whole-body rotation about the centre of mass. */
    public Pose root(float pitch, float roll, float side) { return bone(ROOT, pitch, roll, side, 0, 0); }
    /** Whole-body offset in pixels: right, up, forward. */
    public Pose move(float x, float y, float z) { return shift(ROOT, x, y, z); }
    public Pose rArmMove(float x, float y, float z) { return shift(R_ARM, x, y, z); }
    public Pose rLegMove(float x, float y, float z) { return shift(R_LEG, x, y, z); }
    public Pose lArmMove(float x, float y, float z) { return shift(L_ARM, x, y, z); }

    public float get(int bone, int channel) { return v[bone * CH + channel]; }

    public Pose clear() {
        java.util.Arrays.fill(v, 0);
        java.util.Arrays.fill(w, 0);
        java.util.Arrays.fill(form, 0);
        return this;
    }

    public Pose set(Pose o) {
        System.arraycopy(o.v, 0, v, 0, v.length);
        System.arraycopy(o.w, 0, w, 0, w.length);
        System.arraycopy(o.form, 0, form, 0, form.length);
        return this;
    }

    /** The same rotation of a bone, without the whole turns. */
    void unwind(int bone) {
        for (int c = bone * CH; c < bone * CH + 3; c++) v[c] = Mth.wrapDegrees(v[c]);
    }

    public Pose copy() { return new Pose().set(this); }

    /** this = a + (b - a) * t. A bone missing from one side keeps the other side's angles and only fades its weight. */
    public Pose lerp(Pose a, Pose b, float t) {
        for (int i = 0; i < BONES; i++) {
            float wa = a.w[i], wb = b.w[i];
            float k = wa <= 0 ? 1 : wb <= 0 ? 0 : t;
            for (int c = i * CH, e = c + CH; c < e; c++) v[c] = Mth.lerp(k, a.v[c], b.v[c]);
            w[i] = Mth.lerp(t, wa, wb);
        }
        return this;
    }

    /** Layers another pose over this one. */
    public Pose over(Pose o, float alpha) {
        for (int i = 0; i < BONES; i++) {
            float wo = o.w[i] * alpha;
            if (wo <= 0) continue;
            float rest = w[i] * (1 - wo), total = rest + wo;
            for (int c = i * CH, e = c + CH; c < e; c++) v[c] = (v[c] * rest + o.v[c] * wo) / total;
            w[i] = total;
        }
        return this;
    }

    public Pose mirror() {
        Pose p = new Pose();
        int[] map = {TORSO, HEAD, L_ARM, R_ARM, L_LEG, R_LEG, ROOT};
        for (int i = 0; i < BONES; i++) {
            int s = map[i] * CH, d = i * CH;
            p.v[d] = v[s]; p.v[d + 1] = -v[s + 1]; p.v[d + 2] = -v[s + 2]; p.v[d + 3] = -v[s + 3]; p.v[d + 4] = v[s + 4];
            p.v[d + 5] = -v[s + 5]; p.v[d + 6] = v[s + 6]; p.v[d + 7] = v[s + 7];
            p.w[i] = w[map[i]];
        }
        return p;
    }
}

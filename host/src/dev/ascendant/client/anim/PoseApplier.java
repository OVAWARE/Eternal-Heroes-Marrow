package dev.ascendant.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Puts a {@link Pose} onto the player model, with the torso driving head and shoulders from the hips. */
public final class PoseApplier {
    private static final float D = Mth.DEG_TO_RAD;
    private static final Vector3f HIP = new Vector3f(0, 12, 0);
    public static final float ELBOW = 4, KNEE = 6;

    private PoseApplier() {}


    public static void apply(PlayerModel m, Pose p) {
        float tw = p.w[Pose.TORSO];
        Quaternionf torso = new Quaternionf().rotationZYX(p.get(Pose.TORSO, 2) * D * tw, p.get(Pose.TORSO, 1) * D * tw, p.get(Pose.TORSO, 0) * D * tw);
        if (tw > 0) {
            m.body.setRotation(0, 0, 0);
            carry(m.body, torso, 0, 0, 0, tw);
            carry(m.rightArm, torso, -5, m.rightArm.y, 0, tw);
            carry(m.leftArm, torso, 5, m.rightArm.y, 0, tw);
            // The head rides the neck but keeps looking where the player looks.
            Vector3f neck = new Vector3f(0, 0, 0).sub(HIP).rotate(torso).add(HIP);
            m.head.setPos(Mth.lerp(tw, m.head.x, neck.x), Mth.lerp(tw, m.head.y, neck.y), Mth.lerp(tw, m.head.z, neck.z));
        }
        limb(m.rightArm, p, Pose.R_ARM, torso, ELBOW);
        limb(m.leftArm, p, Pose.L_ARM, torso, ELBOW);
        Quaternionf none = new Quaternionf();
        limb(m.rightLeg, p, Pose.R_LEG, none, KNEE);
        limb(m.leftLeg, p, Pose.L_LEG, none, KNEE);

        float hw = p.w[Pose.HEAD];
        float rootPitch = p.w[Pose.ROOT] * p.get(Pose.ROOT, 0);
        m.head.xRot = Math.clamp(m.head.xRot + (p.get(Pose.HEAD, 0) * hw - rootPitch) * D, -1.45f, 1.3f);
        m.head.yRot += p.get(Pose.HEAD, 1) * D * hw;
        m.head.zRot = p.get(Pose.HEAD, 2) * D * hw;
    }

    private static void carry(ModelPart part, Quaternionf torso, float x, float y, float z, float w) {
        Vector3f pos = new Vector3f(x, y, z).sub(HIP).rotate(torso).add(HIP);
        part.setPos(Mth.lerp(w, part.x, pos.x), Mth.lerp(w, part.y, pos.y), Mth.lerp(w, part.z, pos.z));
        euler(part, new Quaternionf(torso).mul(new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot)));
    }

    public static void arm(ModelPart part, Pose p, int bone) { limb(part, p, bone, new Quaternionf(), bone >= Pose.R_LEG ? KNEE : ELBOW); }

    private static void limb(ModelPart part, Pose p, int bone, Quaternionf parent, float pivot) {
        float w = p.w[bone];
        if (w <= 0) return;
        Quaternionf q = new Quaternionf(parent).mul(local(p, bone));
        Quaternionf current = new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot);
        euler(part, w >= 0.999f ? q : current.slerp(q, w));
        Vector3f shift = new Vector3f(p.get(bone, 5), -p.get(bone, 6), -p.get(bone, 7)).mul(w);
        part.x -= shift.x;
        part.y += shift.y;
        part.z += shift.z;
    }

    public static Quaternionf rotation(Pose p, int bone) { return local(p, bone); }

    static Quaternionf local(Pose p, int bone) {
        return new Quaternionf().rotationZYX(p.get(bone, 2) * D, p.get(bone, 1) * D, p.get(bone, 0) * D).rotateY(p.get(bone, 3) * D);
    }

    private static void euler(ModelPart part, Quaternionf q) {
        // Worked out here because the version of JOML the game ships gets this wrong whenever there is a turn involved, and by
        // more the bigger the turn: past a quarter of the way round, bodies came out upside down.
        q.normalize();
        float sin = 2 * (q.w * q.y - q.x * q.z);
        if (Math.abs(sin) > 0.99999f) part.setRotation(0, Math.copySign(Mth.HALF_PI, sin), (float) Math.atan2(2 * (q.w * q.z - q.x * q.y), 1 - 2 * (q.x * q.x + q.z * q.z)));
        else part.setRotation((float) Math.atan2(2 * (q.y * q.z + q.w * q.x), 1 - 2 * (q.x * q.x + q.y * q.y)), (float) Math.asin(sin), (float) Math.atan2(2 * (q.x * q.y + q.w * q.z), 1 - 2 * (q.y * q.y + q.z * q.z)));
    }

    /** Whole-body transform, applied in entity space (y up, feet at the origin, facing -Z). */
    public static void root(PoseStack stack, Pose p) {
        float w = p.w[Pose.ROOT];
        if (w <= 0) return;
        stack.translate(-p.get(Pose.ROOT, 5) * w / 16, p.get(Pose.ROOT, 6) * w / 16, -p.get(Pose.ROOT, 7) * w / 16);
        stack.translate(0, 0.95f, 0);
        stack.rotate(Axis.ZP.rotationDegrees(p.get(Pose.ROOT, 2) * w));
        stack.rotate(Axis.XP.rotationDegrees(-p.get(Pose.ROOT, 0) * w));
        stack.rotate(Axis.YP.rotationDegrees(p.get(Pose.ROOT, 1) * w));
        stack.translate(0, -0.95f, 0);
    }
}

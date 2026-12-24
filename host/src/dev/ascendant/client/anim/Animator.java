package dev.ascendant.client.anim;

import net.minecraft.util.Mth;

/** Plays one action clip at a time over a procedural base pose, crossfading from whatever was on screen. */
public final class Animator {
    private Clip clip;
    private float time;
    private float stopTime = -1;
    /** What to go back to once a quick gesture in the middle of it is over. */
    private Clip held;
    private float heldTime;
    /** Where on its own clock the current clip came in. Only a clip that was come back to starts anywhere but 0. */
    private float began;
    private final Pose from = new Pose(), fromFp = new Pose();
    private final Pose a = new Pose(), b = new Pose();

    public void play(Clip next) {
        action(false, 0, from);
        action(true, 0, fromFp);
        if (next.hold) held = null;
        else if (clip != null && clip.returns && stopTime < 0) {
            held = clip;
            heldTime = time;
        }
        clip = next;
        time = began = 0;
        stopTime = -1;
    }

    /** Lets go of a held clip. */
    public void stop(String name) {
        if (held != null && held.name.equals(name)) held = null;
        if (clip != null && clip.name.equals(name) && stopTime < 0) stopTime = time;
    }

    public void tick() {
        if (clip == null) return;
        time++;
        if (held != null) heldTime++;
        float end = endTime();
        if (held != null && end >= 0 && time >= end) {
            Clip back = held;
            float at = heldTime;
            play(back);
            time = at;
            began = at;
            return;
        }
        if (end >= 0 && time > end + clip.fadeOut) clip = null;
    }

    private float endTime() {
        if (clip == null) return 0;
        return stopTime >= 0 ? stopTime : clip.hold ? -1 : clip.length();
    }

    public String playing() { return clip == null ? null : clip.name; }
    public boolean fullBody() { return clip != null && clip.fullBody; }
    public float time(float partial) { return time + partial; }

    /** Writes the current action pose with its fades already folded into the bone weights. */
    public Pose action(boolean firstPerson, float partial, Pose out) {
        out.clear();
        if (clip == null) return out;
        float t = time + partial;
        Clip c = firstPerson && clip.firstPerson != null ? clip.firstPerson : clip;
        boolean plain = firstPerson && clip.swing;
        if (plain) a.clear();
        else c.sample(t, a);
        // Somebody who has spun all the way round is facing forward again, and shouldn't unwind on the way out.
        a.unwind(Pose.TORSO);
        a.unwind(Pose.ROOT);
        float in = plain ? Math.clamp(t / 2.5f, 0, 1) : began > 0 ? Ease.IN_OUT.at(Math.clamp((t - began) / 4, 0, 1)) : clip.fadeIn <= 0 ? 1 : Math.clamp(t / clip.fadeIn, 0, 1);
        if (in < 1) out.lerp(firstPerson ? fromFp : from, b.set(a), in);
        else out.set(a);
        float end = endTime();
        if (end >= 0 && t > end) {
            float k = 1 - Math.clamp((t - end) / clip.fadeOut, 0, 1);
            k = Ease.IN_OUT.at(k);
            for (int i = 0; i < Pose.BONES; i++) out.w[i] *= k;
        }
        return out;
    }
}

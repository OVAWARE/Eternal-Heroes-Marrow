package dev.ascendant.client.anim;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Pose-to-pose keyframe animation. Times are in ticks. */
public final class Clip {
    private record Key(float time, Ease ease, Pose pose) {}

    public final String name;
    private final List<Key> keys = new ArrayList<>();
    public float fadeIn = 1.5f, fadeOut = 5;
    /** Stay on the final pose until replaced or stopped. */
    public boolean hold;
    /** Keep driving the legs even while flying. */
    public boolean fullBody;
    /** Optional variant used for first-person arms. */
    public Clip firstPerson;

    /** In first person this is nothing but a swing of the ordinary hand: which one (1 right, 2 left, 3 both, 4 one after the other), and when it lands. */
    public boolean swing;
    public int hands;
    public float contact;
    public boolean returns;

    public Clip(String name) { this.name = name; }

    void swing(int hands, float contact) {
        swing = true;
        this.hands = hands;
        this.contact = contact;
    }

    public Clip key(float time, Ease ease, Consumer<Pose> build) {
        Pose p = new Pose();
        build.accept(p);
        keys.add(new Key(time, ease, p));
        return this;
    }

    public Clip key(float time, Consumer<Pose> build) { return key(time, Ease.IN_OUT, build); }
    public Clip fade(float in, float out) { fadeIn = in; fadeOut = out; return this; }
    public Clip hold() { hold = true; return this; }
    /** Held, and gone back to when something short interrupts it. */
    public Clip returns() { returns = true; return hold(); }
    public Clip fullBody() { fullBody = true; return this; }
    public Clip fp(Clip c) { firstPerson = c; return this; }

    public float length() { return keys.get(keys.size() - 1).time; }

    public Pose sample(float t, Pose out) {
        Key prev = keys.get(0);
        if (t <= prev.time) return out.set(prev.pose);
        for (int i = 1; i < keys.size(); i++) {
            Key next = keys.get(i);
            if (t < next.time) return out.lerp(prev.pose, next.pose, next.ease.at((t - prev.time) / (next.time - prev.time)));
            prev = next;
        }
        return out.set(prev.pose);
    }

    public Clip mirrored(String name) {
        Clip c = new Clip(name).fade(fadeIn, fadeOut);
        c.hold = hold;
        c.returns = returns;
        c.fullBody = fullBody;
        for (Key k : keys) c.keys.add(new Key(k.time, k.ease, k.pose.mirror()));
        if (firstPerson != null) c.firstPerson = firstPerson.mirrored(name + "_fp");
        return c;
    }
}

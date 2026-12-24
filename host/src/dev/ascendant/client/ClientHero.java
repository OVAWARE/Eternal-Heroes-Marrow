package dev.ascendant.client;
import dev.ascendant.core.*;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.player.Player;

final class ClientHero {
    final HeroData data;
    private final Player player;
    int slot, slotTicks, held;
    double speed;
    private static final java.util.Map<Player,ClientHero> active=new java.util.IdentityHashMap<>();
    static ClientHero of(Player p) { return active.computeIfAbsent(p,ClientHero::new); }
    static void tickAll(net.minecraft.client.multiplayer.ClientLevel level) {
        active.keySet().removeIf(p->p.isRemoved() || p.level()!=level);
        if (level!=null) for (var p:level.players()) if (HeroData.get(p).hero()!=null || active.containsKey(p)) of(p).tick(p);
    }
    ClientHero(Player p) {
        player = p;
        data = HeroData.get(p);
        slot = data.activeSlot;
        slotTicks = data.activeTicks;
        held = data.held == null ? -1 : data.held.getId();
        speed = p.getDeltaMovement().length();
    }
    Ability ability() { return data.activeAbility(); }
    boolean using(Ability a) { return ability()==a; }
    void play(String clip) { if(clip.startsWith("evade_")) { evade=clip.charAt(6)-48; evadeAge=0; } Animations.play(player,clip); player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true); }

    int age, evade, evadeAge=99;
    private Vec3 lastPos;
    Vec3 velocity=Vec3.ZERO;
    private float lastYaw;
    float evading(float partial) { return Math.min(1,(evadeAge+partial)/10); }
    float woven(float partial) { return Math.min(1,swing.at(partial)+soar.at(partial)+cling.at(partial)); }
    final Smooth air=new Smooth(), boost=new Smooth(), sonic=new Smooth(), idle=new Smooth(), walk=new Smooth();
    final Smooth localForward=new Smooth(), localSide=new Smooth(), localUp=new Smooth();
    final Smooth climb=new Smooth(), bank=new Smooth(), run=new Smooth(), wall=new Smooth(), spin=new Smooth();
    final Smooth leap=new Smooth(), swing=new Smooth(), soar=new Smooth(), cling=new Smooth();
    final Smooth dark=new Smooth(), stride=new Smooth(), carry=new Smooth(), wound=new Smooth();

    private void tick(Player p) {
        age++;
        slot=data.activeSlot;
        slotTicks=data.activeTicks;
        held=data.held==null ? -1 : data.held.getId();
        dark.step(data.omega>0?1:0,0.15f);
        wound.step(data.winding && held>=0?1:0,1f/Grab.WIND);
        spin.step(data.isActive(dev.ascendant.hero.overdrive.OverdriveAbilities.CYCLONE)?1:0,0.2f);
        Vec3 now = p.position();
        Vec3 step = lastPos == null || now.distanceToSqr(lastPos) > 150 ? Vec3.ZERO : now.subtract(lastPos);
        lastPos = now;
        velocity = velocity.lerp(step, p.isLocalPlayer() ? 0.7 : 0.4);
        speed = velocity.length();
        evadeAge++;

        boolean flying = data.flight.airborne(), boosting = data.flight == FlightMode.BOOST, running = data.flight == FlightMode.RUN;
        air.step(flying ? 1 : 0, flying ? 0.16f : 0.22f);
        boost.step(boosting ? 1 : 0, boosting ? 0.14f : 0.11f);
        run.step(running ? 1 : 0, running ? 0.2f : 0.14f);
        wall.step(running && velocity.y > 0.3 && velocity.y > velocity.horizontalDistance() * 0.9 ? 1 : 0, 0.25f);
        leap.step(data.flight == FlightMode.LEAP ? 1 : 0, 0.24f);
        swing.step(data.flight == FlightMode.SWING ? 1 : 0, 0.24f);
        soar.step(data.flight == FlightMode.SOAR ? 1 : 0, 0.18f);
        cling.step(data.flight == FlightMode.CLING ? 1 : 0, 0.24f);
        sonic.step(speed > FlightProfile.SONIC ? 1 : 0, 0.10f);

        float yaw = p.getYRot() * Mth.DEG_TO_RAD, sin = Mth.sin(yaw), cos = Mth.cos(yaw);
        double norm = data.hero() == null ? 1 : Math.max(0.2, data.hero().flight().hoverSpeed());
        localForward.to((float) Math.clamp((-velocity.x * sin + velocity.z * cos) / norm, -1.3, 1.3), 0.25f);
        localSide.to((float) Math.clamp((velocity.x * cos + velocity.z * sin) / norm, -1.3, 1.3), 0.25f);
        localUp.to((float) Math.clamp(velocity.y / norm, -1.2, 1.2), 0.25f);
        float targetClimb = speed > 0.1 ? (float) (Math.asin(Math.clamp(velocity.y / speed, -1, 1)) * Mth.RAD_TO_DEG) : 0;
        climb.to(targetClimb, 0.35f);
        float yawRate = Mth.wrapDegrees(p.getYRot() - lastYaw);
        lastYaw = p.getYRot();
        bank.to(running ? Math.clamp(yawRate * (float) Math.min(3, speed * 2), -46, 46) : boosting ? Math.clamp(yawRate * 5.5f + localSide.get() * 12, -68, 68) : 0, 0.16f);
        if (running) p.yBodyRot = Mth.rotLerp(0.8f, p.yBodyRot, p.yHeadRot);
        if (using(dev.ascendant.hero.malevolent.MalevolentAbilities.FUGA)) p.yBodyRot = Mth.rotLerp(0.6f, p.yBodyRot, p.getYRot());
        if (data.flight == FlightMode.CLING && Swing.wall(p) instanceof net.minecraft.core.Direction w) p.yBodyRot = Mth.rotLerp(0.5f, p.yBodyRot, w.toYRot());
        else if (using(dev.ascendant.hero.weaver.WeaverAbilities.STRUNG_UP) && slotTicks > dev.ascendant.hero.weaver.WeaverAbilities.STRUNG_AT + dev.ascendant.entity.TangleEntity.GRAB - 4) p.yBodyRot = Mth.rotLerp(0.6f, p.yBodyRot, p.getYRot());
        else if ((data.flight.woven() || using(dev.ascendant.hero.weaver.WeaverAbilities.STRUNG_UP)) && velocity.horizontalDistance() > 0.15) p.yBodyRot = Mth.rotLerp(0.4f, p.yBodyRot, (float) (Mth.atan2(velocity.z, velocity.x) * Mth.RAD_TO_DEG) - 90);
        if (flying) {
            // Vanilla lets the torso lag behind the head by up to 50 degrees; in the air that just looks broken.
            float face = p.yHeadRot;
            p.yBodyRot = Mth.rotLerp(boosting ? 0.8f : 0.4f, p.yBodyRot, face);
        }

        float limb = Math.min(1, p.walkAnimation.speed() * 3);
        walk.to(limb, 0.3f);
        boolean calm = data.hero() != null && !flying && !data.flight.woven() && !p.isCrouching() && !p.isSwimming() && !p.isPassenger() && !p.isUsingItem()
                && p.getMainHandItem().isEmpty() && p.getOffhandItem().isEmpty() && p.getCurrentSwing() == null && !p.isSleeping() && !p.isFallFlying();
        boolean strolling = data.hero() == Heroes.LIMITLESS && !p.isSprinting() && p.onGround() || data.hero() == Heroes.KNIGHT;
        idle.step(calm && (limb < 0.1f || strolling) ? 1 : 0, 0.12f);

        if (running) stride.snapTo(stride.get() + (float) Math.clamp(speed * 0.72, 0.30, 1.32));
        else if (data.flight == FlightMode.CLING) stride.snapTo(stride.get() + (float) Math.min(0.9, speed * 2.6));
        else if (boosting) stride.snapTo(stride.get() + (float) Math.clamp(speed * 0.80, 0.35, 1.15));
        else stride.snapTo(stride.get());

        carry.step(held >= 0 ? 1 : 0, 0.25f);
    }
}

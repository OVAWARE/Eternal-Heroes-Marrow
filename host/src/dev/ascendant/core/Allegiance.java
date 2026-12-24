package dev.ascendant.core;

import dev.ascendant.Ascendant;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Who is on whose side. Every power that changes somebody's mind goes through here, so that they all agree about it:
 * <ul>
 * <li>{@link #charm}: a mob fights whatever monsters are about for somebody, for a while. Nobody promised it anything, so it can still be hit.</li>
 * <li>{@link #befriend}: a mob is theirs for good, through saving and loading. It follows, and fights whoever they are fighting.</li>
 * <li>{@link #truce}: neither of two people can touch the other for a while.</li>
 * <li>{@link #calm}: it can't find anybody to be angry at for a moment.</li>
 * </ul>
 */

public final class Allegiance {
    private enum Kind { CHARMED, TRUCE, FRIEND }

    /** @param until game time; a friend has none */
    private record Bond(Kind kind, UUID to, long until) {}

    /** What the client is told instead of a mercy percentage. */
    public static final int FRIEND = 200, PEACE = 201;

    /** Charms and truces. Nothing here is saved: a reload breaks the spell. Friends carry theirs with them. */
    private static final Map<LivingEntity, Bond> BONDS = new WeakHashMap<>();
    private static final Map<LivingEntity, Long> CALM = new WeakHashMap<>();

    /** The client's idea of who has made peace with whom, for lock-on. Filled in from there. */
    @FunctionalInterface
    public interface Known { boolean peace(Entity a, Entity b); }
    public static Known known = (a, b) -> false;

    private Allegiance() {}

    // ------------------------------------------------------------------ changing sides

    /** Only things with some fight in them, and nothing too big to be talked round. */
    public static boolean charmable(ServerPlayer by, Mob m) {
        return (m instanceof Enemy || m instanceof NeutralMob) && Combat.canHarm(by, m) && m.getMaxHealth() <= 120 && m.getAttribute(Attributes.ATTACK_DAMAGE) != null;
    }

    public static void charm(ServerPlayer by, Mob m, int ticks) {
        BONDS.put(m, new Bond(Kind.CHARMED, by.getUUID(), m.level().getGameTime() + ticks));
        m.setLastHurtByMob(null);
        settle(m);
    }

    public static void befriend(ServerPlayer by, Mob m) {
        BONDS.remove(m);
        m.addTag("ascendant.friend." + by.getUUID());
        m.setPersistenceRequired();
        settle(m);
        tell(by, m, FRIEND);
    }

    public static void truce(ServerPlayer by, LivingEntity e, int ticks) {
        BONDS.put(e, new Bond(Kind.TRUCE, by.getUUID(), e.level().getGameTime() + ticks));
        settle(e);
        tell(by, e, PEACE);
    }

    public static void calm(LivingEntity e, int ticks) {
        CALM.put(e, e.level().getGameTime() + ticks);
        settle(e);
    }

    /** Forgets whoever it was after, however its kind of mob remembers that. */
    public static void settle(LivingEntity e) {
        if (!(e instanceof Mob mob)) return;
        mob.setTarget(null);
        mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
    }

    private static void tell(ServerPlayer by, LivingEntity e, int data) {
        Net.fx(by.level(), Fx.MERCY_METER, e.getBoundingBox().getCenter(), Vec3.ZERO, by.getId(), e, data);
    }

    // ------------------------------------------------------------------ asking

    private static Bond bond(Entity e) {
        if (!(e instanceof LivingEntity l) || l.level().isClientSide()) return null;
        Bond b = BONDS.isEmpty() ? null : BONDS.get(l);
        if (b != null) {
            boolean over = b.until < l.level().getGameTime() || b.kind == Kind.CHARMED && !(l.level().getPlayerByUUID(b.to) instanceof ServerPlayer p && p.isAlive());
            if (!over) return b;
            BONDS.remove(l);
            if (b.kind == Kind.CHARMED) settle(l);
        }
        if (l instanceof Mob) for (String tag : l.entityTags()) {
            if (tag.startsWith("ascendant.friend.")) try {
                return new Bond(Kind.FRIEND, java.util.UUID.fromString(tag.substring(17)), Long.MAX_VALUE);
            } catch (IllegalArgumentException ignored) {}
        }
        return null;
    }

    /** Whether something has been agreed between these two that neither can break. */
    public static boolean peace(Entity a, Entity b) {
        if (a == null || b == null || a == b) return false;
        if (a.level().isClientSide()) return known.peace(a, b);
        Bond one = bond(a), two = bond(b);
        if (one != null && one.kind != Kind.CHARMED && one.to.equals(b.getUUID()) || two != null && two.kind != Kind.CHARMED && two.to.equals(a.getUUID())) return true;
        return one != null && two != null && one.kind == Kind.FRIEND && two.kind == Kind.FRIEND && one.to.equals(two.to);
    }

    /** Whether a mob belongs to them for good. */
    public static boolean owns(Player p, Entity e) {
        Bond b = bond(e);
        return b != null && b.kind == Kind.FRIEND && b.to.equals(p.getUUID());
    }

    /** Whether a charmed mob would be turning on its own side. */
    private static boolean betrayal(Bond b, Entity to) {
        if (b.kind != Kind.CHARMED) return false;
        Bond other = bond(to);
        return to.getUUID().equals(b.to) || other != null && other.kind == Kind.FRIEND && other.to.equals(b.to);
    }

    public static boolean friendly(ServerPlayer p, LivingEntity e) {
        if (e.isSpectator()) return false;
        if (owns(p, e) || p.isAlliedTo(e) || e instanceof TamableAnimal pet && pet.getOwner() == p) return true;
        if (!(e instanceof Player)) return false;
        // Somebody on another team, or somebody they were hitting a moment ago, is nobody's friend.
        HeroData d = HeroData.get(p);
        return e.getTeam() == null && !(d.foe == e && p.tickCount - d.foeAt < 600);
    }

    /** Everybody on their side, themselves included. */
    public static List<LivingEntity> friends(ServerPlayer p, double range) {
        List<LivingEntity> out = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range), e -> e != p && e.isAlive() && e.distanceTo(p) < range && friendly(p, e));
        out.add(0, p);
        return out;
    }

    /** Anyone who means them harm. Cows and strangers are left out of it. */
    public static boolean hostile(ServerPlayer p, LivingEntity e) {
        if (friendly(p, e)) return false;
        HeroData d = HeroData.get(p);
        return e == d.foe || e.getId() == d.lockTarget || e instanceof Enemy || e instanceof Mob m && m.getTarget() != null && friendly(p, m.getTarget()) || e == p.getLastHurtByMob();
    }

    /** Who their friends ought to be fighting. */
    public static void fought(ServerPlayer p, LivingEntity e) {
        HeroData d = HeroData.get(p);
        d.foe = e;
        d.foeAt = p.tickCount;
    }

    private static LivingEntity foe(ServerPlayer p) {
        HeroData d = HeroData.get(p);
        return d.foe != null && d.foe.isAlive() && !d.foe.isRemoved() && d.foe.level() == p.level() && p.tickCount - d.foeAt < 240 && Combat.canHarm(p, d.foe) ? d.foe : null;
    }

    // ------------------------------------------------------------------ rules

    static void onDamage(dev.ascendant.core.Damage event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Entity by = event.getSource().getEntity();
        Bond own = by == null ? bond(e) : bond(by);
        // Friends don't burn, either: half of them would never see the morning.
        if (by == null) {
            if (own != null && own.kind == Kind.FRIEND && event.getSource().is(DamageTypeTags.IS_FIRE)) event.setCanceled(true);
        } else if (peace(by, e) || own != null && betrayal(own, e)) event.setCanceled(true);
    }

    static void onHurt(Damage event) {
        LivingEntity e = event.getEntity();
        Entity by = event.getSource().getEntity();
        if (by instanceof ServerPlayer p && p != e && HeroData.get(p).hero() != null) fought(p, e);
        if (!(e instanceof ServerPlayer p) || HeroData.get(p).hero() == null || event.getNewDamage() <= 0) return;
        HeroData d = HeroData.get(p);
        if (by instanceof LivingEntity l && l != p && (d.foe == null || !d.foe.isAlive() || p.tickCount - d.foeAt > 60)) fought(p, l);
    }

    public static void onTarget(Target event) {
        LivingEntity e = event.getEntity(), to = event.getNewAboutToBeSetTarget();
        if (to == null || e.level().isClientSide()) return;
        Long calm = CALM.isEmpty() ? null : CALM.get(e);
        if (calm != null && calm > e.level().getGameTime() || peace(e, to)) {
            event.setNewAboutToBeSetTarget(null);
            return;
        }
        Bond b = bond(e);
        if (b == null) return;
        if (b.kind == Kind.CHARMED && (!(to instanceof Enemy) || betrayal(b, to))) event.setCanceled(true);
        // Friends pick no fights of their own.
        if (b.kind == Kind.FRIEND && !(e.level().getPlayerByUUID(b.to) instanceof ServerPlayer p && foe(p) == to)) event.setNewAboutToBeSetTarget(null);
    }

    public static void onTick(EntityTick event) {
        if (!(event.getEntity() instanceof Mob m) || !(m.level() instanceof ServerLevel level) || !m.isAlive()) return;
        Bond b = bond(m);
        if (b == null || b.kind == Kind.TRUCE || !(level.getPlayerByUUID(b.to) instanceof ServerPlayer p)) return;
        if (b.kind == Kind.CHARMED) smitten(level, m, p);
        else if ((m.tickCount + m.getId()) % 10 == 0) {
            follow(m, p);
            if ((m.tickCount + m.getId()) % 40 == 0) tell(p, m, FRIEND);
        }
    }

    // ------------------------------------------------------------------ what they do about it

    /** Goes for the nearest monster, or stays close if there isn't one. */
    private static void smitten(ServerLevel level, Mob m, ServerPlayer by) {
        if (m.tickCount % 12 == 0) Net.fx(level, Fx.SMITTEN, m.position().add(0, m.getBbHeight() + 0.3, 0), Vec3.ZERO, 1, m);
        LivingEntity target = m.getTarget();
        if (target == null || !target.isAlive() || target == by) {
            if (m.tickCount % 5 != 0) return;
            target = null;
            double best = 18 * 18;
            for (Mob o : level.getEntitiesOfClass(Mob.class, m.getBoundingBox().inflate(18), o -> o != m && o instanceof Enemy && o.isAlive() && !sided(o, by))) {
                double d = o.distanceToSqr(m);
                if (d < best) {
                    best = d;
                    target = o;
                }
            }
            m.setTarget(target);
            if (target == null && m.distanceTo(by) > 5) m.getNavigation().moveTo(by, 1.1);
            return;
        }
        // Some mobs only know how to be angry at players; close the gap and swing for them.
        if (m.tickCount % 10 == 0 && m.getNavigation().isDone()) m.getNavigation().moveTo(target, 1.2);
        if (m.tickCount % 20 == 0 && m.isWithinMeleeAttackRange(target)) {
            m.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
            m.doHurtTarget(level, target);
        }
    }

    /** Already charmed by somebody, or a friend of this one's. */
    private static boolean sided(Mob o, ServerPlayer by) {
        Bond b = bond(o);
        return b != null && (b.kind == Kind.CHARMED || b.kind == Kind.FRIEND && b.to.equals(by.getUUID()));
    }

    /** Fights beside them, and otherwise stays close. */
    private static void follow(Mob mob, ServerPlayer p) {
        if (!p.isAlive()) return;
        LivingEntity foe = foe(p);
        boolean fights = !(mob instanceof Creeper) && (mob.getAttribute(Attributes.ATTACK_DAMAGE) != null || mob instanceof RangedAttackMob);
        double far = mob.distanceTo(p);
        if (fights && foe != null && foe != mob && foe.distanceTo(p) < 26 && far < 34) {
            if (mob.getTarget() != foe) mob.setTarget(foe);
            if (mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, foe);
            return;
        }
        if (mob.getTarget() != null) settle(mob);
        if (far > 30 && p.onGround()) {
            Vec3 to = p.position().add(new Vec3(2.5, 0, 0).yRot(mob.getRandom().nextFloat() * Mth.TWO_PI));
            if (mob.level().noCollision(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(to))) mob.teleportTo(to.x, to.y, to.z);
        } else if (far > 6) mob.getNavigation().moveTo(p, 1.2);
        else mob.getNavigation().stop();
    }
}

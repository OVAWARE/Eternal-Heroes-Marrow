package dev.ascendant.core;

import dev.ascendant.Ascendant;
import dev.ascendant.data.Grants;
import dev.ascendant.entity.DomainEntity;
import dev.ascendant.entity.ImprintEntity;
import dev.ascendant.hero.overdrive.Overdrive;
import dev.ascendant.net.Net;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Server-side authority: validates input, runs abilities, owns energy and cooldowns. */

public final class HeroServer {
    private HeroServer() {}

    // ------------------------------------------------------------------ input

    /** A player's own choice. */
    public static void selectHero(ServerPlayer player, String id) {
        if (HeroData.get(player).locked) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("message.ascendant.locked"), true);
            return;
        }
        if (player.isSpectator()) return;
        HeroData data = HeroData.get(player);
        if (data.source != null) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("message.ascendant.from_source", Grants.sourceName(data)), true);
            return;
        }
        Hero hero = Heroes.get(id);
        if (hero != null && !Grants.available(data, hero)) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("message.ascendant.not_unlocked", hero.displayName()), true);
            return;
        }
        choose(player, hero, false);
    }

    /** Settles who they are when nothing else is giving them powers. @param given by someone entitled to ignore what is unlocked */
    public static void choose(ServerPlayer player, Hero hero, boolean given) {
        HeroData data = HeroData.get(player);
        data.chosen = hero;
        data.given = given && hero != null;
        if (data.source == null) setHero(player, hero, false);
    }

    /** With or without their own skin showing. */
    public static void costume(ServerPlayer player, String id, boolean on) {
        HeroData data = HeroData.get(player);
        if (Heroes.get(id) == null || !(on ? data.plain.remove(id) : data.plain.add(id))) return;
        dress(player, data);
        Grants.sync(player, data);
    }

    /** Brings how they look in line with what the datapack and the player want, if it isn't already. */
    public static void dress(ServerPlayer player, HeroData data) {
        boolean on = Grants.costumed(data);
        if (data.hero() == null || data.costume == on) return;
        data.costume = on;
        applyAttributes(player, data);
        data.dirty = true;
    }

    /** Only for {@link Grants}; anyone else wants {@link #choose}. @param quiet no transformation */
    public static void setHero(ServerPlayer player, Hero hero, boolean quiet) {
        HeroData data = HeroData.get(player);
        if (data.hero() == hero) return;
        stopAbility(player, data, true);
        Grab.drop(player, data);
        if (data.hero() != null) data.hero().logic().leave(player, data);
        if (data.line != null) data.line.letGo();
        data.line = null;
        data.hurl = 0;
        data.setHero(hero);
        data.costume = Grants.costumed(data);
        applyAttributes(player, data);
        Net.syncState(player);
        if (hero != null && !quiet) {
            Net.anim(player, "transform_" + hero.id());
            hero.logic().arrive(player, data);
            Net.fx(player.level(), Fx.TRANSFORM, player.position(), Vec3.ZERO, 1, player);
            player.level().playSound(null, player.blockPosition(), hero.logic().arrival(), player.getSoundSource(), 1f, 1f);
        }
    }

    public static void abilityInput(ServerPlayer player, int slot, boolean down, int mark) {
        HeroData data = HeroData.get(player);
        Hero hero = data.hero();
        if (slot >= 0 && slot < HeroData.SLOTS) data.pressed[slot] = down;
        if (hero == null || !canAct(player)) return;
        if (!down) {
            Ability active = data.activeAbility();
            if (active != null && active.sustained() && (data.activeSlot == slot || active.fusedFrom(hero.ability(slot)))) {
                data.releaseQueued = true;
                data.mark = mark;
            }
            return;
        }
        Ability ability = hero.ability(slot);
        // A fused ability has no key: it only ever starts from its parts.
        if (ability == null || hero.keys()[slot] == Hero.FUSED) return;
        Ability fused = data.activeAbility() == null ? null : data.activeAbility().fuse(ability);
        // Also when the other half has already run out but its key never came up.
        for (int i = 0; fused == null && data.activeSlot < 0 && i < HeroData.SLOTS; i++) if (i != slot && data.pressed[i] && hero.ability(i) != null) fused = ability.fuse(hero.ability(i));
        if (fused != null && !castable(player, data, hero.slotOf(fused), fused)) fused = null;
        if (data.activeSlot >= 0 && fused == null) return;
        if (fused != null) {
            ability = fused;
            slot = hero.slotOf(fused);
        }
        if (!castable(player, data, slot, ability) || data.held != null && !ability.whileHolding()) return;
        boolean free = AscendantConfig.FREE_CASTING.get() || player.isCreative();
        if (fused != null && data.activeSlot >= 0) {
            int part = data.activeSlot;
            stopAbility(player, data, true);
            data.cooldown[part] = data.cooldownMax[part] = 0;
            if (!free) data.energy = Math.min(hero.maxEnergy(), data.energy + hero.ability(part).cost());
        }
        if (!free) data.energy -= ability.cost();
        data.variant = 0;
        data.focused = false;
        data.reach = 0;

        ability.start(context(player, data));
        if (ability.maxTicks() > 0) {
            data.activeSlot = slot;
            data.activeTicks = 0;
            data.releaseQueued = false;
        } else {
            startCooldown(player, data, slot, ability, 0);
        }
        data.dirty = true;
    }

    /** Uses a power whether they want to or not, and whatever they were doing. */
    public static void force(ServerPlayer player, Ability ability) {
        HeroData data = HeroData.get(player);
        int slot = data.hero() == null ? -1 : data.hero().slotOf(ability);
        if (slot < 0 || !canAct(player)) return;
        stopAbility(player, data, true);
        Grab.drop(player, data);
        ability.start(context(player, data));
        if (ability.maxTicks() > 0) {
            data.activeSlot = slot;
            data.activeTicks = 0;
            data.releaseQueued = false;
        } else startCooldown(player, data, slot, ability, 0);
        data.dirty = true;
    }

    /** The mouse, while a power or a captive has claimed it. */
    public static void mouse(ServerPlayer player, boolean right, boolean down) {
        HeroData data = HeroData.get(player);
        data.mouse[right ? 1 : 0] = down;
        if (down && !right && dev.ascendant.entity.Domain.push(player)) return;
        if (!down && !right && data.held != null && data.winding) Grab.toss(player, data);
        if (!down || data.hero() == null || !canAct(player)) return;
        Ability ability = data.activeAbility();
        if (ability != null) {
            if (ability.clicks(right)) ability.click(context(player, data), data.activeTicks, right);
        } else if (data.hero().logic().click(player, data, right)) {
            return;
        } else if (data.held != null) {
            if (right) Grab.pummel(player, data);
            else Grab.wind(player, data);
        }
    }

    /** Above any flight mode: a sidestep to the left, the right or the back. */
    public static final int EVADE = 100;

    public static void flightInput(ServerPlayer player, int modeId) {
        HeroData data = HeroData.get(player);
        Hero hero = data.hero();
        if (modeId >= EVADE) {
            if (modeId > EVADE + 2 || hero == null || !hero.flight().style().evades().during(data.flight) || !canAct(player) || Math.abs(player.tickCount - data.evadedAt) < 8) return;
            data.evadedAt = player.tickCount;
            Net.anim(player, "evade_" + (modeId - EVADE));
            return;
        }
        FlightMode mode = FlightMode.byId(modeId);
        if (hero == null || player.isSpectator()) return;
        if (!hero.flight().style().allows(mode)) mode = FlightMode.NONE;
        if (mode == FlightMode.BOOST && !hero.flight().canBoost()) mode = FlightMode.HOVER;
        FlightMode old = data.flight;
        if (old == mode) return;
        data.flight = mode;
        data.landingGrace = 10;
        ServerLevel level = player.level();
        if (old == FlightMode.NONE && mode.airborne()) {
            level.playSound(player, player.getX(), player.getY(), player.getZ(), ModRegistry.S_TAKEOFF.get(), player.getSoundSource(), 0.8f, 1f);
        }
        if (old == FlightMode.BOOST) impactCheck(player, data, mode);
        hero.logic().moved(player, data, old, mode);
        data.dirty = true;
    }

    /** Leaving boost flight into terrain is either a hero landing or a crater in a wall. */
    private static void impactCheck(ServerPlayer player, HeroData data, FlightMode next) {
        double speed = data.motion.length();
        if (speed < 0.7 || data.hero().flight().runs()) return;
        ServerLevel level = player.level();
        Vec3 centre = player.position().add(0, 0.9, 0);
        var hit = Combat.clip(player, centre, centre.add(data.motion.normalize().scale(3.5)));
        if (hit.getType() != HitResult.Type.BLOCK) return;
        float power = (float) Math.min(1.8, speed / 1.6);
        boolean ground = next == FlightMode.NONE && hit.getDirection().getStepY() > 0;
        if (ground) {
            Net.anim(player, "hero_landing");
            Net.fx(level, Fx.HERO_LANDING, player.position(), new Vec3(0, 1, 0), power, player);
            level.playSound(null, player.blockPosition(), ModRegistry.S_LANDING.get(), player.getSoundSource(), 1.6f, 1f);
        } else {
            Vec3 n = Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i());
            Net.fx(level, Fx.WALL_CRASH, hit.getLocation(), n, power, player);
            level.playSound(null, player.blockPosition(), ModRegistry.S_PUNCH_HEAVY.get(), player.getSoundSource(), 1.6f, 0.9f);
            Destruction.sphere(level, player, hit.getLocation(), 1.4 * power, 6, 0.3f);
        }
        if (data.held != null) Grab.crash(player, data, hit.getLocation(), power);
        Combat.shockwave(player, player.position(), 5 * power, 10 * power, 1.1 * power);
    }

    public static void punch(ServerPlayer player, int combo, int target) {
        HeroData data = HeroData.get(player);
        Hero hero = data.hero();
        if (hero == null || !canAct(player) || data.activeSlot >= 0 || data.punchLock > 0 || data.held != null) return;
        if (!player.getMainHandItem().isEmpty()) return;
        java.util.List<Strike> blows = hero.logic().combo(hero, data);
        Strike strike = blows.get(Math.floorMod(combo, blows.size()));
        // Slightly shorter than the client's own lock so network jitter doesn't eat hits.
        data.punchLock = Math.max(2, strike.recover() - 2);
            Net.anim(player, strike.clip());
        ServerLevel level = player.level();
        boolean heavy = strike.kind() != Strike.Kind.LIGHT;
        level.playSound(player, player.getX(), player.getY(), player.getZ(), ModRegistry.S_WHOOSH.get(), player.getSoundSource(), 0.7f, heavy ? 0.8f : 1.05f + level.getRandom().nextFloat() * 0.1f);
        hero.logic().swing(player, data, strike);
        data.schedule(strike.contact(), () -> Combat.strike(player, hero, strike, target));
    }

    private static boolean castable(ServerPlayer player, HeroData data, int slot, Ability ability) {
        if (!ability.ready(data) || !AscendantConfig.FREE_CASTING.get() && !player.isCreative() && (data.cooldown[slot] > 0 || data.energy < ability.cost())) return false;
        if (ability.possible(player)) return true;
        player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("message.ascendant.no_anchor"), true);
        return false;
    }

    public static void lock(ServerPlayer player, int target) {
        HeroData data = HeroData.get(player);
        data.lockTarget = data.hero() != null && player.level().getEntity(target) instanceof LivingEntity e && Combat.canHarm(player, e)
                && e.distanceTo(player) < data.hero().lock().range() * 1.5 ? target : -1;
    }

    /** The space between two points is only as long as Limitless says it is. */
    public static void blink(ServerPlayer player, int id) {
        HeroData data = HeroData.get(player);
        Hero hero = data.hero();
        if (hero == null || !hero.lock().blinks() || !canAct(player) || data.activeSlot >= 0 || data.blinkLock > 0) return;
        ServerLevel level = player.level();
        if (!(level.getEntity(id) instanceof LivingEntity target) || !Combat.canHarm(player, target)) return;
        double reach = data.flight.airborne() ? hero.lock().airChase() : hero.lock().chase();
        boolean free = AscendantConfig.FREE_CASTING.get() || player.isCreative();
        if (target.distanceTo(player) > reach + 4 || !free && data.energy < LockProfile.BLINK_COST) return;
        Vec3 from = player.position();
        Vec3 away = target.position().subtract(from).multiply(1, 0, 1);
        away = away.lengthSqr() < 1.0e-4 ? player.getLookAngle().multiply(1, 0, 1).normalize() : away.normalize();
        double gap = 1.35 + target.getBbWidth() * 0.5;
        // Face to face if there is room, so the view stays put; otherwise a side, otherwise behind.
        for (Vec3 side : new Vec3[]{away.scale(-1), new Vec3(-away.z, 0, away.x), new Vec3(away.z, 0, -away.x), away}) {
            for (double lift : new double[]{0, 0.6, 1.1}) {
                Vec3 to = target.position().add(side.scale(gap)).add(0, lift, 0);
                if (!level.noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(to))) continue;
                if (Combat.clip(player, to.add(0, 1, 0), target.getBoundingBox().getCenter()).getType() != HitResult.Type.MISS) continue;
                if (!free) data.energy -= LockProfile.BLINK_COST;
                data.blinkLock = 8;
                Net.fx(level, Fx.BLINK, from.add(0, 0.95, 0), to.subtract(from), 0, player);
                player.connection.teleport(new net.minecraft.world.entity.PositionMoveRotation(to, Vec3.ZERO, 0, 0), java.util.Set.of(net.minecraft.world.entity.Relative.X_ROT, net.minecraft.world.entity.Relative.Y_ROT));
                player.resetFallDistance();
                data.lastPos = null;
                Net.fx(level, Fx.BLINK, to.add(0, 0.95, 0), to.subtract(from), 1, player);
                level.playSound(null, player.blockPosition(), ModRegistry.S_INFINITY_ON.get(), player.getSoundSource(), 0.8f, 1.7f);
                return;
            }
        }
    }

    // ------------------------------------------------------------------ ticking

    public static void tick(ServerPlayer player) {
        HeroData data = HeroData.get(player);
        if (data.lastPos != null) {
            Vec3 d = player.position().subtract(data.lastPos);
            // A late server tick can hold several client moves; only a real jump counts as a teleport.
            if (d.lengthSqr() > 64 * 64) d = Vec3.ZERO;
            // Nor does a late packet mean they stopped: hold the speed for a moment, then share the catch-up between the ticks it covers.
            if (d.lengthSqr() < 1.0e-6 && data.flight.fast() && data.stalled < 4) data.stalled++;
            else {
                d = d.scale(1.0 / (data.stalled + 1));
                data.stalled = 0;
                if (d.lengthSqr() > 6.5 * 6.5) d = d.normalize().scale(6.5);
                data.motion = data.motion.scale(0.4).add(d.scale(0.6));
            }
        }
        Vec3 previous = data.lastPos == null ? player.position() : data.lastPos;
        data.lastPos = player.position();

        if ((player.tickCount + player.getId()) % Grants.EVERY == 0) Grants.update(player, false);
        Hero hero = data.hero();
        // It can happen to anybody, not only to heroes.
        if (data.absent > 0 && --data.absent == 0) data.dirty = true;
        if (hero != null) {
            data.runTasks();
            if (data.punchLock > 0) data.punchLock--;
            // Down to nothing, then a while in the red before it can roll again.
            if (data.dodge == 1) data.dodge = dev.ascendant.hero.knight.KnightAbilities.DODGE - dev.ascendant.hero.knight.KnightAbilities.DODGE_AGAIN;
            else if (data.dodge != 0) data.dodge -= Integer.signum(data.dodge);
            if (data.blinkLock > 0) data.blinkLock--;
            if (data.held != null) Grab.tick(player, data);
            else if (data.seeking || data.tossed != null) Grab.seek(player, data, previous);
            tickCooldowns(data);
            tickAbility(player, data);
            if (data.flight.airborne()) {
                player.resetFallDistance();
                if (data.flight == FlightMode.BOOST && !hero.flight().runs()) tickRam(player, data, previous);
            }
            if (!hero.flight().runs()) tickSupersonic(player, data);
            hero.logic().tick(player, data, previous);
            data.energy = Math.min(hero.maxEnergy(), data.energy + (data.activeSlot >= 0 ? hero.energyRegen() * 0.25f : hero.energyRegen()) * hero.logic().regen(player, data));
            if (player.tickCount % 2 == 0) {
                Net.syncState(player);
            }
        }
        else if (data.held != null) Grab.drop(player, data);
        if (data.dirty) {
            data.dirty = false;
            Net.syncState(player);
        }
    }

    private static void tickCooldowns(HeroData data) {
        for (int i = 0; i < data.cooldown.length; i++) if (data.cooldown[i] > 0) data.cooldown[i]--;
    }

    private static void tickAbility(ServerPlayer player, HeroData data) {
        Ability ability = data.activeAbility();
        if (ability == null) return;
        if (!canAct(player)) {
            stopAbility(player, data, true);
            return;
        }
        int t = data.activeTicks++;
        ability.tick(context(player, data), t);
        if (!player.isCreative() && !AscendantConfig.FREE_CASTING.get()) data.energy -= ability.drain();
        boolean released = ability.sustained() && data.releaseQueued && ability.canRelease(data, data.activeTicks);
        if (released || data.activeTicks >= ability.maxTicks() || data.energy <= 0 && ability.drain() > 0) stopAbility(player, data, false);
    }

    public static void stopAbility(ServerPlayer player, HeroData data, boolean interrupted) {
        Ability ability = data.activeAbility();
        if (ability == null) return;
        int slot = data.activeSlot, ticks = data.activeTicks;
        data.activeSlot = -1;
        data.activeTicks = 0;
        data.releaseQueued = false;
        if (!interrupted) ability.end(context(player, data), ticks);
        if (data.summoned != null) {
            data.summoned.discard();
            data.summoned = null;
        }
        data.focused = false;
        startCooldown(player, data, slot, ability, ticks);
        data.dirty = true;
    }

    private static void startCooldown(ServerPlayer player, HeroData data, int slot, Ability ability, int ticks) {
        int full = ability.cooldownAfter(data, ticks);
        int cd = AscendantConfig.FREE_CASTING.get() || player.isCreative() ? Math.min(6, full) : full;
        data.cooldown[slot] = data.cooldownMax[slot] = cd;
    }

    private static void tickRam(ServerPlayer player, HeroData data, Vec3 from) {
        double speed = data.motion.length();
        if (speed < 0.9) return;
        AABB swept = player.getBoundingBox().expandTowards(from.subtract(player.position())).inflate(0.8);
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, swept, e -> Combat.canHarm(player, e))) {
            if (target.getInvulnerableTime() > 10 || target == data.held) continue;
            Vec3 side = target.position().subtract(player.position()).normalize().scale(0.5);
            target.hurtServer((net.minecraft.server.level.ServerLevel) target.level(), Combat.source(player, Combat.IMPACT), AscendantConfig.damage((float) (speed * 8)));
            Combat.launch(player, target, data.motion.normalize().add(side).normalize().scale(Math.min(3, speed)).add(0, 0.35, 0));
            Net.fx(player.level(), Fx.SONIC_RAM, target.getBoundingBox().getCenter(), data.motion.normalize(), 1, player);
            player.level().playSound(null, target.blockPosition(), ModRegistry.S_PUNCH_HEAVY.get(), player.getSoundSource(), 1.2f, 1f);
        }
    }

    private static void tickSupersonic(ServerPlayer player, HeroData data) {
        double speed = data.motion.length();
        if (!data.supersonic && data.flight.fast() && speed > FlightProfile.SONIC && data.hero().flight().outrunsSound()) {
            data.supersonic = true;
            // Visuals and the boom itself are derived client-side from speed; the server only handles the push.
            Combat.shockwave(player, player.position(), 7, 4, 1.2);
            Plow.shatterGlass(player, player.position(), 16);
        } else if (data.supersonic && speed < FlightProfile.SONIC_EXIT) {
            data.supersonic = false;
        }
        // Several moves can arrive in one server tick, so walk the whole path since the last check.
        Vec3 now = player.position();
        if (data.supersonic) {
            Vec3 from = data.waveAt == null || data.waveAt.distanceToSqr(now) > 64 * 64 ? now : data.waveAt;
            int steps = Math.max(1, Mth.ceil(from.distanceTo(now) / 6));
            for (int i = 1; i <= steps; i++) Plow.shatterGlass(player, from.lerp(now, i / (double) steps), 10);
        }
        data.waveAt = now;
    }

    static void onDamage(dev.ascendant.core.Damage event) {
        if ((ImprintEntity.shelters(event.getEntity()) || dev.ascendant.entity.PocketEntity.shelters(event.getEntity())) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
            return;
        }
        if (Overdrive.bank(event.getEntity(), event.getSource(), event.getAmount())) {
            event.setCanceled(true);
            return;
        }
        float soft = event.getEntity().level().isClientSide() ? 1 : dev.ascendant.hero.jevil.Jevil.softness(event.getEntity());
        if (soft != 1) event.setAmount(event.getAmount() * soft);
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        HeroData data = HeroData.get(player);
        if (data.absent > 0 && !event.getSource().is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)) event.setCanceled(true);
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (data.hero() != null && !event.isCanceled()) data.hero().logic().hurt(event, player, data);
    }

    static void onHurt(Damage event) {
        if (event.getSource().is(Combat.KARMA)) dev.ascendant.hero.sans.Sans.sink(event.getEntity(), event.getNewDamage());
    }

    /** Anyone caught in an Infinite Void is frozen mid-thought. */

    public static boolean freeze(net.minecraft.world.entity.Entity entity) {
        if (TimeField.waits(entity) || dev.ascendant.hero.meridian.Meridian.waits(entity)) {
            return true;
        }
        if (entity instanceof LivingEntity living && !living.level().isClientSide()
                && !(living instanceof ServerPlayer) && !living.isDeadOrDying() && (Grab.isHeld(living) || DomainEntity.isFrozen(living) || ImprintEntity.holds(living) || dev.ascendant.hero.crease.Crease.holds(living))) {
            if (living.hurtTime > 0) living.hurtTime--;
            if (living.getInvulnerableTime() > 0) living.setInvulnerableTime(living.getInvulnerableTime()-1);
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ lifecycle & sync

    public static void leave(ServerPlayer player) {
        HeroData data = HeroData.get(player);
        if (data.hero() != null) data.hero().logic().leave(player, data);
        Grab.drop(player, data);
    }

    public static void refresh(net.minecraft.world.entity.player.Player p) {
        if (!(p instanceof ServerPlayer player)) return;
        HeroData data = HeroData.get(player);
        data.lastPos = null;
        data.flight = FlightMode.NONE;
        data.lockTarget = -1;
        data.seeking = false;
        data.tossed = null;
        data.stop = 0;
        data.safe = null;
        data.absent = 0;
        data.banked.clear();
        TimeField.end(player);
        java.util.Arrays.fill(data.mouse, false);
        Grab.drop(player, data);
        data.told = null;
        Grants.update(player, true);
        applyAttributes(player, data);
        Net.syncState(player);
    }

    private static void applyAttributes(ServerPlayer player, HeroData data) {
        Hero hero = data.hero();
        var id = Ascendant.id("ascended");
        HeroLogic.Body body = hero == null ? new HeroLogic.Body(0, 0, 0, 0) : hero.logic().body();
        modifier(player.getAttribute(Attributes.MAX_HEALTH), new AttributeModifier(id, hero == null ? 0 : hero.bonusHealth(), AttributeModifier.Operation.ADD_VALUE));
        modifier(player.getAttribute(Attributes.MOVEMENT_SPEED), new AttributeModifier(id, body.speed(), AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        modifier(player.getAttribute(Attributes.STEP_HEIGHT), new AttributeModifier(id, body.step(), AttributeModifier.Operation.ADD_VALUE));
        modifier(player.getAttribute(Attributes.JUMP_STRENGTH), new AttributeModifier(id, hero == null ? 0 : 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        modifier(player.getAttribute(Attributes.BLOCK_BREAK_SPEED), new AttributeModifier(id, body.mining(), AttributeModifier.Operation.ADD_VALUE));
        modifier(player.getAttribute(Attributes.SCALE), new AttributeModifier(id, data.costume ? body.scale() : 0, AttributeModifier.Operation.ADD_VALUE));
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    private static void modifier(AttributeInstance attribute, AttributeModifier modifier) {
        if (attribute == null) return;
        attribute.removeModifier(modifier.id());
        if (modifier.amount() != 0) attribute.addPermanentModifier(modifier);
    }

    static boolean canAct(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isSleeping() && !DomainEntity.isFrozen(player) && HeroData.get(player).absent <= 0;
    }

    private static Ability.Context context(ServerPlayer player, HeroData data) {
        return new Ability.Context(player, data, player.level());
    }
}

package dev.ascendant.core;

import com.mojang.serialization.JsonOps;
import dev.ascendant.Ascendant;
import dev.ascendant.data.HeroPacks;
import dev.ascendant.entity.PowerEntity;
import dev.ascendant.hero.frisk.Frisk;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.storage.LevelResource;
import java.nio.file.*;
import java.util.*;

public final class Session {
    private static final Map<Player,HeroData> players = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<UUID,ServerPlayer> online = new HashMap<>();
    private static Object resources;

    private static Path path(ServerPlayer p) {
        return p.level().getServer().getWorldPath(LevelResource.ROOT).resolve("ascendant").resolve(p.getUUID()+".json");
    }
    static HeroData data(Player player) {
        return players.computeIfAbsent(player, p -> {
            if (p instanceof ServerPlayer sp && Files.isRegularFile(path(sp))) {
                try {
                    return HeroData.CODEC.parse(JsonOps.INSTANCE, com.google.gson.JsonParser.parseString(Files.readString(path(sp)))).getOrThrow();
                } catch (Exception e) { Ascendant.LOG.error("Cannot read hero data for {}",p.getUUID(),e); }
            }
            return new HeroData();
        });
    }
    private static void save(ServerPlayer p) {
        try {
            Path file = path(p);
            Files.createDirectories(file.getParent());
            var json = HeroData.CODEC.encodeStart(JsonOps.INSTANCE, data(p)).getOrThrow();
            Path tmp = file.resolveSibling(file.getFileName()+".tmp");
            Files.writeString(tmp,json.toString());
            Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) { Ascendant.LOG.error("Cannot save hero data for {}",p.getUUID(),e); }
    }
    private static void leave(ServerPlayer p) {
        save(p);
        HeroServer.leave(p);
        players.remove(p);
    }
    public static void stop() {
        online.values().forEach(Session::leave);
        online.clear();
        resources = null;
    }
    public static void tick(MinecraftServer server) {
        if (resources != server.getResourceManager()) {
            resources = server.getResourceManager();
            HeroPacks.reload(server.getResourceManager());
            for (var player : online.values()) data(player).told=null;
        }
        online.values().removeIf(p -> {
            if (server.getPlayerList().getPlayer(p.getUUID()) == p) return false;
            leave(p);
            return true;
        });
        for (var p : server.getPlayerList().getPlayers()) {
            if (online.put(p.getUUID(),p) != p) HeroServer.refresh(p);
            HeroServer.tick(p);
            if (p.tickCount % 600 == 0) save(p);
        }
        for (var level : server.getAllLevels()) {
            Combat.tickLaunched(level);
            dev.ascendant.hero.sans.Sans.drain(level);
        }
    }
    public static boolean fast(Player p) { return data(p).flight.fast(); }
    private static boolean pinned(Entity e) {
        return Grab.pinned(e) || e instanceof Player p && (p.noPhysics || data(p).flight==FlightMode.RUN);
    }
    public static boolean ignorePush(Entity a,Entity b) { return pinned(a) || pinned(b); }
    public static boolean ownFlower(Entity e,Entity other) {
        return other instanceof dev.ascendant.entity.BloomStep step && e instanceof Player p && step.runner()==p.getId()
                && (data(p).flight==FlightMode.BOOST || p.level().isClientSide() && HeroFlight.dash!=null);
    }
    public static boolean flying(Entity e) { return e instanceof Player p && (data(p).flight != FlightMode.NONE || dev.ascendant.entity.BloomStep.under(p)); }
    public static boolean freeze(Entity e) {
        if (e instanceof Mob) Allegiance.onTick(new EntityTick(e));
        if (e instanceof PowerEntity power && e.tickCount % 2 == 0) dev.ascendant.net.Net.trace(power);
        return HeroServer.freeze(e);
    }
    public static LivingEntity target(Mob m, LivingEntity next) {
        if (next == null) return null;
        Target event = new Target(m,next);
        Allegiance.onTarget(event);
        return event.target;
    }
    public static float hurt(LivingEntity e,DamageSource source,float amount) {
        if (e instanceof ServerPlayer p && data(p).hero()!=null && source.is(net.minecraft.tags.DamageTypeTags.IS_FALL)) return 0;
        Damage d = new Damage(e,source,amount);
        Allegiance.onDamage(d);
        if (!d.isCanceled()) HeroServer.onDamage(d);
        if (d.isCanceled()) return 0;
        return d.getAmount();
    }
    public static void landed(LivingEntity e,DamageSource source,float amount) {
        Damage d = new Damage(e,source,amount);
        Allegiance.onHurt(d);
        HeroServer.onHurt(d);
    }
    public static boolean death(LivingEntity e,DamageSource source) {
        if (e.level().isClientSide()) return false;
        Damage d = new Damage(e,source,0);
        Frisk.onDeath(d);
        return d.isCanceled();
    }
}

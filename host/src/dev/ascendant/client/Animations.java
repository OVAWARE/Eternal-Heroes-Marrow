package dev.ascendant.client;

import dev.ascendant.client.anim.*;
import dev.ascendant.core.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.player.Player;
import java.util.*;

public final class Animations {
    private static final Map<Player,Animator> players = new WeakHashMap<>();
    private static final Pose action = new Pose(), base = new Pose();
    private static final Map<String,String> holds = Map.ofEntries(
        Map.entry("heat_vision","heat_vision"), Map.entry("meteor_punch","meteor_charge"),
        Map.entry("blue","blue"), Map.entry("red","red"), Map.entry("lightning_throw","od_charge"),
        Map.entry("phase","od_phase"), Map.entry("dismantle","mal_ready"), Map.entry("fuga","fuga_draw"),
        Map.entry("reverse_cursed","mal_reverse"), Map.entry("tracking_swords","kn_hold"),
        Map.entry("box_splitter","kn_aim"), Map.entry("tether","wv_tether"), Map.entry("loom_shot","wv_draw"),
        Map.entry("whirl","wv_whirl"), Map.entry("sink","gl_sink"), Map.entry("serpent","gl_serpent"),
        Map.entry("suits","jv_cards"), Map.entry("chaos_bomb","jv_juggle"), Map.entry("devilsknife","jv_knives"),
        Map.entry("repulsor","ic_repulse"), Map.entry("micro_missiles","ic_paint"),
        Map.entry("unibeam","ic_unibeam"), Map.entry("aegis","ic_aegis"),
        Map.entry("ember_swarm","cd_hatch"), Map.entry("inferno","cd_inferno"),
        Map.entry("bones","sa_bones"), Map.entry("gaster_blaster","sa_summon"), Map.entry("blue_soul","sa_soul"),
        Map.entry("fight","fr_ready"), Map.entry("act","fr_act_hold"), Map.entry("item","fr_item"),
        Map.entry("zenith_ray","me_lance"), Map.entry("solstice","me_still"),
        Map.entry("wormhole","cr_draw"), Map.entry("fold","cr_measure")
    );

    static void tick() { players.values().forEach(Animator::tick); }
    static void play(Player p,String name) {
        Clip clip = Clips.get(name);
        if (clip!=null) players.computeIfAbsent(p,k->new Animator()).play(clip);
    }
    static void transition(Player p,Ability before,Ability after) {
        if (before==after) return;
        if (before!=null && players.containsKey(p) && holds.containsKey(before.id()))
            players.get(p).stop(holds.get(before.id()));
        if (after!=null && holds.containsKey(after.id())) play(p,holds.get(after.id()));
    }
    private static boolean pose(AvatarRenderState state) {
        var world=Minecraft.getInstance().level;
        if (world==null || !(world.getEntity(state.id) instanceof Player p)) return false;
        HeroData d=HeroData.get(p);
        if (d.hero()==null) return false;
        float partial=state.ageInTicks%1;
        Locomotion.pose(ClientHero.of(p),partial,base);
        Animator animator=players.get(p);
        if (animator!=null) base.over(animator.action(false,partial,action),1);
        return true;
    }
    public static void apply(PlayerModel model, AvatarRenderState state) {
        if (pose(state)) PoseApplier.apply(model,base);
    }
    public static void root(AvatarRenderState state,com.mojang.blaze3d.vertex.PoseStack stack) {
        if (pose(state)) PoseApplier.root(stack,base);
    }
}

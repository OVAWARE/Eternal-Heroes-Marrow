package dev.ascendant.client;
import dev.ascendant.core.*;
import net.minecraft.world.entity.player.Player;

final class ClientHero {
    private final HeroData data;
    private final Player player;
    final int slot, slotTicks, held;
    final double speed;
    static ClientHero of(Player p) { return new ClientHero(p); }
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
    void play(String clip) { Animations.play(player,clip); player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true); }
}

package dev.ascendant.client;
import net.minecraft.client.player.LocalPlayer;

final class Input {
    boolean jumping, shiftKeyDown, left, right, up, down;
    float forwardImpulse, leftImpulse;
    Input(LocalPlayer p) {
        var k = p.input.keyPresses;
        jumping = k.jump();
        shiftKeyDown = k.shift();
        left = k.left();
        right = k.right();
        up = k.forward();
        down = k.backward();
        forwardImpulse = p.input.getMoveVector().y;
        leftImpulse = p.input.getMoveVector().x;
    }
}

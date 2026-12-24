package dev.ascendant.entity;

import dev.ascendant.core.*;
import dev.ascendant.hero.crease.Crease;
import dev.ascendant.hero.crease.CreaseAbilities;
import dev.ascendant.net.Net;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A cube with one more side to it than there is room for. It turns inside out once or twice, and then it isn't there, nor is what was in it. */
public final class TesseractEntity extends PowerEntity {
    public static final float SIZE = 4.6f;
    public static final int AFTER = 8;

    public TesseractEntity(EntityType<?> type, Level level) {
        super(type, level);

    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {}

    public static void open(ServerPlayer by, Vec3 at) {
        TesseractEntity t = new TesseractEntity(ModRegistry.TESSERACT.get(), by.level());
        t.setOwner(by);
        t.setPos(at);
        by.level().addFreshEntity(t);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        int full = CreaseAbilities.TESS_FULL;
        if (tickCount > full + AFTER || ownerGone() && tickCount < full) {
            discard();
            return;
        }
        if (tickCount >= full) return;
        ServerPlayer p = owner();
        double reach = SIZE * 1.5;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(reach), e -> Combat.canHarm(p, e) && !Crease.holds(e))) {
            Vec3 to = position().subtract(e.getBoundingBox().getCenter());
            double d = to.length();
            if (d > reach) continue;
            if (tickCount == full - 1) {
                boolean core = d < SIZE;
                Crease.hurt(p, this, e, core ? 36 : 16);
                if (e.isAlive()) Combat.launch(p, e, to.scale(-1 / Math.max(0.5, d)).scale(core ? 1.1 : 0.7).add(0, 0.5, 0));
            } else {
                Vec3 in = to.normalize().scale(Math.min(0.32, d * 0.10) * (0.3 + tickCount / (double) full));
                e.setDeltaMovement(e.getDeltaMovement().scale(0.55).add(in).add(0, 0.05, 0));
                e.syncVelocity = true;
                e.resetFallDistance();
            }
        }
        if (tickCount == full - 1) {
            Destruction.sphere(level, p, position(), SIZE * 0.72, 30, 0.1f);
            Net.fx(level, Fx.COLLAPSE, position(), new Vec3(0, 1, 0), 1, p);
            level.playSound(null, getX(), getY(), getZ(), ModRegistry.S_TESS_COLLAPSE.get(), getSoundSource(), 3.4f, 1);
        }
    }
}

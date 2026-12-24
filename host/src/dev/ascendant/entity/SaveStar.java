package dev.ascendant.entity;

import dev.ascendant.core.ModRegistry;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A place to come back to. It fills whoever finds it with determination, but only one of them can use it. */
public class SaveStar extends PowerEntity {
    public SaveStar(EntityType<?> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {}

    public static SaveStar place(ServerPlayer by, Vec3 at) {
        SaveStar s = new SaveStar(ModRegistry.SAVE_STAR.get(), by.level());
        s.setOwner(by);
        // Just in front of them, unless that is a wall.
        Vec3 ahead = Vec3.directionFromRotation(0, by.getYRot()).scale(1.3), mid = at.add(0, 0.8, 0);
        s.setPos(by.level().noCollision(net.minecraft.world.phys.AABB.ofSize(mid.add(ahead), 0.6, 0.8, 0.6)) ? mid.add(ahead) : mid);
        by.level().addFreshEntity(s);
        return s;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && (owner() == null || owner().isRemoved() && tickCount % 100 == 0)) discard();
    }
}

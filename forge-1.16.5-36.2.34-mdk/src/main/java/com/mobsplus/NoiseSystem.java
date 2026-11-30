package com.mobsplus;

import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.server.ServerWorld;

public final class NoiseSystem {
    private NoiseSystem() {
    }

    /**
     * Дальность слуха = дальность "зрения" (FOLLOW_RANGE) * множитель (по умолчанию 2),
     * но не больше maxHearingDistance.
     */
    public static double hearingRange(MobEntity mob) {
        MobsPlusConfig.Common c = MobsPlusConfig.COMMON;
        double vision = mob.getAttributeValue(Attributes.FOLLOW_RANGE);
        return Math.min(vision * c.hearingMultiplier.get(), c.maxHearingDistance.get());
    }

    public static boolean isValidTarget(PlayerEntity player) {
        return player != null
                && player.isAlive()
                && !player.isSpectator()
                && !player.isCreative()
                && player.world.getDifficulty() != Difficulty.PEACEFUL;
    }

    /**
     * Игрок произвёл шум в точке pos. loudness (0..1) — доля от максимальной дальности слуха моба.
     * Все мобы, которые услышали, запоминают место шума.
     */
    public static void emit(PlayerEntity player, Vector3d pos, double loudness) {
        MobsPlusConfig.Common c = MobsPlusConfig.COMMON;
        if (loudness <= 0.0D || !c.hearingEnabled.get()) return;
        if (!(player.world instanceof ServerWorld) || !isValidTarget(player)) return;

        ServerWorld world = (ServerWorld) player.world;
        double searchRadius = c.maxHearingDistance.get() * Math.min(1.0D, loudness);
        AxisAlignedBB box = new AxisAlignedBB(pos, pos).grow(searchRadius);
        long expires = world.getGameTime() + c.memorySeconds.get() * 20L;

        for (MonsterEntity mob : world.getEntitiesWithinAABB(MonsterEntity.class, box)) {
            if (!mob.isAlive()) continue;
            double range = hearingRange(mob) * Math.min(1.0D, loudness);
            if (mob.getDistanceSq(pos) > range * range) continue;
            NoiseMemory.remember(mob, player.getUniqueID(), pos, expires);
        }
    }
}

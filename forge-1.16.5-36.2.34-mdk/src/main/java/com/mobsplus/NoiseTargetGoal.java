package com.mobsplus;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.ai.goal.TargetGoal;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Моб выбирает целью игрока, которого услышал, даже если не видит его.
 * Цель держится, пока жива память о звуке или игрок виден.
 */
public class NoiseTargetGoal extends TargetGoal {
    private PlayerEntity candidate;

    public NoiseTargetGoal(MobEntity mob) {
        super(mob, false);
    }

    @Override
    public boolean shouldExecute() {
        if (goalOwner.getAttackTarget() != null) return false;

        NoiseMemory.Entry memory = NoiseMemory.get(goalOwner);
        if (memory == null) return false;

        PlayerEntity player = goalOwner.world.getPlayerByUuid(memory.player);
        if (!NoiseSystem.isValidTarget(player)) return false;

        double distance = MobsPlusConfig.COMMON.directTargetDistance.get();
        if (goalOwner.getDistanceSq(player) > distance * distance) return false;

        candidate = player;
        return true;
    }

    @Override
    public void startExecuting() {
        goalOwner.setAttackTarget(candidate);
        super.startExecuting();
    }

    @Override
    public boolean shouldContinueExecuting() {
        LivingEntity current = goalOwner.getAttackTarget();
        if (!(current instanceof PlayerEntity) || !current.isAlive()) return false;

        PlayerEntity player = (PlayerEntity) current;
        if (!NoiseSystem.isValidTarget(player)) return false;

        double range = NoiseSystem.hearingRange(goalOwner);
        if (goalOwner.getDistanceSq(player) > range * range) return false;

        return NoiseMemory.get(goalOwner) != null || goalOwner.canEntityBeSeen(player);
    }
}

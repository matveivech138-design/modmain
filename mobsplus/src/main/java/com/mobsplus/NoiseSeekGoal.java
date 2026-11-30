package com.mobsplus;

import java.util.EnumSet;

import net.minecraft.entity.MobEntity;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.math.vector.Vector3d;

/** Моб без цели идёт к месту, где услышал шум. */
public class NoiseSeekGoal extends Goal {
    private final MobEntity mob;
    private int repathDelay;
    private int cooldown;

    public NoiseSeekGoal(MobEntity mob) {
        this.mob = mob;
        setMutexFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean shouldExecute() {
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        if (mob.getAttackTarget() != null || mob.isPassenger()) return false;

        NoiseMemory.Entry memory = NoiseMemory.get(mob);
        return memory != null && mob.getDistanceSq(memory.pos) > 4.0D;
    }

    @Override
    public void startExecuting() {
        repathDelay = 0;
        moveToNoise();
    }

    @Override
    public boolean shouldContinueExecuting() {
        if (mob.getAttackTarget() != null) return false;

        NoiseMemory.Entry memory = NoiseMemory.get(mob);
        if (memory == null || mob.getDistanceSq(memory.pos) <= 4.0D) return false;

        return !mob.getNavigator().noPath();
    }

    @Override
    public void tick() {
        NoiseMemory.Entry memory = NoiseMemory.get(mob);
        if (memory == null) return;

        mob.getLookController().setLookPosition(memory.pos.x, memory.pos.y + 1.0D, memory.pos.z);
        if (--repathDelay <= 0) {
            moveToNoise();
        }
    }

    @Override
    public void resetTask() {
        NoiseMemory.Entry memory = NoiseMemory.get(mob);
        // путь не нашёлся, а цель далеко — не долбим pathfinder каждый тик
        if (memory != null && mob.getAttackTarget() == null && mob.getDistanceSq(memory.pos) > 4.0D) {
            cooldown = 40;
        }
        mob.getNavigator().clearPath();
    }

    private void moveToNoise() {
        repathDelay = 20;
        NoiseMemory.Entry memory = NoiseMemory.get(mob);
        if (memory == null) return;

        // pathfinder ищет путь только в пределах FOLLOW_RANGE — для дальних звуков идём к промежуточной точке
        Vector3d from = mob.getPositionVec();
        Vector3d to = memory.pos;
        double limit = mob.getAttributeValue(Attributes.FOLLOW_RANGE) - 4.0D;
        double distance = from.distanceTo(to);
        if (limit > 4.0D && distance > limit) {
            to = from.add(to.subtract(from).scale(limit / distance));
        }
        mob.getNavigator().tryMoveToXYZ(to.x, to.y, to.z, MobsPlusConfig.COMMON.investigateSpeed.get());
    }
}

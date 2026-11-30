package com.mobsplus;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.TrapDoorBlock;
import net.minecraft.block.material.Material;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;

/**
 * Моб, упёршийся в лёгкий блок или дверь на пути к цели (или к месту шума), ломает его.
 * Двери ломаются заметно быстрее, чем в ванили.
 */
public class BreakBlocksGoal extends Goal {
    private final MobEntity mob;
    private BlockPos pos;
    private int progress;
    private int total;
    private int lastStage = -1;
    private int checkDelay;
    private boolean finished;

    public BreakBlocksGoal(MobEntity mob) {
        this.mob = mob;
    }

    @Override
    public boolean shouldExecute() {
        if (--checkDelay > 0) return false;
        checkDelay = 5;

        if (!ForgeEventFactory.getMobGriefingEvent(mob.world, mob)) return false;

        Vector3d dest = destination();
        if (dest == null) return false;

        double dx = dest.x - mob.getPosition().x;
        double dz = dest.z - mob.getPosition().z;
        if (dx * dx + dz * dz < 2.25D) return false;

        // ломаем только если реально упёрлись или пути нет
        if (!mob.collidedHorizontally && !mob.getNavigator().noPath()) return false;

        BlockPos found = findBlocking(dx, dz);
        if (found == null) return false;

        pos = found;
        return true;
    }

    @Override
    public void startExecuting() {
        progress = 0;
        lastStage = -1;
        finished = false;
        total = computeTicks(mob.world.getBlockState(pos));
    }

    @Override
    public boolean shouldContinueExecuting() {
        if (finished || pos == null || !mob.isAlive()) return false;
        if (!isBreakable(pos)) return false;
        if (mob.getDistanceSq(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > 6.25D) return false;
        return destination() != null;
    }

    @Override
    public void tick() {
        World world = mob.world;
        mob.getLookController().setLookPosition(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
        progress++;

        if (progress % 15 == 0) {
            world.playEvent(1019, pos, 0); // звук удара зомби по двери
            mob.swingArm(Hand.MAIN_HAND);
        }

        int stage = (int) ((float) progress / (float) total * 10.0F);
        if (stage != lastStage) {
            world.sendBlockBreakProgress(mob.getEntityId(), pos, stage);
            lastStage = stage;
        }

        if (progress >= total) {
            boolean door = isDoorLike(world.getBlockState(pos));
            world.destroyBlock(pos, MobsPlusConfig.COMMON.dropItems.get());
            if (door) {
                world.playEvent(1021, pos, 0); // звук выбитой двери
            }
            finished = true;
        }
    }

    @Override
    public void resetTask() {
        if (pos != null) {
            mob.world.sendBlockBreakProgress(mob.getEntityId(), pos, -1);
        }
        pos = null;
        progress = 0;
        lastStage = -1;
        finished = false;
    }

    // ------------------------------------------------------------ helpers

    private Vector3d destination() {
        LivingEntity target = mob.getAttackTarget();
        if (target != null && target.isAlive()) return target.getPositionVec();
        NoiseMemory.Entry memory = NoiseMemory.get(mob);
        return memory != null ? memory.pos : null;
    }

    private BlockPos findBlocking(double dx, double dz) {
        boolean xDominant = Math.abs(dx) > Math.abs(dz);
        Direction xDir = dx > 0 ? Direction.EAST : Direction.WEST;
        Direction zDir = dz > 0 ? Direction.SOUTH : Direction.NORTH;
        Direction[] order = xDominant ? new Direction[]{xDir, zDir} : new Direction[]{zDir, xDir};

        BlockPos base = mob.getPosition();
        for (Direction dir : order) {
            for (int y = 0; y <= 1; y++) {
                BlockPos candidate = base.offset(dir).up(y);
                if (isBreakable(candidate)) return candidate;
            }
        }
        return null;
    }

    private boolean isBreakable(BlockPos p) {
        World world = mob.world;
        BlockState state = world.getBlockState(p);
        if (state.isAir()) return false;
        // интересуют только блоки, которые реально мешают пройти
        if (state.getCollisionShape(world, p).isEmpty()) return false;

        MobsPlusConfig.Common c = MobsPlusConfig.COMMON;
        if (isDoorLike(state)) {
            return state.getMaterial() != Material.IRON || c.breakIronDoors.get();
        }
        if (state.hasTileEntity()) return false;

        float hardness = state.getBlockHardness(world, p);
        return hardness >= 0.0F && hardness <= c.maxBlockHardness.get();
    }

    private static boolean isDoorLike(BlockState state) {
        Block block = state.getBlock();
        return block instanceof DoorBlock || block instanceof TrapDoorBlock || block instanceof FenceGateBlock;
    }

    private int computeTicks(BlockState state) {
        MobsPlusConfig.Common c = MobsPlusConfig.COMMON;
        int ticks;
        if (isDoorLike(state)) {
            ticks = c.doorBreakTicks.get();
        } else {
            float hardness = Math.max(0.1F, state.getBlockHardness(mob.world, pos));
            ticks = Math.max(10, (int) (hardness * c.ticksPerHardness.get()));
        }
        if (state.getMaterial() == Material.IRON) {
            ticks *= 3;
        }
        return Math.max(5, ticks);
    }
}

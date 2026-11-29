package com.familyfriendly30.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

/** Follows his friend around, and teleports to catch up if he falls far behind. */
public class FollowLeaderGoal extends Goal {
    private static final double START_DIST = 5.0;
    private static final double STOP_DIST = 2.5;
    private static final double TELEPORT_DIST = 24.0;

    private final FamilyFriendlyEntity npc;
    private Player leader;
    private int repathTimer;

    public FollowLeaderGoal(FamilyFriendlyEntity npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (npc.getOrder() != FamilyFriendlyEntity.Order.FOLLOW || npc.getTarget() != null) return false;
        Player p = npc.getLeader();
        if (p == null || p.distanceToSqr(npc) < START_DIST * START_DIST) return false;
        this.leader = p;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return leader != null && leader.isAlive() && npc.getOrder() == FamilyFriendlyEntity.Order.FOLLOW
                && npc.getTarget() == null && leader.distanceToSqr(npc) > STOP_DIST * STOP_DIST;
    }

    @Override
    public void start() {
        repathTimer = 0;
    }

    @Override
    public void stop() {
        leader = null;
        npc.getNavigation().stop();
    }

    @Override
    public void tick() {
        npc.getLookControl().setLookAt(leader, 10.0f, (float) npc.getMaxHeadXRot());
        if (--repathTimer > 0) return;
        repathTimer = 10;
        if (leader.distanceToSqr(npc) > TELEPORT_DIST * TELEPORT_DIST) {
            tryTeleportNear(leader);
        } else {
            npc.getNavigation().moveTo(leader, 1.1);
        }
    }

    private void tryTeleportNear(Player p) {
        BlockPos base = p.blockPosition();
        for (int i = 0; i < 10; i++) {
            int dx = npc.getRandom().nextInt(5) - 2;
            int dz = npc.getRandom().nextInt(5) - 2;
            if (Math.abs(dx) < 1 && Math.abs(dz) < 1) continue;
            BlockPos pos = base.offset(dx, 0, dz);
            if (npc.level().getBlockState(pos).isAir() && npc.level().getBlockState(pos.above()).isAir()
                    && !npc.level().getBlockState(pos.below()).isAir()) {
                npc.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                npc.getNavigation().stop();
                return;
            }
        }
    }
}

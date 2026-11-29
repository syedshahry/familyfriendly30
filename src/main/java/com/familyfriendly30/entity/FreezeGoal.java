package com.familyfriendly30.entity;

import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Holds him still while staying, during the "tell" before a snap, and during celebrations. */
public class FreezeGoal extends Goal {
    private final FamilyFriendlyEntity npc;

    public FreezeGoal(FamilyFriendlyEntity npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return npc.isFrozen();
    }

    @Override
    public void start() {
        npc.getNavigation().stop();
    }

    @Override
    public void tick() {
        npc.getNavigation().stop();
    }
}

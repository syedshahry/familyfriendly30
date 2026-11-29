package com.familyfriendly30.entity;

import com.familyfriendly30.Lines;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * Picks up loose items (mob drops, loot) and brings them to his friend.
 * In menace mode he "accidentally" yeets them instead.
 */
public class CollectItemsGoal extends Goal {
    private final FamilyFriendlyEntity npc;
    private ItemEntity item;
    private int scanCooldown;
    private int giveUpTimer;
    private boolean eager;

    public CollectItemsGoal(FamilyFriendlyEntity npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** Called when someone tells him to grab loot: scan right away and look further. */
    public void beEager() {
        this.eager = true;
        this.scanCooldown = 0;
    }

    @Override
    public boolean canUse() {
        if (npc.getOrder() == FamilyFriendlyEntity.Order.STAY || npc.getTarget() != null) return false;
        if (--scanCooldown > 0) return false;
        scanCooldown = 20;
        Player leader = npc.getLeader();
        if (leader == null) return false;
        double range = eager ? 16 : 10;
        List<ItemEntity> items = npc.level().getEntitiesOfClass(ItemEntity.class, npc.getBoundingBox().inflate(range),
                e -> e.isAlive() && !e.hasPickUpDelay() && e.onGround()
                        && !(e.getOwner() instanceof Player)          // never "return" things players dropped on purpose
                        && e.distanceToSqr(leader) > 3 * 3);           // close enough that they'll grab it anyway
        eager = false;
        if (items.isEmpty()) return false;
        item = items.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(npc))).orElse(null);
        giveUpTimer = 200;
        return item != null;
    }

    @Override
    public boolean canContinueToUse() {
        return item != null && item.isAlive() && giveUpTimer > 0 && npc.getTarget() == null
                && npc.getOrder() != FamilyFriendlyEntity.Order.STAY;
    }

    @Override
    public void start() {
        npc.getNavigation().moveTo(item, 1.15);
    }

    @Override
    public void stop() {
        item = null;
        npc.getNavigation().stop();
    }

    @Override
    public void tick() {
        giveUpTimer--;
        npc.getLookControl().setLookAt(item, 30.0f, 30.0f);
        if (giveUpTimer % 20 == 0) npc.getNavigation().moveTo(item, 1.15);
        if (npc.distanceToSqr(item) > 2.0 * 2.0) return;

        if (!(npc.level() instanceof ServerLevel level)) return;
        Player leader = npc.getLeader();
        if (npc.isMenace()) {
            item.setDeltaMovement((npc.getRandom().nextDouble() - 0.5) * 0.8, 0.9, (npc.getRandom().nextDouble() - 0.5) * 0.8);
            item.needsSync = true;
            npc.playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 0.6f, 1.5f);
            if (npc.getRandom().nextInt(3) == 0) npc.say(Lines.pick(npc.getRandom(), Lines.ITEM_FETCH_MENACE));
        } else if (leader != null) {
            item.teleportTo(leader.getX(), leader.getY() + 0.5, leader.getZ());
            item.setNoPickUpDelay();
            npc.playSound(SoundEvents.ITEM_PICKUP, 0.6f, 1.0f);
            if (npc.getRandom().nextInt(3) == 0) npc.say(Lines.pick(npc.getRandom(), Lines.ITEM_FETCH_WHOLESOME));
        }
        item = null;
    }
}

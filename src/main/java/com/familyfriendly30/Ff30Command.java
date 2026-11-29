package com.familyfriendly30;

import com.familyfriendly30.entity.FamilyFriendlyEntity;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.Comparator;
import java.util.List;

/**
 * /ff30         - spawns FamilyFriendly30 next to you, or calls him over if he already exists
 * /ff30 snap    - makes him snap into menace mode right now
 * /ff30 remove  - sends him home (removes him)
 * /ff30 help    - lists chat commands
 * Available to everyone, so it works in singleplayer worlds without cheats.
 */
public final class Ff30Command {
    private Ff30Command() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("ff30")
                .executes(ctx -> summon(ctx.getSource()))
                .then(Commands.literal("snap").executes(ctx -> {
                    FamilyFriendlyEntity npc = find(ctx.getSource());
                    if (npc == null) return 0;
                    npc.forceSnap();
                    return 1;
                }))
                .then(Commands.literal("remove").executes(ctx -> {
                    FamilyFriendlyEntity npc = find(ctx.getSource());
                    if (npc == null) return 0;
                    npc.say("Bye friends! Stay family friendly! :)");
                    npc.discard();
                    return 1;
                }))
                .then(Commands.literal("help").executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "/ff30 - spawn or call FamilyFriendly30\n/ff30 snap - menace mode now\n/ff30 remove - send him home\nIn chat: " + ChatHandler.HELP), false);
                    return 1;
                })));
    }

    private static List<? extends FamilyFriendlyEntity> all(ServerLevel level) {
        return level.getEntities(FamilyFriendly30.NPC, FamilyFriendlyEntity::isAlive);
    }

    private static FamilyFriendlyEntity find(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        FamilyFriendlyEntity npc = all(source.getLevel()).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
        if (npc == null) source.sendFailure(Component.literal("FamilyFriendly30 isn't here. Use /ff30 to spawn him!"));
        return npc;
    }

    private static int summon(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = source.getLevel();
        List<? extends FamilyFriendlyEntity> existing = all(level);
        if (!existing.isEmpty()) {
            FamilyFriendlyEntity npc = existing.stream()
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElseThrow();
            npc.teleportTo(player.getX() + 1.0, player.getY(), player.getZ() + 1.0);
            npc.setOrder(FamilyFriendlyEntity.Order.FOLLOW, player);
            npc.say("You called, friend? :)");
            return 1;
        }
        FamilyFriendlyEntity npc = FamilyFriendly30.NPC.create(level, EntitySpawnReason.COMMAND);
        if (npc == null) return 0;
        npc.snapTo(player.getX() + 1.0, player.getY(), player.getZ() + 1.0, player.getYRot() + 180.0f, 0.0f);
        level.addFreshEntity(npc);
        npc.setOrder(FamilyFriendlyEntity.Order.FOLLOW, player);
        return 1;
    }
}

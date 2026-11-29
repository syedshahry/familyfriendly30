package com.familyfriendly30;

import com.familyfriendly30.ai.Brain;
import com.familyfriendly30.entity.FamilyFriendlyEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Handles player chat: the swear jar, commands, and passing conversation to the AI. */
public final class ChatHandler {
    private ChatHandler() {}

    public static final String HELP = "Talk to me normally, friend! Or try: !follow  !stay  !roam  !protect  !attack  !loot  !rate  !snap";

    public static void onChat(ServerPlayer sender, String raw) {
        String text = raw == null ? "" : raw.trim();
        if (text.isEmpty() || !(sender.level() instanceof ServerLevel level)) return;

        FamilyFriendlyEntity npc = nearestNpc(level, sender, 64);
        if (npc == null) return;

        if (SwearFilter.containsSwear(text)) {
            swearJar(npc, sender, level);
            return;
        }

        String lower = text.toLowerCase(Locale.ROOT);
        double dist = npc.distanceTo(sender);
        boolean mentioned = lower.contains("ff30") || lower.contains("family") || lower.contains("friendly");
        boolean bang = lower.startsWith("!");
        if (!bang && !mentioned && dist > 24) return;

        if (handleCommand(npc, sender, lower, level)) return;
        if (bang) {
            npc.say("I don't know that one, friend! " + HELP);
            return;
        }
        if (!mentioned && dist > 16) return;

        Brain.reply(npc, sender, text);
    }

    public static FamilyFriendlyEntity nearestNpc(ServerLevel level, ServerPlayer player, double range) {
        List<FamilyFriendlyEntity> list = level.getEntitiesOfClass(FamilyFriendlyEntity.class,
                player.getBoundingBox().inflate(range), FamilyFriendlyEntity::isAlive);
        return list.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
    }

    // ------------------------------------------------------------------ commands

    private static boolean has(String text, String... phrases) {
        for (String p : phrases) {
            if (Pattern.compile("(^|\\W)" + Pattern.quote(p) + "($|\\W)").matcher(text).find()) return true;
        }
        return false;
    }

    private static boolean handleCommand(FamilyFriendlyEntity npc, ServerPlayer sender, String t, ServerLevel level) {
        RandomSource r = npc.getRandom();
        boolean menace = npc.isMenace();

        if (has(t, "!help", "!commands")) {
            npc.say(HELP);
            return true;
        }
        if (has(t, "!snap")) {
            npc.forceSnap();
            return true;
        }
        if (t.startsWith("!stay") || has(t, "stay", "stay here", "sit", "sit down", "wait", "wait here", "stop", "halt", "don't move", "dont move", "freeze")) {
            npc.setOrder(FamilyFriendlyEntity.Order.STAY, sender);
            npc.say(menace ? "Fine. I'll just stand here. Watching. :)" : "Okay friend, I'll wait right here!");
            return true;
        }
        if (t.startsWith("!roam") || has(t, "go play", "roam", "wander", "explore", "go away", "you're free", "youre free")) {
            npc.setOrder(FamilyFriendlyEntity.Order.ROAM, sender);
            npc.say(menace ? "Free range chaos! :)" : "Ooh, adventure time! I'll be around, friend!");
            return true;
        }
        if (t.startsWith("!protect") || has(t, "protect me", "guard me", "protect", "guard", "defend me")) {
            npc.setOrder(FamilyFriendlyEntity.Order.FOLLOW, sender);
            npc.say(menace ? "Anything that touches you gets EXPLODED. :)" : "Nobody messes with my friend! I've got you!");
            return true;
        }
        if (t.startsWith("!follow") || has(t, "follow me", "follow", "come here", "come with me", "come on", "over here", "let's go", "lets go")) {
            npc.setOrder(FamilyFriendlyEntity.Order.FOLLOW, sender);
            npc.say(menace ? "Right behind you, friend. Always. :)" : "Coming, friend! Let's gooo!");
            return true;
        }
        if (t.startsWith("!attack") || has(t, "kill", "attack", "fight", "get that", "get him", "get them", "destroy", "smack")) {
            orderAttack(npc, sender, t, level);
            return true;
        }
        if (t.startsWith("!loot") || has(t, "pick up", "pick it up", "pick that up", "collect", "grab", "loot", "get the items", "get my stuff")) {
            if (npc.collectGoal != null) npc.collectGoal.beEager();
            npc.say(menace ? "Sure! I'll be VERY gentle with it. :)" : "On it! Loot delivery coming right up!");
            return true;
        }
        if (t.startsWith("!rate") || has(t, "rate", "out of 10", "out of ten")) {
            npc.say(Lines.pick(r, Lines.RATINGS));
            return true;
        }
        if (!menace && (t.contains("explo") || t.contains("lightning") || t.contains("blew up") || t.contains("blow up")
                || t.contains("what happened") || t.contains("menace") || t.contains("psycho"))) {
            npc.say(Lines.pick(r, Lines.DENIAL));
            return true;
        }
        return false;
    }

    private static boolean isValidTarget(LivingEntity e, FamilyFriendlyEntity npc) {
        if (!e.isAlive() || e == npc) return false;
        if (e instanceof Player || e instanceof AbstractVillager || e instanceof IronGolem) return false;
        if (e instanceof FamilyFriendlyEntity) return false;
        return !(e instanceof OwnableEntity o && o.getOwnerReference() != null);
    }

    private static void orderAttack(FamilyFriendlyEntity npc, ServerPlayer sender, String t, ServerLevel level) {
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, sender.getBoundingBox().inflate(20),
                e -> isValidTarget(e, npc));
        List<LivingEntity> named = new ArrayList<>();
        for (LivingEntity e : near) {
            String name = e.getType().getDescription().getString().toLowerCase(Locale.ROOT);
            if (!name.isEmpty() && t.contains(name)) named.add(e);
        }
        List<LivingEntity> pool = !named.isEmpty() ? named
                : near.stream().filter(e -> e instanceof Monster).toList();
        if (pool.isEmpty()) {
            npc.say(Lines.pick(npc.getRandom(), Lines.NOTHING_TO_FIGHT));
            return;
        }
        LivingEntity target = pool.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(sender))).orElseThrow();
        if (npc.getOrder() == FamilyFriendlyEntity.Order.STAY) npc.setOrder(FamilyFriendlyEntity.Order.FOLLOW, sender);
        npc.setTarget(target);
        npc.say(npc.isMenace() ? "With PLEASURE. :)" : "On it, friend! Sorry " + target.getType().getDescription().getString().toLowerCase(Locale.ROOT) + ", nothing personal!");
    }

    // ------------------------------------------------------------------ swear jar

    public static void swearJar(FamilyFriendlyEntity npc, ServerPlayer player, ServerLevel level) {
        RandomSource r = npc.getRandom();
        npc.say(Lines.pick(r, Lines.SWEAR_JAR));
        npc.getLookControl().setLookAt(player, 30.0f, 30.0f);
        npc.particles(level, ParticleTypes.ANGRY_VILLAGER, player.getX(), player.getEyeY() + 0.3, player.getZ(), 5, 0.4);

        switch (r.nextInt(4)) {
            case 0 -> {
                // Launched to the "timeout cloud" (with slow falling, so nobody gets hurt).
                player.setDeltaMovement(player.getDeltaMovement().x, 1.4, player.getDeltaMovement().z);
                player.needsSync = true;
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 12, 0));
                npc.say("Up to the timeout cloud you go! Think about what you said! :)");
            }
            case 1 -> {
                LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
                if (bolt != null) {
                    bolt.snapTo(player.getX() + 1.5, player.getY(), player.getZ() + 1.5);
                    bolt.setVisualOnly(true);
                    level.addFreshEntity(bolt);
                }
                player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20 * 8, 1));
                npc.say("That was a warning shot, friend. :)");
            }
            case 2 -> {
                boolean paid = false;
                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    ItemStack s = player.getInventory().getItem(i);
                    if (s.is(Items.EMERALD)) {
                        s.shrink(1);
                        paid = true;
                        break;
                    }
                }
                if (paid) {
                    npc.say("One emerald, straight into the swear jar. Thanks for the donation, friend! :)");
                } else {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20 * 10, 1));
                    npc.say("No emeralds?! I'll put it on your tab. And you're in timeout. :)");
                }
            }
            default -> {
                player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20 * 10, 2));
                npc.say("Naughty corner! Ten seconds! Chat, start the timer! :)");
            }
        }
    }
}

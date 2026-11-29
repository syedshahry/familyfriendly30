package com.familyfriendly30;

import com.familyfriendly30.ai.Brain;
import com.familyfriendly30.entity.FamilyFriendlyEntity;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FamilyFriendly30 implements ModInitializer {
    public static final String MOD_ID = "familyfriendly30";
    public static final Logger LOG = LoggerFactory.getLogger("FamilyFriendly30");

    private static final ResourceKey<EntityType<?>> NPC_KEY =
            ResourceKey.create(Registries.ENTITY_TYPE, id("familyfriendly30"));

    public static final EntityType<FamilyFriendlyEntity> NPC = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            NPC_KEY,
            EntityType.Builder.<FamilyFriendlyEntity>of(FamilyFriendlyEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.8f)
                    .eyeHeight(1.62f)
                    .clientTrackingRange(10)
                    .build(NPC_KEY));

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(NPC, FamilyFriendlyEntity.createAttributes());

        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) ->
                ChatHandler.onChat(sender, message.signedContent()));

        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
                Ff30Command.register(dispatcher));

        ServerLifecycleEvents.SERVER_STARTED.register(Brain::start);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> Brain.stop());

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> handler.getPlayer().sendSystemMessage(
                Component.literal("[FamilyFriendly30] ").withStyle(ChatFormatting.GOLD)
                        .append(Component.literal("Type /ff30 to summon your new family-friendly friend! :)").withStyle(ChatFormatting.YELLOW))));

        LOG.info("FamilyFriendly30 is here, friends! :)");
    }
}

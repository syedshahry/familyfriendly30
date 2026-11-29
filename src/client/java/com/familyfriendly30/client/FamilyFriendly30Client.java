package com.familyfriendly30.client;

import com.familyfriendly30.FamilyFriendly30;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class FamilyFriendly30Client implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(FamilyFriendly30.NPC, FamilyFriendlyRenderer::new);
    }
}

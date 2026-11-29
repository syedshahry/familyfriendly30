package com.familyfriendly30.client;

import com.familyfriendly30.FamilyFriendly30;
import com.familyfriendly30.entity.FamilyFriendlyEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

/** Renders him with the slim (3px arm) player model and his skin; red eyes in menace mode. */
public class FamilyFriendlyRenderer extends HumanoidMobRenderer<FamilyFriendlyEntity, FamilyFriendlyRenderer.State, HumanoidModel<FamilyFriendlyRenderer.State>> {
    private static final Identifier SKIN = FamilyFriendly30.id("textures/entity/familyfriendly30.png");
    private static final Identifier SKIN_MENACE = FamilyFriendly30.id("textures/entity/familyfriendly30_menace.png");

    public static class State extends HumanoidRenderState {
        public boolean menace;
    }

    public FamilyFriendlyRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)), 0.5f);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FamilyFriendlyEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.menace = entity.isMenace();
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return state.menace ? SKIN_MENACE : SKIN;
    }
}

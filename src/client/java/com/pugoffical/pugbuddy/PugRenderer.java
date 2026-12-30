package com.pugoffical.pugbuddy;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class PugRenderer extends MobRenderer<PugEntity, PugRenderState, PugModel> {
	private static final Identifier TEXTURE = PugBuddyClient.id("textures/entity/pug.png");

	public PugRenderer(EntityRendererProvider.Context context) {
		super(context, new PugModel(context.bakeLayer(PugModel.LAYER)), 0.3f);
	}

	@Override
	public PugRenderState createRenderState() {
		return new PugRenderState();
	}

	@Override
	public void extractRenderState(PugEntity pug, PugRenderState state, float partial) {
		super.extractRenderState(pug, state, partial);
		state.walkPos = Mth.lerp(partial, pug.walkPosO, pug.walkPos);
		state.walkSpeed = Mth.lerp(partial, pug.walkSpeedO, pug.walkSpeed);
		state.sit = Mth.lerp(partial, pug.sitO, pug.sit);
		state.tilt = Mth.lerp(partial, pug.tiltO, pug.tilt);
		state.happy = Mth.lerp(partial, pug.happyO, pug.happy);
	}

	@Override
	public Identifier getTextureLocation(PugRenderState state) {
		return TEXTURE;
	}
}

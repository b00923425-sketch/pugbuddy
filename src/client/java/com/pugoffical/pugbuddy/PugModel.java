package com.pugoffical.pugbuddy;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class PugModel extends EntityModel<PugRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(PugBuddyClient.id("pug"), "main");

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart tongue;
	private final ModelPart leftEar;
	private final ModelPart rightEar;
	private final ModelPart leftFront;
	private final ModelPart rightFront;
	private final ModelPart leftHind;
	private final ModelPart rightHind;

	public PugModel(ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.tail = this.body.getChild("tail");
		this.head = root.getChild("head");
		this.tongue = this.head.getChild("muzzle").getChild("tongue");
		this.leftEar = this.head.getChild("left_ear");
		this.rightEar = this.head.getChild("right_ear");
		this.leftFront = root.getChild("left_front_leg");
		this.rightFront = root.getChild("right_front_leg");
		this.leftHind = root.getChild("left_hind_leg");
		this.rightHind = root.getChild("right_hind_leg");
	}

	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5f, -3f, -5f, 7f, 6f, 10f), PartPose.offset(0f, 17f, 1f));
		PartDefinition collar = body.addOrReplaceChild("collar", CubeListBuilder.create().texOffs(0, 16).addBox(-4f, -3.5f, -0.5f, 8f, 7f, 1f), PartPose.offset(0f, 0f, -4.8f));
		collar.addOrReplaceChild("tag", CubeListBuilder.create().texOffs(54, 13).addBox(-1f, -1f, -0.5f, 2f, 2f, 1f), PartPose.offset(0f, 2f, -0.7f));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 24).addBox(-1f, -3f, -1f, 2f, 3f, 2f), PartPose.offsetAndRotation(0f, -2.5f, 4.5f, 0.25f, 0f, 0f));
		tail.addOrReplaceChild("tail_tip", CubeListBuilder.create().texOffs(8, 24).addBox(-1f, -1f, -2.4f, 2f, 2f, 2f), PartPose.offset(0f, -3f, 0f));
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(34, 0).addBox(-4f, -5f, -5f, 8f, 7f, 6f), PartPose.offset(0f, 14.5f, -4f));
		PartDefinition muzzle = head.addOrReplaceChild("muzzle", CubeListBuilder.create().texOffs(34, 13).addBox(-2.5f, -1f, -1.5f, 5f, 3f, 2f), PartPose.offset(0f, 0f, -5f));
		muzzle.addOrReplaceChild("tongue", CubeListBuilder.create().texOffs(48, 13).addBox(-1f, 0f, -0.8f, 2f, 2f, 1f), PartPose.offset(0f, 1.6f, -1f));
		head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(26, 16).addBox(0f, -0.3f, -1.5f, 1f, 3f, 3f), PartPose.offsetAndRotation(3.6f, -5f, -2f, 0f, 0f, -0.35f));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(26, 16).addBox(-1f, -0.3f, -1.5f, 1f, 3f, 3f), PartPose.offsetAndRotation(-3.6f, -5f, -2f, 0f, 0f, 0.35f));
		root.addOrReplaceChild("left_front_leg", CubeListBuilder.create().texOffs(18, 16).addBox(-1f, 0f, -1f, 2f, 4f, 2f), PartPose.offset(2.2f, 20f, -2.5f));
		root.addOrReplaceChild("right_front_leg", CubeListBuilder.create().texOffs(18, 16).addBox(-1f, 0f, -1f, 2f, 4f, 2f), PartPose.offset(-2.2f, 20f, -2.5f));
		root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create().texOffs(18, 16).addBox(-1f, 0f, -1f, 2f, 4f, 2f), PartPose.offset(2.2f, 20f, 4.5f));
		root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create().texOffs(18, 16).addBox(-1f, 0f, -1f, 2f, 4f, 2f), PartPose.offset(-2.2f, 20f, 4.5f));
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(PugRenderState state) {
		super.setupAnim(state); // resets every part to its default pose
		float time = state.ageInTicks;
		float sit = state.sit;

		// Head follows whatever the pug is looking at, with the classic confused tilt.
		this.head.xRot += state.xRot * Mth.DEG_TO_RAD;
		this.head.yRot += state.yRot * Mth.DEG_TO_RAD;
		this.head.zRot += state.tilt * 0.4f;
		this.head.y += Mth.sin(time * 0.12f) * 0.12f;

		// Trotting legs.
		float swing = Mth.cos(state.walkPos) * 0.9f * state.walkSpeed;
		this.leftFront.xRot += swing;
		this.rightHind.xRot += swing;
		this.rightFront.xRot -= swing;
		this.leftHind.xRot -= swing;
		this.body.zRot += Mth.sin(state.walkPos) * 0.06f * state.walkSpeed;

		// Ears bounce, tongue pants, tail wags (a lot more when petted).
		float flap = Math.abs(Mth.sin(state.walkPos)) * 0.35f * state.walkSpeed;
		this.leftEar.zRot -= flap;
		this.rightEar.zRot += flap;
		this.tongue.xRot += Mth.sin(time * 0.6f) * 0.15f;
		float wag = 0.25f + 0.2f * state.walkSpeed + 0.35f * state.happy;
		this.tail.zRot += Mth.sin(time * (state.happy > 0.05f ? 1.4f : 0.5f)) * wag;

		// Sitting.
		this.body.xRot -= 0.55f * sit;
		this.body.y += 1.5f * sit;
		this.head.y -= 0.8f * sit;
		this.head.z += sit;
		this.leftHind.xRot -= 1.5f * sit;
		this.leftHind.yRot -= 0.25f * sit;
		this.leftHind.x += 0.5f * sit;
		this.leftHind.y += 3.0f * sit;
		this.leftHind.z -= 0.5f * sit;
		this.rightHind.xRot -= 1.5f * sit;
		this.rightHind.yRot += 0.25f * sit;
		this.rightHind.x -= 0.5f * sit;
		this.rightHind.y += 3.0f * sit;
		this.rightHind.z -= 0.5f * sit;
	}
}

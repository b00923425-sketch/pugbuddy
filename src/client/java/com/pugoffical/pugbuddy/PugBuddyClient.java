package com.pugoffical.pugbuddy;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.StringArgumentType;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

public class PugBuddyClient implements ClientModInitializer {
	public static final String MOD_ID = "pugbuddy";

	/** Real servers only hand out positive ids, so a negative one can never clash. */
	private static final int PUG_ENTITY_ID = -7_847_001;
	private static final double WARP_DISTANCE = 14.0;

	private static final ResourceKey<EntityType<?>> PUG_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("pug"));
	public static final EntityType<PugEntity> PUG = Registry.register(BuiltInRegistries.ENTITY_TYPE, PUG_KEY,
			EntityType.Builder.<PugEntity>of(PugEntity::new, MobCategory.MISC).sized(0.5f, 0.75f).build(PUG_KEY));

	private static final SoundEvent BARK = SoundEvent.createVariableRangeEvent(
			Identifier.withDefaultNamespace("entity.wolf_puglin.ambient"));

	private static PugEntity pug;

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitializeClient() {
		PugConfig.load();

		FabricDefaultAttributeRegistry.register(PUG, PathfinderMob.createMobAttributes());
		ModelLayerRegistry.registerModelLayer(PugModel.LAYER, PugModel::createLayer);
		EntityRenderers.register(PUG, PugRenderer::new);

		KeyMapping.Category category = KeyMapping.Category.register(id("main"));
		KeyMapping petKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.pugbuddy.pet", InputConstants.Type.KEYBOARD, InputConstants.KEY_B, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (petKey.consumeClick()) {
				petOrCall(client);
			}
			if (!client.isPaused()) keepPugAround(client);
		});

		registerCommands();
	}

	private static void keepPugAround(Minecraft client) {
		ClientLevel level = client.level;
		Player player = client.player;

		if (level == null || player == null) {
			pug = null;
			return;
		}

		if (!PugConfig.enabled) {
			if (pug != null) pug.discard();
			pug = null;
			return;
		}

		// New world, new dimension, or something removed him: bring him back.
		if (pug == null || pug.isRemoved() || pug.level() != level) {
			Vec3 spot = findSpot(level, player);
			if (spot == null) return; // mid-air; try again next tick
			pug = new PugEntity(PUG, level);
			pug.setId(PUG_ENTITY_ID);
			pug.warpTo(spot);
			applyName();
			level.addEntity(pug);
			return;
		}

		if (!pug.staying && (pug.isStuck() || pug.distanceToSqr(player) > WARP_DISTANCE * WARP_DISTANCE)) {
			Vec3 spot = findSpot(level, player);
			if (spot != null) pug.warpTo(spot);
		}
	}

	/** Finds somewhere near the player with a floor (or water) and room for a pug. */
	private static Vec3 findSpot(ClientLevel level, Player player) {
		RandomSource random = player.getRandom();
		BlockPos base = player.blockPosition();

		for (int attempt = 0; attempt < 10; attempt++) {
			// The last attempt is the player's own block, for one-wide tunnels.
			int ox = attempt == 9 ? 0 : random.nextInt(5) - 2;
			int oz = attempt == 9 ? 0 : random.nextInt(5) - 2;

			for (int oy = 1; oy >= -4; oy--) {
				BlockPos feet = base.offset(ox, oy, oz);
				BlockPos below = feet.below();
				VoxelShape floor = level.getBlockState(below).getCollisionShape(level, below);
				double y;

				if (!floor.isEmpty()) {
					y = below.getY() + floor.max(Direction.Axis.Y);
				} else if (!level.getFluidState(feet).isEmpty()) {
					y = feet.getY();
				} else {
					continue;
				}

				double x = feet.getX() + 0.5;
				double z = feet.getZ() + 0.5;
				if (level.noCollision(new AABB(x - 0.25, y + 0.01, z - 0.25, x + 0.25, y + 0.75, z + 0.25))) {
					return new Vec3(x, y, z);
				}
			}
		}
		return null;
	}

	private static void petOrCall(Minecraft client) {
		if (pug == null || client.level == null || client.player == null) return;

		if (pug.distanceToSqr(client.player) > 16.0) {
			pug.staying = false;
			Vec3 spot = findSpot(client.level, client.player);
			if (spot != null) pug.warpTo(spot);
		}
		pug.pet();
		client.level.playLocalSound(pug.getX(), pug.getY(), pug.getZ(), BARK, SoundSource.NEUTRAL, 0.7f, 1.2f, false);
	}

	private static void applyName() {
		if (pug == null) return;
		pug.setCustomName(PugConfig.name.isEmpty() ? null : Component.literal(PugConfig.name));
		pug.setCustomNameVisible(!PugConfig.name.isEmpty());
	}

	private static void registerCommands() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(
				ClientCommands.literal("pug")
						.executes(ctx -> {
							ctx.getSource().sendFeedback(Component.literal(
									"/pug toggle, /pug stay, /pug come, /pug name <name>, /pug noname. Press B to pet him."));
							return 1;
						})
						.then(ClientCommands.literal("toggle").executes(ctx -> {
							PugConfig.enabled = !PugConfig.enabled;
							PugConfig.save();
							ctx.getSource().sendFeedback(Component.literal(PugConfig.enabled ? "Your pug is back!" : "Your pug went home."));
							return 1;
						}))
						.then(ClientCommands.literal("stay").executes(ctx -> {
							if (pug != null) pug.staying = true;
							ctx.getSource().sendFeedback(Component.literal("Staying."));
							return 1;
						}))
						.then(ClientCommands.literal("come").executes(ctx -> {
							if (pug != null) pug.staying = false;
							ctx.getSource().sendFeedback(Component.literal("Coming!"));
							return 1;
						}))
						.then(ClientCommands.literal("noname").executes(ctx -> {
							PugConfig.name = "";
							PugConfig.save();
							applyName();
							ctx.getSource().sendFeedback(Component.literal("Name tag hidden."));
							return 1;
						}))
						.then(ClientCommands.literal("name").then(
								ClientCommands.argument("name", StringArgumentType.greedyString()).executes(ctx -> {
									PugConfig.name = StringArgumentType.getString(ctx, "name");
									PugConfig.save();
									applyName();
									ctx.getSource().sendFeedback(Component.literal("Your pug is now called " + PugConfig.name + "."));
									return 1;
								})))));
	}
}

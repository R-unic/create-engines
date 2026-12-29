package com.createengines.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

import com.createengines.CreateEngines;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * Draws {@link ShowcaseRunFilmActor} as the game draws a player: the player's model and outer layer, what is worn and what is held. The
 * skins are {@code tools/trailer/film/skins}, painted by {@code tools/trailer/film_skins.py}.
 */
final class ShowcaseRunFilmActorLook extends LivingEntityRenderer<ShowcaseRunFilmActor, PlayerModel<ShowcaseRunFilmActor>> {

	private static final Map<String, ResourceLocation> SKINS = new HashMap<>();

	ShowcaseRunFilmActorLook(EntityRendererProvider.Context context) {
		super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
		addLayer(new HumanoidArmorLayer<>(this, new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
			new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), context.getModelManager()));
		addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
		addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getItemInHandRenderer()));
	}

	@Override
	public void render(ShowcaseRunFilmActor actor, float yaw, float partialTicks, PoseStack pose,
		net.minecraft.client.renderer.MultiBufferSource buffer, int light) {
		model.crouching = actor.isCrouching();
		model.rightArmPose = actor.getMainHandItem()
			.isEmpty() ? PlayerModel.ArmPose.EMPTY : PlayerModel.ArmPose.ITEM;
		super.render(actor, yaw, partialTicks, pose, buffer, light);
	}

	@Override
	public Vec3 getRenderOffset(ShowcaseRunFilmActor actor, float partialTicks) {
		return actor.isCrouching() ? new Vec3(0, -0.125, 0) : super.getRenderOffset(actor, partialTicks);
	}

	@Override
	protected void scale(ShowcaseRunFilmActor actor, PoseStack pose, float partialTick) {
		pose.scale(0.9375f, 0.9375f, 0.9375f);
	}

	@Override
	protected boolean shouldShowName(ShowcaseRunFilmActor actor) {
		return false;
	}

	@Override
	public ResourceLocation getTextureLocation(ShowcaseRunFilmActor actor) {
		return SKINS.computeIfAbsent(actor.skin(), name -> {
			try (InputStream in = Files.newInputStream(ShowcaseRunFilm.folder()
				.resolve("skins")
				.resolve(name + ".png"))) {
				ResourceLocation id = CreateEngines.asResource("film_skin/" + name);
				Minecraft.getInstance()
					.getTextureManager()
					.register(id, new DynamicTexture(NativeImage.read(in)));
				return id;
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		});
	}
}

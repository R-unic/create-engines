package com.createengines.client;

import java.util.UUID;

import com.createengines.CreateEngines;
import com.createengines.content.CopycatPaint;
import com.createengines.content.jerrycan.JerryCanItem;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.simibubi.create.content.decoration.copycat.CopycatBlockEntity;

import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.core.BlockPos;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/**
 * What one of the film's people does to the world. It is done through the game's own rules, by a player that nobody sees and that holds
 * what they hold: a block goes only where it could be put, breaks only as fast as the tool allows, and a click does what a click does.
 * Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmDeeds {

	private static final GameProfile HANDS = new GameProfile(UUID.nameUUIDFromBytes("film".getBytes()), "[Film]");
	/** Ticks a thing that is thrown is in the air. */
	private static final int FLIGHT = 12;

	private final ShowcaseRunFilmActor actor;
	private float dug;

	ShowcaseRunFilmDeeds(ShowcaseRunFilmActor actor) {
		this.actor = actor;
	}

	/** An item as a command names it, with its components. */
	ItemStack item(ServerLevel level, String text) {
		if (text.equals("nothing"))
			return ItemStack.EMPTY;
		try {
			ItemParser.ItemResult found = new ItemParser(level.registryAccess()).parse(new StringReader(text));
			ItemStack stack = new ItemStack(found.item());
			stack.applyComponents(found.components());
			return stack;
		} catch (CommandSyntaxException e) {
			throw new IllegalArgumentException("no item " + text, e);
		}
	}

	/** Puts a block there by nobody's hand, as it is at the beginning of a job. */
	void set(ServerLevel level, BlockPos pos, String text) {
		ShowcaseRunFilmYard.shaped(level, pos, block(level, text));
	}

	/** A block as a command names it, with its state. */
	private static BlockState block(ServerLevel level, String text) {
		try {
			return BlockStateParser.parseForBlock(level.registryAccess()
				.lookupOrThrow(Registries.BLOCK), text, false)
				.blockState();
		} catch (CommandSyntaxException e) {
			throw new IllegalArgumentException("no block " + text, e);
		}
	}

	/** Puts a thing on the truck by nobody's hand, while the camera was away. */
	void loaded(ServerLevel level, BlockPos pos, String text) {
		BlockState load = block(level, text);
		if (!level.getBlockState(pos)
			.is(load.getBlock()))
			level.setBlockAndUpdate(pos, load);
	}

	/** Has a click on the truck done by nobody's hand: a sheet filled with a casing or dyed, or a board put up. */
	void pressed(ServerLevel level, BlockPos pos, String text) {
		ItemStack held = item(level, text);
		BlockState state = level.getBlockState(pos);
		if (level.getBlockEntity(pos) instanceof CopycatBlockEntity sheet && held.getItem() instanceof BlockItem casing) {
			if (sheet.hasCustomMaterial())
				return;
			sheet.setMaterial(casing.getBlock()
				.defaultBlockState());
			sheet.setConsumedItem(held);
		} else if (state.getBlock() instanceof TrapDoorBlock)
			level.setBlock(pos, state.setValue(TrapDoorBlock.OPEN, true), Block.UPDATE_ALL);
		else
			CopycatPaint.apply(held, level, pos);
	}

	private FakePlayer hands(ServerLevel level, boolean sneaking) {
		FakePlayer player = FakePlayerFactory.get(level, HANDS);
		player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
		player.setPos(actor.position());
		player.setYRot(actor.getYRot());
		player.setXRot(actor.getXRot());
		player.setOnGround(true);
		player.setShiftKeyDown(sneaking);
		player.getInventory()
			.clearContent();
		player.setItemInHand(InteractionHand.MAIN_HAND, actor.getMainHandItem()
			.copy());
		return player;
	}

	/** One tick's digging with the tool for it, or the bare hand; true when the block has come away. */
	boolean dig(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir())
			return true;
		Item tool = state.is(BlockTags.MINEABLE_WITH_PICKAXE) ? Items.IRON_PICKAXE : state.is(BlockTags.MINEABLE_WITH_SHOVEL) ? Items.IRON_SHOVEL
			: state.is(BlockTags.MINEABLE_WITH_AXE) ? Items.IRON_AXE : null;
		if (tool != null && !actor.getMainHandItem()
			.is(tool)) {
			actor.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(tool));
			dug = 0;
			return false;
		}
		// The button is held: the arm begins again halfway through its swing
		actor.swing(InteractionHand.MAIN_HAND);
		dug += state.getDestroyProgress(hands(level, false), level, pos);
		level.destroyBlockProgress(actor.getId(), pos, (int) (dug * 10));
		if (dug < 1)
			return false;
		dug = 0;
		level.destroyBlockProgress(actor.getId(), pos, -1);
		level.destroyBlock(pos, true, actor);
		return true;
	}

	/** What a block that has just been broken there left lying, or null. */
	ItemEntity dropped(ServerLevel level, BlockPos pos) {
		return level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(0.5))
			.stream()
			.findFirst()
			.orElse(null);
	}

	/** Whether one has to crouch to put a block there, because a click on what it goes against does something else. */
	boolean sneaks(ServerLevel level, BlockHitResult click, boolean panel) {
		return level.getBlockEntity(click.getBlockPos()) != null && !(panel && ShowcaseRunFilmReach.carriesOn(level, click.getBlockPos()));
	}

	/** Makes that click with what is held; true when there is a block in that place then. */
	boolean put(ServerLevel level, BlockPos pos, BlockHitResult click, boolean sneaking) {
		FakePlayer player = hands(level, sneaking);
		player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, click);
		actor.swing(InteractionHand.MAIN_HAND);
		return !level.getBlockState(pos)
			.canBeReplaced();
	}

	/** A click on a block with what is held, which may change it: a can is fuller after, or emptier. */
	boolean use(ServerLevel level, BlockHitResult click) {
		FakePlayer player = hands(level, false);
		InteractionResult result = player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, click);
		actor.swing(InteractionHand.MAIN_HAND);
		ItemStack after = player.getMainHandItem()
			.copy();
		// Of anything else there is a stack in hand, and one less is not seen
		if (after.getItem() instanceof JerryCanItem) {
			CreateEngines.LOGGER.info("Film can: at {} {}, now {}", level.getBlockState(click.getBlockPos())
				.getBlock(), result, JerryCanItem.contents(after));
			actor.setItemSlot(EquipmentSlot.MAINHAND, after);
		}
		return result.consumesAction();
	}

	/** A click on a creature. */
	void tend(ServerLevel level, LivingEntity creature) {
		FakePlayer player = hands(level, false);
		player.interactOn(creature, InteractionHand.MAIN_HAND);
		actor.swing(InteractionHand.MAIN_HAND);
	}

	/** Throws one of an item so that it comes down there. */
	void toss(ServerLevel level, Vec3 to, String text) {
		Vec3 from = actor.getEyePosition()
			.add(0, -0.3, 0);
		// What air and gravity leave of a throw after so many ticks
		double carried = (1 - Math.pow(0.98, FLIGHT)) / 0.02;
		double fallen = 0;
		double falling = 0;
		for (int tick = 0; tick < FLIGHT; tick++) {
			falling = (falling + 0.04) * 0.98;
			fallen += falling;
		}
		Vec3 way = to.subtract(from);
		ItemEntity item = new ItemEntity(level, from.x, from.y, from.z, item(level, text), way.x / carried, (way.y + fallen) / carried,
			way.z / carried);
		item.setPickUpDelay(80);
		level.addFreshEntity(item);
		actor.swing(InteractionHand.MAIN_HAND);
		ItemStack left = actor.getMainHandItem()
			.copy();
		left.shrink(1);
		actor.setItemSlot(EquipmentSlot.MAINHAND, left);
	}

	/** Lifts a barrel's lid, or lets it down. */
	boolean lid(ServerLevel level, BlockPos pos, boolean open) {
		BlockState state = level.getBlockState(pos);
		if (!state.hasProperty(BlockStateProperties.OPEN) || !(level.getBlockEntity(pos) instanceof Container))
			return false;
		level.setBlock(pos, state.setValue(BlockStateProperties.OPEN, open), Block.UPDATE_ALL);
		level.playSound(null, pos, open ? SoundEvents.BARREL_OPEN : SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.5f, 1);
		if (open)
			actor.swing(InteractionHand.MAIN_HAND);
		return true;
	}

	/** Takes so many of a thing out of a barrel into the hand. */
	boolean take(ServerLevel level, BlockPos pos, String text, int count) {
		ItemStack wanted = item(level, text);
		if (level.getBlockEntity(pos) instanceof Container barrel)
			for (int slot = 0; slot < barrel.getContainerSize(); slot++)
				if (ItemStack.isSameItemSameComponents(barrel.getItem(slot), wanted)) {
					actor.setItemSlot(EquipmentSlot.MAINHAND, barrel.removeItem(slot, count));
					return true;
				}
		return false;
	}

	void fill(ServerLevel level, BlockPos pos, String text, int count) {
		if (level.getBlockEntity(pos) instanceof Container barrel)
			HopperBlockEntity.addItem(null, barrel, item(level, text).copyWithCount(count), null);
	}
}

package com.createengines.content.pack.designer;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.mojang.authlib.GameProfile;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * One screen's hand on a draft, on the server. A draft is designed with parts nobody owns: the part picked from the
 * {@link DraftPalette} never runs out, and a stand-in uses it, who pays for nothing and whatever it is handed is thrown away. The
 * player's own stacks never touch the build.
 */
final class DesignerDraft {

	private static final GameProfile WHO = new GameProfile(
		UUID.nameUUIDFromBytes("create_engines:designer_draft".getBytes(StandardCharsets.UTF_8)), "[Designer]");

	private @Nullable Item chosen;
	private ItemStack held = ItemStack.EMPTY;
	private @Nullable Stand stand;

	private final DesignerEditor.Hand hand = new DesignerEditor.Hand() {
		@Override
		public ItemStack get() {
			return held;
		}

		@Override
		public void set(ItemStack stack) {
			held = stack;
		}
	};

	/** Picks what is built with, or with null nothing. */
	void choose(@Nullable Item item) {
		chosen = item;
		held = full();
	}

	DesignerEditor.Hand hand() {
		return hand;
	}

	/** The stand-in, where {@code real} is and as they hold shift, telling them what it is told. */
	Player standFor(Player real, ServerLevel world) {
		if (stand == null || stand.level() != world)
			stand = new Stand(world, real);
		stand.real = real;
		stand.setPos(real.getX(), real.getY(), real.getZ());
		stand.setShiftKeyDown(real.isShiftKeyDown());
		return stand;
	}

	/**
	 * After an edit: the part is whole again and the stand-in's pockets empty. A part that keeps something of its own between
	 * clicks, as a tool does, keeps it.
	 */
	void settle() {
		if (chosen == null || !held.is(chosen))
			held = full();
		else
			held.setCount(held.getMaxStackSize());
		if (stand != null)
			stand.getInventory()
				.clearContent();
	}

	private ItemStack full() {
		if (chosen == null)
			return ItemStack.EMPTY;
		ItemStack stack = new ItemStack(chosen);
		stack.setCount(stack.getMaxStackSize());
		return stack;
	}

	/** A player in creative in all but the server's records. */
	private static final class Stand extends FakePlayer {

		private Player real;

		private Stand(ServerLevel world, Player real) {
			super(world, WHO);
			this.real = real;
			getAbilities().instabuild = true;
		}

		@Override
		public boolean isCreative() {
			return true;
		}

		@Override
		public void displayClientMessage(Component said, boolean overlay) {
			real.displayClientMessage(said, overlay);
		}
	}
}

package com.createengines.client.designer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.pack.designer.DesignerEditor;
import com.createengines.content.pack.designer.DesignerLinks;
import com.createengines.content.pack.designer.DesignerPlacing;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Where the block in the hand would go before it is put there: the preview under the mouse, the previews along a row, and how far
 * the player has turned it. The server makes every edit; this only shows what it will do.
 */
final class DesignerPreview {

	private final Supplier<DesignerViewport> view;
	private final Supplier<ItemStack> held;
	/** How far the held block has been turned from the way it would stand by itself, and for which item. */
	private int turns;
	private ItemStack turned = ItemStack.EMPTY;

	DesignerPreview(Supplier<DesignerViewport> view, Supplier<ItemStack> held) {
		this.view = view;
		this.held = held;
	}

	int turns() {
		if (!ItemStack.isSameItem(turned, held.get())) {
			turned = held.get()
				.copy();
			turns = 0;
		}
		return turns;
	}

	void turn(int by) {
		turns = turns() + by;
	}

	/** Whether a click runs the held belt or chain to the block pointed at, rather than setting a block down. */
	boolean links(DesignerEditor.@Nullable Aim aim) {
		BlockState state = aim == null ? null : view.get()
			.standing(aim.cell());
		return state != null && DesignerLinks.joins(held.get(), state);
	}

	/** An aim that puts the block straight in the cell it would go in, as every block of a row is. */
	static DesignerEditor.Aim inCell(DesignerEditor.Aim aim, BlockPos cell) {
		return new DesignerEditor.Aim(cell, aim.face(), new Vec3(0.5, 0.5, 0.5), aim.yaw(), aim.pitch());
	}

	/** The held block where a click would put it, or null when there is none to put or nowhere to put it. */
	@Nullable
	DesignerPlacing placing(DesignerEditor.@Nullable Aim aim) {
		return placing(aim, null);
	}

	/** As above, standing the way {@code like} does, as the blocks of a row do after its first. */
	private @Nullable DesignerPlacing placing(DesignerEditor.@Nullable Aim aim, @Nullable BlockState like) {
		DesignerViewport view = this.view.get();
		Minecraft minecraft = Minecraft.getInstance();
		if (aim == null || view.build() == null || minecraft.player == null || BenchtopDesignerScreen.loadable(held.get()) || links(aim))
			return null;
		try {
			DesignerPlacing placing = DesignerPlacing.of(view.build(), minecraft.player, held.get(), aim, turns(), like);
			if (placing != null && placing.fits() && Screen.hasShiftDown())
				placing = DesignerPlacing.of(view.build(), minecraft.player, held.get(), inCell(aim, placing.cell()), turns(), like);
			return placing;
		} catch (RuntimeException e) {
			// A block of another mod that cannot be asked on this side: the server still decides, there is only no preview
			return null;
		}
	}

	/** The held block in every cell of a row that lays new ones; none for a row that only uses what is held on what stands. */
	List<DesignerPlacing> row(DesignerRow drawn) {
		DesignerViewport view = this.view.get();
		if (!(held.get()
			.getItem() instanceof BlockItem) || view.standing(drawn.from) != null)
			return List.of();
		List<DesignerPlacing> placings = new ArrayList<>();
		BlockState first = null;
		for (BlockPos cell : drawn.cells()) {
			// The first by the row's own click and the others standing as it does, which is how the server lays them
			DesignerPlacing placing = view.standing(cell) != null ? null
				: placing(cell.equals(drawn.from) ? drawn.aim : inCell(drawn.aim, cell), first);
			if (placing == null)
				continue;
			placings.add(placing);
			if (first == null)
				first = placing.state();
		}
		return placings;
	}
}

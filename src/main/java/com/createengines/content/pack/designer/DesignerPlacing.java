package com.createengines.content.pack.designer;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.pack.PackRules;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Where a held block would go on the designer and how it would stand there. The server places by it and the screen shows it
 * beforehand, so the two cannot differ.
 *
 * @param target the place in the design level
 * @param state  the block as it would stand, or null if it cannot stand there
 */
public record DesignerPlacing(BlockPos target, @Nullable BlockState state) {

	/** The aim as a hit on the block it is at. */
	static BlockHitResult hit(DesignerEditor.Aim aim) {
		BlockPos at = DesignerGrid.at(aim.cell());
		return new BlockHitResult(Vec3.atLowerCornerOf(at)
			.add(aim.within()), aim.face(), at, false);
	}

	/**
	 * @param turns how many ways on from its own choice the player has turned the block
	 * @return null for a stack that sets no block down, or an aim that leaves the grid
	 */
	public static @Nullable DesignerPlacing of(SchematicLevel design, Player player, ItemStack held, DesignerEditor.Aim aim, int turns) {
		// A belt's connector is a block's item too, but it runs a belt between two shafts and sets nothing down by itself
		if (!(held.getItem() instanceof BlockItem item) || DesignerLinks.isBelt(held))
			return null;
		DesignerPlaceContext context = new DesignerPlaceContext(design, player, held, hit(aim), aim.yaw(), aim.pitch());
		BlockPos target = context.getClickedPos()
			.immutable();
		if (!DesignerGrid.holds(DesignerGrid.cellOf(target)))
			return null;
		if (!context.canPlace())
			return new DesignerPlacing(target, null);
		BlockState placing = item.getBlock()
			.getStateForPlacement(context);
		if (placing == null)
			return new DesignerPlacing(target, null);
		placing = DesignerTurns.turned(placing, turns);
		return new DesignerPlacing(target, placing.is(PackRules.REFUSED) || !placing.canSurvive(design, target) ? null : placing);
	}

	public boolean fits() {
		return state != null;
	}

	public BlockPos cell() {
		return DesignerGrid.cellOf(target);
	}
}

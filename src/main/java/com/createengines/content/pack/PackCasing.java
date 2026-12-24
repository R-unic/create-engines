package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/**
 * The cells of the world a packed engine stands in (benchtop designer, docs/ROADMAP-3.0.md): the design's box at its size, each
 * edge rounded up to whole blocks. One cell holds the pack itself, the one where the design's output shaft leaves, so that the
 * shaft is on that block's face; the others hold parts of the casing. Worked out once, at the designer, and saved with the design.
 *
 * @param cells how many blocks the casing takes along x, y and z
 * @param shaft the pack's own cell, counted from the casing's lowest corner
 * @param face  the face the shaft leaves through, or null if the design has no shaft out of its box
 */
public record PackCasing(BlockPos cells, BlockPos shaft, @Nullable Direction face) {

	private static final String SHAFT = "Shaft";
	private static final String FACE = "Face";

	/** The casing of {@code design} at {@code size}, with its shaft leaving the block at {@code output} of the design through {@code face}. */
	public static PackCasing of(PackedDesign design, PackSize size, @Nullable BlockPos output, @Nullable Direction face) {
		BlockPos cells = cellsOf(design.size(), size);
		if (output == null || face == null)
			return new PackCasing(cells, BlockPos.ZERO, null);
		return new PackCasing(cells, inside(new BlockPos(size.cell(output.getX()), size.cell(output.getY()), size.cell(output.getZ())), cells),
			face);
	}

	private static BlockPos cellsOf(BlockPos box, PackSize size) {
		int[] edges = size.footprint(box.getX(), box.getY(), box.getZ());
		return new BlockPos(edges[0], edges[1], edges[2]);
	}

	private static BlockPos inside(BlockPos at, BlockPos cells) {
		return new BlockPos(Math.max(0, Math.min(at.getX(), cells.getX() - 1)), Math.max(0, Math.min(at.getY(), cells.getY() - 1)),
			Math.max(0, Math.min(at.getZ(), cells.getZ() - 1)));
	}

	/** How many blocks the casing takes. */
	public long volume() {
		return (long) cells.getX() * cells.getY() * cells.getZ();
	}

	/** The casing's lowest corner, with the pack standing at {@code pack}. */
	public BlockPos corner(BlockPos pack) {
		return pack.subtract(shaft);
	}

	/**
	 * The casing's lowest corner for a pack put down at {@code clicked}: it stands on that block (or hangs from it, put against a
	 * ceiling) and reaches away from a player looking {@code look}.
	 */
	public BlockPos cornerAt(BlockPos clicked, Direction look, Direction clickedFace) {
		int x = look == Direction.WEST ? clicked.getX() - cells.getX() + 1 : clicked.getX();
		int y = clickedFace == Direction.DOWN ? clicked.getY() - cells.getY() + 1 : clicked.getY();
		int z = look == Direction.NORTH ? clicked.getZ() - cells.getZ() + 1 : clicked.getZ();
		return new BlockPos(x, y, z);
	}

	/** Every cell of the casing with the pack at {@code pack}, the pack's own included. Empty for a casing over {@link PackSize#MAX_CELLS}. */
	public List<BlockPos> positions(BlockPos pack) {
		if (volume() > PackSize.MAX_CELLS)
			return List.of();
		BlockPos corner = corner(pack);
		List<BlockPos> all = new ArrayList<>((int) volume());
		for (int x = 0; x < cells.getX(); x++)
			for (int y = 0; y < cells.getY(); y++)
				for (int z = 0; z < cells.getZ(); z++)
					all.add(corner.offset(x, y, z));
		return all;
	}

	/** Adds where the shaft is to a packed engine's tag; the number of cells follows from the design and the size. */
	public void save(CompoundTag tag) {
		tag.putIntArray(SHAFT, new int[] {shaft.getX(), shaft.getY(), shaft.getZ()});
		if (face != null)
			tag.putByte(FACE, (byte) face.ordinal());
	}

	/** Reads {@link #save}'s form for a design; anything missing or out of range puts the pack at the corner with no shaft face. */
	public static PackCasing load(CompoundTag tag, PackedDesign design, PackSize size) {
		BlockPos cells = cellsOf(design.size(), size);
		int[] at = tag.getIntArray(SHAFT);
		BlockPos shaft = at.length == 3 ? inside(new BlockPos(at[0], at[1], at[2]), cells) : BlockPos.ZERO;
		int face = tag.contains(FACE, Tag.TAG_BYTE) ? tag.getByte(FACE) : -1;
		return new PackCasing(cells, shaft, face >= 0 && face < 6 ? Direction.values()[face] : null);
	}
}

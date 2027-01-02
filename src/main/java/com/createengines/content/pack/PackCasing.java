package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.phys.Vec3;

/**
 * The cells of the world a packed engine stands in (benchtop designer, docs/ROADMAP-3.0.md): the design's box at its size, each
 * edge rounded up to whole blocks. One cell holds the pack itself, the one where the design's output shaft leaves, so that the
 * shaft is on that block's face; the others hold parts of the casing. The design stands on the casing's floor and in the middle of
 * it, moved over where that puts its shaft in the middle of the pack's own block. Worked out once, at the designer, and saved with
 * the design.
 *
 * @param cells how many blocks the casing takes along x, y and z
 * @param shaft the pack's own cell, counted from the casing's lowest corner
 * @param face  the face the shaft leaves through, or null if the design has no shaft out of its box
 * @param inset how far in from the casing's lowest corner the design's own stands, in blocks of the design
 */
public record PackCasing(BlockPos cells, BlockPos shaft, @Nullable Direction face, BlockPos inset) {

	private static final String SHAFT = "Shaft";
	private static final String FACE = "Face";
	private static final String INSET = "Inset";

	/** The casing of {@code design} at {@code size}, with its shaft leaving the block at {@code output} of the design through {@code face}. */
	public static PackCasing of(PackedDesign design, PackSize size, @Nullable BlockPos output, @Nullable Direction face) {
		BlockPos box = design.size();
		BlockPos cells = cellsOf(box, size);
		if (output == null || face == null)
			return new PackCasing(cells, BlockPos.ZERO, null, new BlockPos(size.inset(box.getX()), 0, size.inset(box.getZ())));
		// Along the shaft there is nothing to line up. It always stands on the floor, or every engine would float
		Direction.Axis along = face.getAxis();
		BlockPos inset = new BlockPos(along == Direction.Axis.X ? size.inset(box.getX()) : size.inset(box.getX(), output.getX()), 0,
			along == Direction.Axis.Z ? size.inset(box.getZ()) : size.inset(box.getZ(), output.getZ()));
		BlockPos at = output.offset(inset);
		return new PackCasing(cells, inside(new BlockPos(size.cell(at.getX()), size.cell(at.getY()), size.cell(at.getZ())), cells), face,
			inset);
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

	/** Where in the world the design's lowest corner is drawn, with the pack standing at {@code pack}. */
	public Vec3 origin(BlockPos pack, PackSize size) {
		return Vec3.atLowerCornerOf(corner(pack))
			.add(Vec3.atLowerCornerOf(inset)
				.scale(1.0 / size.divisor()));
	}

	/**
	 * Where the engine of a pack standing at {@code pack} is heard from: the middle of {@code exhausts}, its openings in the world,
	 * or of the casing for a design with none. Not the pack's own block, which is at the shaft and can be across the engine from
	 * its pipes.
	 */
	public Vec3 heardFrom(BlockPos pack, List<Vec3> exhausts) {
		if (exhausts.isEmpty())
			return Vec3.atLowerCornerOf(corner(pack))
				.add(Vec3.atLowerCornerOf(cells)
					.scale(0.5));
		Vec3 sum = Vec3.ZERO;
		for (Vec3 mouth : exhausts)
			sum = sum.add(mouth);
		return sum.scale(1.0 / exhausts.size());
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

	/** Adds where the shaft is and where the design stands to a packed engine's tag; the number of cells follows from the design and the size. */
	public void save(CompoundTag tag) {
		tag.putIntArray(SHAFT, new int[] {shaft.getX(), shaft.getY(), shaft.getZ()});
		tag.putIntArray(INSET, new int[] {inset.getX(), inset.getY(), inset.getZ()});
		if (face != null)
			tag.putByte(FACE, (byte) face.ordinal());
	}

	/** Reads {@link #save}'s form for a design; anything missing or out of range puts the pack, or the design, at the corner with no shaft face. */
	public static PackCasing load(CompoundTag tag, PackedDesign design, PackSize size) {
		BlockPos cells = cellsOf(design.size(), size);
		int[] at = tag.getIntArray(SHAFT);
		BlockPos shaft = at.length == 3 ? inside(new BlockPos(at[0], at[1], at[2]), cells) : BlockPos.ZERO;
		int face = tag.contains(FACE, Tag.TAG_BYTE) ? tag.getByte(FACE) : -1;
		return new PackCasing(cells, shaft, face >= 0 && face < 6 ? Direction.values()[face] : null,
			insetOf(tag.getIntArray(INSET), design.size(), size));
	}

	private static BlockPos insetOf(int[] saved, BlockPos box, PackSize size) {
		if (saved.length != 3)
			return BlockPos.ZERO;
		return new BlockPos(Math.max(0, Math.min(saved[0], size.spare(box.getX()))), Math.max(0, Math.min(saved[1], size.spare(box.getY()))),
			Math.max(0, Math.min(saved[2], size.spare(box.getZ()))));
	}
}

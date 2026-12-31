package com.createengines.client;

import static com.createengines.client.ShowcaseRun.axisX;
import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunFilmYard.stairs;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.BenchtopDesignerBlock;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.pack.controller.ControlTarget;
import com.createengines.content.pack.controller.PackControllerBlock;
import com.createengines.content.pack.controller.PackControllerBlockEntity;
import com.createengines.content.pack.designer.BenchtopDesignerBlockEntity;
import com.createengines.content.pack.designer.DesignerCommands;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CEPackBlocks;
import com.createengines.registry.CETwoStrokeBlocks;
import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The fitter's shop across the yard from the hero: a Benchtop Designer with an engine drawn up on it, and that engine a quarter its size on a
 * stand, turning a saw that cuts plain Cylinders into Ported ones, the two-strokes' own. It draws its diesel from a tank by a pump on
 * its own shaft, and is started by hand. The roof is {@link ShowcaseRunFilmRoofs}'s. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmShop {

	private static final BlockPos DESIGNER = new BlockPos(5, 1, -12);
	/** The pack's west end, on its stand; it is three blocks long, one wide and one high. */
	private static final BlockPos PACK = new BlockPos(8, 1, -12);
	private static final int LENGTH = 3;
	private static final int COG = PACK.getX() + LENGTH;
	private static final BlockPos STARTER = PACK.west();
	/** A Pack Controller against the pack's front, on its governor, with a lever on top. */
	private static final BlockPos CONTROLLER = PACK.offset(LENGTH - 1, 0, 1);
	private static final ShowcaseRunFilmSawLine LINE = new ShowcaseRunFilmSawLine(new BlockPos(COG, 1, PACK.getZ() - 2), 3);
	/** An eighth-size pack of the same engine, finished and waiting on the bench. */
	private static final BlockPos SAMPLE = new BlockPos(5, 1, -16);

	/** The cell of the designer the engine's lowest corner stands in. */
	private static final BlockPos DRAWN = new BlockPos(4, 0, 6);

	private static BlockPos pack;

	private ShowcaseRunFilmShop() {
	}

	/** All but the packs, which come when their design has been taken. */
	static void build(ServerLevel level, BlockPos at) {
		level.setBlock(at.offset(DESIGNER), CEPackBlocks.BENCHTOP_DESIGNER.getDefaultState()
			.setValue(BenchtopDesignerBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
		// The designer stands on a bench of its own at the front, with its lamp
		for (int x = DESIGNER.getX() - 1; x <= DESIGNER.getX(); x++)
			set(level, at, x, 0, DESIGNER.getZ(), x == DESIGNER.getX() ? Blocks.CRAFTING_TABLE.defaultBlockState()
				: axisState(Blocks.STRIPPED_SPRUCE_LOG, Axis.Y));
		set(level, at, DESIGNER.getX() - 1, 1, DESIGNER.getZ(), Blocks.LANTERN.defaultBlockState());
		for (int x = PACK.getX(); x < COG; x++)
			set(level, at, x, 0, PACK.getZ(), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
		set(level, at, STARTER.getX(), 0, PACK.getZ(), stairs(Blocks.POLISHED_DEEPSLATE_STAIRS, Direction.EAST, false));
		for (int x = COG; x <= COG + 1; x++)
			set(level, at, x, 0, PACK.getZ(), AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState());
		LINE.build(level, at, CEBlocks.CYLINDER.get()
			.asItem());
		bench(level, at);
	}

	/** The bench along the back wall and the castings on the floor. */
	private static void bench(ServerLevel level, BlockPos at) {
		int back = SAMPLE.getZ();
		for (int x = 4; x <= 8; x++)
			set(level, at, x, 0, back, x == 4 || x == 8 ? axisState(Blocks.STRIPPED_SPRUCE_LOG, Axis.Y)
				: stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH, true));
		set(level, at, 4, 1, back, Blocks.LANTERN.defaultBlockState());
		set(level, at, 8, 1, back, CETwoStrokeBlocks.PORTED_CYLINDER.getDefaultState()
			.setValue(BlockStateProperties.FACING, Direction.UP));
		set(level, at, 9, 0, back, Blocks.SMITHING_TABLE.defaultBlockState());
		set(level, at, 10, 0, back, Blocks.STONECUTTER.defaultBlockState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
		set(level, at, 13, 0, back, Blocks.ANVIL.defaultBlockState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
		// Castings on a pallet, by the door
		for (int x = 13; x <= 14; x++) {
			set(level, at, x, 0, -11, Blocks.SPRUCE_SLAB.defaultBlockState());
			set(level, at, x, 1, -11, CEBlocks.CYLINDER.getDefaultState()
				.setValue(BlockStateProperties.FACING, x == 13 ? Direction.UP : Direction.EAST));
		}
	}

	/** Puts the engine on the designer's table and the finished packs where they belong, and joins the shop to the one that works. */
	static void fit(ServerLevel level, BlockPos at) {
		if (ShowcaseRunFilmPacks.four == null)
			return;
		draw(level, at, ShowcaseRunFilmPacks.four.entries());
		ShowcaseRunFilmPacks.place(level, at.offset(SAMPLE), ShowcaseRunFilmPacks.four, PackSize.EIGHTH);
		pack = ShowcaseRunFilmPacks.place(level, at.offset(PACK), ShowcaseRunFilmPacks.four, PackSize.QUARTER);
		ShowcaseRunFilmPacks.handStart(level, at.offset(STARTER), Direction.EAST);
		control(level, at);
		int y = PACK.getY();
		int z = PACK.getZ();
		set(level, at, COG, y, z, axisX(AllBlocks.COGWHEEL.getDefaultState()));
		// A shaft from its north face turns the line, by the second belt's first pulley
		set(level, at, COG + 1, y, z, axisState(AllBlocks.GEARBOX.get(), Axis.Y));
		set(level, at, COG + 1, y, z - 1, axisState(AllBlocks.SHAFT.get(), Axis.Z));
		ShowcaseRunWorks.tank(level, at, COG + 1, y + 1, z, 2);
		ShowcaseRunWorks.stockTank(level, at.offset(COG + 1, y + 1, z), new FluidStack(CEFluids.DIESEL.get()
			.getSource(), 14000));
		ShowcaseRunWorks.pump(level, at, COG, y + 1, z, Direction.WEST);
		ShowcaseRunWorks.pipes(level, at, new int[][] {{COG - 1, y + 1, z}});
	}

	/** The designer's cell for a block at that offset in the shop's engine. */
	static BlockPos cell(BlockPos offset) {
		return DRAWN.offset(offset);
	}

	/** Stands those blocks of the shop's engine on the designer, in place of what was there. */
	static void draw(ServerLevel level, BlockPos at, List<PackedDesign.Entry> blocks) {
		if (!(level.getBlockEntity(at.offset(DESIGNER)) instanceof BenchtopDesignerBlockEntity designer))
			return;
		designer.build()
			.load(ShowcaseRunFilmPacks.four.with(blocks), DRAWN);
		// The figures it shows are of an engine with fuel in it
		for (BlockPos pos : designer.build()
			.blocks())
			if (designer.build()
				.level()
				.getBlockEntity(pos) instanceof CylinderHeadBlockEntity head)
				head.tank()
					.fill(new FluidStack(CEFluids.DIESEL.get()
						.getSource(), 250), IFluidHandler.FluidAction.EXECUTE);
		designer.changed();
	}

	/** Empties the designer and begins a draft on it, to be drawn up in front of the camera: its parts cost nothing. */
	static void blank(ServerLevel level, ServerPlayer player, BlockPos at) {
		if (level.getBlockEntity(at.offset(DESIGNER)) instanceof BenchtopDesignerBlockEntity designer) {
			designer.build()
				.clear();
			DesignerCommands.draft(player, designer, true);
			designer.changed();
		}
	}

	/** Ends the draft and puts the engine back as it stood, so the shop looks the same in the shots that follow. */
	static void restore(ServerLevel level, ServerPlayer player, BlockPos at) {
		if (ShowcaseRunFilmPacks.four != null && level.getBlockEntity(at.offset(DESIGNER)) instanceof BenchtopDesignerBlockEntity designer) {
			designer.build()
				.clear();
			DesignerCommands.draft(player, designer, false);
			draw(level, at, ShowcaseRunFilmPacks.four.entries());
		}
	}

	private static void control(ServerLevel level, BlockPos at) {
		set(level, at, CONTROLLER.getX(), CONTROLLER.getY(), CONTROLLER.getZ(), CEPackBlocks.PACK_CONTROLLER.getDefaultState()
			.setValue(PackControllerBlock.FACING, Direction.NORTH));
		if (level.getBlockEntity(at.offset(CONTROLLER)) instanceof PackControllerBlockEntity controller)
			controller.target.setValue(ControlTarget.GOVERNOR.ordinal());
		set(level, at, CONTROLLER.getX(), CONTROLLER.getY() + 1, CONTROLLER.getZ(), Blocks.LEVER.defaultBlockState()
			.setValue(LeverBlock.FACE, AttachFace.FLOOR));
	}

	/** The lever on the pack's controller: a signal on a governor turns the engine down, none lets it back up. */
	static void slow(ServerLevel level, BlockPos at, boolean on) {
		ShowcaseRunFilmWater.lever(level, at.offset(CONTROLLER)
			.above(), on);
	}

	static void prime(ServerLevel level) {
		if (pack != null)
			ShowcaseRunFilmPacks.prime(level, pack, ShowcaseRunFilmPacks.dieselOilAndWater());
	}

	static void crank(ServerLevel level, BlockPos at) {
		ShowcaseRunFilmPacks.crank(level, at.offset(STARTER));
	}

	/** Opens the designer as the player would by using it. */
	static void open(ServerLevel level, ServerPlayer player, BlockPos at) {
		BlockPos pos = at.offset(DESIGNER);
		level.getBlockState(pos)
			.useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}

	static void report(ServerLevel level, BlockPos at) {
		if (pack != null && level.getBlockEntity(pack) instanceof PackedEngineBlockEntity engine)
			CreateEngines.LOGGER.info("Film shop: pack {}, {}", ShowcaseRunFilmPacks.report(engine), LINE.report(level, at));
		else
			CreateEngines.LOGGER.error("Film shop: no pack");
	}
}

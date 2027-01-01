package com.createengines.ponder;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import com.createengines.content.pack.PackCasing;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.pack.SentDesign;
import com.createengines.content.pack.controller.PackControllerBlock;
import com.createengines.content.starter.StarterBlock;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEPackBlocks;
import com.createengines.registry.CEPackItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.createmod.catnip.math.Pointing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** The designer, its plans and the Packed Engine: a design running at a fraction of its size. Text here is the English source; datagen writes it to the lang file. */
public final class PackScenes {

	/** The speed the page's pack runs at once it is cranked. */
	private static final int CATCHES_AT = 48;
	/** Where the crankshaft that drives the shaft stands in the page's design, counted from its lowest corner. */
	private static final BlockPos OUTPUT = new BlockPos(2, 0, 1);
	/** The box the page's full-size engine stands in. */
	private static final BlockPos FROM = new BlockPos(1, 1, 2);
	private static final BlockPos TO = new BlockPos(3, 3, 4);

	private PackScenes() {
	}

	/** The page's full-size engine as it stands, as a design a pack can be seen to hold. */
	private static PackedDesign capture(PonderLevel level) {
		List<BlockPos> blocks = BlockPos.betweenClosedStream(FROM, TO)
			.filter(pos -> !level.getBlockState(pos)
				.isAir())
			.map(BlockPos::immutable)
			.toList();
		return PackedDesign.seen(level, blocks);
	}

	/** Sends the page's pack what a server would send of one holding the design, its crank turning at {@code turning}. */
	private static void hold(CreateSceneBuilder scene, BlockPos at, AtomicReference<PackedDesign> design, float turning) {
		scene.addInstruction(ponderScene -> {
			PonderLevel level = ponderScene.getWorld();
			if (!(level.getBlockEntity(at) instanceof PackedEngineBlockEntity pack))
				return;
			CompoundTag tag = new CompoundTag();
			tag.putInt("PackSize", PackSize.THIRD.ordinal());
			tag.putFloat("Turning", turning);
			// Where in the design the shaft leaves, for the run that joins it to the shaft outside
			tag.putLong("ShaftFrom", OUTPUT.asLong());
			SentDesign.put(tag, "Look", design.get()
				.save());
			PackCasing.of(design.get(), PackSize.THIRD, OUTPUT, Direction.EAST)
				.save(tag);
			pack.readClient(tag, level.registryAccess());
		});
		plug(scene, at);
	}

	/** Joins what stands against the pack to the engine inside, which a pack in the world looks to do by itself. */
	private static void plug(CreateSceneBuilder scene, BlockPos at) {
		scene.addInstruction(ponderScene -> {
			if (ponderScene.getWorld()
				.getBlockEntity(at) instanceof PackedEngineBlockEntity pack)
				pack.fittings()
					.look();
		});
	}

	public static void designer(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("benchtop_designer", "Packing an Engine");
		scene.configureBasePlate(0, 0, 6);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		BlockPos designer = util.grid()
			.at(3, 1, 3);
		scene.world()
			.setBlock(designer, CEPackBlocks.BENCHTOP_DESIGNER.getDefaultState(), false);
		scene.world()
			.showSection(util.select()
				.position(designer), Direction.DOWN);
		scene.idle(20);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("The Benchtop Designer is where an engine is packed. Use a recorded Blueprint on it and it packs that engine into a Packed Engine, taking the parts from you.")
			.pointAt(util.vector()
				.topOf(designer))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("Use it with an empty hand to build an engine right on the designer, and sneak to change the size: a third, a fifth or a ninth. Only one engine packs at a time, and anything that is not part of that engine is refused, with the blocks named.")
			.pointAt(util.vector()
				.topOf(designer))
			.placeNearTarget();
		scene.idle(140);
	}

	public static void assembly(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("pack_assembly", "Packing on a Line");
		scene.configureBasePlate(0, 0, 6);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		BlockPos designer = util.grid()
			.at(4, 1, 3);
		BlockPos depot = util.grid()
			.at(1, 1, 3);
		BlockPos deployer = util.grid()
			.at(1, 3, 3);
		scene.world()
			.setBlock(designer, CEPackBlocks.BENCHTOP_DESIGNER.getDefaultState(), false);
		scene.world()
			.setBlock(depot, AllBlocks.DEPOT.getDefaultState(), false);
		scene.world()
			.setBlock(deployer, AllBlocks.DEPLOYER.getDefaultState()
				.setValue(DirectionalKineticBlock.FACING, Direction.DOWN), false);
		scene.world()
			.showSection(util.select()
				.position(designer), Direction.DOWN);
		scene.idle(20);

		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.text("The designer prints the engine standing on it as an Engine Plan, for a sheet of paper. The design stays where it is.")
			.pointAt(util.vector()
				.topOf(designer))
			.placeNearTarget();
		scene.overlay()
			.showControls(util.vector()
				.topOf(designer), Pointing.DOWN, 80)
			.withItem(CEPackItems.ENGINE_PLAN.asStack());
		scene.idle(130);

		scene.world()
			.showSection(util.select()
				.position(depot)
				.add(util.select()
					.position(deployer)), Direction.DOWN);
		scene.idle(20);
		scene.overlay()
			.showControls(util.vector()
				.topOf(depot), Pointing.RIGHT, 80)
			.withItem(CEPackItems.THIRD_PACK_CASING.asStack());
		scene.overlay()
			.showControls(util.vector()
				.blockSurface(deployer, Direction.WEST), Pointing.LEFT, 80)
			.withItem(CEPackItems.ENGINE_PLAN.asStack());
		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("A Deployer holding the plan to a pack casing of its size starts the engine, and keeps the plan.")
			.pointAt(util.vector()
				.blockSurface(deployer, Direction.WEST))
			.placeNearTarget();
		scene.idle(20);
		scene.world()
			.moveDeployer(deployer, 1, 20);
		scene.idle(20);
		scene.world()
			.moveDeployer(deployer, -1, 20);
		scene.idle(100);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("Then each Deployer holding the part it asks for next fits one. The last part leaves a Packed Engine.")
			.pointAt(util.vector()
				.topOf(depot))
			.placeNearTarget();
		scene.overlay()
			.showControls(util.vector()
				.topOf(depot), Pointing.RIGHT, 90)
			.withItem(CEPackItems.ENGINE_ASSEMBLY.asStack());
		scene.idle(140);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("Without a line, use the plan on the designer to build the pack from your pockets. A half-built engine used on it comes apart again.")
			.pointAt(util.vector()
				.topOf(designer))
			.placeNearTarget();
		scene.idle(140);
	}

	public static void packedEngine(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("packed_engine", "A Whole Engine in One Block");
		scene.configureBasePlate(0, 0, 6);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		BlockPos pack = util.grid()
			.at(2, 1, 3);
		BlockPos shaft = util.grid()
			.at(3, 1, 3);
		// The page first shows an engine at full size, then the pack that holds that very engine
		Selection engine = util.select()
			.fromTo(FROM, TO);
		SceneHelpers.setThrow(scene, util.select()
			.position(2, 1, 3), SceneHelpers.THROW_HALF_TURN);
		scene.world()
			.showSection(engine, Direction.DOWN);
		scene.idle(50);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("A Packed Engine runs a whole engine design at a fraction of its size. A big design takes a casing of several blocks. Its shaft is where the design's own shaft leaves it.")
			.pointAt(util.vector()
				.topOf(pack))
			.placeNearTarget();
		scene.idle(30);

		AtomicReference<PackedDesign> design = new AtomicReference<>();
		scene.addInstruction(ponderScene -> design.set(capture(ponderScene.getWorld())));
		scene.world()
			.hideSection(engine, Direction.UP);
		scene.idle(20);
		scene.world()
			.setBlocks(engine, Blocks.AIR.defaultBlockState(), false);
		scene.world()
			.setBlock(pack, CEPackBlocks.PACKED_ENGINE.getDefaultState()
				.setValue(DirectionalKineticBlock.FACING, Direction.EAST), false);
		scene.world()
			.setBlock(shaft, AllBlocks.SHAFT.getDefaultState()
				.setValue(RotatedPillarKineticBlock.AXIS, Direction.Axis.X), false);
		hold(scene, pack, design, 0);
		Selection both = util.select()
			.fromTo(2, 1, 3, 3, 1, 3);
		scene.world()
			.showSection(both, Direction.DOWN);
		scene.idle(90);

		BlockPos starter = util.grid()
			.at(2, 1, 2);
		BlockPos drive = util.grid()
			.at(2, 1, 1);
		BlockPos button = util.grid()
			.at(1, 1, 2);
		scene.world()
			.setBlock(starter, CEBlocks.STARTER.getDefaultState()
				.setValue(StarterBlock.FACING, Direction.SOUTH), false);
		scene.world()
			.setBlock(drive, AllBlocks.CREATIVE_MOTOR.getDefaultState()
				.setValue(DirectionalKineticBlock.FACING, Direction.SOUTH), false);
		scene.world()
			.setBlock(button, Blocks.REDSTONE_BLOCK.defaultBlockState(), false);
		Selection cranking = util.select()
			.fromTo(2, 1, 1, 2, 1, 2);
		scene.world()
			.showSection(cranking.add(util.select()
				.position(button)), Direction.DOWN);
		scene.world()
			.setKineticSpeed(cranking, 32);
		scene.idle(20);
		hold(scene, pack, design, CATCHES_AT);
		scene.world()
			.setKineticSpeed(both, CATCHES_AT);
		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("It does not start itself. Put a Starter or Heavy Starter against any side, pinion towards it, and power it as on a full engine: a drive and a redstone signal, or a Hand Crank.")
			.pointAt(util.vector()
				.topOf(starter))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("It makes less power than the full-size engine did, and the smaller it is the thirstier it runs for what it gives. It never runs under water.")
			.pointAt(util.vector()
				.topOf(pack))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("A small engine sheds heat slowly: run flat out for long it overheats and loses power, unless the design carries radiators or coolant.")
			.pointAt(util.vector()
				.topOf(pack))
			.placeNearTarget();
		scene.idle(140);

		BlockPos controller = util.grid()
			.at(2, 1, 4);
		scene.world()
			.setBlock(controller, CEPackBlocks.PACK_CONTROLLER.getDefaultState()
				.setValue(PackControllerBlock.FACING, Direction.NORTH), false);
		scene.world()
			.showSection(util.select()
				.position(controller), Direction.NORTH);
		plug(scene, pack);
		scene.idle(10);
		scene.overlay()
			.showText(130)
			.attachKeyFrame()
			.text("Redstone goes in through a Pack Controller set against it: its dial picks what it controls, a Throttle or a fuel cut among them. Pipe oil and coolant into any face, fuel where the design's pipes reach its edge, or anywhere if none do.")
			.pointAt(util.vector()
				.topOf(controller))
			.placeNearTarget();
		scene.idle(140);

		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.text("Hold a wrench on it to see where the full engine would stand, then sneak and wrench it to set it down. Right-click it with an empty hand to see how to use it.")
			.pointAt(util.vector()
				.topOf(pack))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.text("Break it and its item keeps the design as it ran, fuel and wear included, so placing it again loses nothing.")
			.pointAt(util.vector()
				.topOf(pack))
			.placeNearTarget();
		scene.idle(130);
	}
}

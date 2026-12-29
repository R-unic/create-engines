package com.createengines.ponder;

import static com.createengines.ponder.SceneHelpers.*;

import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** The Ported Cylinder's Ponder page: the two two-strokes it makes. */
public final class PortedScenes {

	/** A cam at the crank's speed fires at the lobe's own angle, which is 180 degrees for a cylinder standing up. */
	private static final int LOBE_AT_CRANK_SPEED = 2 * LOBE_FOR_UPRIGHT_CYLINDER;

	private PortedScenes() {
	}

	public static void twoStroke(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("two_stroke", "Two-Strokes: the Ported Cylinder");
		scene.configureBasePlate(0, 0, 7);
		scene.world()
			.showSection(util.select()
				.layer(0), Direction.UP);

		Selection crank = util.select()
			.fromTo(1, 1, 3, 3, 1, 3);
		Selection engine = util.select()
			.fromTo(2, 2, 3, 2, 3, 3)
			.add(util.select()
				.position(1, 3, 3));
		Selection mouth = util.select()
			.position(2, 3, 2);
		Selection cam = util.select()
			.fromTo(1, 4, 3, 3, 4, 3);
		Selection blower = util.select()
			.fromTo(2, 3, 0, 2, 3, 1);
		Selection drive = util.select()
			.fromTo(3, 3, 1, 4, 3, 1);
		BlockPos pipe = util.grid()
			.at(2, 3, 2);

		// The crankcase engine breathes straight from an intake on its head; the pipe and blower come later
		scene.world()
			.setBlock(pipe, CEBlocks.AIR_INTAKE.getDefaultState()
				.setValue(PortOpeningBlock.FACING, Direction.NORTH), false);
		setThrow(scene, util.select()
			.position(2, 1, 3), 0);
		setLobe(scene, util.select()
			.position(2, 4, 3), LOBE_AT_CRANK_SPEED);
		scene.world()
			.showSection(crank, Direction.DOWN);
		scene.world()
			.showSection(engine, Direction.DOWN);
		scene.world()
			.showSection(mouth, Direction.SOUTH);
		scene.world()
			.setKineticSpeed(crank, 96);
		scene.idle(20);

		scene.overlay()
			.showText(100)
			.text("A Mechanical Saw cuts intake ports into a Cylinder, making a Ported Cylinder. It fires every turn of the crank, not every other turn.")
			.pointAt(util.vector()
				.blockSurface(util.grid()
					.at(2, 2, 3), Direction.WEST))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay()
			.showText(100)
			.attachKeyFrame()
			.text("With no camshaft its crankcase pumps each charge in through the ports. It runs either way round.")
			.pointAt(util.vector()
				.topOf(2, 3, 3))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("On Plant Oil one pipe is all it needs: the same oil fuels it and oils it. No Spark Plug, no Battery.")
			.pointAt(util.vector()
				.topOf(2, 3, 3))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay()
			.showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("For Gasoline, add a Spark Plug, a Battery and engine oil: more power at high revs, less low down, more fuel. It burns its oil and smokes blue.")
			.pointAt(util.vector()
				.blockSurface(util.grid()
					.at(1, 3, 3), Direction.WEST))
			.placeNearTarget();
		scene.idle(120);

		scene.world()
			.setBlock(pipe, CEBlocks.INTAKE_MANIFOLD.getDefaultState()
				.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.NORTH, true)
				.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.SOUTH, true), false);
		scene.world()
			.showSection(blower, Direction.SOUTH);
		scene.world()
			.showSection(drive, Direction.WEST);
		scene.world()
			.showSection(cam, Direction.DOWN);
		scene.world()
			.setKineticSpeed(drive, 128);
		scene.world()
			.setKineticSpeed(blower, 128);
		scene.world()
			.setKineticSpeed(cam, 96);
		scene.idle(20);

		scene.overlay()
			.showText(120)
			.attachKeyFrame()
			.text("A camshaft geared 1:1 and a Supercharger make it a blown diesel: exhaust valves in the head, the blower's air through the ports. A great deal of torque from a short engine.")
			.pointAt(util.vector()
				.topOf(2, 4, 3))
			.placeNearTarget();
		scene.idle(130);

		scene.overlay()
			.showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("It draws nothing by itself. Without a turning Supercharger it will not start.")
			.pointAt(util.vector()
				.topOf(2, 3, 1))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay()
			.showControls(util.vector()
				.topOf(2, 1, 3), Pointing.DOWN, 40)
			.withItem(com.createengines.registry.CEItems.TIMING_TOOL.asStack())
			.rightClick();
		scene.idle(10);
		scene.overlay()
			.showText(100)
			.attachKeyFrame()
			.text("The Timing Tool spaces two-stroke firings within one turn: an inline four is even at 90° apart.")
			.pointAt(util.vector()
				.topOf(2, 1, 3))
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}
}

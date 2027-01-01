package com.createengines.gametest;

import static com.createengines.gametest.DesignerEditorGameTests.designer;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.blueprint.BlueprintRecorder;
import com.createengines.content.blueprint.RecordedBlueprint;
import com.createengines.content.camshaft.CamshaftBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.SentDesign;
import com.createengines.content.pack.designer.BenchtopDesignerBlockEntity;
import com.createengines.content.pack.designer.DesignerBuild;
import com.createengines.content.pack.designer.DesignerCommands;
import com.createengines.content.pack.designer.DesignerEditor;
import com.createengines.content.pack.designer.DesignerReport;
import com.createengines.content.rotor.RotorHousingBlockEntity;
import com.createengines.engine.sim.CycleResult;
import com.createengines.engine.CylinderStatus;
import com.createengines.engine.Diagnosis;
import com.createengines.engine.blueprint.BlueprintCodec;
import com.createengines.engine.blueprint.BlueprintException;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CEItems;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The benchtop designer's one short run of an accepted build: what its view is told, so it can draw the engine in time, and the
 * cylinders it says did not fire.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class DesignerInspectionGameTests {

	/** The designer with the recorded engine loaded from a blueprint, its heads and rotor housings holding {@code fuel}. */
	private static BenchtopDesignerBlockEntity loaded(GameTestHelper helper, BlockPos recordedAt, Fluid fuel) throws BlueprintException {
		BenchtopDesignerBlockEntity designer = designer(helper);
		var recorded = BlueprintRecorder.record(helper.getLevel(), helper.absolutePos(recordedAt),
			"Seen", "t");
		helper.assertTrue(recorded.ok(), "recording failed: " + recorded.failure());
		ItemStack blueprint = new ItemStack(CEItems.BLUEPRINT.get());
		blueprint.set(CEComponents.BLUEPRINT.get(), new RecordedBlueprint(
			BlueprintCodec.encode(recorded.blueprint()), "Seen", recorded.blueprint()
				.parts()
				.size()));
		ItemStack[] hand = {blueprint};
		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		player.setPos(Vec3.atCenterOf(designer.getBlockPos()
			.north(2)));
		DesignerCommands.load(player, designer, new DesignerEditor.Hand() {
			@Override
			public ItemStack get() {
				return hand[0];
			}

			@Override
			public void set(ItemStack stack) {
				hand[0] = stack;
			}
		});
		for (BlockEntity entity : blockEntities(designer)) {
			if (entity instanceof CylinderHeadBlockEntity head)
				head.tank()
					.fill(new FluidStack(fuel, 250), FluidAction.EXECUTE);
			if (entity instanceof RotorHousingBlockEntity housing)
				housing.tank()
					.fill(new FluidStack(fuel, 250), FluidAction.EXECUTE);
		}
		designer.changed();
		return designer;
	}

	private static List<BlockEntity> blockEntities(BenchtopDesignerBlockEntity designer) {
		List<BlockEntity> entities = new ArrayList<>();
		for (BlockPos at : designer.build()
			.blocks()) {
			BlockEntity entity = designer.build()
				.level()
				.getBlockEntity(at);
			if (entity != null)
				entities.add(entity);
		}
		return entities;
	}

	/** The build as a screen is told of it. */
	private static Level view(GameTestHelper helper, BenchtopDesignerBlockEntity designer) {
		CompoundTag tag = designer.getUpdateTag(helper.getLevel()
			.registryAccess());
		return DesignerBuild.view(SentDesign.get(tag, "Seen"), helper.getLevel());
	}

	/** Every part of the view names its crank and cam where the view has them. */
	private static void assertInTime(GameTestHelper helper, BenchtopDesignerBlockEntity designer) {
		Level view = view(helper, designer);
		int cylinders = 0;
		for (BlockPos at : designer.build()
			.blocks()) {
			BlockEntity entity = view.getBlockEntity(at);
			if (entity instanceof CylinderBlockEntity cylinder) {
				cylinders++;
				CylinderStatus status = cylinder.status();
				helper.assertTrue(status != null, "The view is told what its cylinder does");
				helper.assertTrue(view.getBlockEntity(status.primary()) instanceof CrankshaftBlockEntity, "of which crank");
				helper.assertTrue(status.lobe() != null && view.getBlockEntity(status.lobe()) instanceof CamshaftBlockEntity,
					"and which cam lobe times it: " + status.lobe());
				helper.assertTrue(status.result() == CycleResult.FIRED, "A sound engine fires: " + status.result());
			}
			if (entity instanceof CrankshaftBlockEntity crank)
				helper.assertTrue(crank.primaryPos() != null && view.getBlockEntity(crank.primaryPos()) instanceof CrankshaftBlockEntity,
					"Each crank knows its line: " + crank.primaryPos());
			if (entity instanceof CamshaftBlockEntity cam) {
				CompoundTag told = cam.getUpdateTag(helper.getLevel()
					.registryAccess());
				helper.assertTrue(told.getBoolean("Locked"), "A cam geared to the crank is drawn in time with it");
			}
		}
		helper.assertTrue(cylinders > 0, "The rig has a cylinder");
	}

	@GameTest(template = "empty_large", timeoutTicks = 100)
	public static void theViewIsToldWhichCamTimesEachCylinder(GameTestHelper helper) throws BlueprintException {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		BenchtopDesignerBlockEntity designer = loaded(helper, TestEngine.HEAD, CEFluids.DIESEL.get()
			.getSource());
		DesignerReport report = designer.report();
		helper.assertTrue(report.packs() && report.findings()
			.isEmpty(), "A sound engine has nothing found wrong with it: " + report);
		assertInTime(helper, designer);
		helper.succeed();
	}

	private static Fluid gasoline() {
		return CEFluids.GASOLINE.get()
			.getSource();
	}

	/** Its battery is flat as it is set down, and the alternator fills it: that is not a fault, and the build is rated on it. */
	@GameTest(template = "empty_large", timeoutTicks = 600)
	public static void aSparkEngineWithAFlatBatteryAndAnAlternatorIsNotSaidToHaveNoSpark(GameTestHelper helper)
		throws BlueprintException {
		TestEngine.buildSpark(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		BenchtopDesignerBlockEntity designer = loaded(helper, TestEngine.HEAD, gasoline());
		DesignerReport spark = designer.report();
		helper.assertTrue(spark.packs() && spark.findings()
			.isEmpty(), "Spark: " + spark);
		EveryTick.run(helper, designer::watch);
		helper.succeedWhen(() -> helper.assertTrue(designer.report()
			.figures() != null && designer.report()
				.figures()
				.peakTorque() > 0, "and it is rated: " + designer.report()));
	}

	@GameTest(template = "empty_large", timeoutTicks = 100)
	public static void aFlatBatteryWithNothingToChargeItIsSaidToGiveNoSpark(GameTestHelper helper) throws BlueprintException {
		TestEngine.buildSpark(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.ALTERNATOR, Blocks.AIR);
		DesignerReport report = loaded(helper, TestEngine.HEAD, gasoline()).report();
		helper.assertTrue(report.findings()
			.size() == 1 && report.findings()
				.get(0)
				.cause() == Diagnosis.Cause.NO_SPARK, "No spark is found: " + report);
		helper.assertTrue(DesignerReport.load(report.save())
			.findings()
			.equals(report.findings()), "and a screen is told of it");
		helper.succeed();
	}

	/** The copy is run far above what a governor holds: the rack it shuts there is not a cylinder without fuel. */
	@GameTest(template = "empty_large", timeoutTicks = 100)
	public static void aGovernedEngineIsNotSaidToHaveNoFuel(GameTestHelper helper) throws BlueprintException {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(new BlockPos(3, 3, 2), CEBlocks.GOVERNOR.getDefaultState());
		BenchtopDesignerBlockEntity designer = loaded(helper, TestEngine.HEAD, CEFluids.DIESEL.get()
			.getSource());
		helper.assertTrue(blockEntities(designer).stream()
			.anyMatch(entity -> entity instanceof GovernorBlockEntity), "The design has the governor");
		DesignerReport report = designer.report();
		helper.assertTrue(report.packs() && report.findings()
			.isEmpty(), "Governed: " + report);
		assertInTime(helper, designer);
		helper.assertTrue(blockEntities(designer).stream()
			.allMatch(entity -> !(entity instanceof GovernorBlockEntity governor)
				|| governor.target() == GovernorBlockEntity.DEFAULT_TARGET),
			"The build's own governor is left as it was set");
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 100)
	public static void aRotaryHasNothingFoundWrongWithIt(GameTestHelper helper) throws BlueprintException {
		TestEngine.buildRotary(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		BenchtopDesignerBlockEntity designer = loaded(helper, TestEngine.HOUSING, gasoline());
		DesignerReport rotary = designer.report();
		helper.assertTrue(rotary.packs() && rotary.findings()
			.isEmpty(), "Rotary: " + rotary);
		helper.succeed();
	}

}

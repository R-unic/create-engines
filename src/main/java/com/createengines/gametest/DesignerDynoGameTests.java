package com.createengines.gametest;

import static com.createengines.gametest.DesignerEditorGameTests.designer;
import static com.createengines.gametest.DesignerEditorGameTests.loadFuelled;

import java.util.UUID;

import com.createengines.CreateEngines;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.designer.BenchtopDesignerBlockEntity;
import com.createengines.content.pack.designer.BenchtopDesignerMenu;
import com.createengines.content.pack.designer.DesignerAction;
import com.createengines.content.pack.designer.DesignerReport;
import com.createengines.content.pack.designer.DesignerRun;
import com.createengines.engine.blueprint.BlueprintException;
import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The benchtop designer's runs of a build: every size on the dynamometer and soaked, and the test run a player drives. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class DesignerDynoGameTests {

	private static final int MENU = 11;

	@GameTest(template = "empty_large", timeoutTicks = 800)
	public static void everySizeOfAFuelledBuildIsRunAndSaysWhatHeatLeavesIt(GameTestHelper helper) throws BlueprintException {
		BenchtopDesignerBlockEntity designer = designer(helper);
		loadFuelled(helper, designer, BlueprintRigs.recordedTestEngineSmall(helper));
		EveryTick.run(helper, designer::watch);
		helper.succeedWhen(() -> {
			DesignerReport report = designer.report();
			for (PackSize size : PackSize.values()) {
				DesignerRun run = report.run(size.ordinal());
				helper.assertTrue(run.figures() != null, "Every size is run: " + report);
				helper.assertTrue(run.held() > 0 && run.held() <= 1 && run.temperature() > 0, "and soaked: " + run);
			}
			helper.assertTrue(report.run(PackSize.EIGHTH.ordinal())
				.figures()
				.peakPower() < report.run(PackSize.HALF.ordinal())
					.figures()
					.peakPower(),
				"A smaller pack makes less");
			helper.assertTrue(report.figures()
				.peakTorque() == report.run(designer.packSize()
					.ordinal())
					.figures()
					.peakTorque(),
				"The pane's figures are those of the size set");
			helper.assertTrue(DesignerReport.load(report.save())
				.runs()
				.equals(report.runs()), "A screen is told of the same curves");
		});
	}

	private static int fuelInHeads(BenchtopDesignerBlockEntity designer) {
		int total = 0;
		for (BlockPos at : designer.build()
			.blocks())
			if (designer.build()
				.level()
				.getBlockEntity(at) instanceof CylinderHeadBlockEntity head)
				total += head.tank()
					.getFluidAmount();
		return total;
	}

	@GameTest(template = "empty_large", timeoutTicks = 600)
	public static void aTestRunGoesOnWhileItIsAskedForAndUsesNothingUp(GameTestHelper helper) throws BlueprintException {
		BenchtopDesignerBlockEntity designer = designer(helper);
		loadFuelled(helper, designer, BlueprintRigs.recordedTestEngineSmall(helper));
		ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "trier"));
		player.setPos(Vec3.atCenterOf(designer.getBlockPos()
			.north(2)));
		player.containerMenu = BenchtopDesignerMenu.server(MENU, player.getInventory(), designer);
		int fuel = fuelInHeads(designer);
		for (int tick = 1; tick <= 120; tick += 10)
			helper.runAtTickTime(tick, () -> DesignerAction.tryOut(MENU, true, 1, 0.5f)
				.apply(player));
		helper.runAtTickTime(110, () -> {
			helper.assertTrue(designer.trying(), "The build is being tried");
			helper.assertTrue(fuelInHeads(designer) == fuel && !designer.build()
				.isEmpty(), "and none of its fuel is burnt");
		});
		helper.runAtTickTime(200, () -> {
			helper.assertTrue(!designer.trying(), "Not asked for, it stops");
			helper.succeed();
		});
	}
}

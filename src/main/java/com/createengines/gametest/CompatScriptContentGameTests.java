package com.createengines.gametest;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.flywheel.DataFlywheelBlock;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.refinery.RefiningRecipe;
import com.createengines.engine.FlywheelSpec;
import com.createengines.engine.PartEffectLoader;
import com.createengines.engine.sim.FuelSpec;
import com.createengines.engine.sim.PartEffects;
import com.createengines.registry.CEBlockEntities;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEDataMaps;
import com.createengines.registry.CEFluids;
import com.google.gson.JsonParser;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreHolder;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The compatibility checks of what a KubeJS script adds rather than reads (1.21.1 only): parts made by a startup script
 * ({@code src/smoke/kubejs/startup_scripts}), data written by the data event and a recipe through the typed builder
 * ({@code server_scripts/ce_compat_content.js}). Each passes at once in a run without KubeJS.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class CompatScriptContentGameTests {

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void compatCheckScriptMakesEngineParts(GameTestHelper helper) {
		if (CompatChecks.absent(helper, "kubejs"))
			return;
		Block cylinder = block("ce_compat_cylinder");
		Block head = block("ce_compat_head");
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), false);
		if (cylinder instanceof CylinderBlock && head instanceof CylinderHeadBlock)
			swapIn(helper, cylinder, head);
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(700, () -> {
			Map<String, String> results = new LinkedHashMap<>();
			results.put("kubejs.parts", partsProblem(helper, cylinder, head, block("ce_compat_flywheel")));
			results.put("kubejs.parts-run", runProblem(helper));
			CompatChecks.settleAll(helper, results);
		});
	}

	@GameTest(template = "empty")
	public static void compatCheckScriptWritesEngineData(GameTestHelper helper) {
		if (CompatChecks.absent(helper, "kubejs"))
			return;
		Map<String, String> results = new LinkedHashMap<>();
		results.put("kubejs.data", dataProblem(helper));
		results.put("kubejs.recipe-typed", recipeProblem(helper));
		CompatChecks.settleAll(helper, results);
	}

	private static Block block(String name) {
		return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("kubejs", name));
	}

	/** Puts the script's cylinder and head where the test engine's are, and fills the new head as the builder filled the old. */
	private static void swapIn(GameTestHelper helper, Block cylinder, Block head) {
		BlockState bore = helper.getBlockState(TestEngine.CYLINDER);
		helper.setBlock(TestEngine.CYLINDER, cylinder.withPropertiesOf(bore));
		BlockState top = helper.getBlockState(TestEngine.HEAD);
		helper.setBlock(TestEngine.HEAD, head.withPropertiesOf(top));
		if (helper.getLevel()
			.getBlockEntity(helper.absolutePos(TestEngine.HEAD)) instanceof CylinderHeadBlockEntity placed) {
			placed.oilTank()
				.fill(new FluidStack(CEFluids.ENGINE_OIL.get()
					.getSource(), 250), FluidAction.EXECUTE);
			placed.tank()
				.fill(new FluidStack(CEFluids.DIESEL.get()
					.getSource(), 250), FluidAction.EXECUTE);
		}
	}

	private static String partsProblem(GameTestHelper helper, Block cylinder, Block head, Block flywheel) {
		if (!(cylinder instanceof CylinderBlock && head instanceof CylinderHeadBlock && flywheel instanceof DataFlywheelBlock))
			return "a startup script does not get a cylinder, a head and a flywheel of its own: " + cylinder + ", " + head
				+ ", " + flywheel;
		if (!CEBlockEntities.CYLINDER.get()
			.isValid(cylinder.defaultBlockState())
			|| !CEBlockEntities.CYLINDER_HEAD.get()
				.isValid(head.defaultBlockState())
			|| !CEBlockEntities.DATA_FLYWHEEL.get()
				.isValid(flywheel.defaultBlockState()))
			return "the mod was not told that a script's part exists";
		String effect = "kubejs:ce_compat_cylinder";
		if (!effect.equals(CEDataMaps.partEffect(cylinder)) || !effect.equals(CEDataMaps.partEffect(head))
			|| effectFile(helper, "ce_compat_cylinder").inertia() != 3)
			return "partEffect does not give a script's part its numbers";
		if (!CEDataMaps.flywheel(flywheel)
			.equals(new FlywheelSpec(0.6, 2.0)))
			return "inertia does not give a script's flywheel its masses: " + CEDataMaps.flywheel(flywheel);
		return null;
	}

	private static String runProblem(GameTestHelper helper) {
		if (!(helper.getLevel()
			.getBlockEntity(helper.absolutePos(TestEngine.PRIMARY)) instanceof CrankshaftBlockEntity crank)
			|| crank.summary() == null || crank.controller() == null)
			return "an engine with a script's cylinder and head is not built";
		List<String> effects = crank.controller()
			.layout()
			.cylinders()
			.get(0)
			.effects();
		if (!effects.equals(List.of("kubejs:ce_compat_cylinder")))
			return "the engine does not take the script part's effect: " + effects;
		return crank.summary()
			.state()
			.turning() ? null : "an engine with a script's cylinder and head does not run on its own";
	}

	private static String dataProblem(GameTestHelper helper) {
		FuelSpec tea = CEDataMaps.fuel(BuiltInRegistries.FLUID.get(ResourceLocation.fromNamespaceAndPath("create",
			"tea")));
		if (tea == null || tea.energyPerMb() != 30)
			return "event.fuel does not make a fluid a fuel";
		if (!"kubejs:ce_compat_data_bore".equals(CEDataMaps.partEffect(block("ce_compat_bare_cylinder")))
			|| effectFile(helper, "ce_compat_data_bore").compression() != 1.1)
			return "event.partEffects and event.partEffect do not give a block its numbers";
		if (!CEDataMaps.flywheel(block("ce_compat_bare_flywheel"))
			.equals(new FlywheelSpec(0.4, 0)))
			return "event.flywheel does not give a flywheel its mass";
		if (CEBlocks.ROTOR_HOUSING.get()
			.builtInRegistryHolder()
			.getData(CEDataMaps.PART_STATS) == null)
			return "event.partStats adds no part_stats entry";
		return score(helper, "data_refused") == 1 ? null : "event.fuel takes a fluid that does not exist";
	}

	private static String recipeProblem(GameTestHelper helper) {
		var found = helper.getLevel()
			.getRecipeManager()
			.byKey(ResourceLocation.fromNamespaceAndPath("kubejs", "ce_compat_typed"))
			.orElse(null);
		if (found == null || !(found.value() instanceof RefiningRecipe route))
			return "the typed refining builder adds no recipe";
		return route.product()
			.getAmount() == 102 && route.feed()
				.amount() == 1000
			&& route.route()
				.speed() == 0.5
			&& route.catalyst() != null && route.catalyst()
				.feedPerItem() == 500 ? null : "the typed refining builder loses what it was given: " + route.route();
	}

	/**
	 * What the reload read from a script's part effect file, {@link PartEffects.Effect#NONE} if it read none. The table in use
	 * is not asked: other tests put it back to the built-in values, and they may run first.
	 */
	private static PartEffects.Effect effectFile(GameTestHelper helper, String name) {
		var resource = helper.getLevel()
			.getServer()
			.getResourceManager()
			.getResource(ResourceLocation.fromNamespaceAndPath("kubejs", "part_effects/" + name + ".json"));
		if (resource.isEmpty() || !PartEffectLoader.lastReport()
			.contains("part_effects/kubejs:" + name + ".json: used (a part of its own)"))
			return PartEffects.Effect.NONE;
		try (BufferedReader reader = resource.get()
			.openAsReader()) {
			return PartEffectLoader.parse(JsonParser.parseReader(reader));
		} catch (IOException unread) {
			throw new UncheckedIOException(unread);
		}
	}

	private static int score(GameTestHelper helper, String name) {
		var scoreboard = helper.getLevel()
			.getScoreboard();
		Objective objective = scoreboard.getObjective("ce_compat");
		if (objective == null)
			return 0;
		ReadOnlyScoreInfo info = scoreboard.getPlayerScoreInfo(ScoreHolder.forNameOnly(name), objective);
		return info == null ? 0 : info.value();
	}
}
